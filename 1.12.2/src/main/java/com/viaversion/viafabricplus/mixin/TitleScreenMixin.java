package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.screen.VersionSelectionScreen;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiMainMenu.class)
public abstract class TitleScreenMixin {

	@Inject(method = "initGui", at = @At("TAIL"))
	private void viafabricplus$addButton(final CallbackInfo callbackInfo) {
		if (!ViaFabricPlus.get().settings().visual().showTitleButton.isActive()) {
			return;
		}

		final GuiMainMenu self = (GuiMainMenu) (Object) this;
		final List<GuiButton> buttons = ((ScreenAccessor) this).viafabricplus$getButtons();
		for (final GuiButton button : buttons) {
			if (button.id == ViaFabricPlus.TITLE_SCREEN_BUTTON_ID) {
				return;
			}
		}
		buttons.add(new GuiButton(
			ViaFabricPlus.TITLE_SCREEN_BUTTON_ID,
			self.width - 62,
			4,
			58,
			20,
			"VFP"
		));
	}

	@Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
	private void viafabricplus$onButtonClicked(final GuiButton button, final CallbackInfo callbackInfo) {
		if (button.id == ViaFabricPlus.TITLE_SCREEN_BUTTON_ID) {
			Minecraft.getMinecraft().displayGuiScreen(new VersionSelectionScreen((GuiScreen) (Object) this));
			callbackInfo.cancel();
		}
	}
}
