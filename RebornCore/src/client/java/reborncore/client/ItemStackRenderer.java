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

import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.gui.HudLayer;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fStack;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Renders queued item stacks into an offscreen texture and writes each one to item_renderer/&lt;namespace&gt;/&lt;path&gt;.png.
 */
public class ItemStackRenderer implements HudLayer {
	private static final int SIZE = 512;

	private static ProjectionMatrixBuffer projectionMatrix;
	private static Projection projection;

	@Override
	public void render(GuiGraphicsExtractor drawContext) {
		ItemStack itemStack = ItemStackRenderManager.RENDER_QUEUE.poll();
		if (itemStack != null) {
			if (projectionMatrix == null) {
				projectionMatrix = new ProjectionMatrixBuffer("reborncore_item_export");
				projection = new Projection();
			}

			Minecraft client = Minecraft.getInstance();
			Identifier identifier = BuiltInRegistries.ITEM.getKey(itemStack.getItem());
			drawContext.text(client.font, "Rendering " + identifier, 5, 5, -1, false);
			drawContext.text(client.font, ItemStackRenderManager.RENDER_QUEUE.size() + " items left", 5, 15, -1, false);

			export(client, itemStack, identifier);
		}
	}

	private void export(Minecraft client, ItemStack stack, Identifier identifier) {
		GpuDevice device = RenderSystem.getDevice();
		GpuFormat depthFormat = client.gameRenderer.mainRenderTarget().getDepthTexture().getFormat();
		GpuTexture colorTexture = device.createTexture(() -> "RebornCore item export",
			GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_RENDER_ATTACHMENT, GpuFormat.RGBA8_UNORM, SIZE, SIZE, 1, 1);
		GpuTextureView colorView = device.createTextureView(colorTexture);
		GpuTexture depthTexture = device.createTexture(() -> "RebornCore item export depth",
			GpuTexture.USAGE_RENDER_ATTACHMENT, depthFormat, SIZE, SIZE, 1, 1);
		GpuTextureView depthView = device.createTextureView(depthTexture);

		RenderSystem.backupProjectionMatrix();
		Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
		modelViewStack.pushMatrix();

		try {
			device.createCommandEncoder().clearColorAndDepthTextures(colorTexture, GuiRenderer.CLEAR_COLOR, depthTexture, 0.0);
			projection.setupOrtho(-1000.0F, 1000.0F, SIZE, SIZE, true);
			RenderSystem.setProjectionMatrix(projectionMatrix.getBuffer(projection), ProjectionType.ORTHOGRAPHIC);

			PoseStack poseStack = new PoseStack();
			poseStack.translate(SIZE / 2.0F, SIZE / 2.0F, 0.0F);
			poseStack.scale(SIZE, SIZE, -SIZE);
			poseStack.scale(1.0F, -1.0F, -1.0F);

			ItemStackRenderState itemRenderState = new ItemStackRenderState();
			client.getItemModelResolver().updateForTopItem(itemRenderState, stack, ItemDisplayContext.GUI, client.level, client.player, 0);
			Lighting.Entry lighting = itemRenderState.usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT;
			client.gameRenderer.lighting().setupFor(lighting);

			SubmitNodeStorage submitNodeStorage = new SubmitNodeStorage();
			itemRenderState.submit(poseStack, submitNodeStorage, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			try (
				RenderBuffers renderBuffers = new RenderBuffers(Runtime.getRuntime().availableProcessors());
				FeatureRenderDispatcher renderDispatcher = new FeatureRenderDispatcher(
					renderBuffers,
					client.getModelManager(),
					client.getAtlasManager(),
					client.font,
					client.gameRenderer.gameRenderState()
				);
				FeatureRenderDispatcher.PreparedFrame frame = renderDispatcher.prepareFrame(submitNodeStorage);
				RenderPass renderPass = device.createCommandEncoder()
					.createRenderPass(() -> "RebornCore item export", RenderPassLayouts.COLOR_DEPTH, colorView, depthView)
			) {
				RenderSystem.bindDefaultUniforms(renderPass);
				FeatureRenderDispatcher.renderAllFeatures(renderPass, frame);
			}
		} finally {
			modelViewStack.popMatrix();
			RenderSystem.restoreProjectionMatrix();
		}

		depthView.close();
		depthTexture.close();
		colorView.close();
		copyExportToFile(device, colorTexture, identifier);
	}

	private static void copyExportToFile(GpuDevice device, GpuTexture colorTexture, Identifier identifier) {
		int pixelSize = colorTexture.getFormat().blockSize();
		GpuBuffer gpuBuffer = device.createBuffer(
			() -> "RebornCore item export buffer",
			GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST,
			(long) SIZE * SIZE * pixelSize
		);
		device.createCommandEncoder().copyTextureToBuffer(colorTexture, gpuBuffer, 0L, 0);
		RenderSystem.queueFencedTask(() -> {
			try (GpuBufferSlice.MappedView readView = gpuBuffer.map(true, false)) {
				writeImage(readView.data(), pixelSize, SIZE, identifier);
			} finally {
				gpuBuffer.close();
				colorTexture.close();
			}
		});
	}

	private static void writeImage(ByteBuffer imageData, int pixelSize, int drawSize, Identifier identifier) {
		NativeImage nativeImage = null;

		try {
			int scale = drawSize < SIZE ? 2 : 1;
			int imageSize = drawSize * scale;
			nativeImage = new NativeImage(imageSize, imageSize, false);

			for (int rowIndex = 0, maxRowIndex = imageSize - 1; rowIndex < drawSize; rowIndex++) {
				int scaledRowIndex = rowIndex * scale;

				for (int colIndex = 0; colIndex < drawSize; colIndex++) {
					int scaledColIndex = colIndex * scale;
					int color = imageData.getInt((colIndex + rowIndex * drawSize) * pixelSize);

					for (int x = 0; x < scale; x++) {
						for (int y = 0; y < scale; y++) {
							nativeImage.setPixelABGR(scaledColIndex + x, maxRowIndex - scaledRowIndex - y, color);
						}
					}
				}
			}

			if (drawSize < SIZE) {
				NativeImage resizedImage = new NativeImage(SIZE, SIZE, false);
				nativeImage.resizeSubRectTo(0, 0, imageSize, imageSize, resizedImage);
				nativeImage.close();
				nativeImage = resizedImage;
			}

			Path path = FMLPaths.GAMEDIR.get().resolve("item_renderer")
				.resolve(identifier.getNamespace()).resolve(identifier.getPath() + ".png");
			Files.createDirectories(path.getParent());
			nativeImage.writeToFile(path);
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			if (nativeImage != null) {
				nativeImage.close();
			}
		}
	}
}
