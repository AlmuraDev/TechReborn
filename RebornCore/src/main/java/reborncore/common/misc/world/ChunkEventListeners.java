/*
 * This file is part of RebornCore, licensed under the MIT License (MIT).
 *
 * Copyright (c) 2024 TeamReborn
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

package reborncore.common.misc.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.util.Set;

public class ChunkEventListeners {
	public static ChunkPosMultiMap<ChunkEventListener> listeners = new ChunkPosMultiMap<>();

	public static void init() {
		NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> serverStopCleanup());

		NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> {
			var chunk = event.getChunk();
			if (event.getLevel() instanceof Level world && !world.isClientSide()) {
				Set<ChunkEventListener> cels = listeners.get(world, chunk.getPos());
				if (cels != null) {
					for (ChunkEventListener cel : cels) {
						cel.onLoadChunk();
					}
				}
			}
		});
		NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload event) -> {
			var chunk = event.getChunk();
			if (event.getLevel() instanceof Level world && !world.isClientSide()) {
				Set<ChunkEventListener> cels = listeners.get(world, chunk.getPos());
				if (cels != null) {
					for (ChunkEventListener cel : cels) {
						cel.onUnloadChunk();
					}
				}
			}
		});
	}

	public static void onBlockStateChange(Level world, ChunkPos chunkPos, BlockPos pos) {
		if (!world.isClientSide()) {
			Set<ChunkEventListener> cels = listeners.get(world, chunkPos);
			if (cels != null) {
				for (ChunkEventListener cel : cels) {
					cel.onBlockUpdate(pos);
				}
			}
		}
	}

	private static void serverStopCleanup() {
		if (listeners.size() != 0) {
			listeners = new ChunkPosMultiMap<>();
		}
	}
}
