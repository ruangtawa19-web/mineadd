package com.mineadd.metal;

import static com.mineadd.metal.SmelterBlockEntity.FUEL;
import static com.mineadd.metal.SmelterBlockEntity.METAL;
import static com.mineadd.metal.SmelterBlockEntity.MIX;
import static com.mineadd.metal.SmelterBlockEntity.OUT;
import static com.mineadd.metal.SmelterBlockEntity.SIZE;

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

public class SmelterMenu extends AbstractContainerMenu {
	private final Container container;
	private final ContainerData data;
	private final Level level;

	SmelterMenu(int id, Inventory inventory) {
		this(id, inventory, new SimpleContainer(SIZE), new SimpleContainerData(SmelterBlockEntity.DATA));
	}

	SmelterMenu(int id, Inventory inventory, Container container, ContainerData data) {
		super(Metals.SMELTER_MENU, id);
		this.container = container;
		this.data = data;
		level = inventory.player.level();
		addSlot(new Only(METAL, 38, 22));
		addSlot(new Only(MIX, 60, 22));
		addSlot(new Only(FUEL, 49, 58));
		addSlot(new Only(OUT, 124, 40));
		for (int i = 0; i < 27; i++) {
			addSlot(new Slot(inventory, 9 + i, 8 + i % 9 * 18, 90 + i / 9 * 18, Slot.Section.INVENTORY));
		}
		for (int i = 0; i < 9; i++) {
			addSlot(new Slot(inventory, i, 8 + i * 18, 148, Slot.Section.HOTBAR));
		}
		addDataSlots(data);
	}

	/** Slot yang hanya menerima isinya sendiri. Diperiksa lewat resep, jadi sama di client dan server. */
	private final class Only extends Slot {
		private final int kind;

		Only(int kind, int x, int y) {
			super(SmelterMenu.this.container, kind, x, y, Section.CONTAINER);
			this.kind = kind;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return switch (kind) {
				case METAL -> SmelterBlockEntity.isMetal(level, stack);
				case MIX -> SmelterBlockEntity.isMix(level, stack);
				case FUEL -> SmelterBlockEntity.fuel(stack) > 0;
				default -> false;
			};
		}
	}

	/** Sisa api, 0 sampai 1. */
	public float fire() {
		return data.get(1) == 0 ? 0 : (float) data.get(0) / data.get(1);
	}

	public float progress() {
		return data.get(3) == 0 ? 0 : (float) data.get(2) / data.get(3);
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
			// Batu bara dipakai sebagai bahan bakar dan campuran: isi yang masih kosong dulu
			int[] order = slots.get(FUEL).hasItem() ? new int[] {METAL, MIX, FUEL} : new int[] {METAL, FUEL, MIX};
			for (int kind : order) {
				if (!moved && slots.get(kind).mayPlace(stack)) {
					moved = moveItemStackTo(stack, kind, kind + 1, false);
				}
			}
			if (!moved) {
				moved = index < SIZE + 27 ? moveItemStackTo(stack, SIZE + 27, slots.size(), false) : moveItemStackTo(stack, SIZE, SIZE + 27, false);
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
