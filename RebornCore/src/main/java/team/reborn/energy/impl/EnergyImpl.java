/*
 * Team Reborn Energy, ported to NeoForge for the Tech Reborn NeoForge port.
 * Original: https://github.com/TechReborn/Energy (MIT License, Copyright (c) 2022).
 */

package team.reborn.energy.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import org.jspecify.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyItem;

/**
 * Connects Team Reborn Energy to NeoForge: the energy data component and the energy capabilities.
 * Reborn Core calls {@link #register} and {@link #registerCapabilities} from its mod event bus listeners.
 */
public final class EnergyImpl {
	public static final Identifier ENERGY_COMPONENT_ID = Identifier.fromNamespaceAndPath("reborncore", "energy");

	public static final DataComponentType<Long> ENERGY_COMPONENT = DataComponentType.<Long>builder()
		.persistent(Codec.LONG)
		.networkSynchronized(ByteBufCodecs.VAR_LONG)
		.build();

	public static final BlockLookup BLOCK_LOOKUP = new BlockLookup();
	public static final ItemLookup ITEM_LOOKUP = new ItemLookup();

	private EnergyImpl() {
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.DATA_COMPONENT_TYPE, ENERGY_COMPONENT_ID, () -> ENERGY_COMPONENT);
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		BLOCK_LOOKUP.registerCapabilities(event);

		for (Item item : BuiltInRegistries.ITEM) {
			if (item instanceof SimpleEnergyItem energyItem) {
				event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> EnergyStorage.asHandler(SimpleEnergyItem.createStorage(
					access,
					energyItem.getEnergyCapacity(stack),
					energyItem.getEnergyMaxInput(stack),
					energyItem.getEnergyMaxOutput(stack)
				)), item);
			}
		}
	}

	/**
	 * Finds the energy storage of a block entity on a side, when it has no provider of its own.
	 */
	@FunctionalInterface
	public interface BlockEntityFallback {
		@Nullable EnergyStorage find(Level level, BlockPos pos, BlockState state, BlockEntity blockEntity, @Nullable Direction direction);
	}

	/**
	 * Sided block access to energy, through NeoForge's {@code Capabilities.Energy.BLOCK}.
	 */
	public static final class BlockLookup {
		private final List<Registration<?>> registrations = new ArrayList<>();
		private final List<BlockEntityFallback> fallbacks = new ArrayList<>();
		private boolean registered = false;

		private BlockLookup() {
		}

		public @Nullable EnergyStorage find(Level level, BlockPos pos, @Nullable Direction direction) {
			EnergyHandler handler = level.getCapability(Capabilities.Energy.BLOCK, pos, direction);
			return handler == null ? null : EnergyStorage.of(handler);
		}

		/**
		 * Registers the energy storage of a block entity type. Must be called before NeoForge's capabilities are registered.
		 */
		public <BE extends BlockEntity> void registerForBlockEntity(BiFunction<? super BE, @Nullable Direction, @Nullable EnergyStorage> provider, BlockEntityType<BE> type) {
			checkNotRegistered();
			registrations.add(new Registration<>(type, provider));
		}

		/**
		 * Registers a provider that is asked for every block entity type, after their own providers.
		 */
		public void registerFallback(BlockEntityFallback fallback) {
			checkNotRegistered();
			fallbacks.add(fallback);
		}

		private void checkNotRegistered() {
			if (registered) {
				throw new IllegalStateException("Energy capabilities are already registered");
			}
		}

		private void registerCapabilities(RegisterCapabilitiesEvent event) {
			registered = true;

			for (Registration<?> registration : registrations) {
				registration.register(event);
			}

			if (!fallbacks.isEmpty()) {
				for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
					event.registerBlockEntity(Capabilities.Energy.BLOCK, type, (blockEntity, side) -> {
						Level level = blockEntity.getLevel();
						if (level == null) {
							return null;
						}
						for (BlockEntityFallback fallback : fallbacks) {
							EnergyStorage storage = fallback.find(level, blockEntity.getBlockPos(), blockEntity.getBlockState(), blockEntity, side);
							if (storage != null) {
								return EnergyStorage.asHandler(storage);
							}
						}
						return null;
					});
				}
			}
		}

		private record Registration<BE extends BlockEntity>(BlockEntityType<BE> type, BiFunction<? super BE, @Nullable Direction, @Nullable EnergyStorage> provider) {
			private void register(RegisterCapabilitiesEvent event) {
				event.registerBlockEntity(Capabilities.Energy.BLOCK, type, (blockEntity, side) -> {
					EnergyStorage storage = provider.apply(blockEntity, side);
					return storage == null ? null : EnergyStorage.asHandler(storage);
				});
			}
		}
	}

	/**
	 * Item access to energy, through NeoForge's {@code Capabilities.Energy.ITEM}.
	 */
	public static final class ItemLookup {
		private ItemLookup() {
		}

		public @Nullable EnergyStorage find(ItemAccess access) {
			if (access.getResource().isEmpty()) {
				return null;
			}
			EnergyHandler handler = access.getCapability(Capabilities.Energy.ITEM);
			return handler == null ? null : EnergyStorage.of(handler);
		}
	}
}
