package com.mineadd.client.ui;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Benda untuk digambar di layar resep. */
final class Shown {
	private Shown() {}

	/** Bahan yang boleh diganti (batu bara atau arang) ditampilkan bergantian. */
	static ItemStack of(Ingredient ingredient) {
		List<Holder<Item>> all = ingredient.items().toList();
		return all.isEmpty() ? ItemStack.EMPTY : new ItemStack(all.get((int) (Util.getMillis() / 1200 % all.size())));
	}

	static Slot slot(net.minecraft.client.gui.components.inventory.SlotWidget widget) {
		return widget == null ? null : widget.slot();
	}
}
