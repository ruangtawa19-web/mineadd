package com.mineadd.block;

import com.mineadd.dungeon.Prologue;
import com.mineadd.hydra.HydraRun;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Batu pulang: berpindah antara pintu masuk dungeon dan lantai aman yang sudah pernah dicapai. Di dungeon Hydra: jalan keluar. */
public class WaystoneBlock extends PropBlock {
	public WaystoneBlock(Properties properties) {
		super(properties, Block.box(1, 0, 1, 15, 16, 15), false);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (HydraRun.isInside(level)) {
			if (player instanceof ServerPlayer visitor) {
				HydraRun.get(visitor.server).leave(visitor);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (level.dimension() != Prologue.DIMENSION) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer visitor) {
			Prologue.get(visitor.server).run().useWaystone(visitor);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
