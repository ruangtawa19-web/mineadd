package com.mineadd.cooking;

import com.mineadd.item.gear.Meal;
import com.mineadd.registry.Ids;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.Mineadd;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/** Stasiun masak, alat, bahan, dan masakannya. Gambar, model, resep, dan drop dibuat java/models/dapur.py. */
public final class Kitchen {
	/** Urutan daftar = urutan di tab kreatif. */
	private static final List<Item> ALL = new ArrayList<>(), TOOLS = new ArrayList<>(), DISHES = new ArrayList<>();
	/** Bahan bakar sihir: apinya tidak bergoyang. */
	public static final TagKey<Item> MAGIC_FUEL = TagKey.create(Registries.ITEM, Mineadd.id("magic_fuel"));
	/** Peluang satu bahan tanaman dari satu rumput, per jenis. */
	private static final float GRASS_CHANCE = 0.03f;

	public static final Block STATION = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id("cooking_station"), new CookingStationBlock(Ids.block("cooking_station")
			.mapColor(MapColor.WOOD).strength(2, 6).sound(BlockSoundSets.WOOD).noOcclusion().lightLevel(s -> s.getValue(CookingStationBlock.LIT) ? 12 : 0)));
	public static final BlockEntityType<CookingStationBlockEntity> STATION_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mineadd.id("cooking_station"),
			net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(CookingStationBlockEntity::new, STATION).build());
	public static final MenuType<CookingStationMenu> STATION_MENU = Registry.register(BuiltInRegistries.MENU, Mineadd.id("cooking_station"), new MenuType<>(CookingStationMenu::new, FeatureFlags.VANILLA_SET));
	public static final Item STATION_ITEM = add("cooking_station", new BlockItem(STATION, Ids.blockItem("cooking_station")) {
		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			tip(this, lines);
			if (stack.has(Upgrade.COMPONENT)) {
				lines.accept(Component.translatable("mineadd.station.level", stack.get(Upgrade.COMPONENT), Upgrade.MAX).withStyle(ChatFormatting.GOLD));
			}
		}
	});

	// Alat, seurut dengan Tool. Pancinya panci masak yang sudah ada.
	public static final Item KNIFE = tool("cooking_knife"), BOARD = tool("cutting_board");
	static {
		TOOLS.add(Cooking.POT_ITEM);
	}
	public static final Item WOK = tool("wok"), STEAMER = tool("steamer"), MORTAR = tool("mortar");

	// Bahan
	public static final Block CHILI_CROP = crop("chili"), GARLIC_CROP = crop("garlic"), RICE_CROP = crop("rice");
	public static final Item CHILI = add("chili", new BlockItem(CHILI_CROP, food(1, 0.1f).effect(fx(MobEffects.NAUSEA, 4, 0), 0.3f).on(Ids.item("chili"))));
	public static final Item GARLIC = add("garlic", new BlockItem(GARLIC_CROP, Ids.item("garlic")));
	public static final Item RICE = add("rice", new BlockItem(RICE_CROP, Ids.item("rice")));
	public static final Item SALT = add("salt", new Item(Ids.item("salt")));
	public static final Item CRAB_MEAT = add("crab_meat", new Item(food(2, 0.2f).on(Ids.item("crab_meat"))));
	public static final Item TOAD_LEG = add("toad_leg", new Item(food(2, 0.2f).effect(fx(MobEffects.POISON, 5, 0), 0.5f).on(Ids.item("toad_leg"))));

	// Masakan: kenyang, mana, lalu efek. Lamanya untuk mutu Biasa; Lezat 1,5 kali, Sempurna 2 kali
	public static final Item FRIED_RICE = dish("fried_rice", 0, food(10, 0.7f), fx(MobEffects.SPEED, 90, 0), fx(MobEffects.HASTE, 90, 0));
	public static final Item CHICKEN_SATAY = dish("chicken_satay", 0, food(7, 0.6f).fast(), fx(MobEffects.SPEED, 90, 0));
	public static final Item RENDANG = dish("rendang", 0, food(12, 1), fx(MobEffects.STRENGTH, 180, 0), fx(MobEffects.RESISTANCE, 90, 0));
	public static final Item CHICKEN_SOTO = dish("chicken_soto", 0, bowl(10, 0.8f), fx(MobEffects.REGENERATION, 15, 0));
	public static final Item MEAT_BUN = dish("meat_bun", 0, food(8, 0.7f), fx(MobEffects.ABSORPTION, 90, 0));
	public static final Item SIOMAY = dish("siomay", 0, food(7, 0.7f).fast(), fx(MobEffects.JUMP_BOOST, 90, 0));
	public static final Item STEAMED_FISH = dish("steamed_fish", 0, food(9, 0.8f), fx(MobEffects.DOLPHINS_GRACE, 60, 0), fx(MobEffects.WATER_BREATHING, 120, 0));
	public static final Item ONIGIRI = dish("onigiri", 0, food(6, 0.6f).fast());
	public static final Item SUSHI = dish("sushi", 0, food(8, 0.8f).fast(), fx(MobEffects.WATER_BREATHING, 180, 0));
	public static final Item RAMEN = dish("ramen", 0, bowl(13, 0.9f), fx(MobEffects.HASTE, 120, 0), fx(MobEffects.ABSORPTION, 90, 0));
	public static final Item SPICY_SOUP = dish("spicy_soup", 0, bowl(9, 0.8f), fx(MobEffects.SPEED, 120, 1));
	public static final Item MUSHROOM_PORRIDGE = dish("mushroom_porridge", 0, bowl(8, 0.7f), fx(MobEffects.REGENERATION, 12, 0));
	public static final Item SEAFOOD_STEW = dish("seafood_stew", 0, bowl(12, 0.8f), fx(MobEffects.WATER_BREATHING, 240, 0), fx(MobEffects.CONDUIT_POWER, 60, 0));
	public static final Item FISH_FRY = dish("fish_fry", 0, food(10, 0.7f), fx(MobEffects.WATER_BREATHING, 120, 0));
	public static final Item OMELETTE = dish("omelette", 0, food(7, 0.6f), fx(MobEffects.HASTE, 90, 0));
	public static final Item PUMPKIN_CURRY = dish("pumpkin_curry", 0, bowl(10, 0.8f), fx(MobEffects.NIGHT_VISION, 240, 0));
	public static final Item HONEY_ROAST = dish("honey_roast", 0, food(12, 0.9f), fx(MobEffects.ABSORPTION, 180, 1));
	public static final Item LAYER_CAKE = dish("layer_cake", 0, food(6, 0.5f).fast(), fx(MobEffects.SPEED, 60, 0));
	public static final Item HERBAL_TONIC = dish("herbal_tonic", 50, food(2, 0.5f).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE));
	public static final Item ANT_CRACKERS = dish("ant_crackers", 0, food(6, 0.5f).fast(), fx(MobEffects.RESISTANCE, 120, 0));
	public static final Item CHILI_CRAB = dish("chili_crab", 0, food(12, 0.9f), fx(MobEffects.RESISTANCE, 180, 0), fx(MobEffects.WATER_BREATHING, 120, 0));
	public static final Item TOAD_FRY = dish("toad_fry", 0, food(9, 0.7f), fx(MobEffects.JUMP_BOOST, 180, 1));
	public static final Item EMBER_SOUP = dish("ember_soup", 0, bowl(11, 0.8f), fx(MobEffects.FIRE_RESISTANCE, 300, 0), fx(MobEffects.STRENGTH, 120, 0));
	public static final Item AZURE_PUDDING = dish("azure_pudding", 60, food(5, 0.5f).fast());
	public static final Item LAMB_GULAI = dish("lamb_gulai", 0, bowl(12, 0.9f), fx(MobEffects.STRENGTH, 120, 0));
	public static final Item HORN_ROAST = dish("horn_roast", 0, food(10, 0.8f), fx(MobEffects.NIGHT_VISION, 300, 0), fx(MobEffects.JUMP_BOOST, 120, 0));
	public static final Item GADO_GADO = dish("gado_gado", 0, food(10, 0.8f), fx(MobEffects.REGENERATION, 10, 0), fx(MobEffects.HASTE, 90, 0));
	public static final Item PERKEDEL = dish("perkedel", 0, food(6, 0.6f).fast());
	public static final Item MARTABAK = dish("martabak", 0, food(12, 0.8f), fx(MobEffects.STRENGTH, 120, 0), fx(MobEffects.SPEED, 60, 0));
	public static final Item BAKSO = dish("bakso", 0, bowl(11, 0.8f), fx(MobEffects.RESISTANCE, 120, 0));
	public static final Item TUMPENG = dish("tumpeng", 40, food(20, 1), fx(MobEffects.HEALTH_BOOST, 240, 1), fx(MobEffects.STRENGTH, 240, 0), fx(MobEffects.RESISTANCE, 240, 0), fx(MobEffects.REGENERATION, 10, 1));

	public static final Item HOME_DISH = add("home_dish", new MealItem.Home(food(5, 0.5f).on(Ids.item("home_dish"))));
	public static final Item BURNT_DISH = add("burnt_dish", new MealItem(0, food(2, 0.1f).effect(fx(MobEffects.HUNGER, 15, 0), 0.8f).on(Ids.item("burnt_dish"))));

	private Kitchen() {}

	private static Item add(String id, Item item) {
		ALL.add(item);
		return Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), item);
	}

	private static Item tool(String id) {
		Item item = add(id, new Item(Ids.item(id).stacksTo(1)) {
			@Override
			public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
				lines.accept(Component.translatable("mineadd.tool.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
			}
		});
		TOOLS.add(item);
		return item;
	}

	/** Tanaman seperti wortel: bahannya sendiri yang ditanam. */
	private static Block crop(String id) {
		return Registry.register(BuiltInRegistries.BLOCK, Mineadd.id(id + "_crop"), new CropBlock(Ids.block(id + "_crop", BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS))) {
			@Override
			protected ItemLike getBaseSeedId() {
				return asItem();
			}
		});
	}

	private static Meal food(int hunger, float saturation) {
		return new Meal(hunger, saturation);
	}

	private static Meal bowl(int hunger, float saturation) {
		return food(hunger, saturation).usingConvertsTo(Items.BOWL);
	}

	private static MobEffectInstance fx(Holder<MobEffect> effect, int seconds, int level) {
		return new MobEffectInstance(effect, seconds * 20, level);
	}

	private static Item dish(String id, float mana, Meal food, MobEffectInstance... effects) {
		for (MobEffectInstance effect : effects) {
			food.effect(effect, 1);
		}
		Item item = add(id, new MealItem(mana, food.on(Ids.item(id))));
		DISHES.add(item);
		return item;
	}

	private static void tip(Item item, Consumer<Component> lines) {
		lines.accept(Component.translatable(item.getDescriptionId() + ".tip").withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	/** Satu alat per jenis, seurut dengan Tool. */
	public static List<Item> tools() {
		return List.copyOf(TOOLS);
	}

	public static List<Item> dishes() {
		return List.copyOf(DISHES);
	}

	public static List<Item> all() {
		return List.copyOf(ALL);
	}

	static void register() {
		StationRecipe.TYPE.toString(); // memuat kelasnya, supaya jenis resepnya terdaftar sebelum data dibaca
		Quality.COMPONENT.toString();
		Upgrade.COMPONENT.toString();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mineadd.id("cooking"), FabricCreativeModeTab.builder().title(Component.translatable("itemGroup.mineadd.cooking"))
				.icon(() -> new ItemStack(RAMEN)).displayItems((params, out) -> {
					out.accept(STATION_ITEM);
					out.accept(Cooking.POT_ITEM);
					ALL.stream().skip(1).forEach(out::accept);
				}).build());
		var grass = Set.of(Blocks.SHORT_GRASS.getLootTable().orElseThrow(), Blocks.TALL_GRASS.getLootTable().orElseThrow());
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (grass.contains(key) && source.isBuiltin()) {
				for (Item seed : List.of(CHILI, GARLIC, RICE)) {
					table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(GRASS_CHANCE)).add(LootItem.lootTableItem(seed)));
				}
			}
		});
	}
}
