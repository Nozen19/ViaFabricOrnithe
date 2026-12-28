package com.viaversion.viafabricplus.bridge;

/**
 * The host and port the Minecraft client should connect to.
 */
public final class Endpoint {

	private final String host;
	private final int port;

	public Endpoint(final String host, final int port) {
		this.host = host;
		this.port = port;
	}

	public String host() {
		return this.host;
	}

	public int port() {
		return this.port;
	}
}
