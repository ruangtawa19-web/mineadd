package com.mineadd.entity.monster;

import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Lantai 8: tiap mob menuntut satu jawaban, dari memutari perisai sampai membaca bayangan di lantai. */
public final class UmbraMobs {
	private static final int VIOLET = 0xB45CFF;

	private UmbraMobs() {}

	/** Ksatria Makam: perisainya menahan serangan dari depan, terbuka hanya saat dia sendiri menyerang. */
	public static final class GraveKnight extends CaveMob {
		private static final float BLOCKED = 0.25f;

		public GraveKnight(EntityType<? extends GraveKnight> type, Level level) {
			super(type, level, new Move(10, 21, 0, 1.6, 22), new Move(17, 30, 0, 3, 110),
					new Voice(SoundEvents.WITHER_SKELETON_AMBIENT, SoundEvents.WITHER_SKELETON_HURT, SoundEvents.WITHER_SKELETON_DEATH, 0.7f));
		}

		/** Serangan dari arah ini tertahan perisai. */
		public boolean guards(DamageSource source) {
			Vec3 from = source.getSourcePosition();
			if (from == null || isActing() || isNoAi() || source.is(DamageTypeTags.BYPASSES_SHIELD)) {
				return false;
			}
			return from.subtract(position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, yBodyRot)) > 0.35;
		}

		@Override
		public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
			if (level() instanceof ServerLevel server && guards(source)) {
				Fx.burst(server, muzzle().subtract(0, 0.6, 0), ModParticles.SPARK, 6, 0.3, 0.1);
				playSound(SoundEvents.SHIELD_BLOCK, 0.8f, 0.7f);
				amount *= BLOCKED;
			}
			return super.hurtServer(level, source, amount);
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == special.hit() - 3) {
				Vec3 lunge = forward().scale(0.9);
				setDeltaMovement(lunge.x, 0.1, lunge.z);
				playSound(SoundEvents.RAVAGER_ATTACK, 1, 0.7f);
			} else if (tick == special.hit()) {
				strike(server, 1.8, 0.2, 1.2, Element.SOUL);
				for (LivingEntity e : victims(position(), 2.6)) {
					if (e.hurtTime > 0 && e.getLastHurtByMob() == this) {
						push(e, position(), 1.6);
						e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), this);
					}
				}
				Fx.debris(server, position().add(forward()), 10, 0.5);
			}
		}
	}

	/** Bayangan Pemburu: tenggelam ke lantai lalu muncul di belakang mangsanya. Tempat munculnya berasap lebih dulu. */
	public static final class ShadeStalker extends CaveMob {
		private static final int SUNK = 10, RISE = 15;
		private Vec3 exit;
		private boolean sunk;

		public ShadeStalker(EntityType<? extends ShadeStalker> type, Level level) {
			super(type, level, new Move(8, 17, 0, 1.6, 12), new Move(22, 32, 1.5, 12, 120),
					new Voice(SoundEvents.ENDERMAN_AMBIENT, SoundEvents.PHANTOM_HURT, SoundEvents.PHANTOM_DEATH, 0.5f));
		}

		@Override
		public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
			return (!sunk || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurtServer(level, source, amount);
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			LivingEntity target = getTarget();
			if (tick == SUNK) {
				Fx.shadow(server, position().add(0, 0.3, 0), 12);
				playSound(SoundEvents.ENDERMAN_TELEPORT, 0.8f, 0.5f);
				sunk = true;
				exit = target == null ? null : behind(target);
			} else if (tick > SUNK && tick < RISE && exit != null) {
				Fx.burst(server, exit.add(0, 0.2, 0), ModParticles.SMOKE, 4, 0.3, 0.02);
			} else if (tick == RISE) {
				sunk = false;
				if (exit != null) {
					teleportTo(exit.x, exit.y, exit.z);
				}
				if (target != null) {
					face(target.position());
				}
				Fx.shadow(server, position().add(0, 0.5, 0), 14);
			} else if (tick == special.hit()) {
				Fx.cut(server, position().add(forward()).add(0, 1.2, 0), Element.SHADOW, 1.6, 45);
				strike(server, 2, 0.2, 1.4, Element.SHADOW);
			}
		}

		/** Titik kosong berlantai di belakang sasaran, atau null kalau tidak ada; dia muncul lagi di tempatnya. */
		private Vec3 behind(LivingEntity target) {
			for (double away : new double[] {2, 1.4, -2}) {
				Vec3 at = target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(away));
				if (level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at))
						&& !level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at.subtract(0, 0.6, 0)))) {
					return at;
				}
			}
			return null;
		}

		@Override
		protected void stagger(int ticks) {
			super.stagger(ticks);
			sunk = false;
		}

		@Override
		protected void customServerAiStep(ServerLevel level) {
			super.customServerAiStep(level);
			sunk &= isActing();
		}
	}

	/** Lentera Arwah: melayang menjaga jarak, bola arwahnya lambat tapi mengejar. Bisa disesatkan ke tiang. */
	public static final class SoulLantern extends CaveMob {
		private static final double RADIUS = 5;

		public SoulLantern(EntityType<? extends SoulLantern> type, Level level) {
			super(type, level, new Move(16, 26, 0, 13, 45), new Move(24, 38, 0, 3.5, 150),
					new Voice(SoundEvents.VEX_AMBIENT, SoundEvents.VEX_HURT, SoundEvents.VEX_DEATH, 0.6f));
			moveControl = new FlyingMoveControl(this, 15, true);
			setNoGravity(true);
		}

		@Override
		protected PathNavigation createNavigation(Level level) {
			return new FlyingPathNavigation(this, level);
		}

		@Override
		protected double keepAway() {
			return 4;
		}

		@Override
		public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
			return false;
		}

		@Override
		protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

		@Override
		protected void attack(ServerLevel server, int tick) {
			if (tick == attack.hit()) {
				Vec3 aim = getTarget() == null ? forward() : getTarget().getBoundingBox().getCenter().subtract(muzzle()).normalize();
				playSound(SoundEvents.SOUL_ESCAPE.value(), 1.6f, 0.8f);
				MobBolt.shoot(this, aim.scale(0.32), VIOLET, 0.45f, Element.SOUL, ModParticles.WISP, 1).chasing(getTarget(), 0.12);
			}
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == 4) {
				warn(server, position(), RADIUS, special.hit() - 4, VIOLET);
				playSound(SoundEvents.VEX_CHARGE, 1.4f, 0.5f);
			} else if (tick == special.hit()) {
				Fx.shock(server, position(), Element.SOUL, RADIUS);
				playSound(SoundEvents.GHAST_SCREAM, 0.7f, 0.6f);
				for (LivingEntity e : victims(position(), RADIUS)) {
					if (hasLineOfSight(e) && harm(e, 1.1)) {
						push(e, position(), 1.1);
						e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60), this);
					}
				}
			}
		}
	}

	/** Gargoyle: melompat lalu menghantam. Saat HP separuh, sekali saja, membatu: hampir kebal dan memulihkan diri. */
	public static final class Gargoyle extends CaveMob {
		private static final EntityDataAccessor<Boolean> STONE = SynchedEntityData.defineId(Gargoyle.class, EntityDataSerializers.BOOLEAN);
		private static final int LEAP = 12, STONE_TIME = 80;
		private static final double RADIUS = 3;
		private static final float STONE_DAMAGE = 0.2f, STONE_HEAL = 0.2f;
		private Vec3 mark = Vec3.ZERO;
		private int stone;
		private boolean rested;

		public Gargoyle(EntityType<? extends Gargoyle> type, Level level) {
			super(type, level, new Move(10, 21, 0, 1.3, 20), new Move(28, 42, 2, 9, 120),
					new Voice(SoundEvents.RAVAGER_AMBIENT, SoundEvents.STONE.breakSound().orElseThrow().value(), SoundEvents.RAVAGER_DEATH, 0.6f));
		}

		@Override
		protected void defineSynchedData(SynchedEntityData.Builder builder) {
			super.defineSynchedData(builder);
			builder.define(STONE, false);
		}

		@Override
		public boolean frozen() {
			return entityData.get(STONE);
		}

		@Override
		public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
			return super.hurtServer(level, source, frozen() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount * STONE_DAMAGE : amount);
		}

		@Override
		protected void customServerAiStep(ServerLevel level) {
			super.customServerAiStep(level);
			if (!(level() instanceof ServerLevel server)) {
				return;
			}
			if (!rested && !isActing() && getHealth() < getMaxHealth() * 0.5) {
				rested = true;
				stone = STONE_TIME;
				entityData.set(STONE, true);
				getNavigation().stop();
				Fx.debris(server, position(), 16, 0.8);
				playSound(SoundEvents.DEEPSLATE.placeSound().orElseThrow().value(), 1.6f, 0.5f);
			} else if (stone > 0) {
				getNavigation().stop();
				heal(getMaxHealth() * STONE_HEAL / STONE_TIME);
				if (stone % 8 == 0) {
					Fx.burst(server, getBoundingBox().getCenter(), ModParticles.WISP, 2, 0.6, 0.01);
				}
				if (--stone == 0) {
					entityData.set(STONE, false);
					Fx.debris(server, position().add(0, 0.8, 0), 20, 0.7);
					playSound(SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 1.6f, 0.5f);
				}
			}
		}

		@Override
		public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
			return false;
		}

		@Override
		protected void special(ServerLevel server, int tick) {
			if (tick == LEAP) {
				mark = getTarget() == null ? position().add(forward().scale(4)) : getTarget().position();
				face(mark);
				warn(server, mark, RADIUS, special.hit() - LEAP, VIOLET);
				Fx.debris(server, position(), 10, 0.6);
				playSound(SoundEvents.ENDER_DRAGON_FLAP, 1, 0.8f);
			}
			if (tick >= LEAP && tick < special.hit()) {
				// Lengkung tetap: naik di paruh pertama, turun di paruh kedua, tiba tepat saat animasinya mendarat
				face(mark);
				int left = special.hit() - tick;
				double half = (special.hit() - LEAP) / 2.0;
				Vec3 step = mark.subtract(position()).scale(1.0 / left);
				setDeltaMovement(step.x, 0.42 * (left - half) / half + (left <= half ? step.y : 0), step.z);
			} else if (tick == special.hit()) {
				setDeltaMovement(0, -0.6, 0);
				Fx.shock(server, position(), Element.STONE, RADIUS);
				Fx.debris(server, position(), 28, 1.2);
				Fx.boom(server, position(), 0.6f);
				strike(server, RADIUS - getBbWidth() / 2, -1, 1.5, Element.STONE);
			}
		}
	}
}
