package com.viaversion.viafabricplus.screen;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.config.SavedServer;
import com.viaversion.viafabricplus.protocol.ProtocolVersion;
import com.viaversion.viafabricplus.util.I18n;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.input.Keyboard;

/**
 * Add or edit a saved server, including its per-server version override.
 */
public final class AddServerScreen extends Screen {

	private static final int SAVE_BUTTON_ID = 0;
	private static final int CANCEL_BUTTON_ID = 1;
	private static final int VERSION_BUTTON_ID = 2;

	private final Screen parent;
	private final SavedServer existing;

	private String nameValue;
	private String addressValue;
	private String portValue;
	private String versionValue;
	private String error;

	private TextFieldWidget nameField;
	private TextFieldWidget addressField;
	private TextFieldWidget portField;
	private int focusedField = 0;

	private int fieldX;
	private int fieldWidth;
	private int nameFieldY;
	private int addressFieldY;
	private int portFieldY;
	private int versionButtonY;

	public AddServerScreen(final Screen parent, final SavedServer existing) {
		this.parent = parent;
		this.existing = existing;
		if (existing != null) {
			this.nameValue = existing.name();
			this.addressValue = existing.address();
			this.portValue = Integer.toString(existing.port());
			this.versionValue = existing.version();
		} else {
			this.nameValue = "";
			this.addressValue = "";
			this.portValue = "25565";
			this.versionValue = null;
		}
	}

	@Override
	public void init() {
		this.buttons.clear();

		this.fieldWidth = Math.min(this.width - 40, 230);
		this.fieldX = (this.width - this.fieldWidth) / 2;
		this.nameFieldY = 46;
		this.addressFieldY = 80;
		this.portFieldY = 114;
		this.versionButtonY = 142;

		this.nameField = new TextFieldWidget(this, this.textRenderer, this.fieldX, this.nameFieldY, this.fieldWidth, 18, this.nameValue);
		this.nameField.setMaxLength(64);
		this.nameField.focused = this.focusedField == 0;

		this.addressField = new TextFieldWidget(this, this.textRenderer, this.fieldX, this.addressFieldY, this.fieldWidth, 18, this.addressValue);
		this.addressField.setMaxLength(128);
		this.addressField.focused = this.focusedField == 1;

		this.portField = new TextFieldWidget(this, this.textRenderer, this.fieldX, this.portFieldY, this.fieldWidth, 18, this.portValue);
		this.portField.setMaxLength(5);
		this.portField.focused = this.focusedField == 2;

		final int buttonWidth = Math.min(110, (this.fieldWidth - 4) / 2);
		final int footerY = this.height - 26;
		this.buttons.add(new ButtonWidget(
			SAVE_BUTTON_ID,
			this.width / 2 - buttonWidth - 2,
			footerY,
			buttonWidth,
			20,
			I18n.get("screen.viafabricplus.save")
		));
		this.buttons.add(new ButtonWidget(
			CANCEL_BUTTON_ID,
			this.width / 2 + 2,
			footerY,
			buttonWidth,
			20,
			I18n.get("base.viafabricplus.cancel")
		));
		this.buttons.add(new ButtonWidget(
			VERSION_BUTTON_ID,
			this.fieldX,
			this.versionButtonY,
			this.fieldWidth,
			20,
			this.versionButtonText()
		));
	}

	private String versionButtonText() {
		if (this.versionValue == null) {
			return I18n.get("base.viafabricplus.version_global");
		}
		return I18n.get("base.viafabricplus.set_version") + ": " + this.versionValue;
	}

	private void syncFields() {
		this.nameValue = this.nameField.getText();
		this.addressValue = this.addressField.getText();
		this.portValue = this.portField.getText();
	}

	@Override
	public void tick() {
		this.nameField.tick();
		this.addressField.tick();
		this.portField.tick();
	}

	@Override
	public void handleTab() {
		this.focusedField = (this.focusedField + 1) % 3;
		this.nameField.setFocused(this.focusedField == 0);
		this.addressField.setFocused(this.focusedField == 1);
		this.portField.setFocused(this.focusedField == 2);
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) {
		super.mouseClicked(mouseX, mouseY, button);
		if (this.nameField == null) {
			return;
		}

		if (mouseY >= this.nameFieldY && mouseY < this.nameFieldY + 18) {
			this.focusedField = 0;
		} else if (mouseY >= this.addressFieldY && mouseY < this.addressFieldY + 18) {
			this.focusedField = 1;
		} else if (mouseY >= this.portFieldY && mouseY < this.portFieldY + 18) {
			this.focusedField = 2;
		}
		this.nameField.mouseClicked(mouseX, mouseY, button);
		this.addressField.mouseClicked(mouseX, mouseY, button);
		this.portField.mouseClicked(mouseX, mouseY, button);
		this.nameField.setFocused(this.focusedField == 0);
		this.addressField.setFocused(this.focusedField == 1);
		this.portField.setFocused(this.focusedField == 2);
	}

	@Override
	protected void keyPressed(final char character, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.minecraft.setScreen(this.parent);
			return;
		}
		if (keyCode == Keyboard.KEY_RETURN) {
			this.save();
			return;
		}
		if (keyCode == Keyboard.KEY_TAB) {
			this.handleTab();
			return;
		}

		if (this.focusedField == 0) {
			this.nameField.keyPressed(character, keyCode);
		} else if (this.focusedField == 1) {
			this.addressField.keyPressed(character, keyCode);
		} else {
			this.portField.keyPressed(character, keyCode);
		}
	}

	@Override
	protected void buttonClicked(final ButtonWidget button) {
		switch (button.id) {
			case SAVE_BUTTON_ID:
				this.save();
				break;
			case CANCEL_BUTTON_ID:
				this.minecraft.setScreen(this.parent);
				break;
			case VERSION_BUTTON_ID:
				this.openVersionPicker();
				break;
			default:
				break;
		}
	}

	private void openVersionPicker() {
		this.syncFields();
		final String label = this.nameValue.trim().isEmpty() ? this.addressValue : this.nameValue;
		this.minecraft.setScreen(new VersionSelectionScreen(
			this,
			label,
			() -> ViaFabricPlus.get().versions().byName(this.versionValue),
			version -> this.versionValue = version == null ? null : version.name()
		));
	}

	private void save() {
		this.syncFields();
		final String address = SavedServer.normalizeHost(this.addressValue);
		if (address.isEmpty()) {
			this.error = I18n.get("screen.viafabricplus.server_invalid");
			return;
		}

		int port;
		final String portText = this.portValue.trim();
		if (portText.isEmpty()) {
			port = 25565;
		} else {
			try {
				port = Integer.parseInt(portText);
			} catch (final NumberFormatException exception) {
				this.error = I18n.get("screen.viafabricplus.server_invalid");
				return;
			}
		}
		if (port < 1 || port > 65535) {
			this.error = I18n.get("screen.viafabricplus.server_invalid");
			return;
		}

		String name = this.nameValue.trim();
		if (name.isEmpty()) {
			name = address;
		}

		if (this.existing != null) {
			ViaFabricPlus.get().servers().update(this.existing, name, address, port, this.versionValue);
		} else {
			ViaFabricPlus.get().servers().put(name, address, port, this.versionValue);
		}
		this.minecraft.setScreen(this.parent);
	}

	@Override
	public void render(final int mouseX, final int mouseY, final float delta) {
		this.renderBackground();

		this.drawCenteredTextWithShadow(
			this.textRenderer,
			I18n.get(this.existing == null ? "screen.viafabricplus.add_server" : "screen.viafabricplus.edit_server"),
			this.width / 2,
			10,
			0xFFFFFF
		);

		this.drawTextWithShadow(this.textRenderer, I18n.get("screen.viafabricplus.server_name"), this.fieldX, this.nameFieldY - 11, 0xA0A0A0);
		this.drawTextWithShadow(this.textRenderer, I18n.get("screen.viafabricplus.server_address"), this.fieldX, this.addressFieldY - 11, 0xA0A0A0);
		this.drawTextWithShadow(this.textRenderer, I18n.get("screen.viafabricplus.server_port"), this.fieldX, this.portFieldY - 11, 0xA0A0A0);

		this.nameField.render();
		this.addressField.render();
		this.portField.render();

		final ProtocolVersion global = ViaFabricPlus.get().settings().targetVersion();
		final ProtocolVersion override = ViaFabricPlus.get().versions().byName(this.versionValue);
		final String versionHint;
		final int versionColor;
		if (override != null) {
			versionHint = I18n.get("base.viafabricplus.bridge_required", override.displayName());
			versionColor = override.isNative() && !ViaFabricPlus.get().settings().general().onlineMode.isActive()
				? 0x80FF80 : 0xFFD700;
		} else {
			versionHint = I18n.get("base.viafabricplus.global_version", global.displayName());
			versionColor = 0xA0A0A0;
		}
		this.drawCenteredTextWithShadow(
			this.textRenderer,
			versionHint,
			this.width / 2,
			this.versionButtonY + 25,
			versionColor
		);

		if (this.error != null) {
			this.drawCenteredTextWithShadow(this.textRenderer, this.error, this.width / 2, this.height - 42, 0xFF5555);
		}

		super.render(mouseX, mouseY, delta);
	}
}
