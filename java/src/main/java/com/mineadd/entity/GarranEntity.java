package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.GarranFortress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Garran, perisai tim. "Hantaman Perisai" mementalkan musuh dan memancing mereka menyerang dia. */
public class GarranEntity extends CompanionEntity {
	public GarranEntity(EntityType<? extends GarranEntity> type, Level level) {
		super(type, level, new Skill(3.2, Balance.GARRAN_SKILL_INTERVAL, 6));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.GARRAN_HEALTH, 0.28).add(Attributes.ARMOR, 14).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		Vec3 front = Vec3.directionFromRotation(0, getYRot());
		Vec3 at = position().add(front.scale(1.2)).add(0, 1, 0);
		Fx.hit(level, at, Element.STEEL, 1.1);
		Fx.shock(level, position().add(front.scale(1.2)), Element.STONE, 1.6);
		Fx.burst(level, at, ModParticles.DUST, 6, 0.4, 0.08);
		Fx.sound(level, position(), SoundEvents.SHIELD_BLOCK.value(), 1.3f, 0.6f);
		Fx.sound(level, position(), SoundEvents.ANVIL_LAND, 0.35f, 1.2f);
		target.hurtOrSimulate(damageSources().mobAttack(this), Balance.GARRAN_SKILL_DAMAGE);
		target.knockback(1.3, -front.x, -front.z, target.damageSources().generic(), 0);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(8), m -> m instanceof Enemy && m.isAlive())) {
			// Bos hanya kadang terpancing, supaya pemain tetap harus menghindar.
			if (!(mob instanceof GravewardenEntity) || random.nextInt(3) == 0) {
				mob.setTarget(this);
			}
		}
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return GarranFortress.cast(level, this, target);
	}
}
