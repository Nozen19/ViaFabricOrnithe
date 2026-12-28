package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.screen.VersionSelectionScreen;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {

	@Inject(method = "init", at = @At("TAIL"))
	private void viafabricplus$addButton(final CallbackInfo callbackInfo) {
		if (!ViaFabricPlus.get().settings().visual().showTitleButton.isActive()) {
			return;
		}

		final TitleScreen self = (TitleScreen) (Object) this;
		final List<ButtonWidget> buttons = ((ScreenAccessor) this).viafabricplus$getButtons();
		for (final ButtonWidget button : buttons) {
			if (button.id == ViaFabricPlus.TITLE_SCREEN_BUTTON_ID) {
				return;
			}
		}

		buttons.add(new ButtonWidget(
			ViaFabricPlus.TITLE_SCREEN_BUTTON_ID,
			self.width - 62,
			4,
			58,
			20,
			"VFP"
		));
	}

	@Inject(method = "buttonClicked", at = @At("HEAD"))
	private void viafabricplus$onButtonClicked(final ButtonWidget button, final CallbackInfo callbackInfo) {
		if (button.id == ViaFabricPlus.TITLE_SCREEN_BUTTON_ID) {
			((ScreenAccessor) this).viafabricplus$getMinecraft().setScreen(
				new VersionSelectionScreen((Screen) (Object) this)
			);
		}
	}
}
