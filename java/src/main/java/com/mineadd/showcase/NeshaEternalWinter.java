package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ultimate Nesha, "Musim Dingin Abadi": lantai membeku, duri es mengepung, sasaran terkurung bongkahan es, lalu semuanya pecah. */
public final class NeshaEternalWinter {
	public static final int LENGTH = 134;
	private static final int FREEZE = 74, SHATTER = 100, SPIKES = 18;

	private NeshaEternalWinter() {}

	public static boolean cast(ServerLevel level, LivingEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position(), ground = stage.ground;
		stage.at(6, () -> {
			ArcaneFxEntity.spawn(level, Kind.ICE_CIRCLE, home.add(0, 0.05, 0), 2, 40);
			Fx.sound(level, home, SoundEvents.POWDER_SNOW.stepSound().orElseThrow().value(), 2, 0.5f);
			Fx.sound(level, home, SoundEvents.PLAYER_HURT_FREEZE, 2, 0.6f);
		});
		for (int t = 8; t < 40; t += 3) {
			stage.at(t, () -> Fx.burst(level, home.add(0, 1.2, 0), ModParticles.FLAKE, 8, 1, 0.05));
		}
		stage.at(Stage.CUT, () -> {
			ArcaneFxEntity.spawn(level, Kind.FROST_FLOOR, ground.add(0, 0.03, 0), 7, LENGTH - 46);
			Fx.sound(level, ground, SoundEvents.GLASS.placeSound().orElseThrow().value(), 3, 0.5f);
			Fx.sound(level, ground, SoundEvents.PLAYER_HURT_FREEZE, 3, 0.5f);
		});
		for (int t = Stage.CUT; t < SHATTER; t += 6) {
			stage.at(t, () -> Fx.burst(level, ground.add(0, 3.5, 0), ModParticles.FLAKE, 16, 2.8, 0.02));
		}
		// Duri melingkar masuk seperti spiral, makin dekat makin tinggi.
		for (int i = 0; i < SPIKES; i++) {
			double angle = i * 0.9, dist = 5.4 - i * 0.16;
			Vec3 at = ground.add(Math.cos(angle) * dist, 0, Math.sin(angle) * dist);
			float size = 0.55f + i * 0.035f;
			int start = Stage.CUT + 6 + i;
			stage.at(start, () -> {
				ArcaneFxEntity.spawn(level, Kind.ICE_SPIKE, at, size, SHATTER - start);
				Fx.sound(level, at, ModSounds.hit(Element.FROST), 1.2f, 0.6f + level.getRandom().nextFloat() * 0.3f);
			});
		}
		float height = target.getBbHeight();
		stage.at(FREEZE, () -> {
			ArcaneFxEntity.spawn(level, Kind.ICE_BLOCK, ground, height, SHATTER - FREEZE);
			Fx.hit(level, target.getBoundingBox().getCenter(), Element.FROST, 3);
			Fx.burst(level, target.getBoundingBox().getCenter(), ModParticles.FLAKE, 40, 1, 0.1);
			Fx.sound(level, ground, SoundEvents.ANVIL_LAND, 1.4f, 1.4f);
			Fx.sound(level, ground, SoundEvents.GLASS.placeSound().orElseThrow().value(), 3, 0.6f);
			Fx.shake(level, ground, 48, 0.4f, 8);
		});
		stage.at(SHATTER, () -> {
			ArcaneFxEntity.spawn(level, Kind.ICE_BURST, ground, height, 26);
			ArcaneFxEntity.spawn(level, Kind.ICE_BLAST, ground, 7, 14);
			Fx.hit(level, ground.add(0, 2, 0), Element.FROST, 5);
			Fx.shock(level, ground, Element.FROST, Balance.WINTER_RADIUS);
			Fx.burst(level, ground.add(0, 1.5, 0), ModParticles.SHARD, 80, 1.6, 0.25);
			Fx.burst(level, ground.add(0, 1.5, 0), ModParticles.FLAKE, 70, 2, 0.35);
			Fx.sound(level, ground, ModSounds.blast(Element.FROST), 3, 0.5f);
			Fx.sound(level, ground, ModSounds.BOOM, 2.5f, 0.8f);
			Fx.shake(level, ground, 48, 0.8f, 24);
			stage.hit(ground, Balance.WINTER_RADIUS, Balance.WINTER_DAMAGE);
			for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(ground, 24, 12, 24), e -> e instanceof Enemy)) {
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, LENGTH - SHATTER + Balance.WINTER_SLOW, 2, false, false));
			}
		});
		return stage.play("eternal_winter", LENGTH, SHATTER, 0xDDF6FF, 1, 0.6);
	}
}
