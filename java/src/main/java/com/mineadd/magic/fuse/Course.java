package com.mineadd.magic.fuse;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import com.mineadd.magic.art.Rank;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Jalur badan sebuah skill, satu titik kaki tiap tick, dihitung seluruhnya sebelum mulai. Tiap gerakan menyambung dari ujung gerakan sebelumnya dan
 * tidak pernah menembus blok. Urutannya tetap, bukan dari cara menggabungnya: identitas skill tidak mengenal urutan.
 */
final class Course {
	/** Satu gerakan di jalur ini, dari tick start sampai sebelum end. way = arahnya, air = dimulai di udara. */
	record Stage(Atom motion, int start, int end, Vec3 way, int turn, boolean air) {}

	static final int LONGEST = 160;
	private static final List<Atom> ORDER = List.of(Atom.PULL, Atom.DODGE, Atom.LEAP, Atom.DASH, Atom.SPIN, Atom.SLASH, Atom.THRUST, Atom.SLAM);
	private static final int ROUNDS = 3;
	private static final double DASH = 1.5, STEP = 0.3, CLIMB = 1.05, DROP = 1.6, DEEPEST = 24;

	final List<Vec3> points = new ArrayList<>();
	final List<Stage> stages = new ArrayList<>();
	/** Titik tempat arahnya berbalik karena menabrak. */
	final List<Vec3> bounces = new ArrayList<>();
	/** Pantulan yang bisa diarahkan: tick keputusannya, sisa tick lesatannya, di udara atau tidak sebelum melesat, dan gerakan keberapa. */
	record Turn(int tick, int left, boolean before, int motion) {}

	/** Menempel sebentar di tiap pantulan yang bisa diarahkan, supaya sempat membidik. */
	private static final int CLING = 4;
	final List<Turn> turns = new ArrayList<>();
	private final boolean steers;
	private final List<Atom> motions;
	private final Vec3 look;
	private final double far;
	private final LivingEntity user;
	private final ServerLevel level;
	private final AABB body;
	private final int most;
	private Vec3 at;
	private boolean air;

	private Course(LivingEntity user, Cast cast, Rank rank) {
		most = (int) Growth.BOUNCES.at(cast, rank);
		steers = user instanceof Player && Difficulty.steers(cast);
		motions = order(cast.thing().part(false));
		look = user.getLookAngle();
		far = cast.kind() == Kind.ESCAPE ? 1.4 : cast.kind() == Kind.JAB ? 0.6 : 1;
		this.user = user;
		level = (ServerLevel) user.level();
		at = user.position();
		body = user.getBoundingBox().move(at.scale(-1)).deflate(1e-3);
		air = !user.onGround() && free(at.subtract(0, 0.6, 0));
	}

	static List<Atom> order(Thing skill) {
		return skill.atoms().stream().sorted(Comparator.comparingInt(ORDER::indexOf)).toList();
	}

	static Course plan(ServerPlayer player, Cast cast) {
		return plan(player, cast, Practice.rank(Practice.level(player, cast)));
	}

	static Course plan(LivingEntity user, Cast cast, Rank rank) {
		Course course = new Course(user, cast, rank);
		for (int round = 0; round < (cast.isUltimate() ? ROUNDS : 1); round++) {
			// Tiap putaran ultimate berbelok 120 derajat, jadi berakhir di dekat tempat mulainya
			course.follow(0, course.look.yRot((float) Math.toRadians(120 * round)));
		}
		return course;
	}

	private void follow(int from, Vec3 look) {
		for (int i = from; i < motions.size() && points.size() < LONGEST - 40; i++) {
			add(motions.get(i), i, look, far, motions.contains(Atom.LEAP));
		}
	}

	boolean steers() {
		return steers;
	}

	/** Mengganti jalur sesudah pantulan ini ke arah look. @return false kalau arah itu tertutup; jalurnya tetap */
	boolean steer(int turn, Vec3 look) {
		Turn t = turns.get(turn);
		Vec3 from = points.get(t.tick), way = look.normalize();
		if (t.left <= 0 || !free(from.add(way.scale(STEP * 2)))) {
			return false;
		}
		int stage = t.motion;
		Stage old = stages.get(stage);
		points.subList(t.tick + 1, points.size()).clear();
		stages.subList(stage, stages.size()).clear();
		turns.subList(turn + 1, turns.size()).clear();
		bounces.subList(turn + 1, bounces.size()).clear();
		at = from;
		way = dash(way, t.left, most, t.before, stage);
		stages.add(new Stage(old.motion, old.start, points.size(), way, old.turn, old.air));
		follow(stage + 1, way);
		return true;
	}

	Vec3 end() {
		return at;
	}

	private void add(Atom motion, int turn, Vec3 look, double far, boolean bouncy) {
		int start = points.size();
		boolean from = air;
		Vec3 front = look.multiply(1, 0, 1).lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, user.getYRot()) : look.multiply(1, 0, 1).normalize(), way = front;
		switch (motion) {
			case PULL -> hold(5);
			case DODGE -> {
				way = front.scale(-1);
				for (int i = 0; i < 4; i++) {
					go(way.scale(0.9 * far));
				}
			}
			case LEAP -> {
				air = true;
				for (double up : new double[] {0.9, 0.8, 0.6, 0.4, 0.2}) {
					go(front.scale(0.25 * far).add(0, up, 0));
				}
			}
			case DASH -> way = dash(air || bouncy || look.y > 0.25 ? look : front, (int) Math.round((bouncy ? 8 + most : 6) * far), bouncy ? most : 0, air, turn);
			case SPIN -> hold(7);
			case SLASH -> hold(5);
			case THRUST -> {
				for (int i = 0; i < 4; i++) {
					go(front.scale(0.6 * far));
				}
			}
			case SLAM -> {
				hold(2);
				fall();
				hold(3);
			}
			default -> throw new IllegalArgumentException(motion.name());
		}
		stages.add(new Stage(motion, start, points.size(), way, turn, from));
	}

	private void hold(int ticks) {
		for (int i = 0; i < ticks; i++) {
			points.add(at);
		}
	}

	private boolean free(Vec3 feet) {
		return level.noCollision(user, body.move(feet));
	}

	/** Satu tick bergerak lurus. @return false kalau tertahan blok; badannya berhenti menempel di sana */
	private boolean go(Vec3 delta) {
		int steps = Math.max(1, (int) Math.ceil(delta.length() / STEP));
		Vec3 step = delta.scale(1.0 / steps);
		boolean passed = true;
		for (int i = 0; i < steps && passed; i++) {
			Vec3 next = at.add(step);
			if (free(next)) {
				at = air ? next : settle(next);
			} else if (!air && free(next.add(0, CLIMB, 0)) && free(at.add(0, CLIMB, 0))) {
				at = settle(next.add(0, CLIMB, 0)); // naik satu blok seperti berjalan
			} else {
				passed = false;
			}
		}
		points.add(at);
		return passed;
	}

	/** Mengikuti tanah yang menurun sampai satu blok; lebih dalam dari itu melayang lurus dan jatuh sesudahnya. */
	private Vec3 settle(Vec3 feet) {
		for (double down = 0; down <= CLIMB; down += 0.05) {
			if (!free(feet.subtract(0, down + 0.05, 0))) {
				return feet.subtract(0, down, 0);
			}
		}
		return feet;
	}

	/** Melesat ke arah pandang. Memantul: dari tembok ke bawah, dari lantai ke atas, jadi jalurnya zig-zag. @return arah terakhirnya */
	private Vec3 dash(Vec3 way, int ticks, int bounces, boolean before, int motion) {
		air |= way.y > 0.1 || bounces > 0;
		for (int i = 0; i < ticks; i++) {
			if (go(way.scale(DASH))) {
				continue;
			}
			if (this.bounces.size() >= bounces) {
				break;
			}
			this.bounces.add(at);
			if (steers) {
				hold(CLING);
				turns.add(new Turn(points.size() - 1, ticks - i - 1, before, motion));
			}
			boolean x = !free(at.add(Math.signum(way.x) * STEP, 0, 0)), y = !free(at.add(0, Math.signum(way.y) * STEP, 0)), z = !free(at.add(0, 0, Math.signum(way.z) * STEP));
			if (x || z || !y) { // tembok, atau sudut yang hanya tertutup miring
				boolean corner = !x && !y && !z;
				way = new Vec3(x || corner ? -way.x : way.x, free(at.subtract(0, 1, 0)) ? -0.55 : 0.45, z || corner ? -way.z : way.z).normalize();
			} else {
				way = new Vec3(way.x, -way.y, way.z);
			}
		}
		air = before || free(at.subtract(0, 0.6, 0));
		return way;
	}

	private void fall() {
		double depth = 0;
		while (depth < DEEPEST && free(at.subtract(0, 0.1, 0)) && points.size() < LONGEST - 10) {
			double down = 0;
			while (down < DROP && free(at.subtract(0, 0.1, 0))) {
				at = at.subtract(0, 0.1, 0);
				down += 0.1;
			}
			depth += down;
			points.add(at);
		}
		air = false;
	}
}
