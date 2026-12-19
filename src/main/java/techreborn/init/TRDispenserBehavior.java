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

import com.mojang.serialization.MapCodec;
import reborncore.common.crafting.RecipeUtils;
import reborncore.common.fluid.container.ItemFluidInfo;
import techreborn.TechReborn;
import techreborn.config.TechRebornConfig;
import techreborn.items.CellItem;
import techreborn.recipe.recipes.ScrapBoxRecipe;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Created by drcrazy on 10-Jan-20 for TechReborn-1.15.
 * <p>
 * Since 26.4 dispensers are data driven: items name a behavior list (data/techreborn/dispense_behavior) in their
 * properties, and the lists use the behavior types registered here. Tech Reborn's fluid buckets use vanilla's
 * {@code minecraft:filled_bucket}.
 */
public class TRDispenserBehavior {

	public static final ResourceKey<List<DispenseBehavior>> SCRAP_BOX = key("scrap_box");
	public static final ResourceKey<List<DispenseBehavior>> CELL = key("cell");

	/**
	 * Registers the behavior types (from the block register event, when every registry is open).
	 */
	public static void register() {
		Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, id("scrap_box"), ScrapBoxBehavior.MAP_CODEC);
		Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, id("cell"), CellBehavior.MAP_CODEC);
	}

	private static ResourceKey<List<DispenseBehavior>> key(String name) {
		return ResourceKey.create(Registries.DISPENSE_BEHAVIOR, id(name));
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath(TechReborn.MOD_ID, name);
	}

	/**
	 * Opens a scrap box and drops what came out (when the config allows it; otherwise the box is dropped as is).
	 */
	public static final class ScrapBoxBehavior implements DispenseBehavior {
		public static final ScrapBoxBehavior INSTANCE = new ScrapBoxBehavior();
		public static final MapCodec<ScrapBoxBehavior> MAP_CODEC = MapCodec.unit(INSTANCE);

		private ScrapBoxBehavior() {
		}

		@Override
		public DispenseResult execute(BlockSource pointer, ItemStack stack) {
			if (!TechRebornConfig.dispenseScrapboxes.get()) {
				return DispenseResult.failure();
			}
			List<ScrapBoxRecipe> scrapboxRecipeList = RecipeUtils.getRecipes(pointer.level(), ModRecipes.SCRAPBOX);
			if (scrapboxRecipeList.isEmpty()) {
				return DispenseResult.failure();
			}
			int random = RandomSource.create().nextInt(scrapboxRecipeList.size());
			ItemStack out = scrapboxRecipeList.get(random).outputs().getFirst().create();
			stack.split(1);

			DropItemDispenseBehavior.spawnItem(pointer, out);
			return DispenseResult.success(stack);
		}

		@Override
		public MapCodec<ScrapBoxBehavior> codec() {
			return MAP_CODEC;
		}
	}

	/**
	 * Fills an empty cell from the fluid in front of the dispenser, or places a full cell's fluid there.
	 */
	public static final class CellBehavior implements DispenseBehavior {
		public static final CellBehavior INSTANCE = new CellBehavior();
		public static final MapCodec<CellBehavior> MAP_CODEC = MapCodec.unit(INSTANCE);

		private CellBehavior() {
		}

		@Override
		public DispenseResult execute(BlockSource pointer, ItemStack stack) {
			if (!(stack.getItem() instanceof CellItem cell)) {
				return DispenseResult.failure();
			}
			ServerLevel level = pointer.level();
			BlockPos blockPos = pointer.pos().relative(pointer.state().getValue(DispenserBlock.FACING));
			BlockState blockState = level.getBlockState(blockPos);
			if (cell.getCellFluid() == Fluids.EMPTY) {
				// fill cell
				if (!(blockState.getBlock() instanceof BucketPickup pickup)) {
					return DispenseResult.failure();
				}
				ItemStack fluidContainer = pickup.pickupBlock(null, level, blockPos, blockState);
				Fluid fluid = null;
				if (fluidContainer.getItem() instanceof ItemFluidInfo) {
					fluid = ((ItemFluidInfo) fluidContainer.getItem()).getFluid(fluidContainer);
				} else {
					TechReborn.LOGGER.debug("Could not get Fluid from ItemStack " + fluidContainer.getItem());
				}
				if (!(fluid instanceof FlowingFluid)) {
					return DispenseResult.failure();
				}
				return DispenseBehavior.consumeWithRemainder(pointer, stack, TRContent.Cells.getCellByFluid(fluid).getStack());
			}
			// drain cell
			if (cell.placeFluid(null, level, blockPos, null, stack)) {
				return DispenseBehavior.consumeWithRemainder(pointer, stack, cell.getEmpty());
			}
			return DispenseResult.success(stack);
		}

		@Override
		public MapCodec<CellBehavior> codec() {
			return MAP_CODEC;
		}
	}
}
