package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bridge.BridgeManager;
import net.minecraft.client.gui.screen.ConnectScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows the ViaProxy bridge status (download progress, startup, errors) on the
 * vanilla Connect screen while the connection thread prepares the bridge.
 */
@Mixin(ConnectScreen.class)
public abstract class ConnectScreenMixin {

	@Inject(method = "render", at = @At("TAIL"))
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

		final ConnectScreen self = (ConnectScreen) (Object) this;
		final ScreenAccessor accessor = (ScreenAccessor) this;
		final String line = this.truncate(accessor.viafabricplus$getTextRenderer(), "ViaFabricPlus: " + status, self.width - 16);
		self.drawCenteredTextWithShadow(
			accessor.viafabricplus$getTextRenderer(),
			line,
			self.width / 2,
			self.height / 2 + 14,
			bridge.lastError() != null ? 0xFF5555 : 0xD0D0D0
		);
	}

	private String truncate(final net.minecraft.client.font.TextRenderer textRenderer, final String text, final int maxWidth) {
		if (textRenderer.getWidth(text) <= maxWidth) {
			return text;
		}
		String result = text;
		while (result.length() > 3 && textRenderer.getWidth(result + "...") > maxWidth) {
			result = result.substring(0, result.length() - 1);
		}
		return result + "...";
	}
}
