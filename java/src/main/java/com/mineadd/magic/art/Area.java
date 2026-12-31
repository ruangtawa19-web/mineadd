package com.mineadd.magic.art;

import java.util.Locale;

/** Jenis jangkauan jurus. Yang kena banyak musuh lebih lemah per musuhnya. */
public enum Area {
	SINGLE(0.95f), LINE(0.8f), CONE(0.6f), AROUND(0.5f), ZONE(0.55f), CHAIN(0.6f);

	/** Energi pulih tiga kali lebih cepat dari mana dan skill masih dikali kekuatan senjata, jadi tiap energinya bernilai kecil. */
	private static final float ENERGY = 0.45f;
	/** Damage ke satu musuh tiap satu biaya, sebelum dikali di atas. */
	private final float worth;

	Area(float worth) {
		this.worth = worth;
	}

	float damage(int cost) {
		return cost * worth * ENERGY;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
