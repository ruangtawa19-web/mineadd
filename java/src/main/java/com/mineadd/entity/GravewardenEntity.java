package com.mineadd.entity;

import com.mineadd.Balance;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import com.mineadd.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

/**
 * Minibos lantai pertama. Tiga fase menurut sisa HP: tiap ganti fase dia meraung (kebal sebentar dan memanggil anak buah),
 * lalu bergerak lebih cepat dengan jurus lebih banyak. Semua jurus punya aba-aba di lantai. Modelnya dari java/models.
 */
public class GravewardenEntity extends Monster implements GeoEntity {
	private static final String SHAPE = "gravewarden";
	private static final String ATTACK = "attack", SWING = "attack_swing", ROAR = "attack_roar", ARRIVE = "emerge";
	/** Saat palu lewat di depan badan dan panjang gerakan ayunannya, dalam tick. */
	private static final int SWING_HIT = 11, SWING_LENGTH = 24;
	private static final double SWING_REACH = 4.2;
	/** Lama raungan, dan tick saat dada dan rahangnya terbuka. Ikut gerakan "attack_roar". */
	private static final int ROAR_LENGTH = 40, ROAR_OPEN = 13;
	/** Tick saat tangan kirinya mencengkeram di gerakan "attack_call": kuburnya meletus. */
	private static final int ERUPT = 25;
	/** Jarak antar duri nisan, dan duri pertama dari badannya. */
	private static final double SPIKE_STEP = 1.15, SPIKE_START = 2.2;

	/** Tendangan dipakai kalau sasarannya terlalu dekat untuk palu. Ikut gerakan "attack_kick". */
	private static final String KICK = "attack_kick";
	private static final int KICK_HIT = 10;
	private static final double KICK_REACH = 3;

	/** Jurus, gerakannya, jarak sasaran yang masuk akal (blok), dan fase pertama jurus itu keluar. Tiga yang pertama di sini, sisanya di GravewardenMoves. */
	public enum Special {
		/** Hantaman melingkar. */
		SLAM("attack_slam", 0, 7, 1),
		/** Deretan duri nisan ke arah sasaran. */
		SPIKES("attack_slam", 0, 20, 1),
		/** Kubur meletus di bawah kaki. */
		GRAVES("attack_call", 0, 26, 2),
		/** Dua sapuan lebar ke depan sambil melangkah. */
		SWEEP("attack_sweep", 0, 6.5, 1),
		/** Melompat ke tempat sasaran berdiri. */
		LEAP("attack_leap", 5, 18, 1),
		/** Seruduk lurus, lalu terhuyung: saatnya menyerang balik. */
		CHARGE("attack_charge", 5, 18, 2),
		/** Berputar tiga kali sambil mengejar pelan, lalu pusing. */
		SPIN("attack_spin", 0, 8, 2),
		/** Api jiwa menyapu dari kiri bos ke kanannya; tiang melindungi. */
		BREATH("attack_breath", 0, 8.5, 2),
		/** Dua gelombang nisan jatuh dari langit-langit. */
		RAIN("attack_rain", 0, 26, 3),
		/** Duri ke empat arah, lalu ke empat arah di antaranya. */
		CROSS("attack_cross", 0, 13, 3),
		/** Lingkaran nisan yang mengecil, dengan celah aman di belakang bos. */
		BURIAL("attack_burial", 0, 11, 3);

		private final String animation;
		private final double near, far;
		private final int phase;

		Special(String animation, double near, double far, int phase) {
			this.animation = animation;
			this.near = near;
			this.far = far;
			this.phase = phase;
		}

		public boolean fits(int phase, double distance) {
			return phase >= this.phase && distance >= near && distance <= far;
		}
	}

	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
	private final ServerBossEvent bar =
			new ServerBossEvent(java.util.UUID.randomUUID(), BossBars.name(getDisplayName(), SHAPE), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
	/** 0 = belum dihitung, misalnya baru dimuat dari world. */
	private int phase;
	private int roar;
	private boolean summons;
	private int rest = Balance.BOSS_REST[0];
	/** Kantong jurus: semuanya keluar sekali sebelum ada yang terulang. */
	private final List<Special> bag = new ArrayList<>();
	private final GravewardenMoves moves = new GravewardenMoves(this);
	private Special last;
	private Special special;
	private int specialTick;
	private final List<Vec3> marks = new ArrayList<>();
	private final Set<Entity> struck = new HashSet<>();

	public GravewardenEntity(EntityType<? extends GravewardenEntity> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		xpReward = 80;
	}

	public static AttributeSupplier.Builder attributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, Balance.BOSS_HEALTH)
				.add(Attributes.ATTACK_DAMAGE, Balance.BOSS_DAMAGE)
				.add(Attributes.MOVEMENT_SPEED, Balance.BOSS_SPEED[0])
				.add(Attributes.KNOCKBACK_RESISTANCE, 1)
				.add(Attributes.FOLLOW_RANGE, 48);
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
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bar.setProgress(getHealth() / getMaxHealth());
		if (!(level() instanceof ServerLevel server) || Showcase.holds(this)) {
			return;
		}
		float health = getHealth() / getMaxHealth();
		int now = health <= Balance.BOSS_PHASE_AT[1] ? 3 : health <= Balance.BOSS_PHASE_AT[0] ? 2 : 1;
		if (phase == 0) {
			enter(now);
		} else if (now > phase) {
			enter(now);
			roar();
		}
		if (roar > 0) {
			tickRoar(server);
			return;
		}
		if (phase > 1 && tickCount % (phase == 3 ? 3 : 7) == 0) {
			Fx.burst(server, position().add(0, 1.8, 0), ModParticles.WISP, 1, 0.7, 0.02);
		}
		if (special != null) {
			getNavigation().stop();
			tickSpecial(server, specialTick++);
			return;
		}
		if (getTarget() != null && --rest <= 0) {
			Special pick = choose(distanceTo(getTarget()));
			if (pick == null) {
				rest = 10; // terlalu jauh untuk semua jurus, mendekat dulu
			} else {
				startSpecial(pick);
			}
		}
	}

	private void enter(int to) {
		phase = to;
		fillBag();
		bag.sort(Comparator.comparing(s -> s.phase != to)); // jurus baru fase ini keluar lebih dulu
		getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Balance.BOSS_SPEED[to - 1]);
	}

	/** Fase 1 sampai 3. */
	public int phase() {
		return Math.max(1, phase);
	}

	/** Jurus yang sedang berjalan, null kalau tidak ada. */
	public Special special() {
		return special;
	}

	public boolean isRoaring() {
		return roar > 0;
	}

	/** Sekali tiap raungan: saatnya memanggil anak buah. Yang memunculkan DungeonRun, supaya batas jumlah monsternya tetap berlaku. */
	public boolean takeSummons() {
		boolean now = summons;
		summons = false;
		return now;
	}

	/** Meraung: kebal, semua di dekatnya terlempar, anak buah bangkit. */
	public void roar() {
		special = null;
		rest = Balance.BOSS_REST[phase() - 1] / 2;
		roar = ROAR_LENGTH;
		getNavigation().stop();
		triggerAnim(ATTACK, ROAR);
	}

	private void tickRoar(ServerLevel server) {
		getNavigation().stop();
		int tick = ROAR_LENGTH - roar--;
		if (tick == 2) {
			Fx.sound(server, position(), SoundEvents.WARDEN_SONIC_CHARGE, 2, 0.6f);
		} else if (tick < ROAR_OPEN && tick % 3 == 0) {
			Fx.ring(server, position().add(0, 0.3, 0), 5 - tick * 0.3, 14, ModParticles.WISP);
		} else if (tick == ROAR_OPEN) {
			summons = true;
			Fx.sound(server, position(), SoundEvents.WARDEN_ROAR, 3, 0.7f);
			Fx.sound(server, position(), SoundEvents.WITHER_SPAWN, 1.2f, 0.8f);
			ArcaneFxEntity.spawn(server, ArcaneFxEntity.Kind.SOUL_CIRCLE, position().add(0, 0.08, 0), 6, ROAR_LENGTH - ROAR_OPEN);
			Fx.ring(server, position().add(0, 0.6, 0), 5, 14, ModParticles.GRAVE_HAND);
			Fx.shake(server, position(), 40, 0.7f, 24);
			for (LivingEntity e : victims(position(), Balance.ROAR_RADIUS)) {
				push(e, position(), 1.6);
			}
		}
		if (tick >= ROAR_OPEN && tick < ROAR_OPEN + 16 && tick % 5 == ROAR_OPEN % 5) {
			Fx.shock(server, position(), Element.SOUL, Balance.ROAR_RADIUS);
		}
	}

	private void fillBag() {
		bag.clear();
		for (Special s : Special.values()) {
			if (s.phase <= phase()) {
				bag.add(random.nextInt(bag.size() + 1), s);
			}
		}
	}

	/** Jurus berikutnya untuk sasaran sejauh ini, tidak pernah sama dengan yang terakhir. null kalau tidak ada yang cocok. */
	public Special choose(double distance) {
		for (int round = 0; round < 2; round++) {
			for (Special s : bag) {
				if (s != last && s.fits(phase(), distance)) {
					bag.remove(s);
					return s;
				}
			}
			fillBag(); // sisanya tidak cocok dengan jarak ini
		}
		return null;
	}

	/** Mulai satu jurus sekarang. */
	public void startSpecial(Special kind) {
		special = last = kind;
		specialTick = 0;
		marks.clear();
		struck.clear();
		getNavigation().stop();
		// Jurus mengincar pemain, supaya bosnya tidak hanya sibuk dengan pendamping
		Player player = level().getNearestPlayer(getX(), getY(), getZ(), 40, e -> e instanceof LivingEntity living && canAttack(living));
		if (player != null) {
			setTarget(player);
		}
		moves.start();
		triggerAnim(ATTACK, kind.animation);
	}

	private void endSpecial() {
		special = null;
		rest = Balance.BOSS_REST[phase() - 1];
	}

	private void tickSpecial(ServerLevel server, int tick) {
		LivingEntity target = getTarget();
		if (target != null && tick < 8) {
			lookAt(target, 60, 30);
			yBodyRot = getYRot();
		}
		switch (special) {
			case SLAM -> tickSlam(server, tick);
			case SPIKES -> tickSpikes(server, tick, target);
			case GRAVES -> tickGraves(server, tick, target);
			default -> {
				if (moves.tick(server, special, tick, target)) {
					endSpecial();
				}
			}
		}
	}

	private void tickSlam(ServerLevel server, int tick) {
		if (tick == 0) {
			// Aba-aba: cincin di tanah selama 1 detik supaya pemain sempat mundur.
			Fx.sound(server, position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 0.7f);
			Fx.ring(server, position().add(0, 0.6, 0), Balance.SLAM_RADIUS * 0.8, 12, ModParticles.GRAVE_HAND);
		}
		if (tick < Balance.SLAM_WINDUP && tick % 4 == 0) {
			Fx.ring(server, position().add(0, 0.15, 0), Balance.SLAM_RADIUS, 16, ModParticles.WISP);
		} else if (tick == Balance.SLAM_WINDUP) {
			slam(server);
		}
		int after = tick - Balance.SLAM_WINDUP;
		if (after >= 6 && phase() < 3) {
			endSpecial();
		} else if (after > 0 && after < Balance.AFTERSHOCK_DELAY && after % 4 == 0) {
			Fx.ring(server, position().add(0, 0.15, 0), Balance.AFTERSHOCK_RADIUS, 28, ModParticles.WISP);
		} else if (after == Balance.AFTERSHOCK_DELAY) {
			aftershock(server);
			endSpecial();
		}
	}

	private void slam(ServerLevel server) {
		Fx.debris(server, position(), 60, 1.6);
		Fx.burst(server, position().add(0, 0.3, 0), ModParticles.BONE, 10, 1.4, 0.1);
		Fx.ring(server, position().add(0, 0.3, 0), Balance.SLAM_RADIUS * 0.7, 24, ModParticles.RUBBLE);
		Fx.shock(server, position(), Element.SOUL, Balance.SLAM_RADIUS);
		Fx.shock(server, position(), Element.STONE, Balance.SLAM_RADIUS * 0.7);
		Fx.sound(server, position(), ModSounds.BOOM, 1.5f, 0.6f);
		Fx.sound(server, position(), SoundEvents.IRON_GOLEM_HURT, 2, 0.5f);
		Fx.shake(server, position(), 24, 0.35f, 10);
		for (LivingEntity e : victims(position(), Balance.SLAM_RADIUS)) {
			if (e.hurtOrSimulate(damageSources().mobAttack(this), Balance.SLAM_DAMAGE)) {
				push(e, position(), 1.4);
			}
		}
	}

	/** Gelombang kedua di fase 3, mengenai yang hanya mundur sedikit. Lolos dengan melompat, menghindar, atau menjauh. */
	private void aftershock(ServerLevel server) {
		Fx.shock(server, position(), Element.SOUL, Balance.AFTERSHOCK_RADIUS);
		Fx.sound(server, position(), ModSounds.BOOM, 1.2f, 0.9f);
		Fx.shake(server, position(), 24, 0.25f, 8);
		for (int i = 0; i < 12; i++) {
			double a = Math.PI * 2 * i / 12;
			ArcaneFxEntity.spawn(server, ArcaneFxEntity.Kind.SPIKE, position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7), 0.4f, 14);
		}
		for (LivingEntity e : victims(position(), Balance.AFTERSHOCK_RADIUS)) {
			if (e.onGround() && e.distanceTo(this) > Balance.SLAM_RADIUS * 0.8 && e.hurtOrSimulate(damageSources().mobAttack(this), Balance.SPIKE_DAMAGE)) {
				push(e, position(), 0.8);
			}
		}
	}

	/** marks menyimpan arah, bukan titik. Arahnya dikunci di awal, jadi melangkah ke samping sudah cukup untuk lolos. */
	private void tickSpikes(ServerLevel server, int tick, LivingEntity target) {
		if (tick == 0) {
			Vec3 to = target == null ? Vec3.directionFromRotation(0, getYRot()) : target.position().subtract(position()).multiply(1, 0, 1);
			Vec3 aim = to.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, getYRot()) : to.normalize();
			marks.add(aim);
			if (phase() == 3) {
				marks.add(aim.yRot((float) Math.toRadians(28)));
				marks.add(aim.yRot((float) Math.toRadians(-28)));
			}
			Fx.sound(server, position(), SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 2, 0.5f);
		}
		if (tick < Balance.SLAM_WINDUP) {
			if (tick % 3 == 0) {
				for (Vec3 aim : marks) {
					for (int i = tick / 3 % 2; i < Balance.SPIKE_COUNT; i += 2) {
						Fx.burst(server, spike(aim, i).add(0, 0.15, 0), ModParticles.WISP, 1, 0.15, 0);
					}
				}
			}
			return;
		}
		int index = tick - Balance.SLAM_WINDUP;
		if (index == 0) {
			Fx.debris(server, position(), 40, 1.4);
			Fx.sound(server, position(), ModSounds.BOOM, 1.3f, 0.8f);
			Fx.shake(server, position(), 24, 0.3f, 14);
		}
		if (index >= Balance.SPIKE_COUNT) {
			endSpecial();
			return;
		}
		for (Vec3 aim : marks) {
			Vec3 at = spike(aim, index);
			if (!server.getBlockState(BlockPos.containing(at.add(0, 0.5, 0))).isAir()) {
				continue; // tiang dan dinding melindungi yang di baliknya
			}
			ArcaneFxEntity.spawn(server, ArcaneFxEntity.Kind.SPIKE, at, 0.42f + index % 3 * 0.1f, 16);
			Fx.debris(server, at, 6, 0.4);
			if (index % 3 == 0) {
				Fx.sound(server, at, SoundEvents.STONE.breakSound().orElseThrow().value(), 1.4f, 0.6f);
			}
			for (LivingEntity e : victims(at, 1.5)) {
				if (struck.add(e) && e.hurtOrSimulate(damageSources().mobAttack(this), Balance.SPIKE_DAMAGE)) {
					e.setDeltaMovement(e.getDeltaMovement().add(0, 0.45, 0));
					e.syncVelocity = true;
				}
			}
		}
	}

	private Vec3 spike(Vec3 aim, int index) {
		return position().add(aim.scale(SPIKE_START + index * SPIKE_STEP));
	}

	private void tickGraves(ServerLevel server, int tick, LivingEntity target) {
		if (tick == 3) {
			List<LivingEntity> near = victims(position(), 26);
			near.sort(Comparator.comparingInt(e -> e instanceof Player ? 0 : e == target ? 1 : 2)); // pemain selalu kebagian
			near.stream().limit(Balance.GRAVE_COUNT).forEach(e -> marks.add(e.position()));
			for (Vec3 at : marks) {
				ArcaneFxEntity.spawn(server, ArcaneFxEntity.Kind.SOUL_CIRCLE, at.add(0, 0.07, 0), (float) Balance.GRAVE_RADIUS, ERUPT - 3);
			}
			Fx.sound(server, position(), SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), 2, 0.8f);
		} else if (tick > 3 && tick < ERUPT && tick % 4 == 0) {
			marks.forEach(at -> Fx.burst(server, at.add(0, 0.3, 0), ModParticles.GRAVE_HAND, 2, 0.7, 0));
		} else if (tick == ERUPT) {
			for (Vec3 at : marks) {
				ArcaneFxEntity.spawn(server, ArcaneFxEntity.Kind.SPIKE, at, 0.6f, 16);
				Fx.hit(server, at.add(0, 1, 0), Element.SOUL, 1.4);
				Fx.burst(server, at.add(0, 0.4, 0), ModParticles.BONE, 8, 0.6, 0.2);
				Fx.debris(server, at, 14, 0.8);
				Fx.sound(server, at, ModSounds.BOOM, 1, 1.1f);
				for (LivingEntity e : victims(at, Balance.GRAVE_RADIUS)) {
					if (struck.add(e) && e.hurtOrSimulate(damageSources().mobAttack(this), Balance.GRAVE_DAMAGE)) {
						e.setDeltaMovement(0, 0.7, 0);
						e.syncVelocity = true;
					}
				}
			}
			Fx.shake(server, position(), 30, 0.3f, 10);
		} else if (tick >= ERUPT + 8) {
			endSpecial();
		}
	}

	List<LivingEntity> victims(Vec3 at, double radius) {
		return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, 6, radius * 2),
				e -> !(e instanceof Enemy) && e.isAlive() && !e.isSpectator() && e.position().distanceToSqr(at) <= radius * radius);
	}

	static void push(LivingEntity e, Vec3 from, double strength) {
		Vec3 away = e.position().subtract(from);
		e.knockback(strength, -away.x, -away.z, e.damageSources().generic(), 0);
		e.syncVelocity = true;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (roar > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		boolean helper = source.getEntity() instanceof CompanionEntity || source.getEntity() instanceof GuardianEntity;
		return super.hurtServer(level, source, helper && !Showcase.performs((LivingEntity) source.getEntity()) ? amount * Balance.BOSS_FROM_COMPANION : amount);
	}

	/** Bangkit dari tanah, lihat GravewardenArrival. */
	public void playArrival() {
		triggerAnim(ATTACK, ARRIVE);
	}

	/** Ayunan mengenai semua yang ada di depan, bukan hanya sasarannya. */
	private void swingHit() {
		playSound(ModSounds.SLASH, 1.4f, 0.5f);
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

	/** Hanya yang tepat di depan; sakitnya sedikit, tapi terpental jauh. */
	private void kickHit() {
		Vec3 front = Vec3.directionFromRotation(0, yBodyRot);
		for (LivingEntity e : victims(position(), KICK_REACH)) {
			Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
			if ((to.length() < 1 || to.normalize().dot(front) > 0.5) && e.hurtOrSimulate(damageSources().mobAttack(this), Balance.KICK_DAMAGE)) {
				push(e, position(), 1.5);
				if (level() instanceof ServerLevel server) {
					Fx.hit(server, e.getBoundingBox().getCenter(), Element.STONE, 0.8);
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
		AnimationController<GravewardenEntity> attacks = new AnimationController<>(this, ATTACK, 3, state -> PlayState.STOP);
		for (Special s : Special.values()) {
			attacks.triggerableAnim(s.animation, RawAnimation.begin().thenPlay(s.animation));
		}
		controllers.add(attacks
				.triggerableAnim(SWING, RawAnimation.begin().thenPlay(SWING))
				.triggerableAnim(ARRIVE, RawAnimation.begin().thenPlay(ARRIVE))
				.triggerableAnim(KICK, RawAnimation.begin().thenPlay(KICK))
				.triggerableAnim(ROAR, RawAnimation.begin().thenPlay(ROAR)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	/** Palu dan peti mati keluar jauh dari hitbox, dan saat melompat badannya naik di atasnya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(3.5);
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
		bar.setName(BossBars.name(getDisplayName(), SHAPE));
	}

	@Override
	public boolean canChangeDimensions(Level from, Level to) {
		return false;
	}

	/** Kena di tengah ayunan, bukan di awal, jadi pemain sempat mundur menghindar. */
	private class SwingGoal extends MeleeAttackGoal {
		private int tick;
		private boolean kick;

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
			if (special != null || roar > 0) {
				tick = 0;
			} else if (tick > 0) {
				tick++;
				if (kick && tick == KICK_HIT) {
					kickHit();
				} else if (!kick && tick == SWING_HIT) {
					swingHit();
				} else if (tick > SWING_LENGTH) {
					tick = 0;
				}
			} else if (rest > SWING_LENGTH && rest < Balance.BOSS_REST[phase() - 1] - 12
					&& distanceTo(target) < SWING_REACH - 0.6 && getSensing().hasLineOfSight(target)) {
				tick = 1;
				kick = !kick && distanceTo(target) < KICK_REACH - 0.3 && random.nextBoolean();
				triggerAnim(ATTACK, kick ? KICK : SWING);
			}
		}
	}
}
