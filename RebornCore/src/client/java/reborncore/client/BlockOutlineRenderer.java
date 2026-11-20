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

package reborncore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import reborncore.common.misc.MultiBlockBreakingTool;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Outlines every block a multi block breaking tool (drill, jackhammer...) will break.
 * NeoForge's block outline extraction event and custom outline renderer (Fabric's level extraction and render
 * events upstream).
 */
public class BlockOutlineRenderer {
	public static void extract(ExtractBlockOutlineRenderStateEvent event) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || player != event.getCamera().entity()) {
			return;
		}

		ItemStack stack = player.getMainHandItem();
		if (stack.isEmpty() || !(stack.getItem() instanceof MultiBlockBreakingTool tool)) {
			return;
		}

		BlockPos targetPos = event.getBlockPos();
		Level level = player.level();
		Set<BlockPos> blockPosList = tool.getBlocksToBreak(stack, level, targetPos, player);
		List<VoxelShape> shapes = new ArrayList<>();

		for (BlockPos pos : blockPosList) {
			if (pos.equals(targetPos)) {
				continue;
			}

			BlockState blockState = level.getBlockState(pos);
			shapes.add(blockState.getShape(level, pos, CollisionContext.of(player)).move(
				pos.getX() - targetPos.getX(),
				pos.getY() - targetPos.getY(),
				pos.getZ() - targetPos.getZ()
			));
		}

		if (shapes.isEmpty()) {
			return;
		}

		event.addCustomRenderer((outlineRenderState, submitNodeCollector, poseStack, levelRenderState) -> {
			render(outlineRenderState, shapes, submitNodeCollector, poseStack, levelRenderState.cameraRenderState.pos);
			// Vanilla still draws its own outline
			return false;
		});
	}

	private static void render(BlockOutlineRenderState outlineRenderState, List<VoxelShape> shapes, net.minecraft.client.renderer.SubmitNodeCollector submitNodeCollector, PoseStack poseStack, Vec3 camera) {
		VoxelShape shape = outlineRenderState.shape();

		for (VoxelShape voxelShape : shapes) {
			shape = Shapes.or(shape, voxelShape);
		}

		BlockPos targetPos = outlineRenderState.pos();
		poseStack.pushPose();
		poseStack.translate(targetPos.getX() - camera.x, targetPos.getY() - camera.y, targetPos.getZ() - camera.z);
		submitNodeCollector.submitShapeOutline(
			poseStack,
			shape,
			RenderTypes.lines(),
			0x66000000,
			Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth,
			outlineRenderState.isTranslucent()
		);
		poseStack.popPose();
	}
}
