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

package reborncore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reborncore.api.ToolManager;
import reborncore.api.items.ArmorRemoveHandler;
import reborncore.common.RebornCoreCommands;
import reborncore.common.RebornCoreConfig;
import reborncore.common.blockentity.MachineBaseBlockEntity;
import reborncore.common.blocks.BlockWrenchEventHandler;
import reborncore.common.chunkloading.ChunkLoaderManager;
import reborncore.common.crafting.RecipeManager;
import reborncore.common.fluid.container.FluidContainerIngredient;
import reborncore.common.misc.ModSounds;
import reborncore.common.misc.RebornCoreTags;
import reborncore.common.misc.world.ChunkEventListeners;
import reborncore.common.multiblock.MultiblockRegistry;
import reborncore.common.network.Packets;
import reborncore.common.powerSystem.PowerAcceptorBlockEntity;
import reborncore.common.screen.ServerPlayerEntityScreenHandlerHelper;
import reborncore.common.util.CalenderUtils;
import reborncore.common.util.GenericWrenchHelper;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.impl.EnergyImpl;

import java.util.Locale;

@Mod(RebornCore.MOD_ID)
public class RebornCore {

	public static final String MOD_ID = "reborncore";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Locale locale = Locale.ROOT;

	public RebornCore(IEventBus modBus) {
		RebornCoreConfig.init();
		CalenderUtils.loadCalender(); // Done early as some features need this

		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("intergrateddynamics:wrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("thermal:wrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("rftoolsbase:smartwrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("redstone_arsenal:flux_wrench"), false));

		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("ad_astra:wrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("ae2:certus_quartz_wrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("ae2:nether_quartz_wrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("bitsandchisels:wrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("create:wrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("indrev:wrench"), false));
		ToolManager.INSTANCE.customToolHandlerList.add(new GenericWrenchHelper(Identifier.parse("modern_industialization:wrench"), false));

		// Registries only accept new entries while NeoForge's register events run
		modBus.addListener(RebornCore::register);
		modBus.addListener(Packets::register);
		modBus.addListener(RebornCore::registerCapabilities);

		BlockWrenchEventHandler.setup();
		RecipeManager.init();

		/*
		This is a generic multiblock tick handler. If you are using this code on your
		own, you will need to register this with the Forge TickRegistry on both the
		client AND server sides. Note that different types of ticks run on different
		parts of the system. CLIENT ticks only run on the client, at the start/end of
		each game loop. SERVER and WORLD ticks only run on the server. WORLDLOAD
		ticks run only on the server, and only when worlds are loaded.
		 */
		NeoForge.EVENT_BUS.addListener((LevelTickEvent.Pre event) -> {
			if (event.getLevel() instanceof ServerLevel world) {
				MultiblockRegistry.tickStart(world);
				ChunkLoaderManager.get(world).onServerWorldTick(world);
			}
		});

		RebornCoreCommands.setup();

		//noinspection ResultOfMethodCallIgnored
		RebornCoreTags.WATER_EXPLOSION_ITEM.toString();

		// UnloadHandler (multiblock parts) is called from MultiblockBlockEntityBase.onChunkUnloaded

		NeoForge.EVENT_BUS.addListener((LevelEvent.Load event) -> {
			if (event.getLevel() instanceof ServerLevel world) {
				ChunkLoaderManager.get(world).onServerWorldLoad(world);
			}
		});

		NeoForge.EVENT_BUS.addListener((LivingEquipmentChangeEvent event) -> {
			ItemStack previousStack = event.getFrom();
			if (event.getEntity() instanceof Player playerEntity
				&& previousStack.getItem() instanceof ArmorRemoveHandler armorRemoveHandler
				&& !ItemStack.isSameItem(previousStack, event.getTo())) {
				armorRemoveHandler.onRemoved(playerEntity);
			}
		});

		EnergyStorage.SIDED.registerFallback((world, pos, state, be, direction) -> {
			if (be instanceof PowerAcceptorBlockEntity powerAcceptor) {
				return powerAcceptor.getSideEnergyStorage(direction);
			}
			return null;
		});

		//noinspection ResultOfMethodCallIgnored
		ServerPlayerEntityScreenHandlerHelper.class.getName();

		ChunkEventListeners.init();
	}

	private static void register(RegisterEvent event) {
		if (event.getRegistryKey().equals(Registries.SOUND_EVENT)) {
			ModSounds.setup();
		} else if (event.getRegistryKey().equals(Registries.TICKET_TYPE)) {
			ChunkLoaderManager.register();
		}
		EnergyImpl.register(event);
		event.register(NeoForgeRegistries.Keys.INGREDIENT_TYPES, FluidContainerIngredient.ID, () -> FluidContainerIngredient.TYPE);
	}

	@SuppressWarnings("unchecked")
	private static void registerCapabilities(RegisterCapabilitiesEvent event) {
		for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
			// Machines expose their tank on every side (a Fabric fallback provider upstream)
			event.registerBlockEntity(Capabilities.Fluid.BLOCK, (BlockEntityType<BlockEntity>) type, (blockEntity, direction) -> {
				if (blockEntity instanceof MachineBaseBlockEntity machineBase) {
					return machineBase.getTank();
				}
				return null;
			});
			// And their inventory, with the container's side rules (Fabric wraps every container automatically)
			event.registerBlockEntity(Capabilities.Item.BLOCK, (BlockEntityType<BlockEntity>) type, (blockEntity, direction) -> {
				if (blockEntity instanceof MachineBaseBlockEntity machineBase) {
					return machineBase.getItemHandler(direction);
				}
				return null;
			});
		}

		EnergyImpl.registerCapabilities(event);
	}

	public static Dist getSide() {
		return FMLEnvironment.getDist();
	}
}
