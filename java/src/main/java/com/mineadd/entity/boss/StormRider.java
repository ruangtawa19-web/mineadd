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
 * Penunggang Badai, bos lantai 70: penunggang bertombak fulgurit di atas pterosaurus. Petirnya selalu menandai tempat jatuhnya,
 * jadi yang terus bergerak selamat; badai besarnya menghabiskan tenaga tunggangannya sendiri.
 * Angka tick mengikuti detik gerakan di java/models/storm_rider.py.
 */
public class StormRider extends HydraBoss {
	private static final int SIGN = 0xFFF06E;
	private static final int[] STABS = {16, 24, 32};
	private static final double STAB_LENGTH = 9, STAB_WIDTH = 0.9, STAB_SPREAD = 20;
	private static final int CLAP = 22;
	private static final double GALE = 13, GALE_COS = 0.8;
	private static final int LEAP = 20, LAND = 34, CHASERS = 3;
	private static final int TAKEOFF = 14, AIM = 24, PASS = 44, PASS_END = 64, DOWN = 76;
	private static final double PASS_SPEED = 1.3, BOMB_RADIUS = 2.4;
	private static final int THROW = 16, PULSE = 36, PULSE_GAP = 12, PULSES = 3, BURST = 72;
	private static final double CAGE = 7;
	private static final int STORM = 20, STORM_END = 104, TIRED = 112, RESTED = 148;
	private static final float TIRED_WEAKNESS = 2;

	/** Petir yang tempatnya sudah ditandai dan jatuh pada tick itu. */
	private record Bolt(Vec3 at, int tick, double radius, double factor) {}

	private final BlockState glass = ModBlocks.STORM_ROCK.defaultBlockState(), charge = ModBlocks.STORM_GLOW.defaultBlockState();
	private final Skill strafe, tempest;
	private final List<Bolt> bolts = new ArrayList<>();
	private final List<Vec3> rods = new ArrayList<>();
	private final Set<LivingEntity> struck = new HashSet<>();
	private Vec3 spot = Vec3.ZERO, from = Vec3.ZERO;

	public StormRider(EntityType<? extends StormRider> type, Level level) {
		super(type, level, new Move(12, 24, 0, 4.4, 12), new Voice(SoundEvents.PHANTOM_AMBIENT, SoundEvents.PHANTOM_HURT, SoundEvents.PHANTOM_DEATH, 0.4f));
		skill("skewer", 1, 2, 46, 0, 8, this::skewer);
		skill("gale", 1, 6, 44, 0, 12, true, true, this::gale);
		skill("vault", 1, 4, 56, 0, 9, this::vault);
		strafe = skill("strafe", 1, AIM, 92, 5, 26, this::strafe);
		skill("rods", 2, 8, 88, 0, 24, true, true, this::rods);
		tempest = skill("tempest", 2, 8, 160, 0, 28, true, true, this::tempest);
	}

	@Override
	protected Element element() {
		return Element.STORM;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.PHANTOM_BITE, 2, 0.5f);
			Fx.hit(server, ahead(4).add(0, 1.2, 0), Element.STEEL, 1);
			strike(server, attack.max() + 1, 0.5, 1, Element.STEEL);
		}
	}

	/** Tiga tusukan berturut-turut: kanan, tengah, kiri. */
	private void skewer(ServerLevel server, int tick) {
		if (tick == 2) {
			spot = forward();
			from = position();
			for (int i = 0; i < STABS.length; i++) {
				beam(server, from.add(0, 0.15, 0), stabWay(i), 0.12f, STAB_LENGTH, STABS[i] - 2);
			}
			playSound(SoundEvents.TRIDENT_RETURN, 2, 0.6f);
		}
		for (int i = 0; i < STABS.length; i++) {
			if (tick != STABS[i]) {
				continue;
			}
			Vec3 way = stabWay(i);
			beam(server, from.add(0, 1.6, 0), way, 0.35f, STAB_LENGTH, 5);
			Fx.burst(server, from.add(way.scale(STAB_LENGTH)).add(0, 1.2, 0), ModParticles.SPARK, 14, 0.4, 0.15);
			playSound(SoundEvents.TRIDENT_THROW.value(), 2, 0.7f + i * 0.15f);
			pierce(server, from, way, STAB_LENGTH, STAB_WIDTH, 1.2);
		}
	}

	private Vec3 stabWay(int i) {
		return spot.yRot((float) Math.toRadians((i - 1) * STAB_SPREAD));
	}

	private void pierce(ServerLevel server, Vec3 from, Vec3 way, double length, double width, double factor) {
		for (LivingEntity e : along(from, way, length, width)) {
			if (harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.STORM, 1.1);
			}
		}
	}

	private static void beam(ServerLevel server, Vec3 from, Vec3 way, float width, double length, int ticks) {
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, from, way, SIGN, width, (float) length, ticks);
	}

	/** Satu kepakan ke depan yang melempar jauh. Aman di belakang dan di sampingnya. */
	private void gale(ServerLevel server, int tick) {
		if (tick == 6) {
			spot = forward();
			for (double d = 3; d < GALE; d += 3) {
				warn(server, position().add(spot.scale(d)), d * 0.7, CLAP - 6, SIGN);
			}
			playSound(SoundEvents.PHANTOM_FLAP, 3, 0.4f);
		} else if (tick == CLAP) {
			playSound(SoundEvents.ENDER_DRAGON_FLAP, 3, 0.5f);
			playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 3, 0.5f);
			Fx.shake(server, position(), 24, 0.5f, 10);
			for (LivingEntity e : victims(position(), GALE)) {
				Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
				if (to.normalize().dot(spot) > GALE_COS && harm(e, 1.1)) {
					push(e, position(), 2.6);
				}
			}
		}
		if (tick >= CLAP && tick < CLAP + 8) {
			double d = 2 + (tick - CLAP) * 1.5;
			for (int i = -2; i <= 2; i++) {
				Vec3 at = position().add(spot.yRot((float) Math.toRadians(i * 16)).scale(d));
				Fx.debris(server, at, 5, 0.5);
				Fx.burst(server, at.add(0, 1.2, 0), ModParticles.FLAKE, 4, 0.6, 0.2);
			}
		}
	}

	/** Melompat mundur sambil meninggalkan petir di tempatnya, lalu tiga petir mengejar sasaran. */
	private void vault(ServerLevel server, int tick) {
		if (tick == 4) {
			bolts.clear();
			spot = forward();
			mark(server, position().add(spot.scale(2)), tick, LEAP, 4, 1.6);
			playSound(SoundEvents.PHANTOM_SWOOP, 2, 0.5f);
		}
		if (tick >= LEAP && tick < LAND) {
			setDeltaMovement(-spot.x * 0.7, tick < LEAP + 5 ? 0.45 : getDeltaMovement().y, -spot.z * 0.7);
		} else if (tick == LAND) {
			setDeltaMovement(Vec3.ZERO);
			Fx.debris(server, position(), 40, 1.4);
			Fx.shake(server, position(), 20, 0.4f, 8);
		}
		if (tick >= LEAP + 4 && (tick - LEAP - 4) % 7 == 0 && (tick - LEAP - 4) / 7 < CHASERS) {
			mark(server, targetSpot(8), tick, tick + 14, 1.8, 0.9);
		}
		fall(server, tick);
	}

	/** Terbang melintasi sasaran; petir jatuh di bawah lintasannya. */
	private void strafe(ServerLevel server, int tick) {
		if (tick == TAKEOFF) {
			bolts.clear();
			Fx.debris(server, position(), 60, 1.8);
			Fx.shock(server, position(), Element.WIND, 5);
			playSound(SoundEvents.ENDER_DRAGON_FLAP, 3, 0.6f);
		} else if (tick == AIM) {
			spot = forward();
			for (int t = 2; t <= PASS_END - PASS; t += 2) {
				mark(server, position().add(spot.scale(t * PASS_SPEED)), tick, PASS + t, BOMB_RADIUS, 1.5);
			}
			playSound(SoundEvents.PHANTOM_SWOOP, 4, 0.4f);
		} else if (tick >= PASS && tick < PASS_END) {
			setDeltaMovement(spot.x * PASS_SPEED, -0.2, spot.z * PASS_SPEED);
			if (tick % 6 == 0) {
				playSound(SoundEvents.ENDER_DRAGON_FLAP, 2, 0.8f);
			}
		} else if (tick == PASS_END) {
			setDeltaMovement(Vec3.ZERO);
		} else if (tick == DOWN + 2) {
			Fx.debris(server, position(), 60, 1.8);
			Fx.shake(server, position(), 24, 0.5f, 10);
			playSound(SoundEvents.PLAYER_BIG_FALL, 3, 0.5f);
		}
		fall(server, tick);
	}

	/** Empat pasak fulgurit mengurung sasaran. Pagarnya menyengat tiap denyut; keluar di antaranya sebelum isinya meledak. */
	private void rods(ServerLevel server, int tick) {
		if (tick == 8) {
			rods.clear();
			Vec3 center = targetSpot(8);
			spot = center;
			double turn = random.nextDouble() * Math.PI;
			for (int i = 0; i < 4; i++) {
				rods.add(center.add(new Vec3(CAGE, 0, 0).yRot((float) (turn + Math.PI / 2 * i))));
			}
			rods.forEach(at -> warn(server, at, 1.4, THROW - 8, SIGN));
		} else if (tick == THROW) {
			for (Vec3 at : rods) {
				SkillFxEntity.thorn(server, glass, at, 0.5f, 3.4f, BURST - THROW + 2);
				SkillFxEntity.thorn(server, charge, at, 0.3f, 4.2f, BURST - THROW + 2);
				Fx.debris(server, at, 20, 0.5);
				Fx.sound(server, at, SoundEvents.TRIDENT_HIT_GROUND, 2, 0.6f);
			}
			warn(server, spot, CAGE * 0.8, BURST - THROW, SIGN);
		}
		if (tick > THROW && tick < BURST && tick % 4 == 0) {
			fence(server, 0.08f, 4);
		}
		int beat = tick - PULSE;
		if (beat >= 0 && beat % PULSE_GAP == 0 && beat / PULSE_GAP < PULSES) {
			struck.clear();
			fence(server, 0.4f, 6);
			Fx.sound(server, spot, SoundEvents.TRIDENT_THUNDER.value(), 1.4f, 1.2f + beat * 0.01f);
			for (int i = 0; i < rods.size(); i++) {
				Vec3 a = rods.get(i), way = rods.get((i + 1) % rods.size()).subtract(a);
				for (LivingEntity e : along(a, way.normalize(), way.length(), 0.6)) {
					if (struck.add(e)) {
						harm(e, 1);
					}
				}
			}
		} else if (tick == BURST) {
			lightning(server, spot);
			Fx.shake(server, spot, 36, 0.7f, 14);
			blast(server, spot, CAGE * 0.8, 2.2, 0.7);
		}
	}

	/** Pagar petir di antara keempat pasak. */
	private void fence(ServerLevel server, float width, int ticks) {
		for (int i = 0; i < rods.size(); i++) {
			Vec3 a = rods.get(i), way = rods.get((i + 1) % rods.size()).subtract(a);
			beam(server, a.add(0, 0.6 + random.nextDouble() * 1.4, 0), way.normalize(), width, way.length(), ticks);
		}
	}

	/** Badai lima detik: satu petir selalu mengejar sasaran, sisanya acak. Sesudahnya tunggangannya ambruk. */
	private void tempest(ServerLevel server, int tick) {
		if (tick == 8) {
			bolts.clear();
			playSound(SoundEvents.PHANTOM_SWOOP, 4, 0.3f);
		} else if (tick >= STORM && tick <= STORM_END - 14 && (tick - STORM) % 12 == 0) {
			Vec3 center = targetSpot(8);
			mark(server, center, tick, tick + 14, 2, 0.7);
			for (int i = 0; i < 3; i++) {
				double a = random.nextDouble() * Math.PI * 2, d = 5 + random.nextDouble() * 6;
				mark(server, center.add(Math.cos(a) * d, 0, Math.sin(a) * d), tick, tick + 18, 2, 0.7);
			}
			playSound(SoundEvents.ENDER_DRAGON_FLAP, 2, 0.6f);
		} else if (tick == TIRED) {
			Fx.debris(server, position(), 70, 2);
			Fx.shake(server, position(), 24, 0.5f, 10);
			playSound(SoundEvents.PHANTOM_HURT, 3, 0.3f);
		} else if (tick > TIRED && tick < RESTED && tick % 8 == 0) {
			Fx.burst(server, position().add(0, 2, 0), ModParticles.SPARK, 6, 1, 0.05);
		}
		fall(server, tick);
	}

	private void mark(ServerLevel server, Vec3 at, int now, int tick, double radius, double factor) {
		bolts.add(new Bolt(at, tick, radius, factor));
		warn(server, at, radius, tick - now, SIGN);
	}

	private void fall(ServerLevel server, int tick) {
		for (Bolt b : bolts) {
			if (b.tick == tick) {
				lightning(server, b.at);
				blast(server, b.at, b.radius, b.factor, 0.2);
			}
		}
	}

	/** Petir patah-patah dari atas ke titik ini; hiasan saja. */
	private void lightning(ServerLevel server, Vec3 at) {
		Vec3 low = at;
		for (int i = 0; i < 4; i++) {
			Vec3 high = at.add(random.nextDouble() * 3 - 1.5, 4.5 * (i + 1), random.nextDouble() * 3 - 1.5);
			Vec3 way = high.subtract(low);
			beam(server, low, way.normalize(), 0.3f - i * 0.04f, way.length(), 5);
			low = high;
		}
		Fx.burst(server, at.add(0, 0.4, 0), ModParticles.SPARK, 16, 0.6, 0.2);
		Fx.sound(server, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2f, 1.2f);
	}

	/** Terlalu tinggi untuk dipukul. */
	private boolean aloft() {
		return skill() == strafe && actTick() >= TAKEOFF && actTick() < DOWN;
	}

	@Override
	protected boolean guarded() {
		return super.guarded() || aloft();
	}

	@Override
	protected float weakness() {
		return skill() == tempest && actTick() >= TIRED && actTick() < RESTED ? TIRED_WEAKNESS : super.weakness();
	}

	/** Turun dari langit-langit, bukan dari lantai. */
	@Override
	protected void emerge(ServerLevel server, int tick) {
		if (tick == 2 || tick == 10) {
			playSound(SoundEvents.ENDER_DRAGON_FLAP, 4, 0.5f);
		} else if (tick == 18) {
			Fx.debris(server, position(), 90, 2);
			Fx.boom(server, position(), 1);
			Fx.shock(server, position(), Element.WIND, 7);
		} else if (tick == 44) {
			playSound(SoundEvents.PHANTOM_DEATH, 4, 0.3f);
			lightning(server, position().add(forward().scale(-3)));
			Fx.sound(server, position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 3, 0.8f);
			Fx.shake(server, position(), 40, 0.6f, 20);
			Fx.shock(server, position(), element(), 10);
		}
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int i = 0; i < 6; i++) {
			lightning(server, position().add(new Vec3(6, 0, 0).yRot((float) (Math.PI * i / 3))));
		}
		thorns(server, position(), 6, 18, 0.4f, 2.4f, glass, charge);
	}

	/** Sayapnya membentang dan terbangnya jauh di atas kotaknya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(10, 18, 10);
	}
}
