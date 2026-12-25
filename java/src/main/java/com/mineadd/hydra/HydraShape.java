package com.mineadd.hydra;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Bentuk satu lantai sebagai rumus: tiap kolom bisa ditanya sendiri-sendiri, tanpa menghitung lantai utuh. Karena itu
 * lantai selebar 3000 blok bisa dibentuk per potongan saat pemain mendekat, dan hasilnya selalu sama.
 * Koordinat x dan z lokal dari pusat lantai, y sama dengan di world. Aman dipakai dari banyak thread.
 */
abstract class HydraShape {
	static final int HEIGHT = 256;
	/** Lubang turun ke lantai berikutnya. */
	static final double HOLE = 5.5;
	private static final int HOLE_BOTTOM = 10;
	private static final Map<Long, HydraShape> CACHE = new ConcurrentHashMap<>();

	/** Satu kolom blok. */
	static final class Column {
		private final long[] open = new long[HEIGHT / 64];
		/** Tempat berpijak, -1 = batu utuh. */
		int floor = -1;
		/** Permukaan cairan, blok teratas yang terisi. -1 = kering. */
		int pool = -1;
		/** Di dalam lubang turun. */
		boolean hole;
		/** Boleh ditumbuhi batu besar: cukup jauh dari jalan, titik masuk, dan lubang turun. */
		boolean clear;

		void open(int y) {
			if (y > 0 && y < HEIGHT) {
				open[y >> 6] |= 1L << (y & 63);
			}
		}

		boolean isOpen(int y) {
			return y >= 0 && y < HEIGHT && (open[y >> 6] >> (y & 63) & 1) != 0;
		}

		/** Blok kosong teratas yang bersambung dari lantai. */
		int ceiling() {
			int y = floor;
			while (isOpen(y + 1)) {
				y++;
			}
			return y;
		}
	}

	final long seed;
	final int floor, size;
	/** Titik masuk dan pusat lubang turun; y = tempat berpijak kira-kira. exit null di sarang Hydra. */
	BlockPos start, exit;
	/** Jari-jari arena bos di sekitar lubang turun, 0 = tidak ada bos. */
	double arena;
	/** Isi arena bosnya, null = tidak ada bos. */
	HydraDen den;

	HydraShape(long seed, int floor) {
		this.seed = seed * 31 + floor;
		this.floor = floor;
		size = HydraFloors.size(floor);
	}

	static HydraShape of(long seed, int floor) {
		return CACHE.computeIfAbsent(seed * 101 + floor, k -> floor == HydraFloors.LAIR || HydraFloors.isSafe(floor) ? new HydraCavern(seed, floor) : new HydraCaves(seed, floor));
	}

	/** Pembaca kolom untuk satu daerah kecil. Yang jauh dari daerah itu disaring sekali di awal. */
	interface Area {
		Column column(int x, int z);
	}

	abstract Area area(int x0, int z0, int x1, int z1);

	/** Titik kristal penunjuk jalan di daerah ini. */
	abstract List<BlockPos> markers(int x0, int z0, int x1, int z1);

	/** Jalan dari titik masuk ke lubang turun, tiap titik berjarak satu atau dua blok. */
	abstract List<BlockPos> route();

	/**
	 * Gerbang ruang bos: berdiri melintang di mulut lorong. at = tengah ambangnya, y = tempat berpijak. alongX = lorongnya
	 * searah sumbu x. out = arah ke luar arena di sumbu itu, 1 atau -1. main = yang dilewati jalan utama.
	 */
	record Gate(BlockPos at, boolean alongX, int out, boolean main) {
		/** @param side ke samping, @param away ke luar arena */
		BlockPos place(int side, int up, int away) {
			return alongX ? at.offset(away * out, up, side) : at.offset(side, up, away * out);
		}
	}

	/** Semua jalan masuk ke ruang bos, kosong kalau lantai ini tidak punya bos. */
	List<Gate> gates() {
		return List.of();
	}

	/** Terendam laut arena bosnya. */
	final boolean isSea(int x, int y, int z) {
		return den != null && den.isWet(x, y, z);
	}

	/** Tempat peti harta, y = tempat berpijak. Kosong di lantai aman dan sarang. */
	List<BlockPos> chests() {
		return List.of();
	}

	/** Pahat lubang turun di kolom yang sudah jadi. */
	void dig(Column c, int x, int z) {
		double d = exit == null ? 99 : Math.hypot(x + 0.5 - exit.getX(), z + 0.5 - exit.getZ()) + (noise(x, 3, z, 3) - 0.5) * 1.6;
		if (d < HOLE) {
			c.hole = true;
			for (int y = HOLE_BOTTOM; y <= Math.max(c.floor, exit.getY()); y++) {
				c.open(y);
			}
		}
	}

	/** Angka 0 sampai 1 yang selalu sama untuk titik yang sama. */
	final double hash(int x, int y, int z) {
		long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
		h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
		h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
		return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
	}

	/** Seperti hash, tapi berubah perlahan sejauh scale blok. */
	final double noise(int x, int y, int z, int scale) {
		int x0 = Math.floorDiv(x, scale), y0 = Math.floorDiv(y, scale), z0 = Math.floorDiv(z, scale);
		double fx = Mth.smoothstep((double) Math.floorMod(x, scale) / scale), fy = Mth.smoothstep((double) Math.floorMod(y, scale) / scale),
				fz = Mth.smoothstep((double) Math.floorMod(z, scale) / scale);
		return Mth.lerp3(fx, fy, fz, hash(x0, y0, z0), hash(x0 + 1, y0, z0), hash(x0, y0 + 1, z0), hash(x0 + 1, y0 + 1, z0),
				hash(x0, y0, z0 + 1), hash(x0 + 1, y0, z0 + 1), hash(x0, y0 + 1, z0 + 1), hash(x0 + 1, y0 + 1, z0 + 1));
	}
}
