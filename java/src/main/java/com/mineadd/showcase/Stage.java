package com.mineadd.showcase;

import com.mineadd.entity.CompanionEntity;
import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Bagian yang sama di semua ultimate: menghadapkan tokohnya, memilih sudut kamera, dan memberi damage area. Tidak ada tokoh lain yang dipindah. */
final class Stage {
	/** Kamera pindah dari tokoh ke sasaran di tick ini. */
	static final int CUT = 42;

	final ServerLevel level;
	final LivingEntity caster, target;
	final Vec3 ground, facing;
	/** Titik pandang sudut lebar digeser sejauh ini dari sasaran, kalau ada hal penting di sampingnya. */
	Vec3 lookOffset = Vec3.ZERO;
	private final List<Showcase.Step> steps = new ArrayList<>();

	private Stage(ServerLevel level, LivingEntity caster, LivingEntity target) {
		this.level = level;
		this.caster = caster;
		this.target = target;
		ground = target.position();
		Vec3 toTarget = ground.subtract(caster.position()).multiply(1, 0, 1);
		facing = toTarget.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : toTarget.normalize();
	}

	/** null = tidak bisa tampil sekarang. */
	static Stage open(ServerLevel level, LivingEntity caster, LivingEntity target) {
		if (Showcase.isRunning(level) || !caster.isAlive() || !target.isAlive()) {
			return null;
		}
		Stage stage = new Stage(level, caster, target);
		stage.face(stage.facing);
		stage.at(0, () -> {
			if (caster instanceof CompanionEntity companion) {
				companion.playUltimate();
			}
		});
		return stage;
	}

	void face(Vec3 direction) {
		float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
		caster.setYRot(yaw);
		caster.setYBodyRot(yaw);
		caster.setYHeadRot(yaw);
	}

	void at(int tick, Runnable action) {
		steps.add(new Showcase.Step(tick, action));
	}

	/**
	 * Wajah tokoh, mendekat pelan, lalu sudut lebar ke sasaran. flash: warna kilatan saat serangan puncak.
	 * near: 1 = seluas mungkin, lebih kecil = lebih dekat. rise: titik pandang dinaikkan sekian blok.
	 */
	boolean play(String name, int length, int finale, int flash, double near, double rise) {
		Vec3 face = caster.getEyePosition(), body = target.getBoundingBox().getCenter();
		Vec3 closeUp = portrait(face), pushIn = face.add(closeUp.subtract(face).scale(0.72)).add(0, 0.15, 0);
		Vec3 wide = widest(body, near), look = body.add(lookOffset).add(0, rise, 0);
		Vec3 low = low(body, wide);
		Vec3 chest = face.add(0, -0.25, 0);
		return Showcase.start(level, ground, new Showcase.Script(new CutscenePayload(length, caster.getDisplayName(),
				Component.translatable("mineadd.ultimate." + name),
				new CutscenePayload.Caption(10, false), List.of(new Shot(6, 0, closeUp, chest), new Shot(7, 34, pushIn, chest), new Shot(CUT, 0, low, look), new Shot(CUT + 1, 50, wide, look.add(0, -0.6, 0))),
				List.of(new Fade(0, 0x000000, 5, 2, 6), new Fade(finale, flash, 1, 1, 7), new Fade(length - 7, 0x000000, 5, 2, 6))), steps), caster, target);
	}

	/** Sudut di depan tokoh yang tidak terhalang badan sasaran maupun dinding. */
	private Vec3 portrait(Vec3 face) {
		Vec3 best = null;
		for (int angle : new int[] {22, -22, 50, -50, 80, -80, 110, -110}) {
			Vec3 want = face.add(facing.yRot((float) Math.toRadians(angle)).scale(3.6)).add(0, -0.2, 0);
			Vec3 spot = clear(caster, face, want);
			AABB blocker = target.getBoundingBox().inflate(0.9);
			if (blocker.contains(spot) || blocker.clip(face, spot).isPresent()) {
				continue;
			}
			if (spot.distanceToSqr(face) > 3 * 3) {
				return spot;
			}
			best = best == null || spot.distanceToSqr(face) > best.distanceToSqr(face) ? spot : best;
		}
		return best == null ? clear(caster, face, face.add(facing.scale(-3.6)).add(0, 0.8, 0)) : best;
	}

	/** Sudut lebar dari segala arah: yang gambarnya paling sedikit tertutup tiang sepanjang gerak kamera, lalu yang paling jauh. */
	private Vec3 widest(Vec3 body, double near) {
		Vec3 best = body;
		double most = -1;
		for (int angle = 0; angle < 360; angle += 20) {
			Vec3 out = new Vec3(12, 7, 0).yRot((float) Math.toRadians(angle));
			Vec3 wide = body.add(clear(target, body, body.add(out)).subtract(body).scale(near));
			Vec3 low = low(body, wide), side = new Vec3(-out.z, 0, out.x).normalize();
			double score = wide.distanceTo(body) / 2;
			for (int step = 0; step <= 4; step++) {
				Vec3 eye = low.lerp(wide, step / 4.0);
				for (int across = -6; across <= 6; across += 3) {
					score += sees(eye, body.add(side.scale(across))) ? 1 : 0;
				}
			}
			if (score > most) {
				most = score;
				best = wide;
			}
		}
		return best;
	}

	/** Awal gerak sudut lebar: arah yang sama, lebih dekat dan lebih rendah. */
	private Vec3 low(Vec3 body, Vec3 wide) {
		return clear(target, body, body.add(wide.subtract(body).multiply(0.75, 0.25, 0.75)));
	}

	private boolean sees(Vec3 eye, Vec3 at) {
		return level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS;
	}

	/** Tarik kamera ke depan dinding, supaya tidak pernah masuk ke dalam blok. */
	private Vec3 clear(LivingEntity around, Vec3 from, Vec3 wanted) {
		HitResult hit = level.clip(new ClipContext(from, wanted, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, around));
		if (hit.getType() == HitResult.Type.MISS) {
			return wanted;
		}
		double dist = Math.max(0.5, hit.getLocation().distanceTo(from) - 0.6);
		return from.add(wanted.subtract(from).normalize().scale(dist));
	}

	void hit(Vec3 at, double radius, float damage) {
		hit(at, radius, damage, e -> true);
	}

	void hit(Vec3 at, double radius, float damage, Predicate<LivingEntity> only) {
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
				e -> e instanceof Enemy && e.isAlive() && only.test(e))) {
			if (e.position().distanceToSqr(at) <= radius * radius) {
				e.setInvulnerableTime(0); // pukulan ultimate datang rapat, tiap pukulan harus tetap kena
				e.hurtOrSimulate(level.damageSources().indirectMagic(caster, caster), damage);
			}
		}
	}
}
