package com.viaversion.viafabricplus.settings;

import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.util.I18n;

/**
 * A single typed setting that reads from and writes to a JSON object.
 */
public abstract class Setting<T> {

	private final String key;
	private final String translationKey;
	private final T defaultValue;
	protected volatile T value;

	protected Setting(final String key, final String translationKey, final T defaultValue) {
		this.key = key;
		this.translationKey = translationKey;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String key() {
		return this.key;
	}

	public String displayName() {
		return I18n.get(this.translationKey);
	}

	public T get() {
		return this.value;
	}

	public void set(final T value) {
		this.value = value == null ? this.defaultValue : value;
	}

	public void reset() {
		this.value = this.defaultValue;
	}

	public T defaultValue() {
		return this.defaultValue;
	}

	public boolean isDefault() {
		return this.defaultValue.equals(this.value);
	}

	public abstract String displayValue();

	public abstract void write(JsonObject object);

	public abstract void read(JsonObject object);
}
