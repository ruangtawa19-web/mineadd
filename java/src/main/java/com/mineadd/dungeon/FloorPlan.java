package com.mineadd.dungeon;

import com.mineadd.block.FacingBlock;
import com.mineadd.block.SpikeBlock;
import com.mineadd.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Denah satu lantai, dihitung sekali dari angka acaknya, tanpa menyentuh world. Lantai dibagi 16x16 sel berukuran 8 blok:
 * ruangan ditaruh acak, lalu semua sel disambung menjadi labirin tanpa bagian terputus, sebagian jalan buntu dibuang,
 * dan sedikit jalan tembus ditambahkan. Koordinat di sini lokal: y = 0 adalah tempat kaki berpijak di lantai ini.
 */
final class FloorPlan {
	static final int CELLS = 16, CELL = 8, SIZE = CELLS * CELL;
	/** Lapisan paling bawah milik lantai ini. */
	static final int BOTTOM = -2;
	private static final int LOW = BOTTOM - 1;
	private static final int CORRIDOR_HEIGHT = 6, STAIR_HEIGHT = 6;
	/** Tinggi lentera penunjuk jalan. */
	private static final int LANTERN_Y = 5;

	/** Tangga turun: mulai di tepi sel (x, z), turun sejauh drop ke arah dir. */
	record Stair(int x, int z, Direction dir, int drop) {
		int cells() {
			return drop / CELL;
		}

		int landingX() {
			return x + dir.getStepX() * (cells() + 1);
		}

		int landingZ() {
			return z + dir.getStepZ() * (cells() + 1);
		}
	}

	/** Ruangan persegi dalam satuan sel. */
	record Room(int x, int z, int w, int d) {
		boolean has(int cx, int cz) {
			return cx >= x && cx < x + w && cz >= z && cz < z + d;
		}

		boolean overlaps(Room o) {
			return x < o.x + o.w && o.x < x + w && z < o.z + o.d && o.z < z + d;
		}

		/** Titik tengah dalam blok. */
		BlockPos center() {
			return new BlockPos(x * CELL + w * CELL / 2, 0, z * CELL + d * CELL / 2);
		}
	}

	final FloorTheme theme;
	/** Jarak ke lantai di atasnya, sekaligus tinggi lapisan milik lantai ini. */
	final int height;
	/** null di lantai terakhir, yang berakhir di pintu aula. */
	final Stair exit;
	final BlockPos start;
	final List<Room> nests = new ArrayList<>();
	final List<BlockPos> chests = new ArrayList<>();
	/** Sel yang dilewati jalan utama, dari tangga masuk ke tangga turun. */
	final List<Integer> route;

	private final long seed;
	private final Random random;
	private final BitSet open;
	private final Map<Integer, BlockState> props = new HashMap<>();
	private final List<Room> rooms = new ArrayList<>();
	private final boolean[] blocked = new boolean[CELLS * CELLS];
	private final boolean[] used = new boolean[CELLS * CELLS];
	/** east[c]: sel c tersambung ke timurnya; south[c]: ke selatannya. */
	private final boolean[] east = new boolean[CELLS * CELLS], south = new boolean[CELLS * CELLS];

	/**
	 * @param entry tangga dari lantai atas, null di lantai pertama
	 * @param nextDrop tinggi lantai di bawahnya, 0 di lantai terakhir
	 * @param nextIsSafe lantai di bawahnya padang kristal: tangganya harus menyusuri tepi supaya tidak memotong gua besar
	 */
	static FloorPlan create(long seed, FloorTheme theme, Stair entry, int height, int nextDrop, boolean nextIsSafe, boolean nextIsLast) {
		for (int i = 0; i < 200; i++) {
			FloorPlan plan = new FloorPlan(seed + i * 7919L, theme, entry, height, nextDrop, nextIsSafe, nextIsLast);
			if (!plan.route.isEmpty()) {
				plan.furnish(entry);
				return plan;
			}
		}
		throw new IllegalStateException("denah lantai tidak ketemu untuk angka acak " + seed);
	}

	private FloorPlan(long seed, FloorTheme theme, Stair entry, int height, int nextDrop, boolean nextIsSafe, boolean nextIsLast) {
		this.seed = seed;
		this.theme = theme;
		this.height = height;
		random = new Random(seed);
		open = new BitSet(SIZE * SIZE * height);
		int startX = entry == null ? 2 : entry.landingX(), startZ = entry == null ? 3 + random.nextInt(10) : entry.landingZ();
		if (entry != null) {
			block(entry);
		}
		Direction in = entry == null ? Direction.EAST : entry.dir;
		Room first = lobby(startX, startZ, in);
		start = new BlockPos(startX * CELL + CELL / 2, 0, startZ * CELL + CELL / 2);
		exit = nextDrop == 0 ? null : chooseExit(startX, startZ, first, nextDrop, nextIsSafe, nextIsLast);
		if (nextDrop != 0 && exit == null) {
			route = List.of();
			return;
		}
		int endX = exit == null ? CELLS - 1 : exit.x, endZ = exit == null ? CELLS / 2 : exit.z;
		if (exit != null) {
			block(exit);
		}
		if (theme == FloorTheme.CRYSTAL) {
			route = List.of(cell(startX, startZ), cell(endX, endZ));
			cavern(startX, startZ, endX, endZ);
		} else {
			rooms.add(first);
			rooms.add(lobby(endX, endZ, exit == null ? Direction.WEST : exit.dir.getOpposite()));
			placeRooms();
			connect();
			prune(cell(startX, startZ), cell(endX, endZ));
			route = findRoute(cell(startX, startZ), cell(endX, endZ));
			if (route.isEmpty()) {
				return;
			}
			carveMaze();
		}
		if (entry != null) {
			carveStair(entry, height);
		}
		if (exit != null) {
			carveStair(exit, 0);
		} else {
			carve(SIZE - 4, SIZE - 1, endZ * CELL + 1, endZ * CELL + 6, 5, false, true);
		}
	}

	private static int cell(int x, int z) {
		return z * CELLS + x;
	}

	private static boolean inside(int x, int z) {
		return x >= 0 && x < CELLS && z >= 0 && z < CELLS;
	}

	private void block(Stair stair) {
		for (int i = 1; i <= stair.cells(); i++) {
			int x = stair.x + stair.dir.getStepX() * i, z = stair.z + stair.dir.getStepZ() * i;
			blocked[cell(x, z)] = true;
		}
	}

	/** Ruangan 3x2 sel di ujung tangga, menjauhi tangganya. */
	private static Room lobby(int x, int z, Direction away) {
		int x2 = x + away.getStepX(), z2 = z + away.getStepZ();
		int side = away.getAxis() == Direction.Axis.X ? 0 : 1;
		int fromX = Math.max(0, Math.min(x, x2) - side), toX = Math.min(CELLS - 1, Math.max(x, x2) + side);
		int fromZ = Math.max(0, Math.min(z, z2) - (1 - side)), toZ = Math.min(CELLS - 1, Math.max(z, z2) + 1 - side);
		return new Room(fromX, fromZ, toX - fromX + 1, toZ - fromZ + 1);
	}

	private Stair chooseExit(int startX, int startZ, Room first, int drop, boolean nextIsSafe, boolean nextIsLast) {
		boolean safe = theme == FloorTheme.CRYSTAL;
		for (int i = 0; i < 400; i++) {
			Direction dir = nextIsSafe ? Direction.EAST : safe ? (random.nextBoolean() ? Direction.EAST : Direction.WEST)
					: Direction.from2DDataValue(random.nextInt(4));
			Stair s = new Stair(random.nextInt(CELLS), nextIsSafe ? 0 : safe ? CELLS - 1 : random.nextInt(CELLS), dir, drop);
			if (!inside(s.landingX(), s.landingZ()) || nextIsSafe && s.landingX() > CELLS - 2
					|| Math.abs(s.x - startX) + Math.abs(s.z - startZ) < (nextIsSafe ? 9 : 13)
					|| nextIsLast && Math.abs(CELLS - 1 - s.landingX()) + Math.abs(CELLS / 2 - s.landingZ()) < 12) {
				continue;
			}
			Room hall = lobby(s.x, s.z, dir.getOpposite());
			boolean free = !hall.overlaps(first);
			for (int c = 0; c < blocked.length; c++) {
				free &= !blocked[c] || !hall.has(c % CELLS, c / CELLS);
			}
			for (int step = 1; step <= s.cells(); step++) {
				int x = s.x + dir.getStepX() * step, z = s.z + dir.getStepZ() * step;
				free &= !first.has(x, z) && !blocked[cell(x, z)];
			}
			if (free) {
				return s;
			}
		}
		return null;
	}

	private void placeRooms() {
		for (int i = 0; i < 300 && rooms.size() < theme.rooms + 2; i++) {
			int w = 2 + random.nextInt(theme.roomSize - 1), d = 2 + random.nextInt(theme.roomSize - 1);
			Room room = new Room(random.nextInt(CELLS - w + 1), random.nextInt(CELLS - d + 1), w, d);
			boolean free = rooms.stream().noneMatch(room::overlaps);
			for (int c = 0; c < blocked.length && free; c++) {
				free = !blocked[c] || !room.has(c % CELLS, c / CELLS);
			}
			if (free) {
				rooms.add(room);
			}
		}
	}

	/** Pohon rentang acak (Kruskal): tiap sel tersambung tepat satu jalan, lalu sebagian dinding dibuka lagi supaya ada jalan memutar. */
	private void connect() {
		int[] group = new int[CELLS * CELLS];
		for (int i = 0; i < group.length; i++) {
			group[i] = i;
			used[i] = !blocked[i];
		}
		List<int[]> walls = new ArrayList<>();
		for (int c = 0; c < group.length; c++) {
			for (int next : new int[] {c % CELLS < CELLS - 1 ? c + 1 : -1, c / CELLS < CELLS - 1 ? c + CELLS : -1}) {
				if (next < 0 || blocked[c] || blocked[next]) {
					continue;
				}
				if (sameRoom(c, next)) {
					link(c, next);
					group[root(group, c)] = root(group, next);
				} else {
					walls.add(new int[] {c, next});
				}
			}
		}
		Collections.shuffle(walls, random);
		for (int[] w : walls) {
			int a = root(group, w[0]), b = root(group, w[1]);
			if (a != b) {
				group[a] = b;
				link(w[0], w[1]);
			} else if (random.nextInt(100) < 6) {
				link(w[0], w[1]);
			}
		}
	}

	private static int root(int[] group, int i) {
		while (group[i] != i) {
			i = group[i] = group[group[i]];
		}
		return i;
	}

	private boolean sameRoom(int a, int b) {
		return rooms.stream().anyMatch(r -> r.has(a % CELLS, a / CELLS) && r.has(b % CELLS, b / CELLS));
	}

	private boolean inRoom(int c) {
		return rooms.stream().anyMatch(r -> r.has(c % CELLS, c / CELLS));
	}

	private void link(int a, int b) {
		(b == a + 1 ? east : south)[a] = true;
	}

	private List<Integer> neighbors(int c) {
		List<Integer> out = new ArrayList<>(4);
		if (east[c]) {
			out.add(c + 1);
		}
		if (south[c]) {
			out.add(c + CELLS);
		}
		if (c % CELLS > 0 && east[c - 1]) {
			out.add(c - 1);
		}
		if (c >= CELLS && south[c - CELLS]) {
			out.add(c - CELLS);
		}
		return out;
	}

	private void remove(int c) {
		used[c] = east[c] = south[c] = false;
		if (c % CELLS > 0) {
			east[c - 1] = false;
		}
		if (c >= CELLS) {
			south[c - CELLS] = false;
		}
	}

	/** Buang pulau yang tidak terjangkau dan sebagian besar jalan buntu. */
	private void prune(int from, int to) {
		int[] before = search(from);
		for (int c = 0; c < used.length; c++) {
			if (before[c] < 0) {
				remove(c);
			}
		}
		for (int pass = 0; pass < 3; pass++) {
			for (int c = 0; c < used.length; c++) {
				if (used[c] && c != to && !inRoom(c) && neighbors(c).size() == 1 && random.nextInt(100) < 65) {
					remove(c);
				}
			}
		}
	}

	/** @return sel sebelumnya di jalan terpendek dari "from", -1 = tidak terjangkau */
	private int[] search(int from) {
		int[] before = new int[used.length];
		Arrays.fill(before, -1);
		before[from] = from;
		ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(from));
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int next : neighbors(c)) {
				if (before[next] < 0) {
					before[next] = c;
					queue.add(next);
				}
			}
		}
		return before;
	}

	private List<Integer> findRoute(int from, int to) {
		int[] before = search(from);
		if (before[to] < 0) {
			return List.of();
		}
		List<Integer> out = new ArrayList<>(List.of(to));
		while (out.getLast() != from) {
			out.add(before[out.getLast()]);
		}
		Collections.reverse(out);
		return out;
	}

	private void carveMaze() {
		for (Room r : rooms) {
			carve(r.x * CELL + 1, (r.x + r.w) * CELL - 2, r.z * CELL + 1, (r.z + r.d) * CELL - 2, theme.roomHeight, true, true);
		}
		for (int c = 0; c < used.length; c++) {
			int x = c % CELLS * CELL, z = c / CELLS * CELL;
			if (!used[c]) {
				continue;
			}
			if (!inRoom(c)) {
				carve(x + 1, x + 6, z + 1, z + 6, CORRIDOR_HEIGHT, true, true);
			}
			if (east[c] && !sameRoom(c, c + 1)) {
				carve(x + 3, x + 12, z + 1, z + 6, CORRIDOR_HEIGHT, false, true);
			}
			if (south[c] && !sameRoom(c, c + CELLS)) {
				carve(x + 1, x + 6, z + 3, z + 12, CORRIDOR_HEIGHT, true, false);
			}
		}
		// Tiang batu di pertemuan sel dalam ruangan besar, supaya ruangannya tidak kosong
		for (Room r : rooms.subList(2, rooms.size())) {
			for (int x = 1; x < r.w; x++) {
				for (int z = 1; z < r.d; z++) {
					if (r.w * r.d >= 9 && random.nextInt(100) < 55) {
						column((r.x + x) * CELL, (r.z + z) * CELL);
					}
				}
			}
		}
	}

	private void column(int cx, int cz) {
		for (int y = 0; y < theme.roomHeight; y++) {
			double r = theme.natural() ? 1.4 + Math.abs(y - theme.roomHeight * 0.45) * 0.28 + noise(cx, y, cz, 3) * 0.6 : 1.5;
			for (int x = cx - 4; x <= cx + 4; x++) {
				for (int z = cz - 4; z <= cz + 4; z++) {
					if (Math.hypot(x - cx, z - cz) <= r) {
						open.clear(index(x, y, z));
					}
				}
			}
		}
	}

	/**
	 * Buka ruang persegi setinggi h. Di gua, tepinya digigit dan langit-langitnya melengkung; roundX/roundZ
	 * menandai sisi mana yang benar-benar dinding, karena ujung sambungan lorong harus tetap terbuka penuh.
	 */
	private void carve(int x0, int x1, int z0, int z1, int h, boolean roundX, boolean roundZ) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				int edge = Math.min(roundX ? Math.min(x - x0, x1 - x) : 99, roundZ ? Math.min(z - z0, z1 - z) : 99);
				int top = h;
				if (theme.natural()) {
					top -= edge == 0 ? 2 : edge == 1 ? 1 : 0;
					top -= (int) (noise(x, 40, z, 5) * 2.2);
				}
				for (int y = 0; y < top; y++) {
					if (!theme.natural() || edge > 0 || noise(x, y, z, 4) < 0.6) {
						open.set(index(x, y, z));
					}
				}
			}
		}
	}

	/** level = tinggi ujung atas tangga di koordinat lantai ini: 0 untuk tangga turun, setinggi lantai untuk tangga masuk. */
	private void carveStair(Stair stair, int level) {
		Direction dir = stair.dir;
		BlockState step = ModBlocks.CRYPT_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dir.getOpposite());
		// Titik awal: tepi sel atas yang bersebelahan dengan tangga
		for (int along = CELL - 2; along <= CELL + stair.drop + 1; along++) {
			int s = Mth.clamp(along - CELL, 0, stair.drop);
			boolean stepped = along >= CELL && along < CELL + stair.drop;
			for (int side = 1; side <= 6; side++) {
				int ax = dir.getStepX() >= 0 ? stair.x * CELL : stair.x * CELL + 7, az = dir.getStepZ() >= 0 ? stair.z * CELL : stair.z * CELL + 7;
				int x = dir.getAxis() == Direction.Axis.X ? ax + dir.getStepX() * along : ax + side;
				int z = dir.getAxis() == Direction.Axis.X ? az + side : az + dir.getStepZ() * along;
				for (int y = level - s; y < level - s + STAIR_HEIGHT; y++) {
					if (y >= LOW && y < LOW + height) {
						open.set(index(x, y, z));
					}
				}
				int y = level - s - 1;
				if (stepped && y >= BOTTOM && y < BOTTOM + height) {
					props.put(index(x, y, z), step);
				}
				if (stepped && s % 6 == 3 && (side == 1 || side == 6)) {
					int lamp = level - s + STAIR_HEIGHT - 1;
					if (lamp >= BOTTOM && lamp < BOTTOM + height) {
						props.put(index(x, lamp, z), ModBlocks.CRYPT_LANTERN.defaultBlockState());
					}
				}
			}
		}
	}

	/** Lantai aman: satu kubah raksasa, danau, dan kristal di langit-langit sebagai mataharinya. */
	private void cavern(int startX, int startZ, int endX, int endZ) {
		double mid = SIZE / 2.0;
		for (int x = 1; x < SIZE - 1; x++) {
			for (int z = CELL + 1; z < SIZE - CELL - 1; z++) {
				double dx = (x - mid) / (mid - 3), dz = (z - mid) / (mid - CELL - 2);
				double r = dx * dx * dx * dx + dz * dz * dz * dz + (noise(x, 0, z, 9) - 0.5) * 0.25;
				if (r < 1) {
					int top = (int) (5 + 27 * Math.sqrt(1 - Math.max(0, r)) - noise(x, 9, z, 6) * 4);
					for (int y = 0; y < top; y++) {
						open.set(index(x, y, z));
					}
				}
			}
		}
		carve(startX * CELL + 1, startX * CELL + 6, startZ * CELL + 1, startZ * CELL + 6 + 20, 7, true, false);
		carve(endX * CELL + 1, endX * CELL + 6, endZ * CELL + 1 - 20, endZ * CELL + 6, 7, true, false);
		int c = SIZE / 2;
		// Danau
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				if (isOpen(x, 1, z) && Math.hypot((x - 34) / 1.4, z - 66) + noise(x, 3, z, 5) * 5 < 15) {
					props.put(index(x, -1, z), Blocks.WATER.defaultBlockState());
				}
			}
		}
		// Kristal besar di langit-langit, tepat di atas alun-alun
		hang(c, c, 8, 13);
		for (int i = 0; i < 26; i++) {
			hang(14 + random.nextInt(SIZE - 28), 20 + random.nextInt(SIZE - 40), 2 + random.nextInt(3), 4 + random.nextInt(6));
		}
		for (int i = 0; i < 22; i++) {
			int x = 12 + random.nextInt(SIZE - 24), z = 22 + random.nextInt(SIZE - 44), tall = 3 + random.nextInt(9);
			if (Math.hypot(x - c, z - c) > 16) {
				spire(x, z, tall);
			}
		}
		// Alun-alun batu dengan batu pulang di tengahnya
		for (int x = c - 9; x <= c + 9; x++) {
			for (int z = c - 9; z <= c + 9; z++) {
				double r = Math.hypot(x - c, z - c);
				if (r < 9) {
					props.put(index(x, -1, z), (r > 7.8 ? ModBlocks.CHISELED_CRYPT : r > 4.6 && r < 5.6 ? ModBlocks.CRYPT_RUNE : ModBlocks.CRYPT_TILES).defaultBlockState());
				}
			}
		}
		props.put(index(c, 0, c), ModBlocks.WAYSTONE.defaultBlockState());
		for (int[] d : new int[][] {{6, 0}, {-6, 0}, {0, 6}, {0, -6}}) {
			for (int y = 0; y < 3; y++) {
				props.put(index(c + d[0], y, c + d[1]), (y == 1 ? ModBlocks.CRYPT_PILLAR : ModBlocks.CHISELED_CRYPT).defaultBlockState());
			}
			props.put(index(c + d[0], 3, c + d[1]), ModBlocks.SOUL_BRAZIER.defaultBlockState());
		}
	}

	/** Kerucut kristal menggantung dari langit-langit. */
	private void hang(int cx, int cz, int radius, int length) {
		int top = ceiling(cx, cz);
		for (int i = 0; top > length + 6 && i < length + 4; i++) {
			crystalDisc(cx, top + 3 - i, cz, radius * (1 - i / (length + 4.0)));
		}
	}

	private void spire(int cx, int cz, int tall) {
		for (int y = 0; isOpen(cx, tall + 1, cz) && y < tall; y++) {
			crystalDisc(cx, y, cz, (1 + tall / 5.0) * (1 - (double) y / tall));
		}
	}

	private void crystalDisc(int cx, int y, int cz, double radius) {
		int reach = (int) Math.ceil(radius);
		for (int x = cx - reach; x <= cx + reach; x++) {
			for (int z = cz - reach; z <= cz + reach; z++) {
				// Bentuk ketupat, bukan bulat
				if (Math.abs(x - cx) + Math.abs(z - cz) <= radius + 0.5 && isOpen(x, y, z)) {
					props.put(index(x, y, z), ModBlocks.CRYSTAL_BLOCK.defaultBlockState());
				}
			}
		}
	}

	/** Isi yang ditaruh setelah bentuknya jadi: lentera jalan utama, sarang, peti, batu pulang, dan hiasan. */
	private void furnish(Stair entry) {
		if (theme != FloorTheme.CRYSTAL) {
			// Lentera hanya di jalan utama, jadi pemain yang tersesat tinggal mencari lentera berikutnya
			for (int i = 1; i < route.size(); i += 2) {
				int x = route.get(i) % CELLS * CELL + 3, z = route.get(i) / CELLS * CELL + 3, top = ceiling(x, z);
				for (int y = LANTERN_Y; top >= LANTERN_Y && y <= top; y++) {
					put(x, y, z, (y == LANTERN_Y ? ModBlocks.CRYPT_LANTERN : ModBlocks.CRYPT_CHAIN).defaultBlockState());
				}
			}
			List<Room> aside = new ArrayList<>(rooms.subList(2, rooms.size()));
			aside.sort((a, b) -> Boolean.compare(onRoute(a), onRoute(b)));
			for (Room r : aside.subList(0, Math.min(2, aside.size()))) {
				if (used[cell(r.x, r.z)]) {
					nests.add(r);
					chest(nearestFree(r.center()), Direction.NORTH);
				}
			}
			for (int c = 0; c < used.length && chests.size() < 5; c++) {
				if (used[c] && !inRoom(c) && neighbors(c).size() == 1 && !route.contains(c)) {
					int next = neighbors(c).getFirst(), x = c % CELLS, z = c / CELLS;
					Direction out = Direction.fromDelta(next % CELLS - x, 0, next / CELLS - z);
					chest(new BlockPos(x * CELL + 3 - out.getStepX() * 2, 0, z * CELL + 3 - out.getStepZ() * 2), out);
				}
			}
			if (exit != null) {
				Direction side = exit.dir.getClockWise();
				for (int s : new int[] {-5, 5}) {
					BlockPos at = new BlockPos(exit.x * CELL + 3 + exit.dir.getStepX() * 2 + side.getStepX() * s, 0, exit.z * CELL + 3 + exit.dir.getStepZ() * 2 + side.getStepZ() * s);
					put(at.getX(), 0, at.getZ(), ModBlocks.SOUL_BRAZIER.defaultBlockState());
				}
			}
		}
		if (entry == null) {
			put(start.getX() - 3, 0, start.getZ() + 5, ModBlocks.WAYSTONE.defaultBlockState());
		}
		decorate();
	}

	private boolean onRoute(Room r) {
		return route.stream().anyMatch(c -> r.has(c % CELLS, c / CELLS));
	}

	private BlockPos nearestFree(BlockPos at) {
		return BlockPos.findClosestMatch(at, 7, 0, p -> isOpen(p.getX(), 0, p.getZ()) && isOpen(p.getX(), 1, p.getZ())).orElse(at);
	}

	private void chest(BlockPos at, Direction facing) {
		if (isOpen(at.getX(), 0, at.getZ()) && isOpen(at.getX(), 1, at.getZ())) {
			props.put(index(at.getX(), 0, at.getZ()), ModBlocks.TREASURE_CHEST.defaultBlockState().setValue(BarrelBlock.FACING, facing));
			chests.add(at);
		}
	}

	/** Hiasan kecil hanya menempel di dinding, supaya tengah jalan tetap lega untuk bertarung. */
	private void decorate() {
		boolean safe = theme == FloorTheme.CRYSTAL;
		for (int x = 1; x < SIZE - 1; x++) {
			for (int z = 1; z < SIZE - 1; z++) {
				int top = ceiling(x, z);
				if (top < 2) {
					continue;
				}
				boolean wall = !isOpen(x - 1, 0, z) || !isOpen(x + 1, 0, z) || !isOpen(x, 0, z - 1) || !isOpen(x, 0, z + 1);
				double roll = hash(x, 71, z);
				boolean dry = !props.containsKey(index(x, -1, z));
				if (dry && isOpen(x, 0, z) && !props.containsKey(index(x, 0, z)) && (safe ? roll < 0.09 : wall && roll < 0.13)) {
					boolean cluster = safe ? roll < 0.012 : theme == FloorTheme.AZURE && roll < 0.05;
					put(x, 0, z, cluster ? ModBlocks.CRYSTAL_CLUSTER.defaultBlockState() : ground(x, z));
				}
				double above = hash(x, 72, z);
				if (!safe && top >= 4 && above < (theme == FloorTheme.VERDANT ? 0.16 : 0.05)) {
					BlockState hanging = theme.hanging instanceof SpikeBlock ? theme.hanging.defaultBlockState().setValue(SpikeBlock.HANGING, true) : theme.hanging.defaultBlockState();
					int length = theme == FloorTheme.VERDANT ? 1 + (int) (above * 100) % 3 : 1;
					for (int i = 0; i < length && top - i >= 3; i++) {
						put(x, top - i, z, hanging);
					}
				}
			}
		}
	}

	private BlockState ground(int x, int z) {
		if (theme != FloorTheme.CRYPT) {
			return theme.ground.defaultBlockState();
		}
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (isOpen(x + d.getStepX(), 0, z + d.getStepZ()) && !isOpen(x - d.getStepX(), 0, z - d.getStepZ())) {
				return theme.ground.defaultBlockState().setValue(FacingBlock.FACING, d);
			}
		}
		return Blocks.AIR.defaultBlockState();
	}

	/** Hanya mengisi tempat yang masih kosong. */
	private void put(int x, int y, int z, BlockState state) {
		if (isOpen(x, y, z)) {
			props.putIfAbsent(index(x, y, z), state);
		}
	}

	/** Titik kosong tertinggi yang menyambung dari lantai, -1 = bukan ruang terbuka. */
	private int ceiling(int x, int z) {
		int y = isOpen(x, 0, z) ? 0 : -1;
		while (y >= 0 && isOpen(x, y + 1, z)) {
			y++;
		}
		return y;
	}

	private int index(int x, int y, int z) {
		return ((y - LOW) * SIZE + z) * SIZE + x;
	}

	boolean isOpen(int x, int y, int z) {
		return x >= 0 && x < SIZE && z >= 0 && z < SIZE && y >= LOW && y < LOW + height && open.get(index(x, y, z));
	}

	/** Kosong dan tidak ditempati hiasan. */
	boolean isFree(int x, int y, int z) {
		return isOpen(x, y, z) && !props.containsKey(index(x, y, z));
	}

	/** Blok di satu titik. Yang tidak bersentuhan dengan ruang terbuka dibiarkan kosong, karena tidak pernah terlihat. */
	BlockState blockAt(int x, int y, int z) {
		BlockState prop = props.get(index(x, y, z));
		if (prop != null) {
			return prop;
		}
		if (isOpen(x, y, z) || !touchesOpen(x, y, z)) {
			return Blocks.AIR.defaultBlockState();
		}
		if (isOpen(x, y + 1, z)) {
			return theme.floor.defaultBlockState();
		}
		double roll = hash(x, y, z);
		if (theme == FloorTheme.CRYPT) {
			Block block = y == 3 && Math.floorMod(x + z, 9) == 0 ? theme.glow : y == 1 && Math.floorMod(x + z, 7) == 0 ? ModBlocks.CHISELED_CRYPT
					: roll < 0.12 ? theme.variant : roll < 0.24 ? ModBlocks.MOSSY_CRYPT_BRICKS : theme.rock;
			return block.defaultBlockState();
		}
		// Bercak mengelompok, bukan titik acak: noda besar dulu, lalu urat menyala di dalamnya
		double patch = noise(x + 300, y, z, 6);
		boolean glow = roll < (patch > 0.55 ? 0.09 : 0.018);
		return (glow ? theme.glow : patch > 0.5 ? theme.variant : theme.rock).defaultBlockState();
	}

	private boolean touchesOpen(int x, int y, int z) {
		for (int dy = -1; dy <= 1; dy++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int dx = -1; dx <= 1; dx++) {
					if (isOpen(x + dx, y + dy, z + dz)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** Angka 0 sampai 1 yang selalu sama untuk titik yang sama. */
	private double hash(int x, int y, int z) {
		long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
		h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
		h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
		return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
	}

	/** Seperti hash, tapi berubah perlahan sejauh size blok. */
	private double noise(int x, int y, int z, int size) {
		int x0 = Math.floorDiv(x, size), y0 = Math.floorDiv(y, size), z0 = Math.floorDiv(z, size);
		double fx = Mth.smoothstep((double) Math.floorMod(x, size) / size), fy = Mth.smoothstep((double) Math.floorMod(y, size) / size),
				fz = Mth.smoothstep((double) Math.floorMod(z, size) / size);
		return Mth.lerp3(fx, fy, fz, hash(x0, y0, z0), hash(x0 + 1, y0, z0), hash(x0, y0 + 1, z0), hash(x0 + 1, y0 + 1, z0),
				hash(x0, y0, z0 + 1), hash(x0 + 1, y0, z0 + 1), hash(x0, y0 + 1, z0 + 1), hash(x0 + 1, y0 + 1, z0 + 1));
	}
}
