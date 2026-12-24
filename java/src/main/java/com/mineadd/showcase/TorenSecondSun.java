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

/** Ultimate Toren, "Matahari Kedua": bola api membesar di langit ruangan, lalu jatuh menghantam sasaran. */
public final class TorenSecondSun {
	public static final int LENGTH = 132;
	private static final int IMPACT = 100;

	private TorenSecondSun() {}

	public static boolean cast(ServerLevel level, LivingEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position(), ground = stage.ground;
		stage.at(6, () -> {
			ArcaneFxEntity.spawn(level, Kind.FIRE_CIRCLE, home.add(0, 0.05, 0), 2, 40);
			Fx.sound(level, home, SoundEvents.FIRECHARGE_USE, 2, 0.6f);
		});
		for (int t = 10; t < 40; t += 2) {
			stage.at(t, () -> Fx.burst(level, home.add(0, 0.4, 0), ModParticles.EMBER, 6, 0.7, 0.05));
		}
		stage.at(Stage.CUT, () -> {
			ArcaneFxEntity.spawn(level, Kind.FIRE_CIRCLE, ground.add(0, 0.06, 0), 7, IMPACT - Stage.CUT + 6);
			ArcaneFxEntity.spawn(level, Kind.SUN, ground, 2.4f, IMPACT - Stage.CUT);
			Fx.sound(level, ground, SoundEvents.BEACON_ACTIVATE, 2, 0.5f);
		});
		for (int t = Stage.CUT + 6; t < IMPACT - 10; t += 4) {
			stage.at(t, () -> {
				Fx.burst(level, ground.add(0, ArcaneFxEntity.SUN_HEIGHT, 0), ModParticles.CINDER, 5, 1.2, 0);
				Fx.sound(level, ground, SoundEvents.BLAZE_BURN, 1.6f, 0.6f);
			});
		}
		stage.at(IMPACT - ArcaneFxEntity.SUN_FALL_TICKS, () -> Fx.sound(level, ground, SoundEvents.GHAST_SHOOT, 3, 0.5f));
		stage.at(IMPACT, () -> {
			ArcaneFxEntity.spawn(level, Kind.FIRE_BLAST, ground, 7, 18);
			Fx.hit(level, ground.add(0, 2, 0), Element.FIRE, 5);
			Fx.shock(level, ground, Element.FIRE, Balance.SUN_RADIUS);
			Fx.burst(level, ground.add(0, 1, 0), ModParticles.EMBER, 120, 2, 0.3);
			Fx.burst(level, ground.add(0, 1, 0), ModParticles.CINDER, 40, 2, 0);
			Fx.burst(level, ground.add(0, 1, 0), ModParticles.DUST, 24, 2, 0.08);
			Fx.sound(level, ground, ModSounds.BOOM, 3, 0.5f);
			Fx.sound(level, ground, SoundEvents.FIRECHARGE_USE, 3, 0.5f);
			Fx.shake(level, ground, 48, 0.9f, 28);
			stage.hit(ground, Balance.SUN_RADIUS, Balance.SUN_DAMAGE);
		});
		return stage.play("second_sun", LENGTH, IMPACT, 0xFFD27A, 1, 2.2);
	}
}
