package com.mineadd.rune;

import com.mineadd.furnace.Base;
import com.mineadd.furnace.Furnaces;
import com.mineadd.magic.fuse.Atom;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Isi Meja Rune: lempeng dan empat bahan jadi rune; di bawahnya benda, rune yang dipasang, dan esensi untuk melepas. */
public class RuneTableBlockEntity extends BaseContainerBlockEntity {
	public static final int PLATE = 0, PART = 1, OUT = PART + Rune.MOST, GEAR = OUT + 1, RUNE = GEAR + 1, FEE = RUNE + 1, SIZE = FEE + 1;
	/** Porsi terbanyak sekali jalan. */
	public static final int MOST = 16;
	public static final int D_PROGRESS = 0, D_TIME = 1, D_PORTIONS = 2, DATA = 3;

	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	/** time 0 = tidak sedang mengukir. */
	private int progress, time, portions;
	private Carved job;
	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int i) {
			return i == D_PROGRESS ? progress : i == D_TIME ? time : portions;
		}

		@Override
		public void set(int i, int value) {}

		@Override
		public int getCount() {
			return DATA;
		}
	};

	public RuneTableBlockEntity(BlockPos pos, BlockState state) {
		super(Runes.TABLE_ENTITY, pos, state);
	}

	/** Rune dari bahannya, tanpa melihat lempengnya. @return null kalau belum bisa jadi rune */
	static Rune mix(List<ItemStack> items) {
		List<Atom> essences = new ArrayList<>();
		List<Base> powders = new ArrayList<>();
		List<Identifier> catalysts = new ArrayList<>();
		for (ItemStack stack : items.subList(PART, OUT)) {
			Atom atom = Furnaces.essence(stack);
			Base base = Runes.powder(stack);
			Identifier catalyst = RuneRules.catalyst(stack);
			if (atom != null) {
				essences.add(atom);
			} else if (base != null) {
				powders.add(base);
			} else if (catalyst != null) {
				catalysts.add(catalyst);
			}
		}
		return Rune.of(essences, powders, catalysts);
	}

	/** Rune beserta kekuatannya. @return null kalau lempeng atau bahannya kurang */
	static Carved result(List<ItemStack> items) {
		Rune rune = mix(items);
		int strength = Runes.strength(items.get(PLATE));
		return rune == null || strength == 0 ? null : new Carved(rune, strength);
	}

	/** Porsi yang bisa dibuat: isi slot paling sedikit, dan yang masih muat di hasilnya. */
	static int fits(List<ItemStack> items, Carved carved) {
		int most = MOST;
		for (ItemStack stack : items.subList(PLATE, OUT)) {
			most = stack.isEmpty() ? most : Math.min(most, stack.getCount());
		}
		ItemStack out = items.get(OUT);
		return carved == null ? 0 : out.isEmpty() ? most : carved.equals(out.get(Runes.CARVED)) ? Math.min(most, out.getMaxStackSize() - out.getCount()) : 0;
	}

	/** @return false kalau sedang mengukir atau bahannya belum benar */
	boolean start() {
		Carved carved = result(items);
		int able = fits(items, carved);
		if (time > 0 || able == 0) {
			return false;
		}
		job = carved;
		portions = able;
		progress = 0;
		time = RuneRules.time(carved.rune(), able);
		level.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.7f, 0.8f);
		setChanged();
		return true;
	}

	void tick() {
		if (time == 0) {
			return;
		}
		Carved now = result(items);
		if (!job.equals(now) || fits(items, now) < portions) {
			stop(); // bahannya diambil di tengah jalan: batal, tidak ada yang hilang
			return;
		}
		if (++progress >= time) {
			ItemStack out = items.get(OUT);
			if (out.isEmpty()) {
				items.set(OUT, Runes.item(job, portions));
			} else {
				out.grow(portions);
			}
			for (ItemStack stack : items.subList(PLATE, OUT)) {
				stack.shrink(portions);
			}
			level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.7f);
			stop();
		}
		setChanged();
	}

	private void stop() {
		progress = time = portions = 0;
		job = null;
		setChanged();
	}

	/** Pasang rune di slotnya ke benda. */
	boolean attach() {
		ItemStack rune = items.get(RUNE);
		if (rune.get(Runes.CARVED) == null || !Runes.attach(items.get(GEAR), rune.get(Runes.CARVED))) {
			return false;
		}
		rune.shrink(1);
		level.playSound(null, worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8f, 1.3f);
		setChanged();
		return true;
	}

	/** Lepas satu rune dengan bayaran satu esensi. @return runenya, utuh; kosong kalau esensinya tidak ada */
	ItemStack detach(int index) {
		if (Furnaces.essence(items.get(FEE)) == null) {
			return ItemStack.EMPTY;
		}
		Carved gone = Runes.detach(items.get(GEAR), index);
		if (gone == null) {
			return ItemStack.EMPTY;
		}
		items.get(FEE).shrink(1);
		level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6f, 1.4f);
		setChanged();
		return Runes.item(gone, 1);
	}

	static boolean accepts(int slot, ItemStack stack) {
		return switch (slot) {
			case PLATE -> Runes.strength(stack) > 0;
			case OUT -> false;
			case GEAR -> Place.of(stack) != null;
			case RUNE -> stack.has(Runes.CARVED);
			case FEE -> Furnaces.essence(stack) != null;
			default -> Furnaces.essence(stack) != null || Runes.powder(stack) != null || RuneRules.catalyst(stack) != null;
		};
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return accepts(slot, stack);
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.mineadd.meja_rune");
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new RuneMenu(id, inventory, this, data);
	}

	ContainerData data() {
		return data;
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		ContainerHelper.saveAllItems(tag, items);
		if (time > 0) {
			tag.putIntArray("work", new int[] {progress, time, portions});
		}
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items);
		int[] work = tag.getIntArray("work").orElse(new int[0]);
		job = work.length == 3 ? result(items) : null;
		progress = job == null ? 0 : work[0];
		time = job == null ? 0 : work[1];
		portions = job == null ? 0 : work[2];
	}
}
