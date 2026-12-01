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

package techreborn.blockentity.transformers;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;
import reborncore.api.IListInfoProvider;
import reborncore.api.IToolDrop;
import reborncore.common.blockentity.MachineBaseBlockEntity;
import reborncore.common.powerSystem.PowerAcceptorBlockEntity;
import reborncore.common.powerSystem.PowerSystem;
import reborncore.common.powerSystem.RcEnergyTier;
import reborncore.common.screen.BuiltScreenHandler;
import reborncore.common.screen.BuiltScreenHandlerProvider;
import reborncore.common.screen.builder.ScreenHandlerBuilder;
import reborncore.common.screen.builder.SyncedObjectTypes;
import reborncore.common.util.StringUtils;
import team.reborn.energy.api.EnergyStorage;
import techreborn.blocks.transformers.BlockTransformer;
import techreborn.config.TechRebornConfig;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Created by Rushmead
 */
public class TransformerBlockEntity extends PowerAcceptorBlockEntity implements IToolDrop, IListInfoProvider, BuiltScreenHandlerProvider {

	/**
	 * Number of ticks the measured transfer rates are averaged over.
	 */
	private static final int FLOW_WINDOW = 20;

	public final String name;
	public final Block wrenchDrop;
	public final RcEnergyTier inputTier;
	public final RcEnergyTier outputTier;
	public final int maxInput;
	public final int maxOutput;
	public final int maxStorage;

	// Energy that went in and out of the transformer, counted on commit so simulations don't show up
	private final FlowCounter insertedCounter = new FlowCounter();
	private final FlowCounter extractedCounter = new FlowCounter();
	private final EnergyStorage[] countingStorages = new EnergyStorage[7];
	private int flowTicks = 0;
	// Average EU/t over the last window, synced to the GUI
	private long inputRate = 0;
	private long outputRate = 0;
	// Synced so the GUI shows the right faces, whatever the client's own config says
	private boolean ic2Style = false;

	public TransformerBlockEntity(BlockEntityType<?> blockEntityType, BlockPos pos, BlockState state, String name, Block wrenchDrop, RcEnergyTier tier) {
		super(blockEntityType, pos, state);
		this.wrenchDrop = wrenchDrop;
		this.inputTier = tier;
		if (tier != RcEnergyTier.MICRO) {
			outputTier = RcEnergyTier.values()[tier.ordinal() - 1];
		} else {
			outputTier = RcEnergyTier.MICRO;
		}
		this.name = name;
		this.maxInput = tier.getMaxInput();
		this.maxOutput = tier.getMaxOutput();
		this.maxStorage = tier.getMaxInput() * 2;

	}

	// PowerAcceptorBlockEntity
	@Override
	public EnergyStorage getSideEnergyStorage(@Nullable Direction side) {
		int index = side == null ? 6 : side.get3DDataValue();
		if (countingStorages[index] == null) {
			countingStorages[index] = new CountingEnergyStorage(super.getSideEnergyStorage(side));
		}
		return countingStorages[index];
	}

	@Override
	public void tick(Level level, BlockPos pos, BlockState state, MachineBaseBlockEntity blockEntity) {
		super.tick(level, pos, state, blockEntity);
		if (!(level instanceof ServerLevel)) {
			return;
		}

		ic2Style = TechRebornConfig.IC2TransformersStyle.get();
		if (++flowTicks >= FLOW_WINDOW) {
			inputRate = insertedCounter.amount / flowTicks;
			outputRate = extractedCounter.amount / flowTicks;
			insertedCounter.amount = 0;
			extractedCounter.amount = 0;
			flowTicks = 0;
		}
	}

	@Override
	protected boolean canAcceptEnergy(@Nullable Direction side) {
		if (side == null) {
			return true;
		}
		if (TechRebornConfig.IC2TransformersStyle.get()) {
			return getFacing() == side;
		}
		return getFacing() != side;
	}

	@Override
	protected boolean canProvideEnergy(@Nullable Direction side) {
		if (side == null) {
			return true;
		}
		if (TechRebornConfig.IC2TransformersStyle.get()) {
			return getFacing() != side;
		}
		return getFacing() == side;
	}

	@Override
	public long getBaseMaxPower() {
		return maxStorage;
	}

	@Override
	public long getBaseMaxOutput() {
		return outputTier.getMaxOutput();
	}

	@Override
	public long getBaseMaxInput() {
		return inputTier.getMaxInput();
	}

	@Override
	public void checkTier() {
		//Nope
	}

	// MachineBaseBlockEntity
	@Override
	public Direction getFacingEnum() {
		if (level == null) {
			return null;
		}
		Block block = level.getBlockState(worldPosition).getBlock();
		if (block instanceof BlockTransformer) {
			return ((BlockTransformer) block).getFacing(level.getBlockState(worldPosition));
		}
		return null;
	}

	@Override
	public boolean canBeUpgraded() {
		return false;
	}

	// IToolDrop
	@Override
	public ItemStack getToolDrop(Player playerIn) {
		return new ItemStack(wrenchDrop);
	}

	// BuiltScreenHandlerProvider
	@Override
	public BuiltScreenHandler createScreenHandler(int syncID, Player player) {
		return new ScreenHandlerBuilder("transformer").blockEntity(this)
				.syncEnergyValue()
				.sync(SyncedObjectTypes.VAR_LONG, this::getInputRate, this::setInputRate)
				.sync(SyncedObjectTypes.VAR_LONG, this::getOutputRate, this::setOutputRate)
				.sync(SyncedObjectTypes.BOOL, this::isIc2Style, this::setIc2Style)
				.addInventory().create(this, syncID);
	}

	/**
	 * @return average EU/t that went into the transformer over the last second
	 */
	public long getInputRate() {
		return inputRate;
	}

	public void setInputRate(long inputRate) {
		this.inputRate = inputRate;
	}

	/**
	 * @return average EU/t that left the transformer over the last second
	 */
	public long getOutputRate() {
		return outputRate;
	}

	public void setOutputRate(long outputRate) {
		this.outputRate = outputRate;
	}

	/**
	 * @return true when the front face is the input (IC2 style), false when it is the output
	 */
	public boolean isIc2Style() {
		return ic2Style;
	}

	public void setIc2Style(boolean ic2Style) {
		this.ic2Style = ic2Style;
	}

	/**
	 * Running total of energy moved, rolled back with the transaction that moved it.
	 */
	private static final class FlowCounter extends SnapshotJournal<Long> {
		private long amount = 0;

		void add(long value, TransactionContext transaction) {
			updateSnapshots(transaction);
			amount += value;
		}

		@Override
		protected Long createSnapshot() {
			return amount;
		}

		@Override
		protected void revertToSnapshot(Long snapshot) {
			amount = snapshot;
		}
	}

	/**
	 * A side of the transformer's energy storage that counts what goes through it.
	 */
	private final class CountingEnergyStorage implements EnergyStorage {
		private final EnergyStorage delegate;

		private CountingEnergyStorage(EnergyStorage delegate) {
			this.delegate = delegate;
		}

		@Override
		public boolean supportsInsertion() {
			return delegate.supportsInsertion();
		}

		@Override
		public long insert(long maxAmount, TransactionContext transaction) {
			long inserted = delegate.insert(maxAmount, transaction);
			if (inserted > 0) {
				insertedCounter.add(inserted, transaction);
			}
			return inserted;
		}

		@Override
		public boolean supportsExtraction() {
			return delegate.supportsExtraction();
		}

		@Override
		public long extract(long maxAmount, TransactionContext transaction) {
			long extracted = delegate.extract(maxAmount, transaction);
			if (extracted > 0) {
				extractedCounter.add(extracted, transaction);
			}
			return extracted;
		}

		@Override
		public long getAmount() {
			return delegate.getAmount();
		}

		@Override
		public long getCapacity() {
			return delegate.getCapacity();
		}
	}

	// IListInfoProvider
	@Override
	public void addInfo(List<Component> info, boolean isReal, boolean hasData) {
		info.add(
				Component.translatable("reborncore.tooltip.energy.inputRate")
						.withStyle(ChatFormatting.GRAY)
						.append(": ")
						.append(PowerSystem.getLocalizedPower(getMaxInput(null)))
						.withStyle(ChatFormatting.GOLD)
		);
		info.add(
				Component.translatable("techreborn.tooltip.input_tier")
						.withStyle(ChatFormatting.GRAY)
						.append(": ")
						.append(StringUtils.toFirstCapitalAllLowercase(inputTier.toString()))
						.withStyle(ChatFormatting.GOLD)
		);
		info.add(
				Component.translatable("reborncore.tooltip.energy.outputRate")
						.withStyle(ChatFormatting.GRAY)
						.append(": ")
						.append(PowerSystem.getLocalizedPower(getMaxOutput(null)))
						.withStyle(ChatFormatting.GOLD)
		);
		info.add(
				Component.translatable("techreborn.tooltip.output_tier")
						.withStyle(ChatFormatting.GRAY)
						.append(": ")
						.append(StringUtils.toFirstCapitalAllLowercase(outputTier.toString()))
						.withStyle(ChatFormatting.GOLD)
		);
	}
}
