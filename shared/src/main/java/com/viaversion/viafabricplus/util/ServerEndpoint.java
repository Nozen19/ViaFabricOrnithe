package com.viaversion.viafabricplus.util;

import com.viaversion.viafabricplus.config.SavedServer;

/**
 * Parses a Minecraft server address like {@code example.org}, {@code host:25570},
 * or {@code [::1]:25565} without doing DNS or SRV lookups.
 */
public final class ServerEndpoint {

	public static final int DEFAULT_PORT = 25565;

	private final String host;
	private final int port;

	private ServerEndpoint(final String host, final int port) {
		this.host = host;
		this.port = port;
	}

	public String host() {
		return this.host;
	}

	public int port() {
		return this.port;
	}

	public String label() {
		final String cleanHost = this.host.indexOf(':') >= 0 ? "[" + this.host + "]" : this.host;
		return this.port == DEFAULT_PORT ? cleanHost : cleanHost + ":" + this.port;
	}

	public static ServerEndpoint parse(final String address) {
		if (address == null) {
			return new ServerEndpoint("", DEFAULT_PORT);
		}
		String value = address.trim();
		if (value.isEmpty()) {
			return new ServerEndpoint("", DEFAULT_PORT);
		}

		String host;
		int port = DEFAULT_PORT;
		if (value.startsWith("[")) {
			final int close = value.indexOf(']');
			if (close > 1) {
				host = value.substring(1, close);
				if (close + 1 < value.length() && value.charAt(close + 1) == ':') {
					port = parsePort(value.substring(close + 2));
				}
			} else {
				host = value;
			}
		} else {
			final int firstColon = value.indexOf(':');
			final int lastColon = value.lastIndexOf(':');
			if (firstColon > 0 && firstColon == lastColon) {
				// One colon: host:port. More than one colon is a bare IPv6 address.
				host = value.substring(0, firstColon);
				port = parsePort(value.substring(firstColon + 1));
			} else {
				host = value;
			}
		}
		return new ServerEndpoint(SavedServer.normalizeHost(host), port);
	}

	private static int parsePort(final String text) {
		try {
			final int parsed = Integer.parseInt(text.trim());
			return parsed >= 1 && parsed <= 65535 ? parsed : DEFAULT_PORT;
		} catch (final RuntimeException ignored) {
			return DEFAULT_PORT;
		}
	}
}
