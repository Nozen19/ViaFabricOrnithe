package com.viaversion.viafabricplus.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.viaversion.viafabricplus.config.ServerStore;
import com.viaversion.viafabricplus.protocol.ProtocolVersion;
import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.settings.SettingsManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BridgeTest {

	private final ProtocolVersions versions = ProtocolVersions.loadDefault();

	@Test
	void formatsIpv4AndIpv6Addresses() {
		assertEquals("example.org:25565", BridgeManager.formatAddress("example.org", 25565));
		assertEquals("[::1]:25570", BridgeManager.formatAddress("::1", 25570));
		assertEquals("[2001:db8::1]:25565", BridgeManager.formatAddress("[2001:db8::1]", 25565));
	}

	@Test
	void hashesFilesWithSha256(@TempDir final Path tempDir) throws Exception {
		final Path file = tempDir.resolve("abc.txt");
		Files.writeString(file, "abc", StandardCharsets.UTF_8);
		assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", BridgeProvisioner.sha256(file));
		assertEquals("", BridgeProvisioner.sha256(tempDir.resolve("missing.txt")));
	}

	@Test
	void extractsEmbeddedPluginBeforeRequiringViaProxy(@TempDir final Path tempDir) {
		final BridgeProvisioner provisioner = new BridgeProvisioner(tempDir.resolve("bridge"));
		final List<String> status = new ArrayList<>();

		final BridgeException exception = assertThrows(
			BridgeException.class,
			() -> provisioner.prepare(false, status::add)
		);

		assertTrue(Files.isRegularFile(provisioner.pluginJar()));
		assertEquals(BridgeProvisioner.PLUGIN_SHA256, BridgeProvisioner.sha256(provisioner.pluginJar()));
		assertTrue(exception.getMessage().contains("ViaProxy 3.5.1"));
		assertTrue(exception.getMessage().contains(provisioner.viaProxyJar().toString()));
		assertTrue(status.stream().anyMatch(line -> line.contains("Beta2Release")));
		assertFalse(Files.exists(provisioner.viaProxyJar()));
	}

	@Test
	void effectiveVersionUsesPerServerOverride(@TempDir final Path tempDir) throws Exception {
		final SettingsManager settings = new SettingsManager(tempDir.resolve("settings.json"), this.versions);
		settings.load();
		final ServerStore servers = new ServerStore(tempDir.resolve("servers.json"));
		servers.load();
		final BridgeManager bridge = new BridgeManager(tempDir.resolve("bridge"), settings, servers, this.versions);

		// Default global version is native Beta 1.7.3.
		assertEquals("b1.7-b1.7.3", bridge.effectiveVersion("example.org", 25565).name());

		// Global version applies when there is no override.
		settings.setSelectedVersion(this.versions.byName("1.20.3-1.20.4"));
		assertEquals("1.20.3-1.20.4", bridge.effectiveVersion("example.org", 25565).name());

		// Per-server override wins.
		servers.put("Example", "example.org", 25565, "1.12.2");
		assertEquals("1.12.2", bridge.effectiveVersion("example.org", 25565).name());
		assertEquals("1.20.3-1.20.4", bridge.effectiveVersion("other.example.org", 25565).name());

		// Unknown override names fall back to the global version.
		servers.put("Broken", "other.example.org", 25565, "not-a-version");
		assertEquals("1.20.3-1.20.4", bridge.effectiveVersion("other.example.org", 25565).name());

		// Auto is a non-native bridge version.
		final ProtocolVersion auto = this.versions.byName("auto");
		settings.setSelectedVersion(auto);
		assertFalse(bridge.effectiveVersion("other.example.org", 25565).isNative());
		assertTrue(bridge.effectiveVersion("other.example.org", 25565).isAuto());
	}

	@Test
	void buildsViaProxyAuthArguments(@TempDir final Path tempDir) throws Exception {
		final SettingsManager settings = new SettingsManager(tempDir.resolve("settings.json"), this.versions);
		settings.load();
		final ServerStore servers = new ServerStore(tempDir.resolve("servers.json"));
		servers.load();
		final BridgeManager bridge = new BridgeManager(tempDir.resolve("bridge"), settings, servers, this.versions);
		final ProtocolVersion target = this.versions.byName("1.20.3-1.20.4");

		final List<String> offline = bridge.buildCommand("example.org", 25565, target, 12345, -1);
		assertEquals("none", valueAfter(offline, "--auth-method"));
		assertFalse(offline.contains("--minecraft-account-index"));
		assertFalse(offline.contains("--betacraft-auth"));
		assertTrue(offline.contains("--frontend-online-mode=false"));
		assertEquals("1.20.3-1.20.4", valueAfter(offline, "--backend-version"));

		final List<String> online = bridge.buildCommand("example.org", 25565, target, 12345, 2);
		assertEquals("account", valueAfter(online, "--auth-method"));
		assertEquals("2", valueAfter(online, "--minecraft-account-index"));
		assertTrue(online.contains("--betacraft-auth"));
		assertTrue(online.contains("--frontend-online-mode=false"));
		assertEquals("example.org:25565", valueAfter(online, "--backend-address"));

		// BetaCraft authentication is on by default and can be turned off.
		settings.general().betaCraftAuthentication.set(false);
		final List<String> onlineWithoutBetaCraft = bridge.buildCommand("example.org", 25565, target, 12345, 2);
		assertFalse(onlineWithoutBetaCraft.contains("--betacraft-auth"));
	}

	@Test
	void nativeVersionRequiresAccountWhenOnlineModeIsEnabled(@TempDir final Path tempDir) throws Exception {
		final SettingsManager settings = new SettingsManager(tempDir.resolve("settings.json"), this.versions);
		settings.load();
		final ServerStore servers = new ServerStore(tempDir.resolve("servers.json"));
		servers.load();
		final BridgeManager bridge = new BridgeManager(tempDir.resolve("bridge"), settings, servers, this.versions);
		settings.general().onlineMode.set(true);

		// With online mode on, the native Beta 1.7.3 version goes through the
		// bridge, so a missing Microsoft account is reported before any start.
		final BridgeException exception = assertThrows(
			BridgeException.class,
			() -> bridge.resolveEndpoint("example.org", 25565)
		);
		assertTrue(exception.getMessage().contains("Microsoft account"));
	}

	private static String valueAfter(final List<String> args, final String option) {
		final int index = args.indexOf(option);
		assertTrue(index >= 0 && index + 1 < args.size(), "Missing value for " + option);
		return args.get(index + 1);
	}
}
