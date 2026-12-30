package com.mineadd.metal;

import com.mineadd.registry.Ids;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.WeaponItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;

/** Bijih langka, ingot, alatnya, dan Tungku Lebur. Gambar, resep, drop, dan letaknya di dunia dibuat java/models/logam.py. */
public final class Metals {
	private static final List<Item> ITEMS = new ArrayList<>();
	private static final List<Block> ORES = new ArrayList<>();
	public static final Map<Metal, Item> RAW = new EnumMap<>(Metal.class), INGOTS = new EnumMap<>(Metal.class),
			PICKAXES = new EnumMap<>(Metal.class), SWORDS = new EnumMap<>(Metal.class);

	public static final Block GLACIUM_ORE = ore("glacium_ore", BlockSoundSets.STONE, 3);
	public static final Block SOLARITE_ORE = ore("solarite_ore", BlockSoundSets.STONE, 3);
	public static final Block DEEPSLATE_SOLARITE_ORE = ore("deepslate_solarite_ore", BlockSoundSets.DEEPSLATE, 4.5f);
	public static final Block VIRIDIUM_ORE = ore("viridium_ore", BlockSoundSets.STONE, 3);
	public static final Block DEEPSLATE_VIRIDIUM_ORE = ore("deepslate_viridium_ore", BlockSoundSets.DEEPSLATE, 4.5f);
	public static final Block ABYSSITE_ORE = ore("abyssite_ore", BlockSoundSets.DEEPSLATE, 6);
	public static final Block INFERNITE_ORE = ore("infernite_ore", BlockSoundSets.DEEPSLATE, 6);
	public static final Block ASTRALITE_ORE = ore("astralite_ore", BlockSoundSets.STONE, 6);
	public static final Block MYTHRIL_ORE = ore("mythril_ore", BlockSoundSets.DEEPSLATE, 6, MythrilOreBlock::new);

	public static final Block SMELTER = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id("smelter"), new SmelterBlock(Ids.block("smelter")
			.mapColor(MapColor.COLOR_RED).strength(3.5f, 6).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE).noOcclusion().lightLevel(s -> s.getValue(SmelterBlock.LIT) ? 13 : 0)));
	public static final BlockEntityType<SmelterBlockEntity> SMELTER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mineadd.id("smelter"),
			net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(SmelterBlockEntity::new, SMELTER).build());
	public static final MenuType<SmelterMenu> SMELTER_MENU = Registry.register(BuiltInRegistries.MENU, Mineadd.id("smelter"), new MenuType<>(SmelterMenu::new, FeatureFlags.VANILLA_SET));
	public static final Item SMELTER_ITEM = item("smelter", new BlockItem(SMELTER, Ids.blockItem("smelter")) {
		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			tip(this, lines);
		}
	});

	// Hasil tungku biasa: belum jadi ingot
	public static final Item IRON_BLOOM = item("iron_bloom", new Tipped(Ids.item("iron_bloom")));
	public static final Item GOLD_BLOOM = item("gold_bloom", new Tipped(Ids.item("gold_bloom")));
	public static final Item COPPER_BLOOM = item("copper_bloom", new Tipped(Ids.item("copper_bloom")));

	static {
		for (Metal metal : Metal.values()) {
			RAW.put(metal, item("raw_" + metal.id, new Tipped(properties("raw_" + metal.id, metal))));
			INGOTS.put(metal, item(metal.id + "_ingot", new Item(properties(metal.id + "_ingot", metal))));
		}
		for (Metal metal : Metal.values()) {
			PICKAXES.put(metal, item(metal.id + "_pickaxe", new MetalPickaxe(metal, properties(metal.id + "_pickaxe", metal))));
			SWORDS.put(metal, item(metal.id + "_sword", new WeaponItem(metal.uses, INGOTS.get(metal), metal.sword, 1.6f, 0, 0, metal.element, MetalStrikes.of(metal), properties(metal.id + "_sword", metal))));
		}
	}

	private Metals() {}

	/** Item yang barisnya di berkas bahasa memberi tahu cara mendapat atau memakainya. */
	private static final class Tipped extends Item {
		Tipped(Properties properties) {
			super(properties);
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			tip(this, lines);
		}
	}

	static void tip(Item item, Consumer<Component> lines) {
		lines.accept(Component.translatable(item.getDescriptionId() + ".tip").withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	private static Item.Properties properties(String id, Metal metal) {
		Item.Properties properties = Ids.item(id).rarity(metal.high ? Rarity.RARE : Rarity.UNCOMMON);
		return metal == Metal.INFERNITE ? properties.fireResistant() : properties;
	}

	private static Item item(String id, Item item) {
		ITEMS.add(item);
		return Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), item);
	}

	private static Block ore(String id, ResourceKey<BlockSoundSet> sound, float strength) {
		return ore(id, sound, strength, DropExperienceBlock::new);
	}

	private static Block ore(String id, ResourceKey<BlockSoundSet> sound, float strength, BiFunction<UniformInt, BlockBehaviour.Properties, Block> make) {
		Block block = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id(id), make.apply(UniformInt.of(3, 7),
				Ids.block(id).mapColor(MapColor.STONE).strength(strength, 6).requiresCorrectToolForDrops().sound(sound)));
		Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), new BlockItem(block, Ids.blockItem(id)));
		ORES.add(block);
		return block;
	}

	public static List<Item> items() {
		return List.copyOf(ITEMS);
	}

	public static List<Block> ores() {
		return List.copyOf(ORES);
	}

	public static void register() {
		SmelterRecipe.TYPE.toString(); // memuat kelasnya, supaya jenis resepnya terdaftar sebelum data dibaca
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Mineadd.id("gear"))).register(tab -> ITEMS.forEach(tab::accept));
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Mineadd.id("blocks"))).register(tab -> ORES.forEach(tab::accept));
		for (Metal metal : Metal.values()) {
			if (metal != Metal.MYTHRIL) { // mitril ditaruh pembentuk dungeon, bukan world generation biasa
				var id = Mineadd.id("ore/" + metal.id);
				BiomeModifications.addFeature(BiomeSelectors.tag(TagKey.create(Registries.BIOME, id)), GenerationStep.Decoration.UNDERGROUND_ORES,
						ResourceKey.create(Registries.PLACED_FEATURE, id));
			}
		}
	}
}
