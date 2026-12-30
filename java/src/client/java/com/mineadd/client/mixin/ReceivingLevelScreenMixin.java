package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pindah dunia di balik layar hitam sebuah adegan tetap hitam, tanpa gambar "memuat" yang berkedip. */
@Mixin(ReceivingLevelScreen.class)
abstract class ReceivingLevelScreenMixin {
	@Inject(method = {"render", "renderBackground"}, at = @At("HEAD"), cancellable = true)
	private void mineadd$staysBlack(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		if (CutsceneCamera.isCovered()) {
			graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0xFF000000);
			ci.cancel();
		}
	}
}
