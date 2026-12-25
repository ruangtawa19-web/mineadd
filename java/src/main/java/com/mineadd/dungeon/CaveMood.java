package com.mineadd.dungeon;

import net.minecraft.world.phys.Vec3;

/** Kabut satu lantai gua: warna dan jarak mulai sampai pekat. Letak lantainya tetap, jadi client bisa menghitung sendiri. */
public record CaveMood(int fog, float near, float far) {
	/** Lantai tanpa monster. */
	public static final int SAFE = DungeonFloors.SAFE;

	/** -1 = bukan di lantai gua. */
	public static int floorAt(Vec3 pos) {
		return DungeonFloors.floorAt(Prologue.ORIGIN, pos);
	}

	/** null = bukan di lantai gua. */
	public static CaveMood at(Vec3 pos) {
		int floor = floorAt(pos);
		return floor < 0 ? null : DungeonFloors.THEMES[floor].mood;
	}
}
