package com.mineadd.studio.world;

import static com.mineadd.studio.StudioJson.number;

import com.google.gson.JsonObject;
import com.mineadd.studio.StudioPack;
import java.util.Locale;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Urat ore yang ditambahkan ke bioma vanilla dan bioma buatan sendiri. */
public final class StudioOres {
	private StudioOres() {}

	public static void register(Identifier id, JsonObject o, StudioPack pack) {
		String dimension = GsonHelper.getAsString(o, "dimension", "overworld");
		String block = GsonHelper.getAsString(o, "block");
		TagKey<Biome> biomes;
		String targets;
		int bottom = 0;
		int top = 127;
		switch (dimension) {
			case "overworld" -> {
				biomes = BiomeTags.IS_OVERWORLD;
				bottom = -64;
				top = 319;
				String deep = o.has("deepslate") && !o.get("deepslate").isJsonNull() ? GsonHelper.getAsString(o, "deepslate") : block;
				// Tuff punya tag sendiri sejak 26.4; di atas y 4 memakai bijih batu biasa, sama seperti bijih bawaan
				String tuff = tag("height_specific_ore_replaceables");
				String high = "{\"predicate_type\":\"minecraft:height_match\",\"min_inclusive\":4,\"max_inclusive\":2031}";
				targets = String.join(",", target(tag("stone_ore_replaceables"), block), target(tag("deepslate_ore_replaceables"), deep),
						target("{\"predicate_type\":\"minecraft:all_of\",\"rules\":[" + high + "," + tuff + "]}", block), target(tuff, deep));
			}
			case "nether" -> {
				biomes = BiomeTags.IS_NETHER;
				targets = target(tag("base_stone_nether"), block);
			}
			case "end" -> {
				biomes = BiomeTags.IS_END;
				targets = target("{\"predicate_type\":\"minecraft:block_match\",\"block\":\"minecraft:end_stone\"}", block);
			}
			default -> throw new IllegalArgumentException("dimensi \"" + dimension + "\" tidak dikenal");
		}
		int minY = (int) number(o, "minY", bottom, bottom, top);
		int maxY = (int) number(o, "maxY", top, minY, top);
		int rarity = (int) number(o, "rarity", 1, 1, 1000);
		String amount = rarity > 1 ? "{\"type\":\"minecraft:rarity_filter\",\"chance\":" + rarity + "}"
				: "{\"type\":\"minecraft:count\",\"count\":" + (int) number(o, "count", 8, 1, 100) + "}";

		Identifier feature = id.withPrefix("ore/");
		pack.put("data/" + id.getNamespace() + "/worldgen/feature/" + feature.getPath() + ".json",
				String.format(Locale.ROOT, """
				{"type":"minecraft:ore","size":%d,"discard_chance_on_air_exposure":%.3f,"targets":[%s]}""",
				(int) number(o, "size", 6, 1, 64), number(o, "hidden", 0, 0, 1), targets));
		pack.put("data/" + id.getNamespace() + "/worldgen/placed_feature/" + feature.getPath() + ".json", """
				{"feature":"%s","placement":[%s,{"type":"minecraft:in_square"},{"type":"minecraft:height_range","height":\
				{"type":"minecraft:%s","min_inclusive":{"absolute":%d},"max_inclusive":{"absolute":%d}}},{"type":"minecraft:biome"}]}"""
				.formatted(feature, amount, GsonHelper.getAsString(o, "shape", "uniform").equals("trapezoid") ? "trapezoid" : "uniform",
						minY, maxY));
		BiomeModifications.addFeature(context -> context.hasTag(biomes), GenerationStep.Decoration.UNDERGROUND_ORES,
				ResourceKey.create(Registries.PLACED_FEATURE, feature));
	}

	private static String tag(String name) {
		return "{\"predicate_type\":\"minecraft:tag_match\",\"tag\":\"minecraft:" + name + "\"}";
	}

	private static String target(String rule, String block) {
		return "{\"target\":" + rule + ",\"state\":" + WorldNames.state(block) + "}";
	}
}
