package com.mineadd.entity.monster;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lantai 3 dan 4: mengganggu gerak, dengan jaring, racun, dan akar. */
public final class VerdantMobs {
	private static final int WEB = 0xE6F2DC, SPORE = 0xB6F04A, ROOT = 0x8FBF4D;

	private VerdantMobs() {}

	/** Laba Lumut, versi lain spider: memanjat dinding dan menembakkan jaring yang melambatkan. */
	public static final class MossSpider extends CaveMob {
		public MossSpider(EntityType<? extends MossSpider> type, Level level) {
			super(type, level, new Move(9, 18, 0, 1, 12), new Move(15, 28, 3, 11, 130),
					new Voice(SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH, 0.75f));
		}

		@Override
		protected PathNavigation createNavigation(Level level) {
			return new WallClimberNavigation(this, level);
		}

		@Override
		public boolean onClimbable() {
			return horizontalCollision && getTarget() != null;
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == special.hit()) {
				Vec3 aim = getTarget() == null ? forward() : getTarget().getBoundingBox().getCenter().subtract(muzzle()).normalize();
				playSound(SoundEvents.LLAMA_SPIT, 1, 0.8f);
				MobBolt.shoot(this, forward().scale(aim.horizontalDistance()).add(0, aim.y, 0).scale(0.7), WEB, 0.4f, Element.WIND, ModParticles.MOTE, 0.4)
						.then((level, victim) -> {
							if (victim != null) {
								victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 2), this);
							}
						});
			}
		}
	}

	/** Creeper Spora: ledakannya meninggalkan awan racun. */
	public static final class SporeCreeper extends Boomer {
		public SporeCreeper(EntityType<? extends SporeCreeper> type, Level level) {
			super(type, level, Element.SPIRIT, SPORE);
		}

		@Override
		protected void leave(ServerLevel server) {
			MobZone.spawn(this, position(), RADIUS, 110, SPORE, ModParticles.MOTE, e -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 50)));
		}
	}

	/** Zombi Akar: akarnya menjalar ke tempat mangsanya berdiri, lalu menariknya mendekat. */
	public static final class RootZombie extends CaveMob {
		private static final int MARK = 6;
		private static final double RADIUS = 1.7;
		private Vec3 mark = Vec3.ZERO;

		public RootZombie(EntityType<? extends RootZombie> type, Level level) {
			super(type, level, new Move(10, 21, 0, 1.6, 16), new Move(22, 38, 2.5, 9, 130),
					new Voice(SoundEvents.DROWNED_AMBIENT, SoundEvents.ZOMBIE_HURT, SoundEvents.ZOMBIE_DEATH, 0.65f));
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == MARK) {
				mark = getTarget() == null ? position().add(forward().scale(4)) : getTarget().position();
				warn(server, mark, RADIUS, special.hit() - MARK, ROOT);
				playSound(SoundEvents.ROOTED_DIRT.breakSound().orElseThrow().value(), 1.5f, 0.6f);
			} else if (tick > MARK && tick < special.hit()) {
				Vec3 at = position().lerp(mark, (tick - MARK) / (double) (special.hit() - MARK));
				Fx.debris(server, at, 4, 0.2);
				Fx.burst(server, at.add(0, 0.2, 0), ModParticles.LEAF, 1, 0.2, 0.01);
			} else if (tick == special.hit()) {
				for (int i = 0; i < 5; i++) {
					double a = Math.PI * 2 * i / 5;
					SkillFxEntity.spawn(server, SkillFxEntity.Kind.PILLAR, mark.add(Math.cos(a), 0, Math.sin(a)), ROOT, 0.16f, 1.7f, 16);
				}
				Fx.hit(server, mark.add(0, 0.6, 0), Element.SPIRIT, 1);
				Fx.debris(server, mark, 14, 0.7);
				for (LivingEntity e : victims(mark, RADIUS)) {
					if (harm(e, 1.2)) {
						Vec3 pull = position().subtract(e.position()).multiply(0.18, 0, 0.18);
						e.setDeltaMovement(pull.x, 0.35, pull.z);
						e.syncVelocity = true;
					}
				}
			}
		}
	}

	/** Semut Pembantai: saat sekarat, sekali saja, menyemangati semua monster di dekatnya. Bunuh cepat atau jauhkan. */
	public static final class KillerAnt extends CaveMob {
		private static final double CALL_RANGE = 14;
		private boolean called;

		public KillerAnt(EntityType<? extends KillerAnt> type, Level level) {
			super(type, level, new Move(9, 18, 0, 1, 8), new Move(20, 36, 0, 0, 0),
					new Voice(SoundEvents.SILVERFISH_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SILVERFISH_DEATH, 0.6f));
		}

		@Override
		protected boolean wantsSpecial(LivingEntity target, double gap) {
			return !called && getHealth() < getMaxHealth() * 0.5;
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == 0) {
				called = true;
			} else if (tick == special.hit()) {
				Fx.shock(server, position(), Element.RAGE, 5);
				Fx.sound(server, position(), SoundEvents.RAVAGER_ROAR, 1, 1.7f);
				for (CaveMob mob : level().getEntitiesOfClass(CaveMob.class, getBoundingBox().inflate(CALL_RANGE, 6, CALL_RANGE), LivingEntity::isAlive)) {
					mob.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1));
					mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0));
					Fx.burst(server, mob.getEyePosition().add(0, 0.4, 0), ModParticles.FURY, 3, 0.3, 0);
					if (mob.getTarget() == null) {
						mob.setTarget(getTarget());
					}
				}
			}
		}
	}

	/** Orc: berputar tiga kali dengan golok jagalnya sambil mendekat, lalu pusing. Tunggu putarannya habis, baru pukul. */
	public static final class Orc extends CaveMob {
		private static final int GAP = 8, SPINS = 3;
		private static final double REACH = 1.7;

		public Orc(EntityType<? extends Orc> type, Level level) {
			super(type, level, new Move(11, 22, 0, 1.4, 16), new Move(18, 60, 0, 3.5, 150),
					new Voice(SoundEvents.HOGLIN_AMBIENT, SoundEvents.HOGLIN_HURT, SoundEvents.HOGLIN_DEATH, 0.8f));
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			int since = tick - special.hit();
			if (tick == 2) {
				playSound(SoundEvents.HOGLIN_ANGRY, 1.3f, 0.7f);
			}
			if (since >= -2 && since <= GAP * (SPINS - 1)) {
				if (getTarget() != null) {
					Vec3 to = getTarget().position().subtract(position()).multiply(1, 0, 1);
					Vec3 step = gap(getTarget()) > 0.3 ? to.normalize().scale(0.2) : Vec3.ZERO;
					setDeltaMovement(step.x, getDeltaMovement().y, step.z);
				}
				if (since >= 0 && since % GAP == 0) {
					playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.6f);
					Fx.ring(server, position().add(0, 1, 0), REACH + 0.5, 14, ModParticles.DUST);
					strike(server, REACH, -1, 1.1, Element.STEEL);
				}
			} else if (since > GAP * SPINS && tick % 6 == 0) {
				Fx.burst(server, getEyePosition().add(0, 0.5, 0), ModParticles.SPARK, 2, 0.3, 0);
			}
		}
	}
}
