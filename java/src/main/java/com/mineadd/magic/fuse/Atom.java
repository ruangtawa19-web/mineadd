package com.mineadd.magic.fuse;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Bahan paling dasar: enam elemen untuk sihir dan delapan gerakan untuk skill. Semua pemain sudah punya semuanya sejak awal.
 * Nama dan urutannya tersimpan di dunia pemain: boleh menambah di akhir, jangan menghapus, mengganti nama, atau menukar urutannya.
 */
public enum Atom {
	FIRE(true, "api"), WATER(true, "air"), EARTH(true, "tanah"), WIND(true, "angin"), LIGHT(true, "cahaya"), DARK(true, "gelap"),
	DASH(false, "lesat"), LEAP(false, "lompat"), SPIN(false, "putar"), SLASH(false, "tebas"), THRUST(false, "tusuk"), SLAM(false, "hentak"), PULL(false, "tarik"), DODGE(false, "hindar");

	public static final List<Atom> ELEMENTS = Arrays.stream(values()).filter(a -> a.spell).toList();
	public static final List<Atom> MOTIONS = Arrays.stream(values()).filter(a -> !a.spell).toList();

	public final boolean spell;
	/** Sebutan di perintah /mineadd gabung. */
	final String word;

	Atom(boolean spell, String word) {
		this.spell = spell;
		this.word = word;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Sifat yang ditempel di belakang nama, seperti "Berapi". */
	Component trait() {
		return Component.translatable("mineadd.fuse.trait." + id());
	}

	/** @return null kalau tidak dikenal; menerima id maupun sebutan Indonesia */
	static Atom of(String name) {
		return Arrays.stream(values()).filter(a -> a.id().equals(name) || a.word.equals(name)).findFirst().orElse(null);
	}
}
