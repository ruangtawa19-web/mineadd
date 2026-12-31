package com.mineadd.story;

import com.mineadd.Mineadd;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Memasang dungeon kedua sedikit demi sedikit di latar, sementara pemain masih di dungeon pertama. */
final class DeepBuilder {
	/** Naikkan kalau bentuk di DeepPlace berubah, supaya world lama dipasang ulang. */
	static final int VERSION = 5;
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final int WIDE = (DeepPlace.LENGTH + 16) / 16 + 1, DEEP = DeepPlace.SIDE / 16 + 1;
	/** Potongan 16x16 berikutnya. */
	private int next;

	/** @return sudah selesai */
	boolean build(ServerLevel level, long millis) {
		long until = Util.getMillis() + millis;
		while (next < WIDE * DEEP * 2) {
			if (Util.getMillis() >= until) {
				return false;
			}
			place(level, next / (DEEP * 2), next % (DEEP * 2) - DEEP);
			if (++next == WIDE * DEEP * 2) {
				Mineadd.LOG.info("Dungeon kedua selesai dipasang");
			}
		}
		return true;
	}

	private static void place(ServerLevel level, int cx, int cz) {
		LevelChunk chunk = level.getChunkAt(DeepPlace.ORIGIN.offset(cx * 16, 0, cz * 16));
		for (int x = cx * 16; x < cx * 16 + 16; x++) {
			for (int z = cz * 16; z < cz * 16 + 16; z++) {
				column(level, chunk, x, z, DeepPlace.LOW, DeepPlace.HIGH);
			}
		}
	}

	private static void column(ServerLevel level, LevelChunk chunk, int x, int z, int from, int to) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		DeepPlace.Column column = new DeepPlace.Column(x, z);
		for (int y = Math.max(from, column.bottom); y < Math.min(to, column.ceiling); y++) {
			BlockState state = DeepPlace.state(column.at(y));
			if (chunk.getBlockState(at.setWithOffset(DeepPlace.ORIGIN, x, y, z)) != state) {
				level.setBlock(at, state, FLAGS);
			}
		}
	}

	/** Pasang lagi jembatan dan celah pintu, yang berubah selama cerita. */
	static void restore(ServerLevel level) {
		for (int x = DeepPlace.EDGE; x < DeepPlace.BRIDGE_END; x++) {
			restore(level, x, DeepPlace.BRIDGE + 1, -16, 4);
		}
		for (int x = DeepPlace.DOOR; x < DeepPlace.DOOR + 2; x++) {
			restore(level, x, 1, 0, 5);
		}
	}

	private static void restore(ServerLevel level, int x, int side, int from, int to) {
		for (int z = -side; z <= side; z++) {
			column(level, level.getChunkAt(DeepPlace.ORIGIN.offset(x, 0, z)), x, z, from, to);
		}
	}
}
