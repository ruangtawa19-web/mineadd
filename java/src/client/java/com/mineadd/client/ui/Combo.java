package com.mineadd.client.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Mineadd;
import com.mineadd.client.render.DamageNumbers;
import com.mineadd.client.render.GradeTag;
import com.mineadd.client.sound.Backsound;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.fuse.Difficulty;
import com.mineadd.registry.ModSounds;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;

/**
 * Skill lewat gabungan W A S D: ketuk dua sampai empat huruf bersamaan lalu langsung lepas. Huruf yang ditahan tetap untuk berjalan.
 * Menahan tombol kombo (Alt) masih bisa: daftarnya muncul, hurufnya boleh ditekan satu-satu, dan tidak menggerakkan pemain.
 * Apa yang keluar dari tiap gabungan, dan dari dua tombol cepat, dipilih pemain di ComboScreen.
 */
public final class Combo {
	public static final int W = 1, A = 2, S = 4, D = 8;
	static final String LETTERS = "WASD";
	/** Lebih lama dari ini berarti menahan, bukan mengetuk. */
	private static final int TAP = 7;
	/** Semua huruf sudah dilepas selama ini: gabungannya dianggap selesai, tanpa menunggu tombol kombo dilepas. Cukup lama untuk yang mengetik hurufnya satu-satu. */
	private static final int SETTLE = 8;
	private static final Path SAVED = FabricLoader.getInstance().getConfigDir().resolve("mineadd-kombo.json");
	/** Ketukan tanpa Alt: huruf terakhir paling lambat sekian tick sesudah yang pertama, dan semuanya sudah lepas sekian tick sesudahnya. Lebih lama = berjalan serong. */
	private static final int SPREAD = 3, FLICK = 5;
	/** Gabungan huruf tiap tempat, lalu tombol cepat (0). */
	static final int[] PLACES = {W | A, W | D, W | S, A | S, S | D, A | D, W | A | D, W | A | S, W | S | D, A | S | D, W | A | S | D, 0, 0};
	static final int CHORDS = 11;
	private static final List<Skill> DEFAULTS = List.of(Skill.METEOR, Skill.CHAIN, Skill.ICE, Skill.WARD, Skill.MEND, Skill.NOVA,
			Skill.STORM, Skill.VOID, Skill.GALE, Skill.QUAKE, Skill.COMET, Skill.DODGE, Skill.BLINK);
	private static final String NUMBERS = "angka_damage", QUICK = "tanpa_alt", MUSIC = "musik", EASE = "bidikan", PURE = "grimoire_murni", GRADES = "rank_musuh";
	/** Kombo keluar tanpa menahan tombol kombo. */
	static boolean quick = true;
	/** Isi tiap tempat; null = kosong. */
	private static final Action[] PICKED = new Action[PLACES.length];
	/** Pilihan pemain khusus saat memegang satu jenis senjata; tempat yang null memakai bawaannya. */
	private static final Map<Weapon, Action[]> OWN = new EnumMap<>(Weapon.class);

	static {
		load();
	}

	private static boolean holding, used;
	private static int age, idle, chord;
	/** Huruf yang ditekan pada tick sebelumnya, untuk mengenali ketukan kedua huruf yang sama. */
	private static int before;
	/** Arah yang sudah ditekan sebelum tombol kombo: tetap untuk berjalan sampai dilepas. */
	private static int walking;
	/** Huruf kombo yang belum dilepas sesudah skillnya keluar. */
	private static int muted;

	/** Huruf ketukan tanpa Alt yang sedang berlangsung, dan umurnya. */
	private static int flick, flickAge;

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
		if (mc.gui.screen() != null || !VitalsHud.visible(mc.player) || !mc.player.isAlive()) {
			holding = false;
			chord = flick = 0;
			return;
		}
		if (!holding) {
			if (!pressed) {
				if (quick) {
					flick(mc, again, down);
				}
				return;
			}
			flick = 0;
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
			mc.player.playSound(ModSounds.KEY, 0.7f, 0.9f + Integer.bitCount(chord) * 0.15f);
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

	private static void flick(Minecraft mc, int again, int down) {
		flickAge++;
		if (again != 0) {
			// Huruf sebelumnya sudah lepas atau sudah lama = langkah biasa, mulai menghitung lagi
			boolean joins = flick != 0 && flickAge <= SPREAD && (flick & ~down) == 0;
			if (!joins) {
				flickAge = 0;
			}
			flick = joins ? flick | again : again;
		}
		if (flickAge > FLICK) {
			flick = 0;
		}
		if (flick != 0 && (flick & down) == 0) {
			Action action = match(flick);
			// Benda di tangan tidak cocok: pemainnya hanya berjalan, jadi diam saja
			if (Integer.bitCount(flick) >= 2 && !VitalsHud.tool(mc.player) && action != null && action.fits(mc.player)) {
				action.press(mc.player);
			}
			flick = 0;
		}
	}

	private static void fire(Minecraft mc) {
		Action action = match(chord);
		if (action == null) {
			mc.player.playSound(ModSounds.DENIED, 0.7f, 1);
		} else {
			action.press(mc.player);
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

	/** @return null kalau gabungan ini kosong */
	static Action match(int bits) {
		for (int i = 0; i < CHORDS; i++) {
			if (PLACES[i] == bits) {
				return at(i);
			}
		}
		return null;
	}

	/** Yang keluar dengan benda di tangan sekarang: pilihan pemain untuk senjata itu, lalu pilihan umum kalau bisa dipakai, lalu skill bawaan senjatanya. */
	static Action at(int place) {
		LocalPlayer player = Minecraft.getInstance().player;
		Weapon weapon = player == null ? null : Weapon.of(player.getMainHandItem());
		if (weapon == null || weapon == Weapon.STAFF) {
			return PICKED[place];
		}
		boolean own = OWN.containsKey(weapon) && OWN.get(weapon)[place] != null;
		if (!own && PICKED[place] != null && PICKED[place].fits(player)) {
			return PICKED[place];
		}
		Action action = at(weapon, place);
		return action == null ? PICKED[place] : action;
	}

	/** Isi yang diatur di layar: STAFF = pilihan umum, dipakai tongkat dan tangan kosong. */
	static Action at(Weapon weapon, int place) {
		if (weapon == Weapon.STAFF) {
			return PICKED[place];
		}
		Action[] own = OWN.get(weapon);
		return own != null && own[place] != null ? own[place] : Arts.standard(weapon, place);
	}

	/** action null = kembali ke bawaan, atau kosong untuk pilihan umum. Sama seperti di bawah, isi yang kembar bertukar. */
	static void pick(Weapon weapon, int place, Action action) {
		if (weapon == Weapon.STAFF) {
			pick(place, action);
			return;
		}
		Action[] own = OWN.computeIfAbsent(weapon, w -> new Action[PLACES.length]);
		Action before = at(weapon, place);
		for (int i = 0; action != null && i < PLACES.length; i++) {
			if (action.equals(at(weapon, i))) {
				own[i] = before;
			}
		}
		own[place] = action;
	}

	/** Kalau skill ini sudah ada di tempat lain, keduanya bertukar. Ultimate dari Grimoire hanya boleh satu, jadi yang lama dianggap sama. */
	static void pick(int place, Action action) {
		for (int i = 0; action != null && i < PICKED.length; i++) {
			if (action.equals(PICKED[i]) || action.isUltimate() && PICKED[i] != null && PICKED[i].isUltimate()) {
				PICKED[i] = PICKED[place];
			}
		}
		PICKED[place] = action;
	}

	static void reset() {
		for (int i = 0; i < PICKED.length; i++) {
			PICKED[i] = Action.of(DEFAULTS.get(i));
		}
	}

	private static String key(int place) {
		return place < CHORDS ? letters(PLACES[place]) : "cepat" + (place - CHORDS + 1);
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

	private static void load() {
		reset();
		if (!Files.exists(SAVED)) {
			return;
		}
		try {
			JsonObject json = JsonParser.parseString(Files.readString(SAVED)).getAsJsonObject();
			DamageNumbers.enabled = !json.has(NUMBERS) || json.get(NUMBERS).getAsBoolean();
			GradeTag.enabled = !json.has(GRADES) || json.get(GRADES).getAsBoolean();
			Backsound.enabled = !json.has(MUSIC) || json.get(MUSIC).getAsBoolean();
			Casts.ease = json.has(EASE) ? Difficulty.Ease.valueOf(json.get(EASE).getAsString()) : Difficulty.Ease.NORMAL;
			GrimoireScreen.pure = json.has(PURE) && json.get(PURE).getAsBoolean();
			quick = !json.has(QUICK) || json.get(QUICK).getAsBoolean();
			if (json.has(Skill.METEOR.id())) { // sampai mod 0.7.9 isinya skill -> huruf
				Arrays.fill(PICKED, 0, CHORDS, null);
				for (int i = 0; i < CHORDS; i++) {
					Skill skill = DEFAULTS.get(i);
					int bits = json.has(skill.id()) ? bits(json.get(skill.id()).getAsString()) : PLACES[i];
					for (int place = 0; place < CHORDS; place++) {
						if (PLACES[place] == bits && PICKED[place] == null) {
							PICKED[place] = Action.of(skill);
						}
					}
				}
				return;
			}
			for (int i = 0; i < PICKED.length; i++) {
				if (json.has(key(i))) {
					PICKED[i] = Action.byId(json.get(key(i)).getAsString());
				}
			}
			for (Weapon weapon : Weapon.values()) {
				for (int i = 0; i < PLACES.length; i++) {
					String key = weapon.id() + "." + key(i);
					if (json.has(key)) {
						OWN.computeIfAbsent(weapon, w -> new Action[PLACES.length])[i] = Action.byId(json.get(key).getAsString());
					}
				}
			}
		} catch (Exception e) { // berkas yang diedit tangan bisa berisi apa saja
			Mineadd.LOG.warn("Kombo tersimpan tidak bisa dibaca, memakai bawaan", e);
			reset();
		}
	}

	private static int bits(String letters) {
		int bits = 0;
		for (char c : letters.toUpperCase(Locale.ROOT).toCharArray()) {
			int at = LETTERS.indexOf(c);
			bits |= at < 0 ? 0 : 1 << at;
		}
		return bits;
	}

	static void save() {
		JsonObject json = new JsonObject();
		json.addProperty(NUMBERS, DamageNumbers.enabled);
		json.addProperty(QUICK, quick);
		json.addProperty(GRADES, GradeTag.enabled);
		json.addProperty(EASE, Casts.ease.name());
		json.addProperty(PURE, GrimoireScreen.pure);
		json.addProperty(MUSIC, Backsound.enabled);
		for (int i = 0; i < PICKED.length; i++) {
			json.addProperty(key(i), PICKED[i] == null ? "" : PICKED[i].id());
		}
		OWN.forEach((weapon, own) -> {
			for (int i = 0; i < own.length; i++) {
				if (own[i] != null) {
					json.addProperty(weapon.id() + "." + key(i), own[i].id());
				}
			}
		});
		try {
			Files.writeString(SAVED, json.toString());
		} catch (java.io.IOException e) {
			Mineadd.LOG.warn("Kombo tidak bisa disimpan", e);
		}
	}
}
