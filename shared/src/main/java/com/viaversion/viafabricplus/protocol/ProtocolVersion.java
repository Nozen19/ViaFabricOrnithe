package com.viaversion.viafabricplus.protocol;

import com.viaversion.viafabricplus.util.I18n;
import java.time.LocalDate;
import java.util.Objects;

/**
 * One selectable server version. The name is the protocol name used by
 * ViaVersion/ViaProxy, so it can be passed to the bridge without translation.
 */
public final class ProtocolVersion {

	private final String name;
	private final String titleKey;
	private final LocalDate releaseDate;
	private final ProtocolCategory category;
	private final boolean auto;
	private final boolean nativeVersion;

	public ProtocolVersion(
		final String name,
		final String titleKey,
		final LocalDate releaseDate,
		final ProtocolCategory category,
		final boolean auto
	) {
		this(name, titleKey, releaseDate, category, auto, false);
	}

	public ProtocolVersion(
		final String name,
		final String titleKey,
		final LocalDate releaseDate,
		final ProtocolCategory category,
		final boolean auto,
		final boolean nativeVersion
	) {
		this.name = Objects.requireNonNull(name, "name");
		this.titleKey = titleKey;
		this.releaseDate = releaseDate;
		this.category = Objects.requireNonNull(category, "category");
		this.auto = auto;
		this.nativeVersion = nativeVersion;
	}

	public String name() {
		return this.name;
	}

	/**
	 * The name passed to ViaProxy. The pseudo version "auto" omits the backend
	 * version flag so ViaProxy detects the server version itself.
	 */
	public String bridgeName() {
		return this.name;
	}

	public String displayName() {
		return this.auto ? I18n.get("base.viafabricplus.auto_name") : this.name;
	}

	public String titleKey() {
		return this.titleKey;
	}

	/**
	 * Returns a human readable subtitle (update name, native note or auto note).
	 */
	public String title() {
		if (this.auto) {
			return I18n.get("base.viafabricplus.auto_title");
		}
		if (this.nativeVersion) {
			return I18n.get("base.viafabricplus.native");
		}
		if (this.titleKey != null) {
			return I18n.get(this.titleKey);
		}
		return null;
	}

	public LocalDate releaseDate() {
		return this.releaseDate;
	}

	public ProtocolCategory category() {
		return this.category;
	}

	public boolean isAuto() {
		return this.auto;
	}

	public boolean isNative() {
		return this.nativeVersion;
	}

	@Override
	public boolean equals(final Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof ProtocolVersion)) {
			return false;
		}
		return this.name.equals(((ProtocolVersion) other).name);
	}

	@Override
	public int hashCode() {
		return this.name.hashCode();
	}

	@Override
	public String toString() {
		return this.name;
	}
}
