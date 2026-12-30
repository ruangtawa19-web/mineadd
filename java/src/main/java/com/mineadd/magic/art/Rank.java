package com.mineadd.magic.art;

/** Rank satu jurus, naik karena dipakai melawan monster sungguhan. Semua angkanya masih tebakan. */
public enum Rank {
	// pemakaian yang dibutuhkan, damage, ukuran, lama efek, monster terlemah (setara level) yang masih menaikkan rank ini, warna
	D(0, 1, 1, 1, 1, 0xA8AEBC),
	C(20, 1.06f, 1.03f, 1.1f, 2, 0x7CD992),
	B(60, 1.13f, 1.06f, 1.2f, 8, 0x5CB8F2),
	A(140, 1.22f, 1.1f, 1.35f, 18, 0xB98AF7),
	S(290, 1.33f, 1.14f, 1.5f, 30, 0xF7B84A),
	SS(540, 1.45f, 1.19f, 1.75f, 45, 0xF4715C),
	SSS(940, 1.6f, 1.25f, 2, 1, 0xFFE98A);

	/** Jumlah pemakaian yang dihitung sejak awal. */
	public final int need;
	public final float damage, size, ticks;
	public final int foe;
	public final int color;

	Rank(int need, float damage, float size, float ticks, int foe, int color) {
		this.need = need;
		this.damage = damage;
		this.size = size;
		this.ticks = ticks;
		this.foe = foe;
		this.color = color;
	}

	public static Rank of(int uses) {
		Rank best = D;
		for (Rank rank : values()) {
			best = uses >= rank.need ? rank : best;
		}
		return best;
	}

	/** @return null di rank tertinggi */
	public Rank next() {
		return this == SSS ? null : values()[ordinal() + 1];
	}
}
