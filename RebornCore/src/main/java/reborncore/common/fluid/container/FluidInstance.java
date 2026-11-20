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
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import reborncore.common.fluid.FluidValue;

/**
 * A fluid and an amount in droplets. The resource is a NeoForge {@link FluidResource} (Fabric's FluidVariant upstream).
 */
public record FluidInstance(FluidResource resource, FluidValue amount) {
	/**
	 * Fabric's FluidVariant JSON ({"fluid": id, "components": {...}}), so upstream's recipes and saved tanks still load.
	 */
	public static final Codec<FluidResource> RESOURCE_CODEC = RecordCodecBuilder.create(instance -> instance.group(
		BuiltInRegistries.FLUID.holderByNameCodec().fieldOf("fluid").forGetter(FluidResource::typeHolder),
		DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(FluidResource::getComponentsPatch)
	).apply(instance, FluidResource::of));

	public static final FluidInstance EMPTY = new FluidInstance(Fluids.EMPTY, FluidValue.EMPTY);

	public static final Codec<FluidInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		RESOURCE_CODEC.fieldOf("fluid").forGetter(FluidInstance::resource),
		FluidValue.CODEC.fieldOf("amount").forGetter(FluidInstance::getAmount)
	).apply(instance, FluidInstance::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, FluidInstance> PACKET_CODEC = StreamCodec.composite(
		FluidResource.STREAM_CODEC, FluidInstance::resource,
		FluidValue.PACKET_CODEC, FluidInstance::getAmount,
		FluidInstance::new
	);

	public FluidInstance(Fluid fluid) {
		this(FluidResource.of(fluid), FluidValue.EMPTY);
	}

	public FluidInstance(Fluid fluid, FluidValue fluidValue) {
		this(FluidResource.of(fluid), fluidValue);
	}

	public FluidInstance() {
		this(Fluids.EMPTY);
	}

	/**
	 * @return The fluid, or {@link FluidResource#EMPTY} when there is no fluid or no amount.
	 */
	public FluidResource resource() {
		if (isEmpty()) return FluidResource.EMPTY;
		return resource;
	}

	public Fluid fluid() {
		return resource.getFluid();
	}

	public FluidValue getAmount() {
		return amount;
	}

	public FluidInstance withFluid(Fluid fluid) {
		return new FluidInstance(fluid, this.amount);
	}

	public FluidInstance withAmount(FluidValue amount) {
		return new FluidInstance(this.resource, amount);
	}

	public FluidInstance subtractAmount(FluidValue amount) {
		return new FluidInstance(this.resource, this.amount.subtract(amount));
	}

	public FluidInstance addAmount(FluidValue amount) {
		return new FluidInstance(this.resource, this.amount.add(amount));
	}

	public boolean isEmpty() {
		return isEmptyFluid() || this.getAmount().isEmpty();
	}

	public boolean isEmptyFluid() {
		return this.fluid() == Fluids.EMPTY;
	}
}
