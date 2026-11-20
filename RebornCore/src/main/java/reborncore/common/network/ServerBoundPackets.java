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

package reborncore.common.network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import org.apache.commons.lang3.Validate;
import reborncore.common.blockentity.FluidConfiguration;
import reborncore.common.blockentity.MachineBaseBlockEntity;
import reborncore.common.blockentity.SlotConfiguration;
import reborncore.common.chunkloading.ChunkLoaderManager;
import reborncore.common.network.clientbound.FluidConfigSyncPayload;
import reborncore.common.network.clientbound.SlotSyncPayload;
import reborncore.common.network.serverbound.*;

public class ServerBoundPackets {

	public static void register(PayloadRegistrar registrar) {
		registrar.playToServer(FluidConfigSavePayload.ID, FluidConfigSavePayload.PACKET_CODEC, (payload, context) -> {
			var machine = payload.getBlockEntity(MachineBaseBlockEntity.class, player(context));
			machine.fluidConfiguration.updateFluidConfig(payload.fluidConfiguration());
			machine.setChanged();

			NetworkManager.sendToTracking(new FluidConfigSyncPayload(payload.pos(), machine.fluidConfiguration), machine);

			// We update the block to allow pipes that are connecting to detect the update and change their
			// connection status if needed
			Level world = machine.getLevel();
			BlockState blockState = world.getBlockState(machine.getBlockPos());
			world.updateNeighborsAt(machine.getBlockPos(), blockState.getBlock(), ExperimentalRedstoneUtils.initialOrientation(world, null, null));
		});

		registrar.playToServer(SlotConfigSavePayload.ID, SlotConfigSavePayload.PACKET_CODEC, (payload, context) -> {
			var machine = payload.getBlockEntity(MachineBaseBlockEntity.class, player(context));
			for (SlotConfiguration.SlotConfigHolder slotDetail : payload.slotConfig().getSlotDetails()) {
				machine.getSlotConfiguration().updateSlotDetails(slotDetail);
			}
			machine.setChanged();

			NetworkManager.sendToWorld(new SlotSyncPayload(payload.pos(), machine.getSlotConfiguration()), (ServerLevel) machine.getLevel());
		});

		registrar.playToServer(FluidIoSavePayload.ID, FluidIoSavePayload.PACKET_CODEC, (payload, context) -> {
			var machine = payload.getBlockEntity(MachineBaseBlockEntity.class, player(context));
			FluidConfiguration config = machine.fluidConfiguration;
			if (config == null) {
				return;
			}
			config.setInput(payload.input());
			config.setOutput(payload.output());

			// Syncs back to the client
			NetworkManager.sendToTracking(new FluidConfigSyncPayload(payload.pos(), machine.fluidConfiguration), machine);
		});

		registrar.playToServer(IoSavePayload.ID, IoSavePayload.PACKET_CODEC, (payload, context) -> {
			var machine = payload.getBlockEntity(MachineBaseBlockEntity.class, player(context));
			Validate.notNull(machine, "machine cannot be null");
			SlotConfiguration.SlotConfigHolder holder = machine.getSlotConfiguration().getSlotDetails(payload.slotID());
			if (holder == null) {
				return;
			}

			holder.setInput(payload.input());
			holder.setOutput(payload.output());
			holder.setFilter(payload.filter());
			holder.setPriority(payload.priority());

			//Syncs back to the client
			NetworkManager.sendToAll(new SlotSyncPayload(payload.pos(), machine.getSlotConfiguration()), player(context).level().getServer());
		});

		registrar.playToServer(SlotSavePayload.ID, SlotSavePayload.PACKET_CODEC, (payload, context) -> {
			var machine = payload.getBlockEntity(MachineBaseBlockEntity.class, player(context));
			machine.getSlotConfiguration().getSlotDetails(payload.slotConfig().getSlotID()).updateSlotConfig(payload.slotConfig());
			machine.setChanged();

			NetworkManager.sendToWorld(new SlotSyncPayload(payload.pos(), machine.getSlotConfiguration()), (ServerLevel) machine.getLevel());
		});

		registrar.playToServer(ChunkLoaderRequestPayload.ID, ChunkLoaderRequestPayload.PACKET_CODEC, (payload, context) -> {
			payload.getBlockEntity(MachineBaseBlockEntity.class, player(context));
			ChunkLoaderManager chunkLoaderManager = ChunkLoaderManager.get(player(context).level());
			chunkLoaderManager.syncChunkLoaderToClient(player(context), payload.pos());
		});

		registrar.playToServer(SetRedstoneStatePayload.ID, SetRedstoneStatePayload.CODEC, (payload, context) -> {
			var machine = payload.getBlockEntity(MachineBaseBlockEntity.class, player(context));
			machine.setRedstoneConfiguration(machine.getRedstoneConfiguration().withState(payload.element(), payload.state()));
		});
	}

	private static ServerPlayer player(IPayloadContext context) {
		return (ServerPlayer) context.player();
	}
}
