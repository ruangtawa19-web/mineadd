package com.mineadd.furnace;

import com.mineadd.Mineadd;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.registry.Discovered;
import com.mineadd.registry.Ids;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Tungku Lanjutan, Pompa Angin, batangan paduan, dan esensi. Gambar, model, dan resepnya dibuat java/models/tungku.py. */
public final class Furnaces {
	public static final DataComponentType<Alloy> ALLOY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mineadd.id("paduan"),
			DataComponentType.<Alloy>builder().persistent(Alloy.CODEC).networkSynchronized(Alloy.STREAM_CODEC).build());

	public static final Block FURNACE = block("tungku_lanjutan", FurnaceBlock::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(3.5f, 6).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE).noOcclusion()
			.lightLevel(s -> s.getValue(FurnaceBlock.LIT) ? 14 : 0));
	public static final Block PUMP = block("pompa_angin", PumpBlock::new, p -> p.mapColor(MapColor.WOOD).strength(2, 3).sound(BlockSoundSets.WOOD).noOcclusion());
	public static final BlockEntityType<FurnaceBlockEntity> FURNACE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mineadd.id("tungku_lanjutan"),
			FabricBlockEntityTypeBuilder.create(FurnaceBlockEntity::new, FURNACE).build());
	public static final MenuType<FurnaceMenu> MENU = Registry.register(BuiltInRegistries.MENU, Mineadd.id("tungku_lanjutan"), new MenuType<>(FurnaceMenu::new, FeatureFlags.VANILLA_SET));

	/** Satu item untuk semua paduan; yang mana disimpan di komponennya. */
	public static final Item BAR = Registry.register(BuiltInRegistries.ITEM, Mineadd.id("batangan_paduan"), new Item(Ids.item("batangan_paduan")) {
		@Override
		public Component getName(ItemStack stack) {
			Alloy alloy = stack.get(ALLOY);
			return alloy == null ? super.getName(stack) : alloy.name();
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			Alloy alloy = stack.get(ALLOY);
			if (alloy != null) {
				alloy.lines().forEach(lines);
			}
		}
	});
	public static final Map<Atom, Item> ESSENCES = new EnumMap<>(Atom.class);

	static {
		for (Atom atom : Atom.ELEMENTS) {
			String id = "esensi_" + atom.word;
			ESSENCES.put(atom, Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), new Item(Ids.item(id)) {
				@Override
				public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
					tip("item.mineadd.esensi.tip", lines);
				}
			}));
		}
	}

	private Furnaces() {}

	private static void tip(String key, Consumer<Component> lines) {
		lines.accept(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	private static Block block(String id, Function<BlockBehaviour.Properties, Block> make, Consumer<BlockBehaviour.Properties> setup) {
		BlockBehaviour.Properties properties = Ids.block(id);
		setup.accept(properties);
		Block block = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id(id), make.apply(properties));
		Registry.register(BuiltInRegistries.ITEM, Mineadd.id(id), new BlockItem(block, Ids.blockItem(id)) {
			@Override
			public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
				tip("block.mineadd." + id + ".tip", lines);
			}
		});
		return block;
	}

	public static ItemStack bar(Alloy alloy, int count) {
		ItemStack stack = new ItemStack(BAR, count);
		stack.set(ALLOY, alloy);
		return stack;
	}

	/** @return null kalau bukan esensi */
	public static Atom essence(ItemStack stack) {
		return ESSENCES.entrySet().stream().filter(e -> stack.is(e.getValue())).map(Map.Entry::getKey).findFirst().orElse(null);
	}

	public static void register() {
		Heat.register();
		Discovered.register();
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Mineadd.id("gear"))).register(tab -> {
			tab.accept(FURNACE);
			tab.accept(PUMP);
			ESSENCES.values().forEach(tab::accept);
			for (Base base : Base.values()) { // paduan lain lewat tungkunya, atau /give dengan komponennya
				tab.accept(bar(new Alloy(List.of(base), null), 1));
			}
		});
	}
}
