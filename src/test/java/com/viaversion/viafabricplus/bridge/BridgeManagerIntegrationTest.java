package com.viaversion.viafabricplus.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.viaversion.viafabricplus.config.ServerStore;
import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.settings.SettingsManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

/**
 * Launches the real ViaProxy 3.5.1 release with the embedded Beta2Release
 * plugin. Disabled unless -Dvfp.viaproxy.jar points to the release jar, so
 * normal builds stay offline.
 */
@EnabledIfSystemProperty(named = "vfp.viaproxy.jar", matches = ".+")
class BridgeManagerIntegrationTest {

	@Test
	void startsViaProxyBridgeAndReturnsLocalEndpoint(@TempDir final Path tempDir) throws Exception {
		final Path sourceJar = Paths.get(System.getProperty("vfp.viaproxy.jar"));
		assertTrue(Files.isRegularFile(sourceJar), "ViaProxy jar should exist at " + sourceJar);

		final Path bridgeDir = tempDir.resolve("bridge");
		Files.createDirectories(bridgeDir);
		Files.copy(sourceJar, bridgeDir.resolve(BridgeProvisioner.VIA_PROXY_JAR_NAME), StandardCopyOption.REPLACE_EXISTING);

		final ProtocolVersions versions = ProtocolVersions.loadDefault();
		final SettingsManager settings = new SettingsManager(tempDir.resolve("settings.json"), versions);
		settings.load();
		settings.general().autoDownloadBridge.set(false);
		settings.general().bridgeConnectTimeout.set(com.viaversion.viafabricplus.settings.impl.BridgeTimeout.SECONDS_60);
		settings.setSelectedVersion(versions.byName("1.20.3-1.20.4"));

		final ServerStore servers = new ServerStore(tempDir.resolve("servers.json"));
		servers.load();
		final BridgeManager bridge = new BridgeManager(bridgeDir, settings, servers, versions);

		try {
			final Endpoint endpoint = bridge.resolveEndpoint("127.0.0.1", 25565);
			assertEquals("127.0.0.1", endpoint.host());
			assertTrue(endpoint.port() > 0);
			assertTrue(bridge.isRunning());
			assertTrue(bridge.statusLine().contains("ViaProxy ready"));
			assertEquals(endpoint.port(), bridge.localPort());
			assertTrue(Files.isRegularFile(bridgeDir.resolve("plugins").resolve(BridgeProvisioner.PLUGIN_JAR_NAME)));
			assertTrue(Files.isRegularFile(bridgeDir.resolve("viaproxy.log")));

			// A second call for the same server and version reuses the running process.
			final Endpoint again = bridge.resolveEndpoint("127.0.0.1", 25565);
			assertEquals(endpoint.port(), again.port());
		} finally {
			bridge.shutdown();
		}

		assertFalse(bridge.isRunning());
		assertNotNull(bridge.statusLine());
	}
}
