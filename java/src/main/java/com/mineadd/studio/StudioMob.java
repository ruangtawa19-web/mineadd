package com.mineadd.studio;

import net.minecraft.server.level.ServerLevel;
import com.mineadd.studio.skill.SkillGoal;
import com.mineadd.studio.skill.StudioSkill;
import net.minecraft.network.chat.Component;
import com.mineadd.entity.BossBars;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

/** Mob generik: semua angka dan animasinya datang dari paket Studio. */
public class StudioMob extends Monster implements GeoEntity {
	private static final String ATTACK = "attack";

	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	/** null kalau bukan bos. */
	private final ServerBossEvent bar;

	public StudioMob(EntityType<? extends StudioMob> type, Level level) {
		super(type, level);
		xpReward = def().xp();
		if (def().boss()) {
			setPersistenceRequired();
			bar = new ServerBossEvent(java.util.UUID.randomUUID(), BossBars.name(getDisplayName()), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
		} else {
			bar = null;
		}
	}

	public final StudioMobDef def() {
		return StudioContent.mob(getType());
	}

	static AttributeSupplier.Builder attributes(StudioMobDef def) {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, def.health())
				.add(Attributes.ATTACK_DAMAGE, def.attack())
				.add(Attributes.MOVEMENT_SPEED, def.speed())
				.add(Attributes.KNOCKBACK_RESISTANCE, def.knockbackResistance())
				.add(Attributes.FOLLOW_RANGE, def.followRange())
				// Mob besar melangkahi blok, tidak tersangkut di tiap tanjakan.
				.add(Attributes.STEP_HEIGHT, Math.clamp(def.shape().height() / 3, 0.6, 2));
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		if (!def().skills().isEmpty()) {
			goalSelector.addGoal(1, new SkillGoal(this));
		}
		goalSelector.addGoal(2, new AttackGoal());
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public void aiStep() {
		if (def().burnsInDaylight() && isAlive() && isSunBurnTick()) {
			igniteForSeconds(8);
		}
		super.aiStep();
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (bar != null) {
			bar.setProgress(getHealth() / getMaxHealth());
		}
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		if (bar != null) {
			bar.addPlayer(player);
		}
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		if (bar != null) {
			bar.removePlayer(player);
		}
	}

	@Override
	public void setCustomName(Component name) {
		super.setCustomName(name);
		if (bar != null) {
			bar.setName(BossBars.name(getDisplayName()));
		}
	}

	/** Sayap dan ekor keluar dari hitbox, jadi area gambarnya dilebarkan supaya mob tidak hilang di tepi layar. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(def().shape().reach());
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		StudioAnimations animations = def().animations();
		if (animations.idle() != null || animations.walk() != null) {
			RawAnimation idle = animations.idle() == null ? null : RawAnimation.begin().thenLoop(animations.idle());
			RawAnimation walk = animations.walk() == null ? idle : RawAnimation.begin().thenLoop(animations.walk());
			controllers.add(new AnimationController<>(this, "move", 5, state -> {
				RawAnimation next = state.getLimbSwingAmount() > 0.05f ? walk : idle;
				return next == null ? PlayState.STOP : state.setAndContinue(next);
			}));
		}
		if (!animations.attacks().isEmpty()) {
			AnimationController<StudioMob> attack = new AnimationController<>(this, ATTACK, 2, state -> PlayState.STOP);
			for (StudioAnimations.Attack a : animations.attacks()) {
				attack.triggerableAnim(a.name(), RawAnimation.begin().thenPlay(a.name()));
			}
			controllers.add(attack);
		}
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	public void playSkillAnimation(StudioSkill skill) {
		StudioAnimations.Attack animation = def().animations().forSkill(skill.kind());
		if (animation != null) {
			triggerAnim(ATTACK, animation.name());
		}
	}

	/** Damage masuk di tengah animasi, bukan di awal, jadi pemain sempat mundur menghindar. */
	private class AttackGoal extends MeleeAttackGoal {
		private int cooldown;
		private int windup;

		AttackGoal() {
			super(StudioMob.this, 1, true);
		}

		@Override
		public void stop() {
			super.stop();
			windup = 0;
		}

		@Override
		public void tick() {
			cooldown--;
			super.tick();
		}

		@Override
		protected boolean isTimeToAttack() {
			return cooldown <= 0;
		}

		@Override
		protected void checkAndPerformAttack(LivingEntity target) {
			if (windup > 0) {
				if (--windup == 0 && isWithinMeleeAttackRange(target)) {
					doHurtTarget(target);
				}
				return;
			}
			if (!canPerformAttack(target)) {
				return;
			}
			var attacks = def().animations().attacks();
			if (attacks.isEmpty()) {
				cooldown = 20;
				swing(InteractionHand.MAIN_HAND);
				doHurtTarget(target);
				return;
			}
			StudioAnimations.Attack attack = attacks.get(random.nextInt(attacks.size()));
			cooldown = Math.max(20, attack.ticks() + 5);
			windup = attack.hitTick();
			triggerAnim(ATTACK, attack.name());
		}
	}
}
