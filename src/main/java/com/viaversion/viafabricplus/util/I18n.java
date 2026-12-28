package com.viaversion.viafabricplus.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Loads the ported ViaFabricPlus strings plus the strings that only exist in
 * this Beta 1.7.3 port.
 */
public final class I18n {

	private static final Map<String, String> TRANSLATIONS = load();

	private I18n() {
	}

	private static Map<String, String> load() {
		final Map<String, String> result = new HashMap<>();
		read("/assets/viafabricplus/lang/en_us.json", result);
		read("/assets/viafabricplus/lang/port_en_us.json", result);
		return result;
	}

	private static void read(final String path, final Map<String, String> target) {
		try (InputStream stream = I18n.class.getResourceAsStream(path)) {
			if (stream == null) {
				return;
			}

			final JsonObject object = JsonParser.parseReader(
				new InputStreamReader(stream, StandardCharsets.UTF_8)
			).getAsJsonObject();

			for (final Map.Entry<String, JsonElement> entry : object.entrySet()) {
				if (entry.getValue().isJsonPrimitive()) {
					target.put(entry.getKey(), entry.getValue().getAsString());
				}
			}
		} catch (final Exception exception) {
			throw new IllegalStateException("Failed to load translations from " + path, exception);
		}
	}

	public static String get(final String key) {
		return TRANSLATIONS.getOrDefault(key, key);
	}

	public static String get(final String key, final Object... args) {
		final String template = get(key);
		if (args == null || args.length == 0) {
			return template;
		}

		try {
			return String.format(Locale.ROOT, template, args);
		} catch (final RuntimeException exception) {
			return template;
		}
	}

	public static boolean has(final String key) {
		return TRANSLATIONS.containsKey(key);
	}
}
