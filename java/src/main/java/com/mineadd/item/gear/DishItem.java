package com.mineadd.item.gear;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.cooking.Quality;
import com.mineadd.magic.Vitals;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Daging monster dan masakannya. Efeknya ada di FoodProperties; mana ditambahkan di sini karena bukan efek Minecraft. */
public class DishItem extends Item {
	protected final float mana;

	protected DishItem(float mana, Properties properties) {
		super(properties);
		this.mana = mana;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
		if (mana > 0 && user instanceof ServerPlayer player) {
			Vitals.of(player).gainMana(mana * Quality.factor(Quality.of(stack)));
		}
		return super.finishUsingItem(stack, level, user);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		if (Quality.of(stack) > Quality.PLAIN) {
			Quality.describe(stack, mana, lines); // angka di baris .tip hanya berlaku untuk mutu biasa
		} else {
			Gear.tip(this, lines);
		}
	}
}
