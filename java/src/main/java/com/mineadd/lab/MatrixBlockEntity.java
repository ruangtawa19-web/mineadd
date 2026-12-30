package com.mineadd.lab;

import com.mineadd.lab.LabBook.Outcome;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Meja racik 5x5 atau 7x7. Isinya tetap di meja saat layarnya ditutup. Kotak grid dulu, lalu slot pendukung, lalu hasil. */
public class MatrixBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	/** Slot sesudah grid. */
	public static final int SPELL = 0, RUNE = 1, CATALYST = 2, TOOL = 3, MODIFIER = 4, ENERGY = 5, OUT = 6, EXTRA = 7;
	/** Angka yang dikirim ke layar. RECIPE: nomor urut + 1 di LabRecipe.sorted, 0 = tidak ada yang cocok. */
	public static final int D_ENERGY = 0, D_PLACE = 1, D_MATERIALS = 2, D_SHAPE = 3, D_BONUS = 4, D_STABLE = 5, D_RECIPE = 6, D_COST = 7, D_NOTE = 8, DATA = 9;
	public static final int SMALL_ENERGY = 100, LARGE_ENERGY = 120;
	/** Energi untuk mencoba susunan yang tidak dikenal. */
	static final int PROBE = 2;
	/** Aus senjata yang jadi dari reaksi tidak stabil. */
	static final float WORN = 0.6f;

	public final int side, cells;
	final ContainerData data = new SimpleContainerData(DATA);
	private NonNullList<ItemStack> items;
	private RecipeHolder<MatrixRecipe> match;
	private boolean stale = true;

	public MatrixBlockEntity(BlockPos pos, BlockState state) {
		super(Lab.MATRIX_ENTITY, pos, state);
		side = state.getBlock() instanceof MatrixBlock block ? block.side : 5;
		cells = side * side;
		items = NonNullList.withSize(cells + EXTRA, ItemStack.EMPTY);
	}

	static int capacity(int side) {
		return side > 5 ? LARGE_ENERGY : SMALL_ENERGY;
	}

	static boolean accepts(int extra, ItemStack stack) {
		return switch (extra) {
			case SPELL -> Support.spell(stack) != null;
			case RUNE -> Support.rune(stack) != null;
			case CATALYST -> Support.catalyst(stack) != null;
			case TOOL -> stack.is(Lab.HAMMER);
			case MODIFIER -> Support.modifier(stack) != null;
			case ENERGY -> Support.energy(stack) > 0;
			default -> false;
		};
	}

	private ItemStack extra(int slot) {
		return items.get(cells + slot);
	}

	int energy() {
		return data.get(D_ENERGY);
	}

	private void note(Note note) {
		data.set(D_NOTE, note.ordinal());
	}

	void tick() {
		if (level.getGameTime() % 2 == 0) {
			absorb();
		}
		if (stale) {
			refresh();
		}
	}

	/** Ubah satu benda di slot Energi jadi energi, kalau masih muat. */
	void absorb() {
		int gain = Support.energy(extra(ENERGY));
		if (gain > 0 && energy() + gain <= capacity(side)) {
			extra(ENERGY).shrink(1);
			data.set(D_ENERGY, energy() + gain);
			super.setChanged(); // susunannya tidak berubah, jadi keterangannya tetap
		}
	}

	/** Cari resep yang cocok, atau kedekatan dengan resep yang paling mirip. */
	private void refresh() {
		stale = false;
		Grid grid = new Grid(side, List.copyOf(items.subList(0, cells)));
		Grid.Closeness best = Grid.Closeness.NONE;
		match = null;
		int number = 0;
		List<RecipeHolder<MatrixRecipe>> all = LabRecipe.sorted(level, MatrixRecipe.TYPE);
		for (int i = 0; i < all.size() && !best.exact(); i++) {
			MatrixRecipe recipe = all.get(i).value();
			if (recipe.size() <= side) {
				Grid.Closeness now = grid.compare(recipe);
				if (now.better(best)) {
					best = now;
					match = now.exact() ? all.get(i) : null;
					number = now.exact() ? i + 1 : 0;
				}
			}
		}
		int bonus = match == null ? 0 : Support.bonus(match.value().element(), extra(SPELL), extra(RUNE), extra(CATALYST), extra(TOOL));
		data.set(D_PLACE, best.place());
		data.set(D_MATERIALS, best.materials());
		data.set(D_SHAPE, best.shape());
		data.set(D_BONUS, bonus);
		data.set(D_STABLE, match == null ? 0 : Math.min(100, match.value().stability() + bonus));
		data.set(D_RECIPE, number);
		data.set(D_COST, match == null ? PROBE : match.value().energy());
	}

	/** Tombol Eksperimen. @return null kalau tidak jadi dicoba */
	Outcome experiment(ServerPlayer player) {
		refresh();
		List<ItemStack> grid = items.subList(0, cells);
		if (grid.stream().allMatch(ItemStack::isEmpty)) {
			note(Note.EMPTY);
			return null;
		}
		int cost = data.get(D_COST);
		if (energy() < cost && !player.getAbilities().instabuild) {
			note(Note.NO_ENERGY);
			return null;
		}
		ItemStack made = match == null ? ItemStack.EMPTY : match.value().result().copy(), out = extra(OUT);
		if (!made.isEmpty() && !out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, made) || out.getCount() + made.getCount() > out.getMaxStackSize())) {
			note(Note.FULL);
			return null;
		}
		if (!player.getAbilities().instabuild) {
			data.set(D_ENERGY, energy() - cost);
		}
		List<Item> parts = grid.stream().filter(s -> !s.isEmpty()).map(ItemStack::getItem).distinct().limit(4).toList();
		RecipeHolder<MatrixRecipe> used = match;
		int stable = data.get(D_STABLE);
		Outcome outcome = used == null ? Outcome.UNKNOWN : level.getRandom().nextInt(100) < stable ? Outcome.SUCCESS : made.isDamageableItem() ? Outcome.UNSTABLE : Outcome.FIZZLE;
		if (used != null) {
			extra(CATALYST).shrink(1);
			extra(TOOL).hurtAndBreak(1, (ServerLevel) level, player, broken -> { });
		}
		if (outcome == Outcome.SUCCESS || outcome == Outcome.UNSTABLE) {
			grid.forEach(s -> s.shrink(1));
			if (outcome == Outcome.UNSTABLE) {
				made.setDamageValue((int) (made.getMaxDamage() * WORN));
			} else {
				enhance(made);
			}
			if (out.isEmpty()) {
				items.set(cells + OUT, made);
			} else {
				out.grow(made.getCount());
			}
		}
		LabBook.write(player, used, outcome, outcome == Outcome.SUCCESS || outcome == Outcome.UNSTABLE ? Optional.of(made.getItem()) : Optional.empty(), parts, used == null ? data.get(D_PLACE) : stable);
		show(outcome, used == null ? Element.STONE : used.value().element());
		setChanged();
		refresh();
		note(switch (outcome) {
			case SUCCESS -> Note.SUCCESS;
			case UNSTABLE -> Note.UNSTABLE;
			case FIZZLE -> Note.FIZZLE;
			default -> Note.UNKNOWN;
		});
		return outcome;
	}

	/** Slot Pengubah memberi satu sihir, kalau hasilnya bisa menerimanya. */
	private void enhance(ItemStack made) {
		Support.Enchant enchant = Support.modifier(extra(MODIFIER));
		if (enchant != null) {
			var holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(enchant.key());
			if (holder.value().canEnchant(made)) {
				made.enchant(holder, enchant.level());
				extra(MODIFIER).shrink(1);
			}
		}
	}

	private void show(Outcome outcome, Element element) {
		ServerLevel server = (ServerLevel) level;
		Vec3 at = Vec3.atBottomCenterOf(worldPosition).add(0, 1.3, 0);
		boolean good = outcome == Outcome.SUCCESS;
		if (outcome != Outcome.UNKNOWN) {
			Fx.hit(server, at, element, good ? 1.4 : 0.8);
		}
		Fx.sound(server, at, good ? ModSounds.READY : ModSounds.hit(Element.STONE), 1, good ? 1 : 0.7f);
	}

	@Override
	public void setChanged() {
		stale = true;
		note(Note.NONE);
		super.setChanged();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot < cells || accepts(slot - cells, stack);
	}

	/** Corong tidak bisa mengisi atau mengosongkan meja: susunan yang belum selesai mudah rusak olehnya. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return new int[0];
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	@Override
	public int getContainerSize() {
		return cells + EXTRA;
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
		return getBlockState().getBlock().getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new MatrixMenu(id, inventory, side, this, data);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, items, registries);
		tag.putInt("energy", energy());
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		items = NonNullList.withSize(cells + EXTRA, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items, registries);
		data.set(D_ENERGY, tag.getIntOr("energy", 0));
		stale = true;
	}
}
