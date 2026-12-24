package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Belut Purba, bos lantai 40: berenang menembus batu, menyembul dari bawah kaki, dan menyapu arena dengan air. Di fase dua ia
 * menyengat semua genangan sekaligus, lalu lemas beberapa detik; itulah saat memukulnya.
 * Angka tick mengikuti detik gerakan di java/models/ancient_eel.py.
 */
public class AncientEel extends HydraBoss {
	private static final int SIGN = 0x52E4EF, SPARK = 0xFFF06E;
	private static final int DASH = 20, DASH_END = 28;
	private static final double DASH_SPEED = 1.5, DASH_WIDTH = 2;
	private static final int SWEEP = 22;
	private static final double SWEEP_RADIUS = 6.5;
	private static final int SPEW = 24, SPEW_END = 54;
	private static final double SPEW_LENGTH = 20, SPEW_SPREAD = 55;
	/** Di dalam batu dari UNDER sampai RISE; titik munculnya dikunci di MARK. */
	private static final int UNDER = 14, MARK = 36, RISE = 58;
	private static final double RISE_RADIUS = 3.8;
	private static final int SLAM = 20, SLAM_GAP = 12, SLAMS = 3;
	private static final double WAVE_SPEED = 0.7, WAVE_REACH = 19;
	private static final int ZAP = 46, LIMP = 56, AWAKE = 104, PUDDLES = 7;
	private static final double PUDDLE_RADIUS = 3;
	private static final float LIMP_WEAKNESS = 2;

	private final BlockState crest = ModBlocks.TIDE_GLOW.defaultBlockState(), rock = ModBlocks.TIDE_ROCK.defaultBlockState();
	private final Skill dive, shock;
	private final List<Vec3> puddles = new ArrayList<>();
	private final List<Set<LivingEntity>> struck = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());
	private Vec3 spot = Vec3.ZERO;

	public AncientEel(EntityType<? extends AncientEel> type, Level level) {
		super(type, level, new Move(12, 26, 0, 3.6, 14), new Voice(SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, SoundEvents.ELDER_GUARDIAN_HURT_LAND, SoundEvents.ELDER_GUARDIAN_DEATH_LAND, 0.55f));
		skill("lunge", 1, 8, 48, 4, 13, this::lunge);
		skill("sweep", 1, 5, 42, 0, 4, this::sweep);
		skill("jet", 1, 10, 66, 4, 18, true, true, this::jet);
		dive = skill("dive", 1, MARK, 84, 5, 34, this::dive);
		skill("wave", 2, 12, 78, 0, 20, true, true, this::wave);
		shock = skill("shock", 2, 10, 112, 0, 30, true, true, this::shock);
	}

	@Override
	protected Element element() {
		return Element.FROST;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, 0.6f);
			Fx.hit(server, ahead(3.4).add(0, 1.2, 0), Element.STEEL, 1);
			strike(server, attack.max() + 1.2, 0.4, 1, Element.STEEL);
		}
	}

	private void lunge(ServerLevel server, int tick) {
		if (tick == 8) {
			clear();
			spot = forward();
			for (double d = 3; d < (DASH_END - DASH) * DASH_SPEED + 3; d += 3) {
				warn(server, position().add(spot.scale(d)), DASH_WIDTH, DASH - 8 + (int) (d / DASH_SPEED), SIGN);
			}
			playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, 3, 0.7f);
		} else if (tick >= DASH && tick < DASH_END) {
			setDeltaMovement(spot.x * DASH_SPEED, -0.3, spot.z * DASH_SPEED);
			Vec3 mouth = position().add(spot.scale(2.6));
			Fx.burst(server, mouth.add(0, 1, 0), ModParticles.FLAKE, 6, 0.6, 0.1);
			if (tick == DASH) {
				playSound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 0.6f);
			}
			for (LivingEntity e : victims(mouth, DASH_WIDTH)) {
				if (struck.get(0).add(e) && harm(e, 1.6)) {
					Fx.hit(server, e.getBoundingBox().getCenter(), Element.STEEL, 1.2);
					push(e, position(), 1);
				}
			}
		} else if (tick == DASH_END) {
			setDeltaMovement(Vec3.ZERO);
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, 0.5f);
		}
	}

	private void sweep(ServerLevel server, int tick) {
		if (tick == 5) {
			warn(server, position(), SWEEP_RADIUS, SWEEP - 5, SIGN);
			playSound(SoundEvents.ELDER_GUARDIAN_FLOP, 3, 0.6f);
		} else if (tick == SWEEP) {
			Fx.ring(server, position().add(0, 0.8, 0), SWEEP_RADIUS - 1, 40, ModParticles.FLAKE);
			Fx.shock(server, position(), element(), SWEEP_RADIUS);
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.4f);
			for (LivingEntity e : victims(position(), SWEEP_RADIUS)) {
				if (harm(e, 1.3)) {
					push(e, position(), 1.6);
				}
			}
		}
	}

	/** Semburan setinggi lutut dari kanan ke kiri: lompati, atau lari searah semburannya. */
	private void jet(ServerLevel server, int tick) {
		if (tick == 10) {
			clear();
			spot = forward();
			for (int i = -2; i <= 2; i++) {
				warn(server, position().add(aim(i * SPEW_SPREAD / 2).scale(8)), 1.6, SPEW - 10 + (i + 2) * 7, SIGN);
			}
			playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, 3, 0.5f);
		}
		if (tick < SPEW || tick > SPEW_END) {
			return;
		}
		double angle = -SPEW_SPREAD + 2 * SPEW_SPREAD * (tick - SPEW) / (SPEW_END - SPEW);
		Vec3 way = aim(angle), from = position().add(way.scale(2)).add(0, 0.8, 0);
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, from, way, SIGN, 0.45f, (float) SPEW_LENGTH, 3);
		Fx.burst(server, from.add(way.scale(4 + random.nextDouble() * 14)), ModParticles.FLAKE, 4, 0.4, 0.08);
		if (tick % 4 == 0) {
			playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.7f);
		}
		for (LivingEntity e : victims(position(), SPEW_LENGTH)) {
			Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
			double along = to.dot(way);
			if (along > 0 && e.getY() < getY() + 1 && to.subtract(way.scale(along)).length() < 0.8 + e.getBbWidth() / 2 && struck.get(0).add(e) && harm(e, 1.4)) {
				push(e, position(), 1.4);
			}
		}
	}

	/** Arah di sekitar spot; positif = ke kiri badannya. */
	private Vec3 aim(double degrees) {
		return spot.yRot((float) Math.toRadians(degrees));
	}

	private void dive(ServerLevel server, int tick) {
		if (tick == UNDER) {
			Fx.debris(server, position(), 60, 1.6);
			Fx.boom(server, position(), 1);
			playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, 0.5f);
		} else if (tick > UNDER && tick < MARK && tick % 3 == 0) {
			// Tanah yang bergerak memperlihatkan ia sedang ke mana
			Vec3 at = position().lerp(targetSpot(6), (tick - UNDER) / (double) (MARK - UNDER));
			Fx.debris(server, at, 12, 0.7);
			stab(server, at, 0.4f, 0.8f, rock, crest);
			Fx.sound(server, at, SoundEvents.DEEPSLATE_BREAK, 1.4f, 0.5f);
		} else if (tick == MARK) {
			spot = targetSpot(6);
			warn(server, spot, RISE_RADIUS, RISE - MARK, SIGN);
			setPos(spot);
		} else if (tick == RISE) {
			blast(server, spot, RISE_RADIUS, 1.9, 0.9);
			Fx.boom(server, spot, 2);
			Fx.shake(server, spot, 26, 0.6f, 12);
			thorns(server, spot, RISE_RADIUS * 0.8, 12, 0.4f, 2, rock, crest);
		}
	}

	/** Tiap hantaman ekor mengirim satu gelombang rendah. Lompat tepat saat ia sampai. */
	private void wave(ServerLevel server, int tick) {
		if (tick == 8) {
			clear();
			warn(server, position(), 5, SLAM - 8, SIGN);
		}
		for (int i = 0; i < SLAMS; i++) {
			int age = tick - SLAM - i * SLAM_GAP;
			double r = 2 + age * WAVE_SPEED;
			if (age < 0 || r > WAVE_REACH) {
				continue;
			}
			if (age == 0) {
				Fx.boom(server, position(), 1);
				Fx.shake(server, position(), 24, 0.4f, 8);
				playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, 0.4f);
			}
			if (age % 3 == 0) {
				int count = (int) (r * 2.6);
				for (int k = 0; k < count; k++) {
					double a = Math.PI * 2 * (k + (age % 2) * 0.5) / count;
					SkillFxEntity.thorn(server, crest, position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 0.4f, 0.9f, 7);
				}
			}
			for (LivingEntity e : victims(position(), r + 1)) {
				double d = e.position().subtract(position()).horizontalDistance();
				if (Math.abs(d - r) < 0.8 && e.getY() < getY() + 0.6 && struck.get(i).add(e) && harm(e, 0.9)) {
					push(e, position(), 0.8);
				}
			}
		}
	}

	/** Genangan disebar dulu, lalu semuanya disengat sekaligus. Tenaganya habis sesudah itu. */
	private void shock(ServerLevel server, int tick) {
		if (tick == 10) {
			puddles.clear();
			Vec3 center = targetSpot(6);
			for (int i = 0; i < PUDDLES; i++) {
				double a = Math.PI * 2 * i / (PUDDLES - 1) + random.nextDouble() * 0.5, d = i == 0 ? 0 : 7 + random.nextDouble() * 3;
				Vec3 at = center.add(Math.cos(a) * d, 0, Math.sin(a) * d);
				puddles.add(at);
				warn(server, at, PUDDLE_RADIUS, ZAP - 10, SIGN);
				Fx.burst(server, at.add(0, 0.3, 0), ModParticles.FLAKE, 16, 1, 0.05);
			}
			playSound(SoundEvents.PLAYER_SPLASH, 2, 0.6f);
		} else if (tick > 14 && tick < ZAP && tick % 5 == 0) {
			Fx.burst(server, position().add(0, 2, 0), ModParticles.SPARK, 10, 1.4, 0.1);
			playSound(SoundEvents.BEACON_AMBIENT, 2, 0.8f + tick * 0.02f);
		} else if (tick == ZAP) {
			Fx.sound(server, position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 3, 1.2f);
			Fx.shake(server, position(), 40, 0.6f, 14);
			clear();
			for (Vec3 at : puddles) {
				Fx.shock(server, at, Element.STORM, PUDDLE_RADIUS);
				Vec3 to = at.subtract(position());
				if (to.length() > 1) {
					SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, position().add(0, 1.4, 0), to.normalize(), SPARK, 0.14f, (float) to.length(), 8);
				}
				for (LivingEntity e : victims(at, PUDDLE_RADIUS)) {
					if (struck.get(0).add(e) && harm(e, 2)) {
						Fx.hit(server, e.getBoundingBox().getCenter(), Element.STORM, 1.4);
					}
				}
			}
		}
	}

	private void clear() {
		struck.forEach(Set::clear);
	}

	/** Seluruh badannya ada di dalam batu. */
	private boolean away() {
		return skill() == dive && actTick() > UNDER && actTick() < RISE;
	}

	@Override
	protected boolean guarded() {
		return super.guarded() || away();
	}

	@Override
	protected float weakness() {
		return skill() == shock && actTick() >= LIMP && actTick() < AWAKE ? LIMP_WEAKNESS : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 10; r += 3) {
			thorns(server, position(), r, r * 3, 0.4f, 2, crest, rock);
		}
	}

	/** Badannya jauh lebih panjang dari kotaknya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(10);
	}
}
