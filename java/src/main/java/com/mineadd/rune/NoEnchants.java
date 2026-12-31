package com.mineadd.rune;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Dunia ini tidak punya enchant, gantinya rune. Benda pemain yang sudah terlanjur berenchant dibiarkan; perintah /enchant juga. */
public final class NoEnchants {
	private NoEnchants() {}

	/** @return false kalau penawarannya buku enchant, jadi tidak dijual sama sekali. Barang lain tetap dijual, polos. */
	public static boolean sell(ItemStack result) {
		if (result.is(Items.ENCHANTED_BOOK)) {
			return false;
		}
		if (result.isEnchanted()) {
			result.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		}
		return true;
	}
}
