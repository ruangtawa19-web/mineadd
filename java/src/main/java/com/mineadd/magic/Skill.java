package com.mineadd.magic;

import com.mineadd.Balance;
import java.util.Locale;

/** Skill pemain: biaya dan jedanya. Urutannya dipakai di jaringan dan di deretan kotak skill. */
public enum Skill {
	/** Tahan klik kanan dengan tongkat. Yang lain lewat kombo W A S D atau tombolnya masing-masing. */
	LANCE(Balance.LANCE_MANA, 0, Balance.LANCE_COOLDOWN),
	CHAIN(Balance.CHAIN_MANA, 0, Balance.CHAIN_COOLDOWN),
	NOVA(Balance.NOVA_MANA, 0, Balance.NOVA_COOLDOWN),
	DODGE(0, Balance.DODGE_ENERGY, Balance.DODGE_COOLDOWN),
	METEOR(35, 0, 240),
	ICE(25, 0, 160),
	WARD(30, 0, 320),
	MEND(35, 0, 360),
	STORM(35, 0, 240),
	VOID(40, 0, 300),
	GALE(20, 10, 130),
	QUAKE(25, 25, 240),
	COMET(80, 40, 900),
	/** Menghindar kedua: pindah sekejap, lebih jauh tapi lebih mahal. */
	BLINK(0, Balance.BLINK_ENERGY, Balance.BLINK_COOLDOWN);

	public final int mana, energy, cooldown;

	Skill(int mana, int energy, int cooldown) {
		this.mana = mana;
		this.energy = energy;
		this.cooldown = cooldown;
	}

	/** Skill menghindar: tidak perlu tongkat selama di dungeon. */
	public boolean evades() {
		return this == DODGE || this == BLINK;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
