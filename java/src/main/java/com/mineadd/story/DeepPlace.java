package com.mineadd.story;

import com.mineadd.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Bentuk dungeon kedua, satu garis lurus ke arah +X: aula raksasa yang runtuh, jembatan di atas jurang, lorong tulang,
 * lalu pintu ke ruang gelap. Semuanya dihitung dari koordinat, jadi server dan client sepakat tanpa mengirim apa-apa.
 * Lantai yang diinjak ada di y = 0 terhadap ORIGIN.
 */
public final class DeepPlace {
	/** Jauh dari dungeon pertama, di dimensi yang sama. */
	public static final BlockPos ORIGIN = new BlockPos(2048, 128, 0);
	/** Batas tiap bagian di sumbu x. */
	public static final int EDGE = 172, BRIDGE_END = 250, GORGE_END = 262, QUIET = 268, RIBCAGE = 310, DOOR = 392, DARK = 396, LENGTH = 466;
	/** Setengah lebar jembatan, dan jalan tengah aula yang selalu rata. */
	public static final int BRIDGE = 4, ROAD = 8;
	/** Pemain yang jatuh sampai sedalam ini dikembalikan. */
	public static final int LOST = -24;
	static final int LOW = -52, HIGH = 88, SIDE = 62;
	private static final int ABYSS = -46;
	private static final int[] PILLARS = {28, 58, 88, 118, 148};
	private static final int RIBS = 13, RIB_FROM = 282, RIB_STEP = 6;
	/** Cakaran di dinding: x tengah, y tengah, sisi. */
	private static final int[][] CLAWS = {{276, 11, 1}, {290, 15, -1}, {318, 12, 1}, {334, 16, -1}, {352, 10, 1}, {368, 14, -1}, {380, 11, 1}};

	public enum Zone { HALL, GORGE, QUIET, DARK }

	private DeepPlace() {}

	/** null = bukan di dungeon kedua. */
	public static Zone zone(Vec3 pos) {
		double x = pos.x - ORIGIN.getX();
		return x < -40 || x > LENGTH + 40 ? null : x < EDGE ? Zone.HALL : x < GORGE_END ? Zone.GORGE : x < DARK ? Zone.QUIET : Zone.DARK;
	}

	public static Vec3 at(double x, double y, double z) {
		return Vec3.atLowerCornerOf(ORIGIN).add(x, y, z);
	}

	private static double hash(int x, int y, int z) {
		long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L ^ 0x5DEECE66DL;
		h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
		h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
		return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
	}

	private static double noise(int x, int y, int z, int scale) {
		int x0 = Math.floorDiv(x, scale), y0 = Math.floorDiv(y, scale), z0 = Math.floorDiv(z, scale);
		double fx = Mth.smoothstep((double) Math.floorMod(x, scale) / scale), fy = Mth.smoothstep((double) Math.floorMod(y, scale) / scale),
				fz = Mth.smoothstep((double) Math.floorMod(z, scale) / scale);
		return Mth.lerp3(fx, fy, fz, hash(x0, y0, z0), hash(x0 + 1, y0, z0), hash(x0, y0 + 1, z0), hash(x0 + 1, y0 + 1, z0),
				hash(x0, y0, z0 + 1), hash(x0 + 1, y0, z0 + 1), hash(x0, y0 + 1, z0 + 1), hash(x0 + 1, y0 + 1, z0 + 1));
	}

	/** Setengah lebar ruang, 0 atau kurang = batu. */
	private static double half(int x, int z) {
		double rough = (noise(x, 1, z > 0 ? 50 : -50, 13) - 0.5) * 9;
		if (x < 3 || x >= LENGTH - 6) {
			return 0;
		}
		if (x < GORGE_END) {
			double ends = Math.min(1, (x - 2) / 26.0);
			return 46 * Math.sqrt(1 - (1 - ends) * (1 - ends)) + rough;
		}
		if (x < QUIET) {
			return 7;
		}
		if (x < DOOR - 2) {
			return 23 + rough * 0.7;
		}
		if (x < DARK) {
			return 6;
		}
		double middle = (x - (DARK + LENGTH - 6) / 2.0) / ((LENGTH - 6 - DARK) / 2.0);
		return 32 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(middle), 4))) + 3;
	}

	private static double height(int x) {
		return x < GORGE_END ? 74 : x < QUIET ? 15 : x < DOOR - 2 ? 38 : x < DARK ? 17 : 34;
	}

	/** Langit-langit di atas lantai, 0 atau kurang = batu. */
	private static int top(int x, int z, double half) {
		double side = Math.abs(z) / Math.max(1, half);
		if (half <= 0 || side >= 1) {
			return -99;
		}
		boolean narrow = x >= GORGE_END && x < QUIET || x >= DOOR - 2 && x < DARK;
		double dome = narrow ? 1 : Math.sqrt(1 - side * side * 0.86);
		return (int) (height(x) * dome - (narrow ? 0 : noise(x, 9, z, 9) * 9 + noise(x, 10, z, 3) * 2));
	}

	/** Satu tiang batu (x, z). Ketinggian di luar bottom..top bukan urusan dungeon ini dan tidak disentuh. */
	static final class Column {
		private final int x, z, floor, top;
		private final double half;
		final int bottom, ceiling;

		Column(int x, int z) {
			this.x = x;
			this.z = z;
			half = half(x, z);
			top = top(x, z, half);
			floor = isGorge(x, z) ? ABYSS + (int) (noise(x, 11, z, 7) * 6) : ground(x, z);
			// Dinding yang kena cakar menjorok ke dalam batu, jadi batunya dibuat lebih tebal dari itu
			boolean near = false;
			for (int[] d : new int[][] {{5, 0}, {-5, 0}, {0, 5}, {0, -5}, {5, 5}, {5, -5}, {-5, 5}, {-5, -5}}) {
				near |= Math.abs(z + d[1]) < half(x + d[0], z + d[1]);
			}
			boolean open = top > 0;
			boolean cliff = x >= EDGE - 5 && x < GORGE_END + 6;
			bottom = open || near ? (cliff ? ABYSS - 3 : -6) : 1;
			// Atapnya menutup sisi tetangga yang lebih tinggi juga
			int high = top;
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				high = Math.max(high, top(x + d[0], z + d[1], half(x + d[0], z + d[1])));
			}
			if (x >= QUIET - 1 && x < DOOR && Math.abs(z) > half - 5) {
				high = (int) height(QUIET); // cakaran di dinding naik melewati langit-langit yang melandai di tepi
			}
			ceiling = open ? high + 4 : near ? (int) Math.max(height(x), Math.max(height(x - 5), height(x + 5))) + 4 : 0;
		}

		/** null = udara. */
		Block at(int y) {
			if (top > 0 && y >= floor && y < top) {
				return content(y);
			}
			if (claw(x, y, z, half)) {
				return null;
			}
			if (y == floor - 1 && top > 0) {
				return surface();
			}
			return wall(y);
		}

		private Block wall(int y) {
			double grain = noise(x, y, z, 5);
			if (x >= DARK - 1) {
				return ModBlocks.HOLLOW_STONE;
			}
			if (x >= QUIET) {
				// Batu di sekitar cakaran retak-retak
				return clawNear(x, y, z) || grain > 0.68 ? ModBlocks.HYDRA_CRACKED : grain > 0.36 ? ModBlocks.HYDRA_ROCK : ModBlocks.HOLLOW_STONE;
			}
			// Sisa bangunan tua masih menempel di gua: susunan bata di antara batu mentah
			if (noise(x, y, z, 17) > 0.6 && x < EDGE) {
				return grain > 0.6 ? ModBlocks.CRACKED_WARDEN_BRICKS : ModBlocks.WARDEN_BRICKS;
			}
			return grain > 0.66 ? ModBlocks.UMBRA_CRACKED : grain > 0.4 ? ModBlocks.UMBRA_ROCK : ModBlocks.HOLLOW_STONE;
		}

		private Block surface() {
			double patch = noise(x + 90, 3, z, 9), grain = hash(x, 5, z);
			if (x >= DARK - 1) {
				return ModBlocks.HOLLOW_STONE;
			}
			if (isGorge(x, z)) {
				return patch > 0.55 ? ModBlocks.HYDRA_GLOW : ModBlocks.HOLLOW_STONE;
			}
			if (x >= GORGE_END) {
				return clawFloor(x, z) > 0 ? ModBlocks.HYDRA_CRACKED : patch > 0.56 ? ModBlocks.BONE_DUST : grain < 0.04 ? ModBlocks.OLD_BONE : ModBlocks.HYDRA_FLOOR;
			}
			boolean road = Math.abs(z) <= ROAD - 2;
			if (road && patch < 0.7) {
				return Math.abs(z) == ROAD - 2 ? ModBlocks.CHISELED_WARDEN : grain < 0.12 ? ModBlocks.CRACKED_WARDEN_BRICKS : ModBlocks.WARDEN_TILES;
			}
			// Retakan yang menyala dari bawah, cahaya utama aula ini
			if (Math.abs(noise(x, 31, z, 15) - 0.5) < 0.017) {
				return ModBlocks.HYDRA_GLOW;
			}
			return patch > 0.55 ? ModBlocks.ASH_FLOOR : grain < 0.02 ? ModBlocks.OLD_BONE : ModBlocks.UMBRA_FLOOR;
		}

		/** Yang berdiri di dalam ruang. */
		private Block content(int y) {
			if (x < GORGE_END) {
				Block pillar = pillar(x, y, z);
				if (pillar != null) {
					return pillar;
				}
				if (x >= EDGE - 3 && x < BRIDGE_END + 4) {
					return bridge(x, y, z);
				}
				return y == floor && Math.abs(z) > ROAD && hash(x, 7, z) < 0.012 ? ModBlocks.UMBRA_SPIKE : null;
			}
			if (x >= DOOR && x < DOOR + 2) {
				return isGap(y, z) ? null : ModBlocks.BOSS_DOOR;
			}
			if (x >= QUIET && x < DOOR - 2) {
				return isBone(x, y, z) ? ModBlocks.OLD_BONE : null;
			}
			return null;
		}
	}

	/** Celah pintu yang tertinggal terbuka. */
	static boolean isGap(int y, int z) {
		return Math.abs(z) <= 1 && y < 5;
	}

	private static boolean isGorge(int x, int z) {
		return x >= EDGE + (int) ((noise(3, 13, z, 6) - 0.5) * 6) && x < BRIDGE_END + (int) (noise(4, 14, z, 6) * 4);
	}

	private static int ground(int x, int z) {
		if (x >= DARK - 1 || x >= GORGE_END && x < QUIET || x >= DOOR - 4) {
			return 0;
		}
		if (x >= GORGE_END) {
			int claw = clawFloor(x, z);
			// Di jalan tengah cakarnya hanya retakan, supaya yang lari tidak tersandung parit
			return claw > 0 && Math.abs(z) > 3 ? -claw : Math.abs(z) < 7 ? 0 : (int) (noise(x, 2, z, 8) * 3);
		}
		double off = Math.clamp((Math.abs(z) - ROAD) / 14.0, 0, 1);
		return (int) (off * noise(x, 2, z, 12) * 7);
	}

	private static Block pillar(int x, int y, int z) {
		for (int px : PILLARS) {
			for (int pz : new int[] {-24, 24}) {
				double d = Math.max(Math.abs(x - px), Math.abs(z - pz)), round = Math.hypot(x - px, z - pz);
				boolean whole = hash(px, 1, pz) > 0.45;
				double broken = whole ? 999 : 17 + hash(px, 2, pz) * 22 + (noise(x, 3, z, 3) - 0.5) * 9;
				if (y > broken || round > 7) {
					continue;
				}
				if (d <= 5 && y < 4) {
					return y == 3 || d == 5 ? ModBlocks.CHISELED_WARDEN : ModBlocks.WARDEN_BRICKS;
				}
				if (round <= 4.4) {
					return y % 16 == 9 && round > 3.4 && (x == px || z == pz) ? ModBlocks.WARDEN_RUNE : y % 16 < 2 ? ModBlocks.CHISELED_WARDEN
							: noise(x, y, z, 4) > 0.7 ? ModBlocks.CRACKED_WARDEN_BRICKS : ModBlocks.WARDEN_PILLAR;
				}
			}
		}
		return null;
	}

	/** Jalan batu sempit, dengan tumpuan yang menjulur ke jurang dan pagar yang sudah bolong-bolong. */
	private static Block bridge(int x, int y, int z) {
		int side = Math.abs(z);
		if (side > BRIDGE + 1) {
			return null;
		}
		if (y == -1 || y == -2 && side <= BRIDGE) {
			return side == BRIDGE + 1 ? ModBlocks.CHISELED_WARDEN : hash(x, 4, z) < 0.2 ? ModBlocks.CRACKED_WARDEN_BRICKS : ModBlocks.WARDEN_TILES;
		}
		int span = Math.floorMod(x - EDGE, 26);
		// Lengkungan di bawahnya
		if (y < -1 && side <= 3) {
			double arch = 13 - 11 * Math.sqrt(Math.max(0, 1 - Math.pow((span - 13) / 11.0, 2)));
			return y > -1 - arch - 1 || span <= 2 || span >= 24 ? noise(x, y, z, 4) > 0.6 ? ModBlocks.CRACKED_WARDEN_BRICKS : ModBlocks.WARDEN_BRICKS : null;
		}
		if (side == BRIDGE + 1 && y >= 0) {
			if (span == 0 && y < 3) {
				return y == 2 ? ModBlocks.WARDEN_RUNE : ModBlocks.WARDEN_PILLAR;
			}
			return y == 0 && noise(x, 6, z, 5) > 0.42 ? ModBlocks.WARDEN_BRICKS : null;
		}
		return null;
	}

	/** Rangka makhluk yang sangat besar: jalannya lewat di dalam tulang rusuknya, lalu di samping tengkoraknya. */
	private static boolean isBone(int x, int y, int z) {
		for (int i = 0; i < RIBS; i++) {
			double rib = RIB_FROM + i * RIB_STEP + y * 0.16, grow = 1 - Math.pow((i - 5) / 11.0, 2);
			if (Math.abs(x - rib) > 1.2) {
				continue;
			}
			double wide = 17.5 * grow, tall = 25 * grow, ring = Math.hypot(z / wide, (y - 1) / tall);
			boolean snapped = hash(i, z > 0 ? 1 : 2, 3) < 0.35 && y > 5 + hash(i, z > 0 ? 3 : 4, 3) * 14;
			if (Math.abs(ring - 1) * Math.min(wide, tall) < (y < 8 ? 1.5 : 1.15) && !snapped) {
				return true;
			}
		}
		// Tulang punggung di atasnya, tiap ruas dengan taju
		if (x >= RIB_FROM - 6 && x < RIB_FROM + RIBS * RIB_STEP + 8) {
			double grow = 1 - Math.pow(((x - RIB_FROM) / (double) RIB_STEP - 5) / 11.0, 2);
			double up = y - 1 - 25 * grow;
			boolean joint = Math.floorMod(x - RIB_FROM, RIB_STEP) < 4;
			if (joint && Math.hypot(z, up) < 2.6 || !joint && Math.hypot(z, up) < 1.6 || joint && Math.abs(z) < 1 && up > 0 && up < 5) {
				return true;
			}
		}
		return isSkull(x - 376, y, z + 13);
	}

	/** Tengkorak yang tergeletak menyamping, moncongnya ke arah pintu. */
	private static boolean isSkull(int x, int y, int z) {
		if (Math.abs(x) > 14 || y < 0 || y > 13 || Math.abs(z) > 8) {
			return false;
		}
		boolean brain = Math.pow((x + 5) / 8.0, 2) + Math.pow((y - 6) / 6.2, 2) + Math.pow(z / 7.0, 2) < 1;
		double narrow = 5.2 - Math.max(0, x) * 0.16;
		boolean snout = x > -2 && x < 13 && y >= 4 && y < 9.5 - x * 0.2 && Math.abs(z) < narrow;
		boolean jaw = x > -4 && x < 12 && y < 2 && Math.abs(z) < narrow && Math.abs(z) > narrow - 2.2;
		boolean tooth = x > 1 && x < 13 && y >= 2 && y < 4 && Math.abs(Math.abs(z) - narrow + 1) < 0.8 && Math.floorMod(x, 3) == 0;
		boolean eye = Math.pow((x + 1) / 2.6, 2) + Math.pow((y - 8) / 2.2, 2) < 1 && Math.abs(z) > 2.2;
		boolean hollow = Math.pow((x + 5) / 6.0, 2) + Math.pow((y - 6) / 4.4, 2) + Math.pow(z / 5.0, 2) < 1;
		return (brain || snout) && !eye && !hollow || jaw || tooth;
	}

	/** Tiga atau empat goresan sejajar yang memotong dinding sedalam beberapa blok. */
	private static boolean claw(int x, int y, int z, double half) {
		if (x < QUIET || x > DOOR - 4) {
			return false;
		}
		double deep = Math.abs(z) - half;
		return deep >= 0 && deep < 3.4 && clawDistance(x, y, z) < 0.9 - deep * 0.12;
	}

	private static boolean clawNear(int x, int y, int z) {
		return clawDistance(x, y, z) < 2.2;
	}

	private static double clawDistance(int x, int y, int z) {
		double best = 99;
		for (int[] c : CLAWS) {
			int dx = x - c[0], dy = y - c[1];
			if (z * c[2] < 0 || Math.abs(dy) > 9) {
				continue;
			}
			double across = dx + dy * 0.55;
			for (int i = -1; i <= 2; i++) {
				if (Math.abs(dy) < 9 - Math.abs(i) * 1.5) {
					best = Math.min(best, Math.abs(across - i * 4.2));
				}
			}
		}
		return best;
	}

	/** Goresan di lantai, sedalam satu blok; 0 = tidak ada. */
	private static int clawFloor(int x, int z) {
		for (int[] c : new int[][] {{304, 2}, {345, -3}, {362, 4}}) {
			double along = x - c[0], across = z - c[1] - along * 0.35;
			for (int i = -1; i <= 1; i++) {
				if (Math.abs(along) < 11 - Math.abs(i) * 3 && Math.abs(across - i * 4) < 0.9) {
					return 1;
				}
			}
		}
		return 0;
	}

	/** Bagian jembatan yang runtuh. */
	static boolean isBridge(int x, int y, int z) {
		return x >= EDGE + 4 && x < BRIDGE_END - 3 && y >= -16 && y < 4 && Math.abs(z) <= BRIDGE + 1;
	}

	static BlockState state(Block block) {
		return (block == null ? Blocks.AIR : block).defaultBlockState();
	}
}
