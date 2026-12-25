package com.mineadd.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Blok tipis yang menghadap pemain saat dipasang: gerbang jeruji dan batu nisan. */
public class FacingBlock extends HorizontalDirectionalBlock {
	private final VoxelShape alongX;
	private final VoxelShape alongZ;

	/** Ukuran dalam piksel untuk arah utara: lebar di x, tinggi, dan tebal di z, selalu di tengah blok. */
	public FacingBlock(Properties properties, double width, double height, double depth) {
		super(properties);
		alongX = Block.box(8 - width / 2, 0, 8 - depth / 2, 8 + width / 2, height, 8 + depth / 2);
		alongZ = Block.box(8 - depth / 2, 0, 8 - width / 2, 8 + depth / 2, height, 8 + width / 2);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return simpleCodec(p -> new FacingBlock(p, 16, 16, 16));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(FACING).getAxis() == Direction.Axis.Z ? alongX : alongZ;
	}
}
