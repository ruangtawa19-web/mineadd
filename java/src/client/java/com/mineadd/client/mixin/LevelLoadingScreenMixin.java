package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.menu.Entrance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
	@Shadow
	private LevelLoadTracker loadTracker;
	/** Pernah tertutup layar hitam adegan: tetap hitam sampai dunianya siap, walau adegannya selesai lebih dulu di laptop yang lambat. */
	@Unique
	private boolean mineadd$black;
	/** Latar sudah menggambar semuanya, jadi tulisan dan peta bawaannya dilewati. */
	@Unique
	private boolean mineadd$ours;

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void mineadd$scene(GuiGraphicsExtractor g, CallbackInfo ci) {
		mineadd$ours = true;
		mineadd$black |= CutsceneCamera.isCovered();
		if (mineadd$black) { // pindah dunia di balik layar hitam sebuah adegan tetap hitam, tanpa gambar "memuat" yang berkedip
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
		} else {
			mineadd$ours = Entrance.wait(g, loadTracker.serverProgress()); // hanya saat masuk dunia, bukan saat berpindah dimensi
		}
		if (mineadd$ours) {
			ci.cancel();
		}
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void mineadd$noText(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (mineadd$ours) {
			ci.cancel();
		}
	}
}
