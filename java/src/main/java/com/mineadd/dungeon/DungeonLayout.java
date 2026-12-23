package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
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
	public static final Vec3 ARIA_START = new Vec3(3.5, 0, 2.5);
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
		room(level, origin, HALL, random, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS);
		room(level, origin, ARENA, random, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
		room(level, origin, TREASURE, random, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES);
		fill(level, origin, ARENA_GATE, Blocks.AIR.defaultBlockState());
		fill(level, origin, TREASURE_DOOR, Blocks.IRON_BARS.defaultBlockState()
				.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true));

		for (int x = 6; x <= 18; x += 6) {
			for (int z : new int[] {-5, 5}) {
				pillar(level, origin, x, z, HALL.maxY() - 1, Blocks.POLISHED_DEEPSLATE);
			}
		}
		for (int x : new int[] {29, 43}) {
			for (int z : new int[] {-9, 9}) {
				pillar(level, origin, x, z, ARENA.maxY() - 1, Blocks.POLISHED_BLACKSTONE);
			}
		}
		// Api jiwa di tepi arena dan lentera berantai di atasnya, supaya bosnya kelihatan jelas.
		for (int x : new int[] {27, 36, 45}) {
			for (int z : new int[] {-12, 12}) {
				set(level, origin.offset(x, 0, z), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
				set(level, origin.offset(x, 1, z), Blocks.SOUL_CAMPFIRE.defaultBlockState());
			}
		}
		for (int x : new int[] {33, 39}) {
			for (int z : new int[] {-4, 4}) {
				for (int y = ARENA.maxY() - 1; y > 8; y--) {
					set(level, origin.offset(x, y, z), Blocks.CHAIN.defaultBlockState());
				}
				lantern(level, origin, x, 8, z, Blocks.LANTERN);
			}
		}
		for (int z : new int[] {-3, 3}) {
			lantern(level, origin, 53, TREASURE.maxY() - 1, z, Blocks.LANTERN);
		}
		for (int x : new int[] {3, 12, 21}) {
			lantern(level, origin, x, HALL.maxY() - 1, 0, Blocks.SOUL_LANTERN);
		}

		BlockPos chest = origin.offset(CHEST);
		level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
		if (level.getBlockEntity(chest) instanceof RandomizableContainerBlockEntity box) {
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

	/** Kotak berongga: dinding di tepi, udara di dalam. Sambungan ruangan memakai dinding ruangan terakhir. */
	private static void room(ServerLevel level, BlockPos origin, BoundingBox box, RandomSource random, Block wall, Block cracked) {
		for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			boolean edge = p.getX() == box.minX() || p.getX() == box.maxX() || p.getY() == box.minY()
					|| p.getY() == box.maxY() || p.getZ() == box.minZ() || p.getZ() == box.maxZ();
			Block block = edge ? (random.nextInt(6) == 0 ? cracked : wall) : Blocks.AIR;
			set(level, origin.offset(p), block.defaultBlockState());
		}
	}

	private static void pillar(ServerLevel level, BlockPos origin, int x, int z, int top, Block block) {
		for (int y = 0; y <= top; y++) {
			set(level, origin.offset(x, y, z), block.defaultBlockState());
		}
		for (int y = 3; y < top; y += 5) {
			set(level, origin.offset(x, y, z), Blocks.SEA_LANTERN.defaultBlockState());
		}
	}

	private static void lantern(ServerLevel level, BlockPos origin, int x, int y, int z, Block block) {
		set(level, origin.offset(x, y, z), block.defaultBlockState().setValue(LanternBlock.HANGING, true));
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
