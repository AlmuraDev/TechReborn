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

package techreborn.init;

import com.google.common.collect.ImmutableList;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemDamageFunction;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import techreborn.config.TechRebornConfig;
import techreborn.init.TRContent.Ingots;
import techreborn.init.TRContent.Parts;

public class ModLoot {

	public static void init() {


		LootPoolEntryContainer.Builder<?> copperIngot = makeEntry(Items.COPPER_INGOT);
		LootPoolEntryContainer.Builder<?> tinIngot = makeEntry(Ingots.TIN);
		LootPoolEntryContainer.Builder<?> leadIngot = makeEntry(Ingots.LEAD);
		LootPoolEntryContainer.Builder<?> silverIngot = makeEntry(Ingots.SILVER);
		LootPoolEntryContainer.Builder<?> refinedIronIngot = makeEntry(Ingots.REFINED_IRON);
		LootPoolEntryContainer.Builder<?> advancedAlloyIngot = makeEntry(Ingots.ADVANCED_ALLOY);
		LootPoolEntryContainer.Builder<?> basicFrame = makeEntry(TRContent.MachineBlocks.BASIC.frame.asItem());
		LootPoolEntryContainer.Builder<?> basicCircuit = makeEntry(Parts.ELECTRONIC_CIRCUIT);
		LootPoolEntryContainer.Builder<?> rubberSapling = makeEntry(TRContent.RUBBER_SAPLING, 25);

		LootPool poolBasic = LootPool.lootPool().add(copperIngot).add(tinIngot)
			.add(leadIngot).add(silverIngot).add(refinedIronIngot).add(advancedAlloyIngot)
			.add(basicFrame).add(basicCircuit).add(rubberSapling).setRolls(ContextIntProviders.between(1, 2))
			.build();

		LootPoolEntryContainer.Builder<?> aluminumIngot = makeEntry(Ingots.ALUMINUM);
		LootPoolEntryContainer.Builder<?> electrumIngot = makeEntry(Ingots.ELECTRUM);
		LootPoolEntryContainer.Builder<?> invarIngot = makeEntry(Ingots.INVAR);
		LootPoolEntryContainer.Builder<?> nickelIngot = makeEntry(Ingots.NICKEL);
		LootPoolEntryContainer.Builder<?> steelIngot = makeEntry(Ingots.STEEL);
		LootPoolEntryContainer.Builder<?> zincIngot = makeEntry(Ingots.ZINC);
		LootPoolEntryContainer.Builder<?> advancedFrame = makeEntry(TRContent.MachineBlocks.ADVANCED.frame.asItem());
		LootPoolEntryContainer.Builder<?> advancedCircuit = makeEntry(Parts.ADVANCED_CIRCUIT);
		LootPoolEntryContainer.Builder<?> dataStorageChip = makeEntry(Parts.DATA_STORAGE_CHIP);

		LootPool poolAdvanced = LootPool.lootPool().add(aluminumIngot).add(electrumIngot)
			.add(invarIngot).add(nickelIngot).add(steelIngot).add(zincIngot)
			.add(advancedFrame).add(advancedCircuit).add(dataStorageChip).setRolls(ContextIntProviders.between(1, 3))
			.build();

		LootPoolEntryContainer.Builder<?> chromeIngot = makeEntry(Ingots.CHROME);
		LootPoolEntryContainer.Builder<?> iridiumIngot = makeEntry(Ingots.IRIDIUM);
		LootPoolEntryContainer.Builder<?> platinumIngot = makeEntry(Ingots.PLATINUM);
		LootPoolEntryContainer.Builder<?> titaniumIngot = makeEntry(Ingots.TITANIUM);
		LootPoolEntryContainer.Builder<?> tungstenIngot = makeEntry(Ingots.TUNGSTEN);
		LootPoolEntryContainer.Builder<?> tungstensteelIngot = makeEntry(Ingots.TUNGSTENSTEEL);
		LootPoolEntryContainer.Builder<?> industrialFrame = makeEntry(TRContent.MachineBlocks.INDUSTRIAL.frame.asItem());
		LootPoolEntryContainer.Builder<?> industrialCircuit = makeEntry(Parts.INDUSTRIAL_CIRCUIT);
		LootPoolEntryContainer.Builder<?> energyFlowChip = makeEntry(Parts.ENERGY_FLOW_CHIP);

		LootPool poolIndustrial = LootPool.lootPool().add(chromeIngot).add(iridiumIngot)
				.add(platinumIngot).add(titaniumIngot).add(tungstenIngot).add(tungstensteelIngot)
				.add(industrialFrame).add(industrialCircuit).add(energyFlowChip).setRolls(ContextIntProviders.between(1, 3))
				.build();

		NeoForge.EVENT_BUS.addListener((LootTableLoadEvent event) -> {
			LootTable tableBuilder = event.getTable();
			String stringId = event.getName().toString();
			if (!stringId.startsWith("minecraft:gameplay") && !stringId.startsWith("minecraft:chests")) {
				return;
			}

			if (TechRebornConfig.enableOverworldLoot.get()) {
				switch (stringId) {
					case "minecraft:chests/abandoned_mineshaft",
						"minecraft:chests/desert_pyramid",
						"minecraft:chests/igloo_chest",
						"minecraft:chests/jungle_temple",
						"minecraft:chests/simple_dungeon",
						"minecraft:chests/shipwreck_treasure",
						"minecraft:chests/underwater_ruin_small",
						"minecraft:chests/village/village_weaponsmith",
						"minecraft:chests/village/village_armorer",
						"minecraft:chests/village/village_toolsmith"
						-> tableBuilder.addPool(poolBasic);
					case "minecraft:chests/stronghold_corridor",
						"minecraft:chests/stronghold_crossing",
						"minecraft:chests/stronghold_library",
						"minecraft:chests/underwater_ruin_big",
						"minecraft:chests/pillager_outpost"
						-> tableBuilder.addPool(poolAdvanced);
					case "minecraft:chests/woodland_mansion",
						"minecraft:chests/ancient_city"
						-> tableBuilder.addPool(poolIndustrial);
					case "minecraft:archeology/trail_ruins_common"
						-> addToPools(tableBuilder, LootItem.lootTableItem(Parts.RUBBER).build());
					case "minecraft:gameplay/cat_morning_gift"
						-> addToPools(tableBuilder, LootItem.lootTableItem(Parts.SCRAP).setWeight(5).build());
				}
			}

			if (TechRebornConfig.enableNetherLoot.get()) {
				if (stringId.equals("minecraft:chests/nether_bridge") ||
						stringId.equals("minecraft:chests/bastion_bridge") ||
						stringId.equals("minecraft:chests/bastion_hoglin_stable") ||
						stringId.equals("minecraft:chests/bastion_treasure") ||
						stringId.equals("minecraft:chests/bastion_other")) {
					tableBuilder.addPool(poolAdvanced);
				}
			}

			if (TechRebornConfig.enableEndLoot.get()) {
				if (stringId.equals("minecraft:chests/end_city_treasure")) {
					tableBuilder.addPool(poolIndustrial);
				}
			}

			if (TechRebornConfig.enableFishingJunkLoot.get()) {
				if (stringId.equals("minecraft:gameplay/fishing/junk")) {
					LootPoolEntryContainer rubber = LootItem.lootTableItem(Parts.RUBBER).setWeight(10).build();
					LootPoolEntryContainer treeTap = LootItem.lootTableItem(TRContent.TREE_TAP).setWeight(10)
						.apply(SetItemDamageFunction.setDamage(ContextFloatProviders.between(0.0f, 0.9f))).build();
					LootPoolEntryContainer scrap = LootItem.lootTableItem(Parts.SCRAP).setWeight(10).build();
					addToPools(tableBuilder, rubber, treeTap, scrap);
				}
			}
		});

	}

	/**
	 * Adds entries to every pool of a table (Fabric's modifyPools upstream; NeoForge has no API for it, so the
	 * fields are opened by the access transformer).
	 */
	private static void addToPools(LootTable table, LootPoolEntryContainer... entries) {
		for (LootPool pool : table.pools) {
			pool.entries = ImmutableList.<LootPoolEntryContainer>builder().addAll(pool.entries).add(entries).build();
		}
	}

	/**
	 * Makes loot entry from item provided
	 *
	 * @param item {@link ItemLike} Item to include into LootEntry
	 * @return {@link LootPoolEntryContainer} Entry for item provided
	 */
	private static LootPoolEntryContainer.Builder<?> makeEntry(ItemLike item) {
		return makeEntry(item, 5);
	}

	/**
	 * Makes loot entry from item provided with weight provided
	 *
	 * @param item   {@link ItemLike} Item to include into LootEntry
	 * @param weight {@code int} Weight of that item
	 * @return {@link LootPoolEntryContainer} Entry for item and weight provided
	 */
	private static LootPoolEntryContainer.Builder<?> makeEntry(ItemLike item, int weight) {
		return LootItem.lootTableItem(item).setWeight(weight)
				.apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 2)));
	}


}
