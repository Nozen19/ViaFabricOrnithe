package com.viaversion.viafabricplus.bridge;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.function.Consumer;

/**
 * Provides the two external pieces required by the bridge:
 *
 * <ul>
 *   <li>ViaProxy 3.5.1, downloaded from the official GitHub release and checked
 *       against a pinned SHA-256 checksum.</li>
 *   <li>The Beta2Release ViaProxy plugin, which is embedded in this mod and
 *       extracted next to the proxy jar.</li>
 * </ul>
 */
public final class BridgeProvisioner {

	public static final String VIA_PROXY_VERSION = "3.5.1";
	public static final String VIA_PROXY_JAR_NAME = "ViaProxy-" + VIA_PROXY_VERSION + ".jar";
	public static final String VIA_PROXY_URL =
		"https://github.com/ViaVersion/ViaProxy/releases/download/v" + VIA_PROXY_VERSION + "/" + VIA_PROXY_JAR_NAME;
	public static final String VIA_PROXY_SHA256 =
		"d2e5a69bea90e3b5d9e1c8be182070f9af22b008d1ba2ddae998bd3961be660c";

	public static final String PLUGIN_JAR_NAME = "ViaProxyBeta2Release-1.0.0.jar";
	public static final String PLUGIN_RESOURCE = "/assets/viafabricplus/bridge/" + PLUGIN_JAR_NAME;
	public static final String PLUGIN_SHA256 =
		"a532015b631d08d340ca63f809ba97a0162ef52c7d6b8ba0c6ecd3fbed81e71a";

	private static final int BUFFER_SIZE = 8192;
	private static final long PROGRESS_STEP_BYTES = 2L * 1024L * 1024L;

	private final Path bridgeDir;

	public BridgeProvisioner(final Path bridgeDir) {
		this.bridgeDir = bridgeDir;
	}

	public Path bridgeDir() {
		return this.bridgeDir;
	}

	public Path viaProxyJar() {
		return this.bridgeDir.resolve(VIA_PROXY_JAR_NAME);
	}

	public Path pluginsDir() {
		return this.bridgeDir.resolve("plugins");
	}

	public Path pluginJar() {
		return this.pluginsDir().resolve(PLUGIN_JAR_NAME);
	}

	public Path logFile() {
		return this.bridgeDir.resolve("viaproxy.log");
	}

	/**
	 * Makes sure the embedded plugin and the ViaProxy jar are ready.
	 *
	 * @param autoDownload whether ViaProxy may be downloaded from GitHub
	 * @param status receives short progress messages
	 */
	public void prepare(final boolean autoDownload, final Consumer<String> status) throws BridgeException {
		try {
			Files.createDirectories(this.bridgeDir);
			Files.createDirectories(this.pluginsDir());
			this.extractPlugin(status);
			this.ensureViaProxyJar(autoDownload, status);
		} catch (final BridgeException exception) {
			throw exception;
		} catch (final Exception exception) {
			throw new BridgeException("Could not prepare the ViaProxy bridge: " + exception.getMessage(), exception);
		}
	}

	private void extractPlugin(final Consumer<String> status) throws IOException {
		final Path target = this.pluginJar();
		// A plugin jar from a different build is fine to replace: the embedded one
		// is the version this port was built and tested with.
		if (Files.isRegularFile(target) && PLUGIN_SHA256.equals(sha256(target))) {
			return;
		}

		status.accept("Extracting the Beta2Release bridge plugin...");
		final Path temp = this.pluginsDir().resolve(PLUGIN_JAR_NAME + ".part");
		try (InputStream input = BridgeProvisioner.class.getResourceAsStream(PLUGIN_RESOURCE)) {
			if (input == null) {
				throw new BridgeException("The embedded Beta2Release plugin is missing from this build.");
			}
			Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
		}

		final String digest = sha256(temp);
		if (!PLUGIN_SHA256.equals(digest)) {
			Files.deleteIfExists(temp);
			throw new BridgeException("The embedded Beta2Release plugin failed its checksum check.");
		}
		moveReplacing(temp, target);
	}

	private void ensureViaProxyJar(final boolean autoDownload, final Consumer<String> status) throws IOException, BridgeException {
		final Path target = this.viaProxyJar();
		if (Files.isRegularFile(target) && VIA_PROXY_SHA256.equals(sha256(target))) {
			return;
		}

		if (!autoDownload) {
			throw new BridgeException(
				"ViaProxy " + VIA_PROXY_VERSION + " was not found at " + target + ". "
					+ "Download " + VIA_PROXY_URL + " and put it there, or enable automatic download in the settings."
			);
		}

		status.accept("Downloading ViaProxy " + VIA_PROXY_VERSION + "...");
		final Path part = this.bridgeDir.resolve(VIA_PROXY_JAR_NAME + ".part");
		Files.deleteIfExists(part);

		HttpURLConnection connection = null;
		try {
			connection = (HttpURLConnection) URI.create(VIA_PROXY_URL).toURL().openConnection();
			connection.setInstanceFollowRedirects(true);
			connection.setConnectTimeout(15_000);
			connection.setReadTimeout(30_000);
			connection.setRequestProperty("User-Agent", "ViaFabricPlus-Beta173-Port/1.0");

			final int code = connection.getResponseCode();
			if (code != HttpURLConnection.HTTP_OK) {
				throw new BridgeException("GitHub returned HTTP " + code + " while downloading ViaProxy.");
			}

			final long total = connection.getContentLengthLong();
			long downloaded = 0L;
			long nextProgress = PROGRESS_STEP_BYTES;
			try (InputStream input = connection.getInputStream();
				OutputStream output = Files.newOutputStream(part)) {
				final byte[] buffer = new byte[BUFFER_SIZE];
				int read;
				while ((read = input.read(buffer)) != -1) {
					output.write(buffer, 0, read);
					downloaded += read;
					if (downloaded >= nextProgress) {
						status.accept(formatDownloadStatus(downloaded, total));
						nextProgress += PROGRESS_STEP_BYTES;
					}
				}
			}

			final String digest = sha256(part);
			if (!VIA_PROXY_SHA256.equals(digest)) {
				throw new BridgeException(
					"The downloaded ViaProxy jar failed its SHA-256 checksum. "
						+ "Expected " + VIA_PROXY_SHA256 + " but got " + digest + "."
				);
			}
			moveReplacing(part, target);
			status.accept("ViaProxy " + VIA_PROXY_VERSION + " is ready.");
		} catch (final BridgeException exception) {
			Files.deleteIfExists(part);
			throw exception;
		} catch (final IOException exception) {
			Files.deleteIfExists(part);
			throw new BridgeException(
				"Could not download ViaProxy " + VIA_PROXY_VERSION + ": " + exception.getMessage()
					+ ". You can put the jar at " + target + " manually.",
				exception
			);
		} finally {
			if (connection != null) {
				connection.disconnect();
			}
		}
	}

	private static String formatDownloadStatus(final long downloaded, final long total) {
		final long downloadedMb = downloaded / (1024L * 1024L);
		if (total > 0) {
			final long totalMb = total / (1024L * 1024L);
			return "Downloading ViaProxy " + VIA_PROXY_VERSION + "... " + downloadedMb + " / " + totalMb + " MB";
		}
		return "Downloading ViaProxy " + VIA_PROXY_VERSION + "... " + downloadedMb + " MB";
	}

	private static void moveReplacing(final Path source, final Path target) throws IOException {
		try {
			Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
		} catch (final IOException exception) {
			Files.deleteIfExists(target);
			Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
		}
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
