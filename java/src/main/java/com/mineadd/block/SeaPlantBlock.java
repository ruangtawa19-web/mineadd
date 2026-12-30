package com.mineadd.block;

import net.minecraft.world.entity.LivingEntity;
import com.mineadd.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** Tumbuhan yang selalu terendam, jadi tidak pernah ada kantong udara di sekitar batangnya. */
public class SeaPlantBlock extends Block implements LiquidBlockContainer {
	public SeaPlantBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return Fluids.WATER.getSource();
	}

	@Override
	public boolean canPlaceLiquid(LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, FluidState fluid) {
		return false;
	}

	@Override
	public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
		return false;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(24) == 0) {
			level.addParticle(ModParticles.WISP, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0.03, 0);
		}
	}
}
