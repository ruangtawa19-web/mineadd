package com.mineadd.client.mixin;

import com.mineadd.client.menu.Entrance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReceivingLevelScreen.class)
abstract class ReceivingLevelScreenMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void mineadd$land(GuiGraphics g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
		if (Entrance.land(g)) { // hanya saat masuk dunia, bukan saat berpindah dimensi
			ci.cancel();
		}
	}
}
