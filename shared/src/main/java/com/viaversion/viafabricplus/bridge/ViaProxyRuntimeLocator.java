package com.viaversion.viafabricplus.bridge;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds a Java 17+ executable for ViaProxy. ViaProxy 3.5.1 needs a modern
 * runtime, while Minecraft 1.8.9 and 1.12.2 Ornithe instances often run on
 * Java 8. The current JVM is used when it is 17+, otherwise the launcher
 * runtimes, common JDK folders, and the VFP_VIA_PROXY_JAVA override are
 * checked.
 */
public final class ViaProxyRuntimeLocator {

	private static final Pattern VERSION_PATTERN = Pattern.compile("\"(\\d+)(?:\\.(\\d+))?");

	private ViaProxyRuntimeLocator() {
	}

	public static String find(final String configuredPath) {
		if (configuredPath != null && !configuredPath.trim().isEmpty()) {
			final Path explicit = toExecutable(Paths.get(configuredPath.trim()));
			if (explicit != null && isJava17Plus(explicit)) {
				return explicit.toAbsolutePath().toString();
			}
		}

		final Set<Path> candidates = new LinkedHashSet<Path>();
		final Path currentHome = javaHome();
		if (currentHome != null) {
			final Path current = executableInHome(currentHome);
			if (current != null && isJava17Plus(current)) {
				return current.toAbsolutePath().toString();
			}
		}

		addHome(candidates, System.getenv("VFP_VIA_PROXY_JAVA"));
		addHome(candidates, System.getenv("JAVA_HOME"));
		addPrismRuntimes(candidates);
		addCommonInstallDirs(candidates);

		for (final Path candidate : candidates) {
			if (candidate != null && Files.isRegularFile(candidate) && isJava17Plus(candidate)) {
				return candidate.toAbsolutePath().toString();
			}
		}
		if (isJava17Plus(Paths.get("java"))) {
			return "java";
		}
		return null;
	}

	private static Path javaHome() {
		final String home = System.getProperty("java.home");
		return home == null || home.isEmpty() ? null : Paths.get(home);
	}

	private static void addHome(final Set<Path> candidates, final String home) {
		if (home == null || home.trim().isEmpty()) {
			return;
		}
		final Path executable = executableInHome(Paths.get(home.trim()));
		if (executable != null) {
			candidates.add(executable);
		}
	}

	private static Path toExecutable(final Path path) {
		if (path == null) {
			return null;
		}
		if (Files.isDirectory(path)) {
			return executableInHome(path);
		}
		return path;
	}

	private static Path executableInHome(final Path home) {
		if (home == null) {
			return null;
		}
		final Path direct = home.resolve("bin").resolve(javaName());
		if (Files.isRegularFile(direct)) {
			return direct;
		}
		final Path mac = home.resolve("Contents").resolve("Home").resolve("bin").resolve(javaName());
		if (Files.isRegularFile(mac)) {
			return mac;
		}
		return null;
	}

	private static String javaName() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win") ? "java.exe" : "java";
	}

	private static void addPrismRuntimes(final Set<Path> candidates) {
		final Path userHome = userHome();
		if (userHome == null) {
			return;
		}
		addRuntimesUnder(candidates, userHome.resolve("AppData").resolve("Roaming").resolve("PrismLauncher").resolve("java"));
		addRuntimesUnder(candidates, userHome.resolve(".local").resolve("share").resolve("PrismLauncher").resolve("java"));
		addRuntimesUnder(candidates, userHome.resolve("Library").resolve("Application Support").resolve("PrismLauncher").resolve("java"));
		addRuntimesUnder(candidates, userHome.resolve(".local").resolve("share").resolve("MultiMC").resolve("java"));
		addRuntimesUnder(candidates, userHome.resolve("Library").resolve("Application Support").resolve("MultiMC").resolve("java"));
	}

	private static void addRuntimesUnder(final Set<Path> candidates, final Path root) {
		if (root == null || !Files.isDirectory(root)) {
			return;
		}
		final File[] children = root.toFile().listFiles();
		if (children == null) {
			return;
		}
		for (final File child : children) {
			if (child != null && child.isDirectory()) {
				final Path executable = executableInHome(child.toPath());
				if (executable != null) {
					candidates.add(executable);
				}
			}
		}
	}

	private static void addCommonInstallDirs(final Set<Path> candidates) {
		final Path userHome = userHome();
		final String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		if (os.contains("win")) {
			addRuntimesUnder(candidates, Paths.get("C:\\Program Files\\Java"));
			addRuntimesUnder(candidates, Paths.get("C:\\Program Files\\Eclipse Adoptium"));
			addRuntimesUnder(candidates, Paths.get("C:\\Program Files\\Microsoft"));
			addRuntimesUnder(candidates, Paths.get("C:\\Program Files\\BellSoft"));
			addRuntimesUnder(candidates, Paths.get("C:\\Program Files\\Zulu"));
			addRuntimesUnder(candidates, Paths.get("C:\\Program Files\\AdoptOpenJDK"));
			if (userHome != null) {
				addRuntimesUnder(candidates, userHome.resolve(".jdks"));
				addRuntimesUnder(candidates, userHome.resolve(".gradle").resolve("jdks"));
				addRuntimesUnder(candidates, userHome.resolve("AppData").resolve("Local").resolve("Programs").resolve("Eclipse Adoptium"));
			}
		} else if (os.contains("mac")) {
			addRuntimesUnder(candidates, Paths.get("/Library/Java/JavaVirtualMachines"));
			if (userHome != null) {
				addRuntimesUnder(candidates, userHome.resolve("Library").resolve("Java").resolve("JavaVirtualMachines"));
			}
		} else {
			addRuntimesUnder(candidates, Paths.get("/usr/lib/jvm"));
			addRuntimesUnder(candidates, Paths.get("/usr/java"));
			if (userHome != null) {
				addRuntimesUnder(candidates, userHome.resolve(".jdks"));
				addRuntimesUnder(candidates, userHome.resolve(".gradle").resolve("jdks"));
				addRuntimesUnder(candidates, userHome.resolve(".sdkman").resolve("candidates").resolve("java"));
			}
		}
	}

	private static Path userHome() {
		final String home = System.getProperty("user.home");
		return home == null || home.isEmpty() ? null : Paths.get(home);
	}

	public static boolean isJava17Plus(final Path executable) {
		return detectMajor(executable) >= 17;
	}

	public static int detectMajor(final Path executable) {
		final Path absolute = executable.toAbsolutePath().normalize();
		final Path current = javaHome() == null ? null : javaHome().toAbsolutePath().normalize();
		if (current != null && absolute.startsWith(current) && System.getProperty("java.specification.version", "").length() > 0) {
			final String spec = System.getProperty("java.specification.version", "");
			if (!spec.startsWith("1.")) {
				try {
					return Integer.parseInt(spec);
				} catch (final NumberFormatException ignored) {
					// Fall through to running java -version.
				}
			}
		}

		Process process = null;
		try {
			final ProcessBuilder builder = new ProcessBuilder(executable.toString(), "-version");
			builder.redirectErrorStream(true);
			process = builder.start();
			final StringBuilder output = new StringBuilder();
			final BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
			try {
				String line;
				while ((line = reader.readLine()) != null) {
					output.append(line).append('\n');
					if (output.length() > 4096) {
						break;
					}
				}
			} finally {
				try {
					reader.close();
				} catch (final Throwable ignored) {
					// Ignore reader close failures.
				}
			}
			if (!process.waitFor(8, TimeUnit.SECONDS)) {
				process.destroyForcibly();
				return -1;
			}
			final Matcher matcher = VERSION_PATTERN.matcher(output.toString());
			if (!matcher.find()) {
				return -1;
			}
			final int first = Integer.parseInt(matcher.group(1));
			if (first == 1 && matcher.group(2) != null) {
				return Integer.parseInt(matcher.group(2));
			}
			return first;
		} catch (final Throwable ignored) {
			return -1;
		} finally {
			if (process != null) {
				try {
					process.destroy();
				} catch (final Throwable ignored) {
					// Ignore destroy failures.
				}
			}
		}
	}
}
