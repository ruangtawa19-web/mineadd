package com.mineadd.hydra;

import com.mineadd.Mineadd;
import com.mineadd.block.SpikeBlock;
import com.mineadd.metal.MythrilOreBlock;
import com.mineadd.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/** Membentuk potongan 16x16 dungeon Hydra saat pemain mendekat, dengan cara yang sama seperti dunia biasa: di thread lain dan sekali saja. */
public final class HydraGenerator extends ChunkGenerator {
	private static final MapCodec<HydraGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Biome.CODEC.fieldOf("biome").forGetter(g -> g.biome)).apply(i, i.stable(HydraGenerator::new)));
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	/** Mitril: lantai pertamanya (dihitung dari 0) dan tinggi terjauh dari tanah. */
	static final int MYTHRIL_FROM = 30, MYTHRIL_REACH = 6;
	/** Peluang tiap petak dinding 2x2x2 di lantai pertama dan di lantai 99. Naik ke bawah, karena ruangan yang membesar punya lebih sedikit dinding. */
	private static final double MYTHRIL_TOP = 0.0001, MYTHRIL_DEEP = 0.0009;
	/** Tebal batu di luar tepi lantai. Lebih jauh dari itu kosong, tidak ada yang bisa melihatnya. */
	private static final int CRUST = 24;
	/** Batu besar, tiang, dan pohon: paling banyak satu di tiap petak selebar ini. */
	private static final int CELL = 13, REACH = 6;
	private static final int BIG_CELL = 112, BIG_REACH = 48;

	private final Holder<Biome> biome;

	private HydraGenerator(Holder<Biome> biome) {
		super(new FixedBiomeSource(biome));
		this.biome = biome;
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Mineadd.id("abyss"), CODEC);
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
		int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), floor = HydraFloors.floorAt(x0 + 8);
		if (floor < 0) {
			return CompletableFuture.completedFuture(chunk);
		}
		int lx = x0 - HydraFloors.centerX(floor), edge = HydraFloors.size(floor) / 2 + CRUST;
		if (lx + 16 < -edge || lx > edge || z0 + 16 < -edge || z0 > edge) {
			return CompletableFuture.completedFuture(chunk);
		}
		return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("hydra_fill", () -> {
			BlockState[] blocks = new Painter(HydraShape.of(HydraFloors.seed(random), floor), lx, z0).paint();
			for (int s = 0; s < chunk.getSectionsCount() && s * 16 < HydraShape.HEIGHT; s++) {
				LevelChunkSection section = chunk.getSection(s);
				section.acquire();
				try {
					for (int i = 0; i < 4096; i++) {
						BlockState state = blocks[s * 4096 + i];
						if (state != AIR) {
							section.setBlockState(i & 15, i >> 8, i >> 4 & 15, state, false);
							if (state.is(ModBlocks.TREASURE_CHEST)) {
								chunk.setBlockEntityNbt(treasure(floor, x0 + (i & 15), s * 16 + (i >> 8), z0 + (i >> 4 & 15)));
							}
						}
					}
				} finally {
					section.release();
				}
			}
			Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
			return chunk;
		}), Util.backgroundExecutor());
	}

	/** Isi peti sebagai data tertunda, karena potongan yang sedang dibentuk belum punya blok berisi. */
	private static CompoundTag treasure(int floor, int x, int y, int z) {
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "minecraft:barrel");
		tag.putInt("x", x);
		tag.putInt("y", y);
		tag.putInt("z", z);
		tag.putString("CustomName", "{\"translate\":\"block.mineadd.treasure_chest\"}");
		tag.putString("LootTable", Mineadd.id("chests/" + (floor < 30 ? "cave_upper" : floor < 70 ? "cave_deep" : "hydra_abyss")).toString());
		tag.putLong("LootTableSeed", 0); // 0 = diacak saat dibuka
		return tag;
	}

	/** Mengubah bentuk menjadi blok untuk satu potongan. Koordinatnya lokal dari pusat lantai. */
	static final class Painter {
		private final HydraShape shape;
		private final int x0, z0;
		private final HydraShape.Area area;
		private final Map<Long, HydraShape.Column> columns = new HashMap<>();
		private final BlockState[] out = new BlockState[16 * 16 * HydraShape.HEIGHT];
		private final boolean safe, lair, plants, sea;
		private final Block rock, variant, floor, glow, spike;
		private final BlockState pool;
		/** Bijih mitril dalam batu zona ini, null = tidak ada di lantai ini. */
		private final BlockState mythril;

		Painter(HydraShape shape, int x0, int z0) {
			this.shape = shape;
			this.x0 = x0;
			this.z0 = z0;
			area = shape.area(x0 - BIG_REACH, z0 - BIG_REACH, x0 + 15 + BIG_REACH, z0 + 15 + BIG_REACH);
			HydraZone zone = HydraFloors.zone(shape.floor);
			safe = HydraFloors.isSafe(shape.floor);
			lair = shape.floor == HydraFloors.LAIR;
			plants = zone.plants && !safe;
			sea = shape.den != null && HydraDen.isFlooded(zone);
			rock = safe ? ModBlocks.CRYSTAL_ROCK : zone.rock;
			variant = safe ? ModBlocks.CRYSTAL_ROCK : zone.variant;
			floor = safe ? ModBlocks.MEADOW : zone.floor;
			glow = safe ? ModBlocks.CRYSTAL_BLOCK : zone.glow;
			spike = safe ? ModBlocks.AZURE_SPIKE : zone.spike;
			mythril = safe || lair || shape.floor < MYTHRIL_FROM ? null : MythrilOreBlock.in(rock);
			pool = (safe || lair || zone.pool == null ? Blocks.WATER : zone.pool).defaultBlockState();
		}

		private HydraShape.Column column(int x, int z) {
			return columns.computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, k -> area.column(x, z));
		}

		private boolean isOpen(int x, int y, int z) {
			return column(x, z).isOpen(y);
		}

		private void set(int x, int y, int z, BlockState state) {
			if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16 && y >= 0 && y < HydraShape.HEIGHT) {
				out[y << 8 | z - z0 << 4 | x - x0] = state;
			}
		}

		private BlockState get(int x, int y, int z) {
			return out[y << 8 | z - z0 << 4 | x - x0];
		}

		BlockState[] paint() {
			for (int x = x0; x < x0 + 16; x++) {
				for (int z = z0; z < z0 + 16; z++) {
					rock(x, z);
				}
			}
			grow(CELL, REACH, this::feature);
			if (lair) {
				grow(BIG_CELL, BIG_REACH, this::giantPillar);
				claws();
			}
			if (shape.den != null) {
				shape.den.paint(x0, z0, this::column, (x, y, z, block) -> set(x, y, z, block.defaultBlockState()));
			}
			for (int x = x0; x < x0 + 16; x++) {
				for (int z = z0; z < z0 + 16; z++) {
					decorate(x, z);
				}
			}
			for (BlockPos p : shape.markers(x0, z0, x0 + 15, z0 + 15)) {
				int y = column(p.getX(), p.getZ()).floor;
				if (y > 0 && isSolidFloor(p.getX(), y, p.getZ())) {
					set(p.getX(), y, p.getZ(), ModBlocks.CRYSTAL_CLUSTER.defaultBlockState());
				}
			}
			for (BlockPos p : shape.chests()) {
				int x = p.getX(), y = p.getY(), z = p.getZ();
				// Batu besar bisa tumbuh di tempat yang sama; di sana petinya dilewati
				if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16 && isSolidFloor(x, y, z) && get(x, y + 1, z) == AIR) {
					set(x, y, z, ModBlocks.TREASURE_CHEST.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
				}
			}
			if (HydraFloors.isCheckpoint(shape.floor)) {
				waystone();
			}
			shape.gates().forEach(this::gate);
			return out;
		}

		private void rock(int x, int z) {
			HydraShape.Column c = column(x, z), e = column(x + 1, z), w = column(x - 1, z), s = column(x, z + 1), n = column(x, z - 1);
			for (int y = 0; y < HydraShape.HEIGHT; y++) {
				BlockState state;
				if (c.isOpen(y)) {
					state = sea ? sea(x, y, z, c) : y <= c.pool && !c.hole ? pool : AIR;
				} else if (c.isOpen(y + 1) || c.isOpen(y - 1) || e.isOpen(y) || w.isOpen(y) || s.isOpen(y) || n.isOpen(y)) {
					// Bercak mengelompok, bukan titik acak: noda besar dulu, lalu urat menyala di dalamnya
					double patch = shape.noise(x + 300, y, z, 6), roll = shape.hash(x, y, z);
					// Tanah sarang retak-retak dan menyala dari dalam
					boolean vein = lair && c.isOpen(y + 1) && Math.abs(shape.noise(x, 50, z, 24) - 0.5) < 0.012 && patch > 0.3;
					boolean lit = vein || roll < (patch > 0.55 ? 0.1 : 0.012);
					boolean ground = c.isOpen(y + 1) && !c.hole && !vein;
					Block home = shape.den == null || c.hole ? null : shape.den.surface(x, y, z, y == c.floor - 1);
					state = isMythril(x, y, z, c, e, w, s, n) ? mythril : (home != null ? home : ground ? patch > 0.68 && !safe ? variant : floor : lit ? glow : patch > 0.5 ? variant : rock).defaultBlockState();
				} else {
					state = rock.defaultBlockState();
				}
				set(x, y, z, state);
			}
			// Bibir lubang turun menyala, supaya terlihat dari jauh dan tidak terinjak tanpa sengaja
			if (!c.hole && c.floor > 0 && (e.hole || w.hole || s.hole || n.hole)) {
				for (int y = c.floor - 1; y > c.floor - 4; y--) {
					set(x, y, z, glow.defaultBlockState());
				}
			}
		}

		/** Air laut arena, selaput di atas lubang turunnya, dan batu di celah yang membuatnya tumpah ke lorong. */
		private BlockState sea(int x, int y, int z, HydraShape.Column c) {
			if (shape.isSea(x, y, z)) {
				return Blocks.WATER.defaultBlockState();
			}
			if (c.hole && y < c.floor) {
				return y == c.floor - 1 && shape.isSea(x, y + 1, z) ? ModBlocks.TIDE_VEIL.defaultBlockState() : AIR;
			}
			boolean beside = shape.isSea(x + 1, y, z) || shape.isSea(x - 1, y, z) || shape.isSea(x, y, z + 1) || shape.isSea(x, y, z - 1) || shape.isSea(x, y + 1, z);
			return beside ? rock.defaultBlockState() : y <= c.pool && !c.hole ? pool : AIR;
		}

		/** Gerombol kecil di dinding yang terjangkau dari tanah di depannya. Sekali ditambang tidak tumbuh lagi. */
		private boolean isMythril(int x, int y, int z, HydraShape.Column c, HydraShape.Column... sides) {
			if (mythril == null || c.isOpen(y + 1) || c.isOpen(y - 1) || shape.hash(x >> 1, 7000 + (y >> 1), z >> 1) > MYTHRIL_TOP + (MYTHRIL_DEEP - MYTHRIL_TOP) * HydraFloors.depth(shape.floor)) {
				return false;
			}
			for (HydraShape.Column side : sides) {
				if (side.isOpen(y) && !side.hole && y > side.pool && y - side.floor <= MYTHRIL_REACH) {
					return true;
				}
			}
			return false;
		}

		private interface Grower {
			void grow(int x, int z, int cellX, int cellZ);
		}

		/** Tumbuhan besar dihitung dari petaknya, jadi yang melewati batas potongan tetap utuh di kedua sisi. */
		private void grow(int cell, int reach, Grower grower) {
			for (int gx = Math.floorDiv(x0 - reach, cell); gx <= Math.floorDiv(x0 + 15 + reach, cell); gx++) {
				for (int gz = Math.floorDiv(z0 - reach, cell); gz <= Math.floorDiv(z0 + 15 + reach, cell); gz++) {
					int x = gx * cell + (int) (shape.hash(gx, 901, gz) * cell), z = gz * cell + (int) (shape.hash(gx, 902, gz) * cell);
					if (x >= x0 - reach && x <= x0 + 15 + reach && z >= z0 - reach && z <= z0 + 15 + reach) {
						grower.grow(x, z, gx, gz);
					}
				}
			}
		}

		private void feature(int x, int z, int gx, int gz) {
			double kind = shape.hash(gx, 903, gz), size = shape.hash(gx, 904, gz), more = shape.hash(gx, 905, gz);
			HydraShape.Column c = column(x, z);
			if (kind > (safe ? 0.8 : 0.62) || c.floor < 0 || c.hole) {
				return;
			}
			int bottom = c.floor, top = c.ceiling(), tall = top - bottom;
			if (tall < 6) {
				return;
			}
			// Di atas jalan dan kolam hanya boleh menggantung
			boolean ground = c.clear && c.pool < 0 && (shape.den == null || !shape.den.isInside(x, z));
			if (safe && !ground) {
				return;
			}
			if (safe) {
				if (kind < 0.62 && shape.noise(x, 80, z, 26) > 0.42) {
					tree(x, bottom, z, 4 + (int) (size * 10));
				} else if (kind > 0.74) {
					cone(x, bottom, z, 1, 5 + (int) (size * 18), 1.5 + size * 3, ModBlocks.CRYSTAL_BLOCK, false);
				}
				return;
			}
			double thick = 0.8 + size * 3.4;
			if (kind < 0.07 && tall < 60 && ground) {
				for (int y = bottom; y <= top; y++) {
					disc(x, y, z, thick * (0.7 + 1.5 * Math.pow(Math.abs((y - bottom) / (double) tall - 0.5) * 2, 3)), rock);
				}
			} else if (kind < 0.4) {
				cone(x, top, z, -1, Math.min(3 + (int) (more * Math.max(1, tall * 0.55)), tall - (ground ? 4 : 9)), thick, rock, true);
			} else if (ground) {
				cone(x, bottom, z, 1, 2 + (int) (more * (lair ? 16 : 7)), thick, more > 0.86 ? glow : rock, true);
			}
		}

		/** Tiang batu sebesar bangunan yang menyangga langit-langit sarang. */
		private void giantPillar(int x, int z, int gx, int gz) {
			HydraShape.Column c = column(x, z);
			if (shape.hash(gx, 906, gz) > 0.75 || !c.clear || c.floor < 0) {
				return;
			}
			double r = 7 + shape.hash(gx, 907, gz) * 17;
			int bottom = c.floor - 12, top = c.ceiling() + 14;
			for (int y = bottom; y <= top; y++) {
				double u = Math.abs((y - bottom) / (double) (top - bottom) - 0.5) * 2;
				int reach = (int) (r * 2) + 2;
				for (int px = Math.max(x0, x - reach); px <= Math.min(x0 + 15, x + reach); px++) {
					for (int pz = Math.max(z0, z - reach); pz <= Math.min(z0 + 15, z + reach); pz++) {
						double d = Math.hypot(px - x, pz - z) + (shape.noise(px, y, pz, 9) - 0.5) * 7;
						if (d < r * (0.75 + 1.1 * u * u * u * u) && isOpen(px, y, pz)) {
							double patch = shape.noise(px + 300, y, pz, 6);
							set(px, y, pz, (shape.hash(px, y, pz) < (patch > 0.6 ? 0.08 : 0) ? glow : patch > 0.6 ? variant : rock).defaultBlockState());
						}
					}
				}
			}
		}

		/** Dua belas cakar batu sebesar menara yang melingkari sarang dan melengkung ke tengahnya. */
		private void claws() {
			int near = HydraCavern.RIDGE + 24;
			if (x0 > near || x0 + 15 < -near || z0 > near || z0 + 15 < -near) {
				return;
			}
			for (int k = 0; k < 12; k++) {
				double a = Math.PI * (k + 0.5) / 6, tall = 62 + shape.hash(k, 908, 0) * 34;
				for (int i = -14; i < tall; i++) {
					double u = Math.max(0, i / tall), far = HydraCavern.RIDGE - 4 + 14 * Math.sin(u * Math.PI) - 78 * u * u, r = 9.5 * (1 - u) + 0.8;
					double cx = Math.cos(a) * far, cz = Math.sin(a) * far;
					for (int px = Math.max(x0, (int) (cx - r - 2)); px <= Math.min(x0 + 15, cx + r + 2); px++) {
						for (int pz = Math.max(z0, (int) (cz - r - 2)); pz <= Math.min(z0 + 15, cz + r + 2); pz++) {
							if (Math.hypot(px - cx, pz - cz) + (shape.noise(px, i, pz, 4) - 0.5) * 2.4 < r) {
								int y = 84 + i;
								set(px, y, pz, (u > 0.8 || shape.noise(px + 300, y, pz, 5) > 0.74 ? glow : rock).defaultBlockState());
							}
						}
					}
				}
			}
		}

		private void cone(int x, int y, int z, int way, int length, double thick, Block block, boolean tip) {
			for (int i = way > 0 ? -2 : 0; i < length; i++) {
				disc(x, y + way * i, z, thick * (1 - Math.max(0, i) / (double) length) + 0.3, block);
			}
			int end = y + way * length;
			if (tip && isOpen(x, end, z) && isOpen(x, end + way, z) && !(sea && shape.isSea(x, end, z))) {
				set(x, end, z, spike.defaultBlockState().setValue(SpikeBlock.HANGING, way < 0));
			}
		}

		private void disc(int cx, int y, int cz, double r, Block block) {
			int reach = Math.min(REACH, (int) Math.ceil(r));
			for (int x = cx - reach; x <= cx + reach; x++) {
				for (int z = cz - reach; z <= cz + reach; z++) {
					if (Math.hypot(x - cx, z - cz) <= r) {
						set(x, y, z, block.defaultBlockState());
					}
				}
			}
		}

		private void tree(int cx, int bottom, int cz, int trunk) {
			for (int y = 0; y < trunk; y++) {
				set(cx, bottom + y, cz, ModBlocks.LUMA_LOG.defaultBlockState());
			}
			double wide = trunk > 9 ? 4.4 : 2.9;
			for (int y = -2; y <= 2; y++) {
				double r = wide - Math.abs(y + 0.4) * 0.75;
				for (int x = cx - 5; x <= cx + 5; x++) {
					for (int z = cz - 5; z <= cz + 5; z++) {
						if (Math.hypot(x - cx, z - cz) + shape.hash(x, y, z) * 0.9 <= r && (y > 0 || x != cx || z != cz) && isOpen(x, bottom + trunk + y, z)) {
							set(x, bottom + trunk + y, z, ModBlocks.LUMA_LEAVES.defaultBlockState());
						}
					}
				}
			}
		}

		/** Kosong, dan di bawahnya batu. */
		private boolean isSolidFloor(int x, int y, int z) {
			return get(x, y, z) == AIR && get(x, y - 1, z) != AIR && get(x, y - 1, z).getFluidState().isEmpty();
		}

		private boolean besideWall(int x, int y, int z) {
			return !isOpen(x + 1, y, z) && !isOpen(x + 1, y + 1, z) || !isOpen(x - 1, y, z) && !isOpen(x - 1, y + 1, z)
					|| !isOpen(x, y, z + 1) && !isOpen(x, y + 1, z + 1) || !isOpen(x, y, z - 1) && !isOpen(x, y + 1, z - 1);
		}

		/** Hiasan kecil: di lantai hanya menempel dinding, supaya tengah jalan lega untuk bertarung. */
		private void decorate(int x, int z) {
			HydraShape.Column c = column(x, z);
			if (c.floor < 0 || c.hole) {
				return;
			}
			int y = c.floor, top = c.ceiling();
			double roll = shape.hash(x, 970, z), hang = shape.hash(x, 971, z);
			if (isSolidFloor(x, y, z) && (safe ? roll < 0.1 : besideWall(x, y, z) && roll < (plants ? 0.35 : 0.14))) {
				set(x, y, z, (safe && roll < 0.006 ? ModBlocks.CRYSTAL_CLUSTER : safe || plants ? ModBlocks.GLOW_FERN : spike).defaultBlockState());
			}
			if (safe || top - y < 5 || get(x, top, z) != AIR || get(x, top + 1, z) == AIR) {
				return;
			}
			Block strand = shape.den == null ? null : shape.den.hanging(x, z);
			if (plants && hang < 0.15) {
				for (int i = 0; i < 1 + (int) (hang * 1000) % 6 && top - i > y + 3; i++) {
					set(x, top - i, z, (strand == null ? ModBlocks.HANGING_MOSS : strand).defaultBlockState());
				}
			} else if (hang < 0.05) {
				set(x, top, z, spike.defaultBlockState().setValue(SpikeBlock.HANGING, true));
			}
		}

		/**
		 * Gerbang ruang bos: tembok yang menutup lorong, dua tiang bertangga, tengkorak bermata menyala di atas pintunya, dan
		 * pelataran rata di luarnya supaya seluruh mukanya terlihat dari jauh.
		 */
		private void gate(HydraShape.Gate g) {
			BlockPos corner = g.at();
			if (corner.getX() + 24 < x0 || corner.getX() - 24 > x0 + 15 || corner.getZ() + 24 < z0 || corner.getZ() - 24 > z0 + 15) {
				return;
			}
			for (int x = x0; x < x0 + 16; x++) {
				for (int z = z0; z < z0 + 16; z++) {
					int dx = x - corner.getX(), dz = z - corner.getZ(), side = g.alongX() ? dz : dx, away = (g.alongX() ? dx : dz) * g.out(), wide = Math.abs(side);
					if (wide > HydraGates.WALL || away < -4 || away > 9) {
						continue;
					}
					HydraShape.Column c = column(x, z);
					for (int up = -8; up < 24; up++) {
						int y = corner.getY() + up;
						BlockState state = sea ? HydraGates.seaPart(side, up, away) : HydraGates.part(side, up, away, glow);
						if (state != null) {
							set(x, y, z, state);
						} else if (HydraGates.isDoor(side, up) && Math.abs(away) == 1) {
							set(x, y, z, sea && away < 0 ? ModBlocks.TIDE_VEIL.defaultBlockState() : AIR);
						} else if (up < 0) {
							// Lantai rata di bawah pintu dan pelatarannya
							if (wide <= 7 && (up == -1 || get(x, y, z) == null || !get(x, y, z).isSolid())) {
								set(x, y, z, (up == -1 ? floor : rock).defaultBlockState());
							}
						} else if (away >= -1 && away <= 1 && c.isOpen(y) && (!lair || wide <= 7 && up < 20 - Math.max(0, wide - 4) * 3)) {
							// Sisa lorong di kiri, kanan, dan atas gerbang tertutup batu
							set(x, y, z, (shape.noise(x + 300, y, z, 6) > 0.5 ? variant : rock).defaultBlockState());
						} else if (wide <= 7 && up < (away > 0 ? 21 - Math.max(0, away - 4) * 2 : 10) - Math.max(0, wide - 4) && Math.abs(away) > 1) {
							set(x, y, z, sea && away < 0 ? Blocks.WATER.defaultBlockState() : AIR);
						}
					}
				}
			}
		}

		private void waystone() {
			BlockPos p = waystoneOf(shape);
			if (p.getX() >= x0 && p.getX() < x0 + 16 && p.getZ() >= z0 && p.getZ() < z0 + 16) {
				set(p.getX(), p.getY(), p.getZ(), ModBlocks.WAYSTONE.defaultBlockState());
			}
		}
	}

	/** Tempat batu pulang, empat blok di samping titik masuk. Koordinat lokal. */
	static BlockPos waystoneOf(HydraShape shape) {
		int x = shape.start.getX(), z = shape.start.getZ() + 4;
		return new BlockPos(x, shape.area(x, z, x, z).column(x, z).floor, z);
	}

	/** Titik muncul pemain di lantai ini, koordinat lokal. */
	static BlockPos arrival(HydraShape shape) {
		return stand(shape, shape.start.getX(), shape.start.getZ());
	}

	/** Tempat berpijak di kolom ini. */
	static BlockPos stand(HydraShape shape, int x, int z) {
		return new BlockPos(x, shape.area(x, z, x, z).column(x, z).floor, z);
	}

	@Override
	public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {}

	@Override
	public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

	@Override
	public void spawnOriginalMobs(WorldGenRegion level) {}

	@Override
	public int getGenDepth() {
		return HydraShape.HEIGHT;
	}

	@Override
	public int getSeaLevel() {
		return 0;
	}

	@Override
	public int getMinY() {
		return 0;
	}

	@Override
	public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
		return level.getMinBuildHeight();
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
		return new NoiseColumn(level.getMinBuildHeight(), new BlockState[0]);
	}

	@Override
	public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
		int floor = HydraFloors.floorAt(pos.getX());
		if (floor >= 0) {
			info.add("Jurang: lantai " + (floor + 1) + ", " + HydraFloors.size(floor) + " blok");
		}
	}
}
