package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.entity.RhodanEntity;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ultimate Rhodan, "Amukan Raksasa": meraung sampai badannya dua kali lipat, lalu tiga hantaman yang merobek lantai. */
public final class RhodanRampage {
	public static final int LENGTH = 132;
	private static final int ROAR = 13;
	private static final int[] SLAMS = {62, 82, 106};

	private RhodanRampage() {}

	public static boolean cast(ServerLevel level, RhodanEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position(), ground = stage.ground;
		stage.at(3, () -> Fx.sound(level, home, SoundEvents.WARDEN_HEARTBEAT, 2, 0.7f));
		stage.at(ROAR, () -> {
			Fx.sound(level, home, SoundEvents.RAVAGER_ROAR, 3, 0.6f);
			ArcaneFxEntity.spawn(level, Kind.CRACK, home.add(0, 0.04, 0), 2.4f, 28);
			Fx.debris(level, home, 40, 0.9);
			Fx.shake(level, home, 48, 0.35f, 24);
		});
		for (int t = ROAR; t < Stage.CUT - 2; t += 2) {
			double size = 0.3 * (t - ROAR) / (Stage.CUT - ROAR);
			stage.at(t, () -> {
				caster.grow(size); // di foto dekat cukup sepertiga, supaya wajahnya tetap di layar
				Fx.ring(level, home.add(0, 0.15 + size * 3, 0), 1.7, 9, ModParticles.FURY); // melingkar, supaya tidak menutupi wajahnya
			});
		}
		stage.at(Stage.CUT, () -> {
			caster.grow(1);
			Vec3 spot = ground.add(stage.facing.scale(-3.6));
			if (level.noCollision(caster, caster.getDimensions(caster.getPose()).makeBoundingBox(spot))) {
				caster.teleportTo(spot.x, spot.y, spot.z);
			}
			stage.face(stage.facing);
			Fx.burst(level, caster.position().add(0, 1.5, 0), ModParticles.FURY, 40, 1, 0);
			Fx.sound(level, ground, SoundEvents.RAVAGER_STEP, 3, 0.5f);
		});
		for (int i = 0; i < SLAMS.length; i++) {
			boolean last = i == SLAMS.length - 1;
			int index = i, tick = SLAMS[i];
			stage.at(tick - 6, () -> Fx.sound(level, ground, ModSounds.SLASH, 3, 0.4f));
			stage.at(tick, () -> {
				float size = 3 + index * 2.2f;
				ArcaneFxEntity.spawn(level, Kind.CRACK, ground.add(0, 0.04 + index * 0.015, 0), size, LENGTH - tick - 4);
				int rocks = 6 + index * 4;
				for (int r = 0; r < rocks; r++) {
					double angle = Math.PI * 2 * r / rocks + index;
					ArcaneFxEntity.spawn(level, Kind.SPIKE, ground.add(Math.cos(angle) * size * 0.75, 0, Math.sin(angle) * size * 0.75),
							0.35f + index * 0.12f + (r % 3) * 0.08f, last ? 20 : 14);
				}
				if (last) {
					ArcaneFxEntity.spawn(level, Kind.FIRE_BLAST, ground, 7, 14);
				}
				Fx.hit(level, ground.add(0, 1.5, 0), Element.RAGE, size * 0.6);
				Fx.shock(level, ground, Element.RAGE, size + 1);
				Fx.debris(level, ground, 40 + index * 50, 1.2 + index * 0.7);
				Fx.burst(level, ground.add(0, 0.5, 0), ModParticles.CINDER, 10 + index * 12, 1.2, 0);
				Fx.sound(level, ground, ModSounds.BOOM, 3, last ? 0.4f : 0.7f);
				Fx.sound(level, ground, SoundEvents.ANVIL_LAND, 2, 0.5f);
				Fx.shake(level, ground, 48, last ? 1 : 0.5f, last ? 28 : 12);
				stage.hit(ground, Balance.RAMPAGE_RADIUS, last ? Balance.RAMPAGE_FINAL_DAMAGE : Balance.RAMPAGE_DAMAGE);
				quake(level, ground);
			});
		}
		// Layar sudah hitam di sini, jadi mengecilnya tidak terlihat.
		stage.at(LENGTH - 2, () -> {
			caster.grow(0);
			caster.teleportTo(home.x, home.y, home.z);
		});
		return stage.play("rampage", LENGTH, SLAMS[2], 0xFFB070, 1, 0.6);
	}

	/** Gempa melempar monster biasa ke atas; bos terlalu berat. */
	private static void quake(ServerLevel level, Vec3 at) {
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 16, 6, 16),
				e -> e instanceof Enemy && !(e instanceof GravewardenEntity))) {
			e.setDeltaMovement(e.getDeltaMovement().add(0, 0.45, 0));
			e.syncVelocity = true;
		}
	}
}
