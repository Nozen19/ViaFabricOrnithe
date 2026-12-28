package com.viaversion.viafabricplus.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.protocol.ProtocolVersion;
import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.settings.impl.BridgeTimeout;
import com.viaversion.viafabricplus.settings.impl.PacketTranslationError;
import com.viaversion.viafabricplus.util.JsonUtil;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsManagerTest {

	private final ProtocolVersions versions = ProtocolVersions.loadDefault();

	@Test
	void createsDefaultFileAndUsesNativeVersion(@TempDir final Path tempDir) {
		final Path file = tempDir.resolve("viafabricplus/settings.json");
		final SettingsManager settings = new SettingsManager(file, this.versions);
		settings.load();

		assertTrue(Files.isRegularFile(file));
		assertEquals("b1.7-b1.7.3", settings.targetVersion().name());
		assertTrue(settings.general().saveSelectedProtocolVersion.isActive());
		assertTrue(settings.general().autoDownloadBridge.isActive());
		assertFalse(settings.general().onlineMode.isActive());
		assertTrue(settings.general().betaCraftAuthentication.isActive());
		assertEquals(PacketTranslationError.KICK, settings.general().ignorePacketTranslationErrors.get());
		assertEquals(BridgeTimeout.SECONDS_60, settings.general().bridgeConnectTimeout.get());
		assertTrue(settings.visual().modernTextures.isActive());
		assertTrue(settings.visual().showSelectedVersion.isActive());
		assertTrue(settings.visual().showTitleButton.isActive());
		assertTrue(settings.advanced().keepBridgeRunning.isActive());
		assertFalse(settings.isFavorite(settings.targetVersion()));
	}

	@Test
	void persistsVersionFavoritesAndSettings(@TempDir final Path tempDir) {
		final Path file = tempDir.resolve("settings.json");
		final SettingsManager settings = new SettingsManager(file, this.versions);
		settings.load();

		final ProtocolVersion target = this.versions.byName("1.20.3-1.20.4");
		settings.setSelectedVersion(target);
		settings.toggleFavorite(target);
		settings.toggleFavorite(this.versions.autoVersion());
		settings.general().ignorePacketTranslationErrors.set(PacketTranslationError.IGNORE);
		settings.general().autoDownloadBridge.set(false);
		settings.general().onlineMode.set(true);
		settings.general().betaCraftAuthentication.set(false);
		settings.visual().modernTextures.set(false);
		settings.visual().showTitleButton.set(false);
		settings.advanced().bridgeMemory.set(com.viaversion.viafabricplus.settings.impl.BridgeMemory.MB_2048);
		settings.saveQuietly();

		final SettingsManager reloaded = new SettingsManager(file, this.versions);
		reloaded.load();
		assertEquals("1.20.3-1.20.4", reloaded.targetVersion().name());
		assertTrue(reloaded.isFavorite(target));
		assertTrue(reloaded.isFavorite(this.versions.autoVersion()));
		assertEquals(PacketTranslationError.IGNORE, reloaded.general().ignorePacketTranslationErrors.get());
		assertFalse(reloaded.general().autoDownloadBridge.isActive());
		assertTrue(reloaded.general().onlineMode.isActive());
		assertFalse(reloaded.general().betaCraftAuthentication.isActive());
		assertFalse(reloaded.visual().modernTextures.isActive());
		assertFalse(reloaded.visual().showTitleButton.isActive());
		assertEquals(com.viaversion.viafabricplus.settings.impl.BridgeMemory.MB_2048, reloaded.advanced().bridgeMemory.get());

		final JsonObject json = JsonUtil.readObject(file);
		assertEquals("b1.7-b1.7.3", json.get("native_protocol_version").getAsString());
		assertTrue(json.getAsJsonObject("general").has("save_selected_protocol_version"));
		assertTrue(json.getAsJsonObject("general").has("beta_craft_authentication"));
		assertEquals(2, json.getAsJsonArray("favorite_protocol_versions").size());
	}

	@Test
	void ignoresSavedVersionWhenSavingIsDisabled(@TempDir final Path tempDir) {
		final Path file = tempDir.resolve("settings.json");
		final SettingsManager settings = new SettingsManager(file, this.versions);
		settings.load();
		final ProtocolVersion target = this.versions.byName("1.8.x");
		settings.setSelectedVersion(target);
		settings.general().saveSelectedProtocolVersion.set(false);
		settings.saveQuietly();

		final SettingsManager reloaded = new SettingsManager(file, this.versions);
		reloaded.load();
		assertEquals("b1.7-b1.7.3", reloaded.targetVersion().name());
	}

	@Test
	void toleratesCorruptAndUnknownValues(@TempDir final Path tempDir) throws Exception {
		final Path file = tempDir.resolve("settings.json");
		Files.writeString(file, "{ not valid json", StandardCharsets.UTF_8);
		final SettingsManager corrupt = new SettingsManager(file, this.versions);
		corrupt.load();
		assertEquals("b1.7-b1.7.3", corrupt.targetVersion().name());

		final JsonObject badValues = new JsonObject();
		final JsonObject general = new JsonObject();
		general.addProperty("save_selected_protocol_version", "yes");
		general.addProperty("ignore_packet_translation_errors", "NOT_AN_ENUM_VALUE");
		badValues.add("general", general);
		badValues.addProperty("selected_protocol_version", "99.99.99");
		badValues.add("favorite_protocol_versions", new com.google.gson.JsonArray());
		JsonUtil.writeObject(file, badValues);

		final SettingsManager reloaded = new SettingsManager(file, this.versions);
		reloaded.load();
		assertEquals("b1.7-b1.7.3", reloaded.targetVersion().name());
		assertTrue(reloaded.general().saveSelectedProtocolVersion.isActive());
		assertEquals(PacketTranslationError.KICK, reloaded.general().ignorePacketTranslationErrors.get());
	}

	@Test
	void notifiesChangeListeners(@TempDir final Path tempDir) {
		final SettingsManager settings = new SettingsManager(tempDir.resolve("settings.json"), this.versions);
		settings.load();
		final List<String> events = new ArrayList<>();
		settings.addChangeListener((oldVersion, newVersion) -> events.add(oldVersion.name() + "->" + newVersion.name()));

		settings.setSelectedVersion(this.versions.byName("1.12.2"));
		settings.setSelectedVersion(this.versions.byName("1.12.2"));
		settings.setSelectedVersion(this.versions.nativeVersion());

		assertEquals(List.of("b1.7-b1.7.3->1.12.2", "1.12.2->b1.7-b1.7.3"), events);
	}

	@Test
	void togglesFavorites(@TempDir final Path tempDir) {
		final SettingsManager settings = new SettingsManager(tempDir.resolve("settings.json"), this.versions);
		settings.load();
		final ProtocolVersion version = this.versions.byName("1.7.6-1.7.10");

		assertTrue(settings.toggleFavorite(version));
		assertTrue(settings.isFavorite(version));
		assertEquals(1, settings.favorites().size());
		assertFalse(settings.toggleFavorite(version));
		assertFalse(settings.isFavorite(version));
		assertTrue(settings.favorites().isEmpty());
	}
}
