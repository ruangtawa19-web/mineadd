package com.mineadd.vista;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Bentuk tanah dunia desa dan kerajaan, dihitung langsung dari koordinat. Server memakainya untuk membuat potongan dunia, client
 * memakainya untuk menggambar cakrawala sejauh ribuan blok tanpa meminta data apa pun, jadi hasil keduanya harus selalu sama.
 */
public final class Relief {
	public static final int SEA = 62, TOP = 372;

	/** Pusat ketiga tempat. Tanah di sekitarnya diratakan. */
	public static final BlockPos HAMLET = new BlockPos(-4200, 74, -250), VILLAGE = new BlockPos(-900, 71, 60), KINGDOM = new BlockPos(0, 100, 0);
	/** Jari-jari dan tinggi tanah tiap undakan kota, dari istana ke tembok luar. */
	static final int[] TIER = {62, 118, 192}, TIER_Y = {100, 84, 70};
	/** Tempat jalan menyeberangi sungai. */
	static final int BRIDGE_X = -372, BRIDGE_Y = 68;
	private static final BlockPos CROSSING = new BlockPos(BRIDGE_X, BRIDGE_Y, 0);
	/** Jari-jari tanah rata desa. */
	private static final int FLAT = 66;

	public enum Ground {
		GRASS, FOREST_FLOOR, SAND, STONE, SNOW, ROAD, PAVED, WHEAT, GREENS, TILLED, SEABED
	}

	private Relief() {}

	public static double hash(int x, int z, int salt) {
		long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
		h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
		h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
		return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
	}

	/** Noise berlereng, kira-kira -1..1, berubah perlahan sejauh scale blok. */
	static double noise(double x, double z, double scale, int salt) {
		x /= scale;
		z /= scale;
		int x0 = Mth.floor(x), z0 = Mth.floor(z);
		double fx = x - x0, fz = z - z0, u = fade(fx), v = fade(fz);
		return 1.5 * Mth.lerp(v, Mth.lerp(u, slope(x0, z0, salt, fx, fz), slope(x0 + 1, z0, salt, fx - 1, fz)),
				Mth.lerp(u, slope(x0, z0 + 1, salt, fx, fz - 1), slope(x0 + 1, z0 + 1, salt, fx - 1, fz - 1)));
	}

	private static double slope(int x, int z, int salt, double dx, double dz) {
		double a = hash(x, z, salt) * Math.PI * 2;
		return Math.cos(a) * dx + Math.sin(a) * dz;
	}

	private static double fade(double t) {
		return t * t * t * (t * (t * 6 - 15) + 10);
	}

	/** 0 di a, 1 di b, melengkung di antaranya. */
	static double ramp(double value, double a, double b) {
		double t = Math.clamp((value - a) / (b - a), 0, 1);
		return t * t * (3 - 2 * t);
	}

	static double far(BlockPos place, double x, double z) {
		return Math.hypot(x - place.getX(), z - place.getZ());
	}

	/** Tengah sungai di garis z ini. Sungainya turun dari pegunungan utara ke laut di selatan. */
	static double river(double z) {
		return BRIDGE_X + 110 * Math.sin(z / 290) + 42 * Math.sin(z / 113);
	}

	/** Jalan dari gerbang timur desa ke gerbang barat kota. */
	static double road(double x) {
		double t = Math.clamp((x - VILLAGE.getX()) / (KINGDOM.getX() - VILLAGE.getX() - 190.0), 0, 1), bend = Math.sin(t * Math.PI);
		// Lurus di sekitar jembatan
		double calm = ramp(Math.abs(x - BRIDGE_X), 30, 110);
		return Mth.lerp(ramp(t, 0.1, 0.55), VILLAGE.getZ(), 0) + calm * bend * (34 * Math.sin(x / 71) + 12 * Math.sin(x / 29));
	}

	private static boolean onRoad(double x, double z) {
		return x > VILLAGE.getX() + 40 && x < -188 && Math.abs(z - road(x)) < 2.6
				|| x > HAMLET.getX() + 40 && x < HAMLET.getX() + 260 && Math.abs(z - hamletRoad(x)) < 2.2;
	}

	static double hamletRoad(double x) {
		double from = x - HAMLET.getX() - 40;
		return HAMLET.getZ() + ramp(from, 30, 200) * (22 * Math.sin(from / 47) - from * 0.25);
	}

	/** Tinggi tanah tanpa sungai, laut, dan tempat yang diratakan. */
	private static double wild(double x, double z) {
		double h = 75 + 12 * noise(x, z, 430, 1) + 5 * noise(x, z, 120, 2) + 1.6 * noise(x, z, 38, 3);
		double north = ramp(-z + 420 * noise(x, z, 900, 4), 750, 2300);
		double east = ramp(x + 350 * noise(x, z, 800, 5), 1300, 3200);
		double rim = ramp(Math.max(-x - 5200, x - 3600) + 500 * noise(x, z, 1100, 6), 0, 1800);
		double high = Math.max(north, Math.max(east, rim));
		if (high > 0) {
			double ridge = 1 - Math.abs(noise(x, z, 760, 7)), spur = 1 - Math.abs(noise(x, z, 250, 8));
			h += high * (18 + 175 * ridge * ridge * ridge * (0.55 + 0.45 * spur) + 42 * spur * spur * ridge + 9 * noise(x, z, 60, 9));
		}
		return h;
	}

	/** Garis pantai: laut ada di selatannya. Menjorok ke dekat tembok kota supaya ada pelabuhan. */
	private static double coast(double x, double z) {
		double bay = ramp(Math.abs(x), 130, 420);
		return 246 + 90 * bay + bay * (150 * noise(x, z, 620, 10) + 40 * noise(x, z, 170, 11));
	}

	private static double level(double x, double z) {
		double h = wild(x, z);
		double sea = ramp(z - coast(x, z), -46, 70);
		if (sea > 0) {
			double isle = ramp(noise(x, z, 520, 12), 0.36, 0.62) * ramp(z, 700, 1000);
			h = Mth.lerp(sea, h, 38 + 58 * isle * (1 + 0.4 * noise(x, z, 90, 13)));
		}
		// Kedua ujung jembatan setinggi jalannya
		h = flat(h, CROSSING, x, z, 46, 130);
		double bank = Math.abs(x - river(z));
		if (bank < 70 && z > -1500 && z < 420) {
			double depth = ramp(z, -1500, -1100), bed = 56 + 3 * ramp(bank, 6, 14);
			h = Mth.lerp(depth * (1 - ramp(bank, 13, 62)), h, Math.min(h, bed + 7 * ramp(bank, 12, 22)));
		}
		h = flat(h, VILLAGE, x, z, FLAT, 150);
		h = flat(h, HAMLET, x, z, FLAT, 130);
		double d = far(KINGDOM, x, z);
		if (d < 330) {
			h = d < TIER[0] ? TIER_Y[0] : d < TIER[1] ? TIER_Y[1] : d < TIER[2] + 10 ? TIER_Y[2]
					: Mth.lerp(ramp(d, TIER[2] + 10, z > 120 ? 262 : 330), TIER_Y[2], h);
		}
		return h;
	}

	private static double flat(double h, BlockPos place, double x, double z, int from, int to) {
		double d = far(place, x, z);
		return d > to ? h : Mth.lerp(ramp(d, from, to), place.getY(), h);
	}

	/** Blok tanah teratas. */
	public static int height(int x, int z) {
		return Math.clamp((int) Math.round(level(x, z)), 20, TOP);
	}

	public static Ground ground(int x, int z, int height) {
		if (height < SEA) {
			return Ground.SEABED;
		}
		double k = far(KINGDOM, x, z);
		if (k < TIER[2] + 4) {
			return k < TIER[0] ? Ground.PAVED : Town.isStreet(x, z) ? Ground.PAVED : Ground.GRASS;
		}
		if (onRoad(x, z) || Town.isVillageStreet(VILLAGE, x, z) || Town.isVillageStreet(HAMLET, x, z)) {
			return Ground.ROAD;
		}
		if (height <= SEA + 1) {
			return Ground.SAND;
		}
		double snow = 205 + 22 * noise(x, z, 140, 14);
		if (height > 105) {
			int steep = Math.max(Math.abs(height(x + 3, z) - height), Math.abs(height(x, z + 3) - height));
			if (height > snow && steep < 8) {
				return Ground.SNOW;
			}
			if (steep > 3 || height > snow - 26) {
				return Ground.STONE;
			}
		}
		Ground field = field(x, z, k);
		return field != null ? field : forest(x, z, height) > 0.35 ? Ground.FOREST_FLOOR : Ground.GRASS;
	}

	/** Ladang petak-petak di sekitar desa dan di luar tembok kota. null = bukan ladang. */
	private static Ground field(int x, int z, double toKingdom) {
		double reach = Math.max(1 - Math.abs(toKingdom - 300) / 95, Math.max(1 - Math.abs(far(VILLAGE, x, z) - 118) / 52, 1 - Math.abs(far(HAMLET, x, z) - 96) / 26));
		if (reach <= 0 || Math.abs(x - river(z)) < 30 || z > coast(x, z) - 40) {
			return null;
		}
		int row = Math.floorDiv(z, 22), cx = x + (int) (hash(row, 0, 20) * 34), col = Math.floorDiv(cx, 34);
		double kind = hash(col, row, 21);
		if (kind > 0.35 + 0.5 * Math.min(1, reach * 1.6) || Math.floorMod(z, 22) < 2 || Math.floorMod(cx, 34) < 2 || touchesRoad(x, z)) {
			return null;
		}
		return kind < 0.42 ? Ground.WHEAT : kind < 0.66 ? Ground.GREENS : Ground.TILLED;
	}

	private static boolean touchesRoad(int x, int z) {
		return onRoad(x, z - 3) || onRoad(x, z + 3);
	}

	/** Kerapatan hutan 0..1 di titik ini. */
	static double forest(int x, int z, int height) {
		if (height <= SEA + 2 || height > 168) {
			return 0;
		}
		double clear = Math.min(ramp(far(KINGDOM, x, z), 262, 420), Math.min(ramp(far(VILLAGE, x, z), 92, 190), ramp(far(HAMLET, x, z), 74, 120)));
		// Hutan di sekitar desa awal lebih rapat, karena dungeon-nya ada di balik hutan
		double wild = noise(x, z, 360, 15) + 0.5 * noise(x, z, 90, 16) + 0.45 * (1 - ramp(far(HAMLET, x, z), 300, 800));
		return clear * ramp(wild, 0.02, 0.5);
	}

	/** Satu pohon. kind: 0 ek, 1 cemara, 2 birch. trunk = tinggi batang, wide = jari-jari daun. */
	record Tree(int x, int z, int base, int kind, int trunk, double wide) {
		/** Jari-jari daun di tinggi y dari tanah. */
		double radius(int y) {
			if (kind == 1) {
				int from = 2, top = trunk + 3;
				if (y < from || y > top) {
					return -1;
				}
				double u = (y - from) / (double) (top - from);
				return wide * (1 - u) * ((y & 1) == 0 ? 1 : 0.72) + 0.2;
			}
			double middle = trunk - 0.5, half = wide * (kind == 2 ? 1.25 : 0.85), d = Math.abs(y - middle) / half;
			return d >= 1 ? -1 : wide * Math.sqrt(1 - d * d);
		}

		int top() {
			return kind == 1 ? trunk + 3 : (int) Math.floor(trunk - 0.5 + wide * (kind == 2 ? 1.25 : 0.85));
		}
	}

	/** Petak pohon: paling banyak satu pohon di tiap petak, jadi pohon di perbatasan potongan dunia tetap utuh. */
	static final int GROVE = 6;

	static Tree tree(int cellX, int cellZ) {
		int x = cellX * GROVE + (int) (hash(cellX, cellZ, 30) * GROVE), z = cellZ * GROVE + (int) (hash(cellX, cellZ, 31) * GROVE);
		int h = height(x, z);
		double dense = forest(x, z, h);
		// Sedikit pohon tunggal di padang
		double chance = dense > 0 ? 0.03 + dense * 0.85 : 0;
		if (hash(cellX, cellZ, 32) > chance || onRoad(x, z) || touchesRoad(x, z) || ground(x, z, h).ordinal() > Ground.FOREST_FLOOR.ordinal()) {
			return null;
		}
		double size = hash(cellX, cellZ, 33);
		int kind = h > 104 || noise(x, z, 240, 34) > 0.28 ? 1 : noise(x, z, 200, 35) > 0.34 ? 2 : 0;
		return switch (kind) {
			case 1 -> new Tree(x, z, h, 1, 7 + (int) (size * 9), 2.6 + size * 1.6);
			case 2 -> new Tree(x, z, h, 2, 6 + (int) (size * 4), 2.1 + size * 0.7);
			default -> new Tree(x, z, h, 0, 5 + (int) (size * 4), 2.7 + size * 1.7);
		};
	}
}
