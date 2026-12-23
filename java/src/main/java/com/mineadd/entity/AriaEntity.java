package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Aria, penyihir bintang. Mengikuti pemain terdekat dan menembak monster dari jauh. Modelnya dari java/models. */
public class AriaEntity extends PathfinderMob implements GeoEntity {
	private static final String ACTION = "action", CAST = "cast", STARFALL = "starfall";
	/** Tick saat tongkat menusuk ke depan di animasi. */
	private static final int CAST_HIT = 6;

	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	private LivingEntity castTarget;
	private int castTick;
	private int skillCooldown = Balance.ARIA_SKILL_INTERVAL / 2;

	public AriaEntity(EntityType<? extends AriaEntity> type, Level level) {
		super(type, level);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder attributes() {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, Balance.ARIA_HEALTH)
				.add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.FOLLOW_RANGE, 32);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new FollowPlayerGoal(this));
		goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		if (tickCount % 20 == 0) {
			heal(1);
		}
		if (castTarget != null && level() instanceof ServerLevel server) {
			tickCast(server);
		}
		if (skillCooldown > 0) {
			skillCooldown--;
		} else if (castSparkLance()) {
			skillCooldown = Balance.ARIA_SKILL_INTERVAL;
		} else {
			skillCooldown = 10; // belum ada target, cek lagi setengah detik kemudian
		}
	}

	/** Skill dasar "Tombak Percikan": sinar ke monster terdekat yang terlihat. */
	private boolean castSparkLance() {
		LivingEntity target = level().getEntitiesOfClass(LivingEntity.class,
						getBoundingBox().inflate(Balance.ARIA_SKILL_RANGE),
						e -> e instanceof Enemy && e.isAlive() && hasLineOfSight(e)).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		if (target == null) {
			return false;
		}
		castTarget = target;
		castTick = CAST_HIT;
		triggerAnim(ACTION, CAST);
		return true;
	}

	private void tickCast(ServerLevel server) {
		lookAt(castTarget, 180, 180);
		yBodyRot = getYRot();
		if (--castTick > 0) {
			return;
		}
		if (castTarget.isAlive() && castTarget.level() == server) {
			// Ujung tongkat: di depan dada, sedikit ke kanan.
			Vec3 front = Vec3.directionFromRotation(0, getYRot());
			Vec3 tip = position().add(front.scale(1.9)).add(-front.z * 0.3, 1.2, front.x * 0.3);
			Fx.line(server, tip, castTarget.getBoundingBox().getCenter());
			Fx.sound(server, position(), SoundEvents.EVOKER_CAST_SPELL, 1, 1.4f);
			castTarget.hurt(damageSources().indirectMagic(this, this), Balance.ARIA_SKILL_DAMAGE);
		}
		castTarget = null;
	}

	public void playStarfall() {
		castTarget = null;
		triggerAnim(ACTION, STARFALL);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk");
		controllers.add(new AnimationController<>(this, "move", 4, state ->
				state.setAndContinue(state.getLimbSwingAmount() > 0.05f ? walk : idle)));
		controllers.add(new AnimationController<>(this, ACTION, 2, state -> PlayState.STOP)
				.triggerableAnim(CAST, RawAnimation.begin().thenPlay(CAST))
				.triggerableAnim(STARFALL, RawAnimation.begin().thenPlay(STARFALL)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	/** Topi dan tongkat keluar dari hitbox. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(1.5);
	}

	/** Selama ultimate Aria diam di tempat, supaya tidak keluar dari kamera. */
	private boolean performing() {
		return level() instanceof ServerLevel server && Showcase.isRunning(server);
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || performing();
	}

	@Override
	public boolean isPushable() {
		return super.isPushable() && !performing();
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (source.getEntity() instanceof Player || performing()) {
			return false;
		}
		return super.hurt(source, amount);
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	/** Mulai jalan saat pemain lebih dari 7 blok, berhenti di 3 blok. */
	private static final class FollowPlayerGoal extends Goal {
		private final AriaEntity aria;
		private Player player;
		private int repath;

		FollowPlayerGoal(AriaEntity aria) {
			this.aria = aria;
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			player = aria.level().getNearestPlayer(aria, 48);
			return player != null && !player.isSpectator() && aria.distanceToSqr(player) > 7 * 7;
		}

		@Override
		public boolean canContinueToUse() {
			return player.isAlive() && player.level() == aria.level() && aria.distanceToSqr(player) > 3 * 3
					&& aria.distanceToSqr(player) < 48 * 48;
		}

		@Override
		public void start() {
			repath = 0;
		}

		@Override
		public void stop() {
			aria.getNavigation().stop();
		}

		@Override
		public void tick() {
			aria.getLookControl().setLookAt(player, 10, aria.getMaxHeadXRot());
			if (--repath <= 0) {
				repath = adjustedTickDelay(10);
				aria.getNavigation().moveTo(player, 1.15);
			}
		}
	}
}
