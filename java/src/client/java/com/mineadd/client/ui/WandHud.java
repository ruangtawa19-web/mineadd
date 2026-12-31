package com.mineadd.client.ui;

import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.item.gear.WeaponItem;
import com.mineadd.magic.BasicMagic;
import com.mineadd.magic.Finisher;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Streak;
import com.mineadd.net.StreakPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Di bawah bidikan: permata rantai pukulan, hitungan kombo, dan bar pengisian Tombak Sihir. */
public final class WandHud {
	private static final Identifier GEM_OFF = Mineadd.id("combo_off"), GEM_ON = Mineadd.id("combo_on"), GEM_FULL = Mineadd.id("combo_full"),
			BAR = Mineadd.id("charge_bar"), FILL = Mineadd.id("charge_fill"),
			FILL_FULL = Mineadd.id("charge_full");
	private static final int GEM = 7, WIDTH = 38;
	/** Ketukan yang lebih singkat dari ini belum terlihat sebagai pengisian. */
	private static final int TAP = 5;
	/** Tick angka kombonya membesar tiap bertambah. */
	private static final int POP = 5;

	private static StreakPayload streak = StreakPayload.NONE;
	private static int pop;

	private WandHud() {}

	/** Jongkok + klik kiri dengan Tongkat Pemula: ganti elemen serangan biasanya. */
	public static void register() {
		ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
			if (!player.isShiftKeyDown() || !(player.getMainHandItem().getItem() instanceof BeginnerWandItem wand) || !wand.isGate()) {
				return false;
			}
			if (clicks > 0 && ClientPlayNetworking.canSend(BasicMagic.Next.TYPE)) {
				ClientPlayNetworking.send(new BasicMagic.Next());
			}
			return true;
		});
	}

	public static void update(StreakPayload payload) {
		if (payload.hits() > streak.hits()) {
			pop = POP;
		}
		streak = payload;
	}

	public static StreakPayload streak() {
		return streak;
	}

	public static void clear() {
		streak = StreakPayload.NONE;
		pop = 0;
	}

	public static void tick() {
		pop = Math.max(0, pop - 1);
	}

	/** Seberapa penuh Tombak Sihir sedang diisi, 0 sampai 1. */
	public static float charging(Player player) {
		if (player == null || !VitalsHud.ready(Skill.LANCE) || !player.isUsingItem() || !(player.getUseItem().getItem() instanceof BeginnerWandItem)) {
			return 0;
		}
		return Math.clamp((player.getTicksUsingItem() - TAP) / (float) (Balance.LANCE_CHARGE - TAP), 0, 1);
	}

	public static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.hud.isHidden() || mc.player == null || mc.player.isSpectator()) {
			return;
		}
		counter(g, mc);
		boolean wand = BeginnerWandItem.holds(mc.player);
		if (!wand && !(mc.player.getMainHandItem().getItem() instanceof WeaponItem)) {
			return;
		}
		// Enam permata; yang ketiga dan keenam menyala penuh karena di situ penutupnya keluar
		int x = (g.guiWidth() - WIDTH) / 2, y = g.guiHeight() / 2 + 13, row = Streak.LENGTH * (GEM + 1) + 2;
		for (int i = 0; i < Streak.LENGTH; i++) {
			g.blitSprite(GuiPipeline.TEXTURED, i >= streak.step() ? GEM_OFF : Finisher.at(i + 1) ? GEM_FULL : GEM_ON, (g.guiWidth() - row) / 2 + i * (GEM + 1) + i / 3 * 3, y + 1, GEM, GEM);
		}
		float charge = wand ? charging(mc.player) : 0;
		if (charge > 0) {
			g.blitSprite(GuiPipeline.TEXTURED, BAR, x, y + 12, WIDTH, 5);
			int fill = Math.max(1, Math.round((WIDTH - 2) * charge));
			g.blitSprite(GuiPipeline.TEXTURED, charge >= 1 ? FILL_FULL : FILL, WIDTH - 2, 3, 0, 0, x + 1, y + 13, fill, 3);
		}
	}

	/** Hitungan kena di kanan bidikan, dengan tambahan damage dan banyaknya skill yang tersambung di bawahnya. */
	private static void counter(GuiGraphicsExtractor g, Minecraft mc) {
		if (streak.hits() < 2) {
			return;
		}
		int color = streak.percent() >= 50 ? 0xFFFF9A3C : streak.percent() > 0 ? 0xFFF2D27A : 0xFFE8E6F0;
		float x = g.guiWidth() / 2f + 34, y = g.guiHeight() / 2f - 4, big = 1 + 0.35f * pop / POP;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(big, big);
		Fonts.outlined(g, mc.font, Fonts.name(Component.translatable("mineadd.combo.hits", streak.hits())), 0, 0, color);
		g.pose().popMatrix();
		if (streak.percent() > 0 || streak.links() > 0) {
			Component line = streak.links() == 0 ? Component.translatable("mineadd.combo.bonus", streak.percent())
					: Component.translatable("mineadd.combo.linked", streak.percent(), streak.links());
			Fonts.outlined(g, mc.font, line, x, y + 11, 0xFFCFC8E0);
		}
	}
}
