package com.mineadd.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mineadd.net.DamagePayload;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Angka damage: dihitung dari nyawa yang benar-benar hilang, jadi sudah dikurangi armor, dan pukulan terakhir pun ikut. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@WrapMethod(method = "hurt")
	private boolean mineadd$countDamage(DamageSource source, float amount, Operation<Boolean> original) {
		LivingEntity self = (LivingEntity) (Object) this;
		float before = self.getHealth() + self.getAbsorptionAmount();
		boolean hurt = original.call(source, amount);
		float lost = before - self.getHealth() - self.getAbsorptionAmount();
		if (lost > 0.01f && !self.level().isClientSide) {
			DamagePayload.send(self, source.getEntity(), lost);
		}
		return hurt;
	}
}
