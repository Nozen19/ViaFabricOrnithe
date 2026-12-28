package com.viaversion.viafabricplus.texture;

import com.viaversion.viafabricplus.ViaFabricPlus;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resource.pack.TexturePack;
import net.minecraft.client.resource.pack.TexturePacks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Generates the port's modern-texture pack in the instance's texturepacks
 * folder and forces Beta 1.7.3 to use it.
 *
 * <p>The embedded pack is Backport Everything b1.7-b1.7.3 by samfortyseven,
 * which backports modern Minecraft textures to the Beta 1.7.3 atlas format.
 * Every install checks the SHA-256 and replaces an outdated copy in place.</p>
 */
public final class ModernTexturePack {

	public static final String PACK_FILE_NAME = "ViaFabricPlus-Modern-Textures.zip";
	public static final String PACK_RESOURCE =
		"/assets/viafabricplus/textures/BackportEverything-b1.7-b1.7.3.zip";
	public static final String PACK_SHA256 =
		"f6b890b76e740eba0efbe241f4fa8ae545665a074afea80b52c374e17a367062";
	public static final String PACK_SOURCE = "Backport Everything b1.7-b1.7.3 (1.21.11 textures)";

	private static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus");
	private static final int BUFFER_SIZE = 8192;
	private static final String DEFAULT_PACK_NAME = "Default";

	private volatile File gameDir;

	/**
	 * Copies the embedded pack into {@code <gameDir>/texturepacks} and replaces
	 * an older or damaged copy. Returns the installed pack file.
	 */
	public Path ensureInstalled(final File gameDir) throws IOException {
		if (gameDir == null) {
			throw new IOException("The Minecraft game directory is not available.");
		}
		this.gameDir = gameDir;

		final Path texturePacksDir = new File(gameDir, "texturepacks").toPath();
		Files.createDirectories(texturePacksDir);
		final Path target = texturePacksDir.resolve(PACK_FILE_NAME);
		if (Files.isRegularFile(target) && PACK_SHA256.equals(sha256(target))) {
			return target;
		}

		final Path temp = texturePacksDir.resolve(PACK_FILE_NAME + ".part");
		try (InputStream input = ModernTexturePack.class.getResourceAsStream(PACK_RESOURCE)) {
			if (input == null) {
				throw new IOException("The embedded modern texture pack is missing from this build.");
			}
			Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
		}

		final String digest = sha256(temp);
		if (!PACK_SHA256.equals(digest)) {
			Files.deleteIfExists(temp);
			throw new IOException("The embedded modern texture pack failed its checksum check.");
		}

		try {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		} catch (final IOException exception) {
			Files.deleteIfExists(target);
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		}
		LOGGER.info("Created modern texture pack {} from {}", target, PACK_SOURCE);
		return target;
	}

	/**
	 * Runs before Beta 1.7.3 reads {@code options.skin} and loads texture packs,
	 * so the generated pack becomes the active pack on every launch.
	 */
	public boolean applyAtStartup(final Minecraft minecraft, final File gameDir) {
		this.gameDir = gameDir;
		if (minecraft == null || minecraft.options == null) {
			return false;
		}
		if (!ViaFabricPlus.get().settings().visual().modernTextures.isActive()) {
			return false;
		}

		try {
			this.ensureInstalled(gameDir);
		} catch (final IOException exception) {
			LOGGER.error("Could not create the modern texture pack", exception);
			return false;
		}

		minecraft.options.skin = PACK_FILE_NAME;
		minecraft.options.save();
		LOGGER.info("Enabled modern texture pack {} ({})", PACK_FILE_NAME, PACK_SOURCE);
		return true;
	}

	/**
	 * Applies or removes the pack while the game is running. Called when the
	 * setting is toggled in the settings screen.
	 */
	public void applyNow(final Minecraft minecraft) {
		final boolean enabled = ViaFabricPlus.get().settings().visual().modernTextures.isActive();
		if (enabled) {
			try {
				this.ensureInstalled(this.gameDir != null ? this.gameDir : new File("."));
			} catch (final IOException exception) {
				LOGGER.error("Could not update the modern texture pack", exception);
			}
		}
		if (minecraft == null || minecraft.options == null || minecraft.texturePacks == null) {
			return;
		}

		final TexturePacks packs = minecraft.texturePacks;
		final String desiredName = enabled ? PACK_FILE_NAME : DEFAULT_PACK_NAME;
		final TexturePack desired = findPack(packs, desiredName);
		if (desired != null) {
			if (!desired.name.equals(minecraft.options.skin)) {
				packs.select(desired);
			}
			// Ornithe's resource loader selects a wrapper pack internally, so
			// keep the real pack name in options.txt for the next launch.
			minecraft.options.skin = desired.name;
			minecraft.options.save();
		}

		if (minecraft.textureManager != null) {
			minecraft.textureManager.reload();
		}
		LOGGER.info(
			enabled ? "Applied modern texture pack {}" : "Disabled modern texture pack {}",
			PACK_FILE_NAME
		);
	}

	private static TexturePack findPack(final TexturePacks packs, final String name) {
		for (final TexturePack pack : packs.getAvailable()) {
			if (pack.name != null && pack.name.equals(name)) {
				return pack;
			}
		}
		return null;
	}

	public static String sha256(final Path file) {
		try (InputStream input = Files.newInputStream(file)) {
			final MessageDigest digest = MessageDigest.getInstance("SHA-256");
			final byte[] buffer = new byte[BUFFER_SIZE];
			int read;
			while ((read = input.read(buffer)) != -1) {
				digest.update(buffer, 0, read);
			}
			final byte[] bytes = digest.digest();
			final StringBuilder builder = new StringBuilder(bytes.length * 2);
			for (final byte value : bytes) {
				builder.append(Character.forDigit((value >> 4) & 0xF, 16));
				builder.append(Character.forDigit(value & 0xF, 16));
			}
			return builder.toString();
		} catch (final IOException | NoSuchAlgorithmException exception) {
			return "";
		}
	}
}
