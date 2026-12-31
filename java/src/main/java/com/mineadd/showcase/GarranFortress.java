package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ultimate Garran, "Benteng Gunung": perisai ditancapkan, tebing batu dan kubah muncul, lalu pecah jadi gelombang kejut. */
public final class GarranFortress {
	public static final int LENGTH = 130;
	private static final int PLANT = 34, DOME = 46, SHATTER = 104, SPIKES = 14;

	private GarranFortress() {}

	public static boolean cast(ServerLevel level, LivingEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position();
		stage.at(8, () -> Fx.sound(level, home, SoundEvents.IRON_GOLEM_REPAIR, 2, 0.6f));
		stage.at(PLANT, () -> {
			Fx.shock(level, home.add(stage.facing), Element.STONE, 3);
			Fx.debris(level, home.add(stage.facing), 30, 0.8);
			Fx.sound(level, home, SoundEvents.ANVIL_LAND, 2, 0.5f);
			Fx.sound(level, home, ModSounds.BOOM, 2, 0.7f);
			Fx.shake(level, home, 48, 0.5f, 12);
		});
		// Tebing muncul melingkari sasaran satu per satu, seperti gunung yang menutup jalan.
		for (int i = 0; i < SPIKES; i++) {
			double angle = Math.PI * 2 * i / SPIKES;
			Vec3 at = stage.ground.add(Math.cos(angle) * 4.5, 0, Math.sin(angle) * 4.5);
			float size = 1.1f + (i % 3) * 0.35f;
			int start = Stage.CUT + 2 + i;
			stage.at(start, () -> {
				ArcaneFxEntity.spawn(level, Kind.SPIKE, at, size, SHATTER - start);
				Fx.debris(level, at, 8, 0.3);
				Fx.sound(level, at, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 1.6f, 0.6f);
			});
		}
		stage.at(DOME, () -> {
			ArcaneFxEntity.spawn(level, Kind.DOME, stage.ground, 6, SHATTER - DOME);
			Fx.sound(level, stage.ground, SoundEvents.BEACON_ACTIVATE, 2, 0.7f);
		});
		for (int t = DOME + 8; t < SHATTER; t += 12) {
			stage.at(t, () -> Fx.sound(level, stage.ground, SoundEvents.WARDEN_HEARTBEAT, 2, 0.8f));
		}
		stage.at(SHATTER, () -> {
			ArcaneFxEntity.spawn(level, Kind.BLAST, stage.ground, 8, 16);
			Fx.hit(level, stage.ground.add(0, 2, 0), Element.STONE, 3.2);
			Fx.shock(level, stage.ground, Element.STONE, Balance.FORTRESS_RADIUS);
			Fx.debris(level, stage.ground.add(0, 1, 0), 110, 2.5);
			Fx.sound(level, stage.ground, ModSounds.blast(Element.STONE), 3, 0.5f);
			Fx.sound(level, stage.ground, ModSounds.BOOM, 3, 0.6f);
			Fx.shake(level, stage.ground, 48, 0.8f, 22);
			stage.hit(stage.ground, Balance.FORTRESS_RADIUS, Balance.FORTRESS_DAMAGE);
			protect(level, home);
		});
		return stage.play("fortress", LENGTH, SHATTER, 0xFFE9A8, 1, 0.5);
	}

	/** Pemain dan pendamping di sekitarnya kebal beberapa detik setelah adegan, dan musuh melambat. */
	private static void protect(ServerLevel level, Vec3 home) {
		int left = LENGTH - SHATTER + Balance.FORTRESS_SHIELD;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(home, 60, 30, 60))) {
			if (e instanceof Player || e instanceof CompanionEntity) {
				e.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, left, 4, false, false, true));
			} else if (e instanceof Enemy) {
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, left, 1, false, false));
			}
		}
	}
}
