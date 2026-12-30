package com.mineadd.hydra;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Random;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Gua biasa: ruangan besar yang letaknya diacak di sekitar petak renggang, disambung lorong berkelok. Pohon rentang acak
 * menjamin semua ruangan terhubung. Lantainya campuran halus dari ketinggian ruangan dan lorong, jadi selalu bisa dijalani.
 */
final class HydraCaves extends HydraShape {
	private static final int LOW = 66, RISE = 34;

	record Room(double x, double y, double z, double r, double h, double[] lobes, double pool) {}

	/** Garis tengah lorong, satu titik tiap dua blok. */
	private record Tunnel(int a, int b, double[] x, double[] y, double[] z, double[] r, double h) {}

	private final HydraZone zone;
	private final int cells;
	private final Room[] rooms;
	private final List<Tunnel> tunnels = new ArrayList<>();
	private final List<Tunnel> route = new ArrayList<>();
	private List<BlockPos> chests;
	private List<Gate> gates;
	/** Ruangan yang lantainya berlubang turun. */
	private int last;
	/** Lorong route[i] dilalui dari b ke a. */
	private final List<Boolean> backwards = new ArrayList<>();

	HydraCaves(long worldSeed, int floor) {
		super(worldSeed, floor);
		zone = HydraFloors.zone(floor);
		cells = Math.max(4, (int) (size / HydraFloors.spacing(floor)));
		Random random = new Random(seed);
		double step = (double) size / cells;
		rooms = new Room[cells * cells];
		for (int i = 0; i < rooms.length; i++) {
			double x = (i % cells + 0.5 + (random.nextDouble() - 0.5) * 0.26) * step - size / 2.0, z = (i / cells + 0.5 + (random.nextDouble() - 0.5) * 0.26) * step - size / 2.0;
			// Sebagian kecil saja yang raksasa, supaya masuk ke sana terasa berbeda
			double r = step * (0.16 + 0.17 * Math.pow(random.nextDouble(), 0.7));
			double y = LOW + noise((int) x, 7, (int) z, (int) (step * 3.5)) * RISE;
			double[] lobes = new double[6];
			for (int k = 0; k < 2; k++) {
				double a = random.nextDouble() * Math.PI * 2;
				lobes[k * 3] = x + Math.cos(a) * r * 0.5;
				lobes[k * 3 + 1] = z + Math.sin(a) * r * 0.5;
				lobes[k * 3 + 2] = r * (0.5 + random.nextDouble() * 0.2);
			}
			rooms[i] = new Room(x, Math.floor(y), z, r, 12 + r * 1.05 + random.nextDouble() * r * 0.5, lobes, random.nextDouble() < zone.poolShare ? 0.5 : 0);
		}
		connect(random, step);
		int from = random.nextInt(cells) * cells;
		start = BlockPos.containing(rooms[from].x, rooms[from].y, rooms[from].z);
		choose(from);
	}

	private void connect(Random random, double step) {
		List<int[]> links = new ArrayList<>();
		for (int i = 0; i < rooms.length; i++) {
			if (i % cells < cells - 1) {
				links.add(new int[] {i, i + 1});
			}
			if (i / cells < cells - 1) {
				links.add(new int[] {i, i + cells});
			}
		}
		Collections.shuffle(links, random);
		int[] group = new int[rooms.length];
		Arrays.setAll(group, i -> i);
		for (int[] link : links) {
			int a = root(group, link[0]), b = root(group, link[1]);
			if (a != b || random.nextInt(100) < 24) {
				group[a] = b;
				tunnels.add(tunnel(link[0], link[1], random, step));
			}
		}
	}

	private static int root(int[] group, int i) {
		while (group[i] != i) {
			i = group[i] = group[group[i]];
		}
		return i;
	}

	private Tunnel tunnel(int ia, int ib, Random random, double step) {
		Room a = rooms[ia], b = rooms[ib];
		double length = Math.hypot(b.x - a.x, b.z - a.z), sx = -(b.z - a.z) / length, sz = (b.x - a.x) / length;
		double w1 = (random.nextDouble() * 2 - 1) * step * 0.16, w2 = (random.nextDouble() * 2 - 1) * step * 0.1, wide = 4.6 + random.nextDouble() * 3 + zone.ordinal() * 0.25;
		// Tanjakannya dimulai di dalam ruangan, jadi tidak pernah curam
		double from = a.r * 0.5 / length, to = 1 - b.r * 0.5 / length;
		int n = (int) Math.ceil(length / 2);
		double[] x = new double[n + 1], y = new double[n + 1], z = new double[n + 1], r = new double[n + 1];
		for (int i = 0; i <= n; i++) {
			double t = (double) i / n, side = Math.sin(Math.PI * t) * w1 + Math.sin(2 * Math.PI * t) * w2;
			x[i] = a.x + (b.x - a.x) * t + sx * side;
			z[i] = a.z + (b.z - a.z) * t + sz * side;
			y[i] = Mth.lerp(Mth.smoothstep((float) Math.clamp((t - from) / (to - from), 0, 1)), a.y, b.y);
			r[i] = wide + (noise((int) x[i], 30, (int) z[i], 9) - 0.5) * 3.4;
		}
		return new Tunnel(ia, ib, x, y, z, r, 10 + random.nextDouble() * 9);
	}

	/** Lubang turun ditaruh di ruangan yang jalannya kira-kira selebar lantainya: cukup jauh, tapi tidak memutari semuanya. */
	private void choose(int from) {
		int[] before = new int[rooms.length], far = new int[rooms.length];
		Arrays.fill(before, -1);
		Arrays.fill(far, -1);
		far[from] = 0;
		ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(from));
		while (!queue.isEmpty()) {
			int at = queue.poll();
			for (int i = 0; i < tunnels.size(); i++) {
				Tunnel t = tunnels.get(i);
				int next = t.a == at ? t.b : t.b == at ? t.a : -1;
				if (next >= 0 && far[next] < 0) {
					far[next] = far[at] + 1;
					before[next] = i;
					queue.add(next);
				}
			}
		}
		int target = cells, to = from;
		for (int i = 0; i < rooms.length; i++) {
			if (Math.abs(far[i] - target) < Math.abs(far[to] - target)) {
				to = i;
			}
		}
		if (HydraFloors.isGuarded(floor)) {
			// Arena bos: ruangan paling lega di lantai ini. Tengahnya selalu kering
			Room r = rooms[to];
			arena = (double) size / cells * 0.42;
			rooms[to] = new Room(r.x, r.y, r.z, arena, (16 + arena * 0.8) * HydraDen.height(zone), r.lobes, HydraDen.hasMoat(zone) ? 0.5 : 0);
		}
		last = to;
		exit = BlockPos.containing(rooms[to].x, rooms[to].y - (arena > 0 ? HydraDen.sink(zone) : 0), rooms[to].z);
		if (arena > 0) {
			Room home = rooms[to];
			// Arahnya diambil di tepi arena, karena lorongnya berkelok sesudah itu
			den = new HydraDen(this, zone, tunnels.stream().filter(t -> t.a == last || t.b == last).mapToDouble(t -> {
				int n = t.x.length, i = 0;
				while (i < n - 1 && Math.hypot(t.x[t.a == last ? i : n - 1 - i] - home.x, t.z[t.a == last ? i : n - 1 - i] - home.z) < arena) {
					i++;
				}
				i = t.a == last ? i : n - 1 - i;
				return Math.atan2(t.z[i] - home.z, t.x[i] - home.x);
			}).toArray());
		}
		for (int at = to; at != from; ) {
			Tunnel t = tunnels.get(before[at]);
			route.addFirst(t);
			backwards.addFirst(t.a == at);
			at = t.a == at ? t.b : t.a;
		}
	}

	/** Ruangan terluas di jalan utama. */
	Room widest() {
		return route.stream().flatMap(t -> Stream.of(rooms[t.a], rooms[t.b])).max(Comparator.comparingDouble(Room::r)).orElseThrow();
	}

	/** Kebanyakan di ruangan yang tidak dilewati jalan utama, jadi menjelajah ada hasilnya. */
	@Override
	synchronized List<BlockPos> chests() {
		if (chests == null) {
			chests = new ArrayList<>();
			Set<Integer> passed = new HashSet<>();
			route.forEach(t -> passed.addAll(List.of(t.a, t.b)));
			for (int i = 0; i < rooms.length; i++) {
				if (hash(i, 980, 0) < (passed.contains(i) ? 0.15 : 0.55)) {
					Room r = rooms[i];
					double angle = hash(i, 981, 0) * Math.PI * 2;
					// Dari tepi ruangan ke tengah, sampai ketemu lantai kering
					for (double out = 0.85; out > 0.3; out -= 0.1) {
						int x = (int) (r.x + Math.cos(angle) * r.r * out), z = (int) (r.z + Math.sin(angle) * r.r * out);
						Column c = area(x, z, x, z).column(x, z);
						if (c.floor > 0 && c.pool < c.floor && !c.hole && c.isOpen(c.floor + 1) && Math.hypot(x - start.getX(), z - start.getZ()) > 20 && Math.hypot(x - exit.getX(), z - exit.getZ()) > HOLE + 4) {
							chests.add(new BlockPos(x, c.floor, z));
							break;
						}
					}
				}
			}
		}
		return chests;
	}

	/** Satu di tiap lorong yang bermuara di arena, di tempatnya yang paling sempit dan rata. */
	@Override
	synchronized List<Gate> gates() {
		if (gates == null) {
			gates = new ArrayList<>();
			if (arena > 0) {
				int reach = (int) arena + 48;
				Area area = area(exit.getX() - reach, exit.getZ() - reach, exit.getX() + reach, exit.getZ() + reach);
				tunnels.stream().filter(t -> t.a == last || t.b == last).forEach(t -> gates.add(gate(area, t)));
			}
		}
		return gates;
	}

	private Gate gate(Area area, Tunnel t) {
		Room from = rooms[last], to = rooms[t.a == last ? t.b : t.a];
		boolean alongX = Math.abs(to.x - from.x) > Math.abs(to.z - from.z);
		int out = (alongX ? to.x > from.x : to.z > from.z) ? 1 : -1;
		Gate best = null;
		double least = 1e9;
		for (int i = 0; i < t.x.length; i++) {
			int x = Mth.floor(t.x[i]), z = Mth.floor(t.z[i]);
			double far = Math.hypot(x - from.x, z - from.z);
			int y = area.column(x, z).floor;
			if (far < arena + 1 || far > arena + 18 || y < 0) {
				continue;
			}
			Gate g = new Gate(new BlockPos(x, y, z), alongX, out, t == route.getLast());
			double cost = (far - arena) * 0.3;
			for (int side = -18; side <= 18; side++) {
				BlockPos p = g.place(side, 6, 0);
				cost += area.column(p.getX(), p.getZ()).isOpen(p.getY()) ? 1 : 0;
			}
			for (int away = -8; away <= 8; away += 4) {
				BlockPos p = g.place(0, 0, away);
				cost += Math.abs(area.column(p.getX(), p.getZ()).floor - y) * 2;
			}
			// Lorongnya harus terus lurus ke luar dan rata sampai ujung pelataran, tidak berbelok ke balik temboknya
			for (int k = 1; k <= 7; k++) {
				int j = t.a == last ? i + k : i - k;
				if (j < 0 || j >= t.x.length) {
					break;
				}
				double side = Math.abs(alongX ? t.z[j] - z : t.x[j] - x);
				cost += Math.max(0, side - 3) * 3;
				if (k >= 5) {
					cost += Math.max(0, Math.abs(area.column(Mth.floor(t.x[j]), Mth.floor(t.z[j])).floor - y) - 1) * 8;
				}
			}
			if (cost < least) {
				least = cost;
				best = g;
			}
		}
		return best;
	}

	@Override
	List<BlockPos> route() {
		List<BlockPos> out = new ArrayList<>();
		for (int i = 0; i < route.size(); i++) {
			Tunnel t = route.get(i);
			for (int s = 0; s < t.x.length; s++) {
				int at = backwards.get(i) ? t.x.length - 1 - s : s;
				out.add(BlockPos.containing(t.x[at], t.y[at], t.z[at]));
			}
		}
		return out;
	}

	@Override
	List<BlockPos> markers(int x0, int z0, int x1, int z1) {
		List<BlockPos> out = new ArrayList<>();
		for (Tunnel t : route) {
			for (int i = 3; i < t.x.length - 1; i += 5) {
				// Selang-seling di kiri dan kanan jalan
				double dx = t.x[i + 1] - t.x[i], dz = t.z[i + 1] - t.z[i], side = (i % 2 == 0 ? 0.62 : -0.62) * t.r[i] / Math.hypot(dx, dz);
				BlockPos p = BlockPos.containing(t.x[i] - dz * side, t.y[i], t.z[i] + dx * side);
				if (p.getX() >= x0 && p.getX() <= x1 && p.getZ() >= z0 && p.getZ() <= z1) {
					out.add(p);
				}
			}
		}
		return out;
	}

	@Override
	Area area(int x0, int z0, int x1, int z1) {
		List<Room> nearRooms = Arrays.stream(rooms).filter(r -> r.x > x0 - r.r * 1.6 - 8 && r.x < x1 + r.r * 1.6 + 8 && r.z > z0 - r.r * 1.6 - 8 && r.z < z1 + r.r * 1.6 + 8).toList();
		// Titik lorong yang dekat saja: {x, y, z, r, tinggi}
		List<double[]> points = new ArrayList<>();
		for (Tunnel t : tunnels) {
			for (int i = 0; i < t.x.length; i++) {
				double reach = t.r[i] * 1.5 + 8;
				if (t.x[i] > x0 - reach && t.x[i] < x1 + reach && t.z[i] > z0 - reach && t.z[i] < z1 + reach) {
					points.add(new double[] {t.x[i], t.y[i], t.z[i], t.r[i], t.h});
				}
			}
		}
		return (x, z) -> column(x, z, nearRooms, points);
	}

	private Column column(int x, int z, List<Room> nearRooms, List<double[]> points) {
		Column c = new Column();
		double px = x + 0.5 + (noise(x, 1, z, 13) - 0.5) * 7, pz = z + 0.5 + (noise(x, 2, z, 13) - 0.5) * 7;
		// t = jarak dibagi jari-jari: di bawah 1 berarti di dalam
		double sum = 0, level = 0, path = 9, pathR = 0, pathH = 0, room = 9, dip = 0;
		Room in = null;
		for (Room r : nearRooms) {
			double t = Math.hypot(px - r.x, pz - r.z) / (r.r * 0.86);
			for (int k = 0; k < 6; k += 3) {
				t = Math.min(t, Math.hypot(px - r.lobes[k], pz - r.lobes[k + 1]) / r.lobes[k + 2]);
			}
			double w = weight(t);
			sum += w;
			level += w * r.y;
			if (t < room) {
				room = t;
				in = r;
			}
		}
		double nearest = 0, nearestY = 999;
		for (double[] p : points) {
			double t = Math.hypot(px - p[0], pz - p[2]) / p[3], w = weight(t);
			// Hanya titik terdekat yang dihitung untuk lantai, supaya lorong yang panjang tidak menang jumlah
			if (w > nearest) {
				nearest = w;
				nearestY = p[1];
			}
			if (t < path) {
				path = t;
				pathR = p[3];
				pathH = p[4];
			}
		}
		sum += nearest;
		level += nearest == 0 ? 0 : nearest * nearestY;
		c.clear = path > 1.35 && Math.hypot(x - start.getX(), z - start.getZ()) > 12 && Math.hypot(x - exit.getX(), z - exit.getZ()) > Math.max(12, arena * 0.67);
		if (sum <= 0) {
			if (den != null) {
				den.carve(c, x, z);
			}
			return c;
		}
		level /= sum;
		// Cekungan hanya di tempat yang tepinya setinggi ruangan. Lorong yang menurun di dekatnya akan membuat cairannya bocor
		boolean basin = in != null && in.pool > 0 && room < 1 && nearestY > in.y - 1;
		double shore = zone.poolShare == 1 ? 1 : 1.3;
		if (basin && room < (arena > 0 && in == rooms[last] ? 0.99 : 0.9) && path > shore) {
			boolean moat = arena > 0 && in == rooms[last];
			dip = Math.min(1, (path - shore) * 3) * Math.min(1, moat ? (0.99 - room) * 12 : (0.9 - room) * 4) * (moat ? Math.min(1, (Math.hypot(x + 0.5 - in.x, z + 0.5 - in.z) / arena - 0.65) * 9) * (3 + noise(x, 9, z, 11) * 3)
					: noise(x, 9, z, 11) * 9 - (zone.poolShare == 1 ? 0.5 : 2));
			dip = Math.min(dip, nearestY - in.y + 1);
		}
		int ground = Mth.floor(level + noise(x, 20, z, 8) * 1.9 * Math.min(1, path));
		if (basin) {
			ground = dip >= 1 ? Mth.floor(in.y - dip) : Math.max(ground, (int) in.y);
		}
		for (int i = 0; i < 2; i++) {
			boolean tunnel = i == 1;
			double t = tunnel ? path : room, r = tunnel ? pathR : in == null ? 1 : in.r * 0.8, h = tunnel ? pathH : in == null ? 0 : in.h;
			for (int y = ground; t < 1.6 && y < ground + h && y < HEIGHT - 8; y++) {
				double u = (y - ground) / h, wide = u < 0.35 ? 0.86 + 0.4 * u : Math.sqrt(Math.max(0, 1 - Math.pow((u - 0.35) / 0.66, 2)));
				if (t * r < r * wide + (noise(x, y + 60, z, 6) - 0.5) * (tunnel ? 2.4 : 4) + (noise(x, y * 2 + 700, z, 15) - 0.5) * (tunnel ? 2 : Math.min(13, r * 0.45))) {
					c.open(y);
				}
			}
		}
		while (ground < HEIGHT - 8 && !c.isOpen(ground) && ground < level + 6) {
			ground++;
		}
		c.floor = c.isOpen(ground) ? ground : -1;
		if (dip >= 1 && c.floor >= 0 && c.floor < in.y) {
			c.pool = (int) in.y - 1;
		}
		if (den != null) {
			den.carve(c, x, z);
		}
		dig(c, x, z);
		return c;
	}

	private static double weight(double t) {
		double w = Math.max(0, 1.5 - t);
		return w * w * w;
	}
}
