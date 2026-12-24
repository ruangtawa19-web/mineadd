package com.mineadd.client.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Mineadd;
import com.mineadd.client.render.DamageNumbers;
import com.mineadd.magic.Skill;
import com.mineadd.registry.ModSounds;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.phys.Vec2;

/**
 * Skill lewat gabungan W A S D: tahan tombol kombo, tekan dua sampai empat huruf dalam urutan bebas, lalu lepas.
 * Ketukan singkat tanpa huruf = menghindar. Selama ditahan, huruf yang baru ditekan tidak menggerakkan pemain,
 * tapi arah yang sudah ditahan sebelumnya tetap berjalan.
 */
public final class Combo {
	public static final int W = 1, A = 2, S = 4, D = 8;
	static final String LETTERS = "WASD";
	/** Lebih lama dari ini berarti menahan, bukan mengetuk. */
	private static final int TAP = 7;
	/** Semua huruf sudah dilepas selama ini: gabungannya dianggap selesai, tanpa menunggu tombol kombo dilepas. Cukup lama untuk yang mengetik hurufnya satu-satu. */
	private static final int SETTLE = 8;
	private static final Path SAVED = FabricLoader.getInstance().getConfigDir().resolve("mineadd-kombo.json");
	private static final Map<Skill, Integer> DEFAULTS = new EnumMap<>(Map.ofEntries(
			Map.entry(Skill.METEOR, W | A), Map.entry(Skill.CHAIN, W | D), Map.entry(Skill.ICE, W | S),
			Map.entry(Skill.WARD, A | S), Map.entry(Skill.MEND, S | D), Map.entry(Skill.NOVA, A | D),
			Map.entry(Skill.STORM, W | A | D), Map.entry(Skill.VOID, W | A | S), Map.entry(Skill.GALE, W | S | D),
			Map.entry(Skill.QUAKE, A | S | D), Map.entry(Skill.COMET, W | A | S | D)));
	/** Yang bisa diberi kombo, urut seperti di layar. */
	static final List<Skill> SKILLS = List.copyOf(DEFAULTS.keySet());
	private static final String NUMBERS = "angka_damage";
	private static Map<Skill, Integer> chords = load();

	private static boolean holding, used;
	private static int age, idle, chord;
	/** Huruf yang ditekan pada tick sebelumnya, untuk mengenali ketukan kedua huruf yang sama. */
	private static int before;
	/** Arah yang sudah ditekan sebelum tombol kombo: tetap untuk berjalan sampai dilepas. */
	private static int walking;
	/** Huruf kombo yang belum dilepas sesudah skillnya keluar. */
	private static int muted;

	private Combo() {}

	public static void tick(Minecraft mc) {
		KeyMapping hold = VitalsHud.HOLD;
		KeyMapping[] keys = keys(mc.options);
		boolean pressed = false;
		while (hold.consumeClick()) {
			pressed = true;
		}
		int fresh = 0, down = 0;
		for (int i = 0; i < keys.length; i++) {
			while (keys[i].consumeClick()) {
				fresh |= 1 << i;
			}
			down |= keys[i].isDown() ? 1 << i : 0;
		}
		muted &= down;
		int again = fresh & ~before; // tekanan baru, bukan ulangan dari sistem operasi karena ditahan
		before = down;
		if (mc.screen != null || !VitalsHud.visible(mc.player) || !mc.player.isAlive()) {
			holding = false;
			chord = 0;
			return;
		}
		if (!holding) {
			if (!pressed) {
				return;
			}
			holding = true;
			used = false;
			age = idle = chord = 0;
			walking = down & ~fresh;
		}
		age++;
		if (Integer.bitCount(chord) == 1 && again == chord) { // huruf yang sama dua kali = slot racikan
			CraftHud.press(mc.player, Integer.numberOfTrailingZeros(chord));
			muted |= chord & down;
			chord = 0;
			used = true;
			fresh = 0;
		}
		fresh &= ~walking; // tombol yang ditahan berulang sendiri dari sistem operasi, bukan tekanan baru
		walking &= down;
		if ((fresh & ~chord) != 0) {
			mc.player.playSound(ModSounds.KEY, 0.5f, 0.9f + Integer.bitCount(chord) * 0.15f);
		}
		chord |= fresh;
		idle = (chord & down) == 0 ? idle + 1 : 0;
		boolean released = !hold.isDown();
		if (Integer.bitCount(chord) >= 2) {
			if (released || idle >= SETTLE) {
				fire(mc);
				muted |= chord & down;
				chord = 0;
				used = true;
			}
		} else if (released) {
			if (age <= TAP && !used) {
				VitalsHud.press(mc.player, Skill.DODGE, chord == 0 ? null : direction(chord));
			}
		} else if (idle > SETTLE * 2) {
			chord = 0;
		}
		if (released) {
			holding = false;
			chord = 0;
		}
	}

	private static void fire(Minecraft mc) {
		Skill skill = match(chord);
		if (skill == null) {
			mc.player.playSound(ModSounds.DENIED, 0.5f, 1);
		} else {
			VitalsHud.press(mc.player, skill, null);
		}
	}

	private static KeyMapping[] keys(Options options) {
		return new KeyMapping[] {options.keyUp, options.keyLeft, options.keyDown, options.keyRight};
	}

	/** x = ke kiri, y = ke depan. */
	private static Vec2 direction(int bits) {
		return new Vec2(((bits & A) != 0 ? 1 : 0) - ((bits & D) != 0 ? 1 : 0), ((bits & W) != 0 ? 1 : 0) - ((bits & S) != 0 ? 1 : 0));
	}

	/** Huruf ini sedang dipakai untuk kombo, jadi tidak untuk berjalan. */
	public static boolean takes(int bit) {
		return holding ? (walking & bit) == 0 : (muted & bit) != 0;
	}

	/** Dipanggil saat tombol gerak dibaca, sebelum tick di atas. */
	public static boolean active() {
		return holding || muted != 0;
	}

	/** Baru ditampilkan sesudah lewat waktu ketukan, supaya menghindar tidak membuat panelnya berkedip. */
	static boolean shown() {
		return holding && (age > 4 || chord != 0);
	}

	static int chord() {
		return chord;
	}

	static Skill match(int bits) {
		return SKILLS.stream().filter(s -> of(s) == bits).findFirst().orElse(null);
	}

	static int of(Skill skill) {
		return chords.getOrDefault(skill, 0);
	}

	static void set(Skill skill, int bits) {
		chords.put(skill, bits);
	}

	static void reset() {
		chords = new EnumMap<>(DEFAULTS);
	}

	static String letters(int bits) {
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < LETTERS.length(); i++) {
			if ((bits & 1 << i) != 0) {
				out.append(LETTERS.charAt(i));
			}
		}
		return out.toString();
	}

	private static Map<Skill, Integer> load() {
		Map<Skill, Integer> out = new EnumMap<>(DEFAULTS);
		if (Files.exists(SAVED)) {
			try {
				JsonObject json = JsonParser.parseString(Files.readString(SAVED)).getAsJsonObject();
				DamageNumbers.enabled = !json.has(NUMBERS) || json.get(NUMBERS).getAsBoolean();
				for (Skill skill : SKILLS) {
					if (json.has(skill.id())) {
						int bits = 0;
						for (char c : json.get(skill.id()).getAsString().toUpperCase().toCharArray()) {
							int at = LETTERS.indexOf(c);
							bits |= at < 0 ? 0 : 1 << at;
						}
						out.put(skill, bits);
					}
				}
			} catch (Exception e) { // berkas yang diedit tangan bisa berisi apa saja
				Mineadd.LOG.warn("Kombo tersimpan tidak bisa dibaca, memakai bawaan", e);
				return new EnumMap<>(DEFAULTS);
			}
		}
		return out;
	}

	static void save() {
		JsonObject json = new JsonObject();
		json.addProperty(NUMBERS, DamageNumbers.enabled);
		SKILLS.forEach(s -> json.addProperty(s.id(), letters(of(s))));
		try {
			Files.writeString(SAVED, json.toString());
		} catch (java.io.IOException e) {
			Mineadd.LOG.warn("Kombo tidak bisa disimpan", e);
		}
	}
}
