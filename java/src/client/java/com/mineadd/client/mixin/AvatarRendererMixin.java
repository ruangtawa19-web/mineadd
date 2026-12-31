package com.mineadd.client.mixin;

import com.mineadd.client.anim.PlayerMoves;
import com.mineadd.client.menu.ScenePose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mineadd.client.render.StationRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	/** Gambar pemain tidak lagi memegang pemainnya, jadi dititipkan untuk gerakan kita. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void mineadd$remember(Avatar avatar, AvatarRenderState state, float partial, CallbackInfo ci) {
		state.setData(PlayerMoves.PLAYER, avatar instanceof AbstractClientPlayer player ? player : null);
		state.setData(ScenePose.SCENE, ScenePose.active());
		if (avatar instanceof AbstractClientPlayer player && ScenePose.active() == null) {
			StationRenderer.hands(player, state, Minecraft.getInstance().getItemModelResolver());
		}
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"), cancellable = true)
	private void mineadd$scene(AvatarRenderState state, PoseStack pose, float yaw, float scale, CallbackInfo ci) {
		ScenePose.Scene scene = state.getData(ScenePose.SCENE);
		if (scene != null) {
			scene.turn(pose);
			ci.cancel();
		}
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void mineadd$moves(AvatarRenderState state, PoseStack pose, float yaw, float scale, CallbackInfo ci) {
		AbstractClientPlayer player = state.getData(PlayerMoves.PLAYER);
		if (player != null) {
			PlayerMoves.root(player, pose, state.ageInTicks - player.tickCount);
		}
	}
}
