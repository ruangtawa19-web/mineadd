package com.mineadd.rune;

import com.mineadd.Mineadd;
import com.mineadd.furnace.Alloy;
import com.mineadd.furnace.Base;
import com.mineadd.furnace.Furnaces;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.registry.Ids;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;

/** Meja Rune, rune, dan delapan serbuk mineral. Gambar, model, dan resepnya dibuat java/models/rune.py. */
public final class Runes {
	/** Jenis temuannya di {@link com.mineadd.registry.Discovered}. */
	public static final String KIND = "rune";
	/** Rune yang dibawa item rune. */
	public static final DataComponentType<Carved> CARVED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mineadd.id("rune"),
			DataComponentType.<Carved>builder().persistent(Carved.CODEC).networkSynchronized(Carved.STREAM_CODEC).build());
	/** Rune yang terpasang di senjata, zirah, atau alat. */
	public static final DataComponentType<List<Carved>> SET = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mineadd.id("runes"),
			DataComponentType.<List<Carved>>builder().persistent(Carved.CODEC.listOf()).networkSynchronized(Carved.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

	public static final Block TABLE = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id("meja_rune"),
			new RuneTableBlock(Ids.block("meja_rune").mapColor(MapColor.COLOR_PURPLE).strength(3, 6).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE).noOcclusion().lightLevel(s -> 7)));
	public static final BlockEntityType<RuneTableBlockEntity> TABLE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mineadd.id("meja_rune"),
			FabricBlockEntityTypeBuilder.create(RuneTableBlockEntity::new, TABLE).build());
	public static final MenuType<RuneMenu> MENU = Registry.register(BuiltInRegistries.MENU, Mineadd.id("meja_rune"), new MenuType<>(RuneMenu::new, FeatureFlags.VANILLA_SET));
	public static final Item TABLE_ITEM = Registry.register(BuiltInRegistries.ITEM, Mineadd.id("meja_rune"), new BlockItem(TABLE, Ids.blockItem("meja_rune")) {
		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			lines.accept(Component.translatable("block.mineadd.meja_rune.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
		}
	});
	/** Satu item untuk semua rune; yang mana disimpan di komponennya. */
	public static final Item RUNE = Registry.register(BuiltInRegistries.ITEM, Mineadd.id("rune"), new Item(Ids.item("rune").stacksTo(16)) {
		@Override
		public Component getName(ItemStack stack) {
			Carved carved = stack.get(CARVED);
			return carved == null ? super.getName(stack) : carved.rune().name();
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			Carved carved = stack.get(CARVED);
			if (carved != null) {
				carved.lines().forEach(lines);
			}
		}
	});
	public static final Map<Base, Item> POWDERS = new EnumMap<>(Base.class);

	static {
		for (Base base : Base.values()) {
			String id = "serbuk_" + base.id();
			POWDERS.put(base, Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), new Item(Ids.item(id)) {
				@Override
				public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
					lines.accept(Component.translatable("item.mineadd.serbuk.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
				}
			}));
		}
	}

	private Runes() {}

	public static ItemStack item(Carved carved, int count) {
		ItemStack stack = new ItemStack(RUNE, count);
		stack.set(CARVED, carved);
		return stack;
	}

	/** @return null kalau bukan serbuk */
	static Base powder(ItemStack stack) {
		return POWDERS.entrySet().stream().filter(e -> stack.is(e.getValue())).map(Map.Entry::getKey).findFirst().orElse(null);
	}

	/** Rune yang terpasang di benda ini. */
	public static List<Carved> of(ItemStack stack) {
		return stack.getOrDefault(SET, List.of());
	}

	/** Kenapa rune ini tidak bisa dipasang di benda ini, sebagai akhiran nama barisnya di berkas bahasa. @return null kalau bisa */
	static String refuses(ItemStack gear, Carved carved) {
		return Place.of(gear) == null ? "no_slot" : of(gear).stream().anyMatch(c -> c.rune().equals(carved.rune())) ? "twice" : of(gear).size() >= Place.slots(gear) ? "full" : null;
	}

	/** @return false kalau tidak bisa; bendanya tidak berubah */
	public static boolean attach(ItemStack gear, Carved carved) {
		if (refuses(gear, carved) != null) {
			return false;
		}
		List<Carved> all = new ArrayList<>(of(gear));
		all.add(carved);
		gear.set(SET, List.copyOf(all));
		return true;
	}

	/** @return rune yang dilepas, null kalau tidak ada di urutan itu */
	static Carved detach(ItemStack gear, int index) {
		List<Carved> all = new ArrayList<>(of(gear));
		if (index < 0 || index >= all.size()) {
			return null;
		}
		Carved gone = all.remove(index);
		if (all.isEmpty()) {
			gear.remove(SET);
		} else {
			gear.set(SET, List.copyOf(all));
		}
		return gone;
	}

	/** Baris slot rune untuk tooltip senjata, zirah, dan alat. */
	public static void describe(ItemStack stack, List<Component> lines) {
		int slots = Place.slots(stack);
		if (slots == 0) {
			return;
		}
		List<Carved> runes = of(stack);
		lines.add(Component.translatable("mineadd.rune.slots", runes.size(), slots).withStyle(ChatFormatting.GRAY));
		for (Carved carved : runes) {
			lines.add(Component.literal(" ").append(carved.rune().name()).append(" " + "I".repeat(carved.strength())).withColor(0xFF000000 | carved.rune().glyph()));
			carved.effects(Place.of(stack)).forEach(line -> lines.add(Component.literal("  ").append(line).withStyle(ChatFormatting.BLUE)));
		}
	}

	public static void register() {
		RuneRules.register();
		RuneEffects.register();
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Mineadd.id("gear"))).register(tab -> {
			tab.accept(TABLE);
			POWDERS.values().forEach(tab::accept);
			for (Atom atom : Atom.ELEMENTS) { // rune lain lewat mejanya, atau /give dengan komponennya
				tab.accept(item(new Carved(new Rune(List.of(atom), List.of(), null), 3), 1));
			}
		});
	}

	/** Kekuatan rune dari lempengnya; 0 kalau bukan paduan. */
	static int strength(ItemStack plate) {
		Alloy alloy = plate.get(Furnaces.ALLOY);
		return alloy == null ? 0 : alloy.tier();
	}
}
