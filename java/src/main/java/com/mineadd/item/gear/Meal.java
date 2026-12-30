package com.mineadd.item.gear;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** Makanan yang sedang disusun: kenyang, lama makan, dan efeknya. Minecraft menyimpan ketiganya di dua komponen terpisah. */
public final class Meal {
	/** Satu efek makanan dan peluangnya. */
	public record Effect(MobEffectInstance effect, float probability) {}

	public static final float FAST = 0.8f;
	private final FoodProperties.Builder food = new FoodProperties.Builder();
	private final List<Effect> effects = new ArrayList<>();
	private float seconds = Consumable.DEFAULT_CONSUME_SECONDS;
	private Item left;

	public Meal(int hunger, float saturation) {
		food.nutrition(hunger).saturationModifier(saturation);
	}

	public Meal effect(MobEffectInstance effect, float probability) {
		effects.add(new Effect(effect, probability));
		return this;
	}

	public Meal alwaysEdible() {
		food.alwaysEdible();
		return this;
	}

	public Meal fast() {
		seconds = FAST;
		return this;
	}

	/** Yang tersisa sesudah dimakan, misalnya mangkuk. */
	public Meal usingConvertsTo(Item item) {
		left = item;
		return this;
	}

	public Item.Properties on(Item.Properties properties) {
		properties.food(food.build(), consumable(seconds, effects));
		return left == null ? properties : properties.usingConvertsTo(left);
	}

	public static Consumable consumable(float seconds, List<Effect> effects) {
		Consumable.Builder made = Consumables.defaultFood().consumeSeconds(seconds);
		effects.forEach(e -> made.onConsume(new ApplyStatusEffectsConsumeEffect(e.effect(), e.probability())));
		return made.build();
	}

	/** Efek yang diberikan makanan ini saat dimakan. */
	public static List<Effect> effects(ItemStack stack) {
		Consumable eaten = stack.get(DataComponents.CONSUMABLE);
		return eaten == null ? List.of() : eaten.onConsumeEffects().stream().filter(ApplyStatusEffectsConsumeEffect.class::isInstance).map(ApplyStatusEffectsConsumeEffect.class::cast)
				.flatMap(all -> all.effects().stream().map(e -> new Effect(e, all.probability()))).toList();
	}

	/** Mengganti efeknya tanpa mengubah cara, lama, dan suara makannya. */
	public static void setEffects(ItemStack stack, List<Effect> effects) {
		Consumable old = stack.get(DataComponents.CONSUMABLE);
		if (old != null) {
			stack.set(DataComponents.CONSUMABLE, new Consumable(old.consumeSeconds(), old.animation(), old.sound(), old.hasConsumeParticles(), consumable(1, effects).onConsumeEffects()));
		}
	}
}
