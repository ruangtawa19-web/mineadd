package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.registry.ModParticles.Element;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Tongkat memperkuat spell: sedikit untuk semua elemen, jauh lebih banyak untuk elemennya sendiri. Dipakai server dan client. */
public final class Wands {
	public enum Tier {
		COMMON, RARE, LEGEND;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public int percent(boolean own) {
			return Math.round(((own ? Balance.WAND_OWN : Balance.WAND_ANY)[ordinal()] - 1) * 100);
		}
	}

	public record Wand(Tier tier, Element element) {
		private boolean suits(Element first, Element second) {
			return element == first || element == second;
		}
	}

	/** Semua yang bisa merapal spell, termasuk Tongkat Pemula. */
	public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM, Mineadd.id("wands"));
	private static final Map<Item, Wand> ALL = new HashMap<>();

	private Wands() {}

	public static void add(Item item, Tier tier, Element element) {
		ALL.put(item, new Wand(tier, element));
	}

	/** @return null untuk Tongkat Pemula dan yang bukan tongkat */
	public static Wand of(ItemStack stack) {
		return of(stack.getItem());
	}

	/** Bisa dipanggil saat item masih didaftarkan; ItemStack belum boleh dibuat pada saat itu. */
	public static Wand of(Item item) {
		return ALL.get(item);
	}

	public static boolean holds(Player player) {
		return player.isHolding(stack -> stack.is(TAG));
	}

	/** Tangan utama menang; dua tongkat tidak dijumlahkan. */
	private static Wand held(Player player) {
		return of(player.getMainHandItem().is(TAG) ? player.getMainHandItem() : player.getOffhandItem());
	}

	/** second null = bukan gabungan. Sihir gabungan cukup cocok dengan salah satu elemennya. */
	public static float power(Player player, Element first, Element second) {
		return power(held(player), first, second);
	}

	/** Tongkat paling cocok yang dibawa, di tangan atau tidak. 0 = tidak membawa tongkat sama sekali. */
	public static float best(Player player, Element first, Element second) {
		float best = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			best = stack.is(TAG) ? Math.max(best, power(of(stack), first, second)) : best;
		}
		return best;
	}

	private static float power(Wand wand, Element first, Element second) {
		return wand == null ? 1 : (wand.suits(first, second) ? Balance.WAND_OWN : Balance.WAND_ANY)[wand.tier.ordinal()];
	}

	/** Mana yang dibayar dengan tongkat di tangan. */
	public static int mana(Player player, int price, Element first, Element second) {
		Wand wand = held(player);
		return wand != null && wand.tier == Tier.LEGEND && wand.suits(first, second) ? Math.max(1, Math.round(price * Balance.WAND_THRIFT)) : price;
	}
}
