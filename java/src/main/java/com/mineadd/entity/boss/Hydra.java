package com.mineadd.entity.boss;

import com.mineadd.Balance;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.entity.monster.MobZone;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModMonsters;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hydra, penghuni lantai 100. Badannya kebal; yang dipukul adalah kepalanya saat menerkam atau terkulai, lewat HydraPart.
 * Kepala yang putus meninggalkan jantung di lantai: hancurkan sebelum ia tumbuh lagi. Tiap kepala membawa satu jurus, jadi
 * urutan memotongnya menentukan sisa pertarungan. Kepala raja baru bisa dilukai saat keenam lainnya putus.
 * Angka tick mengikuti detik gerakan di java/models/hydra.py.
 */
public class Hydra extends HydraBoss {
	/** Sama dengan nama tulang di hydra.py. Yang pertama raja. */
	public static final String[] NECKS = {"c", "r1", "l1", "r2", "l2", "r3", "l3"};
	private static final int KING = 0, EMBER = 1, FROST = 2, STORM = 3, TIDE = 4, VENOM = 5, UMBRA = 6;
	/** Arah jatuh terkaman tiap kepala, derajat ke kanan dari depannya. */
	private static final float[] AIM = {0, 18, -18, 41, -41, 70, -70};
	private static final int[] COLORS = {0xDC5AFF, 0xFF9A30, 0xB4ECFF, 0xFFEE64, 0x46DCF4, 0xAAFF50, 0x6EF0DC};
	static final float FIRE_ON_HEART = 4;

	private static final int BITE = 34, STUCK_END = 78, SPIT = 20, SPIT_END = 48;
	private static final double BITE_RADIUS = 4.6;
	private static final int STOMP = 16;
	private static final double STOMP_RADIUS = 12;
	private static final int SWEEP = 24, SWEEP_END = 46;
	private static final double SWEEP_NEAR = 17, SWEEP_FAR = 56, SWEEP_ANGLE = 70;
	private static final int LASH = 20, LASH_END = 34;
	private static final double LASH_NEAR = 16, LASH_FAR = 58;
	private static final int CHORUS_BEATS = 4, CHORUS_GAP = 18, WEDGES = 12;
	private static final double WEDGE = 12.5, CHORUS_NEAR = 18, CHORUS_FAR = 58;
	private static final int HATCH = 30, BROOD = 3, BROOD_LIMIT = 6;
	/** Jarak tengah badannya dari sasaran yang membuat terkamannya pas. */
	private static final double NEAR = 48, FAR = 53, ROAM = 50;
	/** Tick saat tiap kepala menembus lantai di gerakan "emerge", urutannya sama dengan NECKS; lalu kaki depannya menghantam lantai, dan raungannya. */
	private static final int[] BREACH = {63, 35, 46, 88, 92, 95, 94};
	public static final int RISEN = 118, ROARS = 140, ARRIVAL = 180;

	private enum State { ALIVE, CUT, GONE }

	/** Sesuatu yang terjadi pada tick tertentu di jurus yang sedang berjalan. */
	private record Cue(int tick, Runnable run) {}

	private static final EntityDataAccessor<Byte> CUT_OFF = SynchedEntityData.defineId(Hydra.class, EntityDataSerializers.BYTE);

	private final BlockState stone = ModBlocks.HYDRA_ROCK.defaultBlockState(), shine = ModBlocks.HYDRA_GLOW.defaultBlockState();
	private final Map<Skill, Integer> necks = new HashMap<>();
	private final Skill tail, topple, doom;
	private final State[] states = new State[NECKS.length];
	private final HydraPart[] heads = new HydraPart[NECKS.length], legs = new HydraPart[2];
	private final int[] cutFor = new int[NECKS.length];
	private final List<Cue> cues = new ArrayList<>();
	private final Set<LivingEntity> struck = new HashSet<>();
	private final List<CaveMob> young = new ArrayList<>();
	private Vec3 nest, spot = Vec3.ZERO, from = Vec3.ZERO;
	private int legRest, quiet;
	/** Sejauh apa ia sudah melangkah sejak hentakan kakinya yang terakhir. */
	private double stride;
	private double crowd = 1;
	private boolean finale;

	public Hydra(EntityType<? extends Hydra> type, Level level) {
		super(type, level, new Move(STOMP, 32, 0, 20, 16), new Voice(SoundEvents.ENDER_DRAGON_AMBIENT, SoundEvents.ENDER_DRAGON_HURT, SoundEvents.ENDER_DRAGON_DEATH, 0.45f));
		Arrays.fill(states, State.ALIVE);
		for (int i = 0; i < NECKS.length; i++) {
			int n = i;
			necks.put(skill("bite_" + NECKS[i], 1, 8, 96, 33, 47, (server, tick) -> bite(server, tick, n)), i);
		}
		necks.put(skill("spit_r1", 1, 6, 60, 0, 46, true, true, this::ember), EMBER);
		necks.put(skill("spit_l1", 1, 6, 60, 0, 46, true, true, this::frost), FROST);
		necks.put(skill("spit_r2", 1, 6, 60, 0, 46, true, true, this::storm), STORM);
		necks.put(skill("spit_l2", 1, 6, 60, 0, 46, true, true, this::tide), TIDE);
		necks.put(skill("spit_r3", 1, 6, 60, 0, 46, true, true, this::venom), VENOM);
		necks.put(skill("spit_l3", 1, 6, 60, 0, 46, true, true, this::umbra), UMBRA);
		necks.put(skill("sweep", 1, 8, 70, 6, 46, true, true, this::sweep), KING);
		tail = skill("tail", 1, 1, 52, 0, 47, true, true, this::tail);
		skill("chorus", 2, 6, 104, 6, 48, true, true, this::chorus);
		skill("brood", 2, 4, 60, 0, 60, false, false, this::brood);
		doom = skill("doom", 2, 4, 100, 0, 60, true, true, this::doom);
		topple = skill("topple", 0, 0, 160, 0, 0, false, false, this::topple);
		setNoGravity(true);
		noPhysics = true;
		xpReward = 3000;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// Badan sebesar ini tidak menoleh dan tidak jalan-jalan sendiri
		goalSelector.getAvailableGoals().removeIf(goal -> goal.getPriority() != 2);
	}

	@Override
	protected BodyRotationControl createBodyControl() {
		return new BodyRotationControl(this) {
			@Override
			public void clientTick() {}
		};
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(CUT_OFF, (byte) 0);
	}

	/** Leher ini sudah putus. Dipakai client untuk menyembunyikannya. */
	public boolean isCut(int neck) {
		return (entityData.get(CUT_OFF) >> neck & 1) != 0;
	}

	/** Nyawanya tinggal separuh. Bisa ditanya dari client juga. */
	public boolean isRaging() {
		return getHealth() <= getMaxHealth() * Balance.HYDRA_BOSS_RAGE;
	}

	@Override
	protected Element element() {
		return Element.ARCANE;
	}

	/** crowd = pengali nyawa untuk jumlah dan kekuatan pemain. */
	public void settle(double crowd) {
		this.crowd = crowd;
	}

	@Override
	public void awaken(Vec3 center, double radius, double depth) {
		nest = center;
		super.awaken(center, radius, depth);
	}

	// ---- Bagian tubuh ----

	public HydraPart head(int neck) {
		return heads[neck];
	}

	public HydraPart leg(int side) {
		return legs[side];
	}

	/** Raja bisa dilukai. */
	public boolean exposed() {
		for (int i = 1; i < states.length; i++) {
			if (states[i] == State.ALIVE) {
				return false;
			}
		}
		return true;
	}

	private boolean lives(int neck) {
		return states[neck] == State.ALIVE;
	}

	private HydraPart part(HydraPart.Kind kind, int index, double size, double health) {
		HydraPart part = new HydraPart(ModEntities.HYDRA_PART, level()).bind(this, kind, index, size, health * crowd);
		part.center(place(kind, index));
		level().addFreshEntity(part);
		return part;
	}

	/** Titik model (piksel; x ke kanan, z ke depan) di dunia. */
	private Vec3 world(Vec3 model) {
		Vec3 front = forward(), right = new Vec3(-front.z, 0, front.x);
		double s = getScale() / 16;
		return position().add(right.scale(model.x * s)).add(0, model.y * s, 0).add(front.scale(model.z * s));
	}

	private Vec3 place(HydraPart.Kind kind, int index) {
		if (kind == HydraPart.Kind.LEG) {
			return world(new Vec3(index == 0 ? 32 : -32, 9, 17));
		}
		Skill now = skill();
		String motion = now != null ? now.name() : current() != null ? "attack" : "idle";
		return world(HydraRig.skull(motion, actTick() / 20.0, NECKS[index]));
	}

	private void arrange() {
		for (int i = 0; i < heads.length; i++) {
			if (lives(i)) {
				if (heads[i] == null || heads[i].isRemoved()) {
					heads[i] = part(HydraPart.Kind.HEAD, i, i == KING ? 8 : 7, i == KING ? Balance.HYDRA_KING : Balance.HYDRA_NECK);
				}
				heads[i].center(place(HydraPart.Kind.HEAD, i));
			}
		}
		for (int i = 0; i < legs.length; i++) {
			if (legs[i] == null || legs[i].isRemoved()) {
				legs[i] = part(HydraPart.Kind.LEG, i, 7, Balance.HYDRA_LEG);
			}
			legs[i].center(place(HydraPart.Kind.LEG, i));
		}
	}

	boolean isAllied(Entity attacker) {
		return attacker instanceof CaveMob || attacker instanceof HydraPart;
	}

	boolean isToppled() {
		return skill() == topple;
	}

	boolean canWound(HydraPart part) {
		if (guarded() || isDeadOrDying()) {
			return false;
		}
		return switch (part.kind()) {
			case HEAD -> part.index() != KING || exposed();
			case LEG -> legRest == 0 && skill() != topple;
			case HEART -> true;
		};
	}

	/** Pukulan yang mental: bunyi logam, dan alasannya kalau itu rajanya. */
	void deflect(HydraPart part) {
		if (quiet > 0 || !(level() instanceof ServerLevel server)) {
			return;
		}
		quiet = 10;
		Fx.sound(server, part.position(), SoundEvents.SHIELD_BLOCK.value(), 1.5f, 0.6f);
		Fx.hit(server, part.getBoundingBox().getCenter(), Element.STEEL, 1);
		if (part.kind() == HydraPart.Kind.HEAD && part.index() == KING && !guarded()) {
			tell("mineadd.hydra.king");
		}
	}

	private void tell(String key) {
		for (LivingEntity e : victims(position(), 130)) {
			if (e instanceof ServerPlayer player) {
				player.sendOverlayMessage(Component.translatable(key));
			}
		}
	}

	/** Dipanggil tiap satu bagian terluka: bar-nya jumlah semua kepala, dan pembunuhnya dicatat untuk hadiah. */
	void wounded(Entity by) {
		if (by instanceof Player player) {
			setLastHurtByPlayer(player, 100);
		}
		measure();
	}

	private void measure() {
		if (isDeadOrDying()) {
			return;
		}
		double left = 0;
		for (int i = 0; i < heads.length; i++) {
			if (lives(i) && heads[i] != null) {
				left += (i == KING ? 1 - 6 * Balance.HYDRA_NECK_SHARE : Balance.HYDRA_NECK_SHARE) * heads[i].getHealth() / heads[i].getMaxHealth();
			}
		}
		setHealth((float) Math.max(1, getMaxHealth() * left));
	}

	void broken(HydraPart part) {
		if (!(level() instanceof ServerLevel server) || isDeadOrDying()) {
			return;
		}
		int i = part.index();
		switch (part.kind()) {
			case LEG -> {
				legRest = Balance.HYDRA_LEG_REST;
				for (HydraPart leg : legs) {
					leg.setHealth(leg.getMaxHealth());
				}
				Fx.debris(server, part.position(), 60, 2);
				start(topple);
			}
			case HEART -> {
				states[i] = State.GONE;
				Vec3 at = part.position();
				part.discard();
				Fx.boom(server, at, 2);
				Fx.shock(server, at, Element.FIRE, 6);
				Fx.sound(server, at, SoundEvents.FIRECHARGE_USE, 3, 0.5f);
				tell("mineadd.hydra.burned");
				if (!finale && List.of(states).subList(1, states.length).stream().allMatch(s -> s == State.GONE)) {
					finale = true;
					bellow();
				}
			}
			case HEAD -> {
				if (i == KING) {
					kill((ServerLevel) level());
				} else {
					sever(server, i);
				}
			}
		}
	}

	private void sever(ServerLevel server, int i) {
		Vec3 head = heads[i].getBoundingBox().getCenter(), ground = new Vec3(head.x, getY(), head.z);
		heads[i].discard();
		states[i] = State.CUT;
		cutFor[i] = 0;
		mask();
		measure();
		Fx.boom(server, head, 2);
		Fx.shock(server, ground, element(), 9);
		Fx.debris(server, ground, 80, 2.5);
		Fx.shake(server, ground, 60, 0.9f, 20);
		Fx.sound(server, head, SoundEvents.ENDER_DRAGON_GROWL, 6, 0.5f);
		heads[i] = new HydraPart(ModEntities.HYDRA_PART, server).bind(this, HydraPart.Kind.HEART, i, 2.2, Balance.HYDRA_HEART * crowd);
		heads[i].center(ground.add(0, 1.3, 0));
		server.addFreshEntity(heads[i]);
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.CIRCLE, ground.add(0, 0.08, 0), COLORS[i], 3, 1, Balance.HYDRA_HEART_LIFE);
		thorns(server, ground, 3, 9, 0.4f, 1.6f, stone, shine);
		tell("mineadd.hydra.heart");
		if (skill() != topple) {
			stun();
		}
	}

	private void beat(ServerLevel server, int i) {
		HydraPart heart = heads[i];
		Vec3 at = heart.getBoundingBox().getCenter();
		int left = Balance.HYDRA_HEART_LIFE - ++cutFor[i];
		// Makin dekat waktunya, makin cepat denyutnya
		int pace = left < 100 ? 6 : 14;
		if (cutFor[i] % pace == 1) {
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.ORB, at, COLORS[i], left % 2 == 0 ? 1.5f : 1.2f, 1, pace + 1);
			Fx.sound(server, at, SoundEvents.WARDEN_HEARTBEAT, 2.5f, 0.7f);
		}
		if (left > 0) {
			return;
		}
		heart.discard();
		states[i] = State.ALIVE;
		heads[i] = part(HydraPart.Kind.HEAD, i, 7, Balance.HYDRA_NECK);
		heads[i].setHealth((float) (heads[i].getMaxHealth() * Balance.HYDRA_REGROWN));
		mask();
		measure();
		Fx.burst(server, heads[i].getBoundingBox().getCenter(), ModParticles.HEART, 40, 2, 0.2);
		Fx.sound(server, position(), SoundEvents.TOTEM_USE, 4, 0.4f);
		tell("mineadd.hydra.regrown");
	}

	private void mask() {
		int bits = 0;
		for (int i = 0; i < states.length; i++) {
			bits |= lives(i) ? 0 : 1 << i;
		}
		entityData.set(CUT_OFF, (byte) bits);
	}

	/** Memukul badannya mengenai kaki terdekat, setengah kuat. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, amount);
		}
		Entity by = source.getEntity();
		if (by == null || legs[0] == null || legs[1] == null) {
			return false;
		}
		return legs[by.distanceToSqr(legs[0]) < by.distanceToSqr(legs[1]) ? 0 : 1].hurtOrSimulate(source, amount / 2);
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		clear();
	}

	@Override
	public void remove(Entity.RemovalReason reason) {
		clear();
		super.remove(reason);
	}

	private void clear() {
		for (HydraPart part : heads) {
			if (part != null) {
				part.discard();
			}
		}
		for (HydraPart part : legs) {
			if (part != null) {
				part.discard();
			}
		}
		young.forEach(Entity::discard);
	}

	// ---- Gerak ----

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (!(level() instanceof ServerLevel server) || isDeadOrDying()) {
			return;
		}
		quiet = Math.max(0, quiet - 1);
		legRest = Math.max(0, legRest - 1);
		if (current() == null && getTarget() != null) {
			prowl(getTarget());
		}
		arrange();
		for (int i = 1; i < states.length; i++) {
			if (states[i] == State.CUT) {
				beat(server, i);
			}
		}
		// Yang berdiri di dalam badannya terdorong keluar
		for (LivingEntity e : victims(position(), getBbWidth() * 0.45)) {
			if (e.getY() < getY() + 8) {
				Vec3 away = e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.25);
				e.push(away.x, 0, away.z);
				e.syncVelocity = true;
			}
		}
	}

	/** Merayap pelan sampai sasarannya berada di jangkauan terkaman, tidak pernah jauh dari pusat sarangnya. */
	private void prowl(LivingEntity target) {
		face(target.position());
		double d = target.position().subtract(position()).horizontalDistance();
		double step = d > FAR ? 0.26 : d < NEAR ? -0.14 : 0;
		Vec3 to = position().add(target.position().subtract(position()).multiply(1, 0, 1).normalize().scale(step));
		if (nest != null && to.subtract(nest).horizontalDistance() < ROAM) {
			setPos(to.x, nest.y, to.z);
			stride += Math.abs(step);
			if (stride > 7) {
				stride = 0;
				Fx.shake((ServerLevel) level(), position(), 90, 0.25f, 6);
				playSound(SoundEvents.WARDEN_STEP, 6, 0.3f);
			}
		}
	}

	/** Badannya berat: menoleh beberapa derajat tiap tick. Saat menerkam, yang diarahkan ke sasaran adalah kepala yang menerkam. */
	@Override
	protected void face(Vec3 at) {
		Vec3 to = at.subtract(position());
		if (to.horizontalDistanceSqr() < 0.01 || skill() == tail || skill() == topple) {
			return;
		}
		float want = bearing(to) - (skill() != null && skill().name().startsWith("bite") ? AIM[necks.get(skill())] : 0);
		setYRot(Mth.approachDegrees(getYRot(), want, current() == null ? 1.6f : 4));
		yBodyRot = yHeadRot = getYRot();
	}

	private static float bearing(Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(-to.x, to.z));
	}

	/** Derajat ke kanan dari depannya, -180 sampai 180. */
	private float side(Vec3 at) {
		return Mth.wrapDegrees(bearing(at.subtract(position())) - getYRot());
	}

	@Override
	protected boolean ready(Skill skill, LivingEntity target) {
		Integer neck = necks.get(skill);
		float side = side(target.position());
		if (skill == tail) {
			return Math.abs(side) > 110;
		} else if (skill == doom) {
			return finale;
		} else if (neck == null) {
			return Math.abs(side) < 60;
		}
		boolean bite = skill.name().startsWith("bite");
		// Rajanya baru turun menerkam kalau ia sudah bisa dilukai
		return lives(neck) && Math.abs(Mth.wrapDegrees(side - AIM[neck])) < (bite ? 34 : 80) && !(bite && neck == KING && !exposed());
	}

	@Override
	public boolean hasLineOfSight(Entity e) {
		return e.level() == level() && e.distanceToSqr(this) < 140 * 140;
	}

	@Override
	public void travel(Vec3 input) {}

	@Override
	public void push(Entity e) {}

	// ---- Jurus ----

	private void cue(int tick, Runnable run) {
		cues.add(new Cue(tick, run));
	}

	/** Ledakan di titik ini pada tick at, dengan tanda sejak sekarang. */
	private void plant(ServerLevel server, Vec3 where, int now, int at, double radius, double factor, int neck, Consumer<LivingEntity> extra) {
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.CIRCLE, where.add(0, 0.08, 0), COLORS[neck], (float) radius, 1, at - now);
		cue(at, () -> {
			hit(server, where, radius, factor, extra);
			Fx.debris(server, where, 20, radius * 0.4);
		});
	}

	private void hit(ServerLevel server, Vec3 where, double radius, double factor, Consumer<LivingEntity> extra) {
		for (LivingEntity e : victims(where, radius)) {
			if (harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.STEEL, 1);
				extra.accept(e);
			}
		}
	}

	private static final Consumer<LivingEntity> NOTHING = e -> { };

	private void run(int tick) {
		if (tick == 0) {
			cues.clear();
			struck.clear();
		}
		for (Cue cue : List.copyOf(cues)) {
			if (cue.tick == tick) {
				cue.run.run();
			}
		}
	}

	private Vec3 mouth(int neck) {
		return place(HydraPart.Kind.HEAD, neck).add(forward().scale(5));
	}

	private void ray(ServerLevel server, Vec3 a, Vec3 b, int neck, float width, int ticks) {
		Vec3 way = b.subtract(a);
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, a, way.normalize(), COLORS[neck], width, (float) way.length(), ticks);
	}

	private Vec3 level(Vec3 at) {
		return new Vec3(at.x, getY(), at.z);
	}

	/** Setinggi lantai sarangnya, tepat di sasaran. */
	private Vec3 prey() {
		return level(targetSpot(26));
	}

	/** Hentakan kaki depan: gelombang yang harus dilompati. */
	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == 0) {
			struck.clear();
		} else if (tick == 2) {
			from = level(ahead(9));
			warn(server, from, STOMP_RADIUS, STOMP - 2, COLORS[KING]);
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 4, 0.5f);
		} else if (tick == STOMP) {
			Fx.shake(server, from, 60, 1, 16);
			Fx.debris(server, from, 160, 7);
			Fx.boom(server, from, 2);
			playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 6, 0.4f);
			hit(server, from, STOMP_RADIUS, 1.2, e -> push(e, from, 1.4));
			struck.addAll(victims(from, STOMP_RADIUS));
		} else if (tick > STOMP && tick <= STOMP + 14) {
			double r = STOMP_RADIUS + (tick - STOMP) * 1.5;
			Fx.ring(server, from.add(0, 0.3, 0), r, 40, Element.STONE.hit);
			for (LivingEntity e : victims(from, r + 0.8)) {
				if (e.position().subtract(from).horizontalDistance() > r - 0.9 && e.getY() < getY() + 0.7 + 2 && e.onGround() && struck.add(e)) {
					harm(e, 0.8);
				}
			}
		}
	}

	private void bite(ServerLevel server, int tick, int neck) {
		run(tick);
		if (tick == 1) {
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 4, 0.8f + neck * 0.06f);
		} else if (tick == 8) {
			spot = level(world(HydraRig.skull("bite_" + NECKS[neck], 2.2, NECKS[neck])));
			warn(server, spot, BITE_RADIUS, BITE - 8, COLORS[neck]);
			ray(server, level(ahead(12)).add(0, 0.15, 0), spot.add(0, 0.15, 0), neck, 0.3f, BITE - 8);
		} else if (tick == BITE) {
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 6, 0.3f);
			Fx.boom(server, spot, 2);
			Fx.shock(server, spot, element(), 7);
			Fx.debris(server, spot, 100, 2.4);
			Fx.shake(server, spot, 40, 0.9f, 14);
			hit(server, spot, BITE_RADIUS, 1.9, e -> push(e, spot, 1.4));
		} else if (tick > BITE && tick < STUCK_END && tick % 10 == 0) {
			Fx.debris(server, spot, 12, 1.6);
		}
	}

	/** Bara: semburan yang menggaris melintang di depan sasaran, dan garisnya terus menyala. */
	private void ember(ServerLevel server, int tick) {
		run(tick);
		if (tick == 6) {
			spot = prey();
			Vec3 way = spot.subtract(position()).multiply(1, 0, 1).normalize();
			from = new Vec3(-way.z, 0, way.x).scale(random.nextBoolean() ? 1 : -1);
			ray(server, spot.add(from.scale(-18)).add(0, 0.15, 0), spot.add(from.scale(18)).add(0, 0.15, 0), EMBER, 0.8f, SPIT - 6);
			playSound(SoundEvents.BLAZE_AMBIENT, 5, 0.4f);
		} else if (tick >= SPIT && tick < SPIT_END && tick % 2 == 0) {
			Vec3 at = spot.add(from.scale(-18 + 36.0 * (tick - SPIT) / (SPIT_END - SPIT)));
			ray(server, mouth(EMBER), at, EMBER, 0.8f, 3);
			Fx.sound(server, at, SoundEvents.FIRECHARGE_USE, 2, 0.6f);
			for (LivingEntity e : victims(at, 2)) {
				if (struck.add(e) && harm(e, 1.1)) {
					e.igniteForSeconds(4);
				}
			}
			if (tick % 4 == 0) {
				MobZone.spawn(this, at, 1.8, 90, COLORS[EMBER], Element.FIRE.hit, e -> {
					harm(e, 0.25);
					e.igniteForSeconds(2);
				});
			}
		}
	}

	/** Es: bongkahan jatuh mengikuti sasaran, dan yang kena membeku pelan. */
	private void frost(ServerLevel server, int tick) {
		run(tick);
		if (tick >= 8 && tick <= 44 && tick % 6 == 2) {
			for (int i = 0; i < 3; i++) {
				double a = random.nextDouble() * Math.PI * 2, d = i == 0 ? 0 : 4 + random.nextDouble() * 7;
				Vec3 at = prey().add(Math.cos(a) * d, 0, Math.sin(a) * d);
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.METEOR, at, COLORS[FROST], 1.4f, 22, 18);
				plant(server, at, tick, tick + 18, 2.4, 0.8, FROST, e -> {
					e.setTicksFrozen(e.getTicksRequiredToFreeze() + 60);
					e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), this);
				});
				cue(tick + 18, () -> Fx.sound(server, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), 2, 0.6f));
			}
		}
	}

	/** Badai: petir berturut-turut di bawah semua orang, jadi jangan berkumpul dan jangan berhenti. */
	private void storm(ServerLevel server, int tick) {
		run(tick);
		if (tick == 4) {
			playSound(SoundEvents.TRIDENT_THUNDER.value(), 5, 0.6f);
		}
		if (tick >= 10 && tick <= 42 && tick % 8 == 2) {
			for (LivingEntity e : victims(position(), 80)) {
				Vec3 at = level(e.position());
				plant(server, at, tick, tick + 14, 2.8, 0.9, STORM, NOTHING);
				cue(tick + 14, () -> {
					ray(server, at, at.add(random.nextDouble() * 6 - 3, 30, random.nextDouble() * 6 - 3), STORM, 0.7f, 5);
					Fx.shock(server, at, Element.STORM, 3);
					Fx.sound(server, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 3, 1);
				});
			}
		}
	}

	/** Air: tujuh jalur ombak dari badannya, dua di antaranya kosong. */
	private void tide(ServerLevel server, int tick) {
		run(tick);
		int lanes = 7;
		double width = 8;
		if (tick == 6) {
			spot = prey().subtract(position()).multiply(1, 0, 1).normalize();
			from = position();
			// Selalu ada yang kosong di jalur sebelah sasaran, jadi celahnya terjangkau
			int near = random.nextBoolean() ? 2 : 4, far = random.nextBoolean() ? 0 : 6;
			Vec3 right = new Vec3(-spot.z, 0, spot.x);
			for (int i = 0; i < lanes; i++) {
				if (i == near || i == far) {
					continue;
				}
				Vec3 start = from.add(right.scale((i - 3) * width)).add(spot.scale(16));
				ray(server, start.add(0, 0.15, 0), start.add(spot.scale(46)).add(0, 0.15, 0), TIDE, 2.1f, 28);
				for (int t = 0; t < 22; t++) {
					Vec3 at = start.add(spot.scale(t * 2.1));
					boolean show = t % 2 == 0;
					cue(34 + t, () -> {
						if (show) {
							SkillFxEntity.spawn(server, SkillFxEntity.Kind.PILLAR, at, COLORS[TIDE], 2.9f, 4, 6);
							Fx.debris(server, at, 6, 1.4);
						}
						for (LivingEntity e : along(at.add(right.scale(-width / 2)), right, width, 1.4)) {
							if (struck.add(e) && harm(e, 1.4)) {
								push(e, from, 2);
							}
						}
					});
				}
			}
			playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 4, 0.5f);
		} else if (tick >= 34 && tick < 56 && tick % 4 == 0) {
			Fx.sound(server, from.add(spot.scale(16 + (tick - 34) * 2.1)), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3, 0.5f);
		}
	}

	/** Racun: hujan gumpalan yang meninggalkan genangan, makin lama makin sedikit tempat berdiri. */
	private void venom(ServerLevel server, int tick) {
		run(tick);
		if (tick >= SPIT && tick < SPIT_END && tick % 4 == 0) {
			double a = random.nextDouble() * Math.PI * 2, d = tick % 8 == 0 ? 0 : 3 + random.nextDouble() * 8;
			Vec3 at = prey().add(Math.cos(a) * d, 0, Math.sin(a) * d), mouth = mouth(VENOM);
			warn(server, at, 2.4, 24, COLORS[VENOM]);
			playSound(SoundEvents.LLAMA_SPIT, 4, 0.4f);
			lob(at.add(0, 0.3, 0), mouth, COLORS[VENOM], 1.2f, 24, ModParticles.LEAF, landed -> {
				hit(server, level(landed), 2.4, 0.8, e -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), this));
				MobZone.spawn(this, level(landed), 2.4, 140, COLORS[VENOM], ModParticles.LEAF, e -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1), this));
			});
		}
	}

	/** Bayang: sebuah titik gelap menarik semua orang, lalu runtuh. Lari menjauh sejak tandanya muncul. */
	private void umbra(ServerLevel server, int tick) {
		run(tick);
		if (tick == 8) {
			spot = prey();
			plant(server, spot, tick, SPIT_END, 6.5, 1.7, UMBRA, e -> e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60), this));
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.ORB, spot.add(0, 3, 0), 0x0E2A28, 2.4f, 1, SPIT_END - 8);
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 5, 0.4f);
		} else if (tick > SPIT && tick < SPIT_END) {
			if (tick % 3 == 0) {
				ray(server, mouth(UMBRA), spot.add(0, 3, 0), UMBRA, 0.4f, 4);
				Fx.shadow(server, spot.add(0, 1, 0), 10);
			}
			for (LivingEntity e : victims(spot, 24)) {
				Vec3 way = spot.subtract(e.position()).multiply(1, 0, 1);
				if (way.length() > 1.5) {
					way = way.normalize().scale(0.055);
					e.push(way.x, 0, way.z);
					e.syncVelocity = true;
				}
			}
		} else if (tick == SPIT_END) {
			Fx.boom(server, spot, 3);
			Fx.shock(server, spot, Element.SHADOW, 9);
		}
	}

	/** Leher raja menyapu lantai dari kiri ke kanannya. Aman rapat di bawah dadanya atau jauh di luar jangkauannya. */
	private void sweep(ServerLevel server, int tick) {
		if (tick == 0) {
			struck.clear();
		} else if (tick == 8) {
			spot = forward();
			for (int i = -4; i <= 4; i++) {
				Vec3 way = spot.yRot((float) Math.toRadians(i * SWEEP_ANGLE / 4));
				ray(server, position().add(way.scale(SWEEP_NEAR)).add(0, 0.15, 0), position().add(way.scale(SWEEP_FAR)).add(0, 0.15, 0), KING, 0.5f, SWEEP - 8);
			}
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 6, 0.5f);
		}
		if (tick >= SWEEP && tick <= SWEEP_END) {
			scythe(server, spot.yRot((float) Math.toRadians(SWEEP_ANGLE - 2 * SWEEP_ANGLE * (tick - SWEEP) / (SWEEP_END - SWEEP))), SWEEP_NEAR, SWEEP_FAR, 1.6, tick);
		}
	}

	/** Ekornya melecut semua yang ada di belakang, dari kanan ke kirinya. */
	private void tail(ServerLevel server, int tick) {
		if (tick == 0) {
			struck.clear();
		} else if (tick == 2) {
			spot = forward().scale(-1);
			for (int i = -4; i <= 4; i++) {
				Vec3 way = spot.yRot((float) Math.toRadians(i * SWEEP_ANGLE / 4));
				ray(server, position().add(way.scale(LASH_NEAR)).add(0, 0.15, 0), position().add(way.scale(LASH_FAR)).add(0, 0.15, 0), KING, 0.5f, LASH - 2);
			}
		}
		if (tick >= LASH && tick <= LASH_END) {
			scythe(server, spot.yRot((float) Math.toRadians(SWEEP_ANGLE - 2 * SWEEP_ANGLE * (tick - LASH) / (LASH_END - LASH))), LASH_NEAR, LASH_FAR, 1.4, tick);
		}
	}

	private void scythe(ServerLevel server, Vec3 way, double near, double far, double factor, int tick) {
		for (double d = near; d <= far; d += 5) {
			Fx.debris(server, position().add(way.scale(d)), 8, 1);
		}
		if (tick % 4 == 0) {
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 6, 0.2f);
		}
		for (LivingEntity e : along(position().add(way.scale(near)), way, far - near, 2.4)) {
			if (e.getY() < getY() + 5 && struck.add(e) && harm(e, factor)) {
				push(e, position(), 2.4);
			}
		}
	}

	/** Semua kepala menyembur empat ketukan; yang menyala bergantian antara juring genap dan ganjil. */
	private void chorus(ServerLevel server, int tick) {
		run(tick);
		if (tick != 6) {
			return;
		}
		Vec3 ahead = spot = forward();
		playSound(SoundEvents.ENDER_DRAGON_GROWL, 8, 0.4f);
		for (int beat = 0; beat < CHORUS_BEATS; beat++) {
			int at = 28 + beat * CHORUS_GAP;
			for (int w = beat % 2; w < WEDGES; w += 2) {
				Vec3 way = spot.yRot((float) Math.toRadians((w - (WEDGES - 1) / 2.0) * WEDGE));
				int neck = LANES[w % LANES.length];
				Vec3 near = position().add(way.scale(CHORUS_NEAR)), far = position().add(way.scale(CHORUS_FAR));
				cue(Math.max(7, at - 22), () -> ray(server, near.add(0, 0.15, 0), far.add(0, 0.15, 0), neck, 2, at - Math.max(7, at - 22)));
				int number = w;
				cue(at, () -> wedge(server, ahead, way, number, neck));
			}
			cue(at, () -> {
				Fx.shake(server, position(), 60, 0.6f, 8);
				playSound(SoundEvents.DRAGON_FIREBALL_EXPLODE, 6, 0.6f);
			});
		}
	}

	private static final int[] LANES = {VENOM, STORM, EMBER, KING, FROST, TIDE, UMBRA};

	private void wedge(ServerLevel server, Vec3 ahead, Vec3 way, int number, int neck) {
		if (lives(neck)) {
			ray(server, mouth(neck), position().add(way.scale(CHORUS_NEAR + 20)), neck, 1.8f, 7);
		}
		for (double d = CHORUS_NEAR + 3; d < CHORUS_FAR; d += 6) {
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.PILLAR, position().add(way.scale(d)), COLORS[neck], (float) (d * 0.1), 3, 7);
		}
		for (LivingEntity e : victims(position(), CHORUS_FAR)) {
			Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
			// Dihitung sebagai nomor juring, supaya yang berdiri tepat di garis batas tidak lolos dari kedua sisinya
			double turn = Mth.wrapDegrees(Math.toDegrees(Mth.atan2(to.x, to.z) - Mth.atan2(ahead.x, ahead.z)));
			if (to.length() > CHORUS_NEAR && Mth.floor(turn / WEDGE + WEDGES / 2.0) == number) {
				harm(e, 0.9);
			}
		}
	}

	/** Telur-telurnya menetas di sekelilingnya. */
	private void brood(ServerLevel server, int tick) {
		if (tick == HATCH) {
			young.removeIf(e -> !e.isAlive());
			playSound(SoundEvents.TURTLE_EGG_HATCH, 6, 0.4f);
			for (int i = 0; i < BROOD && young.size() < BROOD_LIMIT; i++) {
				Vec3 at = position().add(forward().yRot((float) Math.toRadians((i - 1) * 50)).scale(24));
				Fx.debris(server, at, 40, 1);
				Fx.shock(server, at, element(), 3);
				CaveMob child = minion(server, ModMonsters.HYDRA_SPAWN, at, 0);
				if (child != null) {
					young.add(child);
				}
			}
		}
	}

	/** Jurus terakhir raja: lima lengan ledakan yang berputar keluar, ditambah satu yang selalu mengejar. */
	private void doom(ServerLevel server, int tick) {
		run(tick);
		if (tick == 4) {
			from = level(position());
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 8, 0.3f);
		}
		if (tick >= 14 && tick <= 78 && tick % 4 == 2) {
			int k = (tick - 14) / 4;
			for (int arm = 0; arm < 5; arm++) {
				double a = k * 0.22 + arm * Math.PI * 2 / 5, r = 15 + k * 2.6;
				Vec3 at = from.add(Math.cos(a) * r, 0, Math.sin(a) * r);
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.METEOR, at, COLORS[KING], 1.6f, 26, 18);
				plant(server, at, tick, tick + 18, 3.6, 0.9, KING, NOTHING);
			}
			if (k % 3 == 0) {
				plant(server, prey(), tick, tick + 18, 3, 0.9, KING, NOTHING);
				cue(tick + 18, () -> Fx.sound(server, from, SoundEvents.DRAGON_FIREBALL_EXPLODE, 5, 0.8f));
			}
		}
	}

	/** Kakinya patah: semua kepala terkulai dan bisa dipukul selama enam detik. */
	private void topple(ServerLevel server, int tick) {
		if (tick == 1) {
			playSound(SoundEvents.ENDER_DRAGON_HURT, 8, 0.4f);
			tell("mineadd.hydra.topple");
		} else if (tick == STOMP) {
			Fx.shake(server, position(), 70, 1, 24);
			Fx.debris(server, position(), 160, 8);
			playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 8, 0.3f);
			hit(server, level(ahead(28)), 12, 0.8, e -> push(e, position(), 1));
		}
	}

	// ---- Muncul dan mati ----

	@Override
	protected int emergeLength() {
		return ARRIVAL;
	}

	@Override
	protected int deathLength() {
		return 160;
	}

	/** Tiap kepala menembus lantai sendiri-sendiri, lalu badannya menyusul. Kameranya diatur HydraArrival. */
	@Override
	protected void emerge(ServerLevel server, int tick) {
		if (tick < RISEN && tick % 5 == 0) {
			Fx.shake(server, position(), 130, 0.12f + tick * 0.003f, 6);
			Fx.sound(server, position(), SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 5, 0.3f + tick * 0.002f);
			Fx.debris(server, position(), 40, 4 + tick * 0.08);
		}
		if (tick % 24 == 2 && tick < BREACH[KING]) {
			Fx.sound(server, position(), SoundEvents.WARDEN_HEARTBEAT, 8, 0.5f);
		}
		for (int i = 0; i < BREACH.length; i++) {
			if (tick == BREACH[i]) {
				Vec3 at = level(world(HydraRig.skull(EMERGE, (tick + 6) / 20.0, NECKS[i])));
				Fx.boom(server, at, i == KING ? 3 : 2);
				Fx.debris(server, at, i == KING ? 160 : 90, i == KING ? 5 : 3);
				Fx.shock(server, at, element(), i == KING ? 14 : 8);
				Fx.shake(server, position(), 130, i == KING ? 0.9f : 0.5f, 12);
				Fx.sound(server, at, SoundEvents.ENDER_DRAGON_GROWL, 8, i == KING ? 0.4f : 0.7f + i * 0.05f);
				thorns(server, at, i == KING ? 8 : 5, 10, 1, i == KING ? 7 : 4, stone, shine);
			}
		}
		if (tick == RISEN) {
			Vec3 at = level(ahead(9));
			Fx.boom(server, at, 3);
			Fx.debris(server, at, 200, 10);
			Fx.shock(server, at, Element.STONE, 22);
			Fx.shake(server, position(), 130, 1, 24);
			Fx.sound(server, at, SoundEvents.WARDEN_ATTACK_IMPACT, 10, 0.3f);
			thorns(server, position(), 26, 36, 1.4f, 8, stone, shine);
		} else if (tick == ROARS) {
			Fx.sound(server, position(), SoundEvents.WARDEN_ROAR, 10, 0.4f);
			Fx.sound(server, position(), SoundEvents.ENDER_DRAGON_GROWL, 10, 0.35f);
			Fx.sound(server, position(), SoundEvents.WITHER_SPAWN, 8, 0.5f);
			Fx.shake(server, position(), 130, 1, 36);
		}
		if (tick >= ROARS && tick < ROARS + 28 && tick % 5 == 0) {
			Fx.shock(server, position(), element(), 12 + (tick - ROARS));
		}
	}

	/** Cahaya bocor dari retakannya selama ia sekarat, lalu kepalanya menghantam lantai dan semuanya padam. */
	@Override
	protected void tickDeath() {
		if (level() instanceof ServerLevel server) {
			int t = deathTime;
			if (t < 96 && t % (t < 60 ? 12 : 6) == 0) {
				double a = random.nextDouble() * Math.PI * 2;
				Vec3 at = position().add(Math.cos(a) * 6, 14 + random.nextInt(10), Math.sin(a) * 6);
				ray(server, at, at.add(Math.cos(a) * 30, 10 + random.nextInt(30), Math.sin(a) * 30), KING, 0.8f, 14);
				Fx.sound(server, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), 6, 0.4f);
				Fx.shake(server, position(), 130, 0.3f, 8);
			}
			if (t == 68) {
				Fx.sound(server, position(), SoundEvents.ENDER_DRAGON_DEATH, 10, 0.5f);
				Fx.shake(server, position(), 130, 0.8f, 30);
			} else if (t == 96 || t == 116) {
				Vec3 at = level(ahead(t == 96 ? 9 : 48));
				Fx.boom(server, at, 3);
				Fx.debris(server, at, 200, t == 96 ? 9 : 5);
				Fx.shock(server, at, Element.STONE, 20);
				Fx.shake(server, position(), 130, 1, 24);
				Fx.sound(server, at, SoundEvents.WARDEN_ATTACK_IMPACT, 10, 0.3f);
			} else if (t == 158) {
				for (int i = 0; i <= 4; i++) {
					Vec3 at = level(ahead(i * 11));
					Fx.boom(server, at, 2);
					Fx.shock(server, at, element(), 12);
					Fx.arcane(server, at.add(0, 4, 0), 60, 5, 0.3);
				}
			}
		}
		super.tickDeath();
	}

	@Override
	protected void enrage(ServerLevel server) {
		thorns(server, position(), 26, 36, 1.4f, 8, stone, shine);
		Fx.shake(server, position(), 90, 1, 30);
	}

	@Override
	public AABB drawnBox(AABB body) {
		return super.drawnBox(body).inflate(56, 60, 56);
	}
}
