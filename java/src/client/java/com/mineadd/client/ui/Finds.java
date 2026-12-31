package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.magic.fuse.Grimoire;
import com.mineadd.magic.fuse.Grimoire.Found;
import com.mineadd.magic.fuse.Hints;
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
		ClientPlayNetworking.registerGlobalReceiver(Hints.Hint.TYPE, (payload, context) -> GrimoireScreen.hinted(payload));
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
		CraftHud.tinted(g, sprite, known ? thing.color() : 0x3A4055, x, y);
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
			g.fill(from + i * 3, y + 13, from + i * 3 + 2, y + 15, 0xFF000000 | atoms.get(i).color());
		}
	}
}
