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

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import reborncore.RebornCore;
import reborncore.client.gui.ThemeManager;
import reborncore.client.gui.element.MachineFaceElementRenderer;
import reborncore.client.gui.element.MachineFaceState;

import java.util.Locale;

@Mod(value = RebornCore.MOD_ID, dist = Dist.CLIENT)
public class RebornCoreClient {

	public RebornCoreClient(IEventBus modBus) {
		modBus.addListener((RegisterFluidModelsEvent event) -> RebornFluidRenderManager.setupClient(event));
		modBus.addListener((RegisterClientPayloadHandlersEvent event) -> ClientBoundPacketHandlers.init(event));
		modBus.addListener((RegisterGuiLayersEvent event) ->
			event.registerAboveAll(Identifier.fromNamespaceAndPath("reborncore", "item_stack_renderer"), new ItemStackRenderer()));
		StackToolTipHandler tooltipHandler = new StackToolTipHandler();
		NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) ->
			tooltipHandler.getTooltip(event.getItemStack(), event.getContext(), event.getFlags(), event.getToolTip()));
		NeoForge.EVENT_BUS.addListener((ExtractBlockOutlineRenderStateEvent event) -> BlockOutlineRenderer.extract(event));
		modBus.addListener((RegisterPictureInPictureRenderersEvent event) ->
			event.register(MachineFaceState.class, MachineFaceElementRenderer::new));

		// UnloadHandler (multiblock parts) is called from MultiblockBlockEntityBase.onChunkUnloaded

		modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
			String strangeMcLang = Minecraft.getInstance().getLanguageManager().getSelected();
			RebornCore.locale = Locale.forLanguageTag(strangeMcLang.substring(0, 2));
		}));

		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
			if (Minecraft.getInstance().options.keyJump.isDown()) {
				ClientJumpEvent.EVENT.invoker().jump();
			}
		});

		modBus.addListener((AddClientReloadListenersEvent event) ->
			event.addListener(Identifier.fromNamespaceAndPath("reborncore", "theme_manager"), new ThemeManager()));

		// Built in, off by default (resourcepacks/reborncore_darkmode in the jar)
		modBus.addListener((AddPackFindersEvent event) -> event.addPackFinders(
			Identifier.fromNamespaceAndPath("reborncore", "resourcepacks/reborncore_darkmode"),
			PackType.CLIENT_RESOURCES,
			Component.literal("TechReborn Dark Mode"),
			PackSource.BUILT_IN,
			false,
			Pack.Position.TOP
		));
	}
}
