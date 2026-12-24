package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.entity.LioEntity;
import com.mineadd.entity.LioShadowEntity;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Ultimate Lio, "Tarian Bayangan": dia tenggelam ke bayangannya, lima klon menebas bergantian, lalu dia jatuh dari atas sebagai penutup. */
public final class LioShadowDance {
	public static final int LENGTH = 132;
	/** Tick 38 dan 104 sama dengan gerakan "ultimate" di java/models/lio.py: tenggelam, lalu mendarat. */
	private static final int SINK = 38, FIRST = 68, GAP = 6, FINALE = 104;
	/** Belatinya mengenai 9 tick setelah animasi "cast" dimulai. */
	private static final int WINDUP = 9;
	private static final double RADIUS = 3.4;

	private LioShadowDance() {}

	public static boolean cast(ServerLevel level, LioEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position(), ground = stage.ground, body = target.getBoundingBox().getCenter();
		stage.at(8, () -> Fx.sound(level, home, SoundEvents.TRIDENT_RETURN, 2, 1.5f));
		stage.at(20, () -> {
			ArcaneFxEntity.spawn(level, Kind.SHADOW_POOL, home.add(0, 0.05, 0), 1.9f, 30);
			Fx.sound(level, home, SoundEvents.SCULK_CLICKING, 2, 0.6f);
		});
		for (int t = 20; t < SINK; t += 3) {
			stage.at(t, () -> Fx.burst(level, home.add(0, 0.3, 0), ModParticles.SMOKE, 3, 0.6, 0.03));
		}
		stage.at(SINK, () -> Fx.shadow(level, home.add(0, 0.6, 0), 24));
		stage.at(Stage.CUT, () -> {
			ArcaneFxEntity.spawn(level, Kind.SHADOW_POOL, ground.add(0, 0.05, 0), 6, FINALE - Stage.CUT + 14);
			Fx.sound(level, ground, SoundEvents.WARDEN_NEARBY_CLOSER, 3, 0.7f);
		});

		LioShadowEntity[] shadows = new LioShadowEntity[Balance.DANCE_SHADOWS];
		for (int i = 0; i < shadows.length; i++) {
			int index = i;
			double angle = Math.PI * 2 * i / shadows.length;
			Vec3 side = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(RADIUS);
			stage.at(Stage.CUT + 4 + i * 3, () -> {
				shadows[index] = LioShadowEntity.spawn(level, ground.add(side), side.scale(-1));
				Fx.shadow(level, ground.add(side).add(0, 0.8, 0), 12);
				Fx.sound(level, ground.add(side), SoundEvents.ENDERMAN_TELEPORT, 1, 0.6f + index * 0.1f);
			});
			int strike = FIRST + i * GAP;
			stage.at(strike - WINDUP, () -> shadows[index].stab());
			// Menembus sasaran sampai ke sisi seberang, meninggalkan bekas tebasan yang terbuka saat penutup.
			stage.at(strike - 1, () -> shadows[index].teleportTo(ground.x - side.x * 0.8, ground.y, ground.z - side.z * 0.8));
			stage.at(strike, () -> {
				ArcaneFxEntity.spawn(level, Kind.SHADOW_SLASH, body.add(0, (index % 3 - 1) * 0.5, 0), 3.8f, FINALE - strike + 6);
				Fx.cut(level, body, Element.SHADOW, 2.6, index * 72);
				Fx.burst(level, body, ModParticles.SMOKE, 8, 0.5, 0.1);
				Fx.sound(level, body, ModSounds.SLASH, 1.8f, 1.1f + index * 0.12f);
				Fx.shake(level, body, 48, 0.2f, 5);
				stage.hit(ground, Balance.DANCE_RADIUS, Balance.DANCE_DAMAGE);
			});
			// Semua berbalik dan bersiap menikam bersamaan dengan Lio.
			stage.at(FINALE - WINDUP - 1, () -> {
				shadows[index].face(side);
				shadows[index].stab();
			});
			stage.at(FINALE + 6, () -> {
				Fx.shadow(level, shadows[index].position().add(0, 0.8, 0), 14);
				shadows[index].discard();
			});
		}
		// Masih di bawah lantai saat pindah; animasinya yang mengangkat dia ke udara lalu menjatuhkannya.
		stage.at(FINALE - 12, () -> {
			Vec3 spot = ground.add(stage.facing.scale(-1.7));
			if (level.noCollision(caster, caster.getDimensions(caster.getPose()).makeBoundingBox(spot))) {
				caster.teleportTo(spot.x, spot.y, spot.z);
			}
			stage.face(stage.facing);
		});
		stage.at(FINALE - 5, () -> Fx.sound(level, ground, SoundEvents.ELYTRA_FLYING, 0.6f, 2));
		stage.at(FINALE, () -> {
			ArcaneFxEntity.spawn(level, Kind.SHADOW_BLAST, ground, 6, 16);
			ArcaneFxEntity.spawn(level, Kind.SHADOW_SLASH, body, 8, 14);
			Fx.hit(level, body, Element.SHADOW, 4.5);
			Fx.shock(level, ground, Element.SHADOW, Balance.DANCE_RADIUS);
			Fx.burst(level, body, ModParticles.EYE, 12, 2, 0);
			Fx.burst(level, body, ModParticles.SMOKE, 40, 1.4, 0.05);
			Fx.sound(level, body, SoundEvents.PLAYER_ATTACK_CRIT, 3, 0.6f);
			Fx.sound(level, body, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 1.4f);
			Fx.shake(level, body, 48, 0.8f, 20);
			stage.hit(ground, Balance.DANCE_RADIUS, Balance.DANCE_FINAL_DAMAGE);
		});
		stage.at(LENGTH - 2, () -> caster.teleportTo(home.x, home.y, home.z));
		return stage.play("shadow_dance", LENGTH, FINALE, 0xC79BFF, 0.65, 0);
	}
}
