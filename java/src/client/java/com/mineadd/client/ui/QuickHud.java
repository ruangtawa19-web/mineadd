package com.mineadd.client.ui;

import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.magic.Vitals;
import com.mineadd.quick.QuickItem;
import com.mineadd.quick.QuickPayload;
import com.mineadd.quick.WeaponCycle;
import com.mineadd.registry.ModSounds;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;

/** Tombol makan, minum ramuan, dan ganti senjata tanpa membuka tas, dan kotaknya di samping kotak skill. Berlaku di mana saja, bukan hanya di dungeon. */
public final class QuickHud {
	/** B sengaja dihindari: Ctrl+B menyalakan narator, dan Ctrl sering ditahan untuk lari. */
	private static final Map<QuickItem, KeyMapping> KEYS = new EnumMap<>(Map.of(
			QuickItem.FOOD, new KeyMapping("key.mineadd.eat", InputConstants.KEY_H, VitalsHud.CATEGORY),
			QuickItem.BLOOD, new KeyMapping("key.mineadd.drink_blood", InputConstants.KEY_N, VitalsHud.CATEGORY),
			QuickItem.MANA, new KeyMapping("key.mineadd.drink_mana", InputConstants.KEY_Y, VitalsHud.CATEGORY)));
	private static final KeyMapping WEAPON = new KeyMapping("key.mineadd.weapon", InputConstants.KEY_GRAVE, VitalsHud.CATEGORY);
	private static final int SLOT = 22;

	/** Lihat WeaponCycle.next. */
	private static int last, swapped = Inventory.INVENTORY_SIZE - 1;

	private QuickHud() {}

	static List<KeyMapping> keys() {
		List<KeyMapping> all = new ArrayList<>(List.of(WEAPON));
		all.addAll(KEYS.values());
		return all;
	}

	static void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		boolean free = player != null && mc.gui.screen() == null && player.isAlive() && !player.isSpectator();
		if (free && WeaponCycle.fights(player.getMainHandItem())) {
			last = player.getInventory().getSelectedSlot();
		}
		KEYS.forEach((item, key) -> {
			while (key.consumeClick()) {
				if (free) {
					use(player, item);
				}
			}
		});
		while (WEAPON.consumeClick()) {
			if (free) {
				switchWeapon(mc, player);
			}
		}
	}

	private static void use(LocalPlayer player, QuickItem item) {
		int slot = item.find(player);
		Component problem = slot < 0 ? Component.translatable("mineadd.quick.none." + id(item)) : problem(player, item, player.getInventory().getItem(slot));
		if (problem != null) {
			refuse(player, problem);
		} else if (ClientPlayNetworking.canSend(QuickPayload.TYPE)) {
			ClientPlayNetworking.send(new QuickPayload(item));
		}
	}

	/** @return null kalau bisa dipakai sekarang. Server memeriksanya lagi; ini hanya supaya pemain tahu alasannya. */
	private static Component problem(LocalPlayer player, QuickItem item, ItemStack stack) {
		boolean full = switch (item) {
			case FOOD -> !player.getFoodData().needsFood();
			case BLOOD -> player.getHealth() >= player.getMaxHealth();
			case MANA -> VitalsHud.mana() >= Vitals.MAX;
		};
		return full ? Component.translatable("mineadd.quick.full." + id(item)) : wait(player, item, stack) > 0 ? Component.translatable("mineadd.quick.wait") : null;
	}

	/** Bagian jeda yang tersisa, 0 sampai 1. */
	private static float wait(LocalPlayer player, QuickItem item, ItemStack stack) {
		return item == QuickItem.FOOD ? VitalsHud.meal() / (float) Balance.MEAL_REST : player.getCooldowns().getCooldownPercent(stack, 0);
	}

	private static void switchWeapon(Minecraft mc, LocalPlayer player) {
		Inventory bag = player.getInventory();
		int slot = WeaponCycle.next(bag, last, swapped);
		if (slot < 0) {
			refuse(player, Component.translatable("mineadd.quick.none.weapon"));
		} else if (Inventory.isHotbarSlot(slot)) {
			bag.setSelectedSlot(slot); // Minecraft sendiri yang mengabari server
		} else {
			// Nomor tempat di tas sama dengan nomor slot di layar inventori pemain
			mc.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot, bag.getSelectedSlot(), ContainerInput.SWAP, player);
			swapped = slot;
		}
	}

	private static void refuse(LocalPlayer player, Component why) {
		player.sendOverlayMessage(why);
		player.playSound(ModSounds.DENIED, 0.5f, 1);
	}

	private static String id(QuickItem item) {
		return item.name().toLowerCase(java.util.Locale.ROOT);
	}

	/** x, y = tepat sesudah kotak skill terakhir. Hanya benda yang ada di tas yang punya kotak; layar sempit memakai baris di atas kotak skill. */
	static void render(GuiGraphicsExtractor g, Minecraft mc, int x, int y) {
		List<QuickItem> shown = KEYS.keySet().stream().filter(item -> item.find(mc.player) >= 0).toList();
		int width = shown.size() * (SLOT + 1);
		if (x + width > g.guiWidth()) {
			x = g.guiWidth() - width - 2;
			y -= 34;
		}
		for (QuickItem item : shown) {
			ItemStack stack = mc.player.getInventory().getItem(item.find(mc.player));
			boolean usable = problem(mc.player, item, stack) == null;
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("skill/slot"), x, y, SLOT, SLOT);
			g.item(stack, x + 3, y + 3);
			g.itemDecorations(mc.font, new ItemStack(stack.getItem()), x + 3, y + 3, String.valueOf(mc.player.getInventory().countItem(stack.getItem())));
			if (item == QuickItem.FOOD) { // jeda ramuan sudah digambar renderItemDecorations
				g.pose().pushMatrix();
				g.fill(x + 3, y + 19 - Mth.ceil(16 * wait(mc.player, item, stack)), x + 19, y + 19, 0xA0FFFFFF);
				g.pose().popMatrix();
			}
			KeyMapping key = KEYS.get(item);
			VitalsHud.label(g, mc.font, VitalsHud.shortName(key), x + 11, y - 9, usable);
			x += SLOT + 1;
		}
	}
}
