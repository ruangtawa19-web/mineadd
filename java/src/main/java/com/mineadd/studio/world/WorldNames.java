package com.mineadd.studio.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/** Nama bioma dan blok dari Studio. Studio memakai nama tag bioma Bedrock, di sini diterjemahkan ke tag bioma Java. */
public final class WorldNames {
	private static final Map<String, String> TAGS = Map.ofEntries(
			Map.entry("monster", "minecraft:is_overworld"), Map.entry("animal", "minecraft:is_overworld"),
			Map.entry("overworld", "minecraft:is_overworld"), Map.entry("nether", "minecraft:is_nether"),
			Map.entry("the_nether", "minecraft:is_nether"), Map.entry("the_end", "minecraft:is_end"),
			Map.entry("end", "minecraft:is_end"), Map.entry("mesa", "c:is_badlands"),
			Map.entry("ice", "c:is_icy"), Map.entry("ice_plains", "c:is_snowy_plains"),
			Map.entry("frozen", "c:is_icy"), Map.entry("cold", "c:is_cold/overworld"),
			Map.entry("extreme_hills", "c:is_windswept"), Map.entry("mountains", "c:is_mountain"),
			Map.entry("mooshroom_island", "c:is_mushroom"), Map.entry("caves", "c:is_cave"),
			Map.entry("birch", "c:is_birch_forest"), Map.entry("forest", "c:is_forest"),
			Map.entry("flower_forest", "c:is_flower_forest"), Map.entry("plains", "c:is_plains"),
			Map.entry("desert", "c:is_desert"), Map.entry("jungle", "c:is_jungle"),
			Map.entry("savanna", "c:is_savanna"), Map.entry("taiga", "c:is_taiga"),
			Map.entry("swamp", "c:is_swamp"), Map.entry("beach", "c:is_beach"), Map.entry("river", "c:is_river"),
			Map.entry("ocean", "c:is_ocean"), Map.entry("deep", "c:is_deep_ocean"), Map.entry("mountain", "c:is_mountain"));

	/** Bioma dari paket Studio, supaya struktur dan mob boleh menyebutnya. */
	static final Set<ResourceLocation> OWN = new HashSet<>();

	private WorldNames() {}

	/** @return "#tag" atau id bioma. @throws IllegalArgumentException kalau tidak dikenal */
	public static String biome(String name) {
		if (name.contains(":")) {
			ResourceLocation id = ResourceLocation.parse(name);
			if (!OWN.contains(id) && vanillaBiome(id) == null) {
				throw new IllegalArgumentException("bioma \"" + name + "\" tidak dikenal");
			}
			return id.toString();
		}
		String tag = TAGS.get(name);
		if (tag == null) {
			throw new IllegalArgumentException("tag bioma \"" + name + "\" tidak dikenal");
		}
		return "#" + tag;
	}

	/** Isi asli bioma vanilla, null kalau tidak ada. */
	static JsonObject vanillaBiome(ResourceLocation id) {
		try (InputStream in = Biome.class.getResourceAsStream(
				"/data/" + id.getNamespace() + "/worldgen/biome/" + id.getPath() + ".json")) {
			return in == null || !id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? null
					: JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			return null;
		}
	}

	/** @throws IllegalArgumentException kalau bloknya tidak ada, karena satu blok salah membuat dunia gagal dibuka */
	static Block block(String name) {
		return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(name))
				.orElseThrow(() -> new IllegalArgumentException("blok \"" + name + "\" tidak ada"));
	}

	static String state(String name) {
		return "{\"Name\":\"" + BuiltInRegistries.BLOCK.getKey(block(name)) + "\"}";
	}

	static String provider(String name) {
		return "{\"type\":\"minecraft:simple_state_provider\",\"state\":" + state(name) + "}";
	}
}
