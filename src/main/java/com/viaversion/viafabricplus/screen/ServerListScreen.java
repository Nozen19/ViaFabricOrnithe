package com.viaversion.viafabricplus.screen;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.config.SavedServer;
import com.viaversion.viafabricplus.config.ServerStore;
import com.viaversion.viafabricplus.protocol.ProtocolVersion;
import com.viaversion.viafabricplus.screen.widget.ScrollableListWidget;
import com.viaversion.viafabricplus.util.I18n;
import java.util.List;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Saved-server list with per-server version overrides. Beta 1.7.3 has no
 * vanilla server list, so the port provides its own in the spirit of the
 * server list hook in ViaFabricPlus.
 */
public final class ServerListScreen extends Screen {

	private static final int ADD_BUTTON_ID = 300;
	private static final int EDIT_BUTTON_ID = 301;
	private static final int DELETE_BUTTON_ID = 302;
	private static final int JOIN_BUTTON_ID = 303;
	private static final int VERSION_BUTTON_ID = 304;
	private static final int DONE_BUTTON_ID = 305;
	private static final int LIST_ROW_HEIGHT = 28;

	private final Screen parent;
	private ScrollableListWidget<SavedServer> list;
	private String infoLine;
	private SavedServer pendingDelete;

	public ServerListScreen(final Screen parent) {
		this.parent = parent;
	}

	private ServerStore store() {
		return ViaFabricPlus.get().servers();
	}

	@Override
	public void init() {
		this.buttons.clear();
		this.pendingDelete = null;

		final int areaWidth = Math.min(this.width - 16, 360);
		final int areaX = (this.width - areaWidth) / 2;
		final int gap = 4;
		final int buttonWidth = Math.max(1, (areaWidth - 2 * gap) / 3);
		final int row1Y = this.height - 47;
		final int row2Y = this.height - 25;

		// Top row: manage servers.
		this.buttons.add(new ButtonWidget(ADD_BUTTON_ID, areaX, row1Y, buttonWidth, 20, I18n.get("screen.viafabricplus.add")));
		this.buttons.add(new ButtonWidget(
			EDIT_BUTTON_ID,
			areaX + buttonWidth + gap,
			row1Y,
			buttonWidth,
			20,
			I18n.get("screen.viafabricplus.edit")
		));
		this.buttons.add(new ButtonWidget(
			DELETE_BUTTON_ID,
			areaX + (buttonWidth + gap) * 2,
			row1Y,
			buttonWidth,
			20,
			I18n.get("screen.viafabricplus.delete")
		));

		// Bottom row: connect and leave.
		this.buttons.add(new ButtonWidget(JOIN_BUTTON_ID, areaX, row2Y, buttonWidth, 20, I18n.get("screen.viafabricplus.join")));
		this.buttons.add(new ButtonWidget(
			VERSION_BUTTON_ID,
			areaX + buttonWidth + gap,
			row2Y,
			buttonWidth,
			20,
			I18n.get("screen.viafabricplus.version")
		));
		this.buttons.add(new ButtonWidget(
			DONE_BUTTON_ID,
			areaX + (buttonWidth + gap) * 2,
			row2Y,
			buttonWidth,
			20,
			I18n.get("base.viafabricplus.done")
		));

		final int listTop = 32;
		final int listBottom = Math.max(listTop + 56, this.height - 51);
		final SavedServer previous = this.list == null ? null : this.list.selectedEntry();

		if (this.list == null) {
			this.list = new ServerListWidget();
		}
		this.list.setBounds(areaX, listTop, areaWidth, listBottom - listTop);
		final List<SavedServer> servers = this.store().servers();
		this.list.setEntries(servers);

		int selected = -1;
		if (previous != null) {
			for (int i = 0; i < servers.size(); i++) {
				if (servers.get(i).key().equals(previous.key())) {
					selected = i;
					break;
				}
			}
		}
		this.list.setSelectedIndex(selected);
	}

	private SavedServer selected() {
		return this.list == null ? null : this.list.selectedEntry();
	}

	private void join(final SavedServer server) {
		if (server == null || this.minecraft.world != null) {
			return;
		}
		this.minecraft.options.lastServer = (server.address() + ":" + server.port()).replaceAll(":", "_");
		this.minecraft.options.save();
		this.minecraft.setScreen(new ConnectScreen(
			this.minecraft,
			SavedServer.normalizeHost(server.address()),
			server.port()
		));
	}

	private void openVersionPicker(final SavedServer server) {
		if (server == null) {
			return;
		}

		final String label = server.name() + " (" + server.addressLabel() + ")";
		this.minecraft.setScreen(new VersionSelectionScreen(
			this,
			label,
			() -> {
				final String override = server.version();
				final ProtocolVersion parsed = ViaFabricPlus.get().versions().byName(override);
				return parsed;
			},
			version -> {
				server.setVersion(version == null ? null : version.name());
				this.store().saveQuietly();
			}
		));
	}

	@Override
	protected void buttonClicked(final ButtonWidget button) {
		this.infoLine = null;
		final SavedServer selected = this.selected();

		switch (button.id) {
			case ADD_BUTTON_ID:
				this.minecraft.setScreen(new AddServerScreen(this, null));
				break;
			case EDIT_BUTTON_ID:
				if (selected == null) {
					this.infoLine = I18n.get("screen.viafabricplus.no_selection");
				} else {
					this.minecraft.setScreen(new AddServerScreen(this, selected));
				}
				break;
			case DELETE_BUTTON_ID:
				if (selected == null) {
					this.infoLine = I18n.get("screen.viafabricplus.no_selection");
				} else {
					this.pendingDelete = selected;
					this.minecraft.setScreen(new ConfirmScreen(
						this,
						I18n.get("screen.viafabricplus.confirm_delete_title"),
						I18n.get("screen.viafabricplus.confirm_delete_line", selected.name()),
						I18n.get("screen.viafabricplus.delete"),
						I18n.get("base.viafabricplus.cancel"),
						0
					));
				}
				break;
			case JOIN_BUTTON_ID:
				if (selected == null) {
					this.infoLine = I18n.get("screen.viafabricplus.no_selection");
				} else {
					this.join(selected);
				}
				break;
			case VERSION_BUTTON_ID:
				if (selected == null) {
					this.infoLine = I18n.get("screen.viafabricplus.no_selection");
				} else {
					this.openVersionPicker(selected);
				}
				break;
			case DONE_BUTTON_ID:
				this.minecraft.setScreen(this.parent);
				break;
			default:
				break;
		}
	}

	@Override
	public void confirmed(final boolean confirmed, final int id) {
		if (id == 0 && confirmed && this.pendingDelete != null) {
			this.store().remove(this.pendingDelete);
		}
		this.pendingDelete = null;
		this.minecraft.setScreen(new ServerListScreen(this.parent));
	}

	@Override
	protected void keyPressed(final char character, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.minecraft.setScreen(this.parent);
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
	public void onMouseEvent() {
		super.onMouseEvent();
		final int wheel = Mouse.getEventDWheel();
		if (wheel != 0 && this.list != null) {
			this.list.scrollBy(wheel > 0 ? -2 : 2);
		}
	}

	@Override
	public void render(final int mouseX, final int mouseY, final float delta) {
		this.renderBackground();

		this.drawCenteredTextWithShadow(
			this.textRenderer,
			I18n.get("screen.viafabricplus.servers"),
			this.width / 2,
			8,
			0xFFFFFF
		);
		final String subtitle = this.infoLine != null
			? this.infoLine
			: I18n.get("screen.viafabricplus.servers_subtitle");
		this.drawCenteredTextWithShadow(
			this.textRenderer,
			subtitle,
			this.width / 2,
			19,
			this.infoLine != null ? 0xFF5555 : 0xA0A0A0
		);

		if (this.list != null) {
			this.list.render(mouseX, mouseY);
		}
		super.render(mouseX, mouseY, delta);
	}

	private final class ServerListWidget extends ScrollableListWidget<SavedServer> {

		private ServerListWidget() {
			super(LIST_ROW_HEIGHT);
		}

		@Override
		protected void renderEntry(
			final SavedServer server,
			final int index,
			final int rowX,
			final int rowY,
			final int rowWidth,
			final boolean selected,
			final boolean hovered
		) {
			final ProtocolVersion global = ViaFabricPlus.get().settings().targetVersion();
			final String versionText;
			final int versionColor;
			final ProtocolVersion override = ViaFabricPlus.get().versions().byName(server.version());
			if (override != null) {
				versionText = I18n.get("base.viafabricplus.server_version", override.displayName());
				versionColor = override.isNative() && !ViaFabricPlus.get().settings().general().onlineMode.isActive()
					? 0x80FF80 : 0xFFD700;
			} else {
				versionText = I18n.get("base.viafabricplus.global_version", global.displayName());
				versionColor = 0xA0A0A0;
			}

			final int versionWidth = ServerListScreen.this.textRenderer.getWidth(versionText);
			ServerListScreen.this.drawTextWithShadow(
				ServerListScreen.this.textRenderer,
				versionText,
				rowX + rowWidth - versionWidth - 4,
				rowY + 2,
				versionColor
			);

			final int nameMaxWidth = Math.max(20, rowWidth - versionWidth - 12);
			final String name = ServerListScreen.this.truncate(server.name(), nameMaxWidth);
			ServerListScreen.this.drawTextWithShadow(
				ServerListScreen.this.textRenderer,
				name,
				rowX + 4,
				rowY + 2,
				0xFFFFFF
			);
			ServerListScreen.this.drawTextWithShadow(
				ServerListScreen.this.textRenderer,
				ServerListScreen.this.truncate(server.addressLabel(), rowWidth - 8),
				rowX + 4,
				rowY + 14,
				0xA0A0A0
			);
		}

		@Override
		protected void renderEmpty(final int rowX, final int rowY, final int rowWidth) {
			ServerListScreen.this.drawCenteredTextWithShadow(
				ServerListScreen.this.textRenderer,
				ServerListScreen.this.truncate(I18n.get("screen.viafabricplus.no_servers"), rowWidth - 8),
				rowX + rowWidth / 2,
				rowY,
				0xA0A0A0
			);
		}

		@Override
		protected void onEntryClicked(final SavedServer server, final int index, final boolean doubleClick) {
			if (doubleClick) {
				ServerListScreen.this.join(server);
			}
		}
	}

	private String truncate(final String text, final int maxWidth) {
		if (this.textRenderer.getWidth(text) <= maxWidth) {
			return text;
		}
		String result = text;
		while (result.length() > 3 && this.textRenderer.getWidth(result + "...") > maxWidth) {
			result = result.substring(0, result.length() - 1);
		}
		return result + "...";
	}
}
