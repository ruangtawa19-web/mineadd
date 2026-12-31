package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.SelinEntity;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ultimate Selin, "Mekar Cahaya Suci": teratai raksasa mekar di bawah sasaran, lalu pilar cahaya turun. Semua sekutu pulih penuh. */
public final class SelinSacredBloom {
	public static final int LENGTH = 134;
	private static final int DESCEND = 96;

	private SelinSacredBloom() {}

	public static boolean cast(ServerLevel level, LivingEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position(), ground = stage.ground;
		stage.at(6, () -> {
			ArcaneFxEntity.spawn(level, Kind.HOLY_CIRCLE, home.add(0, 0.05, 0), 2, 40);
			Fx.sound(level, home, SoundEvents.BEACON_AMBIENT, 2, 1.4f);
		});
		for (int t = 8; t < 40; t += 3) {
			stage.at(t, () -> Fx.burst(level, home.add(0, 0.6, 0), ModParticles.MOTE, 4, 0.8, 0.03));
		}
		stage.at(34, () -> Fx.sound(level, home, SoundEvents.BEACON_ACTIVATE, 2, 1.3f));
		stage.at(Stage.CUT, () -> {
			ArcaneFxEntity.spawn(level, Kind.HOLY_CIRCLE, ground.add(0, 0.06, 0), 7, LENGTH - 50);
			ArcaneFxEntity.spawn(level, Kind.LOTUS, ground, 4.5f, LENGTH - 48);
			Fx.sound(level, ground, SoundEvents.FLOWERING_AZALEA.placeSound().orElseThrow().value(), 3, 0.5f);
		});
		for (int t = Stage.CUT + 4; t < DESCEND; t += 6) {
			int step = (t - Stage.CUT) / 6;
			stage.at(t, () -> {
				Fx.burst(level, ground.add(0, 3, 0), ModParticles.PETAL, 12, 2.4, 0.02);
				Fx.burst(level, ground.add(0, 0.5, 0), ModParticles.MOTE, 5, 2, 0.04);
				Fx.sound(level, ground, ModSounds.hit(Element.HOLY), 3, 0.7f + step * 0.12f);
			});
		}
		stage.at(DESCEND, () -> {
			ArcaneFxEntity.spawn(level, Kind.LIGHT_PILLAR, ground, 3, LENGTH - DESCEND - 4);
			Fx.hit(level, ground.add(0, 2, 0), Element.HOLY, 4.5);
			Fx.shock(level, ground, Element.HOLY, Balance.BLOOM_RADIUS);
			Fx.burst(level, ground.add(0, 1.5, 0), ModParticles.MOTE, 70, 1.5, 0.35);
			Fx.burst(level, ground.add(0, 1.5, 0), ModParticles.PETAL, 60, 1.5, 0.3);
			Fx.sound(level, ground, SoundEvents.TOTEM_USE, 1.4f, 1.2f);
			Fx.sound(level, ground, ModSounds.BOOM, 2.5f, 1.2f);
			Fx.sound(level, ground, ModSounds.blast(Element.HOLY), 3, 0.6f);
			Fx.shake(level, ground, 48, 0.6f, 24);
			stage.hit(ground, Balance.BLOOM_RADIUS, Balance.BLOOM_DAMAGE, SelinEntity::undead);
			stage.hit(ground, Balance.BLOOM_RADIUS, Balance.BLOOM_DAMAGE / 2, e -> !SelinEntity.undead(e));
			healAllies(level, home);
		});
		return stage.play("sacred_bloom", LENGTH, DESCEND, 0xFFF3C8, 1, 1.4);
	}

	private static void healAllies(ServerLevel level, Vec3 home) {
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(home, 60, 30, 60),
				e -> e.isAlive() && (e instanceof CompanionEntity || e instanceof Player p && !p.isSpectator()))) {
			e.setHealth(e.getMaxHealth());
			ArcaneFxEntity.spawn(level, Kind.LIGHT_PILLAR, e.position(), 0.6f, 30);
			Fx.burst(level, e.getEyePosition(), ModParticles.HEART, 5, 0.5, 0);
		}
	}
}
