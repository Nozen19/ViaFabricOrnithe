package com.viaversion.viafabricplus.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProtocolVersionsTest {

	@Test
	void loadsAllUpstreamVersionsAndAuto() {
		final ProtocolVersions versions = ProtocolVersions.loadDefault("1.12.2");

		// 95 versions in ViaFabricPlus's metadata plus the Auto entry.
		assertEquals(96, versions.allWithAuto().size());
		assertEquals(95, versions.newestFirst().size());
		assertNotNull(versions.nativeVersion());
		assertEquals("1.12.2", versions.nativeVersion().name());
		assertTrue(versions.nativeVersion().isNative());
		assertTrue(versions.autoVersion().isAuto());
		assertEquals("auto", versions.autoVersion().name());
		assertEquals("26.4.1", versions.newestFirst().get(0).name());
		assertEquals("c0.0.15a-1", versions.newestFirst().get(versions.newestFirst().size() - 1).name());
	}

	@Test
	void nativeVersionDependsOnThePort() {
		final ProtocolVersions legacy = ProtocolVersions.loadDefault("1.8.x");
		assertEquals("1.8.x", legacy.nativeVersion().name());
		assertTrue(legacy.byName("1.8.x").isNative());
		assertFalse(legacy.byName("1.12.2").isNative());
		assertTrue(legacy.byName("1.8.x").title().contains("Native"));

		final ProtocolVersions modern = ProtocolVersions.loadDefault("1.12.2");
		assertEquals("1.12.2", modern.nativeVersion().name());
		assertTrue(modern.byName("1.12.2").isNative());
		assertFalse(modern.byName("1.8.x").isNative());
		assertFalse(modern.byName("b1.7-b1.7.3").isNative());

		final ProtocolVersions beta = ProtocolVersions.loadDefault();
		assertEquals("b1.7-b1.7.3", beta.nativeVersion().name());
		assertThrows(IllegalStateException.class, () -> ProtocolVersions.loadDefault("not-a-real-version"));
	}

	@Test
	void classifiesEveryEra() {
		assertEquals(ProtocolCategory.CLASSIC, ProtocolVersions.categorize("c0.30 CPE"));
		assertEquals(ProtocolCategory.CLASSIC, ProtocolVersions.categorize("c0.28-c0.30"));
		assertEquals(ProtocolCategory.ALPHA, ProtocolVersions.categorize("a1.2.3.5-a1.2.6"));
		assertEquals(ProtocolCategory.BETA, ProtocolVersions.categorize("b1.7-b1.7.3"));
		assertEquals(ProtocolCategory.BETA, ProtocolVersions.categorize("b1.8-b1.8.1"));
		assertEquals(ProtocolCategory.LEGACY, ProtocolVersions.categorize("1.0.0-1.0.1"));
		assertEquals(ProtocolCategory.LEGACY, ProtocolVersions.categorize("1.7.6-1.7.10"));
		assertEquals(ProtocolCategory.LEGACY, ProtocolVersions.categorize("1.8.x"));
		assertEquals(ProtocolCategory.LEGACY, ProtocolVersions.categorize("1.12.2"));
		assertEquals(ProtocolCategory.LEGACY, ProtocolVersions.categorize("1.15.2"));
		assertEquals(ProtocolCategory.MODERN, ProtocolVersions.categorize("1.16"));
		assertEquals(ProtocolCategory.MODERN, ProtocolVersions.categorize("1.20.3-1.20.4"));
		assertEquals(ProtocolCategory.MODERN, ProtocolVersions.categorize("26.4.1"));
		assertEquals(ProtocolCategory.APRIL_FOOLS, ProtocolVersions.categorize("3D Shareware"));
		assertEquals(ProtocolCategory.APRIL_FOOLS, ProtocolVersions.categorize("20w14infinite"));
		assertEquals(ProtocolCategory.APRIL_FOOLS, ProtocolVersions.categorize("Combat Test 8c"));
		assertEquals(ProtocolCategory.APRIL_FOOLS, ProtocolVersions.categorize("25w14craftmine"));
	}

	@Test
	void categoryTabsStartWithNewestAndAutoIsFirstInModern() {
		final ProtocolVersions versions = ProtocolVersions.loadDefault("1.12.2");

		final List<ProtocolVersion> modern = versions.entriesFor(ProtocolCategory.MODERN);
		assertEquals(versions.autoVersion(), modern.get(0));
		assertEquals("26.4.1", modern.get(1).name());

		final List<ProtocolVersion> legacy = versions.entriesFor(ProtocolCategory.LEGACY);
		assertEquals("1.15.2", legacy.get(0).name());
		assertTrue(legacy.contains(versions.byName("1.12.2")));
		assertTrue(legacy.contains(versions.byName("1.8.x")));
		assertFalse(legacy.contains(versions.autoVersion()));

		final List<ProtocolVersion> beta = versions.entriesFor(ProtocolCategory.BETA);
		assertEquals("b1.8-b1.8.1", beta.get(0).name());
		assertEquals("b1.7-b1.7.3", beta.get(1).name());

		final List<ProtocolVersion> april = versions.entriesFor(ProtocolCategory.APRIL_FOOLS);
		assertEquals(4, april.size());
		assertTrue(april.get(0).releaseDate() != null);
		assertTrue(versions.entriesFor(ProtocolCategory.FAVORITES).isEmpty());
	}

	@Test
	void parsesReleaseDatesAndTitles() {
		final ProtocolVersion version = ProtocolVersions.loadDefault("1.12.2").byName("b1.8-b1.8.1");
		assertNotNull(version);
		assertEquals("2011-09-14", version.releaseDate().toString());
		assertEquals("Adventure Update", version.title());
		assertFalse(version.title().isEmpty());

		final ProtocolVersion nativeVersion = ProtocolVersions.loadDefault("1.12.2").nativeVersion();
		assertTrue(nativeVersion.title().contains("Native"));
		assertNull(ProtocolVersions.loadDefault("1.12.2").byName("not-a-version"));
	}

	@Test
	void buildsRegistryFromMetadata() {
		final JsonObject metadata = new JsonObject();
		final JsonObject old = new JsonObject();
		old.addProperty("release_date", "2011-06-29");
		metadata.add("b1.7-b1.7.3", old);
		final JsonObject newer = new JsonObject();
		newer.addProperty("release_date", "2024-04-23");
		newer.addProperty("key", "bats_and_pots");
		metadata.add("1.20.5-1.20.6", newer);

		final ProtocolVersions versions = ProtocolVersions.fromMetadata(metadata, "b1.7-b1.7.3");
		assertEquals(2, versions.newestFirst().size());
		assertEquals("1.20.5-1.20.6", versions.newestFirst().get(0).name());
		assertEquals("Bats and Pots", versions.newestFirst().get(0).title());
		assertEquals(ProtocolCategory.BETA, versions.newestFirst().get(1).category());
		assertTrue(versions.byName("b1.7-b1.7.3").isNative());
	}
}
