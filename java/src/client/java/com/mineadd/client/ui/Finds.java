package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.magic.fuse.Grimoire;
import com.mineadd.magic.fuse.Grimoire.Found;
import com.mineadd.magic.fuse.Thing;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;

/** Temuan Grimoire di sisi client: yang dikirim server, dan ikonnya. */
public final class Finds {
	private static final Map<String, Found> FOUND = new HashMap<>();
	/** Bertambah tiap kali temuannya berubah. */
	private static int version;

	private Finds() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Grimoire.Finds.TYPE, (payload, context) -> {
			if (payload.fresh()) {
				FOUND.clear();
			}
			FOUND.putAll(payload.finds());
			version++;
		});
		ClientPlayNetworking.registerGlobalReceiver(Grimoire.Answer.TYPE, (payload, context) -> GrimoireScreen.answer(payload));
	}

	public static void clear() {
		FOUND.clear();
		version++;
		GrimoireScreen.forget();
	}

	static int version() {
		return version;
	}

	static boolean has(Thing thing) {
		return thing.atoms().size() == 1 || FOUND.containsKey(thing.id());
	}

	/** @return null untuk bahan dasar */
	static Found get(Thing thing) {
		return FOUND.get(thing.id());
	}

	private static int color(Atom atom) {
		return switch (atom) {
			case FIRE -> 0xFF590D;
			case WATER -> 0x1A73FF;
			case EARTH -> 0x8C6133;
			case WIND -> 0xBFFFD9;
			case LIGHT -> 0xFFF299;
			case DARK -> 0x7A33A8; // ungu dari berkas dicerahkan, aslinya tidak terbaca di panel gelap
			default -> 0xD8DCE6;
		};
	}

	/** Rata-rata warna elemen di dalamnya menurut jumlahnya; skill murni abu-abu terang. */
	static int color(Thing thing) {
		switch (thing.id()) { // warna khusus dari prompt-sihir-gabungan.md bagian 2.7
			case "water+earth": return 0x4FB83C;
			case "water+earth+wind": return 0xA6E85A;
			case "water+earth+earth": return 0x8A9A3E;
			case "water+water+earth+earth+earth": return 0x2FA548;
			case "wind+light": return 0xF4F08A;
			default:
		}
		List<Atom> atoms = thing.isSkill() ? thing.atoms() : thing.part(true).atoms();
		int red = 0, green = 0, blue = 0;
		for (Atom atom : atoms) {
			int color = color(atom);
			red += color >> 16 & 255;
			green += color >> 8 & 255;
			blue += color & 255;
		}
		return red / atoms.size() << 16 | green / atoms.size() << 8 | blue / atoms.size();
	}

	private static String sprite(Atom atom) {
		return "craft/" + switch (atom) {
			case FIRE -> "element/fire";
			case WATER -> "element/water";
			case EARTH -> "element/stone";
			case WIND -> "element/wind";
			case LIGHT -> "element/holy";
			case DARK -> "element/shadow";
			case DASH -> "dash";
			case LEAP -> "rise";
			case SPIN -> "spin";
			case SLASH -> "slash";
			case THRUST -> "thrust";
			case SLAM -> "slam";
			case PULL -> "gravity_pull";
			case DODGE -> "shadow_step";
		};
	}

	/**
	 * Ikon sementara 16x16 sampai pabrik aset ada: bahan dasar memakai gambarnya sendiri. Gabungan sihir memakai bola berwarna campuran, gabungan
	 * skill gambar gerakan pertamanya, keduanya dengan satu titik warna di bawah untuk tiap isinya.
	 */
	static void icon(GuiGraphicsExtractor g, Thing thing, int x, int y, boolean known) {
		List<Atom> atoms = thing.atoms();
		if (atoms.size() == 1 && thing.isSpell()) {
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(sprite(atoms.getFirst())), x, y, 16, 16);
			return;
		}
		String sprite = thing.isSpell() ? thing.isUltimate() ? "craft/meteor" : "craft/nova" : sprite(thing.part(false).atoms().getFirst());
		CraftHud.tinted(g, sprite, known ? color(thing) : 0x3A4055, x, y);
		if (atoms.size() == 1) {
			return;
		}
		dots(g, atoms, x, y);
	}

	/** Satu titik warna untuk tiap isi, di bawah ikon. */
	static void dots(GuiGraphicsExtractor g, List<Atom> atoms, int x, int y) {
		int from = x + 8 - atoms.size() * 3 / 2;
		g.fill(from - 1, y + 12, from + atoms.size() * 3, y + 16, 0xE00B0C12);
		for (int i = 0; i < atoms.size(); i++) {
			g.fill(from + i * 3, y + 13, from + i * 3 + 2, y + 15, 0xFF000000 | color(atoms.get(i)));
		}
	}
}
