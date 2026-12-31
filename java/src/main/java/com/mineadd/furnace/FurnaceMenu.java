package com.mineadd.furnace;

import static com.mineadd.furnace.FurnaceBlockEntity.BOOST;
import static com.mineadd.furnace.FurnaceBlockEntity.ESSENCE;
import static com.mineadd.furnace.FurnaceBlockEntity.FUEL;
import static com.mineadd.furnace.FurnaceBlockEntity.OUT;
import static com.mineadd.furnace.FurnaceBlockEntity.SIZE;

import com.mineadd.registry.Discovered;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class FurnaceMenu extends AbstractContainerMenu {
	/** Jenis temuannya di {@link Discovered}. */
	public static final String KIND = "alloy";
	private final Container container;
	private final ContainerData data;

	FurnaceMenu(int id, Inventory inventory) {
		this(id, inventory, new SimpleContainer(SIZE), new SimpleContainerData(FurnaceBlockEntity.DATA));
	}

	FurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
		super(Furnaces.MENU, id);
		this.container = container;
		this.data = data;
		for (int i = 0; i < Alloy.MOST; i++) {
			addSlot(new Only(i, 34 + i * 20, 22));
		}
		addSlot(new Only(ESSENCE, 100, 22));
		addSlot(new Only(FUEL, 44, 64));
		addSlot(new Only(BOOST, 64, 64));
		addSlot(new Only(OUT, 134, 44));
		for (int i = 0; i < 27; i++) {
			addSlot(new Slot(inventory, 9 + i, 8 + i % 9 * 18, 110 + i / 9 * 18, Slot.Section.INVENTORY));
		}
		for (int i = 0; i < 9; i++) {
			addSlot(new Slot(inventory, i, 8 + i * 18, 168, Slot.Section.HOTBAR));
		}
		addDataSlots(data);
	}

	private final class Only extends Slot {
		private final int kind;

		Only(int kind, int x, int y) {
			super(FurnaceMenu.this.container, kind, x, y, Section.CONTAINER);
			this.kind = kind;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return FurnaceBlockEntity.accepts(kind, stack);
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			super.onTake(player, stack);
			Alloy alloy = stack.get(Furnaces.ALLOY);
			if (kind == OUT && alloy != null && player instanceof ServerPlayer p && Discovered.add(p, KIND, alloy.id())) {
				p.sendSystemMessage(Component.translatable("mineadd.alloy.new", alloy.name(), Discovered.of(p, KIND).size(), Alloy.ALL.size()));
				p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
			}
		}
	}

	public int get(int index) {
		return data.get(index);
	}

	public FurnaceBlockEntity.State state() {
		return FurnaceBlockEntity.State.values()[get(FurnaceBlockEntity.D_STATE)];
	}

	/** Paduan dari isi slot sekarang, sama di client dan server. @return null kalau belum ada bahan */
	public Alloy mix() {
		return FurnaceBlockEntity.mix(slots.subList(0, SIZE).stream().map(Slot::getItem).toList());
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
			for (int kind = 0; kind < OUT && !moved; kind++) {
				moved = FurnaceBlockEntity.accepts(kind, stack) && moveItemStackTo(stack, kind, kind + 1, false);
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
