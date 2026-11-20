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

package reborncore.common.util;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.NonNull;
import reborncore.common.fluid.FluidValue;
import reborncore.common.fluid.container.FluidInstance;
import reborncore.common.screen.Syncable;
import reborncore.common.screen.builder.SyncedObjectTypes;

import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * A machine's fluid tank. It counts droplets ({@link FluidValue}); as a NeoForge fluid handler (one index) it moves
 * whole millibuckets.
 */
public class Tank extends SnapshotJournal<FluidInstance> implements Syncable, ResourceHandler<FluidResource> {
	private final String name;
	private FluidInstance fluidInstance = new FluidInstance();
	private final FluidValue capacity;

	public Tank(String name, FluidValue capacity) {
		super();
		this.name = name;
		this.capacity = capacity;
	}

	@NonNull
	public FluidInstance getFluidInstance() {
		return fluidInstance;
	}

	@NonNull
	public Fluid getFluid() {
		return getFluidInstance().fluid();
	}

	public FluidValue getFluidValueCapacity() {
		return capacity;
	}

	public FluidValue getFreeSpace() {
		return getFluidValueCapacity().subtract(getFluidAmount());
	}

	public boolean canFit(Fluid fluid, FluidValue amount) {
		return (isEmpty() || getFluid() == fluid) && getFreeSpace().equalOrMoreThan(amount);
	}

	public boolean isEmpty() {
		return getFluidInstance().isEmpty();
	}

	public boolean isFull() {
		return !getFluidInstance().isEmpty() && getFluidInstance().getAmount().equalOrMoreThan(getFluidValueCapacity());
	}

	public final void write(ValueOutput view) {
		view.store(name, FluidInstance.CODEC, fluidInstance);
	}

	public void setFluidAmount(FluidValue amount) {
		if (!fluidInstance.isEmptyFluid()) {
			modifyFluid(fluidInstance -> fluidInstance.withAmount(amount));
		}
	}

	public final void read(ValueInput view) {
		view.read(name, FluidInstance.CODEC).ifPresent(fluid -> {
			// allow reading empty tanks
			setFluid(Fluids.EMPTY);
			fluidInstance = fluid;
		});
	}

	public void setFluid(Fluid f) {
		modifyFluid(fluidInstance -> fluidInstance.withFluid(f));
	}

	@Override
	public void configureSync(Context context) {
		context.sync(SyncedObjectTypes.FLUID_INSTANCE, this::getFluidInstance, this::setFluidInstance);
	}

	public FluidValue getFluidAmount() {
		return getFluidInstance().getAmount();
	}

	public void modifyFluid(UnaryOperator<FluidInstance> operator) {
		setFluidInstance(operator.apply(fluidInstance));
	}

	public void setFluidInstance(FluidInstance fluidInstance) {
		this.fluidInstance = fluidInstance;
	}

	@Override
	public int size() {
		return 1;
	}

	@Override
	public FluidResource getResource(int index) {
		Objects.checkIndex(index, 1);
		return getAmountAsLong(index) == 0 ? FluidResource.EMPTY : fluidInstance.resource();
	}

	@Override
	public long getAmountAsLong(int index) {
		Objects.checkIndex(index, 1);
		return fluidInstance.resource().isEmpty() ? 0 : fluidInstance.getAmount().toMillibuckets();
	}

	@Override
	public long getCapacityAsLong(int index, FluidResource resource) {
		Objects.checkIndex(index, 1);
		return capacity.toMillibuckets();
	}

	@Override
	public boolean isValid(int index, FluidResource resource) {
		Objects.checkIndex(index, 1);
		return true;
	}

	@Override
	public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
		Objects.checkIndex(index, 1);
		TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
		FluidResource currentResource = fluidInstance.resource();

		if (currentResource.equals(resource) || currentResource.isEmpty()) {
			long space = getFluidValueCapacity().getRawValue() - (currentResource.isEmpty() ? 0 : getFluidAmount().getRawValue());
			int inserted = (int) Math.min(amount, Math.max(0, space) / FluidValue.DROPLETS_PER_MILLIBUCKET);

			if (inserted > 0) {
				updateSnapshots(transaction);

				FluidValue current = currentResource.isEmpty() ? FluidValue.EMPTY : getFluidAmount();
				setFluidInstance(new FluidInstance(resource, current.add(FluidValue.fromMillibuckets(inserted))));
			}

			return inserted;
		}

		return 0;
	}

	@Override
	public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
		Objects.checkIndex(index, 1);
		TransferPreconditions.checkNonEmptyNonNegative(resource, amount);

		if (resource.equals(fluidInstance.resource())) {
			int extracted = (int) Math.min(amount, getFluidAmount().getRawValue() / FluidValue.DROPLETS_PER_MILLIBUCKET);

			if (extracted > 0) {
				updateSnapshots(transaction);

				modifyFluid(fluidInstance -> fluidInstance.subtractAmount(FluidValue.fromMillibuckets(extracted)));
			}

			return extracted;
		}

		return 0;
	}

	@Override
	protected FluidInstance createSnapshot() {
		return fluidInstance;
	}

	@Override
	protected void revertToSnapshot(FluidInstance snapshot) {
		setFluidInstance(snapshot);
	}
}
