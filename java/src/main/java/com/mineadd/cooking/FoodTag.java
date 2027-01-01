package com.mineadd.cooking;

import com.mineadd.Mineadd;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Sifat bahan. Menentukan efek Masakan Rumahan, yaitu campuran yang tidak ada di daftar resep. Isi tag dibuat models/dapur.py. */
public enum FoodTag {
	PROTEIN(0xFFE8605A, MobEffects.DAMAGE_BOOST, 45), SPICE(0xFFF0A030, MobEffects.MOVEMENT_SPEED, 45), LIQUID(0xFF58A9DC, MobEffects.FIRE_RESISTANCE, 45),
	CARB(0xFFE0C050, MobEffects.ABSORPTION, 60), HERB(0xFF74C45A, MobEffects.REGENERATION, 6);

	/** Sebanyak ini bahan sudah penuh; mulai STRONG efeknya muncul. */
	public static final int FULL = 3, STRONG = 2;
	public final int color;
	public final TagKey<Item> tag = TagKey.create(Registries.ITEM, Mineadd.id("food/" + name().toLowerCase(Locale.ROOT)));
	final Holder<MobEffect> effect;
	final int seconds;

	FoodTag(int color, Holder<MobEffect> effect, int seconds) {
		this.color = color;
		this.effect = effect;
		this.seconds = seconds;
	}

	public static int[] count(List<ItemStack> grid) {
		int[] out = new int[values().length];
		for (ItemStack stack : grid) {
			for (FoodTag tag : values()) {
				out[tag.ordinal()] += stack.is(tag.tag) ? 1 : 0;
			}
		}
		return out;
	}

	public static boolean any(ItemStack stack) {
		for (FoodTag tag : values()) {
			if (stack.is(tag.tag)) {
				return true;
			}
		}
		return false;
	}

	public Component title() {
		return Component.translatable("mineadd.food_tag." + name().toLowerCase(Locale.ROOT));
	}
}
