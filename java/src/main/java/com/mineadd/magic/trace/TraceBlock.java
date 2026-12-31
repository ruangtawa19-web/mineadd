package com.mineadd.magic.trace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Bekas yang kelihatan. Tidak merambat, tidak menjatuhkan apa pun, dan tidak punya item. Kapan hilangnya diatur {@link Traces}. */
public final class TraceBlock extends Block {
	/** 0 = baru, 2 = hampir hilang. */
	static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
	private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 1, 16);

	final Mark mark;

	TraceBlock(Properties properties, Mark mark) {
		super(properties);
		this.mark = mark;
		registerDefaultState(defaultBlockState().setValue(STAGE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STAGE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return mark.isFlat() ? FLAT : Shapes.block();
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return !mark.isFlat() || level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos near, BlockState nearState, RandomSource random) {
		return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
	}

	/** Yang tidak tercatat (disalin perintah, atau catatannya hilang) menghapus dirinya sendiri. */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!Traces.isKept(level, pos)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Traces.QUIET);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (mark == Mark.FLAME && random.nextInt(6 + state.getValue(STAGE) * 8) == 0) {
			level.addParticle(ParticleTypes.SMOKE, pos.getX() + random.nextDouble(), pos.getY() + 0.4, pos.getZ() + random.nextDouble(), 0, 0.03, 0);
		}
	}
}
