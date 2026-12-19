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

package reborncore.common.fluid;

import java.util.function.Supplier;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * A Reborn Core fluid. Since 26.4 one fluid holds both the source and the flowing states (26.3 had a still and a
 * flowing fluid, see {@link RebornFluidManager} for the old flowing id), and its name, bucket and sounds come from its
 * {@link Fluid.Properties}.
 */
public abstract class RebornFluid extends BaseFlowingFluid {

	private final FluidSettings fluidSettings;

	public RebornFluid(FluidSettings fluidSettings, Fluid.Properties properties, Supplier<RebornFluidBlock> fluidBlockSupplier) {
		super(properties, fluidBlockSupplier);
		this.fluidSettings = fluidSettings;
	}

	public FluidSettings getFluidSettings() {
		return fluidSettings;
	}

	@Override
	public int getTickDelay(LevelReader world) {
		return 10;
	}
}
