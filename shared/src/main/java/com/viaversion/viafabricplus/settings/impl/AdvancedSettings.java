package com.viaversion.viafabricplus.settings.impl;

import com.viaversion.viafabricplus.settings.BooleanSetting;
import com.viaversion.viafabricplus.settings.EnumSetting;
import com.viaversion.viafabricplus.settings.SettingGroup;

public final class AdvancedSettings extends SettingGroup {

	public final BooleanSetting keepBridgeRunning;
	public final EnumSetting<BridgeMemory> bridgeMemory;
	public final BooleanSetting printBridgeOutput;

	public AdvancedSettings() {
		super("advanced");
		this.keepBridgeRunning = this.registerBoolean("keep_bridge_running", true);
		this.bridgeMemory = this.registerEnum("bridge_memory", BridgeMemory.MB_1024);
		this.printBridgeOutput = this.registerBoolean("print_bridge_output", true);
	}
}
