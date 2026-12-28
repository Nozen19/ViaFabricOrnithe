package com.viaversion.viafabricplus.bridge;

import java.io.IOException;

/**
 * Thrown when the ViaProxy bridge cannot be prepared or started.
 */
public final class BridgeException extends IOException {

	public BridgeException(final String message) {
		super(message);
	}

	public BridgeException(final String message, final Throwable cause) {
		super(message, cause);
	}
}
