package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.metal.SmelterBlockEntity;
import com.mineadd.metal.SmelterMenu;
import com.mineadd.metal.SmelterRecipe;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Layar Tungku Lebur. Daftar semua resepnya selalu terlihat di kanan. */
public final class SmelterScreen extends AbstractContainerScreen<SmelterMenu> {
	private static final int LIST = 178, ROW = 17, GOLD = 0xFFF7DC84, DIM = 0xFF9AA2B8, DARK = 0xFF0B0C12, HOLE = 0xFF1C1F2B;
	private List<SmelterRecipe> recipes = List.of();

	public SmelterScreen(SmelterMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = 272;
		imageHeight = 196;
	}

	@Override
	protected void init() {
		super.init();
		// Yang paling cepat dilebur di atas: besi, emas, tembaga, lalu logam langka
		recipes = minecraft.level.getRecipeManager().getAllRecipesFor(SmelterRecipe.TYPE).stream()
				.sorted(Comparator.<RecipeHolder<SmelterRecipe>>comparingInt(r -> r.value().time()).thenComparing(RecipeHolder::id)).map(RecipeHolder::value).toList();
	}

	@Override
	protected void renderBg(GuiGraphicsExtractor g, float partial, int mouseX, int mouseY) {
		int x = leftPos, y = topPos;
		g.blitSprite(Mineadd.id("panel"), x, y, imageWidth, imageHeight);
		g.fill(x + LIST - 4, y + 18, x + LIST - 3, y + imageHeight - 8, 0xFF343A4D);
		for (Slot slot : menu.slots) {
			boolean out = slot.index == SmelterBlockEntity.OUT;
			g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, out ? 0xFFE0B04E : DARK);
			g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, HOLE);
		}
		// Api: bar tegak di kiri bahan bakar. Kemajuan: logam cair mengalir ke hasil
		int high = Math.round(16 * menu.fire()), wide = Math.round(38 * menu.progress());
		g.fill(x + 41, y + 57, x + 46, y + 75, DARK);
		g.fillGradient(x + 42, y + 74 - high, x + 45, y + 74, 0xFFFFC25A, 0xFFC2431B);
		g.fill(x + 81, y + 45, x + 121, y + 51, DARK);
		g.fill(x + 82, y + 46, x + 82 + wide, y + 50, 0xFFF0812B);
		g.fill(x + 82, y + 46, x + 82 + wide, y + 47, 0xFFFFC25A);
		for (int i = 0; i < recipes.size(); i++) {
			SmelterRecipe r = recipes.get(i);
			int row = y + 20 + i * ROW;
			icon(g, shown(r.metal(), r.metalCount()), x + LIST + 2, row);
			g.drawString(font, "+", x + LIST + 22, row + 4, DIM);
			icon(g, shown(r.mix(), r.mixCount()), x + LIST + 30, row);
			g.drawString(font, ">", x + LIST + 52, row + 4, GOLD);
			icon(g, r.result(), x + LIST + 62, row);
		}
	}

	/** Bahan yang boleh diganti (batu bara atau arang) ditampilkan bergantian. */
	private static ItemStack shown(Ingredient ingredient, int count) {
		ItemStack[] all = ingredient.getItems();
		return all.length == 0 ? ItemStack.EMPTY : all[(int) (Util.getMillis() / 1200 % all.length)].copyWithCount(count);
	}

	private void icon(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
		g.renderItem(stack, x, y);
		g.renderItemDecorations(font, stack, x, y);
	}

	@Override
	protected void renderLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		g.drawString(font, Fonts.name(title), 8, 7, GOLD);
		g.drawString(font, playerInventoryTitle, 8, 79, DIM);
		g.drawString(font, Component.translatable("mineadd.smelter.recipes"), LIST + 2, 7, DIM);
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		renderTooltip(g, mouseX, mouseY);
		int row = (mouseY - topPos - 20) / ROW, left = mouseX - leftPos - LIST;
		if (mouseY >= topPos + 20 && row < recipes.size() && left >= 2 && left < 78) {
			SmelterRecipe r = recipes.get(row);
			ItemStack over = left < 20 ? shown(r.metal(), 1) : left >= 30 && left < 48 ? shown(r.mix(), 1) : left >= 62 ? r.result() : ItemStack.EMPTY;
			if (!over.isEmpty()) {
				g.renderTooltip(font, over, mouseX, mouseY);
			}
		}
	}
}
