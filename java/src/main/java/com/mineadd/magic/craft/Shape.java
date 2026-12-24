package com.mineadd.magic.craft;

import java.util.Locale;

/**
 * Bentuk serangan racikan, sekaligus angka dasarnya. Spell dirapal dengan tongkat dan dibayar mana; skill dipakai dengan senjata dan dibayar energi.
 * Namanya tersimpan di dunia pemain: boleh menambah di akhir, jangan menghapus atau mengganti nama yang sudah dirilis.
 */
public enum Shape {
	// gerakan pemain, biaya, damage sekali kena, berapa kali satu musuh bisa kena, jeda, ukuran dalam blok
	SPEAR(true, "lance", 22, 18, 1, 120, 1.2f),
	NOVA(true, "nova", 28, 13, 1, 160, 5),
	RAIN(true, "storm", 34, 6, 3, 200, 4),
	TRAIL(true, "ice", 25, 12, 1, 140, 1.8f),
	DOME(true, "ward", 32, 4, 5, 260, 4),
	VORTEX(true, "void", 36, 18, 1, 260, 5.5f),
	CRESCENT(true, "gale", 22, 6, 3, 120, 1.9f),
	CHAIN(true, "chain", 22, 12, 1, 120, 6.5f),
	METEOR(true, "meteor", 33, 22, 1, 220, 3.8f),
	TRAP(true, "quake", 24, 20, 1, 180, 3),

	SLASH(false, "greatsword2", 35, 9, 1, 80, 3.6f),
	DASH(false, "dagger3", 45, 10, 1, 120, 1.7f),
	SPIN(false, "sword4", 45, 5, 3, 130, 3.4f),
	SLAM(false, "hammer2", 55, 15, 1, 180, 4),
	THRUST(false, "spear3", 35, 4, 3, 90, 1.1f),
	RISE(false, "axe2", 40, 10, 1, 110, 2.8f);

	/** true: tongkat dan mana; false: senjata dan energi. */
	public final boolean spell;
	/** Nama gerakannya di client/anim/Moves. */
	public final String move;
	public final int cost, hits, cooldown;
	public final float damage, size;

	Shape(boolean spell, String move, int cost, float damage, int hits, int cooldown, float size) {
		this.spell = spell;
		this.move = move;
		this.cost = cost;
		this.damage = damage;
		this.hits = hits;
		this.cooldown = cooldown;
		this.size = size;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
