package com.mineadd.registry;

import com.mineadd.Mineadd;
import com.mineadd.item.BeginnerWandItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class ModItems {
	public static final Item WAND_BEGINNER =
			new BeginnerWandItem(Ids.item("wand_beginner").stacksTo(1).rarity(Rarity.UNCOMMON));

	private ModItems() {}

	public static void register() {
		Registry.register(BuiltInRegistries.ITEM, Mineadd.id("wand_beginner"), WAND_BEGINNER);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(tab -> tab.accept(WAND_BEGINNER));
	}
}
