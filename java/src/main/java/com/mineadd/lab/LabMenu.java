package com.mineadd.lab;

import net.minecraft.world.item.crafting.RecipeInput;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Yang sama pada kedua stasiun: letak tas, slot pendukung di kolom kanan, tombol utama, dan mengisi resep dari tas. */
public abstract class LabMenu<I extends RecipeInput, R extends LabRecipe<I>> extends AbstractContainerMenu {
	/** Letak tas dan kolom slot pendukung, dalam piksel layar. */
	public static final int BAG_X = 8, BAG_Y = 152, SIDE_X = 177, SIDE_Y = 18, SIDE_STEP = 19;
	/** Nomor tombol: 0 = tombol utama, 1 + n = isi resep ke-n. */
	public static final int ACT = 0, FILL = 1;

	protected final Container container;
	protected final ContainerData data;
	protected final Level level;
	/** Jumlah slot milik stasiun; sesudahnya slot tas. */
	private final int own;

	protected LabMenu(MenuType<?> type, int id, Inventory bag, Container container, ContainerData data) {
		super(type, id);
		this.container = container;
		this.data = data;
		level = bag.player.level();
		own = container.getContainerSize();
	}

	/** Dipanggil sesudah semua slot stasiun ditambahkan. */
	protected void addBag(Inventory bag) {
		for (int i = 0; i < 27; i++) {
			addSlot(new Slot(bag, 9 + i, BAG_X + i % 9 * 18, BAG_Y + i / 9 * 18, Slot.Section.INVENTORY));
		}
		for (int i = 0; i < 9; i++) {
			addSlot(new Slot(bag, i, BAG_X + i * 18, BAG_Y + 58, Slot.Section.HOTBAR));
		}
		addDataSlots(data);
	}

	/** Slot yang hanya menerima isinya sendiri; pemeriksaannya sama di client dan server. */
	protected final class Only extends Slot {
		public Only(int index, int x, int y) {
			super(LabMenu.this.container, index, x, y, Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return accepts(getContainerSlot(), stack);
		}
	}

	protected abstract boolean accepts(int slot, ItemStack stack);

	/** Slot stasiun yang dicoba berurutan saat pemain menekan Shift + klik di tas. */
	protected abstract int[] shiftOrder(ItemStack stack);

	public abstract RecipeType<R> recipeType();

	protected abstract void act(ServerPlayer player);

	/** Bahan untuk slot ini kalau resepnya diisikan; null = kosong. */
	public abstract Ingredient wanted(R recipe, int slot);

	/** Jumlah untuk slot ini setiap kali diisi. */
	protected abstract int amount(R recipe, int slot);

	/** Slot yang diisi resep: 0 sampai sebelum angka ini. */
	public abstract int fillable();

	public boolean fits(R recipe) {
		return true;
	}

	public int get(int index) {
		return data.get(index);
	}

	public abstract Note note();

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (!(player instanceof ServerPlayer user)) {
			return true;
		}
		if (button == ACT) {
			act(user);
			return true;
		}
		List<RecipeHolder<R>> all = LabRecipe.sorted(level, recipeType());
		int number = button - FILL;
		if (number < 0 || number >= all.size() || !fits(all.get(number).value()) || !LabBook.knows(user, all.get(number))) {
			return false;
		}
		fill(user, all.get(number).value());
		return true;
	}

	/** Pindahkan bahan resep dari tas ke tempatnya. Yang salah tempat dikembalikan dulu; yang sudah benar ditambah satu putaran lagi. */
	private void fill(ServerPlayer player, R recipe) {
		for (int i = 0; i < fillable(); i++) {
			ItemStack now = container.getItem(i);
			Ingredient want = wanted(recipe, i);
			if (!now.isEmpty() && (want == null || !want.test(now))) {
				container.setItem(i, ItemStack.EMPTY);
				player.getInventory().placeItemBackInInventory(now, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		for (int i = 0; i < fillable(); i++) {
			Ingredient want = wanted(recipe, i);
			for (int left = want == null ? 0 : amount(recipe, i); left > 0; ) {
				ItemStack now = container.getItem(i), from = player.getInventory().getNonEquipmentItems().stream()
						.filter(s -> !s.isEmpty() && want.test(s) && (now.isEmpty() || ItemStack.isSameItemSameComponents(now, s))).findFirst().orElse(ItemStack.EMPTY);
				int moved = Math.min(Math.min(left, from.getCount()), from.getMaxStackSize() - now.getCount());
				if (moved <= 0) {
					break;
				}
				if (now.isEmpty()) {
					container.setItem(i, from.split(moved));
				} else {
					from.shrink(moved);
					now.grow(moved);
				}
				left -= moved;
			}
		}
		container.setChanged();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		ItemStack stack = slot.getItem(), before = stack.copy();
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		boolean moved = false;
		if (index < own) {
			moved = moveItemStackTo(stack, own, slots.size(), true);
		} else {
			for (int to : shiftOrder(stack)) {
				if (!moved && slots.get(to).mayPlace(stack)) {
					moved = moveItemStackTo(stack, to, to + 1, false);
				}
			}
			if (!moved) {
				moved = index < own + 27 ? moveItemStackTo(stack, own + 27, slots.size(), false) : moveItemStackTo(stack, own, own + 27, false);
			}
		}
		if (!moved) {
			return ItemStack.EMPTY;
		}
		slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack, before);
		slot.onTake(player, stack);
		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}
}
