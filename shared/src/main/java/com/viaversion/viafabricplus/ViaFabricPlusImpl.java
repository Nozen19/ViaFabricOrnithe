package com.viaversion.viafabricplus;

import com.viaversion.viafabricplus.bridge.BridgeManager;
import com.viaversion.viafabricplus.bridge.MicrosoftLoginManager;
import com.viaversion.viafabricplus.config.ServerStore;
import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.settings.SettingsManager;
import java.nio.file.Path;

/**
 * Owns every long-lived component of an Ornithe port.
 */
public final class ViaFabricPlusImpl {

	private final Path path;
	private final String portName;
	private final ProtocolVersions versions;
	private final SettingsManager settings;
	private final ServerStore servers;
	private final BridgeManager bridge;
	private final MicrosoftLoginManager microsoftLogin;

	public ViaFabricPlusImpl(final Path configRoot, final String nativeVersionName, final String portName) {
		this.path = configRoot.resolve("viafabricplus");
		this.portName = portName;
		this.versions = ProtocolVersions.loadDefault(nativeVersionName);
		this.settings = new SettingsManager(this.path.resolve("settings.json"), this.versions);
		this.servers = new ServerStore(this.path.resolve("servers.json"));
		this.settings.load();
		this.servers.load();
		this.bridge = new BridgeManager(this.path.resolve("bridge"), this.settings, this.servers, this.versions);
		this.microsoftLogin = new MicrosoftLoginManager(
			this.path.resolve("bridge"),
			this.settings,
			this.bridge::stop
		);

		ViaFabricPlus.LOGGER.info(
			"Loaded ViaFabricPlus port config for {}: {} versions, target {}, {} saved server overrides",
			this.portName,
			this.versions.size(),
			this.settings.targetVersion().name(),
			this.servers.servers().size()
		);
	}

	public Path path() {
		return this.path;
	}

	public String portName() {
		return this.portName;
	}

	public ProtocolVersions versions() {
		return this.versions;
	}

	public SettingsManager settings() {
		return this.settings;
	}

	public ServerStore servers() {
		return this.servers;
	}

	public BridgeManager bridge() {
		return this.bridge;
	}

	public MicrosoftLoginManager microsoftLogin() {
		return this.microsoftLogin;
	}

	public void shutdown() {
		this.microsoftLogin.shutdown();
		this.bridge.shutdown();
	}
}
