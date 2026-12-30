package com.mineadd.vista;

import com.mineadd.Mineadd;
import com.mineadd.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/** Membuat potongan dunia desa dan kerajaan dari Relief dan Places. Tidak ada monster yang lahir di sini. */
public final class VistaGenerator extends ChunkGenerator {
	private static final MapCodec<VistaGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Biome.CODEC.fieldOf("biome").forGetter(g -> g.biome)).apply(i, i.stable(VistaGenerator::new)));
	private static final int HEIGHT = 384;

	private final Holder<Biome> biome;

	private VistaGenerator(Holder<Biome> biome) {
		super(new FixedBiomeSource(biome));
		this.biome = biome;
	}

	static void register() {
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Mineadd.id("horizon"), CODEC);
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
		return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("vista_fill", () -> {
			fill(chunk);
			return chunk;
		}), Util.backgroundExecutor());
	}

	private static void fill(ChunkAccess chunk) {
		for (LevelChunkSection section : chunk.getSections()) {
			section.acquire();
		}
		try {
			int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
			int[] heights = new int[256];
			for (int x = 0; x < 16; x++) {
				for (int z = 0; z < 16; z++) {
					heights[z << 4 | x] = column(chunk, x0 + x, z0 + z);
				}
			}
			trees(chunk, x0, z0);
			for (Places place : Places.values()) {
				if (Math.abs(x0 + 8 - place.center.getX()) < place.reach + 8 && Math.abs(z0 + 8 - place.center.getZ()) < place.reach + 8) {
					stamp(chunk, place.sketch());
				}
			}
			for (int x = 0; x < 16; x++) {
				for (int z = 0; z < 16; z++) {
					grass(chunk, x0 + x, z0 + z, heights[z << 4 | x]);
				}
			}
		} finally {
			for (LevelChunkSection section : chunk.getSections()) {
				section.release();
			}
		}
		Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
	}

	private static void put(ChunkAccess chunk, int x, int y, int z, BlockState state) {
		chunk.getSection(y >> 4).setBlockState(x & 15, y & 15, z & 15, state, false);
	}

	private static BlockState get(ChunkAccess chunk, int x, int y, int z) {
		return chunk.getSection(y >> 4).getBlockState(x & 15, y & 15, z & 15);
	}

	private static int column(ChunkAccess chunk, int x, int z) {
		int h = Relief.height(x, z);
		Relief.Ground ground = Relief.ground(x, z, h);
		BlockState under = (switch (ground) {
			case SAND -> Blocks.SANDSTONE;
			case STONE, SNOW -> Blocks.STONE;
			case SEABED -> Blocks.GRAVEL;
			default -> Blocks.DIRT;
		}).defaultBlockState();
		put(chunk, x, 0, z, Blocks.BEDROCK.defaultBlockState());
		for (int y = 1; y < h; y++) {
			put(chunk, x, y, z, y < h - 3 ? Blocks.STONE.defaultBlockState() : under);
		}
		put(chunk, x, h, z, top(ground, x, z));
		for (int y = h + 1; y <= Relief.SEA; y++) {
			put(chunk, x, y, z, Blocks.WATER.defaultBlockState());
		}
		if (ground == Relief.Ground.WHEAT || ground == Relief.Ground.GREENS) {
			put(chunk, x, h + 1, z, crop(ground));
		}
		return h;
	}

	/** Blok tanah teratas. Dipakai juga oleh cakrawala di client untuk mengambil warnanya. */
	public static BlockState top(Relief.Ground ground, int x, int z) {
		double roll = Relief.hash(x, z, 50);
		return switch (ground) {
			case GRASS -> Blocks.GRASS_BLOCK.defaultBlockState();
			case FOREST_FLOOR -> (roll < 0.12 ? Blocks.PODZOL : roll < 0.18 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
			case SAND -> Blocks.SAND.defaultBlockState();
			case STONE -> (roll < 0.12 ? Blocks.ANDESITE : roll < 0.2 ? Blocks.COBBLESTONE : Blocks.STONE).defaultBlockState();
			case SNOW -> Blocks.SNOW_BLOCK.defaultBlockState();
			case ROAD -> (roll < 0.62 ? ModBlocks.PAVING : roll < 0.85 ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState();
			case PAVED -> ModBlocks.PAVING.defaultBlockState();
			case WHEAT, GREENS, TILLED -> Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);
			case SEABED -> (roll < 0.5 ? Blocks.SAND : Blocks.GRAVEL).defaultBlockState();
		};
	}

	/** Tanaman di atas ladang, atau null. */
	public static BlockState crop(Relief.Ground ground) {
		return ground == Relief.Ground.WHEAT ? Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7)
				: ground == Relief.Ground.GREENS ? Blocks.CARROTS.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7) : null;
	}

	private static void trees(ChunkAccess chunk, int x0, int z0) {
		int reach = 5;
		for (int cx = Math.floorDiv(x0 - reach, Relief.GROVE); cx <= Math.floorDiv(x0 + 15 + reach, Relief.GROVE); cx++) {
			for (int cz = Math.floorDiv(z0 - reach, Relief.GROVE); cz <= Math.floorDiv(z0 + 15 + reach, Relief.GROVE); cz++) {
				Relief.Tree tree = Relief.tree(cx, cz);
				if (tree == null) {
					continue;
				}
				BlockState leaf = leaf(tree.kind()), log = (tree.kind() == 1 ? Blocks.SPRUCE_LOG : tree.kind() == 2 ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
				for (int x = Math.max(x0, tree.x() - reach); x <= Math.min(x0 + 15, tree.x() + reach); x++) {
					for (int z = Math.max(z0, tree.z() - reach); z <= Math.min(z0 + 15, tree.z() + reach); z++) {
						boolean trunk = x == tree.x() && z == tree.z();
						double d = Math.hypot(x - tree.x(), z - tree.z());
						for (int y = 1; y <= tree.top(); y++) {
							int wy = tree.base() + y;
							if (trunk && y <= tree.trunk()) {
								put(chunk, x, wy, z, log);
							} else if (d <= tree.radius(y) && (d < 1.5 || Relief.hash(x, z, wy) > 0.12) && get(chunk, x, wy, z).isAir()) {
								put(chunk, x, wy, z, leaf);
							}
						}
					}
				}
			}
		}
	}

	public static BlockState leaf(int kind) {
		return Sketch.leaves(kind == 1 ? Blocks.SPRUCE_LEAVES : kind == 2 ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES);
	}

	private static void stamp(ChunkAccess chunk, Sketch sketch) {
		int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
		for (int s = 0; s < chunk.getSectionsCount(); s++) {
			BlockState[] part = sketch.sections.get(SectionPos.asLong(x0 >> 4, s, z0 >> 4));
			if (part == null) {
				continue;
			}
			LevelChunkSection section = chunk.getSection(s);
			for (int i = 0; i < 4096; i++) {
				BlockState state = part[i];
				if (state == null) {
					continue;
				}
				int x = i & 15, y = i >> 8, z = i >> 4 & 15;
				if (state.hasProperty(BlockStateProperties.WATERLOGGED) && section.getBlockState(x, y, z).is(Blocks.WATER)) {
					state = state.setValue(BlockStateProperties.WATERLOGGED, true);
				}
				section.setBlockState(x, y, z, state, false);
				Block block = state.getBlock();
				BlockPos pos = new BlockPos(x0 + x, s * 16 + y, z0 + z);
				if (block instanceof CrossCollisionBlock || block instanceof WallBlock || block instanceof StairBlock) {
					// Pagar dan sudut atap baru tersambung sesudah tetangganya ada
					chunk.markPosForPostprocessing(pos);
				}
				if (block instanceof EntityBlock holder) {
					var entity = holder.newBlockEntity(pos, state);
					if (entity != null) {
						chunk.setBlockEntity(entity);
					}
				}
			}
		}
	}

	/** Rumput dan bunga di tanah yang masih terbuka. */
	private static void grass(ChunkAccess chunk, int x, int z, int h) {
		if (!get(chunk, x, h, z).is(Blocks.GRASS_BLOCK)) {
			return;
		}
		if (!get(chunk, x, h + 1, z).isAir()) {
			if (get(chunk, x, h + 1, z).isSolidRender(chunk, new BlockPos(x, h + 1, z))) {
				put(chunk, x, h, z, Blocks.DIRT.defaultBlockState());
			}
			return;
		}
		double roll = Relief.hash(x, z, 51), patch = Relief.noise(x, z, 26, 52);
		Block plant = roll < 0.3 ? Blocks.SHORT_GRASS : roll < 0.33 ? Blocks.FERN
				: patch > 0.3 && roll < 0.42 ? new Block[] {Blocks.POPPY, Blocks.CORNFLOWER, Blocks.DANDELION, Blocks.OXEYE_DAISY}[Math.floorMod((int) (Relief.noise(x, z, 90, 53) * 40), 4)] : null;
		if (plant != null) {
			put(chunk, x, h + 1, z, plant.defaultBlockState());
		}
	}

	@Override
	public WeightedRandomList<MobSpawnSettings.SpawnerData> getMobsAt(Holder<Biome> biome, StructureManager structures, MobCategory category, BlockPos pos) {
		return WeightedRandomList.create();
	}

	@Override
	public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {}

	@Override
	public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

	@Override
	public void spawnOriginalMobs(WorldGenRegion level) {}

	@Override
	public int getGenDepth() {
		return HEIGHT;
	}

	@Override
	public int getSeaLevel() {
		return Relief.SEA;
	}

	@Override
	public int getMinY() {
		return 0;
	}

	@Override
	public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
		return Math.max(Relief.height(x, z), Relief.SEA) + 1;
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
		return new NoiseColumn(level.getMinY(), new BlockState[0]);
	}

	@Override
	public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {}
}
