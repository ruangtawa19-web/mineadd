package com.mineadd.registry;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/** Lama bakar tiap bahan bakar, dalam tick. Angkanya ada di data server, jadi dihitung sekali saat server siap atau data dimuat ulang. */
public final class Fuels {
	/** Pemain di server orang lain tidak punya angkanya; cukup tahu bahwa bendanya bisa dibakar. */
	private static final int UNKNOWN = 300;
	private static volatile Map<Item, Integer> ticks = Map.of();

	private Fuels() {}

	public static int ticks(ItemStack stack) {
		return stack.has(DataComponents.COOKING_FUEL) ? ticks.getOrDefault(stack.getItem(), UNKNOWN) : 0;
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(Fuels::read);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> read(server));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ticks = Map.of());
	}

	private static void read(MinecraftServer server) {
		LootContext context = new LootContext.Builder(new LootParams.Builder(server.overworld()).create(LootContextParamSets.EMPTY)).create(java.util.Optional.empty());
		Map<Item, Integer> all = new HashMap<>();
		for (Item item : BuiltInRegistries.ITEM) {
			int time = ResolvableInt.getFromItem(new ItemStack(item), DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
			if (time > 0) {
				all.put(item, time);
			}
		}
		ticks = all;
	}
}
