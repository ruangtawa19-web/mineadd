package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.SelinSacredBloom;
import java.util.Comparator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Selin, penyembuh. "Sentuhan Pulih" memulihkan teman yang paling parah; kalau semua sehat, cahayanya membakar monster. */
public class SelinEntity extends CompanionEntity {
	public SelinEntity(EntityType<? extends SelinEntity> type, Level level) {
		super(type, level, new Skill(Balance.SELIN_SKILL_RANGE, Balance.SELIN_SKILL_INTERVAL, 8));
	}

	public static AttributeSupplier.Builder attributes() {
		return attributes(Balance.SELIN_HEALTH, 0.3);
	}

	/** Gravewarden ikut dihitung, walau tidak ada di daftar mayat hidup Minecraft. */
	public static boolean undead(LivingEntity e) {
		return e.getType().is(EntityTypeTags.UNDEAD) || e instanceof GravewardenEntity;
	}

	@Override
	protected LivingEntity chooseTarget(double range) {
		return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), e -> e != this && ally(e)
						&& e.getHealth() < e.getMaxHealth() * Balance.SELIN_HEAL_BELOW && hasLineOfSight(e)).stream()
				.min(Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth()))
				.orElseGet(() -> super.chooseTarget(range));
	}

	private static boolean ally(LivingEntity e) {
		return e.isAlive() && (e instanceof CompanionEntity || e instanceof Player p && !p.isSpectator());
	}

	@Override
	protected void strike(ServerLevel level, LivingEntity target, int hit) {
		ArcaneFxEntity.spawn(level, Kind.LIGHT_PILLAR, target.position(), 0.7f, 18);
		Fx.burst(level, target.getBoundingBox().getCenter(), ModParticles.PETAL, 14, 0.5, 0.02);
		Fx.sound(level, target.position(), ModSounds.cast(Element.HOLY), 2, 1.3f);
		if (ally(target)) {
			target.heal(Balance.SELIN_HEAL);
			Fx.burst(level, target.getEyePosition(), ModParticles.HEART, 4, 0.4, 0);
			Fx.sound(level, target.position(), SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.7f);
		} else {
			Fx.hit(level, target.getBoundingBox().getCenter(), Element.HOLY, 1.1);
			Fx.burst(level, target.getBoundingBox().getCenter(), ModParticles.MOTE, 10, 0.3, 0.08);
			target.hurtOrSimulate(damageSources().indirectMagic(this, this), undead(target) ? Balance.SELIN_SKILL_DAMAGE * 2 : Balance.SELIN_SKILL_DAMAGE);
		}
	}

	@Override
	public boolean castUltimate(ServerLevel level, LivingEntity target) {
		return SelinSacredBloom.cast(level, this, target);
	}
}
