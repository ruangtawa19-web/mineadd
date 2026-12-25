package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import com.mineadd.block.FacingBlock;
import com.mineadd.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/**
 * Denah dungeon, relatif terhadap origin. Lantai yang diinjak ada di y = 0, +X = makin dalam.
 * AULA (0..24) lalu ARENA (24..72) lalu pintu besi lalu RUANG HARTA (72..82).
 */
public final class DungeonLayout {
	public static final BoundingBox HALL = new BoundingBox(0, -1, -9, 24, 7, 9);
	public static final BoundingBox ARENA = new BoundingBox(24, -1, -24, 72, 25, 24);
	public static final BoundingBox TREASURE = new BoundingBox(72, -1, -5, 82, 5, 5);
	/** Lorong sesudah ruang harta, baru dibangun saat minibosnya kalah. */
	public static final BoundingBox PASSAGE = new BoundingBox(82, -1, -7, 136, 9, 7);
	private static final BoundingBox PASSAGE_DOOR = new BoundingBox(82, 0, 2, 82, 2, 3);
	private static final BoundingBox ARENA_GATE = new BoundingBox(24, 0, -2, 24, 4, 2);
	private static final BoundingBox TREASURE_DOOR = new BoundingBox(72, 0, -1, 72, 2, 1);

	public static final Vec3 PLAYER_START = new Vec3(3.5, 0, 0.5);
	public static final Vec3 BOSS_SPAWN = new Vec3(50.5, 0, 0.5);
	/** Tempat pemain berhadapan dengan bos, dan titik tengah pintu harta. */
	public static final Vec3 ARENA_FRONT = BOSS_SPAWN.add(-7, 0, 0), DOOR = new Vec3(72.5, 1.5, 0.5);
	/** Bos muncul begitu pemain melewati x ini. */
	public static final int BOSS_TRIGGER_X = 31;
	private static final BlockPos CHEST = new BlockPos(80, 0, 0);

	public static final List<Vec3> MOB_SPAWNS = List.of(
			new Vec3(10.5, 0, -6.5), new Vec3(10.5, 0, 6.5), new Vec3(16.5, 0, 0.5),
			new Vec3(21.5, 0, -5.5), new Vec3(21.5, 0, 5.5));
	/** Monster di lorong terakhir, dan sejauh mana pemain harus masuk supaya jebakannya terinjak. */
	public static final List<Vec3> PASSAGE_SPAWNS = List.of(
			new Vec3(100.5, 0, -4.5), new Vec3(100.5, 0, 4.5), new Vec3(108.5, 0, 0.5), new Vec3(114.5, 0, -4.5), new Vec3(114.5, 0, 4.5));
	public static final int PASSAGE_FROM = 86, TRAP_X = 96;
	/** Makam di tepi arena, tempat anak buah bangkit saat Gravewarden meraung. */
	public static final List<Vec3> GRAVES = List.of(
			new Vec3(40.5, 0, -19.5), new Vec3(56.5, 0, -19.5), new Vec3(40.5, 0, 19.5), new Vec3(56.5, 0, 19.5),
			new Vec3(66.5, 0, -11.5), new Vec3(66.5, 0, 11.5));

	private static final ResourceKey<LootTable> LOOT =
			ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id("chests/prologue_treasure"));

	private DungeonLayout() {}

	public static void build(ServerLevel level, BlockPos origin) {
		RandomSource random = RandomSource.create(20261222L); // acak tapi selalu sama
		room(level, origin, HALL, random, ModBlocks.CRYPT_TILES, ModBlocks.CHISELED_CRYPT,
				ModBlocks.CRYPT_BRICKS, ModBlocks.CRYPT_BRICKS, ModBlocks.CRACKED_CRYPT_BRICKS, ModBlocks.MOSSY_CRYPT_BRICKS);
		room(level, origin, ARENA, random, ModBlocks.WARDEN_TILES, ModBlocks.CHISELED_WARDEN,
				ModBlocks.WARDEN_BRICKS, ModBlocks.WARDEN_BRICKS, ModBlocks.WARDEN_BRICKS, ModBlocks.CRACKED_WARDEN_BRICKS);
		room(level, origin, TREASURE, random, ModBlocks.ROYAL_TILES, ModBlocks.CHISELED_CRYPT, ModBlocks.ROYAL_BRICKS);
		fill(level, origin, ARENA_GATE, Blocks.AIR.defaultBlockState());
		fill(level, origin, TREASURE_DOOR, ModBlocks.CRYPT_GATE.defaultBlockState().setValue(FacingBlock.FACING, Direction.WEST));

		int hallTop = HALL.maxY() - 1;
		int arenaTop = ARENA.maxY() - 1;
		for (int x = 6; x <= 18; x += 6) {
			for (int z : new int[] {-8, -5, 5, 8}) {
				pillar(level, origin, x, z, hallTop, ModBlocks.CRYPT_PILLAR, ModBlocks.CHISELED_CRYPT, ModBlocks.CRYPT_RUNE);
			}
		}
		arena(level, origin, arenaTop);
		// Bingkai gerbang arena
		for (int z : new int[] {-3, 3}) {
			pillar(level, origin, 24, z, 5, ModBlocks.WARDEN_PILLAR, ModBlocks.CHISELED_WARDEN, ModBlocks.WARDEN_RUNE);
		}
		// Makam di sepanjang dinding aula, menghadap ke jalan tengah
		for (int x : new int[] {3, 9, 14, 21}) {
			set(level, origin.offset(x, 0, -8), ModBlocks.GRAVESTONE.defaultBlockState().setValue(FacingBlock.FACING, Direction.SOUTH));
			set(level, origin.offset(x + 1, 0, 8), ModBlocks.GRAVESTONE.defaultBlockState());
		}
		for (int z : new int[] {-3, 3}) {
			set(level, origin.offset(22, 0, z), ModBlocks.SOUL_BRAZIER.defaultBlockState());
		}
		for (int z : new int[] {-3, 3}) {
			set(level, origin.offset(77, TREASURE.maxY() - 1, z), ModBlocks.CRYPT_LANTERN.defaultBlockState());
		}
		for (int x : new int[] {3, 12, 21}) {
			set(level, origin.offset(x, hallTop, 0), ModBlocks.CRYPT_LANTERN.defaultBlockState());
		}

		BlockPos chest = origin.offset(CHEST);
		level.setBlock(chest, ModBlocks.TREASURE_CHEST.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
		if (level.getBlockEntity(chest) instanceof RandomizableContainerBlockEntity box) {
			box.applyComponents(DataComponentMap.builder().set(DataComponents.CUSTOM_NAME, Component.translatable("block.mineadd.treasure_chest")).build(), DataComponentPatch.EMPTY);
			box.setLootTable(LOOT, level.getRandom().nextLong());
		}
	}

	/** Aula makam raja: delapan tiang besar, tembok bersekat, kandil gantung, dan dua lingkaran rune mengelilingi tempat bos. */
	private static void arena(ServerLevel level, BlockPos origin, int top) {
		BlockState carved = ModBlocks.CHISELED_WARDEN.defaultBlockState(), brick = ModBlocks.WARDEN_BRICKS.defaultBlockState();
		int middle = (int) BOSS_SPAWN.x;
		// Penerang utama sekaligus penanda: lingkaran dalam di tempat bos, lingkaran luar batas aman dari hantamannya
		for (int x = ARENA.minX() + 1; x < ARENA.maxX(); x++) {
			for (int z = ARENA.minZ() + 1; z < ARENA.maxZ(); z++) {
				double r = Math.hypot(x - middle, z);
				boolean inner = r >= 7.5 && r < 8.5, outer = r >= 15.5 && r < 16.5;
				if (inner || outer) {
					boolean lit = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(z, x - middle)) / (inner ? 7.5 : 3.75)), inner ? 3 : 4) == 0;
					set(level, origin.offset(x, -1, z), lit ? ModBlocks.WARDEN_RUNE.defaultBlockState() : brick);
				}
			}
		}
		for (int x : new int[] {33, 44, 57, 68}) {
			for (int z : new int[] {-15, 15}) {
				pillar(level, origin, x, z, top, ModBlocks.WARDEN_PILLAR, ModBlocks.CHISELED_WARDEN, ModBlocks.WARDEN_RUNE);
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos beside = origin.offset(x, 0, z).relative(side);
					set(level, beside, brick);
					set(level, beside.above(), carved);
					set(level, beside.above(top - 1), brick);
					set(level, beside.above(top), brick);
				}
			}
		}
		// Sekat tembok tiap 8 blok, dengan nisan di antaranya
		for (int x = 28; x <= 68; x += 8) {
			for (int z : new int[] {-23, 23}) {
				pillar(level, origin, x, z, top, ModBlocks.WARDEN_PILLAR, ModBlocks.CHISELED_WARDEN, ModBlocks.WARDEN_RUNE);
				if (x < 68) {
					set(level, origin.offset(x + 4, 0, z), ModBlocks.GRAVESTONE.defaultBlockState().setValue(FacingBlock.FACING, z < 0 ? Direction.SOUTH : Direction.NORTH));
				}
			}
		}
		for (int z : new int[] {-20, -12, -4, 4, 12, 20}) {
			pillar(level, origin, 71, z, top, ModBlocks.WARDEN_PILLAR, ModBlocks.CHISELED_WARDEN, ModBlocks.WARDEN_RUNE);
			if (Math.abs(z) > 4) {
				pillar(level, origin, 25, z, top, ModBlocks.WARDEN_PILLAR, ModBlocks.CHISELED_WARDEN, ModBlocks.WARDEN_RUNE);
			}
		}
		for (int x : new int[] {28, 38, 50, 63}) {
			for (int z : new int[] {-20, 20}) {
				set(level, origin.offset(x, 0, z), carved);
				set(level, origin.offset(x, 1, z), ModBlocks.SOUL_BRAZIER.defaultBlockState());
			}
		}
		// Cahaya redup merata: rune dan kandil saja membuat badan bos tenggelam di lantai yang gelap
		for (int x = 32; x <= 68; x += 9) {
			for (int z = -18; z <= 18; z += 9) {
				set(level, origin.offset(x, 5, z), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12));
			}
		}
		// Kandil: rantai dari langit-langit, cukup tinggi supaya tidak menghalangi kamera ultimate
		for (int x : new int[] {39, 50, 62}) {
			for (int z : new int[] {-8, 0, 8}) {
				for (int y = top; y > 14; y--) {
					set(level, origin.offset(x, y, z), ModBlocks.CRYPT_CHAIN.defaultBlockState());
				}
				set(level, origin.offset(x, 14, z), ModBlocks.CRYPT_LANTERN.defaultBlockState());
			}
		}
	}

	public static void openTreasureDoor(ServerLevel level, BlockPos origin) {
		fill(level, origin, TREASURE_DOOR, Blocks.AIR.defaultBlockState());
	}

	/** Lorong lanjutan di balik ruang harta. Aman dipanggil lagi: lorong yang sudah ada tidak disentuh. */
	public static void openPassage(ServerLevel level, BlockPos origin) {
		if (level.getBlockState(origin.offset(PASSAGE.minX(), 1, 2)).isAir()) {
			return;
		}
		RandomSource random = RandomSource.create(20261225L);
		room(level, origin, PASSAGE, random, ModBlocks.CRYPT_TILES, ModBlocks.CHISELED_CRYPT,
				ModBlocks.CRYPT_BRICKS, ModBlocks.CRACKED_CRYPT_BRICKS, ModBlocks.CRACKED_CRYPT_BRICKS, ModBlocks.UMBRA_ROCK);
		int top = PASSAGE.maxY() - 1;
		for (int x = 90; x <= 130; x += 8) {
			for (int z : new int[] {-6, 6}) {
				pillar(level, origin, x, z, top, ModBlocks.CRYPT_PILLAR, ModBlocks.CHISELED_CRYPT, ModBlocks.CRYPT_RUNE);
			}
			if (x < 118) { // makin dalam makin gelap
				set(level, origin.offset(x + 4, top, 0), ModBlocks.CRYPT_LANTERN.defaultBlockState());
			}
		}
		fill(level, origin, PASSAGE_DOOR, Blocks.AIR.defaultBlockState());
	}

	public static boolean isTreasureOpen(ServerLevel level, BlockPos origin) {
		return level.getBlockState(origin.offset(72, 1, 0)).isAir();
	}

	public static boolean contains(BlockPos origin, Vec3 pos) {
		BlockPos rel = BlockPos.containing(pos).subtract(origin);
		return HALL.isInside(rel) || ARENA.isInside(rel) || TREASURE.isInside(rel) || PASSAGE.isInside(rel);
	}

	public static Vec3 at(BlockPos origin, Vec3 relative) {
		return Vec3.atLowerCornerOf(origin).add(relative);
	}

	/**
	 * Kotak berongga: lantai, dinding campuran acak, dan udara di dalam. Barisan ukiran melingkar setinggi mata tiap 6 blok.
	 * Sambungan ruangan memakai dinding ruangan terakhir.
	 */
	private static void room(ServerLevel level, BlockPos origin, BoundingBox box, RandomSource random, Block floor, Block carved, Block... walls) {
		for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			boolean side = p.getX() == box.minX() || p.getX() == box.maxX() || p.getZ() == box.minZ() || p.getZ() == box.maxZ();
			Block block = p.getY() == box.minY() ? floor
					: side && p.getY() == 2 && Math.floorMod(p.getX() + p.getZ(), 6) == 0 ? carved
					: side || p.getY() == box.maxY() ? walls[random.nextInt(walls.length)] : Blocks.AIR;
			set(level, origin.offset(p), block.defaultBlockState());
		}
	}

	/** Tiang dengan kaki dan kepala berukir, dan satu rune menyala setinggi kepala. */
	private static void pillar(ServerLevel level, BlockPos origin, int x, int z, int top, Block shaft, Block carved, Block rune) {
		for (int y = 0; y <= top; y++) {
			set(level, origin.offset(x, y, z), (y == 0 || y == top ? carved : y == 3 ? rune : shaft).defaultBlockState());
		}
	}

	private static void fill(ServerLevel level, BlockPos origin, BoundingBox box, BlockState state) {
		for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			set(level, origin.offset(p), state);
		}
	}

	private static void set(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}
}
