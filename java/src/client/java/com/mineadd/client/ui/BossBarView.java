package com.mineadd.client.ui;

import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.entity.BossBars;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Bar bos. Bos yang punya gambar sendiri digambar berbentuk dirinya; yang lain memakai bingkai emas. Nyawa yang baru hilang tertinggal sebentar sebagai bekas pucat. */
public final class BossBarView {
	private static final Identifier FRAME = Mineadd.id("boss_frame");
	private static final Identifier FILL = Mineadd.id("boss_fill");
	/** Bingkai paling lebar, untuk menjaga jarak panel di kiri dan kanan. */
	static final int WIDTH = 256;
	private static final int TOP = 4, PLAIN = 222, INNER = 200, STEP = 40;
	/** Bar berbentuk bos: tinggi gambar, letak rongganya, dan lamanya bergetar saat kena, dalam milidetik. */
	private static final int SHAPE_HEIGHT = 52, SHAPE_X = 50, SHAPE_Y = 26, SHAPE_INNER = 172, SHAPE_BAR = 10, SHAKE = 220;
	/** Bekas pucat menyusut sekian bagian bar per detik. */
	private static final float DRAIN = 0.18f;
	private static final float[] HYDRA_PHASE = {Balance.HYDRA_BOSS_RAGE};
	private static final Map<UUID, Float> TRAIL = new HashMap<>(), SEEN = new HashMap<>();
	private static final Map<UUID, Long> HIT = new HashMap<>();
	/** Kapan terakhir digambar. Tanpa bos, render tidak dipanggil sama sekali. */
	private static long last;
	private static int bottom = TOP;

	private BossBarView() {}

	/** Baris pertama yang bebas di bawah semua bar bos. */
	static int bottom() {
		return Util.getMillis() - last < 250 ? bottom : 5;
	}

	public static void render(GuiGraphicsExtractor g, Map<UUID, LerpingBossEvent> events) {
		long now = Util.getMillis();
		float step = Math.min(200, now - last) / 1000f * DRAIN;
		last = now;
		TRAIL.keySet().retainAll(events.keySet());
		SEEN.keySet().retainAll(events.keySet());
		HIT.keySet().retainAll(events.keySet());
		Font font = Minecraft.getInstance().font;
		int y = TOP;
		for (LerpingBossEvent event : events.values()) {
			if (y > g.guiHeight() / 3) {
				break;
			}
			float health = event.getProgress();
			float trail = Math.max(health, TRAIL.getOrDefault(event.getId(), health) - step);
			TRAIL.put(event.getId(), trail);
			String shape = BossBars.shape(event.getName());
			if (shape != null) {
				// Nyawa turun halus di client, jadi yang dihitung pukulan adalah turunnya yang terasa
				if (SEEN.getOrDefault(event.getId(), health) - health > 0.002f) {
					HIT.put(event.getId(), now);
				}
				SEEN.put(event.getId(), health);
				renderShape(g, font, event, shape, y, health, trail, now - HIT.getOrDefault(event.getId(), 0L));
				y += SHAPE_HEIGHT + 4;
				continue;
			}
			int x = (g.guiWidth() - PLAIN) / 2;
			Fonts.centered(g, font, Fonts.name(event.getName()), g.guiWidth() / 2f, y + 10, 0xFFF7DC84);
			int top = y + 14;
			g.blitSprite(GuiPipeline.TEXTURED, FRAME, x, top, PLAIN, 26);
			int full = Math.round(INNER * health);
			int ghost = Math.round(INNER * trail);
			g.fill(x + 11 + full, top + 5, x + 11 + ghost, top + 13, 0xFFE8D2B0);
			if (full > 0) {
				g.blitSprite(GuiPipeline.TEXTURED, FILL, INNER, 8, 0, 0, x + 11, top + 5, full, 8);
			}
			for (int i = 1; i < 10; i++) {
				g.fill(x + 11 + i * 20, top + 5, x + 12 + i * 20, top + 13, 0x66000000);
			}
			y += STEP;
		}
		bottom = y + 2;
	}

	/** Bosnya di kiri, senjatanya jadi bar. Permata di bawah menandai pergantian fase dan padam setelah terlewati. */
	private static void renderShape(GuiGraphicsExtractor g, Font font, LerpingBossEvent event, String shape, int y, float health, float trail, long sinceHit) {
		int x = (g.guiWidth() - WIDTH) / 2, shake = sinceHit < SHAKE ? (int) (sinceHit / 40 % 2) * 2 - 1 : 0;
		x += shake;
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("boss/" + shape), x, y, WIDTH, SHAPE_HEIGHT);
		int left = x + SHAPE_X, top = y + SHAPE_Y, full = Mth.ceil(SHAPE_INNER * health), ghost = Mth.ceil(SHAPE_INNER * trail);
		g.fill(left + full, top, left + ghost, top + SHAPE_BAR, 0xFFE8D2B0);
		if (full > 0) {
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("boss/" + shape + "_fill"), SHAPE_INNER, SHAPE_BAR, 0, 0, left, top, full, SHAPE_BAR);
			g.fill(left + full - 1, top, left + full, top + SHAPE_BAR, 0xFFFFC2A0);
		}
		if (sinceHit < SHAKE / 2) {
			g.fill(left, top, left + full, top + SHAPE_BAR, 0x50FFFFFF);
		}
		for (float at : shape.equals("gravewarden") ? Balance.BOSS_PHASE_AT : HYDRA_PHASE) {
			int gem = left + Math.round(SHAPE_INNER * at);
			g.fill(gem, top, gem + 1, top + SHAPE_BAR, 0x90000000);
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(health > at ? "boss/phase_on" : "boss/phase_off"), gem - 3, top + SHAPE_BAR + 2, 7, 7);
		}
		Fonts.centered(g, font, Fonts.name(event.getName()), left + SHAPE_INNER / 2f - shake, y + 17, 0xFFF7DC84);
	}
}
