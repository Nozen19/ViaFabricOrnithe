package com.viaversion.viafabricplus.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Small, dependency-free-to-call helper for reading and writing JSON files.
 */
public final class JsonUtil {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private JsonUtil() {
	}

	/**
	 * Reads a JSON object. Returns an empty object if the file does not exist or
	 * does not contain a valid JSON object.
	 */
	public static JsonObject readObject(final Path path) {
		if (path == null || !Files.isRegularFile(path)) {
			return new JsonObject();
		}

		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			final JsonElement element = JsonParser.parseReader(reader);
			if (element != null && element.isJsonObject()) {
				return element.getAsJsonObject();
			}
		} catch (final Exception ignored) {
			// Corrupt files should never stop the game from starting.
		}

		return new JsonObject();
	}

	public static void writeObject(final Path path, final JsonObject object) throws IOException {
		final Path parent = path.toAbsolutePath().getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}

		final Path temp = path.resolveSibling(path.getFileName().toString() + ".tmp");
		try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
			GSON.toJson(object, writer);
		}

		try {
			Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
		} catch (final IOException exception) {
			Files.deleteIfExists(temp);
			throw exception;
		}
	}

	public static String toJson(final JsonElement element) {
		return GSON.toJson(element);
	}
}
