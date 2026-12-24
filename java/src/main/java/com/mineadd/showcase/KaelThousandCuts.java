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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ultimate Kael, "Seribu Tebasan": melesat bolak-balik menembus sasaran, lalu semua luka terbuka saat pedangnya disarungkan. */
public final class KaelThousandCuts {
	public static final int LENGTH = 132;
	private static final int FIRST = 44, GAP = 5, SHEATH = 108;

	private KaelThousandCuts() {}

	public static boolean cast(ServerLevel level, LivingEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position(), body = target.getBoundingBox().getCenter();
		stage.at(12, () -> {
			Fx.sound(level, home, SoundEvents.TRIDENT_RETURN, 2, 0.6f);
			Fx.ring(level, home.add(0, 0.2, 0), 1.6, 24, ModParticles.DUST);
		});
		stage.at(36, () -> Fx.sound(level, home, SoundEvents.BREEZE_JUMP, 2, 0.8f));
		for (int i = 0; i < Balance.CUT_COUNT; i++) {
			// Selang-seling ke sisi seberang, supaya tiap tebasan benar-benar melewati badan sasaran.
			double angle = i * 2.6;
			Vec3 side = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(3);
			int index = i;
			stage.at(FIRST + i * GAP, () -> {
				Vec3 spot = stage.ground.add(side);
				Fx.burst(level, caster.position().add(0, 1, 0), ModParticles.DUST, 5, 0.2, 0.02);
				if (level.clip(new ClipContext(body, spot.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getType() == HitResult.Type.MISS) {
					caster.teleportTo(spot.x, spot.y, spot.z);
				}
				stage.face(side.scale(-1));
				ArcaneFxEntity.spawn(level, Kind.SLASH, body.add(0, (index % 3 - 1) * 0.5, 0), 4.2f, SHEATH - FIRST - index * GAP + 6);
				Fx.cut(level, body, Element.WIND, 2.4, index * 67);
				Fx.hit(level, body.add(side.scale(-0.2)), Element.STEEL, 1);
				Fx.sound(level, body, ModSounds.SLASH, 1.6f, 1.1f + index * 0.06f);
				Fx.shake(level, body, 48, 0.15f, 4);
			});
		}
		stage.at(FIRST + Balance.CUT_COUNT * GAP, () -> {
			caster.teleportTo(home.x, home.y, home.z);
			stage.face(stage.facing.scale(-1)); // membelakangi sasaran saat menyarungkan pedang
		});
		stage.at(SHEATH, () -> {
			Fx.sound(level, home, SoundEvents.LODESTONE_COMPASS_LOCK, 3, 1.6f);
			ArcaneFxEntity.spawn(level, Kind.SLASH, body, 9, 14);
			Fx.hit(level, body, Element.WIND, 3);
			for (int i = 0; i < 6; i++) {
				Fx.cut(level, body, Element.WIND, 2.2 + i * 0.3, i * 60);
			}
			Fx.shock(level, stage.ground, Element.WIND, Balance.CUT_RADIUS);
			Fx.sound(level, body, SoundEvents.TRIDENT_THUNDER.value(), 2, 1.4f);
			Fx.shake(level, body, 48, 0.7f, 18);
			stage.hit(stage.ground, Balance.CUT_RADIUS, Balance.CUT_COUNT * Balance.CUT_DAMAGE);
		});
		return stage.play("thousand_cuts", LENGTH, SHEATH, 0xD8FFF8, 0.55, 0);
	}
}
