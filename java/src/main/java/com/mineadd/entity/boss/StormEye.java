package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Mata Badai, penjaga lantai 70: bola mata raksasa di dalam cincin-cincin bermata. Sinarnya lurus, cincinnya dilempar seperti
 * gergaji, dan di fase dua tatapannya melukai siapa pun yang membalasnya. Sesudah menatap, matanya kering dan terbuka.
 * Angka tick mengikuti detik gerakan di java/models/storm_eye.py.
 */
public class StormEye extends HydraBoss {
	private static final int SIGN = 0xFFE440;
	/** Tinggi pusat matanya di atas lantai. */
	private static final double PUPIL = 7;
	private static final int FIRE = 26, FIRE_END = 46;
	private static final double RAY = 28, RAY_WIDTH = 1.1;
	private static final int BOLT = 20, BOLT_END = 68, BOLT_EVERY = 8, BOLT_FALL = 18;
	private static final int THROW = 22, TURN = 40, CATCH = 58;
	private static final double SAW = 15, SAW_RADIUS = 1.9;
	private static final int LEAVE = 14, ARRIVE = 17, BURST = 38;
	private static final double BURST_RADIUS = 6;
	private static final int CALL = 16, OPEN = 48, DRY = 56, DRY_END = 82;
	private static final double SIGHT = 36, STARE = 0.4;
	private static final int SPIN = 24, SPIN_END = 84, LAP = 48;
	private static final double SPIN_REACH = 24, JUMP = 0.7;
	private static final float DRY_WEAKNESS = 1.9f;

	private final Skill blink, gaze;
	private Vec3 spot = Vec3.ZERO;

	public StormEye(EntityType<? extends StormEye> type, Level level) {
		super(type, level, new Move(12, 26, 0, 5, 12), new Voice(SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundEvents.ELDER_GUARDIAN_HURT, SoundEvents.ELDER_GUARDIAN_DEATH, 0.5f));
		skill("beam", 1, 12, 60, 4, 26, this::beam);
		skill("bolts", 1, 14, 84, 0, 30, this::bolts);
		skill("saw", 1, 14, 72, 3, 15, this::saw);
		blink = skill("blink", 1, LEAVE, 56, 6, 40, true, true, this::blink);
		gaze = skill("gaze", 2, 8, 92, 0, 30, true, true, this::gaze);
		skill("sweep", 2, 8, 100, 0, 20, true, true, this::sweep);
	}

	@Override
	protected Element element() {
		return Element.STORM;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.ANVIL_LAND, 1.6f, 0.4f);
			Fx.shock(server, ahead(3), Element.STORM, 4);
			strike(server, attack.max() + 1.5, 0.3, 1, Element.STORM);
		}
	}

	private Vec3 pupil() {
		return position().add(0, PUPIL, 0);
	}

	private void ray(ServerLevel server, Vec3 to, float size, int life) {
		Vec3 way = to.subtract(pupil());
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, pupil(), way.normalize(), SIGN, size, (float) way.length(), life);
	}

	/** Garis lurus yang ditandai lebih dulu, lalu menyala satu detik penuh. */
	private void beam(ServerLevel server, int tick) {
		if (tick == 12) {
			spot = forward();
			aim(server, position(), spot, RAY, RAY_WIDTH, FIRE - 12, SIGN);
			playSound(SoundEvents.BEACON_POWER_SELECT, 3, 0.5f);
		} else if (tick == FIRE) {
			playSound(SoundEvents.WARDEN_SONIC_BOOM, 3, 1.3f);
			Fx.shake(server, position(), 34, 0.6f, 20);
		}
		if (tick >= FIRE && tick < FIRE_END) {
			if (tick % 2 == 0) {
				ray(server, position().add(spot.scale(2.5)), 1, 3);
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, position().add(spot.scale(2.5)).add(0, 0.7, 0), spot, SIGN, 1.4f, (float) RAY, 3);
				Fx.burst(server, position().add(spot.scale(3 + random.nextDouble() * (RAY - 3))).add(0, 0.4, 0), ModParticles.SPARK, 10, 0.8, 0.2);
			}
			for (LivingEntity e : along(position(), spot, RAY, RAY_WIDTH)) {
				if (harmOnce(e, 1.7)) {
					Fx.hit(server, e.getBoundingBox().getCenter(), Element.STORM, 1.3);
				}
			}
		}
	}

	private void bolts(ServerLevel server, int tick) {
		if (tick >= BOLT && tick < BOLT_END - BOLT_FALL + BOLT_EVERY && (tick - BOLT) % BOLT_EVERY == 0) {
			plant(server, targetSpot(8), BOLT_FALL, 2, 0.8, SIGN, at -> {
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.PILLAR, at, SIGN, 0.6f, 14, 6);
				Fx.burst(server, at.add(0, 0.6, 0), ModParticles.SPARK, 20, 0.8, 0.3);
				Fx.sound(server, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 2, 1.1f);
			});
		}
	}

	/** Cincin luarnya melesat ke depan dan pulang lewat jalur yang sama. */
	private void saw(ServerLevel server, int tick) {
		if (tick == 14) {
			spot = forward();
			aim(server, position(), spot, SAW + SAW_RADIUS, SAW_RADIUS, THROW - 14, SIGN);
			playSound(SoundEvents.TRIDENT_RETURN, 3, 0.4f);
		} else if (tick == TURN) {
			struck.clear();
		}
		if (tick >= THROW && tick <= CATCH) {
			double way = tick < TURN ? (double) (tick - THROW) / (TURN - THROW) : (double) (CATCH - tick) / (CATCH - TURN);
			Vec3 at = position().add(spot.scale(SAW * (1 - (1 - way) * (1 - way))));
			Fx.debris(server, at, 8, 0.6);
			Fx.burst(server, at.add(0, 0.4, 0), ModParticles.SPARK, 8, 0.5, 0.3);
			if (tick % 4 == 0) {
				Fx.sound(server, at, SoundEvents.GRINDSTONE_USE, 2, 0.6f);
			}
			for (LivingEntity e : victims(at, SAW_RADIUS)) {
				if (harmOnce(e, 1.2)) {
					push(e, at, 0.6);
				}
			}
		}
	}

	/** Mengecil jadi titik, lalu membuka diri tepat di balik sasaran. */
	private void blink(ServerLevel server, int tick) {
		if (tick == LEAVE) {
			Fx.shock(server, position(), Element.STORM, 4);
			playSound(SoundEvents.ENDERMAN_TELEPORT, 3, 0.6f);
			Vec3 goal = targetSpot(8), way = goal.subtract(position()).multiply(1, 0, 1).normalize();
			relocate(goal.add(way.scale(3)));
			face(goal);
			warn(server, position(), BURST_RADIUS, BURST - LEAVE, SIGN);
		} else if (tick == ARRIVE) {
			playSound(SoundEvents.BEACON_ACTIVATE, 3, 1.6f);
		} else if (tick == BURST) {
			blast(server, position(), BURST_RADIUS, 1.6, 0.5);
			Fx.boom(server, position(), 1.4f);
			Fx.shake(server, position(), 28, 0.7f, 12);
			playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2, 1.2f);
		}
	}

	/** Terpejam dulu, lalu terbuka lebar. Yang membalas tatapannya terluka dan buta; yang memalingkan wajah atau berlindung selamat. */
	private void gaze(ServerLevel server, int tick) {
		if (tick == CALL) {
			for (LivingEntity e : victims(position(), SIGHT)) {
				if (e instanceof ServerPlayer player) {
					player.displayClientMessage(Component.translatable("mineadd.storm_eye.gaze"), true);
				}
			}
		}
		if (tick >= CALL && tick < OPEN && tick % 8 == 0) {
			playSound(SoundEvents.WARDEN_HEARTBEAT, 4, 0.5f + tick * 0.02f);
			Fx.ring(server, pupil(), 9 - (tick - CALL) * 0.2, 30, ModParticles.SPARK);
		} else if (tick == OPEN) {
			playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 4, 0.5f);
			Fx.shock(server, position(), Element.STORM, 14);
			Fx.shake(server, position(), 36, 0.9f, 16);
			for (LivingEntity e : victims(position(), SIGHT)) {
				Vec3 to = pupil().subtract(e.getEyePosition());
				if (e.getLookAngle().dot(to.normalize()) > STARE && hasLineOfSight(e) && harm(e, 2.2)) {
					ray(server, e.getBoundingBox().getCenter(), 0.4f, 8);
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60), this);
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
				}
			}
		}
	}

	/** Sinar rendah yang berputar mengelilingi arena: lompati. */
	private void sweep(ServerLevel server, int tick) {
		if (tick == 8) {
			spot = forward().reverse();
			aim(server, position(), spot, SPIN_REACH, 1, SPIN - 8, SIGN);
			playSound(SoundEvents.BEACON_POWER_SELECT, 3, 0.4f);
		}
		if (tick < SPIN || tick >= SPIN_END) {
			return;
		}
		if ((tick - SPIN) % LAP == 0) {
			struck.clear();
		}
		Vec3 way = spot.yRot((float) (Math.PI * 2 * (tick - SPIN) / LAP));
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, position().add(0, 0.35, 0), way, SIGN, 0.6f, (float) SPIN_REACH, 2);
		if (tick % 6 == 0) {
			playSound(SoundEvents.BEACON_AMBIENT, 3, 1.6f);
		}
		for (LivingEntity e : along(position(), way, SPIN_REACH, 1.2)) {
			if (e.getY() < getY() + JUMP && harmOnce(e, 1.2)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.STORM, 1);
			}
		}
	}

	@Override
	protected boolean guarded() {
		return super.guarded() || during(blink, LEAVE, ARRIVE);
	}

	@Override
	protected float weakness() {
		return during(gaze, DRY, DRY_END) ? DRY_WEAKNESS : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * 2 * i / 8;
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.PILLAR, position().add(Math.cos(a) * 9, 0, Math.sin(a) * 9), SIGN, 0.6f, 16, 10);
		}
		playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 4, 0.7f);
	}

	/** Cincinnya bisa dilempar jauh keluar dari kotaknya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(18, 10, 18);
	}
}
