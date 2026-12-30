package com.mineadd.cooking;

import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Level stasiun masak, 1 sampai MAX. Tiap level menambah satu manfaat; semua angkanya ada di sini. */
public final class Upgrade {
	public static final int MAX = 10;
	/** Level mulai terlihat di bloknya: hiasan emas, lalu kristal. */
	static final int GILDED = 5, CRYSTAL = MAX;
	/** Level yang ikut terbawa di itemnya saat bloknya dibongkar. */
	public static final DataComponentType<Integer> COMPONENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mineadd.id("station_level"),
			DataComponentType.<Integer>builder().persistent(Codec.intRange(1, MAX)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
	/** Biaya naik ke level 2, 3, dan seterusnya. Makin tinggi makin butuh logam langka. */
	private static final List<Supplier<List<ItemStack>>> COSTS = List.of(
			() -> cost(Items.COPPER_INGOT, 12, Items.IRON_INGOT, 4),
			() -> cost(Items.IRON_INGOT, 8, Items.REDSTONE, 12),
			() -> cost(Items.GOLD_INGOT, 6, Gear.EMBER_CORE, 1),
			() -> cost(Items.GOLD_INGOT, 8, metal("glacium_ingot"), 2),
			() -> cost(Gear.AZURE_SHARD, 8, metal("solarite_ingot"), 2),
			() -> cost(Items.LAPIS_LAZULI, 16, metal("viridium_ingot"), 2),
			() -> cost(Items.DIAMOND, 4, Gear.EMBER_CORE, 4),
			() -> cost(Items.DIAMOND, 4, Gear.AZURE_SHARD, 16, Gear.ARCANE_INGOT, 1),
			() -> cost(Items.DIAMOND, 8, Gear.ARCANE_INGOT, 2, metal("mythril_ingot"), 1));

	private Upgrade() {}

	private static Item metal(String id) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(Mineadd.ID, id)).orElseThrow();
	}

	private static List<ItemStack> cost(Object... pairs) {
		List<ItemStack> all = new java.util.ArrayList<>();
		for (int i = 0; i < pairs.length; i += 2) {
			all.add(new ItemStack((Item) pairs[i], (int) pairs[i + 1]));
		}
		return List.copyOf(all);
	}

	/** Biaya untuk naik KE level ini (2 sampai MAX). */
	public static List<ItemStack> cost(int level) {
		return COSTS.get(level - 2).get();
	}

	/** Porsi sekali masak. */
	public static int batch(int level) {
		return level >= 10 ? 16 : level >= 9 ? 12 : level >= 5 ? 8 : level >= 2 ? 6 : 4;
	}

	/** Goyangan api terjauh. Tetap lebih lebar dari zonanya di semua level, supaya menjaga api selalu ada gunanya. */
	static int gust(int level) {
		return level >= 3 ? 95 : 110;
	}

	/** Lebar Perfect Zone ke kiri dan kanan. */
	public static int zone(int level) {
		return CookingStationBlockEntity.ZONE + (level >= 6 ? 10 : 0);
	}

	/** Lama memasak sesudah dipercepat. */
	public static int time(int level, int time) {
		return time * 100 / (level >= 8 ? 200 : level >= 4 ? 140 : 100);
	}

	static boolean neverBurns(int level) {
		return level >= 7;
	}

	/** Lama efek masakan Lezat dan Sempurna. Masakan Biasa tidak berubah, supaya tetap menumpuk dengan masakan dari panci. */
	static float stretch(int level) {
		return level >= 9 ? 1.25f : 1;
	}

	static int look(int level) {
		return level >= CRYSTAL ? 2 : level >= GILDED ? 1 : 0;
	}

	public static Component benefit(int level) {
		return Component.translatable("mineadd.station.level." + level);
	}

	public static int count(Player player, Item item) {
		return player.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	public static boolean canPay(Player player, int level) {
		return player.hasInfiniteMaterials() || cost(level).stream().allMatch(c -> count(player, c.getItem()) >= c.getCount());
	}

	/** Mengambil semua biayanya, atau tidak sama sekali. */
	static boolean pay(Player player, int level) {
		if (!canPay(player, level)) {
			return false;
		}
		if (!player.hasInfiniteMaterials()) {
			Inventory bag = player.getInventory();
			for (ItemStack part : cost(level)) {
				int left = part.getCount();
				for (ItemStack stack : bag.getNonEquipmentItems()) {
					if (left > 0 && stack.is(part.getItem())) {
						int taken = Math.min(left, stack.getCount());
						stack.shrink(taken);
						left -= taken;
					}
				}
			}
			bag.setChanged();
		}
		return true;
	}
}
