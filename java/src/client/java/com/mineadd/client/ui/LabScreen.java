package com.mineadd.client.ui;

import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.lab.LabBook;
import com.mineadd.lab.LabMenu;
import com.mineadd.lab.LabRecipe;
import com.mineadd.lab.Note;
import com.mineadd.registry.ModParticles.Element;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Layar batu ketiga stasiun racik. Kiri: daftar resep, catatan eksperimen, dan panduan. Tengah dan kanan diisi {@link MatrixScreen} dan {@link AlloyScreen}. */
public abstract class LabScreen<I extends RecipeInput, R extends LabRecipe<I>, M extends LabMenu<I, R>> extends AbstractContainerScreen<M> {
	static final int WIDE = 284, HIGH = 236, SIDE = 112, GAP = 2, RIGHT = LabMenu.SIDE_X - 1, RIGHT_WIDE = 100;
	static final int PURPLE = 0xFF4F2486, INK = 0xFF24222C, DIM = 0xFF55535F, PALE = 0xFFE6E4EE, RED = 0xFF9A1C1C, GREEN = 0xFF17602A;
	private static final int ICONS = 5, CELL = 20, LIST_Y = 38, BUTTON_Y = 209, BUTTON_HIGH = 19, GUIDE_PAGES = 4;
	private static final String[] TABS = {"recipes", "log", "guide"};

	/** Milik pemain ini, dikirim server. */
	static LabBook.Data book = new LabBook.Data(java.util.Set.of(), java.util.Set.of(), List.of());
	private static int tab;

	protected List<RecipeHolder<R>> recipes = List.of();
	/** Resep yang terakhir dipilih; bahan yang belum terisi tampil samar di kotaknya. */
	protected RecipeHolder<R> chosen;
	private int page;

	protected LabScreen(M menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDE, HIGH);
	}

	public static void receive(LabBook.Data data) {
		book = data;
	}

	public static void clear() {
		book = new LabBook.Data(java.util.Set.of(), java.util.Set.of(), List.of());
	}

	/** Gambar bagian tengah dan kolom kanan, sebelum slotnya. */
	protected abstract void drawStation(GuiGraphicsExtractor g, int mouseX, int mouseY);

	/** Nama gambar samar untuk slot pendukung, null untuk kotak biasa. */
	protected abstract String ghost(int slot);

	/** Kunci bahasa untuk slot pendukung: mineadd.lab.slot.<nama> dan .tip. */
	protected String slotKey(int slot) {
		return "mineadd.lab.slot." + ghost(slot);
	}

	protected abstract Component action();

	protected abstract void describe(R recipe, List<Component> lines);

	protected abstract String guide();

	/** Slot hasil, bingkainya emas. */
	protected abstract boolean output(int slot);

	@Override
	protected void init() {
		super.init();
		if (roomy()) {
			leftPos = (width - WIDE - SIDE - GAP) / 2 + SIDE + GAP;
			updateSlotWidgets(); // kotaknya sudah dibuat di tempat bawaan
		}
		recipes = LabRecipe.sorted(minecraft.level, menu.recipeType());
	}

	/** Jendela yang sempit hanya menampilkan stasiunnya. */
	private boolean roomy() {
		return width >= WIDE + SIDE + GAP;
	}

	protected boolean known(RecipeHolder<R> recipe) {
		return recipe.value().known() || book.known().contains(recipe.id().identifier());
	}

	private List<RecipeHolder<R>> listed() {
		return recipes.stream().filter(r -> menu.fits(r.value())).toList();
	}

	static Identifier art(String name) {
		return Mineadd.id("lab/" + name);
	}

	static Component element(Element element) {
		return Component.translatable("mineadd.element." + element.name().toLowerCase(Locale.ROOT));
	}

	// ---- Gambar ----

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		super.extractBackground(g);
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		g.blitSprite(GuiPipeline.TEXTURED, art("panel"), leftPos, topPos, WIDE, HIGH);
		drawStation(g, mouseX, mouseY);
		for (Slot slot : menu.slots) {
			String ghost = slot.index < own() ? ghost(slot.index) : null;
			g.blitSprite(GuiPipeline.TEXTURED, art(slot.index < own() && output(slot.index) ? "slot_out" : ghost != null ? "slot_core" : "slot"), leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18);
			if (ghost != null && !slot.hasItem()) {
				g.blitSprite(GuiPipeline.TEXTURED, art(ghost), leftPos + slot.x, topPos + slot.y, 16, 16);
			}
			Ingredient want = chosen == null || slot.index >= menu.fillable() || slot.hasItem() ? null : menu.wanted(chosen.value(), slot.index);
			if (want != null) {
				faded(g, Shown.of(want), leftPos + slot.x, topPos + slot.y);
			}
		}
		boolean over = overButton(mouseX, mouseY);
		g.blitSprite(GuiPipeline.TEXTURED, art(over ? "button_on" : "button"), leftPos + RIGHT, topPos + BUTTON_Y, RIGHT_WIDE, BUTTON_HIGH);
		g.centeredText(font, action(), leftPos + RIGHT + RIGHT_WIDE / 2, topPos + BUTTON_Y + 6, 0xFFFFFFFF);
		if (roomy()) {
			book(g, mouseX, mouseY);
		}
	}

	private int own() {
		return menu.slots.size() - 36;
	}

	/** Benda samar: petunjuk letak bahan. */
	static void faded(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
		g.fakeItem(stack, x, y);
		g.pose().pushMatrix();
		g.fill(x, y, x + 16, y + 16, 0xA0383742);
		g.pose().popMatrix();
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g) {
		g.text(font, title, 8, 6, PURPLE, false);
		if (menu.note() != Note.NONE) {
			Component note = Component.translatable("mineadd.lab.note." + menu.note().name().toLowerCase(Locale.ROOT));
			g.text(font, note, WIDE - 8 - font.width(note), 6, menu.note().bad() ? RED : GREEN, false);
		}
	}

	/** Bar dengan nama dan angkanya di dalam. */
	protected void bar(GuiGraphicsExtractor g, int x, int y, int wide, String name, int percent, int color, String value) {
		g.fill(x, y, x + wide, y + 9, 0xFF17161C);
		int fill = (wide - 2) * Math.clamp(percent, 0, 100) / 100;
		g.fill(x + 1, y + 1, x + 1 + fill, y + 8, color);
		g.fill(x + 1, y + 1, x + 1 + fill, y + 2, 0x50FFFFFF);
		small(g, Component.translatable("mineadd.lab.bar." + name), x + 3, y + 2, 0xFFFFFFFF);
		small(g, Component.literal(value), x + wide - 3 - Math.round(font.width(value) * 0.75f), y + 2, 0xFFFFFFFF);
	}

	/** Tulisan tiga perempat ukuran, untuk tempat yang sempit. */
	protected void small(GuiGraphicsExtractor g, Component text, int x, int y, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(0.75f, 0.75f);
		g.text(font, text, 0, 0, color, color == 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	/** Potong supaya muat. */
	protected Component fit(Component text, int wide) {
		String all = text.getString();
		return font.width(all) <= wide ? text : Component.literal(font.plainSubstrByWidth(all, wide - font.width("..")) + "..");
	}

	/** Hasil yang akan jadi: tanda tanya selama resepnya belum dikenal. */
	protected void result(GuiGraphicsExtractor g, RecipeHolder<R> recipe, int x, int y, int wide) {
		boolean clear = recipe != null && known(recipe);
		g.text(font, Component.translatable("mineadd.lab.result"), x, y, PURPLE, false);
		Component name = clear ? recipe.value().result().getHoverName() : Component.translatable(recipe == null ? empty() ? "mineadd.lab.note.empty" : "mineadd.lab.nothing" : "mineadd.lab.unknown");
		List<FormattedCharSequence> lines = font.split(name, Math.round(wide / 0.75f));
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			g.pose().pushMatrix();
			g.pose().translate(x, y + 10 + i * 7);
			g.pose().scale(0.75f, 0.75f);
			g.text(font, lines.get(i), 0, 0, INK, false);
			g.pose().popMatrix();
		}
	}

	private boolean empty() {
		return menu.slots.subList(0, menu.fillable()).stream().noneMatch(Slot::hasItem);
	}

	protected RecipeHolder<R> numbered(int number) {
		return number > 0 && number <= recipes.size() ? recipes.get(number - 1) : null;
	}

	// ---- Buku di kiri ----

	private int bookX() {
		return leftPos - GAP - SIDE;
	}

	private void book(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		int x = bookX(), y = topPos;
		g.blitSprite(GuiPipeline.TEXTURED, art("panel"), x, y, SIDE, HIGH);
		for (int i = 0; i < TABS.length; i++) {
			g.blitSprite(GuiPipeline.TEXTURED, art(i == tab ? "button_on" : "button"), x + 7 + i * 21, y + 6, 20, 16);
			g.blitSprite(GuiPipeline.TEXTURED, art(TABS[i]), x + 10 + i * 21, y + 7, 14, 14);
		}
		g.text(font, Component.translatable("mineadd.lab.tab." + TABS[tab]), x + 8, y + 27, PURPLE, false);
		switch (tab) {
			case 0 -> recipePage(g, x, y, mouseX, mouseY);
			case 1 -> logPage(g, x, y);
			default -> guidePage(g, x, y);
		}
	}

	private void recipePage(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
		List<RecipeHolder<R>> all = listed();
		int rows = (all.size() + ICONS - 1) / ICONS, over = overRecipe(mouseX, mouseY);
		g.blitSprite(GuiPipeline.TEXTURED, art("inset"), x + 5, y + LIST_Y - 1, SIDE - 10, rows * CELL + 2);
		for (int i = 0; i < all.size(); i++) {
			int cx = x + 6 + i % ICONS * CELL, cy = y + LIST_Y + i / ICONS * CELL;
			if (i == over || all.get(i) == chosen) {
				g.fill(cx, cy, cx + CELL, cy + CELL, i == over ? 0x60FFFFFF : 0x807A44C8);
			}
			if (known(all.get(i))) {
				g.item(all.get(i).value().result(), cx + 2, cy + 2);
				if (book.made().contains(all.get(i).id().identifier())) {
					g.fill(cx + 15, cy + 1, cx + 19, cy + 5, 0xFF17161C);
					g.fill(cx + 16, cy + 2, cx + 18, cy + 4, 0xFF6EE08A);
				}
			} else {
				g.centeredText(font, "?", cx + CELL / 2, cy + 6, 0xFFB08AF0);
			}
		}
		int top = y + LIST_Y + rows * CELL + 7;
		RecipeHolder<R> seen = over >= 0 ? all.get(over) : chosen;
		if (seen == null) {
			wrapped(g, Component.translatable("mineadd.lab.pick"), x + 8, top, DIM);
			return;
		}
		boolean clear = known(seen);
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("mineadd.lab.element", element(seen.value().element())));
		if (clear) {
			describe(seen.value(), lines);
		}
		top = wrapped(g, clear ? seen.value().result().getHoverName() : Component.translatable("mineadd.lab.unknown"), x + 8, top, INK);
		for (Component line : lines) {
			small(g, line, x + 8, top + 1, DIM);
			top += 8;
		}
		small(g, Component.translatable(clear ? "mineadd.lab.needs" : "mineadd.lab.hint"), x + 8, top + 3, PURPLE);
		top += 11;
		int i = 0;
		for (var part : totals(seen.value()).entrySet()) {
			int px = x + 6 + i % ICONS * CELL, py = top + i / ICONS * CELL;
			ItemStack stack = Shown.of(part.getKey());
			g.item(stack, px + 1, py + 1);
			if (clear) {
				g.itemDecorations(font, stack, px + 1, py + 1, String.valueOf(part.getValue()));
			}
			i++;
		}
	}

	/** Jumlah tiap bahan yang berbeda. */
	private Map<Ingredient, Integer> totals(R recipe) {
		Map<Ingredient, Integer> out = new LinkedHashMap<>();
		recipe.parts().forEach(p -> out.merge(p.ingredient(), p.count(), Integer::sum));
		return out;
	}

	private void logPage(GuiGraphicsExtractor g, int x, int y) {
		if (book.log().isEmpty()) {
			wrapped(g, Component.translatable("mineadd.lab.log.empty"), x + 8, y + LIST_Y, DIM);
			return;
		}
		page = Math.clamp(page, 0, book.log().size() - 1);
		LabBook.Entry entry = book.log().get(page);
		g.blitSprite(GuiPipeline.TEXTURED, art("inset"), x + 5, y + LIST_Y, SIDE - 10, 172);
		g.text(font, "#" + String.format(Locale.ROOT, "%03d", entry.number()), x + 10, y + LIST_Y + 5, 0xFFC9A6FF);
		for (int i = 0; i < entry.parts().size(); i++) {
			g.item(entry.parts().get(i).getDefaultInstance(), x + 9 + i * 24, y + LIST_Y + 18);
			if (i > 0) {
				g.text(font, "+", x + 3 + i * 24, y + LIST_Y + 22, PALE);
			}
		}
		int top = wrapped(g, Component.translatable("mineadd.lab.outcome", Component.translatable("mineadd.lab.outcome." + entry.outcome().id())), x + 10, y + LIST_Y + 40,
				entry.outcome() == LabBook.Outcome.SUCCESS ? 0xFF8CF0A4 : entry.outcome() == LabBook.Outcome.MELTDOWN ? 0xFFFF8A7A : 0xFFFFD27A) + 3;
		if (entry.result().isPresent()) {
			g.item(entry.result().get().getDefaultInstance(), x + 9, top);
			for (FormattedCharSequence line : font.split(entry.result().get().getName(net.minecraft.world.item.ItemStack.EMPTY), SIDE - 40)) {
				g.text(font, line, x + 29, top, PALE);
				top += 9;
			}
			top += entry.result().get().getName(net.minecraft.world.item.ItemStack.EMPTY).getString().isEmpty() ? 18 : 6;
		}
		wrapped(g, Component.translatable("mineadd.lab.seen." + entry.outcome().id(), entry.value()), x + 10, top + 4, PALE);
		pager(g, x, y, page, book.log().size());
	}

	private void guidePage(GuiGraphicsExtractor g, int x, int y) {
		page = Math.clamp(page, 0, GUIDE_PAGES - 1);
		String key = "mineadd.lab.guide." + (page == GUIDE_PAGES - 1 ? "find" : guide() + "." + (page + 1));
		int top = wrapped(g, Component.translatable(key + ".title"), x + 8, y + LIST_Y, INK) + 3;
		wrapped(g, Component.translatable(key), x + 8, top, DIM);
		pager(g, x, y, page, GUIDE_PAGES);
	}

	private void pager(GuiGraphicsExtractor g, int x, int y, int at, int count) {
		g.blitSprite(GuiPipeline.TEXTURED, art("button"), x + 6, y + HIGH - 23, 16, 16);
		g.blitSprite(GuiPipeline.TEXTURED, art("button"), x + SIDE - 22, y + HIGH - 23, 16, 16);
		g.centeredText(font, "<", x + 14, y + HIGH - 19, at > 0 ? 0xFFFFFFFF : 0xFF77757F);
		g.centeredText(font, ">", x + SIDE - 14, y + HIGH - 19, at < count - 1 ? 0xFFFFFFFF : 0xFF77757F);
		String text = at + 1 + "/" + count;
		g.text(font, text, x + (SIDE - font.width(text)) / 2, y + HIGH - 19, INK, false);
	}

	/** @return y sesudah baris terakhir */
	private int wrapped(GuiGraphicsExtractor g, Component text, int x, int y, int color) {
		for (FormattedCharSequence line : font.split(text, SIDE - 16)) {
			g.text(font, line, x, y, color, false);
			y += 9;
		}
		return y;
	}

	// ---- Klik dan keterangan ----

	private boolean overButton(double mouseX, double mouseY) {
		return isHovering(RIGHT, BUTTON_Y, RIGHT_WIDE, BUTTON_HIGH, mouseX, mouseY);
	}

	private int overRecipe(double mouseX, double mouseY) {
		int x = (int) mouseX - bookX() - 6, y = (int) mouseY - topPos - LIST_Y, i = x / CELL + y / CELL * ICONS;
		return roomy() && tab == 0 && x >= 0 && y >= 0 && x < ICONS * CELL && i < listed().size() ? i : -1;
	}

	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY) {
		return super.hasClickedOutside(mouseX, mouseY) && !(roomy() && mouseX >= bookX() && mouseX < leftPos && mouseY >= topPos && mouseY < topPos + HIGH);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		double mouseX = event.x(), mouseY = event.y();
		if (overButton(mouseX, mouseY)) {
			press(LabMenu.ACT);
			return true;
		}
		int x = (int) mouseX - bookX(), y = (int) mouseY - topPos, recipe = overRecipe(mouseX, mouseY);
		if (roomy() && x >= 7 && x < 7 + TABS.length * 21 && y >= 6 && y < 22) {
			tab = (x - 7) / 21;
			page = 0;
			click();
			return true;
		}
		if (roomy() && tab > 0 && y >= HIGH - 23 && y < HIGH - 7 && x >= 6 && x < SIDE - 6 && (x < 22 || x >= SIDE - 22)) {
			page = Math.max(0, page + (x < 22 ? -1 : 1)); // batas atasnya dijaga saat digambar
			click();
			return true;
		}
		if (recipe >= 0) {
			RecipeHolder<R> pick = listed().get(recipe);
			if (known(pick)) {
				chosen = pick;
				press(LabMenu.FILL + recipes.indexOf(pick));
			}
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	private void press(int button) {
		click();
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
	}

	private void click() {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1, 0.25f));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractRenderState(g);
		Slot hoveredSlot = Shown.slot(getHoveredSlot());
		if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty() && hoveredSlot.index < own() && ghost(hoveredSlot.index) != null) {
			List<Component> lines = new ArrayList<>(List.of(Component.translatable(slotKey(hoveredSlot.index))));
			for (String line : Component.translatable(slotKey(hoveredSlot.index) + ".tip").getString().split("\n")) {
				lines.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
			}
			g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
		}
	}
}
