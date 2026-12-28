package com.viaversion.viafabricplus.protocol;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Version registry built from ViaFabricPlus's version metadata. It has no
 * Minecraft dependencies and can be tested on its own.
 */
public final class ProtocolVersions {

	public static final String NATIVE_VERSION_NAME = "b1.7-b1.7.3";
	public static final String AUTO_VERSION_NAME = "auto";

	private static final Set<String> APRIL_FOOLS_VERSIONS = new HashSet<>(Arrays.asList(
		"3D Shareware",
		"20w14infinite",
		"Combat Test 8c",
		"25w14craftmine"
	));

	private static volatile ProtocolVersions instance;

	private final Map<String, ProtocolVersion> byName;
	private final List<ProtocolVersion> newestFirst;
	private final List<ProtocolVersion> allWithAuto;
	private final ProtocolVersion auto;
	private final ProtocolVersion nativeVersion;

	private ProtocolVersions(
		final ProtocolVersion auto,
		final List<ProtocolVersion> newestFirst,
		final ProtocolVersion nativeVersion
	) {
		this.auto = auto;
		this.nativeVersion = nativeVersion;
		this.newestFirst = Collections.unmodifiableList(new ArrayList<>(newestFirst));

		final List<ProtocolVersion> all = new ArrayList<>(newestFirst.size() + 1);
		all.add(auto);
		all.addAll(newestFirst);
		this.allWithAuto = Collections.unmodifiableList(all);

		final Map<String, ProtocolVersion> map = new LinkedHashMap<>();
		map.put(auto.name(), auto);
		for (final ProtocolVersion version : newestFirst) {
			map.put(version.name(), version);
		}
		this.byName = Collections.unmodifiableMap(map);
	}

	public static ProtocolVersions get() {
		ProtocolVersions result = instance;
		if (result == null) {
			synchronized (ProtocolVersions.class) {
				result = instance;
				if (result == null) {
					result = loadDefault();
					instance = result;
				}
			}
		}
		return result;
	}

	public static ProtocolVersions loadDefault() {
		try (InputStream stream = ProtocolVersions.class.getResourceAsStream("/assets/viafabricplus/data/version-metadata.json")) {
			if (stream == null) {
				throw new IllegalStateException("Missing version metadata resource");
			}
			final JsonObject metadata = JsonParser.parseReader(
				new InputStreamReader(stream, StandardCharsets.UTF_8)
			).getAsJsonObject();
			return fromMetadata(metadata);
		} catch (final IllegalStateException exception) {
			throw exception;
		} catch (final Exception exception) {
			throw new IllegalStateException("Failed to load version metadata", exception);
		}
	}

	/**
	 * Builds a registry from the upstream metadata format and sorts it by
	 * release date, newest first. Sorting by date keeps April Fools and Combat
	 * Test versions in their correct place in the list.
	 */
	public static ProtocolVersions fromMetadata(final JsonObject metadata) {
		final List<ProtocolVersion> oldestFirst = new ArrayList<>();
		for (final Map.Entry<String, JsonElement> entry : metadata.entrySet()) {
			if (!entry.getValue().isJsonObject()) {
				continue;
			}

			final String name = entry.getKey();
			final JsonObject data = entry.getValue().getAsJsonObject();
			LocalDate releaseDate = null;
			if (data.has("release_date") && data.get("release_date").isJsonPrimitive()) {
				try {
					releaseDate = LocalDate.parse(data.get("release_date").getAsString());
				} catch (final RuntimeException ignored) {
					releaseDate = null;
				}
			}

			String titleKey = null;
			if (data.has("key") && data.get("key").isJsonPrimitive()) {
				titleKey = "version_title.viafabricplus." + data.get("key").getAsString();
			}

			oldestFirst.add(new ProtocolVersion(name, titleKey, releaseDate, categorize(name), false));
		}

		final List<ProtocolVersion> newestFirst = new ArrayList<>(oldestFirst);
		newestFirst.sort((left, right) -> {
			final LocalDate leftDate = left.releaseDate();
			final LocalDate rightDate = right.releaseDate();
			if (leftDate == null && rightDate == null) {
				return 0;
			}
			if (leftDate == null) {
				return 1;
			}
			if (rightDate == null) {
				return -1;
			}
			return rightDate.compareTo(leftDate);
		});

		final ProtocolVersion auto = new ProtocolVersion(
			AUTO_VERSION_NAME,
			"version_title.viafabricplus.auto_detect",
			null,
			ProtocolCategory.MODERN,
			true
		);

		ProtocolVersion nativeVersion = null;
		for (final ProtocolVersion version : newestFirst) {
			if (version.isNative()) {
				nativeVersion = version;
				break;
			}
		}
		if (nativeVersion == null) {
			throw new IllegalStateException("Version metadata does not contain " + NATIVE_VERSION_NAME);
		}

		return new ProtocolVersions(auto, newestFirst, nativeVersion);
	}

	/**
	 * Classifies a version name into the same broad eras as ViaFabricPlus.
	 */
	public static ProtocolCategory categorize(final String name) {
		if (APRIL_FOOLS_VERSIONS.contains(name)) {
			return ProtocolCategory.APRIL_FOOLS;
		}
		if (name.startsWith("c") && name.length() > 1 && Character.isDigit(name.charAt(1))) {
			return ProtocolCategory.CLASSIC;
		}
		if (name.startsWith("a") && name.length() > 1 && Character.isDigit(name.charAt(1))) {
			return ProtocolCategory.ALPHA;
		}
		if (name.startsWith("b") && name.length() > 1 && Character.isDigit(name.charAt(1))) {
			return ProtocolCategory.BETA;
		}

		try {
			final String releasePart = name.split("-", 2)[0].trim();
			final String[] parts = releasePart.split("\\.");
			final int major = Integer.parseInt(parts[0]);
			final int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
			if (major == 1 && minor < 16) {
				return ProtocolCategory.LEGACY;
			}
			return ProtocolCategory.MODERN;
		} catch (final RuntimeException ignored) {
			return ProtocolCategory.MODERN;
		}
	}

	public List<ProtocolVersion> newestFirst() {
		return this.newestFirst;
	}

	/**
	 * Every known version including the Auto entry, newest first.
	 */
	public List<ProtocolVersion> allWithAuto() {
		return this.allWithAuto;
	}

	public List<ProtocolVersion> entriesFor(final ProtocolCategory category) {
		if (category == ProtocolCategory.FAVORITES) {
			return Collections.emptyList();
		}
		if (category == ProtocolCategory.MODERN) {
			final List<ProtocolVersion> result = new ArrayList<>();
			result.add(this.auto);
			for (final ProtocolVersion version : this.newestFirst) {
				if (version.category() == ProtocolCategory.MODERN) {
					result.add(version);
				}
			}
			return result;
		}

		final List<ProtocolVersion> result = new ArrayList<>();
		for (final ProtocolVersion version : this.newestFirst) {
			if (version.category() == category) {
				result.add(version);
			}
		}
		return result;
	}

	public ProtocolVersion byName(final String name) {
		return name == null ? null : this.byName.get(name);
	}

	public ProtocolVersion autoVersion() {
		return this.auto;
	}

	public ProtocolVersion nativeVersion() {
		return this.nativeVersion;
	}

	public int size() {
		return this.allWithAuto.size();
	}
}
