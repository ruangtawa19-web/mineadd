package com.mineadd.quick;

import com.mineadd.item.gear.Meal;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Vitals;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Benda yang langsung dipakai dari tas lewat satu tombol, tanpa dipegang dan tanpa menunggu dikunyah. Dipilih dengan aturan yang sama di client dan server, tapi hanya server yang memakainya. */
public enum QuickItem {
	FOOD, BLOOD, MANA;

	/** Hanya ramuan yang kena jeda bersama DrinkItem; makanan punya jeda sendiri di Vitals. */
	private Item potion() {
		return this == BLOOD ? Gear.POTION_BLOOD : Gear.POTION_MANA;
	}

	/** @return tempatnya di tas, -1 kalau tidak ada */
	public int find(Player player) {
		Inventory bag = player.getInventory();
		int best = -1, least = Integer.MAX_VALUE;
		for (int i = 0; i < bag.getContainerSize(); i++) {
			ItemStack stack = bag.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			int waste = this == FOOD ? waste(stack, Math.max(1, 20 - player.getFoodData().getFoodLevel())) : stack.is(potion()) ? 0 : -1;
			if (waste >= 0 && waste < least) {
				best = i;
				least = waste;
			}
		}
		return best;
	}

	/**
	 * Makin kecil makin cocok: yang paling mengenyangkan tanpa terbuang, lalu yang paling sedikit terbuang. Masakan berefek disimpan untuk terakhir.
	 * @return -1 kalau tidak boleh dimakan otomatis: beracun, atau bisa dimakan saat kenyang (apel emas, buah chorus, sup mencurigakan) dan terlalu berharga atau berisiko
	 */
	private static int waste(ItemStack stack, int need) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		if (food == null || food.canAlwaysEat() || Meal.effects(stack).stream().anyMatch(e -> e.effect().getEffect().value().getCategory() == MobEffectCategory.HARMFUL)) {
			return -1;
		}
		int fit = food.nutrition() > need ? 100 + food.nutrition() : need - food.nutrition();
		return Meal.effects(stack).isEmpty() ? fit : 1000 + fit;
	}

	/** Pakai sekarang juga. @return false kalau tidak bisa; tidak ada yang terpotong */
	public boolean use(ServerPlayer player) {
		int slot = find(player);
		if (slot < 0 || !player.isAlive() || player.isSpectator()) {
			return false;
		}
		ItemStack stack = player.getInventory().getItem(slot);
		if (player.isUsingItem() && player.getUseItem() == stack || player.getCooldowns().isOnCooldown(stack)) {
			return false;
		}
		Vitals vitals = Vitals.of(player);
		boolean wanted = switch (this) {
			case FOOD -> player.getFoodData().needsFood() && vitals.eat(player);
			case BLOOD -> player.getHealth() < player.getMaxHealth();
			case MANA -> vitals.mana() < Vitals.MAX;
		};
		if (!wanted) {
			return false;
		}
		if (this != FOOD) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, player.getSoundSource(), 0.6f, 1.1f);
		}
		player.getInventory().setItem(slot, stack.finishUsingItem(player.level(), player));
		return true;
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(QuickPayload.TYPE, QuickPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(QuickPayload.TYPE, (payload, context) -> payload.item().use(context.player()));
	}
}
