package com.viaversion.viafabricplus.mixin;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiScreen.class)
public interface FontAccessor {

	@Accessor("fontRendererObj")
	FontRenderer viafabricplus$getFontRenderer();
}
