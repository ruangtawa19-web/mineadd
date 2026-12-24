package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.TorenSecondSun;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Toren, penyihir api. "Bola Api" meledak kecil di sasaran. Tidak pernah membakar blok. */
public class TorenEntity extends CompanionEntity {
	public TorenEntity(EntityType<? extends TorenEntity> type, Level level) {
		super(type, level, new Skill(Balance.TOREN_SKILL_RANGE, Balance.TOREN_SKILL_INTERVAL, 6));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.TOREN_HEALTH, 0.3);
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		Vec3 front = Vec3.directionFromRotation(0, getYRot());
		Vec3 hand = position().add(front.scale(1.1)).add(front.z * 0.35, 1.3, -front.x * 0.35), at = target.getBoundingBox().getCenter();
		Vec3 path = at.subtract(hand);
		int steps = Math.max(1, (int) (path.length() / 0.3));
		for (int i = 0; i <= steps; i++) {
			Fx.burst(level, hand.add(path.scale((double) i / steps)), i % 4 == 0 ? ModParticles.CINDER : ModParticles.EMBER, 1, 0.08, 0.01);
		}
		Fx.hit(level, at, Element.FIRE, 1.6);
		Fx.burst(level, at, ModParticles.EMBER, 16, 0.4, 0.1);
		Fx.burst(level, at, ModParticles.CINDER, 8, 0.2, 0.06);
		Fx.sound(level, position(), SoundEvents.BLAZE_SHOOT, 1, 0.8f);
		Fx.sound(level, at, ModSounds.BOOM, 0.6f, 1.5f);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(1.8),
				e -> e instanceof Enemy && e.isAlive())) {
			e.hurt(damageSources().indirectMagic(this, this), Balance.TOREN_SKILL_DAMAGE);
			e.igniteForSeconds(3);
		}
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return TorenSecondSun.cast(level, this, target);
	}
}
