package com.mineadd.block;

import net.minecraft.world.entity.InsideBlockEffectApplier;
import com.mineadd.hydra.HydraRun;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Dasar lubang gerbang Hydra: yang jatuh ke sini masuk dungeonnya. */
public class HydraPortalBlock extends Block {
	public HydraPortalBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
		if (entity instanceof ServerPlayer player && player.isAlive() && !HydraRun.isInside(level)) {
			HydraRun.get(player.level().getServer()).enterGate(player, pos);
		}
	}
}
