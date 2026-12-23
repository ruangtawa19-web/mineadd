package com.mineadd.magic;

import com.mineadd.Balance;
import java.util.Locale;

/** Skill pemain: biaya dan jedanya. Urutannya dipakai di jaringan dan di deretan kotak skill. */
public enum Skill {
	/** Tahan klik kanan dengan tongkat. Yang lain lewat tombol masing-masing. */
	LANCE(Balance.LANCE_MANA, 0, Balance.LANCE_COOLDOWN),
	CHAIN(Balance.CHAIN_MANA, 0, Balance.CHAIN_COOLDOWN),
	NOVA(Balance.NOVA_MANA, 0, Balance.NOVA_COOLDOWN),
	DODGE(0, Balance.DODGE_ENERGY, Balance.DODGE_COOLDOWN);

	public final int mana, energy, cooldown;

	Skill(int mana, int energy, int cooldown) {
		this.mana = mana;
		this.energy = energy;
		this.cooldown = cooldown;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
