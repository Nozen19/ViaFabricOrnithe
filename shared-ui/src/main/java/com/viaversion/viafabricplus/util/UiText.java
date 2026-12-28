package com.viaversion.viafabricplus.util;

import net.minecraft.client.gui.FontRenderer;

/**
 * Small text helpers that work with both the 1.8.9 and 1.12.2 MCP font API.
 */
public final class UiText {

	private UiText() {
	}

	public static String truncate(final FontRenderer font, final String text, final int maxWidth) {
		if (text == null) {
			return "";
		}
		if (font.getStringWidth(text) <= maxWidth) {
			return text;
		}
		String result = text;
		while (result.length() > 3 && font.getStringWidth(result + "...") > maxWidth) {
			result = result.substring(0, result.length() - 1);
		}
		return result + "...";
	}

	public static void draw(final FontRenderer font, final String text, final int x, final int y, final int color) {
		font.drawStringWithShadow(text, x, y, color);
	}

	public static void drawCentered(final FontRenderer font, final String text, final int centerX, final int y, final int color) {
		font.drawStringWithShadow(text, centerX - font.getStringWidth(text) / 2, y, color);
	}

	public static void drawWrapped(final FontRenderer font, final String text, final int x, final int y, final int width, final int color) {
		font.drawSplitString(text, x, y, width, color);
	}
}
