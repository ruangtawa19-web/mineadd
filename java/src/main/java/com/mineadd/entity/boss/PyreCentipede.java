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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lipan Bara, penjaga lantai 80: kelabang raksasa yang tiap ruasnya dulu seseorang. Ia menerjang, melingkar, dan menusuk dari
 * atas; di fase dua ia membakar dirinya sendiri, lalu mendingin dan terbuka sebentar.
 * Angka tick mengikuti detik gerakan di java/models/pyre_centipede.py.
 */
public class PyreCentipede extends HydraBoss {
	private static final int SIGN = 0xFF8418;
	private static final int RUN = 24, RUN_END = 40;
	private static final double RUN_SPEED = 1.1, RUN_WIDTH = 2;
	private static final int CLOSE = 26;
	private static final double COIL = 6.5;
	private static final int VENT = 20, VENT_END = 45, VENT_FLIGHT = 20;
	private static final int[] STABS = {20, 32, 46}, STAB_SIGNS = {6, 20, 32};
	private static final double STAB_RADIUS = 1.9, STAB_REACH = 11;
	private static final int IGNITE = 50, COOL = 58, COOL_END = 82;
	private static final double PYRE = 9.5;
	private static final int SLAM = 24;
	private static final double FURROW = 21, FURROW_SPREAD = 26;
	private static final float COLD_WEAKNESS = 1.9f;

	private final BlockState rock = ModBlocks.EMBER_ROCK.defaultBlockState(), coal = ModBlocks.EMBER_GLOW.defaultBlockState();
	private final Skill pyre;
	private Vec3 spot = Vec3.ZERO;

	public PyreCentipede(EntityType<? extends PyreCentipede> type, Level level) {
		super(type, level, new Move(11, 24, 0, 5.5, 10), new Voice(SoundEvents.SPIDER_AMBIENT, SoundEvents.RAVAGER_HURT, SoundEvents.WITHER_DEATH, 0.4f));
		skill("charge", 1, 8, 56, 5, 20, this::charge);
		skill("coil", 1, 4, 48, 0, 5, this::coil);
		skill("vents", 1, 14, 64, 0, 28, true, true, this::vents);
		skill("stab", 1, STAB_SIGNS[0] - 1, 64, 1, 10, this::stabs);
		pyre = skill("pyre", 2, 8, 96, 0, 8, true, true, this::pyre);
		skill("furrows", 2, 8, 60, 2, 20, true, true, this::furrows);
	}

	@Override
	protected Element element() {
		return Element.FIRE;
	}

	@Override
	protected boolean harm(LivingEntity e, double factor) {
		boolean hurt = super.harm(e, factor);
		if (hurt) {
			e.igniteForSeconds(2);
		}
		return hurt;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3, 0.6f);
			Fx.hit(server, ahead(5).add(0, 1.2, 0), Element.FIRE, 1.4);
			strike(server, attack.max() + 1.5, 0.6, 1, Element.FIRE);
		}
	}

	/** Berlari lurus menginjak-injak semua yang ada di jalurnya. */
	private void charge(ServerLevel server, int tick) {
		if (tick == 8) {
			spot = forward();
			aim(server, position(), spot, RUN_SPEED * (RUN_END - RUN) + 3, RUN_WIDTH, RUN - 8, SIGN);
			playSound(SoundEvents.RAVAGER_ROAR, 3, 0.5f);
		} else if (tick == RUN_END) {
			setDeltaMovement(Vec3.ZERO);
			Fx.debris(server, ahead(3), 40, 1.6);
		}
		if (tick >= RUN && tick < RUN_END) {
			setDeltaMovement(spot.x * RUN_SPEED, getDeltaMovement().y, spot.z * RUN_SPEED);
			Fx.burst(server, position().add(0, 0.5, 0), ModParticles.EMBER, 12, 1.4, 0.1);
			if (tick % 3 == 0) {
				Fx.sound(server, position(), SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 3, 0.7f);
				Fx.shake(server, position(), 20, 0.3f, 5);
			}
			for (LivingEntity e : along(position(), spot, 3.5, RUN_WIDTH)) {
				if (harmOnce(e, 1.8)) {
					push(e, position(), 1.6);
				}
			}
		}
	}

	private void coil(ServerLevel server, int tick) {
		if (tick == 4) {
			warn(server, position(), COIL, CLOSE - 4, SIGN);
			playSound(SoundEvents.SPIDER_HURT, 3, 0.4f);
		} else if (tick == CLOSE) {
			blast(server, position(), COIL, 1.6, 0.4);
			Fx.ring(server, position().add(0, 1, 0), COIL - 1, 40, ModParticles.EMBER);
			Fx.shake(server, position(), 24, 0.5f, 10);
			for (LivingEntity e : victims(position(), COIL)) {
				push(e, position(), 1.6);
			}
		}
	}

	/** Lava menyembur dari sela ruasnya: satu tepat ke sasaran, satu di dekatnya. */
	private void vents(ServerLevel server, int tick) {
		if (tick >= VENT && tick <= VENT_END && (tick - VENT) % 5 == 0) {
			for (int i = 0; i < 2; i++) {
				double a = random.nextDouble() * Math.PI * 2, d = i * (3 + random.nextDouble() * 5);
				Vec3 goal = targetSpot(8).add(Math.cos(a) * d, 0, Math.sin(a) * d);
				warn(server, goal, 2, VENT_FLIGHT, SIGN);
				lob(goal, ahead(-2 - random.nextInt(5)).add(0, 3, 0), SIGN, 0.9f, VENT_FLIGHT, ModParticles.EMBER, end -> {
					blast(server, end, 2, 0.6, 0.2);
					Fx.burst(server, end.add(0, 0.4, 0), ModParticles.CINDER, 16, 0.8, 0.1);
				});
			}
			playSound(SoundEvents.BLAZE_SHOOT, 3, 0.5f);
		}
	}

	private void stabs(ServerLevel server, int tick) {
		for (int i = 0; i < STABS.length; i++) {
			if (tick == STAB_SIGNS[i]) {
				Vec3 to = targetSpot(6).subtract(position());
				Vec3 at = to.length() > STAB_REACH ? position().add(to.normalize().scale(STAB_REACH)) : position().add(to);
				face(at);
				plant(server, at, STABS[i] - tick, STAB_RADIUS, 1.2, SIGN, hit -> {
					thorns(server, hit, STAB_RADIUS, 7, 0.4f, 1.8f, rock, coal);
					Fx.sound(server, hit, SoundEvents.TRIDENT_HIT_GROUND, 3, 0.5f);
					Fx.shake(server, hit, 18, 0.4f, 6);
				});
			}
		}
	}

	/** Menggulung sampai membara, lalu meledak. Sesudahnya dingin dan rapuh. */
	private void pyre(ServerLevel server, int tick) {
		if (tick == 8) {
			warn(server, position(), PYRE, IGNITE - 8, SIGN);
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 4, 0.4f);
		}
		if (tick > 8 && tick < IGNITE && tick % 4 == 0) {
			double a = random.nextDouble() * Math.PI * 2;
			Fx.burst(server, position().add(Math.cos(a) * PYRE * 0.6, 0.6, Math.sin(a) * PYRE * 0.6), ModParticles.CINDER, 12, 1, 0.1);
			Fx.burst(server, position().add(0, 1.5, 0), ModParticles.EMBER, 6 + tick / 3, 1.8, 0.1);
		} else if (tick == IGNITE) {
			blast(server, position(), PYRE, 2.4, 0.7);
			Fx.boom(server, position(), 2);
			Fx.shake(server, position(), 40, 1, 20);
			for (int r = 3; r <= 9; r += 3) {
				thorns(server, position(), r, r * 3, 0.5f, 2.6f, coal, rock);
			}
			playSound(SoundEvents.WITHER_BREAK_BLOCK, 3, 0.5f);
		} else if (tick >= COOL && tick < COOL_END && tick % 6 == 0) {
			Fx.burst(server, position().add(0, 2, 0), ModParticles.SMOKE, 14, 1.6, 0.05);
			playSound(SoundEvents.FIRE_EXTINGUISH, 2, 0.6f);
		}
	}

	/** Lima alur api merambat menjauh; berdiri di antaranya. */
	private void furrows(ServerLevel server, int tick) {
		if (tick == 8) {
			spot = forward();
			for (int i = -2; i <= 2; i++) {
				Vec3 way = spot.yRot((float) Math.toRadians(i * FURROW_SPREAD));
				for (double d = 4; d < FURROW; d += 2.4) {
					plant(server, position().add(way.scale(d)), (int) (SLAM - 8 + d * 0.8), 1.5, 1.3, SIGN, at -> {
						stab(server, at, 0.6f, 2.4f, coal, rock);
						Fx.burst(server, at.add(0, 0.6, 0), ModParticles.EMBER, 12, 0.6, 0.2);
					});
				}
			}
			playSound(SoundEvents.RAVAGER_ROAR, 3, 0.4f);
		} else if (tick == SLAM) {
			Fx.boom(server, ahead(4), 1.4f);
			Fx.shake(server, position(), 34, 0.7f, 14);
		}
	}

	@Override
	protected float weakness() {
		return during(pyre, COOL, COOL_END) ? COLD_WEAKNESS : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 12; r += 4) {
			thorns(server, position(), r, r * 3, 0.5f, 2.6f, rock, coal);
		}
	}

	/** Badannya menjulur jauh ke belakang kotaknya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(14, 6, 14);
	}
}
