package com.mineadd.magic.craft;

import java.util.Locale;

/**
 * Penguat, paling banyak tiga dan boleh kembar. Biaya tiap penguat selalu naik lebih besar daripada hasilnya, jadi racikan mahal lebih kuat sekali pakai
 * tapi tidak lebih hemat. Itu yang menjaga ratusan ribu gabungan tetap seimbang tanpa diatur satu per satu; diuji di CraftTests.
 */
public enum Boost {
	POWER(1.35f), WIDE(1.3f), ECHO(1.5f), SWIFT(1.2f), LASTING(1.15f);

	public static final float POWER_DAMAGE = 1.25f, WIDE_SIZE = 1.25f, ECHO_DAMAGE = 0.45f, SWIFT_COOLDOWN = 0.75f, LASTING_TICKS = 1.6f;

	public final float cost;

	Boost(float cost) {
		this.cost = cost;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
