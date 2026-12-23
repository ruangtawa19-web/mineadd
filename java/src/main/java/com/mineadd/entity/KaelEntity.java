package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.KaelThousandCuts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Kael, pendekar angin. "Tebasan Ganda" mengenai semua musuh di depannya, dua kali. */
public class KaelEntity extends CompanionEntity {
	public KaelEntity(EntityType<? extends KaelEntity> type, Level level) {
		super(type, level, new Skill(3.4, Balance.KAEL_SKILL_INTERVAL, 6, 11));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.KAEL_HEALTH, 0.34).add(Attributes.ARMOR, 6);
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		Vec3 front = Vec3.directionFromRotation(0, getYRot());
		Vec3 at = position().add(front.scale(1.6)).add(0, 1.1, 0);
		Fx.cut(level, at, Element.WIND, 1.7, hit == 0 ? 40 : 140);
		Fx.hit(level, target.getBoundingBox().getCenter(), hit == 0 ? Element.STEEL : Element.WIND, 0.9);
		Fx.sound(level, position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1, hit == 0 ? 1.1f : 1.4f);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.2, 1, 3.2),
				e -> e instanceof Enemy && e.isAlive())) {
			if (e == target || e.position().subtract(position()).normalize().dot(front) > 0.3) {
				e.invulnerableTime = 0; // tebasan kedua datang sebelum masa kebalnya habis
				e.hurt(damageSources().mobAttack(this), Balance.KAEL_SKILL_DAMAGE);
			}
		}
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return KaelThousandCuts.cast(level, this, target);
	}
}
