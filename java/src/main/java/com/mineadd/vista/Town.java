package com.mineadd.vista;

import net.minecraft.core.BlockPos;

/** Denah jalan di dalam tembok kota. Dipakai bersama oleh tanah (Relief) dan bangunannya (Kingdom). */
final class Town {
	/** Jari-jari jalan melingkar di undakan bawah dan atas. */
	static final int LOWER_RING = 155, UPPER_RING = 91;

	private Town() {}

	/** Jalan di dalam desa: jalan utama timur-barat, satu simpangan, dan lapangan di tengahnya. */
	static boolean isVillageStreet(BlockPos place, int x, int z) {
		int dx = x - place.getX(), dz = z - place.getZ();
		double middle = place == Relief.VILLAGE ? Relief.road(x) - place.getZ() : 0;
		return Math.hypot(dx, dz) < 11.5 || Math.abs(dx) < 62 && Math.abs(dz - middle) < 2.6 || Math.abs(dz) < 50 && Math.abs(dx - 6 * Math.sin(dz / 16.0)) < 1.9;
	}

	static boolean isStreet(int x, int z) {
		double d = Math.hypot(x, z);
		if (Math.abs(d - LOWER_RING) < 3.5 || Math.abs(d - UPPER_RING) < 3 || d > 178) {
			return true;
		}
		// Jalan utama dari gerbang barat ke istana, dan jalan ke gerbang timur dan pelabuhan
		if (x < 0 && Math.abs(z) < 6 || x > 0 && Math.abs(z) < 4 || d > Relief.TIER[1] && Math.abs(x) < 4) {
			return true;
		}
		// Alun-alun di depan tangga pertama
		return Math.hypot(x + 140, z) < 17;
	}
}
