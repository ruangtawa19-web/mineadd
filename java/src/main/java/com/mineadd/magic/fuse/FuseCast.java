package com.mineadd.magic.fuse;

import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.level.Levels;
import com.mineadd.magic.Spells;
import com.mineadd.magic.craft.Blow;
import com.mineadd.magic.craft.Power;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayDeque;
import java.util.Collections;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Satu sihir temuan yang sedang berjalan: tiap kategori satu metode, dan sifat isinya berlaku sama untuk semuanya lewat {@link #landed}. */
final class FuseCast extends Blow {
	static final int AOE_WAIT = 12, AREA_PULSES = 5, SECOND = 20;
	private static final int BUFF_TIME = 400, GUARD_TIME = 160, STUN_TIME = 40, LASTING_PLAYER = 3, LASTING_ALL = 12;
	private static final double BASIC_REACH = 18, DAMAGE_REACH = 28, PACE = 1.6;
	private static final float LEECH_MOST = 6;
	/** Sihir yang bertahan di tanah, dari yang paling lama. Yang kelebihan dihentikan. */
	private static final Deque<FuseCast> LASTING = new ArrayDeque<>();

	private final Cast cast;
	private final Map<Trait, Float> traits;
	private final Set<LivingEntity> met = new HashSet<>();
	private float leeched;
	private boolean rewarded, chaining, over;

	private FuseCast(ServerPlayer player, Cast cast, float wand) {
		super(player, true, cast.first(), List.of(), cast.damage() * (1 + Trait.of(cast.thing()).getOrDefault(Trait.DAMAGE, 0f)), cast.kind().size, 0,
				new Power(wand, 1, 1, cast.second(), e -> {}), Spells.aim(player.level(), player));
		this.cast = cast;
		traits = Trait.of(cast.thing());
	}

	static void start(ServerPlayer player, Cast cast, float wand) {
		new FuseCast(player, cast, wand).run();
	}

	static void clearAll() {
		LASTING.clear();
	}

	private void run() {
		switch (cast.kind()) {
			case BASIC -> bolt(BASIC_REACH, false);
			case DAMAGE -> bolt(DAMAGE_REACH, true);
			case AOE -> blast();
			case AREA -> area();
			case BUFF -> buff();
			case HEAL -> heal();
			case GUARD -> guard();
			case STUN -> stun();
		}
	}

	private float get(Trait trait) {
		return traits.getOrDefault(trait, 0f);
	}

	private int ticks(Trait trait) {
		return Math.round(get(trait) * SECOND);
	}

	/** Porsi satu elemen, 0 sampai 1. */
	private float part(Atom atom) {
		List<Atom> atoms = cast.thing().atoms();
		return (float) Collections.frequency(atoms, atom) / atoms.size();
	}

	// Kategori

	/** Terbang lurus dan berhenti di musuh atau dinding pertama; yang besar meledak di sana. */
	private void bolt(double reach, boolean big) {
		LivingEntity aimed = BeginnerWandItem.aimed(level, player);
		Vec3 way = (aimed == null ? eye.add(look.scale(reach)) : aimed.getBoundingBox().getCenter()).subtract(tip).normalize(), end = wall(tip, way, reach);
		double full = tip.distanceTo(end);
		boolean[] landed = {false};
		Fx.sound(level, tip, big ? ModSounds.LANCE : ModSounds.cast(element), big ? 0.8f : 0.5f, big ? 1 : 1.3f);
		for (int i = 0; i == 0 || i * PACE < full; i++) {
			int step = i;
			later(i, () -> {
				if (landed[0]) {
					return;
				}
				Vec3 a = tip.add(way.scale(Math.min(full, step * PACE))), b = tip.add(way.scale(Math.min(full, (step + 1) * PACE)));
				fx().beam(level, a, b, big ? 0.3f : 0.14f, big ? 5 : 3);
				LivingEntity struck = Spells.enemies(level, a.add(b).scale(0.5), PACE).stream()
						.filter(e -> e.getBoundingBox().inflate(size * 0.3).clip(a, b).isPresent() || e.getBoundingBox().inflate(size * 0.3).contains(a))
						.min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(tip))).orElse(null);
				if (struck == null && (step + 1) * PACE < full) {
					return;
				}
				landed[0] = true;
				Vec3 at = struck == null ? b : struck.getBoundingBox().getCenter();
				if (struck != null) {
					hit(struck, 1, tip);
				} else {
					Fx.hit(level, at, element, 0.9);
				}
				if (big) {
					bloom(at.subtract(0, 0.5, 0), size, 0.4f);
					foes(at.subtract(0, 0.5, 0), size).stream().filter(e -> e != struck).forEach(e -> hit(e, 0.5f, at));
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
		});
	}

	private void area() {
		int life = AREA_PULSES * SECOND;
		LASTING.add(this);
		if (LASTING.stream().filter(c -> c.player.getUUID().equals(player.getUUID())).count() > LASTING_PLAYER) {
			LASTING.stream().filter(c -> c.player.getUUID().equals(player.getUUID())).findFirst().ifPresent(FuseCast::stop);
		} else if (LASTING.size() > LASTING_ALL) {
			LASTING.peek().stop();
		}
		fx().circle(level, target, size, life);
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
		for (int i = 0; i < AREA_PULSES; i++) {
			later(i * SECOND + 6, () -> {
				if (!over) {
					shock(target, size);
					foes(target, size).forEach(e -> hit(e, 1, target));
				}
			});
		}
		com.mineadd.magic.Later.run(level, life, this::stop);
	}

	private void stop() {
		over = true;
		LASTING.remove(this);
	}

	private List<LivingEntity> friends() {
		return Spells.friends(level, origin, size);
	}

	private void give(LivingEntity e, Holder<MobEffect> effect, float ticks, int power) {
		if (ticks >= 1) {
			e.addEffect(new MobEffectInstance(effect, Math.round(ticks), power, false, false, true), player);
		}
	}

	/** Sisi baik tiap elemen; separuh isinya atau lebih = tingkat dua. */
	private void buff() {
		fx().circle(level, origin, 3, 30);
		Fx.sound(level, origin, ModSounds.WARD, 0.9f, 1.3f);
		Map<Atom, Holder<MobEffect>> good = Map.of(Atom.FIRE, MobEffects.STRENGTH, Atom.WATER, MobEffects.REGENERATION, Atom.EARTH, MobEffects.RESISTANCE,
				Atom.WIND, MobEffects.SPEED, Atom.LIGHT, MobEffects.ABSORPTION, Atom.DARK, MobEffects.NIGHT_VISION);
		for (LivingEntity friend : friends()) {
			good.forEach((atom, effect) -> {
				float part = part(atom);
				if (part > 0) {
					// Regenerasi sepanjang itu terlalu kuat
					give(friend, effect, BUFF_TIME * (atom == Atom.WATER ? 0.4f : 1), part >= 0.5f && atom != Atom.EARTH ? 1 : 0);
				}
			});
			fx().trail(level, friend.position().add(0, 0.2, 0), friend.position().add(0, 2.2, 0), 0.3);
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
			if (friend != player) { // di depan mata pemakainya sendiri hatinya menutupi layar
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
			give(friend, MobEffects.ABSORPTION, GUARD_TIME, part(Atom.EARTH) >= 0.5f ? 2 : 1);
			give(friend, MobEffects.RESISTANCE, GUARD_TIME, 0);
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
			float heal = Math.min(LEECH_MOST - leeched, dealt * get(Trait.LEECH));
			if (heal > 0) {
				leeched += heal;
				player.heal(heal);
				fx().trail(level, e.getBoundingBox().getCenter(), player.position().add(0, 1, 0), 0.8);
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
		player.heal(get(Trait.MEND));
		give(player, MobEffects.ABSORPTION, ticks(Trait.GUARD), 0);
		give(player, MobEffects.SPEED, ticks(Trait.HASTE), 1);
	}

	/** Efek ke musuhnya sekali tiap pemakaian. Serangan dasar hanya membawa separuhnya. */
	private void touch(LivingEntity e, Vec3 from) {
		if (!e.isAlive() || !met.add(e)) {
			return;
		}
		float part = cast.kind() == Kind.BASIC ? 0.5f : 1;
		burn(e, part);
		give(e, MobEffects.SLOWNESS, ticks(Trait.SLOW) * part, 1);
		give(e, MobEffects.GLOWING, ticks(Trait.GLOW) * part, 0);
		give(e, MobEffects.WITHER, ticks(Trait.WITHER) * part, 1);
		give(e, MobEffects.POISON, ticks(Trait.POISON) * part, 1);
		give(e, MobEffects.WEAKNESS, ticks(Trait.WEAKEN) * part, 0);
		if (get(Trait.LIFT) > 0) {
			Spells.toss(e, get(Trait.LIFT) * part);
		}
		if (get(Trait.PUSH) > 0) {
			Vec3 away = e.position().subtract(from);
			e.knockback(get(Trait.PUSH) * part, -away.x, -away.z, e.damageSources().generic(), 0);
		}
		if (get(Trait.SPREAD) > 0) {
			Spells.enemies(level, e.position(), get(Trait.SPREAD)).forEach(near -> burn(near, part * 0.5f));
		}
		if (cast.kind() == Kind.BASIC) {
			return;
		}
		for (int i = 1; i <= Math.round(get(Trait.SCALD)); i++) {
			later(i * SECOND, () -> {
				if (e.isAlive()) {
					e.hurtOrSimulate(level.damageSources().indirectMagic(player, player), 1.5f);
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
	private void freeze(LivingEntity e, int ticks, boolean stunned) {
		if (ticks < 1 || Levels.isBoss(e)) {
			return;
		}
		give(e, MobEffects.SLOWNESS, ticks, 9);
		for (int t = 0; t < ticks; t++) {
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
