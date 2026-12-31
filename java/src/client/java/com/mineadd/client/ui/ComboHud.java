package com.mineadd.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Daftar kombo yang muncul selama tombol kombo ditahan. Yang tidak mungkin lagi dari huruf yang sudah ditekan meredup. */
final class ComboHud {
	private static final int CARD = 27, TALL = 44;

	private static int cardTop;

	private ComboHud() {}

	/** Tepi atas daftar kombo selama terbuka; daftar tim di atasnya tidak boleh lewat garis ini. */
	static int ceiling() {
		return Combo.shown() ? cardTop : Integer.MAX_VALUE;
	}

	static void render(GuiGraphicsExtractor g, Minecraft mc) {
		if (!Combo.shown()) {
			return;
		}
		int count = Combo.CHORDS, chord = Combo.chord(), perRow = Math.min(count, (g.guiWidth() - 12) / CARD), rows = Mth.positiveCeilDiv(count, perRow);
		int width = perRow * CARD + 8, height = rows * TALL + 6;
		int left = (g.guiWidth() - width) / 2, top = Math.max(16, g.guiHeight() - VitalsHud.height(mc) - height - 2);
		Action match = Combo.match(chord);
		cardTop = Math.min(top, CraftHud.renderBeside(g, mc, left, top, height, chord));
		g.fill(left, top, left + width, top + height, 0xB00B0C12);
		g.outline(left, top, width, height, 0xFF8A5A2B);
		for (int i = 0; i < count; i++) {
			Action action = Combo.at(i);
			int bits = Combo.PLACES[i], inRow = Math.min(perRow, count - i / perRow * perRow);
			int x = left + 4 + (perRow - inRow) * CARD / 2 + i % perRow * CARD, y = top + 4 + i / perRow * TALL;
			boolean possible = action != null && (bits & chord) == chord;
			if (action != null) {
				action.slot(g, mc, x + 2, y, bits == chord && action.ready(mc.player));
			}
			letters(g, x + 13, y + 25, bits, chord);
			if (!possible) {
				g.fill(x, y - 1, x + CARD - 1, y + TALL - 3, 0xB00B0C12);
			}
		}
		Component title = match == null ? Component.translatable("mineadd.combo.hint", ComboScreen.OPEN.getTranslatedKeyMessage()) : match.title();
		g.centeredText(mc.font, title, g.guiWidth() / 2, top - 11, match == null ? 0xFF9AA2B8 : 0xFFF7DC84);
	}

	/** Gugus W di atas A S D seperti di keyboard; emas = bagian kombonya, putih = sudah ditekan. */
	static void letters(GuiGraphicsExtractor g, int center, int y, int bits, int pressed) {
		int[][] at = {{0, 0}, {-7, 7}, {0, 7}, {7, 7}};
		for (int i = 0; i < 4; i++) {
			int x = center + at[i][0] - 3, top = y + at[i][1];
			boolean on = (bits & 1 << i) != 0;
			g.fill(x, top, x + 6, top + 6, on ? (pressed & 1 << i) != 0 ? 0xFFFFFFFF : 0xFFE0B04E : 0xFF262A39);
			if (on) {
				g.fill(x, top + 5, x + 6, top + 6, 0xFF8A5A2B);
			}
		}
	}
}
