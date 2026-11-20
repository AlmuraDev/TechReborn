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

package techreborn.client.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.JeiPlugin;
import net.minecraft.world.item.crafting.RecipeMap;
import techreborn.client.ClientRecipes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import reborncore.client.gui.GuiBase;
import reborncore.common.crafting.RebornRecipe;
import techreborn.client.compat.jei.gui.handler.GuiBaseExtraAreaHandler;
import techreborn.client.compat.jei.gui.render.RecipeClickAreaRenderable;
import techreborn.client.compat.jei.recipe.category.*;
import techreborn.client.compat.jei.recipe.transfer.BuiltScreenHandlerTransferInfo;
import techreborn.client.compat.jei.subtype.EnergyItemSubtypeInterpreter;
import techreborn.client.compat.jei.subtype.FluidItemSubtypeInterpreter;
import techreborn.client.gui.*;
import techreborn.init.ModRecipes;
import techreborn.init.TRContent;
import techreborn.recipe.recipes.*;

import java.util.List;
import java.util.stream.IntStream;

@JeiPlugin
public class JEIPlugin implements IModPlugin {
	public static final Identifier UID = Identifier.parse("techreborn:techreborn");


	public static IJeiHelpers jeiHelpers;
	public static IJeiRuntime jeiRuntime;



	// Loaded on first use, after registration: JEI makes its plugins while mods are still being constructed
	private static final class Types {
		static final IRecipeHolderType<RebornRecipe> ALLOY_SMELTER = IRecipeHolderType.create(ModRecipes.ALLOY_SMELTER);
		static final IRecipeHolderType<AssemblingMachineRecipe> ASSEMBLING_MACHINE = IRecipeHolderType.create(ModRecipes.ASSEMBLING_MACHINE);
		static final IRecipeHolderType<BlastFurnaceRecipe> BLAST_FURNACE = IRecipeHolderType.create(ModRecipes.BLAST_FURNACE);
		static final IRecipeHolderType<CentrifugeRecipe> CENTRIFUGE = IRecipeHolderType.create(ModRecipes.CENTRIFUGE);
		static final IRecipeHolderType<RebornRecipe> CHEMICAL_REACTOR = IRecipeHolderType.create(ModRecipes.CHEMICAL_REACTOR);
		static final IRecipeHolderType<RebornRecipe> COMPRESSOR = IRecipeHolderType.create(ModRecipes.COMPRESSOR);
		static final IRecipeHolderType<RebornRecipe> DISTILLATION_TOWER = IRecipeHolderType.create(ModRecipes.DISTILLATION_TOWER);
		static final IRecipeHolderType<RebornRecipe> EXTRACTOR = IRecipeHolderType.create(ModRecipes.EXTRACTOR);
		static final IRecipeHolderType<FluidReplicatorRecipe> FLUID_REPLICATOR = IRecipeHolderType.create(ModRecipes.FLUID_REPLICATOR);
		static final IRecipeHolderType<FusionReactorRecipe> FUSION_REACTOR = IRecipeHolderType.create(ModRecipes.FUSION_REACTOR);
		static final IRecipeHolderType<RebornRecipe> GRINDER = IRecipeHolderType.create(ModRecipes.GRINDER);
		static final IRecipeHolderType<RebornRecipe> IMPLOSION_COMPRESSOR = IRecipeHolderType.create(ModRecipes.IMPLOSION_COMPRESSOR);
		static final IRecipeHolderType<RebornRecipe> INDUSTRIAL_ELECTROLYZER = IRecipeHolderType.create(ModRecipes.INDUSTRIAL_ELECTROLYZER);
		static final IRecipeHolderType<IndustrialGrinderRecipe> INDUSTRIAL_GRINDER = IRecipeHolderType.create(ModRecipes.INDUSTRIAL_GRINDER);
		static final IRecipeHolderType<IndustrialSawmillRecipe> INDUSTRIAL_SAWMILL = IRecipeHolderType.create(ModRecipes.INDUSTRIAL_SAWMILL);
		static final IRecipeHolderType<RollingMachineRecipe> ROLLING_MACHINE = IRecipeHolderType.create(ModRecipes.ROLLING_MACHINE);
		static final IRecipeHolderType<ScrapBoxRecipe> SCRAPBOX = IRecipeHolderType.create(ModRecipes.SCRAPBOX);
		static final IRecipeHolderType<RebornRecipe> SOLID_CANNING_MACHINE = IRecipeHolderType.create(ModRecipes.SOLID_CANNING_MACHINE);
		static final IRecipeHolderType<RebornRecipe> VACUUM_FREEZER = IRecipeHolderType.create(ModRecipes.VACUUM_FREEZER);
		static final IRecipeHolderType<RebornRecipe> WIRE_MILL = IRecipeHolderType.create(ModRecipes.WIRE_MILL);
		static final IRecipeHolderType<FluidGeneratorRecipe> THERMAL_GENERATOR = IRecipeHolderType.create(ModRecipes.THERMAL_GENERATOR);
		static final IRecipeHolderType<FluidGeneratorRecipe> GAS_GENERATOR = IRecipeHolderType.create(ModRecipes.GAS_GENERATOR);
		static final IRecipeHolderType<FluidGeneratorRecipe> DIESEL_GENERATOR = IRecipeHolderType.create(ModRecipes.DIESEL_GENERATOR);
		static final IRecipeHolderType<FluidGeneratorRecipe> SEMI_FLUID_GENERATOR = IRecipeHolderType.create(ModRecipes.SEMI_FLUID_GENERATOR);
		static final IRecipeHolderType<FluidGeneratorRecipe> PLASMA_GENERATOR = IRecipeHolderType.create(ModRecipes.PLASMA_GENERATOR);
	}

	public JEIPlugin() {
	}

	@Override
	public Identifier getPluginUid() {
		return UID;
	}

	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration) {
		registration.registerSubtypeInterpreter(TRContent.CELL, new FluidItemSubtypeInterpreter());

		EnergyItemSubtypeInterpreter energy = new EnergyItemSubtypeInterpreter();
		registration.registerSubtypeInterpreter(TRContent.QUANTUM_HELMET, energy);
		registration.registerSubtypeInterpreter(TRContent.QUANTUM_CHESTPLATE, energy);
		registration.registerSubtypeInterpreter(TRContent.QUANTUM_LEGGINGS, energy);
		registration.registerSubtypeInterpreter(TRContent.QUANTUM_BOOTS, energy);
		registration.registerSubtypeInterpreter(TRContent.RED_CELL_BATTERY, energy);
		registration.registerSubtypeInterpreter(TRContent.LITHIUM_ION_BATTERY, energy);
		registration.registerSubtypeInterpreter(TRContent.LITHIUM_ION_BATPACK, energy);
		registration.registerSubtypeInterpreter(TRContent.ENERGY_CRYSTAL, energy);
		registration.registerSubtypeInterpreter(TRContent.LAPOTRON_CRYSTAL, energy);
		registration.registerSubtypeInterpreter(TRContent.LAPOTRONIC_ORB, energy);
		registration.registerSubtypeInterpreter(TRContent.LAPOTRONIC_ORBPACK, energy);
		registration.registerSubtypeInterpreter(TRContent.BASIC_DRILL, energy);
		registration.registerSubtypeInterpreter(TRContent.BASIC_CHAINSAW, energy);
		registration.registerSubtypeInterpreter(TRContent.BASIC_JACKHAMMER, energy);
		registration.registerSubtypeInterpreter(TRContent.ELECTRIC_TREE_TAP, energy);
		registration.registerSubtypeInterpreter(TRContent.ADVANCED_DRILL, energy);
		registration.registerSubtypeInterpreter(TRContent.ADVANCED_CHAINSAW, energy);
		registration.registerSubtypeInterpreter(TRContent.ADVANCED_JACKHAMMER, energy);
		registration.registerSubtypeInterpreter(TRContent.ROCK_CUTTER, energy);
		registration.registerSubtypeInterpreter(TRContent.INDUSTRIAL_DRILL, energy);
		registration.registerSubtypeInterpreter(TRContent.INDUSTRIAL_CHAINSAW, energy);
		registration.registerSubtypeInterpreter(TRContent.INDUSTRIAL_JACKHAMMER, energy);
		registration.registerSubtypeInterpreter(TRContent.NANOSABER, energy);
		registration.registerSubtypeInterpreter(TRContent.OMNI_TOOL, energy);
		registration.registerSubtypeInterpreter(TRContent.CLOAKING_DEVICE, energy);
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		jeiHelpers = registration.getJeiHelpers();

		registration.addRecipeCategories(new TwoItemToItemCenterRecipeCategory<>(Types.ALLOY_SMELTER));
		registration.addRecipeCategories(new TwoItemToItemRecipeCategory<>(Types.ASSEMBLING_MACHINE));
		registration.addRecipeCategories(new TwoItemToTwoItemRecipeCategory<>(Types.BLAST_FURNACE));
		registration.addRecipeCategories(new TwoItemToFourItemCircleRecipeCategory<>(Types.CENTRIFUGE));
		registration.addRecipeCategories(new TwoItemToItemCenterRecipeCategory<>(Types.CHEMICAL_REACTOR));
		registration.addRecipeCategories(new ItemToItemRecipeCategory<>(Types.COMPRESSOR));
		registration.addRecipeCategories(new TwoItemToThreeItemRecipeCategory<>(Types.DISTILLATION_TOWER));
		registration.addRecipeCategories(new ItemToItemRecipeCategory<>(Types.EXTRACTOR));
		registration.addRecipeCategories(new ItemToFluidRecipeCategory<>(Types.FLUID_REPLICATOR));
		registration.addRecipeCategories(new FusionReactorRecipeCategory(Types.FUSION_REACTOR));
		registration.addRecipeCategories(new ItemToItemRecipeCategory<>(Types.GRINDER));
		registration.addRecipeCategories(new TwoItemToTwoItemRecipeCategory<>(Types.IMPLOSION_COMPRESSOR));
		registration.addRecipeCategories(new TwoItemToFourItemRecipeCategory<>(Types.INDUSTRIAL_ELECTROLYZER));
		registration.addRecipeCategories(new ItemFluidToFourItemRecipeCategory<>(Types.INDUSTRIAL_GRINDER));
		registration.addRecipeCategories(new ItemFluidToThreeItemRecipeCategory<>(Types.INDUSTRIAL_SAWMILL));
		registration.addRecipeCategories(new RollingMachineRecipeCategory(Types.ROLLING_MACHINE));
		registration.addRecipeCategories(new ItemToItemRecipeCategory<>(Types.SCRAPBOX));
		registration.addRecipeCategories(new TwoItemToItemCenterRecipeCategory<>(Types.SOLID_CANNING_MACHINE));
		registration.addRecipeCategories(new ItemToItemRecipeCategory<>(Types.VACUUM_FREEZER));
		registration.addRecipeCategories(new ItemToItemRecipeCategory<>(Types.WIRE_MILL));

		registration.addRecipeCategories(new FluidGeneratorRecipeCategory(Types.THERMAL_GENERATOR));
		registration.addRecipeCategories(new FluidGeneratorRecipeCategory(Types.GAS_GENERATOR, Component.translatable("techreborn:gas_turbine")));
		registration.addRecipeCategories(new FluidGeneratorRecipeCategory(Types.DIESEL_GENERATOR));
		registration.addRecipeCategories(new FluidGeneratorRecipeCategory(Types.SEMI_FLUID_GENERATOR));
		registration.addRecipeCategories(new FluidGeneratorRecipeCategory(Types.PLASMA_GENERATOR));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addRecipes(Types.ALLOY_SMELTER, List.copyOf(ClientRecipes.get().byType(ModRecipes.ALLOY_SMELTER)));
		registration.addRecipes(Types.ASSEMBLING_MACHINE, List.copyOf(ClientRecipes.get().byType(ModRecipes.ASSEMBLING_MACHINE)));
		registration.addRecipes(Types.BLAST_FURNACE, List.copyOf(ClientRecipes.get().byType(ModRecipes.BLAST_FURNACE)));
		registration.addRecipes(Types.CENTRIFUGE, List.copyOf(ClientRecipes.get().byType(ModRecipes.CENTRIFUGE)));
		registration.addRecipes(Types.CHEMICAL_REACTOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.CHEMICAL_REACTOR)));
		registration.addRecipes(Types.COMPRESSOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.COMPRESSOR)));
		registration.addRecipes(Types.DISTILLATION_TOWER, List.copyOf(ClientRecipes.get().byType(ModRecipes.DISTILLATION_TOWER)));
		registration.addRecipes(Types.EXTRACTOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.EXTRACTOR)));
		registration.addRecipes(Types.FLUID_REPLICATOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.FLUID_REPLICATOR)));
		registration.addRecipes(Types.FUSION_REACTOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.FUSION_REACTOR)));
		registration.addRecipes(Types.GRINDER, List.copyOf(ClientRecipes.get().byType(ModRecipes.GRINDER)));
		registration.addRecipes(Types.IMPLOSION_COMPRESSOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.IMPLOSION_COMPRESSOR)));
		registration.addRecipes(Types.INDUSTRIAL_ELECTROLYZER, List.copyOf(ClientRecipes.get().byType(ModRecipes.INDUSTRIAL_ELECTROLYZER)));
		registration.addRecipes(Types.INDUSTRIAL_GRINDER, List.copyOf(ClientRecipes.get().byType(ModRecipes.INDUSTRIAL_GRINDER)));
		registration.addRecipes(Types.INDUSTRIAL_SAWMILL, List.copyOf(ClientRecipes.get().byType(ModRecipes.INDUSTRIAL_SAWMILL)));
		registration.addRecipes(Types.ROLLING_MACHINE, List.copyOf(ClientRecipes.get().byType(ModRecipes.ROLLING_MACHINE)));
		registration.addRecipes(Types.SCRAPBOX, List.copyOf(ClientRecipes.get().byType(ModRecipes.SCRAPBOX)));
		registration.addRecipes(Types.SOLID_CANNING_MACHINE, List.copyOf(ClientRecipes.get().byType(ModRecipes.SOLID_CANNING_MACHINE)));
		registration.addRecipes(Types.VACUUM_FREEZER, List.copyOf(ClientRecipes.get().byType(ModRecipes.VACUUM_FREEZER)));
		registration.addRecipes(Types.WIRE_MILL, List.copyOf(ClientRecipes.get().byType(ModRecipes.WIRE_MILL)));

		registration.addRecipes(Types.THERMAL_GENERATOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.THERMAL_GENERATOR)));
		registration.addRecipes(Types.GAS_GENERATOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.GAS_GENERATOR)));
		registration.addRecipes(Types.DIESEL_GENERATOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.DIESEL_GENERATOR)));
		registration.addRecipes(Types.SEMI_FLUID_GENERATOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.SEMI_FLUID_GENERATOR)));
		registration.addRecipes(Types.PLASMA_GENERATOR, List.copyOf(ClientRecipes.get().byType(ModRecipes.PLASMA_GENERATOR)));
	}

	@Override
	public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
		registration.addRecipeTransferHandler(new BuiltScreenHandlerTransferInfo<>("rollingmachine", Types.ROLLING_MACHINE, IntStream.range(0, 9)));
		registration.addRecipeTransferHandler(new BuiltScreenHandlerTransferInfo<>("autocraftingtable", RecipeTypes.CRAFTING, IntStream.range(0, 9)));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addCraftingStation(Types.ALLOY_SMELTER, TRContent.Machine.IRON_ALLOY_FURNACE);
		registration.addCraftingStation(RecipeTypes.SMELTING_FUEL, TRContent.Machine.IRON_ALLOY_FURNACE);
		registration.addCraftingStation(Types.ALLOY_SMELTER, TRContent.Machine.ALLOY_SMELTER);
		registration.addCraftingStation(Types.ASSEMBLING_MACHINE, TRContent.Machine.ASSEMBLY_MACHINE);
		registration.addCraftingStation(Types.BLAST_FURNACE, TRContent.Machine.INDUSTRIAL_BLAST_FURNACE);
		registration.addCraftingStation(Types.CENTRIFUGE, TRContent.Machine.INDUSTRIAL_CENTRIFUGE);
		registration.addCraftingStation(Types.CHEMICAL_REACTOR, TRContent.Machine.CHEMICAL_REACTOR);
		registration.addCraftingStation(Types.COMPRESSOR, TRContent.Machine.COMPRESSOR);
		registration.addCraftingStation(Types.DISTILLATION_TOWER, TRContent.Machine.DISTILLATION_TOWER);
		registration.addCraftingStation(Types.EXTRACTOR, TRContent.Machine.EXTRACTOR);
		registration.addCraftingStation(Types.FLUID_REPLICATOR, TRContent.Machine.FLUID_REPLICATOR);
		registration.addCraftingStation(Types.FUSION_REACTOR, TRContent.Machine.FUSION_CONTROL_COMPUTER);
		registration.addCraftingStation(Types.GRINDER, TRContent.Machine.GRINDER);
		registration.addCraftingStation(Types.IMPLOSION_COMPRESSOR, TRContent.Machine.IMPLOSION_COMPRESSOR);
		registration.addCraftingStation(Types.INDUSTRIAL_ELECTROLYZER, TRContent.Machine.INDUSTRIAL_ELECTROLYZER);
		registration.addCraftingStation(Types.INDUSTRIAL_GRINDER, TRContent.Machine.INDUSTRIAL_GRINDER);
		registration.addCraftingStation(Types.INDUSTRIAL_SAWMILL, TRContent.Machine.INDUSTRIAL_SAWMILL);
		registration.addCraftingStation(Types.ROLLING_MACHINE, TRContent.Machine.ROLLING_MACHINE);
		registration.addCraftingStation(Types.SCRAPBOX, TRContent.SCRAP_BOX);
		registration.addCraftingStation(Types.SCRAPBOX, TRContent.Machine.SCRAPBOXINATOR);
		registration.addCraftingStation(Types.SOLID_CANNING_MACHINE, TRContent.Machine.SOLID_CANNING_MACHINE);
		registration.addCraftingStation(Types.VACUUM_FREEZER, TRContent.Machine.VACUUM_FREEZER);
		registration.addCraftingStation(Types.WIRE_MILL, TRContent.Machine.WIRE_MILL);

		registration.addCraftingStation(Types.THERMAL_GENERATOR, TRContent.Machine.THERMAL_GENERATOR);
		registration.addCraftingStation(Types.GAS_GENERATOR, TRContent.Machine.GAS_TURBINE);
		registration.addCraftingStation(Types.DIESEL_GENERATOR, TRContent.Machine.DIESEL_GENERATOR);
		registration.addCraftingStation(Types.SEMI_FLUID_GENERATOR, TRContent.Machine.SEMI_FLUID_GENERATOR);
		registration.addCraftingStation(Types.PLASMA_GENERATOR, TRContent.Machine.PLASMA_GENERATOR);

		registration.addCraftingStation(RecipeTypes.CRAFTING, TRContent.Machine.AUTO_CRAFTING_TABLE);
		registration.addCraftingStation(RecipeTypes.SMELTING, TRContent.Machine.IRON_FURNACE);
		registration.addCraftingStation(RecipeTypes.SMELTING_FUEL, TRContent.Machine.IRON_FURNACE);
		registration.addCraftingStation(RecipeTypes.SMELTING, TRContent.Machine.ELECTRIC_FURNACE);

		registration.addCraftingStation(RecipeTypes.SMELTING_FUEL, TRContent.Machine.SOLID_FUEL_GENERATOR);
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		registration.addRecipeClickArea(GuiAlloyFurnace.class, 158, 5, 12, 12, Types.ALLOY_SMELTER, RecipeTypes.SMELTING_FUEL);
		registration.addRecipeClickArea(GuiAlloySmelter.class, 158, 5, 12, 12, Types.ALLOY_SMELTER);
		registration.addRecipeClickArea(GuiAssemblingMachine.class, 158, 5, 12, 12, Types.ASSEMBLING_MACHINE);
		registration.addRecipeClickArea(GuiBlastFurnace.class, 158, 5, 12, 12, Types.BLAST_FURNACE);
		registration.addRecipeClickArea(GuiCentrifuge.class, 158, 5, 12, 12, Types.CENTRIFUGE);
		registration.addRecipeClickArea(GuiChemicalReactor.class, 158, 5, 12, 12, Types.CHEMICAL_REACTOR);
		registration.addRecipeClickArea(GuiCompressor.class, 158, 5, 12, 12, Types.COMPRESSOR);
		registration.addRecipeClickArea(GuiDistillationTower.class, 158, 5, 12, 12, Types.DISTILLATION_TOWER);
		registration.addRecipeClickArea(GuiExtractor.class, 158, 5, 12, 12, Types.EXTRACTOR);
		registration.addRecipeClickArea(GuiFluidReplicator.class, 158, 5, 12, 12, Types.FLUID_REPLICATOR);
		registration.addRecipeClickArea(GuiFusionReactor.class, 158, 5, 12, 12, Types.FUSION_REACTOR);
		registration.addRecipeClickArea(GuiGrinder.class, 158, 5, 12, 12, Types.GRINDER);
		registration.addRecipeClickArea(GuiImplosionCompressor.class, 158, 5, 12, 12, Types.IMPLOSION_COMPRESSOR);
		registration.addRecipeClickArea(GuiIndustrialElectrolyzer.class, 158, 5, 12, 12, Types.INDUSTRIAL_ELECTROLYZER);
		registration.addRecipeClickArea(GuiIndustrialGrinder.class, 158, 5, 12, 12, Types.INDUSTRIAL_GRINDER);
		registration.addRecipeClickArea(GuiIndustrialSawmill.class, 158, 5, 12, 12, Types.INDUSTRIAL_SAWMILL);
		registration.addRecipeClickArea(GuiRollingMachine.class, 158, 5, 12, 12, Types.ROLLING_MACHINE);
		registration.addRecipeClickArea(GuiScrapboxinator.class, 158, 5, 12, 12, Types.SCRAPBOX);
		registration.addRecipeClickArea(GuiSolidCanningMachine.class, 158, 5, 12, 12, Types.SOLID_CANNING_MACHINE);
		registration.addRecipeClickArea(GuiVacuumFreezer.class, 158, 5, 12, 12, Types.VACUUM_FREEZER);
		registration.addRecipeClickArea(GuiWireMill.class, 158, 5, 12, 12, Types.WIRE_MILL);

		registration.addRecipeClickArea(GuiThermalGenerator.class, 158, 5, 12, 12, Types.THERMAL_GENERATOR);
		registration.addRecipeClickArea(GuiGasTurbine.class, 158, 5, 12, 12, Types.GAS_GENERATOR);
		registration.addRecipeClickArea(GuiDieselGenerator.class, 158, 5, 12, 12, Types.DIESEL_GENERATOR);
		registration.addRecipeClickArea(GuiSemifluidGenerator.class, 158, 5, 12, 12, Types.SEMI_FLUID_GENERATOR);
		registration.addRecipeClickArea(GuiPlasmaGenerator.class, 158, 5, 12, 12, Types.PLASMA_GENERATOR);

		registration.addRecipeClickArea(GuiAutoCrafting.class, 158, 18, 12, 12, RecipeTypes.CRAFTING);
		registration.addRecipeClickArea(GuiIronFurnace.class, 158, 5, 12, 12, RecipeTypes.SMELTING, RecipeTypes.SMELTING_FUEL);
		registration.addRecipeClickArea(GuiElectricFurnace.class, 158, 5, 12, 12, RecipeTypes.SMELTING);

		registration.addRecipeClickArea(GuiGenerator.class, 158, 5, 12, 12, RecipeTypes.SMELTING_FUEL);

		registration.addGenericGuiContainerHandler(GuiBase.class, new GuiBaseExtraAreaHandler());

		RecipeClickAreaRenderable.clearEntries();

		RecipeClickAreaRenderable.addEntry(GuiAlloyFurnace.class);
		RecipeClickAreaRenderable.addEntry(GuiAlloySmelter.class);
		RecipeClickAreaRenderable.addEntry(GuiAssemblingMachine.class);
		RecipeClickAreaRenderable.addEntry(GuiBlastFurnace.class);
		RecipeClickAreaRenderable.addEntry(GuiCentrifuge.class);
		RecipeClickAreaRenderable.addEntry(GuiChemicalReactor.class);
		RecipeClickAreaRenderable.addEntry(GuiCompressor.class);
		RecipeClickAreaRenderable.addEntry(GuiDistillationTower.class);
		RecipeClickAreaRenderable.addEntry(GuiExtractor.class);
		RecipeClickAreaRenderable.addEntry(GuiFluidReplicator.class);
		RecipeClickAreaRenderable.addEntry(GuiFusionReactor.class);
		RecipeClickAreaRenderable.addEntry(GuiGrinder.class);
		RecipeClickAreaRenderable.addEntry(GuiImplosionCompressor.class);
		RecipeClickAreaRenderable.addEntry(GuiIndustrialElectrolyzer.class);
		RecipeClickAreaRenderable.addEntry(GuiIndustrialGrinder.class);
		RecipeClickAreaRenderable.addEntry(GuiIndustrialSawmill.class);
		RecipeClickAreaRenderable.addEntry(GuiRollingMachine.class);
		RecipeClickAreaRenderable.addEntry(GuiScrapboxinator.class);
		RecipeClickAreaRenderable.addEntry(GuiSolidCanningMachine.class);
		RecipeClickAreaRenderable.addEntry(GuiVacuumFreezer.class);
		RecipeClickAreaRenderable.addEntry(GuiWireMill.class);

		RecipeClickAreaRenderable.addEntry(GuiThermalGenerator.class);
		RecipeClickAreaRenderable.addEntry(GuiGasTurbine.class);
		RecipeClickAreaRenderable.addEntry(GuiDieselGenerator.class);
		RecipeClickAreaRenderable.addEntry(GuiSemifluidGenerator.class);
		RecipeClickAreaRenderable.addEntry(GuiPlasmaGenerator.class);

		RecipeClickAreaRenderable.addEntry(GuiAutoCrafting.class, 158, 18);
		RecipeClickAreaRenderable.addEntry(GuiIronFurnace.class);
		RecipeClickAreaRenderable.addEntry(GuiElectricFurnace.class);

		RecipeClickAreaRenderable.addEntry(GuiGenerator.class);
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		JEIPlugin.jeiRuntime = jeiRuntime;
	}
}
