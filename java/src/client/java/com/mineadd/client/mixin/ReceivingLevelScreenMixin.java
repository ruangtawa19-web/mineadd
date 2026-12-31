package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.menu.Entrance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReceivingLevelScreen.class)
abstract class ReceivingLevelScreenMixin {
	/** Pernah tertutup layar hitam adegan: tetap hitam sampai dunianya siap, walau adegannya selesai lebih dulu di laptop yang lambat. */
	@Unique
	private boolean mineadd$black;

	/** Pindah dunia di balik layar hitam sebuah adegan tetap hitam, tanpa gambar "memuat" yang berkedip. */
	@Inject(method = {"render", "renderBackground"}, at = @At("HEAD"), cancellable = true)
	private void mineadd$staysBlack(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		mineadd$black |= CutsceneCamera.isCovered();
		if (mineadd$black) {
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
			ci.cancel();
		} else if (Entrance.land(g)) { // hanya saat masuk dunia, bukan saat berpindah dimensi
			ci.cancel();
		}
	}
}
