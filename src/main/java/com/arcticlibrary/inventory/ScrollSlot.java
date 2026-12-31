//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.inventory;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

/** One on-screen cell of a big inventory. Which real slot it shows depends on the scroll position. */
public class ScrollSlot extends Slot {
	private final Inventory backing;
	private final ScrollableInventoryHandler handler;
	private final int visibleIndex;

	public ScrollSlot(Inventory backing, ScrollableInventoryHandler handler, int visibleIndex, int x, int y) {
		super(backing, visibleIndex, x, y);
		this.backing = backing;
		this.handler = handler;
		this.visibleIndex = visibleIndex;
	}

	private int realIndex() {
		return (int)Math.floor(handler.getScrollRow()) * ScrollableInventoryHandler.COLUMNS + visibleIndex;
	}

	/** The last row can be only partly filled. Cells past the end don't exist. */
	private boolean exists() {
		return realIndex() < handler.getTotalSlots();
	}

	private boolean existsInBacking() {
		return realIndex() < backing.size();
	}

	@Override
	public ItemStack getStack() {
		return exists() && existsInBacking() ? backing.getStack(realIndex()) : ItemStack.EMPTY;
	}

	@Override
	public boolean hasStack() {
		return !getStack().isEmpty();
	}

	@Override
	public void setStack(ItemStack stack) {
		setStackNoCallbacks(stack);
		markDirty();
	}

	@Override
	public void setStackNoCallbacks(ItemStack stack) {
		if (exists() && existsInBacking()) backing.setStack(realIndex(), stack);
	}

	@Override
	public ItemStack takeStack(int amount) {
		return exists() && existsInBacking() ? backing.removeStack(realIndex(), amount) : ItemStack.EMPTY;
	}

	@Override
	public boolean canInsert(ItemStack stack) {
		return exists();
	}

	@Override
	public int getMaxItemCount() {
		return backing.getMaxCountPerStack();
	}

	@Override
	public void markDirty() {
		backing.markDirty();
	}
}
