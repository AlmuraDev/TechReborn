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

package techreborn;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reborncore.common.blockentity.RedstoneConfiguration;
import reborncore.common.recipes.RecipeCrafter;
import reborncore.common.util.Torus;
import techreborn.blockentity.GuiType;
import techreborn.component.TRDataComponentTypes;
import techreborn.config.TechRebornConfig;
import techreborn.events.ApplyArmorToDamageHandler;
import techreborn.events.ModRegistry;
import techreborn.events.OreDepthSyncHandler;
import techreborn.events.UseBlockHandler;
import techreborn.init.ModLoot;
import techreborn.init.ModRecipes;
import techreborn.init.ModSounds;
import techreborn.init.TRBlockEntities;
import techreborn.init.TRCauldronBehavior;
import techreborn.init.TRContent;
import techreborn.init.TRDispenserBehavior;
import techreborn.init.TRItemGroup;
import techreborn.init.template.TechRebornTemplates;
import techreborn.packets.Packets;
import techreborn.utils.PoweredCraftingHandler;
import techreborn.world.WorldgenConfigCondition;

@Mod(TechReborn.MOD_ID)
public class TechReborn {
	public static final String MOD_ID = "techreborn";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public TechReborn(IEventBus modBus) {
		TechRebornConfig.init();

		// Registries only accept new entries while NeoForge's register events run
		modBus.addListener(TechReborn::register);
		modBus.addListener(Packets::register);
		modBus.addListener(ModRegistry::registerCapabilities);
		modBus.addListener(TRItemGroup::buildContents);
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
			TRCauldronBehavior.init();
			// Builds its loot pools from Tech Reborn's items
			ModLoot.init();
		}));

		OreDepthSyncHandler.setup();
		PoweredCraftingHandler.setup();
		UseBlockHandler.init();
		ApplyArmorToDamageHandler.init();
		Torus.genSizeMap(TechRebornConfig.fusionControlComputerMaxCoilSize.get());

		TechRebornTemplates.init();
	}

	private static void register(RegisterEvent event) {
		// Each class is only touched in its own registry's event, so nothing is made before its registry opens
		if (event.getRegistryKey().equals(NeoForgeRegistries.Keys.CONDITION_CODECS)) {
			event.register(NeoForgeRegistries.Keys.CONDITION_CODECS, WorldgenConfigCondition.ID, () -> WorldgenConfigCondition.CODEC);
		}

		// Tech Reborn registers everything at once, like it does on Fabric. Every registry is open while the
		// register events run, and the block event comes after sounds, fluids and data components.
		if (!event.getRegistryKey().equals(Registries.BLOCK)) {
			return;
		}

		TRContent.register();
		TRDispenserBehavior.register();

		// Done to force the class to load
		//noinspection ResultOfMethodCallIgnored
		ModRecipes.GRINDER.hashCode();
		TRDataComponentTypes.init();
		TRContent.SCRAP_BOX.asItem();

		if (TechRebornConfig.machineSoundVolume.get() > 0) {
			RecipeCrafter.soundHandler = new ModSounds.SoundHandler();
		}
		//Force loads the block entities at the right time
		//noinspection ResultOfMethodCallIgnored
		TRBlockEntities.THERMAL_GEN.toString();
		//noinspection ResultOfMethodCallIgnored
		GuiType.AESU.getIdentifier();

		RedstoneConfiguration.fluidStack = new ItemStackTemplate(TRContent.Cells.LAVA.asItem());
		RedstoneConfiguration.powerStack = new ItemStackTemplate(TRContent.RED_CELL_BATTERY);

		LOGGER.info("TechReborn setup done!");
	}
}
