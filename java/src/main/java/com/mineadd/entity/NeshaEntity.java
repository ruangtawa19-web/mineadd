package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.NeshaEternalWinter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Nesha, penyihir es. "Pecahan Es": tiga serpihan beruntun yang memperlambat sasaran. */
public class NeshaEntity extends CompanionEntity {
	public NeshaEntity(EntityType<? extends NeshaEntity> type, Level level) {
		super(type, level, new Skill(Balance.NESHA_SKILL_RANGE, Balance.NESHA_SKILL_INTERVAL, 6, 9, 12));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.NESHA_HEALTH, 0.29);
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		Vec3 front = Vec3.directionFromRotation(0, getYRot()), side = new Vec3(-front.z, 0, front.x);
		Vec3 hand = position().add(front.scale(0.9)).add(side.scale(0.5 - hit * 0.4)).add(0, 1.2 + hit * 0.15, 0);
		Vec3 at = target.getBoundingBox().getCenter().add(side.scale((hit - 1) * 0.25));
		ArcaneFxEntity.beam(level, Kind.ICE_SHARD, hand, at, 7);
		Fx.hit(level, at, Element.FROST, 0.8);
		Fx.burst(level, at, ModParticles.SHARD, 5, 0.2, 0.06);
		Fx.burst(level, at, ModParticles.FLAKE, 4, 0.3, 0.05);
		Fx.sound(level, position(), SoundEvents.PLAYER_HURT_FREEZE, 0.7f, 1.3f + hit * 0.2f);
		Fx.sound(level, at, SoundEvents.GLASS_BREAK, 0.7f, 1.4f + hit * 0.2f);
		target.invulnerableTime = 0; // tiga serpihan datang sebelum masa kebalnya habis
		target.hurt(damageSources().indirectMagic(this, this), Balance.NESHA_SKILL_DAMAGE);
		target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Balance.NESHA_SLOW, 2, false, false));
		target.setTicksFrozen(Math.max(target.getTicksFrozen(), Balance.NESHA_SLOW));
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return NeshaEternalWinter.cast(level, this, target);
	}
}
