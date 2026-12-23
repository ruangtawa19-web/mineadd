package com.mineadd.client.ui;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.magic.Skill;
import com.mineadd.net.HitPayload;
import com.mineadd.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Di bawah bidikan: tiga permata pukulan beruntun, dan bar pengisian Tombak Bintang. */
public final class WandHud {
	private static final ResourceLocation GEM_OFF = Mineadd.id("combo_off"), GEM_ON = Mineadd.id("combo_on"), GEM_FULL = Mineadd.id("combo_full"),
			BAR = Mineadd.id("charge_bar"), FILL = Mineadd.id("charge_fill"),
			FILL_FULL = Mineadd.id("charge_full");
	private static final int GEM = 7, WIDTH = 38;
	/** Ketukan yang lebih singkat dari ini belum terlihat sebagai pengisian. */
	private static final int TAP = 5;
	private static final int FLASH = 10;

	private static int step, stepLeft;

	private WandHud() {}

	public static void cast(int kind) {
		if (kind == HitPayload.LANCE) {
			step = 0;
		} else if (kind != HitPayload.HIT && kind != HitPayload.SKILL) {
			step = kind;
			stepLeft = kind == HitPayload.FINISHER ? FLASH : Balance.COMBO_WINDOW;
		}
	}

	public static void clear() {
		step = stepLeft = 0;
	}

	public static void tick() {
		if (stepLeft > 0 && --stepLeft == 0) {
			step = 0;
		}
	}

	/** Seberapa penuh Tombak Bintang sedang diisi, 0 sampai 1. */
	public static float charging(Player player) {
		if (player == null || !VitalsHud.ready(Skill.LANCE) || !player.isUsingItem() || !player.getUseItem().is(ModItems.WAND_BEGINNER)) {
			return 0;
		}
		return Mth.clamp((player.getTicksUsingItem() - TAP) / (float) (Balance.LANCE_CHARGE - TAP), 0, 1);
	}

	public static void render(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null || mc.player.isSpectator() || !mc.player.isHolding(ModItems.WAND_BEGINNER)) {
			return;
		}
		int x = (g.guiWidth() - WIDTH) / 2, y = g.guiHeight() / 2 + 13;
		for (int i = 0; i < HitPayload.FINISHER; i++) {
			g.blitSprite(i >= step ? GEM_OFF : step == HitPayload.FINISHER ? GEM_FULL : GEM_ON, (g.guiWidth() - 3 * GEM - 2) / 2 + i * (GEM + 1), y + 1, GEM, GEM);
		}
		float charge = charging(mc.player);
		if (charge > 0) {
			g.blitSprite(BAR, x, y + 12, WIDTH, 5);
			int fill = Math.max(1, Math.round((WIDTH - 2) * charge));
			g.blitSprite(charge >= 1 ? FILL_FULL : FILL, WIDTH - 2, 3, 0, 0, x + 1, y + 13, fill, 3);
		}
	}
}
