package com.mineadd.cooking;

import com.mineadd.Mineadd;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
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
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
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

	public static final Block STATION = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id("cooking_station"), new CookingStationBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(2, 6).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> s.getValue(CookingStationBlock.LIT) ? 12 : 0)));
	public static final BlockEntityType<CookingStationBlockEntity> STATION_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mineadd.id("cooking_station"),
			BlockEntityType.Builder.of(CookingStationBlockEntity::new, STATION).build(null));
	public static final MenuType<CookingStationMenu> STATION_MENU = Registry.register(BuiltInRegistries.MENU, Mineadd.id("cooking_station"), new MenuType<>(CookingStationMenu::new, FeatureFlags.VANILLA_SET));
	public static final Item STATION_ITEM = add("cooking_station", new BlockItem(STATION, new Item.Properties()) {
		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
			tip(this, lines);
			if (stack.has(Upgrade.COMPONENT)) {
				lines.add(Component.translatable("mineadd.station.level", stack.get(Upgrade.COMPONENT), Upgrade.MAX).withStyle(ChatFormatting.GOLD));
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
	public static final Item CHILI = add("chili", new ItemNameBlockItem(CHILI_CROP, new Item.Properties().food(food(1, 0.1f).effect(fx(MobEffects.CONFUSION, 4, 0), 0.3f).build())));
	public static final Item GARLIC = add("garlic", new ItemNameBlockItem(GARLIC_CROP, new Item.Properties()));
	public static final Item RICE = add("rice", new ItemNameBlockItem(RICE_CROP, new Item.Properties()));
	public static final Item SALT = add("salt", new Item(new Item.Properties()));
	public static final Item CRAB_MEAT = add("crab_meat", new Item(new Item.Properties().food(food(2, 0.2f).build())));
	public static final Item TOAD_LEG = add("toad_leg", new Item(new Item.Properties().food(food(2, 0.2f).effect(fx(MobEffects.POISON, 5, 0), 0.5f).build())));

	// Masakan: kenyang, mana, lalu efek. Lamanya untuk mutu Biasa; Lezat 1,5 kali, Sempurna 2 kali
	public static final Item FRIED_RICE = dish("fried_rice", 0, food(10, 0.7f), fx(MobEffects.MOVEMENT_SPEED, 90, 0), fx(MobEffects.DIG_SPEED, 90, 0));
	public static final Item CHICKEN_SATAY = dish("chicken_satay", 0, food(7, 0.6f).fast(), fx(MobEffects.MOVEMENT_SPEED, 90, 0));
	public static final Item RENDANG = dish("rendang", 0, food(12, 1), fx(MobEffects.DAMAGE_BOOST, 180, 0), fx(MobEffects.DAMAGE_RESISTANCE, 90, 0));
	public static final Item CHICKEN_SOTO = dish("chicken_soto", 0, bowl(10, 0.8f), fx(MobEffects.REGENERATION, 15, 0));
	public static final Item MEAT_BUN = dish("meat_bun", 0, food(8, 0.7f), fx(MobEffects.ABSORPTION, 90, 0));
	public static final Item SIOMAY = dish("siomay", 0, food(7, 0.7f).fast(), fx(MobEffects.JUMP, 90, 0));
	public static final Item STEAMED_FISH = dish("steamed_fish", 0, food(9, 0.8f), fx(MobEffects.DOLPHINS_GRACE, 60, 0), fx(MobEffects.WATER_BREATHING, 120, 0));
	public static final Item ONIGIRI = dish("onigiri", 0, food(6, 0.6f).fast());
	public static final Item SUSHI = dish("sushi", 0, food(8, 0.8f).fast(), fx(MobEffects.WATER_BREATHING, 180, 0));
	public static final Item RAMEN = dish("ramen", 0, bowl(13, 0.9f), fx(MobEffects.DIG_SPEED, 120, 0), fx(MobEffects.ABSORPTION, 90, 0));
	public static final Item SPICY_SOUP = dish("spicy_soup", 0, bowl(9, 0.8f), fx(MobEffects.MOVEMENT_SPEED, 120, 1));
	public static final Item MUSHROOM_PORRIDGE = dish("mushroom_porridge", 0, bowl(8, 0.7f), fx(MobEffects.REGENERATION, 12, 0));
	public static final Item SEAFOOD_STEW = dish("seafood_stew", 0, bowl(12, 0.8f), fx(MobEffects.WATER_BREATHING, 240, 0), fx(MobEffects.CONDUIT_POWER, 60, 0));
	public static final Item FISH_FRY = dish("fish_fry", 0, food(10, 0.7f), fx(MobEffects.WATER_BREATHING, 120, 0));
	public static final Item OMELETTE = dish("omelette", 0, food(7, 0.6f), fx(MobEffects.DIG_SPEED, 90, 0));
	public static final Item PUMPKIN_CURRY = dish("pumpkin_curry", 0, bowl(10, 0.8f), fx(MobEffects.NIGHT_VISION, 240, 0));
	public static final Item HONEY_ROAST = dish("honey_roast", 0, food(12, 0.9f), fx(MobEffects.ABSORPTION, 180, 1));
	public static final Item LAYER_CAKE = dish("layer_cake", 0, food(6, 0.5f).fast(), fx(MobEffects.MOVEMENT_SPEED, 60, 0));
	public static final Item HERBAL_TONIC = dish("herbal_tonic", 50, new FoodProperties.Builder().nutrition(2).saturationModifier(0.5f).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE));
	public static final Item ANT_CRACKERS = dish("ant_crackers", 0, food(6, 0.5f).fast(), fx(MobEffects.DAMAGE_RESISTANCE, 120, 0));
	public static final Item CHILI_CRAB = dish("chili_crab", 0, food(12, 0.9f), fx(MobEffects.DAMAGE_RESISTANCE, 180, 0), fx(MobEffects.WATER_BREATHING, 120, 0));
	public static final Item TOAD_FRY = dish("toad_fry", 0, food(9, 0.7f), fx(MobEffects.JUMP, 180, 1));
	public static final Item EMBER_SOUP = dish("ember_soup", 0, bowl(11, 0.8f), fx(MobEffects.FIRE_RESISTANCE, 300, 0), fx(MobEffects.DAMAGE_BOOST, 120, 0));
	public static final Item AZURE_PUDDING = dish("azure_pudding", 60, food(5, 0.5f).fast());
	public static final Item LAMB_GULAI = dish("lamb_gulai", 0, bowl(12, 0.9f), fx(MobEffects.DAMAGE_BOOST, 120, 0));
	public static final Item HORN_ROAST = dish("horn_roast", 0, food(10, 0.8f), fx(MobEffects.NIGHT_VISION, 300, 0), fx(MobEffects.JUMP, 120, 0));
	public static final Item GADO_GADO = dish("gado_gado", 0, food(10, 0.8f), fx(MobEffects.REGENERATION, 10, 0), fx(MobEffects.DIG_SPEED, 90, 0));
	public static final Item PERKEDEL = dish("perkedel", 0, food(6, 0.6f).fast());
	public static final Item MARTABAK = dish("martabak", 0, food(12, 0.8f), fx(MobEffects.DAMAGE_BOOST, 120, 0), fx(MobEffects.MOVEMENT_SPEED, 60, 0));
	public static final Item BAKSO = dish("bakso", 0, bowl(11, 0.8f), fx(MobEffects.DAMAGE_RESISTANCE, 120, 0));
	public static final Item TUMPENG = dish("tumpeng", 40, food(20, 1), fx(MobEffects.HEALTH_BOOST, 240, 1), fx(MobEffects.DAMAGE_BOOST, 240, 0), fx(MobEffects.DAMAGE_RESISTANCE, 240, 0), fx(MobEffects.REGENERATION, 10, 1));

	public static final Item HOME_DISH = add("home_dish", new MealItem.Home(new Item.Properties().food(food(5, 0.5f).build())));
	public static final Item BURNT_DISH = add("burnt_dish", new MealItem(0, new Item.Properties().food(food(2, 0.1f).effect(fx(MobEffects.HUNGER, 15, 0), 0.8f).build())));

	private Kitchen() {}

	private static Item add(String id, Item item) {
		ALL.add(item);
		return Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), item);
	}

	private static Item tool(String id) {
		Item item = add(id, new Item(new Item.Properties().stacksTo(1)) {
			@Override
			public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
				lines.add(Component.translatable("mineadd.tool.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
			}
		});
		TOOLS.add(item);
		return item;
	}

	/** Tanaman seperti wortel: bahannya sendiri yang ditanam. */
	private static Block crop(String id) {
		return Registry.register(BuiltInRegistries.BLOCK, Mineadd.id(id + "_crop"), new CropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS)) {
			@Override
			protected ItemLike getBaseSeedId() {
				return asItem();
			}
		});
	}

	private static FoodProperties.Builder food(int hunger, float saturation) {
		return new FoodProperties.Builder().nutrition(hunger).saturationModifier(saturation);
	}

	private static FoodProperties.Builder bowl(int hunger, float saturation) {
		return food(hunger, saturation).usingConvertsTo(Items.BOWL);
	}

	private static MobEffectInstance fx(Holder<MobEffect> effect, int seconds, int level) {
		return new MobEffectInstance(effect, seconds * 20, level);
	}

	private static Item dish(String id, float mana, FoodProperties.Builder food, MobEffectInstance... effects) {
		for (MobEffectInstance effect : effects) {
			food.effect(effect, 1);
		}
		Item item = add(id, new MealItem(mana, new Item.Properties().food(food.build())));
		DISHES.add(item);
		return item;
	}

	private static void tip(Item item, List<Component> lines) {
		lines.add(Component.translatable(item.getDescriptionId() + ".tip").withStyle(ChatFormatting.LIGHT_PURPLE));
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
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mineadd.id("cooking"), FabricItemGroup.builder().title(Component.translatable("itemGroup.mineadd.cooking"))
				.icon(() -> new ItemStack(RAMEN)).displayItems((params, out) -> {
					out.accept(STATION_ITEM);
					out.accept(Cooking.POT_ITEM);
					ALL.stream().skip(1).forEach(out::accept);
				}).build());
		var grass = Set.of(Blocks.SHORT_GRASS.getLootTable(), Blocks.TALL_GRASS.getLootTable());
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (grass.contains(key) && source.isBuiltin()) {
				for (Item seed : List.of(CHILI, GARLIC, RICE)) {
					table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(GRASS_CHANCE)).add(LootItem.lootTableItem(seed)));
				}
			}
		});
	}
}
