package com.mineadd.cooking;

import com.mineadd.item.gear.Meal;
import java.util.function.Consumer;
import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.StringUtil;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/** Mutu masakan dari Perfect Zone, yang sudah tidak ada sejak Uji Coba 7. Hanya dibaca, supaya masakan bermutu dari world lama tetap berlaku. */
public final class Quality {
	public static final int PLAIN = 1, TASTY = 2, PERFECT = 3;
	public static final DataComponentType<Integer> COMPONENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mineadd.id("quality"),
			DataComponentType.<Integer>builder().persistent(Codec.intRange(PLAIN, PERFECT)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	private Quality() {}

	public static int of(ItemStack stack) {
		return stack.getOrDefault(COMPONENT, PLAIN);
	}

	/** Pengali lama efek dan mana. */
	public static float factor(int quality) {
		return 1 + (quality - PLAIN) * 0.5f;
	}

	public static Component title(int quality) {
		return Component.translatable("mineadd.quality." + quality).withStyle(quality == PERFECT ? ChatFormatting.GOLD : quality == TASTY ? ChatFormatting.GREEN : ChatFormatting.WHITE);
	}

	/** Baris mutu, lalu efek yang dibaca langsung dari makanannya, jadi angkanya selalu cocok. */
	public static void describe(ItemStack stack, float mana, Consumer<Component> lines) {
		if (of(stack) > PLAIN) {
			lines.accept(title(of(stack)));
		}
		FoodProperties food = stack.get(DataComponents.FOOD);
		if (food != null) {
			for (Meal.Effect e : Meal.effects(stack)) {
				MutableComponent name = Component.translatable(e.effect().getDescriptionId());
				if (e.effect().getAmplifier() > 0) {
					name = Component.translatable("potion.withAmplifier", name, Component.translatable("potion.potency." + e.effect().getAmplifier()));
				}
				lines.accept(Component.translatable("potion.withDuration", name, StringUtil.formatTickDuration(e.effect().getDuration(), 20)).withStyle(ChatFormatting.BLUE));
			}
		}
		if (mana > 0) {
			lines.accept(Component.translatable("mineadd.dish.mana", Math.round(mana * factor(of(stack)))).withStyle(ChatFormatting.BLUE));
		}
	}
}
