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
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import reborncore.client.gui.GuiBase;
import reborncore.common.powerSystem.PowerSystem;
import reborncore.common.screen.BuiltScreenHandler;
import reborncore.common.util.StringUtils;
import techreborn.blockentity.cable.CableBlockEntity;
import techreborn.init.TRContent;

public class GuiCable extends GuiBase<BuiltScreenHandler> {

	final CableBlockEntity blockEntity;

	public GuiCable(int syncID, final Player player, final CableBlockEntity blockEntity) {
		super(player, blockEntity, blockEntity.createScreenHandler(syncID, player));
		this.blockEntity = blockEntity;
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

		if (hideGuiElements()) {
			return;
		}

		final int colour = theme.titleColor().rgba();
		final int x = 9;
		final TRContent.Cables type = blockEntity.getCableType();
		final long rate = type.getTransferRate();

		final int width = imageWidth - x * 2;

		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.tier",
				StringUtils.toFirstCapitalAllLowercase(type.tier.toString())), x, 20, width, colour);
		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.rate", PowerSystem.getLocalizedPower(rate)), x, 31, width, colour);

		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.network_cables", blockEntity.getNetworkCables()), x, 46, width, colour);
		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.network_connections", blockEntity.getNetworkConnections()), x, 57, width, colour);
		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.buffer",
				PowerSystem.getLocalizedPowerNoSuffix(blockEntity.getNetworkStored()),
				PowerSystem.getLocalizedPower(blockEntity.getNetworkCapacity())), x, 68, width, colour);
		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.network_in", PowerSystem.getLocalizedPower(blockEntity.getNetworkIn())), x, 79, width, colour);
		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.network_out", PowerSystem.getLocalizedPower(blockEntity.getNetworkOut())), x, 90, width, colour);

		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.local", blockEntity.getLocalConnections()), x, 105, width, colour);
		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.local_flow",
				PowerSystem.getLocalizedPowerNoSuffix(blockEntity.getLocalIn()),
				PowerSystem.getLocalizedPower(blockEntity.getLocalOut())), x, 116, width, colour);

		long busiest = blockEntity.getBusiestConnection();
		int load = rate <= 0 ? 0 : (int) Math.min(100, busiest * 100 / rate);
		GuiTransformer.drawFittedText(this, drawContext, Component.translatable("gui.techreborn.cable.load",
				load,
				PowerSystem.getLocalizedPowerNoSuffix(busiest),
				PowerSystem.getLocalizedPower(rate)), x, 131, width, colour);
		GuiTransformer.drawLoadBar(drawContext, x, 142, width, load);
	}
}
