package com.mineadd.cooking;

import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.LevelReader;
import net.minecraft.core.particles.ParticleTypes;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Panci masak tanpa layar menu: klik kanan dengan bahan untuk memasukkannya, tangan kosong untuk mengambilnya lagi,
 * dan mangkuk untuk mengambil masakan yang jadi. Hanya mendidih di atas api.
 */
public class CookingPotBlock extends BaseEntityBlock {
	public enum Soup implements StringRepresentable {
		EMPTY, RAW, BOILING, DONE;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Soup> SOUP = EnumProperty.create("soup", Soup.class);
	/** Panci digantung di tiang karena di bawahnya api, walaupun apinya sedang padam. */
	public static final BooleanProperty HANGING = BooleanProperty.create("hanging");
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 10, 15);

	public CookingPotBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SOUP, Soup.EMPTY).setValue(HANGING, false));
	}

	private static boolean hangs(BlockState below) {
		return below.is(BlockTags.CAMPFIRES) || below.is(BlockTags.FIRE) || below.is(Blocks.LAVA);
	}

	static boolean hot(BlockGetter level, BlockPos pot) {
		BlockState below = level.getBlockState(pot.below());
		return below.is(BlockTags.CAMPFIRES) ? below.getValue(BlockStateProperties.LIT) : below.is(BlockTags.FIRE) || below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.LAVA);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SOUP, HANGING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(HANGING, hangs(context.getLevel().getBlockState(context.getClickedPos().below())));
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return side == Direction.DOWN ? state.setValue(HANGING, hangs(neighbor)) : state;
	}

	/** Panci yang dipasang perintah, struktur, atau mod lain tidak lewat getStateForPlacement. */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
		BlockState right = state.setValue(HANGING, hangs(level.getBlockState(pos.below())));
		if (right != state) {
			level.setBlockAndUpdate(pos, right);
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CookingPotBlockEntity pot) || !pot.accepts(stack)) {
			return InteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (!level.isClientSide()) {
			pot.give(player, stack);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		// Memegang benda yang bukan bahan: jangan mengganggu, misalnya menaruh blok atau minum ramuan
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CookingPotBlockEntity pot) {
			pot.takeBack(player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		Soup soup = state.getValue(SOUP);
		if (soup == Soup.BOILING || soup == Soup.DONE && hot(level, pos)) {
			for (int i = soup == Soup.BOILING ? 2 : 1; i > 0; i--) {
				level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.65, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.05, 0);
			}
		}
		if (soup == Soup.BOILING && random.nextInt(3) == 0) {
			level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.4f, 0.8f + random.nextFloat() * 0.3f, false);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CookingPotBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, Cooking.POT_ENTITY, (world, pos, now, pot) -> pot.cook());
	}
}
