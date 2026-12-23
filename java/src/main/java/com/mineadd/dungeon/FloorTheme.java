package com.mineadd.dungeon;

import com.mineadd.registry.ModBlocks;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;

/** Suasana satu kelompok lantai: batu, cahaya, hiasan, dan monster yang lahir di sana. */
enum FloorTheme {
	/** Lorong biru: sempit dan terang, tempat belajar. */
	AZURE(0x9CC3D6, ModBlocks.AZURE_ROCK, ModBlocks.AZURE_CRACKED, ModBlocks.AZURE_FLOOR, ModBlocks.AZURE_GLOW,
			ModBlocks.AZURE_SPIKE, ModBlocks.AZURE_SPIKE, 3, 9, 8,
			List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER)),
	/** Gua berlumut: ruangan lebih besar, sulur menggantung. */
	VERDANT(0xA8E08A, ModBlocks.VERDANT_ROCK, ModBlocks.VERDANT_MOSSY, ModBlocks.VERDANT_FLOOR, ModBlocks.VERDANT_GLOW,
			ModBlocks.GLOW_FERN, ModBlocks.HANGING_MOSS, 5, 11, 10,
			List.of(EntityType.SPIDER, EntityType.CAVE_SPIDER, EntityType.ZOMBIE, EntityType.BOGGED)),
	/** Padang kristal: satu gua raksasa tanpa monster. */
	CRYSTAL(0xB4E6FF, ModBlocks.CRYSTAL_ROCK, ModBlocks.CRYSTAL_ROCK, ModBlocks.MEADOW, ModBlocks.CRYSTAL_BLOCK,
			ModBlocks.GLOW_FERN, ModBlocks.CRYSTAL_BLOCK, 0, 0, 0, List.of()),
	/** Labirin gua: gelap, berbelit, monster paling rapat. */
	EMBER(0xFFB45A, ModBlocks.EMBER_ROCK, ModBlocks.EMBER_CRACKED, ModBlocks.EMBER_FLOOR, ModBlocks.EMBER_GLOW,
			ModBlocks.EMBER_SPIKE, ModBlocks.EMBER_SPIKE, 3, 8, 9,
			List.of(EntityType.HUSK, EntityType.STRAY, EntityType.CAVE_SPIDER, EntityType.HUSK)),
	/** Makam penjaga: dibangun, bukan gua. Berakhir di aula sebelum arena. */
	CRYPT(0xD9FFF8, ModBlocks.CRYPT_BRICKS, ModBlocks.CRACKED_CRYPT_BRICKS, ModBlocks.CRYPT_TILES, ModBlocks.CRYPT_RUNE,
			ModBlocks.GRAVESTONE, ModBlocks.CRYPT_CHAIN, 4, 10, 9,
			List.of(EntityType.WITHER_SKELETON, EntityType.STRAY, EntityType.HUSK, EntityType.SKELETON));

	final int color;
	final Block rock, variant, floor, glow, ground, hanging;
	/** Sisi ruangan terbesar dalam sel, banyaknya ruangan, dan tingginya. */
	final int roomSize, rooms, roomHeight;
	final List<EntityType<? extends Mob>> monsters;

	FloorTheme(int color, Block rock, Block variant, Block floor, Block glow, Block ground, Block hanging,
			int roomSize, int rooms, int roomHeight, List<EntityType<? extends Mob>> monsters) {
		this.color = color;
		this.rock = rock;
		this.variant = variant;
		this.floor = floor;
		this.glow = glow;
		this.ground = ground;
		this.hanging = hanging;
		this.roomSize = roomSize;
		this.rooms = rooms;
		this.roomHeight = roomHeight;
		this.monsters = monsters;
	}

	boolean natural() {
		return this != CRYPT;
	}
}
