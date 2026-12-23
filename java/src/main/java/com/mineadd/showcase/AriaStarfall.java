package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.entity.AriaEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ultimate Aria, "Hujan Bintang Arkana": lingkaran sihir raksasa, 7 bintang jatuh, ledakan akhir. */
public final class AriaStarfall {
	public static final int LENGTH = 155;
	private static final int FIRST_STAR = 66;
	private static final int STAR_GAP = 6;
	private static final int FINALE = 120;

	private AriaStarfall() {}

	public static boolean cast(ServerLevel level, LivingEntity caster, LivingEntity target) {
		if (Showcase.isRunning(level) || !caster.isAlive() || !target.isAlive()) {
			return false;
		}
		Vec3 ground = target.position();
		// Hadapkan Aria ke target supaya shot dari depan memperlihatkan wajahnya.
		Vec3 toTarget = ground.subtract(caster.position()).multiply(1, 0, 1);
		Vec3 facing = toTarget.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : toTarget.normalize();
		float yaw = (float) Math.toDegrees(Math.atan2(-facing.x, facing.z));
		caster.setYRot(yaw);
		caster.setYBodyRot(yaw);
		caster.setYHeadRot(yaw);

		return Showcase.start(level, ground, new Showcase.Script(
				camera(level, caster, target, facing), steps(level, caster, ground)));
	}

	private static CutscenePayload camera(ServerLevel level, LivingEntity caster, LivingEntity target, Vec3 facing) {
		Vec3 face = caster.getEyePosition();
		Vec3 right = new Vec3(-facing.z, 0, facing.x);
		Vec3 body = target.getBoundingBox().getCenter();
		Vec3 closeUp = clear(level, caster, face, face.add(facing.scale(3.2)).add(right.scale(1.2)).add(0, -0.3, 0));
		Vec3 pushIn = clear(level, caster, face, face.add(facing.scale(2.2)).add(right.scale(0.6)));
		Vec3 wide = widest(level, target, body);
		Vec3 low = clear(level, target, body, body.add(wide.subtract(body).multiply(0.75, 0.25, 0.75)));
		return new CutscenePayload(LENGTH,
				caster.getDisplayName(),
				Component.translatable("mineadd.ultimate.starfall"),
				List.of(
						new Shot(6, 0, closeUp, face),
						new Shot(7, 28, pushIn, face),
						new Shot(42, 0, low, body),
						new Shot(43, 50, wide, target.position())),
				List.of(
						new Fade(0, 0x000000, 5, 2, 6),
						new Fade(FINALE, 0xFFFFFF, 2, 2, 14),
						new Fade(LENGTH - 7, 0x000000, 5, 2, 6)));
	}

	/** Coba empat sudut ruangan, pakai yang paling lega. */
	private static Vec3 widest(ServerLevel level, LivingEntity target, Vec3 body) {
		Vec3 best = body;
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				Vec3 p = clear(level, target, body, body.add(sx * 10, 7, sz * 8));
				if (p.distanceToSqr(body) > best.distanceToSqr(body)) {
					best = p;
				}
			}
		}
		return best;
	}

	/** Tarik kamera ke depan dinding, supaya tidak pernah masuk ke dalam blok. */
	private static Vec3 clear(ServerLevel level, LivingEntity around, Vec3 from, Vec3 wanted) {
		HitResult hit = level.clip(new ClipContext(from, wanted, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, around));
		if (hit.getType() == HitResult.Type.MISS) {
			return wanted;
		}
		Vec3 dir = wanted.subtract(from).normalize();
		double dist = Math.max(0.5, hit.getLocation().distanceTo(from) - 0.6);
		return from.add(dir.scale(dist));
	}

	private static List<Showcase.Step> steps(ServerLevel level, LivingEntity caster, Vec3 ground) {
		List<Showcase.Step> steps = new ArrayList<>();
		steps.add(new Showcase.Step(0, () -> {
			clearStage(level, caster);
			if (caster instanceof AriaEntity aria) {
				aria.playStarfall();
			}
		}));
		steps.add(new Showcase.Step(6, () -> {
			Fx.sound(level, caster.position(), SoundEvents.BEACON_ACTIVATE, 2, 1);
			Fx.sound(level, caster.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 2, 1);
			ArcaneFxEntity.spawn(level, Kind.CIRCLE, caster.position().add(0, 0.05, 0), 2, 40);
		}));
		for (int t = 8; t < 40; t += 2) {
			steps.add(new Showcase.Step(t, () -> Fx.arcane(level, caster.position().add(0, 0.8, 0), 6, 0.6, 0.06)));
		}
		steps.add(new Showcase.Step(42, () -> {
			ArcaneFxEntity.spawn(level, Kind.CIRCLE, ground.add(0, 0.06, 0), 8, LENGTH - 50);
			Fx.sound(level, ground, SoundEvents.BEACON_ACTIVATE, 2, 0.6f);
			Fx.sound(level, ground, SoundEvents.EVOKER_PREPARE_WOLOLO, 2, 0.7f);
		}));

		RandomSource random = level.getRandom();
		for (int i = 0; i < Balance.STAR_COUNT; i++) {
			double angle = Math.PI * 2 * i / Balance.STAR_COUNT + random.nextDouble() * 0.6;
			double dist = 1.5 + random.nextDouble() * 3;
			Vec3 at = ground.add(Math.cos(angle) * dist, 0, Math.sin(angle) * dist);
			int impact = FIRST_STAR + i * STAR_GAP;
			steps.add(new Showcase.Step(impact - ArcaneFxEntity.STAR_FALL_TICKS,
					() -> ArcaneFxEntity.spawn(level, Kind.STAR, at, 0.9f, ArcaneFxEntity.STAR_FALL_TICKS + 6)));
			steps.add(new Showcase.Step(impact, () -> {
				Fx.arcane(level, at.add(0, 0.5, 0), 40, 0.5, 0.35);
				ArcaneFxEntity.spawn(level, Kind.BLAST, at, 2.2f, 8);
				Fx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.8f + level.getRandom().nextFloat() * 0.4f);
				Fx.sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 0.6f);
				Fx.shake(level, at, 48, 0.3f, 8);
				hit(level, caster, at, Balance.STAR_RADIUS, Balance.STAR_DAMAGE);
			}));
		}

		steps.add(new Showcase.Step(FINALE - ArcaneFxEntity.STAR_FALL_TICKS,
				() -> ArcaneFxEntity.spawn(level, Kind.STAR, ground, 3, ArcaneFxEntity.STAR_FALL_TICKS + 6)));
		steps.add(new Showcase.Step(FINALE, () -> {
			Fx.arcane(level, ground.add(0, 1, 0), 160, 1.5, 0.6);
			ArcaneFxEntity.spawn(level, Kind.BLAST, ground, 7, 16);
			Fx.sound(level, ground, SoundEvents.GENERIC_EXPLODE.value(), 3, 0.5f);
			Fx.sound(level, ground, SoundEvents.LIGHTNING_BOLT_THUNDER, 3, 0.8f);
			Fx.shake(level, ground, 48, 0.8f, 26);
			hit(level, caster, ground, Balance.FINAL_RADIUS, Balance.FINAL_DAMAGE);
		}));
		return steps;
	}

	/** Dorong monster kecil menjauh supaya tidak menutupi Aria di kamera. */
	private static void clearStage(ServerLevel level, LivingEntity caster) {
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(5),
				e -> e instanceof Enemy && !(e instanceof GravewardenEntity))) {
			Vec3 away = e.position().subtract(caster.position()).multiply(1, 0, 1);
			Vec3 push = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
			e.setDeltaMovement(push.scale(1.3).add(0, 0.3, 0));
			e.hurtMarked = true;
		}
	}

	private static void hit(ServerLevel level, LivingEntity caster, Vec3 at, double radius, float damage) {
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
				e -> e instanceof Enemy && e.isAlive())) {
			if (e.position().distanceToSqr(at) <= radius * radius) {
				e.invulnerableTime = 0; // bintang jatuh rapat, tiap bintang harus tetap kena
				e.hurt(level.damageSources().indirectMagic(caster, caster), damage);
			}
		}
	}
}
