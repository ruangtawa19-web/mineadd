package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pemain diam selama adegan. Lebih rapi daripada efek Slowness, yang ikut mengubah FOV. */
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends Input {
	@Inject(method = "tick", at = @At("TAIL"))
	private void mineadd$freeze(boolean slow, float factor, CallbackInfo ci) {
		if (CutsceneCamera.isActive()) {
			up = down = left = right = jumping = shiftKeyDown = false;
			leftImpulse = 0;
			forwardImpulse = 0;
		}
	}
}
