package com.mineadd.metal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Tungku Lebur: logam dan campuran di atas, bahan bakar di bawah, ingot di kanan. */
public class SmelterBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int METAL = 0, MIX = 1, FUEL = 2, OUT = 3, SIZE = 4;
	/** Angka yang dikirim ke layar: sisa api, api penuh, kemajuan, waktu lebur. */
	public static final int DATA = 4;

	private final RecipeManager.CachedCheck<SmelterRecipe.Input, SmelterRecipe> recipes = RecipeManager.createCheck(SmelterRecipe.TYPE);
	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private int fire, fireFull, progress, time;
	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int i) {
			return switch (i) {
				case 0 -> fire;
				case 1 -> fireFull;
				case 2 -> progress;
				default -> time;
			};
		}

		@Override
		public void set(int i, int value) {
			switch (i) {
				case 0 -> fire = value;
				case 1 -> fireFull = value;
				case 2 -> progress = value;
				default -> time = value;
			}
		}

		@Override
		public int getCount() {
			return DATA;
		}
	};

	public SmelterBlockEntity(BlockPos pos, BlockState state) {
		super(Metals.SMELTER_ENTITY, pos, state);
	}

	static int fuel(ItemStack stack) {
		return AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(), 0);
	}

	static boolean isMetal(Level level, ItemStack stack) {
		return level.getRecipeManager().getAllRecipesFor(SmelterRecipe.TYPE).stream().anyMatch(r -> r.value().metal().test(stack));
	}

	static boolean isMix(Level level, ItemStack stack) {
		return level.getRecipeManager().getAllRecipesFor(SmelterRecipe.TYPE).stream().anyMatch(r -> r.value().mix().test(stack));
	}

	void tick() {
		boolean burning = fire > 0, dirty = burning;
		if (burning) {
			fire--;
		}
		SmelterRecipe recipe = items.get(METAL).isEmpty() || items.get(MIX).isEmpty() ? null
				: recipes.getRecipeFor(new SmelterRecipe.Input(items.get(METAL), items.get(MIX)), level).map(RecipeHolder::value).orElse(null);
		if (recipe != null && !fits(recipe.result())) {
			recipe = null;
		}
		if (recipe != null && fire == 0) {
			dirty |= light();
		}
		if (recipe != null && fire > 0) {
			time = recipe.time();
			if (++progress >= time) {
				progress = 0;
				finish(recipe);
			}
			dirty = true;
		} else if (progress > 0) {
			progress = recipe == null ? 0 : Math.max(0, progress - 2);
			dirty = true;
		}
		if (burning != fire > 0) {
			level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SmelterBlock.LIT, fire > 0));
		}
		if (dirty) {
			setChanged();
		}
	}

	private boolean fits(ItemStack result) {
		ItemStack out = items.get(OUT);
		return out.isEmpty() || ItemStack.isSameItemSameComponents(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize();
	}

	private boolean light() {
		ItemStack stack = items.get(FUEL);
		fire = fireFull = fuel(stack);
		if (fire == 0) {
			return false;
		}
		var rest = stack.getItem().getCraftingRemainingItem();
		stack.shrink(1);
		if (stack.isEmpty() && rest != null) {
			items.set(FUEL, new ItemStack(rest)); // ember lava kembali jadi ember kosong
		}
		return true;
	}

	private void finish(SmelterRecipe recipe) {
		ItemStack out = items.get(OUT);
		if (out.isEmpty()) {
			items.set(OUT, recipe.result().copy());
		} else {
			out.grow(recipe.result().getCount());
		}
		items.get(METAL).shrink(recipe.metalCount());
		items.get(MIX).shrink(recipe.mixCount());
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return switch (slot) {
			case METAL -> isMetal(level, stack);
			case MIX -> isMix(level, stack);
			case FUEL -> fuel(stack) > 0;
			default -> false;
		};
	}

	/** Corong: atas = logam, samping = campuran dan bahan bakar, bawah = hasil. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.UP ? new int[] {METAL} : side == Direction.DOWN ? new int[] {OUT, FUEL} : new int[] {FUEL, MIX};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == OUT || slot == FUEL && fuel(stack) == 0;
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
		return Component.translatable("block.mineadd.smelter");
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new SmelterMenu(id, inventory, this, data);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, items, registries);
		tag.putIntArray("fire", new int[] {fire, fireFull, progress, time});
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items, registries);
		int[] saved = tag.getIntArray("fire").orElse(new int[0]).orElse(new int[0]);
		for (int i = 0; i < Math.min(DATA, saved.length); i++) {
			data.set(i, saved[i]);
		}
	}
}
