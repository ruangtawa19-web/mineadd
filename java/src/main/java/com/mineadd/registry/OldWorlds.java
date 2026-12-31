package com.mineadd.registry;

import com.mineadd.Mineadd;
import com.mojang.datafixers.DataFixer;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.fixes.References;

/**
 * World dari Minecraft lama. Minecraft menerjemahkan isi world-nya sendiri, tapi hanya untuk mob dan blok yang ia kenal: atribut,
 * perlengkapan, dan isi wadah milik mod tertinggal dalam bentuk lama lalu terbuang saat dibaca. Di sini mob mod disamarkan jadi zombie
 * dan wadah mod jadi peti selama penerjemahan, lalu id aslinya dikembalikan.
 */
public final class OldWorlds {
	private static final String REAL_ID = "mineadd_id";
	private static final String[] ENTITIES = {"Entities", "entities", "Passengers"};
	/** Item tunggal dan daftar item yang disimpan wadah mod di luar "Items". */
	private static final String DISH = "dish", MELT = "melt";
	private static final String OLD_RULE = "mineaddNetherEnd";

	private OldWorlds() {}

	private static boolean hasContent(DataFixTypes type) {
		return type == DataFixTypes.CHUNK || type == DataFixTypes.ENTITY_CHUNK;
	}

	public static void before(DataFixTypes type, CompoundTag tag, int from, int to) {
		if (from < to && hasContent(type)) {
			swapAll(tag, true);
		}
	}

	public static void after(DataFixTypes type, DataFixer fixer, CompoundTag tag, int from, int to) {
		if (type == DataFixTypes.SAVED_DATA_GAME_RULES) {
			renameRule(tag.getCompoundOrEmpty("data"));
		} else if (from < to && hasContent(type)) {
			swapAll(tag, false);
			for (Tag each : tag.getListOrEmpty("block_entities")) {
				if (each instanceof CompoundTag block && isOurs(block)) {
					loneItems(fixer, block, from, to);
				}
			}
		}
	}

	private static boolean isOurs(CompoundTag tag) {
		return tag.getStringOr("id", "").startsWith(Mineadd.ID + ":");
	}

	private static void swapAll(CompoundTag tag, boolean hide) {
		for (Tag block : tag.getListOrEmpty("block_entities")) {
			swap(block, "minecraft:chest", hide);
		}
		for (String list : ENTITIES) {
			for (Tag entity : tag.getListOrEmpty(list)) {
				swap(entity, "minecraft:zombie", hide);
				if (entity instanceof CompoundTag compound) {
					swapAll(compound, hide);
				}
			}
		}
	}

	private static void swap(Tag tag, String mask, boolean hide) {
		if (!(tag instanceof CompoundTag thing)) {
			return;
		}
		if (hide && isOurs(thing)) {
			thing.putString(REAL_ID, thing.getStringOr("id", ""));
			thing.putString("id", mask);
		} else if (!hide && thing.contains(REAL_ID)) {
			thing.putString("id", thing.getStringOr(REAL_ID, ""));
			thing.remove(REAL_ID);
		}
	}

	private static void loneItems(DataFixer fixer, CompoundTag block, int from, int to) {
		if (block.get(DISH) instanceof CompoundTag dish && !dish.isEmpty()) {
			block.put(DISH, item(fixer, dish, from, to));
		}
		if (block.get(MELT) instanceof ListTag melt) {
			melt.replaceAll(each -> item(fixer, each, from, to));
		}
	}

	private static Tag item(DataFixer fixer, Tag item, int from, int to) {
		return fixer.update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, item), from, to).getValue();
	}

	/** Dulu gamerule bernama bebas dan nilainya teks; sekarang namanya harus id. */
	private static void renameRule(CompoundTag rules) {
		if (rules.contains(OLD_RULE)) {
			String id = Mineadd.id("nether_end").toString();
			if (!rules.contains(id)) {
				rules.put(id, ByteTag.valueOf(rules.getStringOr(OLD_RULE, "false").equals("true")));
			}
			rules.remove(OLD_RULE);
		}
	}
}
