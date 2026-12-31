package com.mineadd.entity.boss;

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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Golem Retak, bos lantai 30: lambat, tapi hampir semua jurusnya menjangkau jauh. Pancing gelindingannya ke dinding dan ia
 * pingsan. Di fase dua badannya terpecah, dan intinya yang telanjang saat itu adalah titik lemahnya.
 * Angka tick mengikuti detik gerakan di java/models/cracked_golem.py.
 */
public class CrackedGolem extends HydraBoss {
	private static final int SIGN = 0xFFC83D;
	private static final int SIGHT = 5, CRUSH = 24;
	private static final double CRUSH_RADIUS = 4.2;
	private static final int STOMP = 20;
	private static final double CRACK_LENGTH = 19, CRACK_WIDTH = 1.4;
	private static final int ROLL = 20, ROLL_END = 44;
	private static final double ROLL_SPEED = 0.95, ROLL_WIDTH = 1.9;
	/** Kedua tinju dilepas di tick ini, masing-masing ditandai FIST_SIGN tick sebelumnya. */
	private static final int FIST = 22, SECOND = 32, FIST_SIGN = 8, FIST_FLIGHT = 14;
	private static final double FIST_RADIUS = 3;
	private static final int RAIN = 18, RAIN_END = 68, RAIN_FALL = 22;
	private static final double RAIN_HEIGHT = 11, RAIN_RADIUS = 2.2;
	/** Badannya terbuka dari dan sampai tick ini. */
	private static final int OPEN = 16, SHUT = 72;
	private static final double SHUT_RADIUS = 8, PULL = 0.05, CORE_BREAK = 0.08;
	private static final float CORE_WEAKNESS = 2.5f;

	private final BlockState rock = ModBlocks.TERRA_ROCK.defaultBlockState(), vein = ModBlocks.TERRA_GLOW.defaultBlockState();
	private final Skill shatter;
	private final List<Vec3> cracks = new ArrayList<>();
	private final Set<LivingEntity> struck = new HashSet<>();
	private Vec3 spot = Vec3.ZERO, second = Vec3.ZERO;
	private float before;

	public CrackedGolem(EntityType<? extends CrackedGolem> type, Level level) {
		super(type, level, new Move(15, 30, 0, 3.4, 18), new Voice(SoundEvents.IRON_GOLEM_STEP, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), SoundEvents.IRON_GOLEM_DEATH, 0.45f));
		skill("crush", 1, SIGHT, 46, 0, 6, this::crush);
		skill("fissure", 1, 6, 48, 2, 17, this::fissure);
		skill("roll", 1, 12, 60, 6, 26, this::roll);
		skill("fist", 1, FIST - FIST_SIGN, 64, 5, 30, this::fist);
		skill("rain", 2, 14, 84, 0, 30, true, true, this::rain);
		shatter = skill("shatter", 2, 38, 88, 0, 6, this::shatter);
	}

	@Override
	protected Element element() {
		return Element.STONE;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.IRON_GOLEM_ATTACK, 2, 0.5f);
			Fx.debris(server, ahead(3), 16, 1);
			strike(server, attack.max() + 1.4, 0.1, 1, Element.STONE);
		}
	}

	private void crush(ServerLevel server, int tick) {
		if (tick == SIGHT) {
			spot = ahead(4.8);
			warn(server, spot, CRUSH_RADIUS, CRUSH - SIGHT, SIGN);
			playSound(SoundEvents.IRON_GOLEM_REPAIR, 2, 0.4f);
		} else if (tick == CRUSH) {
			blast(server, spot, CRUSH_RADIUS, 1.7, 0.5);
			Fx.boom(server, spot, 2);
			Fx.shake(server, spot, 24, 0.5f, 12);
			thorns(server, spot, 3, 10, 0.4f, 1.6f, rock, vein);
		}
	}

	/** Retakan merambat dari kakinya; tempat aman ada di antara garisnya. */
	private void fissure(ServerLevel server, int tick) {
		if (tick == 6) {
			cracks.clear();
			int side = phase() == 2 ? 2 : 1;
			for (int i = -side; i <= side; i++) {
				Vec3 way = forward().yRot((float) Math.toRadians(i * 28));
				cracks.add(way);
				for (double d = 4; d < CRACK_LENGTH; d += 2.6) {
					warn(server, position().add(way.scale(d)), CRACK_WIDTH, (int) (STOMP - 6 + d), SIGN);
				}
			}
			playSound(SoundEvents.IRON_GOLEM_REPAIR, 2, 0.4f);
		} else if (tick == STOMP) {
			struck.clear();
			Fx.boom(server, position(), 1);
			Fx.shock(server, position(), Element.STONE, 4);
			Fx.shake(server, position(), 28, 0.5f, 20);
		}
		double d = tick - STOMP + 3;
		if (tick < STOMP || d > CRACK_LENGTH) {
			return;
		}
		for (Vec3 way : cracks) {
			Vec3 at = position().add(way.scale(d));
			stab(server, at, 0.4f, 1.2f + random.nextFloat(), rock, vein);
			Fx.debris(server, at, 5, 0.5);
			for (LivingEntity e : victims(at, CRACK_WIDTH)) {
				if (e.getY() - at.y < 1.5 && struck.add(e) && harm(e, 1.3)) {
					e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
					e.syncVelocity = true;
				}
			}
		}
		if (tick % 3 == 0) {
			playSound(SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 2, 0.5f);
		}
	}

	/** Lurus sejauh mungkin. Menabrak dinding membuatnya pingsan. */
	private void roll(ServerLevel server, int tick) {
		if (tick == 12) {
			struck.clear();
			spot = forward();
			for (double d = 3; d < (ROLL_END - ROLL) * ROLL_SPEED; d += 3) {
				warn(server, position().add(spot.scale(d)), ROLL_WIDTH, ROLL - 12 + (int) (d / ROLL_SPEED), SIGN);
			}
			playSound(SoundEvents.RAVAGER_STEP, 2, 0.4f);
		}
		if (tick < ROLL || tick >= ROLL_END) {
			if (tick == ROLL_END) {
				setDeltaMovement(Vec3.ZERO);
			}
			return;
		}
		if (tick > ROLL + 2 && horizontalCollision) {
			setDeltaMovement(Vec3.ZERO);
			Fx.boom(server, position(), 2);
			Fx.debris(server, ahead(2).add(0, 2, 0), 60, 1.5);
			Fx.shake(server, position(), 30, 0.7f, 16);
			stun();
			return;
		}
		setDeltaMovement(spot.x * ROLL_SPEED, -0.4, spot.z * ROLL_SPEED);
		Fx.debris(server, position(), 8, 1);
		if (tick % 3 == 0) {
			playSound(SoundEvents.RAVAGER_STEP, 2, 0.5f);
		}
		for (LivingEntity e : victims(position(), ROLL_WIDTH)) {
			if (struck.add(e) && harm(e, 1.6)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.STONE, 1.2);
				push(e, position(), 1.4);
			}
		}
	}

	private void fist(ServerLevel server, int tick) {
		if (tick == FIST - FIST_SIGN) {
			spot = targetSpot(12);
			warn(server, spot, FIST_RADIUS, FIST_SIGN + FIST_FLIGHT, SIGN);
		} else if (tick == SECOND - FIST_SIGN) {
			second = targetSpot(12);
			warn(server, second, FIST_RADIUS, FIST_SIGN + FIST_FLIGHT, SIGN);
		} else if (tick == FIST) {
			launch(server, spot, 1);
		} else if (tick == SECOND) {
			launch(server, second, -1);
		} else if (tick == 54) {
			Fx.debris(server, position().add(0, 2, 0), 40, 2);
			playSound(SoundEvents.ANVIL_LAND, 1, 0.5f);
		}
	}

	private void launch(ServerLevel server, Vec3 at, int side) {
		Vec3 hand = ahead(3).add(forward().yRot((float) Math.PI / -2).scale(side * 2.4)).add(0, 4.4, 0);
		playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.4f, 0.7f);
		Fx.burst(server, hand, ModParticles.DUST, 14, 0.5, 0.1);
		lob(at, hand, rock, 1.9f, FIST_FLIGHT, ModParticles.RUBBLE, hit -> {
			blast(server, hit, FIST_RADIUS, 1.3, 0.4);
			Fx.boom(server, hit, 1);
			thorns(server, hit, 1.8, 6, 0.3f, 1.2f, rock, vein);
		});
	}

	/** Batu berjatuhan; yang terus bergerak hampir tidak kena. */
	private void rain(ServerLevel server, int tick) {
		if (tick == RAIN) {
			Fx.boom(server, position().add(0, 7, 0), 1);
			Fx.shake(server, position(), 50, 0.5f, RAIN_END - RAIN);
		}
		if (tick < RAIN || tick > RAIN_END || (tick - RAIN) % 5 != 0) {
			return;
		}
		playSound(SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 2, 0.4f);
		Vec3 center = targetSpot(6);
		for (int i = 0; i < 3; i++) {
			double a = random.nextDouble() * Math.PI * 2, d = i == 0 ? 0 : 3 + random.nextDouble() * 8;
			Vec3 at = center.add(Math.cos(a) * d, 0, Math.sin(a) * d);
			warn(server, at, RAIN_RADIUS, RAIN_FALL, SIGN);
			Vec3 roof = server.clip(new ClipContext(at.add(0, 1, 0), at.add(0, RAIN_HEIGHT, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation().add(0, -1, 0);
			lob(at, roof, i % 2 == 0 ? rock : vein, 0.9f, RAIN_FALL, ModParticles.DUST, hit -> blast(server, hit, RAIN_RADIUS, 1, 0.2));
		}
	}

	/** Badannya terpecah dan menyedot semua ke tengah, lalu menutup kembali dengan keras. */
	private void shatter(ServerLevel server, int tick) {
		if (tick == OPEN) {
			before = getHealth();
			Fx.boom(server, position().add(0, 3, 0), 1);
			Fx.debris(server, position().add(0, 3, 0), 60, 2);
			for (LivingEntity e : victims(position(), 4)) {
				push(e, position(), 1);
			}
		} else if (tick == 38) {
			spot = position();
			warn(server, spot, SHUT_RADIUS, SHUT - 38, SIGN);
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.5f);
		} else if (tick == SHUT) {
			blast(server, spot, SHUT_RADIUS, 2.2, 0.7);
			Fx.boom(server, spot, 2);
			Fx.shake(server, spot, 40, 0.8f, 20);
			thorns(server, spot, 5, 14, 0.4f, 2.2f, rock, vein);
		}
		if (tick <= OPEN || tick >= SHUT) {
			return;
		}
		if (tick % 6 == 0) {
			Fx.burst(server, position().add(0, 3.6, 0), ModParticles.DUST, 8, 1, 0.05);
		}
		for (LivingEntity e : victims(position(), 14)) {
			Vec3 in = position().subtract(e.position()).multiply(1, 0, 1);
			if (in.length() > 3) {
				e.setDeltaMovement(e.getDeltaMovement().add(in.normalize().scale(PULL)));
				e.syncVelocity = true;
			}
		}
		if (before - getHealth() > getMaxHealth() * CORE_BREAK) {
			Fx.hit(server, position().add(0, 3.6, 0), Element.HOLY, 2.5);
			Fx.sound(server, position(), SoundEvents.AMETHYST_CLUSTER.breakSound().orElseThrow().value(), 3, 0.4f);
			stun();
		}
	}

	@Override
	protected float weakness() {
		return skill() == shatter && actTick() >= OPEN && actTick() < SHUT ? CORE_WEAKNESS : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 10; r += 3) {
			thorns(server, position(), r, r * 3, 0.4f, 2.2f, rock, vein);
		}
	}
}
