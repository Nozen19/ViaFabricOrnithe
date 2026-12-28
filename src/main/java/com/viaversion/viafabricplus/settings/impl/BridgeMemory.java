package com.viaversion.viafabricplus.settings.impl;

import com.viaversion.viafabricplus.util.Displayable;
import com.viaversion.viafabricplus.util.I18n;

public enum BridgeMemory implements Displayable {

	MB_512(512),
	MB_1024(1024),
	MB_2048(2048);

	private final int megabytes;

	BridgeMemory(final int megabytes) {
		this.megabytes = megabytes;
	}

	public int megabytes() {
		return this.megabytes;
	}

	@Override
	public String getLabel() {
		return I18n.get("option.viafabricplus.memory." + this.megabytes);
	}
}
