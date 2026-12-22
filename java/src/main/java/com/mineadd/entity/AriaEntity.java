package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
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

/** Aria, penyihir bintang. Mengikuti pemain terdekat dan menembak monster dari jauh. */
public class AriaEntity extends PathfinderMob {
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
		if (target == null || !(level() instanceof ServerLevel server)) {
			return false;
		}
		lookAt(target, 180, 180);
		swing(InteractionHand.MAIN_HAND);
		Fx.line(server, getEyePosition(), target.getBoundingBox().getCenter());
		Fx.sound(server, position(), SoundEvents.EVOKER_CAST_SPELL, 1, 1.4f);
		target.hurt(damageSources().indirectMagic(this, this), Balance.ARIA_SKILL_DAMAGE);
		return true;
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
