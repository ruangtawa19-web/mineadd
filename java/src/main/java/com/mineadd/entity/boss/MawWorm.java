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
 * Cacing Pelahap, penjaga lantai 30: buta, hanya setengah badannya yang terlihat, dan sisanya ada di bawah kaki pemain.
 * Sesudah menyembur atau menghantamkan badannya, tenggorokannya yang menyala terbuka: di situ titik lemahnya.
 * Angka tick mengikuti detik gerakan di java/models/maw_worm.py.
 */
public class MawWorm extends HydraBoss {
	private static final int SIGN = 0xFFAB1E;
	/** Di bawah tanah dari SUNK sampai ERUPT; tempat keluarnya dikunci di MARK. */
	private static final int SUNK = 14, MARK = 24, ERUPT = 46, HANG_END = 64;
	private static final double MOUTH = 3.6;
	private static final int[] SPITS = {20, 30, 40}, RISES = {30, 52, 74};
	private static final int SPIT_FLIGHT = 18;
	private static final int INHALE = 20, INHALE_END = 50, CHOMP_SIGN = 34, CHOMP = 56;
	private static final double INHALE_REACH = 14, PULL = 0.06, CHOMP_AHEAD = 6, CHOMP_RADIUS = 4.6;
	private static final int FALL = 28, FLAT_END = 40;
	private static final double FALL_LENGTH = 15, FALL_WIDTH = 2.1;
	private static final int BITE = 20, BITE_END = 84, BITE_DELAY = 22;
	private static final int GORGE_DELAY = 20, GORGE_REST = 84, GORGE_END = 98;
	private static final float THROAT = 1.6f;

	private final BlockState rock = ModBlocks.TERRA_ROCK.defaultBlockState(), amber = ModBlocks.TERRA_GLOW.defaultBlockState();
	private final Skill dive, slam, gorge;
	private Vec3 spot = Vec3.ZERO;

	public MawWorm(EntityType<? extends MawWorm> type, Level level) {
		super(type, level, new Move(12, 26, 0, 6, 14), new Voice(SoundEvents.WARDEN_SNIFF, SoundEvents.RAVAGER_HURT, SoundEvents.WARDEN_DEATH, 0.5f));
		dive = skill("dive", 1, MARK, 72, 5, 40, this::dive);
		skill("spit", 1, 14, 54, 6, 28, this::spit);
		skill("suck", 1, 12, 72, 0, 8, this::suck);
		slam = skill("slam", 1, 8, 52, 0, 12, this::slam);
		skill("mouths", 2, 8, 100, 0, 30, true, true, this::mouths);
		gorge = skill("gorge", 2, 10, 104, 0, 40, true, true, this::gorge);
	}

	@Override
	protected Element element() {
		return Element.STONE;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3, 0.5f);
			Fx.hit(server, ahead(5).add(0, 1.4, 0), Element.STONE, 1.4);
			strike(server, attack.max() + 1.5, 0.6, 1, Element.STONE);
		}
	}

	/** Menyelam, lalu menyembur tepat di tempat sasaran berdiri saat tandanya muncul. */
	private void dive(ServerLevel server, int tick) {
		if (tick == SUNK) {
			sink(server);
		} else if (tick == MARK) {
			lurk(server, ERUPT - MARK);
		} else if (tick == ERUPT) {
			erupt(server, 1.9);
		}
		rumble(server, tick, SUNK, ERUPT);
	}

	private void sink(ServerLevel server) {
		Fx.debris(server, position(), 60, 1.8);
		playSound(SoundEvents.WARDEN_DIG, 3, 0.6f);
	}

	private void lurk(ServerLevel server, int delay) {
		relocate(targetSpot(10));
		warn(server, position(), MOUTH, delay, SIGN);
	}

	private void rumble(ServerLevel server, int tick, int from, int to) {
		if (tick > from && tick < to && tick % 4 == 0) {
			Fx.debris(server, position(), 14, 1.6);
			Fx.shake(server, position(), 18, 0.2f, 5);
			Fx.sound(server, position(), SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 2, 0.4f);
		}
	}

	private void erupt(ServerLevel server, double factor) {
		blast(server, position(), MOUTH, factor, 1);
		Fx.boom(server, position(), 1.4f);
		Fx.shake(server, position(), 32, 0.7f, 14);
		thorns(server, position(), MOUTH, 14, 0.5f, 2.4f, rock, amber);
		playSound(SoundEvents.RAVAGER_ROAR, 3, 0.5f);
	}

	private void spit(ServerLevel server, int tick) {
		for (int at : SPITS) {
			if (tick == at) {
				Vec3 goal = targetSpot(10);
				playSound(SoundEvents.LLAMA_SPIT, 3, 0.4f);
				warn(server, goal, 2.4, SPIT_FLIGHT, SIGN);
				lob(goal, ahead(3).add(0, 6, 0), at == SPITS[2] ? amber : rock, 1.3f, SPIT_FLIGHT, ModParticles.RUBBLE, end -> {
					blast(server, end, 2.4, 0.9, 0.3);
					thorns(server, end, 1.6, 6, 0.4f, 1.4f, rock, amber);
				});
			}
		}
	}

	/** Menyedot semua yang di depannya, lalu menggigit. */
	private void suck(ServerLevel server, int tick) {
		if (tick == 12) {
			spot = forward();
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.4f);
		}
		Vec3 maw = position().add(spot.scale(CHOMP_AHEAD));
		if (tick >= INHALE && tick < INHALE_END) {
			if (tick % 2 == 0) {
				for (LivingEntity e : victims(position(), INHALE_REACH)) {
					Vec3 to = maw.subtract(e.position()).multiply(1, 0, 1);
					if (to.length() > 1) {
						e.setDeltaMovement(e.getDeltaMovement().add(to.normalize().scale(PULL * 2)));
						e.syncVelocity = true;
					}
				}
			}
			double a = random.nextDouble() * Math.PI * 2;
			Fx.burst(server, maw.add(Math.cos(a) * 3, 1.4, Math.sin(a) * 3), ModParticles.DUST, 8, 0.6, 0.1);
			Fx.debris(server, maw.add(Math.cos(a) * 5, 0, Math.sin(a) * 5), 6, 0.6);
		}
		if (tick == CHOMP_SIGN) {
			warn(server, maw, CHOMP_RADIUS, CHOMP - CHOMP_SIGN, SIGN);
		} else if (tick == CHOMP) {
			blast(server, maw, CHOMP_RADIUS, 2, 0.5);
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 4, 0.4f);
			Fx.shake(server, maw, 24, 0.6f, 10);
		}
	}

	private void slam(ServerLevel server, int tick) {
		if (tick == 8) {
			spot = forward();
			aim(server, position(), spot, FALL_LENGTH, FALL_WIDTH, FALL - 8, SIGN);
			playSound(SoundEvents.RAVAGER_ROAR, 2, 0.6f);
		} else if (tick == FALL) {
			for (double d = 2; d < FALL_LENGTH; d += 2) {
				Vec3 at = position().add(spot.scale(d));
				Fx.debris(server, at, 20, 1.4);
				stab(server, at.add(spot.yRot(1.57f).scale(FALL_WIDTH)), 0.5f, 1.6f, rock, amber);
				stab(server, at.add(spot.yRot(-1.57f).scale(FALL_WIDTH)), 0.5f, 1.6f, rock, amber);
			}
			Fx.boom(server, ahead(6), 1.4f);
			Fx.shake(server, position(), 34, 0.8f, 14);
			for (LivingEntity e : along(position(), spot, FALL_LENGTH, FALL_WIDTH)) {
				if (harm(e, 1.8)) {
					push(e, position(), 1);
				}
			}
		}
	}

	/** Kepalanya masuk ke lantai, dan mulut-mulut lain keluar di sekeliling sasaran. */
	private void mouths(ServerLevel server, int tick) {
		if (tick == BITE) {
			sink(server);
		}
		if (tick >= BITE && tick < BITE_END - BITE_DELAY + 14 && (tick - BITE) % 4 == 0) {
			double a = random.nextDouble() * Math.PI * 2, d = (tick - BITE) % 12 == 0 ? 0 : 3 + random.nextDouble() * 8;
			plant(server, targetSpot(8).add(Math.cos(a) * d, 0, Math.sin(a) * d), BITE_DELAY, 2.1, 0.7, SIGN, at -> {
				thorns(server, at, 1.7, 8, 0.45f, 2.6f, amber, rock);
				Fx.sound(server, at, SoundEvents.EVOKER_FANGS_ATTACK, 2, 0.6f);
			});
		}
	}

	/** Tiga kali menyembur tanpa jeda. */
	private void gorge(ServerLevel server, int tick) {
		if (tick == SUNK) {
			sink(server);
		}
		for (int rise : RISES) {
			if (tick == rise - GORGE_DELAY) {
				lurk(server, GORGE_DELAY);
			} else if (tick == rise) {
				erupt(server, 1.3);
			}
		}
		rumble(server, tick, SUNK, RISES[2]);
	}

	@Override
	protected boolean guarded() {
		return super.guarded() || during(dive, SUNK, ERUPT) || during(gorge, SUNK, RISES[2]);
	}

	@Override
	protected float weakness() {
		return during(dive, ERUPT + 1, HANG_END) || during(slam, FALL + 1, FLAT_END) || during(gorge, GORGE_REST, GORGE_END) ? THROAT : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 10; r += 3) {
			thorns(server, position(), r, r * 3, 0.5f, 2.4f, rock, amber);
		}
	}

	/** Badannya jauh lebih panjang dari kotaknya, juga saat menyelam. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(10, 14, 10);
	}
}
