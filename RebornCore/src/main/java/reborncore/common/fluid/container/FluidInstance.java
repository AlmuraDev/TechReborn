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

package reborncore.common.fluid.container;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import reborncore.common.fluid.FluidValue;

/**
 * A fluid (with data components) and an amount in droplets. The NeoForge {@link FluidResource} (Fabric's FluidVariant
 * upstream) is only made when asked for: NeoForge can't make one while recipes load, before data components are bound.
 */
public record FluidInstance(Fluid fluid, DataComponentPatch components, FluidValue amount) {
	/**
	 * Fabric's FluidVariant JSON ({"fluid": id, "components": {...}}), so upstream's recipes and saved tanks still load.
	 */
	private record Variant(Fluid fluid, DataComponentPatch components) {
		private static final Codec<Variant> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(Variant::fluid),
			DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(Variant::components)
		).apply(instance, Variant::new));
	}

	public static final FluidInstance EMPTY = new FluidInstance(Fluids.EMPTY, FluidValue.EMPTY);

	public static final Codec<FluidInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Variant.CODEC.fieldOf("fluid").forGetter(fluidInstance -> new Variant(fluidInstance.fluid, fluidInstance.components)),
		FluidValue.CODEC.fieldOf("amount").forGetter(FluidInstance::getAmount)
	).apply(instance, (variant, amount) -> new FluidInstance(variant.fluid(), variant.components(), amount)));
	public static final StreamCodec<RegistryFriendlyByteBuf, FluidInstance> PACKET_CODEC = StreamCodec.composite(
		ByteBufCodecs.registry(Registries.FLUID), FluidInstance::fluid,
		DataComponentPatch.STREAM_CODEC, FluidInstance::components,
		FluidValue.PACKET_CODEC, FluidInstance::getAmount,
		FluidInstance::new
	);

	public FluidInstance(FluidResource resource, FluidValue amount) {
		this(resource.getFluid(), resource.getComponentsPatch(), amount);
	}

	public FluidInstance(Fluid fluid) {
		this(fluid, FluidValue.EMPTY);
	}

	public FluidInstance(Fluid fluid, FluidValue fluidValue) {
		this(fluid, DataComponentPatch.EMPTY, fluidValue);
	}

	public FluidInstance() {
		this(Fluids.EMPTY);
	}

	/**
	 * @return The fluid, or {@link FluidResource#EMPTY} when there is no fluid or no amount.
	 */
	public FluidResource resource() {
		if (isEmpty()) return FluidResource.EMPTY;
		return FluidResource.of(fluid, components);
	}

	public FluidValue getAmount() {
		return amount;
	}

	public FluidInstance withFluid(Fluid fluid) {
		return new FluidInstance(fluid, this.amount);
	}

	public FluidInstance withAmount(FluidValue amount) {
		return new FluidInstance(this.fluid, this.components, amount);
	}

	public FluidInstance subtractAmount(FluidValue amount) {
		return new FluidInstance(this.fluid, this.components, this.amount.subtract(amount));
	}

	public FluidInstance addAmount(FluidValue amount) {
		return new FluidInstance(this.fluid, this.components, this.amount.add(amount));
	}

	public boolean isEmpty() {
		return isEmptyFluid() || this.getAmount().isEmpty();
	}

	public boolean isEmptyFluid() {
		return this.fluid == Fluids.EMPTY;
	}
}
