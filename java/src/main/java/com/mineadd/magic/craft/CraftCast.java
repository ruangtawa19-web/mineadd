package com.mineadd.magic.craft;

import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.magic.Spells;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Satu racikan yang sedang berjalan. Gemanya mengulang di tempat yang sama walaupun pemain sudah pindah.
 * Tiap bentuk satu metode; elemen, efek, dan penguat berlaku sama untuk semuanya lewat {@link #hit}.
 */
public final class CraftCast extends Blow {
	private static final int ECHO_DELAY = 16;
	static final int RAIN_DROPS = 12, DOME_PULSES = 5, DOME_GAP = 16, VORTEX_TICKS = 36, METEOR_FALL = 18, TRAP_LIFE = 200, SLAM_LAND = 13;
	private static final double SPEAR_REACH = 20, TRAIL_STEPS = 9, CRESCENT_STEPS = 8, DASH_REACH = 7, THRUST_REACH = 4.6;

	private final Formula formula;

	private CraftCast(ServerPlayer player, Formula formula, Power power) {
		super(player, formula.shape().spell, formula.element(), formula.extras(), formula.damage(), formula.size(), formula.count(Boost.LASTING), power, switch (formula.shape()) {
			case RAIN, VORTEX, METEOR, TRAP -> Spells.aim(player.serverLevel(), player);
			default -> player.position();
		});
		this.formula = formula;
	}

	/** Dipanggil sebelum membayar. */
	public static boolean hasTarget(ServerPlayer player, Formula formula) {
		return formula.shape() != Shape.CHAIN || new CraftCast(player, formula, Power.PLAIN).first() != null;
	}

	static void start(ServerPlayer player, Formula formula) {
		start(player, formula, Power.PLAIN);
	}

	public static void start(ServerPlayer player, Formula formula, Power power) {
		CraftCast cast = new CraftCast(player, formula, power);
		cast.self();
		cast.run(true);
		int echoes = formula.count(Boost.ECHO);
		for (int i = 1; i <= echoes; i++) {
			cast.later(ECHO_DELAY * i, () -> cast.echo().run(false));
		}
	}

	private CraftCast echo() {
		CraftCast echo = new CraftCast(this);
		echo.strength = Boost.ECHO_DAMAGE;
		return echo;
	}

	private CraftCast(CraftCast from) {
		super(from);
		formula = from.formula;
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

	// Spell

	private void spear() {
		Vec3 end = wall(eye, look, SPEAR_REACH);
		fx().beam(level, tip, end, 0.2f + size * 0.12f, 12);
		Fx.hit(level, end, element, 1.6);
		Fx.sound(level, origin, ModSounds.LANCE, 0.8f, 1.15f);
		line(eye, end, size, 1);
	}

	private void nova() {
		fx().circle(level, origin, size, 16);
		burst(origin, size, 1, 0.7f);
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * 2 * i / 8;
			Vec3 at = origin.add(Math.cos(a) * size * 0.7, 0, Math.sin(a) * size * 0.7);
			if (!Spells.blocked(level, player, origin.add(0, 1, 0), at.add(0, 1, 0))) {
				fx().spike(level, floor(at), 1.3, 14);
			}
		}
	}

	private void rain() {
		int fall = 9, gap = 3;
		fx().circle(level, target, size, fall + RAIN_DROPS * gap + 8);
		for (int i = 0; i < RAIN_DROPS; i++) {
			// Spiral bunga matahari: merata tanpa undian, jadi rumus damagenya bisa dipegang
			double a = i * 2.4, far = size * 0.85 * Math.sqrt((i + 0.5) / RAIN_DROPS);
			int drop = i;
			later(i * gap, () -> {
				Vec3 at = floor(target.add(Math.cos(a) * far, 0, Math.sin(a) * far));
				fx().falling(level, at, 0.55f, 9, fall);
				later(fall, () -> {
					Fx.hit(level, at.add(0, 0.4, 0), element, 1.1);
					shock(at, 1.6);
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
					fx().spike(level, floor(want.add(side.scale(s * size * 0.45))), (s == 0 ? 1.6 : 1) + step * 0.09, 22 - step);
				}
				Vec3 at = floor(want);
				Fx.burst(level, at.add(0, 0.6, 0), fx().main, 4, 0.4, 0.05);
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
		fx().circle(level, origin, size, life);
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
						Fx.burst(level, origin.add(out.scale(Math.cos(up) * size)).add(0, Math.sin(up) * size * 0.8, 0), p % 3 == 2 ? fx().second : fx().main, 1, 0.05, 0);
					}
				}
			});
		}
		for (int i = 0; i < DOME_PULSES; i++) {
			later(i * DOME_GAP + 4, () -> {
				shock(origin, size);
				foes(origin, size).forEach(e -> hit(e, 1, origin));
			});
		}
	}

	private void vortex() {
		fx().circle(level, target, size * 0.8, VORTEX_TICKS + 6);
		Fx.sound(level, target, ModSounds.PULL, 1.2f, 1);
		for (int t = 2; t < VORTEX_TICKS; t += 2) {
			int tick = t;
			later(t, () -> {
				for (int arm = 0; arm < 3; arm++) {
					double a = tick * 0.35 + Math.PI * 2 * arm / 3, r = size * (1 - 0.6 * tick / VORTEX_TICKS);
					Vec3 edge = new Vec3(Math.cos(a) * r, 0.4 + arm * 0.5, Math.sin(a) * r);
					level.sendParticles(arm == 0 ? fx().second : fx().main, target.x + edge.x, target.y + edge.y, target.z + edge.z, 0, -edge.x * 0.13, 0.02, -edge.z * 0.13, 1);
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
		later(VORTEX_TICKS, () -> burst(target, size * 0.75, 1, 0.9f));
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
						fx().arc(level, at.subtract(look.scale(size * 0.6)), look, across, size * 0.95, -62, 62);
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

	private void chain() {
		LivingEntity e = first();
		Vec3 from = tip;
		List<LivingEntity> done = new ArrayList<>();
		float part = 1;
		int most = 4 + formula.count(Boost.WIDE);
		while (e != null && done.size() < most) {
			Vec3 to = e.getBoundingBox().getCenter();
			fx().beam(level, from, to, 0.13f, 9);
			hit(e, part, from);
			done.add(e);
			part *= 0.75f;
			from = to;
			e = next(to, size, done);
		}
	}

	private void meteor() {
		fx().circle(level, target, size, METEOR_FALL + 4);
		fx().falling(level, target, Math.min(2.6f, 0.9f + size * 0.2f), 11, METEOR_FALL);
		Fx.sound(level, target, ModSounds.FALL, 1.3f, 1);
		later(METEOR_FALL, () -> burst(target, size, 1, 1.2f));
	}

	private void trap() {
		boolean[] sprung = {false};
		fx().circle(level, target, size * 0.6, TRAP_LIFE);
		for (int t = 14; t <= TRAP_LIFE; t += 4) {
			int tick = t;
			later(t, () -> {
				if (sprung[0]) {
					return;
				}
				if (tick % 20 < 4) {
					Fx.burst(level, target.add(0, 0.3, 0), fx().main, 3, size * 0.25, 0.02);
				}
				if (!foes(target, size * 0.6).isEmpty()) {
					sprung[0] = true;
					for (int i = 0; i < 7; i++) {
						double a = Math.PI * 2 * i / 7;
						fx().spike(level, floor(target.add(Math.cos(a) * size * 0.5, 0, Math.sin(a) * size * 0.5)), 1.7, 18);
					}
					burst(target, size, 1, 0.8f);
				}
			});
		}
	}

	// Skill

	private void slash() {
		later(5, () -> {
			Vec3 middle = origin.add(0, 1.1, 0);
			fx().arc(level, middle, front, side, size * 0.9, -80, 80);
			fx().arc(level, middle.add(0, 0.15, 0), front, side, size * 0.6, -70, 70);
			Fx.sound(level, origin, ModSounds.SLASH, 1, 0.85f);
			sweep(origin, size, 0.1, 1);
		});
	}

	private void dash(boolean moves) {
		Vec3 from = origin.add(0, 0.9, 0), end = wall(from, front, DASH_REACH);
		if (moves && !player.isPassenger()) {
			player.setDeltaMovement(front.scale(1.7 * Math.min(1, from.distanceTo(end) / DASH_REACH)).add(0, 0.12, 0));
			player.hurtMarked = true;
		}
		fx().beam(level, from, end, 0.18f, 10);
		Fx.sound(level, origin, ModSounds.DODGE, 1, 0.8f);
		Fx.sound(level, origin, ModSounds.SLASH, 0.9f, 1.3f);
		Fx.debris(level, origin, 6, 0.3);
		line(from, end, size, 1);
	}

	private void spin() {
		for (int i = 0; i < Shape.SPIN.hits; i++) {
			int turn = i;
			later(2 + i * 4, () -> {
				Vec3 at = turn == 0 || strength < 1 ? origin : player.position();
				fx().arc(level, at.add(0, 0.7 + turn * 0.35, 0), front, side, size * 0.9, turn * 120, turn * 120 + 300);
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
					fx().spike(level, floor(out), 1.1 + i % 3 * 0.3, 16);
				}
			}
			burst(at, size, 1, 1.1f);
		});
	}

	private void thrust() {
		for (int i = 0; i < Shape.THRUST.hits; i++) {
			int stab = i;
			later(2 + i * 4, () -> {
				Vec3 from = eye.add(0, -0.35, 0).add(side.scale((stab - 1) * 0.35)), end = wall(from, look, THRUST_REACH + size);
				fx().beam(level, from.add(look.scale(0.6)), end, 0.12f, 6);
				Fx.sound(level, origin, ModSounds.SLASH, 0.8f, 1.3f + stab * 0.12f);
				line(from, end, size, 1);
			});
		}
	}

	private void rise() {
		later(5, () -> {
			Vec3 up = new Vec3(0, 1, 0), at = origin.add(front.scale(1.1)).add(0, 0.9, 0);
			fx().arc(level, at, front, up, size * 0.8, -70, 85);
			fx().spike(level, floor(origin.add(front.scale(2))), 2, 14);
			Fx.sound(level, origin, ModSounds.SLASH, 1, 1.15f);
			sweep(origin, size + 0.8, 0.45, 1).forEach(e -> Spells.toss(e, 0.6));
		});
	}
}
