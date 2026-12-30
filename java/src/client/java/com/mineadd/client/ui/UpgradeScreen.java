package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.cooking.CookingStationMenu;
import com.mineadd.cooking.Upgrade;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Upgrade stasiun masak: manfaat tiap level, biaya level berikutnya, dan tombolnya. Isi stasiunnya tetap terbuka di belakang; menutup layar ini kembali ke sana. */
final class UpgradeScreen extends Screen {
	private static final int WIDE = 248, HIGH = 224, ROWS = 36, ROW = 11, COST = 158;
	private static final int GOLD = 0xFFF7DC84, DIM = 0xFF9AA2B8, OFF = 0xFF666E84, DARK = 0xFF0B0C12, HOLE = 0xFF1C1F2B, LINE = 0xFF343A4D, GOOD = 0xFF74D86A, BAD = 0xFFF4715C;
	private final CookingStationScreen station;
	private final CookingStationMenu menu;
	private int left, top;
	private Button up;

	UpgradeScreen(CookingStationScreen station, CookingStationMenu menu) {
		super(Component.translatable("mineadd.station.upgrade"));
		this.station = station;
		this.menu = menu;
	}

	@Override
	protected void init() {
		left = (width - WIDE) / 2;
		top = (height - HIGH) / 2;
		up = addRenderableWidget(Button.builder(Component.translatable("mineadd.station.upgrade.do"), b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, CookingStationMenu.UPGRADE))
				.bounds(left + 10, top + HIGH - 28, 150, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose()).bounds(left + WIDE - 80, top + HIGH - 28, 70, 20).build());
		tick();
	}

	@Override
	public void tick() {
		up.active = menu.level() < Upgrade.MAX && Upgrade.canPay(minecraft.player, menu.level() + 1);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(station);
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (minecraft.options.keyInventory.matches(key, scan)) {
			onClose();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		super.renderBackground(g, mouseX, mouseY, partial);
		int level = menu.level();
		g.blitSprite(Mineadd.id("panel"), left, top, WIDE, HIGH);
		g.drawString(font, Fonts.name(title), left + 10, top + 8, GOLD);
		g.drawString(font, Component.translatable("mineadd.station.level", level, Upgrade.MAX), left + 10, top + 21, GOOD);
		for (int i = 1; i <= Upgrade.MAX; i++) { // sepuluh kotak di kanan judul
			int x = left + WIDE - 10 - (Upgrade.MAX - i + 1) * 9;
			g.fill(x, top + 22, x + 8, top + 28, DARK);
			g.fill(x + 1, top + 23, x + 7, top + 27, i <= level ? GOLD : HOLE);
		}
		g.fill(left + 8, top + ROWS - 3, left + WIDE - 8, top + ROWS + ROW * Upgrade.MAX, DARK);
		for (int i = 1; i <= Upgrade.MAX; i++) {
			int y = top + ROWS + (i - 1) * ROW;
			if (i == level + 1) {
				g.fill(left + 9, y - 2, left + WIDE - 9, y + 9, LINE);
			}
			int color = i <= level ? GOOD : i == level + 1 ? GOLD : OFF;
			String number = String.valueOf(i);
			g.drawString(font, number, left + 25 - font.width(number), y, color);
			g.drawString(font, Upgrade.benefit(i), left + 32, y, color);
		}
		if (level >= Upgrade.MAX) {
			g.drawString(font, Component.translatable("mineadd.station.upgrade.max"), left + 10, top + COST + 4, GOLD);
			return;
		}
		g.drawString(font, Component.translatable("mineadd.station.upgrade.cost", level + 1), left + 10, top + COST - 6, DIM);
		List<ItemStack> cost = Upgrade.cost(level + 1);
		for (int i = 0; i < cost.size(); i++) {
			ItemStack part = cost.get(i);
			int x = left + 11 + i * 74, y = top + COST + 7, have = Upgrade.count(minecraft.player, part.getItem());
			g.fill(x - 1, y - 1, x + 17, y + 17, DARK);
			g.fill(x, y, x + 16, y + 16, HOLE);
			g.renderFakeItem(part, x, y);
			g.drawString(font, Math.min(have, 999) + "/" + part.getCount(), x + 21, y + 4, have >= part.getCount() ? GOOD : BAD);
		}
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		int i = Math.floorDiv(mouseX - left - 11, 74), y = mouseY - top - COST - 7;
		if (menu.level() < Upgrade.MAX && i >= 0 && y >= 0 && y < 16 && mouseX - left - 11 - i * 74 < 16 && i < Upgrade.cost(menu.level() + 1).size()) {
			g.renderTooltip(font, Upgrade.cost(menu.level() + 1).get(i), mouseX, mouseY);
		}
	}
}
