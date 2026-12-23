package com.mineadd;

/** Semua angka yang sering diubah. Ubah di sini dulu sebelum mengubah logika. 20 tick = 1 detik. */
public final class Balance {
	private Balance() {}

	// Dungeon
	public static final int WAVE_INTERVAL = 2400; // 2 menit, sesuai cerita
	public static final int FIRST_WAVE_DELAY = 100;
	public static final int MAX_ALIVE = 18; // batas monster hidup supaya HP tidak berat
	public static final int WAVE_SIZE = 5;

	// Tongkat Pemula
	public static final int WAND_COOLDOWN = 15;
	public static final double WAND_RANGE = 24;
	public static final float WAND_DAMAGE = 6;
	/** Bantuan bidik: target diperbesar segini blok. Penting untuk layar sentuh. */
	public static final double WAND_AIM_ASSIST = 0.6;

	// Aria
	public static final double ARIA_HEALTH = 120;
	public static final int ARIA_SKILL_INTERVAL = 100;
	public static final double ARIA_SKILL_RANGE = 12;
	public static final float ARIA_SKILL_DAMAGE = 7;
	/** HP bos (0 sampai 1) saat ultimate-nya keluar. Berurutan, supaya pemain tetap sempat bertarung di antaranya. */
	public static final float ARIA_ULTIMATE_AT = 0.35f;

	// Garran
	public static final double GARRAN_HEALTH = 260;
	public static final int GARRAN_SKILL_INTERVAL = 80;
	public static final float GARRAN_SKILL_DAMAGE = 5;
	public static final float GARRAN_ULTIMATE_AT = 0.8f;
	public static final double FORTRESS_RADIUS = 9;
	public static final float FORTRESS_DAMAGE = 25;
	public static final int FORTRESS_SHIELD = 100; // kebal 5 detik, sesuai cerita

	// Kael
	public static final double KAEL_HEALTH = 160;
	public static final int KAEL_SKILL_INTERVAL = 50;
	public static final float KAEL_SKILL_DAMAGE = 4;
	public static final float KAEL_ULTIMATE_AT = 0.65f;
	public static final int CUT_COUNT = 11;
	public static final double CUT_RADIUS = 6;
	public static final float CUT_DAMAGE = 5;

	// Toren
	public static final double TOREN_HEALTH = 120;
	public static final int TOREN_SKILL_INTERVAL = 90;
	public static final double TOREN_SKILL_RANGE = 11;
	public static final float TOREN_SKILL_DAMAGE = 6;
	public static final float TOREN_ULTIMATE_AT = 0.5f;
	public static final double SUN_RADIUS = 8;
	public static final float SUN_DAMAGE = 60;

	// Rhodan
	public static final double RHODAN_HEALTH = 220;
	public static final int RHODAN_SKILL_INTERVAL = 70;
	public static final float RHODAN_SKILL_DAMAGE = 9;
	public static final double RAMPAGE_RADIUS = 8;
	public static final float RAMPAGE_DAMAGE = 18;
	public static final float RAMPAGE_FINAL_DAMAGE = 30;

	// Lio
	public static final double LIO_HEALTH = 110;
	public static final int LIO_SKILL_INTERVAL = 55;
	public static final float LIO_SKILL_DAMAGE = 9;
	public static final int DANCE_SHADOWS = 5;
	public static final double DANCE_RADIUS = 6;
	public static final float DANCE_DAMAGE = 7;
	public static final float DANCE_FINAL_DAMAGE = 30;

	// Eldwyn
	public static final double ELDWYN_HEALTH = 110;
	public static final int ELDWYN_SKILL_INTERVAL = 90;
	public static final double ELDWYN_SKILL_RANGE = 12;
	public static final float ELDWYN_SKILL_DAMAGE = 3; // tiga peluru
	public static final double GATE_RADIUS = 7;
	public static final float GATE_DAMAGE = 35; // sisanya dari golem yang tetap bertarung
	public static final double GUARDIAN_HEALTH = 300;
	public static final int GUARDIAN_LIFE = 400;
	public static final int GUARDIAN_SKILL_INTERVAL = 60;
	public static final float GUARDIAN_SKILL_DAMAGE = 8;

	public static final int COMPANION_RESPAWN = 600;

	// Gravewarden
	public static final double BOSS_HEALTH = 500;
	public static final double BOSS_DAMAGE = 9;
	public static final int SLAM_INTERVAL = 160;
	public static final int SLAM_WINDUP = 20;
	public static final double SLAM_RADIUS = 5;
	public static final float SLAM_DAMAGE = 6;

	// Ultimate Aria
	public static final int STAR_COUNT = 7;
	public static final double STAR_RADIUS = 5;
	public static final float STAR_DAMAGE = 12;
	public static final double FINAL_RADIUS = 8;
	public static final float FINAL_DAMAGE = 30;
}
