package com.mineadd.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hiasan yang lebih kecil dari satu blok penuh. Tungku api jiwa mengeluarkan bara dan bunyi api. */
public class PropBlock extends Block {
	private final VoxelShape shape;
	private final boolean burning;

	public PropBlock(Properties properties, VoxelShape shape, boolean burning) {
		super(properties);
		this.shape = shape;
		this.burning = burning;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!burning) {
			return;
		}
		if (random.nextInt(3) == 0) {
			level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 1.1,
					pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, 0.03, 0);
		}
		if (random.nextInt(20) == 0) {
			level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6f, 0.7f, false);
		}
	}
}
