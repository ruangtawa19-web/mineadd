package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.showcase.Showcase;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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

/**
 * Pendamping pemain: mengikuti, menyerang monster di sekitarnya, dan punya satu ultimate.
 * Tiap tokoh hanya mengisi skill dan ultimate-nya; model dan animasinya dari java/models.
 */
public abstract class CompanionEntity extends PathfinderMob implements GeoEntity {
	private static final String ACTION = "action", CAST = "cast", ULTIMATE = "ultimate";

	/** Jangkauan skill, jeda antar skill, dan tick animasi "cast" saat pukulannya mengenai. */
	protected record Skill(double range, int interval, int... hits) {}

	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	private final Skill skill;
	private LivingEntity castTarget;
	private int castTick;
	private int cooldown;
	private float mana = 100, energy = 100;
	/** Sedang lari menyelamatkan diri atas perintah cerita: tidak bertarung dan tidak mengekor pemain. */
	private boolean fleeing;

	protected CompanionEntity(EntityType<? extends CompanionEntity> type, Level level, Skill skill) {
		super(type, level);
		this.skill = skill;
		cooldown = skill.interval / 2;
		setPersistenceRequired();
	}

	protected static AttributeSupplier.Builder attributes(double health, double speed) {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, health)
				.add(Attributes.MOVEMENT_SPEED, speed)
				.add(Attributes.FOLLOW_RANGE, 32);
	}

	/** Pukulan ke-n dari skill dasar mengenai sekarang. */
	protected abstract void strike(ServerLevel level, LivingEntity target, int hit);

	/** false = belum bisa, misalnya ultimate lain masih berjalan. */
	public abstract boolean castUltimate(ServerLevel level, LivingEntity target);

	/** Petarung jarak dekat mendatangi musuh; penyihir mengambil tempat di samping, tidak di depan pemain. */
	private boolean melee() {
		return skill.range < 6;
	}

	/** Petarung fisik terutama memakai energi, penyihir terutama memakai mana. */
	protected boolean physical() {
		return melee();
	}

	/** Bayar satu skill: penuh dari sumber utamanya, sepertiganya dari yang lain. */
	private boolean pay() {
		float cost = Math.min(60, skill.interval / 20f * Balance.COMPANION_COST), fromMana = physical() ? cost / 3 : cost, fromEnergy = physical() ? cost : cost / 3;
		if (mana < fromMana || energy < fromEnergy) {
			return false;
		}
		mana -= fromMana;
		energy -= fromEnergy;
		return true;
	}

	/** Lari ke titik ini, tidak peduli musuh. */
	public void flee(Vec3 to, double speed) {
		if (!fleeing) {
			fleeing = true;
			castTarget = null;
			setAggressive(false);
		}
		getNavigation().moveTo(to.x, to.y, to.z, speed);
	}

	/** Diam di tempat atas perintah cerita, tetap tidak mengekor pemain. */
	public void stand() {
		fleeing = true;
		getNavigation().stop();
	}

	public void stopFleeing() {
		fleeing = false;
		getNavigation().stop();
	}

	/** 0 sampai 1. */
	public float mana() {
		return mana / 100;
	}

	/** 0 sampai 1. */
	public float energy() {
		return energy / 100;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new EngageGoal());
		goalSelector.addGoal(2, new FollowPlayerGoal());
		goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		if (tickCount % 20 == 0) {
			heal(1);
		}
		mana = Math.min(100, mana + Balance.COMPANION_REGEN / 20);
		energy = Math.min(100, energy + Balance.COMPANION_REGEN / 20);
		if (performing() || fleeing) {
			castTarget = null;
			setAggressive(false);
			return;
		}
		if (castTarget != null && level() instanceof ServerLevel server) {
			tickCast(server);
			return;
		}
		if (isAggressive() && cooldown < skill.interval - 10) {
			setAggressive(false); // sisa gerakan "cast" setelah pukulan terakhir sudah selesai
		}
		if (--cooldown <= 0) {
			castTarget = chooseTarget(skill.range);
			if (castTarget != null && !pay()) {
				castTarget = null; // kehabisan tenaga, tunggu pulih
			}
			cooldown = castTarget == null ? 10 : skill.interval; // belum ada target, cek lagi setengah detik kemudian
			castTick = 0;
			if (castTarget != null) {
				setAggressive(true);
				triggerAnim(ACTION, CAST);
			}
		}
	}

	/** Sasaran skill dasar; null = belum ada. Penyembuh memilih teman. */
	protected LivingEntity chooseTarget(double range) {
		return nearestEnemy(range);
	}

	/** Selama menyerang, badan di client ikut arah serangan. Aslinya badan hanya mengekor kepala, sampai 75 derajat meleset. */
	@Override
	protected float tickHeadTurn(float yaw, float step) {
		if (!isAggressive()) {
			return super.tickHeadTurn(yaw, step);
		}
		yBodyRot = yHeadRot = getYRot();
		return step;
	}

	private LivingEntity nearestEnemy(double range) {
		return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range),
						e -> e instanceof Enemy && e.isAlive() && hasLineOfSight(e)).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
	}

	private void tickCast(ServerLevel server) {
		lookAt(castTarget, 180, 180);
		yBodyRot = getYRot();
		castTick++;
		for (int i = 0; i < skill.hits.length; i++) {
			if (castTick == skill.hits[i] && castTarget.isAlive() && castTarget.level() == server) {
				strike(server, castTarget, i);
			}
		}
		if (castTick >= skill.hits[skill.hits.length - 1]) {
			castTarget = null;
		}
	}

	public void playUltimate() {
		castTarget = null;
		mana = energy = 0; // seluruh tenaganya keluar di sini
		triggerAnim(ACTION, ULTIMATE);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		RawAnimation idle = RawAnimation.begin().thenLoop("idle"), walk = RawAnimation.begin().thenLoop("walk");
		controllers.add(new AnimationController<>(this, "move", 4, state ->
				state.setAndContinue(state.getLimbSwingAmount() > 0.05f ? walk : idle)));
		controllers.add(new AnimationController<>(this, ACTION, 2, state -> PlayState.STOP)
				.triggerableAnim(CAST, RawAnimation.begin().thenPlay(CAST))
				.triggerableAnim(ULTIMATE, RawAnimation.begin().thenPlay(ULTIMATE)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	/** Topi, perisai, dan pedang keluar dari hitbox. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(1.5);
	}

	/** Sedang menampilkan ultimate-nya sendiri. Pendamping lain tetap bertarung. */
	protected final boolean performing() {
		return Showcase.performs(this);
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
		if (source.getEntity() instanceof Player || level() instanceof ServerLevel server && Showcase.isRunning(server)) {
			return false;
		}
		return super.hurt(source, amount);
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	/** Petarung jarak dekat mengejar monster, asalkan tidak meninggalkan pemain. */
	private final class EngageGoal extends Goal {
		private LivingEntity enemy;

		EngageGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			enemy = fleeing ? null : nearestEnemy(melee() ? 10 : 14);
			return enemy != null && nearPlayer();
		}

		@Override
		public boolean canContinueToUse() {
			return !fleeing && enemy.isAlive() && enemy.level() == level() && nearPlayer();
		}

		private boolean nearPlayer() {
			Player player = level().getNearestPlayer(enemy, 48);
			return player == null ? melee() : player.distanceToSqr(enemy) < 18 * 18;
		}

		@Override
		public void stop() {
			getNavigation().stop();
		}

		@Override
		public void tick() {
			getLookControl().setLookAt(enemy, 30, 30);
			if (tickCount % 5 != 0) {
				return;
			}
			Vec3 spot = place();
			double off = position().subtract(spot).horizontalDistanceSqr();
			if (off < 1) {
				getNavigation().stop();
			} else if (off > 2 * 2 || !getNavigation().isDone()) {
				getNavigation().moveTo(spot.x, spot.y, spot.z, 1.25);
			}
		}

		/** Tempat sendiri di sekeliling musuh. Garis dari pemain ke musuh dibiarkan kosong supaya bidikannya tidak tertutup. */
		private Vec3 place() {
			List<CompanionEntity> team = level().getEntitiesOfClass(CompanionEntity.class, enemy.getBoundingBox().inflate(20),
					c -> c.isAlive() && c.melee() == melee());
			team.sort(Comparator.comparingInt(Entity::getId));
			int slot = Math.max(0, team.indexOf(CompanionEntity.this));
			double angle = ((melee() ? 45 : 55) + slot / 2 * 35) * (slot % 2 == 0 ? 1 : -1);
			Player player = level().getNearestPlayer(enemy, 48);
			Vec3 from = (player == null ? position() : player.position()).subtract(enemy.position()).multiply(1, 0, 1);
			double radius = melee() ? enemy.getBbWidth() / 2 + 1.3 : Math.min(7, skill.range * 0.7);
			return enemy.position().add((from.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : from.normalize())
					.yRot((float) Math.toRadians(angle)).scale(radius));
		}
	}

	/** Tempat berjaga di kiri dan kanan pemain. Sisi kanan lebih jauh karena kameranya di atas bahu kanan. */
	private Vec3 flank(Player player) {
		List<CompanionEntity> team = level().getEntitiesOfClass(CompanionEntity.class, player.getBoundingBox().inflate(48), Entity::isAlive);
		team.sort(Comparator.comparingInt(Entity::getId));
		int slot = Math.max(0, team.indexOf(this)), row = slot / 2;
		double side = slot % 2 == 0 ? -3.4 - row % 2 * 1.5 : 4.6 + row % 2 * 1.5;
		return player.position().add(Vec3.directionFromRotation(0, player.getYRot() + 90).scale(side))
				.add(Vec3.directionFromRotation(0, player.getYRot()).scale(2.5 - row * 1.5));
	}

	/** Berdiri di antara kamera bahu dan yang sedang dilihat pemain. */
	public final boolean blocksView(Player player) {
		Vec3 to = position().subtract(player.position());
		double ahead = to.dot(Vec3.directionFromRotation(0, player.getYRot())), side = to.dot(Vec3.directionFromRotation(0, player.getYRot() + 90));
		return ahead > -4.5 && ahead < 8 && side > -1.3 && side < 2.3;
	}

	/** Menyusul saat pemain lebih dari 7 blok, dan menyingkir ke samping saat menutupi pandangannya. */
	private final class FollowPlayerGoal extends Goal {
		private static final int GIVE_UP = 60;
		private Player player;
		private Vec3 spot;
		private int repath, age;

		FollowPlayerGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			player = level().getNearestPlayer(CompanionEntity.this, 48);
			return !fleeing && player != null && !player.isSpectator() && (distanceToSqr(player) > 7 * 7 || blocksView(player));
		}

		@Override
		public boolean canContinueToUse() {
			double distance = distanceToSqr(player);
			return !fleeing && player.isAlive() && player.level() == level() && distance < 48 * 48 && (distance > 7 * 7
					|| age < GIVE_UP && position().subtract(spot).horizontalDistanceSqr() > 1);
		}

		@Override
		public void start() {
			repath = age = 0;
			spot = flank(player);
		}

		@Override
		public void stop() {
			getNavigation().stop();
		}

		@Override
		public void tick() {
			age += 2; // goal hanya berjalan tiap dua tick
			getLookControl().setLookAt(player, 10, getMaxHeadXRot());
			if (--repath <= 0) {
				repath = adjustedTickDelay(10);
				spot = flank(player);
				getNavigation().moveTo(spot.x, spot.y, spot.z, 1.15);
			}
		}
	}
}
