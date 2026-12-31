package com.mineadd.studio.world;

import com.mineadd.registry.Ids;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import static com.mineadd.studio.StudioJson.number;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mineadd.studio.StudioPack;
import com.mineadd.studio.StudioUpgrade;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Blok buatan sendiri: satu balok penuh. Model, tabel drop, dan tag alat dibuat di sini kalau paket tidak membawanya. */
public final class StudioBlocks {
	private static final Map<String, ResourceKey<BlockSoundSet>> SOUNDS = Map.ofEntries(
			Map.entry("stone", BlockSoundSets.STONE), Map.entry("deepslate", BlockSoundSets.DEEPSLATE), Map.entry("wood", BlockSoundSets.WOOD),
			Map.entry("metal", BlockSoundSets.METAL), Map.entry("amethyst", BlockSoundSets.AMETHYST_BLOCK), Map.entry("glass", BlockSoundSets.GLASS),
			Map.entry("grass", BlockSoundSets.GRASS), Map.entry("gravel", BlockSoundSets.GRAVEL), Map.entry("sand", BlockSoundSets.SAND),
			Map.entry("snow", BlockSoundSets.SNOW), Map.entry("wool", BlockSoundSets.WOOL), Map.entry("sculk", BlockSoundSets.SCULK),
			Map.entry("nether", BlockSoundSets.NETHERRACK), Map.entry("bone", BlockSoundSets.BONE_BLOCK));
	/** Gambar di belakang gambar ore. Yang tidak ada di sini berarti teksturnya sudah satu balok penuh. */
	private static final Map<String, String> BASES = Map.of("stone", "stone", "deepslate", "deepslate",
			"netherrack", "netherrack", "end_stone", "end_stone");

	private StudioBlocks() {}

	/** @return blok yang sudah terdaftar bersama itemnya */
	public static Block register(Identifier id, JsonObject o, StudioPack pack, Consumer<String> problem) {
		String base = BASES.get(GsonHelper.getAsString(o, "base", "full"));
		String tool = GsonHelper.getAsString(o, "tool", "pickaxe");
		String level = GsonHelper.getAsString(o, "level", "none");
		int light = (int) number(o, "light", 0, 0, 15);
		ResourceKey<BlockSoundSet> sound = SOUNDS.getOrDefault(GsonHelper.getAsString(o, "sound", "stone"), BlockSoundSets.STONE);
		float hardness = (float) number(o, "hardness", 3, 0, 100);
		JsonArray xp = GsonHelper.getAsJsonArray(o, "xp", new JsonArray());
		int minXp = xp.size() == 2 ? Math.clamp(xp.get(0).getAsInt(), 0, 100) : 0;
		int maxXp = xp.size() == 2 ? Math.clamp(xp.get(1).getAsInt(), minXp, 100) : 0;

		BlockBehaviour.Properties props = BlockBehaviour.Properties.of().setId(ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, id))
				.strength(hardness, (float) number(o, "resistance", hardness, 0, 1200)).sound(sound).lightLevel(state -> light);
		if (tool.equals("pickaxe") || !level.equals("none")) {
			props.requiresCorrectToolForDrops();
		}
		String path = id.getPath();
		String loot = o.get("drop") instanceof JsonObject drop ? dropLoot(id, drop) : selfLoot(id);
		String texture = id.withPrefix("block/").toString();
		if (!pack.has("assets/" + id.getNamespace() + "/textures/block/" + path + ".png")) {
			problem.accept("gambar blok " + path + " tidak ada");
		}

		// Blok dan item yang sudah dibuat wajib langsung terdaftar, jadi semua yang bisa gagal ada di atas baris ini.
		Block block = Registry.register(BuiltInRegistries.BLOCK, id, GsonHelper.getAsBoolean(o, "falling", false)
				? new ColoredFallingBlock(new ColorRGBA(0xff808080), props)
				: new DropExperienceBlock(UniformInt.of(minXp, maxXp), props));
		Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, Ids.blockItem(id)));

		String assets = "assets/" + id.getNamespace() + "/";
		pack.putIfAbsent(assets + "models/block/" + path + ".json", base == null
				? "{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"" + texture + "\"}}"
				: "{\"parent\":\"mineadd:block/overlay_cube\",\"textures\":{\"base\":\"minecraft:block/" + base
						+ "\",\"overlay\":\"" + texture + "\"}}");
		pack.putIfAbsent(assets + "models/item/" + path + ".json", "{\"parent\":\"" + texture + "\"}");
		pack.putIfAbsent(assets + "items/" + path + ".json", "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + id.withPrefix("item/") + "\"}}");
		pack.putIfAbsent(assets + "blockstates/" + path + ".json", "{\"variants\":{\"\":{\"model\":\"" + texture + "\"}}}");
		pack.putIfAbsent("data/" + id.getNamespace() + "/loot_table/blocks/" + path + ".json", StudioUpgrade.loot(loot));
		if (!tool.equals("none")) {
			pack.tag("block/mineable/" + tool, id.toString());
		}
		if (!level.equals("none")) {
			pack.tag("block/needs_" + level + "_tool", id.toString());
		}
		if (GsonHelper.getAsBoolean(o, "soil", false)) {
			pack.tag("block/dirt", id.toString());
		}
		return block;
	}

	private static String selfLoot(Identifier id) {
		return """
				{"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"%s"}],\
				"conditions":[{"condition":"minecraft:survives_explosion"}]}]}""".formatted(id);
	}

	/** Seperti ore vanilla: Silk Touch memberi bloknya, Fortune menambah isinya. */
	private static String dropLoot(Identifier id, JsonObject drop) {
		int min = (int) number(drop, "min", 1, 0, 64);
		return """
				{"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:alternatives","children":[\
				{"type":"minecraft:item","name":"%s","conditions":[{"condition":"minecraft:match_tool","predicate":\
				{"predicates":{"minecraft:enchantments":[{"enchantments":"minecraft:silk_touch","levels":{"min":1}}]}}}]},\
				{"type":"minecraft:item","name":"%s","functions":[\
				{"function":"minecraft:set_count","count":{"type":"minecraft:uniform","min":%d,"max":%d}},\
				{"function":"minecraft:apply_bonus","enchantment":"minecraft:fortune","formula":"minecraft:ore_drops"},\
				{"function":"minecraft:explosion_decay"}]}]}]}]}""".formatted(id,
				Identifier.parse(GsonHelper.getAsString(drop, "item")), min, (int) number(drop, "max", min, min, 64));
	}
}
