package com.viaversion.viafabricplus.bridge;

import com.viaversion.viafabricplus.config.ServerStore;
import com.viaversion.viafabricplus.protocol.ProtocolVersion;
import com.viaversion.viafabricplus.protocol.ProtocolVersions;
import com.viaversion.viafabricplus.settings.SettingsManager;
import com.viaversion.viafabricplus.settings.impl.PacketTranslationError;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Runs one local ViaProxy process for the current connection. Beta 1.7.3
 * clients are translated by the embedded Beta2Release plugin; ViaProxy then
 * translates to the selected backend server version.
 *
 * <p>Native Beta 1.7.3 connections bypass the bridge in offline mode. When
 * online mode is enabled, native Beta 1.7.3 connections use the bridge as
 * well, so ViaProxy can authenticate to the backend with the saved Microsoft
 * account.</p>
 */
public final class BridgeManager {

	private static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus");
	private static final int LOG_TAIL_LIMIT = 40;

	private final BridgeProvisioner provisioner;
	private final SettingsManager settings;
	private final ServerStore servers;
	private final ProtocolVersions versions;
	private final Deque<String> logTail = new ArrayDeque<>();

	private Process process;
	private BridgeTarget activeTarget;
	private int localPort;
	private volatile String statusLine = "";
	private volatile String lastError;

	public BridgeManager(
		final Path bridgeDir,
		final SettingsManager settings,
		final ServerStore servers,
		final ProtocolVersions versions
	) {
		this.provisioner = new BridgeProvisioner(bridgeDir);
		this.settings = settings;
		this.servers = servers;
		this.versions = versions;
	}

	/**
	 * Resolves the address the client should connect to. May block while ViaProxy
	 * downloads or starts, so call it from the connection thread, not from the
	 * render thread.
	 */
	public synchronized Endpoint resolveEndpoint(final String host, final int port) throws IOException {
		final ProtocolVersion target = this.effectiveVersion(host, port);
		final boolean onlineMode = this.settings.general().onlineMode.isActive();

		if (!this.settings.advanced().keepBridgeRunning.isActive()) {
			this.stopBridgeInternal();
		}

		// Native Beta 1.7.3 connects directly in offline mode. With online mode
		// enabled it uses the bridge too, so ViaProxy can authenticate to the
		// backend server with the saved Microsoft account.
		if (target.isNative() && !onlineMode) {
			if (this.isProcessAlive() && this.settings.advanced().keepBridgeRunning.isActive()) {
				this.statusLine = "Direct connection (bridge stays ready)";
			} else {
				this.statusLine = "Direct connection (no bridge needed)";
			}
			return new Endpoint(host, port);
		}

		int authAccountIndex = -1;
		if (onlineMode) {
			authAccountIndex = MicrosoftAccounts.findMicrosoftAccountIndex(
				this.provisioner.bridgeDir().resolve("saves.json")
			);
			if (authAccountIndex < 0) {
				final String message = "Online mode is enabled, but no Microsoft account is logged in. "
					+ "Open VFP Settings, press Microsoft Account, and log in first.";
				this.stopBridgeInternal();
				this.lastError = message;
				this.statusLine = message;
				LOGGER.warn(message);
				throw new BridgeException(message);
			}
		}
		final boolean betaCraftAuth = authAccountIndex >= 0
			&& this.settings.general().betaCraftAuthentication.isActive();

		if (this.isProcessAlive() && this.activeTarget != null
			&& this.activeTarget.matches(host, port, target, authAccountIndex, betaCraftAuth)) {
			return new Endpoint("127.0.0.1", this.localPort);
		}
		if (this.isProcessAlive()) {
			this.stopBridgeInternal();
		}

		this.lastError = null;
		try {
			this.statusLine = "Preparing ViaProxy bridge...";
			final boolean autoDownload = this.settings.general().autoDownloadBridge.isActive();
			this.provisioner.prepare(autoDownload, message -> this.statusLine = message);

			final int chosenPort = findFreePort();
			final List<String> command = this.buildCommand(host, port, target, chosenPort, authAccountIndex);
			LOGGER.info("Starting ViaProxy bridge for {}:{} with target version {}", host, port, target.name());

			final ProcessBuilder builder = new ProcessBuilder(command);
			builder.directory(this.provisioner.bridgeDir().toFile());
			builder.redirectErrorStream(true);
			final Process started = builder.start();

			this.process = started;
			this.activeTarget = new BridgeTarget(host, port, target.name(), authAccountIndex, betaCraftAuth);
			this.localPort = chosenPort;
			this.startLogPump(started);

			this.waitUntilReady(started, chosenPort);
			this.statusLine = "ViaProxy ready: " + describeVersion(target) + " via 127.0.0.1:" + chosenPort;
			return new Endpoint("127.0.0.1", chosenPort);
		} catch (final BridgeException exception) {
			this.fail(exception.getMessage(), exception);
			throw exception;
		} catch (final IOException exception) {
			final String message = "Could not start the ViaProxy bridge: " + exception.getMessage();
			this.fail(message, exception);
			throw new BridgeException(message, exception);
		} catch (final RuntimeException exception) {
			final String message = "Unexpected ViaProxy bridge error: " + exception;
			this.fail(message, exception);
			throw new BridgeException(message, exception);
		}
	}

	private void fail(final String message, final Exception exception) {
		this.stopBridgeInternal();
		this.lastError = message;
		this.statusLine = message;
		LOGGER.error(message, exception);
	}

	List<String> buildCommand(
		final String host,
		final int port,
		final ProtocolVersion target,
		final int chosenPort,
		final int authAccountIndex
	) throws BridgeException {
		final List<String> command = new ArrayList<>();
		command.add(javaExecutable());
		command.add("-Xmx" + this.settings.advanced().bridgeMemory.get().megabytes() + "m");
		command.add("-DskipUpdateCheck=true");
		command.add("-jar");
		command.add(this.provisioner.viaProxyJar().toAbsolutePath().toString());
		command.add("cli");
		command.add("--bind-address");
		command.add("127.0.0.1:" + chosenPort);
		command.add("--backend-address");
		command.add(formatAddress(host, port));
		if (!target.isAuto()) {
			command.add("--backend-version");
			command.add(target.bridgeName());
		}
		command.add("--frontend-online-mode=false");
		command.add("--log-ips=false");
		command.add("--auth-method");
		if (authAccountIndex >= 0) {
			command.add("account");
			command.add("--minecraft-account-index");
			command.add(Integer.toString(authAccountIndex));
			if (this.settings.general().betaCraftAuthentication.isActive()) {
				// Lets ViaProxy join online-mode Classic servers with BetaCraft auth.
				command.add("--betacraft-auth");
			}
		} else {
			command.add("none");
		}
		if (this.settings.general().ignorePacketTranslationErrors.get() == PacketTranslationError.IGNORE) {
			command.add("--ignore-protocol-translation-errors");
		}
		return command;
	}

	private void startLogPump(final Process started) {
		synchronized (this.logTail) {
			this.logTail.clear();
		}
		final boolean printToLog = this.settings.advanced().printBridgeOutput.isActive();
		final Path logFile = this.provisioner.logFile();

		final Thread pump = new Thread(() -> {
			try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(started.getInputStream(), StandardCharsets.UTF_8)
			);
				BufferedWriter writer = Files.newBufferedWriter(
					logFile,
					StandardCharsets.UTF_8,
					StandardOpenOption.CREATE,
					StandardOpenOption.APPEND
				)) {
				String line;
				while ((line = reader.readLine()) != null) {
					writer.write(line);
					writer.newLine();
					writer.flush();
					synchronized (this.logTail) {
						this.logTail.addLast(line);
						while (this.logTail.size() > LOG_TAIL_LIMIT) {
							this.logTail.removeFirst();
						}
					}
					if (printToLog) {
						LOGGER.info("[ViaProxy] {}", line);
					}
				}
			} catch (final IOException ignored) {
				// The process ended; the readiness check reports any real failure.
			}
		}, "ViaFabricPlus-ViaProxy-log");
		pump.setDaemon(true);
		pump.start();
	}

	private void waitUntilReady(final Process started, final int chosenPort) throws BridgeException {
		final int timeoutSeconds = this.settings.general().bridgeConnectTimeout.get().seconds();
		final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds);
		long nextStatus = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
		int waitedSeconds = 0;

		while (System.nanoTime() < deadline) {
			if (!started.isAlive()) {
				final String detail = this.logTailSummary();
				throw new BridgeException(
					"ViaProxy exited with code " + safeExitValue(started) + " before the bridge was ready."
						+ (detail.isEmpty() ? "" : " Last output: " + detail)
				);
			}

			if (canConnect(chosenPort)) {
				return;
			}

			if (System.nanoTime() >= nextStatus) {
				waitedSeconds++;
				this.statusLine = "Starting ViaProxy bridge... (" + waitedSeconds + "s)";
				nextStatus += TimeUnit.SECONDS.toNanos(1);
			}

			try {
				Thread.sleep(150L);
			} catch (final InterruptedException exception) {
				Thread.currentThread().interrupt();
				throw new BridgeException("Interrupted while waiting for the ViaProxy bridge.", exception);
			}
		}

		final String detail = this.logTailSummary();
		throw new BridgeException(
			"ViaProxy did not open its local port within " + timeoutSeconds + " seconds."
				+ (detail.isEmpty() ? "" : " Last output: " + detail)
		);
	}

	private static int safeExitValue(final Process process) {
		try {
			return process.exitValue();
		} catch (final IllegalThreadStateException exception) {
			return -1;
		}
	}

	private String logTailSummary() {
		synchronized (this.logTail) {
			if (this.logTail.isEmpty()) {
				return "";
			}
			final StringBuilder builder = new StringBuilder();
			int count = 0;
			for (final String line : this.logTail) {
				if (count++ > 0) {
					builder.append(" | ");
				}
				builder.append(line);
			}
			final String result = builder.toString();
			return result.length() > 600 ? result.substring(result.length() - 600) : result;
		}
	}

	private static boolean canConnect(final int port) {
		try (Socket socket = new Socket()) {
			socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 250);
			return true;
		} catch (final IOException exception) {
			return false;
		}
	}

	static int findFreePort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			socket.setReuseAddress(true);
			return socket.getLocalPort();
		}
	}

	static String javaExecutable() throws BridgeException {
		final String javaHome = System.getProperty("java.home");
		if (javaHome != null && !javaHome.isEmpty()) {
			final boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
			final Path executable = Paths.get(javaHome, "bin", windows ? "java.exe" : "java");
			if (Files.isRegularFile(executable)) {
				return executable.toAbsolutePath().toString();
			}
		}
		throw new BridgeException("Could not find a Java executable to start ViaProxy.");
	}

	public static String formatAddress(final String host, final int port) {
		final String cleanHost = host.startsWith("[") && host.endsWith("]") && host.length() > 2
			? host.substring(1, host.length() - 1)
			: host;
		if (cleanHost.indexOf(':') >= 0) {
			return "[" + cleanHost + "]:" + port;
		}
		return cleanHost + ":" + port;
	}

	private static String describeVersion(final ProtocolVersion version) {
		return version.isAuto() ? "auto-detected server version" : version.name();
	}

	public ProtocolVersion effectiveVersion(final String host, final int port) {
		final String override = this.servers.versionFor(host, port);
		final ProtocolVersion configured = this.versions.byName(override);
		return configured != null ? configured : this.settings.targetVersion();
	}

	private boolean isProcessAlive() {
		return this.process != null && this.process.isAlive();
	}

	public synchronized boolean isRunning() {
		return this.isProcessAlive();
	}

	public synchronized int localPort() {
		return this.localPort;
	}

	public synchronized String statusLine() {
		return this.statusLine;
	}

	public synchronized String lastError() {
		return this.lastError;
	}

	public synchronized Path bridgeDirectory() {
		return this.provisioner.bridgeDir();
	}

	public synchronized void stop() {
		this.stopBridgeInternal();
		this.statusLine = "ViaProxy bridge stopped.";
	}

	private void stopBridgeInternal() {
		final Process current = this.process;
		this.process = null;
		this.activeTarget = null;
		this.localPort = 0;
		if (current != null) {
			current.destroy();
			try {
				if (!current.waitFor(1500L, TimeUnit.MILLISECONDS)) {
					current.destroyForcibly();
					current.waitFor(1500L, TimeUnit.MILLISECONDS);
				}
			} catch (final InterruptedException exception) {
				Thread.currentThread().interrupt();
				current.destroyForcibly();
			}
		}
	}

	public synchronized void shutdown() {
		this.stopBridgeInternal();
		this.statusLine = "Stopped";
	}

	private static final class BridgeTarget {

		private final String host;
		private final int port;
		private final String versionName;
		private final int authAccountIndex;
		private final boolean betaCraftAuth;

		private BridgeTarget(
			final String host,
			final int port,
			final String versionName,
			final int authAccountIndex,
			final boolean betaCraftAuth
		) {
			this.host = host;
			this.port = port;
			this.versionName = versionName;
			this.authAccountIndex = authAccountIndex;
			this.betaCraftAuth = betaCraftAuth;
		}

		private boolean matches(
			final String host,
			final int port,
			final ProtocolVersion version,
			final int authAccountIndex,
			final boolean betaCraftAuth
		) {
			return this.host.equalsIgnoreCase(host) && this.port == port
				&& this.versionName.equals(version.name())
				&& this.authAccountIndex == authAccountIndex
				&& this.betaCraftAuth == betaCraftAuth;
		}
	}
}
