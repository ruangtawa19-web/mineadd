package com.mineadd.client.mixin;

import net.minecraft.client.Minecraft;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mineadd.level.Levels;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Minecraft melebarkan pandangan saat pemain lebih cepat. Kecepatan dari level bersifat tetap, jadi tidak boleh ikut melebarkannya. */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	@ModifyExpressionValue(method = "getFieldOfViewModifier", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double mineadd$steadyView(double speed) {
		AttributeModifier level = ((AbstractClientPlayer) (Object) this).getAttribute(Attributes.MOVEMENT_SPEED).getModifier(Levels.SPEED);
		return level == null ? speed : speed / (1 + level.amount());
	}
}
