package com.mineadd.magic.craft;

import com.mineadd.magic.Spells;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Satu racikan yang sedang berjalan. Gemanya mengulang di tempat yang sama walaupun pemain sudah pindah.
 * Tiap bentuk satu metode; elemen, efek, dan penguat berlaku sama untuk semuanya lewat {@link #hit}.
 */
public final class CraftCast extends Blow {
	private static final int ECHO_DELAY = 16;
	static final int SLAM_LAND = 13;
	private static final double DASH_REACH = 7, THRUST_REACH = 4.6;

	private final Formula formula;

	private CraftCast(ServerPlayer player, Formula formula) {
		super(player, false, formula.element(), formula.extras(), formula.damage(), formula.size(), formula.count(Boost.LASTING), Power.PLAIN, player.position());
		this.formula = formula;
	}

	static void start(ServerPlayer player, Formula formula) {
		CraftCast cast = new CraftCast(player, formula);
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
			case SLASH -> slash();
			case DASH -> dash(moves);
			case SPIN -> spin();
			case SLAM -> slam(moves);
			case THRUST -> thrust();
			case RISE -> rise();
			default -> {} // spell lama, ditolak Formula.problem sebelum sampai di sini
		}
	}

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
			player.syncVelocity = true;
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
			player.syncVelocity = true;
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
