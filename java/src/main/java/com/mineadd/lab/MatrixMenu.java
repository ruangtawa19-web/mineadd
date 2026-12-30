package com.mineadd.lab;

import java.util.stream.IntStream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;

public class MatrixMenu extends LabMenu<Grid, MatrixRecipe> {
	public static final int OUT_X = 258, OUT_Y = 188;
	public final int side, cells;

	MatrixMenu(int id, Inventory bag, int side) {
		this(id, bag, side, new SimpleContainer(side * side + MatrixBlockEntity.EXTRA), new SimpleContainerData(MatrixBlockEntity.DATA));
	}

	MatrixMenu(int id, Inventory bag, int side, Container container, ContainerData data) {
		super(side > 5 ? Lab.MASTER_MENU : Lab.MEGA_MENU, id, bag, container, data);
		this.side = side;
		cells = side * side;
		int left = BAG_X + (162 - side * 18) / 2, top = 18 + (126 - side * 18) / 2;
		for (int i = 0; i < cells; i++) {
			addSlot(new Slot(container, i, left + i % side * 18, top + i / side * 18, Slot.Section.CONTAINER));
		}
		for (int i = 0; i < MatrixBlockEntity.OUT; i++) {
			addSlot(new Only(cells + i, SIDE_X, SIDE_Y + i * SIDE_STEP));
		}
		addSlot(new Only(cells + MatrixBlockEntity.OUT, OUT_X, OUT_Y));
		addBag(bag);
	}

	@Override
	protected boolean accepts(int slot, ItemStack stack) {
		return MatrixBlockEntity.accepts(slot - cells, stack);
	}

	/** Yang punya satu tempat khusus dulu; bahan berunsur mengisi katalis lalu energi. Grid diisi dengan tangan atau dari daftar resep. */
	@Override
	protected int[] shiftOrder(ItemStack stack) {
		return IntStream.of(MatrixBlockEntity.TOOL, MatrixBlockEntity.RUNE, MatrixBlockEntity.SPELL, MatrixBlockEntity.ENERGY, MatrixBlockEntity.CATALYST, MatrixBlockEntity.MODIFIER).map(i -> cells + i).toArray();
	}

	@Override
	public RecipeType<MatrixRecipe> recipeType() {
		return MatrixRecipe.TYPE;
	}

	@Override
	protected void act(ServerPlayer player) {
		if (container instanceof MatrixBlockEntity matrix) {
			matrix.experiment(player);
		}
	}

	@Override
	public Ingredient wanted(MatrixRecipe recipe, int slot) {
		return recipe.centered(side, slot);
	}

	@Override
	protected int amount(MatrixRecipe recipe, int slot) {
		return 1;
	}

	@Override
	public int fillable() {
		return cells;
	}

	@Override
	public boolean fits(MatrixRecipe recipe) {
		return recipe.size() <= side;
	}

	public int capacity() {
		return MatrixBlockEntity.capacity(side);
	}

	@Override
	public Note note() {
		return Note.values()[get(MatrixBlockEntity.D_NOTE)];
	}
}
