package com.mineadd.client.mixin;

import com.mineadd.client.anim.PlayerMoves;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void mineadd$moves(LivingEntity entity, float walk, float walking, float age, float yaw, float pitch, CallbackInfo ci) {
		if (entity instanceof AbstractClientPlayer player && age != 0) { // 0 hanya untuk tangan kosong di sudut pandang mata
			PlayerMoves.pose(player, (PlayerModel<?>) (Object) this, walking, age);
		}
	}
}
