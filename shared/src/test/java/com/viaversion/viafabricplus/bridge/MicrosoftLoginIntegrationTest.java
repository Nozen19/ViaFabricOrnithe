package com.viaversion.viafabricplus.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.settings.SettingsManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

/**
 * Starts ViaProxy's console, requests a Microsoft device login code, and then
 * cancels. Disabled unless -Dvfp.viaproxy.jar points to the release jar, so
 * normal builds stay offline. It does not complete a login or use an account.
 */
@EnabledIfSystemProperty(named = "vfp.viaproxy.jar", matches = ".+")
class MicrosoftLoginIntegrationTest {

	@Test
	void requestsMicrosoftLoginLinkAndCancels(@TempDir final Path tempDir) throws Exception {
		final Path sourceJar = Paths.get(System.getProperty("vfp.viaproxy.jar"));
		assertTrue(Files.isRegularFile(sourceJar), "ViaProxy jar should exist at " + sourceJar);

		final Path bridgeDir = tempDir.resolve("bridge");
		Files.createDirectories(bridgeDir);
		Files.copy(sourceJar, bridgeDir.resolve(BridgeProvisioner.VIA_PROXY_JAR_NAME), StandardCopyOption.REPLACE_EXISTING);

		final ProtocolVersions versions = ProtocolVersions.loadDefault("1.12.2");
		final SettingsManager settings = new SettingsManager(tempDir.resolve("settings.json"), versions);
		settings.load();
		settings.general().autoDownloadBridge.set(false);
		final MicrosoftLoginManager login = new MicrosoftLoginManager(bridgeDir, settings, null);
		try {
			assertFalse(login.hasMicrosoftAccount());
			login.start();

			final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(45L);
			while (System.nanoTime() < deadline && login.isRunning() && login.lastError() == null
				&& (login.loginUrl() == null || login.userCode() == null)) {
				Thread.sleep(200L);
			}

			assertNull(login.lastError(), "Login error: " + login.lastError() + ", status: " + login.statusLine());
			assertNotNull(login.loginUrl(), "No login link. Status: " + login.statusLine());
			assertTrue(login.loginUrl().startsWith("https://"), login.loginUrl());
			assertNotNull(login.userCode(), "No login code. Status: " + login.statusLine());
			assertFalse(login.userCode().trim().isEmpty());
			assertTrue(login.isRunning());
		} finally {
			login.cancel();
			final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10L);
			while (login.isRunning() && System.nanoTime() < deadline) {
				Thread.sleep(100L);
			}
			login.shutdown();
		}
		assertFalse(login.isRunning());
	}
}
