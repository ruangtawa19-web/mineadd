package com.mineadd.cooking;

import com.mineadd.rune.Stat;
import java.util.Comparator;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Satu item untuk semua hidangan dengan cara masak yang sama; yang mana disimpan di komponennya. Efeknya selalu dihitung dari rumus yang berlaku sekarang. */
class DishPlate extends Item {
	DishPlate(Properties properties) {
		super(properties);
	}

	static FoodProperties food(Dish dish) {
		CookRules.Served served = CookRules.served(dish);
		return new FoodProperties(served.hunger(), served.saturation(), false);
	}

	@Override
	public Component getName(ItemStack stack) {
		Dish dish = stack.get(Kitchen.DISH);
		return dish == null ? super.getName(stack) : dish.name();
	}

	/** Kenyangnya harus ada di komponen bawaan; kalau rumusnya berubah, hidangan lama ikut dan tetap bisa ditumpuk dengan yang baru. */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
		Dish dish = stack.get(Kitchen.DISH);
		if (dish != null && owner.tickCount % 40 == 0) {
			FoodProperties now = food(dish);
			if (!now.equals(stack.get(DataComponents.FOOD))) {
				stack.set(DataComponents.FOOD, now);
			}
		}
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
		Dish dish = stack.get(Kitchen.DISH);
		if (dish != null && user instanceof ServerPlayer player) {
			Supper.eat(player, dish);
		}
		return super.finishUsingItem(stack, level, user);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		Dish dish = stack.get(Kitchen.DISH);
		if (dish != null) {
			describe(dish, lines);
		}
	}

	/** Semua efeknya, dari rumus yang sama dengan yang dijalankan saat dimakan. */
	static void describe(Dish dish, Consumer<Component> lines) {
		CookRules.Served served = CookRules.served(dish);
		lines.accept(Component.translatable("mineadd.dish.hunger", served.hunger()).withStyle(ChatFormatting.GRAY));
		restores(lines, "health", served.health(), served.over(), ChatFormatting.RED);
		restores(lines, "mana", served.mana(), served.over(), ChatFormatting.AQUA);
		restores(lines, "energy", served.energy(), served.over(), ChatFormatting.YELLOW);
		served.buff().entrySet().stream().sorted(Comparator.comparing(Map.Entry<Stat, Float>::getKey)).forEach(e -> lines.accept(Component.empty().append(e.getKey().line(e.getValue())).withStyle(ChatFormatting.BLUE)));
		if (served.warm() && served.buffTicks() > 0) {
			lines.accept(Component.translatable("mineadd.dish.warm").withStyle(ChatFormatting.BLUE));
		}
		if (served.buffTicks() > 0) {
			lines.accept(Component.translatable("mineadd.dish.lasts", served.buffTicks() / 20).withStyle(ChatFormatting.DARK_GRAY));
		}
		if (served.cleanse() > 0) {
			lines.accept(Component.translatable("mineadd.dish.cleanse", Math.round(served.cleanse() * 100)).withStyle(ChatFormatting.GREEN));
		}
		if (served.poison()) {
			lines.accept(Component.translatable("mineadd.dish.poison").withStyle(ChatFormatting.RED));
		}
		if (served.risk() > 0) {
			lines.accept(Component.translatable("mineadd.dish.raw", Math.round(served.risk() * 100)).withStyle(ChatFormatting.RED));
		}
	}

	private static void restores(Consumer<Component> lines, String what, float percent, int over, ChatFormatting color) {
		if (percent > 0) {
			Component line = Component.translatable("mineadd.dish.restore." + what, Math.max(1, Math.round(percent)));
			lines.accept((over == 0 ? Component.empty().append(line) : Component.translatable("mineadd.dish.slowly", line, over / 20)).withStyle(color));
		}
	}
}
