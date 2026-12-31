package com.mineadd.client.ui;

import com.mineadd.lab.Grid;
import net.minecraft.client.gui.GuiPipeline;
import static com.mineadd.lab.MatrixBlockEntity.D_BONUS;
import static com.mineadd.lab.MatrixBlockEntity.D_COST;
import static com.mineadd.lab.MatrixBlockEntity.D_ENERGY;
import static com.mineadd.lab.MatrixBlockEntity.D_MATERIALS;
import static com.mineadd.lab.MatrixBlockEntity.D_PLACE;
import static com.mineadd.lab.MatrixBlockEntity.D_RECIPE;
import static com.mineadd.lab.MatrixBlockEntity.D_SHAPE;
import static com.mineadd.lab.MatrixBlockEntity.D_STABLE;

import com.mineadd.lab.LabMenu;
import com.mineadd.lab.MatrixMenu;
import com.mineadd.lab.MatrixRecipe;
import com.mineadd.lab.Support;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Meja racik 5x5 dan 7x7: seret bahan ke kotaknya, lihat barnya mendekat, lalu Eksperimen. */
public final class MatrixScreen extends LabScreen<Grid, MatrixRecipe, MatrixMenu> {
	private static final String[] SLOTS = {"spell", "rune", "catalyst", "tool", "modifier", "energy"};
	private static final int BARS = 134;

	public MatrixScreen(MatrixMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	protected void drawStation(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		int x = leftPos, y = topPos;
		g.blitSprite(GuiPipeline.TEXTURED, art("inset"), x + menu.slots.getFirst().x - 4, y + menu.slots.getFirst().y - 4, menu.side * 18 + 6, menu.side * 18 + 6);
		for (int i = 0; i < SLOTS.length; i++) {
			int row = y + LabMenu.SIDE_Y + i * LabMenu.SIDE_STEP;
			small(g, Component.translatable("mineadd.lab.slot." + SLOTS[i]), x + LabMenu.SIDE_X + 21, row, PURPLE);
			ItemStack in = menu.slots.get(menu.cells + i).getItem();
			Component text = i == SLOTS.length - 1 ? Component.literal(menu.get(D_ENERGY) + "/" + menu.capacity()) : in.isEmpty() ? Component.literal("-") : in.getHoverName();
			g.text(font, fit(text, RIGHT_WIDE - 21), x + LabMenu.SIDE_X + 21, row + 8, INK, false);
		}
		int left = x + RIGHT;
		bar(g, left, y + BARS, RIGHT_WIDE, "stability", menu.get(D_STABLE), 0xFF3F9A4E, menu.get(D_RECIPE) == 0 ? "?" : menu.get(D_STABLE) + "%");
		bar(g, left, y + BARS + 10, RIGHT_WIDE, "compatibility", menu.get(D_PLACE), 0xFF7A44C8, menu.get(D_PLACE) + "%");
		bar(g, left, y + BARS + 20, RIGHT_WIDE, "materials", menu.get(D_MATERIALS), 0xFFB07A2A, menu.get(D_MATERIALS) + "%");
		bar(g, left, y + BARS + 30, RIGHT_WIDE, "magic", menu.get(D_BONUS) * 100 / Support.MOST, 0xFF2F78B8, "+" + menu.get(D_BONUS) + "%");
		bar(g, left, y + BARS + 40, RIGHT_WIDE, "shape", menu.get(D_SHAPE), 0xFF6A6876, menu.get(D_SHAPE) + "%");
		result(g, numbered(menu.get(D_RECIPE)), x + RIGHT, y + 186, 78);
	}

	@Override
	protected String ghost(int slot) {
		int extra = slot - menu.cells;
		return extra >= 0 && extra < SLOTS.length ? SLOTS[extra] : null;
	}

	@Override
	protected boolean output(int slot) {
		return slot == menu.cells + SLOTS.length;
	}

	@Override
	protected Component action() {
		return Component.translatable("mineadd.lab.experiment", menu.get(D_COST));
	}

	@Override
	protected void describe(MatrixRecipe recipe, List<Component> lines) {
		lines.add(Component.translatable("mineadd.lab.info.matrix", recipe.stability(), recipe.energy()));
	}

	@Override
	protected String guide() {
		return "matrix";
	}
}
