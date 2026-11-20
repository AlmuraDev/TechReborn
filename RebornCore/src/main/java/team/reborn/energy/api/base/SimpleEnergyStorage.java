/*
 * Team Reborn Energy, ported to NeoForge for the Tech Reborn NeoForge port.
 * Original: https://github.com/TechReborn/Energy (MIT License, Copyright (c) 2022).
 */

package team.reborn.energy.api.base;

import team.reborn.energy.impl.EnergyPreconditions;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import team.reborn.energy.api.EnergyStorage;

/**
 * A base energy storage implementation with fixed capacity, and per-operation insertion and extraction limits.
 * {@link #onFinalCommit()} can be overridden to be notified of changes, for example to mark a block entity dirty.
 */
public class SimpleEnergyStorage extends SnapshotJournal<Long> implements EnergyStorage {
	public long amount = 0;
	public final long capacity;
	public final long maxInsert, maxExtract;

	public SimpleEnergyStorage(long capacity, long maxInsert, long maxExtract) {
		EnergyPreconditions.checkNonNegative(capacity);
		EnergyPreconditions.checkNonNegative(maxInsert);
		EnergyPreconditions.checkNonNegative(maxExtract);

		this.capacity = capacity;
		this.maxInsert = maxInsert;
		this.maxExtract = maxExtract;
	}

	@Override
	protected Long createSnapshot() {
		return amount;
	}

	@Override
	protected void revertToSnapshot(Long snapshot) {
		amount = snapshot;
	}

	@Override
	protected void onRootCommit(Long originalState) {
		onFinalCommit();
	}

	/**
	 * Called after a change to this storage was committed.
	 */
	protected void onFinalCommit() {
	}

	@Override
	public boolean supportsInsertion() {
		return maxInsert > 0;
	}

	@Override
	public long insert(long maxAmount, TransactionContext transaction) {
		EnergyPreconditions.checkNonNegative(maxAmount);

		long inserted = Math.min(maxInsert, Math.min(maxAmount, capacity - amount));

		if (inserted > 0) {
			updateSnapshots(transaction);
			amount += inserted;
			return inserted;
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

		long extracted = Math.min(maxExtract, Math.min(maxAmount, amount));

		if (extracted > 0) {
			updateSnapshots(transaction);
			amount -= extracted;
			return extracted;
		}

		return 0;
	}

	@Override
	public long getAmount() {
		return amount;
	}

	@Override
	public long getCapacity() {
		return capacity;
	}
}
