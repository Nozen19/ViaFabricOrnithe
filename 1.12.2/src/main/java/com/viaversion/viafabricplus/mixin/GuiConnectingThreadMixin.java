package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bridge.Endpoint;
import java.io.IOException;
import java.net.InetAddress;
import net.minecraft.network.NetworkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Rewrites the endpoint on the vanilla connection thread. The original host
 * name is captured before it is resolved so per-server overrides from
 * servers.json can be looked up by host and port. Connections to the native
 * version keep the original address; other versions are redirected to the
 * local ViaProxy bridge.
 */
@Mixin(targets = "net.minecraft.client.multiplayer.GuiConnecting$1")
public abstract class GuiConnectingThreadMixin {

	@Unique
	private static final ThreadLocal<String> VIAFABRICPLUS_ORIGINAL_HOST = new ThreadLocal<String>();

	@Redirect(
		method = "run",
		at = @At(
			value = "INVOKE",
			target = "Ljava/net/InetAddress;getByName(Ljava/lang/String;)Ljava/net/InetAddress;"
		)
	)
	private static InetAddress viafabricplus$captureHost(final String host) {
		VIAFABRICPLUS_ORIGINAL_HOST.set(host);
		// The real endpoint is resolved in the createNetworkManagerAndConnect
		// redirect below. Return a harmless local address in the meantime.
		return InetAddress.getLoopbackAddress();
	}

	@Redirect(
		method = "run",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/network/NetworkManager;createNetworkManagerAndConnect(Ljava/net/InetAddress;IZ)Lnet/minecraft/network/NetworkManager;"
		)
	)
	private static NetworkManager viafabricplus$connect(
		final InetAddress ignoredAddress,
		final int port,
		final boolean useNativeTransport
	) throws IOException {
		String host = VIAFABRICPLUS_ORIGINAL_HOST.get();
		VIAFABRICPLUS_ORIGINAL_HOST.remove();
		if (host == null) {
			host = ignoredAddress != null ? ignoredAddress.getHostAddress() : "localhost";
		}

		final Endpoint endpoint = ViaFabricPlus.get().bridge().resolveEndpoint(host, port);
		return NetworkManager.createNetworkManagerAndConnect(
			InetAddress.getByName(endpoint.host()),
			endpoint.port(),
			useNativeTransport
		);
	}
}
