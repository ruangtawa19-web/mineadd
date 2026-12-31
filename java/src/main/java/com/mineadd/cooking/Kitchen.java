package com.mineadd.cooking;

import com.mineadd.item.gear.Meal;
import com.mineadd.registry.Ids;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.Mineadd;
import com.mineadd.level.Levels;
import com.mineadd.magic.fuse.MobMagic;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.gamerules.GameRules;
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
	/** Bahan bakar sihir: panasnya cukup untuk semua alat dan tidak menghanguskan satu pun. */
	public static final TagKey<Item> MAGIC_FUEL = TagKey.create(Registries.ITEM, Mineadd.id("magic_fuel"));
	/** Peluang satu bahan tanaman dari satu rumput, per jenis; rempah baru lebih jarang supaya rumput tidak membanjiri tas. */
	private static final float GRASS_CHANCE = 0.03f, SPICE_CHANCE = 0.015f;
	private static final int IRON_USES = 128, BAMBOO_USES = 64;

	public static final DataComponentType<Dish> DISH = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mineadd.id("hidangan"),
			DataComponentType.<Dish>builder().persistent(Dish.CODEC).networkSynchronized(Dish.STREAM_CODEC).build());
	public static final DataComponentType<Part> PART = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mineadd.id("bagian_mob"),
			DataComponentType.<Part>builder().persistent(Part.CODEC).networkSynchronized(Part.STREAM_CODEC).build());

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
	public static final Item KNIFE = tool("cooking_knife", IRON_USES, Items.IRON_INGOT), BOARD = tool("cutting_board", 0, null);
	static {
		TOOLS.add(Cooking.POT_ITEM);
	}
	public static final Item WOK = tool("wok", IRON_USES, Items.IRON_INGOT), STEAMER = tool("steamer", BAMBOO_USES, Items.BAMBOO), MORTAR = tool("mortar", 0, null), GRILL = tool("grill", IRON_USES, Items.IRON_INGOT);

	// Bahan
	public static final Block CHILI_CROP = crop("chili"), GARLIC_CROP = crop("garlic"), RICE_CROP = crop("rice");
	public static final Item CHILI = add("chili", new BlockItem(CHILI_CROP, food(1, 0.1f).effect(fx(MobEffects.NAUSEA, 4, 0), 0.3f).on(Ids.item("chili"))));
	public static final Item GARLIC = add("garlic", new BlockItem(GARLIC_CROP, Ids.item("garlic")));
	public static final Item RICE = add("rice", new BlockItem(RICE_CROP, Ids.item("rice")));
	public static final Block PEPPER_CROP = crop("pepper"), SHALLOT_CROP = crop("shallot"), GINGER_CROP = crop("ginger"), TURMERIC_CROP = crop("turmeric"), CINNAMON_CROP = crop("cinnamon");
	public static final Item PEPPER = spice("pepper", PEPPER_CROP), SHALLOT = spice("shallot", SHALLOT_CROP), GINGER = spice("ginger", GINGER_CROP), TURMERIC = spice("turmeric", TURMERIC_CROP),
			CINNAMON = spice("cinnamon", CINNAMON_CROP);
	public static final Item SALT = add("salt", new Item(Ids.item("salt")));
	public static final Item CRAB_MEAT = add("crab_meat", new Item(food(2, 0.2f).on(Ids.item("crab_meat"))));
	public static final Item TOAD_LEG = add("toad_leg", new Item(food(2, 0.2f).effect(fx(MobEffects.POISON, 5, 0), 0.5f).on(Ids.item("toad_leg"))));

	// Masakan: kenyang, mana, lalu efek.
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
	public static final Item BURNT_DISH = add("burnt_dish", new MealItem(0, food(2, 0.1f).effect(fx(MobEffects.HUNGER, 15, 0), 0.3f).on(Ids.item("burnt_dish"))));

	/** Satu item per cara masak untuk semua hidangan dari rumus; yang mana disimpan di {@link #DISH}. */
	private static final Map<Method, Item> PLATES = new EnumMap<>(Method.class);
	static {
		for (Method method : Method.values()) {
			String id = "hidangan_" + method.word;
			PLATES.put(method, Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), new DishPlate(food(4, 0.5f).on(Ids.item(id)))));
		}
	}
	/** Satu item untuk semua bagian tubuh mob; yang mana disimpan di {@link #PART}. Mentahnya tidak bisa dimakan. */
	public static final Item MOB_PART = Registry.register(BuiltInRegistries.ITEM, Mineadd.id("bagian_mob"), new Item(Ids.item("bagian_mob")) {
		@Override
		public Component getName(ItemStack stack) {
			Part part = stack.get(PART);
			return part == null ? super.getName(stack) : part.name();
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			tip(this, lines);
			Part part = stack.get(PART);
			if (part != null && CookRules.bodies().containsKey(part.mob()) && CookRules.bodies().get(part.mob()).toxic()) {
				lines.accept(Component.translatable("mineadd.part.toxic").withStyle(ChatFormatting.RED));
			}
		}
	});

	private Kitchen() {}

	private static Item add(String id, Item item) {
		ALL.add(item);
		return Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), item);
	}

	/** uses 0 = alat pembantu yang tidak aus. */
	private static Item tool(String id, int uses, Item repair) {
		Item.Properties properties = Ids.item(id);
		Item item = add(id, new Item(uses == 0 ? properties.stacksTo(1) : properties.durability(uses).repairable(repair)) {
			@Override
			public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
				lines.accept(Component.translatable("mineadd.tool.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
			}
		});
		TOOLS.add(item);
		return item;
	}

	/** Panci juga blok yang bisa ditumpuk, jadi keausannya baru dipasang saat pertama dipakai memasak. */
	static void wear(ItemStack tool) {
		if (!tool.has(DataComponents.MAX_DAMAGE)) {
			tool.set(DataComponents.MAX_STACK_SIZE, 1);
			tool.set(DataComponents.MAX_DAMAGE, IRON_USES);
			tool.set(DataComponents.DAMAGE, 0);
			tool.set(DataComponents.REPAIRABLE, new Repairable(HolderSet.direct(BuiltInRegistries.ITEM.wrapAsHolder(Items.IRON_INGOT))));
		}
	}

	private static Item spice(String id, Block crop) {
		return add(id, new BlockItem(crop, Ids.item(id)));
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

	public static ItemStack dish(Dish dish, int count) {
		ItemStack stack = new ItemStack(PLATES.get(dish.method()), count);
		stack.set(DISH, dish);
		stack.set(DataComponents.FOOD, DishPlate.food(dish));
		return stack;
	}

	/** Bagian anomali berkilau. */
	public static ItemStack part(Part part, int count) {
		ItemStack stack = new ItemStack(MOB_PART, count);
		stack.set(PART, part);
		if (part.rare()) {
			stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			stack.set(DataComponents.RARITY, Rarity.EPIC);
		}
		return stack;
	}

	/** Tiap bagian punya peluangnya sendiri; anomali menjatuhkan semuanya dalam versi langka. */
	static void butcher(Mob mob) {
		Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
		Body body = CookRules.bodies().get(id);
		if (body == null || Levels.isBoss(mob) || !(mob.level() instanceof ServerLevel level) || !level.getGameRules().get(GameRules.MOB_DROPS)) {
			return;
		}
		boolean rare = MobMagic.isAnomaly(mob);
		for (Part.Kind kind : body.parts()) {
			if (rare || mob.getRandom().nextFloat() < CookRules.rules().mobs().chance().get(kind)) {
				mob.spawnAtLocation(level, part(new Part(id, kind, rare), 1));
			}
		}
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
		CookRules.register();
		Supper.register();
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Mob mob && source.getEntity() instanceof ServerPlayer) {
				butcher(mob);
			}
		});
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mineadd.id("cooking"), FabricCreativeModeTab.builder().title(Component.translatable("itemGroup.mineadd.cooking"))
				.icon(() -> new ItemStack(RAMEN)).displayItems((params, out) -> {
					out.accept(STATION_ITEM);
					out.accept(Cooking.POT_ITEM);
					ALL.stream().skip(1).forEach(out::accept);
					for (Method method : Method.values()) { // hidangan lain lewat stasiunnya, atau /give dengan komponennya
						out.accept(dish(new Dish(method, List.of(Food.MEAT, Food.VEGETABLE, Food.SALT, Food.CHILI), null), 1));
					}
					CookRules.bodies().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> e.getValue().parts().forEach(kind -> out.accept(part(new Part(e.getKey(), kind, false), 1))));
				}).build());
		var grass = Set.of(Blocks.SHORT_GRASS.getLootTable().orElseThrow(), Blocks.TALL_GRASS.getLootTable().orElseThrow());
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (grass.contains(key) && source.isBuiltin()) {
				for (Item seed : List.of(CHILI, GARLIC, RICE)) {
					table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(GRASS_CHANCE)).add(LootItem.lootTableItem(seed)));
				}
				for (Item seed : List.of(PEPPER, SHALLOT, GINGER, TURMERIC, CINNAMON)) {
					table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(SPICE_CHANCE)).add(LootItem.lootTableItem(seed)));
				}
			}
		});
	}
}
