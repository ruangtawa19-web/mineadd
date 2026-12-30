package com.mineadd.showcase;

import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Kemunculan Gravewarden: palunya menembus lantai, badannya bangkit dari kubur, menatap, lalu menghantam lantai saat namanya muncul. */
public final class GravewardenArrival {
	public static final int LENGTH = 138;
	/** Gerakan "emerge" dimulai di tick ini. Angka lain mengikuti detik gerakan itu di java/models/gravewarden.py. */
	private static final int RISE = 6, BREAK = RISE + 20, HEAVE = RISE + 36, STAND = RISE + 58, SLAM = RISE + 100;

	/** Lebih jauh dari ini ke arah pintu berarti masih di aula. */
	private static final double OUTSIDE = 25;

	private GravewardenArrival() {}

	/** front = arah hadap bos. spawn dipanggil saat layar sudah gelap; hasilnya null kalau bosnya gagal dibuat. */
	public static boolean start(ServerLevel level, Vec3 at, Vec3 front, Supplier<GravewardenEntity> spawn) {
		Vec3 side = new Vec3(-front.z, 0, front.x);
		List<Showcase.Step> steps = new ArrayList<>();
		GravewardenEntity[] boss = new GravewardenEntity[1];
		steps.add(new Showcase.Step(3, () -> {
			gather(level, at, front, side);
			boss[0] = spawn.get();
			if (boss[0] != null) {
				boss[0].snapTo(at.x, at.y, at.z, yaw(front), 0);
				boss[0].setYBodyRot(yaw(front));
				boss[0].setYHeadRot(yaw(front));
				boss[0].setNoAi(true);
				boss[0].setPermanentlyInvulnerable(true);
			}
		}));
		steps.add(new Showcase.Step(RISE, () -> {
			if (boss[0] != null) {
				boss[0].playArrival();
			}
			ArcaneFxEntity.spawn(level, Kind.SOUL_CIRCLE, at.add(0, 0.06, 0), 4.2f, SLAM - RISE + 10);
			Fx.sound(level, at, SoundEvents.WARDEN_HEARTBEAT, 3, 0.6f);
			Fx.sound(level, at, SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), 2, 0.7f);
		}));
		for (int t = RISE + 4; t < STAND; t += 4) {
			int strength = t;
			steps.add(new Showcase.Step(t, () -> {
				Fx.debris(level, at, 9, 1.1);
				Fx.ring(level, at.add(0, 0.2, 0), 3.4, 8, ModParticles.WISP);
				if (strength % 16 == 0) {
					Fx.ring(level, at.add(0, 0.6, 0), 2.6 + strength % 3 * 0.5, 9, ModParticles.GRAVE_HAND);
				}
				Fx.shake(level, at, 48, 0.08f + strength * 0.003f, 5);
				Fx.sound(level, at, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 1.4f, 0.5f);
			}));
		}
		steps.add(new Showcase.Step(BREAK, () -> {
			crack(level, at, 5, 2.0, 0.42f, STAND - BREAK + 20);
			Fx.sound(level, at, ModSounds.BOOM, 2, 0.8f);
			Fx.shake(level, at, 48, 0.5f, 10);
		}));
		steps.add(new Showcase.Step(HEAVE, () -> {
			crack(level, at, 7, 3.1, 0.55f, SLAM - HEAVE - 6);
			Fx.sound(level, at, ModSounds.BOOM, 2, 0.6f);
			Fx.sound(level, at, SoundEvents.ANCIENT_DEBRIS.breakSound().orElseThrow().value(), 2, 0.5f);
			Fx.shake(level, at, 48, 0.6f, 12);
		}));
		steps.add(new Showcase.Step(STAND, () -> Fx.sound(level, at, SoundEvents.ANVIL_LAND, 1, 0.5f)));
		steps.add(new Showcase.Step(RISE + 78, () -> Fx.sound(level, at, SoundEvents.WARDEN_SNIFF, 3, 0.5f)));
		steps.add(new Showcase.Step(SLAM, () -> {
			Vec3 hammer = at.add(front.scale(2.6)).add(side.scale(-0.7));
			Fx.debris(level, hammer, 90, 1.4);
			Fx.burst(level, hammer.add(0, 0.4, 0), ModParticles.BONE, 24, 1.2, 0.25);
			Fx.hit(level, hammer.add(0, 0.8, 0), Element.SOUL, 0.9);
			Fx.shock(level, hammer, Element.SOUL, 8);
			Fx.shock(level, hammer, Element.STONE, 5);
			for (int r = 2; r <= 8; r += 2) {
				Fx.ring(level, hammer.add(0, 0.25, 0), r, r * 5, ModParticles.WISP);
			}
			ArcaneFxEntity.spawn(level, Kind.SOUL_CIRCLE, hammer.add(0, 0.08, 0), 6, LENGTH - SLAM);
			Fx.sound(level, at, ModSounds.BOOM, 3, 0.5f);
			Fx.sound(level, at, SoundEvents.WITHER_SPAWN, 2, 0.7f);
			Fx.sound(level, at, SoundEvents.BELL_BLOCK, 3, 0.5f);
			Fx.shake(level, at, 48, 0.9f, 22);
		}));
		steps.add(new Showcase.Step(LENGTH, () -> wake(level, at)));

		Vec3 head = at.add(0, 3.1, 0);
		List<Shot> shots = List.of(
				new Shot(RISE, 0, at.add(front.scale(6.5)).add(side.scale(3)).add(0, 0.9, 0), at.add(0, 0.7, 0)),
				new Shot(RISE + 1, 46, at.add(front.scale(5)).add(side.scale(2.2)).add(0, 0.8, 0), at.add(0, 1.6, 0)),
				new Shot(HEAVE + 8, 0, at.add(front.scale(3.4)).add(side.scale(-4)).add(0, 3.8, 0), at.add(0, 0.8, 0)),
				new Shot(HEAVE + 9, 26, at.add(front.scale(4.6)).add(side.scale(-1.6)).add(0, 2.4, 0), at.add(0, 1.9, 0)),
				new Shot(RISE + 70, 0, head.add(front.scale(3.6)).add(side.scale(0.9)).add(0, 0.1, 0), head),
				new Shot(RISE + 71, 20, head.add(front.scale(2.4)).add(side.scale(0.5)).add(0, 0, 0), head),
				new Shot(RISE + 91, 0, at.add(front.scale(5.4)).add(side.scale(-3.6)).add(0, 0.6, 0), at.add(0, 2.6, 0)),
				new Shot(SLAM + 2, 30, at.add(front.scale(6.4)).add(side.scale(-3.2)).add(0, 1.3, 0), at.add(0, 1.3, 0)));
		CutscenePayload camera = new CutscenePayload(LENGTH, ModEntities.GRAVEWARDEN.getDescription(), Component.translatable("mineadd.title.boss.sub"),
				new CutscenePayload.Caption(SLAM, true), shots,
				List.of(new Fade(0, 0x000000, 3, 4, 8), new Fade(SLAM, 0xBFFFF4, 1, 1, 8), new Fade(LENGTH - 7, 0x000000, 5, 2, 6)));
		return Showcase.start(level, at, new Showcase.Script(camera, steps), null, null);
	}

	/** Lepaskan semua yang dibekukan. Dipanggil juga oleh DungeonRun, kalau adegannya terputus di tengah. */
	public static void wake(ServerLevel level, Vec3 at) {
		AABB area = AABB.ofSize(at, 80, 40, 80);
		level.getEntitiesOfClass(CompanionEntity.class, area, CompanionEntity::isNoAi).forEach(c -> c.setNoAi(false));
		level.getEntitiesOfClass(GravewardenEntity.class, area, GravewardenEntity::isNoAi).forEach(boss -> {
			boss.setNoAi(false);
			boss.setPermanentlyInvulnerable(false);
		});
	}

	/** Gerbang arena akan menutup, jadi hanya pendamping yang masih di luar yang dibawa masuk. Yang lain menunggu di tempatnya. */
	private static void gather(ServerLevel level, Vec3 at, Vec3 front, Vec3 side) {
		int place = 0;
		for (CompanionEntity c : level.getEntitiesOfClass(CompanionEntity.class, AABB.ofSize(at, 80, 40, 80))) {
			c.getNavigation().stop();
			if (c.position().subtract(at).dot(front) > OUTSIDE) {
				Vec3 spot = at.add(front.scale(19 + place / 4)).add(side.scale((place % 4 - 1.5) * 2.2));
				c.teleportTo(spot.x, spot.y, spot.z);
				place++;
			}
			c.setYRot(yaw(at.subtract(c.position())));
			c.setYBodyRot(c.getYRot());
			c.setYHeadRot(c.getYRot());
			c.setNoAi(true);
		}
	}

	private static void crack(ServerLevel level, Vec3 at, int count, double radius, float size, int life) {
		Fx.debris(level, at.add(0, 0.2, 0), 60, 1.2);
		Fx.burst(level, at.add(0, 0.4, 0), ModParticles.BONE, 14, 1, 0.12);
		Fx.shock(level, at, Element.STONE, radius + 1.6);
		for (int i = 0; i < count; i++) {
			double a = Math.PI * 2 * i / count + radius;
			ArcaneFxEntity.spawn(level, Kind.SPIKE, at.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), size * (i % 2 == 0 ? 1 : 0.7f), life);
		}
	}

	private static float yaw(Vec3 direction) {
		return (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
	}
}
