package com.mineadd.cooking;

import com.mineadd.Mineadd;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Sembilan golongan bahan, lalu rempah. Item mana saja yang masuk ada di tag mineadd:bahan_masak/*, jadi item baru cukup ditambah di sana.
 * Nama dan urutannya tersimpan di item pemain: boleh menambah di akhir, jangan menghapus, mengganti nama, atau menukar urutannya.
 */
public enum Food {
	MEAT(false, 0xC8584A), FISH(false, 0xF09A70), VEGETABLE(false, 0x86B84A), FRUIT(false, 0xE04A5C), GRAIN(false, 0xE4CC88), MUSHROOM(false, 0xB08A68), MILK(false, 0xF4F0E4), EGG(false, 0xF6C94C),
	SWEET(false, 0xE8A24C), SALT(true, 0xF0F0F4), PEPPER(true, 0x4A443E), CHILI(true, 0xD8281E), SHALLOT(true, 0xB05A8C), GARLIC(true, 0xEFE6D6), GINGER(true, 0xD8B070), TURMERIC(true, 0xF09A1C),
	CINNAMON(true, 0x9A5A30);

	public static final List<Food> GROUPS = Arrays.stream(values()).filter(f -> !f.spice).toList(), SPICES = Arrays.stream(values()).filter(f -> f.spice).toList();
	/** Bahan bawaan yang beracun: ditolak dengan pesan. */
	public static final TagKey<Item> TOXIC = TagKey.create(Registries.ITEM, Mineadd.id("bahan_masak/toxic"));

	public final boolean spice;
	public final int color;
	public final TagKey<Item> tag = TagKey.create(Registries.ITEM, Mineadd.id("bahan_masak/" + id()));

	Food(boolean spice, int color) {
		this.spice = spice;
		this.color = color;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Seperti "Daging". */
	public Component word() {
		return Component.translatable("mineadd.food." + id());
	}

	/** Sebutan rempah di belakang nama hidangan menurut banyaknya, seperti "Pedas" lalu "Sangat Pedas". */
	Component taste(int count) {
		Component taste = Component.translatable("mineadd.food." + id() + ".taste");
		return count == 1 ? taste : Component.translatable("mineadd.food.very." + count, taste);
	}

	/** @return null kalau bukan bahan masak biasa */
	public static Food of(ItemStack stack) {
		return stack.isEmpty() ? null : Arrays.stream(values()).filter(f -> stack.is(f.tag)).findFirst().orElse(null);
	}

	public static Food byId(String id) {
		return Arrays.stream(values()).filter(f -> f.id().equals(id)).findFirst().orElse(null);
	}
}
