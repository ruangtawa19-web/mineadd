package com.mineadd.cooking;

import static com.mineadd.cooking.CookingStationBlockEntity.FUEL;
import static com.mineadd.cooking.CookingStationBlockEntity.GRID;
import static com.mineadd.cooking.CookingStationBlockEntity.OUT;
import static com.mineadd.cooking.CookingStationBlockEntity.SIZE;
import static com.mineadd.cooking.CookingStationBlockEntity.TOOLS;

import com.mineadd.registry.Discovered;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.util.function.Predicate;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CookingStationMenu extends AbstractContainerMenu {
	/** Nomor tombol: MASAK, satu per cara masak, UPGRADE, lalu dua per resep (satu porsi, porsi penuh). */
	public static final int COOK = 0, METHOD = 1, UPGRADE = METHOD + Method.values().length, FILL = UPGRADE + 1;
	/** Jenis temuannya di {@link Discovered}. */
	public static final String KIND = "dish";
	private final Container container;
	private final ContainerData data;
	private final Level level;

	CookingStationMenu(int id, Inventory inventory) {
		this(id, inventory, new SimpleContainer(SIZE), new SimpleContainerData(CookingStationBlockEntity.DATA));
	}

	CookingStationMenu(int id, Inventory inventory, Container container, ContainerData data) {
		super(Kitchen.STATION_MENU, id);
		this.container = container;
		this.data = data;
		level = inventory.player.level();
		for (int i = 0; i < GRID; i++) {
			addSlot(new Only(i, 36 + i % 2 * 18, 24 + i / 2 * 18));
		}
		for (int i = 0; i < Tool.values().length; i++) {
			addSlot(new Only(TOOLS + i, 74 + i * 20, 92));
		}
		addSlot(new Only(FUEL, 45, 67));
		addSlot(new Only(OUT, 194, 116));
		for (int i = 0; i < 27; i++) {
			addSlot(new Slot(inventory, 9 + i, 10 + i % 9 * 18, 143 + i / 9 * 18, Slot.Section.INVENTORY));
		}
		for (int i = 0; i < 9; i++) {
			addSlot(new Slot(inventory, i, 10 + i * 18, 200, Slot.Section.HOTBAR));
		}
		addDataSlots(data);
	}

	/** Slot yang hanya menerima isinya sendiri. Diperiksa lewat tag dan resep, jadi sama di client dan server. */
	private final class Only extends Slot {
		Only(int slot, int x, int y) {
			super(CookingStationMenu.this.container, slot, x, y, Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return CookingStationBlockEntity.accepts(level, getContainerSlot(), stack);
		}

		@Override
		public int getMaxStackSize() {
			return index >= TOOLS && index < FUEL ? 1 : super.getMaxStackSize();
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			super.onTake(player, stack);
			Dish dish = stack.get(Kitchen.DISH);
			if (index == OUT && dish != null && player instanceof ServerPlayer p && Discovered.add(p, KIND, dish.id())) {
				p.sendSystemMessage(Component.translatable("mineadd.station.new", dish.name(), Discovered.of(p, KIND).size(), String.format(Locale.GERMANY, "%,d", CookRules.count())));
				p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
			}
		}
	}

	boolean of(CookingStationBlockEntity station) {
		return container == station;
	}

	public Plan plan() {
		return Plan.of(level, slots.subList(0, GRID).stream().map(Slot::getItem).toList(), method(), Upgrade.batch(level()), tool -> slots.get(TOOLS + tool.ordinal()).hasItem());
	}

	/** Sisa api, 0 sampai 1. */
	public float fire() {
		int full = data.get(CookingStationBlockEntity.FIRE_FULL);
		return full == 0 ? 0 : (float) data.get(CookingStationBlockEntity.FIRE) / full;
	}

	public int level() {
		return Math.max(1, data.get(CookingStationBlockEntity.LEVEL));
	}

	public Method method() {
		return Method.values()[data.get(CookingStationBlockEntity.METHOD)];
	}

	public int heat() {
		return data.get(CookingStationBlockEntity.HEAT);
	}

	/** Suhu yang bisa dicapai api sekarang; suhu ruang kalau padam. */
	public int top() {
		return data.get(CookingStationBlockEntity.TOP);
	}

	/** Kemajuan memasak, 0 sampai 1. */
	public float progress() {
		return data.get(CookingStationBlockEntity.PROGRESS) / (float) CookingStationBlockEntity.DONE;
	}

	/** Hitungan gosong, 0 sampai 1. */
	public float burn() {
		int limit = CookRules.way(method()).burn();
		return limit == 0 ? 0 : Math.min(1, data.get(CookingStationBlockEntity.BURN) / (float) limit);
	}

	public CookingStationBlockEntity.State state() {
		return CookingStationBlockEntity.State.values()[data.get(CookingStationBlockEntity.STATE)];
	}

	public boolean cooking() {
		return data.get(CookingStationBlockEntity.COOKING) != 0;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (!(container instanceof CookingStationBlockEntity station)) {
			return true;
		}
		List<StationRecipe> recipes = StationRecipe.all(level);
		if (button == COOK) {
			station.toggle();
		} else if (button >= METHOD && button < UPGRADE) {
			station.setMethod(Method.values()[button - METHOD]);
		} else if (button == UPGRADE) {
			return station.upgrade(player);
		} else if (button >= FILL && button < FILL + recipes.size() * 2 && !station.cooking()) {
			fill(player, recipes.get((button - FILL) / 2), (button - FILL) % 2 == 0 ? 1 : Upgrade.batch(station.level()));
		} else {
			return false;
		}
		return true;
	}

	/** Menaruh bahan dan alat resep dari tas pemain. Yang tidak ada dibiarkan kosong; isi grid sebelumnya kembali ke tas. */
	private void fill(Player player, StationRecipe recipe, int portions) {
		Inventory bag = player.getInventory();
		for (int i = 0; i < GRID; i++) {
			bag.placeItemBackInInventory(container.removeItemNoUpdate(i), net.minecraft.util.Prediction.SERVER_ONLY);
		}
		for (int i = 0; i < recipe.parts().size(); i++) {
			ItemStack part = take(bag, recipe.parts().get(i), 1);
			container.setItem(i, part);
		}
		for (int round = 1; round < portions; round++) {
			for (int i = 0; i < recipe.parts().size(); i++) {
				ItemStack part = container.getItem(i);
				if (!part.isEmpty() && part.getCount() == round && part.getCount() < part.getMaxStackSize()) {
					part.grow(take(bag, s -> ItemStack.isSameItemSameComponents(s, part), 1).getCount());
				}
			}
		}
		for (Tool tool : recipe.tools()) {
			if (container.getItem(TOOLS + tool.ordinal()).isEmpty()) {
				container.setItem(TOOLS + tool.ordinal(), take(bag, s -> s.is(tool.tag), 1));
			}
		}
		((CookingStationBlockEntity) container).setMethod(recipe.method());
		container.setChanged();
	}

	private static ItemStack take(Inventory bag, Predicate<ItemStack> wanted, int count) {
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			if (wanted.test(bag.getItem(i)) && !bag.getItem(i).isEmpty()) {
				return bag.removeItem(i, count);
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		ItemStack stack = slot.getItem(), before = stack.copy();
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		boolean moved = false;
		if (index < SIZE) {
			moved = moveItemStackTo(stack, SIZE, slots.size(), true);
		} else {
			if (Tool.any(stack)) {
				moved = moveItemStackTo(stack, TOOLS, FUEL, false);
			}
			if (!moved && slots.get(0).mayPlace(stack)) {
				moved = moveItemStackTo(stack, 0, GRID, false);
			}
			if (!moved && slots.get(FUEL).mayPlace(stack)) {
				moved = moveItemStackTo(stack, FUEL, FUEL + 1, false);
			}
			if (!moved) {
				moved = index < SIZE + 27 ? moveItemStackTo(stack, SIZE + 27, slots.size(), false) : moveItemStackTo(stack, SIZE, SIZE + 27, false);
			}
		}
		if (!moved) {
			return ItemStack.EMPTY;
		}
		slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack, before);
		slot.onTake(player, before);
		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}
}
