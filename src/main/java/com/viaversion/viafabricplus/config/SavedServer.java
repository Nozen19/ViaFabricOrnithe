package com.viaversion.viafabricplus.config;

import java.util.Locale;

/**
 * One server in the port's saved server list. The optional version name is a
 * per-server override; null means the global target version is used.
 */
public final class SavedServer {

	private String name;
	private String address;
	private int port;
	private String version;

	public SavedServer(final String name, final String address, final int port, final String version) {
		this.name = name;
		this.address = address;
		this.port = port;
		this.version = version;
	}

	public String name() {
		return this.name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String address() {
		return this.address;
	}

	public void setAddress(final String address) {
		this.address = address;
	}

	public int port() {
		return this.port;
	}

	public void setPort(final int port) {
		this.port = port;
	}

	public String version() {
		return this.version;
	}

	public void setVersion(final String version) {
		this.version = version;
	}

	public String addressLabel() {
		return this.address + (this.port == 25565 ? "" : ":" + this.port);
	}

	public String key() {
		return key(this.address, this.port);
	}

	public static String key(final String address, final int port) {
		return normalizeHost(address).toLowerCase(Locale.ROOT) + ":" + port;
	}

	public static String normalizeHost(final String address) {
		if (address == null) {
			return "";
		}

		String result = address.trim();
		if (result.startsWith("[") && result.endsWith("]") && result.length() > 2) {
			result = result.substring(1, result.length() - 1);
		}
		return result;
	}
}
