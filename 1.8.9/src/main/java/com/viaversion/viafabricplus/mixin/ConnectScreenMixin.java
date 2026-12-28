package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bridge.BridgeManager;
import com.viaversion.viafabricplus.client.UiCompat;
import com.viaversion.viafabricplus.util.UiText;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.multiplayer.GuiConnecting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows the ViaProxy bridge status (download progress, startup, errors) on the
 * vanilla Connect screen while the connection thread prepares the bridge.
 */
@Mixin(GuiConnecting.class)
public abstract class ConnectScreenMixin {

	@Inject(method = "drawScreen", at = @At("TAIL"))
	private void viafabricplus$renderBridgeStatus(
		final int mouseX,
		final int mouseY,
		final float delta,
		final CallbackInfo callbackInfo
	) {
		if (!ViaFabricPlus.get().settings().visual().showBridgeStatus.isActive()) {
			return;
		}

		final BridgeManager bridge = ViaFabricPlus.get().bridge();
		final String status = bridge.statusLine();
		if (status == null || status.isEmpty()) {
			return;
		}

		final GuiConnecting self = (GuiConnecting) (Object) this;
		final FontRenderer font = UiCompat.font(self);
		final String line = UiText.truncate(font, "ViaFabricPlus: " + status, self.width - 16);
		UiText.drawCentered(
			font,
			line,
			self.width / 2,
			self.height / 2 + 14,
			bridge.lastError() != null ? 0xFF5555 : 0xD0D0D0
		);
	}
}
