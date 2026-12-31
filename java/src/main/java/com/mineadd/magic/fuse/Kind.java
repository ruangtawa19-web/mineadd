package com.mineadd.magic.fuse;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Kategori: menentukan bentuknya dan siapa yang kena; isinya menentukan sifatnya. Semua angkanya masih tebakan.
 * Namanya tersimpan di setelan pemain: boleh menambah di akhir, jangan menghapus atau mengganti nama.
 */
public enum Kind {
	// gerakan pemain, mana, energi, jeda dalam tick, damage sekali kena, ukuran dalam blok
	BASIC(Of.SPELL, "staff1", 5, 0, 0, 6, 0.4f),
	DAMAGE(Of.SPELL, "lance", 22, 0, 60, 18, 1.8f),
	AOE(Of.SPELL, "nova", 30, 0, 120, 15, 4),
	AREA(Of.SPELL, "storm", 36, 0, 240, 5, 4),
	BUFF(Of.SPELL, "ward", 30, 0, 600, 0, 8),
	HEAL(Of.SPELL, "mend", 35, 0, 300, 0, 8),
	GUARD(Of.SPELL, "ward", 30, 0, 300, 0, 4),
	STUN(Of.SPELL, "quake", 28, 0, 200, 5, 3.5f),
	DOMAIN(Of.SPELL, "quake", 60, 0, 1200, 3, 8),
	SUMMON(Of.SPELL, "mend", 45, 0, 900, 5, 1.2f),
	/** Jedanya dipakai bersama semua ultimate, juga milik skill dan combo. */
	ULTIMATE(Of.SPELL, "comet", 85, 0, 3600, 35, 9),

	// Skill: tanpa jeda. Energinya ditambah tiap gerakan, dan gerakan pemainnya dari isinya
	JAB(Of.SKILL, null, 0, 8, 0, 5, 1),
	STRIKE(Of.SKILL, null, 0, 18, 0, 10, 1),
	ESCAPE(Of.SKILL, null, 0, 14, 0, 3, 1),
	CONTROL(Of.SKILL, null, 0, 22, 0, 5, 1),
	SUPPORT(Of.SKILL, null, 0, 22, 0, 4, 8),
	MASTER(Of.SKILL, null, 0, 90, 3600, 14, 5),

	// Combo: cara sihirnya menyatu dengan gerakannya. Jedanya mengenai kedua penyusunnya
	TRAIL(Of.COMBO, null, 12, 18, 60, 9, 1.4f),
	TIP(Of.COMBO, null, 15, 18, 60, 9, 3.5f),
	TOUCH(Of.COMBO, null, 15, 18, 60, 9, 1),
	CLOAK(Of.COMBO, null, 15, 18, 60, 9, 3),
	CALAMITY(Of.COMBO, null, 60, 60, 6000, 14, 7);

	/** Untuk isi yang mana. */
	enum Of { SPELL, SKILL, COMBO }

	private static final List<Kind> ALL = List.of(values());

	final Of of;
	/** Nama gerakannya di client/anim/Moves. */
	final String move;
	final int mana, energy, rest;
	final float damage, size;

	Kind(Of of, String move, int mana, int energy, int rest, float damage, float size) {
		this.of = of;
		this.move = move;
		this.mana = mana;
		this.energy = energy;
		this.rest = rest;
		this.damage = damage;
		this.size = size;
	}

	static List<Kind> of(Of of) {
		return ALL.stream().filter(k -> k.of == of).toList();
	}

	public boolean isUltimate() {
		return this == ULTIMATE || this == MASTER || this == CALAMITY;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Component title() {
		return Component.translatable("mineadd.fuse.kind." + id());
	}

	public Component description() {
		return Component.translatable("mineadd.fuse.kind." + id() + ".desc");
	}
}
