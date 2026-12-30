package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.ui.Skin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kotak petunjuk, resep, dan pencapaian menunggu sampai pemain keluar dungeon dan adegannya selesai, karena menutupi panel tujuan dan adegan. */
@Mixin(ToastComponent.class)
abstract class ToastComponentMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void mineadd$hideInDungeon(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (Skin.inDungeon() || CutsceneCamera.isActive()) {
			ci.cancel();
		}
	}
}
