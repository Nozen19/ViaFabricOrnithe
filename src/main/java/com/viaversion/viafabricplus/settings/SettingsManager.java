package com.viaversion.viafabricplus.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.protocol.ProtocolVersion;
import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.settings.impl.AdvancedSettings;
import com.viaversion.viafabricplus.settings.impl.GeneralSettings;
import com.viaversion.viafabricplus.settings.impl.VisualSettings;
import com.viaversion.viafabricplus.util.JsonUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Reads and writes settings.json and keeps track of the selected version and
 * favorite versions. The JSON layout matches ViaFabricPlus where the settings
 * overlap.
 */
public final class SettingsManager {

	private static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus");

	private final Path file;
	private final ProtocolVersions versions;
	private final GeneralSettings general = new GeneralSettings();
	private final VisualSettings visual = new VisualSettings();
	private final AdvancedSettings advanced = new AdvancedSettings();
	private final List<SettingGroup> groups = Arrays.asList(this.general, this.visual, this.advanced);
	private final Set<String> favorites = new LinkedHashSet<>();
	private final List<BiConsumer<ProtocolVersion, ProtocolVersion>> changeListeners = new CopyOnWriteArrayList<>();
	private volatile ProtocolVersion targetVersion;

	public SettingsManager(final Path file, final ProtocolVersions versions) {
		this.file = file;
		this.versions = versions;
		this.targetVersion = versions.nativeVersion();
	}

	public synchronized void load() {
		final JsonObject root = JsonUtil.readObject(this.file);
		for (final SettingGroup group : this.groups) {
			group.read(root);
		}

		String savedVersion = null;
		final JsonElement selected = root.get("selected_protocol_version");
		if (selected != null && selected.isJsonPrimitive() && selected.getAsJsonPrimitive().isString()) {
			savedVersion = selected.getAsString();
		}

		final ProtocolVersion parsed = this.versions.byName(savedVersion);
		if (this.general.saveSelectedProtocolVersion.isActive() && parsed != null) {
			this.targetVersion = parsed;
		} else {
			this.targetVersion = this.versions.nativeVersion();
		}

		this.favorites.clear();
		final JsonElement favoriteElement = root.get("favorite_protocol_versions");
		if (favoriteElement != null && favoriteElement.isJsonArray()) {
			for (final JsonElement element : favoriteElement.getAsJsonArray()) {
				if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
					final String name = element.getAsString();
					if (this.versions.byName(name) != null) {
						this.favorites.add(name);
					}
				}
			}
		}

		if (!Files.exists(this.file)) {
			this.saveQuietly();
		}
	}

	public synchronized void save() throws IOException {
		final JsonObject root = new JsonObject();
		for (final SettingGroup group : this.groups) {
			group.write(root);
		}
		root.addProperty("selected_protocol_version", this.targetVersion.name());

		final JsonArray favoriteArray = new JsonArray();
		for (final String favorite : this.favorites) {
			favoriteArray.add(favorite);
		}
		root.add("favorite_protocol_versions", favoriteArray);
		root.addProperty("native_protocol_version", this.versions.nativeVersion().name());

		JsonUtil.writeObject(this.file, root);
	}

	public synchronized void saveQuietly() {
		try {
			this.save();
		} catch (final IOException exception) {
			LOGGER.error("Failed to save ViaFabricPlus settings to {}", this.file, exception);
		}
	}

	public Path file() {
		return this.file;
	}

	public GeneralSettings general() {
		return this.general;
	}

	public VisualSettings visual() {
		return this.visual;
	}

	public AdvancedSettings advanced() {
		return this.advanced;
	}

	public List<SettingGroup> groups() {
		return this.groups;
	}

	public ProtocolVersion targetVersion() {
		return this.targetVersion;
	}

	public synchronized void setSelectedVersion(final ProtocolVersion newVersion) {
		if (newVersion == null || this.versions.byName(newVersion.name()) == null) {
			return;
		}

		final ProtocolVersion oldVersion = this.targetVersion;
		if (oldVersion.equals(newVersion)) {
			return;
		}

		this.targetVersion = newVersion;
		if (oldVersion != newVersion) {
			for (final BiConsumer<ProtocolVersion, ProtocolVersion> listener : this.changeListeners) {
				try {
					listener.accept(oldVersion, newVersion);
				} catch (final RuntimeException exception) {
					LOGGER.warn("Version change listener failed", exception);
				}
			}
		}
		this.saveQuietly();
	}

	public void addChangeListener(final BiConsumer<ProtocolVersion, ProtocolVersion> listener) {
		this.changeListeners.add(listener);
	}

	public synchronized boolean isFavorite(final ProtocolVersion version) {
		return version != null && this.favorites.contains(version.name());
	}

	public synchronized boolean toggleFavorite(final ProtocolVersion version) {
		if (version == null) {
			return false;
		}
		final String name = version.name();
		if (this.favorites.remove(name)) {
			this.saveQuietly();
			return false;
		}
		this.favorites.add(name);
		this.saveQuietly();
		return true;
	}

	public synchronized List<String> favorites() {
		return new ArrayList<>(this.favorites);
	}
}
