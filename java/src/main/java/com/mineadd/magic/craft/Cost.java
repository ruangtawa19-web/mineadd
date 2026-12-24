package com.mineadd.magic.craft;

import com.mineadd.Mineadd;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Bahan racikan: sebuah tag dan jumlahnya, jadi paket lain bisa menambah pilihannya. Isi tag ditulis dari yang paling murah, dan itu yang dipakai lebih dulu. */
public record Cost(TagKey<Item> tag, int count) {
	private static Cost of(String tag, int count) {
		return new Cost(TagKey.create(Registries.ITEM, Mineadd.id("racik/" + tag)), count);
	}

	public static List<Cost> of(Formula formula) {
		List<Cost> all = new ArrayList<>(List.of(of("gulungan", 1), of(Formula.id(formula.element()), 1)));
		if (!formula.extras().isEmpty()) {
			all.add(of("efek", formula.extras().size() * 4));
		}
		if (!formula.boosts().isEmpty()) {
			all.add(of("penguat", formula.boosts().size()));
		}
		return all;
	}

	public List<Item> items() {
		return BuiltInRegistries.ITEM.getTag(tag).map(set -> set.stream().map(Holder::value).toList()).orElse(List.of());
	}

	public int owned(Player player) {
		return items().stream().mapToInt(player.getInventory()::countItem).sum();
	}

	/** Panggil hanya sesudah {@link #owned} cukup untuk semua bahan. Tag tiap bahan tidak boleh berbagi item. */
	void take(Player player) {
		Inventory bag = player.getInventory();
		int left = count;
		for (Item item : items()) {
			for (int i = 0; i < bag.getContainerSize() && left > 0; i++) {
				ItemStack stack = bag.getItem(i);
				if (stack.is(item)) {
					int used = Math.min(left, stack.getCount());
					stack.shrink(used);
					left -= used;
				}
			}
		}
		bag.setChanged();
	}
}
