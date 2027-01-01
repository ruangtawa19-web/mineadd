package com.mineadd.test;

import com.mineadd.dungeon.Prologue;
import net.fabricmc.api.ModInitializer;

/** Tur dan tes lain membuat world baru untuk hal lain, jadi prolognya hanya mulai sendiri di tur prolog dan saat membuka world lama. */
public class ManualPrologue implements ModInitializer {
	@Override
	public void onInitialize() {
		Prologue.automatic = "prolog".equals(System.getProperty("mineadd.autopilot")) || System.getenv("NAIK") != null;
	}
}
