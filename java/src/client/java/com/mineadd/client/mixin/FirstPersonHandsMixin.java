package com.mineadd.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mineadd.client.anim.PlayerMoves;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonHandsMixin {
	@WrapMethod(method = "submitArmWithItem")
	private void mineadd$moves(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float partial, float pitch, InteractionHand hand, float swing, ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector out, int light, Operation<Void> original) {
		AbstractClientPlayer player = Minecraft.getInstance().player;
		boolean own = player != null && PlayerMoves.playing(player, partial);
		pose.pushPose();
		if (own) {
			PlayerMoves.firstPerson(player, pose, partial, (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT));
		}
		original.call(playerState, state, partial, pitch, hand, own ? 0f : swing, stack, own ? 0f : equip, pose, out, light);
		pose.popPose();
	}
}
