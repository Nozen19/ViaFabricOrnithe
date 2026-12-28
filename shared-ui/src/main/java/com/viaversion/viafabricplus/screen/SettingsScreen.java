package com.viaversion.viafabricplus.screen;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.client.UiCompat;
import com.viaversion.viafabricplus.settings.BooleanSetting;
import com.viaversion.viafabricplus.settings.EnumSetting;
import com.viaversion.viafabricplus.settings.Setting;
import com.viaversion.viafabricplus.settings.SettingGroup;
import com.viaversion.viafabricplus.util.I18n;
import com.viaversion.viafabricplus.util.UiText;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;

/**
 * Settings screen modeled after ViaFabricPlus's General / Visual / Advanced
 * tabs. Labels wrap on narrow screens.
 */
public final class SettingsScreen extends GuiScreen {

	private static final int TAB_BUTTON_ID = 100;
	private static final int ACCOUNT_BUTTON_ID = 250;
	private static final int SETTING_BUTTON_ID = 300;
	private static final int DONE_BUTTON_ID = 199;

	private final GuiScreen parent;
	private int groupIndex;

	private int labelX;
	private int wrapWidth;
	private int valueButtonX;
	private int valueButtonWidth;
	private final List<Integer> rowY = new ArrayList<Integer>();
	private final List<Integer> rowHeight = new ArrayList<Integer>();

	public SettingsScreen(final GuiScreen parent) {
		this(parent, 0);
	}

	public SettingsScreen(final GuiScreen parent, final int groupIndex) {
		this.parent = parent;
		this.groupIndex = Math.max(0, groupIndex);
	}

	private FontRenderer font() {
		return UiCompat.font(this);
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		this.rowY.clear();
		this.rowHeight.clear();

		final List<SettingGroup> groups = ViaFabricPlus.get().settings().groups();
		if (this.groupIndex >= groups.size()) {
			this.groupIndex = 0;
		}

		// Group tabs.
		final int tabAreaWidth = Math.min(this.width - 16, 300);
		final int tabX = (this.width - tabAreaWidth) / 2;
		final int gap = 2;
		final int tabWidth = Math.max(1, (tabAreaWidth - (groups.size() - 1) * gap) / groups.size());
		for (int i = 0; i < groups.size(); i++) {
			this.buttonList.add(new GuiButton(
				TAB_BUTTON_ID + i,
				tabX + i * (tabWidth + gap),
				30,
				tabWidth,
				18,
				groups.get(i).displayName()
			));
		}

		// Rows.
		this.valueButtonWidth = Math.min(132, Math.max(88, (this.width - 48) / 2));
		this.valueButtonX = this.width - 14 - this.valueButtonWidth;
		this.labelX = 14;
		this.wrapWidth = Math.max(40, this.valueButtonX - this.labelX - 8);

		// Compact rows (20 px buttons, 1 px gap) keep all six General settings
		// above the Microsoft Account and Done buttons at 427x240 GUI scale.
		int y = 54;
		final List<Setting<?>> settings = groups.get(this.groupIndex).settings();
		for (int i = 0; i < settings.size(); i++) {
			final Setting<?> setting = settings.get(i);
			final String label = setting.displayName();
			final int textWidth = this.font().getStringWidth(label);
			final int lines = Math.max(1, (textWidth + this.wrapWidth - 1) / this.wrapWidth);
			final int height = Math.max(20, lines * 10 + 6);
			this.rowY.add(y);
			this.rowHeight.add(height);

			this.buttonList.add(new GuiButton(
				SETTING_BUTTON_ID + i,
				this.valueButtonX,
				y + (height - 20) / 2,
				this.valueButtonWidth,
				20,
				setting.displayValue()
			));
			y += height + 1;
		}

		if ("general".equals(groups.get(this.groupIndex).key())) {
			final int accountWidth = Math.min(this.width - 28, 260);
			final int accountY = Math.min(y + 4, this.height - 52);
			this.buttonList.add(new GuiButton(
				ACCOUNT_BUTTON_ID,
				(this.width - accountWidth) / 2,
				accountY,
				accountWidth,
				20,
				this.accountButtonText()
			));
		}

		// Footer.
		final int doneWidth = Math.min(120, this.width - 24);
		this.buttonList.add(new GuiButton(
			DONE_BUTTON_ID,
			(this.width - doneWidth) / 2,
			this.height - 26,
			doneWidth,
			20,
			I18n.get("base.viafabricplus.done")
		));
	}

	private String accountButtonText() {
		return I18n.get(ViaFabricPlus.get().microsoftLogin().hasMicrosoftAccount()
			? "screen.viafabricplus.microsoft_account_button_in"
			: "screen.viafabricplus.microsoft_account_button_out");
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		final List<SettingGroup> groups = ViaFabricPlus.get().settings().groups();
		if (button.id >= TAB_BUTTON_ID && button.id < TAB_BUTTON_ID + groups.size()) {
			this.mc.displayGuiScreen(new SettingsScreen(this.parent, button.id - TAB_BUTTON_ID));
			return;
		}
		if (button.id == ACCOUNT_BUTTON_ID) {
			this.mc.displayGuiScreen(new AccountScreen(this));
			return;
		}

		if (button.id >= SETTING_BUTTON_ID && button.id < SETTING_BUTTON_ID + groups.get(this.groupIndex).settings().size()) {
			final Setting<?> setting = groups.get(this.groupIndex).settings().get(button.id - SETTING_BUTTON_ID);
			if (setting instanceof BooleanSetting) {
				((BooleanSetting) setting).toggle();
			} else if (setting instanceof EnumSetting<?>) {
				((EnumSetting<?>) setting).cycle();
			}
			ViaFabricPlus.get().settings().saveQuietly();
			this.mc.displayGuiScreen(new SettingsScreen(this.parent, this.groupIndex));
			return;
		}

		if (button.id == DONE_BUTTON_ID) {
			this.mc.displayGuiScreen(this.parent);
		}
	}

	@Override
	protected void keyTyped(final char character, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(this.parent);
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float delta) {
		this.drawDefaultBackground();
		final FontRenderer font = this.font();

		UiText.drawCentered(font, I18n.get("screen.viafabricplus.settings_title"), this.width / 2, 8, 0xFFFFFF);

		// Active tab marker.
		final List<SettingGroup> groups = ViaFabricPlus.get().settings().groups();
		final int tabAreaWidth = Math.min(this.width - 16, 300);
		final int tabX = (this.width - tabAreaWidth) / 2;
		final int gap = 2;
		final int tabWidth = Math.max(1, (tabAreaWidth - (groups.size() - 1) * gap) / groups.size());
		final int activeX = tabX + this.groupIndex * (tabWidth + gap);
		Gui.drawRect(activeX + 2, 49, activeX + tabWidth - 2, 51, 0xFFFFD700);

		final List<Setting<?>> settings = groups.get(this.groupIndex).settings();
		for (int i = 0; i < settings.size() && i < this.rowY.size(); i++) {
			UiText.drawWrapped(
				font,
				settings.get(i).displayName(),
				this.labelX,
				this.rowY.get(i) + 4,
				this.wrapWidth,
				0xE0E0E0
			);
		}

		super.drawScreen(mouseX, mouseY, delta);
	}
}
