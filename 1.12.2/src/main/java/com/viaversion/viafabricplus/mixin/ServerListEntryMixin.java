package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.client.ServerOverrides;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ServerListEntryNormal;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the per-server version override at the right side of each saved server
 * row, matching the version labels shown by upstream ViaFabricPlus.
 */
@Mixin(ServerListEntryNormal.class)
public abstract class ServerListEntryMixin {

	@Inject(method = "drawEntry", at = @At("TAIL"))
	private void viafabricplus$drawVersionBadge(
		final int slotIndex,
		final int x,
		final int y,
		final int listWidth,
		final int slotHeight,
		final int mouseX,
		final int mouseY,
		final boolean isSelected,
		final float partialTicks,
		final CallbackInfo callbackInfo
	) {
		final ServerData server = ((ServerListEntryNormal) (Object) this).getServerData();
		final String text = ServerOverrides.badgeText(server);
		if (text == null || text.isEmpty()) {
			return;
		}
		final FontRenderer font = Minecraft.getMinecraft().fontRenderer;
		final int textX = x + listWidth - font.getStringWidth(text) - 4;
		final int textY = y + slotHeight - 11;
		font.drawStringWithShadow(text, textX, textY, ServerOverrides.badgeColor(server));
	}
}
