package com.viaversion.viafabricplus.settings.impl;

import com.viaversion.viafabricplus.util.Displayable;
import com.viaversion.viafabricplus.util.I18n;

public enum PacketTranslationError implements Displayable {

	KICK("base.viafabricplus.kick"),
	CANCEL_AND_NOTIFY("base.viafabricplus.cancel_and_notify"),
	IGNORE("base.viafabricplus.ignore");

	private final String translationKey;

	PacketTranslationError(final String translationKey) {
		this.translationKey = translationKey;
	}

	@Override
	public String getLabel() {
		return I18n.get(this.translationKey);
	}
}
