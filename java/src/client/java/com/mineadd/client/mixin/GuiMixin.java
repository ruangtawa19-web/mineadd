package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Selama adegan, seluruh HUD diganti bar hitam, judul, dan fade. */
@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void mineadd$cutsceneHud(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
		if (CutsceneCamera.isActive()) {
			CutsceneCamera.render(graphics, delta.getGameTimeDeltaPartialTick(true));
			ci.cancel();
		}
	}
}
