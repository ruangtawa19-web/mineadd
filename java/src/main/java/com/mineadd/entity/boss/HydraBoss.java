package com.mineadd.entity.boss;

import com.mineadd.Balance;
import com.mineadd.entity.BossBars;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.entity.monster.MobBolt;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import com.mineadd.story.Descent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dasar bos kecil dungeon Hydra: muncul dari lantai, dua fase, raungan di antaranya, dan sekantong jurus yang semuanya
 * keluar sekali sebelum ada yang terulang. Tiap bos hanya menulis jurusnya sendiri. Animasi wajib di modelnya: idle, walk,
 * attack, roar, emerge, stagger, death, dan satu untuk tiap jurus dengan nama yang sama.
 */
public abstract class HydraBoss extends CaveMob {
	/** Dipanggil tiap tick jurus, mulai dari 0. */
	protected interface Act {
		void tick(ServerLevel level, int tick);
	}

	/**
	 * phase = fase pertama jurus ini keluar, 0 = tidak pernah dipilih sendiri. hurts = melukai. wide = berlari menyamping saja
	 * tidak cukup untuk lolos tanpa luka: harus lewat celahnya, melompat, atau menjauh.
	 */
	public record Skill(String name, int phase, Move move, boolean hurts, boolean wide, Act act) {}

	/** Lingkaran bertanda yang akan meledak pada tick itu; fx = hiasannya. */
	private record Burst(Vec3 at, int tick, double radius, double factor, Consumer<Vec3> fx) {}

	protected static final String EMERGE = "emerge";
	private static final String ROAR = "roar", STAGGER = "stagger";
	private static final int ROAR_OPEN = 13;
	private static final double LOB_GRAVITY = 0.06;

	private final List<Skill> skills = new ArrayList<>(), bag = new ArrayList<>();
	private final List<Burst> bursts = new ArrayList<>();
	/** Yang sudah kena jurus ini; dikosongkan tiap jurus dimulai. */
	protected final Set<LivingEntity> struck = new HashSet<>();
	private final Skill roar, emerge, stagger;
	private final ServerBossEvent bar;
	private Skill last, now;
	private int phase = 1;
	/** Pusat arena. null = tidak terikat, misalnya dari telur spawn. */
	private Vec3 home;
	private double leash, depth;

	protected HydraBoss(EntityType<? extends HydraBoss> type, Level level, Move attack, Voice voice) {
		super(type, level, attack, new Move(1, 1, 0, 0, 0), voice);
		bar = new ServerBossEvent(java.util.UUID.randomUUID(), BossBars.name(getDisplayName(), id()), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
		roar = skill(ROAR, 0, 0, 40, 0, 0, this::roar);
		emerge = skill(EMERGE, 0, 0, emergeLength(), 0, 0, this::emerge);
		stagger = skill(STAGGER, 0, 0, 60, 0, 0, (server, tick) -> { });
		xpReward = 200;
		setPersistenceRequired();
	}

	private String id() {
		return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
	}

	/** lock = tick saat arahnya dikunci; near dan far = jarak sasaran yang masuk akal. */
	protected final Skill skill(String name, int phase, int lock, int length, double near, double far, Act act) {
		return skill(name, phase, lock, length, near, far, true, false, act);
	}

	protected final Skill skill(String name, int phase, int lock, int length, double near, double far, boolean hurts, boolean wide, Act act) {
		Skill s = new Skill(name, phase, new Move(lock + 4, length, near, far, 0), hurts, wide, act);
		skills.add(s);
		return s;
	}

	/** Tick ke berapa di gerakan yang sedang berjalan. */
	public int actTick() {
		return tickInMove();
	}

	public List<Skill> skills() {
		return skills;
	}

	/** 1 atau 2. */
	public int phase() {
		return phase;
	}

	/** Jurus yang sedang berjalan, null kalau tidak ada. */
	public Skill skill() {
		return current() == null || current() == attack ? null : now;
	}

	/** Mengikat bos ke arenanya dan memulai kemunculannya. depth = 0 di lantai 1, 1 di lantai 99: sekuat apa pengikutnya. Bos yang terikat tidak ikut disimpan; ia bangkit lagi saat arenanya didatangi. */
	public void awaken(Vec3 center, double radius, double depth) {
		this.depth = depth;
		home = center;
		leash = radius;
		start(emerge);
	}

	public void start(Skill skill) {
		now = last = skill;
		begin(skill.move);
	}

	protected void stun() {
		start(stagger);
	}

	/** Selama ini semua serangan mentah: sedang muncul atau meraung. */
	protected boolean guarded() {
		Skill s = skill();
		return s == emerge || s == roar;
	}

	@Override
	protected Move pickSpecial(LivingEntity target, double gap) {
		for (int round = 0; round < 2; round++) {
			for (Skill s : bag) {
				if (s != last && ready(s, target) && gap >= s.move.min() && gap <= s.move.max()) {
					bag.remove(s);
					now = last = s;
					return s.move;
				}
			}
			bag.clear();
			skills.stream().filter(s -> s.phase > 0 && s.phase <= phase).forEach(s -> bag.add(random.nextInt(bag.size() + 1), s));
		}
		return null;
	}

	/** Boleh dipakai sekarang, selain soal fase dan jaraknya. */
	protected boolean ready(Skill skill, LivingEntity target) {
		return true;
	}

	/** Meraung di luar pergantian fase. */
	protected void bellow() {
		start(roar);
	}

	@Override
	protected int restAfter(Move done) {
		return phase == 1 ? Balance.HYDRA_BOSS_REST : Balance.HYDRA_BOSS_REST / 2;
	}

	@Override
	protected String animation(Move of) {
		return of == attack ? super.animation(of) : now.name;
	}

	@Override
	protected Collection<String> animations() {
		return Stream.concat(super.animations().stream().limit(1), skills.stream().map(Skill::name)).toList();
	}

	@Override
	protected final void special(ServerLevel server, int tick) {
		if (tick == 0) {
			bursts.clear();
			struck.clear();
		}
		now.act.tick(server, tick);
		for (Burst b : List.copyOf(bursts)) {
			if (b.tick == tick) {
				blast(server, b.at, b.radius, b.factor, 0.3);
				b.fx.accept(b.at);
			}
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		bar.setProgress(getHealth() / getMaxHealth());
		if (phase == 1 && getHealth() <= getMaxHealth() * Balance.HYDRA_BOSS_RAGE && !guarded() && !Showcase.holds(this)) {
			phase = 2;
			bag.clear();
			start(roar);
		}
		super.customServerAiStep(level);
		if (home != null && current() == null && horizontal(position()) > leash) {
			getNavigation().moveTo(home.x, home.y, home.z, 1);
		}
	}

	@Override
	protected boolean mayChase(LivingEntity target) {
		return home == null || horizontal(target.position()) < leash;
	}

	/** Pusat arenanya, null = tidak terikat. */
	protected Vec3 home() {
		return home;
	}

	private double horizontal(Vec3 at) {
		return at.subtract(home).horizontalDistance();
	}

	private void roar(ServerLevel server, int tick) {
		if (tick == 2) {
			Fx.sound(server, position(), SoundEvents.WARDEN_SONIC_CHARGE, 2, 0.5f);
		} else if (tick == ROAR_OPEN) {
			Fx.sound(server, position(), SoundEvents.WARDEN_ROAR, 3, 0.6f);
			Fx.shake(server, position(), 40, 0.7f, 24);
			enrage(server);
			for (LivingEntity e : victims(position(), 9)) {
				push(e, position(), 1.6);
			}
		}
		if (tick >= ROAR_OPEN && tick < ROAR_OPEN + 16 && (tick - ROAR_OPEN) % 5 == 0) {
			Fx.shock(server, position(), element(), 9);
		}
	}

	protected void emerge(ServerLevel server, int tick) {
		if (tick < 40 && tick % 4 == 0) {
			Fx.debris(server, position(), 30, getBbWidth() * 0.6);
			Fx.sound(server, position(), SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 2, 0.4f + tick * 0.005f);
		}
		if (tick == 18) {
			Fx.boom(server, position(), 1);
			Fx.shock(server, position(), Element.STONE, 6);
		} else if (tick == 44) {
			Fx.sound(server, position(), SoundEvents.WARDEN_ROAR, 3, 0.6f);
			Fx.shake(server, position(), 40, 0.6f, 20);
			Fx.shock(server, position(), element(), 10);
		}
	}

	/** Hanya bayangan dari bos yang asli: tanpa bar, tidak disimpan. */
	protected boolean isEcho() {
		return false;
	}

	/** Elemen efek bos ini. */
	protected abstract Element element();

	/** Yang khas dari bos ini saat masuk fase dua. */
	protected void enrage(ServerLevel server) {}

	/** Sedang lengah: pukulan sekarang lebih sakit dari biasanya. */
	public boolean isOpen() {
		return !guarded() && weakness() > 1;
	}

	/** Damage yang masuk dikali angka ini, misalnya saat titik lemahnya terbuka. */
	protected float weakness() {
		return skill() == stagger ? 2 : 1;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? super.hurtServer(level, source, amount) : !guarded() && super.hurtServer(level, source, amount * weakness());
	}

	/** Titik di depan, setinggi kaki. */
	protected Vec3 ahead(double distance) {
		return position().add(forward().scale(distance));
	}

	/** Tepat di pusat sasaran, atau di depan kalau tidak ada. */
	protected Vec3 targetSpot(double otherwise) {
		return getTarget() == null ? ahead(otherwise) : new Vec3(getTarget().getX(), getTarget().onGround() ? getTarget().getY() : Math.min(getTarget().getY(), getY() + 1), getTarget().getZ());
	}

	/** Semua yang berdiri di jalur lurus dari from sepanjang length, selebar width ke tiap sisi. */
	protected List<LivingEntity> along(Vec3 from, Vec3 way, double length, double width) {
		List<LivingEntity> found = victims(from.add(way.scale(length / 2)), length / 2 + width);
		found.removeIf(e -> {
			Vec3 to = e.position().subtract(from).multiply(1, 0, 1);
			double d = to.dot(way);
			return d < 0 || d > length || to.subtract(way.scale(d)).length() > width + e.getBbWidth() / 2;
		});
		return found;
	}

	/** Damage dan lontaran ke atas untuk semua yang ada di lingkaran ini. */
	protected void blast(ServerLevel server, Vec3 at, double radius, double factor, double lift) {
		Fx.shock(server, at, element(), radius);
		Fx.debris(server, at, (int) (radius * 12), radius * 0.4);
		Fx.sound(server, at, ModSounds.BOOM, 1.2f, 0.8f);
		for (LivingEntity e : victims(at, radius)) {
			if (Math.abs(e.getY() - at.y) < 3 && harm(e, factor)) {
				e.setDeltaMovement(e.getDeltaMovement().add(0, lift, 0));
				e.syncVelocity = true;
			}
		}
	}

	/** Menandai lingkaran yang meledak delay tick lagi, selama jurus ini masih berjalan. */
	protected void plant(ServerLevel server, Vec3 at, int delay, double radius, double factor, int color, Consumer<Vec3> fx) {
		bursts.add(new Burst(at, tickInMove() - 1 + delay, radius, factor, fx));
		warn(server, at, radius, delay, color);
	}

	/** Damage sekali saja selama jurus ini. */
	protected boolean harmOnce(LivingEntity e, double factor) {
		return struck.add(e) && harm(e, factor);
	}

	/** Garis tipis di lantai: serangan akan lewat di situ. */
	protected void aim(ServerLevel server, Vec3 from, Vec3 way, double length, double width, int ticks, int color) {
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, from.add(0, 0.15, 0), way, color, 0.2f, (float) length, ticks);
		for (double d = width; d < length; d += width * 2) {
			warn(server, from.add(way.scale(d)), width, ticks, color);
		}
	}

	/** Pindah seketika ke sini kalau badannya muat. */
	protected void relocate(Vec3 at) {
		if (level().noCollision(this, getBoundingBox().move(at.subtract(position())).deflate(0.6))) {
			setPos(at);
		}
	}

	protected boolean during(Skill of, int from, int to) {
		return skill() == of && actTick() >= from && actTick() < to;
	}

	/** Lemparan blok melengkung yang mendarat di at tepat sesudah time tick, kalau tidak ada yang menghalangi. splash menerima titik jatuhnya. */
	protected void lob(Vec3 at, Vec3 from, BlockState block, float size, int time, ParticleOptions trail, Consumer<Vec3> splash) {
		land(MobBolt.hurl(this, from, arc(at, from, time), block, size, element(), trail), at, splash);
	}

	/** Seperti di atas, tapi gumpalan berwarna. */
	protected void lob(Vec3 at, Vec3 from, int color, float size, int time, ParticleOptions trail, Consumer<Vec3> splash) {
		land(MobBolt.spit(this, from, arc(at, from, time), color, size, element(), trail), at, splash);
	}

	private static Vec3 arc(Vec3 at, Vec3 from, int time) {
		return at.subtract(from).scale(1.0 / time).add(0, LOB_GRAVITY * (time - 1) / 2, 0);
	}

	private static void land(MobBolt bolt, Vec3 at, Consumer<Vec3> splash) {
		bolt.falling(LOB_GRAVITY).then((level, victim) -> splash.accept(victim == null ? at : new Vec3(victim.getX(), at.y, victim.getZ())));
	}

	/** Lingkaran duri yang menyembul; hiasan saja, damage-nya diatur jurus. Tiap duri ketiga memakai blok aksen. */
	protected void thorns(ServerLevel server, Vec3 at, double radius, int count, float width, float height, BlockState main, BlockState accent) {
		double turn = random.nextDouble();
		for (int i = 0; i < count; i++) {
			double a = Math.PI * 2 * (i + turn) / count;
			SkillFxEntity.thorn(server, i % 3 == 0 ? accent : main, at.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), width, height * (0.8f + random.nextFloat() * 0.4f), 18);
		}
	}

	/** Pengikut yang ikut sekuat monster lain di lantainya. health = nyawa dasarnya, 0 = bawaan. */
	protected CaveMob minion(ServerLevel server, EntityType<? extends CaveMob> type, Vec3 at, double health) {
		CaveMob child = type.create(server, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (child == null) {
			return null;
		}
		if (health > 0) {
			child.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		}
		child.getAttribute(Attributes.MAX_HEALTH).setBaseValue(child.getAttributeBaseValue(Attributes.MAX_HEALTH) * (1 + Balance.HYDRA_HEALTH * depth));
		child.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(child.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) * (1 + Balance.HYDRA_DAMAGE * depth));
		child.setHealth(child.getMaxHealth());
		child.snapTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
		child.setTarget(getTarget());
		server.addFreshEntity(child);
		return child;
	}

	/** Satu duri dengan blok utama atau aksen. */
	protected void stab(ServerLevel server, Vec3 at, float width, float height, BlockState main, BlockState accent) {
		SkillFxEntity.thorn(server, random.nextInt(3) == 0 ? accent : main, at, width, height, 18);
	}

	@Override
	public boolean causeFallDamage(float distance, float factor, DamageSource source) {
		return false;
	}

	/** Lama gerakan "emerge" dalam tick. Dipanggil dari konstruktor, jadi hanya boleh mengembalikan angka tetap. */
	protected int emergeLength() {
		return 60;
	}

	/** Lama gerakan "death" dalam tick. */
	protected int deathLength() {
		return 60;
	}

	/** Robohnya lebih lama dari satu detik bawaan Minecraft. */
	@Override
	protected void tickDeath() {
		if (++deathTime >= deathLength() && !level().isClientSide() && !isRemoved()) {
			level().broadcastEntityEvent(this, (byte) 60);
			remove(RemovalReason.KILLED);
		}
	}

	@Override
	public boolean shouldBeSaved() {
		return home == null && !isEcho() && super.shouldBeSaved();
	}

	@Override
	protected boolean shouldDespawnInPeaceful() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean canChangeDimensions(Level from, Level to) {
		return false;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(4);
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		if (!isEcho() && !entityTags().contains(Descent.TAG)) { // lima pengejar sekaligus akan memenuhi layar dengan bar
			bar.addPlayer(player);
		}
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bar.removePlayer(player);
	}

	@Override
	public void setCustomName(Component name) {
		super.setCustomName(name);
		bar.setName(BossBars.name(getDisplayName(), id()));
	}

	@Override
	public void remove(Entity.RemovalReason reason) {
		bar.removeAllPlayers();
		super.remove(reason);
	}
}
