package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Ultimate Aria, "Hujan Bintang Arkana": lingkaran sihir raksasa, 7 bintang jatuh, ledakan akhir. */
public final class AriaStarfall {
	public static final int LENGTH = 155;
	private static final int FIRST_STAR = 66;
	private static final int STAR_GAP = 6;
	private static final int FINALE = 120;

	private AriaStarfall() {}

	public static boolean cast(ServerLevel level, LivingEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 ground = stage.ground;
		stage.at(6, () -> {
			Fx.sound(level, caster.position(), SoundEvents.BEACON_ACTIVATE, 2, 1);
			Fx.sound(level, caster.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 2, 1);
			ArcaneFxEntity.spawn(level, Kind.CIRCLE, caster.position().add(0, 0.05, 0), 2, 40);
		});
		for (int t = 8; t < 40; t += 2) {
			stage.at(t, () -> {
				Fx.arcane(level, caster.position().add(0, 0.8, 0), 4, 0.6, 0.06);
				Fx.burst(level, caster.position().add(0, 0.4, 0), ModParticles.RUNE, 2, 0.8, 0.03);
			});
		}
		stage.at(Stage.CUT, () -> {
			ArcaneFxEntity.spawn(level, Kind.CIRCLE, ground.add(0, 0.06, 0), 8, LENGTH - 50);
			Fx.sound(level, ground, SoundEvents.BEACON_ACTIVATE, 2, 0.6f);
			Fx.sound(level, ground, SoundEvents.EVOKER_PREPARE_WOLOLO, 2, 0.7f);
		});

		RandomSource random = level.getRandom();
		for (int i = 0; i < Balance.STAR_COUNT; i++) {
			double angle = Math.PI * 2 * i / Balance.STAR_COUNT + random.nextDouble() * 0.6;
			double dist = 1.5 + random.nextDouble() * 3;
			Vec3 at = ground.add(Math.cos(angle) * dist, 0, Math.sin(angle) * dist);
			int impact = FIRST_STAR + i * STAR_GAP;
			stage.at(impact - ArcaneFxEntity.STAR_FALL_TICKS,
					() -> ArcaneFxEntity.spawn(level, Kind.STAR, at, 0.9f, ArcaneFxEntity.STAR_FALL_TICKS + 6));
			stage.at(impact, () -> {
				Fx.hit(level, at.add(0, 0.8, 0), Element.ARCANE, 1.8);
				Fx.shock(level, at, Element.ARCANE, 2.6);
				Fx.arcane(level, at.add(0, 0.5, 0), 26, 0.5, 0.3);
				ArcaneFxEntity.spawn(level, Kind.BLAST, at, 2.2f, 8);
				Fx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.8f + level.getRandom().nextFloat() * 0.4f);
				Fx.sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 0.6f);
				Fx.shake(level, at, 48, 0.3f, 8);
				stage.hit(at, Balance.STAR_RADIUS, Balance.STAR_DAMAGE);
			});
		}

		stage.at(FINALE - ArcaneFxEntity.STAR_FALL_TICKS,
				() -> ArcaneFxEntity.spawn(level, Kind.STAR, ground, 3, ArcaneFxEntity.STAR_FALL_TICKS + 6));
		stage.at(FINALE, () -> {
			Fx.hit(level, ground.add(0, 2, 0), Element.ARCANE, 5);
			Fx.shock(level, ground, Element.ARCANE, Balance.FINAL_RADIUS);
			Fx.arcane(level, ground.add(0, 1, 0), 110, 1.5, 0.6);
			Fx.burst(level, ground.add(0, 1, 0), ModParticles.RUNE, 40, 2, 0.25);
			ArcaneFxEntity.spawn(level, Kind.BLAST, ground, 7, 16);
			Fx.sound(level, ground, SoundEvents.GENERIC_EXPLODE.value(), 3, 0.5f);
			Fx.sound(level, ground, SoundEvents.LIGHTNING_BOLT_THUNDER, 3, 0.8f);
			Fx.shake(level, ground, 48, 0.8f, 26);
			stage.hit(ground, Balance.FINAL_RADIUS, Balance.FINAL_DAMAGE);
		});
		return stage.play("starfall", LENGTH, FINALE, 0xFFFFFF, 0.85, 0);
	}
}
