package com.mineadd.hydra;

import com.mineadd.Mineadd;
import com.mineadd.dungeon.CaveMood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Letak seratus lantai dungeon Hydra. Lantainya berjajar ke arah X di satu dimensi, bukan bertumpuk, karena satu
 * dimensi paling tinggi 4064 blok dan seratus lantai bertumpuk hanya menyisakan 40 blok untuk tiap lantai.
 * Semua angka lantai di kode dimulai dari 0.
 */
public final class HydraFloors {
	public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Mineadd.id("abyss"));
	public static final int COUNT = 100, LAIR = COUNT - 1;
	/** Lebar lantai pertama, lantai 99, dan sarang Hydra. Di antaranya membesar sedikit demi sedikit. */
	static final int FIRST_SIZE = 240, LAST_SIZE = 1500, LAIR_SIZE = 3000;
	/** Lantai aman tidak perlu lebih luas dari ini, karena isinya hanya untuk istirahat. */
	private static final int SAFE_LIMIT = 800;
	/** Jarak antar pusat lantai. Harus kelipatan 16 dan lebih lebar dari sarang ditambah jarak pandang. */
	static final int SPREAD = 4096;
	private static final CaveMood LAIR_MOOD = new CaveMood(0x210C3A, 90, 420), SAFE_MOOD = new CaveMood(0x5F86B8, 60, 300);

	private HydraFloors() {}

	static int centerX(int floor) {
		return floor * SPREAD;
	}

	/** -1 = di luar semua lantai. */
	public static int floorAt(int x) {
		int floor = Math.floorDiv(x + SPREAD / 2, SPREAD);
		return floor < 0 || floor >= COUNT ? -1 : floor;
	}

	static HydraZone zone(int floor) {
		return HydraZone.values()[floor / 10];
	}

	/** Lantai kelima tiap zona: tidak ada monster. */
	public static boolean isSafe(int floor) {
		return floor % 10 == 4;
	}

	/** Lantai terakhir tiap zona, dan lantai tepat sebelum sarang: lubang turunnya dijaga bos kecil. */
	static boolean isGuarded(int floor) {
		return floor == LAIR - 1 || floor % 10 == 9 && floor != LAIR;
	}

	/** Lantai tempat pemain bisa mulai lagi: awal tiap zona, lantai aman, dan sarang. */
	static boolean isCheckpoint(int floor) {
		return floor % 10 == 0 || isSafe(floor) || floor == LAIR;
	}

	static int size(int floor) {
		int size = (int) (FIRST_SIZE * Math.pow((double) LAST_SIZE / FIRST_SIZE, depth(floor))); // pelan di atas, cepat di bawah
		return floor == LAIR ? LAIR_SIZE : isSafe(floor) ? Math.min(SAFE_LIMIT, size) : size;
	}

	/** Jarak antar pusat ruangan: makin dalam, ruangannya ikut membesar. */
	static double spacing(int floor) {
		return 60 + 70 * depth(floor);
	}

	/** 0 di lantai pertama, 1 di lantai 99. */
	static double depth(int floor) {
		return Math.min(1, floor / (COUNT - 2.0));
	}

	/** null = di luar semua lantai. */
	public static CaveMood mood(int x) {
		int floor = floorAt(x);
		return floor < 0 ? null : floor == LAIR ? LAIR_MOOD : isSafe(floor) ? SAFE_MOOD : zone(floor).mood;
	}

	/** Lantai ini punya bos yang bersarang di laut dalam. */
	public static boolean hasSea(int x) {
		int floor = floorAt(x);
		return floor >= 0 && isGuarded(floor) && HydraDen.isFlooded(zone(floor));
	}

	/** Angka acak dungeon ini, selalu sama untuk world yang sama. */
	static long seed(RandomState state) {
		return state.getOrCreateRandomFactory(Mineadd.id("hydra")).at(0, 0, 0).nextLong();
	}

	static HydraShape shape(ServerLevel level, int floor) {
		return HydraShape.of(seed(level.getChunkSource().randomState()), floor);
	}

	static BlockPos world(int floor, BlockPos local) {
		return local.offset(centerX(floor), 0, 0);
	}
}
