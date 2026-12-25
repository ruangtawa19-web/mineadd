package com.mineadd.hydra;

import com.mineadd.dungeon.CaveMood;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.hydra.HydraHazards.Strike;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModMonsters;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Sepuluh lantai yang sesuasana: batu, kabut, dan cairan. */
enum HydraZone {
	ROOTS(0x9CC3D6, new CaveMood(0x1C3A56, 20, 130), ModBlocks.AZURE_ROCK, ModBlocks.AZURE_CRACKED, ModBlocks.AZURE_FLOOR, ModBlocks.AZURE_GLOW, ModBlocks.AZURE_SPIKE, null, 0, false,
			List.of(ModMonsters.LOST_MINER, ModMonsters.SHARD_ARCHER, ModMonsters.HORN_RABBIT, ModMonsters.CAVE_GOBLIN), List.of(), ModMonsters.ROOT_WARDEN),
	MOSS(0xA8E08A, new CaveMood(0x2C4A3A, 14, 120), ModBlocks.VERDANT_ROCK, ModBlocks.VERDANT_MOSSY, ModBlocks.VERDANT_FLOOR, ModBlocks.VERDANT_GLOW, ModBlocks.VERDANT_SPIKE, Blocks.WATER, 0.35, true,
			List.of(ModMonsters.MOSS_SPIDER, ModMonsters.SPORE_CREEPER, ModMonsters.ROOT_ZOMBIE, ModMonsters.ORC), List.of(Strike.SNARE), ModMonsters.SPIDER_QUEEN),
	TERRA(0xFFC468, new CaveMood(0x3A2614, 16, 125), ModBlocks.TERRA_ROCK, ModBlocks.TERRA_CRACKED, ModBlocks.TERRA_FLOOR, ModBlocks.TERRA_GLOW, ModBlocks.TERRA_SPIKE, null, 0, false,
			List.of(ModMonsters.STONE_PANGOLIN, ModMonsters.STONE_PANGOLIN, ModMonsters.KILLER_ANT, ModMonsters.ORC, ModMonsters.GARGOYLE), List.of(Strike.COLLAPSE), ModMonsters.CRACKED_GOLEM),
	TIDE(0x5ADCFF, new CaveMood(0x123E52, 14, 125), ModBlocks.TIDE_ROCK, ModBlocks.TIDE_CRACKED, ModBlocks.TIDE_FLOOR, ModBlocks.TIDE_GLOW, ModBlocks.TIDE_SPIKE, Blocks.WATER, 1, false,
			List.of(ModMonsters.CORAL_CRAB, ModMonsters.CORAL_CRAB, ModMonsters.LOST_MINER, ModMonsters.SHARD_ARCHER, ModMonsters.SOUL_LANTERN), List.of(Strike.GEYSER), ModMonsters.ABYSS_KRAKEN),
	VENOM(0xAAFF50, new CaveMood(0x34402A, 6, 95), ModBlocks.VENOM_ROCK, ModBlocks.VENOM_CRACKED, ModBlocks.VENOM_FLOOR, ModBlocks.VENOM_GLOW, ModBlocks.VENOM_SPIKE, null, 0, true,
			List.of(ModMonsters.PLAGUE_TOAD, ModMonsters.PLAGUE_TOAD, ModMonsters.SPORE_CREEPER, ModMonsters.MOSS_SPIDER, ModMonsters.ROOT_ZOMBIE), List.of(), ModMonsters.SPORE_QUEEN),
	FROST(0xD7FAFF, new CaveMood(0x7FA3C0, 14, 140), ModBlocks.FROST_ROCK, ModBlocks.FROST_CRACKED, ModBlocks.FROST_FLOOR, ModBlocks.FROST_GLOW, ModBlocks.FROST_SPIKE, null, 0, false,
			List.of(ModMonsters.SNOW_APE, ModMonsters.SNOW_APE, ModMonsters.SHARD_ARCHER, ModMonsters.GRAVE_KNIGHT, ModMonsters.HORN_RABBIT), List.of(), ModMonsters.FROST_KNIGHT),
	STORM(0xFFF06E, new CaveMood(0x262C48, 16, 150), ModBlocks.STORM_ROCK, ModBlocks.STORM_CRACKED, ModBlocks.STORM_FLOOR, ModBlocks.STORM_GLOW, ModBlocks.STORM_SPIKE, null, 0, false,
			List.of(ModMonsters.STORM_IBEX, ModMonsters.STORM_IBEX, ModMonsters.SHARD_ARCHER, ModMonsters.GARGOYLE, ModMonsters.SHADE_STALKER), List.of(Strike.LIGHTNING), ModMonsters.STORM_RIDER),
	EMBER(0xFF8C28, new CaveMood(0x3A150A, 14, 140), ModBlocks.EMBER_ROCK, ModBlocks.EMBER_CRACKED, ModBlocks.EMBER_FLOOR, ModBlocks.EMBER_GLOW, ModBlocks.EMBER_SPIKE, Blocks.LAVA, 0.85, false,
			List.of(ModMonsters.SLAG_ZOMBIE, ModMonsters.CINDER_SKELETON, ModMonsters.MAGMA_CREEPER, ModMonsters.EMBER_HOUND), List.of(Strike.ERUPTION), ModMonsters.EMBER_KING),
	UMBRA(0x6EF0DC, new CaveMood(0x0B0814, 4, 80), ModBlocks.UMBRA_ROCK, ModBlocks.UMBRA_CRACKED, ModBlocks.UMBRA_FLOOR, ModBlocks.UMBRA_GLOW, ModBlocks.UMBRA_SPIKE, null, 0, false,
			List.of(ModMonsters.GRAVE_KNIGHT, ModMonsters.SHADE_STALKER, ModMonsters.SOUL_LANTERN, ModMonsters.GARGOYLE), List.of(), ModMonsters.FACELESS_SHADE),
	/** Tidak boleh ada yang menyebut atau menyerupai Hydra di sini: ia misteri sampai lantai 100. */
	SCALES(0xDC5AFF, new CaveMood(0x1F0C2C, 16, 150), ModBlocks.HYDRA_ROCK, ModBlocks.HYDRA_CRACKED, ModBlocks.HYDRA_FLOOR, ModBlocks.HYDRA_GLOW, ModBlocks.HYDRA_SPIKE, null, 0, false,
			List.of(ModMonsters.GRAVE_KNIGHT, ModMonsters.GRAVE_KNIGHT, ModMonsters.CINDER_SKELETON, ModMonsters.SHADE_STALKER, ModMonsters.EMBER_HOUND, ModMonsters.GARGOYLE), List.of(Strike.values()), ModMonsters.GRAVE_DRAGON);

	final int color;
	final CaveMood mood;
	final Block rock, variant, floor, glow, spike;
	/** Cairan di cekungan ruangan, null = kering. */
	final Block pool;
	/** Peluang satu ruangan punya cekungan berisi cairan. */
	final double poolShare;
	/** Sulur dan pakis, bukan batu runcing. */
	final boolean plants;
	/** Yang lahir dari dindingnya; yang ditulis dua kali dua kali lebih sering. Penghuni khas zona ditulis lebih dulu, sisanya monster gua. */
	final List<EntityType<? extends Mob>> monsters;
	/** Serangan dari tanah dan langit-langit. Racun, beku, dan gelap diatur langsung di HydraHazards. */
	final List<Strike> strikes;
	/** Bos di lantai terakhir zona ini, null = belum ada. */
	final EntityType<? extends HydraBoss> guard;

	HydraZone(int color, CaveMood mood, Block rock, Block variant, Block floor, Block glow, Block spike, Block pool, double poolShare, boolean plants,
			List<EntityType<? extends Mob>> monsters, List<Strike> strikes, EntityType<? extends HydraBoss> guard) {
		this.color = color;
		this.mood = mood;
		this.rock = rock;
		this.variant = variant;
		this.floor = floor;
		this.glow = glow;
		this.spike = spike;
		this.pool = pool;
		this.poolShare = poolShare;
		this.plants = plants;
		this.monsters = monsters;
		this.strikes = strikes;
		this.guard = guard;
	}

	String key() {
		return "mineadd.hydra." + name().toLowerCase(Locale.ROOT);
	}
}
