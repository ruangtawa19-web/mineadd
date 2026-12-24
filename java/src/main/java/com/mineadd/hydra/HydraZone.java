package com.mineadd.hydra;

import com.mineadd.dungeon.CaveMood;
import com.mineadd.registry.ModBlocks;
import java.util.Locale;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Sepuluh lantai yang sesuasana: batu, kabut, dan cairan. */
enum HydraZone {
	ROOTS(0x9CC3D6, new CaveMood(0x1C3A56, 20, 130), ModBlocks.AZURE_ROCK, ModBlocks.AZURE_CRACKED, ModBlocks.AZURE_FLOOR, ModBlocks.AZURE_GLOW, ModBlocks.AZURE_SPIKE, null, 0, false),
	MOSS(0xA8E08A, new CaveMood(0x2C4A3A, 14, 120), ModBlocks.VERDANT_ROCK, ModBlocks.VERDANT_MOSSY, ModBlocks.VERDANT_FLOOR, ModBlocks.VERDANT_GLOW, ModBlocks.VERDANT_SPIKE, Blocks.WATER, 0.35, true),
	TERRA(0xFFC468, new CaveMood(0x3A2614, 16, 125), ModBlocks.TERRA_ROCK, ModBlocks.TERRA_CRACKED, ModBlocks.TERRA_FLOOR, ModBlocks.TERRA_GLOW, ModBlocks.TERRA_SPIKE, null, 0, false),
	TIDE(0x5ADCFF, new CaveMood(0x123E52, 14, 125), ModBlocks.TIDE_ROCK, ModBlocks.TIDE_CRACKED, ModBlocks.TIDE_FLOOR, ModBlocks.TIDE_GLOW, ModBlocks.TIDE_SPIKE, Blocks.WATER, 1, false),
	VENOM(0xAAFF50, new CaveMood(0x34402A, 6, 95), ModBlocks.VENOM_ROCK, ModBlocks.VENOM_CRACKED, ModBlocks.VENOM_FLOOR, ModBlocks.VENOM_GLOW, ModBlocks.VENOM_SPIKE, null, 0, true),
	FROST(0xD7FAFF, new CaveMood(0x7FA3C0, 14, 140), ModBlocks.FROST_ROCK, ModBlocks.FROST_CRACKED, ModBlocks.FROST_FLOOR, ModBlocks.FROST_GLOW, ModBlocks.FROST_SPIKE, null, 0, false),
	STORM(0xFFF06E, new CaveMood(0x262C48, 16, 150), ModBlocks.STORM_ROCK, ModBlocks.STORM_CRACKED, ModBlocks.STORM_FLOOR, ModBlocks.STORM_GLOW, ModBlocks.STORM_SPIKE, null, 0, false),
	EMBER(0xFF8C28, new CaveMood(0x3A150A, 14, 140), ModBlocks.EMBER_ROCK, ModBlocks.EMBER_CRACKED, ModBlocks.EMBER_FLOOR, ModBlocks.EMBER_GLOW, ModBlocks.EMBER_SPIKE, Blocks.LAVA, 0.85, false),
	UMBRA(0x6EF0DC, new CaveMood(0x0B0814, 4, 80), ModBlocks.UMBRA_ROCK, ModBlocks.UMBRA_CRACKED, ModBlocks.UMBRA_FLOOR, ModBlocks.UMBRA_GLOW, ModBlocks.UMBRA_SPIKE, null, 0, false),
	SCALES(0xDC5AFF, new CaveMood(0x1F0C2C, 16, 150), ModBlocks.HYDRA_ROCK, ModBlocks.HYDRA_CRACKED, ModBlocks.HYDRA_FLOOR, ModBlocks.HYDRA_GLOW, ModBlocks.HYDRA_SPIKE, null, 0, false);

	final int color;
	final CaveMood mood;
	final Block rock, variant, floor, glow, spike;
	/** Cairan di cekungan ruangan, null = kering. */
	final Block pool;
	/** Peluang satu ruangan punya cekungan berisi cairan. */
	final double poolShare;
	/** Sulur dan pakis, bukan batu runcing. */
	final boolean plants;

	HydraZone(int color, CaveMood mood, Block rock, Block variant, Block floor, Block glow, Block spike, Block pool, double poolShare, boolean plants) {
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
	}

	String key() {
		return "mineadd.hydra." + name().toLowerCase(Locale.ROOT);
	}
}
