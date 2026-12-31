package com.mineadd.client.ui;

import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.net.BannerPayload;
import com.mineadd.net.HudPayload;
import com.mineadd.net.TalkPayload;
import com.mineadd.vista.Vista;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Tampilan selama di dungeon: panel tim, panel tujuan, kotak dialog, dan judul besar. */
public final class DungeonHud {
	private static final Identifier PANEL = Mineadd.id("panel");
	private static final Identifier PANEL_SMALL = Mineadd.id("panel_small");
	private static final Identifier PANEL_DOWN = Mineadd.id("panel_down");
	private static final Identifier HEALTH = Mineadd.id("bar_health");
	private static final Identifier MONSTER = Mineadd.id("bar_monster");
	private static final int GOLD = 0xFFE9C46A, TEXT = 0xFFE6E8F0, DIM = 0xFF9AA2B8, MANA = 0xFF4F86F0, ENERGY = 0xFFECBC34;
	private static final int ROW = 27, BAR = 64, COLUMN = 98;
	/** Tanpa nama, potret dengan bar nyawa di bawahnya, untuk layar yang tidak muat. */
	private static final int SMALL_ROW = 30, SMALL_COLUMN = 32;
	/** Huruf per tick, dan lama kalimat bertahan setelah selesai ditulis. */
	private static final float TYPING = 1.6f;
	private static final int TALK_HOLD = 70;

	private static HudPayload hud;
	private static BannerPayload banner;
	private static int bannerAge;
	private static TalkPayload talk;
	private static int talkAge;
	private static int objectiveBottom;

	private DungeonHud() {}

	public static void update(HudPayload payload) {
		hud = payload;
		if (payload.party().isEmpty()) {
			talk = null; // tidak ada lagi yang hidup untuk menyelesaikan kalimatnya
		}
	}

	public static void show(BannerPayload payload) {
		banner = payload;
		bannerAge = 0;
	}

	public static void talk(TalkPayload payload) {
		talk = payload; // kalimat lama dibuang, supaya tidak ada yang bicara terlambat
		talkAge = 0;
	}

	public static void clear() {
		hud = null;
		banner = null;
		talk = null;
	}

	public static void tick() {
		if (CutsceneCamera.isActive()) {
			return;
		}
		if (!Skin.inDungeon() && !(Minecraft.getInstance().level != null && Vista.isInside(Minecraft.getInstance().level))) {
			hud = null;
		}
		if (banner != null && ++bannerAge > Banner.TICKS) {
			banner = null;
		}
		if (talk != null && ++talkAge > talk.text().getString().length() / TYPING + TALK_HOLD) {
			talk = null;
		}
	}

	public static void render(GuiGraphicsExtractor g, float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.hud.isHidden()) {
			return;
		}
		if (hud != null && !hud.party().isEmpty() && !mc.getDebugOverlay().showDebugScreen()) {
			renderParty(g, mc.font);
			renderObjective(g, mc.font);
		}
		if (banner != null) {
			Banner.render(g, mc.font, banner.title(), banner.subtitle(), banner.rgb(), bannerAge + partial, g.guiHeight() * 0.36f);
		}
		if (talk != null) {
			g.pose().pushMatrix();
			renderTalk(g, mc.font, talkAge + partial);
			g.pose().popMatrix();
		}
	}

	private static void bar(GuiGraphicsExtractor g, Identifier fill, int x, int y, int length, float amount) {
		g.fill(x - 1, y - 1, x + length + 1, y + 6, 0xFF0B0C12);
		g.fill(x, y, x + length, y + 5, 0xFF262A39);
		int width = Mth.ceil(length * Math.clamp(amount, 0, 1));
		if (width > 0) {
			g.blitSprite(GuiPipeline.TEXTURED, fill, BAR, 5, 0, 0, x, y, width, 5);
		}
	}

	/** Bar tipis di bawah nyawa: kiri mana, kanan energi. */
	private static void thin(GuiGraphicsExtractor g, String fill, int x, int y, float amount) {
		g.fill(x - 1, y - 1, x + 32, y + 3, 0xFF0B0C12);
		g.fill(x, y, x + 31, y + 2, 0xFF262A39);
		int width = Mth.ceil(31 * Math.clamp(amount, 0, 1));
		if (width > 0) {
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(fill), 31, 2, 0, 0, x, y, width, 2);
		}
	}

	/** Versi berdiri untuk layar kecil, di samping potret. */
	private static void tube(GuiGraphicsExtractor g, int rgb, int x, int y, float amount) {
		g.fill(x - 1, y - 1, x + 3, y + 26, 0xFF0B0C12);
		g.fill(x, y, x + 2, y + 25, 0xFF262A39);
		g.fill(x, y + 25 - Mth.ceil(25 * Math.clamp(amount, 0, 1)), x + 2, y + 25, rgb);
	}

	private static void renderParty(GuiGraphicsExtractor g, Font font) {
		// Mulai di bawah panel nyawa, berhenti di atas level dan baris chat terakhir
		int top = StatusPanel.bottom(), room = g.guiHeight() - top - 60;
		int size = hud.party().size(), perColumn = Math.max(1, room / ROW);
		// Bar bos ada di tengah atas, jadi daftar tim tidak boleh sampai ke sana
		boolean small = 5 + Mth.positiveCeilDiv(size, perColumn) * COLUMN > (g.guiWidth() - BossBarView.WIDTH) / 2;
		float scale = 1;
		if (small) {
			perColumn = Math.max(1, room / SMALL_ROW);
			// Saat bar bos tampil ruangnya tinggal sedikit: potret mengecil dalam piksel bulat, bukan berjajar sampai menutupi pemain
			int gui = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
			for (int pixels = gui - 1; pixels > 0 && 5 + Mth.positiveCeilDiv(size, perColumn) * SMALL_COLUMN * scale > g.guiWidth() / 3f; pixels--) {
				scale = pixels / (float) gui;
				perColumn = Math.max(1, (int) (room / (SMALL_ROW * scale)));
			}
		}
		g.pose().pushMatrix();
		g.pose().translate(5, top);
		g.pose().scale(scale, scale);
		for (int i = 0; i < hud.party().size(); i++) {
			HudPayload.Member m = hud.party().get(i);
			boolean down = m.back() != 0;
			int x = i / perColumn * (small ? SMALL_COLUMN : COLUMN);
			int y = i % perColumn * (small ? SMALL_ROW : ROW);
			if (top + (y + (small ? SMALL_ROW : ROW)) * scale > ComboHud.ceiling()) {
				continue; // tertutup daftar kombo selama tombolnya ditahan
			}
			g.blitSprite(GuiPipeline.TEXTURED, down ? PANEL_DOWN : PANEL_SMALL, x, y, 22, 22);
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("portrait/" + m.id()), x + 3, y + 3, 16, 16);
			if (down) {
				g.fill(x + 3, y + 3, x + 19, y + 19, 0xA0101018);
				g.centeredText(font, m.back() < 0 ? "" : String.valueOf(m.back()), x + 11, y + 7, 0xFFFFFFFF);
			}
			if (small) {
				bar(g, HEALTH, x + 1, y + 22, 20, m.health());
				tube(g, MANA, x + 23, y + 1, m.mana());
				tube(g, ENERGY, x + 27, y + 1, m.energy());
				continue;
			}
			Fonts.outlined(g, font, Fonts.name(m.name()), x + 26, y + 11, down ? DIM : TEXT);
			bar(g, HEALTH, x + 27, y + 15, BAR, m.health());
			thin(g, "vital/mana_small", x + 27, y + 22, m.mana());
			thin(g, "vital/energy_small", x + 60, y + 22, m.energy());
		}
		g.pose().popMatrix();
	}

	/** Tepi bawah papan tujuan di kanan atas, 0 kalau tidak ada. */
	public static int objectiveBottom() {
		return hud == null ? 0 : objectiveBottom;
	}

	private static void renderObjective(GuiGraphicsExtractor g, Font font) {
		Component goal = Fonts.name(Component.translatable("mineadd.objective." + hud.objective()));
		boolean waves = hud.nextWave() >= 0;
		int width = Math.max(font.width(goal) + 20, 118);
		int x = g.guiWidth() - width - 5;
		int y = x < (g.guiWidth() + BossBarView.WIDTH) / 2 + 4 ? BossBarView.bottom() : 5;
		g.blitSprite(GuiPipeline.TEXTURED, PANEL, x, y, width, waves ? 46 : 22);
		objectiveBottom = y + (waves ? 46 : 22) + 2;
		Fonts.outlined(g, font, goal, x + 10, y + 15, GOLD);
		if (!waves) {
			return;
		}
		int right = x + width - 9;
		String time = String.format("%d:%02d", hud.nextWave() / 60, hud.nextWave() % 60);
		g.text(font, Component.translatable(hud.objective().startsWith("floor_") ? "mineadd.hud.birth" : "mineadd.hud.wave"), x + 10, y + 19, DIM, true);
		g.text(font, time, right - font.width(time), y + 19, hud.nextWave() <= 10 ? 0xFFF4715C : TEXT, true);
		bar(g, MONSTER, x + 11, y + 32, BAR, hud.monsters() / (float) hud.maxMonsters());
		String count = hud.monsters() + "/" + hud.maxMonsters();
		g.text(font, count, right - font.width(count), y + 31, TEXT, true);
	}

	private static void renderTalk(GuiGraphicsExtractor g, Font font, float age) {
		int width = Math.min(270, g.guiWidth() - 24);
		int x = (g.guiWidth() - width) / 2;
		List<FormattedCharSequence> lines = font.split(talk.text(), width - 62);
		int height = Math.max(46, 28 + lines.size() * 10);
		float open = Math.clamp(age / 5, 0, 1);
		int y = g.guiHeight() - VitalsHud.height(Minecraft.getInstance()) - height + Math.round((1 - open) * 10);
		g.blitSprite(GuiPipeline.TEXTURED, PANEL, x, y, width, height);
		g.blitSprite(GuiPipeline.TEXTURED, PANEL_SMALL, x + 7, y + 4, 38, 38);
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("portrait/" + talk.speaker()), x + 10, y + 7, 32, 32);
		Fonts.outlined(g, font, Fonts.name(talk.name()), x + 51, y + 16, GOLD);
		int left = (int) (age * TYPING);
		for (int i = 0; i < lines.size() && left > 0; i++) {
			left -= typed(g, font, lines.get(i), x + 51, y + 22 + i * 10, left);
		}
	}

	/** Gambar paling banyak limit huruf dari satu baris. @return jumlah huruf di baris itu */
	private static int typed(GuiGraphicsExtractor g, Font font, FormattedCharSequence line, int x, int y, int limit) {
		StringBuilder text = new StringBuilder();
		line.accept((index, style, code) -> {
			text.appendCodePoint(code);
			return true;
		});
		g.text(font, text.substring(0, Math.min(limit, text.length())), x, y, TEXT, true);
		return text.length();
	}
}
