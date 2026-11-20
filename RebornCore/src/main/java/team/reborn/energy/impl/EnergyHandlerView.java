/*
 * Team Reborn Energy, ported to NeoForge for the Tech Reborn NeoForge port.
 */

package team.reborn.energy.impl;

import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import team.reborn.energy.api.EnergyStorage;

/**
 * An {@link EnergyStorage} exposed as a NeoForge energy handler, for other mods and NeoForge's capabilities.
 */
public record EnergyHandlerView(EnergyStorage storage) implements EnergyHandler {
	@Override
	public long getAmountAsLong() {
		return storage.getAmount();
	}

	@Override
	public long getCapacityAsLong() {
		return storage.getCapacity();
	}

	@Override
	public int insert(int amount, TransactionContext transaction) {
		TransferPreconditions.checkNonNegative(amount);
		if (amount == 0 || !storage.supportsInsertion()) {
			return 0;
		}
		return (int) storage.insert(amount, transaction);
	}

	@Override
	public int extract(int amount, TransactionContext transaction) {
		TransferPreconditions.checkNonNegative(amount);
		if (amount == 0 || !storage.supportsExtraction()) {
			return 0;
		}
		return (int) storage.extract(amount, transaction);
	}
}
