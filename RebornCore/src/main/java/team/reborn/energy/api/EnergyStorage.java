/*
 * Team Reborn Energy, ported to NeoForge for the Tech Reborn NeoForge port.
 * Original: https://github.com/TechReborn/Energy (MIT License, Copyright (c) 2022).
 */

package team.reborn.energy.api;

import net.minecraft.core.component.DataComponentType;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import team.reborn.energy.impl.EmptyEnergyStorage;
import team.reborn.energy.impl.EnergyImpl;
import team.reborn.energy.impl.EnergyStorageView;
import team.reborn.energy.impl.EnergyHandlerView;

/**
 * An object that can store energy, Team Reborn Energy's API on NeoForge.
 *
 * <p>Energy storages are exposed to other mods as NeoForge {@link EnergyHandler}s
 * ({@code Capabilities.Energy.BLOCK} and {@code Capabilities.Energy.ITEM}), one unit of energy being one NeoForge unit.
 * NeoForge's handlers move at most {@link Integer#MAX_VALUE} per call, so larger amounts are clamped at that boundary.
 */
public interface EnergyStorage {
	/**
	 * Sided block access to energy storages: NeoForge's {@code Capabilities.Energy.BLOCK}.
	 */
	EnergyImpl.BlockLookup SIDED = EnergyImpl.BLOCK_LOOKUP;

	/**
	 * Item access to energy storages: NeoForge's {@code Capabilities.Energy.ITEM}.
	 */
	EnergyImpl.ItemLookup ITEM = EnergyImpl.ITEM_LOOKUP;

	/**
	 * An empty energy storage.
	 */
	EnergyStorage EMPTY = EmptyEnergyStorage.EMPTY;

	/**
	 * The energy stored in an item using {@link team.reborn.energy.api.base.SimpleEnergyItem}.
	 * Registered by Reborn Core as {@code reborncore:energy}.
	 */
	DataComponentType<Long> ENERGY_COMPONENT = EnergyImpl.ENERGY_COMPONENT;

	/**
	 * Wraps a NeoForge energy handler, or returns the storage a handler was made from.
	 */
	static EnergyStorage of(EnergyHandler handler) {
		if (handler instanceof EnergyHandlerView view) {
			return view.storage();
		}
		return new EnergyStorageView(handler);
	}

	/**
	 * Wraps this storage as a NeoForge energy handler, or returns the handler it was made from.
	 */
	static EnergyHandler asHandler(EnergyStorage storage) {
		if (storage instanceof EnergyStorageView view) {
			return view.handler();
		}
		return new EnergyHandlerView(storage);
	}

	/**
	 * Return false if calling {@link #insert} will absolutely always return 0, or true otherwise or in doubt.
	 */
	default boolean supportsInsertion() {
		return true;
	}

	/**
	 * Try to insert up to some amount of energy into this storage.
	 *
	 * @return A nonnegative integer not greater than maxAmount: the amount that was inserted.
	 */
	long insert(long maxAmount, TransactionContext transaction);

	/**
	 * Return false if calling {@link #extract} will absolutely always return 0, or true otherwise or in doubt.
	 */
	default boolean supportsExtraction() {
		return true;
	}

	/**
	 * Try to extract up to some amount of energy from this storage.
	 *
	 * @return A nonnegative integer not greater than maxAmount: the amount that was extracted.
	 */
	long extract(long maxAmount, TransactionContext transaction);

	/**
	 * Return the current amount of energy that is stored.
	 */
	long getAmount();

	/**
	 * Return the maximum amount of energy that could be stored.
	 */
	long getCapacity();
}
