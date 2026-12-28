package com.viaversion.viafabricplus.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.util.I18n;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A named group of settings, written as one nested JSON object.
 */
public abstract class SettingGroup {

	private final String key;
	private final List<Setting<?>> settings = new ArrayList<>();

	protected SettingGroup(final String key) {
		this.key = key;
	}

	protected BooleanSetting registerBoolean(final String key, final boolean defaultValue) {
		final BooleanSetting setting = new BooleanSetting(key, this.settingTranslationKey(key), defaultValue);
		this.settings.add(setting);
		return setting;
	}

	protected <E extends Enum<E>> EnumSetting<E> registerEnum(final String key, final E defaultValue) {
		final EnumSetting<E> setting = new EnumSetting<>(key, this.settingTranslationKey(key), defaultValue);
		this.settings.add(setting);
		return setting;
	}

	private String settingTranslationKey(final String key) {
		return this.key + "_settings.viafabricplus." + key;
	}

	public String key() {
		return this.key;
	}

	public String displayName() {
		return I18n.get(this.key + "_settings.viafabricplus");
	}

	public List<Setting<?>> settings() {
		return Collections.unmodifiableList(this.settings);
	}

	public void write(final JsonObject root) {
		final JsonObject object = new JsonObject();
		for (final Setting<?> setting : this.settings) {
			setting.write(object);
		}
		root.add(this.key, object);
	}

	public void read(final JsonObject root) {
		final JsonElement element = root.get(this.key);
		if (element == null || !element.isJsonObject()) {
			return;
		}

		final JsonObject object = element.getAsJsonObject();
		for (final Setting<?> setting : this.settings) {
			setting.read(object);
		}
	}
}
