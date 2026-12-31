package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.Vitals;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;

/** Panel kristal di kiri atas: nyawa, zirah, mana, dan energi. Menggantikan hati dan zirah bawaan. Gambarnya dari models/hud.py. */
public final class StatusPanel {
	private static final ResourceLocation PANEL = Mineadd.id("vital/panel");
	/** Semua ukuran di dalam panel memakai piksel gambarnya sendiri, dua kali lebih rapat daripada tampilan. */
	private static final int WIDTH = 214, HEIGHT = 100, TOP = 5, ROW = 19, BAR = 72, RIGHT = 200, MARGIN = 3, FULL_ARMOR = 20;
	/** Enam warna dari baris atas sampai bawah bar. */
	private static final int[] RED = {0xFFFF6A5E, 0xFFFA2E30, 0xFFF01C22, 0xFFE81820, 0xFFC4101A, 0xFF960A14},
			POISON = {0xFFC6E86A, 0xFF9CC83A, 0xFF86B42A, 0xFF7AA824, 0xFF5E861A, 0xFF446412},
			WITHER = {0xFF77707C, 0xFF4C4652, 0xFF3E3944, 0xFF36313C, 0xFF2A2630, 0xFF1E1B24},
			FROZEN = {0xFFD6F6FF, 0xFF9CE2FA, 0xFF7CD0F2, 0xFF6CC4EA, 0xFF4EA4CE, 0xFF3682AC},
			GOLD = {0xFFFFF0A6, 0xFFFFD84E, 0xFFF8C42C, 0xFFF0B820, 0xFFCC9412, 0xFFA0700A},
			STEEL = {0xFFECEAEE, 0xFFCFCCD2, 0xFFBFBCC4, 0xFFB4B1BA, 0xFF96929C, 0xFF76727C},
			MANA = {0xFFC08CFF, 0xFF9A58FF, 0xFF8840FC, 0xFF7C32F4, 0xFF6222D0, 0xFF4A169E},
			ENERGY = {0xFFFFE27A, 0xFFFFC43A, 0xFFFBB01E, 0xFFF4A414, 0xFFD0840C, 0xFFA26206};
	/** Bekas pucat bar nyawa menyusut sekian bagian per tick. */
	private static final float DRAIN = 0.02f;

	private static float health = -1, trail;

	private StatusPanel() {}

	static void clear() {
		health = -1;
	}

	static void tick(LocalPlayer player) {
		if (player == null) {
			return;
		}
		float now = Mth.clamp(player.getHealth() / player.getMaxHealth(), 0, 1);
		health = health < 0 ? now : Mth.lerp(0.5f, health, now);
		trail = Math.max(health, trail - DRAIN);
	}

	private static boolean shown(Minecraft mc) {
		return !mc.options.hideGui && mc.player != null && mc.gameMode != null && mc.gameMode.canHurtPlayer() && !mc.getDebugOverlay().showDebugScreen();
	}

	/** Satu piksel gambar = bilangan bulat piksel layar, supaya tetap tajam di semua ukuran tampilan. */
	private static float scale(Minecraft mc) {
		int gui = Math.max(1, (int) mc.getWindow().getGuiScale());
		return (gui + 1) / 2 / (float) gui;
	}

	/** Di layar sempit panel turun ke bawah bar bos, bukan menimpanya. */
	private static int top(Minecraft mc) {
		return MARGIN + WIDTH * scale(mc) > (mc.getWindow().getGuiScaledWidth() - BossBarView.WIDTH) / 2f ? Math.max(MARGIN, BossBarView.bottom() - 2) : MARGIN;
	}

	/** Baris pertama yang bebas di sudut kiri atas. */
	static int bottom() {
		Minecraft mc = Minecraft.getInstance();
		return shown(mc) ? top(mc) + Mth.ceil(HEIGHT * scale(mc)) + 2 : 5;
	}

	static void render(GuiGraphics g, float mana, float energy, boolean noMana, boolean noEnergy) {
		Minecraft mc = Minecraft.getInstance();
		if (!shown(mc)) {
			return;
		}
		LocalPlayer player = mc.player;
		g.pose().pushPose();
		g.pose().translate(MARGIN, top(mc), 0);
		g.pose().scale(scale(mc), scale(mc), 1);
		RenderSystem.enableBlend(); // papannya tembus pandang, dan keadaan sebelumnya tidak tentu
		RenderSystem.defaultBlendFunc();
		g.blitSprite(PANEL, 0, 0, WIDTH, HEIGHT);

		int[] blood = player.hasEffect(MobEffects.POISON) ? POISON : player.hasEffect(MobEffects.WITHER) ? WITHER : player.isFullyFrozen() ? FROZEN : RED;
		int now = Mth.ceil(player.getHealth()), most = Mth.ceil(player.getMaxHealth()), extra = Mth.ceil(player.getAbsorptionAmount());
		boolean low = player.getHealth() <= player.getMaxHealth() / 4, beat = low && player.tickCount / 5 % 2 == 0;
		String total = " / " + number(most), text = number(now) + (extra > 0 ? "+" + number(extra) : "") + total;
		gauge(g, mc.font, 0, blood, health, trail, extra / (float) most, text, number(most) + total, beat ? 0xFFFF8A7A : 0xFFFFFFFF, beat || player.hurtTime > 6);
		int armor = player.getArmorValue();
		gauge(g, mc.font, 1, STEEL, armor / (float) FULL_ARMOR, 0, 0, number(armor), "00", 0xFFFFFFFF, false);
		total = " / " + number(Vitals.MAX);
		gauge(g, mc.font, 2, MANA, mana / Vitals.MAX, 0, 0, number(Mth.floor(VitalsHud.mana())) + total, number(Vitals.MAX) + total, 0xFFFFFFFF, noMana);
		gauge(g, mc.font, 3, ENERGY, energy / Vitals.MAX, 0, 0, number(Mth.floor(VitalsHud.energy())) + total, number(Vitals.MAX) + total, 0xFFFFFFFF, noEnergy);
		g.pose().popPose();
	}

	/** Bar berujung lancip dan angkanya. widest = tulisan terpanjang yang wajar, supaya panjang bar tidak berubah tiap angkanya berganti. */
	private static void gauge(GuiGraphics g, Font font, int row, int[] colors, float amount, float ghost, float shield, String text, String widest, int ink, boolean alarm) {
		int y = TOP + row * ROW + 6, length = RIGHT - Math.max(font.width(text), font.width(widest)) - 6 - BAR;
		int full = amount <= 0 ? 0 : Math.max(1, Math.round(length * Math.min(1, amount))), pale = Math.round(length * Math.min(1, ghost)), gold = Math.round(length * Math.min(1, shield));
		g.fill(BAR - 1, y - 1, BAR + length - 2, y + 7, alarm ? 0xFFFF5A4A : 0xFF0B0910);
		for (int i = 0; i < 6; i++) {
			int end = BAR + length - (i < 3 ? 2 - i : i - 3), line = y + i;
			g.fill(end, line, end + 1, line + 1, alarm ? 0xFFFF5A4A : 0xFF0B0910);
			g.fill(BAR, line, end, line + 1, i == 0 ? 0xFF1E1A24 : 0xFF38333E);
			g.fill(BAR, line, Math.min(end, BAR + pale), line + 1, 0xFFE8D2B0);
			g.fill(BAR, line, Math.min(end, BAR + full), line + 1, colors[i]);
			if (i >= 4) { // hati kuning: garis emas di bagian bawah
				g.fill(BAR, line, Math.min(end, BAR + gold), line + 1, GOLD[i - 3]);
			}
		}
		g.drawString(font, text, RIGHT - font.width(text), y - 1, ink, true);
	}

	/** 9999 apa adanya, lalu 12.5K, 840K, 1.2M. Dibulatkan ke bawah supaya tidak pernah menjanjikan lebih. */
	static String number(int value) {
		if (value < 10_000) {
			return String.valueOf(value);
		}
		int unit = value < 1_000_000 ? 1000 : 1_000_000, tenths = value / (unit / 10);
		String text = tenths % 10 == 0 || tenths >= 1000 ? String.valueOf(tenths / 10) : String.format(Locale.ROOT, "%d.%d", tenths / 10, tenths % 10);
		return text + (unit == 1000 ? "K" : "M");
	}
}
