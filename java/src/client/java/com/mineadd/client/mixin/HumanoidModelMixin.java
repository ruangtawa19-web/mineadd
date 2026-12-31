package com.mineadd.client.mixin;

import com.mineadd.client.anim.PlayerMoves;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ayunan bawaan tidak dicampur dengan gerakan kita. */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
	@Inject(method = "setupAttackAnimation", at = @At("HEAD"), cancellable = true)
	private void mineadd$ownSwing(HumanoidRenderState state, CallbackInfo ci) {
		AbstractClientPlayer player = state.getData(PlayerMoves.PLAYER);
		if (player != null && PlayerMoves.playing(player, state.ageInTicks - player.tickCount)) {
			ci.cancel();
		}
	}
}
