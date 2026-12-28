package com.viaversion.viafabricplus.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

/**
 * Downloads the pinned ViaProxy 3.5.1 release from GitHub and checks it against
 * the embedded checksum. Disabled unless -Dvfp.download=true is set, so normal
 * builds stay offline.
 */
@EnabledIfSystemProperty(named = "vfp.download", matches = "true")
class BridgeDownloadIntegrationTest {

	@Test
	void downloadsVerifiesAndExtractsViaProxy(@TempDir final Path tempDir) throws Exception {
		final BridgeProvisioner provisioner = new BridgeProvisioner(tempDir.resolve("bridge"));
		final List<String> status = new ArrayList<>();

		provisioner.prepare(true, status::add);

		assertTrue(Files.isRegularFile(provisioner.viaProxyJar()));
		assertEquals(BridgeProvisioner.VIA_PROXY_SHA256, BridgeProvisioner.sha256(provisioner.viaProxyJar()));
		assertTrue(Files.isRegularFile(provisioner.pluginJar()));
		assertEquals(BridgeProvisioner.PLUGIN_SHA256, BridgeProvisioner.sha256(provisioner.pluginJar()));
		assertTrue(status.stream().anyMatch(line -> line.contains("Downloading ViaProxy 3.5.1")));
		assertTrue(status.stream().anyMatch(line -> line.contains("is ready")));
		assertTrue(Files.notExists(provisioner.viaProxyJar().resolveSibling(BridgeProvisioner.VIA_PROXY_JAR_NAME + ".part")));

		// A second call must reuse the verified jar without downloading again.
		final List<String> secondRun = new ArrayList<>();
		provisioner.prepare(true, secondRun::add);
		assertTrue(secondRun.isEmpty());
	}
}
