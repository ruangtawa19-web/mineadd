package com.mineadd.metal;

import com.mineadd.registry.ModParticles.Element;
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
	GLACIUM(1100, 8, 7.5f, false, Element.FROST),
	/** Bawah tanah gurun dan badlands. */
	SOLARITE(1000, 8, 7.5f, false, Element.HOLY),
	/** Gua rimbun. */
	VIRIDIUM(900, 8, 7, false, Element.WIND),
	/** Bioma Deep Dark. */
	ABYSSITE(2000, 8.5f, 9, true, Element.SHADOW),
	/** Jauh di bawah Eroded Badlands. */
	INFERNITE(1900, 9, 9, true, Element.FIRE),
	/** Di bawah pulau jamur. */
	ASTRALITE(2300, 10, 10, true, Element.ARCANE),
	/** Dinding dungeon. */
	MYTHRIL(2100, 9.5f, 9.5f, true, Element.SPIRIT);

	public final String id = name().toLowerCase(java.util.Locale.ROOT);
	public final float sword;
	private final int uses;
	private final float speed;
	/** Bijihnya butuh beliung berlian, dan alatnya setara netherite. Yang lain: beliung besi, dan alatnya setara berlian. */
	public final boolean high;
	/** Warna tebasan pedangnya. */
	public final Element element;

	Metal(int uses, float speed, float sword, boolean high, Element element) {
		this.uses = uses;
		this.speed = speed;
		this.sword = sword;
		this.high = high;
		this.element = element;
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
