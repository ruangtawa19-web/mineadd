package com.mineadd.rune;

import static com.mineadd.rune.RuneTableBlockEntity.FEE;
import static com.mineadd.rune.RuneTableBlockEntity.GEAR;
import static com.mineadd.rune.RuneTableBlockEntity.OUT;
import static com.mineadd.rune.RuneTableBlockEntity.PART;
import static com.mineadd.rune.RuneTableBlockEntity.PLATE;
import static com.mineadd.rune.RuneTableBlockEntity.RUNE;
import static com.mineadd.rune.RuneTableBlockEntity.SIZE;

import com.mineadd.registry.Discovered;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class RuneMenu extends AbstractContainerMenu {
	/** Nomor tombol: ukir, pasang, lalu lepas rune ke-n. */
	public static final int CARVE = 0, ATTACH = 1, DETACH = 2;
	private final Container container;
	private final ContainerData data;

	RuneMenu(int id, Inventory inventory) {
		this(id, inventory, new SimpleContainer(SIZE), new SimpleContainerData(RuneTableBlockEntity.DATA));
	}

	RuneMenu(int id, Inventory inventory, Container container, ContainerData data) {
		super(Runes.MENU, id);
		this.container = container;
		this.data = data;
		addSlot(new Only(PLATE, 8, 22));
		for (int i = 0; i < Rune.MOST; i++) {
			addSlot(new Only(PART + i, 34 + i * 20, 22));
		}
		addSlot(new Only(OUT, 144, 22));
		addSlot(new Only(GEAR, 8, 72));
		addSlot(new Only(RUNE, 34, 72));
		addSlot(new Only(FEE, 144, 72));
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
			super(RuneMenu.this.container, kind, x, y, Section.CONTAINER);
			this.kind = kind;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return RuneTableBlockEntity.accepts(kind, stack);
		}

		@Override
		public int getMaxStackSize() {
			return kind == GEAR ? 1 : super.getMaxStackSize();
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			super.onTake(player, stack);
			Carved carved = stack.get(Runes.CARVED);
			if (kind == OUT && carved != null && player instanceof ServerPlayer p && Discovered.add(p, Runes.KIND, carved.rune().id())) {
				p.sendSystemMessage(Component.translatable("mineadd.rune.new", carved.rune().name(), Discovered.of(p, Runes.KIND).size(), RuneRules.count()));
				p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
			}
		}
	}

	public int get(int index) {
		return data.get(index);
	}

	private List<ItemStack> items() {
		return slots.subList(0, SIZE).stream().map(Slot::getItem).toList();
	}

	/** Rune dari isi slot sekarang, sama di client dan server; tanpa lempeng dianggap kekuatan 1. @return null kalau bahannya belum benar */
	public Carved mix() {
		Rune rune = RuneTableBlockEntity.mix(items());
		return rune == null ? null : new Carved(rune, Math.max(1, Runes.strength(slots.get(PLATE).getItem())));
	}

	/** Porsi yang akan jadi kalau tombol ukirnya ditekan. */
	public int able() {
		return get(RuneTableBlockEntity.D_TIME) > 0 ? 0 : RuneTableBlockEntity.fits(items(), RuneTableBlockEntity.result(items()));
	}

	/** Kenapa rune di slotnya tidak bisa dipasang. @return null kalau bisa, kosong kalau slotnya belum terisi */
	public String refuses() {
		Carved carved = slots.get(RUNE).getItem().get(Runes.CARVED);
		return carved == null || !slots.get(GEAR).hasItem() ? "" : Runes.refuses(slots.get(GEAR).getItem(), carved);
	}

	public boolean canPay() {
		return slots.get(FEE).hasItem();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (!(container instanceof RuneTableBlockEntity table)) {
			return button >= CARVE && button < DETACH + 3;
		}
		if (button == CARVE) {
			return table.start();
		}
		if (button == ATTACH) {
			return table.attach();
		}
		ItemStack rune = table.detach(button - DETACH);
		if (rune.isEmpty()) {
			return false;
		}
		player.getInventory().placeItemBackInInventory(rune, Prediction.SERVER_ONLY);
		return true;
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
			for (int kind = 0; kind < SIZE && !moved; kind++) {
				moved = kind != OUT && RuneTableBlockEntity.accepts(kind, stack) && moveItemStackTo(stack, kind, kind + 1, false);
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
