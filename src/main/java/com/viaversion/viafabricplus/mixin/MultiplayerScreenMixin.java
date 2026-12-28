package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.screen.ServerListScreen;
import com.viaversion.viafabricplus.screen.VersionSelectionScreen;
import com.viaversion.viafabricplus.util.I18n;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.gui.screen.MultiplayerScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiplayerScreen.class)
public abstract class MultiplayerScreenMixin {

	@Inject(method = "init", at = @At("TAIL"))
	private void viafabricplus$addButtons(final CallbackInfo callbackInfo) {
		final MultiplayerScreen self = (MultiplayerScreen) (Object) this;
		final List<ButtonWidget> buttons = ((ScreenAccessor) this).viafabricplus$getButtons();

		final Iterator<ButtonWidget> iterator = buttons.iterator();
		while (iterator.hasNext()) {
			final int id = iterator.next().id;
			if (id == ViaFabricPlus.MULTIPLAYER_VFP_BUTTON_ID || id == ViaFabricPlus.MULTIPLAYER_SERVERS_BUTTON_ID) {
				iterator.remove();
			}
		}

		buttons.add(new ButtonWidget(
			ViaFabricPlus.MULTIPLAYER_SERVERS_BUTTON_ID,
			4,
			4,
			58,
			20,
			I18n.get("screen.viafabricplus.servers")
		));
		buttons.add(new ButtonWidget(
			ViaFabricPlus.MULTIPLAYER_VFP_BUTTON_ID,
			self.width - 62,
			4,
			58,
			20,
			"VFP"
		));
	}

	@Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
	private void viafabricplus$onButtonClicked(final ButtonWidget button, final CallbackInfo callbackInfo) {
		if (button.id == ViaFabricPlus.MULTIPLAYER_VFP_BUTTON_ID) {
			((ScreenAccessor) this).viafabricplus$getMinecraft().setScreen(
				new VersionSelectionScreen((Screen) (Object) this)
			);
			callbackInfo.cancel();
		} else if (button.id == ViaFabricPlus.MULTIPLAYER_SERVERS_BUTTON_ID) {
			((ScreenAccessor) this).viafabricplus$getMinecraft().setScreen(
				new ServerListScreen((Screen) (Object) this)
			);
			callbackInfo.cancel();
		}
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void viafabricplus$renderSelectedVersion(
		final int mouseX,
		final int mouseY,
		final float delta,
		final CallbackInfo callbackInfo
	) {
		if (!ViaFabricPlus.get().settings().visual().showSelectedVersion.isActive()) {
			return;
		}

		final MultiplayerScreen self = (MultiplayerScreen) (Object) this;
		final String text = "ViaFabricPlus: " + ViaFabricPlus.get().settings().targetVersion().displayName();
		self.drawTextWithShadow(
			((ScreenAccessor) this).viafabricplus$getTextRenderer(),
			text,
			4,
			self.height - 12,
			0xA0A0A0
		);
	}
}
