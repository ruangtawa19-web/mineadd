package com.mineadd.client.ui;

import com.mineadd.net.LevelPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Level dan XP-nya di sudut kiri bawah, di bawah chat, dengan kabar singkat di atasnya. */
public final class LevelHud {
	private static final int GOLD = 0xFFF7DC84, DIM = 0xFF9AA2B8, BAR = 64, NOTE = 50;
	private static LevelPayload now;
	private static float shown;
	private static int note, gained, age = NOTE;

	private LevelHud() {}

	public static void update(LevelPayload payload) {
		boolean news = payload.gained() > 0 || payload.note() != LevelPayload.NONE;
		if (news) {
			// Beberapa monster yang mati berdekatan dijumlahkan
			gained = payload.gained() + (age < NOTE ? gained : 0);
			note = payload.note() == LevelPayload.NONE && note == LevelPayload.UP && age < NOTE ? LevelPayload.UP : payload.note();
			age = 0;
		}
		if (now == null || now.level() != payload.level()) {
			shown = 0;
		}
		now = payload;
	}

	/** 0 = belum ada kabar dari server. */
	public static int level() {
		return now == null ? 0 : now.level();
	}

	public static void clear() {
		now = null;
		age = NOTE;
	}

	public static void tick() {
		if (now != null) {
			shown = Mth.lerp(0.3f, shown, now.need() == 0 ? 1 : now.xp() / (float) now.need());
			age = Math.min(NOTE, age + 1);
		}
	}

	/** Baris hati tambahan dari level tertutup chat, yang berhenti 40 piksel dari bawah. */
	public static int chatLift(Minecraft mc) {
		int rows = mc.player == null || !mc.gameMode.canHurtPlayer() ? 1 : Mth.positiveCeilDiv(Mth.ceil(mc.player.getMaxHealth() + mc.player.getAbsorptionAmount()), 20);
		return rows < 2 ? 0 : 1 + (rows - 1) * Math.max(3, 12 - rows) + (mc.player.getArmorValue() > 0 ? 10 : 0);
	}

	public static void render(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (now == null || mc.options.hideGui || mc.player == null || mc.player.isSpectator() || !mc.gameMode.canHurtPlayer() || mc.screen instanceof ChatScreen) {
			return;
		}
		int x = 6, y = g.guiHeight() - 11;
		Fonts.outlined(g, mc.font, Fonts.name(Component.translatable("mineadd.level.short", now.level())), x, y - 4, GOLD);
		g.fill(x - 1, y - 1, x + BAR + 1, y + 6, 0xFF0B0C12);
		g.fill(x, y, x + BAR, y + 5, 0xFF262A39);
		int width = Mth.ceil(BAR * Mth.clamp(shown, 0, 1));
		g.fill(x, y, x + width, y + 5, 0xFFC98F2C);
		g.fill(x, y, x + width, y + 2, 0xFFF0C558);
		if (age < NOTE) {
			Component text = switch (note) {
				case LevelPayload.UP -> Component.translatable("mineadd.level.up");
				case LevelPayload.WEAK -> Component.translatable("mineadd.level.weak");
				case LevelPayload.DRAINED -> Component.translatable("mineadd.level.drained");
				default -> Component.literal("+" + gained + " XP");
			};
			g.drawString(mc.font, text, x, y - 24, note == LevelPayload.WEAK || note == LevelPayload.DRAINED ? DIM : GOLD, true);
		}
	}
}
