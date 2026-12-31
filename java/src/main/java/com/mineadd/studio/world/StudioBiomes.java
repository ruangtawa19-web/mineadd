package com.mineadd.studio.world;

import net.minecraft.core.HolderSet;
import static com.mineadd.studio.StudioJson.number;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.studio.StudioJson;
import com.mineadd.studio.StudioPack;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.material.MaterialRules;
import net.minecraft.world.level.levelgen.material.condition.BiomeCondition;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.placement.CaveSurface;

/**
 * Bioma permukaan overworld. Bioma vanilla pertama yang ditumpangi menjadi dasar (gua, ore, mob), lalu warna, tanah,
 * pohon, dan tanaman diganti sesuai Studio. Tempatnya diambil dari sebagian wilayah bioma yang ditumpangi.
 */
public final class StudioBiomes {
	private record Entry(ResourceKey<Biome> key, Set<ResourceKey<Biome>> hosts, double share, MaterialRule ground) {}

	private static final int VEGETATION = 9;
	/** Sebaran kelembapan di dunia kira-kira lonceng dengan lebar ini, dipakai supaya luas bioma mendekati permintaan. */
	private static final double HUMIDITY_SPREAD = 0.3;
	private static final List<Entry> ENTRIES = new ArrayList<>();

	private StudioBiomes() {}

	public static void register(Identifier id, JsonObject o, StudioPack pack, Consumer<String> problem) {
		Set<ResourceKey<Biome>> hosts = new LinkedHashSet<>();
		JsonObject biome = null;
		for (String name : StudioJson.strings(o, "hosts")) {
			Identifier host = Identifier.parse(name);
			JsonObject json = WorldNames.vanillaBiome(host);
			if (json == null) {
				problem.accept(id.getPath() + ": bioma \"" + name + "\" tidak dikenal");
				continue;
			}
			biome = biome == null ? json : biome;
			hosts.add(ResourceKey.create(Registries.BIOME, host));
		}
		if (biome == null) {
			throw new IllegalArgumentException("tidak ada bioma vanilla yang ditumpangi");
		}

		climate(biome, o);
		JsonArray steps = biome.getAsJsonArray("features");
		while (steps.size() <= VEGETATION) {
			steps.add(new JsonArray());
		}
		if (!GsonHelper.getAsBoolean(o, "keepPlants", false)) {
			JsonArray cleared = new JsonArray();
			cleared.add("minecraft:glow_lichen");
			steps.set(VEGETATION, cleared);
		}
		String soil = "minecraft:dirt";
		MaterialRule rule = null;
		if (o.get("ground") instanceof JsonObject g) {
			String top = GsonHelper.getAsString(g, "top", "minecraft:grass_block");
			String under = GsonHelper.getAsString(g, "under", "minecraft:dirt");
			soil = top.equals("minecraft:grass_block") ? "minecraft:dirt" : top;
			rule = ground(top, under, g.has("rock") && !g.get("rock").isJsonNull() ? GsonHelper.getAsString(g, "rock") : null);
		}
		Plants plants = new Plants(id, pack, steps.get(VEGETATION).getAsJsonArray());
		each(o, "rocks", id, problem, plants::rock);
		String dirt = soil;
		each(o, "trees", id, problem, x -> plants.tree(x, dirt));
		each(o, "plants", id, problem, plants::plant);
		mobs(biome, o, id, problem);

		ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, id);
		String text = biome.toString();
		pack.put("data/" + id.getNamespace() + "/worldgen/biome/" + id.getPath() + ".json", text);
		pack.tag("worldgen/biome/is_overworld", id.toString());
		for (String structure : List.of("mineshaft", "ruined_portal_standard", "trial_chambers")) {
			pack.tag("worldgen/biome/has_structure/" + structure, id.toString());
		}
		String village = GsonHelper.getAsString(o, "village", "");
		if (List.of("plains", "desert", "savanna", "snowy", "taiga").contains(village)) {
			pack.tag("worldgen/biome/has_structure/village_" + village, id.toString());
		}
		WorldNames.OWN.add(id);
		ENTRIES.add(new Entry(key, hosts, number(o, "share", 30, 1, 100) / 100, rule));
	}

	private static void climate(JsonObject biome, JsonObject o) {
		biome.addProperty("temperature", number(o, "temperature", biome.get("temperature").getAsDouble(), -1, 2));
		biome.addProperty("downfall", number(o, "downfall", biome.get("downfall").getAsDouble(), 0, 1));
		biome.addProperty("has_precipitation", GsonHelper.getAsBoolean(o, "rain", biome.get("has_precipitation").getAsBoolean()));
		biome.remove("temperature_modifier");
		JsonObject effects = biome.getAsJsonObject("effects");
		JsonObject attributes = biome.getAsJsonObject("attributes");
		JsonObject colors = GsonHelper.getAsJsonObject(o, "colors", new JsonObject());
		for (String name : List.of("sky", "fog", "water", "water_fog", "grass", "foliage")) {
			int color = StudioJson.color(colors, name, -1);
			if (color >= 0) {
				// Warna langit dan kabut sekarang bagian dari suasana, bukan efek bioma
				boolean mood = List.of("sky", "fog", "water_fog").contains(name);
				(mood ? attributes : effects).addProperty((mood ? "minecraft:visual/" : "") + name + "_color", "#%06x".formatted(color));
				if (name.equals("grass")) {
					effects.remove("grass_color_modifier");
				}
			}
		}
		if (o.get("particle") instanceof JsonObject p) {
			attributes.add("minecraft:visual/ambient_particles", JsonParser.parseString(String.format(Locale.ROOT, """
					{"argument":[{"probability":%.5f,"particle":{"type":"mineadd:skill","color":%d,"scale":%.2f,"gravity":%.3f}}],"modifier":"append"}""",
					number(p, "amount", 0.005, 0, 0.05), StudioJson.color(p, "color", 0xffffff), number(p, "scale", 0.7, 0.2, 3),
					number(p, "gravity", 0, -0.5, 0.5))));
		}
	}

	private static MaterialRule ground(String top, String under, String rock) {
		MaterialRule topRule = MaterialRules.state(WorldNames.block(top).defaultBlockState());
		MaterialRule underRule = MaterialRules.state(WorldNames.block(under).defaultBlockState());
		List<MaterialRule> rules = new ArrayList<>(List.of(
				MaterialRules.ifTrue(MaterialRules.stoneDepthCheck(0, false, CaveSurface.FLOOR), MaterialRules.sequence(
						MaterialRules.ifTrue(MaterialRules.waterBlockCheck(-1, 0), topRule), underRule)),
				MaterialRules.ifTrue(MaterialRules.waterStartCheck(-6, -1), MaterialRules.ifTrue(MaterialRules.stoneDepthCheck(0, true, CaveSurface.FLOOR), underRule))));
		if (rock != null) {
			rules.add(MaterialRules.ifTrue(MaterialRules.stoneDepthCheck(0, true, 30, CaveSurface.FLOOR),
					MaterialRules.state(WorldNames.block(rock).defaultBlockState())));
		}
		return MaterialRules.ifTrue(MaterialRules.abovePreliminarySurface(),
				MaterialRules.sequence(rules.toArray(MaterialRule[]::new)));
	}

	private static void mobs(JsonObject biome, JsonObject o, Identifier id, Consumer<String> problem) {
		JsonObject spawners = biome.getAsJsonObject("attributes").getAsJsonObject("minecraft:gameplay/natural_mob_spawns").getAsJsonObject("argument").getAsJsonObject("spawns_by_category");
		if (!GsonHelper.getAsBoolean(o, "keepAnimals", true)) {
			spawners.add("creature", new JsonArray());
		}
		if (!GsonHelper.getAsBoolean(o, "keepMonsters", true)) {
			spawners.add("monster", new JsonArray());
		}
		each(o, "mobs", id, problem, x -> {
			String name = GsonHelper.getAsString(x, "mob");
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(name))
					.orElseThrow(() -> new IllegalArgumentException("mob \"" + name + "\" tidak ada"));
			if (type.getCategory() == MobCategory.MISC) {
				throw new IllegalArgumentException("mob \"" + name + "\" tidak bisa muncul alami");
			}
			int min = (int) number(x, "min", 1, 1, 10);
			String category = type.getCategory().getName();
			if (!spawners.has(category)) {
				spawners.add(category, new JsonArray());
			}
			spawners.getAsJsonArray(category).add(JsonParser.parseString("""
					{"type":"%s","weight":%d,"count":{"type":"minecraft:uniform","min_inclusive":%d,"max_inclusive":%d}}""".formatted(BuiltInRegistries.ENTITY_TYPE.getKey(type),
					(int) number(x, "weight", 30, 1, 1000), min, (int) number(x, "max", 3, min, 10))));
		});
	}

	/** Satu isi yang salah dilaporkan dan dilewati, biomanya tetap jadi. */
	private static void each(JsonObject o, String key, Identifier id, Consumer<String> problem, Consumer<JsonObject> action) {
		for (JsonElement e : GsonHelper.getAsJsonArray(o, key, new JsonArray())) {
			try {
				action.accept(e.getAsJsonObject());
			} catch (RuntimeException ex) {
				problem.accept(id.getPath() + ": " + ex.getMessage());
			}
		}
	}

	/** Pohon, tanaman, dan batu. Selalu ditaruh sesudah isi vanilla supaya urutannya tidak bentrok antar bioma. */
	private static final class Plants {
		private final Identifier biome;
		private final StudioPack pack;
		private final JsonArray step;
		private int next;

		Plants(Identifier biome, StudioPack pack, JsonArray step) {
			this.biome = biome;
			this.pack = pack;
			this.step = step;
		}

		private void add(String configured, double count, String placement) {
			add(configured, count, placement, "");
		}

		/** @param spread sebaran di sekitar tiap titik, sesudah bioma diperiksa */
		private void add(String configured, double count, String placement, String spread) {
			Identifier id = biome.withPath(p -> "biome/" + p + "/" + next);
			next++;
			String world = "data/" + id.getNamespace() + "/worldgen/";
			pack.put(world + "feature/" + id.getPath() + ".json", configured);
			// Kurang dari satu per chunk berarti muncul tiap beberapa chunk.
			String amount = count >= 1 ? "{\"type\":\"minecraft:count\",\"count\":" + Math.round(count) + "}"
					: "{\"type\":\"minecraft:rarity_filter\",\"chance\":" + Math.max(1, Math.round(1 / count)) + "}";
			pack.put(world + "placed_feature/" + id.getPath() + ".json", "{\"feature\":\"" + id + "\",\"placement\":[" + amount
					+ ",{\"type\":\"minecraft:in_square\"}," + placement + ",{\"type\":\"minecraft:biome\"}" + spread + "]}");
			step.add(id.toString());
		}

		void rock(JsonObject o) {
			add("{\"type\":\"minecraft:block_blob\",\"can_place_on\":{\"type\":\"minecraft:matching_block_tag\",\"tag\":\"minecraft:forest_rock_can_place_on\"},\"state\":" + WorldNames.state(GsonHelper.getAsString(o, "block")) + "}",
					number(o, "count", 1, 0.01, 20), "{\"type\":\"minecraft:heightmap\",\"heightmap\":\"MOTION_BLOCKING\"}");
		}

		void plant(JsonObject o) {
			String around = "{\"type\":\"minecraft:trapezoid\",\"min\":-%1$d,\"max\":%1$d,\"plateau\":0}";
			String wide = around.formatted(7);
			add("{\"type\":\"minecraft:simple_block\",\"to_place\":" + WorldNames.state(GsonHelper.getAsString(o, "block")) + "}", number(o, "count", 2, 0.01, 30),
					"{\"type\":\"minecraft:heightmap\",\"heightmap\":\"MOTION_BLOCKING\"}", """
					,{"type":"minecraft:count","count":%d},{"type":"minecraft:offset","x":%s,"y":%s,"z":%s},{"type":"minecraft:block_predicate_filter",\
					"predicate":{"type":"minecraft:matching_blocks","blocks":"minecraft:air"}}""".formatted((int) number(o, "tries", 32, 1, 128), wide, around.formatted(3), wide));
		}

		void tree(JsonObject o, String soil) {
			String trunk = WorldNames.state(GsonHelper.getAsString(o, "trunk", "minecraft:oak_log"));
			String leaves = WorldNames.state(GsonHelper.getAsString(o, "leaves", "minecraft:oak_leaves"));
			String shape = GsonHelper.getAsString(o, "shape", "bulat");
			int height = (int) number(o, "height", 5, 2, 30);
			int radius = (int) number(o, "radius", 2, 1, 4);
			String placement = """
					{"type":"minecraft:surface_water_depth_filter","max_water_depth":0},\
					{"type":"minecraft:heightmap","heightmap":"OCEAN_FLOOR"},\
					{"type":"minecraft:block_predicate_filter","predicate":{"type":"minecraft:not","predicate":\
					{"type":"minecraft:any_of","predicates":[\
					{"type":"minecraft:matching_block_tag","offset":[0,-1,0],"tag":"minecraft:leaves"},\
					{"type":"minecraft:matching_block_tag","offset":[0,-1,0],"tag":"minecraft:logs"},\
					{"type":"minecraft:matching_blocks","offset":[0,-1,0],"blocks":["%s","%s"]}]}}}""".formatted(block(o, "trunk", "minecraft:oak_log"),
					block(o, "leaves", "minecraft:oak_leaves")); // jangan tumbuh di atas pohon lain
			double count = number(o, "count", 3, 0.01, 60);
			if (shape.equals("jamur")) {
				add("{\"type\":\"minecraft:huge_red_mushroom\",\"can_place_on\":{\"type\":\"minecraft:matching_block_tag\",\"tag\":\"minecraft:huge_red_mushroom_can_place_on\"},\"foliage_radius\":" + radius + ",\"cap_provider\":" + leaves
						+ ",\"stem_provider\":" + trunk + "}", count, placement);
				return;
			}
			String two = "\"minimum_size\":{\"type\":\"minecraft:two_layers_feature_size\",\"limit\":1,\"lower_size\":0,\"upper_size\":1}";
			String parts = switch (shape) {
				case "bulat" -> trunk("straight", height, 2, 0) + foliage("blob", radius, 0, "\"height\":3") + two;
				case "besar" -> trunk("fancy", height, 6, 0) + foliage("fancy", radius, 4, "\"height\":4")
						+ "\"minimum_size\":{\"type\":\"minecraft:two_layers_feature_size\",\"limit\":0,\"lower_size\":0,\"upper_size\":0,\"min_clipped_height\":4}";
				case "cemara" -> trunk("straight", height, 2, 1)
						+ foliage("spruce", radius, 1, "\"trunk_height\":{\"type\":\"minecraft:uniform\",\"min_inclusive\":1,\"max_inclusive\":2}")
						+ "\"minimum_size\":{\"type\":\"minecraft:two_layers_feature_size\",\"limit\":2,\"lower_size\":0,\"upper_size\":2}";
				case "payung" -> trunk("forking", height, 2, 2) + foliage("acacia", radius, 0, null) + two;
				case "raksasa" -> trunk("giant", height, 4, 4) + foliage("mega_pine", 0, 0,
						"\"crown_height\":{\"type\":\"minecraft:uniform\",\"min_inclusive\":" + Math.max(3, height / 2) + ",\"max_inclusive\":"
								+ Math.min(24, Math.max(4, height / 2 + 3)) + "}")
						+ "\"minimum_size\":{\"type\":\"minecraft:two_layers_feature_size\",\"limit\":1,\"lower_size\":1,\"upper_size\":2}";
				case "mati" -> trunk("forking", height, 2, 2) + foliage("acacia", 0, 0, null) + two;
				default -> throw new IllegalArgumentException("bentuk pohon \"" + shape + "\" tidak dikenal");
			};
			add("{\"type\":\"minecraft:tree\",\"decorators\":[],\"ignore_vines\":true,\"below_trunk_provider\":{\"type\":\"minecraft:rule_based\",\"rules\":[{\"if_true\":"
					+ "{\"type\":\"minecraft:not\",\"predicate\":{\"type\":\"minecraft:matching_block_tag\",\"tag\":\"minecraft:cannot_replace_below_tree_trunk\"}},\"then\":"
					+ WorldNames.state(soil) + "}]},\"trunk_provider\":" + trunk + ",\"foliage_provider\":"
					+ (shape.equals("mati") ? WorldNames.state("minecraft:air") : leaves) + "," + parts + "}", count, placement);
		}

		private static Identifier block(JsonObject o, String key, String fallback) {
			return Identifier.parse(GsonHelper.getAsString(o, key, fallback).replaceFirst("\\[.*", ""));
		}

		private static String trunk(String type, int height, int a, int b) {
			return "\"trunk_placer\":{\"type\":\"minecraft:" + type + "_trunk_placer\",\"base_height\":" + height
					+ ",\"height_rand_a\":" + a + ",\"height_rand_b\":" + b + "},";
		}

		private static String foliage(String type, int radius, int offset, String extra) {
			return "\"foliage_placer\":{\"type\":\"minecraft:" + type + "_foliage_placer\",\"radius\":" + radius + ",\"offset\":" + offset
					+ (extra == null ? "" : "," + extra) + "},";
		}
	}

	/** Mengambil sebagian rentang kelembapan bioma yang ditumpangi. */
	public static Climate.ParameterList<Holder<Biome>> split(Climate.ParameterList<Holder<Biome>> original, HolderGetter<Biome> biomes) {
		if (ENTRIES.isEmpty()) {
			return original;
		}
		List<Pair<Climate.ParameterPoint, Holder<Biome>>> values = new ArrayList<>(original.values());
		for (Entry entry : ENTRIES) {
			Holder<Biome> own = biomes.getOrThrow(entry.key);
			List<Pair<Climate.ParameterPoint, Holder<Biome>>> next = new ArrayList<>();
			for (var value : values) {
				if (value.getSecond().unwrapKey().filter(entry.hosts::contains).isEmpty()) {
					next.add(value);
					continue;
				}
				Climate.ParameterPoint p = value.getFirst();
				Climate.Parameter h = p.humidity();
				if (entry.share >= 1) {
					next.add(Pair.of(p, own));
					continue;
				}
				// Pita kelembapan yang bersebelahan memberi ujung yang bertemu, supaya wilayahnya luas dan bukan garis-garis.
				boolean high = Math.floorMod(Math.round(bell(Climate.unquantizeCoord(h.min())) * 5), 2) == 0;
				long cut = cut(h, high ? 1 - entry.share : entry.share);
				Climate.ParameterPoint low = humidity(p, new Climate.Parameter(h.min(), cut));
				Climate.ParameterPoint up = humidity(p, new Climate.Parameter(cut, h.max()));
				next.add(Pair.of(low, high ? value.getSecond() : own));
				next.add(Pair.of(up, high ? own : value.getSecond()));
			}
			values = next;
		}
		return new Climate.ParameterList<>(values);
	}

	private static double bell(double humidity) {
		return 1 / (1 + Math.exp(-1.7 * humidity / HUMIDITY_SPREAD));
	}

	/** Titik yang membagi isi pita sesuai bagian yang diminta, bukan sekadar membagi lebarnya. */
	private static long cut(Climate.Parameter h, double part) {
		double from = bell(Climate.unquantizeCoord(h.min()));
		double at = from + (bell(Climate.unquantizeCoord(h.max())) - from) * part;
		return Math.clamp(Climate.quantizeCoord((float) (Math.log(at / (1 - at)) * HUMIDITY_SPREAD / 1.7)), h.min(), h.max());
	}

	private static Climate.ParameterPoint humidity(Climate.ParameterPoint p, Climate.Parameter humidity) {
		return new Climate.ParameterPoint(p.temperature(), humidity, p.continentalness(), p.erosion(), p.depth(), p.weirdness(), p.offset());
	}

	/** Tanah bioma Studio diperiksa lebih dulu, sisanya aturan asli. @param present bioma yang ada di chunk ini */
	public static MaterialRule ground(MaterialRule original, Set<Holder<Biome>> present) {
		List<MaterialRule> rules = new ArrayList<>();
		for (Entry entry : ENTRIES) {
			if (entry.ground != null) {
				present.stream().filter(b -> b.is(entry.key)).forEach(b -> rules.add(MaterialRules.ifTrue(new BiomeCondition(HolderSet.direct(b)), entry.ground)));
			}
		}
		if (rules.isEmpty()) {
			return original;
		}
		rules.add(original);
		return MaterialRules.sequence(rules.toArray(MaterialRule[]::new));
	}
}
