package com.mineadd.cooking;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Meja dapur satu blok; tiang gantungannya menjulang ke blok di atasnya. Alat yang terpasang terlihat di modelnya. */
public class CookingStationBlock extends BaseEntityBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** Hiasan menurut levelnya: 0 polos, 1 emas, 2 emas dan kristal. */
	public static final IntegerProperty LOOK = IntegerProperty.create("look", 0, 2);
	private static final MapCodec<CookingStationBlock> CODEC = simpleCodec(CookingStationBlock::new);
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

	CookingStationBlock(Properties properties) {
		super(properties);
		BlockState state = stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(LOOK, 0);
		for (Tool tool : Tool.values()) {
			state = state.setValue(tool.placed, false);
		}
		registerDefaultState(state);
	}

	@Override
	protected MapCodec<CookingStationBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT, LOOK);
		for (Tool tool : Tool.values()) {
			builder.add(tool.placed);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CookingStationBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide ? null : createTickerHelper(type, Kitchen.STATION_ENTITY, (l, pos, s, station) -> station.tick());
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof CookingStationBlockEntity station) {
			player.openMenu(station);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
		Containers.dropContentsOnDestroy(state, next, level, pos);
		super.onRemove(state, level, pos, next, moved);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		Direction front = state.getValue(FACING);
		// Tungkunya di sisi kiri kalau dilihat dari depan
		Vec3 stove = Vec3.atBottomCenterOf(pos).add(Vec3.atLowerCornerOf(front.getClockWise().getNormal()).scale(0.2));
		if (random.nextInt(10) == 0) {
			level.playLocalSound(stove.x, stove.y, stove.z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8f, 1, false);
		}
		level.addParticle(ParticleTypes.WHITE_SMOKE, stove.x + random.nextDouble() * 0.3 - 0.15, stove.y + 1.25, stove.z + random.nextDouble() * 0.3 - 0.15, 0, 0.05, 0);
		if (random.nextInt(3) == 0) {
			Vec3 mouth = stove.add(Vec3.atLowerCornerOf(front.getNormal()).scale(0.52));
			level.addParticle(ParticleTypes.SMALL_FLAME, mouth.x, mouth.y + 0.25 + random.nextDouble() * 0.2, mouth.z, 0, 0.01, 0);
		}
	}
}
