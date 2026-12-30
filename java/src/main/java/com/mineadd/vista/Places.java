package com.mineadd.vista;

import com.mineadd.registry.ModBlocks;
import com.mineadd.vista.Builds.Style;
import com.mineadd.vista.Sketch.Pen;
import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;

/** Desa awal, desa pertama, dan kerajaan pertama. Isinya dihitung saat pertama dibutuhkan dan dilepas lagi kalau memori sempit. */
public enum Places {
	HAMLET(Relief.HAMLET, 90, Places::hamlet), VILLAGE(Relief.VILLAGE, 90, Places::village), KINGDOM(Relief.KINGDOM, 235, Places::kingdom), HARBOR(new BlockPos(0, Relief.SEA, 330), 180, Places::harbor), CROSSING(new BlockPos(Relief.BRIDGE_X, Relief.BRIDGE_Y, 0), 80, Places::bridge);

	public final BlockPos center;
	/** Tidak ada bangunannya di luar jarak ini. */
	public final int reach;
	private final Supplier<Sketch> draw;
	private SoftReference<Sketch> drawn = new SoftReference<>(null);

	Places(BlockPos center, int reach, Supplier<Sketch> draw) {
		this.center = center;
		this.reach = reach;
		this.draw = draw;
	}

	public synchronized Sketch sketch() {
		Sketch s = drawn.get();
		if (s == null) {
			s = draw.get();
			drawn = new SoftReference<>(s);
		}
		return s;
	}

	/** Petak yang sudah terpakai, supaya bangunan tidak bertumpuk dan tidak menutup jalan. */
	private abstract static class Lots {
		private final List<int[]> taken = new ArrayList<>();
		final Sketch sketch;
		final Random random;
		final BlockPos middle;

		Lots(Sketch sketch, BlockPos middle, long seed) {
			this.sketch = sketch;
			this.middle = middle;
			random = new Random(seed);
		}

		/** Boleh dibangun di titik ini, dihitung dari tengah tempat. */
		abstract boolean isFree(int x, int z);

		abstract boolean isStreet(int x, int z);

		void take(int x0, int z0, int x1, int z1) {
			taken.add(new int[] {Math.min(x0, x1), Math.min(z0, z1), Math.max(x0, x1), Math.max(z0, z1)});
		}

		private boolean fits(int x0, int z0, int x1, int z1, int gap) {
			for (int[] t : taken) {
				if (x0 - gap <= t[2] && x1 + gap >= t[0] && z0 - gap <= t[3] && z1 + gap >= t[1]) {
					return false;
				}
			}
			for (int x = x0; x <= x1; x++) {
				for (int z = z0; z <= z1; z++) {
					if (!isFree(x, z) || isStreet(x, z)) {
						return false;
					}
				}
			}
			return true;
		}

		/** Pena untuk bangunan selebar w dan sedalam d di sekitar titik ini, mukanya menghadap jalan. null = tidak muat. */
		Pen claim(int x, int z, int w, int d, Direction front, int gap, int near) {
			// Tengah muka bangunan ada di (x, z)
			int px = -front.getStepX(), pz = -front.getStepZ(), sx = front.getStepZ() == 0 ? 0 : 1, sz = 1 - sx, half = w / 2;
			int x0 = Math.min(x - sx * half, x - sx * half + px * (d - 1)), x1 = Math.max(x + sx * half, x + sx * half + px * (d - 1));
			int z0 = Math.min(z - sz * half, z - sz * half + pz * (d - 1)), z1 = Math.max(z + sz * half, z + sz * half + pz * (d - 1));
			if (!fits(x0, z0, x1, z1, gap)) {
				return null;
			}
			boolean street = false;
			for (int i = 1; i <= near && !street; i++) {
				street = isStreet(x + front.getStepX() * i, z + front.getStepZ() * i);
			}
			if (!street) {
				return null;
			}
			take(x0, z0, x1, z1);
			return sketch.pen(middle.getX() + x, middle.getY() + 1, middle.getZ() + z, front).at(-half, 0, 0);
		}

		void houses(int tries, int radius, int gap, int near, int floors, double noble) {
			for (int i = 0; i < tries; i++) {
				int x = random.nextInt(radius * 2 + 1) - radius, z = random.nextInt(radius * 2 + 1) - radius;
				int w = 7 + 2 * random.nextInt(floors > 2 ? 3 : 2), d = 8 + random.nextInt(5);
				Pen p = claim(x, z, w, d, Direction.from2DDataValue(random.nextInt(4)), gap, near);
				if (p != null) {
					Style style = noble < 0 ? random.nextInt(4) == 0 ? Style.TILED : Style.THATCHED : random.nextDouble() < noble ? Style.NOBLE : Style.TILED;
					Builds.house(p, w, d, 1 + random.nextInt(floors) + (floors > 2 && random.nextInt(3) > 0 ? 1 : 0), style, random);
				}
			}
		}
	}

	private static Lots small(Sketch s, BlockPos place, int radius, long seed) {
		return new Lots(s, place, seed) {
			@Override
			boolean isFree(int x, int z) {
				return Math.hypot(x, z) < radius;
			}

			@Override
			boolean isStreet(int x, int z) {
				return Town.isVillageStreet(place, place.getX() + x, place.getZ() + z);
			}
		};
	}

	/** Desa kecil di tepi hutan tempat cerita dimulai. Tengah lapangannya api unggun. */
	private static Sketch hamlet() {
		Sketch s = new Sketch();
		Lots lots = small(s, Relief.HAMLET, 56, 7);
		int x0 = Relief.HAMLET.getX(), y = Relief.HAMLET.getY() + 1, z0 = Relief.HAMLET.getZ();
		Pen p = s.pen(x0, y, z0, Direction.NORTH);
		p.set(0, 0, 0, Blocks.CAMPFIRE);
		for (int i = 0; i < 6; i++) {
			// Bangku batang kayu di sisi barat, tempat pemain muncul
			double a = Math.PI * (0.72 + i * 0.112);
			p.set((int) Math.round(Math.cos(a) * 4.4), 0, (int) Math.round(Math.sin(a) * 4.4), Blocks.STRIPPED_OAK_LOG);
		}
		well(lots, s, -9, -9);
		stall(lots, s, 8, -13, Direction.SOUTH, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.GREEN));
		stall(lots, s, -13, 9, Direction.EAST, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED));
		lots.take(-26, 22, -8, 42);
		Builds.church(s.pen(x0 - 17, y, z0 + 24, Direction.NORTH), 5, 14, 9, 17, Style.TILED);
		barnAt(lots, s, 24, -40);
		lots.houses(4000, 52, 2, 6, 2, -1);
		Builds.arch(s.pen(x0 + 56, y, z0, Direction.EAST));
		Builds.arch(s.pen(x0 - 56, y, z0, Direction.WEST));
		lamps(lots, s, 14);
		return s;
	}

	/** Desa pertama: lebih besar, dengan kincir, gereja, dan pohon ek tua di lapangan. */
	private static Sketch village() {
		Sketch s = new Sketch();
		Lots lots = small(s, Relief.VILLAGE, 66, 21);
		int x0 = Relief.VILLAGE.getX(), y = Relief.VILLAGE.getY() + 1, z0 = Relief.VILLAGE.getZ();
		Builds.greatOak(s.pen(x0, y, z0, Direction.NORTH));
		for (int[] mill : new int[][] {{-42, -36}, {34, 48}}) {
			lots.take(mill[0] - 13, mill[1] - 13, mill[0] + 13, mill[1] + 13);
			Builds.windmill(s.pen(x0 + mill[0], y, z0 + mill[1], mill[1] < 0 ? Direction.SOUTH : Direction.WEST));
		}
		lots.take(10, -46, 30, -10);
		Builds.church(s.pen(x0 + 19, y, z0 - 13, Direction.SOUTH), 6, 20, 11, 22, Style.NOBLE);
		well(lots, s, -8, 9);
		stall(lots, s, 9, 9, Direction.NORTH, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED));
		stall(lots, s, -13, -8, Direction.EAST, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BLUE));
		stall(lots, s, -2, -15, Direction.SOUTH, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.YELLOW));
		barnAt(lots, s, -50, 26);
		lots.houses(9000, 64, 1, 5, 2, 0.12);
		Builds.arch(s.pen(x0 + 60, y, z0 + (int) Math.round(Relief.road(x0 + 60) - z0), Direction.EAST));
		Builds.arch(s.pen(x0 - 60, y, z0, Direction.WEST));
		lamps(lots, s, 12);
		return s;
	}

	private static void well(Lots lots, Sketch s, int x, int z) {
		lots.take(x - 2, z - 2, x + 2, z + 2);
		Builds.well(s.pen(lots.middle.getX() + x, lots.middle.getY() + 1, lots.middle.getZ() + z, Direction.NORTH));
	}

	private static void stall(Lots lots, Sketch s, int x, int z, Direction front, Block color) {
		lots.take(x - 5, z - 5, x + 5, z + 5);
		Builds.stall(s.pen(lots.middle.getX() + x, lots.middle.getY() + 1, lots.middle.getZ() + z, front), color, lots.random);
	}

	private static void barnAt(Lots lots, Sketch s, int x, int z) {
		lots.take(x - 1, z - 1, x + 11, z + 14);
		Builds.barn(s.pen(lots.middle.getX() + x, lots.middle.getY() + 1, lots.middle.getZ() + z, Direction.NORTH));
	}

	/** Lentera di tepi jalan utama, bergantian kiri dan kanan. */
	private static void lamps(Lots lots, Sketch s, int step) {
		for (int x = -48; x <= 48; x += step) {
			int side = Math.floorDiv(x, step) % 2 == 0 ? 1 : -1;
			for (int z = 0; z < 12; z++) {
				int wx = lots.middle.getX() + x, wz = lots.middle.getZ() + side * z;
				if (!Town.isVillageStreet(lots.middle, wx, wz)) {
					if (s.get(wx, lots.middle.getY() + 1, wz) == null) {
						s.pen(wx, lots.middle.getY() + 1, wz, Direction.NORTH).lamp(0, 0, 0);
					}
					break;
				}
			}
		}
	}

	private static Sketch kingdom() {
		Sketch s = new Sketch();
		int base = Relief.TIER_Y[2] + 1, upper = Relief.TIER_Y[1] + 1, crown = Relief.TIER_Y[0] + 1;
		Pen low = s.pen(0, base, 0, Direction.WEST), mid = s.pen(0, upper, 0, Direction.WEST), top = s.pen(0, crown, 0, Direction.WEST);
		// Dinding penahan tiap undakan, lalu tembok kota
		Builds.ringWall(s.pen(0, 0, 0, Direction.WEST), Relief.TIER[0] - 1.5, 2, base + 14, crown - upper + 1, ModBlocks.PALE_BRICKS);
		Builds.ringWall(s.pen(0, 0, 0, Direction.WEST), Relief.TIER[1] - 1.5, 2, base, upper - base + 1, ModBlocks.PALE_BRICKS);
		Builds.ringWall(s.pen(0, 0, 0, Direction.WEST), Relief.TIER[2] - 4, 5, base, 15, ModBlocks.PALE_BRICKS);
		for (int i = 0; i < 24; i++) {
			// Tidak ada menara di empat gerbang
			if (i % 6 != 0) {
				double a = Math.PI * i / 12, r = Relief.TIER[2] - 1;
				Builds.tower(low, (int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r), i % 3 == 0 ? 6 : 5, i % 3 == 0 ? 27 : 22, i % 3 == 0 ? 17 : 0, ModBlocks.SLATE_TILES, ModBlocks.PALE_BRICKS);
			}
		}
		for (int i = 0; i < 12; i++) {
			double a = Math.PI * (i + 0.5) / 6;
			Builds.tower(mid.at(0, base - upper, 0), (int) Math.round(Math.cos(a) * Relief.TIER[1]), (int) Math.round(Math.sin(a) * Relief.TIER[1]), 4, 24, 12, ModBlocks.SLATE_TILES, ModBlocks.PALE_BRICKS);
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (side != Direction.NORTH) {
				boolean main = side == Direction.WEST;
				Builds.gatehouse(s.pen(side.getStepX() * (Relief.TIER[2] + 4), base, side.getStepZ() * (Relief.TIER[2] + 4), side), main ? 4 : 3, main ? 9 : 7, 11, main ? 7 : 5, main ? 36 : 28, ModBlocks.SLATE_TILES);
			}
		}
		flight(low, Relief.TIER[1], upper - base, 5);
		flight(mid, Relief.TIER[0], crown - upper, 4);
		town(s, base, upper);
		castle(top);
		return s;
	}

	/** Tangga lebar ke undakan berikutnya, menembus dinding penahannya di sisi barat. */
	private static void flight(Pen p, int radius, int rise, int half) {
		for (int i = 0; i <= rise + 3; i++) {
			int z = -radius - rise - 1 + i, y = Math.min(i, rise);
			for (int x = -half - 1; x <= half + 1; x++) {
				boolean rail = Math.abs(x) > half;
				p.box(x, 0, z, x, Math.max(0, y - 1), z, ModBlocks.PALE_BRICKS);
				p.clear(x, y, z, x, y + 7, z);
				if (rail) {
					p.box(x, y, z, x, y + 1, z, ModBlocks.PALE_BRICKS);
					p.slab(x, y + 2, z, ModBlocks.PALE_BRICKS_SLAB, false);
				} else if (i < rise) {
					p.stair(x, y, z, ModBlocks.PALE_BRICKS_STAIRS, Direction.SOUTH, false);
				} else {
					p.set(x, rise - 1, z, ModBlocks.PAVING);
				}
			}
		}
		for (int x : new int[] {-half - 3, half + 3}) {
			Builds.tower(p, x, -radius - 1, 3, rise + 10, 9, ModBlocks.SLATE_TILES, ModBlocks.PALE_BRICKS);
		}
	}

	private static void town(Sketch s, int base, int upper) {
		Lots lots = ring(s, base, Relief.TIER[1] + 6, Relief.TIER[2] - 8, 31);
		// Tangga dan alun-alun
		lots.take(-140, -10, -116, 10);
		Pen fountain = s.pen(-142, base, 0, Direction.WEST);
		fountain(fountain);
		for (int i = 0; i < 6; i++) {
			double a = Math.PI * (i + 0.5) / 3;
			Builds.stall(s.pen(-142 + (int) Math.round(Math.cos(a) * 12), base, (int) Math.round(Math.sin(a) * 12), Direction.fromYRot(Math.toDegrees(a) + 90)), new Block[] {Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BLUE), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.YELLOW)}[i % 3], lots.random);
		}
		lots.take(-118, 100, -84, 126);
		Builds.church(s.pen(-116, base, 112, Direction.WEST), 7, 26, 15, 34, Style.NOBLE);
		lots.take(80, -124, 116, -98);
		Builds.church(s.pen(82, base, -110, Direction.WEST), 7, 26, 15, 30, Style.NOBLE);
		lots.houses(60000, 186, 1, 4, 3, 0.12);
		lots.houses(30000, 186, 1, 12, 3, 0.12);
		trees(lots, 260);
		Lots high = ring(s, upper, Relief.TIER[0] + 5, Relief.TIER[1] - 5, 32);
		high.take(-80, -9, -60, 9);
		high.houses(40000, 112, 1, 5, 3, 0.7);
		trees(high, 120);
	}

	private static Lots ring(Sketch s, int base, int from, int to, long seed) {
		return new Lots(s, new BlockPos(0, base - 1, 0), seed) {
			@Override
			boolean isFree(int x, int z) {
				double d = Math.hypot(x, z);
				return d > from && d < to;
			}

			@Override
			boolean isStreet(int x, int z) {
				return Town.isStreet(x, z);
			}
		};
	}

	private static void trees(Lots lots, int count) {
		for (int i = 0; i < count * 20 && count > 0; i++) {
			int x = lots.random.nextInt(380) - 190, z = lots.random.nextInt(380) - 190;
			if (lots.fits(x - 2, z - 2, x + 2, z + 2, 0)) {
				lots.take(x - 1, z - 1, x + 1, z + 1);
				Builds.sapling(lots.sketch.pen(x, lots.middle.getY() + 1, z, Direction.NORTH), lots.random);
				count--;
			}
		}
	}

	private static void fountain(Pen p) {
		p.disc(0, -1, 0, 5.3, -1, ModBlocks.PALE_BRICKS);
		p.disc(0, 0, 0, 5.3, 4.2, ModBlocks.PALE_TRIM);
		p.disc(0, 0, 0, 4.2, -1, Blocks.WATER);
		p.box(0, 0, 0, 0, 4, 0, ModBlocks.PALE_BRICKS);
		p.disc(0, 3, 0, 2.3, 0.5, ModBlocks.PALE_BRICKS_SLAB);
		p.set(0, 5, 0, Blocks.GOLD_BLOCK);
	}

	/** Istana di puncak bukit. Muka di -z. */
	private static void castle(Pen p) {
		Block wall = ModBlocks.PALE_BRICKS, roof = ModBlocks.SLATE_TILES;
		// Benteng utama
		Pen keep = p.at(0, 0, -10);
		p.disc(0, -1, 0, 58, -1, ModBlocks.PAVING);
		Builds.hall(keep, 13, 42, 30, roof, ModBlocks.SLATE_TILES_STAIRS, true);
		for (int side : new int[] {-1, 1}) {
			Builds.tower(keep, side * 15, 0, 5, 50, 24, roof, wall);
			Builds.tower(keep, side * 16, 40, 5, 44, 20, roof, wall);
			// Sayap kiri dan kanan
			Pen wing = keep.at(side * 14, 0, 14);
			wing(wing, side, 22, 14, 15, roof);
			Builds.tower(keep, side * 37, 14, 4, 27, 15, roof, wall);
			Builds.tower(keep, side * 37, 28, 4, 33, 17, roof, wall);
			for (int x : new int[] {5, 9}) {
				for (int drop = 0; drop < 4; drop++) {
					keep.set(side * x, 21 - drop, -1, drop == 3 ? ModBlocks.ROYAL_BANNER_TAIL : ModBlocks.ROYAL_BANNER);
				}
			}
		}
		// Menara raja
		Pen king = p.at(0, 0, 30);
		Builds.tower(king, 0, 0, 9, 78, 0, roof, wall);
		for (int i = 0; i < 4; i++) {
			double a = Math.PI / 4 + Math.PI / 2 * i;
			int tx = (int) Math.round(Math.cos(a) * 9), tz = (int) Math.round(Math.sin(a) * 9);
			Pen turret = king.at(tx, 58, tz);
			for (int y = -6; y < 0; y++) {
				turret.disc(0, y, 0, 3.4 * (y + 7) / 7, -1, wall);
			}
			Builds.tower(turret.at(0, 6, 0), 0, 0, 2.4, 24, 14, roof, wall);
		}
		for (int y = 79; y < 90; y++) {
			king.disc(0, y, 0, 6.3, 4.6, y == 88 ? ModBlocks.PALE_TRIM : wall);
		}
		for (int y = 81; y < 87; y++) {
			for (int side : new int[] {-1, 1}) {
				king.set(side * 6, y, 0, ModBlocks.LATTICE_WINDOW);
				king.set(0, y, side * 6, ModBlocks.LATTICE_WINDOW);
			}
		}
		Builds.cone(king, 0, 90, 0, 8.4, 40, roof);
		Builds.flag(king, 0, 132, 0, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BLUE));
		// Halaman depan
		fountain(p.at(0, 0, -34));
		for (int side : new int[] {-1, 1}) {
			for (int z = -46; z <= -18; z += 7) {
				p.lamp(side * 7, 0, z);
			}
			for (int[] tree : new int[][] {{20, -30}, {28, -22}, {16, -40}, {36, -12}}) {
				Pen bed = p.at(side * tree[0], 0, tree[1]);
				bed.disc(0, -1, 0, 3.3, -1, Blocks.GRASS_BLOCK);
				Builds.sapling(bed, new Random(tree[0]));
			}
		}
		// Tembok istana di tepi puncak
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * (i + 0.5) / 4;
			Builds.tower(p.at(0, -8, 0), (int) Math.round(Math.cos(a) * 60), (int) Math.round(Math.sin(a) * 60), 5, 31, 16, roof, wall);
		}
	}

	/** Sayap istana: balok berjendela dengan atap memanjang ke samping. */
	private static void wing(Pen p, int side, int length, int depth, int h, Block roof) {
		for (int i = 0; i < length; i++) {
			int x = side * i;
			p.box(x, -6, 0, x, h - 1, 0, ModBlocks.PALE_BRICKS);
			p.box(x, -6, depth, x, h - 1, depth, ModBlocks.PALE_BRICKS);
			p.box(x, 0, 1, x, h - 1, depth - 1, Blocks.STONE);
			p.set(x, h - 1, 0, ModBlocks.PALE_TRIM);
			p.set(x, h - 1, depth, ModBlocks.PALE_TRIM);
			if (i % 4 == 2) {
				for (int z : new int[] {0, depth}) {
					p.box(x, 3, z, x, 5, z, ModBlocks.LATTICE_WINDOW);
					p.box(x, 9, z, x, 12, z, ModBlocks.LATTICE_WINDOW);
				}
			}
			int half = depth / 2;
			for (int k = 0; k <= half + 1; k++) {
				int y = h - 1 + k;
				p.stair(x, y, k - 1, ModBlocks.SLATE_TILES_STAIRS, Direction.SOUTH, false);
				p.stair(x, y, depth + 1 - k, ModBlocks.SLATE_TILES_STAIRS, Direction.NORTH, false);
				if (k > 0 && k <= half) {
					p.set(x, y, k, roof);
					p.set(x, y, depth - k, roof);
				}
			}
			p.set(x, h + half, half, roof);
			p.slab(x, h + half + 1, half, ModBlocks.SLATE_TILES_SLAB, false);
			if (i == length - 1) {
				for (int z = 1; z < depth; z++) {
					p.box(x, -6, z, x, h - 2 + Math.min(z, depth - z), z, ModBlocks.PALE_BRICKS);
				}
			}
		}
	}

	private static Sketch harbor() {
		Sketch s = new Sketch();
		int y = Relief.SEA;
		for (int x : new int[] {-46, 0, 48}) {
			int shore = 200;
			while (Relief.height(x, shore) >= y - 1) {
				shore++;
			}
			Builds.pier(s.pen(x, y, shore - 4, Direction.SOUTH), 44);
			Builds.ship(s.pen(x + 11, y, shore + 30, Direction.SOUTH), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE));
		}
		Builds.ship(s.pen(-120, y, 420, Direction.WEST), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE));
		Builds.ship(s.pen(90, y, 455, Direction.EAST), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.LIGHT_BLUE));
		int shore = 215;
		while (Relief.height(120, shore) >= y + 1) {
			shore++;
		}
		Builds.lighthouse(s.pen(120, y + 1, shore, Direction.WEST));
		return s;
	}

	/** Jembatan batu berlengkung dengan lentera di pagarnya. */
	private static Sketch bridge() {
		Sketch s = new Sketch();
		int middle = Relief.BRIDGE_X, y = Relief.BRIDGE_Y;
		for (int x = middle - 58; x <= middle + 58; x++) {
			int lane = (int) Math.round(Relief.road(x)), from = x - middle;
			if (Relief.height(x, lane) >= y) {
				continue;
			}
			// Bentang selebar 16 blok; kakinya setebal 3
			int along = Math.floorMod(from + 8, 16) - 8;
			double open = Math.abs(along) >= 7 ? -1 : Math.sqrt(1 - along * along / 49.0) * 5;
			for (int side = -4; side <= 4; side++) {
				int z = lane + side;
				for (int h = Relief.height(x, z) - 2; h < y; h++) {
					if (open < 0 || h > y - 7 + open) {
						s.set(x, h, z, (h < y - 4 && Relief.hash(x, z, h) < 0.3 ? ModBlocks.MOSSY_PALE_BRICKS : ModBlocks.PALE_BRICKS).defaultBlockState());
					}
				}
				s.set(x, y, z, (Math.abs(side) < 4 ? ModBlocks.PAVING : ModBlocks.PALE_TRIM).defaultBlockState());
				if (Math.abs(side) == 4) {
					s.set(x, y + 1, z, along == -8 ? ModBlocks.PALE_BRICKS.defaultBlockState() : Sketch.slab(ModBlocks.PALE_BRICKS_SLAB, false));
					if (along == -8) {
						s.set(x, y + 2, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
					}
				}
			}
		}
		return s;
	}
}
