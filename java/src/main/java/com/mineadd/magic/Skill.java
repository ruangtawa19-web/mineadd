package com.mineadd.magic;

import com.mineadd.Balance;
import java.util.Locale;

/** Skill pemain: biayanya. Urutannya dipakai di jaringan dan di deretan kotak skill. */
public enum Skill {
	/** Tahan klik kanan dengan tongkat. Yang lain lewat kombo W A S D atau tombolnya masing-masing. */
	LANCE(Balance.LANCE_MANA, 0),
	CHAIN(Balance.CHAIN_MANA, 0),
	NOVA(Balance.NOVA_MANA, 0),
	DODGE(0, Balance.DODGE_ENERGY),
	METEOR(35, 0),
	ICE(25, 0),
	WARD(30, 0),
	MEND(35, 0),
	STORM(35, 0),
	VOID(40, 0),
	GALE(20, 10),
	QUAKE(25, 25),
	COMET(100, 40),
	/** Menghindar kedua: pindah sekejap, lebih jauh tapi lebih mahal. */
	BLINK(0, Balance.BLINK_ENERGY),
	/** Menangkis dengan senjata di tangan, lihat {@link Parry}. */
	PARRY(0, Balance.PARRY_ENERGY);

	public final int mana, energy;

	Skill(int mana, int energy) {
		this.mana = mana;
		this.energy = energy;
	}

	/** Gerakan bertahan: bisa keluar di tengah serangan. */
	public boolean evades() {
		return this == DODGE || this == BLINK || this == PARRY;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
