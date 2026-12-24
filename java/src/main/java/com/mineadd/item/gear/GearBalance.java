package com.mineadd.item.gear;

/** Angka semua senjata, tongkat, zirah, dan ramuan baru. 20 tick = 1 detik. */
public final class GearBalance {
	private GearBalance() {}

	// Senjata: damage sekali pukul penuh, pukulan per detik, dan tambahan jangkauan dalam blok
	public static final float DAGGER_DAMAGE = 5, SPEAR_DAMAGE = 7, GREATSWORD_DAMAGE = 12, SCYTHE_DAMAGE = 9, HAMMER_DAMAGE = 14;
	public static final float DAGGER_SPEED = 2.4f, SPEAR_SPEED = 1.3f, GREATSWORD_SPEED = 0.8f, SCYTHE_SPEED = 1, HAMMER_SPEED = 0.7f;
	public static final float SPEAR_REACH = 1.5f, GREATSWORD_REACH = 0.5f, SCYTHE_REACH = 0.5f;

	/** Belati dari belakang: damage tambahan sebesar ini kali damage pukulannya. */
	public static final float BACKSTAB = 1;
	public static final int SPEAR_POISON = 80;
	public static final int GREATSWORD_BURN = 80;
	/** Memukul musuh yang sudah terbakar meledakkannya, paling cepat sekali tiap jeda ini. */
	public static final int BURST_COOLDOWN = 40;
	public static final double BURST_RADIUS = 3;
	public static final float BURST_DAMAGE = 7;
	public static final double SCYTHE_RADIUS = 3;
	/** Bagian damage yang mengenai musuh lain di depan, dan nyawa yang pulih tiap musuh yang kena. */
	public static final float SCYTHE_SPLASH = 0.6f, SCYTHE_HEAL = 1;
	public static final int SCYTHE_TARGETS = 4;
	public static final double SLAM_RADIUS = 4.5;
	public static final float SLAM_DAMAGE = 10;
	public static final int SLAM_COOLDOWN = 160;
	/** Panah penuh Busur Kristal pecah mengenai musuh lain di sekitar sasaran. */
	public static final double BOW_BONUS = 1;
	public static final double BOW_SPLASH_RADIUS = 3;
	public static final float BOW_SPLASH_DAMAGE = 5;

	// Tongkat: mana (penuh = 100), jeda, dan damage
	public static final double STAFF_RANGE = 24;
	public static final int FROST_MANA = 15, EMBER_MANA = 20, STORM_MANA = 22, UMBRA_MANA = 15;
	public static final int FROST_COOLDOWN = 30, EMBER_COOLDOWN = 40, STORM_COOLDOWN = 45, UMBRA_COOLDOWN = 25;
	public static final float FROST_DAMAGE = 8, EMBER_DAMAGE = 12, STORM_DAMAGE = 14, UMBRA_DAMAGE = 9;
	public static final double FROST_RANGE = 8, EMBER_RADIUS = 3.5, STORM_RADIUS = 2.5;
	/** Kosinus setengah sudut semburan salju. */
	public static final double FROST_CONE = 0.8;
	public static final int FROST_SLOW = 80, EMBER_BURN = 80;
	public static final float UMBRA_HEAL = 4;

	// Bonus satu set lengkap
	public static final float AZURE_MANA = 4; // per detik, di atas pemulihan biasa
	public static final float UMBRA_KILL_HEAL = 3;

	// Ramuan
	public static final int DRINK_TIME = 24, DRINK_COOLDOWN = 200;
	public static final float BLOOD_HEAL = 10, MANA_GAIN = 60;
	public static final int STONE_TIME = 600, RAGE_TIME = 400, SHADOW_TIME = 300;
}
