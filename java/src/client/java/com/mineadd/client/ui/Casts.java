package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.fuse.Cast;
import com.mineadd.magic.fuse.CastBook;
import com.mineadd.magic.fuse.Difficulty;
import com.mineadd.magic.fuse.Kind;
import com.mineadd.magic.fuse.Practice;
import com.mineadd.registry.ModSounds;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Sihir temuan di sisi client: jedanya, tombolnya, dan ikonnya. */
public final class Casts {
	/** Nama jeda ({@link Cast#waits}) -> tick pemain saat siap lagi. */
	private static final Map<String, Long> READY = new HashMap<>();

	private static final Map<String, Integer> POINTS = new HashMap<>();
	private static CastBook.Chain chain = new CastBook.Chain("", 0, 0);
	private static long chainUntil;
	/** Bantuan bidikan pilihan pemain, disimpan bersama kombonya. */
	static Difficulty.Ease ease = Difficulty.Ease.NORMAL;
	private static final CastBook.Aim IDLE = new CastBook.Aim("", 0, 0, 0);
	private static final int BAR = 60, TOLD = 24;
	/** Sihir yang menunggu dilepas, dan tick mulainya. */
	private static CastBook.Aim aim = IDLE;
	private static long aimSince, toldAt;
	private static CastBook.Verdict told;

	private Casts() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CastBook.Rest.TYPE, (payload, context) -> READY.put(payload.cast(), now() + payload.ticks()));
		ClientPlayNetworking.registerGlobalReceiver(CastBook.Chain.TYPE, (payload, context) -> {
			chain = payload;
			chainUntil = now() + payload.ticks();
		});
		ClientPlayNetworking.registerGlobalReceiver(CastBook.Aim.TYPE, (payload, context) -> {
			aim = payload;
			aimSince = now();
			told = payload.ticks() > 0 ? null : told;
		});
		ClientPlayNetworking.registerGlobalReceiver(CastBook.Judged.TYPE, (payload, context) -> {
			told = payload.verdict();
			toldAt = now();
			context.player().playSound(told.good() ? ModSounds.READY : ModSounds.KEY, 0.6f, told.good() ? 1.5f : 0.6f);
		});
		// Klik kiri melepas sihirnya, jadi tidak ikut memukul
		ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
			Cast cast = aim.ticks() > 0 ? Cast.byId(aim.cast()) : null;
			if (cast == null) {
				return false;
			}
			if (clicks > 0) {
				send(cast);
			}
			return true;
		});
		ClientPlayNetworking.registerGlobalReceiver(Practice.Points.TYPE, (payload, context) -> {
			if (payload.fresh()) {
				POINTS.clear();
			}
			POINTS.putAll(payload.points());
		});
	}

	public static void clear() {
		READY.clear();
		POINTS.clear();
		aim = IDLE;
		told = null;
		chain = new CastBook.Chain("", 0, 0);
	}

	static int points(Cast cast) {
		return POINTS.getOrDefault(cast.id(), 0);
	}

	/** Masih berapa kali bisa disambung sekarang. */
	private static int links(Cast cast) {
		return chain.cast().equals(cast.id()) && now() <= chainUntil ? chain.left() : 0;
	}

	static CastBook.Bill bill(LocalPlayer player, Cast cast) {
		return CastBook.bill(player, cast, Practice.level(points(cast)), links(cast) > 0);
	}

	private static long now() {
		return Minecraft.getInstance().level.getGameTime();
	}

	/** Sisa jedanya dalam tick, 0 = siap. */
	private static int resting(Cast cast) {
		return (int) Math.max(0, cast.waits().stream().mapToLong(id -> READY.getOrDefault(id, 0L)).max().orElse(0) - now());
	}

	static boolean ready(LocalPlayer player, Cast cast) {
		CastBook.Bill bill = bill(player, cast);
		return resting(cast) == 0 && VitalsHud.affords(player, bill.mana(), bill.energy());
	}

	/** Tanpa benda yang cocok tetap dikirim: server yang menjelaskan apa yang kurang. */
	static void press(LocalPlayer player, Cast cast) {
		CastBook.Bill bill = bill(player, cast);
		if (aim.ticks() > 0 && aim.cast().equals(cast.id())) {
			send(cast);
		} else if (resting(cast) > 0) {
			player.playSound(ModSounds.DENIED, 0.7f, 1);
		} else if (!VitalsHud.blocked(player, cast.holds(player), bill.mana(), bill.energy())) {
			send(cast);
		}
	}

	private static void send(Cast cast) {
		if (ClientPlayNetworking.canSend(CastBook.Use.TYPE)) {
			ClientPlayNetworking.send(new CastBook.Use(cast.id(), ease));
		}
	}

	/** Di bawah bidikan: penanda yang berjalan ke bagian hijau, atau tulisan singkat seberapa bagus jurus barusan. */
	public static void render(GuiGraphicsExtractor g, float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.hud.isHidden() || mc.player == null || mc.player.isSpectator()) {
			return;
		}
		int x = (g.guiWidth() - BAR) / 2, y = g.guiHeight() / 2 + 34;
		if (aim.ticks() > 0) {
			float each = BAR / (float) aim.ticks(), at = Math.min(aim.ticks(), now() - aimSince + partial) * each;
			int from = Math.max(0, Math.round((aim.at() - aim.window()) * each)), to = Math.min(BAR, Math.round((aim.at() + aim.window() + 1) * each));
			g.fill(x - 1, y - 1, x + BAR + 1, y + 6, 0xE0101018);
			g.fill(x, y, x + BAR, y + 5, 0xFF3A3F52);
			g.fill(x + from, y, x + to, y + 5, 0xFF59C46A);
			g.fill(x + Math.round(at) - 1, y - 2, x + Math.round(at) + 1, y + 7, 0xFFFFFFFF);
			Fonts.outlined(g, mc.font, Component.translatable("mineadd.fuse.aim"), (g.guiWidth() - mc.font.width(Component.translatable("mineadd.fuse.aim"))) / 2f, y + 14, 0xFFCFC8E0);
		} else if (told != null && now() - toldAt < TOLD) {
			Component text = Component.translatable("mineadd.fuse.verdict." + told.name().toLowerCase(Locale.ROOT));
			Fonts.outlined(g, mc.font, text, (g.guiWidth() - mc.font.width(text)) / 2f, y, told.good() ? 0xFF8CF09A : told == CastBook.Verdict.CLOSE ? 0xFFF2D27A : 0xFFB0A8B8);
		}
	}

	/** Kotak 22x22; selama jeda tertutup dari atas dengan sisa detiknya. */
	static void slot(GuiGraphicsExtractor g, Minecraft mc, Cast cast, int x, int y, boolean lit, boolean usable) {
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(lit ? "skill/slot_ready" : "skill/slot"), x, y, CraftHud.SLOT, CraftHud.SLOT);
		icon(g, cast, x + 3, y + 3);
		int left = resting(cast);
		if (left > 0) {
			int whole = Math.max(left, bill(mc.player, cast).rest());
			g.fill(x + 3, y + 3, x + 19, y + 3 + (left * 16 + whole - 1) / whole, 0xB0101018);
			g.centeredText(mc.font, String.valueOf((left + 19) / 20), x + 11, y + 7, 0xFFFFFFFF);
		} else if (!usable) {
			g.fill(x + 3, y + 3, x + 19, y + 19, 0xA0101018);
		} else if (links(cast) > 0) {
			g.fill(x + 3, y + 3, x + 19, y + 19, 0x90101018);
			g.centeredText(mc.font, String.valueOf(links(cast)), x + 11, y + 7, 0xFFF7DC84);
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
