package com.mineadd.item.gear;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Ramuan sekali minum yang bisa ditumpuk. Semua jenis berbagi satu jeda, supaya tidak ditenggak beruntun saat hampir kalah. Satu-satunya jeda yang tersisa di mod ini: tanpanya Ramuan Mana membuat sihir tanpa batas. */
public class DrinkItem extends Item {
	private final Consumer<ServerPlayer> effect;

	DrinkItem(Consumer<ServerPlayer> effect, Properties properties) {
		super(properties);
		this.effect = effect;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return ItemUtils.startUsingInstantly(level, player, hand);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
		if (!(user instanceof Player player)) {
			return stack;
		}
		if (player instanceof ServerPlayer sp) {
			effect.accept(sp);
			Gear.DRINKS.forEach(drink -> sp.getCooldowns().addCooldown(new ItemStack(drink), GearBalance.DRINK_COOLDOWN));
		}
		return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE));
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return GearBalance.DRINK_TIME;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.DRINK;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		Gear.tip(this, lines);
	}
}
