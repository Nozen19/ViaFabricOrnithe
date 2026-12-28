package com.viaversion.viafabricplus.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.util.I18n;

public final class BooleanSetting extends Setting<Boolean> {

	public BooleanSetting(final String key, final String translationKey, final boolean defaultValue) {
		super(key, translationKey, defaultValue);
	}

	public boolean isActive() {
		return this.value;
	}

	public void toggle() {
		this.value = !this.value;
	}

	@Override
	public String displayValue() {
		return I18n.get(this.value ? "base.viafabricplus.on" : "base.viafabricplus.off");
	}

	@Override
	public void write(final JsonObject object) {
		object.addProperty(this.key(), this.value);
	}

	@Override
	public void read(final JsonObject object) {
		final JsonElement element = object.get(this.key());
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
			this.value = element.getAsBoolean();
		}
	}
}
