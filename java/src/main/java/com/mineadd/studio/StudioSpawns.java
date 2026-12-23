package com.mineadd.studio;

import com.mineadd.studio.world.WorldNames;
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
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

/** Spawn alami: di bioma mana, dan syarat tempatnya. */
final class StudioSpawns {
	private StudioSpawns() {}

	/** @throws IllegalArgumentException kalau nama biomanya tidak dikenal */
	static void addToBiomes(EntityType<StudioMob> type, StudioMobDef.Spawn spawn) {
		BiomeModifications.addSpawn(biomes(spawn.biome()), MobCategory.MONSTER, type, spawn.weight(), spawn.min(), spawn.max());
	}

	/** Hanya boleh sekali per mob. Dipasang untuk semua mob, karena bioma buatan sendiri dan spawner juga memakainya. */
	static void placement(EntityType<StudioMob> type, StudioMobDef.Spawn spawn) {
		int maxLight = spawn == null ? 7 : spawn.maxLight();
		boolean surface = spawn == null || spawn.surface();
		boolean underground = spawn == null || spawn.underground();
		SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(t, level, reason, pos, random) -> {
					if (level.getDifficulty() == Difficulty.PEACEFUL || !Mob.checkMobSpawnRules(t, level, reason, pos, random)) {
						return false;
					}
					if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) {
						return true;
					}
					return level.getMaxLocalRawBrightness(pos) <= maxLight && (level.canSeeSky(pos) ? surface : underground);
				});
	}

	private static Predicate<BiomeSelectionContext> biomes(String name) {
		String found;
		try {
			found = WorldNames.biome(name);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException(e.getMessage() + ", mob ini tidak muncul alami");
		}
		if (!found.startsWith("#")) {
			ResourceLocation biome = ResourceLocation.parse(found);
			return context -> context.getBiomeKey().location().equals(biome);
		}
		TagKey<Biome> key = TagKey.create(Registries.BIOME, ResourceLocation.parse(found.substring(1)));
		return context -> context.hasTag(key);
	}
}
