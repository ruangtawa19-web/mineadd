package com.mineadd.registry;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;

/** Mencari blok yang cocok dari yang paling dekat. */
public final class Near {
	private Near() {}

	public static Optional<BlockPos> find(BlockPos from, int side, int height, Predicate<BlockPos> fits) {
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(from, side, height, side)) {
			if (fits.test(pos)) {
				return Optional.of(pos.immutable());
			}
		}
		return Optional.empty();
	}
}
