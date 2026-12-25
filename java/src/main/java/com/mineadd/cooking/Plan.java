package com.mineadd.cooking;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/** Apa yang akan jadi dari isi stasiun sekarang. Dihitung sama persis di layar dan di server. */
public record Plan(ItemStack dish, int heat, int time, int portions, List<Tool> missing) {
	/** Paling banyak porsi sekali masak. */
	public static final int BATCH = 4;
	private static final int HOME_HEAT = 4, HOME_TIME = 160, HOME_PARTS = 2;

	/** null = bahannya belum bisa dimasak. */
	public static Plan of(Level level, List<ItemStack> grid, Predicate<Tool> has) {
		List<ItemStack> parts = grid.stream().filter(s -> !s.isEmpty()).toList();
		if (parts.isEmpty()) {
			return null;
		}
		int portions = Math.min(BATCH, parts.stream().mapToInt(ItemStack::getCount).min().orElse(1));
		StationRecipe recipe = level.getRecipeManager().getRecipeFor(StationRecipe.TYPE, CraftingInput.of(parts.size(), 1, parts), level).map(RecipeHolder::value).orElse(null);
		if (recipe != null) {
			return new Plan(recipe.result().copy(), recipe.heat(), recipe.time(), portions, recipe.tools().stream().filter(has.negate()).toList());
		}
		if (parts.size() < HOME_PARTS || !parts.stream().allMatch(FoodTag::any)) {
			return null;
		}
		boolean vessel = List.of(Tool.values()).stream().anyMatch(t -> t.vessel() && has.test(t));
		return new Plan(home(parts), HOME_HEAT, HOME_TIME, portions, vessel ? List.of() : List.of(Tool.POT));
	}

	/** Masakan Rumahan: kenyangnya dari jumlah bahan, efeknya dari sifat yang muncul minimal dua kali. Sengaja kalah dari masakan beresep. */
	private static ItemStack home(List<ItemStack> parts) {
		int[] tags = FoodTag.count(parts);
		FoodTag main = FoodTag.PROTEIN;
		List<FoodProperties.PossibleEffect> effects = new ArrayList<>();
		for (FoodTag tag : FoodTag.values()) {
			int n = tags[tag.ordinal()];
			if (n > tags[main.ordinal()]) {
				main = tag;
			}
			if (n >= FoodTag.STRONG) {
				effects.add(new FoodProperties.PossibleEffect(new MobEffectInstance(tag.effect, 20 * tag.seconds * Math.min(n, FoodTag.FULL) / FoodTag.STRONG, 0), 1));
			}
		}
		ItemStack dish = new ItemStack(Kitchen.HOME_DISH);
		int hunger = Math.min(10, 3 + parts.size());
		dish.set(DataComponents.FOOD, new FoodProperties(hunger, hunger, false, 1.6f, Optional.empty(), effects));
		dish.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(main.ordinal()));
		return dish;
	}

	public boolean ready() {
		return missing.isEmpty();
	}

	boolean same(Plan other) {
		return ItemStack.isSameItemSameComponents(dish, other.dish);
	}
}
