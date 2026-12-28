package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.client.ServerOverrides;
import com.viaversion.viafabricplus.client.UiCompat;
import com.viaversion.viafabricplus.screen.VersionSelectionScreen;
import com.viaversion.viafabricplus.util.I18n;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiMultiplayer.class)
public abstract class MultiplayerScreenMixin {

	@Inject(method = "initGui", at = @At("TAIL"))
	private void viafabricplus$addButtons(final CallbackInfo callbackInfo) {
		final GuiMultiplayer self = (GuiMultiplayer) (Object) this;
		final List<GuiButton> buttons = ((ScreenAccessor) this).viafabricplus$getButtons();
		final Iterator<GuiButton> iterator = buttons.iterator();
		while (iterator.hasNext()) {
			final int id = iterator.next().id;
			if (id == ViaFabricPlus.MULTIPLAYER_VFP_BUTTON_ID || id == ViaFabricPlus.MULTIPLAYER_VERSION_BUTTON_ID) {
				iterator.remove();
			}
		}

		buttons.add(new GuiButton(
			ViaFabricPlus.MULTIPLAYER_VFP_BUTTON_ID,
			self.width - 62,
			4,
			58,
			20,
			"VFP"
		));
		buttons.add(new GuiButton(
			ViaFabricPlus.MULTIPLAYER_VERSION_BUTTON_ID,
			self.width - 124,
			4,
			58,
			20,
			I18n.get("screen.viafabricplus.version")
		));
	}

	@Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
	private void viafabricplus$onButtonClicked(final GuiButton button, final CallbackInfo callbackInfo) {
		if (button.id == ViaFabricPlus.MULTIPLAYER_VFP_BUTTON_ID) {
			Minecraft.getMinecraft().displayGuiScreen(new VersionSelectionScreen((GuiScreen) (Object) this));
			callbackInfo.cancel();
		} else if (button.id == ViaFabricPlus.MULTIPLAYER_VERSION_BUTTON_ID) {
			final ServerData selected = ((MultiplayerScreenAccessor) (Object) this).viafabricplus$getSelectedServer();
			if (ServerOverrides.openServerVersionPicker(
				(GuiScreen) (Object) this,
				selected,
				Minecraft.getMinecraft()
			)) {
				callbackInfo.cancel();
			}
		}
	}

	@Inject(method = "drawScreen", at = @At("HEAD"))
	private void viafabricplus$updateVersionButton(
		final int mouseX,
		final int mouseY,
		final float delta,
		final CallbackInfo callbackInfo
	) {
		final ServerData selected = ((MultiplayerScreenAccessor) (Object) this).viafabricplus$getSelectedServer();
		for (final GuiButton button : ((ScreenAccessor) this).viafabricplus$getButtons()) {
			if (button.id == ViaFabricPlus.MULTIPLAYER_VERSION_BUTTON_ID) {
				button.enabled = selected != null;
			}
		}
	}

	@Inject(method = "drawScreen", at = @At("TAIL"))
	private void viafabricplus$renderSelectedVersion(
		final int mouseX,
		final int mouseY,
		final float delta,
		final CallbackInfo callbackInfo
	) {
		if (!ViaFabricPlus.get().settings().visual().showSelectedVersion.isActive()) {
			return;
		}

		final GuiMultiplayer self = (GuiMultiplayer) (Object) this;
		final ServerData selected = ((MultiplayerScreenAccessor) (Object) this).viafabricplus$getSelectedServer();
		final FontRenderer font = UiCompat.font(self);
		font.drawStringWithShadow(
			ServerOverrides.footerText(selected),
			4,
			self.height - 12,
			ServerOverrides.footerColor(selected)
		);
	}
}
