package com.mineadd.lab;

import com.mineadd.registry.Ids;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.WeaponItem;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/** Meja Racik Besar dan Agung, Tungku Paduan Arkana, dan semua yang dibuat di sana. Gambar, model, dan resepnya dibuat models/matriks.py. */
public final class Lab {
	private static final List<Item> ITEMS = new ArrayList<>();
	/** Peluang satu catatan racik di peti dungeon. */
	private static final Map<String, Float> NOTES = Map.of("chests/gear_upper", 0.15f, "chests/gear_deep", 0.25f);

	public static final Block MEGA_MATRIX = block("mega_matrix", new MatrixBlock(5, stone("mega_matrix").lightLevel(s -> 9)));
	public static final Block MASTER_MATRIX = block("master_matrix", new MatrixBlock(7, stone("master_matrix").lightLevel(s -> 11)));
	public static final Block ALLOY_SMELTER = block("alloy_smelter", new AlloyBlock(stone("alloy_smelter").lightLevel(s -> s.getValue(AlloyBlock.LIT) ? 14 : 5)));
	public static final BlockEntityType<MatrixBlockEntity> MATRIX_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mineadd.id("matrix"),
			net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(MatrixBlockEntity::new, MEGA_MATRIX, MASTER_MATRIX).build());
	public static final BlockEntityType<AlloyBlockEntity> ALLOY_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mineadd.id("alloy_smelter"),
			net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(AlloyBlockEntity::new, ALLOY_SMELTER).build());
	public static final MenuType<MatrixMenu> MEGA_MENU = menu("mega_matrix", (id, bag) -> new MatrixMenu(id, bag, 5));
	public static final MenuType<MatrixMenu> MASTER_MENU = menu("master_matrix", (id, bag) -> new MatrixMenu(id, bag, 7));
	public static final MenuType<AlloyMenu> ALLOY_MENU = menu("alloy_smelter", AlloyMenu::new);

	public static final Item RUNE_STEEL = alloy("rune_steel", Rarity.COMMON), SUN_BRONZE = alloy("sun_bronze", Rarity.COMMON), STORM_SILVER = alloy("storm_silver", Rarity.UNCOMMON),
			CINDER_STEEL = alloy("cinder_steel", Rarity.UNCOMMON), VOID_STEEL = alloy("void_steel", Rarity.RARE), PRISM_ALLOY = alloy("prism_alloy", Rarity.RARE), STAR_METAL = alloy("star_metal", Rarity.EPIC);
	public static final Item SLAG = item("alloy_slag", new Tipped(Ids.item("alloy_slag")));
	public static final Item NOTE = item("lab_note", new NoteItem(Ids.item("lab_note").stacksTo(16).rarity(Rarity.UNCOMMON)));
	public static final Item HAMMER = item("arcane_hammer", new Tipped(Ids.item("arcane_hammer").durability(200)));
	public static final Item VALVE = item("pressure_valve", new Tipped(Ids.item("pressure_valve").stacksTo(1)));
	public static final Item RUNE_STORM = rune("storm", Element.STORM), RUNE_FLAME = rune("flame", Element.FIRE), RUNE_FROST = rune("frost", Element.FROST), RUNE_VOID = rune("void", Element.SHADOW),
			RUNE_SUN = rune("sun", Element.HOLY);

	// Senjata: ketahanan, bahan perbaikan, damage, pukulan per detik, tambahan jangkauan
	public static final Item RUNEBLADE = weapon("runeblade", 1000, RUNE_STEEL, 8, 1.6f, 0, Element.ARCANE, LabStrikes::rune, Rarity.UNCOMMON);
	public static final Item SUN_SPEAR = weapon("sun_spear", 1000, SUN_BRONZE, 8, 1.3f, 1.5f, Element.HOLY, LabStrikes::sun, Rarity.UNCOMMON);
	public static final Item STORM_SABER = weapon("storm_saber", 1300, STORM_SILVER, 8, 1.8f, 0, Element.STORM, LabStrikes::storm, Rarity.RARE);
	public static final Item MAGMA_CLEAVER = weapon("magma_cleaver", 1600, CINDER_STEEL, 13, 0.8f, 0.5f, Element.FIRE, LabStrikes::magma, Rarity.RARE);
	public static final Item VOID_GLAIVE = weapon("void_glaive", 1900, VOID_STEEL, 11, 1.3f, 1.5f, Element.SHADOW, LabStrikes::hollow, Rarity.RARE);
	public static final Item PRISM_BLADE = weapon("prism_blade", 2100, PRISM_ALLOY, 10.5f, 1.6f, 0, Element.ARCANE, LabStrikes::prism, Rarity.EPIC);
	public static final Item STARFALL = weapon("starfall", 2600, STAR_METAL, 16, 0.9f, 0.5f, Element.ARCANE, LabStrikes::star, Rarity.EPIC);

	private Lab() {}

	/** Item yang baris penjelasannya ada di berkas bahasa. */
	private static class Tipped extends Item {
		Tipped(Properties properties) {
			super(properties);
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			tip(this, lines);
		}
	}

	/** Dipasang di meja racik dan tidak habis. */
	public static final class Rune extends Tipped {
		public final Element element;

		Rune(Element element, Properties properties) {
			super(properties);
			this.element = element;
		}
	}

	/** Klik kanan: mengajarkan satu resep acak yang belum dikenal. */
	private static final class NoteItem extends Tipped {
		NoteItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (!(player instanceof ServerPlayer reader)) {
				return InteractionResult.SUCCESS;
			}
			var hidden = Stream.<RecipeHolder<? extends LabRecipe<?>>>concat(LabRecipe.sorted(level, MatrixRecipe.TYPE).stream(), LabRecipe.sorted(level, AlloyRecipe.TYPE).stream())
					.filter(r -> !LabBook.knows(reader, r)).toList();
			if (hidden.isEmpty()) {
				player.sendOverlayMessage(Component.translatable("item.mineadd.lab_note.done"));
				return InteractionResult.FAIL;
			}
			var recipe = Util.getRandom(hidden, level.getRandom());
			LabBook.teach(reader, recipe.id().identifier());
			stack.consume(1, player);
			player.sendOverlayMessage(Component.translatable("item.mineadd.lab_note.learned", recipe.value().result().getHoverName()));
			level.playSound(null, player.blockPosition(), ModSounds.READY, SoundSource.PLAYERS, 1, 1);
			return InteractionResult.SUCCESS;
		}
	}

	static void tip(Item item, Consumer<Component> lines) {
		lines.accept(Component.translatable(item.getDescriptionId() + ".tip").withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	private static BlockBehaviour.Properties stone(String id) {
		return Ids.block(id).mapColor(MapColor.DEEPSLATE).strength(3.5f, 1200).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE_BRICKS).noOcclusion();
	}

	private static Block block(String id, Block block) {
		Registry.register(BuiltInRegistries.BLOCK, Mineadd.id(id), block);
		item(id, new BlockItem(block, Ids.blockItem(id).rarity(Rarity.UNCOMMON)) {
			@Override
			public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
				tip(this, lines);
			}
		});
		return block;
	}

	private static <M extends net.minecraft.world.inventory.AbstractContainerMenu> MenuType<M> menu(String id, MenuType.MenuSupplier<M> make) {
		return Registry.register(BuiltInRegistries.MENU, Mineadd.id(id), new MenuType<>(make, FeatureFlags.VANILLA_SET));
	}

	private static Item alloy(String id, Rarity rarity) {
		return item(id + "_ingot", new Item(Ids.item(id + "_ingot").rarity(rarity)));
	}

	private static Item rune(String id, Element element) {
		return item("rune_" + id, new Rune(element, Ids.item("rune_" + id).stacksTo(1).rarity(Rarity.UNCOMMON)));
	}

	private static Item weapon(String id, int uses, Item repair, float damage, float speed, float reach, Element element, WeaponItem.Hit hit, Rarity rarity) {
		return item(id, new WeaponItem(uses, repair, damage, speed, reach, 0, element, hit, Ids.item(id).rarity(rarity)));
	}

	private static Item item(String id, Item item) {
		ITEMS.add(item);
		return Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), item);
	}

	public static List<Item> items() {
		return List.copyOf(ITEMS);
	}

	public static void register() {
		MatrixRecipe.TYPE.toString(); // memuat kelasnya, supaya jenis resepnya terdaftar sebelum data dibaca
		AlloyRecipe.TYPE.toString();
		LabBook.register();
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Mineadd.id("gear"))).register(tab -> ITEMS.forEach(tab::accept));
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			Float chance = key.identifier().getNamespace().equals(Mineadd.ID) && source.isBuiltin() ? NOTES.get(key.identifier().getPath()) : null;
			if (chance != null) {
				table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(chance)).add(LootItem.lootTableItem(NOTE)));
			}
		});
	}
}
