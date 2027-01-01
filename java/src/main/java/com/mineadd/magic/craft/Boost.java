package com.mineadd.magic.craft;

import java.util.Locale;

/**
 * Penguat, paling banyak tiga dan boleh kembar. Kecuali SWIFT, biaya tiap penguat selalu naik lebih besar daripada hasilnya, jadi racikan mahal lebih kuat sekali pakai
 * tapi tidak lebih hemat. Itu yang menjaga ratusan ribu gabungan tetap seimbang tanpa diatur satu per satu; diuji di CraftTests.
 */
public enum Boost {
	// SWIFT dulu memendekkan jeda. Jedanya sudah tidak ada, jadi sekarang meringankan biaya; namanya tersimpan di dunia pemain dan tidak boleh diganti
	POWER(1.35f), WIDE(1.3f), ECHO(1.5f), SWIFT(0.9f), LASTING(1.15f);

	public static final float POWER_DAMAGE = 1.25f, WIDE_SIZE = 1.25f, ECHO_DAMAGE = 0.45f, LASTING_TICKS = 1.6f;

	public final float cost;

	Boost(float cost) {
		this.cost = cost;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
