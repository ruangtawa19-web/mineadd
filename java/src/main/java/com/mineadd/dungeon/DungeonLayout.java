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
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/**
 * Denah dungeon, relatif terhadap origin. Lantai yang diinjak ada di y = 0, +X = makin dalam.
 * AULA (0..24) lalu ARENA (24..48) lalu pintu besi lalu RUANG HARTA (48..58).
 */
public final class DungeonLayout {
	public static final BoundingBox HALL = new BoundingBox(0, -1, -9, 24, 7, 9);
	public static final BoundingBox ARENA = new BoundingBox(24, -1, -13, 48, 13, 13);
	public static final BoundingBox TREASURE = new BoundingBox(48, -1, -5, 58, 5, 5);
	private static final BoundingBox ARENA_GATE = new BoundingBox(24, 0, -2, 24, 4, 2);
	private static final BoundingBox TREASURE_DOOR = new BoundingBox(48, 0, -1, 48, 2, 1);

	public static final Vec3 PLAYER_START = new Vec3(3.5, 0, 0.5);
	public static final Vec3 BOSS_SPAWN = new Vec3(38.5, 0, 0.5);
	/** Bos muncul begitu pemain melewati x ini. */
	public static final int BOSS_TRIGGER_X = 27;
	private static final BlockPos CHEST = new BlockPos(56, 0, 0);

	public static final List<Vec3> MOB_SPAWNS = List.of(
			new Vec3(10.5, 0, -6.5), new Vec3(10.5, 0, 6.5), new Vec3(16.5, 0, 0.5),
			new Vec3(21.5, 0, -5.5), new Vec3(21.5, 0, 5.5));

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
		for (int x : new int[] {29, 43}) {
			for (int z : new int[] {-9, 9}) {
				pillar(level, origin, x, z, arenaTop, ModBlocks.WARDEN_PILLAR, ModBlocks.CHISELED_WARDEN, ModBlocks.WARDEN_RUNE);
			}
		}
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
		// Lingkaran rune menyala di lantai arena: penerang utama sekaligus penanda tempat bos
		for (int x = ARENA.minX() + 1; x < ARENA.maxX(); x++) {
			for (int z = ARENA.minZ() + 1; z < ARENA.maxZ(); z++) {
				double r = Math.hypot(x - 36, z);
				if (r >= 7.5 && r < 8.5) {
					boolean lit = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(z, x - 36)) / 7.5), 3) == 0;
					set(level, origin.offset(x, -1, z), (lit ? ModBlocks.WARDEN_RUNE : ModBlocks.WARDEN_BRICKS).defaultBlockState());
				}
			}
		}
		for (int x : new int[] {27, 36, 45}) {
			for (int z : new int[] {-12, 12}) {
				set(level, origin.offset(x, 0, z), ModBlocks.CHISELED_WARDEN.defaultBlockState());
				set(level, origin.offset(x, 1, z), ModBlocks.SOUL_BRAZIER.defaultBlockState());
			}
		}
		// Digantung tinggi supaya tidak menghalangi kamera ultimate
		for (int x : new int[] {33, 39}) {
			for (int z : new int[] {-4, 4}) {
				set(level, origin.offset(x, arenaTop, z), ModBlocks.CRYPT_CHAIN.defaultBlockState());
				set(level, origin.offset(x, arenaTop - 1, z), ModBlocks.CRYPT_LANTERN.defaultBlockState());
			}
		}
		for (int z : new int[] {-3, 3}) {
			set(level, origin.offset(53, TREASURE.maxY() - 1, z), ModBlocks.CRYPT_LANTERN.defaultBlockState());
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

	public static void openTreasureDoor(ServerLevel level, BlockPos origin) {
		fill(level, origin, TREASURE_DOOR, Blocks.AIR.defaultBlockState());
	}

	public static boolean isTreasureOpen(ServerLevel level, BlockPos origin) {
		return level.getBlockState(origin.offset(48, 1, 0)).isAir();
	}

	public static boolean contains(BlockPos origin, Vec3 pos) {
		BlockPos rel = BlockPos.containing(pos).subtract(origin);
		return HALL.isInside(rel) || ARENA.isInside(rel) || TREASURE.isInside(rel);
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
