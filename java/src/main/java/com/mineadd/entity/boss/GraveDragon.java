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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Naga Kubur, penjaga lantai 99: rangka naga yang bangkit dari kuburannya sendiri. Ia menyembur, terbang lalu jatuh menimpa
 * sasaran, dan di fase dua memanggil hujan tulang serta gelombang rusuk dari lantai.
 * Angka tick mengikuti detik gerakan di java/models/grave_dragon.py.
 */
public class GraveDragon extends HydraBoss {
	private static final int SIGN = 0xFF3420;
	private static final int BREATHE = 24, BREATHE_END = 48, FESTER = 16;
	private static final double BREATH_NEAR = 4, BREATH_FAR = 24;
	/** Di udara dari ALOFT sampai CRASH; tempat jatuhnya dikunci di MARK. */
	private static final int ALOFT = 16, MARK = 22, CRASH = 44, STUCK_END = 60;
	private static final double CRASH_RADIUS = 4;
	private static final int TAIL = 22;
	private static final double TAIL_RADIUS = 8.5;
	private static final int GUST = 24;
	private static final double GUST_LENGTH = 22, GUST_WIDTH = 1.4, GUST_SPREAD = 26;
	private static final int RAIN = 20, RAIN_END = 80, FALL = 22;
	private static final int POUND = 24;
	private static final double GRAVE_SPEED = 0.55, GRAVE_REACH = 20, GRAVE_GAP = 0.42;
	private static final float STUCK_WEAKNESS = 1.6f;

	/** Tempat yang akan meledak pada tick itu. */
	private record Burst(Vec3 at, int tick, double radius, double factor) {}

	private final BlockState bone = Blocks.BONE_BLOCK.defaultBlockState(), rock = ModBlocks.HYDRA_ROCK.defaultBlockState();
	private final Skill crash;
	private final List<Burst> bursts = new ArrayList<>();
	private final Set<LivingEntity> struck = new HashSet<>();
	private final double[] gaps = new double[2];
	private Vec3 spot = Vec3.ZERO;

	public GraveDragon(EntityType<? extends GraveDragon> type, Level level) {
		super(type, level, new Move(12, 26, 0, 6, 12), new Voice(SoundEvents.ENDER_DRAGON_AMBIENT, SoundEvents.WITHER_SKELETON_HURT, SoundEvents.ENDER_DRAGON_DEATH, 0.5f));
		skill("breath", 1, 8, 64, 5, 22, this::breath);
		crash = skill("crash", 1, MARK, 72, 6, 48, this::crash);
		skill("tail", 1, 5, 42, 0, 7, this::tail);
		skill("gust", 1, 8, 44, 5, 20, this::gust);
		skill("rain", 2, 8, 100, 0, 30, true, true, this::rain);
		skill("graves", 2, 8, 68, 0, 20, true, true, this::graves);
	}

	@Override
	protected Element element() {
		return Element.FIRE;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3, 0.4f);
			Fx.hit(server, ahead(6).add(0, 1.2, 0), Element.STONE, 1.4);
			strike(server, attack.max() + 2, 0.7, 1, Element.STONE);
		}
	}

	/** Api kubur merambat dari dekat ke jauh; jejaknya meledak sesaat kemudian. */
	private void breath(ServerLevel server, int tick) {
		if (tick == 8) {
			clear();
			spot = forward();
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, position().add(0, 0.15, 0), spot, SIGN, 0.2f, (float) BREATH_FAR, BREATHE - 8);
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.4f);
		}
		if (tick >= BREATHE && tick <= BREATHE_END) {
			double d = BREATH_NEAR + (BREATH_FAR - BREATH_NEAR) * (tick - BREATHE) / (BREATHE_END - BREATHE);
			Vec3 at = position().add(spot.scale(d)), mouth = position().add(spot.scale(5)).add(0, 6, 0), way = at.subtract(mouth);
			if (tick % 2 == 0) {
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, mouth, way.normalize(), SIGN, 0.7f, (float) way.length(), 3);
				Fx.burst(server, at.add(0, 0.4, 0), ModParticles.EMBER, 10, 0.7, 0.1);
			}
			if (tick % 5 == 0) {
				Fx.sound(server, at, SoundEvents.BLAZE_SHOOT, 1.6f, 0.5f);
			}
			if (tick % 3 == 0) {
				plant(server, at, tick, tick + FESTER, 2, 0.9);
			}
			for (LivingEntity e : victims(at, 1.6)) {
				if (!struck.contains(e) && harm(e, 1.4)) {
					struck.add(e);
					e.igniteForSeconds(4);
				}
			}
		}
		burst(server, tick);
	}

	/** Terbang sampai hilang dari pandangan, lalu jatuh di tempat yang ditandai. */
	private void crash(ServerLevel server, int tick) {
		if (tick == 12) {
			Fx.debris(server, position(), 60, 2.4);
			Fx.shock(server, position(), Element.STONE, 6);
			playSound(SoundEvents.ENDER_DRAGON_FLAP, 4, 0.5f);
		} else if (tick == MARK) {
			spot = targetSpot(10);
			if (level().noCollision(this, getBoundingBox().move(spot.subtract(position())).deflate(0.6))) {
				setPos(spot);
			}
			spot = position();
			warn(server, spot, CRASH_RADIUS, CRASH - MARK, SIGN);
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 4, 0.6f);
		} else if (tick > ALOFT && tick < CRASH && tick % 6 == 0) {
			Fx.sound(server, spot, SoundEvents.ENDER_DRAGON_FLAP, 3, 0.6f);
		} else if (tick == CRASH) {
			blast(server, spot, CRASH_RADIUS, 2, 0.9);
			Fx.boom(server, spot, 2);
			Fx.shake(server, spot, 40, 0.9f, 18);
			thorns(server, spot, CRASH_RADIUS, 16, 0.5f, 2.6f, rock, bone);
		}
	}

	private void tail(ServerLevel server, int tick) {
		if (tick == 5) {
			warn(server, position(), TAIL_RADIUS, TAIL - 5, SIGN);
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 0.8f);
		} else if (tick == TAIL) {
			Fx.ring(server, position().add(0, 1, 0), TAIL_RADIUS - 1, 44, ModParticles.EMBER);
			Fx.shock(server, position(), Element.STONE, TAIL_RADIUS);
			Fx.shake(server, position(), 26, 0.4f, 8);
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.3f);
			for (LivingEntity e : victims(position(), TAIL_RADIUS)) {
				if (harm(e, 1.4)) {
					push(e, position(), 2);
				}
			}
		}
	}

	/** Tiga bilah angin; celah di antaranya cukup untuk satu orang. */
	private void gust(ServerLevel server, int tick) {
		if (tick == 8) {
			clear();
			spot = forward();
			for (int i = -1; i <= 1; i++) {
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, position().add(0, 0.15, 0), blade(i), SIGN, 0.2f, (float) GUST_LENGTH, GUST - 8);
				for (double d = 4; d < GUST_LENGTH; d += 4) {
					warn(server, position().add(blade(i).scale(d)), GUST_WIDTH, GUST - 8, SIGN);
				}
			}
			playSound(SoundEvents.ENDER_DRAGON_FLAP, 4, 0.4f);
		} else if (tick == GUST) {
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 4, 0.2f);
			Fx.shake(server, position(), 30, 0.5f, 10);
			for (int i = -1; i <= 1; i++) {
				Vec3 way = blade(i);
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, position().add(0, 1, 0), way, 0xDED2B4, 0.8f, (float) GUST_LENGTH, 6);
				for (double d = 3; d < GUST_LENGTH; d += 3) {
					Fx.debris(server, position().add(way.scale(d)), 10, 0.8);
				}
				for (LivingEntity e : along(position(), way, GUST_LENGTH, GUST_WIDTH)) {
					if (struck.add(e) && harm(e, 1.5)) {
						push(e, position(), 2.4);
					}
				}
			}
		}
	}

	private Vec3 blade(int i) {
		return spot.yRot((float) Math.toRadians(i * GUST_SPREAD));
	}

	/** Tulang berjatuhan di sekeliling sasaran, dan setiap beberapa saat satu lagi tepat di atasnya. */
	private void rain(ServerLevel server, int tick) {
		if (tick == 8) {
			clear();
		}
		if (tick >= RAIN && tick < RAIN_END) {
			if ((tick - RAIN) % 12 == 0) {
				plant(server, targetSpot(8), tick, tick + FALL, 2.6, 0.6);
			}
			if (tick % 3 == 0) {
				double a = random.nextDouble() * Math.PI * 2, d = 4 + random.nextDouble() * 9;
				plant(server, targetSpot(8).add(Math.cos(a) * d, 0, Math.sin(a) * d), tick, tick + FALL, 2, 0.6);
			}
			if (tick % 10 == 0) {
				playSound(SoundEvents.WITHER_SKELETON_AMBIENT, 3, 0.4f);
			}
		}
		burst(server, tick);
	}

	/** Dua gelombang rusuk merambat keluar. Tiap gelombang punya satu celah; sisanya harus dilompati. */
	private void graves(ServerLevel server, int tick) {
		if (tick == 8) {
			clear();
			warn(server, position(), 6, POUND - 8, SIGN);
			Vec3 way = targetSpot(8).subtract(position());
			double toward = Math.atan2(way.z, way.x);
			gaps[0] = toward + 0.7 + random.nextDouble() * 0.5;
			gaps[1] = toward - 0.7 - random.nextDouble() * 0.5;
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 3, 0.4f);
		} else if (tick == POUND) {
			Fx.boom(server, position(), 2);
			Fx.shake(server, position(), 40, 0.8f, 16);
			playSound(SoundEvents.WARDEN_DIG, 4, 0.5f);
		}
		for (int wave = 0; wave < 2; wave++) {
			int age = tick - POUND - wave * 12;
			double r = 3 + age * GRAVE_SPEED * 1.4;
			if (age == 0) {
				struck.clear();
			}
			if (age < 0 || r > GRAVE_REACH) {
				continue;
			}
			if (age % 3 == 0) {
				int count = (int) (r * 2);
				for (int k = 0; k < count; k++) {
					double a = Math.PI * 2 * k / count;
					if (away(a, gaps[wave]) > GRAVE_GAP) {
						SkillFxEntity.thorn(server, k % 4 == 0 ? rock : bone, position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 0.4f, 1.4f, 9);
					}
				}
				Fx.sound(server, position(), SoundEvents.BONE_BLOCK_BREAK, 3, 0.5f);
			}
			for (LivingEntity e : victims(position(), r + 1)) {
				Vec3 to = e.position().subtract(position());
				if (Math.abs(to.horizontalDistance() - r) < 0.9 && e.getY() < getY() + 0.8 && away(Math.atan2(to.z, to.x), gaps[wave]) > GRAVE_GAP && struck.add(e) && harm(e, 1.3)) {
					push(e, position(), 0.8);
				}
			}
		}
	}

	private static double away(double a, double b) {
		return Math.abs(Math.atan2(Math.sin(a - b), Math.cos(a - b)));
	}

	private void plant(ServerLevel server, Vec3 at, int now, int tick, double radius, double factor) {
		bursts.add(new Burst(at, tick, radius, factor));
		warn(server, at, radius, tick - now, SIGN);
	}

	private void burst(ServerLevel server, int tick) {
		for (Burst b : bursts) {
			if (b.tick == tick) {
				blast(server, b.at, b.radius, b.factor, 0.3);
				SkillFxEntity.thorn(server, bone, b.at, 0.7f, 3 + random.nextFloat() * 1.5f, 14);
				Fx.burst(server, b.at.add(0, 0.5, 0), ModParticles.EMBER, 14, 0.8, 0.1);
			}
		}
	}

	private void clear() {
		bursts.clear();
		struck.clear();
	}

	private boolean aloft() {
		return skill() == crash && actTick() >= ALOFT && actTick() < CRASH;
	}

	@Override
	protected boolean guarded() {
		return super.guarded() || aloft();
	}

	/** Sesudah jatuh, tulangnya butuh waktu untuk menyatu lagi. */
	@Override
	protected float weakness() {
		return skill() == crash && actTick() > CRASH && actTick() < STUCK_END ? STUCK_WEAKNESS : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 5; r <= 13; r += 4) {
			thorns(server, position(), r, r * 3, 0.5f, 3, bone, rock);
		}
	}

	/** Sayap dan lompatannya jauh melebihi kotaknya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(16, 40, 16);
	}
}
