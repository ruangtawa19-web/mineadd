package com.mineadd.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mineadd.combat.Crits;
import com.mineadd.level.Levels;
import com.mineadd.magic.Streak;
import com.mineadd.net.DamagePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** Damage pemain ikut level dan kombonya. Angka damage dan XP dihitung dari nyawa yang benar-benar hilang, jadi sudah dikurangi armor, dan pukulan terakhir pun ikut. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@WrapMethod(method = "hurtServer")
	private boolean mineadd$countDamage(ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
		LivingEntity self = (LivingEntity) (Object) this;
		float before = self.getHealth() + self.getAbsorptionAmount();
		Streak streak = source.getEntity() instanceof ServerPlayer player && !(self instanceof Player) ? Streak.of(player) : null;
		DamageSource last = self.getLastDamageSource();
		if (streak != null && last != null && last.getEntity() != source.getEntity()) {
			self.damageCooldownTime = 0; // kebal sesaat dari pukulan pendamping tidak boleh menelan pukulan pemain
		}
		Crits.Crit crit = Crits.of(self, source);
		float dealt = amount * crit.factor();
		boolean hurt = original.call(level, source, streak == null ? dealt : Levels.boost(self, source, dealt) * streak.bonus());
		float lost = before - self.getHealth() - self.getAbsorptionAmount();
		if (lost > 0.01f) {
			DamagePayload.send(self, source.getEntity(), lost, crit.reason());
			if (streak != null) {
				streak.landed((ServerPlayer) source.getEntity());
			} else if (self instanceof ServerPlayer player) {
				Streak.of(player).hurt();
			}
		}
		Levels.wounded(self, source, lost);
		return hurt;
	}
}
