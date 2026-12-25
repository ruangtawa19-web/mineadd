package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.dungeon.Prologue;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Menukar gambar tampilan Minecraft dengan milik Mineadd: tombol di semua menu, bar tombol dan nyawa hanya di dalam dungeon. */
public final class Skin {
	private static final Map<ResourceLocation, ResourceLocation> MENU = map("widget/button", "widget/button_highlighted", "widget/button_disabled",
			"widget/slider", "widget/slider_highlighted", "widget/slider_handle", "widget/slider_handle_highlighted",
			"widget/text_field", "widget/text_field_highlighted", "widget/scroller", "widget/scroller_background",
			"widget/tab", "widget/tab_highlighted", "widget/tab_selected", "widget/tab_selected_highlighted",
			"widget/checkbox", "widget/checkbox_highlighted", "widget/checkbox_selected", "widget/checkbox_selected_highlighted",
			"widget/locked_button", "widget/locked_button_highlighted", "widget/locked_button_disabled",
			"widget/unlocked_button", "widget/unlocked_button_highlighted", "widget/unlocked_button_disabled");
	private static final Map<ResourceLocation, ResourceLocation> HUD = map("hud/hotbar", "hud/hotbar_selection",
			"hud/hotbar_offhand_left", "hud/hotbar_offhand_right", "hud/experience_bar_background", "hud/experience_bar_progress",
			"hud/heart/container", "hud/heart/container_blinking", "hud/heart/full", "hud/heart/full_blinking", "hud/heart/half",
			"hud/heart/half_blinking", "hud/food_empty", "hud/food_half", "hud/food_full", "hud/food_empty_hunger",
			"hud/food_half_hunger", "hud/food_full_hunger", "hud/armor_empty", "hud/armor_half", "hud/armor_full");

	private Skin() {}

	private static Map<ResourceLocation, ResourceLocation> map(String... paths) {
		Map<ResourceLocation, ResourceLocation> out = new HashMap<>();
		for (String path : paths) {
			out.put(ResourceLocation.withDefaultNamespace(path), Mineadd.id(path));
		}
		return out;
	}

	public static ResourceLocation swap(ResourceLocation sprite) {
		ResourceLocation ours = MENU.get(sprite);
		if (ours == null && inDungeon()) {
			ours = HUD.get(sprite);
		}
		return ours == null ? sprite : ours;
	}

	public static boolean inDungeon() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.level.dimension() == Prologue.DIMENSION;
	}
}
