/*
 * Team Reborn Energy, ported to NeoForge for the Tech Reborn NeoForge port.
 */

package team.reborn.energy.impl;

/**
 * Argument checks for long energy amounts (NeoForge's TransferPreconditions only take ints).
 */
public final class EnergyPreconditions {
	private EnergyPreconditions() {
	}

	public static void checkNonNegative(long value) {
		if (value < 0) {
			throw new IllegalArgumentException("Expected a non-negative value, got " + value);
		}
	}
}
