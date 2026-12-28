package com.viaversion.viafabricplus.screen;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.client.UiCompat;
import com.viaversion.viafabricplus.protocol.ProtocolCategory;
import com.viaversion.viafabricplus.protocol.ProtocolVersion;
import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.screen.widget.ScrollableListWidget;
import com.viaversion.viafabricplus.settings.SettingsManager;
import com.viaversion.viafabricplus.util.I18n;
import com.viaversion.viafabricplus.util.UiText;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Port of ViaFabricPlus's protocol selection screen. It is used both for the
 * global target version and, with a callback, as the per-server version picker
 * opened from the multiplayer server list.
 */
public final class VersionSelectionScreen extends GuiScreen {

	private static final int TAB_BUTTON_ID = 100;
	private static final int FAVORITE_BUTTON_ID = 200;
	private static final int RESET_BUTTON_ID = 201;
	private static final int SETTINGS_BUTTON_ID = 203;
	private static final int DONE_BUTTON_ID = 204;
	private static final int LIST_ROW_HEIGHT = 28;

	private final GuiScreen parent;
	private final boolean pickerMode;
	private final String pickerLabel;
	private final Supplier<ProtocolVersion> pickerCurrent;
	private final Consumer<ProtocolVersion> pickerCallback;
	private ProtocolCategory tab;
	private ScrollableListWidget<ProtocolVersion> list;
	private List<ProtocolVersion> shownEntries = Collections.emptyList();

	/**
	 * Global version screen.
	 */
	public VersionSelectionScreen(final GuiScreen parent) {
		this(parent, ProtocolCategory.LEGACY, false, null, null, null);
	}

	/**
	 * Per-server version picker. The callback receives null when the server
	 * should use the global target version again.
	 */
	public VersionSelectionScreen(
		final GuiScreen parent,
		final String label,
		final Supplier<ProtocolVersion> currentSupplier,
		final Consumer<ProtocolVersion> callback
	) {
		this(parent, ProtocolCategory.LEGACY, true, label, currentSupplier, callback);
	}

	private VersionSelectionScreen(
		final GuiScreen parent,
		final ProtocolCategory initialTab,
		final boolean pickerMode,
		final String pickerLabel,
		final Supplier<ProtocolVersion> pickerCurrent,
		final Consumer<ProtocolVersion> pickerCallback
	) {
		this.parent = parent;
		this.tab = initialTab;
		this.pickerMode = pickerMode;
		this.pickerLabel = pickerLabel;
		this.pickerCurrent = pickerCurrent;
		this.pickerCallback = pickerCallback;
	}

	private SettingsManager settings() {
		return ViaFabricPlus.get().settings();
	}

	private ProtocolVersions versions() {
		return ViaFabricPlus.get().versions();
	}

	private FontRenderer font() {
		return UiCompat.font(this);
	}

	private ProtocolVersion currentVersion() {
		if (this.pickerMode && this.pickerCurrent != null) {
			return this.pickerCurrent.get();
		}
		return this.settings().targetVersion();
	}

	private ProtocolVersion effectiveVersion() {
		final ProtocolVersion current = this.currentVersion();
		return current != null ? current : this.settings().targetVersion();
	}

	@Override
	public void initGui() {
		this.buttonList.clear();

		// Tab bar.
		final ProtocolCategory[] categories = ProtocolCategory.values();
		final int tabAreaWidth = Math.min(this.width - 12, 440);
		final int tabX = (this.width - tabAreaWidth) / 2;
		final int tabWidth = Math.max(1, (tabAreaWidth - (categories.length - 1) * 2) / categories.length);
		for (int i = 0; i < categories.length; i++) {
			final ProtocolCategory category = categories[i];
			final String label = tabWidth >= 58 ? category.title() : category.tabLabel();
			this.buttonList.add(new GuiButton(
				TAB_BUTTON_ID + category.ordinal(),
				tabX + i * (tabWidth + 2),
				32,
				tabWidth,
				18,
				label
			));
		}

		// Footer buttons.
		final int footerY = this.height - 26;
		final int gap = 4;
		final int buttonCount = this.pickerMode ? 4 : 3;
		final int buttonWidth = Math.min(96, (this.width - 12 - gap * (buttonCount - 1)) / buttonCount);
		final int footerWidth = buttonCount * buttonWidth + (buttonCount - 1) * gap;
		int buttonX = (this.width - footerWidth) / 2;
		this.buttonList.add(new GuiButton(
			FAVORITE_BUTTON_ID,
			buttonX,
			footerY,
			buttonWidth,
			20,
			I18n.get("base.viafabricplus.favorite")
		));
		buttonX += buttonWidth + gap;
		if (this.pickerMode) {
			this.buttonList.add(new GuiButton(
				RESET_BUTTON_ID,
				buttonX,
				footerY,
				buttonWidth,
				20,
				I18n.get("base.viafabricplus.reset")
			));
			buttonX += buttonWidth + gap;
		}
		this.buttonList.add(new GuiButton(
			SETTINGS_BUTTON_ID,
			buttonX,
			footerY,
			buttonWidth,
			20,
			I18n.get("base.viafabricplus.settings")
		));
		buttonX += buttonWidth + gap;
		this.buttonList.add(new GuiButton(
			DONE_BUTTON_ID,
			buttonX,
			footerY,
			buttonWidth,
			20,
			I18n.get("base.viafabricplus.done")
		));

		this.rebuildList();
	}

	private void rebuildList() {
		if (this.tab == ProtocolCategory.FAVORITES) {
			final List<ProtocolVersion> favorites = new ArrayList<ProtocolVersion>();
			for (final ProtocolVersion version : this.versions().allWithAuto()) {
				if (this.settings().isFavorite(version)) {
					favorites.add(version);
				}
			}
			this.shownEntries = favorites;
		} else {
			this.shownEntries = this.versions().entriesFor(this.tab);
		}

		final int listWidth = Math.min(this.width - 16, 344);
		final int listX = (this.width - listWidth) / 2;
		final int listTop = 53;
		final int listBottom = Math.max(listTop + 56, this.height - 44);

		if (this.list == null) {
			this.list = new VersionListWidget();
		}
		this.list.setBounds(listX, listTop, listWidth, listBottom - listTop);
		this.list.setEntries(this.shownEntries);

		final ProtocolVersion current = this.currentVersion();
		int selected = -1;
		if (current != null) {
			for (int i = 0; i < this.shownEntries.size(); i++) {
				if (this.shownEntries.get(i).equals(current)) {
					selected = i;
					break;
				}
			}
		}
		this.list.setSelectedIndex(selected);
	}

	private void switchTab(final ProtocolCategory newTab) {
		if (this.tab == newTab) {
			return;
		}
		this.tab = newTab;
		this.initGui();
	}

	private void selectEntry(final ProtocolVersion version) {
		if (this.mc == null || UiCompat.inWorld(this.mc)) {
			return;
		}
		if (this.pickerMode) {
			if (this.pickerCallback != null) {
				this.pickerCallback.accept(version);
			}
		} else {
			this.settings().setSelectedVersion(version);
		}
		this.rebuildList();
	}

	private void toggleFavorite() {
		final ProtocolVersion target = this.effectiveVersion();
		this.settings().toggleFavorite(target);
		if (this.tab == ProtocolCategory.FAVORITES) {
			this.rebuildList();
		}
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		if (button.id >= TAB_BUTTON_ID && button.id < TAB_BUTTON_ID + ProtocolCategory.values().length) {
			this.switchTab(ProtocolCategory.values()[button.id - TAB_BUTTON_ID]);
			return;
		}

		switch (button.id) {
			case FAVORITE_BUTTON_ID:
				this.toggleFavorite();
				break;
			case RESET_BUTTON_ID:
				if (this.pickerMode && this.pickerCallback != null) {
					this.pickerCallback.accept(null);
					this.rebuildList();
				}
				break;
			case SETTINGS_BUTTON_ID:
				this.mc.displayGuiScreen(new SettingsScreen(this));
				break;
			case DONE_BUTTON_ID:
				this.mc.displayGuiScreen(this.parent);
				break;
			default:
				break;
		}
	}

	@Override
	protected void keyTyped(final char character, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(this.parent);
		} else if (keyCode == Keyboard.KEY_PRIOR && this.list != null) {
			this.list.scrollBy(-this.list.visibleRows());
		} else if (keyCode == Keyboard.KEY_NEXT && this.list != null) {
			this.list.scrollBy(this.list.visibleRows());
		}
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) {
		super.mouseClicked(mouseX, mouseY, button);
		if (this.list != null) {
			this.list.mouseClicked(mouseX, mouseY, button);
		}
	}

	@Override
	public void handleMouseInput() {
		super.handleMouseInput();
		final int wheel = Mouse.getEventDWheel();
		if (wheel != 0 && this.list != null) {
			this.list.scrollBy(wheel > 0 ? -2 : 2);
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float delta) {
		this.drawDefaultBackground();
		final FontRenderer font = this.font();

		if (this.pickerMode) {
			UiText.drawCentered(font, I18n.get("screen.viafabricplus.force_version"), this.width / 2, 8, 0xFFFFFF);
			UiText.drawCentered(
				font,
				UiText.truncate(font, this.pickerLabel == null ? "" : this.pickerLabel, this.width - 16),
				this.width / 2,
				19,
				0xA0A0A0
			);
		} else {
			UiText.drawCentered(font, I18n.get("screen.viafabricplus.title"), this.width / 2, 8, 0xFFFFFF);
			UiText.drawCentered(
				font,
				I18n.get("base.viafabricplus.target_version", this.settings().targetVersion().displayName()),
				this.width / 2,
				19,
				0xA0A0A0
			);
		}

		// Active tab marker.
		final ProtocolCategory[] categories = ProtocolCategory.values();
		final int tabAreaWidth = Math.min(this.width - 12, 440);
		final int tabX = (this.width - tabAreaWidth) / 2;
		final int tabWidth = Math.max(1, (tabAreaWidth - (categories.length - 1) * 2) / categories.length);
		final int activeX = tabX + this.tab.ordinal() * (tabWidth + 2);
		Gui.drawRect(activeX + 2, 50, activeX + tabWidth - 2, 52, 0xFFFFD700);

		if (this.list != null) {
			this.list.render(mouseX, mouseY);
		}

		// Mode line above the footer.
		if (this.mc != null && UiCompat.inWorld(this.mc)) {
			UiText.drawCentered(
				font,
				I18n.get("base.viafabricplus.in_world_warning"),
				this.width / 2,
				this.height - 41,
				0xFF5555
			);
		} else {
			final ProtocolVersion effective = this.effectiveVersion();
			final String line;
			final int color;
			if (effective.isNative()) {
				line = I18n.get("base.viafabricplus.bridge_direct");
				color = 0x80FF80;
			} else {
				line = I18n.get("base.viafabricplus.bridge_required", effective.displayName());
				color = 0xC0C0C0;
			}
			UiText.drawCentered(font, line, this.width / 2, this.height - 41, color);
		}

		super.drawScreen(mouseX, mouseY, delta);
	}

	private final class VersionListWidget extends ScrollableListWidget<ProtocolVersion> {

		private VersionListWidget() {
			super(LIST_ROW_HEIGHT);
		}

		@Override
		protected void renderEntry(
			final ProtocolVersion version,
			final int index,
			final int rowX,
			final int rowY,
			final int rowWidth,
			final boolean selected,
			final boolean hovered
		) {
			final FontRenderer font = VersionSelectionScreen.this.font();
			final ProtocolVersion current = VersionSelectionScreen.this.currentVersion();
			final boolean isCurrent = version.equals(current);
			final boolean favorite = VersionSelectionScreen.this.settings().isFavorite(version);

			String dateText = "";
			if (version.releaseDate() != null) {
				dateText = version.releaseDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
			}
			final int dateWidth = font.getStringWidth(dateText);

			final String star = favorite ? "* " : "  ";
			final int nameColor = isCurrent ? 0xFFD700 : 0xFFFFFF;
			UiText.draw(font, star + version.displayName(), rowX + 4, rowY + 2, nameColor);
			UiText.draw(font, dateText, rowX + rowWidth - dateWidth - 4, rowY + 2, 0x909090);

			final String title = version.title();
			if (title != null) {
				final int titleWidth = Math.max(20, rowWidth - 12);
				final String shortened = UiText.truncate(font, title, titleWidth);
				UiText.draw(font, shortened, rowX + 4, rowY + 14, isCurrent ? 0xE8D080 : 0xA0A0A0);
			}
		}

		@Override
		protected void renderEmpty(final int rowX, final int rowY, final int rowWidth) {
			final FontRenderer font = VersionSelectionScreen.this.font();
			final String message = I18n.get("base.viafabricplus.no_favorites");
			UiText.drawCentered(
				font,
				UiText.truncate(font, message, rowWidth - 8),
				rowX + rowWidth / 2,
				rowY,
				0xA0A0A0
			);
		}

		@Override
		protected void onEntryClicked(final ProtocolVersion version, final int index, final boolean doubleClick) {
			VersionSelectionScreen.this.selectEntry(version);
		}
	}
}
