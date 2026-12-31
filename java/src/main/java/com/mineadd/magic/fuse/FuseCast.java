package com.mineadd.magic.fuse;

import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.level.Levels;
import com.mineadd.magic.Later;
import com.mineadd.magic.Spells;
import com.mineadd.magic.Streak;
import com.mineadd.magic.art.Rank;
import com.mineadd.magic.craft.Blow;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.magic.craft.Power;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Satu temuan yang sedang berjalan: tiap kategori satu metode, dan sifat isinya berlaku sama untuk semuanya lewat {@link #landed}. */
class FuseCast extends Blow {
	static final int AOE_WAIT = 12, AREA_PULSES = 5, SECOND = 20;
	private static final int BUFF_TIME = 400, GUARD_TIME = 160, STUN_TIME = 40, LASTING_PLAYER = 3, LASTING_ALL = 12;
	static final int DOMAIN_TIME = 200, SUMMON_TIME = 600, SUMMON_SHOT = 30, SUMMON_MOST = 2;
	/** Tanda peringatan ultimate, lama satu gilirannya, dan jeda sebelum ledakan akhirnya. */
	static final int OMEN = 30, ACT = 18, FINALE = 12;
	private static final float ACTS_PART = 2, FINALE_PART = 2;
	private static final double SUMMON_REACH = 12, SPREAD = 9;
	private static final float BOLT_PART = 0.4f;
	private static final double BASIC_REACH = 18, DAMAGE_REACH = 28, PACE = 1.6;
	private static final float LEECH_MOST = 6;
	private static final Map<Atom, Holder<MobEffect>> GOOD = Map.of(Atom.FIRE, MobEffects.STRENGTH, Atom.WATER, MobEffects.REGENERATION, Atom.EARTH, MobEffects.RESISTANCE,
			Atom.WIND, MobEffects.SPEED, Atom.LIGHT, MobEffects.ABSORPTION, Atom.DARK, MobEffects.NIGHT_VISION);
	private static final Set<Atom> MOVES = Set.of(Atom.DASH, Atom.LEAP, Atom.DODGE);
	/** Sihir yang bertahan, dari yang paling lama. Yang kelebihan dihentikan. */
	private static final Deque<FuseCast> LASTING = new ArrayDeque<>();

	protected final Cast cast;
	protected final Rank rank;
	/** Sifat bagian sihirnya; kosong untuk skill murni. */
	private final Map<Trait, Float> traits;
	protected final Set<LivingEntity> met = new HashSet<>();
	private final Set<LivingEntity> blessed = new HashSet<>();
	private float leeched;
	private boolean rewarded, chaining;
	protected boolean over;
	/** Sudah melukai seseorang. */
	protected boolean struck;
	/** Sisa blok bekas yang boleh ditinggalkan pemakaian ini. */
	private int marks;
	/** Sudah pernah kena sifat penuhnya: yang diulang terus-menerus tidak boleh mengunci musuhnya. */
	protected boolean repeat;
	/** Gambar yang ikut hilang kalau sihirnya dihentikan. */
	protected final List<Entity> props = new ArrayList<>();

	/** Pengali satu pemakaian di luar isinya: tongkat dan ketepatan pemakainya. worth = pengali poin latihannya. */
	record Charge(float damage, float size, float worth) {}

	protected FuseCast(ServerPlayer player, Cast cast, Charge charge, Vec3 target) {
		super(player, cast.thing().isSpell(), cast.first(), List.of(), cast.damage() * (1 + traits(cast).getOrDefault(Trait.DAMAGE, 0f)), cast.kind().size, 0,
				new Power(charge.damage * Practice.damage(cast, Practice.level(player, cast)), charge.size * Growth.SIZE.at(cast, Practice.rank(Practice.level(player, cast))), 1, cast.second(), Practice.counter(player, cast, charge.worth)), target);
		this.cast = cast;
		rank = Practice.rank(Practice.level(player, cast));
		traits = traits(cast);
		marks = Residue.most(cast);
	}

	/** Dipakai mob: damagenya sudah jadi, tanpa level dan tongkat. */
	protected FuseCast(Mob mob, Cast cast, float damage, Rank rank, Vec3 target) {
		super(mob, cast.thing().isSpell(), cast.first(), List.of(), damage, cast.kind().size, 0, new Power(1, Growth.SIZE.at(cast, rank), 1, cast.second(), e -> Bestiary.met(e, mob, cast.id())), target);
		this.cast = cast;
		this.rank = rank;
		traits = traits(cast);
	}

	private static Map<Trait, Float> traits(Cast cast) {
		return cast.essence() == null ? Map.of() : Trait.of(cast.essence());
	}

	/** Disiapkan tapi belum berjalan. */
	static FuseCast of(ServerPlayer player, Cast cast, Charge charge) {
		return cast.thing().isSpell() ? new FuseCast(player, cast, charge, Spells.aim(player.level(), player)) : new FuseMove(player, cast, charge, Course.plan(player, cast));
	}

	static void start(ServerPlayer player, Cast cast, float wand) {
		of(player, cast, new Charge(wand, 1, 1)).run();
	}

	/** Dari mob ke titik yang sudah dikunci; arah pandangnya sudah diatur pemanggilnya. */
	static FuseCast of(Mob mob, Cast cast, float damage, Rank rank, Vec3 target) {
		return cast.thing().isSpell() ? new FuseCast(mob, cast, damage, rank, target) : new FuseMove(mob, cast, damage, rank, Course.plan(mob, cast, rank));
	}

	/** Selama ini pemakainya tidak bisa menyerang lagi, dalam tick. */
	int length() {
		return 0;
	}

	static void clearAll() {
		LASTING.clear();
	}

	void run() {
		switch (cast.kind()) {
			case BASIC -> bolts(BASIC_REACH, false);
			case DAMAGE -> bolts(DAMAGE_REACH, true);
			case AOE -> blast();
			case AREA -> area();
			case BUFF -> buff();
			case HEAL -> heal();
			case GUARD -> guard();
			case STUN -> stun();
			case DOMAIN -> domain();
			case SUMMON -> summon();
			case ULTIMATE -> ultimate();
			default -> throw new IllegalStateException(cast.id()); // yang bergerak ada di FuseMove
		}
	}

	/** Meleset memutus hitungan kombo. Yang hanya berpindah tempat dan yang tidak menyerang tidak bisa meleset. */
	final void watch() {
		boolean aims = switch (cast.kind()) {
			case BASIC, DAMAGE, AOE, STUN -> true;
			case JAB, STRIKE, CONTROL, TIP, TOUCH, CLOAK -> !MOVES.containsAll(cast.thing().atoms());
			default -> false;
		};
		if (aims) {
			watch(Math.max(length(), 20) + 6);
		}
	}

	private void watch(int wait) {
		later(wait, () -> {
			if (length() > wait) { // jalurnya memanjang karena pantulannya diarahkan
				watch(length() - wait + 6);
			} else if (!struck) {
				Streak.of(player).lose();
			}
		});
	}

	private float get(Trait trait) {
		return traits.getOrDefault(trait, 0f);
	}

	private int ticks(Trait trait) {
		return Math.round(get(trait) * SECOND);
	}

	/** Porsi satu elemen, 0 sampai 1. */
	private float part(Atom atom) {
		if (cast.essence() == null) {
			return 0;
		}
		List<Atom> atoms = cast.essence().atoms();
		return (float) Collections.frequency(atoms, atom) / atoms.size();
	}

	/** Bekasnya di dunia; depth = dalamnya kawah kalau isinya tanah. */
	protected final void scar(Thing thing, Vec3 at, double radius, int depth) {
		if (player == null) {
			return; // mob tidak mengubah tanah siapa pun
		}
		marks -= Residue.leave(player, cast, thing, at, radius, depth, marks);
	}

	// Kategori

	/** Yang bertambah di rank ini. */
	protected final float grown(Growth growth) {
		return growth.at(cast, rank);
	}

	protected final int longer(int ticks) {
		return Math.round(ticks * grown(Growth.TIME));
	}

	/** Yang pertama ke tengah dengan damage penuh, tambahan dari rank menyebar ke kedua sisinya. */
	private void bolts(double reach, boolean big) {
		Fx.sound(level, tip, big ? ModSounds.LANCE : ModSounds.cast(element), big ? 0.8f : 0.5f, big ? 1 : 1.3f);
		for (int i = 0; i < grown(Growth.BOLTS); i++) {
			bolt(reach, big, (i + 1) / 2 * (i % 2 == 0 ? SPREAD : -SPREAD), i == 0 ? 1 : BOLT_PART);
		}
	}

	/** Terbang lurus dan berhenti di musuh atau dinding pertama; yang besar meledak di sana. turn = belokannya dalam derajat. */
	private void bolt(double reach, boolean big, double turn, float part) {
		LivingEntity aimed = player == null ? null : BeginnerWandItem.aimed(level, player);
		Vec3 way = (aimed == null ? eye.add(look.scale(reach)) : aimed.getBoundingBox().getCenter()).subtract(tip).normalize().yRot((float) Math.toRadians(turn)), end = wall(tip, way, reach);
		double full = tip.distanceTo(end);
		boolean[] landed = {false};
		for (int i = 0; i == 0 || i * PACE < full; i++) {
			int step = i;
			later(i, () -> {
				if (landed[0]) {
					return;
				}
				Vec3 a = tip.add(way.scale(Math.min(full, step * PACE))), b = tip.add(way.scale(Math.min(full, (step + 1) * PACE)));
				fx().beam(level, a, b, big ? 0.3f : 0.14f, big ? 5 : 3);
				LivingEntity struck = near(a.add(b).scale(0.5), PACE).stream()
						.filter(e -> e.getBoundingBox().inflate(size * 0.3).clip(a, b).isPresent() || e.getBoundingBox().inflate(size * 0.3).contains(a))
						.min(Comparator.comparingDouble(e -> e.distanceToSqr(tip))).orElse(null);
				if (struck == null && (step + 1) * PACE < full) {
					return;
				}
				landed[0] = true;
				Vec3 at = struck == null ? b : struck.getBoundingBox().getCenter();
				if (struck != null) {
					hit(struck, part, tip);
				} else {
					Fx.hit(level, at, element, 0.9);
				}
				if (big) {
					bloom(at.subtract(0, 0.5, 0), size, 0.4f);
					foes(at.subtract(0, 0.5, 0), size).stream().filter(e -> e != struck).forEach(e -> hit(e, 0.5f * part, at));
					scar(cast.essence(), at, size * 0.8, 0);
				}
			});
		}
	}

	private void blast() {
		fx().circle(level, target, size, AOE_WAIT + 4);
		later(AOE_WAIT, () -> {
			for (int i = 0; i < 7; i++) {
				double a = Math.PI * 2 * i / 7;
				fx().spike(level, floor(target.add(Math.cos(a) * size * 0.6, 0, Math.sin(a) * size * 0.6)), 1.4, 14);
			}
			burst(target, size, 1, 0.9f);
			scar(cast.essence(), target, size, 1);
		});
		if (grown(Growth.CLOSE) > 0) {
			later(AOE_WAIT + 12, () -> burst(target, size * 1.2, grown(Growth.CLOSE), 0.6f));
		}
	}

	private void area() {
		int pulses = longer(AREA_PULSES), life = pulses * SECOND;
		last(life, LASTING_PLAYER);
		props.add(fx().circle(level, target, size, life));
		scar(cast.essence(), target, size, 0);
		for (int t = 0; t < life; t += 4) {
			int turn = t;
			later(t, () -> {
				if (over) {
					return;
				}
				for (int i = 0; i < 5; i++) {
					double a = turn * 0.12 + i * 2.4, far = size * Math.sqrt((i + 0.5) / 5);
					Fx.burst(level, target.add(Math.cos(a) * far, 0.3, Math.sin(a) * far), i % 2 == 0 ? fx().main : fx().second, 2, 0.2, 0.04);
				}
			});
		}
		for (int i = 0; i < pulses; i++) {
			later(i * SECOND + 6, () -> {
				if (!over) {
					shock(target, size);
					foes(target, size).forEach(e -> hit(e, 1, target));
				}
			});
		}
	}

	/** Catat sebagai sihir yang bertahan. Yang sejenis lebih dari most, atau semuanya lebih dari batasnya: yang paling lama berhenti. */
	protected final void last(int life, int most) {
		if (player == null) { // jangan sampai menghentikan sihir pemain
			Later.run(level, life, this::stop);
			return;
		}
		LASTING.add(this);
		List<FuseCast> mine = LASTING.stream().filter(c -> c.user.getUUID().equals(user.getUUID())).toList(), same = mine.stream().filter(c -> c.cast.kind() == cast.kind()).toList();
		if (same.size() > most) {
			same.getFirst().stop();
		} else if (mine.size() > LASTING_PLAYER) {
			mine.getFirst().stop();
		}
		if (LASTING.size() > LASTING_ALL) {
			LASTING.peek().stop();
		}
		Later.run(level, life, this::stop);
	}

	protected final void stop() {
		over = true;
		LASTING.remove(this);
		props.forEach(Entity::discard);
	}

	/** Pemain berdiri di wilayahnya sendiri yang memuat salah satu elemen sihir ini. */
	static boolean inDomain(ServerPlayer player, Thing thing) {
		return LASTING.stream().anyMatch(c -> c.cast.kind() == Kind.DOMAIN && c.user == player && c.level == player.level()
				&& c.origin.distanceTo(player.position()) <= c.size && !Collections.disjoint(c.cast.thing().atoms(), thing.atoms()));
	}

	/** Lingkaran besar di tempat pemakainya berdiri. Aturannya: musuh terus terkena sifatnya, teman terus mendapat sisi baiknya, dan mananya sebagian kembali ({@link #inDomain}). */
	private void domain() {
		int life = longer(DOMAIN_TIME);
		last(life, 1);
		props.add(fx().circle(level, origin, size, life));
		for (int i = 0; i < 12; i++) {
			double a = Math.PI * i / 6;
			Vec3 at = floor(origin.add(Math.cos(a) * size, 0, Math.sin(a) * size));
			props.add(SkillFxEntity.spawn(level, SkillFxEntity.Kind.PILLAR, at, cast.thing().color(), 0.16f, i % 3 == 0 ? 4.5f : 2.5f, life));
		}
		shock(origin, size);
		scar(cast.essence(), origin, size, 0);
		Fx.sound(level, origin, ModSounds.WARD, 1.3f, 0.6f);
		for (int i = 0; i * SECOND < life; i++) {
			later(i * SECOND + 4, () -> {
				if (over) {
					return;
				}
				met.clear();
				foes(origin, size).forEach(e -> hit(e, 1, origin));
				repeat = true;
				// Tidak ditimpa tiap detik: regenerasi yang terus diulang tidak pernah sempat menyembuhkan
				bless(friends(), SECOND * 5, 1);
				Fx.ring(level, origin.add(0, 0.3, 0), size * 0.9, 24, fx().main);
			});
		}
	}

	/** Roh yang melayang di samping bahu pemakainya dan menembak musuh terdekat. */
	private void summon() {
		last(SUMMON_TIME, SUMMON_MOST);
		boolean left = LASTING.stream().filter(c -> c != this && c.cast.kind() == Kind.SUMMON && c.user == user).anyMatch(c -> c.props.getFirst() instanceof SkillFxEntity e && e.length() < 0);
		SkillFxEntity spirit = SkillFxEntity.spawn(level, SkillFxEntity.Kind.SPIRIT, perch(left ? 1 : -1), cast.thing().color(), 0.8f, left ? 1 : -1, SUMMON_TIME);
		props.add(spirit);
		fx().circle(level, origin, 2, 24);
		Fx.sound(level, origin, ModSounds.MEND, 1, 0.8f);
		follow(spirit, 0);
	}

	/** Di depan samping, supaya terlihat dari mata pemakainya. */
	private Vec3 perch(float side) {
		Vec3 ahead = Vec3.directionFromRotation(0, user.getYRot());
		return user.position().add(-ahead.z * side * 2.7, 2, ahead.x * side * 2.7).add(ahead.scale(3));
	}

	private void follow(SkillFxEntity spirit, int age) {
		if (over) {
			return;
		}
		if (!present()) {
			stop();
			return;
		}
		Vec3 home = perch(spirit.length()), at = spirit.position();
		spirit.setPos(at.distanceTo(home) > 20 ? home : at.lerp(home, 0.2));
		LivingEntity foe = near(spirit.position(), SUMMON_REACH).stream()
				.filter(e -> !Spells.blocked(level, user, spirit.position(), e.getBoundingBox().getCenter()))
				.min(Comparator.comparingDouble(e -> e.distanceToSqr(spirit))).orElse(null);
		Vec3 to = foe == null ? user.getLookAngle() : foe.position().subtract(spirit.position());
		spirit.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
		if (foe != null && age > 0 && age % SUMMON_SHOT == 0) {
			met.clear();
			fx().beam(level, spirit.position().add(0, 0.2, 0), foe.getBoundingBox().getCenter(), 0.12f, 6);
			Fx.sound(level, spirit.position(), ModSounds.cast(element), 0.4f, 1.5f);
			hit(foe, 1, spirit.position());
		}
		Later.run(level, 1, () -> follow(spirit, age + 1));
	}

	/** Tanda di langit, lalu tiap isinya menyerang bergiliran menurut elemennya, lalu satu ledakan besar. */
	private void ultimate() {
		int end = OMEN + cast.essence().atoms().size() * ACT + FINALE;
		ArcaneFxEntity.sigil(level, ArcaneFxEntity.Kind.SIGIL_SKY, element, target.add(0, 11, 0), size, end);
		fx().circle(level, target, size, end);
		Fx.sound(level, target, ModSounds.WARD, 1.6f, 0.5f);
		Fx.shake(level, target, 24, 0.4f, OMEN);
		for (int t = 0; t < OMEN; t += 3) {
			int turn = t;
			later(t, () -> Fx.ring(level, target.add(0, 0.3 + turn * 0.08, 0), size * (1 - turn / (double) OMEN * 0.8), 14, fx().main));
		}
		acts(OMEN);
	}

	/** Giliran tiap elemen mulai dari tick itu, lalu ledakan akhirnya. */
	protected final void acts(int from) {
		List<Atom> acts = cast.essence().atoms();
		float part = ACTS_PART / acts.size();
		for (int i = 0; i < acts.size(); i++) {
			Atom atom = acts.get(i);
			int turn = i;
			later(from + i * ACT, () -> act(atom, turn, part));
		}
		later(from + acts.size() * ACT + FINALE, () -> {
			met.clear();
			for (int i = 0; i < 10; i++) {
				double a = Math.PI * 2 * i / 10;
				fx().spike(level, floor(target.add(Math.cos(a) * size * 0.7, 0, Math.sin(a) * size * 0.7)), 3, 24);
			}
			burst(target, size, FINALE_PART, 1.6f);
			scar(cast.essence(), target, size, 3);
			Fx.shake(level, target, 32, 1.2f, 14);
		});
	}

	protected final void act(Atom atom, int turn, float part) {
		ElementFx fx = ElementFx.of(Cast.look(atom));
		double spin = turn * 1.3;
		switch (atom) {
			case FIRE -> { // hujan batu api; tiap batu hanya gambar, damagenya sekali di tengah giliran
				for (int i = 0; i < 6; i++) {
					double a = spin + i * 2.4, far = size * Math.sqrt((i + 0.5) / 6);
					Vec3 at = floor(target.add(Math.cos(a) * far, 0, Math.sin(a) * far));
					fx.falling(level, at, 1.1f, 9, 8);
					later(8 + i % 3 * 2, () -> fx.blast(level, at, 2.4));
				}
				later(9, () -> strike(part));
			}
			case WATER -> { // tiga gelombang melebar
				for (int i = 1; i <= 3; i++) {
					double far = size * i / 3, near = size * (i - 1) / 3;
					later(i * 4, () -> {
						Fx.shock(level, target, Cast.look(atom), far);
						for (int j = 0; j < 12; j++) {
							double a = Math.PI * j / 6 + far;
							fx.spike(level, floor(target.add(Math.cos(a) * far, 0, Math.sin(a) * far)), 1 + far * 0.18, 12);
						}
						foes(target, size).stream().filter(e -> e.position().distanceTo(target) >= near && e.position().distanceTo(target) < far + 0.8).forEach(e -> hit(e, part, target));
					});
				}
			}
			case EARTH -> { // empat lengan duri berputar keluar
				for (int step = 1; step <= 5; step++) {
					double far = size * step / 5, bend = spin + step * 0.25;
					later(step * 2, () -> {
						for (int arm = 0; arm < 4; arm++) {
							double a = bend + arm * Math.PI / 2;
							fx.spike(level, floor(target.add(Math.cos(a) * far, 0, Math.sin(a) * far)), 2.6, 16);
						}
					});
				}
				later(8, () -> {
					strike(part);
					Fx.boom(level, target, 0.7f);
				});
			}
			case WIND -> { // pusaran yang menarik ke tengah
				for (int t = 0; t < 14; t++) {
					double a = spin + t * 0.9, high = 0.3 + t * 0.35;
					later(t, () -> {
						Vec3 ahead = new Vec3(Math.cos(a), 0, Math.sin(a)), across = new Vec3(-ahead.z, 0, ahead.x);
						fx.arc(level, target.add(0, high, 0), ahead, across, 1.2 + high * 0.9, -100, 100);
						pull(0.16);
					});
				}
				later(12, () -> strike(part));
			}
			case LIGHT -> { // tiang cahaya di tiap musuh
				List<Vec3> spots = new ArrayList<>(foes(target, size).stream().limit(6).map(LivingEntity::position).toList());
				for (int i = spots.size(); i < 5; i++) {
					double a = spin + i * 1.26;
					spots.add(floor(target.add(Math.cos(a) * size * 0.55, 0, Math.sin(a) * size * 0.55)));
				}
				spots.forEach(at -> ArcaneFxEntity.spawn(level, ArcaneFxEntity.Kind.LIGHT_PILLAR, at, 1.3f, 16));
				later(6, () -> strike(part));
			}
			case DARK -> { // kolam bayangan, lalu mengempis
				ArcaneFxEntity.spawn(level, ArcaneFxEntity.Kind.SHADOW_POOL, target.add(0, 0.08, 0), size * 0.8f, 18);
				for (int t = 0; t < 12; t += 2) {
					double far = size * (1 - t / 12d);
					later(t, () -> {
						Fx.ring(level, target.add(0, 0.8, 0), far, 16, fx.main);
						pull(0.2);
					});
				}
				later(13, () -> {
					fx.blast(level, target, size * 0.5);
					strike(part);
				});
			}
			default -> throw new IllegalStateException(atom.name()); // hanya sihir yang bisa jadi Cast
		}
	}

	private void strike(float part) {
		foes(target, size).forEach(e -> hit(e, part, target));
	}

	/** Tarik ke tengah. Bos tidak ikut tertarik. */
	private void pull(double speed) {
		for (LivingEntity e : foes(target, size)) {
			Vec3 to = target.subtract(e.position()).multiply(1, 0, 1);
			if (!Levels.isBoss(e) && to.length() > 1) {
				e.push(to.normalize().scale(speed));
			}
		}
	}

	protected final List<LivingEntity> friends() {
		return player == null ? List.of(user) : Spells.friends(level, origin, size);
	}

	protected final void give(LivingEntity e, Holder<MobEffect> effect, float ticks, int power) {
		if (ticks >= 1) {
			e.addEffect(new MobEffectInstance(effect, Math.round(ticks), power, false, false, true), user);
		}
	}

	/** Sisi baik tiap elemen; separuh isinya atau lebih = tingkat dua. */
	private void buff() {
		fx().circle(level, origin, 3, 30);
		Fx.sound(level, origin, ModSounds.WARD, 0.9f, 1.3f);
		bless(friends(), longer(BUFF_TIME), 0.4f);
		friends().forEach(e -> fx().trail(level, e.position().add(0, 0.2, 0), e.position().add(0, 2.2, 0), 0.3));
	}

	/** healing = bagian waktu regenerasinya, yang terlalu kuat kalau selama yang lain. */
	protected final void bless(List<LivingEntity> friends, int time, float healing) {
		for (LivingEntity friend : friends) {
			GOOD.forEach((atom, effect) -> {
				float part = part(atom);
				MobEffectInstance now = friend.getEffect(effect);
				boolean shielded = atom == Atom.LIGHT && !blessed.add(friend); // nyawa tambahan cukup sekali, kalau tidak pemakainya kebal
				if (part > 0 && !shielded && (now == null || now.getDuration() < time / 4)) {
					give(friend, effect, time * (atom == Atom.WATER ? healing : 1), part >= 0.5f && atom != Atom.EARTH ? 1 : 0);
				}
			});
		}
	}

	private void heal() {
		fx().circle(level, origin, 4, 34);
		Fx.sound(level, origin, ModSounds.MEND, 1.1f, 1);
		for (LivingEntity friend : friends()) {
			friend.heal(8 + get(Trait.MEND));
			give(friend, MobEffects.REGENERATION, 60 + 100 * part(Atom.WATER), 0);
			give(friend, MobEffects.STRENGTH, 160 * part(Atom.FIRE), 0);
			give(friend, MobEffects.RESISTANCE, 160 * part(Atom.EARTH), 0);
			give(friend, MobEffects.SPEED, 160 * part(Atom.WIND), 0);
			if (part(Atom.LIGHT) > 0) {
				List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.BLINDNESS).forEach(friend::removeEffect);
			}
			if (friend != user) { // di depan mata pemakainya sendiri hatinya menutupi layar
				Fx.burst(level, friend.position().add(0, 1.4, 0), ModParticles.HEART, 3, 0.4, 0);
			}
			Fx.burst(level, friend.position().add(0, 0.8, 0), fx().main, 8, 0.5, 0.05);
		}
	}

	private void guard() {
		ArcaneFxEntity.spawn(level, ArcaneFxEntity.Kind.DOME, origin, size * 0.8f, 26);
		fx().circle(level, origin, size, 30);
		shock(origin, size);
		Fx.sound(level, origin, ModSounds.WARD, 1.2f, 0.9f);
		for (LivingEntity friend : friends()) {
			give(friend, MobEffects.ABSORPTION, longer(GUARD_TIME), part(Atom.EARTH) >= 0.5f ? 2 : 1);
			give(friend, MobEffects.RESISTANCE, longer(GUARD_TIME), 0);
		}
		// Yang menempel terdorong dan terkena sifat isinya, tanpa damage
		for (LivingEntity e : foes(origin, size)) {
			Vec3 away = e.position().subtract(origin);
			e.knockback(1.2, -away.x, -away.z, e.damageSources().generic(), 0);
			touch(e, origin);
		}
	}

	private void stun() {
		fx().circle(level, target, size, 26);
		later(6, () -> {
			burst(target, size, 1, 0.5f);
			scar(cast.essence(), target, size * 0.8, 0);
			foes(target, size).forEach(e -> freeze(e, STUN_TIME, true));
		});
	}

	// Sifat

	@Override
	protected float bonus(LivingEntity e) {
		return e.is(EntityTypeTags.UNDEAD) ? 1 + get(Trait.UNDEAD) : 1;
	}

	@Override
	protected void landed(LivingEntity e, float dealt, Vec3 from) {
		if (dealt > 0) {
			struck = true;
			float heal = Math.min(LEECH_MOST - leeched, dealt * get(Trait.LEECH));
			if (heal > 0) {
				leeched += heal;
				user.heal(heal);
				fx().trail(level, e.getBoundingBox().getCenter(), user.position().add(0, 1, 0), 0.8);
			}
			reward();
		}
		if (chaining) {
			return;
		}
		boolean first = !met.contains(e);
		touch(e, from);
		if (first && get(Trait.CHAIN) > 0) {
			LivingEntity next = next(e.getBoundingBox().getCenter(), 5, List.copyOf(met));
			if (next != null) {
				chaining = true; // satu lompatan saja
				fx().beam(level, e.getBoundingBox().getCenter(), next.getBoundingBox().getCenter(), 0.1f, 7);
				hit(next, get(Trait.CHAIN), e.position());
				chaining = false;
			}
		}
	}

	/** Untuk pemakainya, sekali tiap pemakaian. */
	private void reward() {
		if (rewarded || cast.kind() == Kind.BASIC) {
			return;
		}
		rewarded = true;
		user.heal(get(Trait.MEND));
		give(user, MobEffects.ABSORPTION, ticks(Trait.GUARD), 0);
		give(user, MobEffects.SPEED, ticks(Trait.HASTE), 1);
	}

	/** Yang kena berkali-kali: sifatnya separuh, dan tidak melumpuhkan. */
	private boolean light() {
		return repeat || cast.kind() == Kind.BASIC || cast.kind() == Kind.SUMMON;
	}

	/** Efek ke musuhnya sekali tiap pemakaian, atau tiap giliran untuk {@link #light}. */
	private void touch(LivingEntity e, Vec3 from) {
		if (!e.isAlive() || !met.add(e)) {
			return;
		}
		float part = light() || player == null ? 0.5f : 1;
		burn(e, part);
		give(e, MobEffects.SLOWNESS, ticks(Trait.SLOW) * part, 1);
		give(e, MobEffects.GLOWING, ticks(Trait.GLOW) * part, 0);
		give(e, MobEffects.WITHER, ticks(Trait.WITHER) * part, 1);
		give(e, MobEffects.POISON, ticks(Trait.POISON) * part, 1);
		give(e, MobEffects.WEAKNESS, ticks(Trait.WEAKEN) * part, 0);
		if (get(Trait.LIFT) > 0 && !repeat) {
			Spells.toss(e, get(Trait.LIFT) * part);
		}
		if (get(Trait.PUSH) > 0 && !repeat) {
			Vec3 away = e.position().subtract(from);
			e.knockback(get(Trait.PUSH) * part, -away.x, -away.z, e.damageSources().generic(), 0);
		}
		if (get(Trait.SPREAD) > 0) {
			near(e.position(), get(Trait.SPREAD)).forEach(near -> burn(near, part * 0.5f));
		}
		if (light()) {
			return;
		}
		for (int i = 1; i <= Math.round(get(Trait.SCALD)); i++) {
			later(i * SECOND, () -> {
				if (e.isAlive()) {
					e.hurtOrSimulate(level.damageSources().indirectMagic(user, user), 1.5f);
					Fx.burst(level, e.getBoundingBox().getCenter(), fx().main, 4, 0.3, 0.03);
				}
			});
		}
		freeze(e, ticks(Trait.STUN), true);
		freeze(e, ticks(Trait.ROOT), false);
		lose(e, ticks(Trait.LOST));
	}

	private void burn(LivingEntity e, float part) {
		if (get(Trait.BURN) > 0) {
			e.igniteForTicks(Math.round(ticks(Trait.BURN) * part));
		}
	}

	/** Diam di tempat; stunned = tidak menyerang juga. Bos kebal, supaya tidak bisa dikunci terus. */
	protected final void freeze(LivingEntity e, int ticks, boolean stunned) {
		if (ticks < 1 || Levels.isBoss(e)) {
			return;
		}
		int most = player == null ? Math.min(ticks, SECOND) : ticks; // pemain tidak boleh terkunci lama
		give(e, MobEffects.SLOWNESS, most, 9);
		for (int t = 0; t < most; t++) {
			int tick = t;
			later(t, () -> {
				if (!e.isAlive()) {
					return;
				}
				e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
				if (e instanceof Mob mob) {
					mob.getNavigation().stop();
					if (stunned) {
						mob.setTarget(null);
					}
				}
				if (tick % 8 == 0) {
					Fx.burst(level, e.position().add(0, stunned ? e.getBbHeight() + 0.3 : 0.2, 0), fx().second, 3, 0.25, 0.02);
				}
			});
		}
	}

	private void lose(LivingEntity e, int ticks) {
		if (e instanceof Mob mob && !Levels.isBoss(e)) {
			for (int t = 0; t < ticks; t++) {
				later(t, () -> mob.setTarget(null));
			}
		}
	}
}
