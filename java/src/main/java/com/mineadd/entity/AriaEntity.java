package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.AriaStarfall;
import com.mineadd.showcase.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Aria, penyihir bintang. Skill dasar "Tombak Percikan": sinar ke monster terdekat. */
public class AriaEntity extends CompanionEntity {
	public AriaEntity(EntityType<? extends AriaEntity> type, Level level) {
		super(type, level, new Skill(Balance.ARIA_SKILL_RANGE, Balance.ARIA_SKILL_INTERVAL, 6));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.ARIA_HEALTH, 0.3);
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		// Ujung tongkat: di depan dada, sedikit ke kanan.
		Vec3 front = Vec3.directionFromRotation(0, getYRot());
		Vec3 tip = position().add(front.scale(1.9)).add(-front.z * 0.3, 1.2, front.x * 0.3);
		Fx.line(level, tip, target.getBoundingBox().getCenter());
		Fx.hit(level, target.getBoundingBox().getCenter(), Element.ARCANE, 1.1);
		Fx.sound(level, position(), ModSounds.cast(Element.ARCANE), 1, 1.4f);
		target.hurtOrSimulate(damageSources().indirectMagic(this, this), Balance.ARIA_SKILL_DAMAGE);
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return AriaStarfall.cast(level, this, target);
	}
}
