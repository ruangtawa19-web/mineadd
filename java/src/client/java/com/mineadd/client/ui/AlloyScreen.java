package com.mineadd.client.ui;

import net.minecraft.client.gui.GuiPipeline;
import static com.mineadd.lab.AlloyBlockEntity.D_CLOSE;
import static com.mineadd.lab.AlloyBlockEntity.D_ENERGY;
import static com.mineadd.lab.AlloyBlockEntity.D_POLLUTION;
import static com.mineadd.lab.AlloyBlockEntity.D_PRESSURE;
import static com.mineadd.lab.AlloyBlockEntity.D_PROGRESS;
import static com.mineadd.lab.AlloyBlockEntity.D_RECIPE;
import static com.mineadd.lab.AlloyBlockEntity.D_RUNNING;
import static com.mineadd.lab.AlloyBlockEntity.D_STABLE;
import static com.mineadd.lab.AlloyBlockEntity.D_TEMP;

import com.mineadd.lab.AlloyBlockEntity;
import com.mineadd.lab.AlloyMenu;
import com.mineadd.lab.AlloyRecipe;
import com.mineadd.lab.Lab;
import com.mineadd.lab.LabMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Tungku Paduan Arkana: 18 kotak bahan, ukuran tungku, dan slot penjaganya. */
public final class AlloyScreen extends LabScreen<AlloyRecipe.Input, AlloyRecipe, AlloyMenu> {
	private static final String[] SLOTS = {"fuel", "cooling", "exhaust", "valve", "slag"};
	private static final int BAR_X = 62, BAR_WIDE = 108;

	public AlloyScreen(AlloyMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	protected void drawStation(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		int x = leftPos, y = topPos, temp = menu.get(D_TEMP);
		RecipeHolder<AlloyRecipe> recipe = numbered(menu.get(D_RECIPE));
		g.blitSprite(GuiPipeline.TEXTURED, art("inset"), x + 7, y + 58, 52, 52);
		g.pose().pushMatrix();
		g.pose().translate(x + 9, y + 60);
		g.pose().scale(3, 3);
		g.fakeItem(new ItemStack(Lab.ALLOY_SMELTER), 0, 0);
		g.pose().popMatrix();
		Component heat = Component.literal(temp + "°C");
		g.text(font, heat, x + 33 - font.width(heat) / 2, y + 114, temp < 600 ? INK : temp < 1500 ? 0xFFA8480C : RED, false);
		if (recipe != null && known(recipe)) {
			Component needs = Component.translatable("mineadd.lab.heat", recipe.value().heat());
			small(g, needs, x + 33 - Math.round(font.width(needs) * 0.375f), y + 124, DIM);
		}
		bar(g, x + BAR_X, y + 59, BAR_WIDE, "pressure", menu.get(D_PRESSURE), menu.get(D_PRESSURE) < 50 ? 0xFF2F78B8 : 0xFFB83A2A, menu.get(D_PRESSURE) + "%");
		bar(g, x + BAR_X, y + 69, BAR_WIDE, "stability", menu.get(D_STABLE), menu.get(D_STABLE) >= 60 ? 0xFF3F9A4E : 0xFFB83A2A, menu.get(D_STABLE) + "%");
		bar(g, x + BAR_X, y + 79, BAR_WIDE, "fire", menu.get(D_ENERGY), 0xFFC2641B, menu.get(D_ENERGY) + "%");
		bar(g, x + BAR_X, y + 89, BAR_WIDE, "pollution", menu.get(D_POLLUTION), menu.get(D_POLLUTION) < 50 ? 0xFF6A7A3A : 0xFFB83A2A, menu.get(D_POLLUTION) + "%");
		boolean running = menu.get(D_RUNNING) == 1;
		int done = running ? menu.get(D_PROGRESS) : menu.get(D_CLOSE);
		bar(g, x + BAR_X, y + 99, BAR_WIDE, running ? "progress" : "mixture", done, 0xFF7A44C8, done + "%");
		for (int i = 0; i < SLOTS.length; i++) {
			int row = y + LabMenu.SIDE_Y + i * LabMenu.SIDE_STEP;
			small(g, Component.translatable("mineadd.lab.slot." + SLOTS[i]), x + LabMenu.SIDE_X + 21, row, PURPLE);
			ItemStack in = menu.slots.get(AlloyBlockEntity.FUEL + i).getItem();
			g.text(font, fit(in.isEmpty() ? Component.literal("-") : in.getHoverName(), RIGHT_WIDE - 21), x + LabMenu.SIDE_X + 21, row + 8, INK, false);
		}
		result(g, recipe, x + RIGHT, y + 122, RIGHT_WIDE);
		if (recipe != null && known(recipe)) {
			g.pose().pushMatrix();
			g.pose().translate(x + RIGHT + RIGHT_WIDE / 2 - 16, y + 152);
			g.pose().scale(2, 2);
			g.fakeItem(recipe.value().result(), 0, 0);
			g.pose().popMatrix();
			g.text(font, "x" + recipe.value().result().getCount(), x + RIGHT + RIGHT_WIDE / 2 + 18, y + 176, INK, false);
		}
	}

	@Override
	protected String ghost(int slot) {
		int extra = slot - AlloyBlockEntity.FUEL;
		return extra >= 0 && extra < SLOTS.length ? SLOTS[extra] : null;
	}

	@Override
	protected boolean output(int slot) {
		return slot >= AlloyBlockEntity.OUT;
	}

	@Override
	protected Component action() {
		return Component.translatable(menu.get(D_RUNNING) == 1 ? "mineadd.lab.stop" : "mineadd.lab.begin");
	}

	@Override
	protected void describe(AlloyRecipe recipe, List<Component> lines) {
		lines.add(Component.translatable("mineadd.lab.info.heat", recipe.heat(), recipe.time() / 20));
		lines.add(Component.translatable("mineadd.lab.info.alloy", recipe.pressure(), recipe.pollution()));
	}

	@Override
	protected String guide() {
		return "alloy";
	}
}
