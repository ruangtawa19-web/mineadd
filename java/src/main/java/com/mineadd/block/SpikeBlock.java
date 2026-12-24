package com.mineadd.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Batu runcing gua: berdiri di lantai atau menggantung di langit-langit. */
public class SpikeBlock extends Block {
	public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
	private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

	public SpikeBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(HANGING, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HANGING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
