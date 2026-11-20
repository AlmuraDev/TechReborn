/*
 * Team Reborn Energy, ported to NeoForge for the Tech Reborn NeoForge port.
 * Original: https://github.com/TechReborn/Energy (MIT License, Copyright (c) 2022).
 */

package team.reborn.energy.impl;

import net.minecraft.world.item.Item;

import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyItem;

/**
 * Energy stored in an item's {@link EnergyStorage#ENERGY_COMPONENT}, through an {@link ItemAccess}.
 * Stacks are supported: energy is spread evenly over the items.
 */
public class SimpleItemEnergyStorageImpl implements EnergyStorage {
	public static EnergyStorage createSimpleStorage(ItemAccess access, long capacity, long maxInsert, long maxExtract) {
		EnergyPreconditions.checkNonNegative(capacity);
		EnergyPreconditions.checkNonNegative(maxInsert);
		EnergyPreconditions.checkNonNegative(maxExtract);

		return new SimpleItemEnergyStorageImpl(access, capacity, maxInsert, maxExtract);
	}

	private final ItemAccess access;
	// The item when the storage was made: a different item has no energy here
	private final Item validItem;
	private final long capacity;
	private final long maxInsert, maxExtract;

	private SimpleItemEnergyStorageImpl(ItemAccess access, long capacity, long maxInsert, long maxExtract) {
		this.access = access;
		this.validItem = access.getResource().getItem();
		this.capacity = capacity;
		this.maxInsert = maxInsert;
		this.maxExtract = maxExtract;
	}

	private long getAmountFrom(ItemResource resource) {
		return resource.is(validItem) ? SimpleEnergyItem.getStoredEnergyUnchecked(resource) : 0;
	}

	/**
	 * Try to set the energy of the stack to {@code energyAmountPerCount}, return true if successful.
	 */
	private boolean trySetEnergy(ItemResource current, long energyAmountPerCount, int count, TransactionContext transaction) {
		ItemResource newResource = energyAmountPerCount == 0
			? current.without(EnergyStorage.ENERGY_COMPONENT)
			: current.with(EnergyStorage.ENERGY_COMPONENT, energyAmountPerCount);
		return access.exchange(newResource, count, transaction) == count;
	}

	@Override
	public boolean supportsInsertion() {
		return maxInsert > 0;
	}

	@Override
	public long insert(long maxAmount, TransactionContext transaction) {
		EnergyPreconditions.checkNonNegative(maxAmount);

		int count = access.getAmount();
		ItemResource current = access.getResource();
		if (count == 0 || !current.is(validItem)) {
			return 0;
		}

		long maxAmountPerCount = maxAmount / count;
		long currentAmountPerCount = getAmountFrom(current);
		long insertedPerCount = Math.min(maxInsert, Math.min(maxAmountPerCount, capacity - currentAmountPerCount));

		if (insertedPerCount > 0) {
			if (trySetEnergy(current, currentAmountPerCount + insertedPerCount, count, transaction)) {
				return insertedPerCount * count;
			}
		}

		return 0;
	}

	@Override
	public boolean supportsExtraction() {
		return maxExtract > 0;
	}

	@Override
	public long extract(long maxAmount, TransactionContext transaction) {
		EnergyPreconditions.checkNonNegative(maxAmount);

		int count = access.getAmount();
		ItemResource current = access.getResource();
		if (count == 0 || !current.is(validItem)) {
			return 0;
		}

		long maxAmountPerCount = maxAmount / count;
		long currentAmountPerCount = getAmountFrom(current);
		long extractedPerCount = Math.min(maxExtract, Math.min(maxAmountPerCount, currentAmountPerCount));

		if (extractedPerCount > 0) {
			if (trySetEnergy(current, currentAmountPerCount - extractedPerCount, count, transaction)) {
				return extractedPerCount * count;
			}
		}

		return 0;
	}

	@Override
	public long getAmount() {
		return access.getAmount() * getAmountFrom(access.getResource());
	}

	@Override
	public long getCapacity() {
		return access.getResource().is(validItem) ? access.getAmount() * capacity : 0;
	}
}
