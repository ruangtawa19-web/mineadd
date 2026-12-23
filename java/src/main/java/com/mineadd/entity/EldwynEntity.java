package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.EldwynGuardianGate;
import com.mineadd.showcase.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Eldwyn, pemanggil tua. "Peluru Roh": tiga peluru beruntun ke satu sasaran. */
public class EldwynEntity extends CompanionEntity {
	public EldwynEntity(EntityType<? extends EldwynEntity> type, Level level) {
		super(type, level, new Skill(Balance.ELDWYN_SKILL_RANGE, Balance.ELDWYN_SKILL_INTERVAL, 6, 9, 12));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.ELDWYN_HEALTH, 0.27);
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		Vec3 front = Vec3.directionFromRotation(0, getYRot());
		Vec3 gem = position().add(front.scale(1.7)).add(-front.z * 0.3, 1.5, front.x * 0.3), at = target.getBoundingBox().getCenter();
		// Tiap peluru melengkung lewat sisi yang berbeda.
		Vec3 bend = new Vec3(-front.z, 0, front.x).scale(hit - 1).add(0, hit == 1 ? 1 : 0.3, 0);
		Vec3 path = at.subtract(gem);
		int steps = Math.max(1, (int) (path.length() / 0.22));
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / steps;
			Fx.burst(level, gem.add(path.scale(t)).add(bend.scale(Math.sin(Math.PI * t))), ModParticles.SPIRIT, 1, 0.03, 0);
		}
		ArcaneFxEntity.spawn(level, Kind.SPIRIT_BLAST, at.add(0, -0.4, 0), 0.7f, 6);
		Fx.hit(level, at, Element.SPIRIT, 1);
		Fx.burst(level, at, ModParticles.LEAF, 6, 0.3, 0.08);
		Fx.sound(level, position(), SoundEvents.ALLAY_THROW, 1.4f, 0.7f + hit * 0.2f);
		Fx.sound(level, at, SoundEvents.AMETHYST_BLOCK_BREAK, 1, 0.8f + hit * 0.2f);
		target.invulnerableTime = 0; // tiga peluru datang lebih rapat dari masa kebal
		target.hurt(damageSources().indirectMagic(this, this), Balance.ELDWYN_SKILL_DAMAGE);
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return EldwynGuardianGate.cast(level, this, target);
	}
}
