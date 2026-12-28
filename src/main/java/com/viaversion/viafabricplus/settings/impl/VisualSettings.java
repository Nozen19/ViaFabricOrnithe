package com.viaversion.viafabricplus.settings.impl;

import com.viaversion.viafabricplus.settings.BooleanSetting;
import com.viaversion.viafabricplus.settings.SettingGroup;

public final class VisualSettings extends SettingGroup {

	public final BooleanSetting modernTextures;
	public final BooleanSetting showSelectedVersion;
	public final BooleanSetting showTitleButton;
	public final BooleanSetting showBridgeStatus;

	public VisualSettings() {
		super("visual");
		this.modernTextures = this.registerBoolean("modern_textures", true);
		this.showSelectedVersion = this.registerBoolean("show_selected_version", true);
		this.showTitleButton = this.registerBoolean("show_title_button", true);
		this.showBridgeStatus = this.registerBoolean("show_bridge_status", true);
	}
}
