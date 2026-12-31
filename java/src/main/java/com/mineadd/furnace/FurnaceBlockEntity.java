package com.mineadd.furnace;

import com.mineadd.magic.fuse.Atom;
import com.mineadd.registry.Fuels;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Isi Tungku Lanjutan: tiga bahan, satu esensi, bahan bakar, esensi api penambah panas, dan hasilnya. */
public class FurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int ESSENCE = Alloy.MOST, FUEL = 4, BOOST = 5, OUT = 6, SIZE = 7;
	/** Porsi terbanyak sekali jalan. */
	public static final int MOST = 16;
	/** Angka yang dikirim ke layar. */
	public static final int D_FIRE = 0, D_FULL = 1, D_TEMP = 2, D_TOP = 3, D_NEED = 4, D_PROGRESS = 5, D_TIME = 6, D_PORTIONS = 7, D_STATE = 8, DATA = 9;

	/** Yang ditulis di layar. Dikirim sebagai nomor urut. */
	public enum State {
		/** Belum ada bahan. */
		EMPTY,
		/** Hasilnya penuh atau berisi paduan lain. */
		FULL, NO_FUEL,
		/** Bahan bakar ini tidak akan pernah cukup panas, jadi tidak dibakar. */
		WEAK_FUEL,
		/** Sedang dipanaskan. */
		HEATING,
		/** Apinya sudah sepanas yang ia bisa dan masih kurang. */
		TOO_COLD, WORKING
	}

	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private int fire, fireFull, fuelHeat, boost, progress, portions, top = Heat.ROOM, need, time;
	private float temp = Heat.ROOM;
	private State state = State.EMPTY;
	private Alloy job;
	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int i) {
			return switch (i) {
				case D_FIRE -> fire;
				case D_FULL -> fireFull;
				case D_TEMP -> Math.round(temp);
				case D_TOP -> top;
				case D_NEED -> need;
				case D_PROGRESS -> progress;
				case D_TIME -> time;
				case D_PORTIONS -> portions;
				default -> state.ordinal();
			};
		}

		@Override
		public void set(int i, int value) {}

		@Override
		public int getCount() {
			return DATA;
		}
	};

	public FurnaceBlockEntity(BlockPos pos, BlockState state) {
		super(Furnaces.FURNACE_ENTITY, pos, state);
	}

	/** Paduan dari isi slotnya. @return null kalau belum ada bahan */
	static Alloy mix(List<ItemStack> items) {
		List<Base> bases = new ArrayList<>();
		for (ItemStack stack : items.subList(0, Alloy.MOST)) {
			Base base = Base.of(stack);
			if (base != null) {
				bases.add(base);
			}
		}
		Atom essence = Furnaces.essence(items.get(ESSENCE));
		return Alloy.of(bases, essence == null ? List.of() : List.of(essence));
	}

	/** Porsi yang bisa dibuat sekarang: isi slot paling sedikit, dan yang masih muat di hasilnya. */
	private int fits(Alloy alloy) {
		int most = MOST;
		for (ItemStack stack : items.subList(0, ESSENCE + 1)) {
			most = stack.isEmpty() ? most : Math.min(most, stack.getCount());
		}
		ItemStack out = items.get(OUT);
		return out.isEmpty() ? most : alloy.equals(out.get(Furnaces.ALLOY)) ? Math.min(most, out.getMaxStackSize() - out.getCount()) : 0;
	}

	void tick() {
		Heat.Rules rules = Heat.rules();
		int pump = PumpBlock.beside(level, worldPosition);
		Alloy alloy = mix(items);
		int able = alloy == null ? 0 : fits(alloy);
		if (alloy == null || !alloy.equals(job)) {
			progress = 0;
		}
		job = alloy;
		portions = progress == 0 ? able : Math.min(portions, able); // yang ditambahkan di tengah jalan menunggu giliran berikutnya
		need = alloy == null ? 0 : Heat.needed(alloy);
		time = portions == 0 ? 0 : Heat.time(alloy, portions);

		boolean wants = portions > 0, burning = fire > 0;
		int reach = (pump > 0 ? rules.pump() : 0) + (boost > 0 || !items.get(BOOST).isEmpty() ? rules.fireEssence() : 0);
		boolean weak = false;
		if (wants && fire == 0 && Fuels.ticks(items.get(FUEL)) > 0) {
			weak = Heat.of(items.get(FUEL)) + reach < need;
			if (!weak) {
				light();
			}
		}
		if (boost > 0) {
			boost--;
		} else if (wants && fire > 0 && !items.get(BOOST).isEmpty() && fuelHeat + (pump > 0 ? rules.pump() : 0) < need) { // hanya dipakai kalau memang perlu
			items.get(BOOST).shrink(1);
			boost = rules.essenceTicks();
		}
		top = fire > 0 ? fuelHeat + (pump == 2 ? rules.pump() : 0) + (boost > 0 ? rules.fireEssence() : 0) : Heat.ROOM;
		temp = temp < top ? Math.min(top, temp + rules.rise()) : Math.max(top, temp - rules.fall());

		if (!wants) {
			state = alloy == null ? State.EMPTY : State.FULL;
		} else if (fire == 0) {
			state = weak ? State.WEAK_FUEL : State.NO_FUEL;
		} else if (temp < need) {
			state = top < need ? State.TOO_COLD : State.HEATING;
		} else {
			state = State.WORKING;
			if (++progress >= time) {
				finish(alloy);
			}
		}
		if (fire > 0) {
			fire--;
		}
		if (getBlockState().getValue(FurnaceBlock.LIT) != fire > 0) {
			level.setBlockAndUpdate(worldPosition, getBlockState().setValue(FurnaceBlock.LIT, fire > 0));
		}
		if (burning || wants || temp > Heat.ROOM) {
			setChanged();
		}
	}

	private void light() {
		ItemStack stack = items.get(FUEL);
		fire = fireFull = Fuels.ticks(stack);
		fuelHeat = Heat.of(stack);
		ItemStackTemplate rest = stack.getItem().getCraftingRemainder();
		stack.shrink(1);
		if (stack.isEmpty() && rest != null) {
			items.set(FUEL, rest.create()); // ember lava kembali jadi ember kosong
		}
	}

	private void finish(Alloy alloy) {
		ItemStack out = items.get(OUT);
		if (out.isEmpty()) {
			items.set(OUT, Furnaces.bar(alloy, portions));
		} else {
			out.grow(portions);
		}
		for (ItemStack stack : items.subList(0, ESSENCE + 1)) {
			stack.shrink(portions);
		}
		progress = 0;
	}

	static boolean accepts(int slot, ItemStack stack) {
		return switch (slot) {
			case ESSENCE -> Furnaces.essence(stack) != null;
			case FUEL -> Fuels.ticks(stack) > 0;
			case BOOST -> Furnaces.essence(stack) == Atom.FIRE;
			case OUT -> false;
			default -> Base.of(stack) != null;
		};
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return accepts(slot, stack);
	}

	/** Corong: atas = bahan dan esensi, samping = bahan bakar, bawah = hasil dan ember kosong. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.UP ? new int[] {0, 1, 2, ESSENCE} : side == Direction.DOWN ? new int[] {OUT, FUEL} : new int[] {FUEL};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return accepts(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == OUT || slot == FUEL && Fuels.ticks(stack) == 0;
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
		return Component.translatable("block.mineadd.tungku_lanjutan");
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new FurnaceMenu(id, inventory, this, data);
	}

	ContainerData data() {
		return data;
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		ContainerHelper.saveAllItems(tag, items);
		tag.putIntArray("fire", new int[] {fire, fireFull, fuelHeat, boost, progress, portions});
		tag.putFloat("heat", temp);
		tag.putString("job", job == null ? "" : job.id());
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items);
		int[] saved = tag.getIntArray("fire").orElse(new int[0]);
		if (saved.length >= 6) {
			fire = saved[0];
			fireFull = saved[1];
			fuelHeat = saved[2];
			boost = saved[3];
			progress = saved[4];
			portions = saved[5];
		}
		temp = tag.getFloatOr("heat", Heat.ROOM);
		job = Alloy.byId(tag.getStringOr("job", ""));
	}
}
