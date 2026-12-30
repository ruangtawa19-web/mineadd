package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.cooking.CookingStationBlockEntity;
import com.mineadd.cooking.CookingStationMenu;
import com.mineadd.cooking.FoodTag;
import com.mineadd.cooking.Kitchen;
import com.mineadd.cooking.Plan;
import com.mineadd.cooking.Quality;
import com.mineadd.cooking.StationRecipe;
import com.mineadd.cooking.Tool;
import com.mineadd.cooking.Upgrade;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Layar stasiun masak: grid, api dengan Perfect Zone, sifat bahan, alat, hasil, dan semua resep di kanan. Klik resep mengisi bahannya dari tas. */
public final class CookingStationScreen extends AbstractContainerScreen<CookingStationMenu> {
	private static final int GOLD = 0xFFF7DC84, DIM = 0xFF9AA2B8, DARK = 0xFF0B0C12, HOLE = 0xFF1C1F2B, LINE = 0xFF343A4D, GOOD = 0xFF74D86A, BAD = 0xFFF4715C;
	private static final int LIST = 222, LIST_TOP = 20, COLUMNS = 5, CELL = 18, FLAMES = 126, FLAME_TOP = 32, FLAME = 11, BAR = 126, BAR_TOP = 62, BAR_WIDE = 88;
	private static final int LEVELS = CookingStationBlockEntity.LEVELS, HEAT_FULL = LEVELS * CookingStationBlockEntity.STEP + CookingStationBlockEntity.STEP;
	private List<StationRecipe> recipes = List.of();
	/** Resep yang diklik terakhir: bahan yang masih kurang digambar samar di grid. */
	private StationRecipe picked;
	private Plan plan;
	private Button cook, level;

	public CookingStationScreen(CookingStationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = 320;
		imageHeight = 224;
	}

	@Override
	protected void init() {
		super.init();
		recipes = StationRecipe.all(minecraft.level);
		cook = addRenderableWidget(Button.builder(Component.empty(), b -> press(CookingStationMenu.COOK)).bounds(leftPos + 176, topPos + 196, 40, 20).build());
		level = addRenderableWidget(Button.builder(Component.empty(), b -> minecraft.setScreen(new UpgradeScreen(this, menu))).bounds(leftPos + 176, topPos + 172, 40, 20)
				.tooltip(Tooltip.create(Component.translatable("mineadd.station.upgrade.tip"))).build());
		containerTick();
	}

	private void press(int button) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
	}

	@Override
	protected void containerTick() {
		plan = menu.plan();
		cook.active = menu.cooking() || plan != null && plan.ready() && !menu.slots.get(CookingStationBlockEntity.OUT).hasItem()
				&& (menu.fire() > 0 || menu.slots.get(CookingStationBlockEntity.FUEL).hasItem());
		cook.setMessage(Component.translatable(menu.cooking() ? "mineadd.station.stop" : "mineadd.station.cook"));
		level.setMessage(Component.translatable("mineadd.station.level.short", menu.level()));
	}

	/** Bahan yang boleh diganti ditampilkan bergantian. */
	private static ItemStack shown(Ingredient ingredient) {
		ItemStack[] all = ingredient.getItems();
		return all.length == 0 ? ItemStack.EMPTY : all[(int) (Util.getMillis() / 1200 % all.length)];
	}

	private static void ghost(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
		g.renderFakeItem(stack, x, y);
		g.pose().pushPose();
		g.pose().translate(0, 0, 200);
		g.fill(x, y, x + 16, y + 16, 0xB01C1F2B);
		g.pose().popPose();
	}

	@Override
	protected void renderBg(GuiGraphicsExtractor g, float partial, int mouseX, int mouseY) {
		int x = leftPos, y = topPos;
		g.blitSprite(Mineadd.id("panel"), x, y, imageWidth, imageHeight);
		g.fill(x + LIST - 5, y + 18, x + LIST - 4, y + imageHeight - 8, LINE);
		for (Slot slot : menu.slots) {
			g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, slot.index == CookingStationBlockEntity.OUT ? 0xFFE0B04E : DARK);
			g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, HOLE);
		}
		// Stasiunnya sendiri, di antara grid dan pengatur api
		g.pose().pushPose();
		g.pose().translate(x + 73, y + 18, 0);
		g.pose().scale(2.6f, 2.6f, 1);
		g.renderFakeItem(new ItemStack(Kitchen.STATION_ITEM), 0, 0);
		g.pose().popPose();
		int high = Math.round(16 * menu.fire());
		g.fill(x + 98, y + 59, x + 103, y + 77, DARK);
		g.fillGradient(x + 99, y + 76 - high, x + 102, y + 76, 0xFFFFC25A, 0xFFC2431B);
		stove(g, x, y);
		ghosts(g, x, y);
		tags(g, x + 10, y + 82);
		result(g, x, y);
		list(g, x, y, mouseX, mouseY);
	}

	private int along(int heat) {
		return Math.round(Math.clamp(heat, 0, HEAT_FULL) * (BAR_WIDE - 2f) / HEAT_FULL);
	}

	/** Delapan api yang bisa diklik, lalu jarum panas di atas zona hijau. */
	private void stove(GuiGraphicsExtractor g, int x, int y) {
		for (int i = 0; i < LEVELS; i++) {
			g.blitSprite(Mineadd.id(i < menu.knob() ? "kitchen/flame" : "kitchen/flame_off"), x + FLAMES + i * FLAME, y + FLAME_TOP, 9, 12);
		}
		int left = x + BAR + 1, top = y + BAR_TOP;
		g.fill(left - 1, top - 1, left + BAR_WIDE - 1, top + 8, DARK);
		g.fill(left, top, left + BAR_WIDE - 2, top + 7, HOLE);
		if (plan != null) {
			int zone = plan.heat() * CookingStationBlockEntity.STEP, from = along(zone - Upgrade.zone(menu.level())), to = along(zone + Upgrade.zone(menu.level()));
			g.fill(left, top, left + from, top + 7, 0xFF26405C);
			g.fill(left + to, top, left + BAR_WIDE - 2, top + 7, 0xFF6A2018);
			g.fillGradient(left + from, top, left + to, top + 7, 0xFF8FE87A, 0xFF3A9A3E);
		}
		int needle = left + along(menu.heat());
		g.fill(needle - 2, top - 2, needle + 2, top + 9, DARK);
		g.fill(needle - 1, top - 1, needle + 1, top + 8, 0xFFFFFFFF);
	}

	private void ghosts(GuiGraphicsExtractor g, int x, int y) {
		for (Tool tool : Tool.values()) {
			Slot slot = menu.slots.get(CookingStationBlockEntity.TOOLS + tool.ordinal());
			if (!slot.hasItem()) {
				ghost(g, new ItemStack(Kitchen.tools().get(tool.ordinal())), x + slot.x, y + slot.y);
				if (plan != null && plan.missing().contains(tool) || plan == null && picked != null && picked.tools().contains(tool)) {
					g.renderOutline(x + slot.x - 1, y + slot.y - 1, 18, 18, BAD);
				}
			}
		}
		if (picked != null && plan == null) {
			for (int i = 0; i < picked.parts().size(); i++) {
				Slot slot = menu.slots.get(i);
				if (!slot.hasItem()) {
					ghost(g, shown(picked.parts().get(i)), x + slot.x, y + slot.y);
				}
			}
		}
	}

	private void tags(GuiGraphicsExtractor g, int x, int y) {
		int[] count = FoodTag.count(menu.slots.subList(0, CookingStationBlockEntity.GRID).stream().map(Slot::getItem).toList());
		for (FoodTag tag : FoodTag.values()) {
			int row = y + tag.ordinal() * 10, n = Math.min(FoodTag.FULL, count[tag.ordinal()]);
			g.drawString(font, tag.title(), x, row, n == 0 ? DIM : tag.color);
			for (int i = 0; i < FoodTag.FULL; i++) {
				g.fill(x + 48 + i * 8, row + 1, x + 55 + i * 8, row + 7, DARK);
				g.fill(x + 49 + i * 8, row + 2, x + 54 + i * 8, row + 6, i < n ? tag.color : HOLE);
			}
		}
	}

	private void result(GuiGraphicsExtractor g, int x, int y) {
		int left = x + 92, top = y + 114;
		g.fill(left, top, left + 97, top + 21, DARK);
		Slot out = menu.slots.get(CookingStationBlockEntity.OUT);
		Component name = Component.translatable("mineadd.station.unknown"), note = Component.translatable("mineadd.station.no_plan");
		int tint = DIM;
		if (out.hasItem()) {
			name = out.getItem().getHoverName();
			note = out.getItem().is(Kitchen.BURNT_DISH) ? Quality.title(Quality.BURNT) : Quality.title(Quality.of(out.getItem()));
		} else if (plan != null) {
			name = plan.dish().getHoverName();
			if (!plan.ready()) {
				note = Component.translatable("mineadd.station.need", plan.missing().stream().map(t -> t.title().getString()).collect(Collectors.joining(", ")));
				tint = BAD;
			} else if (menu.cooking()) {
				int off = menu.heat() - plan.heat() * CookingStationBlockEntity.STEP;
				boolean fine = Math.abs(off) <= Upgrade.zone(menu.level());
				note = fine ? Quality.title(menu.quality()) : Component.translatable(off < 0 ? "mineadd.station.cold" : "mineadd.station.hot");
				tint = off < 0 ? 0xFF58A9DC : BAD;
			} else {
				note = Component.translatable("mineadd.station.portions", plan.dish().getCount() * plan.portions());
				tint = GOOD;
			}
			if (!out.hasItem()) {
				ghost(g, plan.dish(), x + out.x, y + out.y);
			}
			g.fill(left, top + 20, left + Math.round(97f * Math.min(1f, (float) menu.progress() / Upgrade.time(menu.level(), plan.time()))), top + 21, GOLD);
		}
		fit(g, name, left + 3, top + 2, GOLD);
		fit(g, note, left + 3, top + 11, tint);
	}

	/** Tulisan yang kepanjangan dipotong dengan titik-titik. */
	private void fit(GuiGraphicsExtractor g, Component text, int x, int y, int color) {
		String all = text.getString();
		if (font.width(text) > 92) {
			text = Component.literal(font.plainSubstrByWidth(all, 86) + "...").withStyle(text.getStyle());
		}
		g.drawString(font, text, x, y, color);
	}

	private void list(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
		for (int i = 0; i < recipes.size(); i++) {
			int cx = x + LIST + i % COLUMNS * CELL, cy = y + LIST_TOP + i / COLUMNS * CELL;
			boolean over = recipeAt(mouseX, mouseY) == i;
			g.fill(cx, cy, cx + 17, cy + 17, recipes.get(i) == picked ? 0xFF8A6A2C : over ? LINE : HOLE);
			g.renderFakeItem(recipes.get(i).result(), cx, cy);
		}
	}

	private int recipeAt(double mouseX, double mouseY) {
		int cx = (int) mouseX - leftPos - LIST, cy = (int) mouseY - topPos - LIST_TOP;
		if (cx < 0 || cy < 0 || cx >= COLUMNS * CELL) {
			return -1;
		}
		int i = cy / CELL * COLUMNS + cx / CELL;
		return i < recipes.size() ? i : -1;
	}

	private int flameAt(double mouseX, double mouseY) {
		int fx = (int) mouseX - leftPos - FLAMES, fy = (int) mouseY - topPos - FLAME_TOP;
		return fx >= 0 && fy >= -2 && fx < LEVELS * FLAME && fy < 14 ? fx / FLAME + 1 : 0;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		int flame = flameAt(mouseX, mouseY), recipe = recipeAt(mouseX, mouseY);
		if (flame > 0) {
			press(flame);
			return true;
		}
		if (recipe >= 0) {
			picked = recipes.get(recipe);
			press(CookingStationMenu.FILL + recipe * 2 + (Screen.hasShiftDown() ? 1 : 0));
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	/** Roda tetikus di atas pengatur api menggeser satu tingkat, supaya mata tetap di jarumnya. */
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double sideways, double up) {
		if (up != 0 && mouseX >= leftPos + FLAMES && mouseX < leftPos + FLAMES + BAR_WIDE && mouseY >= topPos + 18 && mouseY < topPos + 78) {
			press(Math.clamp(menu.knob() + (up > 0 ? 1 : -1), 1, LEVELS));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, sideways, up);
	}

	@Override
	protected void renderLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		g.drawString(font, Fonts.name(title), 8, 7, GOLD);
		g.drawString(font, Component.translatable("mineadd.station.heat"), FLAMES, 21, DIM);
		g.drawString(font, Component.translatable("mineadd.station.zone"), FLAMES, 50, plan == null ? DIM : GOOD);
		g.drawString(font, Component.translatable("mineadd.station.tools"), 92, 80, DIM);
		g.drawString(font, Component.translatable("mineadd.station.recipes"), LIST, 8, DIM);
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		renderTooltip(g, mouseX, mouseY);
		int i = recipeAt(mouseX, mouseY);
		if (i >= 0) {
			g.renderComponentTooltip(font, about(recipes.get(i)), mouseX, mouseY);
		} else if (flameAt(mouseX, mouseY) > 0) {
			g.renderTooltip(font, font.split(Component.translatable("mineadd.station.heat.tip"), 170), mouseX, mouseY);
		}
		for (Tool tool : Tool.values()) {
			Slot slot = menu.slots.get(CookingStationBlockEntity.TOOLS + tool.ordinal());
			if (slot == hoveredSlot && !slot.hasItem()) {
				g.renderTooltip(font, tool.title(), mouseX, mouseY);
			}
		}
	}

	/** Bahan yang ada di tas atau grid berwarna hijau, yang belum ada merah. */
	private List<Component> about(StationRecipe recipe) {
		List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, recipe.result()));
		for (Ingredient part : recipe.parts()) {
			boolean have = menu.slots.stream().anyMatch(s -> part.test(s.getItem()));
			lines.add(Component.literal(have ? "+ " : "- ").append(shown(part).getHoverName()).withStyle(have ? ChatFormatting.GREEN : ChatFormatting.RED));
		}
		MutableComponent tools = Component.empty();
		for (Tool tool : recipe.tools()) {
			tools.append(tools.getSiblings().isEmpty() ? "" : ", ").append(tool.title());
		}
		lines.add(Component.translatable("mineadd.station.uses", tools, recipe.heat()).withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("mineadd.station.fill", Upgrade.batch(menu.level())).withStyle(ChatFormatting.DARK_GRAY));
		return lines;
	}
}
