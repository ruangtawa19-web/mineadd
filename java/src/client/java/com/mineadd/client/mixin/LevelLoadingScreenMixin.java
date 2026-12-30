package com.mineadd.client.mixin;

import com.mineadd.client.menu.Entrance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
	@Shadow
	@Final
	private StoringChunkProgressListener progressListener;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void mineadd$fall(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		Entrance.fall(g, progressListener.getProgress());
		ci.cancel();
	}
}
