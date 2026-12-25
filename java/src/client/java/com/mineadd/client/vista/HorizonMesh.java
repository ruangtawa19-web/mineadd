package com.mineadd.client.vista;

import com.mineadd.vista.Places;
import com.mineadd.vista.Relief;
import com.mineadd.vista.Sketch;
import com.mineadd.vista.Skyline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

/** Menyusun potongan-potongan cakrawala: tanah dengan petak yang makin besar makin jauh, dan bangunan blok demi blok. */
final class HorizonMesh {
	/** Satu potongan siap unggah. memory = penyimpanannya, dilepas bersama mesh. */
	record Part(MeshData mesh, AABB bounds, ByteBufferBuilder memory) {
		void close() {
			mesh.close();
			memory.close();
		}
	}

	private static final int CELLS = 32, ROOT = 2048, REACH = 6;
	private static final int FINEST = 2;
	/** Alpha penuh = shader memberi bintik per blok. */
	private static final int GRAIN = 0xFF000000;
	/** Bangunan dikelompokkan per kotak selebar ini. */
	private static final int GROUP = 4;

	private final BlockTint tint;
	private final BlockPos origin;
	private final Consumer<Part> out;

	HorizonMesh(BlockTint tint, BlockPos origin, Consumer<Part> out) {
		this.tint = tint;
		this.origin = origin;
		this.out = out;
	}

	/** Bagi tanah menjadi kotak; yang dekat dengan garis di antara titik-titik ini dibelah terus sampai petaknya halus. */
	void land(List<BlockPos> watched, List<Runnable> jobs) {
		int cx = Math.floorDiv(origin.getX(), ROOT), cz = Math.floorDiv(origin.getZ(), ROOT);
		for (int x = cx - REACH; x <= cx + REACH; x++) {
			for (int z = cz - REACH; z <= cz + REACH; z++) {
				split(x * ROOT, z * ROOT, ROOT, watched, jobs);
			}
		}
	}

	private void split(int x, int z, int size, List<BlockPos> watched, List<Runnable> jobs) {
		int step = size / CELLS;
		if (step > FINEST && distance(x, z, size, watched) < size * 2.2) {
			int half = size / 2;
			split(x, z, half, watched, jobs);
			split(x + half, z, half, watched, jobs);
			split(x, z + half, half, watched, jobs);
			split(x + half, z + half, half, watched, jobs);
			return;
		}
		jobs.add(() -> tile(x, z, size, step));
	}

	private static double distance(int x, int z, int size, List<BlockPos> watched) {
		BlockPos a = watched.getFirst(), b = watched.getLast();
		double best = Double.MAX_VALUE;
		for (int i = 0; i <= 8; i++) {
			double px = a.getX() + (b.getX() - a.getX()) * i / 8.0, pz = a.getZ() + (b.getZ() - a.getZ()) * i / 8.0;
			best = Math.min(best, Math.hypot(Math.max(0, Math.max(x - px, px - x - size)), Math.max(0, Math.max(z - pz, pz - z - size))));
		}
		return best;
	}

	private void tile(int x0, int z0, int size, int step) {
		Skyline skyline = new Skyline(step);
		Skyline.Cell[][] cells = new Skyline.Cell[CELLS + 2][CELLS + 2];
		int low = Integer.MAX_VALUE, high = 0;
		for (int i = 0; i < CELLS + 2; i++) {
			for (int j = 0; j < CELLS + 2; j++) {
				cells[i][j] = skyline.at(x0 + (i - 1) * step, z0 + (j - 1) * step);
				low = Math.min(low, cells[i][j].height());
				high = Math.max(high, cells[i][j].height());
			}
		}
		try (Pencil p = new Pencil()) {
			for (int j = 1; j <= CELLS; j++) {
				for (int i = 1; i <= CELLS; i++) {
					Skyline.Cell c = cells[i][j];
					float x = x0 + (i - 1) * step, z = z0 + (j - 1) * step, y = top(c);
					p.face(Direction.UP, i, x, y, z, x + step, y, z + step, vary(tint.of(c.top(), Direction.UP), (int) x, (int) z, step, c));
					side(p, Direction.NORTH, i, c, cells[i][j - 1], j == 1, x, z, step);
					side(p, Direction.SOUTH, i, c, cells[i][j + 1], j == CELLS, x, z, step);
					side(p, Direction.WEST, i, c, cells[i - 1][j], i == 1, x, z, step);
					side(p, Direction.EAST, i, c, cells[i + 1][j], i == CELLS, x, z, step);
				}
			}
			p.finish(new AABB(x0, low - step * 2 - 8, z0, x0 + size, high + 2, z0 + size));
		}
	}

	/** Permukaan digambar sedikit di bawah yang sungguhan, supaya tidak menembus rumput asli di dekat kamera. */
	private static float top(Skyline.Cell c) {
		return c.height() + (c.top().getFluidState().isSource() ? 0.85f : 0.95f);
	}

	private void side(Pencil p, Direction way, int column, Skyline.Cell c, Skyline.Cell next, boolean border, float x, float z, int step) {
		// Di tepi kotak, tetangganya bisa memakai petak berukuran lain, jadi sisinya diperpanjang menutup celah
		float y = top(c), down = Math.min(top(next), border ? y - step * 1.5f - 3 : y);
		if (down >= y) {
			return;
		}
		int color = tint.of(c.under(), way), edge = BlockTint.scale(tint.of(c.top(), Direction.UP), way.getAxis() == Direction.Axis.X ? 0.6f : 0.8f);
		int mixed = y - down <= 2.5f && c.under() != c.top() ? mix(color, edge) : color;
		p.face(way, column, x, down, z, x + step, y, z + step, vary(mixed, (int) x, (int) z, step, c));
	}

	private static int mix(int a, int b) {
		return ((a & 0xFEFEFE) >> 1) + ((b & 0xFEFEFE) >> 1);
	}

	/** Petak besar di kejauhan sedikit berbeda terangnya. Petak kecil dibiarkan sama supaya bisa digabung; shader yang membuat bintiknya. */
	private static int vary(int rgb, int x, int z, int step, Skyline.Cell c) {
		boolean water = c.top().getFluidState().isSource();
		return water ? rgb : GRAIN | (step < 16 ? rgb : BlockTint.scale(rgb, 0.95f + 0.08f * (float) Relief.hash(x, z, 70)));
	}

	void buildings(Places place) {
		Sketch sketch = place.sketch();
		Map<Long, List<Long>> groups = new HashMap<>();
		for (long key : sketch.sections.keySet()) {
			groups.computeIfAbsent((long) Math.floorDiv(SectionPos.x(key), GROUP) << 32 | Math.floorDiv(SectionPos.z(key), GROUP) & 0xFFFFFFFFL, k -> new ArrayList<>()).add(key);
		}
		for (List<Long> group : groups.values()) {
			try (Pencil p = new Pencil()) {
				AABB bounds = null;
				for (long key : group) {
					int x0 = SectionPos.sectionToBlockCoord(SectionPos.x(key)), y0 = SectionPos.sectionToBlockCoord(SectionPos.y(key)), z0 = SectionPos.sectionToBlockCoord(SectionPos.z(key));
					section(p, sketch, sketch.sections.get(key), x0, y0, z0);
					AABB box = new AABB(x0, y0, z0, x0 + 16, y0 + 16, z0 + 16);
					bounds = bounds == null ? box : bounds.minmax(box);
				}
				p.finish(bounds);
			}
		}
	}

	private void section(Pencil p, Sketch sketch, BlockState[] blocks, int x0, int y0, int z0) {
		for (int i = 0; i < 4096; i++) {
			BlockState state = blocks[i];
			if (state == null || state.isAir()) {
				continue;
			}
			int x = x0 + (i & 15), y = y0 + (i >> 8), z = z0 + (i >> 4 & 15);
			if (y < Relief.SEA - 2) {
				continue;
			}
			float from = 0, to = 1;
			if (state.getBlock() instanceof StairBlock) {
				from = state.getValue(StairBlock.HALF) == Half.TOP ? 0.5f : 0;
				to = from + 0.5f;
			} else if (state.getBlock() instanceof SlabBlock) {
				from = state.getValue(SlabBlock.TYPE) == SlabType.TOP ? 0.5f : 0;
				to = state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM ? 0.5f : 1;
			} else if (state.getFluidState().isSource()) {
				to = 0.88f;
			} else if (!fills(state)) {
				continue;
			}
			for (Direction way : Direction.values()) {
				BlockState next = sketch.get(x + way.getStepX(), y + way.getStepY(), z + way.getStepZ());
				// AIR yang sengaja digambar = bagian dalam bangunan, tidak terlihat dari luar
				boolean cut = way == Direction.UP ? to < 1 : way == Direction.DOWN && from > 0;
				if (way == Direction.DOWN && !cut && next == null && y <= 72 || !cut && next != null && (next.isAir() || fills(next))) {
					continue;
				}
				float low = way == Direction.UP ? y + to : y + from, high = way == Direction.DOWN ? low : y + to;
				p.face(way, i & 15, x, low, z, x + 1, high, z + 1, GRAIN | tint.of(state, way));
			}
		}
	}

	private static boolean fills(BlockState state) {
		return state.getBlock() instanceof LeavesBlock || state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	private static final class Face {
		final float x0, y0, z0, y1;
		final int color;
		float x1, z1;

		Face(float x0, float y0, float z0, float x1, float y1, float z1, int color) {
			this.x0 = x0;
			this.y0 = y0;
			this.z0 = z0;
			this.x1 = x1;
			this.y1 = y1;
			this.z1 = z1;
			this.color = color;
		}
	}

	/** Menulis segi empat berwarna ke satu potongan. */
	private final class Pencil implements AutoCloseable {
		private final ByteBufferBuilder memory = new ByteBufferBuilder(1 << 16);
		private final BufferBuilder lines = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		/** Sisi terakhir yang belum ditulis: per arah, dan per kolom untuk sisi yang memanjang ke z. */
		private final Face[][] open = new Face[6][CELLS + 1];
		private boolean handed;

		/** Tambah satu sisi. Kalau menyambung lurus dengan sisi sebelumnya dan warnanya sama, keduanya digabung. */
		void face(Direction way, int column, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
			boolean alongZ = way.getAxis() == Direction.Axis.X;
			int slot = alongZ ? column : 0;
			Face last = open[way.ordinal()][slot];
			if (last != null && last.color == color && last.y0 == y0 && last.y1 == y1
					&& (alongZ ? last.x0 == x0 && last.z1 == z0 : last.z0 == z0 && last.x1 == x0)) {
				last.x1 = x1;
				last.z1 = z1;
				return;
			}
			if (last != null) {
				write(way, last);
			}
			open[way.ordinal()][slot] = new Face(x0, y0, z0, x1, y1, z1, color);
		}

		private void write(Direction way, Face f) {
			if (way.getAxis() == Direction.Axis.Y) {
				quad(way, f.x0, f.y0, f.z0, f.x1, f.z1, f.color);
			} else {
				side(way, f.x0, f.y0, f.z0, f.x1, f.y1, f.z1, f.color);
			}
		}

		private void point(float x, float y, float z, int rgb) {
			lines.addVertex(x - origin.getX(), y - origin.getY(), z - origin.getZ()).setColor(rgb);
		}

		private void quad(Direction way, float x0, float y, float z0, float x1, float z1, int rgb) {
			boolean up = way == Direction.UP;
			point(x0, y, up ? z0 : z1, rgb);
			point(x0, y, up ? z1 : z0, rgb);
			point(x1, y, up ? z1 : z0, rgb);
			point(x1, y, up ? z0 : z1, rgb);
		}

		private void side(Direction way, float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
			float ax, az, bx, bz;
			switch (way) {
				case NORTH -> {
					ax = x1;
					bx = x0;
					az = bz = z0;
				}
				case SOUTH -> {
					ax = x0;
					bx = x1;
					az = bz = z1;
				}
				case WEST -> {
					ax = bx = x0;
					az = z0;
					bz = z1;
				}
				default -> {
					ax = bx = x1;
					az = z1;
					bz = z0;
				}
			}
			point(ax, y1, az, rgb);
			point(ax, y0, az, rgb);
			point(bx, y0, bz, rgb);
			point(bx, y1, bz, rgb);
		}

		void finish(AABB bounds) {
			for (Direction way : Direction.values()) {
				for (Face face : open[way.ordinal()]) {
					if (face != null) {
						write(way, face);
					}
				}
			}
			MeshData mesh = lines.build();
			if (mesh != null) {
				handed = true;
				out.accept(new Part(mesh, bounds, memory));
			}
		}

		@Override
		public void close() {
			if (!handed) {
				memory.close();
			}
		}
	}
}
