/*
 * This file is part of RebornCore, licensed under the MIT License (MIT).
 *
 * Copyright (c) 2020 TeamReborn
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

package reborncore.common.fluid;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import reborncore.common.fluid.container.FluidInstance;
import reborncore.common.util.Tank;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class FluidUtils {

	@NonNull
	public static Fluid fluidFromBlock(Block block) {
		if (block instanceof LiquidBlock fluidBlock) {
			return fluidBlock.fluid;
		}

		return Fluids.EMPTY;
	}

	public static List<Fluid> getAllFluids() {
		return BuiltInRegistries.FLUID.stream().collect(Collectors.toList());
	}

	public static boolean drainContainers(Tank tank, Container inventory, int inputSlot, int outputSlot) {
		return drainContainers(tank, inventory, inputSlot, outputSlot, false);
	}

	public static boolean drainContainers(Tank tank, Container inventory, int inputSlot, int outputSlot, boolean voidFluid) {
		ResourceHandler<FluidResource> itemStorage = getItemFluidStorage(inventory, inputSlot, outputSlot);

		if (voidFluid) {
			// Just extract as much as we can
			try (Transaction tx = Transaction.openRoot()) {
				boolean didSomething = false;
				for (int index = 0; index < itemStorage.size(); index++) {
					FluidResource resource = itemStorage.getResource(index);
					if (resource.isEmpty()) continue;

					didSomething = didSomething | itemStorage.extract(index, resource, Integer.MAX_VALUE, tx) > 0;
				}
				tx.commit();
				return didSomething;
			}
		} else {
			return ResourceHandlerUtil.move(itemStorage, tank, fv -> true, Integer.MAX_VALUE, null) > 0;
		}
	}

	public static boolean fillContainers(Tank source, Container inventory, int inputSlot, int outputSlot) {
		return ResourceHandlerUtil.move(
				source,
				getItemFluidStorage(inventory, inputSlot, outputSlot),
				fv -> true,
				Integer.MAX_VALUE,
				null
		) > 0;
	}

	private static ResourceHandler<FluidResource> getItemFluidStorage(Container inventory, int inputSlot, int outputSlot) {
		ResourceHandler<ItemResource> invWrapper = VanillaContainerWrapper.of(inventory);
		// The container is the input slot; whatever it turns into goes to the output slot
		ItemAccess access = new ItemAccess() {
			@Override
			public ItemResource getResource() {
				return invWrapper.getResource(inputSlot);
			}

			@Override
			public int getAmount() {
				return invWrapper.getAmountAsInt(inputSlot);
			}

			@Override
			public int insert(ItemResource resource, int amount, TransactionContext transaction) {
				// Don't allow insertion in the input slot
				return invWrapper.insert(outputSlot, resource, amount, transaction);
			}

			@Override
			public int extract(ItemResource resource, int amount, TransactionContext transaction) {
				return invWrapper.extract(inputSlot, resource, amount, transaction);
			}
		};
		if (access.getResource().isEmpty()) {
			return EmptyResourceHandler.instance();
		}
		ResourceHandler<FluidResource> storage = access.getCapability(Capabilities.Fluid.ITEM);
		return storage != null ? storage : EmptyResourceHandler.instance();
	}

	/**
	 * @return The fluid handler of a copy of the stack, to look at what it holds, or null if it isn't a fluid container.
	 */
	public static @Nullable ResourceHandler<FluidResource> getConstantItemFluidStorage(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		return ItemAccess.forStack(stack.copy()).getCapability(Capabilities.Fluid.ITEM);
	}

	public static boolean fluidEquals(Fluid fluid, Fluid fluid1) {
		return fluid == fluid1;
	}

	public static boolean isContainer(ItemStack stack) {
		return getConstantItemFluidStorage(stack) != null;
	}

	public static boolean isContainerEmpty(ItemStack stack) {
		var fluidStorage = getConstantItemFluidStorage(stack);
		if (fluidStorage == null) return false;

		for (int index = 0; index < fluidStorage.size(); index++) {
			if (!fluidStorage.getResource(index).isEmpty() && fluidStorage.getAmountAsLong(index) > 0) {
				return false;
			}
		}

		return true;
	}

	public static boolean containsMatchingFluid(ItemStack stack, Predicate<Fluid> predicate) {
		var fluidStorage = getConstantItemFluidStorage(stack);
		if (fluidStorage == null) return false;

		for (int index = 0; index < fluidStorage.size(); index++) {
			FluidResource resource = fluidStorage.getResource(index);
			if (!resource.isEmpty() && fluidStorage.getAmountAsLong(index) > 0 && predicate.test(resource.getFluid())) {
				return true;
			}
		}

		return false;
	}

	@Deprecated
	public static boolean interactWithFluidHandler(Player playerIn, Tank tank) {
		// TODO
		return false;
	}

	public static String getFluidName(FluidInstance fluidInstance) {
		return getFluidName(fluidInstance.fluid());
	}

	public static String getFluidName(Fluid fluid) {
		return Component.translatable(fluid.defaultFluidState().createLegacyBlock().getBlock().getDescriptionId()).getString();
	}
}
