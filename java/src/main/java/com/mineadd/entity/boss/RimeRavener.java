package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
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
 * Pemangsa Beku, penjaga lantai 60: mayat kelaparan bertanduk yang menerkam, lenyap di dalam badai salju, dan pulih sedikit
 * tiap kali menggigit. Jurus kelaparannya terbalik dari biasanya: yang aman justru di dekatnya.
 * Angka tick mengikuti detik gerakan di java/models/rime_ravener.py.
 */
public class RimeRavener extends HydraBoss {
	private static final int SIGN = 0x28C4FF, SAFE = 0xFFD86A;
	private static final int CHILL = 60;
	/** Pulih sebanyak ini tiap serangannya kena. */
	private static final float FEAST = 6;
	private static final int FIRST = 14, SECOND = 24, THIRD = 38;
	private static final int CROUCH = 12, LEAP = 18, LAND = 32, LANDED_END = 50;
	private static final int SCREAM = 26, SCREAM_END = 44;
	private static final double SCREAM_REACH = 14, SCREAM_COS = 0.86;
	private static final int STAB = 24, STUCK_END = 44;
	private static final double SPEAR_LENGTH = 21, SPEAR_SPREAD = 30;
	private static final int GONE = 12, STALK = 26, BACK = 34, GRAB = 46;
	private static final double GRAB_RADIUS = 3.2;
	private static final int STARVE = 70, STARVED_END = 88;
	private static final double SHELTER = 5.5, WINTER = 34;
	private static final float TIRED = 1.6f;

	private final BlockState ice = Blocks.PACKED_ICE.defaultBlockState(), deep = ModBlocks.FROST_GLOW.defaultBlockState();
	private final Skill pounce, impale, vanish, famine;
	private Vec3 spot = Vec3.ZERO;

	public RimeRavener(EntityType<? extends RimeRavener> type, Level level) {
		super(type, level, new Move(10, 22, 0, 4, 10), new Voice(SoundEvents.WARDEN_HEARTBEAT, SoundEvents.SKELETON_HORSE_HURT, SoundEvents.ENDERMAN_DEATH, 0.5f));
		skill("flurry", 1, 1, 56, 0, 6, this::flurry);
		pounce = skill("pounce", 1, CROUCH, 60, 6, 24, this::pounce);
		skill("howl", 1, 10, 56, 2, 12, true, true, this::howl);
		impale = skill("impale", 1, 10, 56, 3, 20, this::impale);
		vanish = skill("vanish", 2, STALK, 66, 4, 40, this::vanish);
		famine = skill("famine", 2, 8, 92, 0, 28, true, true, this::famine);
	}

	@Override
	protected Element element() {
		return Element.FROST;
	}

	@Override
	protected boolean harm(LivingEntity e, double factor) {
		boolean hurt = super.harm(e, factor);
		if (hurt) {
			heal(FEAST);
			if (e.canFreeze()) {
				e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 60, e.getTicksFrozen() + CHILL));
			}
		}
		return hurt;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			claw(server, ahead(3), -40);
			strike(server, attack.max() + 1.5, 0.3, 1, Element.FROST);
		}
	}

	private void claw(ServerLevel server, Vec3 at, double roll) {
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5f);
		for (int i = -1; i <= 1; i++) {
			Fx.cut(server, at.add(0, 1.6 + i * 0.7, 0), Element.WIND, 3.4, roll);
		}
		Fx.burst(server, at.add(0, 1, 0), ModParticles.FLAKE, 14, 1.2, 0.1);
	}

	/** Dua cakaran sambil maju, lalu kedua tangan sekaligus. */
	private void flurry(ServerLevel server, int tick) {
		if (tick == 2) {
			spot = forward();
			warn(server, position().add(spot.scale(4.6)), 2, FIRST - 2, SIGN);
		} else if (tick == FIRST) {
			rake(server, 3, 1.9, 0.9, 40);
			warn(server, position().add(spot.scale(5.5)), 2.6, SECOND - FIRST, SIGN);
		} else if (tick == SECOND) {
			rake(server, 3.8, 2.6, 0.9, -40);
			warn(server, position().add(spot.scale(6.5)), 3.6, THIRD - SECOND, SIGN);
		} else if (tick == THIRD) {
			Vec3 at = position().add(spot.scale(4.5));
			blast(server, at, 3.6, 1.6, 0.4);
			thorns(server, at, 2.6, 10, 0.35f, 2.4f, ice, deep);
			Fx.shake(server, at, 20, 0.5f, 10);
		}
		if (tick >= FIRST - 4 && tick < FIRST || tick >= SECOND - 4 && tick < SECOND || tick >= THIRD - 4 && tick < THIRD) {
			setDeltaMovement(spot.x * 0.5, getDeltaMovement().y, spot.z * 0.5);
		}
	}

	private void rake(ServerLevel server, double ahead, double radius, double factor, double roll) {
		Vec3 at = position().add(spot.scale(ahead));
		claw(server, at, roll);
		for (LivingEntity e : victims(at, radius)) {
			if (harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.FROST, 1);
				push(e, position(), 0.4);
			}
		}
	}

	private void pounce(ServerLevel server, int tick) {
		if (tick == CROUCH) {
			spot = targetSpot(8);
			warn(server, spot, 3.2, LAND - CROUCH, SIGN);
			playSound(SoundEvents.WOLF_GROWL, 3, 0.4f);
		} else if (tick == LEAP) {
			playSound(SoundEvents.ENDERMAN_SCREAM, 3, 0.5f);
			Fx.debris(server, position(), 30, 1.2);
		} else if (tick == LAND) {
			setDeltaMovement(Vec3.ZERO);
			blast(server, spot, 3.2, 1.7, 0.4);
			thorns(server, spot, 3, 12, 0.4f, 2, ice, deep);
			Fx.shake(server, spot, 26, 0.6f, 12);
		}
		if (tick >= LEAP && tick < LAND) {
			// Berhenti selangkah sebelum titiknya, supaya cakarnya yang mendarat di situ
			Vec3 left = spot.subtract(position()).multiply(1, 0, 1);
			double go = Math.max(0, left.length() - 2) / (LAND - tick);
			setDeltaMovement(left.normalize().scale(go).add(0, getDeltaMovement().y, 0));
		}
	}

	private void howl(ServerLevel server, int tick) {
		if (tick == 10) {
			spot = forward();
			for (double d = 3; d < SCREAM_REACH; d += 3) {
				warn(server, position().add(spot.scale(d)), d * 0.55, SCREAM - 10, SIGN);
			}
		} else if (tick == SCREAM) {
			playSound(SoundEvents.ENDERMAN_SCREAM, 4, 0.3f);
			playSound(SoundEvents.WARDEN_ROAR, 2, 1.4f);
			Fx.shake(server, position(), 26, 0.6f, 20);
		}
		if (tick >= SCREAM && tick <= SCREAM_END) {
			double d = 2 + (tick - SCREAM) * 0.7;
			for (int i = -2; i <= 2; i++) {
				Fx.burst(server, position().add(spot.yRot((float) Math.toRadians(i * 13)).scale(d)).add(0, 1.4, 0), ModParticles.FLAKE, 8, 0.7, 0.3);
			}
			if ((tick - SCREAM) % 6 == 0) {
				for (LivingEntity e : victims(position(), SCREAM_REACH)) {
					if (e.position().subtract(position()).multiply(1, 0, 1).normalize().dot(spot) > SCREAM_COS && harm(e, 0.45)) {
						push(e, position(), 0.5);
					}
				}
			}
		}
	}

	/** Kedua tangannya menancap, dan tiga jalur tombak es merambat keluar. Tangannya tersangkut sesudah itu. */
	private void impale(ServerLevel server, int tick) {
		if (tick == 10) {
			spot = forward();
			for (int i = -1; i <= 1; i++) {
				Vec3 way = spot.yRot((float) Math.toRadians(i * SPEAR_SPREAD));
				for (double d = 3; d < SPEAR_LENGTH; d += 2.2) {
					plant(server, position().add(way.scale(d)), (int) (STAB - 10 + d * 0.8), 1.5, 1.3, SIGN, at -> stab(server, at, 0.8f, 3 + random.nextFloat() * 1.5f, ice, deep));
				}
			}
			playSound(SoundEvents.GLASS.breakSound().orElseThrow().value(), 2, 0.4f);
		} else if (tick == STAB) {
			playSound(SoundEvents.PLAYER_HURT_FREEZE, 4, 0.4f);
			Fx.boom(server, ahead(3), 1);
			Fx.shake(server, position(), 28, 0.6f, 12);
		}
	}

	/** Lenyap jadi salju, lalu sudah berdiri di belakang sasaran. */
	private void vanish(ServerLevel server, int tick) {
		if (tick == GONE) {
			Fx.burst(server, position().add(0, 2, 0), ModParticles.FLAKE, 90, 1.6, 0.2);
			playSound(SoundEvents.ENDERMAN_TELEPORT, 3, 0.4f);
		} else if (tick == STALK) {
			spot = targetSpot(6);
			Vec3 behind = getTarget() == null ? forward().reverse() : Vec3.directionFromRotation(0, getTarget().getYRot()).reverse();
			relocate(spot.add(behind.scale(4)));
			face(spot);
			warn(server, spot, GRAB_RADIUS, GRAB - STALK, SIGN);
			Fx.sound(server, spot, SoundEvents.WARDEN_HEARTBEAT, 3, 0.6f);
		} else if (tick == BACK) {
			Fx.burst(server, position().add(0, 2, 0), ModParticles.FLAKE, 60, 1.4, 0.1);
		} else if (tick == GRAB) {
			claw(server, spot, 90);
			blast(server, spot, GRAB_RADIUS, 1.9, 0.2);
			thorns(server, spot, GRAB_RADIUS, 12, 0.4f, 2.6f, ice, deep);
		}
	}

	/** Musim dingin menutup seluruh arena kecuali lingkaran emas di sekelilingnya. */
	private void famine(ServerLevel server, int tick) {
		if (tick == 8) {
			spot = position();
			warn(server, spot, SHELTER, STARVE - 8, SAFE);
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 4, 0.3f);
		}
		if (tick > 8 && tick < STARVE) {
			for (int i = 0; i < 3; i++) {
				double a = random.nextDouble() * Math.PI * 2, d = SHELTER + 1 + random.nextDouble() * 16;
				Vec3 at = spot.add(Math.cos(a) * d, 1.5, Math.sin(a) * d);
				Fx.burst(server, at, ModParticles.FLAKE, 6, 1, 0.2);
			}
			if (tick % 14 == 0) {
				Fx.shock(server, spot, Element.FROST, SHELTER);
				playSound(SoundEvents.WARDEN_HEARTBEAT, 4, 0.5f + tick * 0.006f);
			}
		} else if (tick == STARVE) {
			playSound(SoundEvents.GLASS.breakSound().orElseThrow().value(), 4, 0.3f);
			Fx.shake(server, spot, 40, 0.9f, 18);
			for (int r = 8; r <= 20; r += 4) {
				thorns(server, spot, r, r * 2, 0.6f, 3, ice, deep);
			}
			for (LivingEntity e : victims(spot, WINTER)) {
				if (e.position().subtract(spot).horizontalDistance() > SHELTER + 0.5) {
					harm(e, 2.2);
				}
			}
		}
	}

	@Override
	protected boolean guarded() {
		return super.guarded() || during(vanish, GONE, BACK);
	}

	@Override
	protected float weakness() {
		return during(pounce, LAND + 1, LANDED_END) || during(impale, STAB + 1, STUCK_END) || during(famine, STARVE + 1, STARVED_END) ? TIRED : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 12; r += 4) {
			thorns(server, position(), r, r * 3, 0.4f, 2.6f, ice, deep);
		}
	}

	/** Tanduk, lengan, dan lompatannya keluar dari kotaknya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(6, 10, 6);
	}
}
