package com.viaversion.viafabricplus.settings.impl;

import com.viaversion.viafabricplus.util.Displayable;
import com.viaversion.viafabricplus.util.I18n;

public enum BridgeTimeout implements Displayable {

	SECONDS_30(30),
	SECONDS_60(60),
	SECONDS_120(120),
	SECONDS_180(180);

	private final int seconds;

	BridgeTimeout(final int seconds) {
		this.seconds = seconds;
	}

	public int seconds() {
		return this.seconds;
	}

	@Override
	public String getLabel() {
		return I18n.get("option.viafabricplus.timeout." + this.seconds);
	}
}
