package com.mineadd.furnace;

import com.mineadd.Mineadd;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Bahan dasar paduan. Item mana saja yang dihitung ada di tag mineadd:paduan/*, bijih mentah dan batangannya sama.
 * Nama dan urutannya tersimpan di item pemain: boleh menambah di akhir, jangan menghapus, mengganti nama, atau menukar urutannya.
 */
public enum Base {
	IRON(2, 0xD8D0C8), GOLD(3, 0xF6C544), COPPER(1, 0xE07A50), REDSTONE(2, 0xC8241C), LAPIS(2, 0x2F55C8), AMETHYST(3, 0xA678E8), DIAMOND(5, 0x5DE6DC), EMERALD(4, 0x2FC860);

	/** 1 sampai 5; paduan memakai yang tertinggi dari bahannya. */
	public final int tier;
	public final int color;
	private final TagKey<Item> tag = TagKey.create(Registries.ITEM, Mineadd.id("paduan/" + id()));

	Base(int tier, int color) {
		this.tier = tier;
		this.color = color;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Sebutan pendek di nama paduan, seperti "Besi". */
	public Component word() {
		return Component.translatable("mineadd.alloy.base." + id());
	}

	/** Sifat yang disumbangkannya, seperti "Keras". */
	public Component trait() {
		return Component.translatable("mineadd.alloy.trait." + id());
	}

	/** @return null kalau bukan bahan tungku */
	public static Base of(ItemStack stack) {
		return stack.isEmpty() ? null : Arrays.stream(values()).filter(b -> stack.is(b.tag)).findFirst().orElse(null);
	}

	public static Base byId(String id) {
		return Arrays.stream(values()).filter(b -> b.id().equals(id)).findFirst().orElse(null);
	}
}
