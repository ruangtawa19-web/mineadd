package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.MiraStormRain;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Mira, pemanah badai. "Panah Tembus" melewati semua musuh di garisnya sampai menabrak dinding. */
public class MiraEntity extends CompanionEntity {
	public MiraEntity(EntityType<? extends MiraEntity> type, Level level) {
		super(type, level, new Skill(Balance.MIRA_SKILL_RANGE, Balance.MIRA_SKILL_INTERVAL, 13));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.MIRA_HEALTH, 0.33);
	}

	/** Pemanah: busurnya ditarik dengan tenaga, bukan mana. */
	@Override
	protected boolean physical() {
		return true;
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		Vec3 at = target.getBoundingBox().getCenter();
		Vec3 bow = position().add(0, 1.35, 0).add(Vec3.directionFromRotation(0, getYRot()));
		Vec3 path = at.subtract(bow).normalize();
		Vec3 end = level.clip(new ClipContext(bow, bow.add(path.scale(Balance.MIRA_PIERCE_LENGTH)), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, this)).getLocation();
		ArcaneFxEntity.beam(level, Kind.BOLT_ARROW, bow, end, 8);
		Fx.hit(level, at, Element.STORM, 1.2);
		Fx.burst(level, at, ModParticles.SPARK, 14, 0.3, 0.2);
		Fx.burst(level, bow, ModParticles.FEATHER, 4, 0.2, 0.06);
		Fx.burst(level, end, ModParticles.SPARK, 6, 0.1, 0.12);
		Fx.sound(level, position(), SoundEvents.ARROW_SHOOT, 1.4f, 0.7f);
		Fx.sound(level, at, SoundEvents.TRIDENT_HIT, 1, 1.5f);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(bow, end).inflate(1), e -> e instanceof Enemy && e.isAlive())) {
			AABB body = e.getBoundingBox().inflate(0.35);
			if (e == target || body.contains(bow) || body.clip(bow, end).isPresent()) {
				e.hurt(damageSources().indirectMagic(this, this), Balance.MIRA_SKILL_DAMAGE);
			}
		}
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return MiraStormRain.cast(level, this, target);
	}
}
