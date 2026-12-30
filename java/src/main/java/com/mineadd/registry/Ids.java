package com.mineadd.registry;

import com.mineadd.Mineadd;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Sifat awal benda dan blok yang sudah membawa id-nya: Minecraft menolak membuat keduanya tanpa id. */
public final class Ids {
	private Ids() {}

	public static Item.Properties item(String id) {
		return item(Mineadd.id(id));
	}

	public static Item.Properties item(Identifier id) {
		return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
	}

	/** Item sebuah blok: namanya memakai nama bloknya. */
	public static Item.Properties blockItem(String id) {
		return item(id).useBlockDescriptionPrefix();
	}

	public static Item.Properties blockItem(Identifier id) {
		return item(id).useBlockDescriptionPrefix();
	}

	public static BlockBehaviour.Properties block(String id) {
		return block(id, BlockBehaviour.Properties.of());
	}

	public static BlockBehaviour.Properties block(String id, BlockBehaviour.Properties properties) {
		return properties.setId(ResourceKey.create(Registries.BLOCK, Mineadd.id(id)));
	}
}
