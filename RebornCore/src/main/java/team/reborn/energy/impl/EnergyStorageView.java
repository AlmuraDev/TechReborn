/*
 * Team Reborn Energy, ported to NeoForge for the Tech Reborn NeoForge port.
 */

package team.reborn.energy.impl;

import com.google.common.primitives.Ints;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import team.reborn.energy.api.EnergyStorage;

/**
 * Another mod's NeoForge energy handler, seen as an {@link EnergyStorage}. Moves at most {@link Integer#MAX_VALUE} per call.
 */
public record EnergyStorageView(EnergyHandler handler) implements EnergyStorage {
	@Override
	public long insert(long maxAmount, TransactionContext transaction) {
		EnergyPreconditions.checkNonNegative(maxAmount);
		return handler.insert(Ints.saturatedCast(maxAmount), transaction);
	}

	@Override
	public long extract(long maxAmount, TransactionContext transaction) {
		EnergyPreconditions.checkNonNegative(maxAmount);
		return handler.extract(Ints.saturatedCast(maxAmount), transaction);
	}

	@Override
	public long getAmount() {
		return handler.getAmountAsLong();
	}

	@Override
	public long getCapacity() {
		return handler.getCapacityAsLong();
	}
}
