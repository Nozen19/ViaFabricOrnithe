package com.viaversion.viafabricplus;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Client entry point shared by the Ornithe 1.8.9 and 1.12.2 ports of
 * ViaFabricPlus. Each version subproject supplies {@link PortInfo}.
 */
public final class ViaFabricPlus implements ClientModInitializer {

	public static final String MOD_ID = "viafabricplus";
	public static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus");

	public static final int TITLE_SCREEN_BUTTON_ID = 19001;
	public static final int MULTIPLAYER_VFP_BUTTON_ID = 19002;
	public static final int MULTIPLAYER_VERSION_BUTTON_ID = 19004;

	private static volatile ViaFabricPlusImpl instance;

	/**
	 * Lazily creates the mod state. Mixins and screens call this so the port also
	 * works if they run before the Fabric entrypoint.
	 */
	public static ViaFabricPlusImpl get() {
		ViaFabricPlusImpl result = instance;
		if (result == null) {
			synchronized (ViaFabricPlus.class) {
				result = instance;
				if (result == null) {
					result = new ViaFabricPlusImpl(
						FabricLoader.getInstance().getConfigDir(),
						PortInfo.NATIVE_VERSION,
						PortInfo.MINECRAFT_VERSION
					);
					instance = result;
					registerShutdownHook(result);
				}
			}
		}
		return result;
	}

	private static void registerShutdownHook(final ViaFabricPlusImpl impl) {
		try {
			Runtime.getRuntime().addShutdownHook(new Thread(impl::shutdown, "ViaFabricPlus-shutdown"));
		} catch (final IllegalStateException ignored) {
			// Already shutting down.
		}
	}

	@Override
	public void onInitializeClient() {
		LOGGER.info("Initializing ViaFabricPlus for Minecraft {} (Ornithe)", PortInfo.MINECRAFT_VERSION);
		get();
	}
}
