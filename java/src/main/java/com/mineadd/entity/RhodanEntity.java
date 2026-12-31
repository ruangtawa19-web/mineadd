package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.RhodanRampage;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Rhodan, berserker. "Ayunan Kapak" lambat, tapi menyapu semua musuh di depannya dan mementalkan mereka. */
public class RhodanEntity extends CompanionEntity {
	private static final Identifier RAMPAGE = Mineadd.id("rampage");

	public RhodanEntity(EntityType<? extends RhodanEntity> type, Level level) {
		super(type, level, new Skill(3.6, Balance.RHODAN_SKILL_INTERVAL, 8));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.RHODAN_HEALTH, 0.32).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
	}

	/** Ukuran badan: 0 = biasa, 1 = dua kali lipat. Tidak pernah ikut tersimpan ke world. */
	public void grow(double extra) {
		AttributeInstance scale = getAttribute(Attributes.SCALE);
		scale.removeModifier(RAMPAGE);
		if (extra > 0) {
			scale.addTransientModifier(new AttributeModifier(RAMPAGE, extra, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}

	@Override
	public void tick() {
		super.tick();
		// Kalau adegannya dibatalkan di tengah jalan, dia tidak boleh tetap jadi raksasa.
		if (!level().isClientSide() && !performing() && getAttribute(Attributes.SCALE).hasModifier(RAMPAGE)) {
			grow(0);
		}
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		Vec3 front = Vec3.directionFromRotation(0, getYRot());
		Vec3 at = position().add(front.scale(1.8)).add(0, 0.9, 0);
		Fx.cut(level, at.add(0, 0.4, 0), Element.RAGE, 2, 20);
		Fx.hit(level, target.getBoundingBox().getCenter(), Element.RAGE, 1.2);
		Fx.shock(level, position().add(front.scale(2)), Element.RAGE, 2);
		Fx.debris(level, position().add(front.scale(2)), 14, 0.5);
		Fx.sound(level, position(), ModSounds.hit(Element.RAGE), 1.2f, 0.6f);
		Fx.sound(level, at, SoundEvents.ANVIL_LAND, 0.3f, 0.7f);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.4, 1, 3.4),
				e -> e instanceof Enemy && e.isAlive())) {
			if (e == target || e.position().subtract(position()).normalize().dot(front) > 0.2) {
				e.hurtOrSimulate(damageSources().mobAttack(this), Balance.RHODAN_SKILL_DAMAGE);
				e.knockback(0.9, -front.x, -front.z, e.damageSources().generic(), 0);
			}
		}
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return RhodanRampage.cast(level, this, target);
	}
}
