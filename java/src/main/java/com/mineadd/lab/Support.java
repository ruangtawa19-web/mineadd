package com.mineadd.lab;

import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.craft.CraftContent;
import com.mineadd.magic.craft.Formula;
import com.mineadd.registry.ModParticles.Element;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** Benda yang diterima slot pendukung, dan angkanya. Semua angka tebakan awal. */
public final class Support {
	/** Tambahan kestabilan: unsurnya sama dengan resepnya, atau berbeda. */
	public static final int TOOL = 10, RUNE = 15, RUNE_OTHER = 5, CATALYST = 15, CATALYST_OTHER = 5, SPELL = 10, SPELL_OTHER = 3, MOST = TOOL + RUNE + CATALYST + SPELL;

	public record Enchant(ResourceKey<Enchantment> key, int level) {}

	/** Bahan bakar: berapa tick, dan sepanas apa. */
	public record Fuel(int ticks, int heat) {}

	/** Energi meja racik dari satu benda. */
	private static final Map<Item, Integer> ENERGY = Map.of(Items.GLOWSTONE_DUST, 4, Items.LAPIS_LAZULI, 2, Items.AMETHYST_SHARD, 8, Gear.ARCANE_INGOT, 20, Gear.SOUL_FLAME, 30, Gear.CRYSTAL_HEART, 60);
	private static final Map<Item, Enchant> MODIFIERS = Map.of(Gear.EMBER_CORE, new Enchant(Enchantments.FIRE_ASPECT, 1), Gear.CRYSTAL_HEART, new Enchant(Enchantments.UNBREAKING, 3),
			Gear.VENOM_FANG, new Enchant(Enchantments.SHARPNESS, 2), Gear.UMBRA_ESSENCE, new Enchant(Enchantments.LOOTING, 2), Gear.AZURE_SHARD, new Enchant(Enchantments.KNOCKBACK, 1));
	/** Tekanan yang diserap satu benda. */
	private static final Map<Item, Integer> COOLING = Map.of(Items.SNOWBALL, 5, Items.SNOW_BLOCK, 20, Items.ICE, 25, Items.WATER_BUCKET, 35, Items.PACKED_ICE, 45, Items.BLUE_ICE, 80, Gear.AZURE_SHARD, 40);
	/** Polusi yang disaring satu benda. */
	private static final Map<Item, Integer> FILTERS = Map.of(Items.CHARCOAL, 25, Items.GRAVEL, 10, Items.SPONGE, 80);
	private static final Map<Item, Fuel> HOT = Map.of(Items.LAVA_BUCKET, new Fuel(8000, 1900), Items.BLAZE_ROD, new Fuel(1200, 2000), Items.AMETHYST_SHARD, new Fuel(400, 2200), Gear.SOUL_FLAME, new Fuel(1600, 2400));
	private static final int COAL_HEAT = 1600, WOOD_HEAT = 1200;
	private static final Map<Element, TagKey<Item>> TAGS = new LinkedHashMap<>();

	static {
		for (Element element : Element.values()) {
			if (element != Element.STEEL) {
				TAGS.put(element, TagKey.create(Registries.ITEM, Mineadd.id("racik/" + element.name().toLowerCase(java.util.Locale.ROOT))));
			}
		}
	}

	private Support() {}

	public static int energy(ItemStack stack) {
		return ENERGY.getOrDefault(stack.getItem(), 0);
	}

	public static Enchant modifier(ItemStack stack) {
		return MODIFIERS.get(stack.getItem());
	}

	public static int cooling(ItemStack stack) {
		return COOLING.getOrDefault(stack.getItem(), 0);
	}

	public static int filter(ItemStack stack) {
		return FILTERS.getOrDefault(stack.getItem(), 0);
	}

	/** Unsur katalis: tag bahan yang sama dengan Meja Racik Sihir. null kalau bukan bahan berunsur. */
	public static Element catalyst(ItemStack stack) {
		return TAGS.entrySet().stream().filter(e -> stack.is(e.getValue())).map(Map.Entry::getKey).findFirst().orElse(null);
	}

	public static Element rune(ItemStack stack) {
		return stack.getItem() instanceof Lab.Rune rune ? rune.element : null;
	}

	public static Element spell(ItemStack stack) {
		Formula formula = stack.get(CraftContent.FORMULA);
		return formula == null ? null : formula.element();
	}

	/** null kalau bukan bahan bakar. */
	public static Fuel fuel(ItemStack stack) {
		Fuel hot = HOT.get(stack.getItem());
		int ticks = hot == null ? AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(), 0) : 0;
		return hot != null ? hot : ticks == 0 ? null : new Fuel(Math.min(ticks, 30000), ticks >= 1600 ? COAL_HEAT : WOOD_HEAT);
	}

	/** Bonus kestabilan dari keempat slot pendukung untuk resep berunsur element. */
	static int bonus(Element element, ItemStack spell, ItemStack rune, ItemStack catalyst, ItemStack tool) {
		return score(spell(spell), element, SPELL, SPELL_OTHER) + score(rune(rune), element, RUNE, RUNE_OTHER) + score(catalyst(catalyst), element, CATALYST, CATALYST_OTHER) + (tool.isEmpty() ? 0 : TOOL);
	}

	private static int score(Element has, Element wants, int same, int other) {
		return has == null ? 0 : has == wants ? same : other;
	}
}
