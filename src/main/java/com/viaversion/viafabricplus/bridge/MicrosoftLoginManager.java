package com.viaversion.viafabricplus.bridge;

import com.viaversion.viafabricplus.settings.SettingsManager;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Runs ViaProxy's console account login for Microsoft accounts. The device
 * code URL and code are captured and shown in the in-game account screen.
 * When the login finishes, ViaProxy stores the account in saves.json and
 * online mode can pass its index to the bridge process.
 */
public final class MicrosoftLoginManager {

	private static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus");

	private final Path bridgeDir;
	private final Path savesFile;
	private final SettingsManager settings;
	private final Runnable beforeStart;

	private Process process;
	private volatile boolean running;
	private volatile boolean cancelled;
	private volatile String statusLine = "";
	private volatile String loginUrl;
	private volatile String userCode;
	private volatile String lastError;

	public MicrosoftLoginManager(final Path bridgeDir, final SettingsManager settings, final Runnable beforeStart) {
		this.bridgeDir = bridgeDir;
		this.savesFile = bridgeDir.resolve("saves.json");
		this.settings = settings;
		this.beforeStart = beforeStart;
	}

	public boolean hasMicrosoftAccount() {
		return MicrosoftAccounts.hasMicrosoftAccount(this.savesFile);
	}

	public synchronized boolean isRunning() {
		return this.running;
	}

	public String statusLine() {
		return this.statusLine;
	}

	public String loginUrl() {
		return this.loginUrl;
	}

	public String userCode() {
		return this.userCode;
	}

	public String lastError() {
		return this.lastError;
	}

	/**
	 * Starts a ViaProxy console process and sends {@code account add microsoft}.
	 * Safe to call from the render thread; all heavy work happens in a worker
	 * thread.
	 */
	public synchronized void start() {
		if (this.running) {
			return;
		}
		this.running = true;
		this.cancelled = false;
		this.loginUrl = null;
		this.userCode = null;
		this.lastError = null;
		this.statusLine = "Preparing ViaProxy for Microsoft login...";

		if (this.beforeStart != null) {
			try {
				this.beforeStart.run();
			} catch (final RuntimeException exception) {
				LOGGER.warn("Could not stop the bridge before Microsoft login", exception);
			}
		}

		final int beforeCount = MicrosoftAccounts.countMicrosoftAccounts(this.savesFile);
		final Thread worker = new Thread(() -> this.runLogin(beforeCount), "ViaFabricPlus-MicrosoftLogin");
		worker.setDaemon(true);
		worker.start();
	}

	private void runLogin(final int beforeCount) {
		Process started = null;
		try {
			final BridgeProvisioner provisioner = new BridgeProvisioner(this.bridgeDir);
			provisioner.prepare(
				this.settings.general().autoDownloadBridge.isActive(),
				message -> {
					if (!this.cancelled) {
						this.statusLine = message;
					}
				}
			);
			if (this.cancelled) {
				return;
			}

			final int port = BridgeManager.findFreePort();
			final List<String> command = new ArrayList<>();
			command.add(BridgeManager.javaExecutable());
			command.add("-Xmx" + this.settings.advanced().bridgeMemory.get().megabytes() + "m");
			command.add("-DskipUpdateCheck=true");
			command.add("-jar");
			command.add(provisioner.viaProxyJar().toAbsolutePath().toString());
			command.add("cli");
			command.add("--bind-address");
			command.add("127.0.0.1:" + port);
			command.add("--backend-address");
			command.add("127.0.0.1:25565");
			command.add("--frontend-online-mode=false");
			command.add("--log-ips=false");

			final ProcessBuilder builder = new ProcessBuilder(command);
			builder.directory(this.bridgeDir.toFile());
			builder.redirectErrorStream(true);
			started = builder.start();
			synchronized (this) {
				if (this.cancelled) {
					started.destroyForcibly();
					return;
				}
				this.process = started;
			}

			final BufferedWriter writer = new BufferedWriter(
				new OutputStreamWriter(started.getOutputStream(), StandardCharsets.UTF_8)
			);
			final Process loginProcess = started;
			final Thread pump = new Thread(
				() -> this.pump(loginProcess, writer),
				"ViaFabricPlus-MicrosoftLogin-log"
			);
			pump.setDaemon(true);
			pump.start();
			this.statusLine = "Starting ViaProxy for Microsoft login...";

			while (!this.cancelled) {
				if (MicrosoftAccounts.countMicrosoftAccounts(this.savesFile) > beforeCount) {
					send(writer, "stop");
					this.statusLine = "Microsoft account logged in.";
					LOGGER.info("Microsoft account login completed. Account saved to {}", this.savesFile);
					return;
				}
				if (!started.isAlive()) {
					if (this.lastError == null) {
						this.lastError = "ViaProxy exited before the Microsoft login finished.";
						this.statusLine = "Microsoft login failed. See the game log for details.";
					}
					return;
				}
				if (this.lastError != null) {
					this.statusLine = "Microsoft login failed. See the game log for details.";
					return;
				}
				try {
					Thread.sleep(250L);
				} catch (final InterruptedException exception) {
					Thread.currentThread().interrupt();
					return;
				}
			}
		} catch (final BridgeException exception) {
			if (!this.cancelled) {
				this.lastError = exception.getMessage();
				this.statusLine = exception.getMessage();
				LOGGER.error("Microsoft login failed: {}", exception.getMessage());
			}
		} catch (final Exception exception) {
			if (!this.cancelled) {
				this.lastError = exception.getMessage() != null ? exception.getMessage() : exception.toString();
				this.statusLine = "Microsoft login failed: " + this.lastError;
				LOGGER.error("Microsoft login failed", exception);
			}
		} finally {
			if (this.cancelled) {
				this.statusLine = "Microsoft login cancelled.";
			}
			stopProcess(started);
			synchronized (this) {
				this.process = null;
				this.running = false;
			}
		}
	}

	private void pump(final Process loginProcess, final BufferedWriter writer) {
		boolean sentLoginCommand = false;
		try (BufferedReader reader = new BufferedReader(
			new InputStreamReader(loginProcess.getInputStream(), StandardCharsets.UTF_8)
		)) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (this.cancelled) {
					break;
				}
				LOGGER.info("[ViaProxy login] {}", line);

				if (!sentLoginCommand && line.contains("ViaProxy started successfully!")) {
					send(writer, "account add microsoft");
					sentLoginCommand = true;
					this.statusLine = "Requesting a Microsoft login link...";
				}

				if (line.contains("Please open your browser and visit ")) {
					final String url = extract(line, "Please open your browser and visit ", " and login");
					if (url != null && !url.isEmpty()) {
						this.loginUrl = url;
						this.statusLine = "Press \"Open Link\", then sign in with your Microsoft account.";
					}
				}

				if (line.contains("please enter the code: ")) {
					final String code = extract(line, "please enter the code: ", ".");
					if (code != null && !code.isEmpty()) {
						this.userCode = code;
					}
				}

				if (line.contains("authentication process timed out")) {
					this.lastError = "Microsoft authentication timed out.";
				} else if (line.contains("Error occurred while trying to authenticate")) {
					this.lastError = "Microsoft authentication failed.";
				}

				if (this.lastError != null && loginProcess.isAlive()) {
					loginProcess.destroy();
					break;
				}
			}
		} catch (final IOException ignored) {
			// The process ended; the worker thread reports the final state.
		}
	}

	private static String extract(final String line, final String startMarker, final String endMarker) {
		final int start = line.indexOf(startMarker);
		if (start < 0) {
			return null;
		}
		final int valueStart = start + startMarker.length();
		int end = line.indexOf(endMarker, valueStart);
		if (end < 0) {
			end = line.length();
		}
		return line.substring(valueStart, end).trim();
	}

	private static void send(final BufferedWriter writer, final String command) {
		synchronized (writer) {
			try {
				writer.write(command);
				writer.newLine();
				writer.flush();
			} catch (final IOException exception) {
				LOGGER.warn("Could not send '{}' to ViaProxy", command, exception);
			}
		}
	}

	/**
	 * Cancels an active login. The worker thread closes the ViaProxy process.
	 */
	public synchronized void cancel() {
		if (!this.running) {
			return;
		}
		this.cancelled = true;
		this.statusLine = "Microsoft login cancelled.";
		final Process current = this.process;
		if (current != null) {
			current.destroy();
		}
	}

	public void shutdown() {
		this.cancelled = true;
		final Process current;
		synchronized (this) {
			current = this.process;
			this.process = null;
		}
		if (current != null) {
			current.destroyForcibly();
		}
	}

	private static void stopProcess(final Process process) {
		if (process == null) {
			return;
		}
		try {
			if (process.isAlive()) {
				process.destroy();
				if (!process.waitFor(1500L, TimeUnit.MILLISECONDS)) {
					process.destroyForcibly();
					process.waitFor(1500L, TimeUnit.MILLISECONDS);
				}
			}
		} catch (final InterruptedException exception) {
			Thread.currentThread().interrupt();
			process.destroyForcibly();
		}
	}
}
