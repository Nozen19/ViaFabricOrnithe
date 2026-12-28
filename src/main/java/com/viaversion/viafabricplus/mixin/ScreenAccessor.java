package com.viaversion.viafabricplus.mixin;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Screen.class)
public interface ScreenAccessor {

	@Accessor("buttons")
	List<ButtonWidget> viafabricplus$getButtons();

	@Accessor("minecraft")
	Minecraft viafabricplus$getMinecraft();

	@Accessor("textRenderer")
	TextRenderer viafabricplus$getTextRenderer();
}
