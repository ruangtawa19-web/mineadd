package com.mineadd.studio;

import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

/** Spawn alami. Studio memakai nama tag bioma Bedrock, di sini diterjemahkan ke tag bioma Java. */
final class StudioSpawns {
	private static final Map<String, String> BIOMES = Map.ofEntries(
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

	private StudioSpawns() {}

	/** @throws IllegalArgumentException kalau nama biomanya tidak dikenal */
	static void register(EntityType<StudioMob> type, StudioMobDef.Spawn spawn) {
		BiomeModifications.addSpawn(biomes(spawn.biome()), MobCategory.MONSTER, type, spawn.weight(), spawn.min(), spawn.max());
		SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(t, level, reason, pos, random) -> {
					if (level.getDifficulty() == Difficulty.PEACEFUL || !Mob.checkMobSpawnRules(t, level, reason, pos, random)) {
						return false;
					}
					if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) {
						return true;
					}
					return level.getMaxLocalRawBrightness(pos) <= spawn.maxLight()
							&& (level.canSeeSky(pos) ? spawn.surface() : spawn.underground());
				});
	}

	private static Predicate<BiomeSelectionContext> biomes(String name) {
		// "minecraft:cherry_grove" = satu bioma, selain itu nama tag.
		if (name.contains(":")) {
			ResourceLocation biome = ResourceLocation.parse(name);
			return context -> context.getBiomeKey().location().equals(biome);
		}
		String tag = BIOMES.get(name);
		if (tag == null) {
			throw new IllegalArgumentException("tag bioma \"" + name + "\" tidak dikenal, mob ini tidak muncul alami");
		}
		TagKey<net.minecraft.world.level.biome.Biome> key = TagKey.create(Registries.BIOME, ResourceLocation.parse(tag));
		return context -> context.hasTag(key);
	}
}
