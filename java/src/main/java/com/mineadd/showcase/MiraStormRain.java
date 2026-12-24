package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Ultimate Mira, "Hujan Panah Badai": satu panah ke langit memanggil awan, ratusan panah turun, lalu petir penutup. */
public final class MiraStormRain {
	public static final int LENGTH = 138;
	private static final int LOOSE = 36, RAIN = 56, RAIN_GAP = 5, FINALE = 106;
	private static final int[] STRIKES = {62, 74, 84, 94};

	private MiraStormRain() {}

	public static boolean cast(ServerLevel level, LivingEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position(), ground = stage.ground;
		stage.at(8, () -> {
			ArcaneFxEntity.spawn(level, Kind.STORM_CIRCLE, home.add(0, 0.05, 0), 2, 34);
			Fx.sound(level, home, SoundEvents.CROSSBOW_LOADING_START.value(), 2, 0.6f);
		});
		for (int t = 12; t < LOOSE; t += 3) {
			stage.at(t, () -> Fx.burst(level, home.add(stage.facing).add(0, 1.8, 0), ModParticles.SPARK, 6, 0.4, 0.2));
		}
		stage.at(LOOSE, () -> {
			Vec3 bow = home.add(stage.facing.scale(0.8)).add(0, 1.9, 0);
			ArcaneFxEntity.beam(level, Kind.BOLT_ARROW, bow, bow.add(stage.facing.scale(4)).add(0, 6, 0), 8);
			Fx.sound(level, home, SoundEvents.ARROW_SHOOT, 3, 0.5f);
			Fx.sound(level, home, SoundEvents.TRIDENT_THUNDER.value(), 1.5f, 1.4f);
		});
		stage.at(Stage.CUT, () -> {
			ArcaneFxEntity.spawn(level, Kind.STORM_CLOUD, ground.add(0, ArcaneFxEntity.STORM_HEIGHT, 0), 5, LENGTH - 48);
			ArcaneFxEntity.spawn(level, Kind.STORM_CIRCLE, ground.add(0, 0.06, 0), 6, FINALE - Stage.CUT + 10);
			Fx.sound(level, ground, SoundEvents.LIGHTNING_BOLT_THUNDER, 2, 0.5f);
		});
		stage.at(RAIN - 6, () -> ArcaneFxEntity.spawn(level, Kind.ARROW_RAIN, ground, 5, FINALE - RAIN + 14));
		for (int i = 0; i < Balance.RAIN_WAVES; i++) {
			stage.at(RAIN + i * RAIN_GAP, () -> {
				Fx.burst(level, ground.add(0, 0.2, 0), ModParticles.SPARK, 14, 2.2, 0.08);
				Fx.burst(level, ground.add(0, 0.5, 0), ModParticles.FEATHER, 4, 2.2, 0.06);
				Fx.sound(level, ground, SoundEvents.ARROW_HIT, 2.2f, 0.8f + level.getRandom().nextFloat() * 0.5f);
				Fx.shake(level, ground, 48, 0.12f, 4);
				stage.hit(ground, Balance.RAIN_RADIUS, Balance.RAIN_DAMAGE);
			});
		}
		for (int i = 0; i < STRIKES.length; i++) {
			double angle = i * 2.4 + 0.6;
			Vec3 at = ground.add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3);
			stage.at(STRIKES[i], () -> strike(level, at, 1));
		}
		stage.at(FINALE, () -> {
			strike(level, ground, 2.6f);
			ArcaneFxEntity.spawn(level, Kind.STORM_BLAST, ground, 6.5f, 16);
			Fx.burst(level, ground.add(0, 1, 0), ModParticles.SPARK, 110, 1.8, 0.8);
			Fx.sound(level, ground, ModSounds.BOOM, 3, 0.7f);
			Fx.shake(level, ground, 48, 0.9f, 26);
			stage.hit(ground, Balance.RAIN_RADIUS, Balance.THUNDER_DAMAGE);
		});
		return stage.play("storm_rain", LENGTH, FINALE, 0xFFFBD0, 1, 2);
	}

	/** Petir buatan sendiri: tidak membakar blok dan tidak melukai siapa pun. */
	private static void strike(ServerLevel level, Vec3 at, float size) {
		ArcaneFxEntity.spawn(level, Kind.LIGHTNING, at, size, 9);
		Fx.hit(level, at.add(0, 0.8, 0), Element.STORM, 1.4 * size);
		Fx.shock(level, at, Element.STORM, 2.2 * size);
		Fx.burst(level, at.add(0, 0.2, 0), ModParticles.SPARK, 16, 0.4, 0.3);
		Fx.sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 2, 1.1f);
		Fx.sound(level, at, SoundEvents.TRIDENT_THUNDER.value(), 2, 1.2f);
		Fx.shake(level, at, 48, 0.3f, 7);
	}
}
