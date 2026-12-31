package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.fuse.Cast;
import com.mineadd.magic.fuse.CastBook;
import com.mineadd.magic.fuse.Kind;
import com.mineadd.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;

/** Sihir temuan di sisi client: jedanya, tombolnya, dan ikonnya. */
public final class Casts {
	/** Nama jeda ({@link Cast#waits}) -> tick pemain saat siap lagi. */
	private static final Map<String, Long> READY = new HashMap<>();

	private Casts() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CastBook.Rest.TYPE, (payload, context) -> READY.put(payload.cast(), now() + payload.ticks()));
	}

	public static void clear() {
		READY.clear();
	}

	private static long now() {
		return Minecraft.getInstance().level.getGameTime();
	}

	/** Sisa jedanya dalam tick, 0 = siap. */
	private static int resting(Cast cast) {
		return (int) Math.max(0, cast.waits().stream().mapToLong(id -> READY.getOrDefault(id, 0L)).max().orElse(0) - now());
	}

	static boolean ready(LocalPlayer player, Cast cast) {
		return resting(cast) == 0 && VitalsHud.affords(player, CastBook.price(player, cast), cast.energy());
	}

	/** Tanpa benda yang cocok tetap dikirim: server yang menjelaskan apa yang kurang. */
	static void press(LocalPlayer player, Cast cast) {
		if (resting(cast) > 0) {
			player.playSound(ModSounds.DENIED, 0.7f, 1);
		} else if (!VitalsHud.blocked(player, cast.holds(player), CastBook.price(player, cast), cast.energy()) && ClientPlayNetworking.canSend(CastBook.Use.TYPE)) {
			ClientPlayNetworking.send(new CastBook.Use(cast.id()));
		}
	}

	/** Kotak 22x22; selama jeda tertutup dari atas dengan sisa detiknya. */
	static void slot(GuiGraphicsExtractor g, Minecraft mc, Cast cast, int x, int y, boolean lit, boolean usable) {
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(lit ? "skill/slot_ready" : "skill/slot"), x, y, CraftHud.SLOT, CraftHud.SLOT);
		icon(g, cast, x + 3, y + 3);
		int left = resting(cast);
		if (left > 0) {
			int whole = Math.max(left, cast.rest());
			g.fill(x + 3, y + 3, x + 19, y + 3 + (left * 16 + whole - 1) / whole, 0xB0101018);
			g.centeredText(mc.font, String.valueOf((left + 19) / 20), x + 11, y + 7, 0xFFFFFFFF);
		} else if (!usable) {
			g.fill(x + 3, y + 3, x + 19, y + 19, 0xA0101018);
		}
	}

	private static String sprite(Kind kind) {
		return "craft/" + switch (kind) {
			case BASIC -> "bolt";
			case DAMAGE -> "spear";
			case AOE -> "nova";
			case AREA -> "rain";
			case BUFF -> "power";
			case HEAL -> "leech";
			case GUARD -> "shield";
			case STUN -> "trap";
			case DOMAIN -> "dome";
			case SUMMON -> "orbit";
			case ULTIMATE, MASTER, CALAMITY -> "meteor";
			case JAB -> "thrust";
			case STRIKE -> "twin_cut";
			case ESCAPE -> "swift";
			case CONTROL -> "grim_hook";
			case SUPPORT -> "power";
			case TRAIL -> "trail";
			case TIP -> "nova";
			case TOUCH -> "slash";
			case CLOAK -> "tornado";
		};
	}

	static void icon(GuiGraphicsExtractor g, Cast cast, int x, int y) {
		CraftHud.tinted(g, sprite(cast.kind()), cast.thing().color(), x, y);
		Finds.dots(g, cast.thing().atoms(), x, y);
	}
}
