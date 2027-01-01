package com.mineadd.client.mixin;

import com.mineadd.client.anim.PlayerMoves;
import com.mineadd.client.menu.ScenePose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
	@Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("HEAD"), cancellable = true)
	private void mineadd$scene(AbstractClientPlayer player, PoseStack pose, float age, float yaw, float partial, float scale, CallbackInfo ci) {
		if (ScenePose.active() != null) {
			ScenePose.active().turn(pose);
			ci.cancel();
		}
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"))
	private void mineadd$moves(AbstractClientPlayer player, PoseStack pose, float age, float yaw, float partial, float scale, CallbackInfo ci) {
		PlayerMoves.root(player, pose, partial);
	}
}
