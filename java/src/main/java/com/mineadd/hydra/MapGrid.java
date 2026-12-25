package com.mineadd.hydra;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.BitSet;

/**
 * Peta satu lantai: petak-petak kasar yang dihitung server dari rumus lantainya, dan daerah yang sudah dijelajahi pemain.
 * Dipakai server dan client dengan hitungan yang sama, jadi daerah yang terbuka tidak perlu dikirim terus-menerus.
 */
public final class MapGrid {
	public static final byte ROCK = 0, FLOOR = 1, POOL = 2;
	/** Paling banyak petak di satu sisi. Lantai yang lebih lebar memakai petak yang lebih besar. */
	private static final int MOST = 380;
	private static final int PATCH = 24;

	/** Lebar satu petak dalam blok, dan petak di satu sisi. */
	public final int cell, width;
	private final int low;
	public final byte[] cells;

	public MapGrid(int size, byte[] cells) {
		int whole = size + 48;
		cell = Math.max(4, (whole + MOST - 1) / MOST);
		width = whole / cell + 1;
		low = -whole / 2;
		this.cells = cells == null ? new byte[width * width] : cells;
	}

	/** Petak di koordinat lokal lantai ini. Bisa di luar 0 sampai width. */
	public int at(double local) {
		return (int) Math.floor((local - low) / cell);
	}

	/** Tengah petak, koordinat lokal. */
	public int local(int at) {
		return low + at * cell + cell / 2;
	}

	public boolean isOpen(int x, int z) {
		return x >= 0 && x < width && z >= 0 && z < width && cells[z * width + x] != ROCK;
	}

	private int patches() {
		return width * cell / PATCH + 1;
	}

	public boolean isExplored(BitSet explored, int x, int z) {
		return explored.get(z * cell / PATCH * patches() + x * cell / PATCH);
	}

	/** Buka daerah di sekitar titik ini. @return ada yang baru */
	public boolean explore(BitSet explored, double localX, double localZ) {
		int reach = cell > 4 ? 72 : 44, side = patches();
		boolean fresh = false;
		for (int px = 0; px < side; px++) {
			for (int pz = 0; pz < side; pz++) {
				double dx = low + (px + 0.5) * PATCH - localX, dz = low + (pz + 0.5) * PATCH - localZ;
				if (dx * dx + dz * dz < reach * reach && !explored.get(pz * side + px)) {
					explored.set(pz * side + px);
					fresh = true;
				}
			}
		}
		return fresh;
	}

	/** Jarak jalan kaki dari tiap petak ke tujuan, dalam sepersepuluh petak. -1 = tidak tersambung. */
	public int[] distances(double goalX, double goalZ) {
		int[] far = new int[cells.length];
		Arrays.fill(far, -1);
		int goal = nearest(goalX, goalZ);
		if (goal < 0) {
			return far;
		}
		// Lurus 10, miring 14: tiap petak bisa diperbaiki lagi, sampai tidak ada yang lebih pendek
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		far[goal] = 0;
		queue.add(goal);
		while (!queue.isEmpty()) {
			int at = queue.poll(), x = at % width, z = at / width;
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (!isOpen(x + dx, z + dz) || dx != 0 && dz != 0 && (!isOpen(x + dx, z) || !isOpen(x, z + dz))) {
						continue;
					}
					int next = at + dz * width + dx, cost = far[at] + (dx != 0 && dz != 0 ? 14 : 10) + (edge(x + dx, z + dz) ? 6 : 0);
					if (far[next] < 0 || cost < far[next]) {
						far[next] = cost;
						queue.add(next);
					}
				}
			}
		}
		return far;
	}

	/** Sedikit lebih mahal di tepi dinding, supaya jalannya lewat tengah lorong. */
	private boolean edge(int x, int z) {
		return !isOpen(x + 1, z) || !isOpen(x - 1, z) || !isOpen(x, z + 1) || !isOpen(x, z - 1);
	}

	/** Petak terbuka terdekat dari titik ini, -1 kalau semuanya batu. */
	public int nearest(double localX, double localZ) {
		int x = at(localX), z = at(localZ);
		for (int r = 0; r < 12; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) == r && isOpen(x + dx, z + dz)) {
						return (z + dz) * width + x + dx;
					}
				}
			}
		}
		return -1;
	}

	/** Petak berikutnya menuju tujuan, petak itu sendiri kalau sudah sampai. */
	public int next(int[] far, int at) {
		int best = at, x = at % width, z = at / width;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (isOpen(x + dx, z + dz) && (dx == 0 || dz == 0 || isOpen(x + dx, z) && isOpen(x, z + dz))) {
					int to = at + dz * width + dx;
					if (far[to] >= 0 && far[to] < far[best]) {
						best = to;
					}
				}
			}
		}
		return best;
	}

	static MapGrid of(HydraShape shape) {
		MapGrid grid = new MapGrid(shape.size, null);
		for (int z0 = 0; z0 < grid.width; z0 += 24) {
			for (int x0 = 0; x0 < grid.width; x0 += 24) {
				int x1 = Math.min(grid.width, x0 + 24) - 1, z1 = Math.min(grid.width, z0 + 24) - 1;
				HydraShape.Area area = shape.area(grid.local(x0), grid.local(z0), grid.local(x1), grid.local(z1));
				for (int z = z0; z <= z1; z++) {
					for (int x = x0; x <= x1; x++) {
						HydraShape.Column c = area.column(grid.local(x), grid.local(z));
						if (c.floor > 0 && c.isOpen(c.floor + 1)) {
							grid.cells[z * grid.width + x] = c.pool >= c.floor ? POOL : FLOOR;
						}
					}
				}
			}
		}
		return grid;
	}
}
