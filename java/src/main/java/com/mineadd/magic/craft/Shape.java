package com.mineadd.magic.craft;

import java.util.Locale;

/**
 * Bentuk serangan racikan, sekaligus angka dasarnya. Skill dipakai dengan senjata dan dibayar energi. Sepuluh spell sudah diganti sihir Grimoire (magic/fuse)
 * dan tidak bisa diracik atau dipakai lagi; namanya tinggal supaya gulungan dan slot di dunia lama tetap terbaca.
 * Namanya tersimpan di dunia pemain: boleh menambah di akhir, jangan menghapus atau mengganti nama yang sudah dirilis.
 */
public enum Shape {
	// gerakan pemain, biaya, damage sekali kena, berapa kali satu musuh bisa kena, ukuran dalam blok
	// spell lama
	SPEAR(true, "lance", 22, 18, 1, 1.2f),
	NOVA(true, "nova", 28, 13, 1, 5),
	RAIN(true, "storm", 34, 6, 3, 4),
	TRAIL(true, "ice", 25, 12, 1, 1.8f),
	DOME(true, "ward", 32, 4, 5, 4),
	VORTEX(true, "void", 36, 18, 1, 5.5f),
	CRESCENT(true, "gale", 22, 6, 3, 1.9f),
	CHAIN(true, "chain", 22, 12, 1, 6.5f),
	METEOR(true, "meteor", 33, 22, 1, 3.8f),
	TRAP(true, "quake", 24, 20, 1, 3),

	// skill
	SLASH(false, "greatsword2", 35, 9, 1, 3.6f),
	DASH(false, "dagger3", 45, 10, 1, 1.7f),
	SPIN(false, "sword4", 45, 5, 3, 3.4f),
	SLAM(false, "hammer2", 55, 15, 1, 4),
	THRUST(false, "spear3", 35, 4, 3, 1.1f),
	RISE(false, "axe2", 40, 10, 1, 2.8f);

	/** Spell lama yang sudah tidak berlaku. */
	public final boolean spell;
	/** Nama gerakannya di client/anim/Moves. */
	public final String move;
	public final int cost, hits;
	public final float damage, size;

	Shape(boolean spell, String move, int cost, float damage, int hits, float size) {
		this.spell = spell;
		this.move = move;
		this.cost = cost;
		this.damage = damage;
		this.hits = hits;
		this.size = size;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
