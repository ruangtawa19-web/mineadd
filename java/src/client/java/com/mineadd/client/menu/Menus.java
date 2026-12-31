package com.mineadd.client.menu;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Menukar layar bawaan dengan layar Mineadd. Turunan layar bawaan, termasuk dua di bawah, tidak ikut ditukar. */
public final class Menus {
	/** Daftar dunia bawaan: mencari, mengganti nama, menyalin, menghapus. */
	static final class WorldList extends SelectWorldScreen {
		WorldList(Screen back) {
			super(back);
		}
	}

	static final class ClassicInventory extends InventoryScreen {
		ClassicInventory(Player player) {
			super(player);
		}
	}

	private Menus() {}

	public static Screen swap(Minecraft mc, Screen screen) {
		if (screen == null) {
			return null;
		}
		Class<?> type = screen.getClass();
		if (type == TitleScreen.class) {
			return new HomeScreen();
		}
		if (type == InventoryScreen.class && mc.player != null && !mc.player.hasInfiniteMaterials() && InventoryStyle.current() != InventoryStyle.KLASIK) {
			return new SceneInventoryScreen(mc.player, InventoryStyle.current());
		}
		if (type == SelectWorldScreen.class || type == JoinMultiplayerScreen.class) {
			Screen back = mc.gui.screen() instanceof StyleScreen ? new HomeScreen() : mc.gui.screen();
			Screen next = type == SelectWorldScreen.class ? new WorldsScreen(back) : screen;
			return InventoryStyle.isChosen() ? next : new StyleScreen(back, next);
		}
		return screen;
	}

	/** Tombol pilihan inventori di layar bawaan yang berhubungan dengan masuk dunia. */
	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
			if (screen instanceof JoinMultiplayerScreen || screen instanceof PauseScreen pause && pause.showsPauseMenu()) {
				Screens.getWidgets(screen).add(Button.builder(label(), b -> mc.gui.setScreen(new StyleScreen(screen, screen))).bounds(width - 116, 6, 110, 20).build());
			}
		});
	}

	static Component label() {
		return Component.translatable("mineadd.inventory.button", InventoryStyle.current().title());
	}
}
