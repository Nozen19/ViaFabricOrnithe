package com.viaversion.viafabricplus.client;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.protocol.ProtocolVersion;
import com.viaversion.viafabricplus.screen.VersionSelectionScreen;
import com.viaversion.viafabricplus.util.I18n;
import com.viaversion.viafabricplus.util.ServerEndpoint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Connects the vanilla saved-server list with the per-server version overrides
 * in servers.json. Overrides are keyed by the saved server's address and port.
 */
public final class ServerOverrides {

	private ServerOverrides() {
	}

	public static String overrideName(final ServerData server) {
		if (server == null || server.serverIP == null) {
			return null;
		}
		final ServerEndpoint endpoint = ServerEndpoint.parse(server.serverIP);
		return ViaFabricPlus.get().servers().versionFor(endpoint.host(), endpoint.port());
	}

	public static ProtocolVersion overrideVersion(final ServerData server) {
		final String name = overrideName(server);
		return name == null ? null : ViaFabricPlus.get().versions().byName(name);
	}

	public static ProtocolVersion effectiveVersion(final ServerData server) {
		final ProtocolVersion override = overrideVersion(server);
		return override != null ? override : ViaFabricPlus.get().settings().targetVersion();
	}

	public static boolean openServerVersionPicker(final GuiScreen parent, final ServerData server, final Minecraft minecraft) {
		if (server == null || server.serverIP == null) {
			return false;
		}
		final ServerEndpoint endpoint = ServerEndpoint.parse(server.serverIP);
		final String serverName = server.serverName == null || server.serverName.trim().isEmpty()
			? endpoint.host()
			: server.serverName;
		final String label = serverName + " (" + endpoint.label() + ")";
		minecraft.displayGuiScreen(new VersionSelectionScreen(
			parent,
			label,
			() -> {
				final String override = ViaFabricPlus.get().servers().versionFor(endpoint.host(), endpoint.port());
				return ViaFabricPlus.get().versions().byName(override);
			},
			version -> ViaFabricPlus.get().servers().put(
				serverName,
				endpoint.host(),
				endpoint.port(),
				version == null ? null : version.name()
			)
		));
		return true;
	}

	/**
	 * Text for the selected server row overlay in the vanilla server list, or
	 * null when the server uses the global target version.
	 */
	public static String badgeText(final ServerData server) {
		final ProtocolVersion override = overrideVersion(server);
		return override == null ? null : "VFP: " + override.displayName();
	}

	public static int badgeColor(final ServerData server) {
		final ProtocolVersion override = overrideVersion(server);
		return override != null && override.isNative() ? 0x80FF80 : 0xFFD700;
	}

	/**
	 * Footer line on the multiplayer screen. Shows the selected server's
	 * effective version, including its override, or the global target version.
	 */
	public static String footerText(final ServerData selectedServer) {
		final ProtocolVersion target = ViaFabricPlus.get().settings().targetVersion();
		if (selectedServer == null) {
			return "ViaFabricPlus: " + target.displayName();
		}
		final ProtocolVersion override = overrideVersion(selectedServer);
		if (override != null) {
			return I18n.get("base.viafabricplus.server_version", override.displayName());
		}
		return I18n.get("base.viafabricplus.global_version", target.displayName());
	}

	public static int footerColor(final ServerData selectedServer) {
		final ProtocolVersion override = overrideVersion(selectedServer);
		if (override == null) {
			return 0xA0A0A0;
		}
		return override.isNative() ? 0x80FF80 : 0xFFD700;
	}
}
