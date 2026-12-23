package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerBossEvent;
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

/** Minibos lantai pertama. Mengayun palu di depannya, lalu menghantam tanah tiap 8 detik. Modelnya dari java/models. */
public class GravewardenEntity extends Monster implements GeoEntity {
	private static final String ATTACK = "attack", SWING = "attack_swing", SLAM = "attack_slam", ARRIVE = "emerge";
	/** Saat palu lewat di depan badan dan panjang gerakan ayunannya, dalam tick. */
	private static final int SWING_HIT = 11, SWING_LENGTH = 24;
	private static final double SWING_REACH = 4.2;

	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	private final ServerBossEvent bar =
			new ServerBossEvent(BossBars.name(getDisplayName()), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
	private int slamTimer = Balance.SLAM_INTERVAL;

	public GravewardenEntity(EntityType<? extends GravewardenEntity> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		xpReward = 80;
	}

	public static AttributeSupplier.Builder attributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, Balance.BOSS_HEALTH)
				.add(Attributes.ATTACK_DAMAGE, Balance.BOSS_DAMAGE)
				.add(Attributes.MOVEMENT_SPEED, 0.26)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
				.add(Attributes.FOLLOW_RANGE, 40);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new SwingGoal());
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, CompanionEntity.class, false));
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		bar.setProgress(getHealth() / getMaxHealth());
		if (!(level() instanceof ServerLevel server) || Showcase.isRunning(server)) {
			return;
		}
		if (getTarget() == null && slamTimer > Balance.SLAM_WINDUP) {
			return;
		}
		slamTimer--;
		if (slamTimer <= Balance.SLAM_WINDUP) {
			getNavigation().stop();
		}
		if (slamTimer == Balance.SLAM_WINDUP) {
			triggerAnim(ATTACK, SLAM);
			// Aba-aba: cincin di tanah selama 1 detik supaya pemain sempat mundur.
			Fx.sound(server, position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 0.7f);
			Fx.ring(server, position().add(0, 0.6, 0), Balance.SLAM_RADIUS * 0.8, 12, ModParticles.GRAVE_HAND);
		}
		if (slamTimer <= Balance.SLAM_WINDUP && slamTimer > 0 && slamTimer % 4 == 0) {
			Fx.ring(server, position().add(0, 0.15, 0), Balance.SLAM_RADIUS, 16, ModParticles.WISP);
		}
		if (slamTimer <= 0) {
			slamTimer = Balance.SLAM_INTERVAL;
			slam(server);
		}
	}

	private void slam(ServerLevel server) {
		Fx.debris(server, position(), 60, 1.6);
		Fx.burst(server, position().add(0, 0.3, 0), ModParticles.BONE, 10, 1.4, 0.1);
		Fx.ring(server, position().add(0, 0.3, 0), Balance.SLAM_RADIUS * 0.7, 24, ModParticles.RUBBLE);
		Fx.shock(server, position(), Element.SOUL, Balance.SLAM_RADIUS);
		Fx.shock(server, position(), Element.STONE, Balance.SLAM_RADIUS * 0.7);
		Fx.sound(server, position(), SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.6f);
		Fx.sound(server, position(), SoundEvents.IRON_GOLEM_HURT, 2, 0.5f);
		Fx.shake(server, position(), 24, 0.35f, 10);
		for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class,
				getBoundingBox().inflate(Balance.SLAM_RADIUS), e -> !(e instanceof Enemy) && e.isAlive())) {
			if (e.distanceToSqr(this) > Balance.SLAM_RADIUS * Balance.SLAM_RADIUS) {
				continue;
			}
			if (e.hurt(damageSources().mobAttack(this), Balance.SLAM_DAMAGE)) {
				Vec3 away = e.position().subtract(position());
				e.knockback(1.4, -away.x, -away.z);
			}
		}
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		boolean helper = source.getEntity() instanceof CompanionEntity || source.getEntity() instanceof GuardianEntity;
		boolean ultimate = level() instanceof ServerLevel server && Showcase.isRunning(server);
		return super.hurt(source, helper && !ultimate ? amount * Balance.BOSS_FROM_COMPANION : amount);
	}

	/** Bangkit dari tanah, lihat GravewardenArrival. */
	public void playArrival() {
		triggerAnim(ATTACK, ARRIVE);
	}

	/** Ayunan mengenai semua yang ada di depan, bukan hanya sasarannya. */
	private void swingHit() {
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.5f);
		Vec3 front = Vec3.directionFromRotation(0, yBodyRot);
		for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SWING_REACH, 1, SWING_REACH),
				e -> !(e instanceof Enemy) && e.isAlive())) {
			Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
			if (to.length() < SWING_REACH && (to.length() < 1.2 || to.normalize().dot(front) > 0.2)) {
				if (doHurtTarget(e) && level() instanceof ServerLevel server) {
					Fx.hit(server, e.getBoundingBox().getCenter(), Element.SOUL, 0.9);
				}
			}
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk");
		RawAnimation death = RawAnimation.begin().thenPlayAndHold("death");
		controllers.add(new AnimationController<>(this, "move", 5, state ->
				state.setAndContinue(isDeadOrDying() ? death : state.getLimbSwingAmount() > 0.05f ? walk : idle)));
		controllers.add(new AnimationController<>(this, ATTACK, 3, state -> PlayState.STOP)
				.triggerableAnim(SWING, RawAnimation.begin().thenPlay(SWING))
				.triggerableAnim(ARRIVE, RawAnimation.begin().thenPlay(ARRIVE))
				.triggerableAnim(SLAM, RawAnimation.begin().thenPlay(SLAM)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	/** Palu dan peti mati keluar jauh dari hitbox. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(2.5);
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bar.removePlayer(player);
	}

	@Override
	public void setCustomName(Component name) {
		super.setCustomName(name);
		bar.setName(BossBars.name(getDisplayName()));
	}

	@Override
	public boolean canChangeDimensions(Level from, Level to) {
		return false;
	}

	/** Kena di tengah ayunan, bukan di awal, jadi pemain sempat mundur menghindar. */
	private class SwingGoal extends MeleeAttackGoal {
		private int tick;

		SwingGoal() {
			super(GravewardenEntity.this, 1, true);
		}

		@Override
		public void stop() {
			super.stop();
			tick = 0;
		}

		@Override
		protected void checkAndPerformAttack(LivingEntity target) {
			if (tick > 0) {
				tick++;
				if (tick == SWING_HIT) {
					swingHit();
				} else if (tick > SWING_LENGTH) {
					tick = 0;
				}
			} else if (slamTimer > Balance.SLAM_WINDUP + SWING_LENGTH && slamTimer < Balance.SLAM_INTERVAL - 20
					&& distanceTo(target) < SWING_REACH - 0.6 && getSensing().hasLineOfSight(target)) {
				tick = 1;
				triggerAnim(ATTACK, SWING);
			}
		}
	}
}
