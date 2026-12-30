package com.mineadd.cooking;

import com.mineadd.item.gear.Meal;
import java.util.function.Consumer;
import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/** Mutu masakan dari ketepatan panas. PLAIN tidak disimpan di item, jadi menumpuk dengan masakan dari panci atau meja kerja. */
public final class Quality {
	public static final int BURNT = 0, PLAIN = 1, TASTY = 2, PERFECT = 3;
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

	/** Lezat: efek 1,5 kali lebih lama. Sempurna: 2 kali, dan lebih mengenyangkan. Kekuatan efeknya tetap, supaya masakan tidak mengalahkan ramuan. */
	static ItemStack apply(ItemStack stack, int quality) {
		return apply(stack, quality, 1);
	}

	/** stretch = pengali lama efek dari level stasiunnya. */
	static ItemStack apply(ItemStack stack, int quality, float stretch) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		if (quality <= PLAIN || food == null) {
			return stack;
		}
		stack.set(COMPONENT, quality);
		List<Meal.Effect> effects = Meal.effects(stack).stream().map(e -> {
			MobEffectInstance old = e.effect();
			return new Meal.Effect(new MobEffectInstance(old.getEffect(), Math.round(old.getDuration() * factor(quality) * stretch), old.getAmplifier()), e.probability());
		}).toList();
		stack.set(DataComponents.FOOD, new FoodProperties(food.nutrition() + (quality == PERFECT ? 2 : 0), food.saturation() * (quality == PERFECT ? 1.25f : 1), food.canAlwaysEat()));
		Meal.setEffects(stack, effects);
		return stack;
	}

	public static Component title(int quality) {
		return Component.translatable("mineadd.quality." + quality).withStyle(quality == PERFECT ? ChatFormatting.GOLD : quality == TASTY ? ChatFormatting.GREEN : quality == PLAIN ? ChatFormatting.WHITE : ChatFormatting.RED);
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
