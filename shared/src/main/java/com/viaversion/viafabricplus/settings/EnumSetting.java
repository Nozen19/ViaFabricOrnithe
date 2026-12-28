package com.viaversion.viafabricplus.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.util.Displayable;

public final class EnumSetting<E extends Enum<E>> extends Setting<E> {

	private final Class<E> enumClass;

	public EnumSetting(final String key, final String translationKey, final E defaultValue) {
		super(key, translationKey, defaultValue);
		this.enumClass = defaultValue.getDeclaringClass();
	}

	public E[] values() {
		return this.enumClass.getEnumConstants();
	}

	public void cycle() {
		final E[] constants = this.values();
		this.value = constants[(this.value.ordinal() + 1) % constants.length];
	}

	@Override
	public String displayValue() {
		return label(this.value);
	}

	public static String label(final Enum<?> value) {
		if (value instanceof Displayable) {
			return ((Displayable) value).getLabel();
		}
		return value.name();
	}

	@Override
	public void write(final JsonObject object) {
		object.addProperty(this.key(), this.value.name());
	}

	@Override
	public void read(final JsonObject object) {
		final JsonElement element = object.get(this.key());
		if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
			return;
		}

		final String name = element.getAsString();
		for (final E constant : this.values()) {
			if (constant.name().equals(name)) {
				this.value = constant;
				return;
			}
		}
	}
}
