package com.mineadd.entity.monster;

import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GuardianEntity;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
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
 * Dasar semua monster gua: mengejar, satu serangan biasa, dan satu jurus dengan aba-aba. Damage baru kena di tick
 * tertentu dari animasinya dan arahnya dikunci sedikit sebelum itu, jadi semuanya bisa dihindari.
 * Tidak ada yang merusak blok. Angka HP dan damage ada di ModMonsters, animasinya di java/models.
 */
public abstract class CaveMob extends Monster implements GeoEntity {
	/** hit dan length dalam tick dan mengikuti animasinya; min dan max jarak ke sasaran; rest jeda sebelum bisa dipakai lagi. */
	public record Move(int hit, int length, double min, double max, int rest) {}

	public record Voice(SoundEvent ambient, SoundEvent hurt, SoundEvent death, float pitch) {}

	private static final String ACT = "act", ATTACK = "attack", SPECIAL = "special";
	/** Arah serangan berhenti mengikuti sasaran sekian tick sebelum kena. */
	private static final int LOCK = 4;

	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	protected final Move attack, special;
	private final Voice voice;
	private Move move;
	private int moveTick, pause, flee;
	/** Sisa tick sebelum jurus siap. Baru berkurang saat bertarung, supaya pertemuan tidak dibuka dengan jurus. */
	private int recharge = 50;

	protected CaveMob(EntityType<? extends CaveMob> type, Level level, Move attack, Move special, Voice voice) {
		super(type, level);
		this.attack = attack;
		this.special = special;
		this.voice = voice;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new FightGoal());
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, CompanionEntity.class, true));
	}

	/** Dipanggil tiap tick serangan biasa. */
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit) {
			swing(server);
		}
	}

	/** Dipanggil tiap tick jurus, mulai dari 0. */
	protected abstract void special(ServerLevel server, int tick);

	protected void swing(ServerLevel server) {
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, voice.pitch);
		strike(server, attack.max + 0.7, 0.3, 1, Element.STEEL);
	}

	protected boolean wantsSpecial(LivingEntity target, double gap) {
		return gap >= special.min && gap <= special.max;
	}

	/** Jurus yang dipakai sekarang, null = belum ada yang cocok. Bos memilih dari daftarnya sendiri. */
	protected Move pickSpecial(LivingEntity target, double gap) {
		return wantsSpecial(target, gap) ? special : null;
	}

	/** Jeda sesudah satu jurus, dalam tick. */
	protected int restAfter(Move done) {
		return done.rest;
	}

	/** Nama animasi untuk gerakan ini. */
	protected String animation(Move of) {
		return of == attack ? ATTACK : SPECIAL;
	}

	/** Bos tidak mengejar keluar dari arenanya. */
	protected boolean mayChase(LivingEntity target) {
		return true;
	}

	/** Gerakan yang sedang berjalan, null kalau tidak ada. */
	protected Move current() {
		return move;
	}

	/** Tick ke berapa di gerakan yang sedang berjalan. */
	protected int tickInMove() {
		return moveTick;
	}

	/** Serangan biasanya sampai ke ketinggian sasaran. */
	protected boolean isLevel(LivingEntity target) {
		return attack.max > 5 || Math.abs(target.getY() - getY()) < 2.2;
	}

	/** Gerakan berulang saat tidak menyerang. */
	protected String stance(boolean moving) {
		return moving ? "walk" : "idle";
	}

	/** Mundur kalau sasaran lebih dekat dari ini. */
	protected double keepAway() {
		return 0;
	}

	/** Diam membeku, termasuk animasinya. */
	public boolean frozen() {
		return false;
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		if (!(level() instanceof ServerLevel server)) {
			return;
		}
		if (Showcase.holds(this)) {
			move = null;
			return;
		}
		pause = Math.max(0, pause - 1);
		flee = Math.max(0, flee - 1);
		if (getTarget() != null) {
			recharge = Math.max(0, recharge - 1);
		}
		if (move == null) {
			return;
		}
		getNavigation().stop();
		int tick = moveTick++;
		Move running = move;
		if (getTarget() != null && tick < move.hit - LOCK) {
			face(getTarget().position());
		}
		if (move == attack) {
			attack(server, tick);
		} else {
			special(server, tick);
		}
		// Jurusnya bisa memulai gerakan lain di tengah jalan, misalnya terhuyung
		if (move == running && tick >= move.length) {
			pause = move == attack ? attack.rest : 12;
			move = null;
		}
	}

	protected void begin(Move next) {
		move = next;
		moveTick = 0;
		getNavigation().stop();
		if (next != attack) {
			recharge = next.length + restAfter(next);
		}
		triggerAnim(ACT, animation(next));
	}

	public void startAttack() {
		begin(attack);
	}

	public void startSpecial() {
		begin(special);
	}

	public Move attackMove() {
		return attack;
	}

	public Move specialMove() {
		return special;
	}

	public boolean isActing() {
		return move != null;
	}

	/** Mengambil ancang-ancang: serangannya sudah mulai tapi belum kena. */
	public boolean isWindingUp() {
		return move != null && moveTick <= move.hit;
	}

	/** Kehilangan keseimbangan: serangannya sudah lewat, atau baru saja terhuyung. */
	public boolean isRecovering() {
		return move == null ? pause > 0 : moveTick > move.hit + 1;
	}

	/** Berhenti di tengah gerakan, lalu diam selama ini. */
	protected void stagger(int ticks) {
		move = null;
		pause = ticks;
	}

	protected void fleeFor(int ticks) {
		flee = ticks;
	}

	protected void face(Vec3 at) {
		Vec3 to = at.subtract(position());
		if (to.horizontalDistanceSqr() > 0.01) {
			setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
			yBodyRot = yHeadRot = getYRot();
		}
	}

	protected Vec3 forward() {
		return Vec3.directionFromRotation(0, getYRot());
	}

	protected Vec3 muzzle() {
		return getEyePosition().add(forward().scale(getBbWidth() * 0.5 + 0.2));
	}

	/** Jarak mendatar antara tepi badan keduanya. */
	protected double gap(LivingEntity e) {
		return e.position().subtract(position()).horizontalDistance() - (e.getBbWidth() + getBbWidth()) / 2;
	}

	/** Hanya pihak pemain dan sasarannya sendiri, supaya hewan dan hiasan di sekitarnya tidak ikut kena. */
	protected boolean isVictim(LivingEntity e) {
		return e.isAlive() && !e.isSpectator() && e != this
				&& (e instanceof Player || e instanceof CompanionEntity || e instanceof GuardianEntity || e == getTarget());
	}

	protected List<LivingEntity> victims(Vec3 at, double radius) {
		return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, 5, radius * 2), e ->
				isVictim(e) && e.position().subtract(at).horizontalDistance() <= radius + e.getBbWidth() / 2);
	}

	/** factor dikali atribut damage, jadi jurus ikut menguat di lantai yang lebih dalam. */
	protected boolean harm(LivingEntity e, double factor) {
		return e.hurt(damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * factor));
	}

	/** Mengenai semua yang di depan dalam jangkauan; facing 1 = lurus di depan, -1 = sekeliling. */
	protected void strike(ServerLevel server, double reach, double facing, double factor, Element element) {
		Vec3 front = forward();
		for (LivingEntity e : victims(position(), reach + getBbWidth() / 2)) {
			Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
			if ((gap(e) < 0.1 || to.normalize().dot(front) >= facing) && hasLineOfSight(e) && harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), element, 0.6);
				push(e, position(), 0.4);
			}
		}
	}

	protected static void push(LivingEntity e, Vec3 from, double strength) {
		Vec3 away = e.position().subtract(from);
		e.knockback(strength, -away.x, -away.z);
		e.hurtMarked = true;
	}

	/** Lingkaran di lantai: tanda serangan akan jatuh di situ. */
	protected static void warn(ServerLevel server, Vec3 at, double radius, int ticks, int color) {
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.CIRCLE, at.add(0, 0.08, 0), color, (float) radius, 1, ticks);
	}

	@Override
	public void die(DamageSource source) {
		move = null;
		if (!level().isClientSide) {
			stopTriggeredAnim(ACT, null);
		}
		super.die(source);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		RawAnimation death = RawAnimation.begin().thenPlayAndHold("death");
		controllers.add(new AnimationController<>(this, "move", 4, state -> {
			state.getController().setAnimationSpeed(frozen() && !isDeadOrDying() ? 0 : 1);
			return state.setAndContinue(isDeadOrDying() ? death : RawAnimation.begin().thenLoop(stance(state.getLimbSwingAmount() > 0.05f)));
		}));
		AnimationController<CaveMob> acts = new AnimationController<>(this, ACT, 2, state -> PlayState.STOP);
		animations().forEach(name -> acts.triggerableAnim(name, RawAnimation.begin().thenPlay(name)));
		controllers.add(acts);
	}

	/** Semua gerakan yang bisa dimainkan sekali. */
	protected Collection<String> animations() {
		return List.of(ATTACK, SPECIAL);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	/** Senjata dan sayapnya keluar dari hitbox. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(1.5);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return voice.ambient;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return voice.hurt;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return voice.death;
	}

	@Override
	public float getVoicePitch() {
		return voice.pitch + (random.nextFloat() - 0.5f) * 0.15f;
	}

	/** Mendekat atau menjaga jarak, lalu memilih antara jurus dan serangan biasa. */
	private final class FightGoal extends Goal {
		private int repath;

		FightGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return getTarget() != null && getTarget().isAlive();
		}

		@Override
		public void start() {
			repath = 0;
			setAggressive(true);
		}

		@Override
		public void stop() {
			getNavigation().stop();
			setAggressive(false);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			LivingEntity target = getTarget();
			if (target == null || move != null || frozen()) {
				return;
			}
			getLookControl().setLookAt(target, 30, 30);
			double gap = gap(target);
			boolean clear = getSensing().hasLineOfSight(target);
			if (clear && pause == 0 && flee == 0) {
				boolean level = isLevel(target);
				Move pick = recharge == 0 ? pickSpecial(target, gap) : null;
				if (pick != null) {
					begin(pick);
					return;
				} else if (level && gap >= attack.min && gap <= attack.max) {
					begin(attack);
					return;
				}
			}
			repath--;
			if (flee > 0 || clear && gap < keepAway()) {
				if (repath <= 0 || getNavigation().isDone()) {
					repath = 15;
					Vec3 away = DefaultRandomPos.getPosAway(CaveMob.this, 12, 5, target.position());
					if (away != null) {
						getNavigation().moveTo(away.x, away.y, away.z, 1.2);
					}
				}
			} else if (clear && gap < attack.max * 0.7) {
				getNavigation().stop();
			} else if (repath <= 0 && mayChase(target)) {
				repath = 4 + random.nextInt(6);
				getNavigation().moveTo(target, 1);
			}
		}
	}
}
