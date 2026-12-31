package com.mineadd.client.ui;

import net.minecraft.util.ARGB;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.magic.craft.CraftBook;
import com.mineadd.magic.craft.CraftPayloads;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.magic.craft.Formula;
import com.mineadd.registry.ModSounds;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;

/** Empat slot racikan di sisi client: isinya, tombolnya, dan kotaknya di samping daftar kombo. Slot ke-n dipakai dengan mengetuk huruf ke-n dari W A S D dua kali. */
public final class CraftHud {
	/** Tombol langsung, sengaja kosong; bisa diisi di menu Kontrol. */
	static final List<KeyMapping> KEYS = IntStream.rangeClosed(1, CraftBook.SLOTS).mapToObj(i -> new KeyMapping("key.mineadd.craft" + i, InputConstants.UNKNOWN.getValue(), VitalsHud.CATEGORY)).toList();
	static final int SLOT = 22;
	private static final int CARD = 27, ROW = 34;

	private static final Formula[] SLOTS = new Formula[CraftBook.SLOTS];

	private CraftHud() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CraftPayloads.Slots.TYPE, (payload, context) -> {
			for (int i = 0; i < SLOTS.length && i < payload.slots().size(); i++) {
				SLOTS[i] = payload.slots().get(i).orElse(null);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(CraftPayloads.Open.TYPE, (payload, context) -> context.client().gui.setScreen(new CraftScreen(payload.pos())));
	}

	public static void clear() {
		Arrays.fill(SLOTS, null);
	}

	static Formula get(int slot) {
		return SLOTS[slot];
	}

	/** Ada racikan yang cocok dengan benda di tangan. */
	static boolean usable(LocalPlayer player) {
		return Arrays.stream(SLOTS).anyMatch(f -> f != null && CraftBook.holds(player, f));
	}

	static void tick(Minecraft mc) {
		for (int i = 0; i < KEYS.size(); i++) {
			while (KEYS.get(i).consumeClick()) {
				if (mc.player != null && mc.gui.screen() == null) {
					press(mc.player, i);
				}
			}
		}
	}

	static boolean ready(LocalPlayer player, int slot) {
		Formula formula = SLOTS[slot];
		return formula != null && CraftBook.holds(player, formula)
				&& VitalsHud.affords(player, formula.shape().spell ? CraftBook.price(player, formula) : 0, formula.shape().spell ? 0 : formula.price());
	}

	static void press(LocalPlayer player, int slot) {
		Formula formula = SLOTS[slot];
		if (formula == null) {
			player.sendOverlayMessage(Component.translatable("mineadd.craft.empty_slot"));
			player.playSound(ModSounds.DENIED, 0.7f, 1);
			return;
		}
		int price = CraftBook.price(player, formula);
		if (VitalsHud.blocked(player, CraftBook.holds(player, formula), formula.shape().spell ? price : 0, formula.shape().spell ? 0 : price)) {
			return;
		}
		if (ClientPlayNetworking.canSend(CraftPayloads.Use.TYPE)) {
			ClientPlayNetworking.send(new CraftPayloads.Use(slot));
		}
	}

	/** Slot racikan dua kali dua di kiri daftar kombo, supaya bidikan di tengah layar tetap terlihat. Layar yang terlalu sempit memakai satu baris di atas daftarnya. */
	static int renderBeside(GuiGraphicsExtractor g, Minecraft mc, int panelLeft, int panelTop, int panelTall, int chord) {
		if (Arrays.stream(SLOTS).allMatch(f -> f == null)) {
			return panelTop;
		}
		int columns = panelLeft >= CARD * 2 + 6 ? 2 : SLOTS.length, width = CARD * columns + 4, height = SLOTS.length / columns * ROW + 4;
		int left = columns == 2 ? panelLeft - width - 1 : (g.guiWidth() - width) / 2, top = columns == 2 ? panelTop + panelTall - height : panelTop - 15 - height;
		g.fill(left, top, left + width, top + height, 0xB00B0C12);
		g.outline(left, top, width, height, 0xFF6A4AA8);
		for (int i = 0; i < SLOTS.length; i++) {
			int x = left + 2 + i % columns * CARD, y = top + 2 + i / columns * ROW;
			Formula formula = SLOTS[i];
			boolean possible = formula != null && (chord == 0 || chord == 1 << i), usable = ready(mc.player, i);
			slot(g, mc, i, x + (CARD - SLOT) / 2, y, chord == 1 << i, usable);
			String letter = String.valueOf(Combo.LETTERS.charAt(i));
			g.centeredText(mc.font, letter + letter, x + CARD / 2, y + SLOT + 2, usable ? 0xFFF7DC84 : 0xFF6A7090);
			if (!possible) {
				g.fill(x, y, x + CARD, y + ROW, 0x900B0C12);
			}
		}
		return top;
	}

	static void slot(GuiGraphicsExtractor g, Minecraft mc, int slot, int x, int y, boolean lit, boolean usable) {
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(lit ? "skill/slot_ready" : "skill/slot"), x, y, SLOT, SLOT);
		Formula formula = SLOTS[slot];
		if (formula == null) {
			return;
		}
		icon(g, formula, x + 3, y + 3);
		if (!usable) {
			g.fill(x + 3, y + 3, x + 19, y + 19, 0xA0101018);
		}
	}

	/** Ikon bentuknya, diwarnai elemennya. */
	static void icon(GuiGraphicsExtractor g, Formula formula, int x, int y) {
		tinted(g, "craft/" + formula.shape().id(), ElementFx.of(formula.element()).color, x, y);
	}

	static void tinted(GuiGraphicsExtractor g, String sprite, int color, int x, int y) {
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(sprite), x, y, 16, 16, tint(color));
	}

	static int tint(int color) {
		return ARGB.colorFromFloat(1, channel(color >> 16), channel(color >> 8), channel(color));
	}

	/** Dicerahkan sedikit, supaya warna gelap seperti bayangan tetap terbaca di kotak gelap. */
	private static float channel(int bits) {
		return 0.25f + 0.75f * (bits & 255) / 255f;
	}
}
