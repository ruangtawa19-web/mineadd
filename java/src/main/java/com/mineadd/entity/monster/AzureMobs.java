package com.mineadd.entity.monster;

import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lantai 1 dan 2: tempat belajar, tiap mob mengajarkan satu cara menghindar. */
public final class AzureMobs {
	private static final int BLUE = 0x5FC8FF, DUST = 0xC9B48A;

	private AzureMobs() {}

	/** Penambang Tersesat, versi lain zombie: beliungnya menghantam tanah di depannya. */
	public static final class LostMiner extends CaveMob {
		private static final double RADIUS = 2.4;

		public LostMiner(EntityType<? extends LostMiner> type, Level level) {
			super(type, level, new Move(10, 20, 0, 1.1, 14), new Move(22, 44, 0, 3, 120),
					new Voice(SoundEvents.ZOMBIE_AMBIENT, SoundEvents.ZOMBIE_HURT, SoundEvents.ZOMBIE_DEATH, 0.85f));
		}

		private Vec3 mark = Vec3.ZERO;

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == special.hit() - 14) {
				mark = position().add(forward().scale(2));
				warn(server, mark, RADIUS, 14, BLUE);
			} else if (tick > special.hit() - 14 && tick < special.hit()) {
				face(mark);
			} else if (tick == special.hit()) {
				Fx.shock(server, mark, Element.STONE, RADIUS);
				Fx.debris(server, mark, 24, 1);
				Fx.boom(server, mark, 0.3f);
				for (LivingEntity e : victims(mark, RADIUS)) {
					if (hasLineOfSight(e) && harm(e, 1.6)) {
						push(e, position(), 0.9);
					}
				}
			}
		}
	}

	/** Pemanah Serpih, versi lain skeleton: menjaga jarak, jurusnya kipas lima serpih. */
	public static final class ShardArcher extends CaveMob {
		public ShardArcher(EntityType<? extends ShardArcher> type, Level level) {
			super(type, level, new Move(16, 25, 0, 14, 30), new Move(24, 38, 0, 10, 140),
					new Voice(SoundEvents.SKELETON_AMBIENT, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH, 1.15f));
		}

		@Override
		protected double keepAway() {
			return 4.5;
		}

		@Override
		protected void attack(ServerLevel server, int tick) {
			if (tick == attack.hit()) {
				shoot(0, 1);
			}
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick < special.hit() && tick % 4 == 0) {
				Fx.burst(server, muzzle(), ModParticles.SHARD, 2, 0.3, 0.02);
			} else if (tick == special.hit()) {
				for (int i = -2; i <= 2; i++) {
					shoot(i * 13, 0.8);
				}
			}
		}

		private void shoot(double degrees, double factor) {
			Vec3 aim = getTarget() == null ? forward() : getTarget().getBoundingBox().getCenter().subtract(muzzle()).normalize();
			// Naik turunnya mengikuti sasaran, arah mendatarnya tetap yang sudah dikunci
			Vec3 way = forward().scale(aim.horizontalDistance()).add(0, aim.y, 0).yRot((float) Math.toRadians(degrees));
			MobBolt.shoot(this, way.scale(0.85), BLUE, 0.22f, Element.FROST, ModParticles.SHARD, factor);
			playSound(SoundEvents.AMETHYST_BLOCK.hitSound().orElseThrow().value(), 1.2f, 1.4f);
		}
	}

	/** Kelinci Tanduk: menyeruduk lurus. Kalau menabrak dinding, pusing dan bisa dipukul bebas. */
	public static final class HornRabbit extends CaveMob {
		private static final int END = 30, DIZZY = 50;
		private final Set<Entity> gored = new HashSet<>();

		public HornRabbit(EntityType<? extends HornRabbit> type, Level level) {
			super(type, level, new Move(7, 16, 0, 0.9, 12), new Move(18, 38, 2, 9, 90),
					new Voice(SoundEvents.RABBIT_AMBIENT, SoundEvents.RABBIT_HURT, SoundEvents.RABBIT_DEATH, 0.7f));
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == 0) {
				gored.clear();
				playSound(SoundEvents.RABBIT_ATTACK, 1, 0.6f);
			} else if (tick < special.hit() && tick % 3 == 0) {
				Fx.burst(server, position().subtract(forward().scale(0.5)).add(0, 0.1, 0), ModParticles.DUST, 2, 0.1, 0.03);
			} else if (tick >= special.hit() && tick < END) {
				Vec3 dash = forward().scale(0.75);
				setDeltaMovement(dash.x, getDeltaMovement().y, dash.z);
				Fx.burst(server, position().add(0, 0.2, 0), ModParticles.DUST, 1, 0.1, 0.02);
				for (LivingEntity e : victims(position(), 0.8)) {
					if (gored.add(e) && harm(e, 1.7)) {
						Fx.hit(server, e.getBoundingBox().getCenter(), Element.STEEL, 0.8);
						push(e, position(), 1);
					}
				}
				if (tick > special.hit() + 1 && horizontalCollision) {
					Fx.debris(server, position().add(forward().scale(0.5)), 10, 0.3);
					Fx.burst(server, getEyePosition().add(0, 0.6, 0), ModParticles.SPARK, 5, 0.25, 0);
					playSound(SoundEvents.STONE.breakSound().orElseThrow().value(), 1.2f, 0.8f);
					stagger(DIZZY);
				}
			}
		}
	}

	/** Goblin Gua: menusuk lalu kabur, dan melempar kantong debu yang membutakan sebentar. */
	public static final class CaveGoblin extends CaveMob {
		private static final double GRAVITY = 0.04;

		public CaveGoblin(EntityType<? extends CaveGoblin> type, Level level) {
			super(type, level, new Move(7, 15, 0, 0.9, 6), new Move(14, 26, 3, 9, 160),
					new Voice(SoundEvents.PILLAGER_AMBIENT, SoundEvents.PILLAGER_HURT, SoundEvents.PILLAGER_DEATH, 1.7f));
		}

		@Override
		protected void swing(ServerLevel server) {
			super.swing(server);
			fleeFor(45);
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick != special.hit()) {
				return;
			}
			Vec3 to = getTarget() == null ? forward().scale(5) : getTarget().position().subtract(muzzle());
			double time = Math.max(6, to.horizontalDistance() / 0.55);
			Vec3 throwing = forward().scale(to.horizontalDistance() / time).add(0, to.y / time + GRAVITY * time / 2, 0);
			playSound(SoundEvents.SNOWBALL_THROW, 1, 0.7f);
			MobBolt bolt = MobBolt.shoot(this, throwing, DUST, 0.35f, Element.STONE, ModParticles.DUST, 0).falling(GRAVITY);
			bolt.then((level, victim) -> {
				Fx.burst(level, bolt.position(), ModParticles.DUST, 24, 0.8, 0.05);
				for (LivingEntity e : victims(bolt.position(), 1.8)) {
					harm(e, 0.5);
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45), this);
				}
			});
		}
	}
}
