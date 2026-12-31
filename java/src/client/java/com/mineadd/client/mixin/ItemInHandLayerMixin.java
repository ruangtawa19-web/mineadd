package com.mineadd.client.mixin;

import com.mineadd.client.anim.PlayerMoves;
import com.mineadd.client.menu.ScenePose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void mineadd$emptyHands(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
		ScenePose.Scene scene = state.getData(ScenePose.SCENE);
		if (scene != null && scene.held() == 0) {
			ci.cancel();
		}
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void mineadd$turnItem(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
		ScenePose.Scene scene = state.getData(ScenePose.SCENE);
		if (scene != null) {
			float size = scene.held();
			if (arm == HumanoidArm.RIGHT) {
				pose.rotateDegrees(Axis.ZP, -70); // bilahnya ke samping, bukan melintang di depan wajah
			}
			pose.scale(size, size, size);
			return;
		}
		AbstractClientPlayer player = arm == HumanoidArm.RIGHT ? state.getData(PlayerMoves.PLAYER) : null;
		if (player != null) {
			PlayerMoves.item(player, pose, state.ageInTicks - player.tickCount);
		}
	}
}
