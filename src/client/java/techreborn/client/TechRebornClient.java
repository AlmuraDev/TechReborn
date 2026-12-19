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

package techreborn.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import techreborn.entities.EntityNukePrimed;
import org.jspecify.annotations.Nullable;
import reborncore.client.ClientJumpEvent;
import reborncore.client.gui.GuiBase;
import reborncore.client.multiblock.MultiblockRenderer;
import techreborn.TechReborn;
import techreborn.client.events.ClientJumpHandler;
import techreborn.client.events.StackToolTipHandler;
import techreborn.client.keybindings.KeyBindings;
import techreborn.client.render.ActiveProperty;
import techreborn.client.render.ItemBucketModel;
import techreborn.client.render.ItemCellModel;
import techreborn.client.render.entitys.CableCoverRenderer;
import techreborn.client.render.entitys.NukeRenderer;
import techreborn.client.render.entitys.StorageUnitRenderer;
import techreborn.client.render.entitys.TurbineRenderer;
import techreborn.init.TRBlockEntities;
import techreborn.init.TRContent;

@Mod(value = TechReborn.MOD_ID, dist = Dist.CLIENT)
public class TechRebornClient {

	public TechRebornClient(IEventBus modBus) {
		modBus.addListener(RegisterEvent.class, TechRebornClient::registerClientRegistries);

		modBus.addListener((RegisterKeyMappingsEvent event) -> KeyBindings.registerKeys(event));

		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
			while (KeyBindings.suitNightVision.consumeClick()) {
				KeyBindings.handleSuitNVToggle();
			}
			while (KeyBindings.quantumSuitSprint.consumeClick()) {
				KeyBindings.handleQuantumSuitSprintToggle();
			}
		});

		modBus.addListener((RegisterClientPayloadHandlersEvent event) -> ClientboundPacketHandlers.init(event));
		// Before JEI reads them
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RecipesReceivedEvent event) -> ClientRecipes.set(event.getRecipeMap()));

		// Needs the registered content
		modBus.addListener((FMLClientSetupEvent event) -> {
			StackToolTipHandler.setup();
			GuiBase.wrenchStack = new ItemStackTemplate(TRContent.WRENCH);
			GuiBase.fluidCellProvider = fluid -> TRContent.Cells.getCellByFluid(fluid).getStack();
		});

		// TODO 26.1: ChunkSectionLayerMap / BlockRenderLayerMap removed — render layers now defined in model JSON files

		ClientJumpEvent.EVENT.register(new ClientJumpHandler());

		// TODO 26.1: MachineFaceElementRenderer.BLACKLIST — check if MachineFaceElementRenderer still exists in RebornCore
		// MachineFaceElementRenderer.BLACKLIST.add(Identifier.fromNamespaceAndPath("techreborn", "block/machines/tier2_machines/fishing_station_net"));
		// MachineFaceElementRenderer.BLACKLIST.add(Identifier.fromNamespaceAndPath("techreborn", "block/machines/tier2_machines/fishing_station_net_side"));
	}

	private static void registerClientRegistries(RegisterEvent event) {
		event.register(ClientRegistries.ITEM_MODEL_TYPE, helper -> {
			helper.register(ItemCellModel.ID, ItemCellModel.Unbaked.CODEC);
			helper.register(ItemBucketModel.ID, ItemBucketModel.Unbaked.CODEC);
		});
		event.register(ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, helper -> helper.register(ActiveProperty.ID, ActiveProperty.TYPE));
		event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
			registerBlockEntityRenderer(helper, TRBlockEntities.INDUSTRIAL_GRINDER, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.FUSION_CONTROL_COMPUTER, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.INDUSTRIAL_BLAST_FURNACE, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.VACUUM_FREEZER, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.FLUID_REPLICATOR, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.INDUSTRIAL_SAWMILL, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.DISTILLATION_TOWER, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.IMPLOSION_COMPRESSOR, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.GREENHOUSE_CONTROLLER, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.NUCLEAR_REACTOR, MultiblockRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.STORAGE_UNIT, StorageUnitRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.CABLE, CableCoverRenderer::new);
			registerBlockEntityRenderer(helper, TRBlockEntities.WIND_MILL, TurbineRenderer::new);
		});
		event.register(ClientRegistries.ENTITY_RENDERER, helper -> helper.register(
			BuiltInRegistries.ENTITY_TYPE.getKey(TRContent.ENTITY_NUKE), (EntityRendererProvider<EntityNukePrimed>) NukeRenderer::new));
		event.register(ClientRegistries.MENU_SCREEN, ClientGuiType::registerScreens);
	}

	private static <T extends BlockEntity, S extends BlockEntityRenderState> void registerBlockEntityRenderer(
		RegisterEvent.RegisterHelper<BlockEntityRendererProvider<?, ?>> helper, BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
		helper.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
	}

	//Need the item instance in a few places, this makes it easier
	private interface ItemModelPredicateProvider<T extends Item> {

		float call(T item, ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity entity, int seed);

		default float unclampedCall(ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity entity, int seed) {
			//noinspection unchecked
			return call((T) stack.getItem(), stack, world, entity, seed);
		}

	}
}
