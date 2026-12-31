package com.mineadd.client.menu;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.item.gear.Gear;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Masuk dunia: jatuh di jurang selama dunia disiapkan, mendarat di lembah, lalu dunianya terbuka di balik bar film. */
public final class Entrance {
	private static final Identifier ABYSS = Stage.picture("menu/jurang"), VALLEY = Stage.picture("inventori/lembah");
	/** Milidetik sejak mendarat: adegannya paling singkat selama ini, lalu memudar, lalu judulnya masih tinggal. */
	private static final int LANDING = 1300, FADE = 500, TITLE = 2200;
	private static final float BAR = 23;
	private static boolean armed = true;
	private static long landed, opened;

	private Entrance() {}

	/** Sesudah keluar dari dunia, masuk berikutnya memutar adegannya lagi. */
	public static void reset() {
		armed = true;
		landed = opened = 0;
	}

	/** Layar hitam sebuah cerita sudah mengambil alih, jadi adegannya tidak boleh muncul lagi saat gambarnya kembali. */
	public static void tick() {
		if (CutsceneCamera.isCovered()) {
			armed = false;
			landed = opened = 0;
		}
	}

	public static boolean isPlaying() {
		return landed != 0;
	}

	private static Component name(Minecraft mc) {
		IntegratedServer server = mc.getSingleplayerServer();
		if (server != null) {
			return Component.literal(server.getWorldData().getLevelName());
		}
		return Component.literal(mc.getCurrentServer() == null ? "Minecraft" : mc.getCurrentServer().name);
	}

	/** Layar tunggu saat masuk dunia: jatuh selama servernya disiapkan, mendarat begitu dunianya diterima. false = pakai layar bawaan. */
	public static boolean wait(GuiGraphicsExtractor g, float progress) {
		if (Minecraft.getInstance().level == null) {
			fall(g, (int) (progress * 100));
			return true;
		}
		return land(g);
	}

	private static void fall(GuiGraphicsExtractor g, int progress) {
		Minecraft mc = Minecraft.getInstance();
		Stage stage = new Stage(g.guiWidth(), g.guiHeight());
		float seconds = Stage.seconds(), run = seconds * 420 % (2 * Stage.HEIGHT);
		// Dinding jurang bergulir ke atas; potongan kedua terbalik supaya sambungannya tidak terlihat
		for (int i = 0; i < 3; i++) {
			float y = i * Stage.HEIGHT - run;
			if (y > -Stage.HEIGHT && y < Stage.HEIGHT || i > 0) {
				boolean flipped = i == 1;
				stage.picture(g, ABYSS, -300, y, 600, Stage.HEIGHT, flipped ? 1 : 0, flipped ? 0 : 1, 1);
			}
		}
		for (int i = 0; i < 26; i++) {
			float x = Mth.frac(i * 0.618f) * 480 - 240, tall = 30 + 60 * Mth.frac(i * 0.271f), y = 300 - Mth.frac(i * 0.381f + seconds * (1.6f + i % 5 * 0.3f)) * 400;
			stage.rect(g, x, y, 0.75f, tall, 0x50D8F4FF);
		}
		WorldsScreen.rubble(g, stage, seconds, 12, 150);
		Figure.draw(g, stage.x(4 + Mth.sin(seconds * 1.7f) * 5), stage.y(166 + Mth.sin(seconds * 2.3f) * 4), 52 * stage.scale, Mth.sin(seconds) * 30, 24, Mth.sin(seconds * 1.3f) * 14, Figure.FLOAT, ItemStack.EMPTY, 0);
		stage.curtains(g, BAR);
		title(g, stage, name(mc), Component.translatable("mineadd.entrance.loading", Math.clamp(progress, 0, 100)), 1);
		float done = Math.clamp(progress / 100f, 0, 1);
		stage.rect(g, -240, Stage.HEIGHT - BAR, 480 * done, 1, 0xFF8CF6E4);
	}

	/** false = bukan sedang masuk dunia, jadi layar tunggu bawaannya yang dipakai. */
	private static boolean land(GuiGraphicsExtractor g) {
		if (armed) {
			armed = false;
			landed = Util.getMillis();
			opened = 0;
		}
		if (landed == 0 || opened != 0) {
			return false;
		}
		Stage stage = new Stage(g.guiWidth(), g.guiHeight());
		landing(g, stage, Util.getMillis() - landed);
		title(g, stage, name(Minecraft.getInstance()), day(Minecraft.getInstance()), 1);
		return true;
	}

	/** Di atas dunia yang sudah terbuka. */
	public static void overlay(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (landed == 0 || mc.gui.screen() instanceof LevelLoadingScreen) {
			return;
		}
		long now = Util.getMillis(), age = now - landed;
		if (opened == 0) {
			opened = Math.max(now, landed + LANDING);
		}
		long since = now - opened;
		if (since > FADE + TITLE || since >= 0 && CutsceneCamera.isActive()) { // adegan cerita punya bar dan judulnya sendiri
			landed = 0;
			return;
		}
		Stage stage = new Stage(g.guiWidth(), g.guiHeight());
		g.nextStratum(); // di atas tulisan lain
		if (since < 0) {
			landing(g, stage, age);
		} else {
			if (since < FADE) {
				// Mendarat berakhir dengan kilat putih yang memudar ke dunia aslinya
				g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (255 * (1 - Stage.ease(since / (float) FADE))) << 24 | 0xFFFFFF);
			}
			stage.curtains(g, BAR * (1 - Stage.ease((since - TITLE) / (float) FADE)));
		}
		title(g, stage, name(mc), day(mc), Math.clamp((FADE + TITLE - since) / 400f, 0, 1));
	}

	private static Component day(Minecraft mc) {
		IntegratedServer server = mc.getSingleplayerServer();
		long time = server != null ? server.overworld().getOverworldClockTime() : mc.level == null ? 0 : mc.level.getOverworldClockTime();
		return Component.translatable("mineadd.entrance.day", time / 24000 + 1);
	}

	private static void title(GuiGraphicsExtractor g, Stage stage, Component name, Component below, float alpha) {
		int a = (int) (255 * alpha) << 24;
		if (alpha < 0.03f) {
			return;
		}
		float size = stage.measure(name, 1.5f) > 400 ? 0.75f : 1.5f;
		stage.write(g, name, -212, 204, size, 0, a | 0xFFFFFF);
		stage.write(g, below, -211, 218, 0.75f, 0, a | 0xF7DC84);
	}

	private static void landing(GuiGraphicsExtractor g, Stage stage, long age) {
		float fall = Math.clamp(age / 260f, 0, 1), after = Math.max(0, age - 260) / 1000f, seconds = Stage.seconds();
		float shake = after < 0.35f && fall == 1 ? Mth.sin(after * 90) * 3 * (0.35f - after) / 0.35f : 0;
		g.pose().pushMatrix();
		g.pose().translate(0, shake * stage.scale);
		stage.backdrop(g, VALLEY, 60, 1);
		stage.shape(g, -14, 38, 192, -22, 46, 198, 0x50142808);
		dust(g, stage, after, fall == 1, true);
		ItemStack held = Minecraft.getInstance().player == null ? ItemStack.EMPTY : Minecraft.getInstance().player.getMainHandItem();
		Figure.draw(g, stage.x(12), stage.y(196 - 190 * (1 - fall * fall)), 63 * stage.scale, -20, 0, fall < 1 ? 14 * (1 - fall) : 0, Figure.LAND, held.isEmpty() ? new ItemStack(Gear.EMBER_GREATSWORD) : held, 1.25f);
		dust(g, stage, after, fall == 1, false);
		stage.motes(g, 50, seconds, -26, -22, 3, 0xF0FFB4D6, 10, 230);
		// Garis kecepatan dari tepi, hilang sesudah mendarat
		int alpha = (int) (170 * Math.clamp(1 - after * 1.6f, 0, 1));
		if (alpha > 4) {
			for (int i = 0; i < 28; i++) {
				float turn = i * 0.2244f + Mth.sin(i * 7f) * 0.08f, cos = Mth.cos(turn), sin = Mth.sin(turn), from = 190 + 40 * Mth.frac(i * 0.618f);
				g.pose().pushMatrix();
				g.pose().translate(stage.x(12), stage.y(120));
				g.pose().rotate(turn);
				float s = stage.scale;
				g.pose().scale(s, s);
				g.fill((int) (from * Math.max(0.62f, Math.abs(cos)) - (Math.abs(sin) > 0.7f ? 40 : 0)), 0, 330, 1, alpha << 24 | 0xFFFFFF);
				g.pose().popMatrix();
			}
		}
		g.pose().popMatrix();
		stage.curtains(g, BAR);
	}

	/** Kepulan debu kotak-kotak dari kaki. */
	private static void dust(GuiGraphicsExtractor g, Stage stage, float after, boolean landed, boolean behind) {
		if (!landed || after > 1.1f) {
			return;
		}
		for (int i = behind ? 0 : 1; i < 26; i += 2) {
			float side = i % 4 < 2 ? 1 : -1, reach = 20 + 90 * Mth.frac(i * 0.618f), out = Stage.ease(after * 1.5f);
			float size = (3 + 9 * Mth.frac(i * 0.271f)) * (1 - after / 1.1f), x = 12 + side * reach * out, y = 192 - 26 * Mth.frac(i * 0.443f) * out + (behind ? -4 : 6);
			stage.rect(g, x - size / 2, y - size, size, size, 0xFFF2EFE6);
			stage.rect(g, x - size / 2, y - size * 0.35f, size, size * 0.35f, 0xFFCBC8C4);
		}
	}
}
