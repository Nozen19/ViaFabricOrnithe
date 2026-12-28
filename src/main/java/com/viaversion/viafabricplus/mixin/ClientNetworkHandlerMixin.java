package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bridge.Endpoint;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import net.minecraft.client.network.ClientNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Rewrites the socket endpoint on the connection thread.
 *
 * <p>Vanilla Beta 1.7.3 creates the socket inside an anonymous thread in
 * ConnectScreen. The socket is built from InetAddress.getByName(address) and a
 * port, so the mixin captures the original host and redirects socket creation
 * to {@link com.viaversion.viafabricplus.bridge.BridgeManager}.</p>
 */
@Mixin(ClientNetworkHandler.class)
public abstract class ClientNetworkHandlerMixin {

	@Unique
	private static final ThreadLocal<String> VIAFABRICPLUS_ORIGINAL_HOST = new ThreadLocal<>();

	@Redirect(
		method = "<init>",
		at = @At(
			value = "INVOKE",
			target = "Ljava/net/InetAddress;getByName(Ljava/lang/String;)Ljava/net/InetAddress;"
		)
	)
	private static InetAddress viafabricplus$captureHost(final String host) {
		VIAFABRICPLUS_ORIGINAL_HOST.set(host);
		// The value is not used: the Socket constructor redirect below resolves
		// the final endpoint and performs the real DNS lookup.
		return null;
	}

	@Redirect(
		method = "<init>",
		at = @At(
			value = "NEW",
			target = "(Ljava/net/InetAddress;I)Ljava/net/Socket;"
		)
	)
	private static Socket viafabricplus$createSocket(final InetAddress ignoredAddress, final int port) throws IOException {
		String host = VIAFABRICPLUS_ORIGINAL_HOST.get();
		VIAFABRICPLUS_ORIGINAL_HOST.remove();
		if (host == null) {
			host = ignoredAddress != null ? ignoredAddress.getHostAddress() : "localhost";
		}

		final Endpoint endpoint = ViaFabricPlus.get().bridge().resolveEndpoint(host, port);
		return new Socket(InetAddress.getByName(endpoint.host()), endpoint.port());
	}
}
