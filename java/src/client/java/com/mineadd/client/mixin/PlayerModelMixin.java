package com.mineadd.client.mixin;

import com.mineadd.client.anim.PlayerMoves;
import com.mineadd.client.menu.ScenePose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void mineadd$moves(AvatarRenderState state, CallbackInfo ci) {
		ScenePose.Scene scene = state.getData(ScenePose.SCENE);
		if (scene != null) {
			scene.pose((PlayerModel) (Object) this);
			return;
		}
		AbstractClientPlayer player = state.getData(PlayerMoves.PLAYER);
		if (player != null) {
			PlayerMoves.pose(player, (PlayerModel) (Object) this, state.walkAnimationSpeed, state.ageInTicks);
		}
	}
}
