package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pindah dunia di balik layar hitam sebuah adegan tetap hitam, tanpa gambar "memuat" yang berkedip. */
@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
	@Inject(method = {"extractRenderState", "extractBackground"}, at = @At("HEAD"), cancellable = true)
	private void mineadd$staysBlack(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (CutsceneCamera.isCovered()) {
			graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0xFF000000);
			ci.cancel();
		}
	}
}
