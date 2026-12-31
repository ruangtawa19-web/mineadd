package com.mineadd.client.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.client.ui.Fonts;
import com.mineadd.client.ui.LevelHud;
import com.mineadd.client.ui.VitalsHud;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * Inventori berpanggung: latar gambar jadi, pemain sungguhan di depannya, barang di tempatnya masing-masing.
 * Memakai menu inventori bawaan, jadi semua klik, seret, dan tombol angka diurus Minecraft; hanya letak kotaknya yang dipindah selama layar terbuka.
 */
public class SceneInventoryScreen extends AbstractContainerScreen<InventoryMenu> {
	private static final int RESULT = 0, CRAFT = 1, ARMOR = 5, BAG = 9, BELT = 36, OFFHAND = 45;
	private static final int OPENING = 180, TOOLTIP_DELAY = 900, TOOLTIP_WIDTH = 190;
	private static final int RED = 0xFFFF9A8C, BLUE = 0xFF8FD0FF, YELLOW = 0xFFF7DC84, WHITE = 0xFFFFFFFF;

	/** Satu kotak dalam satuan panggung: trapesium, titik tengah barangnya, dan pembesaran barangnya. */
	private record Cell(float x0, float x1, float y0, float x2, float x3, float y1, float itemX, float itemY, float size) {
		static Cell box(float x, float y, float side, float size) {
			return new Cell(x, x + side, y, x, x + side, y + side, x + side / 2, y + side / 2, size);
		}

		static Cell slanted(float x, float y, float side) {
			float lean = side * 0.07f;
			return new Cell(x + lean, x + side + lean, y, x - lean, x + side - lean, y + side, x + side / 2, y + side / 2, 1);
		}

		/** Jarak titik ke kotak ini; 0 = di dalamnya. */
		float distance(float x, float y) {
			float t = Math.clamp((y - y0) / (y1 - y0), 0, 1);
			return Math.max(0, Math.max(Math.max(y0 - y, y - y1), Math.max(Mth.lerp(t, x0, x2) - x, x - Mth.lerp(t, x1, x3))));
		}

		void fill(Stage stage, GuiGraphicsExtractor g, int argb) {
			stage.shape(g, x0, x1, y0, x2, x3, y1, argb);
		}

		void frame(Stage stage, GuiGraphicsExtractor g, float thick, int argb) {
			stage.shape(g, x0 - thick, x1 + thick, y0 - thick, x0 - thick, x1 + thick, y0, argb);
			stage.shape(g, x2 - thick, x3 + thick, y1, x2 - thick, x3 + thick, y1 + thick, argb);
			stage.shape(g, x0 - thick, x0, y0, x2 - thick, x2, y1, argb);
			stage.shape(g, x1, x1 + thick, y0, x3, x3 + thick, y1, argb);
		}
	}

	private final InventoryStyle style;
	private final Player player;
	private final Cell[] cells = new Cell[46];
	private Stage stage;
	private final long openedAt = Util.getMillis();
	private Slot hoveredSlot, lastHovered;
	private long hoveredAt;
	private float lean;
	private boolean truncated;

	public SceneInventoryScreen(Player player, InventoryStyle style) {
		super(player.inventoryMenu, player.getInventory(), Component.translatable("container.inventory"));
		this.player = player;
		this.style = style;
	}

	@Override
	protected void init() {
		if (player.hasInfiniteMaterials()) {
			minecraft.gui.setScreen(new InventoryScreen(player));
			return;
		}
		stage = new Stage(width, height);
		switch (style) {
			case RAK -> shelf();
			case GELAR -> cloth();
			default -> valley();
		}
		super.init();
		leftPos = topPos = 0;
		Plate classic = addRenderableWidget(Plate.endingAt(stage, 208, 4, 12, 0.5f, Component.translatable("mineadd.inventory.recipes"), () -> minecraft.gui.setScreen(new Menus.ClassicInventory(player))));
		addRenderableWidget(Plate.endingAt(stage, classic.left - 5, 4, 12, 0.5f, Component.translatable("mineadd.inventory.change"), () -> minecraft.gui.setScreen(new StyleScreen(this, this))));
	}

	/** Kotak bawaan 18x18 di grid; punya kita menempati Cell-nya, dan barangnya dibesarkan ke ukuran kotaknya. */
	private final class Place extends SlotWidget {
		private final Cell cell;

		Place(Slot slot) {
			super(slot, SceneInventoryScreen.this.minecraft, SceneInventoryScreen.this.width, 0, 0, (at, stack) -> null); // panel di samping yang memuat keterangannya
			cell = cells[slot.index];
			float left = Math.min(cell.x0, cell.x2), right = Math.max(cell.x1, cell.x3);
			setRectangle(Mth.ceil((right - left) * stage.scale), Mth.ceil((cell.y1 - cell.y0) * stage.scale), Mth.floor(stage.x(left)), Mth.floor(stage.y(cell.y0)));
		}

		@Override
		public void updateX(int leftPos) {}

		@Override
		protected boolean areCoordinatesInRectangle(double x, double y) {
			return cell.distance(stage.stageX(x), stage.stageY(y)) == 0;
		}

		@Override
		protected void extractSlotHighlight(GuiGraphicsExtractor g, Identifier sprite) {} // drawCell menggambar sorotannya

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
			float size = stage.whole(cell.size), slide = 1 - Stage.ease((Util.getMillis() - openedAt) / (float) OPENING);
			g.pose().pushMatrix();
			g.pose().translate(stage.snap(stage.x(cell.itemX + slide * 12) - 8 * size), stage.snap(stage.y(cell.itemY) - 8 * size - (slot() == hoveredSlot && slot().hasItem() ? size : 0)));
			g.pose().scale(size, size);
			g.pose().translate(-getX() - 1, -getY() - 1);
			super.extractWidgetRenderState(g);
			g.pose().popMatrix();
		}
	}

	@Override
	protected void updateSlotWidgets() {
		setSlotWidgets(menu.slots.stream().<SlotWidget>map(Place::new).toList());
	}

	@Override
	protected void containerTick() {
		if (player.hasInfiniteMaterials()) {
			minecraft.gui.setScreen(new InventoryScreen(player));
		}
	}

	// ---- letak ketiga gaya ----

	private void valley() {
		for (int i = 0; i < 27; i++) {
			cells[BAG + i] = Cell.slanted(1 + i % 9 * 23, 76 + i / 9 * 24, 22);
		}
		for (int i = 0; i < 9; i++) {
			cells[BELT + i] = Cell.slanted(-6 + i * 23, 154, 22);
		}
		gear(i -> Cell.slanted(-11 + i * 23, 192, 22));
		craft(128, 184, 17, 20, (x, y, side) -> Cell.slanted(x, y, side));
	}

	private void shelf() {
		float side = 0.1076f * Stage.HEIGHT;
		for (int i = 0; i < 27; i++) {
			cells[BAG + i] = Cell.box((-0.581f + 0.1076f * (i % 9)) * Stage.HEIGHT - side / 2 + 1, (0.2334f + 0.1076f * (i / 9)) * Stage.HEIGHT - side / 2 + 1, side - 2, 1.25f);
		}
		for (int i = 0; i < 9; i++) {
			cells[BELT + i] = Cell.box(-90 + i * 22, 218, 20, 1);
		}
		gear(i -> Cell.box(-208 + i * 22, 218, 20, 1));
		craft(-31, 151, 15, 20, (x, y, s) -> Cell.box(x, y, s, s > 16 ? 1 : 0.75f));
	}

	private static final float[][] CLOTH = {{0.504f, 0.573f, 0.5262f, 1}, {0.585f, 0.662f, 0.617f, 1.25f}, {0.683f, 0.797f, 0.7302f, 1.25f}, {0.852f, 1, 0.9073f, 1.5f}};

	/** Kainnya terlihat dari atas: makin dekat ke bawah layar, makin lebar kotaknya. */
	private void cloth() {
		for (int i = 0; i < 36; i++) {
			float[] row = CLOTH[i / 9];
			float column = i % 9 - 4, top = step(row[0]), bottom = step(row[1]), half = 0.445f;
			cells[BAG + i] = new Cell((column - half) * top, (column + half) * top, row[0] * Stage.HEIGHT, (column - half) * bottom, (column + half) * bottom, row[1] * Stage.HEIGHT,
					column * step(row[2] + 0.02f), (row[2] + 0.012f) * Stage.HEIGHT, row[3]);
		}
		gear(i -> Cell.box(-208, 102 + i * 22, 20, 1));
		craft(163, 112, 19, 22, (x, y, side) -> Cell.box(x, y, side, 1));
		cells[RESULT] = Cell.box(172, 164, 22, 1);
	}

	/** Lebar satu kolom kain di ketinggian itu. */
	private static float step(float y) {
		return (0.1151f + (y - 0.5262f) * 0.1401f) * Stage.HEIGHT;
	}

	private interface Row {
		Cell at(int i);
	}

	private interface Shape {
		Cell at(float x, float y, float side);
	}

	/** Helm, baju, celana, sepatu, lalu tangan kiri. */
	private void gear(Row row) {
		for (int i = 0; i < 4; i++) {
			cells[ARMOR + i] = row.at(i);
		}
		cells[OFFHAND] = row.at(4);
	}

	/** Racikan 2x2 dan hasilnya di sebelah kanan. */
	private void craft(float x, float y, float side, float result, Shape shape) {
		for (int i = 0; i < 4; i++) {
			cells[CRAFT + i] = shape.at(x + i % 2 * (side + 1), y + i / 2 * (side + 1), side);
		}
		cells[RESULT] = shape.at(x + 2 * side + 15, y + side - result / 2, result);
	}

	// ---- klik ----

	/** Klik di pemandangan membuang barang yang dipegang, tapi klik yang meleset sedikit dari kotak tidak. */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY) {
		for (Cell cell : cells) {
			if (cell.distance(stage.stageX(mouseX), stage.stageY(mouseY)) < 12) {
				return false;
			}
		}
		return true;
	}

	// ---- gambar ----

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		if (stage == null) {
			return;
		}
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractRenderState(g);
		if (hoveredSlot != lastHovered) {
			lastHovered = hoveredSlot;
			hoveredAt = Util.getMillis();
		}
		// Panel sudah memuat keterangannya; kotak keterangan bawaan hanya menyusul kalau panelnya tidak cukup.
		if (minecraft.hasShiftDown() || truncated && Util.getMillis() - hoveredAt > TOOLTIP_DELAY) {
			slotTip(g, mouseX, mouseY);
		}
		effectTip(g, mouseX, mouseY);
		float open = (Util.getMillis() - openedAt) / (float) OPENING;
		if (open < 1) {
			g.nextStratum();
			g.fill(0, 0, width, height, (int) (255 * (1 - Stage.ease(open))) << 24);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g) {}

	private ItemStack focus() {
		return hoveredSlot != null && hoveredSlot.hasItem() ? hoveredSlot.getItem() : player.getMainHandItem();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		if (stage == null) {
			return;
		}
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		SlotWidget over = getHoveredSlot();
		hoveredSlot = over == null ? null : over.slot();
		float seconds = Stage.seconds(), x = stage.stageX(mouseX), y = stage.stageY(mouseY);
		lean = Mth.lerp(0.12f, lean, Math.clamp(x / 240, -1, 1));
		Identifier backdrop = Stage.picture("inventori/" + style.id());
		switch (style) {
			case RAK -> {
				stage.backdrop(g, backdrop, 0, 1);
				treasure(g, seconds);
				person(g, ScenePose.STAND, 0.681f, 0.915f, 53, x, y);
				stage.motes(g, 30, seconds, 9, 4, 1, 0xD0FFD070, 40, 240);
				stats(g, -208, 28);
				describe(g, 112, 34, 96, 0.75f, 98);
			}
			case GELAR -> {
				stage.backdrop(g, backdrop, 0, 1);
				person(g, ScenePose.SIT, 0.0137f, 0.4173f, 38, x, y);
				stage.motes(g, 34, seconds, 7, 5, 1, 0xD0F0FF90, 10, 230);
				stats(g, -208, 28);
				describe(g, 112, 34, 96, 0.75f, 106);
			}
			default -> {
				stage.backdrop(g, backdrop, -lean * 5, 1);
				person(g, ScenePose.STRIDE, -0.4357f - lean * 0.02f, 0.8341f, 73, x, y);
				stage.motes(g, 46, seconds, -16, -14, 2.4f, 0xE8FFB4D6, 18, 230);
				Component level = LevelHud.level() == 0 ? Component.empty() : Component.translatable("mineadd.level.short", LevelHud.level());
				stage.write(g, player.getName(), -208, 200, stage.measure(player.getName(), 1.5f) > 100 ? 0.75f : 1.5f, 0, WHITE);
				stage.write(g, level, -207, 211, 0.5f, 0, YELLOW);
				float at = -207;
				for (Stat stat : allStats()) {
					stage.write(g, stat.text, at, 221, 0.5f, 0, stat.color);
					at += stage.measure(stat.text, 0.5f) + 6;
				}
				effects(g, -208, 28);
				describe(g, 4, 38, 204, 1.25f, 74);
			}
		}
		stage.curtains(g, style == InventoryStyle.LEMBAH ? 20 : 0);
		for (int i = 0; i < cells.length; i++) {
			drawCell(g, i);
		}
		arrow(g);
	}

	private void person(GuiGraphicsExtractor g, ScenePose pose, float x, float y, float size, float mouseX, float mouseY) {
		x *= Stage.HEIGHT;
		y *= Stage.HEIGHT;
		float toYaw = Math.clamp((x - mouseX) / 4, -32, 32), toPitch = Math.clamp((mouseY - (y - size * 1.6f)) / 8, -18, 18);
		pose.draw(g, minecraft.player, stage.x(x), stage.y(y), size * stage.scale, toYaw, toPitch, InventoryStyle.showsHelmet());
	}

	/** Rak harta: barang yang sedang dilihat melayang besar di samping pemain. */
	private void treasure(GuiGraphicsExtractor g, float seconds) {
		ItemStack stack = focus();
		if (stack.isEmpty()) {
			return;
		}
		float size = stage.whole(3);
		g.pose().pushMatrix();
		g.pose().translate(stage.x(112), stage.y(146 + Mth.sin(seconds * 1.6f) * 3));
		g.pose().scale(size, size);
		g.pose().translate(-8, -8);
		g.item(stack, 0, 0);
		g.pose().popMatrix();
	}

	private record Stat(Component text, int color) {}

	private List<Stat> allStats() {
		List<Stat> all = new ArrayList<>();
		all.add(new Stat(Component.translatable("mineadd.inventory.health", Mth.ceil(player.getHealth() + player.getAbsorptionAmount())), RED));
		all.add(new Stat(Component.translatable("mineadd.inventory.mana", (int) VitalsHud.mana()), BLUE));
		all.add(new Stat(Component.translatable("mineadd.inventory.energy", (int) VitalsHud.energy()), YELLOW));
		all.add(new Stat(Component.translatable("mineadd.inventory.armor", player.getArmorValue()), WHITE));
		return all;
	}

	private void stats(GuiGraphicsExtractor g, float x, float y) {
		stage.write(g, player.getName(), x, y, stage.measure(player.getName(), 1) > 100 ? 0.5f : 1, 0, WHITE);
		if (LevelHud.level() > 0) {
			stage.write(g, Component.translatable("mineadd.level.short", LevelHud.level()), x, y += 11, 0.5f, 0, YELLOW);
		}
		y += 3;
		for (Stat stat : allStats()) {
			stage.write(g, stat.text, x, y += 9, 0.5f, 0, stat.color);
		}
		effects(g, x, y + 5);
	}

	private static final int EFFECTS_PER_ROW = 5;

	private void effects(GuiGraphicsExtractor g, float x, float y) {
		float size = stage.whole(0.75f), side = 18 * size / stage.scale + 1;
		effectX = x;
		effectY = y;
		effectSide = side;
		int i = 0;
		for (MobEffectInstance effect : player.getActiveEffects()) {
			g.pose().pushMatrix();
			g.pose().translate(stage.x(x + i % EFFECTS_PER_ROW * side), stage.y(y + i / EFFECTS_PER_ROW * side));
			g.pose().scale(size, size);
			g.blitSprite(GuiPipeline.TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), 0, 0, 18, 18);
			g.pose().popMatrix();
			i++;
		}
	}

	private float effectX, effectY, effectSide;

	/** Keterangan senjata mod panjang; tanpa dilipat, kotaknya lebih lebar dari layar. */
	private void slotTip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		if (hoveredSlot == null || !hoveredSlot.hasItem() || !menu.getCarried().isEmpty()) {
			return;
		}
		if (hoveredSlot.getItem().getTooltipImage().isPresent()) {
			g.setTooltipForNextFrame(font, hoveredSlot.getItem(), mouseX, mouseY);
			return;
		}
		List<FormattedCharSequence> rows = new ArrayList<>();
		for (Component line : getTooltipFromItem(minecraft, hoveredSlot.getItem())) {
			rows.addAll(line.getString().isEmpty() ? List.of(FormattedCharSequence.EMPTY) : font.split(line, TOOLTIP_WIDTH));
		}
		g.setTooltipForNextFrame(font, rows, mouseX, mouseY);
	}

	private void effectTip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		int column = Mth.floor((stage.stageX(mouseX) - effectX) / effectSide), row = Mth.floor((stage.stageY(mouseY) - effectY) / effectSide), at = row * EFFECTS_PER_ROW + column;
		if (column < 0 || column >= EFFECTS_PER_ROW || row < 0 || at >= player.getActiveEffects().size()) {
			return;
		}
		MobEffectInstance effect = player.getActiveEffects().stream().skip(at).findFirst().orElseThrow();
		Component name = effect.getEffect().value().getDisplayName().copy().append(effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "");
		g.setTooltipForNextFrame(font, List.of(name, MobEffectUtil.formatDuration(effect, 1, minecraft.level.tickRateManager().tickrate())), Optional.empty(), mouseX, mouseY);
	}

	private static int color(ItemStack stack) {
		return switch (stack.getRarity()) {
			case COMMON -> 0xFFC8D0E0;
			case UNCOMMON -> 0xFF6FD68C;
			case RARE -> 0xFF5CB4FF;
			case EPIC -> 0xFFFF6FB0;
		};
	}

	/** Nama, kelangkaan, dan beberapa baris pertama keterangan barang yang sedang dilihat. */
	private void describe(GuiGraphicsExtractor g, float x, float y, float wide, float size, float bottom) {
		ItemStack stack = focus();
		truncated = false;
		if (stack.isEmpty()) {
			return;
		}
		Component name = stack.getHoverName();
		while (size > 0.5f && stage.measure(name, size) > wide) {
			size -= 0.25f;
		}
		Rarity rarity = stack.getRarity();
		Component label = Component.translatable("mineadd.rarity." + rarity.getSerializedName());
		float after = x + stage.measure(name, size) + 6, chip = stage.measure(label, 0.5f) + 6, chipY = y - 8, nameY = y;
		if (after + chip > x + wide) {
			after = x;
			chipY = y + 4;
			y += 12;
		}
		int most = (int) ((bottom - y - 3) / 8);
		float text = stage.whole(0.5f);
		List<FormattedCharSequence> rows = new ArrayList<>();
		List<Component> lines = getTooltipFromItem(minecraft, stack);
		for (Component line : lines.subList(Math.min(1, lines.size()), lines.size())) {
			if (!line.getString().isBlank()) {
				rows.addAll(font.split(Fonts.name(line), (int) (wide * stage.scale / text)));
			}
		}
		truncated = rows.size() > most;
		if (truncated) {
			rows = rows.subList(0, most);
		}
		stage.rect(g, x - 5, nameY - 10 * size - 3, wide + 8, y + 5 + 8 * rows.size() - (nameY - 10 * size - 3), 0x90100C20);
		stage.write(g, name, x, nameY, size, 0, WHITE);
		stage.shape(g, after + 1, after + chip + 1, chipY, after - 1, after + chip - 1, chipY + 9, color(stack));
		stage.write(g, label, after + 3, chipY + 7, 0.5f, 0, WHITE);
		for (FormattedCharSequence line : rows) {
			y += 8;
			g.pose().pushMatrix();
			g.pose().translate(stage.snap(stage.x(x)), stage.snap(stage.y(y + 2)));
			g.pose().scale(text, text);
			for (int side = 0; side < 4; side++) {
				g.text(font, FormattedCharSequence.forward(plain(line), Style.EMPTY.withFont(new FontDescription.Resource(Mineadd.id("name")))), side == 0 ? -1 : side == 1 ? 1 : 0, -7 + (side == 2 ? -1 : side == 3 ? 2 : 0), 0xFF0B0C12, false);
			}
			g.text(font, line, 0, -7, 0xFFE8EEFF, false);
			g.pose().popMatrix();
		}
	}

	private static String plain(FormattedCharSequence line) {
		StringBuilder out = new StringBuilder();
		line.accept((index, style, code) -> {
			out.appendCodePoint(code);
			return true;
		});
		return out.toString();
	}

	private void drawCell(GuiGraphicsExtractor g, int i) {
		Cell cell = cells[i];
		Slot slot = menu.slots.get(i);
		boolean hovered = slot == hoveredSlot, bag = i >= BAG && i < BELT, belt = i >= BELT && i < OFFHAND, held = belt && player.getInventory().getSelectedSlot() == i - BELT;
		int color = slot.hasItem() ? color(slot.getItem()) : 0x50FFFFFF;
		if (style == InventoryStyle.LEMBAH) {
			cell.fill(stage, g, hovered ? 0xC85A4A78 : 0xA0181430);
			float t = 2 / (cell.y1 - cell.y0), leftEdge = Mth.lerp(t, cell.x2, cell.x0), rightEdge = Mth.lerp(t, cell.x3, cell.x1);
			stage.shape(g, leftEdge, rightEdge, cell.y1 - 2, cell.x2, cell.x3, cell.y1, color);
			if (hovered || held) {
				cell.frame(stage, g, 1, hovered ? WHITE : YELLOW);
			}
			return;
		}
		boolean cloth = style == InventoryStyle.GELAR && (bag || belt);
		if (cloth || bag) {
			if (hovered) {
				cell.fill(stage, g, cloth ? 0x70FFD9A0 : 0x40FFFFFF);
			}
			if (hovered || held) {
				cell.frame(stage, g, 1, held && !hovered ? YELLOW : slot.hasItem() ? color : WHITE);
			}
			return;
		}
		cell.fill(stage, g, hovered ? 0xE0443C70 : 0xC8100E1E);
		cell.frame(stage, g, 1, hovered ? WHITE : held ? YELLOW : 0xFF56507C);
	}

	/** Dari racikan ke hasilnya. */
	private void arrow(GuiGraphicsExtractor g) {
		Cell from = cells[CRAFT + 1], result = cells[RESULT];
		int color = menu.slots.get(RESULT).hasItem() ? YELLOW : 0xB0FFFFFF;
		if (style == InventoryStyle.GELAR) {
			stage.shape(g, result.itemX - 5, result.itemX + 5, result.y0 - 9, result.itemX, result.itemX, result.y0 - 3, color);
			return;
		}
		float x = (from.x1 + result.x0) / 2 - 3, y = result.itemY;
		for (int i = 0; i < 5; i++) {
			stage.rect(g, x + i, y - 5 + i, 1, 10 - 2 * i, color);
		}
	}
}
