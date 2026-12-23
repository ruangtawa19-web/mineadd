package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.LioShadowDance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lio, pembunuh bayangan. "Tusukan Belakang": lenyap, muncul di belakang sasaran, lalu menikam. */
public class LioEntity extends CompanionEntity {
	public LioEntity(EntityType<? extends LioEntity> type, Level level) {
		super(type, level, new Skill(5, Balance.LIO_SKILL_INTERVAL, 4, 9));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.LIO_HEALTH, 0.37).add(Attributes.ARMOR, 2);
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		if (hit == 0) {
			stepBehind(level, target);
			return;
		}
		if (distanceToSqr(target) > 4 * 4) {
			return; // sasarannya keburu pindah
		}
		Vec3 at = target.getBoundingBox().getCenter();
		Fx.hit(level, at, Element.SHADOW, 1.1);
		Fx.cut(level, at, Element.SHADOW, 1.2, random.nextInt(360));
		Fx.burst(level, at, ModParticles.SMOKE, 6, 0.3, 0.06);
		Fx.sound(level, at, SoundEvents.PLAYER_ATTACK_CRIT, 1.2f, 1.3f);
		target.invulnerableTime = 0;
		target.hurt(damageSources().mobAttack(this), Balance.LIO_SKILL_DAMAGE);
	}

	/** Kalau di belakang sasaran tidak ada tempat, dia menikam dari tempatnya berdiri. */
	private void stepBehind(ServerLevel level, LivingEntity target) {
		Vec3 back = Vec3.directionFromRotation(0, target.yBodyRot).scale(-(target.getBbWidth() + getBbWidth()) / 2 - 0.5);
		Vec3 spot = target.position().add(back);
		if (!level.noCollision(this, getDimensions(getPose()).makeBoundingBox(spot)) || level.noCollision(this, getBoundingBox().move(spot.subtract(position())).move(0, -1, 0))) {
			return;
		}
		Fx.shadow(level, position().add(0, 1, 0), 14);
		teleportTo(spot.x, spot.y, spot.z);
		getNavigation().stop();
		Fx.shadow(level, spot.add(0, 1, 0), 14);
		Fx.sound(level, spot, SoundEvents.ENDERMAN_TELEPORT, 0.5f, 1.6f);
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return LioShadowDance.cast(level, this, target);
	}
}
