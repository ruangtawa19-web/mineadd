package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.ui.Combo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Huruf yang dipakai kombo tidak menggerakkan pemain. Kemunculan bos mengunci pemain. Saat ultimate pemain tetap berjalan, dengan W = menjauh dari kamera. */
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends Input {
	@Inject(method = "tick", at = @At("TAIL"))
	private void mineadd$cutscene(boolean slow, float factor, CallbackInfo ci) {
		if (Combo.active()) {
			up &= !Combo.takes(Combo.W);
			left &= !Combo.takes(Combo.A);
			down &= !Combo.takes(Combo.S);
			right &= !Combo.takes(Combo.D);
			forwardImpulse = ((up ? 1 : 0) - (down ? 1 : 0)) * (slow ? factor : 1);
			leftImpulse = ((left ? 1 : 0) - (right ? 1 : 0)) * (slow ? factor : 1);
		}
		if (CutsceneCamera.locksPlayer()) {
			up = down = left = right = jumping = shiftKeyDown = false;
			leftImpulse = 0;
			forwardImpulse = 0;
		} else if (CutsceneCamera.isActive()) {
			LocalPlayer player = Minecraft.getInstance().player;
			if (player != null) {
				float turn = (CutsceneCamera.yaw() - player.getYRot()) * Mth.DEG_TO_RAD, sin = Mth.sin(turn), cos = Mth.cos(turn);
				float ahead = forwardImpulse, side = leftImpulse;
				forwardImpulse = ahead * cos + side * sin;
				leftImpulse = side * cos - ahead * sin;
			}
		}
	}
}
