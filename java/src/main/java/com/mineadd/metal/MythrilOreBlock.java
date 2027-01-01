package com.mineadd.metal;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Bijih mitril yang batunya mengikuti dinding zona dungeon tempatnya tumbuh. Gambar tiap batu dibuat models/logam.py. */
public class MythrilOreBlock extends DropExperienceBlock {
	/** Namanya sama dengan blok batunya: TIDE untuk tide_rock, dan seterusnya. */
	public enum Rock implements StringRepresentable {
		UMBRA, TIDE, VENOM, FROST, STORM, EMBER, ABYSS;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final EnumProperty<Rock> ROCK = EnumProperty.create("rock", Rock.class);

	MythrilOreBlock(UniformInt xp, Properties properties) {
		super(xp, properties);
		registerDefaultState(defaultBlockState().setValue(ROCK, Rock.UMBRA));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ROCK);
	}

	/** Bijih yang menyatu dengan batu ini, null = mitril tidak tumbuh di sana. */
	public static BlockState in(Block stone) {
		String name = BuiltInRegistries.BLOCK.getKey(stone).getPath();
		for (Rock rock : Rock.values()) {
			if (name.equals(rock.getSerializedName() + "_rock")) {
				return Metals.MYTHRIL_ORE.defaultBlockState().setValue(ROCK, rock);
			}
		}
		return null;
	}
}
