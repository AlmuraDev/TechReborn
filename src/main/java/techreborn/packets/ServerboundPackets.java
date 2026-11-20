/*
 * This file is part of TechReborn, licensed under the MIT License (MIT).
 *
 * Copyright (c) 2020 TechReborn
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

package techreborn.packets;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import reborncore.common.blockentity.MachineBaseBlockEntity;
import techreborn.blockentity.GuiType;
import techreborn.blockentity.machine.tier1.ElevatorBlockEntity;
import techreborn.component.TRDataComponentTypes;
import techreborn.config.TechRebornConfig;
import techreborn.init.TRBlockEntities;
import techreborn.init.TRContent;
import techreborn.packets.serverbound.AESUConfigPayload;
import techreborn.packets.serverbound.AutoCraftingLockPayload;
import techreborn.packets.serverbound.ChunkloaderPayload;
import techreborn.packets.serverbound.DetectorRadiusPayload;
import techreborn.packets.serverbound.ExperiencePayload;
import techreborn.packets.serverbound.FusionControlSizePayload;
import techreborn.packets.serverbound.JumpPayload;
import techreborn.packets.serverbound.LaunchSpeedPayload;
import techreborn.packets.serverbound.PumpDepthPayload;
import techreborn.packets.serverbound.PumpRangePayload;
import techreborn.packets.serverbound.QuantumSuitSprintPayload;
import techreborn.packets.serverbound.RefundPayload;
import techreborn.packets.serverbound.RollingMachineLockPayload;
import techreborn.packets.serverbound.StorageUnitLockPayload;
import techreborn.packets.serverbound.SuitNightVisionPayload;

public class ServerboundPackets {
	public static void register(PayloadRegistrar registrar) {
		registrar.playToServer(AESUConfigPayload.ID, AESUConfigPayload.CODEC, (payload, context) -> {
			var aesu = GuiType.AESU.getBlockEntity(context, payload, TRBlockEntities.ADJUSTABLE_SU);
			aesu.handleGuiInputFromClient(payload.buttonID(), payload.shift(), payload.ctrl());
		});


		registrar.playToServer(AutoCraftingLockPayload.ID, AutoCraftingLockPayload.CODEC, (payload, context) -> {
			var autoCraftingTable = GuiType.AUTO_CRAFTING_TABLE.getBlockEntity(context, payload, TRBlockEntities.AUTO_CRAFTING_TABLE);
			autoCraftingTable.locked = payload.locked();
		});

		registrar.playToServer(RollingMachineLockPayload.ID, RollingMachineLockPayload.CODEC, (payload, context) -> {
			var rollingMachine = GuiType.ROLLING_MACHINE.getBlockEntity(context, payload, TRBlockEntities.ROLLING_MACHINE);
			rollingMachine.locked = payload.locked();
		});

		registrar.playToServer(StorageUnitLockPayload.ID, StorageUnitLockPayload.CODEC, (payload, context) -> {
			var storageUnit = GuiType.STORAGE_UNIT.getBlockEntity(context, payload, TRBlockEntities.STORAGE_UNIT);
			storageUnit.setLocked(payload.locked());
		});

		registrar.playToServer(FusionControlSizePayload.ID, FusionControlSizePayload.CODEC, (payload, context) -> {
			var fusionControlComputer = GuiType.FUSION_CONTROLLER.getBlockEntity(context, payload, TRBlockEntities.FUSION_CONTROL_COMPUTER);
			fusionControlComputer.changeSize(payload.sizeDelta());
		});

		registrar.playToServer(RefundPayload.ID, RefundPayload.CODEC, (payload, context) -> {
			if (!TechRebornConfig.allowManualRefund.get()) {
				return;
			}
			Inventory inventory = player(context).getInventory();
			for (int i=0; i < inventory.getContainerSize(); i++){
				ItemStack stack = inventory.getItem(i);
				if (stack.getItem() == TRContent.MANUAL) {
					inventory.removeItemNoUpdate(i);
					inventory.add(new ItemStack(Items.BOOK));
					inventory.add(TRContent.Ingots.REFINED_IRON.getStack());
					return;
				}
			}
		});

		registrar.playToServer(ChunkloaderPayload.ID, ChunkloaderPayload.CODEC, (payload, context) -> {
			var chunkLoader = GuiType.CHUNK_LOADER.getBlockEntity(context, payload, TRBlockEntities.CHUNK_LOADER);
			chunkLoader.handleGuiInputFromClient(payload.buttonID(), payload.sync() ? player(context) : null);
		});

		registrar.playToServer(ExperiencePayload.ID, ExperiencePayload.CODEC, (payload, context) -> {
			var ironFurnace = GuiType.IRON_FURNACE.getBlockEntity(context, payload, TRBlockEntities.IRON_FURNACE);
			ironFurnace.handleGuiInputFromClient(player(context));
		});

		registrar.playToServer(DetectorRadiusPayload.ID, DetectorRadiusPayload.CODEC, (payload, context) -> {
			var playerDetector = GuiType.PLAYER_DETECTOR.getBlockEntity(context, payload, TRBlockEntities.PLAYER_DETECTOR);
			playerDetector.handleGuiInputFromClient(payload.buttonAmount());
		});

		registrar.playToServer(LaunchSpeedPayload.ID, LaunchSpeedPayload.CODEC, (payload, context) -> {
			var launchpad = GuiType.LAUNCHPAD.getBlockEntity(context, payload, TRBlockEntities.LAUNCHPAD);
			launchpad.handleGuiInputFromClient(payload.buttonAmount());
		});

		registrar.playToServer(PumpDepthPayload.ID, PumpDepthPayload.CODEC, (payload, context) -> {
			var pump = GuiType.PUMP.getBlockEntity(context, payload, TRBlockEntities.PUMP);
			pump.handleDepthGuiInputFromClient(payload.buttonAmount());
		});

		registrar.playToServer(PumpRangePayload.ID, PumpRangePayload.CODEC, (payload, context) -> {
			var pump = GuiType.PUMP.getBlockEntity(context, payload, TRBlockEntities.PUMP);
			pump.handleRangeGuiInputFromClient(payload.buttonAmount());
		});

		registrar.playToServer(JumpPayload.ID, JumpPayload.CODEC, (payload, context) -> {
			MachineBaseBlockEntity legacyMachineBase = (MachineBaseBlockEntity) player(context).level().getBlockEntity(payload.pos().below());
			if (legacyMachineBase instanceof ElevatorBlockEntity) {
				((ElevatorBlockEntity) legacyMachineBase).teleportUp(player(context));
			}
		});

		registrar.playToServer(SuitNightVisionPayload.ID, SuitNightVisionPayload.CODEC, (payload, context) -> {
			for (EquipmentSlot equipmentSlot : EquipmentSlotGroup.ARMOR) {
				ItemStack itemStack = player(context).getItemBySlot(equipmentSlot);
				if (itemStack.is(TRContent.NANO_HELMET) || itemStack.is(TRContent.QUANTUM_HELMET)) {
					itemStack.set(TRDataComponentTypes.IS_ACTIVE, !itemStack.getOrDefault(TRDataComponentTypes.IS_ACTIVE, false));
					break;
				}
			}
		});

		registrar.playToServer(QuantumSuitSprintPayload.ID, QuantumSuitSprintPayload.CODEC, (payload, context) -> {
			for (EquipmentSlot equipmentSlot : EquipmentSlotGroup.ARMOR) {
				ItemStack itemStack = player(context).getItemBySlot(equipmentSlot);
				if (itemStack.is(TRContent.QUANTUM_LEGGINGS)) {
					itemStack.set(TRDataComponentTypes.IS_ACTIVE, !itemStack.getOrDefault(TRDataComponentTypes.IS_ACTIVE, false));
					break;
				}
			}
		});
	}

	private static ServerPlayer player(IPayloadContext context) {
		return (ServerPlayer) context.player();
	}
}
