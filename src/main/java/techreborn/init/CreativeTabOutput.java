package techreborn.init;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * Fabric's creative tab output (accept, insertAfter, insertBefore), which {@link TRItemGroup} is written for,
 * on NeoForge's {@link BuildCreativeModeTabContentsEvent}. Like Fabric, an entry whose anchor isn't in the tab goes at
 * the end, and an entry that is already in the tab is skipped (NeoForge would throw).
 */
final class CreativeTabOutput {
	private static final CreativeModeTab.TabVisibility VISIBILITY = CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;

	private final BuildCreativeModeTabContentsEvent event;

	CreativeTabOutput(BuildCreativeModeTabContentsEvent event) {
		this.event = event;
	}

	CreativeModeTab.ItemDisplayParameters getContext() {
		return event.getParameters();
	}

	boolean shouldShowOpRestrictedItems() {
		return event.hasPermissions();
	}

	void accept(ItemLike item) {
		accept(new ItemStack(item));
	}

	void accept(ItemStack stack) {
		if (!stack.isEmpty() && !contains(stack)) {
			event.accept(stack, VISIBILITY);
		}
	}

	void insertAfter(ItemLike after, ItemLike... items) {
		insertAfter(new ItemStack(after), stacks(items));
	}

	void insertAfter(ItemLike after, ItemStack... stacks) {
		insertAfter(new ItemStack(after), stacks);
	}

	void insertAfter(ItemStack after, ItemStack... stacks) {
		ItemStack anchor = after;
		for (ItemStack stack : stacks) {
			if (stack.isEmpty() || contains(stack)) {
				continue;
			}
			if (hasAnchor(anchor)) {
				event.insertAfter(anchor, stack, VISIBILITY);
			} else {
				event.accept(stack, VISIBILITY);
			}
			// The next one goes after this one, keeping their order
			anchor = stack;
		}
	}

	void insertBefore(ItemLike before, ItemLike... items) {
		insertBefore(new ItemStack(before), stacks(items));
	}

	void insertBefore(ItemLike before, ItemStack... stacks) {
		insertBefore(new ItemStack(before), stacks);
	}

	void insertBefore(ItemStack before, ItemStack... stacks) {
		for (ItemStack stack : stacks) {
			if (stack.isEmpty() || contains(stack)) {
				continue;
			}
			// Each one goes right before the anchor, so they keep their order
			if (hasAnchor(before)) {
				event.insertBefore(before, stack, VISIBILITY);
			} else {
				event.accept(stack, VISIBILITY);
			}
		}
	}

	private boolean hasAnchor(ItemStack anchor) {
		return !anchor.isEmpty() && event.getParentEntries().contains(anchor) && event.getSearchEntries().contains(anchor);
	}

	private boolean contains(ItemStack stack) {
		return event.getParentEntries().contains(stack) || event.getSearchEntries().contains(stack);
	}

	private static ItemStack[] stacks(ItemLike[] items) {
		ItemStack[] stacks = new ItemStack[items.length];
		for (int i = 0; i < items.length; i++) {
			stacks[i] = new ItemStack(items[i]);
		}
		return stacks;
	}
}
