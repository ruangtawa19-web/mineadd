package com.mineadd.cooking;

import com.mineadd.Mineadd;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Panci masak. Semua isinya ada di paket ini, models/panci.py, dan POT di models/item.py, jadi mudah dilepas lagi. */
public final class Cooking {
	public static final Block POT = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id("cooking_pot"),
			new CookingPotBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.2f, 6).sound(BlockSoundSets.LANTERN).noOcclusion()));
	public static final Item POT_ITEM = Registry.register(BuiltInRegistries.ITEM, Mineadd.id("cooking_pot"), new BlockItem(POT, new Item.Properties()));
	public static final BlockEntityType<CookingPotBlockEntity> POT_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mineadd.id("cooking_pot"),
			net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(CookingPotBlockEntity::new, POT).build());

	private Cooking() {}

	public static void register() {
		PotRecipe.TYPE.toString(); // memuat kelasnya, supaya jenis resepnya terdaftar sebelum data dibaca
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Mineadd.id("gear"))).register(tab -> tab.accept(POT_ITEM));
		Kitchen.register();
	}
}
