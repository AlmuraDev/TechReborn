/*
 * This file is part of RebornCore, licensed under the MIT License (MIT).
 *
 * Copyright (c) 2021 TeamReborn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package reborncore.client;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import reborncore.common.fluid.FluidSettings;
import reborncore.common.fluid.RebornFluid;
import reborncore.common.fluid.RebornFluidManager;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Fluid models of Reborn Core fluids (Fabric's FluidRenderingRegistry upstream). The unbaked models are kept, as
 * Tech Reborn's cell item model draws them (NeoForge only keeps baked ones).
 */
public class RebornFluidRenderManager {
	private static Map<Fluid, FluidModel.Unbaked> unbakedModels;

	public static void setupClient(RegisterFluidModelsEvent event) {
		getUnbakedModels().forEach((fluid, model) -> event.register(fluid, model));
	}

	/**
	 * @return The unbaked fluid model of every Reborn Core fluid. Only call after registration.
	 */
	public static synchronized Map<Fluid, FluidModel.Unbaked> getUnbakedModels() {
		if (unbakedModels == null) {
			Map<Fluid, FluidModel.Unbaked> models = new IdentityHashMap<>();
			RebornFluidManager.getFluidStream().forEach(fluid -> models.put(fluid, createModel(fluid)));
			unbakedModels = Collections.unmodifiableMap(models);
		}
		return unbakedModels;
	}

	private static FluidModel.Unbaked createModel(RebornFluid fluid) {
		FluidSettings fluidSettings = fluid.getFluidSettings();
		return new FluidModel.Unbaked(
			new Material(fluidSettings.getStillTexture(), false),
			new Material(fluidSettings.getFlowingTexture(), false),
			null,
			(FluidTintSource) null
		);
	}
}
