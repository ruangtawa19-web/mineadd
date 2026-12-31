package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.ui.Combo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Huruf yang dipakai kombo tidak menggerakkan pemain. Kemunculan bos mengunci pemain. Saat ultimate pemain tetap berjalan, dengan W = menjauh dari kamera. */
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void mineadd$cutscene(CallbackInfo ci) {
		if (Combo.active()) {
			Input k = keyPresses;
			boolean up = k.forward() && !Combo.takes(Combo.W), left = k.left() && !Combo.takes(Combo.A);
			boolean down = k.backward() && !Combo.takes(Combo.S), right = k.right() && !Combo.takes(Combo.D);
			keyPresses = new Input(up, down, left, right, k.jump(), k.shift(), k.sprint());
			moveVector = new Vec2((left ? 1 : 0) - (right ? 1 : 0), (up ? 1 : 0) - (down ? 1 : 0)).normalized();
		}
		if (CutsceneCamera.locksPlayer()) {
			keyPresses = Input.EMPTY;
			moveVector = Vec2.ZERO;
		} else if (CutsceneCamera.isActive()) {
			LocalPlayer player = Minecraft.getInstance().player;
			if (player != null) {
				float turn = (CutsceneCamera.yaw() - player.getYRot()) * Mth.DEG_TO_RAD, sin = Mth.sin(turn), cos = Mth.cos(turn);
				float ahead = moveVector.y, side = moveVector.x;
				moveVector = new Vec2(side * cos - ahead * sin, ahead * cos + side * sin);
			}
		}
	}
}
