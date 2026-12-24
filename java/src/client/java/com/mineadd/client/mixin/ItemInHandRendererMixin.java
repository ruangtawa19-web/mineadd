package com.mineadd.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mineadd.client.anim.PlayerMoves;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
	@WrapMethod(method = "renderArmWithItem")
	private void mineadd$moves(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing, ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light, Operation<Void> original) {
		boolean own = PlayerMoves.playing(player, partial);
		pose.pushPose();
		if (own) {
			PlayerMoves.firstPerson(player, pose, partial, (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT));
		}
		original.call(player, partial, pitch, hand, own ? 0f : swing, stack, own ? 0f : equip, pose, buffers, light);
		pose.popPose();
	}
}
