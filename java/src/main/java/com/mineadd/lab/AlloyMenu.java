package com.mineadd.lab;

import static com.mineadd.lab.AlloyBlockEntity.COOL;
import static com.mineadd.lab.AlloyBlockEntity.FILTER;
import static com.mineadd.lab.AlloyBlockEntity.FUEL;
import static com.mineadd.lab.AlloyBlockEntity.INPUTS;
import static com.mineadd.lab.AlloyBlockEntity.OUT;
import static com.mineadd.lab.AlloyBlockEntity.OUTPUTS;
import static com.mineadd.lab.AlloyBlockEntity.SIZE;
import static com.mineadd.lab.AlloyBlockEntity.SLAG;
import static com.mineadd.lab.AlloyBlockEntity.VALVE;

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

public class AlloyMenu extends LabMenu<AlloyRecipe.Input, AlloyRecipe> {
	public static final int OUT_X = 62, OUT_Y = 118;

	AlloyMenu(int id, Inventory bag) {
		this(id, bag, new SimpleContainer(SIZE), new SimpleContainerData(AlloyBlockEntity.DATA));
	}

	AlloyMenu(int id, Inventory bag, Container container, ContainerData data) {
		super(Lab.ALLOY_MENU, id, bag, container, data);
		for (int i = 0; i < INPUTS; i++) {
			addSlot(new Slot(container, i, BAG_X + i % 9 * 18, SIDE_Y + i / 9 * 18, Slot.Section.CONTAINER));
		}
		for (int i = FUEL; i <= SLAG; i++) {
			addSlot(new Only(i, SIDE_X, SIDE_Y + (i - FUEL) * SIDE_STEP));
		}
		for (int i = 0; i < OUTPUTS; i++) {
			addSlot(new Only(OUT + i, OUT_X + i * 18, OUT_Y));
		}
		addBag(bag);
	}

	@Override
	protected boolean accepts(int slot, ItemStack stack) {
		return AlloyBlockEntity.accepts(slot, stack);
	}

	/** Bahan paduan masuk ke kotak bahan; sisanya ke slot khususnya. Slot bahan yang sudah berisi benda sama didahulukan. */
	@Override
	protected int[] shiftOrder(ItemStack stack) {
		boolean part = LabRecipe.sorted(level, AlloyRecipe.TYPE).stream().anyMatch(r -> r.value().parts().stream().anyMatch(p -> p.ingredient().test(stack)));
		IntStream inputs = part ? IntStream.concat(IntStream.range(0, INPUTS).filter(i -> ItemStack.isSameItemSameComponents(container.getItem(i), stack)),
				IntStream.range(0, INPUTS).filter(i -> container.getItem(i).isEmpty())) : IntStream.empty();
		return IntStream.concat(inputs, IntStream.of(VALVE, FUEL, COOL, FILTER)).toArray();
	}

	@Override
	public RecipeType<AlloyRecipe> recipeType() {
		return AlloyRecipe.TYPE;
	}

	@Override
	protected void act(ServerPlayer player) {
		if (container instanceof AlloyBlockEntity smelter) {
			smelter.toggle(player);
		}
	}

	@Override
	public Ingredient wanted(AlloyRecipe recipe, int slot) {
		return slot < recipe.parts().size() ? recipe.parts().get(slot).ingredient() : null;
	}

	@Override
	protected int amount(AlloyRecipe recipe, int slot) {
		return recipe.parts().get(slot).count();
	}

	@Override
	public int fillable() {
		return INPUTS;
	}

	@Override
	public Note note() {
		return Note.values()[get(AlloyBlockEntity.D_NOTE)];
	}
}
