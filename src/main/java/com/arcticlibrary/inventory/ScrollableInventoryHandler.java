//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.inventory;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/**
 * Menu for any inventory, however big. Shows {@link #VISIBLE_ROWS} rows and scrolls over the rest.
 * Use it from a mob: {@code return new ScrollableInventoryHandler(syncId, playerInventory, this);}
 */
public class ScrollableInventoryHandler extends ScreenHandler {
	public static final int COLUMNS = 9;
	public static final int VISIBLE_ROWS = 5;
	public static final int VISIBLE_SLOTS = COLUMNS * VISIBLE_ROWS;
	public static final int BUFFER_ROWS = 1;
	public static final int STORAGE_SLOTS = COLUMNS * (VISIBLE_ROWS + BUFFER_ROWS);
	/** Hard cap on slots shown (1000 rows). */
	public static final int MAX_SLOTS = COLUMNS * 1000;

	public final PlayerEntity opener;
	private final Inventory backing;
	/** Synced to the client so the scrollbar knows how long the inventory is. */
	private final Property totalSlots = Property.create();
	private double scrollRow = 0;
	private double targetScrollRow = 0;

	/** Client side: the server fills in the slots and the size. */
	public ScrollableInventoryHandler(int syncId, PlayerInventory playerInventory) {
		this(null, syncId, playerInventory, new SimpleInventory(MAX_SLOTS));
	}
	public ScrollableInventoryHandler(PlayerEntity player, int syncId, PlayerInventory playerInventory) {
		this(player, syncId, playerInventory, new SimpleInventory(MAX_SLOTS));
	}

	public ScrollableInventoryHandler(PlayerEntity player, int syncId, PlayerInventory playerInventory, Inventory backing) {
		super(ArcticScreenHandlers.SCROLLABLE_INVENTORY, syncId);
		this.backing = backing;
		this.opener = player;
		this.totalSlots.set(Math.min(backing.size(), MAX_SLOTS));
		this.addProperty(this.totalSlots);

		for (int row = 0; row < VISIBLE_ROWS + BUFFER_ROWS; row++) {
			for (int col = 0; col < COLUMNS; col++) {
				this.addSlot(new ScrollSlot(backing, this, col + row * COLUMNS, 8 + col * 18, 18 + row * 18));
			}
		}

		int playerY = 18 + VISIBLE_ROWS * 18 + 13;
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, playerY + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.addSlot(new Slot(playerInventory, col, 8 + col * 18, playerY + 58));
		}
	}

	public int getTotalSlots() {
		return totalSlots.get();
	}

	public int getTotalRows() {
		return (getTotalSlots() + COLUMNS - 1) / COLUMNS;
	}

	public int getMaxScrollRow() {
		return Math.max(0, getTotalRows() - VISIBLE_ROWS);
	}
	// t
	public double getScrollRow() {
		return scrollRow;
	}

	public double getTargetScrollRow() {
		return targetScrollRow;
	}

	public void setScrollRow(double row) {
		scrollRow = Math.max(0, Math.min(getMaxScrollRow(), row));
		targetScrollRow = scrollRow;
	}

	public void setTargetScrollRow(double row) {
		targetScrollRow = Math.max(0, Math.min(getMaxScrollRow(), row));
	}

	public void tickScroll() {
		double difference = targetScrollRow - scrollRow;

		if (Math.abs(difference) < 0.001) {
			scrollRow = targetScrollRow;
			return;
		}

		scrollRow += difference * 0.25;
	}

	public double getScrollFraction() {
		return scrollRow - Math.floor(scrollRow);
	}
	public void updateClientScroll(double row) {
		setTargetScrollRow(row);
	}
	// t2

	/** Server side: scroll, then resend every slot so the client shows the new rows. */
	public void scrollToAndSync(double row) {
		setScrollRow(row);
		syncState();
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (slot == null || !slot.hasStack()) return ItemStack.EMPTY;

		ItemStack stack = slot.getStack();
		ItemStack original = stack.copy();
		if (slotIndex < VISIBLE_SLOTS) {
			if (!this.insertItem(stack, VISIBLE_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
		} else if (!insertIntoStorage(stack)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
		else slot.markDirty();
		return original;
	}

	/** Fills matching stacks first, then empty slots, across the whole inventory (not just what's on screen). */
	private boolean insertIntoStorage(ItemStack stack) {
		int before = stack.getCount();
		int size = Math.min(backing.size(), MAX_SLOTS);
		int max = Math.min(stack.getMaxCount(), backing.getMaxCountPerStack());
		for (int i = 0; i < size && !stack.isEmpty(); i++) {
			ItemStack target = backing.getStack(i);
			if (!target.isEmpty() && target.getCount() < max && ItemStack.areItemsAndComponentsEqual(target, stack)) {
				int moved = Math.min(max - target.getCount(), stack.getCount());
				target.increment(moved);
				stack.decrement(moved);
			}
		}
		for (int i = 0; i < size && !stack.isEmpty(); i++) {
			if (backing.getStack(i).isEmpty() && backing.isValid(i, stack)) {
				backing.setStack(i, stack.split(Math.min(max, stack.getCount())));
			}
		}
		backing.markDirty();
		return stack.getCount() < before;
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return backing.canPlayerUse(player);
	}
}
