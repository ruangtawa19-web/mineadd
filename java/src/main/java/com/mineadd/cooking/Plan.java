package com.mineadd.cooking;

import com.mineadd.registry.Recipes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;

/**
 * Apa yang akan jadi dari isi stasiun sekarang. Dihitung sama persis di layar dan di server.
 * formula = hidangan dari rumus, null = masakan beresep. problem = kenapa belum bisa dimasak, null = bisa. missing = alat yang belum terpasang.
 */
public record Plan(ItemStack dish, Dish formula, Method method, int time, int portions, List<Tool> missing, Component problem) {
	/** batch = porsi paling banyak sekali masak. null = belum ada bahan. */
	public static Plan of(Level level, List<ItemStack> grid, Method method, int batch, Predicate<Tool> has) {
		List<ItemStack> parts = grid.stream().filter(s -> !s.isEmpty()).toList();
		if (parts.isEmpty()) {
			return null;
		}
		int portions = Math.min(batch, parts.stream().mapToInt(ItemStack::getCount).min().orElse(1));
		StationRecipe recipe = Recipes.find(level, StationRecipe.TYPE, CraftingInput.of(parts.size(), 1, parts)).orElse(null);
		if (recipe != null && recipe.method() == method) {
			return new Plan(recipe.result().copy(), null, method, recipe.time(), portions, recipe.tools().stream().filter(has.negate()).toList(), null);
		}
		List<Food> foods = new ArrayList<>();
		List<Part> mobs = new ArrayList<>();
		for (ItemStack stack : parts) {
			Part part = stack.get(Kitchen.PART);
			Food food = Food.of(stack);
			if (stack.is(Food.TOXIC)) {
				return wrong(method, portions, Component.translatable("mineadd.station.toxic", stack.getHoverName()));
			}
			if (part != null) {
				mobs.add(part);
			} else if (food != null) {
				foods.add(food);
			} else {
				return wrong(method, portions, recipe != null ? Component.translatable("mineadd.station.use", recipe.method().tool.title()) : Component.translatable("mineadd.station.not_food", stack.getHoverName()));
			}
		}
		Dish dish = Dish.of(method, foods, mobs);
		if (dish == null) {
			return wrong(method, portions, Component.translatable("mineadd.station.two_parts"));
		}
		return new Plan(Kitchen.dish(dish, 1), dish, method, CookRules.time(dish), portions, Stream.of(method.tool).filter(has.negate()).toList(), null);
	}

	private static Plan wrong(Method method, int portions, Component problem) {
		return new Plan(ItemStack.EMPTY, null, method, 1, portions, List.of(), problem);
	}

	public boolean ready() {
		return problem == null && missing.isEmpty();
	}

	/** Lamanya untuk semua porsi di stasiun level ini, sebelum dipercepat apinya. */
	public int time(int level) {
		return Upgrade.time(level, Math.round(time * (1 + CookRules.rules().stove().portion() * (portions - 1))));
	}

	boolean same(Plan other) {
		return method == other.method && ItemStack.isSameItemSameComponents(dish, other.dish);
	}
}
