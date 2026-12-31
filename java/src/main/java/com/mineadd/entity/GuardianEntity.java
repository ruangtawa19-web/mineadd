package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Golem roh dari Gerbang Penjaga. Bertarung seperti pendamping lain selama 20 detik, lalu kembali jadi cahaya. */
public class GuardianEntity extends CompanionEntity {
	private int left = Balance.GUARDIAN_LIFE;

	public GuardianEntity(EntityType<? extends GuardianEntity> type, Level level) {
		super(type, level, new Skill(4, Balance.GUARDIAN_SKILL_INTERVAL, 12));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.GUARDIAN_HEALTH, 0.27).add(Attributes.ARMOR, 12).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SCALE, 1.3);
	}

	@Override
	public void tick() {
		super.tick();
		// Waktu tidak berkurang selama ultimate siapa pun, karena dia juga ikut diam.
		if (level() instanceof ServerLevel server && isAlive() && !performing() && --left <= 0) {
			ArcaneFxEntity.spawn(server, Kind.SPIRIT_BLAST, position(), 2.5f, 12);
			Fx.burst(server, position().add(0, 1.6, 0), ModParticles.SPIRIT, 70, 0.8, 0);
			Fx.sound(server, position(), SoundEvents.BEACON_DEACTIVATE, 1.6f, 0.7f);
			discard();
		}
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		Vec3 at = position().add(Vec3.directionFromRotation(0, getYRot()).scale(3));
		ArcaneFxEntity.spawn(level, Kind.SPIRIT_BLAST, at, 2, 8);
		Fx.shock(level, at, Element.SPIRIT, 3);
		Fx.debris(level, at, 30, 0.9);
		Fx.sound(level, at, SoundEvents.IRON_GOLEM_ATTACK, 1.6f, 0.5f);
		Fx.sound(level, at, ModSounds.BOOM, 0.7f, 0.7f);
		Fx.shake(level, at, 16, 0.25f, 6);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2),
				e -> e instanceof Enemy && e.isAlive())) {
			e.hurtOrSimulate(damageSources().mobAttack(this), Balance.GUARDIAN_SKILL_DAMAGE);
		}
	}

	/** Dia sendiri adalah bagian dari ultimate Eldwyn. */
	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return false;
	}
}
