package com.viaversion.viafabricplus.mixin;

import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiMultiplayer.class)
public interface MultiplayerScreenAccessor {

	@Accessor("selectedServer")
	ServerData viafabricplus$getSelectedServer();
}
