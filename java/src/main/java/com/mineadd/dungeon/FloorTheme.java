package com.mineadd.dungeon;

import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModMonsters;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;

/** Suasana satu kelompok lantai: batu, cahaya, hiasan, dan monster yang lahir di sana. */
enum FloorTheme {
	/** Lorong biru: sempit dan terang, tempat belajar. */
	AZURE(0x9CC3D6, new CaveMood(0x1C3A56, 20, 130), ModBlocks.AZURE_ROCK, ModBlocks.AZURE_CRACKED, ModBlocks.AZURE_FLOOR, ModBlocks.AZURE_GLOW, ModBlocks.AZURE_SPIKE,
			15, 26, 19, true, List.of(ModMonsters.LOST_MINER, ModMonsters.SHARD_ARCHER, ModMonsters.HORN_RABBIT, ModMonsters.CAVE_GOBLIN)),
	/** Gua berlumut: ruangan lebih besar, sulur menggantung, kolam. */
	VERDANT(0xA8E08A, new CaveMood(0x2C4A3A, 12, 100), ModBlocks.VERDANT_ROCK, ModBlocks.VERDANT_MOSSY, ModBlocks.VERDANT_FLOOR, ModBlocks.VERDANT_GLOW, ModBlocks.VERDANT_SPIKE,
			19, 33, 16, true, List.of(ModMonsters.MOSS_SPIDER, ModMonsters.SPORE_CREEPER, ModMonsters.ROOT_ZOMBIE, ModMonsters.KILLER_ANT, ModMonsters.ORC)),
	/** Padang kristal: satu gua raksasa tanpa monster. */
	CRYSTAL(0xB4E6FF, new CaveMood(0x5F86B8, 60, 340), ModBlocks.CRYSTAL_ROCK, ModBlocks.CRYSTAL_ROCK, ModBlocks.MEADOW, ModBlocks.CRYSTAL_BLOCK, ModBlocks.AZURE_SPIKE,
			0, 0, 0, true, List.of()),
	/** Labirin gua: gelap, berbelit, monster paling rapat. */
	EMBER(0xFFB45A, new CaveMood(0x2A120C, 14, 100), ModBlocks.EMBER_ROCK, ModBlocks.EMBER_CRACKED, ModBlocks.EMBER_FLOOR, ModBlocks.EMBER_GLOW, ModBlocks.EMBER_SPIKE,
			15, 27, 18, false, List.of(ModMonsters.SLAG_ZOMBIE, ModMonsters.CINDER_SKELETON, ModMonsters.MAGMA_CREEPER, ModMonsters.EMBER_HOUND)),
	/** Gua terdalam, berakhir di pintu aula sebelum arena. */
	UMBRA(0xD9FFF8, new CaveMood(0x140F22, 14, 112), ModBlocks.UMBRA_ROCK, ModBlocks.UMBRA_CRACKED, ModBlocks.UMBRA_FLOOR, ModBlocks.UMBRA_GLOW, ModBlocks.UMBRA_SPIKE,
			22, 37, 13, true, List.of(ModMonsters.GRAVE_KNIGHT, ModMonsters.SHADE_STALKER, ModMonsters.SOUL_LANTERN, ModMonsters.GARGOYLE));

	final int color;
	final CaveMood mood;
	final Block rock, variant, floor, glow, spike;
	/** Jari-jari ruangan terkecil dan terbesar dalam blok, dan banyaknya ruangan. */
	final int minRoom, maxRoom, rooms;
	final boolean pools;
	final List<EntityType<? extends Mob>> monsters;

	FloorTheme(int color, CaveMood mood, Block rock, Block variant, Block floor, Block glow, Block spike,
			int minRoom, int maxRoom, int rooms, boolean pools, List<EntityType<? extends Mob>> monsters) {
		this.color = color;
		this.mood = mood;
		this.rock = rock;
		this.variant = variant;
		this.floor = floor;
		this.glow = glow;
		this.spike = spike;
		this.minRoom = minRoom;
		this.maxRoom = maxRoom;
		this.rooms = rooms;
		this.pools = pools;
		this.monsters = monsters;
	}

	String key() {
		return "mineadd.floor." + name().toLowerCase(Locale.ROOT);
	}
}
