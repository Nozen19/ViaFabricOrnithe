package com.viaversion.viafabricplus.mixin;

import com.viaversion.viafabricplus.ViaFabricPlus;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resource.pack.TexturePacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Generates the modern texture pack and sets it as the selected pack before
 * Beta 1.7.3 reads {@code options.skin} in the TexturePacks constructor.
 */
@Mixin(TexturePacks.class)
public abstract class TexturePacksMixin {

	@Inject(method = "<init>", at = @At("HEAD"))
	private static void viafabricplus$applyModernTexturePack(
		final Minecraft minecraft,
		final File gameDir,
		final CallbackInfo callbackInfo
	) {
		ViaFabricPlus.get().modernTexturePack().applyAtStartup(minecraft, gameDir);
	}
}
