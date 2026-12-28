package com.viaversion.viafabricplus.bridge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.util.JsonUtil;
import java.nio.file.Path;

/**
 * Reads the Microsoft account entries that ViaProxy stores in
 * {@code saves.json}. ViaProxy selects accounts by their index in that list,
 * so the index returned here can be passed to {@code --minecraft-account-index}.
 */
public final class MicrosoftAccounts {

	private static final String MICROSOFT_ACCOUNT_TYPE = "MicrosoftAccount";

	private MicrosoftAccounts() {
	}

	public static int findMicrosoftAccountIndex(final Path savesFile) {
		final JsonArray accounts = accountsArray(savesFile);
		if (accounts == null) {
			return -1;
		}
		for (int i = 0; i < accounts.size(); i++) {
			if (isMicrosoftAccount(accounts.get(i))) {
				return i;
			}
		}
		return -1;
	}

	public static int countMicrosoftAccounts(final Path savesFile) {
		final JsonArray accounts = accountsArray(savesFile);
		if (accounts == null) {
			return 0;
		}
		int count = 0;
		for (int i = 0; i < accounts.size(); i++) {
			if (isMicrosoftAccount(accounts.get(i))) {
				count++;
			}
		}
		return count;
	}

	public static boolean hasMicrosoftAccount(final Path savesFile) {
		return findMicrosoftAccountIndex(savesFile) >= 0;
	}

	private static JsonArray accountsArray(final Path savesFile) {
		if (savesFile == null) {
			return null;
		}
		final JsonObject root = JsonUtil.readObject(savesFile);
		final JsonElement element = root.get("accountsV4");
		if (element == null || !element.isJsonArray()) {
			return null;
		}
		return element.getAsJsonArray();
	}

	private static boolean isMicrosoftAccount(final JsonElement element) {
		if (element == null || !element.isJsonObject()) {
			return false;
		}
		final JsonElement type = element.getAsJsonObject().get("accountType");
		if (type == null || !type.isJsonPrimitive() || !type.getAsJsonPrimitive().isString()) {
			return false;
		}
		final String value = type.getAsString();
		return value.equals(MICROSOFT_ACCOUNT_TYPE) || value.endsWith("." + MICROSOFT_ACCOUNT_TYPE);
	}
}
