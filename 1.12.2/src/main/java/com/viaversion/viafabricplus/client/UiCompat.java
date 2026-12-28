package com.viaversion.viafabricplus.client;

import com.viaversion.viafabricplus.mixin.FontAccessor;
import com.viaversion.viafabricplus.mixin.MinecraftAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;

/**
 * Thin bridge over the 1.12.2 MCP names that differ from 1.8.9.
 */
public final class UiCompat {

	private UiCompat() {
	}

	public static FontRenderer font(final GuiScreen screen) {
		return ((FontAccessor) screen).viafabricplus$getFontRenderer();
	}

	public static boolean inWorld(final Minecraft minecraft) {
		return minecraft != null && ((MinecraftAccessor) minecraft).viafabricplus$getWorld() != null;
	}
}
