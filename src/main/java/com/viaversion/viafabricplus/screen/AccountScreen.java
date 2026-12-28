package com.viaversion.viafabricplus.screen;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bridge.MicrosoftLoginManager;
import com.viaversion.viafabricplus.util.I18n;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;

/**
 * Microsoft account screen used by the bridge's online-mode option.
 */
public final class AccountScreen extends Screen {

	private static final int LOGIN_BUTTON_ID = 0;
	private static final int CANCEL_BUTTON_ID = 1;
	private static final int OPEN_BUTTON_ID = 2;
	private static final int DONE_BUTTON_ID = 3;

	private final Screen parent;
	private boolean hasAccount;
	private String lastState = "";
	private int refreshCounter;

	public AccountScreen(final Screen parent) {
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
	public void init() {
		this.buttons.clear();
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
			this.buttons.add(new ButtonWidget(
				CANCEL_BUTTON_ID,
				x,
				footerY,
				buttonWidth,
				20,
				I18n.get("screen.viafabricplus.microsoft_login_cancel")
			));
			x += buttonWidth + gap;
			if (hasUrl) {
				this.buttons.add(new ButtonWidget(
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
			this.buttons.add(new ButtonWidget(
				LOGIN_BUTTON_ID,
				x,
				footerY,
				buttonWidth,
				20,
				I18n.get("screen.viafabricplus.microsoft_login")
			));
			x += buttonWidth + gap;
		}
		this.buttons.add(new ButtonWidget(
			DONE_BUTTON_ID,
			x,
			footerY,
			buttonWidth,
			20,
			I18n.get("base.viafabricplus.done")
		));
	}

	@Override
	public void tick() {
		this.refreshCounter++;
		if (this.refreshCounter >= 10) {
			this.refreshCounter = 0;
			this.hasAccount = this.login().hasMicrosoftAccount();
		}
		if (!this.stateKey().equals(this.lastState)) {
			this.init();
		}
	}

	@Override
	protected void buttonClicked(final ButtonWidget button) {
		switch (button.id) {
			case LOGIN_BUTTON_ID:
				this.login().start();
				this.init();
				break;
			case CANCEL_BUTTON_ID:
				this.login().cancel();
				this.init();
				break;
			case OPEN_BUTTON_ID:
				this.openLoginLink();
				break;
			case DONE_BUTTON_ID:
				this.minecraft.setScreen(this.parent);
				break;
			default:
				break;
		}
	}

	@Override
	protected void keyPressed(final char character, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.minecraft.setScreen(this.parent);
		}
	}

	private void openLoginLink() {
		final String url = this.login().loginUrl();
		if (url == null || url.isEmpty()) {
			return;
		}
		try {
			Sys.openURL(url);
		} catch (final Throwable throwable) {
			try {
				if (java.awt.Desktop.isDesktopSupported()) {
					java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
				}
			} catch (final Throwable ignored) {
				// The link is still visible on this screen and in the game log.
			}
		}
	}

	@Override
	public void render(final int mouseX, final int mouseY, final float delta) {
		this.renderBackground();
		final MicrosoftLoginManager login = this.login();

		this.drawCenteredTextWithShadow(
			this.textRenderer,
			I18n.get("screen.viafabricplus.microsoft_account"),
			this.width / 2,
			10,
			0xFFFFFF
		);
		this.drawCenteredTextWithShadow(
			this.textRenderer,
			I18n.get(this.hasAccount
				? "screen.viafabricplus.microsoft_account_logged_in"
				: "screen.viafabricplus.microsoft_account_not_logged_in"),
			this.width / 2,
			32,
			this.hasAccount ? 0x80FF80 : 0xA0A0A0
		);

		final int wrapWidth = Math.min(this.width - 32, 380);
		final int textX = (this.width - wrapWidth) / 2;
		this.textRenderer.drawSplit(
			I18n.get("screen.viafabricplus.microsoft_account_help"),
			textX,
			50,
			wrapWidth,
			0xC0C0C0
		);

		final String status = login.statusLine();
		if (status != null && !status.isEmpty()) {
			final int color = login.lastError() != null ? 0xFF5555 : (login.isRunning() ? 0xFFD700 : 0xE0E0E0);
			this.textRenderer.drawSplit(status, textX, 86, wrapWidth, color);
		}

		final String url = login.loginUrl();
		if (url != null && !url.isEmpty()) {
			this.textRenderer.drawSplit(
				I18n.get("screen.viafabricplus.microsoft_login_link", url),
				textX,
				124,
				wrapWidth,
				0x80C0FF
			);
		}

		final String code = login.userCode();
		if (code != null && !code.isEmpty()) {
			this.drawCenteredTextWithShadow(
				this.textRenderer,
				I18n.get("screen.viafabricplus.microsoft_login_code", code),
				this.width / 2,
				170,
				0xFFFFFF
			);
		}

		super.render(mouseX, mouseY, delta);
	}
}
