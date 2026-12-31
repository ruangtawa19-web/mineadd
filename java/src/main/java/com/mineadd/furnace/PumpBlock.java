package com.mineadd.furnace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Pompa Angin: ditekan pemain atau diberi redstone, ia meniup tungku di sebelahnya jadi lebih panas untuk sementara. */
public class PumpBlock extends Block {
	/** Sekali ditekan cukup untuk setengah menit. */
	static final int BLOW = 600;
	public static final BooleanProperty BLOWING = BooleanProperty.create("blowing");
	private static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	PumpBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BLOWING, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, BLOWING);
	}

	/** Moncongnya menghadap tungku kalau ada di sebelahnya, kalau tidak menjauhi pemain. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction way = Direction.Plane.HORIZONTAL.stream().filter(d -> context.getLevel().getBlockState(context.getClickedPos().relative(d)).is(Furnaces.FURNACE)).findFirst().orElse(context.getHorizontalDirection());
		return defaultBlockState().setValue(FACING, way).setValue(BLOWING, context.getLevel().hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/** Pompa yang menempel di tungku ini; 0 tidak ada, 1 ada, 2 sedang meniup. */
	static int beside(Level level, BlockPos furnace) {
		int best = 0;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState state = level.getBlockState(furnace.relative(side));
			if (state.is(Furnaces.PUMP)) {
				best = Math.max(best, state.getValue(BLOWING) ? 2 : 1);
			}
		}
		return best;
	}

	private void blow(BlockState state, Level level, BlockPos pos) {
		level.setBlockAndUpdate(pos, state.setValue(BLOWING, true));
		level.playSound(null, pos, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.BLOCKS, 0.4f, 1.4f);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide()) {
			blow(state, level, pos);
			((ServerLevel) level).getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(pos)); // ditekan lagi = waktunya mulai lagi
			level.scheduleTick(pos, this, BLOW);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
		if (!level.isClientSide()) {
			boolean powered = level.hasNeighborSignal(pos);
			if (powered && !state.getValue(BLOWING)) {
				blow(state, level, pos);
			}
			if (powered && !level.getBlockTicks().hasScheduledTick(pos, this)) {
				level.scheduleTick(pos, this, BLOW);
			}
		}
	}

	/** Selama redstone masih menyala ia terus meniup. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.hasNeighborSignal(pos)) {
			level.scheduleTick(pos, this, BLOW);
		} else {
			level.setBlockAndUpdate(pos, state.setValue(BLOWING, false));
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(BLOWING)) {
			Direction way = state.getValue(FACING);
			level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5 + way.getStepX() * 0.45, pos.getY() + 0.4, pos.getZ() + 0.5 + way.getStepZ() * 0.45, way.getStepX() * 0.12, 0, way.getStepZ() * 0.12);
			if (random.nextInt(12) == 0) {
				level.playLocalSound(pos, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.BLOCKS, 0.15f, 1.6f, false);
			}
		}
	}
}
