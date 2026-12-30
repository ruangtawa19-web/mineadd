package com.mineadd.item.gear;

import com.mineadd.Mineadd;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.magic.craft.Formula;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;

/** Semua bahan, senjata, tongkat, zirah, masakan, dan ramuan baru. Gambar, model, resep, dan drop-nya dibuat java/models/item.py. */
public final class Gear {
	/** Urutan daftar = urutan di tab kreatif. */
	private static final List<Item> ALL = new ArrayList<>();
	static final List<Item> DRINKS = new ArrayList<>();

	// Bahan, satu per kelompok lantai
	public static final Item AZURE_SHARD = add("azure_shard", new Item(rarity(Rarity.COMMON)));
	public static final Item VENOM_FANG = add("venom_fang", new Item(rarity(Rarity.COMMON)));
	public static final Item CRYSTAL_HEART = add("crystal_heart", new Item(rarity(Rarity.RARE)));
	public static final Item EMBER_CORE = add("ember_core", new Item(rarity(Rarity.UNCOMMON).fireResistant()));
	public static final Item UMBRA_ESSENCE = add("umbra_essence", new Item(rarity(Rarity.UNCOMMON)));
	public static final Item WARDEN_BONE = add("warden_bone", new Item(rarity(Rarity.EPIC)));
	public static final Item ARCANE_INGOT = add("arcane_ingot", new Item(rarity(Rarity.UNCOMMON)));

	// Bahan khas, satu per mob spesial
	public static final Item GLOW_HORN = add("glow_horn", new Item(rarity(Rarity.UNCOMMON)));
	public static final Item ANT_CARAPACE = add("ant_carapace", new Item(rarity(Rarity.UNCOMMON)));
	public static final Item SLAG_PLATE = add("slag_plate", new Item(rarity(Rarity.UNCOMMON).fireResistant()));
	public static final Item HOUND_FANG = add("hound_fang", new Item(rarity(Rarity.UNCOMMON).fireResistant()));
	public static final Item GRAVE_IRON = add("grave_iron", new Item(rarity(Rarity.UNCOMMON)));
	public static final Item SHADE_CLAW = add("shade_claw", new Item(rarity(Rarity.UNCOMMON)));
	public static final Item SOUL_FLAME = add("soul_flame", new Item(rarity(Rarity.UNCOMMON)));
	public static final Item GARGOYLE_CORE = add("gargoyle_core", new Item(rarity(Rarity.RARE)));

	// Senjata
	public static final Item AZURE_DAGGER = add("azure_dagger", new WeaponItem(700, () -> AZURE_SHARD, GearBalance.DAGGER_DAMAGE, GearBalance.DAGGER_SPEED, 0,
			GearBalance.BACKSTAB, Element.WIND, WeaponItem::dagger, rarity(Rarity.UNCOMMON)));
	public static final Item THORN_SPEAR = add("thorn_spear", new WeaponItem(900, () -> VENOM_FANG, GearBalance.SPEAR_DAMAGE, GearBalance.SPEAR_SPEED, GearBalance.SPEAR_REACH,
			0, Element.WIND, WeaponItem::spear, rarity(Rarity.UNCOMMON)));
	public static final Item EMBER_GREATSWORD = add("ember_greatsword", new WeaponItem(1400, () -> EMBER_CORE, GearBalance.GREATSWORD_DAMAGE, GearBalance.GREATSWORD_SPEED,
			GearBalance.GREATSWORD_REACH, 0, Element.RAGE, WeaponItem::greatsword, rarity(Rarity.RARE).fireResistant()));
	public static final Item UMBRA_SCYTHE = add("umbra_scythe", new WeaponItem(1400, () -> UMBRA_ESSENCE, GearBalance.SCYTHE_DAMAGE, GearBalance.SCYTHE_SPEED,
			GearBalance.SCYTHE_REACH, 0, Element.SHADOW, WeaponItem::scythe, rarity(Rarity.RARE)));
	public static final Item WARDEN_HAMMER = add("warden_hammer", new HammerItem(2000, () -> WARDEN_BONE, rarity(Rarity.EPIC)));
	public static final Item CRYSTAL_BOW = add("crystal_bow", new CrystalBowItem(rarity(Rarity.RARE).durability(800)));

	// Senjata yang dipakai mob
	public static final Item GOBLIN_KNIFE = add("goblin_knife", new WeaponItem(300, () -> Items.IRON_INGOT, GearBalance.KNIFE_DAMAGE, GearBalance.KNIFE_SPEED, 0,
			GearBalance.KNIFE_BACKSTAB, Element.WIND, WeaponItem::dagger, rarity(Rarity.COMMON)));
	public static final Item MINER_PICK = add("miner_pick", new PickaxeItem(new GearTier(500, () -> Items.IRON_INGOT),
			rarity(Rarity.COMMON).attributes(GearTier.attributes(GearBalance.PICK_DAMAGE, GearBalance.PICK_SPEED, 0))) {
		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
			tip(this, lines);
		}
	});
	public static final Item CINDER_SPEAR = add("cinder_spear", new WeaponItem(600, () -> HOUND_FANG, GearBalance.CINDER_DAMAGE, GearBalance.CINDER_SPEED,
			GearBalance.CINDER_REACH, 0, Element.FIRE, WeaponItem::cinder, rarity(Rarity.UNCOMMON).fireResistant()));
	public static final Item ORC_CLEAVER = add("orc_cleaver", new WeaponItem(600, () -> Items.IRON_INGOT, GearBalance.CLEAVER_DAMAGE, GearBalance.CLEAVER_SPEED, 0,
			0, Element.RAGE, WeaponItem::cleaver, rarity(Rarity.UNCOMMON)));
	public static final Item GRAVE_BLADE = add("grave_blade", new WeaponItem(900, () -> GRAVE_IRON, GearBalance.GRAVE_DAMAGE, GearBalance.GRAVE_SPEED, 0,
			0, Element.SHADOW, WeaponItem::grave, rarity(Rarity.RARE)));
	public static final Item GRAVE_SHIELD = add("grave_shield", new ShieldItem(rarity(Rarity.RARE).durability(700)) {
		@Override
		public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
			return repair.is(GRAVE_IRON);
		}
	});

	// Tongkat
	public static final StaffItem STAFF_FROST = staff("staff_frost", Element.FROST, GearBalance.FROST_MANA, StaffItem::frost);
	public static final StaffItem STAFF_EMBER = staff("staff_ember", Element.FIRE, GearBalance.EMBER_MANA, StaffItem::ember);
	public static final StaffItem STAFF_STORM = staff("staff_storm", Element.STORM, GearBalance.STORM_MANA, StaffItem::storm);
	public static final StaffItem STAFF_UMBRA = staff("staff_umbra", Element.SHADOW, GearBalance.UMBRA_MANA, StaffItem::umbra);
	private static final List<StaffItem> STAVES = List.of(STAFF_FROST, STAFF_EMBER, STAFF_STORM, STAFF_UMBRA);
	/** wand_<elemen>_<tingkat>, dari yang biasa sampai legenda. */
	public static final List<Item> WANDS = wands();

	// Zirah: helm, dada, celana, sepatu
	public static final List<GearArmorItem> AZURE_SET = armor("azure", 22, new int[] {2, 5, 4, 2}, 0, 0, 20, () -> AZURE_SHARD, Rarity.UNCOMMON);
	public static final List<GearArmorItem> EMBER_SET = armor("ember", 34, new int[] {3, 8, 6, 3}, 2, 0.08f, 12, () -> EMBER_CORE, Rarity.RARE);
	public static final List<GearArmorItem> UMBRA_SET = armor("umbra", 28, new int[] {3, 6, 5, 3}, 1, 0, 16, () -> UMBRA_ESSENCE, Rarity.RARE);

	public static final List<GearArmorItem> GRAVE_SET = armor("grave", 30, new int[] {3, 7, 6, 3}, 2, 0.1f, 14, () -> GRAVE_IRON, Rarity.RARE);
	public static final Item MINER_HELMET = armor("miner", 14, new int[] {2}, 0, 0, 10, () -> Items.COPPER_INGOT, Rarity.UNCOMMON).getFirst();

	// Masakan
	public static final Item ORC_MEAT = dish("orc_meat", 0, food(3, 0.3f).effect(new MobEffectInstance(MobEffects.HUNGER, 600, 0), GearBalance.RAW_RISK)
			.effect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0), GearBalance.RAW_RISK / 2));
	public static final Item ORC_STEAK = dish("orc_steak", 0, food(9, 0.8f));
	public static final Item ORC_SKEWER = dish("orc_skewer", 0, food(6, 0.6f).fast().effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, GearBalance.DISH_TIME, 0), 1));
	public static final Item ORC_STEW = dish("orc_stew", 0, food(12, 0.8f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, GearBalance.DISH_TIME, 0), 1));
	public static final Item ORC_KATSU = dish("orc_katsu", 0, food(11, 0.8f).effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, GearBalance.DISH_TIME, 0), 1));
	public static final Item ORC_BURGER = dish("orc_burger", 0, food(14, 0.9f).effect(new MobEffectInstance(MobEffects.DIG_SPEED, GearBalance.DISH_TIME, 0), 1));
	public static final Item RABBIT_SOUP = dish("rabbit_soup", GearBalance.SOUP_MANA, food(9, 0.7f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0), 1));
	public static final Item ORC_CURRY = dish("orc_curry", 0, food(14, 0.9f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, GearBalance.FEAST_TIME, 0), 1)
			.effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, GearBalance.DISH_TIME, 0), 1));
	public static final Item CAVE_SOUP = dish("cave_soup", 0, food(8, 0.7f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.ABSORPTION, GearBalance.FEAST_TIME, 1), 1));
	public static final Item HERO_FEAST = dish("hero_feast", 0, food(20, 0.9f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.HEALTH_BOOST, GearBalance.FEAST_TIME, 1), 1)
			.effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, GearBalance.FEAST_TIME, 0), 1).effect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1));

	// Ramuan
	public static final Item POTION_BLOOD = drink("potion_blood", p -> {
		p.heal(GearBalance.BLOOD_HEAL);
		effect(p, MobEffects.REGENERATION, 100, 0);
	});
	public static final Item POTION_MANA = drink("potion_mana", p -> Vitals.of(p).gainMana(GearBalance.MANA_GAIN));
	public static final Item POTION_STONE = drink("potion_stone", p -> {
		effect(p, MobEffects.DAMAGE_RESISTANCE, GearBalance.STONE_TIME, 1);
		effect(p, MobEffects.MOVEMENT_SLOWDOWN, GearBalance.STONE_TIME, 0);
	});
	public static final Item POTION_RAGE = drink("potion_rage", p -> {
		effect(p, MobEffects.DAMAGE_BOOST, GearBalance.RAGE_TIME, 1);
		effect(p, MobEffects.DIG_SPEED, GearBalance.RAGE_TIME, 1);
	});
	public static final Item POTION_SHADOW = drink("potion_shadow", p -> {
		effect(p, MobEffects.INVISIBILITY, GearBalance.SHADOW_TIME, 0);
		effect(p, MobEffects.MOVEMENT_SPEED, GearBalance.SHADOW_TIME, 1);
	});

	private Gear() {}

	private static Item.Properties rarity(Rarity rarity) {
		return new Item.Properties().rarity(rarity);
	}

	private static <T extends Item> T add(String id, T item) {
		ALL.add(item);
		return Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), item);
	}

	private static StaffItem staff(String id, Element element, int mana, StaffItem.Spell spell) {
		StaffItem staff = add(id, new StaffItem(mana, spell, rarity(Rarity.RARE).stacksTo(1)));
		Wands.add(staff, Wands.Tier.RARE, element);
		return staff;
	}

	/** Tiga tingkat tiap elemen; empat tongkat di atas mengisi tingkat langka elemennya. */
	private static List<Item> wands() {
		List<Item> made = new ArrayList<>();
		for (Wands.Tier tier : Wands.Tier.values()) {
			for (Element element : Formula.ELEMENTS) {
				if (tier != Wands.Tier.RARE || STAVES.stream().noneMatch(s -> Wands.of(new ItemStack(s)).element() == element)) {
					Item.Properties properties = rarity(tier == Wands.Tier.LEGEND ? Rarity.EPIC : tier == Wands.Tier.RARE ? Rarity.RARE : Rarity.UNCOMMON).stacksTo(1);
					made.add(add("wand_" + Formula.id(element) + "_" + tier.id(), new WandItem(tier, element, tier == Wands.Tier.LEGEND ? properties.fireResistant() : properties)));
				}
			}
		}
		return List.copyOf(made);
	}

	private static Item drink(String id, Consumer<ServerPlayer> effect) {
		Item item = add(id, new DrinkItem(effect, rarity(Rarity.COMMON).stacksTo(16)));
		DRINKS.add(item);
		return item;
	}

	private static FoodProperties.Builder food(int hunger, float saturation) {
		return new FoodProperties.Builder().nutrition(hunger).saturationModifier(saturation);
	}

	private static Item dish(String id, float mana, FoodProperties.Builder food) {
		return add(id, new DishItem(mana, rarity(Rarity.COMMON).food(food.build())));
	}

	private static void effect(ServerPlayer player, Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int level) {
		player.addEffect(new MobEffectInstance(effect, ticks, level));
	}

	/** defense: angka helm, dada, celana, sepatu; daftar yang lebih pendek membuat bagian yang disebut saja. */
	private static List<GearArmorItem> armor(String set, int durability, int[] defense, float toughness, float knockback, int enchant, Supplier<Item> repair, Rarity rarity) {
		ArmorItem.Type[] types = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
		Map<ArmorItem.Type, Integer> points = new EnumMap<>(ArmorItem.Type.class);
		for (int i = 0; i < defense.length; i++) {
			points.put(types[i], defense[i]);
		}
		// Tanpa lapisan tekstur bawaan: seluruh gambarnya dari model 3D
		Holder<ArmorMaterial> material = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, Mineadd.id(set),
				new ArmorMaterial(points, enchant, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(repair.get()), List.of(), toughness, knockback));
		List<GearArmorItem> pieces = new ArrayList<>();
		for (ArmorItem.Type type : points.keySet()) {
			Item.Properties properties = rarity(rarity).durability(type.getDurability(durability));
			pieces.add(add(set + "_" + type.getName(), new GearArmorItem(set, material, type, set.equals("ember") ? properties.fireResistant() : properties)));
		}
		return List.copyOf(pieces);
	}

	/** Baris penjelasan dari berkas bahasa: item.mineadd.nama.tip. */
	static void tip(Item item, List<Component> lines, Object... values) {
		lines.add(Component.translatable(item.getDescriptionId() + ".tip").withStyle(ChatFormatting.LIGHT_PURPLE));
		if (values.length > 0) {
			lines.add(Component.translatable("mineadd.staff.cost", values).withStyle(ChatFormatting.GRAY));
		}
	}

	public static List<Item> all() {
		return List.copyOf(ALL);
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mineadd.id("gear"), FabricItemGroup.builder()
				.title(Component.translatable("itemGroup.mineadd.gear")).icon(() -> new ItemStack(UMBRA_SCYTHE))
				.displayItems((params, out) -> ALL.forEach(out::accept)).build());

		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> CrystalBowItem.shatter(entity, source));
		ServerLivingEntityEvents.AFTER_DEATH.register(CrystalBowItem::shatter); // AFTER_DAMAGE tidak dipanggil saat sasarannya mati

		// Bonus set lengkap
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				server.getPlayerList().getPlayers().forEach(Gear::setBonus);
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer && source.is(DamageTypeTags.IS_FIRE) && GearArmorItem.wears(entity, "ember")));
		ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((level, killer, killed) -> {
			if (killer instanceof ServerPlayer player && GearArmorItem.wears(player, "umbra")) {
				player.heal(GearBalance.UMBRA_KILL_HEAL);
				Fx.burst(level, player.position().add(0, 1, 0), ModParticles.WISP, 6, 0.4, 0.03);
			}
		});
	}

	private static void setBonus(LivingEntity user) {
		if (user instanceof ServerPlayer player && GearArmorItem.wears(player, "azure")) {
			Vitals.of(player).gainMana(GearBalance.AZURE_MANA);
		} else if (GearArmorItem.wears(user, "umbra")) {
			user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false, true));
		} else if (GearArmorItem.wears(user, "grave") && user.getHealth() <= user.getMaxHealth() * GearBalance.GRAVE_STAND) {
			user.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, true, false, true));
		} else if (user.getItemBySlot(EquipmentSlot.HEAD).is(MINER_HELMET)) {
			// Di bawah 10 detik penglihatan malam berkedip, jadi selalu diperpanjang sebelum itu
			user.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
		}
	}
}
