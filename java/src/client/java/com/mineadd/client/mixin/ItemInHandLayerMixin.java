package com.mineadd.client.mixin;

import com.mineadd.client.anim.PlayerMoves;
import com.mineadd.client.menu.ScenePose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
	@Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
	private void mineadd$emptyHands(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
		if (ScenePose.active() != null && ScenePose.active().held() == 0) {
			ci.cancel();
		}
	}

	@Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
	private void mineadd$turnItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
		if (ScenePose.active() != null) {
			float size = ScenePose.active().held();
			if (arm == HumanoidArm.RIGHT) {
				pose.mulPose(Axis.ZP.rotationDegrees(-70)); // bilahnya ke samping, bukan melintang di depan wajah
			}
			pose.scale(size, size, size);
		} else if (arm == HumanoidArm.RIGHT && entity instanceof AbstractClientPlayer player) {
			PlayerMoves.item(player, pose, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
		}
	}
}
