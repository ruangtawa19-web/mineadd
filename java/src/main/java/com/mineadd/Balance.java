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
	public static final int ARIA_RESPAWN = 600;

	// Gravewarden
	public static final double BOSS_HEALTH = 300;
	public static final double BOSS_DAMAGE = 9;
	public static final int SLAM_INTERVAL = 160;
	public static final int SLAM_WINDUP = 20;
	public static final double SLAM_RADIUS = 5;
	public static final float SLAM_DAMAGE = 6;
	public static final float ULTIMATE_AT = 0.5f;

	// Ultimate Aria
	public static final int STAR_COUNT = 7;
	public static final double STAR_RADIUS = 5;
	public static final float STAR_DAMAGE = 12;
	public static final double FINAL_RADIUS = 8;
	public static final float FINAL_DAMAGE = 30;
}
