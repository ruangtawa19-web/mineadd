package com.mineadd.client.ui;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.client.Minecraft;
import com.mineadd.Mineadd;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Dua huruf piksel Mineadd: TITLE bergaya kaligrafi gotik untuk judul, NAME yang tebal untuk nama dan label. Lisensi OFL di folder font. */
public final class Fonts {
	private static final FontDescription TITLE = new FontDescription.Resource(Mineadd.id("title")), NAME = new FontDescription.Resource(Mineadd.id("name"));
	/** Tinggi huruf besar, dalam piksel tampilan. */
	public static final int TITLE_HEIGHT = 25, NAME_HEIGHT = 10;

	private Fonts() {}

	public static Component title(Component text) {
		return text.copy().withStyle(style -> style.withFont(TITLE));
	}

	public static Component name(Component text) {
		return text.copy().withStyle(style -> style.withFont(NAME));
	}

	/** Tulisan bergaris tepi gelap. baseline = garis kaki huruf; Minecraft selalu menaruhnya 7 piksel di bawah y. */
	public static void outlined(GuiGraphicsExtractor g, Font font, Component text, float x, float baseline, int argb) {
		int edge = argb & 0xFF000000 | 0x0B0C12;
		g.pose().pushMatrix();
		g.pose().translate(x, baseline - 7);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 2; dy++) {
				if (dx != 0 || dy != 0) {
					g.text(font, text, dx, dy, edge, false);
				}
			}
		}
		g.text(font, text, 0, 0, argb, false);
		g.pose().popMatrix();
	}

	public static void centered(GuiGraphicsExtractor g, Font font, Component text, float centerX, float baseline, int argb) {
		outlined(g, font, text, Math.round(centerX - font.width(text) / 2f), baseline, argb);
	}
}
