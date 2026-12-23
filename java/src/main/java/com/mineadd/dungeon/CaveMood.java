package com.mineadd.dungeon;

import net.minecraft.world.phys.Vec3;

/** Kabut satu lantai gua: warna dan jarak mulai sampai pekat. Letak lantainya tetap, jadi client bisa menghitung sendiri. */
public record CaveMood(int fog, float near, float far) {
	/** null = bukan di lantai gua. */
	public static CaveMood at(Vec3 pos) {
		int floor = DungeonFloors.floorAt(Prologue.ORIGIN, pos);
		return floor < 0 ? null : DungeonFloors.THEMES[floor].mood;
	}
}
