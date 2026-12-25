package com.mineadd.metal;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/**
 * Logam langka: tiap satu hanya ada di satu macam tempat. Tempat dan jumlahnya diatur models/logam.py (WORLD), resep leburnya juga di sana (SMELT).
 * Angka di sini: ketahanan, kecepatan menambang, dan damage pedang.
 */
public enum Metal implements Tier {
	/** Puncak gunung bersalju. */
	GLACIUM(1100, 8, 7.5f, false),
	/** Bawah tanah gurun dan badlands. */
	SOLARITE(1000, 8, 7.5f, false),
	/** Gua rimbun. */
	VIRIDIUM(900, 8, 7, false),
	/** Bioma Deep Dark. */
	ABYSSITE(2000, 8.5f, 9, true),
	/** Delta basal di Nether. */
	INFERNITE(1900, 9, 9, true),
	/** Dataran tinggi pulau luar End. */
	ASTRALITE(2300, 10, 10, true),
	/** Dinding dungeon. */
	MYTHRIL(2100, 9.5f, 9.5f, true);

	public final String id = name().toLowerCase(java.util.Locale.ROOT);
	public final float sword;
	private final int uses;
	private final float speed;
	/** Bijihnya butuh beliung berlian, dan alatnya setara netherite. Yang lain: beliung besi, dan alatnya setara berlian. */
	public final boolean high;

	Metal(int uses, float speed, float sword, boolean high) {
		this.uses = uses;
		this.speed = speed;
		this.sword = sword;
		this.high = high;
	}

	@Override
	public int getUses() {
		return uses;
	}

	@Override
	public float getSpeed() {
		return speed;
	}

	@Override
	public float getAttackDamageBonus() {
		return high ? 4 : 3;
	}

	@Override
	public TagKey<Block> getIncorrectBlocksForDrops() {
		return high ? BlockTags.INCORRECT_FOR_NETHERITE_TOOL : BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
	}

	@Override
	public int getEnchantmentValue() {
		return high ? 16 : 12;
	}

	@Override
	public Ingredient getRepairIngredient() {
		return Ingredient.of(Metals.INGOTS.get(this));
	}
}
