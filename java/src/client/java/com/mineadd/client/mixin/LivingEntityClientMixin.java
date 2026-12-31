package com.mineadd.client.mixin;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.component.SwingAnimation;
import com.mineadd.client.anim.PlayerMoves;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class LivingEntityClientMixin {
	@Shadow protected ItemStack useItem;

	@Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z", at = @At("HEAD"))
	private void mineadd$attackMove(InteractionHand hand, SwingAnimation animation, boolean everyone, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof AbstractClientPlayer player) {
			PlayerMoves.swing(player, hand);
		}
	}

	@Inject(method = "stopUsingItem", at = @At("HEAD"))
	private void mineadd$releaseMove(CallbackInfo ci) {
		if ((Object) this instanceof AbstractClientPlayer player && player.getTicksUsingItem() > 3) {
			PlayerMoves.released(player, useItem);
		}
	}
}
