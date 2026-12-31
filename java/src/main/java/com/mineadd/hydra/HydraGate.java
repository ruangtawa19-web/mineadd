package com.mineadd.hydra;

import com.mojang.serialization.MapCodec;
import com.mineadd.Mineadd;
import com.mineadd.registry.ModBlocks;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * Gerbang dungeon Hydra di Overworld: lubang menganga dikelilingi tujuh cakar batu, satu untuk tiap kepala. Muncul hanya di
 * wilayah yang baru dibentuk, seperti struktur lain. Jarak dan biomanya di data/mineadd/worldgen dan tags/worldgen.
 */
public final class HydraGate extends Structure {
	private static final MapCodec<HydraGate> CODEC = simpleCodec(HydraGate::new);
	private static final StructureType<HydraGate> TYPE = new StructureType<>() {
		@Override
		public MapCodec<HydraGate> codec() {
			return CODEC;
		}
	};
	private static final StructurePieceType PIECE = (StructurePieceType.ContextlessType) Piece::new;
	/** Jari-jari bangunan, kedalaman lubang sampai portalnya, dan tinggi cakar. */
	static final int RADIUS = 14, DEPTH = 22, CLAW = 14;
	/** Beda tinggi tanah paling besar di bawahnya. */
	private static final int SLOPE = 6;
	static final double HOLE = 4;

	private HydraGate(StructureSettings settings) {
		super(settings);
	}

	static void register() {
		Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Mineadd.id("abyss_gate"), TYPE);
		Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Mineadd.id("abyss_gate"), PIECE);
	}

	@Override
	public StructureType<?> type() {
		return TYPE;
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		for (int[] d : new int[][] {{0, 0}, {10, 0}, {-10, 0}, {0, 10}, {0, -10}}) {
			int y = context.chunkGenerator().getFirstOccupiedHeight(x + d[0], z + d[1], Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
			low = Math.min(low, y);
			high = Math.max(high, y);
		}
		// Di bawah permukaan air lubangnya akan banjir, dan harus ada ruang untuk kedalamannya
		if (high - low > SLOPE || low < context.chunkGenerator().getSeaLevel() || low - DEPTH - 6 < context.heightAccessor().getMinY()) {
			return Optional.empty();
		}
		BlockPos center = new BlockPos(x, (low + high + 1) / 2, z);
		return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new Piece(center))));
	}

	static final class Piece extends StructurePiece {
		private final BlockPos center;

		Piece(BlockPos center) {
			super(PIECE, 0, new BoundingBox(center.getX() - RADIUS, center.getY() - DEPTH - 3, center.getZ() - RADIUS, center.getX() + RADIUS, center.getY() + CLAW + 2, center.getZ() + RADIUS));
			this.center = center;
		}

		Piece(CompoundTag tag) {
			super(PIECE, tag);
			center = new BlockPos(tag.getIntOr("CX", 0), tag.getIntOr("CY", 0), tag.getIntOr("CZ", 0));
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
			tag.putInt("CX", center.getX());
			tag.putInt("CY", center.getY());
			tag.putInt("CZ", center.getZ());
		}

		@Override
		public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
			for (int dx = -RADIUS; dx <= RADIUS; dx++) {
				for (int dz = -RADIUS; dz <= RADIUS; dz++) {
					if (box.isInside(center.getX() + dx, box.minY(), center.getZ() + dz)) {
						column(level, box, dx, dz);
					}
				}
			}
			for (int i = 0; i < 7; i++) {
				claw(level, box, Math.PI * 2 * i / 7);
			}
		}

		private void column(WorldGenLevel level, BoundingBox box, int dx, int dz) {
			double rough = roll(dx / 2, 1, dz / 2) * 1.4, d = Math.hypot(dx, dz);
			if (d < HOLE) {
				for (int y = CLAW; y > -DEPTH; y--) {
					set(level, box, dx, y, dz, Blocks.AIR.defaultBlockState());
				}
				set(level, box, dx, -DEPTH, dz, ModBlocks.HYDRA_PORTAL.defaultBlockState());
				set(level, box, dx, -DEPTH - 1, dz, ModBlocks.HYDRA_ROCK.defaultBlockState());
				return;
			}
			if (d < HOLE + 2) {
				for (int y = 0; y >= -DEPTH - 1; y--) {
					double r = roll(dx, y, dz);
					set(level, box, dx, y, dz, (y == 0 && d < HOLE + 1 || y < -3 && r < 0.12 ? ModBlocks.HYDRA_GLOW : r < 0.4 ? ModBlocks.HYDRA_CRACKED : ModBlocks.HYDRA_ROCK).defaultBlockState());
				}
			}
			if (d > RADIUS - rough) {
				return;
			}
			// Pelataran yang turun setingkat ke tepi, dengan fondasi sampai bertemu tanah
			int top = d < 9.5 + rough ? 0 : -1;
			for (int y = CLAW; y > top; y--) {
				if (d < 11) {
					set(level, box, dx, y, dz, Blocks.AIR.defaultBlockState());
				}
			}
			if (d >= HOLE + 1) {
				double r = roll(dx, 5, dz);
				set(level, box, dx, top, dz, (r < 0.05 ? ModBlocks.HYDRA_GLOW : r < 0.35 ? ModBlocks.HYDRA_CRACKED : ModBlocks.HYDRA_FLOOR).defaultBlockState());
			}
			for (int y = top - 1; y >= -SLOPE - 2; y--) {
				BlockPos p = center.offset(dx, y, dz);
				if (d >= HOLE + 2 && box.isInside(p) && (y > top - 3 || level.getBlockState(p).canBeReplaced())) {
					set(level, box, dx, y, dz, ModBlocks.HYDRA_ROCK.defaultBlockState());
				}
			}
			if (d > 7 && top == 0 && roll(dx, 9, dz) < 0.05) {
				set(level, box, dx, 1, dz, ModBlocks.HYDRA_SPIKE.defaultBlockState());
			}
		}

		/** Cakar yang melengkung ke atas lubang dan meruncing. */
		private void claw(WorldGenLevel level, BoundingBox box, double angle) {
			for (int step = 0; step <= 60; step++) {
				double t = step / 60.0, out = 9 + Math.sin(Math.PI * t) * 2.2 - t * t * 5, thick = 1.9 * (1 - t) + 0.45;
				double x = Math.cos(angle) * out, y = t * CLAW, z = Math.sin(angle) * out;
				for (BlockPos p : BlockPos.betweenClosed(Mth.floor(x - thick), Mth.floor(y - thick), Mth.floor(z - thick), Mth.ceil(x + thick), Mth.ceil(y + thick), Mth.ceil(z + thick))) {
					if (p.getY() >= 0 && p.distToCenterSqr(x + 0.5, y + 0.5, z + 0.5) < thick * thick) {
						double r = roll(p.getX(), p.getY(), p.getZ());
						set(level, box, p.getX(), p.getY(), p.getZ(), (t > 0.9 || r < 0.04 ? ModBlocks.HYDRA_GLOW : r < 0.3 ? ModBlocks.HYDRA_CRACKED : ModBlocks.HYDRA_ROCK).defaultBlockState());
					}
				}
			}
		}

		private void set(WorldGenLevel level, BoundingBox box, int dx, int y, int dz, BlockState state) {
			BlockPos p = center.offset(dx, y, dz);
			if (box.isInside(p)) {
				level.setBlock(p, state, 2);
			}
		}

		/** 0 sampai 1, sama untuk potongan dunia mana pun yang sedang dibentuk. */
		private double roll(int x, int y, int z) {
			return RandomSource.create(center.asLong() ^ Mth.getSeed(x, y, z)).nextDouble();
		}
	}
}
