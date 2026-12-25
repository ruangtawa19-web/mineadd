package com.mineadd.magic.art;

import java.util.function.BiConsumer;

/**
 * Satu ketukan jurus: tick keberapa, bagian damagenya dibanding ketukan lain, dan apa yang terjadi. Damage jurus dibagi menurut part,
 * jadi menambah ketukan membuat jurusnya lebih ramai, bukan lebih kuat. hunts = butuh musuh sebagai sasaran.
 */
record Beat(int delay, float part, boolean hunts, BiConsumer<ArtCast, Float> act) {
	/** Tanpa damage: gerakan badan, lompatan, tarikan. */
	static Beat move(int delay, String clip) {
		return new Beat(delay, 0, false, (c, p) -> c.pose(clip));
	}

	/** Melesat ke depan; angka negatif = mundur. */
	static Beat dash(int delay, double speed, double up) {
		return new Beat(delay, 0, false, (c, p) -> c.dash(speed, up));
	}

	/** Muncul di belakang sasaran. */
	static Beat behind(int delay) {
		return new Beat(delay, 0, true, (c, p) -> c.behind());
	}

	/** at: tarik ke titik yang dibidik, bukan ke pemain. */
	static Beat pull(int delay, double radius, boolean at) {
		return new Beat(delay, 0, false, (c, p) -> c.pull(radius, at));
	}

	/** Tebasan di depan. half = setengah sudutnya, tilt = kemiringan sabitnya, dalam derajat. */
	static Beat cut(int delay, float part, double reach, double half, double tilt) {
		return new Beat(delay, part, false, (c, p) -> c.cut(p, reach, half, tilt));
	}

	static Beat spin(int delay, float part, double radius, double height) {
		return new Beat(delay, part, false, (c, p) -> c.spin(p, radius, height));
	}

	/** Tusukan atau tembakan lurus yang menembus semua di jalurnya. shift = geser ke samping. */
	static Beat stab(int delay, float part, double reach, double width, double shift) {
		return new Beat(delay, part, false, (c, p) -> c.stab(p, reach, width, shift));
	}

	/** Sabit yang terbang. */
	static Beat wave(int delay, float part, double reach, double width, double tilt) {
		return new Beat(delay, part, false, (c, p) -> c.wave(p, reach, width, tilt));
	}

	/** Hantaman di lantai, ahead blok di depan. */
	static Beat slam(int delay, float part, double radius, double ahead) {
		return new Beat(delay, part, false, (c, p) -> c.slam(p, radius, ahead));
	}

	/** Barisan duri ke depan. */
	static Beat row(int delay, float part, double length, double width) {
		return new Beat(delay, part, false, (c, p) -> c.row(p, length, width));
	}

	/** Semburan di depan. */
	static Beat cone(int delay, float part, double reach, double half) {
		return new Beat(delay, part, false, (c, p) -> c.cone(p, reach, half));
	}

	/** Banyak proyektil menyebar: gambarnya count garis, kenanya sekali. */
	static Beat fan(int delay, float part, double reach, double half, int count) {
		return new Beat(delay, part, false, (c, p) -> c.fan(p, reach, half, count));
	}

	/** Lingkaran duri mengelilingi pemain. */
	static Beat ring(int delay, float part, double radius) {
		return new Beat(delay, part, false, (c, p) -> c.ring(p, radius));
	}

	/** Bola yang mengitari pemain dan mengenai semua di dekatnya. */
	static Beat orbit(int delay, float part, double radius) {
		return new Beat(delay, part, false, (c, p) -> c.orbit(p, radius, delay));
	}

	/** Ledakan di titik yang dibidik. */
	static Beat zone(int delay, float part, double radius) {
		return new Beat(delay, part, false, (c, p) -> c.zone(p, radius));
	}

	/** Beberapa benda jatuh dari langit ke titik yang dibidik. */
	static Beat volley(int delay, float part, double radius, int count) {
		return new Beat(delay, part, false, (c, p) -> c.volley(p, radius, count, delay));
	}

	/** Satu benda besar jatuh ke titik yang dibidik. */
	static Beat fall(int delay, float part, double radius) {
		return new Beat(delay, part, false, (c, p) -> c.fall(p, radius));
	}

	/** Tiang-tiang yang menyembul di titik yang dibidik. */
	static Beat pillar(int delay, float part, double radius, double tall) {
		return new Beat(delay, part, false, (c, p) -> c.pillar(p, radius, tall));
	}

	/** Putaran sabit di titik yang dibidik, bergeser ke depan sejauh drift. */
	static Beat whirl(int delay, float part, double radius, double drift) {
		return new Beat(delay, part, false, (c, p) -> c.whirl(p, radius, drift));
	}

	/** Dinding melintang di titik yang dibidik. */
	static Beat wall(int delay, float part, double width) {
		return new Beat(delay, part, false, (c, p) -> c.wall(p, width));
	}

	/** Menunggu diinjak di titik yang dibidik, paling lama sepuluh detik. */
	static Beat mine(int delay, float part, double radius) {
		return new Beat(delay, part, false, (c, p) -> c.mine(p, radius));
	}

	/** Proyektil ke satu sasaran: berhenti di musuh atau dinding pertama. */
	static Beat shot(int delay, float part, double reach) {
		return new Beat(delay, part, false, (c, p) -> c.shot(p, reach));
	}

	/** Satu pukulan ke sasaran terdekat di jangkauan tangan. roll = kemiringan sabetannya. */
	static Beat strike(int delay, float part, double roll) {
		return new Beat(delay, part, false, (c, p) -> c.strike(p, roll));
	}

	/** Mencari musuh berikutnya; kalau tinggal satu, kembali ke yang sama. rush = pemainnya ikut melompat ke sana. */
	static Beat seek(int delay, float part, double range, boolean rush) {
		return new Beat(delay, part, true, (c, p) -> c.seek(p, range, rush));
	}
}
