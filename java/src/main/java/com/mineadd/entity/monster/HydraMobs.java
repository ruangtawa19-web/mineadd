package com.mineadd.entity.monster;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Monster khusus dungeon Hydra, satu untuk tiap zona yang belum punya penghuni sendiri. */
public final class HydraMobs {
	private static final int WATER = 0x5FF0FF, BOLT = 0xFFF06E, VENOM = 0xDC5AFF, SNOW = 0xA8ECFF;

	private HydraMobs() {}

	/** Trenggiling Batu: menggelinding, memantul sekali ke arah mangsanya, lalu pusing. Selagi menggulung sisiknya menahan sebagian besar damage. */
	public static final class StonePangolin extends CaveMob {
		private static final int CURLED = 12, END = 40, DIZZY = 40;
		private static final float SHELL = 0.3f;
		private final Set<Entity> crushed = new HashSet<>();
		private boolean bounced;

		public StonePangolin(EntityType<? extends StonePangolin> type, Level level) {
			super(type, level, new Move(9, 18, 0, 1, 10), new Move(16, 56, 2, 10, 110),
					new Voice(SoundEvents.ARMADILLO_AMBIENT, SoundEvents.ARMADILLO_HURT, SoundEvents.ARMADILLO_DEATH, 0.6f));
		}

		public boolean curled() {
			return current() == special && tickInMove() > CURLED && tickInMove() <= END;
		}

		@Override
		public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
			return super.hurtServer(level, source, curled() && !source.is(DamageTypeTags.BYPASSES_ARMOR) ? amount * SHELL : amount);
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == 0) {
				crushed.clear();
				bounced = false;
			} else if (tick == CURLED) {
				playSound(SoundEvents.ARMADILLO_ROLL, 1.5f, 0.6f);
			} else if (tick >= special.hit() && tick < END) {
				Vec3 roll = forward().scale(0.7);
				setDeltaMovement(roll.x, getDeltaMovement().y, roll.z);
				Fx.debris(server, position(), 2, 0.3);
				for (LivingEntity e : victims(position(), 0.9)) {
					if (crushed.add(e) && harm(e, 1.4)) {
						Fx.hit(server, e.getBoundingBox().getCenter(), Element.STONE, 0.9);
						push(e, position(), 1);
					}
				}
				if (tick > special.hit() + 1 && horizontalCollision) {
					Fx.debris(server, position().add(forward().scale(0.6)), 14, 0.4);
					playSound(SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 1.4f, 0.7f);
					if (bounced || getTarget() == null) {
						setDeltaMovement(0, getDeltaMovement().y, 0);
						stopTriggeredAnim("act", "special");
						stagger(DIZZY);
						return;
					}
					bounced = true;
					crushed.clear();
					face(getTarget().position());
				}
			}
		}
	}

	/** Kepiting Karang: capit raksasanya menghantam lantai dan melepas ombak lurus ke depan. Lolosnya ke samping. */
	public static final class CoralCrab extends CaveMob {
		private static final int WAVE = 9;
		private static final double STEP = 0.95, WIDTH = 1.1;
		private final Set<Entity> swept = new HashSet<>();

		public CoralCrab(EntityType<? extends CoralCrab> type, Level level) {
			super(type, level, new Move(9, 18, 0, 1.2, 12), new Move(18, 36, 0, 7.5, 120),
					new Voice(SoundEvents.TURTLE_AMBIENT_LAND, SoundEvents.TURTLE_HURT, SoundEvents.TURTLE_DEATH, 0.5f));
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			Vec3 start = position().add(forward().scale(getBbWidth() / 2 + 0.4));
			int since = tick - special.hit();
			if (since == -3) {
				swept.clear();
				for (int i = 0; i < WAVE; i += 2) {
					warn(server, start.add(forward().scale(i * STEP)), WIDTH, 3 + i, WATER);
				}
			} else if (since == 0) {
				Fx.shock(server, start, Element.STONE, 1.6);
				Fx.shake(server, start, 12, 0.3f, 6);
				playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4f, 0.6f);
			}
			if (since >= 0 && since < WAVE) {
				Vec3 at = start.add(forward().scale(since * STEP));
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.PILLAR, at, WATER, 0.4f, 1.5f, 8);
				Fx.burst(server, at.add(0, 0.8, 0), ModParticles.FLAKE, 5, 0.5, 0.05);
				for (LivingEntity e : victims(at, WIDTH)) {
					if (hasLineOfSight(e) && swept.add(e) && harm(e, 1.4)) {
						Vec3 along = forward().scale(0.6);
						e.setDeltaMovement(along.x, 0.5, along.z);
						e.syncVelocity = true;
					}
				}
			}
		}
	}

	/** Kodok Wabah: lidahnya melesat lurus, menarik yang kena ke mulutnya, dan meracuninya. */
	public static final class PlagueToad extends CaveMob {
		private static final double TONGUE = 3.7, WIDTH = 0.5;

		public PlagueToad(EntityType<? extends PlagueToad> type, Level level) {
			super(type, level, new Move(9, 18, 0, 1, 12), new Move(14, 32, 1.4, 3.4, 100),
					new Voice(SoundEvents.FROG_AMBIENT, SoundEvents.FROG_HURT, SoundEvents.FROG_DEATH, 0.5f));
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == 2) {
				playSound(SoundEvents.FROG_LONG_JUMP, 1.2f, 0.4f);
			} else if (tick == special.hit()) {
				playSound(SoundEvents.FROG_TONGUE, 2, 0.6f);
				double reach = TONGUE + getBbWidth() / 2;
				for (LivingEntity e : victims(position(), reach)) {
					Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
					double ahead = to.dot(forward()), aside = to.subtract(forward().scale(ahead)).length();
					if (ahead > 0 && aside < WIDTH + e.getBbWidth() / 2 && hasLineOfSight(e) && harm(e, 0.9)) {
						e.addEffect(new MobEffectInstance(MobEffects.POISON, 80), this);
						Vec3 pull = to.scale(-0.28);
						e.setDeltaMovement(pull.x, 0.25, pull.z);
						e.syncVelocity = true;
						Fx.hit(server, e.getBoundingBox().getCenter(), Element.SPIRIT, 0.6);
					}
				}
			}
		}
	}

	/** Kera Salju: melempar bongkahan salju ke tempat mangsanya berdiri. Yang kena melambat dan membeku. */
	public static final class SnowApe extends CaveMob {
		private static final double GRAVITY = 0.05, RADIUS = 1.9;
		private Vec3 mark = Vec3.ZERO;

		public SnowApe(EntityType<? extends SnowApe> type, Level level) {
			super(type, level, new Move(10, 20, 0, 1.3, 14), new Move(20, 34, 3.2, 12, 110),
					new Voice(SoundEvents.PANDA_AMBIENT, SoundEvents.PANDA_HURT, SoundEvents.PANDA_DEATH, 0.6f));
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == 8) {
				Fx.burst(server, position().add(forward().scale(1)).add(0, 0.2, 0), ModParticles.FLAKE, 16, 0.5, 0.06);
				playSound(SoundEvents.SNOW.breakSound().orElseThrow().value(), 1.6f, 0.6f);
			} else if (tick == special.hit() - 4) {
				mark = getTarget() == null ? position().add(forward().scale(6)) : getTarget().position();
				face(mark);
			} else if (tick == special.hit()) {
				Vec3 from = getEyePosition().add(forward().scale(0.8)).add(0, 0.6, 0);
				Vec3 to = mark.subtract(from);
				double far = to.horizontalDistance(), time = Math.max(7, far / 0.65);
				Vec3 throwing = forward().scale(far / time).add(0, to.y / time + GRAVITY * time / 2, 0);
				playSound(SoundEvents.SNOWBALL_THROW, 1.4f, 0.4f);
				warn(server, mark, RADIUS, (int) time, SNOW);
				MobBolt bolt = MobBolt.hurl(this, from, throwing, Blocks.SNOW_BLOCK.defaultBlockState(), 0.5f, Element.FROST, ModParticles.FLAKE).falling(GRAVITY);
				bolt.then((level, victim) -> {
					Fx.shock(level, bolt.position(), Element.FROST, RADIUS);
					Fx.burst(level, bolt.position(), ModParticles.FLAKE, 24, 0.7, 0.1);
					Fx.sound(level, bolt.position(), SoundEvents.SNOW.breakSound().orElseThrow().value(), 2, 0.5f);
					for (LivingEntity e : victims(bolt.position(), RADIUS)) {
						if (harm(e, 1.3)) {
							e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), this);
							e.setTicksFrozen(e.getTicksRequiredToFreeze() + 40);
						}
					}
				});
			}
		}
	}

	/** Kambing Guntur: menandai tiga tempat berturut-turut di kaki mangsanya, lalu petir jatuh di situ. Terus bergerak. */
	public static final class StormIbex extends CaveMob {
		private static final int BOLTS = 3, APART = 5, NOTICE = 14;
		private static final double RADIUS = 1.4;
		private final Vec3[] marks = new Vec3[BOLTS];

		public StormIbex(EntityType<? extends StormIbex> type, Level level) {
			super(type, level, new Move(11, 22, 0, 1.4, 12), new Move(20, 40, 0, 12, 130),
					new Voice(SoundEvents.GOAT_AMBIENT, SoundEvents.GOAT_HURT, SoundEvents.GOAT_DEATH, 0.6f));
		}

		@Override
		protected void swing(ServerLevel server) {
			super.swing(server);
			playSound(SoundEvents.GOAT_RAM_IMPACT, 1.2f, 0.7f);
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == 2) {
				playSound(SoundEvents.GOAT_SCREAMING_PREPARE_RAM, 1.4f, 0.7f);
			}
			if (tick < special.hit() && tick % 3 == 0) {
				Fx.burst(server, getEyePosition().add(0, 0.9, 0), ModParticles.SPARK, 4, 0.4, 0.03);
			}
			for (int i = 0; i < BOLTS; i++) {
				int falls = special.hit() + i * APART;
				if (tick == falls - NOTICE) {
					marks[i] = getTarget() == null ? position().add(forward().scale(3 + i)) : getTarget().position();
					warn(server, marks[i], RADIUS, NOTICE, BOLT);
				} else if (tick == falls && marks[i] != null) {
					for (int y = 0; y < 24; y++) {
						Fx.burst(server, marks[i].add(0, y * 0.4, 0), ModParticles.SPARK, 2, 0.12, 0.02);
					}
					Fx.shock(server, marks[i], Element.STORM, RADIUS);
					Fx.sound(server, marks[i], SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 1.2f);
					victims(marks[i], RADIUS).forEach(e -> harm(e, 1.1));
				}
			}
		}
	}

	/** Anak Hydra: dua kepala mematuk bergantian. Jurusnya enam semburan bersilang yang meninggalkan genangan racun. */
	public static final class HydraSpawn extends CaveMob {
		private static final int SECOND = 16, SPITS = 6, APART = 4;

		public HydraSpawn(EntityType<? extends HydraSpawn> type, Level level) {
			super(type, level, new Move(9, 26, 0, 1.5, 10), new Move(18, 50, 3, 12, 130),
					new Voice(SoundEvents.RAVAGER_AMBIENT, SoundEvents.RAVAGER_HURT, SoundEvents.RAVAGER_DEATH, 1.6f));
		}

		@Override
		protected void attack(ServerLevel server, int tick) {
			if (tick == attack.hit() || tick == SECOND) {
				swing(server);
			}
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			int since = tick - special.hit();
			if (tick == 1) {
				playSound(SoundEvents.RAVAGER_ROAR, 0.8f, 1.8f);
			}
			if (since < 0 || since % APART != 0 || since / APART >= SPITS) {
				return;
			}
			int n = since / APART, side = n % 2 == 0 ? 1 : -1;
			if (getTarget() != null) {
				face(getTarget().position());
			}
			// Kepala kanan menyembur ke kiri dan sebaliknya, makin lama makin rapat ke mangsanya
			Vec3 right = new Vec3(-forward().z, 0, forward().x);
			Vec3 from = getEyePosition().add(forward().scale(0.8)).add(right.scale(0.45 * side));
			Vec3 aim = getTarget() == null ? forward() : getTarget().getBoundingBox().getCenter().subtract(from).normalize();
			Vec3 way = aim.yRot((float) Math.toRadians((SPITS - 1 - n) * 3 * side));
			playSound(SoundEvents.LLAMA_SPIT, 1.2f, 0.7f);
			MobBolt bolt = MobBolt.spit(this, from, way.scale(0.7), VENOM, 0.3f, Element.ARCANE, ModParticles.MOTE).falling(0.01);
			bolt.then((level, victim) -> {
				if (victim != null) {
					if (harm(victim, 0.6)) {
						victim.addEffect(new MobEffectInstance(MobEffects.POISON, 60), this);
					}
				} else {
					MobZone.spawn(this, bolt.position(), 1.1, 60, VENOM, ModParticles.MOTE, e -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 50), this));
				}
			});
		}
	}
}
