package com.mineadd.dungeon;

import com.mineadd.block.SpikeBlock;
import com.mineadd.hydra.MapGrid;
import com.mineadd.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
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
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bentuk satu lantai gua, dihitung sekali dari angka acaknya tanpa menyentuh world, jadi boleh dikerjakan di thread lain.
 * Ruangan tersebar bebas (tanpa petak), disambung lorong berkelok yang lebar dan tingginya berubah-ubah, dindingnya
 * dikikis noise 3D, dan lantainya naik turun. Tiap denah diuji dengan berjalan: kalau tangga turunnya tidak bisa
 * dicapai dengan langkah biasa, denahnya dibuang dan dicoba angka berikutnya.
 * Koordinat di sini lokal: y = 0 adalah tempat berpijak terendah di lantai ini.
 */
final class FloorPlan {
	static final int SIZE = 320;
	/** Lapisan paling bawah milik lantai ini. */
	static final int BOTTOM = -2;
	/** Pintu aula di tepi timur lantai terakhir. */
	static final int DOOR_Z = SIZE / 2;
	private static final int LOW = BOTTOM - 1;
	/** Yang dihitung lebih tinggi dari yang dipasang: satu baris di bawah (LOW) dan satu di atas, supaya lereng di batas dua lantai terbaca utuh dari kedua sisi. */
	private static final int EXTRA = 2;
	private static final int MARGIN = 9;
	/** Turun satu blok tiap dua blok berjalan. */
	private static final double SLOPE = 0.5;
	/** Jari-jari lereng yang melingkari gua besar di lantai aman. */
	private static final int SLOPE_RING = SIZE / 2 - 26;
	private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	/** Titik temu lorong. r = jari-jari ruangan, h = tingginya. */
	record Node(double x, double y, double z, double r, double h) {
		double distance(double px, double pz) {
			return Math.hypot(px - x, pz - z);
		}

		boolean chamber() {
			return r >= 8;
		}
	}

	/** Garis tengah lorong, satu titik tiap blok. y = lantai di titik itu. */
	record Path(double[] x, double[] y, double[] z, double[] r, double h) {
		double nearest(double px, double pz, double minY, double maxY) {
			double best = 1e9;
			for (int i = 0; i < x.length; i++) {
				if (y[i] >= minY && y[i] <= maxY) {
					best = Math.min(best, Math.hypot(px - x[i], pz - z[i]));
				}
			}
			return best;
		}

		Path shifted(double up) {
			double[] moved = y.clone();
			for (int i = 0; i < moved.length; i++) {
				moved[i] += up;
			}
			return new Path(x, moved, z, r, h);
		}

		int last() {
			return x.length - 1;
		}
	}

	private record Edge(int a, int b, Path path) {}

	final FloorTheme theme;
	/** Jarak ke lantai di atasnya, sekaligus tebal lapisan milik lantai ini. */
	final int height;
	/** Lereng ke lantai berikutnya, mulai dari y = 0. null di lantai terakhir. */
	final Path exit;
	/** Kolom tempat lantai ini dimulai. Tingginya bukan pijakan, lantainya bergelombang: untuk menaruh pemain pakai {@link #arrival}. */
	final BlockPos start;
	/** Tempat pemain berdiri saat datang atau bangkit. */
	BlockPos arrival;
	/** Tempat batu pulang di lantai pertama dan lantai aman, null di lantai lain. */
	BlockPos waystone;
	final List<Node> nests = new ArrayList<>();
	final List<BlockPos> chests = new ArrayList<>();

	private final long seed;
	private final Random random;
	private final BitSet open;
	/** Tempat yang bisa diinjak dan dicapai dari titik masuk. */
	private final BitSet reachable;
	/** Ruang terbuka ditambah satu blok ke segala arah: hanya batu di sini yang bisa terlihat, jadi hanya ini (dan hiasan) yang dipasang. */
	private BitSet shell;
	private final Map<Integer, BlockState> props = new HashMap<>();
	private final List<Node> nodes = new ArrayList<>();
	private final List<Edge> edges = new ArrayList<>();
	/** Simpul yang dilewati jalan utama, dari titik masuk (0) sampai lereng keluar (1). */
	private List<Integer> route = List.of();

	/** @param entry lereng dari lantai atas dengan y sudah dalam koordinat lantai ini, null di lantai pertama */
	static FloorPlan create(long seed, FloorTheme theme, Path entry, int height, int nextDrop, boolean nextIsSafe, boolean nextIsLast) {
		for (int i = 0; i < 300; i++) {
			FloorPlan plan = new FloorPlan(seed + i * 7919L, theme, entry, height, nextDrop, nextIsSafe, nextIsLast);
			if (plan.build(entry)) {
				return plan;
			}
		}
		throw new IllegalStateException("bentuk lantai tidak ketemu untuk angka acak " + seed);
	}

	private FloorPlan(long seed, FloorTheme theme, Path entry, int height, int nextDrop, boolean nextIsSafe, boolean nextIsLast) {
		this.seed = seed;
		this.theme = theme;
		this.height = height;
		random = new Random(seed);
		open = new BitSet(SIZE * SIZE * (height + EXTRA));
		reachable = new BitSet(SIZE * SIZE * (height + EXTRA));
		double x = entry == null ? 28 : entry.x[entry.last()], z = entry == null ? 60 + random.nextInt(SIZE - 120) : entry.z[entry.last()];
		nodes.add(new Node(x, 0, z, entry == null ? 19 : 11, entry == null ? 24 : 17));
		start = BlockPos.containing(x, 0, z);
		exit = nextDrop == 0 ? null : chooseExit(entry, nextDrop, nextIsSafe, nextIsLast);
	}

	private boolean build(Path entry) {
		if (exit != null) {
			nodes.add(new Node(exit.x[0], 0, exit.z[0], 11, 17));
		} else {
			nodes.add(new Node(SIZE - 22, 0, DOOR_Z, 15, 22));
		}
		if (nodes.get(1).distance(start.getX(), start.getZ()) > SIZE * 2) {
			return false;
		}
		if (theme == FloorTheme.CRYSTAL) {
			cavern();
		} else {
			scatter(entry);
			if (!connect(entry)) {
				return false;
			}
			nodes.forEach(this::carveNode);
			edges.forEach(e -> carve(e.path, false, false));
			growStone();
		}
		if (entry != null) {
			carve(entry, true, theme == FloorTheme.CRYSTAL);
		}
		if (exit != null) {
			carve(exit, true, false);
		} else {
			carve(line(nodes.get(1), new Node(SIZE - 1, 0, DOOR_Z, 4, 8), 5, 4, 8, 0), false, false);
			for (int x = SIZE - 5; x < SIZE; x++) {
				for (int z = DOOR_Z - 3; z <= DOOR_Z + 2; z++) {
					for (int y = 0; y < 5; y++) {
						open(x, y, z);
					}
				}
			}
		}
		if (!walk()) {
			return false;
		}
		furnish(entry == null);
		shell = grown();
		return true;
	}

	// ---- Susunan ----

	/** Lereng melengkung ke bawah. Kalau tidak ada tempat, ujungnya ditaruh jauh di luar supaya denah ini ditolak. */
	private Path chooseExit(Path entry, int drop, boolean nextIsSafe, boolean nextIsLast) {
		int length = (int) (drop / SLOPE) + 6;
		for (int i = 0; i < 600; i++) {
			double[] x = new double[length + 1], y = new double[length + 1], z = new double[length + 1], r = new double[length + 1];
			double heading = random.nextDouble() * Math.PI * 2, bend = (random.nextBoolean() ? 1 : -1) * (0.01 + random.nextDouble() * 0.025);
			x[0] = MARGIN + 6 + random.nextInt(SIZE - 2 * MARGIN - 12);
			z[0] = MARGIN + 6 + random.nextInt(SIZE - 2 * MARGIN - 12);
			if (nextIsSafe) {
				// Menyusuri tepi gua besar, jadi pemandangannya terbuka sepanjang jalan turun
				double angle = random.nextDouble() * Math.PI * 2;
				int way = random.nextBoolean() ? 1 : -1;
				for (int s = 0; s <= length; s++) {
					double a = angle + way * s / (double) SLOPE_RING;
					x[s] = SIZE / 2.0 + Math.cos(a) * SLOPE_RING;
					z[s] = SIZE / 2.0 + Math.sin(a) * SLOPE_RING;
				}
			}
			boolean fits = true;
			for (int s = 0; s <= length; s++) {
				if (s > 0 && !nextIsSafe) {
					heading += bend;
					x[s] = x[s - 1] + Math.cos(heading);
					z[s] = z[s - 1] + Math.sin(heading);
				}
				y[s] = -Mth.clamp((s - 3) * SLOPE, 0, drop);
				r[s] = 5 + noise((int) x[s], 50, (int) z[s], 8) * 1.8;
				fits &= x[s] > MARGIN + 3 && x[s] < SIZE - MARGIN - 3 && z[s] > MARGIN + 3 && z[s] < SIZE - MARGIN - 3;
				if (entry != null && fits && y[s] > -16) {
					fits = entry.nearest(x[s], z[s], -99, 56) > 24;
				}
				if (theme == FloorTheme.CRYSTAL && fits && s < 6) {
					fits = insideCavern(x[s], z[s]) < 0.6;
				}
			}
			// Lantai terakhir berujung di pintu aula, jadi lerengnya harus mendarat jauh dari sana
			fits &= !nextIsLast || Math.hypot(x[length] - SIZE, z[length] - DOOR_Z) > 190;
			if (fits && nodes.getFirst().distance(x[0], z[0]) > (nextIsSafe ? 120 : 170)) {
				return new Path(x, y, z, r, 12);
			}
		}
		double[] none = {9999};
		return new Path(none, new double[1], none, new double[1], 0);
	}

	/** Sebar ruangan besar dulu, lalu simpul kecil di sela-selanya. */
	private void scatter(Path entry) {
		int target = theme.rooms;
		for (int i = 0; i < 9000 && nodes.size() < 110; i++) {
			boolean big = i < 1500 && target > 0;
			if (i < 1500 && !big) {
				continue;
			}
			double r = big ? theme.minRoom + random.nextDouble() * (theme.maxRoom - theme.minRoom) : 5 + random.nextDouble() * 2.9;
			double edge = MARGIN + r * 0.8;
			double x = edge + random.nextDouble() * (SIZE - 2 * edge), z = edge + random.nextDouble() * (SIZE - 2 * edge);
			double gap = big ? 11 : 13;
			if (nodes.stream().anyMatch(n -> n.distance(x, z) < n.r + r + gap) || tooNearSlopes(entry, x, z, r + 6)) {
				continue;
			}
			nodes.add(new Node(x, random.nextInt(13), z, r, big ? Math.min(height - 18, 10 + r * 0.95 + random.nextDouble() * 8) : 10 + random.nextDouble() * 7));
			target -= big ? 1 : 0;
		}
	}

	/** Lereng masuk dan keluar tidak boleh terpotong lorong lain, kecuali di ujungnya sendiri. */
	private boolean tooNearSlopes(Path entry, double x, double z, double gap) {
		return entry != null && entry.nearest(x, z, 1, 52) < gap || exit != null && exit.nearest(x, z, -18, -1) < gap;
	}

	/**
	 * Hanya menyambung tetangga dekat (graf Gabriel: tidak ada simpul lain di antara keduanya), jadi lorong tidak saling
	 * silang. Pohon rentang acak menjamin semuanya terhubung, lalu sebagian sambungan lain dibuka sebagai jalan memutar.
	 */
	private boolean connect(Path entry) {
		List<int[]> links = new ArrayList<>();
		for (int a = 0; a < nodes.size(); a++) {
			for (int b = a + 1; b < nodes.size(); b++) {
				Node p = nodes.get(a), q = nodes.get(b);
				double mx = (p.x + q.x) / 2, mz = (p.z + q.z) / 2, half = p.distance(q.x, q.z) / 2;
				if (half < 52 && nodes.stream().noneMatch(n -> n != p && n != q && n.distance(mx, mz) < half)) {
					links.add(new int[] {a, b});
				}
			}
		}
		Collections.shuffle(links, random);
		int[] group = new int[nodes.size()];
		Arrays.setAll(group, i -> i);
		for (int[] link : links) {
			int a = root(group, link[0]), b = root(group, link[1]);
			if (a == b && random.nextInt(100) >= 22) {
				continue;
			}
			Node p = nodes.get(link[0]), q = nodes.get(link[1]);
			Path path = line(p, q, 4.6 + random.nextDouble() * 3.6, 4.6 + random.nextDouble() * 3.6, 10 + random.nextDouble() * 8, 11);
			boolean clear = true;
			for (int i = 0; i <= path.last(); i++) {
				boolean own = nodes.get(0).distance(path.x[i], path.z[i]) < 20 || nodes.get(1).distance(path.x[i], path.z[i]) < 20;
				clear &= own || !tooNearSlopes(entry, path.x[i], path.z[i], 12);
			}
			if (clear) {
				group[a] = b;
				edges.add(new Edge(link[0], link[1], path));
			}
		}
		route = findRoute();
		return !route.isEmpty();
	}

	private static int root(int[] group, int i) {
		while (group[i] != i) {
			i = group[i] = group[group[i]];
		}
		return i;
	}

	/** Lorong berkelok: garis lurus yang digeser ke samping oleh dua gelombang acak, tanpa geseran di kedua ujung. */
	private Path line(Node a, Node b, double fromR, double toR, double h, double sway) {
		double length = a.distance(b.x, b.z);
		int n = Math.max(2, (int) Math.ceil(length * 1.15));
		double sx = -(b.z - a.z) / length, sz = (b.x - a.x) / length;
		double w1 = (random.nextDouble() * 2 - 1) * sway, w2 = (random.nextDouble() * 2 - 1) * sway * 0.7;
		double[] x = new double[n + 1], y = new double[n + 1], z = new double[n + 1], r = new double[n + 1];
		for (int i = 0; i <= n; i++) {
			double t = (double) i / n, side = Math.sin(Math.PI * t) * w1 + Math.sin(2 * Math.PI * t) * w2;
			x[i] = Mth.clamp(a.x + (b.x - a.x) * t + sx * side, MARGIN, SIZE - 1);
			z[i] = Mth.clamp(a.z + (b.z - a.z) * t + sz * side, MARGIN, SIZE - MARGIN);
			y[i] = Mth.lerp(Mth.smoothstep(t), a.y, b.y);
			r[i] = Mth.lerp(t, fromR, toR) + (noise((int) x[i], 30, (int) z[i], 7) - 0.5) * 2.6;
		}
		return new Path(x, y, z, r, h);
	}

	private List<Integer> findRoute() {
		double[] far = new double[nodes.size()];
		int[] before = new int[nodes.size()];
		Arrays.fill(far, 1e9);
		far[0] = 0;
		for (int round = 0; round < nodes.size(); round++) {
			for (Edge e : edges) {
				double length = e.path.last();
				if (far[e.a] + length < far[e.b]) {
					far[e.b] = far[e.a] + length;
					before[e.b] = e.a;
				}
				if (far[e.b] + length < far[e.a]) {
					far[e.a] = far[e.b] + length;
					before[e.a] = e.b;
				}
			}
		}
		if (far[1] > 1e8) {
			return List.of();
		}
		List<Integer> out = new ArrayList<>(List.of(1));
		while (out.getLast() != 0) {
			out.add(before[out.getLast()]);
		}
		Collections.reverse(out);
		return out;
	}

	// ---- Memahat ----

	private void carveNode(Node n) {
		// Ruangan tidak bulat: dua atau tiga gelembung yang saling tumpang tindih
		int blobs = n.chamber() ? 2 + random.nextInt(2) : 1;
		for (int i = 0; i < blobs; i++) {
			double a = random.nextDouble() * Math.PI * 2, off = i == 0 ? 0 : n.r * 0.45, r = i == 0 ? n.r * (blobs == 1 ? 1 : 0.85) : n.r * (0.5 + random.nextDouble() * 0.2);
			carve(new Path(new double[] {n.x + Math.cos(a) * off}, new double[] {n.y}, new double[] {n.z + Math.sin(a) * off}, new double[] {r}, n.h * (i == 0 ? 1 : 0.8)), false, false);
		}
	}

	/**
	 * Buka ruang di sepanjang garis. Penampangnya paling lebar di sepertiga bawah dan menyempit ke atas.
	 * slope: lantainya dipaksa padat (supaya gua lain tidak melubanginya) dan punya bibir setinggi satu blok di tepinya.
	 * mountain: padat sampai ke dasar, jadi lerengnya menjadi punggung bukit dan bukan jembatan.
	 */
	private void carve(Path p, boolean slope, boolean mountain) {
		double reach = 0;
		int x0 = SIZE, x1 = 0, z0 = SIZE, z1 = 0;
		for (int i = 0; i < p.x.length; i++) {
			reach = Math.max(reach, p.r[i] + 3);
			x0 = Math.min(x0, (int) p.x[i]);
			x1 = Math.max(x1, (int) p.x[i]);
			z0 = Math.min(z0, (int) p.z[i]);
			z1 = Math.max(z1, (int) p.z[i]);
		}
		int pad = (int) Math.ceil(reach);
		for (int x = Math.max(1, x0 - pad); x <= Math.min(SIZE - 1, x1 + pad); x++) {
			for (int z = Math.max(1, z0 - pad); z <= Math.min(SIZE - 2, z1 + pad); z++) {
				int near = 0;
				double best = 1e9;
				for (int i = 0; i < p.x.length; i++) {
					double d = Math.hypot(x + 0.5 - p.x[i], z + 0.5 - p.z[i]) - p.r[i];
					if (d < best) {
						best = d;
						near = i;
					}
				}
				if (best < 3) {
					carveColumn(x, z, p.y[near], p.r[near], best + p.r[near], p.h, slope, mountain);
				}
			}
		}
	}

	private void carveColumn(int x, int z, double base, double r, double d, double h, boolean slope, boolean mountain) {
		double edge = d / r;
		int floor = slope ? Mth.floor(base + 0.5) + (d > r - 1.2 ? 1 : 0)
				: Math.max(0, Mth.floor(base + noise(x, 20, z, 7) * 2.4 - 0.7 + Math.max(0, edge - 0.55) * 3.2));
		int roof = theme == FloorTheme.CRYSTAL ? height - 6 : height - 4;
		if (slope && d <= r + (mountain ? 3 : 1)) {
			int ground = floor - (mountain ? (int) (Math.max(0, d - r) * 3) : 0);
			for (int y = mountain ? 0 : floor - 2; y < ground; y++) {
				close(x, y, z);
			}
		}
		for (int y = floor; y < floor + h + 1 && (slope || y <= roof); y++) {
			double u = (y - floor) / h;
			double wide = u < 0.35 ? 0.86 + 0.4 * u : Math.sqrt(Math.max(0, 1 - Math.pow((u - 0.35) / 0.68, 2)));
			if (d < r * wide + (noise(x, y + 60, z, 5) - 0.5) * (slope ? 1.4 : 3.4)) {
				open(x, y, z);
			}
		}
	}

	/** Stalaktit, stalagmit, dan tiang batu yang tumbuh di ruangan besar. */
	private void growStone() {
		for (int n = 2; n < nodes.size(); n++) {
			Node node = nodes.get(n);
			for (int i = 0; node.chamber() && i < node.r * 0.9; i++) {
				double a = random.nextDouble() * Math.PI * 2, far = node.r * (0.35 + random.nextDouble() * 0.6);
				int x = (int) (node.x + Math.cos(a) * far), z = (int) (node.z + Math.sin(a) * far);
				int floor = floorAt(x, z), top = ceiling(x, floor, z), kind = random.nextInt(10);
				if (floor < 0 || top - floor < 5) {
					continue;
				}
				double thick = 0.8 + random.nextDouble() * 3.4;
				if (kind == 0) {
					for (int y = floor; y <= top; y++) {
						stone(x, y, z, thick * (0.6 + 1.6 * Math.pow(Math.abs((y - floor) / (double) (top - floor) - 0.5) * 2, 2)));
					}
				} else if (kind < 7) {
					int length = 2 + random.nextInt(Math.max(1, (top - floor) / 2));
					cone(x, top, z, -1, Math.min(length, top - floor - 3), thick);
				} else {
					cone(x, floor, z, 1, 2 + random.nextInt(5), thick);
				}
			}
		}
	}

	private void cone(int x, int y, int z, int way, int length, double thick) {
		for (int i = 0; i < length; i++) {
			stone(x, y + way * i, z, thick * (1 - (double) i / length) + 0.3);
		}
		int tip = y + way * length;
		if (isOpen(x, tip, z)) {
			props.put(index(x, tip, z), theme.spike.defaultBlockState().setValue(SpikeBlock.HANGING, way < 0));
		}
	}

	private void stone(int cx, int y, int cz, double r) {
		int reach = (int) Math.ceil(r);
		for (int x = cx - reach; x <= cx + reach; x++) {
			for (int z = cz - reach; z <= cz + reach; z++) {
				if (Math.hypot(x - cx, z - cz) <= r) {
					close(x, y, z);
				}
			}
		}
	}

	// ---- Lantai aman ----

	private double insideCavern(double x, double z) {
		double dx = (x - SIZE / 2.0) / (SIZE / 2.0 - 9), dz = (z - SIZE / 2.0) / (SIZE / 2.0 - 10);
		return dx * dx + dz * dz + (noise((int) x, 0, (int) z, 24) - 0.5) * 0.35;
	}

	/** Satu gua raksasa: padang berbukit, danau, hutan bercahaya, dan kristal di langit-langit sebagai mataharinya. */
	private void cavern() {
		Node out = nodes.get(1);
		for (int x = 1; x < SIZE - 1; x++) {
			for (int z = 1; z < SIZE - 1; z++) {
				double in = insideCavern(x, z);
				if (in >= 1) {
					continue;
				}
				double hills = noise(x, 0, z, 38) * 18 + noise(x, 5, z, 11) * 3 - 4.5;
				double calm = Math.min(1, Math.min(out.distance(x, z), nodes.getFirst().distance(x, z)) / 18);
				int floor = Math.max(0, (int) (hills * calm + Math.max(0, in - 0.75) * 14));
				int top = (int) (12 + 90 * Math.sqrt(1 - Math.max(0, in)) - noise(x, 9, z, 7) * 7);
				for (int y = floor; y < Math.min(top, height - 5); y++) {
					open(x, y, z);
				}
			}
		}
	}

	/** Di atas atau di tepi lereng keluar. Air di sini akan jatuh sampai ke lantai bawah. */
	private boolean aboveSlope(int x, int z) {
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (isOpen(x + dx, -1, z + dz)) {
					return true;
				}
			}
		}
		return false;
	}

	private void growCavern() {
		int c = SIZE / 2;
		// Air mengisi cekungan sampai ketinggian yang sama
		for (int x = 1; x < SIZE - 1; x++) {
			for (int z = 1; z < SIZE - 1; z++) {
				boolean dry = nodes.get(0).distance(x, z) < 11 || nodes.get(1).distance(x, z) < 11 || waystone != null && Math.hypot(x - waystone.getX(), z - waystone.getZ()) < 5;
				if (!dry && isOpen(x, 0, z) && isOpen(x, 6, z) && !aboveSlope(x, z)) {
					props.put(index(x, 0, z), Blocks.WATER.defaultBlockState());
				}
			}
		}
		for (int x = 1; x < SIZE - 1; x++) {
			for (int z = 1; z < SIZE - 1; z++) {
				// Tepi yang dikosongkan diberi tanah, supaya airnya tidak mengalir keluar
				if (isWater(x, 0, z)) {
					for (int[] d : SIDES) {
						if (isFree(x + d[0], 0, z + d[1])) {
							props.put(index(x + d[0], 0, z + d[1]), theme.floor.defaultBlockState());
						}
					}
				}
			}
		}
		hang(c, c, 20, 40);
		for (int i = 0; i < 150; i++) {
			hang(12 + random.nextInt(SIZE - 24), 12 + random.nextInt(SIZE - 24), 2 + random.nextInt(8), 6 + random.nextInt(20));
		}
		for (int i = 0; i < 1300; i++) {
			int x = 8 + random.nextInt(SIZE - 16), z = 8 + random.nextInt(SIZE - 16), y = floorAt(x, z);
			boolean clear = y >= 0 && y < 24 && isFree(x, y, z) && isOpen(x, y + 20, z) && Math.hypot(x - waystone.getX(), z - waystone.getZ()) > 6
					&& nodes.get(0).distance(x, z) > 9 && nodes.get(1).distance(x, z) > 9;
			if (clear && i % 8 == 0) {
				spire(x, y, z, 5 + random.nextInt(18));
			} else if (clear && noise(x, 80, z, 22) > 0.42) {
				tree(x, y, z);
			}
		}
	}

	/** Kerucut kristal menggantung dari langit-langit. */
	private void hang(int cx, int cz, int radius, int length) {
		int floor = floorAt(cx, cz), top = ceiling(cx, floor, cz);
		for (int i = 0; floor >= 0 && top - floor > length + 7 && i < length + 4; i++) {
			crystal(cx, top + 3 - i, cz, radius * (1 - i / (length + 4.0)));
		}
	}

	private void spire(int cx, int cy, int cz, int tall) {
		for (int y = -1; y < tall; y++) {
			crystal(cx, cy + y, cz, (1 + tall / 5.0) * (1 - Math.max(0, y) / (double) tall));
		}
	}

	private void crystal(int cx, int y, int cz, double radius) {
		int reach = (int) Math.ceil(radius);
		for (int x = cx - reach; x <= cx + reach; x++) {
			for (int z = cz - reach; z <= cz + reach; z++) {
				if (Math.abs(x - cx) + Math.abs(z - cz) <= radius + 0.5 && isOpen(x, y, z)) {
					props.put(index(x, y, z), ModBlocks.CRYSTAL_BLOCK.defaultBlockState());
				}
			}
		}
	}

	private void tree(int cx, int floor, int cz) {
		int trunk = 4 + random.nextInt(10);
		double wide = trunk > 9 ? 4.4 : 2.9;
		for (int y = 0; y < trunk; y++) {
			props.put(index(cx, floor + y, cz), ModBlocks.LUMA_LOG.defaultBlockState());
		}
		for (int y = -2; y <= 2; y++) {
			double r = wide - Math.abs(y + 0.4) * 0.75;
			for (int x = -5; x <= 5; x++) {
				for (int z = -5; z <= 5; z++) {
					if (Math.hypot(x, z) + hash(cx + x, y, cz + z) * 0.9 <= r) {
						put(cx + x, floor + trunk + y, cz + z, ModBlocks.LUMA_LEAVES.defaultBlockState());
					}
				}
			}
		}
	}

	// ---- Isi ----

	/** Telusuri lantai dengan langkah biasa: naik satu blok, turun sampai tiga. @return jalan ke bawah bisa dicapai */
	private boolean walk() {
		int sy = floorAt(start.getX(), start.getZ());
		if (sy < 0) {
			return false;
		}
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(new BlockPos(start.getX(), sy, start.getZ())));
		reachable.set(index(start.getX(), sy, start.getZ()));
		while (!queue.isEmpty()) {
			BlockPos p = queue.poll();
			for (int[] d : SIDES) {
				int x = p.getX() + d[0], z = p.getZ() + d[1];
				for (int y = p.getY() + 1; y >= p.getY() - 3; y--) {
					if (!isOpen(x, y, z) || !isOpen(x, y + 1, z)) {
						if (y <= p.getY()) {
							break;
						}
						continue;
					}
					if (y > p.getY() && !isOpen(p.getX(), p.getY() + 2, p.getZ())) {
						continue;
					}
					if (!isOpen(x, y - 1, z) && !reachable.get(index(x, y, z))) {
						reachable.set(index(x, y, z));
						queue.add(new BlockPos(x, y, z));
					}
					if (!isOpen(x, y - 1, z)) {
						break;
					}
				}
			}
		}
		if (exit == null) {
			return reachable.get(index(SIZE - 1, 0, DOOR_Z));
		}
		// Sampai di kedalaman 2 di lereng berarti lerengnya benar-benar bisa dituruni
		for (int i = 0; i <= exit.last(); i++) {
			if (Math.round(exit.y[i]) == BOTTOM && reachable.get(index((int) exit.x[i], BOTTOM, (int) exit.z[i]))) {
				return true;
			}
		}
		return false;
	}

	private void furnish(boolean first) {
		boolean safe = theme == FloorTheme.CRYSTAL;
		if (first || safe) {
			waystone = safe ? spot(SIZE / 2, SIZE / 2 + 14, 30) : spot(start.getX() - 4, start.getZ() + 4, 8);
		}
		if (safe) {
			growCavern();
		} else {
			fillPools();
			markRoute();
			List<Integer> aside = new ArrayList<>();
			for (int i = 2; i < nodes.size(); i++) {
				if (nodes.get(i).chamber() && !route.contains(i)) {
					aside.add(i);
				}
			}
			aside.sort(Comparator.comparingDouble(i -> -nodes.get(i).r));
			for (int i : aside.subList(0, Math.min(4, aside.size()))) {
				if (chest((int) nodes.get(i).x, (int) nodes.get(i).z)) {
					nests.add(nodes.get(i));
				}
			}
			for (int i = 2; i < nodes.size() && chests.size() < 14; i++) {
				int id = i;
				if (!nodes.get(i).chamber() && !route.contains(i) && edges.stream().filter(e -> e.a == id || e.b == id).count() == 1) {
					chest((int) nodes.get(i).x, (int) nodes.get(i).z);
				}
			}
		}
		if (waystone != null) {
			props.put(index(waystone), ModBlocks.WAYSTONE.defaultBlockState());
		}
		decorate();
		arrival = first || waystone == null ? spot(start.getX(), start.getZ(), 8) : spot(waystone.getX() + 2, waystone.getZ(), 8);
	}

	/** Tempat berpijak kosong terdekat yang bisa dicapai pemain. */
	private BlockPos spot(int cx, int cz, int radius) {
		BlockPos best = null;
		double near = 1e9;
		for (int x = cx - radius; x <= cx + radius; x++) {
			for (int z = cz - radius; z <= cz + radius; z++) {
				double d = Math.hypot(x - cx, z - cz);
				int y = floorAt(x, z);
				if (d < near && y >= 0 && isReachable(x, y, z) && isFree(x, y, z)) {
					near = d;
					best = new BlockPos(x, y, z);
				}
			}
		}
		return best == null ? start : best;
	}

	private boolean chest(int x, int z) {
		BlockPos at = spot(x, z, 4);
		if (at.equals(start)) {
			return false;
		}
		Direction facing = Direction.Plane.HORIZONTAL.stream().filter(d -> isOpen(at.getX() + d.getStepX(), at.getY(), at.getZ() + d.getStepZ())).findFirst().orElse(Direction.NORTH);
		props.put(index(at), ModBlocks.TREASURE_CHEST.defaultBlockState().setValue(BarrelBlock.FACING, facing));
		chests.add(at);
		return true;
	}

	/** Genangan sedalam satu blok di bagian ruangan yang rata, dikelilingi tanah di semua sisi. */
	private void fillPools() {
		for (int n = 2; theme.pools && n < nodes.size(); n++) {
			Node node = nodes.get(n);
			if (!node.chamber() || random.nextInt(100) >= 55) {
				continue;
			}
			double r = node.r * (0.3 + random.nextDouble() * 0.25), cx = node.x + (random.nextDouble() - 0.5) * node.r, cz = node.z + (random.nextDouble() - 0.5) * node.r;
			int level = floorAt((int) cx, (int) cz);
			for (int x = (int) (cx - r - 2); level >= 1 && x <= cx + r + 2; x++) {
				for (int z = (int) (cz - r - 2); z <= cz + r + 2; z++) {
					if (Math.hypot(x - cx, z - cz) + noise(x, 44, z, 4) * 3 > r + 1.5 || floorAt(x, z) != level) {
						continue;
					}
					boolean held = true;
					for (int[] d : SIDES) {
						held &= !isOpen(x + d[0], level - 1, z + d[1]);
					}
					if (held) {
						props.put(index(x, level - 1, z), Blocks.WATER.defaultBlockState());
						props.put(index(x, level - 2, z), theme.rock.defaultBlockState());
						// Dinding kolam ikut ditulis, karena titik di bawah permukaan tidak dianggap terlihat
						for (int[] d : SIDES) {
							props.putIfAbsent(index(x + d[0], level - 1, z + d[1]), theme.floor.defaultBlockState());
						}
					}
				}
			}
		}
	}

	/** Kristal biru di tepi jalan utama, jadi pemain yang tersesat tinggal mencari kristal berikutnya. */
	private void markRoute() {
		for (int i = 1; i < route.size(); i++) {
			int a = route.get(i - 1), b = route.get(i);
			Path path = edges.stream().filter(e -> e.a == a && e.b == b || e.a == b && e.b == a).findFirst().orElseThrow().path;
			for (int s = 3; s <= path.last(); s += 9) {
				BlockPos wall = byWall((int) path.x[s], (int) path.z[s]);
				if (wall != null) {
					put(wall.getX(), wall.getY(), wall.getZ(), ModBlocks.CRYSTAL_CLUSTER.defaultBlockState());
				}
			}
		}
	}

	private BlockPos byWall(int cx, int cz) {
		BlockPos best = null;
		for (int x = cx - 12; x <= cx + 12; x++) {
			for (int z = cz - 12; z <= cz + 12; z++) {
				int y = floorAt(x, z);
				if (y >= 0 && isReachable(x, y, z) && isFree(x, y, z) && besideWall(x, y, z)
						&& (best == null || Math.hypot(x - cx, z - cz) < Math.hypot(best.getX() - cx, best.getZ() - cz))) {
					best = new BlockPos(x, y, z);
				}
			}
		}
		return best;
	}

	private boolean besideWall(int x, int y, int z) {
		for (int[] d : SIDES) {
			if (!isOpen(x + d[0], y, z + d[1]) && !isOpen(x + d[0], y + 1, z + d[1])) {
				return true;
			}
		}
		return false;
	}

	/** Hiasan kecil: di lantai hanya menempel dinding, supaya tengah jalan lega untuk bertarung. */
	private void decorate() {
		boolean safe = theme == FloorTheme.CRYSTAL, moss = theme == FloorTheme.VERDANT;
		for (int x = 1; x < SIZE - 1; x++) {
			for (int z = 1; z < SIZE - 1; z++) {
				for (int y = 0; y < height - 3; y++) {
					if (!isFree(x, y, z)) {
						continue;
					}
					double roll = hash(x, y + 70, z);
					if (!isOpen(x, y - 1, z) && !isWater(x, y - 1, z)) {
						if (safe ? roll < 0.1 : besideWall(x, y, z) && roll < (moss ? 0.3 : 0.12)) {
							put(x, y, z, (safe && roll < 0.006 ? ModBlocks.CRYSTAL_CLUSTER : safe || moss ? ModBlocks.GLOW_FERN : theme.spike).defaultBlockState());
						}
					} else if (!isOpen(x, y + 1, z) && !safe && roll < (moss ? 0.17 : 0.06)) {
						int length = moss ? 1 + (int) (roll * 1000) % 4 : 1;
						for (int i = 0; i < length && isOpen(x, y - i - 2, z); i++) {
							put(x, y - i, z, moss ? ModBlocks.HANGING_MOSS.defaultBlockState() : theme.spike.defaultBlockState().setValue(SpikeBlock.HANGING, true));
						}
					}
				}
			}
		}
	}

	// ---- Bacaan ----

	private void open(int x, int y, int z) {
		if (inside(x, y, z)) {
			open.set(index(x, y, z));
		}
	}

	private void close(int x, int y, int z) {
		if (inside(x, y, z)) {
			open.clear(index(x, y, z));
		}
	}

	/** Hanya mengisi tempat yang masih kosong. */
	private void put(int x, int y, int z, BlockState state) {
		if (isOpen(x, y, z)) {
			props.putIfAbsent(index(x, y, z), state);
		}
	}

	/** Tempat berpijak terendah di kolom ini, -1 = tidak ada. */
	private int floorAt(int x, int z) {
		for (int y = 0; y < height - 3; y++) {
			if (isOpen(x, y, z) && isOpen(x, y + 1, z)) {
				return y;
			}
		}
		return -1;
	}

	private int ceiling(int x, int y, int z) {
		while (y >= 0 && isOpen(x, y + 1, z)) {
			y++;
		}
		return y;
	}

	private int index(BlockPos p) {
		return index(p.getX(), p.getY(), p.getZ());
	}

	private int index(int x, int y, int z) {
		return ((y - LOW) * SIZE + z) * SIZE + x;
	}

	private boolean inside(int x, int y, int z) {
		return x >= 0 && x < SIZE && z >= 0 && z < SIZE && y >= LOW && y < LOW + height + EXTRA;
	}

	boolean isOpen(int x, int y, int z) {
		return inside(x, y, z) && open.get(index(x, y, z));
	}

	/** Bisa diinjak dan dicapai dari titik masuk. */
	boolean isReachable(int x, int y, int z) {
		return inside(x, y, z) && reachable.get(index(x, y, z));
	}

	/** Isi peta di kolom ini, nilai MapGrid: air, lantai yang bisa dicapai, atau batu. */
	byte ground(int x, int z) {
		for (int y = LOW; y < LOW + height; y++) {
			if (isWater(x, y, z)) {
				return MapGrid.POOL;
			}
			if (isReachable(x, y, z)) {
				return MapGrid.FLOOR;
			}
		}
		return MapGrid.ROCK;
	}

	/** Kosong dan tidak ditempati hiasan. */
	boolean isFree(int x, int y, int z) {
		return isOpen(x, y, z) && !props.containsKey(index(x, y, z));
	}

	private boolean isWater(int x, int y, int z) {
		BlockState prop = inside(x, y, z) ? props.get(index(x, y, z)) : null;
		return prop != null && prop.is(Blocks.WATER);
	}

	/** Titik di jalan utama tiap beberapa blok, untuk keliling memotret. */
	List<BlockPos> tour(int every) {
		List<BlockPos> out = new ArrayList<>();
		for (int i = 1; i < route.size(); i++) {
			int a = route.get(i - 1), b = route.get(i);
			Path path = edges.stream().filter(e -> e.a == a && e.b == b || e.a == b && e.b == a).findFirst().orElseThrow().path;
			boolean back = path.x[0] != nodes.get(a).x;
			for (int s = 0; s < path.last(); s += every) {
				int at = back ? path.last() - s : s;
				out.add(new BlockPos((int) path.x[at], Math.max(0, floorAt((int) path.x[at], (int) path.z[at])), (int) path.z[at]));
			}
		}
		return out;
	}

	/** Panjang jalan utama dalam blok, dari pintu masuk sampai ujung lereng. */
	int routeLength() {
		int out = exit == null ? 0 : exit.last();
		for (int i = 1; i < route.size(); i++) {
			out += (int) nodes.get(route.get(i - 1)).distance(nodes.get(route.get(i)).x, nodes.get(route.get(i)).z);
		}
		return out;
	}

	/** Blok di satu titik. Yang tidak bersentuhan dengan ruang terbuka dibiarkan kosong, karena tidak pernah terlihat. */
	BlockState blockAt(int x, int y, int z) {
		int at = index(x, y, z);
		if (!shell.get(at)) {
			return Blocks.AIR.defaultBlockState();
		}
		BlockState prop = props.get(at);
		if (prop != null) {
			return prop;
		}
		if (isOpen(x, y, z)) {
			return Blocks.AIR.defaultBlockState();
		}
		// Bercak mengelompok, bukan titik acak: noda besar dulu, lalu urat menyala di dalamnya
		double patch = noise(x + 300, y, z, 6), roll = hash(x, y, z);
		if (isOpen(x, y + 1, z)) {
			return (patch > 0.66 && theme != FloorTheme.CRYSTAL ? theme.variant : theme.floor).defaultBlockState();
		}
		boolean glow = roll < (patch > 0.55 ? 0.1 : 0.015);
		Block block = glow ? theme.glow : patch > 0.5 ? theme.variant : theme.rock;
		return block.defaultBlockState();
	}

	private BitSet grown() {
		BitSet out = open;
		for (int step : new int[] {1, SIZE, SIZE * SIZE}) {
			BitSet from = out;
			out = (BitSet) from.clone();
			for (int i = from.nextSetBit(0); i >= 0; i = from.nextSetBit(i + 1)) {
				out.set(Math.max(0, i - step));
				out.set(i + step);
			}
		}
		props.keySet().forEach(out::set);
		return out;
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
