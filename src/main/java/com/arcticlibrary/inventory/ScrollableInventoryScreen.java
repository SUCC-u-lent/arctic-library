//Human Made, AI Edited (0 created, 2 deleted, 10 modified)
package com.arcticlibrary.inventory;

import com.mojang.blaze3d.systems.RenderSystem;
import com.arcticlibrary.ArcticLibrary;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.MathHelper;

/** Chest-style menu with a scrollbar on the right. Wheel, click the bar, or drag the handle. */
public class ScrollableInventoryScreen extends HandledScreen<ScrollableInventoryHandler> implements ScrollableInventoryScreenAccess {
	private static final Identifier BACKGROUND = ArcticLibrary.id("textures/gui/container/generic_54_slotless_scrollable.png");
	private static final Identifier SCROLLBAR = ArcticLibrary.id("textures/gui/container/generic_scrollbar.png");
	private static final Identifier HOT_SCROLLBAR = ArcticLibrary.id("textures/gui/container/generic_scrollbar_pressed.png");
	private static final Identifier ROW = ArcticLibrary.id("textures/gui/container/slot_row.png");

	public static final int SCROLL_X = 176;
	public static final int SCROLL_WIDTH = 8;
	public static final int SCROLL_HEIGHT = 16;
	public static final int BAR_X = SCROLL_X - (SCROLL_HEIGHT / 2);
	public static final int BAR_Y = 18;
	public static final int BAR_W = 12;
	public static final int BAR_H = (ScrollableInventoryHandler.VISIBLE_ROWS * 18) + (int)(SCROLL_HEIGHT * 1.4f);
	public static final int HANDLE_H = 15;
	private static final int SCROLL_Y = 3;

	private boolean dragging = false;

	public static void register() {
		HandledScreens.register(ArcticScreenHandlers.SCROLLABLE_INVENTORY, ScrollableInventoryScreen::new);
	}

	public ScrollableInventoryScreen(ScrollableInventoryHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 187;
		this.backgroundHeight = 114 + ScrollableInventoryHandler.VISIBLE_ROWS * 18;
		this.playerInventoryTitleY = this.backgroundHeight - 94;
	}

	private boolean canScroll() {
		return handler.getMaxScrollRow() > 0;
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		int rowsHeight = ScrollableInventoryHandler.VISIBLE_ROWS * 18 + 17;
		context.drawTexture(BACKGROUND, x, y, 0, 0, backgroundWidth, rowsHeight);
		context.drawTexture(BACKGROUND, x, y + rowsHeight, 0, 126, backgroundWidth, 96);

		double fraction = handler.getScrollFraction() * 18;
		int slotBaseY = y + BAR_Y;
		context.enableScissor(x,slotBaseY , x + backgroundWidth, y + rowsHeight + 1);
		for (double i = slotBaseY - fraction; i < slotBaseY + rowsHeight; i+=18) {
			context.drawTexture(ROW, x, (int) i, 0, 0, backgroundWidth, 18);
		}

		context.disableScissor();
		if (!canScroll()) return;
		int handleY = y + 3 + handleOffset();
		boolean hot = dragging || isOverHandle(mouseX, mouseY);

		// Progress bar handle
		context.drawTexture(hot ? HOT_SCROLLBAR : SCROLLBAR, x + SCROLL_X, handleY, SCROLL_X, 3, SCROLL_WIDTH, SCROLL_HEIGHT);
	}

	@Override protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		super.drawForeground(context, mouseX, mouseY);
	}

	@Override protected void drawSlot(DrawContext context, Slot slot) {
		if (slot instanceof ScrollSlot) {
			double fraction = handler.getScrollFraction();

			if (fraction > 0.001) {
				int rowsHeight = ScrollableInventoryHandler.VISIBLE_ROWS * 18 + 17;
				int slotBaseY = y + BAR_Y;
				context.enableScissor(x,slotBaseY , x + backgroundWidth, y + rowsHeight + 1);
				context.getMatrices().push();
				try {
					context.getMatrices().translate(0, -fraction * 18, 0);
					super.drawSlot(context, slot);
				} finally {
					context.getMatrices().pop();
					context.disableScissor();
				}
				return;
			}
		}

		super.drawSlot(context, slot);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	private int handleOffset() {
		float progress = (float) handler.getScrollRow() / Math.max(1, handler.getMaxScrollRow());
		return Math.round(progress * (BAR_H - HANDLE_H));
	}

	private boolean isOverTrack(double mouseX, double mouseY) {
		// MinVal = mouseX=295.0, x=120, rx=175.0, mouseY=20.0, y=18, ry=2.0, BAR_X=168, BAR_X+BAR_W=30, BAR_Y=18, BAR_Y+BAR_H=130
		// MaxVal = mouseX=379.0, x=120, rx=259.0, mouseY=13.0, y=18, ry=-5.0, BAR_X=168, BAR_X+BAR_W=30, BAR_Y=18, BAR_Y+BAR_H=130
		int handleX = x + SCROLL_X;
		int handleY = y + SCROLL_Y + handleOffset();

		return mouseX >= handleX
				&& mouseX < handleX + SCROLL_WIDTH
				&& mouseY >= handleY
				&& mouseY < handleY + SCROLL_HEIGHT;
	}

	private boolean isOverHandle(double mouseX, double mouseY) {
		if (!isOverTrack(mouseX, mouseY)) return false;
		double ry = mouseY - y - 3 - handleOffset();
		return ry >= 0 && ry < HANDLE_H;
	}

	/** Scrolls here right away, and tells the server. */
	private void scrollTo(double row) {
		double clamped = Math.max(0, Math.min(handler.getMaxScrollRow(), row));
		if (clamped == handler.getScrollRow()) return;
		handler.setScrollRow(clamped);
		new ScrollInventoryPacket(handler.syncId, clamped).send();
	}

	private void scrollToMouse(double mouseY) {
		double progress = (mouseY - y - SCROLL_Y - HANDLE_H / 2.0) / (BAR_H - HANDLE_H);
		progress = Math.clamp(progress, 0, 1);
		scrollTo(progress * handler.getMaxScrollRow());
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0 && canScroll() && isOverTrack(mouseX, mouseY)) {
			dragging = true;
			scrollToMouse(mouseY);
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
		if (dragging) {
			scrollToMouse(mouseY);
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (button == 0) dragging = false;
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (!canScroll()) return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
		double step = hasShiftDown() ? ScrollableInventoryHandler.VISIBLE_ROWS : 0.1;
		scrollTo(handler.getScrollRow() - (int) Math.signum(vertical) * step);
		return true;
	}

	@Override
	public double arctic$getScrollOffset() {
		return handler.getScrollFraction() * 18.0;
	}

	@Override
	public int arctic$getScrollTop() {
		return y + 3;
	}

	@Override
	public int arctic$getScrollBottom() {
		return y + ScrollableInventoryHandler.VISIBLE_ROWS * 18 + 17;
	}
}
