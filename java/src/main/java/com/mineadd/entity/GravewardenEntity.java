package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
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
import net.minecraft.world.phys.Vec3;

/** Minibos lantai pertama. Memukul jarak dekat, lalu menghantam tanah tiap 8 detik. */
public class GravewardenEntity extends Monster {
	private final ServerBossEvent bar =
			new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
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
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AriaEntity.class, false));
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		bar.setProgress(getHealth() / getMaxHealth());
		if (!(level() instanceof ServerLevel server) || Showcase.isRunning(server)) {
			return;
		}
		slamTimer--;
		if (slamTimer == Balance.SLAM_WINDUP) {
			// Aba-aba: cincin di tanah selama 1 detik supaya pemain sempat mundur.
			Fx.sound(server, position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 0.7f);
		}
		if (slamTimer <= Balance.SLAM_WINDUP && slamTimer > 0 && slamTimer % 4 == 0) {
			Fx.ring(server, position().add(0, 0.15, 0), Balance.SLAM_RADIUS, 32, ParticleTypes.SOUL_FIRE_FLAME);
		}
		if (slamTimer <= 0) {
			slamTimer = Balance.SLAM_INTERVAL;
			slam(server);
		}
	}

	private void slam(ServerLevel server) {
		// Pecahan lantai yang diinjak, terlempar ke atas.
		BlockParticleOption debris = new BlockParticleOption(ParticleTypes.BLOCK, server.getBlockState(getOnPos()));
		Fx.burst(server, position().add(0, 0.3, 0), debris, 80, 1.6, 0.3);
		Fx.ring(server, position().add(0, 0.3, 0), Balance.SLAM_RADIUS * 0.7, 40, debris);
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
		bar.setName(getDisplayName());
	}

	@Override
	public boolean canChangeDimensions(Level from, Level to) {
		return false;
	}
}
