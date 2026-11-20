/*
 * Team Reborn Energy, ported to NeoForge for the Tech Reborn NeoForge port.
 * Original: https://github.com/TechReborn/Energy (MIT License, Copyright (c) 2022).
 */

package team.reborn.energy.api;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;
import team.reborn.energy.api.base.SimpleEnergyItem;

/**
 * Helper functions to work with {@link EnergyStorage}s.
 */
public final class EnergyStorageUtil {
	private EnergyStorageUtil() {
	}

	/**
	 * Move energy between two energy storages, and return the amount that was successfully transferred.
	 *
	 * @param from        The source storage. May be null.
	 * @param to          The target storage. May be null.
	 * @param maxAmount   The maximum amount that may be moved.
	 * @param transaction The transaction this transfer is part of,
	 *                    or {@code null} if a transaction should be opened just for this transfer.
	 * @return The amount of energy that was successfully moved.
	 */
	public static long move(@Nullable EnergyStorage from, @Nullable EnergyStorage to, long maxAmount, @Nullable TransactionContext transaction) {
		if (from == null || to == null || maxAmount <= 0) {
			return 0;
		}
		if (!from.supportsExtraction() || !to.supportsInsertion()) {
			return 0;
		}

		long maxExtracted;

		// Simulate extraction first
		try (Transaction extractionTestTransaction = Transaction.open(transaction)) {
			maxExtracted = from.extract(maxAmount, extractionTestTransaction);
		}

		try (Transaction moveTransaction = Transaction.open(transaction)) {
			// Then insert what can be extracted
			long accepted = to.insert(maxExtracted, moveTransaction);

			// Extract what was accepted
			if (from.extract(accepted, moveTransaction) == accepted) {
				moveTransaction.commit();
				return accepted;
			}
		}

		return 0;
	}

	/**
	 * Return true if the stack can hold energy: a {@link SimpleEnergyItem} or an item with a NeoForge energy handler.
	 */
	public static boolean isEnergyStorage(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		if (stack.getItem() instanceof SimpleEnergyItem) {
			return true;
		}
		return ItemAccess.forStack(stack.copy()).getCapability(Capabilities.Energy.ITEM) != null;
	}
}
