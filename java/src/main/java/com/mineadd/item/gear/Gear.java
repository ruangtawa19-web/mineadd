package com.mineadd.item.gear;

import java.util.Optional;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.BlockTags;
import com.mineadd.registry.Ids;
import net.minecraft.world.item.component.TooltipDisplay;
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
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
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
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;

/** Semua bahan, senjata, tongkat, zirah, masakan, dan ramuan baru. Gambar, model, resep, dan drop-nya dibuat java/models/item.py. */
public final class Gear {
	/** Urutan daftar = urutan di tab kreatif. */
	private static final List<Item> ALL = new ArrayList<>();
	static final List<Item> DRINKS = new ArrayList<>();

	// Bahan, satu per kelompok lantai
	public static final Item AZURE_SHARD = add("azure_shard", new Item(rarity("azure_shard", Rarity.COMMON)));
	public static final Item VENOM_FANG = add("venom_fang", new Item(rarity("venom_fang", Rarity.COMMON)));
	public static final Item CRYSTAL_HEART = add("crystal_heart", new Item(rarity("crystal_heart", Rarity.RARE)));
	public static final Item EMBER_CORE = add("ember_core", new Item(rarity("ember_core", Rarity.UNCOMMON).fireResistant()));
	public static final Item UMBRA_ESSENCE = add("umbra_essence", new Item(rarity("umbra_essence", Rarity.UNCOMMON)));
	public static final Item WARDEN_BONE = add("warden_bone", new Item(rarity("warden_bone", Rarity.EPIC)));
	public static final Item ARCANE_INGOT = add("arcane_ingot", new Item(rarity("arcane_ingot", Rarity.UNCOMMON)));

	// Bahan khas, satu per mob spesial
	public static final Item GLOW_HORN = add("glow_horn", new Item(rarity("glow_horn", Rarity.UNCOMMON)));
	public static final Item ANT_CARAPACE = add("ant_carapace", new Item(rarity("ant_carapace", Rarity.UNCOMMON)));
	public static final Item SLAG_PLATE = add("slag_plate", new Item(rarity("slag_plate", Rarity.UNCOMMON).fireResistant()));
	public static final Item HOUND_FANG = add("hound_fang", new Item(rarity("hound_fang", Rarity.UNCOMMON).fireResistant()));
	public static final Item GRAVE_IRON = add("grave_iron", new Item(rarity("grave_iron", Rarity.UNCOMMON)));
	public static final Item SHADE_CLAW = add("shade_claw", new Item(rarity("shade_claw", Rarity.UNCOMMON)));
	public static final Item SOUL_FLAME = add("soul_flame", new Item(rarity("soul_flame", Rarity.UNCOMMON)));
	public static final Item GARGOYLE_CORE = add("gargoyle_core", new Item(rarity("gargoyle_core", Rarity.RARE)));

	// Senjata
	public static final Item AZURE_DAGGER = add("azure_dagger", new WeaponItem(700, AZURE_SHARD, GearBalance.DAGGER_DAMAGE, GearBalance.DAGGER_SPEED, 0,
			GearBalance.BACKSTAB, Element.WIND, WeaponItem::dagger, rarity("azure_dagger", Rarity.UNCOMMON)));
	public static final Item THORN_SPEAR = add("thorn_spear", new WeaponItem(900, VENOM_FANG, GearBalance.SPEAR_DAMAGE, GearBalance.SPEAR_SPEED, GearBalance.SPEAR_REACH,
			0, Element.WIND, WeaponItem::spear, rarity("thorn_spear", Rarity.UNCOMMON)));
	public static final Item EMBER_GREATSWORD = add("ember_greatsword", new WeaponItem(1400, EMBER_CORE, GearBalance.GREATSWORD_DAMAGE, GearBalance.GREATSWORD_SPEED,
			GearBalance.GREATSWORD_REACH, 0, Element.RAGE, WeaponItem::greatsword, rarity("ember_greatsword", Rarity.RARE).fireResistant()));
	public static final Item UMBRA_SCYTHE = add("umbra_scythe", new WeaponItem(1400, UMBRA_ESSENCE, GearBalance.SCYTHE_DAMAGE, GearBalance.SCYTHE_SPEED,
			GearBalance.SCYTHE_REACH, 0, Element.SHADOW, WeaponItem::scythe, rarity("umbra_scythe", Rarity.RARE)));
	public static final Item WARDEN_HAMMER = add("warden_hammer", new HammerItem(2000, WARDEN_BONE, rarity("warden_hammer", Rarity.EPIC)));
	public static final Item CRYSTAL_BOW = add("crystal_bow", new CrystalBowItem(rarity("crystal_bow", Rarity.RARE).durability(800).enchantable(1).repairable(CRYSTAL_HEART)));

	// Senjata yang dipakai mob
	public static final Item GOBLIN_KNIFE = add("goblin_knife", new WeaponItem(300, Items.IRON_INGOT, GearBalance.KNIFE_DAMAGE, GearBalance.KNIFE_SPEED, 0,
			GearBalance.KNIFE_BACKSTAB, Element.WIND, WeaponItem::dagger, rarity("goblin_knife", Rarity.COMMON)));
	public static final Item MINER_PICK = add("miner_pick", new Item(GearTier.pickaxe(rarity("miner_pick", Rarity.COMMON), 500, Items.IRON_INGOT, 16, BlockTags.INCORRECT_FOR_IRON_TOOL, 4).attributes(GearTier.attributes(GearBalance.PICK_DAMAGE, GearBalance.PICK_SPEED, 0))) {
		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			tip(this, lines);
		}
	});
	public static final Item CINDER_SPEAR = add("cinder_spear", new WeaponItem(600, HOUND_FANG, GearBalance.CINDER_DAMAGE, GearBalance.CINDER_SPEED,
			GearBalance.CINDER_REACH, 0, Element.FIRE, WeaponItem::cinder, rarity("cinder_spear", Rarity.UNCOMMON).fireResistant()));
	public static final Item ORC_CLEAVER = add("orc_cleaver", new WeaponItem(600, Items.IRON_INGOT, GearBalance.CLEAVER_DAMAGE, GearBalance.CLEAVER_SPEED, 0,
			0, Element.RAGE, WeaponItem::cleaver, rarity("orc_cleaver", Rarity.UNCOMMON)));
	public static final Item GRAVE_BLADE = add("grave_blade", new WeaponItem(900, GRAVE_IRON, GearBalance.GRAVE_DAMAGE, GearBalance.GRAVE_SPEED, 0,
			0, Element.SHADOW, WeaponItem::grave, rarity("grave_blade", Rarity.RARE)));
	public static final Item GRAVE_SHIELD = add("grave_shield", new ShieldItem(shield(rarity("grave_shield", Rarity.RARE).durability(700).repairable(GRAVE_IRON))));

	// Tongkat
	public static final StaffItem STAFF_FROST = staff("staff_frost", Element.FROST, GearBalance.FROST_MANA, StaffItem::frost);
	public static final StaffItem STAFF_EMBER = staff("staff_ember", Element.FIRE, GearBalance.EMBER_MANA, StaffItem::ember);
	public static final StaffItem STAFF_STORM = staff("staff_storm", Element.STORM, GearBalance.STORM_MANA, StaffItem::storm);
	public static final StaffItem STAFF_UMBRA = staff("staff_umbra", Element.SHADOW, GearBalance.UMBRA_MANA, StaffItem::umbra);
	private static final List<StaffItem> STAVES = List.of(STAFF_FROST, STAFF_EMBER, STAFF_STORM, STAFF_UMBRA);
	/** wand_<elemen>_<tingkat>, dari yang biasa sampai legenda. */
	public static final List<Item> WANDS = wands();

	// Zirah: helm, dada, celana, sepatu
	public static final List<GearArmorItem> AZURE_SET = armor("azure", 22, new int[] {2, 5, 4, 2}, 0, 0, 20, AZURE_SHARD, Rarity.UNCOMMON);
	public static final List<GearArmorItem> EMBER_SET = armor("ember", 34, new int[] {3, 8, 6, 3}, 2, 0.08f, 12, EMBER_CORE, Rarity.RARE);
	public static final List<GearArmorItem> UMBRA_SET = armor("umbra", 28, new int[] {3, 6, 5, 3}, 1, 0, 16, UMBRA_ESSENCE, Rarity.RARE);

	public static final List<GearArmorItem> GRAVE_SET = armor("grave", 30, new int[] {3, 7, 6, 3}, 2, 0.1f, 14, GRAVE_IRON, Rarity.RARE);
	public static final Item MINER_HELMET = armor("miner", 14, new int[] {2}, 0, 0, 10, Items.COPPER_INGOT, Rarity.UNCOMMON).getFirst();

	// Masakan
	public static final Item ORC_MEAT = dish("orc_meat", 0, food(3, 0.3f).effect(new MobEffectInstance(MobEffects.HUNGER, 600, 0), GearBalance.RAW_RISK)
			.effect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0), GearBalance.RAW_RISK / 2));
	public static final Item ORC_STEAK = dish("orc_steak", 0, food(9, 0.8f));
	public static final Item ORC_SKEWER = dish("orc_skewer", 0, food(6, 0.6f).fast().effect(new MobEffectInstance(MobEffects.SPEED, GearBalance.DISH_TIME, 0), 1));
	public static final Item ORC_STEW = dish("orc_stew", 0, food(12, 0.8f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.RESISTANCE, GearBalance.DISH_TIME, 0), 1));
	public static final Item ORC_KATSU = dish("orc_katsu", 0, food(11, 0.8f).effect(new MobEffectInstance(MobEffects.STRENGTH, GearBalance.DISH_TIME, 0), 1));
	public static final Item ORC_BURGER = dish("orc_burger", 0, food(14, 0.9f).effect(new MobEffectInstance(MobEffects.HASTE, GearBalance.DISH_TIME, 0), 1));
	public static final Item RABBIT_SOUP = dish("rabbit_soup", GearBalance.SOUP_MANA, food(9, 0.7f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0), 1));
	public static final Item ORC_CURRY = dish("orc_curry", 0, food(14, 0.9f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, GearBalance.FEAST_TIME, 0), 1)
			.effect(new MobEffectInstance(MobEffects.STRENGTH, GearBalance.DISH_TIME, 0), 1));
	public static final Item CAVE_SOUP = dish("cave_soup", 0, food(8, 0.7f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.ABSORPTION, GearBalance.FEAST_TIME, 1), 1));
	public static final Item HERO_FEAST = dish("hero_feast", 0, food(20, 0.9f).usingConvertsTo(Items.BOWL).effect(new MobEffectInstance(MobEffects.HEALTH_BOOST, GearBalance.FEAST_TIME, 1), 1)
			.effect(new MobEffectInstance(MobEffects.STRENGTH, GearBalance.FEAST_TIME, 0), 1).effect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1));

	// Ramuan
	public static final Item POTION_BLOOD = drink("potion_blood", p -> {
		p.heal(GearBalance.BLOOD_HEAL);
		effect(p, MobEffects.REGENERATION, 100, 0);
	});
	public static final Item POTION_MANA = drink("potion_mana", p -> Vitals.of(p).gainMana(GearBalance.MANA_GAIN));
	public static final Item POTION_STONE = drink("potion_stone", p -> {
		effect(p, MobEffects.RESISTANCE, GearBalance.STONE_TIME, 1);
		effect(p, MobEffects.SLOWNESS, GearBalance.STONE_TIME, 0);
	});
	public static final Item POTION_RAGE = drink("potion_rage", p -> {
		effect(p, MobEffects.STRENGTH, GearBalance.RAGE_TIME, 1);
		effect(p, MobEffects.HASTE, GearBalance.RAGE_TIME, 1);
	});
	public static final Item POTION_SHADOW = drink("potion_shadow", p -> {
		effect(p, MobEffects.INVISIBILITY, GearBalance.SHADOW_TIME, 0);
		effect(p, MobEffects.SPEED, GearBalance.SHADOW_TIME, 1);
	});

	private Gear() {}

	private static Item.Properties rarity(String id, Rarity rarity) {
		return Ids.item(id).rarity(rarity);
	}

	private static <T extends Item> T add(String id, T item) {
		ALL.add(item);
		return Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), item);
	}

	private static StaffItem staff(String id, Element element, int mana, StaffItem.Spell spell) {
		StaffItem staff = add(id, new StaffItem(mana, spell, rarity(id, Rarity.RARE).stacksTo(1)));
		Wands.add(staff, Wands.Tier.RARE, element);
		return staff;
	}

	/** Tiga tingkat tiap elemen; empat tongkat di atas mengisi tingkat langka elemennya. */
	private static List<Item> wands() {
		List<Item> made = new ArrayList<>();
		for (Wands.Tier tier : Wands.Tier.values()) {
			for (Element element : Formula.ELEMENTS) {
				if (tier != Wands.Tier.RARE || STAVES.stream().noneMatch(s -> Wands.of(new ItemStack(s)).element() == element)) {
					String id = "wand_" + Formula.id(element) + "_" + tier.id();
					Item.Properties properties = rarity(id, tier == Wands.Tier.LEGEND ? Rarity.EPIC : tier == Wands.Tier.RARE ? Rarity.RARE : Rarity.UNCOMMON).stacksTo(1);
					made.add(add(id, new WandItem(tier, element, tier == Wands.Tier.LEGEND ? properties.fireResistant() : properties)));
				}
			}
		}
		return List.copyOf(made);
	}

	private static Item drink(String id, Consumer<ServerPlayer> effect) {
		Item item = add(id, new DrinkItem(effect, rarity(id, Rarity.COMMON).stacksTo(16)));
		DRINKS.add(item);
		return item;
	}

	private static Meal food(int hunger, float saturation) {
		return new Meal(hunger, saturation);
	}

	private static Item dish(String id, float mana, Meal food) {
		return add(id, new DishItem(mana, food.on(rarity(id, Rarity.COMMON))));
	}

	private static void effect(ServerPlayer player, Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int level) {
		player.addEffect(new MobEffectInstance(effect, ticks, level));
	}

	/** defense: angka helm, dada, celana, sepatu; daftar yang lebih pendek membuat bagian yang disebut saja. */
	private static List<GearArmorItem> armor(String set, int durability, int[] defense, float toughness, float knockback, int enchant, Item repair, Rarity rarity) {
		ArmorType[] types = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};
		Map<ArmorType, Integer> points = new EnumMap<>(ArmorType.class);
		for (int i = 0; i < defense.length; i++) {
			points.put(types[i], defense[i]);
		}
		// Tanpa lapisan tekstur bawaan: seluruh gambarnya dari model 3D
		ArmorMaterial material = new ArmorMaterial(durability, points, enchant, SoundEvents.ARMOR_EQUIP_NETHERITE, toughness, knockback, ItemTags.NETHERITE_TOOL_MATERIALS,
				ResourceKey.create(EquipmentAssets.ROOT_ID, Mineadd.id(set)));
		List<GearArmorItem> pieces = new ArrayList<>();
		for (ArmorType type : points.keySet()) {
			String id = set + "_" + type.getName();
			// repairable paling akhir: menimpa bahan perbaikan dari material, yang hanya bisa berupa tag
			Item.Properties properties = rarity(id, rarity).humanoidArmor(material, type).repairable(repair);
			pieces.add(add(id, new GearArmorItem(set, set.equals("ember") ? properties.fireResistant() : properties)));
		}
		return List.copyOf(pieces);
	}

	/** Bekal perisai, disalin dari perisai bawaan: 0,25 detik sebelum mulai menahan, 90 derajat ke depan. */
	private static Item.Properties shield(Item.Properties properties) {
		return properties.equippableUnswappable(EquipmentSlot.OFFHAND).delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(0.25f, 1,
				List.of(new BlocksAttacks.DamageReduction(90, Optional.empty(), 0, 1)), new BlocksAttacks.ItemDamageFunction(3, 1, 1),
				Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)), Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK)))
				.component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK);
	}

	/** Baris penjelasan dari berkas bahasa: item.mineadd.nama.tip. */
	static void tip(Item item, Consumer<Component> lines, Object... values) {
		lines.accept(Component.translatable(item.getDescriptionId() + ".tip").withStyle(ChatFormatting.LIGHT_PURPLE));
		if (values.length > 0) {
			lines.accept(Component.translatable("mineadd.staff.cost", values).withStyle(ChatFormatting.GRAY));
		}
	}

	public static List<Item> all() {
		return List.copyOf(ALL);
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Mineadd.id("gear"), FabricCreativeModeTab.builder()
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
		ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((level, killer, killed, source) -> {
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
			user.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, true, false, true));
		} else if (GearArmorItem.wears(user, "grave") && user.getHealth() <= user.getMaxHealth() * GearBalance.GRAVE_STAND) {
			user.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 0, true, false, true));
		} else if (user.getItemBySlot(EquipmentSlot.HEAD).is(MINER_HELMET)) {
			// Di bawah 10 detik penglihatan malam berkedip, jadi selalu diperpanjang sebelum itu
			user.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
		}
	}
}
