package com.viaversion.viafabricplus.screen.widget;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.Gui;
import org.lwjgl.input.Mouse;

/**
 * A compact list widget with a mouse-wheel API, click selection and a custom
 * scrollbar. The widget only draws complete rows, so it works without OpenGL
 * scissor state.
 */
public abstract class ScrollableListWidget<T> {

	private static final int SCROLLBAR_WIDTH = 5;
	private static final int SCROLLBAR_MARGIN = 4;
	private static final int DOUBLE_CLICK_MILLIS = 300;

	private final int rowHeight;
	private int x;
	private int y;
	private int width;
	private int height;
	private List<T> entries = new ArrayList<T>();
	private int scrollRow;
	private int selectedIndex = -1;
	private int lastClickedIndex = -1;
	private long lastClickTime;
	private boolean draggingScrollbar;

	protected ScrollableListWidget(final int rowHeight) {
		this.rowHeight = rowHeight;
	}

	public void setBounds(final int x, final int y, final int width, final int height) {
		this.x = x;
		this.y = y;
		this.width = Math.max(0, width);
		this.height = Math.max(0, height);
		this.clampScroll();
	}

	public void setEntries(final List<T> entries) {
		this.entries = entries == null ? new ArrayList<T>() : new ArrayList<T>(entries);
		this.clampScroll();
	}

	public List<T> entries() {
		return Collections.unmodifiableList(this.entries);
	}

	public int rowHeight() {
		return this.rowHeight;
	}

	public int selectedIndex() {
		return this.selectedIndex;
	}

	public T selectedEntry() {
		return this.selectedIndex >= 0 && this.selectedIndex < this.entries.size()
			? this.entries.get(this.selectedIndex)
			: null;
	}

	public void setSelectedIndex(final int index) {
		if (index < 0 || index >= this.entries.size()) {
			this.selectedIndex = -1;
			return;
		}
		this.selectedIndex = index;
		this.ensureVisible(index);
	}

	public int visibleRows() {
		return Math.max(1, this.height / Math.max(1, this.rowHeight));
	}

	public int maxScroll() {
		return Math.max(0, this.entries.size() - this.visibleRows());
	}

	public void scrollBy(final int rows) {
		this.scrollRow += rows;
		this.clampScroll();
	}

	private void clampScroll() {
		this.scrollRow = Math.max(0, Math.min(this.scrollRow, this.maxScroll()));
	}

	private void ensureVisible(final int index) {
		final int visible = this.visibleRows();
		if (index < this.scrollRow) {
			this.scrollRow = index;
		} else if (index >= this.scrollRow + visible) {
			this.scrollRow = index - visible + 1;
		}
		this.clampScroll();
	}

	public void render(final int mouseX, final int mouseY) {
		if (this.width <= 0 || this.height <= 0) {
			return;
		}

		// Panel background and border.
		Gui.drawRect(this.x, this.y, this.x + this.width, this.y + this.height, 0xB0000000);
		Gui.drawRect(this.x, this.y, this.x + this.width, this.y + 1, 0xFF505050);
		Gui.drawRect(this.x, this.y + this.height - 1, this.x + this.width, this.y + this.height, 0xFF505050);
		Gui.drawRect(this.x, this.y, this.x + 1, this.y + this.height, 0xFF505050);
		Gui.drawRect(this.x + this.width - 1, this.y, this.x + this.width, this.y + this.height, 0xFF505050);

		final int contentWidth = this.width - SCROLLBAR_WIDTH - SCROLLBAR_MARGIN * 2;
		final int visible = this.visibleRows();
		final int hoverIndex = this.indexAt(mouseX, mouseY);
		final int rowX = this.x + 3;
		int rowY = this.y + 3;

		if (this.entries.isEmpty()) {
			this.renderEmpty(rowX, rowY + 6, contentWidth);
		} else {
			for (int visibleIndex = 0; visibleIndex < visible; visibleIndex++) {
				final int entryIndex = this.scrollRow + visibleIndex;
				if (entryIndex >= this.entries.size()) {
					break;
				}

				final boolean selected = entryIndex == this.selectedIndex;
				final boolean hovered = entryIndex == hoverIndex;
				if (selected) {
					Gui.drawRect(rowX, rowY, rowX + contentWidth, rowY + this.rowHeight - 2, 0x704070B0);
				} else if (hovered) {
					Gui.drawRect(rowX, rowY, rowX + contentWidth, rowY + this.rowHeight - 2, 0x30FFFFFF);
				}

				this.renderEntry(
					this.entries.get(entryIndex),
					entryIndex,
					rowX,
					rowY,
					contentWidth,
					selected,
					hovered
				);
				rowY += this.rowHeight;
			}
		}

		this.updateAndRenderScrollbar(mouseX, mouseY);
	}

	private void updateAndRenderScrollbar(final int mouseX, final int mouseY) {
		final int max = this.maxScroll();
		if (max <= 0) {
			this.draggingScrollbar = false;
			return;
		}

		final int scrollbarX = this.x + this.width - SCROLLBAR_WIDTH - 2;
		final int trackTop = this.y + 4;
		final int trackHeight = this.height - 8;

		if (this.draggingScrollbar) {
			if (!Mouse.isButtonDown(0)) {
				this.draggingScrollbar = false;
			} else {
				this.scrollToMouseY(mouseY, trackTop, trackHeight);
			}
		}

		Gui.drawRect(scrollbarX, trackTop, scrollbarX + SCROLLBAR_WIDTH, trackTop + trackHeight, 0x60000000);
		final int thumbHeight = Math.max(20, trackHeight * this.visibleRows() / this.entries.size());
		final int thumbY = trackTop + (trackHeight - thumbHeight) * this.scrollRow / max;
		final boolean hovering = this.isOverScrollbar(mouseX, mouseY);
		Gui.drawRect(
			scrollbarX,
			thumbY,
			scrollbarX + SCROLLBAR_WIDTH,
			thumbY + thumbHeight,
			hovering || this.draggingScrollbar ? 0xFFE0E0E0 : 0xFF9A9A9A
		);
	}

	/**
	 * @return true when the click was consumed by this list
	 */
	public boolean mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (button != 0 || !this.contains(mouseX, mouseY)) {
			return false;
		}

		if (this.maxScroll() > 0 && this.isOverScrollbar(mouseX, mouseY)) {
			this.draggingScrollbar = true;
			this.scrollToMouseY(mouseY, this.y + 4, this.height - 8);
			return true;
		}

		final int index = this.indexAt(mouseX, mouseY);
		if (index < 0) {
			return false;
		}

		final long now = System.currentTimeMillis();
		final boolean doubleClick = index == this.lastClickedIndex && now - this.lastClickTime <= DOUBLE_CLICK_MILLIS;
		this.lastClickedIndex = index;
		this.lastClickTime = now;
		this.selectedIndex = index;
		this.onEntryClicked(this.entries.get(index), index, doubleClick);
		return true;
	}

	private void scrollToMouseY(final int mouseY, final int trackTop, final int trackHeight) {
		final int max = this.maxScroll();
		if (max <= 0) {
			return;
		}
		final float ratio = (float) (mouseY - trackTop) / Math.max(1, trackHeight);
		this.scrollRow = Math.round(ratio * max);
		this.clampScroll();
	}

	private int indexAt(final int mouseX, final int mouseY) {
		if (!this.contains(mouseX, mouseY)) {
			return -1;
		}
		final int contentWidth = this.width - SCROLLBAR_WIDTH - SCROLLBAR_MARGIN * 2;
		if (mouseX < this.x + 3 || mouseX >= this.x + 3 + contentWidth) {
			return -1;
		}
		final int relativeY = mouseY - (this.y + 3);
		if (relativeY < 0) {
			return -1;
		}
		final int visibleRow = relativeY / this.rowHeight;
		final int index = this.scrollRow + visibleRow;
		return visibleRow < this.visibleRows() && index >= 0 && index < this.entries.size() ? index : -1;
	}

	private boolean contains(final int mouseX, final int mouseY) {
		return mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
	}

	private boolean isOverScrollbar(final int mouseX, final int mouseY) {
		if (!this.contains(mouseX, mouseY)) {
			return false;
		}
		final int scrollbarX = this.x + this.width - SCROLLBAR_WIDTH - 4;
		return mouseX >= scrollbarX && mouseX < scrollbarX + SCROLLBAR_WIDTH + 4;
	}

	protected abstract void renderEntry(
		T entry,
		int index,
		int rowX,
		int rowY,
		int rowWidth,
		boolean selected,
		boolean hovered
	);

	protected abstract void renderEmpty(int rowX, int rowY, int rowWidth);

	protected abstract void onEntryClicked(T entry, int index, boolean doubleClick);
}
