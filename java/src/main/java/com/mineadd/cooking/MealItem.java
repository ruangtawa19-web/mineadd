package com.mineadd.cooking;

import com.mineadd.item.gear.DishItem;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;

/** Masakan stasiun. Penjelasannya dibaca dari efeknya sendiri. */
class MealItem extends DishItem {
	MealItem(float mana, Properties properties) {
		super(mana, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		Quality.describe(stack, mana, lines);
	}

	/** Campuran tanpa resep: nama dan gambarnya mengikuti sifat bahan yang paling banyak. */
	static final class Home extends MealItem {
		Home(Properties properties) {
			super(0, properties);
		}

		@Override
		public Component getName(ItemStack stack) {
			return Component.translatable(getDescriptionId() + "." + stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(0)).value());
		}
	}
}
