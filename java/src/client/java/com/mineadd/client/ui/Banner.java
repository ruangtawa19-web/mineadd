package com.mineadd.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Judul besar di antara dua hiasan emas. Datang membesar seperti cap yang dihantamkan, lalu garisnya terbuka ke samping. */
public final class Banner {
	public static final int TICKS = 80;
	private static final Identifier ORNAMENT = Mineadd.id("ornament");

	private Banner() {}

	/** middle = garis tengah judul. age dalam tick; di luar 0..TICKS tidak menggambar apa-apa. */
	public static void render(GuiGraphicsExtractor g, Font font, Component title, Component subtitle, int rgb, float age, float middle) {
		float alpha = Math.min(Math.clamp(age / 3, 0, 1), Math.clamp((TICKS - age) / 16, 0, 1));
		int a = Math.round(alpha * 255);
		if (a < 8) {
			return; // font Minecraft menganggap alpha sangat kecil sebagai penuh
		}
		Component big = Fonts.title(title), small = Fonts.name(subtitle);
		int cx = g.guiWidth() / 2, cy = Math.round(middle);
		// Pita gelap yang memudar ke atas dan ke bawah, supaya judul terbaca di latar apa pun
		int shade = Math.round(alpha * 160) << 24;
		g.fillGradient(0, cy - 48, g.guiWidth(), cy - 20, 0, shade);
		g.fill(0, cy - 20, g.guiWidth(), cy + 26, shade);
		g.fillGradient(0, cy + 26, g.guiWidth(), cy + 54, shade, 0);

		float open = 1 - (float) Math.pow(1 - Math.clamp((age - 3) / 14, 0, 1), 3);
		int line = Math.round(Math.max(200, font.width(big) + 70) * open);
		if (line > 8) {
			g.blitSprite(GuiPipeline.TEXTURED, ORNAMENT, cx - line / 2, cy - 30, line, 9, alpha);
			g.blitSprite(GuiPipeline.TEXTURED, ORNAMENT, cx - line / 2, cy + 34, line, 9, alpha);
		}
		float land = 1 - Math.clamp(age / 4, 0, 1);
		float fit = Math.min(1, (g.guiWidth() - 24f) / Math.max(1, font.width(big)));
		float scale = fit * (1 + land * land * 1.6f);
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(scale, scale);
		Fonts.centered(g, font, big, 0, Fonts.TITLE_HEIGHT / 2f, a << 24 | rgb & 0xFFFFFF);
		g.pose().popMatrix();
		int late = Math.round(255 * Math.min(alpha, Math.clamp((age - 8) / 8, 0, 1)));
		if (late >= 8) {
			Fonts.centered(g, font, small, cx, cy + 29, late << 24 | 0xE6E8F0);
		}
	}
}
