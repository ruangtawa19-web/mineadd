package com.mineadd.client.ui;

import static com.mineadd.rune.RuneTableBlockEntity.D_PORTIONS;
import static com.mineadd.rune.RuneTableBlockEntity.D_PROGRESS;
import static com.mineadd.rune.RuneTableBlockEntity.D_TIME;
import static com.mineadd.rune.RuneTableBlockEntity.FEE;
import static com.mineadd.rune.RuneTableBlockEntity.GEAR;
import static com.mineadd.rune.RuneTableBlockEntity.OUT;
import static com.mineadd.rune.RuneTableBlockEntity.PLATE;
import static com.mineadd.rune.RuneTableBlockEntity.RUNE;

import com.mineadd.Mineadd;
import com.mineadd.furnace.Alloy;
import com.mineadd.furnace.Furnaces;
import com.mineadd.registry.Discovered;
import com.mineadd.rune.Carved;
import com.mineadd.rune.Place;
import com.mineadd.rune.RuneMenu;
import com.mineadd.rune.RuneRules;
import com.mineadd.rune.Runes;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Layar Meja Rune: baris atas mengukir, baris bawah memasang dan melepas; di kanan rune yang akan jadi, atau isi bendanya. */
public final class RuneScreen extends AbstractContainerScreen<RuneMenu> {
	private static final int SIDE = 176, WIDE = 290, GOLD = 0xFFF7DC84, INK = 0xFFE8E6F0, DIM = 0xFF9AA2B8, RED = 0xFFFF7A6A, BLUE = 0xFF8FB4FF, DARK = 0xFF0B0C12, HOLE = 0xFF1C1F2B, VIOLET = 0xFF7A5AB8;
	private static final int ROW = 56;
	private Button carve, attach;
	private final Button[] detach = new Button[3];

	public RuneScreen(RuneMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDE, 194);
	}

	private Button button(String key, int id, int x, int y, int width) {
		return addRenderableWidget(Button.builder(Component.translatable("mineadd.rune.button." + key), b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
				.bounds(leftPos + x, topPos + y, width, 16).build());
	}

	@Override
	protected void init() {
		super.init();
		carve = button("carve", RuneMenu.CARVE, 114, 41, 48);
		attach = button("attach", RuneMenu.ATTACH, 56, 72, 48);
		for (int i = 0; i < detach.length; i++) {
			detach[i] = button("detach", RuneMenu.DETACH + i, WIDE - 50, 22 + i * ROW, 42);
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		carve.active = menu.able() > 0;
		attach.active = menu.refuses() == null;
		int set = Runes.of(gear()).size();
		for (int i = 0; i < detach.length; i++) {
			detach[i].setVisible(i < set);
			detach[i].active = menu.canPay();
		}
	}

	private ItemStack gear() {
		return menu.slots.get(GEAR).getItem();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		super.extractBackground(g);
		int x = leftPos, y = topPos;
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), x, y, imageWidth, imageHeight);
		g.fill(x + SIDE - 5, y + 18, x + SIDE - 4, y + imageHeight - 8, 0xFF343A4D);
		g.fill(x + 8, y + 62, x + SIDE - 12, y + 63, 0xFF343A4D);
		for (Slot slot : menu.slots) {
			g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, slot.index == OUT ? 0xFFE0B04E : slot.index > PLATE && slot.index < OUT || slot.index == FEE || slot.index == RUNE ? VIOLET : DARK);
			g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, HOLE);
		}
		int done = menu.get(D_TIME) == 0 ? 0 : 98 * menu.get(D_PROGRESS) / menu.get(D_TIME);
		g.fill(x + 8, y + 46, x + 108, y + 52, DARK);
		g.fill(x + 9, y + 47, x + 9 + done, y + 51, 0xFFA06CF0);
		g.fill(x + 9, y + 47, x + 9 + done, y + 48, 0xFFD9B8FF);
		if (!menu.slots.get(PLATE).hasItem()) { // contoh isi slot lempeng
			g.fakeItem(Furnaces.bar(Alloy.byId("iron"), 1), x + 8, y + 22);
			g.fill(x + 8, y + 22, x + 24, y + 38, 0xB01C1F2B);
		}
	}

	private int wrap(GuiGraphicsExtractor g, Component text, int y, int width, int color) {
		for (FormattedCharSequence line : font.split(text, width)) {
			g.text(font, line, SIDE, y, color);
			y += 10;
		}
		return y;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g) {
		g.text(font, Fonts.name(title), 8, 7, GOLD);
		String refuses = menu.refuses();
		g.text(font, refuses != null && !refuses.isEmpty() ? Component.translatable("mineadd.rune.refuse." + refuses) : playerInventoryTitle, 8, 98, refuses != null && !refuses.isEmpty() ? RED : DIM);
		g.text(font, Component.translatable("mineadd.rune.fee"), 108, 76, DIM);
		Map<String, Long> found = Discovered.of(minecraft.player, Runes.KIND);
		if (gear().isEmpty()) {
			g.text(font, Component.translatable("mineadd.rune.found", found.size(), String.format(Locale.GERMANY, "%,d", RuneRules.count())), SIDE, 7, DIM);
			preview(g, found);
		} else {
			installed(g);
		}
	}

	/** Rune dari bahan di atas; namanya baru terlihat kalau sudah pernah dibuat. */
	private void preview(GuiGraphicsExtractor g, Map<String, Long> found) {
		Carved carved = menu.mix();
		if (carved == null) {
			wrap(g, Component.translatable("mineadd.rune.empty"), 24, WIDE - SIDE - 10, DIM);
			return;
		}
		boolean known = found.containsKey(carved.rune().id());
		if (known) {
			g.fakeItem(Runes.item(carved, 1), SIDE, 20);
		} else {
			g.text(font, "?", SIDE + 6, 24, DIM);
		}
		int portions = menu.get(D_TIME) > 0 ? menu.get(D_PORTIONS) : menu.able();
		g.text(font, Component.translatable("mineadd.alloy.portions", portions), SIDE + 22, 24, INK);
		int y = wrap(g, known ? carved.rune().name() : Component.translatable("mineadd.alloy.unknown"), 42, WIDE - SIDE - 10, GOLD) + 2;
		if (known) {
			for (Component line : carved.lines()) {
				if (y > imageHeight - 16) {
					return; // sisanya ada di tooltip runenya
				}
				y = wrap(g, line, y, WIDE - SIDE - 10, INK);
			}
		}
	}

	private void installed(GuiGraphicsExtractor g) {
		List<Carved> runes = Runes.of(gear());
		int slots = Place.slots(gear());
		g.text(font, Component.translatable("mineadd.rune.slots", runes.size(), slots), SIDE, 7, DIM);
		for (int i = 0; i < slots; i++) {
			int top = 22 + i * ROW;
			if (i >= runes.size()) {
				g.text(font, Component.translatable("mineadd.rune.free"), SIDE, top + 4, DIM);
				continue;
			}
			Carved carved = runes.get(i);
			g.fakeItem(Runes.item(carved, 1), SIDE, top);
			g.text(font, "I".repeat(carved.strength()), SIDE + 20, top + 4, GOLD);
			int y = top + 16;
			for (Component line : carved.effects(Place.of(gear()))) {
				for (FormattedCharSequence part : font.split(line, WIDE - SIDE - 10)) {
					if (y <= top + ROW - 9) {
						g.text(font, part, SIDE, y, BLUE);
						y += 10;
					}
				}
			}
		}
	}
}
