/*
 * This file is part of TechReborn, licensed under the MIT License (MIT).
 *
 * Copyright (c) 2026 TechReborn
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


package techreborn.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3x2fStack;
import reborncore.client.gui.GuiBase;
import reborncore.common.powerSystem.PowerSystem;
import reborncore.common.powerSystem.RcEnergyTier;
import reborncore.common.screen.BuiltScreenHandler;
import reborncore.common.util.StringUtils;
import techreborn.blockentity.transformers.TransformerBlockEntity;

public class GuiTransformer extends GuiBase<BuiltScreenHandler> {

	final TransformerBlockEntity blockEntity;

	public GuiTransformer(int syncID, final Player player, final TransformerBlockEntity blockEntity) {
		super(player, blockEntity, blockEntity.createScreenHandler(syncID, player));
		this.blockEntity = blockEntity;
	}

	// A transformer has no slots, fluids or redstone behaviour to configure
	@Override
	protected boolean showConfigTabs() {
		return false;
	}

	@Override
	public boolean drawPlayerSlots() {
		return false;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor drawContext) {
		final int mouseX = drawContext.mouseX();
		final int mouseY = drawContext.mouseY();
		super.extractLabels(drawContext);
		final Layer layer = Layer.FOREGROUND;

		builder.drawMultiEnergyBar(drawContext, this, 9, 19, blockEntity.getEnergy(), blockEntity.getMaxStoredPower(), mouseX, mouseY, 0, layer);

		if (hideGuiElements()) {
			return;
		}

		final int colour = theme.titleColor().rgba();
		final int x = 30;

		drawFittedText(this, drawContext, tierLine("gui.techreborn.transformer.input_tier", blockEntity.inputTier, blockEntity.getMaxInput(null)), x, 20, imageWidth - x - 9, colour);
		drawFittedText(this, drawContext, tierLine("gui.techreborn.transformer.output_tier", blockEntity.outputTier, blockEntity.getMaxOutput(null)), x, 31, imageWidth - x - 9, colour);

		Direction facing = blockEntity.getFacingEnum();
		if (facing != null) {
			String front = StringUtils.toFirstCapitalAllLowercase(facing.getName());
			if (blockEntity.isIc2Style()) {
				drawFittedText(this, drawContext, Component.translatable("gui.techreborn.transformer.input_face", front), x, 42, imageWidth - x - 9, colour);
				drawFittedText(this, drawContext, Component.translatable("gui.techreborn.transformer.output_faces_except", front), x, 53, imageWidth - x - 9, colour);
			} else {
				drawFittedText(this, drawContext, Component.translatable("gui.techreborn.transformer.input_faces_except", front), x, 42, imageWidth - x - 9, colour);
				drawFittedText(this, drawContext, Component.translatable("gui.techreborn.transformer.output_face", front), x, 53, imageWidth - x - 9, colour);
			}
		}

		drawFittedText(this, drawContext, Component.translatable("gui.techreborn.transformer.stored",
				PowerSystem.getLocalizedPowerNoSuffix(blockEntity.getEnergy()),
				PowerSystem.getLocalizedPower(blockEntity.getMaxStoredPower())), x, 64, imageWidth - x - 9, colour);

		drawFittedText(this, drawContext, Component.translatable("gui.techreborn.transformer.transfer_in",
				PowerSystem.getLocalizedPower(blockEntity.getInputRate())), 9, 80, imageWidth - 9 - 9, colour);
		drawFittedText(this, drawContext, Component.translatable("gui.techreborn.transformer.transfer_out",
				PowerSystem.getLocalizedPower(blockEntity.getOutputRate())), 9, 91, imageWidth - 9 - 9, colour);

		long maxOutput = blockEntity.getMaxOutput(null);
		int load = maxOutput <= 0 ? 0 : (int) Math.min(100, blockEntity.getOutputRate() * 100 / maxOutput);
		drawFittedText(this, drawContext, Component.translatable("gui.techreborn.transformer.load", load), 9, 105, imageWidth - 9 - 9, colour);
		drawLoadBar(drawContext, 9, 116, 158, load);
	}

	private static Component tierLine(String key, RcEnergyTier tier, long rate) {
		return Component.translatable(key, StringUtils.toFirstCapitalAllLowercase(tier.toString()), PowerSystem.getLocalizedPower(rate));
	}

	/**
	 * Draws a line of foreground text, shrunk to fit when it is wider than {@code maxWidth}.
	 */
	static void drawFittedText(GuiBase<?> gui, GuiGraphicsExtractor drawContext, Component text, int x, int y, int maxWidth, int colour) {
		int textWidth = gui.getFont().width(text);
		if (textWidth <= maxWidth) {
			gui.drawText(drawContext, text, x, y, colour, Layer.FOREGROUND);
			return;
		}
		float scale = (float) maxWidth / textWidth;
		Matrix3x2fStack matrices = drawContext.pose();
		matrices.pushMatrix();
		// Keep the shrunk line vertically centred on where the full size line would sit
		matrices.translate(x, y + (1 - scale) * 4);
		matrices.scale(scale, scale);
		gui.drawText(drawContext, text, 0, 0, colour, Layer.FOREGROUND);
		matrices.popMatrix();
	}

	/**
	 * Draws a horizontal bar filled to {@code percent}, green when lightly loaded and red when at the limit.
	 */
	static void drawLoadBar(GuiGraphicsExtractor drawContext, int x, int y, int width, int percent) {
		final int height = 8;
		drawContext.fill(x, y, x + width, y + height, 0xFF373737);
		drawContext.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF8B8B8B);
		int filled = (width - 2) * Math.max(0, Math.min(100, percent)) / 100;
		if (filled > 0) {
			int colour = percent >= 95 ? 0xFFD03030 : percent >= 75 ? 0xFFE0A020 : 0xFF40B040;
			drawContext.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, colour);
		}
	}
}
