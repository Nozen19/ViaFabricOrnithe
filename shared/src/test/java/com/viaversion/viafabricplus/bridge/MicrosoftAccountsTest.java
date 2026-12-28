package com.viaversion.viafabricplus.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MicrosoftAccountsTest {

	@Test
	void findsMicrosoftAccountIndexInViaProxySaves(@TempDir final Path tempDir) throws Exception {
		final Path file = tempDir.resolve("saves.json");
		final String json = "{\"accountsV4\":["
			+ "{\"accountType\":\"net.raphimc.viaproxy.saves.impl.accounts.OfflineAccount\",\"name\":\"Offline\",\"uuid\":\"00000000-0000-3000-8000-000000000000\"},"
			+ "{\"accountType\":\"net.raphimc.viaproxy.saves.impl.accounts.MicrosoftAccount\",\"javaAuthManager\":{}},"
			+ "{\"accountType\":\"net.raphimc.viaproxy.saves.impl.accounts.MicrosoftAccount\",\"javaAuthManager\":{}}"
			+ "],\"ui\":{}}";
		Files.write(file, json.getBytes(StandardCharsets.UTF_8));

		assertEquals(1, MicrosoftAccounts.findMicrosoftAccountIndex(file));
		assertEquals(2, MicrosoftAccounts.countMicrosoftAccounts(file));
		assertTrue(MicrosoftAccounts.hasMicrosoftAccount(file));
	}

	@Test
	void returnsNoAccountForMissingOrCorruptFiles(@TempDir final Path tempDir) throws Exception {
		final Path file = tempDir.resolve("saves.json");
		assertEquals(-1, MicrosoftAccounts.findMicrosoftAccountIndex(file));
		assertEquals(0, MicrosoftAccounts.countMicrosoftAccounts(file));
		assertFalse(MicrosoftAccounts.hasMicrosoftAccount(file));

		Files.write(file, "not valid json".getBytes(StandardCharsets.UTF_8));
		assertEquals(-1, MicrosoftAccounts.findMicrosoftAccountIndex(file));
		assertEquals(0, MicrosoftAccounts.countMicrosoftAccounts(file));

		Files.write(
			file,
			"{\"accountsV4\":[{\"accountType\":\"net.raphimc.viaproxy.saves.impl.accounts.OfflineAccount\"}]}".getBytes(StandardCharsets.UTF_8)
		);
		assertEquals(-1, MicrosoftAccounts.findMicrosoftAccountIndex(file));
		assertEquals(0, MicrosoftAccounts.countMicrosoftAccounts(file));
	}
}
