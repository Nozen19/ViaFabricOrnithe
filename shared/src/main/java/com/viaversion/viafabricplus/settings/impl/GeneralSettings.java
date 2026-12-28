package com.viaversion.viafabricplus.settings.impl;

import com.viaversion.viafabricplus.settings.BooleanSetting;
import com.viaversion.viafabricplus.settings.EnumSetting;
import com.viaversion.viafabricplus.settings.SettingGroup;

public final class GeneralSettings extends SettingGroup {

	public final BooleanSetting saveSelectedProtocolVersion;
	public final BooleanSetting autoDownloadBridge;
	public final BooleanSetting onlineMode;
	public final BooleanSetting betaCraftAuthentication;
	public final EnumSetting<PacketTranslationError> ignorePacketTranslationErrors;
	public final EnumSetting<BridgeTimeout> bridgeConnectTimeout;

	public GeneralSettings() {
		super("general");
		this.saveSelectedProtocolVersion = this.registerBoolean("save_selected_protocol_version", true);
		this.autoDownloadBridge = this.registerBoolean("auto_download_bridge", true);
		this.onlineMode = this.registerBoolean("online_mode", false);
		this.betaCraftAuthentication = this.registerBoolean("beta_craft_authentication", true);
		this.ignorePacketTranslationErrors = this.registerEnum(
			"ignore_packet_translation_errors",
			PacketTranslationError.KICK
		);
		this.bridgeConnectTimeout = this.registerEnum("bridge_connect_timeout", BridgeTimeout.SECONDS_60);
	}
}
