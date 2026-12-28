package com.viaversion.viafabricplus.screen;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bridge.MicrosoftLoginManager;
import com.viaversion.viafabricplus.client.UiCompat;
import com.viaversion.viafabricplus.util.I18n;
import com.viaversion.viafabricplus.util.UiText;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;

/**
 * Microsoft account screen used by the bridge's online-mode option.
 */
public final class AccountScreen extends GuiScreen {

	private static final int LOGIN_BUTTON_ID = 0;
	private static final int CANCEL_BUTTON_ID = 1;
	private static final int OPEN_BUTTON_ID = 2;
	private static final int DONE_BUTTON_ID = 3;

	private final GuiScreen parent;
	private boolean hasAccount;
	private String lastState = "";
	private int refreshCounter;

	public AccountScreen(final GuiScreen parent) {
		this.parent = parent;
	}

	private MicrosoftLoginManager login() {
		return ViaFabricPlus.get().microsoftLogin();
	}

	private String stateKey() {
		final MicrosoftLoginManager login = this.login();
		return login.isRunning() + "|" + (login.loginUrl() != null) + "|" + this.hasAccount;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		final MicrosoftLoginManager login = this.login();
		this.hasAccount = login.hasMicrosoftAccount();
		this.lastState = this.stateKey();
		this.refreshCounter = 0;

		final boolean running = login.isRunning();
		final boolean hasUrl = login.loginUrl() != null;
		int count = 2;
		if (running && hasUrl) {
			count = 3;
		}

		final int gap = 4;
		final int buttonWidth = Math.min(150, (this.width - 16 - gap * (count - 1)) / count);
		final int totalWidth = count * buttonWidth + (count - 1) * gap;
		int x = (this.width - totalWidth) / 2;
		final int footerY = this.height - 28;

		if (running) {
			this.buttonList.add(new GuiButton(
				CANCEL_BUTTON_ID,
				x,
				footerY,
				buttonWidth,
				20,
				I18n.get("screen.viafabricplus.microsoft_login_cancel")
			));
			x += buttonWidth + gap;
			if (hasUrl) {
				this.buttonList.add(new GuiButton(
					OPEN_BUTTON_ID,
					x,
					footerY,
					buttonWidth,
					20,
					I18n.get("screen.viafabricplus.microsoft_login_open")
				));
				x += buttonWidth + gap;
			}
		} else {
			this.buttonList.add(new GuiButton(
				LOGIN_BUTTON_ID,
				x,
				footerY,
				buttonWidth,
				20,
				I18n.get("screen.viafabricplus.microsoft_login")
			));
			x += buttonWidth + gap;
		}
		this.buttonList.add(new GuiButton(
			DONE_BUTTON_ID,
			x,
			footerY,
			buttonWidth,
			20,
			I18n.get("base.viafabricplus.done")
		));
	}

	@Override
	public void updateScreen() {
		this.refreshCounter++;
		if (this.refreshCounter >= 10) {
			this.refreshCounter = 0;
			this.hasAccount = this.login().hasMicrosoftAccount();
		}
		if (!this.stateKey().equals(this.lastState)) {
			this.initGui();
		}
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		switch (button.id) {
			case LOGIN_BUTTON_ID:
				this.login().start();
				this.initGui();
				break;
			case CANCEL_BUTTON_ID:
				this.login().cancel();
				this.initGui();
				break;
			case OPEN_BUTTON_ID:
				this.openLoginLink();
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
		}
	}

	private void openLoginLink() {
		final String url = this.login().loginUrl();
		if (url == null || url.isEmpty()) {
			return;
		}
		try {
			if (java.awt.Desktop.isDesktopSupported()) {
				java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
				return;
			}
		} catch (final Throwable ignored) {
			// Try LWJGL below.
		}
		try {
			final Class<?> sys = Class.forName("org.lwjgl.Sys");
			sys.getMethod("openURL", String.class).invoke(null, url);
		} catch (final Throwable ignored) {
			// The link is still visible on this screen and in the game log.
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float delta) {
		this.drawDefaultBackground();
		final MicrosoftLoginManager login = this.login();
		final FontRenderer font = UiCompat.font(this);

		UiText.drawCentered(font, I18n.get("screen.viafabricplus.microsoft_account"), this.width / 2, 10, 0xFFFFFF);
		UiText.drawCentered(
			font,
			I18n.get(this.hasAccount
				? "screen.viafabricplus.microsoft_account_logged_in"
				: "screen.viafabricplus.microsoft_account_not_logged_in"),
			this.width / 2,
			32,
			this.hasAccount ? 0x80FF80 : 0xA0A0A0
		);

		final int wrapWidth = Math.min(this.width - 32, 380);
		final int textX = (this.width - wrapWidth) / 2;
		UiText.drawWrapped(
			font,
			I18n.get("screen.viafabricplus.microsoft_account_help"),
			textX,
			50,
			wrapWidth,
			0xC0C0C0
		);

		final String status = login.statusLine();
		if (status != null && !status.isEmpty()) {
			final int color = login.lastError() != null ? 0xFF5555 : (login.isRunning() ? 0xFFD700 : 0xE0E0E0);
			UiText.drawWrapped(font, status, textX, 86, wrapWidth, color);
		}

		final String url = login.loginUrl();
		if (url != null && !url.isEmpty()) {
			UiText.drawWrapped(
				font,
				I18n.get("screen.viafabricplus.microsoft_login_link", url),
				textX,
				124,
				wrapWidth,
				0x80C0FF
			);
		}

		final String code = login.userCode();
		if (code != null && !code.isEmpty()) {
			UiText.drawCentered(
				font,
				I18n.get("screen.viafabricplus.microsoft_login_code", code),
				this.width / 2,
				170,
				0xFFFFFF
			);
		}

		super.drawScreen(mouseX, mouseY, delta);
	}
}
