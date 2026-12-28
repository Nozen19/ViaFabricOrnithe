package com.viaversion.viafabricplus.protocol;

import com.viaversion.viafabricplus.util.I18n;

/**
 * The version tabs used by the version selection screen. Mirrors the tabs of
 * the upstream ViaFabricPlus version screen.
 */
public enum ProtocolCategory {

	FAVORITES("protocol_selection.viafabricplus.favorites"),
	MODERN("protocol_selection.viafabricplus.modern"),
	LEGACY("protocol_selection.viafabricplus.legacy"),
	BETA("protocol_selection.viafabricplus.beta"),
	ALPHA("protocol_selection.viafabricplus.alpha"),
	CLASSIC("protocol_selection.viafabricplus.classic"),
	APRIL_FOOLS("protocol_selection.viafabricplus.april_fools");

	private final String translationKey;

	ProtocolCategory(final String translationKey) {
		this.translationKey = translationKey;
	}

	public String title() {
		return I18n.get(this.translationKey);
	}

	public String tabLabel() {
		return I18n.get("protocol_selection.viafabricplus.tab." + this.name().toLowerCase());
	}
}
