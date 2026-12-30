package com.mineadd.vista;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Bangunan satu tempat, disimpan sebagai potongan 16x16x16. Tiap bangunan digambar lewat Sketch.Pen dengan koordinatnya sendiri,
 * lalu diputar dan digeser ke tempatnya. Kosong (null) = biarkan tanahnya.
 */
public final class Sketch {
	/** Urutan isi satu potongan: y, z, x. */
	public final Long2ObjectOpenHashMap<BlockState[]> sections = new Long2ObjectOpenHashMap<>();

	public BlockState get(int x, int y, int z) {
		BlockState[] s = sections.get(SectionPos.asLong(x >> 4, y >> 4, z >> 4));
		return s == null ? null : s[(y & 15) << 8 | (z & 15) << 4 | x & 15];
	}

	void set(int x, int y, int z, BlockState state) {
		sections.computeIfAbsent(SectionPos.asLong(x >> 4, y >> 4, z >> 4), k -> new BlockState[4096])[(y & 15) << 8 | (z & 15) << 4 | x & 15] = state;
	}

	/** Titik nol pena ini di dunia, dengan muka bangunan menghadap front. Di koordinat pena, muka selalu menghadap -z. */
	Pen pen(int x, int y, int z, Direction front) {
		return new Pen(x, y, z, switch (front) {
			case EAST -> Rotation.CLOCKWISE_90;
			case SOUTH -> Rotation.CLOCKWISE_180;
			case WEST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		});
	}

	final class Pen {
		private final int ox, oy, oz;
		private final Rotation turn;

		private Pen(int x, int y, int z, Rotation turn) {
			ox = x;
			oy = y;
			oz = z;
			this.turn = turn;
		}

		/** Pena yang sama digeser, masih dalam arah yang sama. */
		Pen at(int x, int y, int z) {
			BlockPos p = world(x, y, z);
			return new Pen(p.getX(), p.getY(), p.getZ(), turn);
		}

		BlockPos world(int x, int y, int z) {
			return new BlockPos(x, y, z).rotate(turn).offset(ox, oy, oz);
		}

		void set(int x, int y, int z, BlockState state) {
			BlockPos p = world(x, y, z);
			Sketch.this.set(p.getX(), p.getY(), p.getZ(), state.rotate(turn));
		}

		void set(int x, int y, int z, Block block) {
			set(x, y, z, block.defaultBlockState());
		}

		BlockState get(int x, int y, int z) {
			BlockPos p = world(x, y, z);
			return Sketch.this.get(p.getX(), p.getY(), p.getZ());
		}

		/** Hanya kalau masih kosong. */
		void fill(int x, int y, int z, BlockState state) {
			BlockState now = get(x, y, z);
			if (now == null || now.isAir()) {
				set(x, y, z, state);
			}
		}

		void box(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
			box(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
		}

		void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					for (int x = x0; x <= x1; x++) {
						set(x, y, z, state);
					}
				}
			}
		}

		void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
			box(x0, y0, z0, x1, y1, z1, Blocks.AIR);
		}

		/** Cakram atau cincin mendatar. inner < 0 = penuh. */
		void disc(double cx, int y, double cz, double r, double inner, Block block) {
			for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) {
				for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) {
					double d = Math.hypot(x - cx, z - cz);
					if (d <= r && d > inner) {
						set(x, y, z, block);
					}
				}
			}
		}

		void stair(int x, int y, int z, Block block, Direction up, boolean flipped) {
			set(x, y, z, stairs(block, up, flipped));
		}

		void slab(int x, int y, int z, Block block, boolean top) {
			set(x, y, z, Sketch.slab(block, top));
		}

		/** Tiang dengan lentera. */
		void lamp(int x, int y, int z) {
			set(x, y, z, Blocks.COBBLESTONE_WALL);
			set(x, y + 1, z, Blocks.SPRUCE_FENCE);
			set(x, y + 2, z, Blocks.SPRUCE_FENCE);
			set(x, y + 3, z, Blocks.LANTERN);
		}
	}

	/** up = arah naiknya tangga. */
	static BlockState stairs(Block block, Direction up, boolean flipped) {
		return block.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, flipped ? Half.TOP : Half.BOTTOM);
	}

	static BlockState slab(Block block, boolean top) {
		return block.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
	}

	static BlockState log(Block block, Direction.Axis axis) {
		return block.defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
	}

	static BlockState leaves(Block block) {
		return block.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
	}
}
