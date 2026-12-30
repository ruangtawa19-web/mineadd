package com.mineadd.entity.monster;

import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lantai 6 dan 7: api dan genangan yang mempersempit tempat berpijak. */
public final class EmberMobs {
	private static final int LAVA = 0xFF7A1E;

	private EmberMobs() {}

	private static void burn(CaveMob owner, Vec3 at, double radius, int life) {
		MobZone.spawn(owner, at, radius, life, LAVA, ModParticles.EMBER, e -> {
			if (owner.harm(e, 0.3)) {
				e.igniteForSeconds(2);
			}
		});
	}

	/** Husk Terak: berlapis lempeng. Saat HP separuh lempengnya rontok, jadi lebih lunak tapi lebih cepat. */
	public static final class SlagZombie extends CaveMob {
		private static final double RADIUS = 3;
		private boolean cracked;

		public SlagZombie(EntityType<? extends SlagZombie> type, Level level) {
			super(type, level, new Move(10, 21, 0, 1.1, 18), new Move(23, 40, 0, 2.5, 140),
					new Voice(SoundEvents.HUSK_AMBIENT, SoundEvents.HUSK_HURT, SoundEvents.HUSK_DEATH, 0.65f));
		}

		@Override
		protected void customServerAiStep(ServerLevel level) {
			super.customServerAiStep(level);
			if (!cracked && getHealth() < getMaxHealth() * 0.5 && level() instanceof ServerLevel server) {
				cracked = true;
				getAttribute(Attributes.ARMOR).setBaseValue(0);
				getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * 1.35);
				Fx.debris(server, position().add(0, 1, 0), 20, 0.5);
				playSound(SoundEvents.SHIELD_BREAK, 1.2f, 0.6f);
			}
			if (cracked && tickCount % 5 == 0 && level() instanceof ServerLevel server) {
				Fx.burst(server, getBoundingBox().getCenter(), ModParticles.EMBER, 1, 0.35, 0.01);
			}
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == special.hit() - 16) {
				warn(server, position(), RADIUS, 16, LAVA);
			} else if (tick == special.hit()) {
				Fx.shock(server, position(), Element.FIRE, RADIUS);
				Fx.debris(server, position(), 20, 1);
				Fx.boom(server, position(), 0.4f);
				strike(server, RADIUS, -1, 1.4, Element.FIRE);
				burn(this, position(), RADIUS, 70);
			}
		}
	}

	/** Tulang Bara, versi lain skeleton: menusuk dengan tombak, dan melempar tiga bola api berturut-turut. */
	public static final class CinderSkeleton extends CaveMob {
		public CinderSkeleton(EntityType<? extends CinderSkeleton> type, Level level) {
			super(type, level, new Move(9, 19, 0, 1.9, 14), new Move(18, 36, 3.5, 12, 110),
					new Voice(SoundEvents.SKELETON_AMBIENT, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH, 0.8f));
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick >= special.hit() && tick <= special.hit() + 8 && (tick - special.hit()) % 4 == 0) {
				if (getTarget() != null) {
					face(getTarget().position());
				}
				Vec3 aim = getTarget() == null ? forward() : getTarget().getBoundingBox().getCenter().subtract(muzzle()).normalize();
				playSound(SoundEvents.BLAZE_SHOOT, 0.7f, 1.2f);
				MobBolt.shoot(this, aim.scale(0.6), LAVA, 0.35f, Element.FIRE, ModParticles.EMBER, 0.7).then((level, victim) -> {
					if (victim != null) {
						victim.igniteForSeconds(3);
					}
				});
			}
		}
	}

	/** Creeper Magma: ledakannya membakar lantai. */
	public static final class MagmaCreeper extends Boomer {
		public MagmaCreeper(EntityType<? extends MagmaCreeper> type, Level level) {
			super(type, level, Element.FIRE, LAVA);
		}

		@Override
		protected void afflict(LivingEntity e) {
			e.igniteForSeconds(3);
		}

		@Override
		protected void leave(ServerLevel server) {
			burn(this, position(), RADIUS, 90);
		}
	}

	/** Anjing Bara: cepat, menyemburkan api berbentuk kerucut. Lolosnya ke samping, bukan mundur. */
	public static final class EmberHound extends CaveMob {
		private static final double LENGTH = 5;
		private static final int END = 32;

		public EmberHound(EntityType<? extends EmberHound> type, Level level) {
			super(type, level, new Move(9, 18, 0, 1.1, 8), new Move(14, 40, 0, 4, 130),
					new Voice(SoundEvents.WOLF_GROWL, SoundEvents.WOLF_HURT, SoundEvents.WOLF_DEATH, 0.6f));
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == 0) {
				playSound(SoundEvents.WOLF_GROWL, 1.4f, 0.5f);
			} else if (tick >= special.hit() && tick <= END) {
				for (int i = 0; i < 3; i++) {
					Vec3 way = forward().yRot((random.nextFloat() - 0.5f) * 0.7f);
					double far = 0.5 + random.nextDouble() * (LENGTH - 0.5);
					Fx.burst(server, muzzle().add(way.scale(far)).add(0, -far * 0.08, 0), ModParticles.EMBER, 2, 0.12 + far * 0.05, 0.02);
				}
				if (tick % 6 == 2) {
					playSound(SoundEvents.FIRECHARGE_USE, 0.6f, 0.8f);
					strike(server, LENGTH, 0.85, 0.6, Element.FIRE);
					victims(position(), LENGTH).stream().filter(e -> e.hurtTime > 0 && e.getLastHurtByMob() == this).forEach(e -> e.igniteForSeconds(2));
				}
			}
		}
	}
}
