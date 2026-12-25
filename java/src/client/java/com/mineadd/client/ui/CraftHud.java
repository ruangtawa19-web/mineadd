package com.mineadd.client.ui;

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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Empat slot racikan di sisi client: isinya, tombolnya, dan kotaknya di samping daftar kombo. Slot ke-n dipakai dengan mengetuk huruf ke-n dari W A S D dua kali. */
public final class CraftHud {
	/** Tombol langsung, sengaja kosong; bisa diisi di menu Kontrol. */
	static final List<KeyMapping> KEYS = IntStream.rangeClosed(1, CraftBook.SLOTS).mapToObj(i -> new KeyMapping("key.mineadd.craft" + i, GLFW.GLFW_KEY_UNKNOWN, VitalsHud.CATEGORY)).toList();
	static final int SLOT = 22;
	private static final int CARD = 27, ROW = 34;

	private static final Formula[] SLOTS = new Formula[CraftBook.SLOTS];
	private static final int[] COOLDOWN = new int[CraftBook.SLOTS];

	private CraftHud() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CraftPayloads.Slots.TYPE, (payload, context) -> {
			for (int i = 0; i < SLOTS.length && i < payload.slots().size(); i++) {
				SLOTS[i] = payload.slots().get(i).orElse(null);
				COOLDOWN[i] = i < payload.cooldowns().size() ? payload.cooldowns().get(i) : 0;
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(CraftPayloads.Open.TYPE, (payload, context) -> context.client().setScreen(new CraftScreen(payload.pos())));
	}

	public static void clear() {
		Arrays.fill(SLOTS, null);
		Arrays.fill(COOLDOWN, 0);
	}

	static Formula get(int slot) {
		return SLOTS[slot];
	}

	/** Ada racikan yang cocok dengan benda di tangan. */
	static boolean usable(LocalPlayer player) {
		return Arrays.stream(SLOTS).anyMatch(f -> f != null && CraftBook.holds(player, f));
	}

	static void tick(Minecraft mc) {
		for (int i = 0; i < COOLDOWN.length; i++) {
			if (COOLDOWN[i] > 0 && --COOLDOWN[i] == 0 && VitalsHud.visible(mc.player)) {
				mc.player.playSound(ModSounds.READY, 0.35f, 1);
			}
			while (KEYS.get(i).consumeClick()) {
				if (mc.player != null && mc.screen == null) {
					press(mc.player, i);
				}
			}
		}
	}

	static boolean ready(LocalPlayer player, int slot) {
		Formula formula = SLOTS[slot];
		return formula != null && COOLDOWN[slot] <= 0 && CraftBook.holds(player, formula)
				&& VitalsHud.affords(player, formula.shape().spell ? formula.price() : 0, formula.shape().spell ? 0 : formula.price());
	}

	static void press(LocalPlayer player, int slot) {
		Formula formula = SLOTS[slot];
		if (formula == null) {
			player.displayClientMessage(Component.translatable("mineadd.craft.empty_slot"), true);
			player.playSound(ModSounds.DENIED, 0.5f, 1);
			return;
		}
		int mana = formula.shape().spell ? formula.price() : 0, energy = formula.shape().spell ? 0 : formula.price();
		if (COOLDOWN[slot] > 0 || CraftBook.holds(player, formula) && !VitalsHud.affords(player, mana, energy)) {
			VitalsHud.denied(player, COOLDOWN[slot] > 0 ? 0 : mana, COOLDOWN[slot] > 0 ? 0 : energy);
			return;
		}
		if (ClientPlayNetworking.canSend(CraftPayloads.Use.TYPE)) {
			ClientPlayNetworking.send(new CraftPayloads.Use(slot));
		}
	}

	/** Slot racikan dua kali dua di kiri daftar kombo, supaya bidikan di tengah layar tetap terlihat. Layar yang terlalu sempit memakai satu baris di atas daftarnya. */
	static void renderBeside(GuiGraphics g, Minecraft mc, int panelLeft, int panelTop, int panelTall, int chord) {
		if (Arrays.stream(SLOTS).allMatch(f -> f == null)) {
			return;
		}
		int columns = panelLeft >= CARD * 2 + 6 ? 2 : SLOTS.length, width = CARD * columns + 4, height = SLOTS.length / columns * ROW + 4;
		int left = columns == 2 ? panelLeft - width - 1 : (g.guiWidth() - width) / 2, top = columns == 2 ? panelTop + panelTall - height : panelTop - 15 - height;
		g.fill(left, top, left + width, top + height, 0xB00B0C12);
		g.renderOutline(left, top, width, height, 0xFF6A4AA8);
		for (int i = 0; i < SLOTS.length; i++) {
			int x = left + 2 + i % columns * CARD, y = top + 2 + i / columns * ROW;
			Formula formula = SLOTS[i];
			boolean possible = formula != null && (chord == 0 || chord == 1 << i), usable = ready(mc.player, i);
			slot(g, mc, i, x + (CARD - SLOT) / 2, y, chord == 1 << i, usable);
			String letter = String.valueOf(Combo.LETTERS.charAt(i));
			g.drawCenteredString(mc.font, letter + letter, x + CARD / 2, y + SLOT + 2, usable ? 0xFFF7DC84 : 0xFF6A7090);
			if (!possible) {
				g.fill(x, y, x + CARD, y + ROW, 0x900B0C12);
			}
		}
	}

	static void slot(GuiGraphics g, Minecraft mc, int slot, int x, int y, boolean lit, boolean usable) {
		g.blitSprite(Mineadd.id(lit ? "skill/slot_ready" : "skill/slot"), x, y, SLOT, SLOT);
		Formula formula = SLOTS[slot];
		if (formula == null) {
			return;
		}
		icon(g, formula, x + 3, y + 3);
		if (COOLDOWN[slot] > 0) {
			int tall = Mth.clamp(Mth.ceil(16f * COOLDOWN[slot] / formula.cooldown()), 0, 16);
			g.fill(x + 3, y + 3, x + 19, y + 19, 0x70101018);
			g.fill(x + 3, y + 19 - tall, x + 19, y + 19, 0xB0101018);
			g.drawCenteredString(mc.font, String.valueOf(Mth.positiveCeilDiv(COOLDOWN[slot], 20)), x + 11, y + 7, 0xFFFFFFFF);
		} else if (!usable) {
			g.fill(x + 3, y + 3, x + 19, y + 19, 0xA0101018);
		}
	}

	/** Ikon bentuknya, diwarnai elemennya. */
	static void icon(GuiGraphics g, Formula formula, int x, int y) {
		tinted(g, "craft/" + formula.shape().id(), ElementFx.of(formula.element()).color, x, y);
	}

	static void tinted(GuiGraphics g, String sprite, int color, int x, int y) {
		g.setColor(channel(color >> 16), channel(color >> 8), channel(color), 1);
		g.blitSprite(Mineadd.id(sprite), x, y, 16, 16);
		g.setColor(1, 1, 1, 1);
	}

	/** Dicerahkan sedikit, supaya warna gelap seperti bayangan tetap terbaca di kotak gelap. */
	private static float channel(int bits) {
		return 0.25f + 0.75f * (bits & 255) / 255f;
	}
}
