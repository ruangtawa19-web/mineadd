package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.resources.ResourceLocation;

/** Bar bos berbingkai emas. Nyawa yang baru hilang tertinggal sebentar sebagai bekas pucat. */
public final class BossBarView {
	private static final ResourceLocation FRAME = Mineadd.id("boss_frame");
	private static final ResourceLocation FILL = Mineadd.id("boss_fill");
	static final int WIDTH = 222;
	private static final int TOP = 4, INNER = 200, STEP = 40;
	/** Bekas pucat menyusut sekian bagian bar per detik. */
	private static final float DRAIN = 0.18f;
	private static final Map<UUID, Float> TRAIL = new HashMap<>();
	/** Kapan terakhir digambar. Tanpa bos, render tidak dipanggil sama sekali. */
	private static long last;
	private static int bottom = TOP;

	private BossBarView() {}

	/** Baris pertama yang bebas di bawah semua bar bos. */
	static int bottom() {
		return Util.getMillis() - last < 250 ? bottom : 5;
	}

	public static void render(GuiGraphics g, Map<UUID, LerpingBossEvent> events) {
		long now = Util.getMillis();
		float step = Math.min(200, now - last) / 1000f * DRAIN;
		last = now;
		TRAIL.keySet().retainAll(events.keySet());
		Font font = Minecraft.getInstance().font;
		int y = TOP;
		for (LerpingBossEvent event : events.values()) {
			if (y > g.guiHeight() / 3) {
				break;
			}
			float health = event.getProgress();
			float trail = Math.max(health, TRAIL.getOrDefault(event.getId(), health) - step);
			TRAIL.put(event.getId(), trail);
			int x = (g.guiWidth() - WIDTH) / 2;
			Fonts.centered(g, font, Fonts.name(event.getName()), g.guiWidth() / 2f, y + 10, 0xFFF7DC84);
			int top = y + 14;
			g.blitSprite(FRAME, x, top, WIDTH, 26);
			int full = Math.round(INNER * health);
			int ghost = Math.round(INNER * trail);
			g.fill(x + 11 + full, top + 5, x + 11 + ghost, top + 13, 0xFFE8D2B0);
			if (full > 0) {
				g.blitSprite(FILL, INNER, 8, 0, 0, x + 11, top + 5, full, 8);
			}
			for (int i = 1; i < 10; i++) {
				g.fill(x + 11 + i * 20, top + 5, x + 12 + i * 20, top + 13, 0x66000000);
			}
			y += STEP;
		}
		bottom = y + 2;
	}
}
