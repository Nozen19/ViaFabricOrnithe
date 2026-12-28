package com.viaversion.viafabricplus.texture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModernTexturePackTest {

	@Test
	void createsModernTexturePackWithBetaAtlases(@TempDir final Path tempDir) throws Exception {
		final ModernTexturePack pack = new ModernTexturePack();
		final Path installed = pack.ensureInstalled(tempDir.toFile());

		assertEquals(tempDir.resolve("texturepacks").resolve(ModernTexturePack.PACK_FILE_NAME), installed);
		assertEquals(ModernTexturePack.PACK_SHA256, ModernTexturePack.sha256(installed));

		try (ZipFile zip = new ZipFile(installed.toFile())) {
			assertNotNull(zip.getEntry("pack.txt"));
			assertNotNull(zip.getEntry("pack.png"));
			assertNotNull(zip.getEntry("terrain.png"));
			assertNotNull(zip.getEntry("gui/items.png"));
			assertNotNull(zip.getEntry("gui/icons.png"));

			try (InputStream input = zip.getInputStream(zip.getEntry("terrain.png"))) {
				final BufferedImage terrain = ImageIO.read(input);
				assertNotNull(terrain);
				assertEquals(256, terrain.getWidth());
				assertEquals(256, terrain.getHeight());
			}
			try (InputStream input = zip.getInputStream(zip.getEntry("gui/items.png"))) {
				final BufferedImage items = ImageIO.read(input);
				assertNotNull(items);
				assertEquals(256, items.getWidth());
				assertEquals(256, items.getHeight());
			}
			try (InputStream input = zip.getInputStream(zip.getEntry("pack.txt"))) {
				final String description = new String(input.readAllBytes(), StandardCharsets.UTF_8);
				assertTrue(description.toLowerCase().contains("backport"));
			}
		}
	}

	@Test
	void replacesDamagedOrOutdatedPack(@TempDir final Path tempDir) throws Exception {
		final ModernTexturePack pack = new ModernTexturePack();
		final Path installed = pack.ensureInstalled(tempDir.toFile());
		Files.writeString(installed, "old pack", StandardCharsets.UTF_8);

		final Path updated = pack.ensureInstalled(tempDir.toFile());

		assertEquals(ModernTexturePack.PACK_SHA256, ModernTexturePack.sha256(updated));
		assertFalse(Files.exists(installed.resolveSibling(ModernTexturePack.PACK_FILE_NAME + ".part")));
		assertEquals(1L, Files.list(installed.getParent()).count());
	}
}
