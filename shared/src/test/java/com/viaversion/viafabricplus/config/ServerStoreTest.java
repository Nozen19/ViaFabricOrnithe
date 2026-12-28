package com.viaversion.viafabricplus.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerStoreTest {

	@Test
	void savesAndReloadsServers(@TempDir final Path tempDir) {
		final Path file = tempDir.resolve("servers.json");
		final ServerStore store = new ServerStore(file);
		store.load();
		assertTrue(store.servers().isEmpty());

		store.put("Legacy Home", "legacy.example.org", 25565, "1.20.3-1.20.4");
		store.put("Old Server", "old.example.org", 25570, null);
		assertTrue(store.file().toFile().isFile());

		final ServerStore reloaded = new ServerStore(file);
		reloaded.load();
		assertEquals(2, reloaded.servers().size());
		assertEquals("1.20.3-1.20.4", reloaded.versionFor("legacy.example.org", 25565));
		assertNull(reloaded.versionFor("old.example.org", 25570));
		assertEquals("Old Server", reloaded.servers().get(1).name());
	}

	@Test
	void lookupIsCaseInsensitiveAndIgnoresIpv6Brackets(@TempDir final Path tempDir) {
		final ServerStore store = new ServerStore(tempDir.resolve("servers.json"));
		store.load();
		store.put("Local", "LocalHost", 25565, "1.8.x");

		assertNotNull(store.findByAddress("localhost", 25565));
		assertNull(store.findByAddress("localhost", 25566));
		assertEquals("1.8.x", store.versionFor("LOCALHOST", 25565));

		store.put("IPv6", "[::1]", 25565, "1.12.2");
		assertEquals("1.12.2", store.versionFor("::1", 25565));
		assertEquals("1.12.2", store.versionFor("[::1]", 25565));
	}

	@Test
	void putUpdatesExistingEntryAndCanClearOverride(@TempDir final Path tempDir) {
		final ServerStore store = new ServerStore(tempDir.resolve("servers.json"));
		store.load();
		final SavedServer first = store.put("First", "example.org", 25565, null);
		final SavedServer second = store.put("Renamed", "example.org", 25565, "1.19.4");

		assertEquals(first, second);
		assertEquals(1, store.servers().size());
		assertEquals("Renamed", store.servers().get(0).name());
		assertEquals("1.19.4", store.versionFor("example.org", 25565));

		store.put("Renamed", "example.org", 25565, null);
		assertNull(store.versionFor("example.org", 25565));

		final ServerStore reloaded = new ServerStore(tempDir.resolve("servers.json"));
		reloaded.load();
		assertNull(reloaded.versionFor("example.org", 25565));
	}

	@Test
	void updateMovesAnEntryToANewAddress(@TempDir final Path tempDir) {
		final ServerStore store = new ServerStore(tempDir.resolve("servers.json"));
		store.load();
		final SavedServer a = store.put("A", "a.example.org", 25565, null);
		final SavedServer b = store.put("B", "b.example.org", 25565, "1.16");

		store.update(a, "A moved", "b.example.org", 25565, "1.17");
		assertEquals(1, store.servers().size());
		assertEquals(a, store.findByAddress("b.example.org", 25565));
		assertEquals("A moved", a.name());
		assertEquals("1.17", a.version());
		assertTrue(store.servers().indexOf(b) < 0);
	}

	@Test
	void removesServers(@TempDir final Path tempDir) {
		final ServerStore store = new ServerStore(tempDir.resolve("servers.json"));
		store.load();
		final SavedServer server = store.put("Gone", "gone.example.org", 25565, null);
		assertTrue(store.remove(server));
		assertTrue(store.servers().isEmpty());

		final ServerStore reloaded = new ServerStore(tempDir.resolve("servers.json"));
		reloaded.load();
		assertTrue(reloaded.servers().isEmpty());
	}
}
