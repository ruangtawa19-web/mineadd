package com.mineadd.registry;

import com.mineadd.Mineadd;
import com.mineadd.block.FacingBlock;
import com.mineadd.block.PropBlock;
import com.mineadd.block.SpikeBlock;
import com.mineadd.block.HydraPortalBlock;
import com.mineadd.block.SeaPlantBlock;
import com.mineadd.block.VeilBlock;
import com.mineadd.block.WaystoneBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Blok dungeon Mineadd. Tekstur, model, dan drop-nya dibuat java/models/blok.py. */
public final class ModBlocks {
	/** Urutan daftar = urutan di tab kreatif. */
	private static final List<Block> ALL = new ArrayList<>();

	public static final Block CRYPT_BRICKS = stone("crypt_bricks", MapColor.DEEPSLATE, 0);
	public static final Block CRACKED_CRYPT_BRICKS = stone("cracked_crypt_bricks", MapColor.DEEPSLATE, 0);
	public static final Block MOSSY_CRYPT_BRICKS = stone("mossy_crypt_bricks", MapColor.DEEPSLATE, 0);
	public static final Block CRYPT_TILES = stone("crypt_tiles", MapColor.DEEPSLATE, 0);
	public static final Block CRYPT_PILLAR = stone("crypt_pillar", MapColor.DEEPSLATE, 0);
	public static final Block CHISELED_CRYPT = stone("chiseled_crypt", MapColor.DEEPSLATE, 0);
	public static final Block CRYPT_RUNE = stone("crypt_rune", MapColor.DEEPSLATE, 11);
	public static final Block WARDEN_BRICKS = stone("warden_bricks", MapColor.COLOR_PURPLE, 0);
	public static final Block CRACKED_WARDEN_BRICKS = stone("cracked_warden_bricks", MapColor.COLOR_PURPLE, 0);
	public static final Block WARDEN_TILES = stone("warden_tiles", MapColor.COLOR_PURPLE, 0);
	public static final Block WARDEN_PILLAR = stone("warden_pillar", MapColor.COLOR_PURPLE, 0);
	public static final Block CHISELED_WARDEN = stone("chiseled_warden", MapColor.COLOR_PURPLE, 0);
	public static final Block WARDEN_RUNE = stone("warden_rune", MapColor.COLOR_PURPLE, 11);
	public static final Block ROYAL_BRICKS = stone("royal_bricks", MapColor.TERRACOTTA_BROWN, 0);
	public static final Block ROYAL_TILES = stone("royal_tiles", MapColor.TERRACOTTA_BROWN, 0);
	public static final Block SOUL_BRAZIER = add("soul_brazier", metal(15), p -> new PropBlock(p, Block.box(1, 0, 1, 15, 14, 15), true));
	public static final Block CRYPT_LANTERN = add("crypt_lantern", metal(15), p -> new PropBlock(p, Block.box(3, 0, 3, 13, 16, 13), false));
	public static final Block CRYPT_CHAIN = add("crypt_chain", metal(0), p -> new PropBlock(p, Block.box(6, 0, 6, 10, 16, 10), false));
	public static final Block CRYPT_GATE = add("crypt_gate", metal(0), p -> new FacingBlock(p, 16, 16, 3));
	public static final Block GRAVESTONE = add("gravestone", props(MapColor.DEEPSLATE, 0).noOcclusion(), p -> new FacingBlock(p, 14, 16, 8));

	/** Isi dan cara membukanya memakai barrel bawaan, karena blok itu punya keadaan "terbuka" tanpa perlu gambar khusus. */
	public static final Block TREASURE_CHEST = add("treasure_chest", metal(6).sound(BlockSoundSets.WOOD), BarrelBlock::new);

	// Lantai labirin
	public static final Block AZURE_ROCK = stone("azure_rock", MapColor.COLOR_LIGHT_BLUE, 0);
	public static final Block AZURE_CRACKED = stone("azure_cracked", MapColor.COLOR_LIGHT_BLUE, 0);
	public static final Block AZURE_FLOOR = stone("azure_floor", MapColor.COLOR_LIGHT_BLUE, 0);
	public static final Block AZURE_GLOW = stone("azure_glow", MapColor.COLOR_LIGHT_BLUE, 13);
	public static final Block VERDANT_ROCK = stone("verdant_rock", MapColor.COLOR_GREEN, 0);
	public static final Block VERDANT_MOSSY = stone("verdant_mossy", MapColor.COLOR_GREEN, 0);
	public static final Block VERDANT_FLOOR = stone("verdant_floor", MapColor.COLOR_GREEN, 0);
	public static final Block VERDANT_GLOW = stone("verdant_glow", MapColor.COLOR_GREEN, 13);
	public static final Block EMBER_ROCK = stone("ember_rock", MapColor.TERRACOTTA_BROWN, 0);
	public static final Block EMBER_CRACKED = stone("ember_cracked", MapColor.TERRACOTTA_BROWN, 0);
	public static final Block EMBER_FLOOR = stone("ember_floor", MapColor.TERRACOTTA_BROWN, 0);
	public static final Block EMBER_GLOW = stone("ember_glow", MapColor.TERRACOTTA_BROWN, 13);
	public static final Block CRYSTAL_ROCK = stone("crystal_rock", MapColor.COLOR_LIGHT_BLUE, 0);
	public static final Block CRYSTAL_BLOCK = add("crystal_block", props(MapColor.DIAMOND, 15).sound(AMETHYST), Block::new);
	public static final Block MEADOW = add("meadow", props(MapColor.GRASS, 0).sound(BlockSoundSets.MOSS), Block::new);
	public static final Block CRYSTAL_CLUSTER = add("crystal_cluster", plant(12).sound(BlockSoundSets.AMETHYST_CLUSTER), p -> new PropBlock(p, Block.box(2, 0, 2, 14, 14, 14), false));
	public static final Block GLOW_FERN = add("glow_fern", plant(8).sound(BlockSoundSets.GRASS), p -> new PropBlock(p, Block.box(2, 0, 2, 14, 12, 14), false));
	public static final Block HANGING_MOSS = add("hanging_moss", plant(0).sound(BlockSoundSets.VINE), p -> new PropBlock(p, Block.box(2, 0, 2, 14, 16, 14), false));
	public static final Block UMBRA_ROCK = stone("umbra_rock", MapColor.COLOR_PURPLE, 0);
	public static final Block UMBRA_CRACKED = stone("umbra_cracked", MapColor.COLOR_PURPLE, 0);
	public static final Block UMBRA_FLOOR = stone("umbra_floor", MapColor.COLOR_PURPLE, 0);
	public static final Block UMBRA_GLOW = stone("umbra_glow", MapColor.COLOR_PURPLE, 13);
	public static final Block LUMA_LOG = add("luma_log", props(MapColor.COLOR_BLUE, 0).sound(BlockSoundSets.WOOD), Block::new);
	public static final Block LUMA_LEAVES = add("luma_leaves", props(MapColor.PLANT, 7).sound(BlockSoundSets.AZALEA_LEAVES).noOcclusion(), Block::new);
	public static final Block AZURE_SPIKE = spike("azure_spike", MapColor.COLOR_LIGHT_BLUE);
	public static final Block VERDANT_SPIKE = spike("verdant_spike", MapColor.COLOR_GREEN);
	public static final Block EMBER_SPIKE = spike("ember_spike", MapColor.TERRACOTTA_BROWN);
	public static final Block UMBRA_SPIKE = spike("umbra_spike", MapColor.COLOR_PURPLE);
	public static final Block WAYSTONE = add("waystone", metal(15).sound(AMETHYST), WaystoneBlock::new);

	// Zona dungeon Hydra
	public static final Block TERRA_ROCK = stone("terra_rock", MapColor.COLOR_ORANGE, 0);
	public static final Block TERRA_CRACKED = stone("terra_cracked", MapColor.COLOR_ORANGE, 0);
	public static final Block TERRA_FLOOR = stone("terra_floor", MapColor.COLOR_ORANGE, 0);
	public static final Block TERRA_GLOW = stone("terra_glow", MapColor.COLOR_ORANGE, 13);
	public static final Block TERRA_SPIKE = spike("terra_spike", MapColor.COLOR_ORANGE);
	public static final Block TIDE_ROCK = stone("tide_rock", MapColor.COLOR_CYAN, 0);
	public static final Block TIDE_CRACKED = stone("tide_cracked", MapColor.COLOR_CYAN, 0);
	public static final Block TIDE_FLOOR = stone("tide_floor", MapColor.COLOR_CYAN, 0);
	public static final Block TIDE_GLOW = stone("tide_glow", MapColor.COLOR_CYAN, 13);
	public static final Block TIDE_SPIKE = spike("tide_spike", MapColor.COLOR_CYAN);
	public static final Block VENOM_ROCK = stone("venom_rock", MapColor.COLOR_PURPLE, 0);
	public static final Block VENOM_CRACKED = stone("venom_cracked", MapColor.COLOR_PURPLE, 0);
	public static final Block VENOM_FLOOR = stone("venom_floor", MapColor.COLOR_PURPLE, 0);
	public static final Block VENOM_GLOW = stone("venom_glow", MapColor.COLOR_PURPLE, 13);
	public static final Block VENOM_SPIKE = spike("venom_spike", MapColor.COLOR_PURPLE);
	public static final Block FROST_ROCK = stone("frost_rock", MapColor.ICE, 0);
	public static final Block FROST_CRACKED = stone("frost_cracked", MapColor.ICE, 0);
	public static final Block FROST_FLOOR = stone("frost_floor", MapColor.ICE, 0);
	public static final Block FROST_GLOW = stone("frost_glow", MapColor.ICE, 13);
	public static final Block FROST_SPIKE = spike("frost_spike", MapColor.ICE);
	public static final Block STORM_ROCK = stone("storm_rock", MapColor.COLOR_BLUE, 0);
	public static final Block STORM_CRACKED = stone("storm_cracked", MapColor.COLOR_BLUE, 0);
	public static final Block STORM_FLOOR = stone("storm_floor", MapColor.COLOR_BLUE, 0);
	public static final Block STORM_GLOW = stone("storm_glow", MapColor.COLOR_BLUE, 13);
	public static final Block STORM_SPIKE = spike("storm_spike", MapColor.COLOR_BLUE);
	public static final Block HYDRA_ROCK = stone("abyss_rock", MapColor.COLOR_MAGENTA, 0);
	public static final Block HYDRA_CRACKED = stone("abyss_cracked", MapColor.COLOR_MAGENTA, 0);
	public static final Block HYDRA_FLOOR = stone("abyss_floor", MapColor.COLOR_MAGENTA, 0);
	public static final Block HYDRA_GLOW = stone("abyss_glow", MapColor.COLOR_MAGENTA, 13);
	public static final Block HYDRA_SPIKE = spike("abyss_spike", MapColor.COLOR_MAGENTA);

	// Sarang bos (HydraDen)
	public static final Block ANCIENT_ROOT = add("ancient_root", props(MapColor.COLOR_GRAY, 0).sound(BlockSoundSets.WOOD), Block::new);
	public static final Block SILK_BLOCK = add("silk_block", props(MapColor.WOOL, 0).sound(BlockSoundSets.WOOL), Block::new);
	public static final Block SILK_STRAND = add("silk_strand", plant(0).sound(BlockSoundSets.WOOL), p -> new PropBlock(p, Block.box(2, 0, 2, 14, 16, 14), false));
	public static final Block SPIDER_EGG = add("spider_egg", props(MapColor.COLOR_LIGHT_GREEN, 9).sound(BlockSoundSets.SLIME_BLOCK), Block::new);
	public static final Block BURROW_WALL = add("burrow_wall", props(MapColor.COLOR_BROWN, 0).sound(BlockSoundSets.MUD), Block::new);
	public static final Block OLD_BONE = add("old_bone", props(MapColor.SAND, 0).sound(BlockSoundSets.BONE_BLOCK), Block::new);
	public static final Block BONE_DUST = add("bone_dust", props(MapColor.SAND, 0).sound(BlockSoundSets.SAND), Block::new);
	public static final Block KRAKEN_CORAL = add("kraken_coral", props(MapColor.COLOR_PINK, 5).sound(BlockSoundSets.CORAL_BLOCK), Block::new);
	public static final Block KRAKEN_FLESH = add("kraken_flesh", props(MapColor.COLOR_RED, 0).sound(BlockSoundSets.SLIME_BLOCK), Block::new);
	public static final Block SHELL_GRIT = add("shell_grit", props(MapColor.SAND, 0).sound(BlockSoundSets.GRAVEL), Block::new);
	public static final Block ABYSS_KELP = add("abyss_kelp", plant(7).sound(BlockSoundSets.WET_GRASS), SeaPlantBlock::new);
	/** Dinding laut di balik gerbang lantai 40 dan di atas lubang turunnya. */
	public static final Block TIDE_VEIL = add("tide_veil", props(MapColor.COLOR_CYAN, 10).strength(-1, 3600000).noLootTable().noCollision().noOcclusion(), VeilBlock::new);
	public static final Block PEARL = add("pearl", props(MapColor.QUARTZ, 14).sound(AMETHYST), Block::new);
	public static final Block SHROOM_CAP = add("shroom_cap", props(MapColor.COLOR_MAGENTA, 0).sound(BlockSoundSets.WART_BLOCK), Block::new);
	public static final Block SHROOM_STEM = add("shroom_stem", props(MapColor.WOOL, 0).sound(BlockSoundSets.STEM), Block::new);
	public static final Block SHROOM_GILL = add("shroom_gill", props(MapColor.COLOR_LIGHT_GREEN, 12).sound(BlockSoundSets.WART_BLOCK), Block::new);
	public static final Block RIME_ICE = add("rime_ice", props(MapColor.ICE, 4).sound(BlockSoundSets.GLASS), Block::new);
	public static final Block RIME_SNOW = add("rime_snow", props(MapColor.SNOW, 0).sound(BlockSoundSets.SNOW), Block::new);
	public static final Block STORM_GLASS = add("storm_glass", props(MapColor.GOLD, 12).sound(BlockSoundSets.GLASS), Block::new);
	public static final Block MOLT_SHELL = add("molt_shell", props(MapColor.COLOR_RED, 0).sound(BlockSoundSets.BONE_BLOCK), Block::new);
	public static final Block ASH_FLOOR = add("ash_floor", props(MapColor.COLOR_BLACK, 0).sound(BlockSoundSets.SAND), Block::new);
	public static final Block HOLLOW_STONE = stone("hollow_stone", MapColor.COLOR_BLACK, 0);
	public static final Block PALE_MASK = add("pale_mask", props(MapColor.QUARTZ, 5).sound(BlockSoundSets.BONE_BLOCK), Block::new);

	// Desa dan kerajaan (models/desa.py)
	public static final Block THATCH = add("thatch", props(MapColor.COLOR_YELLOW, 0).sound(BlockSoundSets.GRASS), Block::new);
	public static final Block THATCH_STAIRS = stairs(THATCH), THATCH_SLAB = slab(THATCH);
	public static final Block CLAY_TILES = add("clay_tiles", props(MapColor.TERRACOTTA_ORANGE, 0).sound(BlockSoundSets.DECORATED_POT), Block::new);
	public static final Block CLAY_TILES_STAIRS = stairs(CLAY_TILES), CLAY_TILES_SLAB = slab(CLAY_TILES);
	public static final Block SLATE_TILES = add("slate_tiles", props(MapColor.COLOR_CYAN, 0).sound(BlockSoundSets.DEEPSLATE_TILES), Block::new);
	public static final Block SLATE_TILES_STAIRS = stairs(SLATE_TILES), SLATE_TILES_SLAB = slab(SLATE_TILES);
	public static final Block PALE_BRICKS = add("pale_bricks", props(MapColor.SAND, 0).sound(BlockSoundSets.STONE), Block::new);
	public static final Block PALE_BRICKS_STAIRS = stairs(PALE_BRICKS), PALE_BRICKS_SLAB = slab(PALE_BRICKS);
	public static final Block MOSSY_PALE_BRICKS = add("mossy_pale_bricks", props(MapColor.SAND, 0).sound(BlockSoundSets.STONE), Block::new);
	public static final Block PALE_TRIM = add("pale_trim", props(MapColor.SAND, 0).sound(BlockSoundSets.STONE), Block::new);
	public static final Block PLASTER = add("plaster", props(MapColor.SAND, 0).sound(BlockSoundSets.PACKED_MUD), Block::new);
	public static final Block PLASTER_CROSS = add("plaster_cross", props(MapColor.SAND, 0).sound(BlockSoundSets.PACKED_MUD), Block::new);
	public static final Block PLASTER_BRACE = add("plaster_brace", props(MapColor.SAND, 0).sound(BlockSoundSets.PACKED_MUD), Block::new);
	public static final Block PLASTER_BRACE_MIRRORED = add("plaster_brace_mirrored", props(MapColor.SAND, 0).sound(BlockSoundSets.PACKED_MUD), Block::new);
	public static final Block FIELD_STONE = add("field_stone", props(MapColor.STONE, 0).sound(BlockSoundSets.STONE), Block::new);
	public static final Block PAVING = add("paving", props(MapColor.STONE, 0).sound(BlockSoundSets.STONE), Block::new);
	public static final Block LATTICE_WINDOW = add("lattice_window", props(MapColor.GOLD, 9).sound(BlockSoundSets.GLASS), Block::new);
	public static final Block ROYAL_BANNER = add("royal_banner", plant(0).sound(BlockSoundSets.WOOL), p -> new FacingBlock(p, 16, 16, 1));
	public static final Block ROYAL_BANNER_TAIL = add("royal_banner_tail", plant(0).sound(BlockSoundSets.WOOL), p -> new FacingBlock(p, 16, 16, 1));

	/** Daun pintu ruang bos. Terbuka sendiri saat didekati (HydraGates), jadi tidak bisa dibongkar. */
	public static final Block BOSS_DOOR = add("boss_door", metal(0).strength(-1, 3600000).noLootTable(), Block::new);
	public static final Block BOSS_DOOR_EYE = add("boss_door_eye", metal(14).strength(-1, 3600000).noLootTable(), Block::new);

	/** Dasar lubang gerbang Hydra. Tidak bisa dihancurkan, supaya gerbangnya tidak hilang. */
	public static final Block HYDRA_PORTAL = add("abyss_portal", props(MapColor.COLOR_MAGENTA, 13).strength(-1, 3600000).noLootTable().noCollision(), HydraPortalBlock::new);

	private ModBlocks() {}

	private static BlockBehaviour.Properties plant(int light) {
		return props(MapColor.PLANT, light).noOcclusion().noCollision().instabreak();
	}

	private static BlockBehaviour.Properties props(MapColor color, int light) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(2.5f, 8).requiresCorrectToolForDrops()
				.sound(BlockSoundSets.DEEPSLATE_BRICKS).lightLevel(state -> light);
	}

	private static BlockBehaviour.Properties metal(int light) {
		return props(MapColor.METAL, light).sound(BlockSoundSets.CHAIN).noOcclusion();
	}

	private static Block spike(String id, MapColor color) {
		return add(id, props(color, 0).noOcclusion(), SpikeBlock::new);
	}

	private static Block stairs(Block of) {
		return add(BuiltInRegistries.BLOCK.getKey(of).getPath() + "_stairs", BlockBehaviour.Properties.ofFullCopy(of), p -> new StairBlock(of.defaultBlockState(), p));
	}

	private static Block slab(Block of) {
		return add(BuiltInRegistries.BLOCK.getKey(of).getPath() + "_slab", BlockBehaviour.Properties.ofFullCopy(of), SlabBlock::new);
	}

	private static Block stone(String id, MapColor color, int light) {
		return add(id, props(color, light), Block::new);
	}

	private static Block add(String id, BlockBehaviour.Properties properties, Function<BlockBehaviour.Properties, Block> make) {
		Block block = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id(id), make.apply(Ids.block(id, properties)));
		Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), new BlockItem(block, Ids.blockItem(id)));
		ALL.add(block);
		return block;
	}

	public static List<Block> all() {
		return List.copyOf(ALL);
	}

	public static void register() {
		net.minecraft.world.level.block.entity.BlockEntityTypes.BARREL.addSupportedBlock(TREASURE_CHEST);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mineadd.id("blocks"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.mineadd.blocks")).icon(() -> new ItemStack(CHISELED_WARDEN))
				.displayItems((params, out) -> ALL.forEach(out::accept)).build());
	}
}
