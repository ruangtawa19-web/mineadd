package com.mineadd.registry;

import com.mineadd.Mineadd;
import com.mineadd.block.FacingBlock;
import com.mineadd.block.PropBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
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
	public static final Block TREASURE_CHEST = add("treasure_chest", metal(6).sound(SoundType.WOOD), BarrelBlock::new);

	private ModBlocks() {}

	private static BlockBehaviour.Properties props(MapColor color, int light) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(2.5f, 8).requiresCorrectToolForDrops()
				.sound(SoundType.DEEPSLATE_BRICKS).lightLevel(state -> light);
	}

	private static BlockBehaviour.Properties metal(int light) {
		return props(MapColor.METAL, light).sound(SoundType.CHAIN).noOcclusion();
	}

	private static Block stone(String id, MapColor color, int light) {
		return add(id, props(color, light), Block::new);
	}

	private static Block add(String id, BlockBehaviour.Properties properties, Function<BlockBehaviour.Properties, Block> make) {
		Block block = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id(id), make.apply(properties));
		Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), new BlockItem(block, new Item.Properties()));
		ALL.add(block);
		return block;
	}

	public static List<Block> all() {
		return List.copyOf(ALL);
	}

	public static void register() {
		BlockEntityType.BARREL.addSupportedBlock(TREASURE_CHEST);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mineadd.id("blocks"), FabricItemGroup.builder()
				.title(Component.translatable("itemGroup.mineadd.blocks")).icon(() -> new ItemStack(CHISELED_WARDEN))
				.displayItems((params, out) -> ALL.forEach(out::accept)).build());
	}
}
