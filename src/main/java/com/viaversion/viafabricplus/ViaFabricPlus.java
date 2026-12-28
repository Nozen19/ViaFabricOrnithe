package com.viaversion.viafabricplus;

import net.fabricmc.loader.api.FabricLoader;
import net.ornithemc.osl.entrypoints.api.ModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Client entry point for the Beta 1.7.3 port of ViaFabricPlus.
 */
public final class ViaFabricPlus implements ModInitializer {

	public static final String MOD_ID = "viafabricplus";
	public static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus");

	public static final int TITLE_SCREEN_BUTTON_ID = 19001;
	public static final int MULTIPLAYER_VFP_BUTTON_ID = 19002;
	public static final int MULTIPLAYER_SERVERS_BUTTON_ID = 19003;

	private static volatile ViaFabricPlusImpl instance;

	/**
	 * Lazily creates the mod state. Mixins and screens call this so the port also
	 * works if they run before the OSL entrypoint.
	 */
	public static ViaFabricPlusImpl get() {
		ViaFabricPlusImpl result = instance;
		if (result == null) {
			synchronized (ViaFabricPlus.class) {
				result = instance;
				if (result == null) {
					result = new ViaFabricPlusImpl(FabricLoader.getInstance().getConfigDir());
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
	public void init() {
		LOGGER.info("Initializing ViaFabricPlus for Minecraft Beta 1.7.3 (Ornithe)");
		get();
	}
}
