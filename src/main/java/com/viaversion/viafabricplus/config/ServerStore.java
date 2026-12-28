package com.viaversion.viafabricplus.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.util.JsonUtil;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Stores saved servers and their optional version overrides in servers.json.
 */
public final class ServerStore {

	private static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus");

	private final Path file;
	private final List<SavedServer> servers = new ArrayList<>();

	public ServerStore(final Path file) {
		this.file = file;
	}

	public synchronized void load() {
		this.servers.clear();
		final JsonObject root = JsonUtil.readObject(this.file);
		final JsonElement listElement = root.get("servers");
		if (listElement == null || !listElement.isJsonArray()) {
			return;
		}

		for (final JsonElement element : listElement.getAsJsonArray()) {
			if (!element.isJsonObject()) {
				continue;
			}
			final JsonObject object = element.getAsJsonObject();
			final String address = string(object, "address");
			if (address == null || address.trim().isEmpty()) {
				continue;
			}

			String name = string(object, "name");
			if (name == null || name.trim().isEmpty()) {
				name = address;
			}

			int port = 25565;
			if (object.has("port") && object.get("port").isJsonPrimitive()) {
				try {
					port = object.get("port").getAsInt();
				} catch (final RuntimeException ignored) {
					port = 25565;
				}
			}
			if (port < 1 || port > 65535) {
				port = 25565;
			}

			this.servers.add(new SavedServer(name, address.trim(), port, string(object, "version")));
		}
	}

	private static String string(final JsonObject object, final String key) {
		final JsonElement element = object.get(key);
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			return element.getAsString();
		}
		return null;
	}

	public synchronized void save() throws IOException {
		final JsonObject root = new JsonObject();
		final JsonArray array = new JsonArray();
		for (final SavedServer server : this.servers) {
			final JsonObject object = new JsonObject();
			object.addProperty("name", server.name());
			object.addProperty("address", server.address());
			object.addProperty("port", server.port());
			if (server.version() != null) {
				object.addProperty("version", server.version());
			}
			array.add(object);
		}
		root.add("servers", array);
		JsonUtil.writeObject(this.file, root);
	}

	public synchronized void saveQuietly() {
		try {
			this.save();
		} catch (final IOException exception) {
			LOGGER.error("Failed to save ViaFabricPlus server list to {}", this.file, exception);
		}
	}

	public Path file() {
		return this.file;
	}

	public synchronized List<SavedServer> servers() {
		return Collections.unmodifiableList(new ArrayList<>(this.servers));
	}

	public synchronized SavedServer findByAddress(final String address, final int port) {
		final String wanted = SavedServer.key(address, port);
		for (final SavedServer server : this.servers) {
			if (server.key().equals(wanted)) {
				return server;
			}
		}
		return null;
	}

	/**
	 * Returns the configured override version name for this address, or null when
	 * the server uses the global version.
	 */
	public synchronized String versionFor(final String address, final int port) {
		final SavedServer server = this.findByAddress(address, port);
		return server == null ? null : server.version();
	}

	/**
	 * Adds a server or updates the entry with the same address and port.
	 */
	public synchronized SavedServer put(final String name, final String address, final int port, final String version) {
		final SavedServer existing = this.findByAddress(address, port);
		if (existing != null) {
			existing.setName(name);
			existing.setAddress(address);
			existing.setPort(port);
			existing.setVersion(version);
			this.saveQuietly();
			return existing;
		}

		final SavedServer created = new SavedServer(name, address, port, version);
		this.servers.add(created);
		this.saveQuietly();
		return created;
	}

	/**
	 * Saves edits to an existing server. Returns the resulting stored entry.
	 */
	public synchronized SavedServer update(
		final SavedServer original,
		final String name,
		final String address,
		final int port,
		final String version
	) {
		final SavedServer duplicate = this.findByAddress(address, port);
		if (original == null) {
			return this.put(name, address, port, version);
		}
		if (duplicate != null && duplicate != original) {
			this.servers.remove(duplicate);
		}

		original.setName(name);
		original.setAddress(address);
		original.setPort(port);
		original.setVersion(version);
		this.saveQuietly();
		return original;
	}

	public synchronized boolean remove(final SavedServer server) {
		final boolean removed = this.servers.remove(server);
		if (removed) {
			this.saveQuietly();
		}
		return removed;
	}
}
