package com.viaversion.viafabricplus;

import com.viaversion.viafabricplus.bridge.BridgeManager;
import com.viaversion.viafabricplus.bridge.MicrosoftLoginManager;
import com.viaversion.viafabricplus.config.ServerStore;
import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.settings.SettingsManager;
import com.viaversion.viafabricplus.texture.ModernTexturePack;
import java.nio.file.Path;

/**
 * Owns every long-lived component of the port.
 */
public final class ViaFabricPlusImpl {

	private final Path path;
	private final ProtocolVersions versions;
	private final SettingsManager settings;
	private final ServerStore servers;
	private final BridgeManager bridge;
	private final ModernTexturePack modernTexturePack;
	private final MicrosoftLoginManager microsoftLogin;

	public ViaFabricPlusImpl(final Path configRoot) {
		this.path = configRoot.resolve("viafabricplus");
		this.versions = ProtocolVersions.get();
		this.settings = new SettingsManager(this.path.resolve("settings.json"), this.versions);
		this.servers = new ServerStore(this.path.resolve("servers.json"));
		this.settings.load();
		this.servers.load();
		this.bridge = new BridgeManager(this.path.resolve("bridge"), this.settings, this.servers, this.versions);
		this.modernTexturePack = new ModernTexturePack();
		this.microsoftLogin = new MicrosoftLoginManager(
			this.path.resolve("bridge"),
			this.settings,
			this.bridge::stop
		);

		ViaFabricPlus.LOGGER.info(
			"Loaded ViaFabricPlus port config: {} versions, target {}, {} saved servers",
			this.versions.size(),
			this.settings.targetVersion().name(),
			this.servers.servers().size()
		);
	}

	public Path path() {
		return this.path;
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

	public ModernTexturePack modernTexturePack() {
		return this.modernTexturePack;
	}

	public MicrosoftLoginManager microsoftLogin() {
		return this.microsoftLogin;
	}

	public void shutdown() {
		this.microsoftLogin.shutdown();
		this.bridge.shutdown();
	}
}
