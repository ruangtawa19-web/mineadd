package com.mineadd.magic.craft;

import java.util.Locale;

/** Efek tambahan, paling banyak dua yang berbeda. Biayanya dikali ke biaya bentuknya. Namanya tersimpan di dunia pemain, lihat {@link Shape}. */
public enum Extra {
	BURN(1.15f, 80), CHILL(1.15f, 70), VENOM(1.15f, 80), DECAY(1.2f, 70), WEAKEN(1.15f, 100), LAUNCH(1.15f, 0), PUSH(1.1f, 0),
	/** Ke pemakainya sendiri. */
	LEECH(1.25f, 0), SHIELD(1.25f, 160), HASTE(1.15f, 100);

	/** Paling banyak nyawa yang diserap sekali pakai, termasuk semua gemanya. */
	public static final float LEECH_PART = 0.2f, LEECH_MOST = 6;

	public final float cost;
	/** Lamanya dalam tick, 0 = seketika. */
	public final int ticks;

	Extra(float cost, int ticks) {
		this.cost = cost;
		this.ticks = ticks;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
