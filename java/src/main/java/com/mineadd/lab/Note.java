package com.mineadd.lab;

/** Keterangan singkat yang tampil di layar stasiun; dikirim sebagai angka. Tulisannya mineadd.lab.note.<nama>. */
public enum Note {
	NONE, EMPTY, NO_ENERGY, FULL, SUCCESS, UNSTABLE, FIZZLE, UNKNOWN, RUNNING, HEATING, NO_FUEL, COLD, MELTDOWN;

	/** Perlu perhatian: ditulis merah. */
	public boolean bad() {
		return this != NONE && this != SUCCESS && this != RUNNING && this != HEATING;
	}
}
