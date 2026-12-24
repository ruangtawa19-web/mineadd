package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.Skill;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Daftar kombo yang muncul selama tombol kombo ditahan. Yang tidak mungkin lagi dari huruf yang sudah ditekan meredup. */
final class ComboHud {
	private static final int CARD = 27, TALL = 44, PER_ROW = 6;

	private ComboHud() {}

	static void render(GuiGraphics g, Minecraft mc) {
		if (!Combo.shown()) {
			return;
		}
		List<Skill> all = Combo.SKILLS;
		int chord = Combo.chord(), rows = Mth.positiveCeilDiv(all.size(), PER_ROW);
		int width = PER_ROW * CARD + 8, height = rows * TALL + 6;
		int left = (g.guiWidth() - width) / 2, top = Math.max(16, g.guiHeight() - VitalsHud.height(mc) - height - 22);
		Skill match = Combo.match(chord);
		g.fill(left, top, left + width, top + height, 0xB00B0C12);
		g.renderOutline(left, top, width, height, 0xFF8A5A2B);
		for (int i = 0; i < all.size(); i++) {
			Skill skill = all.get(i);
			int inRow = Math.min(PER_ROW, all.size() - i / PER_ROW * PER_ROW);
			int x = left + 4 + (PER_ROW - inRow) * CARD / 2 + i % PER_ROW * CARD, y = top + 4 + i / PER_ROW * TALL;
			boolean possible = (Combo.of(skill) & chord) == chord && Combo.of(skill) != 0;
			VitalsHud.slot(g, mc, skill, x + 2, y, skill == match && VitalsHud.ready(skill));
			letters(g, x + 13, y + 25, Combo.of(skill), chord);
			if (!possible) {
				g.fill(x, y - 1, x + CARD - 1, y + TALL - 3, 0xB00B0C12);
			}
		}
		Component title = match == null ? Component.translatable("mineadd.combo.hint", ComboScreen.OPEN.getTranslatedKeyMessage()) : Component.translatable("mineadd.skill." + match.id());
		g.drawCenteredString(mc.font, title, g.guiWidth() / 2, top - 11, match == null ? 0xFF9AA2B8 : 0xFFF7DC84);
	}

	/** Gugus W di atas A S D seperti di keyboard; emas = bagian kombonya, putih = sudah ditekan. */
	static void letters(GuiGraphics g, int center, int y, int bits, int pressed) {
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
