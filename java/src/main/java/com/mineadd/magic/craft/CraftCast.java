package com.mineadd.magic.craft;

import com.mineadd.combat.Crits;
import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.Later;
import com.mineadd.magic.Spells;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * Satu racikan yang sedang berjalan. Posisi dan arahnya dikunci saat dipakai, jadi gemanya mengulang di tempat yang sama walaupun pemain sudah pindah.
 * Tiap bentuk satu metode; elemen, efek, dan penguat berlaku sama untuk semuanya lewat {@link #hit}.
 */
final class CraftCast {
	private static final int ECHO_DELAY = 16;
	static final int RAIN_DROPS = 12, DOME_PULSES = 5, DOME_GAP = 16, VORTEX_TICKS = 36, METEOR_FALL = 18, TRAP_LIFE = 200, SLAM_LAND = 13;
	private static final double SPEAR_REACH = 20, TRAIL_STEPS = 9, CRESCENT_STEPS = 8, DASH_REACH = 7, THRUST_REACH = 4.6;

	private final ServerLevel level;
	private final ServerPlayer player;
	private final Formula formula;
	private final ElementFx fx;
	private final Element element;
	private final float size, weapon;
	private final Vec3 origin, eye, tip, look, front, side, target;
	/** Damage dikali ini: 1 untuk yang asli, lebih kecil untuk gema. */
	private float strength = 1;
	/** Nyawa yang sudah diserap, dipakai bersama semua gemanya. */
	private final float[] leeched;
	/** Yang sudah kena efek tambahan. Damage boleh berkali-kali, efeknya sekali. */
	private final Set<LivingEntity> touched = new HashSet<>();

	private CraftCast(ServerPlayer player, Formula formula) {
		this.player = player;
		this.formula = formula;
		level = player.serverLevel();
		element = formula.element();
		fx = ElementFx.of(element);
		size = formula.size();
		weapon = formula.shape().spell ? 1 : weapon(player);
		origin = player.position();
		eye = player.getEyePosition();
		tip = BeginnerWandItem.tip(player);
		leeched = new float[1];
		look = player.getLookAngle();
		front = Vec3.directionFromRotation(0, player.getYRot());
		side = new Vec3(-front.z, 0, front.x);
		target = switch (formula.shape()) {
			case RAIN, VORTEX, METEOR, TRAP -> Spells.aim(level, player);
			default -> origin;
		};
	}

	/** Senjata yang lebih kuat membuat skill lebih kuat, dengan batas supaya senjata mod lain tidak merusak keseimbangan. */
	static float weapon(ServerPlayer player) {
		return (float) Mth.clamp(player.getAttributeValue(Attributes.ATTACK_DAMAGE) / 8, 0.6, 1.75);
	}

	/** Dipanggil sebelum membayar. */
	static boolean hasTarget(ServerPlayer player, Formula formula) {
		return formula.shape() != Shape.CHAIN || new CraftCast(player, formula).first() != null;
	}

	static void start(ServerPlayer player, Formula formula) {
		CraftCast cast = new CraftCast(player, formula);
		cast.self();
		cast.run(true);
		int echoes = formula.count(Boost.ECHO);
		for (int i = 1; i <= echoes; i++) {
			Later.run(cast.level, ECHO_DELAY * i, () -> {
				if (cast.present()) {
					cast.echo().run(false);
				}
			});
		}
	}

	private CraftCast echo() {
		CraftCast echo = new CraftCast(this);
		echo.strength = Boost.ECHO_DAMAGE;
		return echo;
	}

	private CraftCast(CraftCast from) {
		player = from.player;
		formula = from.formula;
		level = from.level;
		element = from.element;
		fx = from.fx;
		size = from.size;
		weapon = from.weapon;
		origin = from.origin;
		eye = from.eye;
		tip = from.tip;
		look = from.look;
		front = from.front;
		side = from.side;
		target = from.target;
		leeched = from.leeched;
	}

	private boolean present() {
		return player.isAlive() && player.level() == level && !player.hasDisconnected();
	}

	/** Seperti Later, tapi berhenti kalau pemiliknya sudah pergi atau mati. */
	private void later(int delay, Runnable action) {
		Later.run(level, delay, () -> {
			if (present()) {
				action.run();
			}
		});
	}

	private void self() {
		for (Extra extra : formula.extras()) {
			if (extra == Extra.SHIELD) {
				player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, formula.ticks(extra), 0, false, false, true));
			} else if (extra == Extra.HASTE) {
				player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, formula.ticks(extra), 1, false, false, true));
			}
		}
	}

	private void run(boolean moves) {
		switch (formula.shape()) {
			case SPEAR -> spear();
			case NOVA -> nova();
			case RAIN -> rain();
			case TRAIL -> trail();
			case DOME -> dome();
			case VORTEX -> vortex();
			case CRESCENT -> crescent();
			case CHAIN -> chain();
			case METEOR -> meteor();
			case TRAP -> trap();
			case SLASH -> slash();
			case DASH -> dash(moves);
			case SPIN -> spin();
			case SLAM -> slam(moves);
			case THRUST -> thrust();
			case RISE -> rise();
		}
	}

	// Kena

	private void hit(LivingEntity e, float part, Vec3 from) {
		float affinity = Affinity.of(element, player, e), damage = formula.damage() * strength * part * weapon * affinity;
		float before = e.getHealth() + e.getAbsorptionAmount();
		e.invulnerableTime = 0; // racikan bisa kena berkali-kali dengan cepat, semuanya harus terhitung
		Crits.withElement(element, affinity >= Affinity.STRONG, () -> e.hurt(formula.shape().spell ? level.damageSources().indirectMagic(player, player) : level.damageSources().playerAttack(player), damage));
		Fx.hit(level, e.getBoundingBox().getCenter(), element, Mth.clamp(0.7 + damage * 0.04, 0.8, 1.9));
		if (formula.extras().contains(Extra.LEECH) && leeched[0] < Extra.LEECH_MOST) {
			// Dari nyawa yang benar-benar hilang, supaya memukul musuh kebal tidak menyembuhkan
			float dealt = Math.max(0, before - e.getHealth() - e.getAbsorptionAmount());
			float heal = Math.min(Extra.LEECH_MOST - leeched[0], dealt * Extra.LEECH_PART);
			leeched[0] += heal;
			player.heal(heal);
			if (heal > 0) {
				fx.trail(level, e.getBoundingBox().getCenter(), player.position().add(0, 1, 0), 0.8);
			}
		}
		if (e.isAlive() && touched.add(e)) {
			formula.extras().forEach(extra -> apply(extra, e, from));
		}
	}

	private void apply(Extra extra, LivingEntity e, Vec3 from) {
		int ticks = formula.ticks(extra);
		switch (extra) {
			case BURN -> e.igniteForTicks(ticks);
			case CHILL -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2), player);
			case VENOM -> e.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, 1), player);
			case DECAY -> e.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks, 1), player);
			case WEAKEN -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0), player);
			case LAUNCH -> Spells.toss(e, 0.5);
			case PUSH -> {
				Vec3 away = e.position().subtract(from);
				e.knockback(1.3, -away.x, -away.z);
			}
			default -> {} // untuk pemakainya, sudah di self()
		}
	}

	/** Musuh dalam radius yang tidak terhalang dinding dari titik itu. */
	private List<LivingEntity> foes(Vec3 at, double radius) {
		return Spells.enemies(level, at.add(0, 0.5, 0), radius).stream().filter(e -> !Spells.blocked(level, player, at.add(0, 1, 0), e.getBoundingBox().getCenter())).toList();
	}

	private void burst(Vec3 at, double radius, float shake) {
		fx.blast(level, at, radius);
		// Ledakan di tubuh sendiri digambar lebih kecil, supaya tidak menutupi layar pemakainya
		Fx.hit(level, at.add(0, 0.9, 0), element, at.distanceTo(player.position()) < 1.5 ? 1.2 : Math.min(3, radius * 0.6));
		Fx.shock(level, at, element, radius);
		if (shake > 0) {
			Fx.debris(level, at, 8, 0.6);
			Fx.boom(level, at, shake);
		}
		foes(at, radius).forEach(e -> hit(e, 1, at));
	}

	private Vec3 floor(Vec3 at) {
		return Spells.floor(level, player, at);
	}

	private Vec3 wall(Vec3 from, Vec3 way, double reach) {
		return level.clip(new ClipContext(from, from.add(way.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
	}

	private void line(Vec3 from, Vec3 to, double width) {
		Vec3 middle = from.add(to).scale(0.5);
		for (LivingEntity e : Spells.enemies(level, middle, from.distanceTo(to) / 2 + width)) {
			if (e.getBoundingBox().inflate(width / 2).clip(from, to).isPresent() || e.getBoundingBox().inflate(width / 2).contains(from)) {
				hit(e, 1, from);
			}
		}
	}

	// Spell

	private void spear() {
		Vec3 end = wall(eye, look, SPEAR_REACH);
		fx.beam(level, tip, end, 0.2f + size * 0.12f, 12);
		Fx.hit(level, end, element, 1.6);
		Fx.sound(level, origin, ModSounds.LANCE, 0.8f, 1.15f);
		line(eye, end, size);
	}

	private void nova() {
		fx.circle(level, origin, size, 16);
		burst(origin, size, 0.7f);
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * 2 * i / 8;
			Vec3 at = origin.add(Math.cos(a) * size * 0.7, 0, Math.sin(a) * size * 0.7);
			if (!Spells.blocked(level, player, origin.add(0, 1, 0), at.add(0, 1, 0))) {
				fx.spike(level, floor(at), 1.3, 14);
			}
		}
	}

	private void rain() {
		int fall = 9, gap = 3;
		fx.circle(level, target, size, fall + RAIN_DROPS * gap + 8);
		for (int i = 0; i < RAIN_DROPS; i++) {
			// Spiral bunga matahari: merata tanpa undian, jadi rumus damagenya bisa dipegang
			double a = i * 2.4, far = size * 0.85 * Math.sqrt((i + 0.5) / RAIN_DROPS);
			int drop = i;
			later(i * gap, () -> {
				Vec3 at = floor(target.add(Math.cos(a) * far, 0, Math.sin(a) * far));
				fx.falling(level, at, 0.55f, 9, fall);
				later(fall, () -> {
					Fx.hit(level, at.add(0, 0.4, 0), element, 1.1);
					Fx.shock(level, at, element, 1.6);
					// Tiap sepertiga hujan mengenai semua yang di dalam lingkaran sekali, supaya musuh besar tidak menyerap semua tetes
					if (drop % (RAIN_DROPS / Shape.RAIN.hits) == RAIN_DROPS / Shape.RAIN.hits - 1) {
						foes(target, size).forEach(e -> hit(e, 1, target));
					}
				});
			});
		}
	}

	private void trail() {
		Set<LivingEntity> done = new HashSet<>();
		for (int i = 0; i < TRAIL_STEPS; i++) {
			int step = i;
			later(i * 2, () -> {
				Vec3 want = origin.add(front.scale(1.8 + step * 1.45));
				if (Spells.blocked(level, player, origin.add(0, 1.2, 0), want.add(0, 1.2, 0))) {
					return;
				}
				for (int s = -1; s <= 1; s++) {
					fx.spike(level, floor(want.add(side.scale(s * size * 0.45))), (s == 0 ? 1.6 : 1) + step * 0.09, 22 - step);
				}
				Vec3 at = floor(want);
				Fx.burst(level, at.add(0, 0.6, 0), fx.main, 4, 0.4, 0.05);
				Fx.sound(level, at, element == Element.FROST ? ModSounds.SPIKE : ModSounds.hit(element), 0.6f, 0.9f + step * 0.06f);
				for (LivingEntity e : foes(at, size)) {
					if (done.add(e)) {
						hit(e, 1, origin);
					}
				}
			});
		}
	}

	private void dome() {
		int life = DOME_PULSES * DOME_GAP;
		fx.circle(level, origin, size, life);
		if (element == Element.ARCANE) {
			ArcaneFxEntity.spawn(level, ArcaneFxEntity.Kind.DOME, origin, size, life);
		}
		Fx.sound(level, origin, ModSounds.WARD, 1.1f, 1);
		for (int t = 0; t < life; t += 4) {
			int turn = t;
			later(t, () -> {
				// Rusuk kubah berputar pelan
				for (int rib = 0; rib < 4; rib++) {
					double a = Math.PI / 2 * rib + turn * 0.03;
					Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
					for (int p = 0; p < 6; p++) {
						double up = Math.PI / 2 * p / 6;
						Fx.burst(level, origin.add(out.scale(Math.cos(up) * size)).add(0, Math.sin(up) * size * 0.8, 0), p % 3 == 2 ? fx.second : fx.main, 1, 0.05, 0);
					}
				}
			});
		}
		for (int i = 0; i < DOME_PULSES; i++) {
			later(i * DOME_GAP + 4, () -> {
				Fx.shock(level, origin, element, size);
				foes(origin, size).forEach(e -> hit(e, 1, origin));
			});
		}
	}

	private void vortex() {
		fx.circle(level, target, size * 0.8, VORTEX_TICKS + 6);
		Fx.sound(level, target, ModSounds.PULL, 1.2f, 1);
		for (int t = 2; t < VORTEX_TICKS; t += 2) {
			int tick = t;
			later(t, () -> {
				for (int arm = 0; arm < 3; arm++) {
					double a = tick * 0.35 + Math.PI * 2 * arm / 3, r = size * (1 - 0.6 * tick / VORTEX_TICKS);
					Vec3 edge = new Vec3(Math.cos(a) * r, 0.4 + arm * 0.5, Math.sin(a) * r);
					level.sendParticles(arm == 0 ? fx.second : fx.main, target.x + edge.x, target.y + edge.y, target.z + edge.z, 0, -edge.x * 0.13, 0.02, -edge.z * 0.13, 1);
				}
				for (LivingEntity e : foes(target, size)) {
					Vec3 to = target.subtract(e.position()).multiply(1, 0, 1);
					double weight = e instanceof GravewardenEntity ? 0 : 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
					if (to.lengthSqr() > 0.5 && weight > 0) {
						e.setDeltaMovement(e.getDeltaMovement().multiply(0.6, 1, 0.6).add(to.normalize().scale(0.24 * weight)));
						e.hurtMarked = true;
					}
				}
			});
		}
		later(VORTEX_TICKS, () -> burst(target, size * 0.75, 0.9f));
	}

	private void crescent() {
		for (int w = 0; w < Shape.CRESCENT.hits; w++) {
			int wave = w;
			later(w * 5, () -> {
				Set<LivingEntity> done = new HashSet<>();
				// Sabit pertama dan kedua miring berlawanan, yang ketiga mendatar
				double tilt = Math.toRadians(wave == 2 ? 0 : 55 - wave * 110);
				Vec3 up = side.cross(look), across = side.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
				Fx.sound(level, eye, ModSounds.SLASH, 1, 0.9f + wave * 0.15f);
				for (int i = 1; i <= CRESCENT_STEPS; i++) {
					int step = i;
					later(i, () -> {
						Vec3 at = eye.add(0, -0.3, 0).add(look.scale(step * 1.5));
						if (Spells.blocked(level, player, eye, at)) {
							return;
						}
						fx.arc(level, at.subtract(look.scale(size * 0.6)), look, across, size * 0.95, -62, 62);
						for (LivingEntity e : foes(at.subtract(0, 1, 0), size)) {
							if (done.add(e)) {
								hit(e, 1, origin);
							}
						}
					});
				}
			});
		}
	}

	/** Sasaran pertama rantai: yang dibidik, atau yang terdekat di depan. */
	private LivingEntity first() {
		LivingEntity aimed = BeginnerWandItem.aimed(level, player);
		return aimed != null && Spells.enemies(level, aimed.getBoundingBox().getCenter(), 0.5).contains(aimed) ? aimed : next(eye.add(look.scale(5)), Balance.CHAIN_JUMP, List.of());
	}

	private LivingEntity next(Vec3 at, double range, List<LivingEntity> skip) {
		return Spells.enemies(level, at, range).stream().filter(e -> !skip.contains(e) && !Spells.blocked(level, player, at, e.getBoundingBox().getCenter()))
				.min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
	}

	private void chain() {
		LivingEntity e = first();
		Vec3 from = tip;
		List<LivingEntity> done = new ArrayList<>();
		float part = 1;
		int most = 4 + formula.count(Boost.WIDE);
		while (e != null && done.size() < most) {
			Vec3 to = e.getBoundingBox().getCenter();
			fx.beam(level, from, to, 0.13f, 9);
			hit(e, part, from);
			done.add(e);
			part *= 0.75f;
			from = to;
			e = next(to, size, done);
		}
	}

	private void meteor() {
		fx.circle(level, target, size, METEOR_FALL + 4);
		fx.falling(level, target, Math.min(2.6f, 0.9f + size * 0.2f), 11, METEOR_FALL);
		Fx.sound(level, target, ModSounds.FALL, 1.3f, 1);
		later(METEOR_FALL, () -> burst(target, size, 1.2f));
	}

	private void trap() {
		boolean[] sprung = {false};
		fx.circle(level, target, size * 0.6, TRAP_LIFE);
		for (int t = 14; t <= TRAP_LIFE; t += 4) {
			int tick = t;
			later(t, () -> {
				if (sprung[0]) {
					return;
				}
				if (tick % 20 < 4) {
					Fx.burst(level, target.add(0, 0.3, 0), fx.main, 3, size * 0.25, 0.02);
				}
				if (!foes(target, size * 0.6).isEmpty()) {
					sprung[0] = true;
					for (int i = 0; i < 7; i++) {
						double a = Math.PI * 2 * i / 7;
						fx.spike(level, floor(target.add(Math.cos(a) * size * 0.5, 0, Math.sin(a) * size * 0.5)), 1.7, 18);
					}
					burst(target, size, 0.8f);
				}
			});
		}
	}

	// Skill

	private void slash() {
		later(5, () -> {
			Vec3 middle = origin.add(0, 1.1, 0);
			fx.arc(level, middle, front, side, size * 0.9, -80, 80);
			fx.arc(level, middle.add(0, 0.15, 0), front, side, size * 0.6, -70, 70);
			Fx.sound(level, origin, ModSounds.SLASH, 1, 0.85f);
			sweep(size, 0.1);
		});
	}

	/** Semua musuh di depan; cos = kosinus setengah sudutnya. */
	private List<LivingEntity> sweep(double reach, double cos) {
		List<LivingEntity> struck = foes(origin, reach).stream().filter(e -> {
			Vec3 to = e.position().subtract(origin).multiply(1, 0, 1);
			return to.lengthSqr() < 1 || to.normalize().dot(front) >= cos;
		}).toList();
		struck.forEach(e -> hit(e, 1, origin));
		return struck;
	}

	private void dash(boolean moves) {
		Vec3 from = origin.add(0, 0.9, 0), end = wall(from, front, DASH_REACH);
		if (moves && !player.isPassenger()) {
			player.setDeltaMovement(front.scale(1.7 * Math.min(1, from.distanceTo(end) / DASH_REACH)).add(0, 0.12, 0));
			player.hurtMarked = true;
		}
		fx.beam(level, from, end, 0.18f, 10);
		Fx.sound(level, origin, ModSounds.DODGE, 1, 0.8f);
		Fx.sound(level, origin, ModSounds.SLASH, 0.9f, 1.3f);
		Fx.debris(level, origin, 6, 0.3);
		line(from, end, size);
	}

	private void spin() {
		for (int i = 0; i < Shape.SPIN.hits; i++) {
			int turn = i;
			later(2 + i * 4, () -> {
				Vec3 at = turn == 0 || strength < 1 ? origin : player.position();
				fx.arc(level, at.add(0, 0.7 + turn * 0.35, 0), front, side, size * 0.9, turn * 120, turn * 120 + 300);
				Fx.sound(level, at, ModSounds.SLASH, 0.9f, 1 + turn * 0.12f);
				foes(at, size).forEach(e -> hit(e, 1, at));
			});
		}
	}

	private void slam(boolean moves) {
		if (moves && player.onGround() && !player.isPassenger()) {
			player.setDeltaMovement(front.scale(0.35).add(0, 0.52, 0));
			player.hurtMarked = true;
		}
		later(SLAM_LAND, () -> {
			Vec3 at = moves ? floor(player.position()) : origin;
			for (int i = 0; i < 9; i++) {
				double a = Math.PI * 2 * i / 9;
				Vec3 out = at.add(Math.cos(a) * size * 0.65, 0, Math.sin(a) * size * 0.65);
				if (!Spells.blocked(level, player, at.add(0, 1, 0), out.add(0, 1, 0))) {
					fx.spike(level, floor(out), 1.1 + i % 3 * 0.3, 16);
				}
			}
			burst(at, size, 1.1f);
		});
	}

	private void thrust() {
		for (int i = 0; i < Shape.THRUST.hits; i++) {
			int stab = i;
			later(2 + i * 4, () -> {
				Vec3 from = eye.add(0, -0.35, 0).add(side.scale((stab - 1) * 0.35)), end = wall(from, look, THRUST_REACH + size);
				fx.beam(level, from.add(look.scale(0.6)), end, 0.12f, 6);
				Fx.sound(level, origin, ModSounds.SLASH, 0.8f, 1.3f + stab * 0.12f);
				line(from, end, size);
			});
		}
	}

	private void rise() {
		later(5, () -> {
			Vec3 up = new Vec3(0, 1, 0), at = origin.add(front.scale(1.1)).add(0, 0.9, 0);
			fx.arc(level, at, front, up, size * 0.8, -70, 85);
			fx.spike(level, floor(origin.add(front.scale(2))), 2, 14);
			Fx.sound(level, origin, ModSounds.SLASH, 1, 1.15f);
			sweep(size + 0.8, 0.45).forEach(e -> Spells.toss(e, 0.6));
		});
	}
}
