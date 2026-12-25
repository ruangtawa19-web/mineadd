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
	/** Jarak antar pukulan tongkat, dalam tick; sesudah penutup sedikit lebih lama. Ini tempo gerakannya, tidak tampil sebagai jeda. */
	public static final int WAND_TEMPO = 10, WAND_END_TEMPO = 16;
	public static final double WAND_RANGE = 24;
	/** Damage enam pukulan beruntun. Yang ketiga dan keenam bercabang, lihat magic/Finisher. */
	public static final float[] COMBO_DAMAGE = {5, 5, 7, 6, 6, 10};
	/** Damage dasar penutup tongkat. */
	public static final float WAND_FINISH = 6;

	// Kombo, untuk tongkat dan semua senjata Mineadd. Angkanya masih tebakan.
	/** Sesudah gerakan pukulan selesai, pukulan berikutnya masih menyambung selama ini. */
	public static final int COMBO_WINDOW = 25;
	/** Rantai pukulan bertahan selama ini sejak skill keluar, supaya skill bisa dipakai di tengahnya. */
	public static final int LINK_HOLD = 50;
	/** Hitungan kena hilang kalau selama ini tidak ada yang kena. */
	public static final int STREAK_WINDOW = 60;
	/** Sesudah STREAK_FREE kena, tiap kena menambah damage STREAK_STEP, paling banyak STREAK_MAX. */
	public static final int STREAK_FREE = 5;
	public static final float STREAK_STEP = 0.01f, STREAK_MAX = 0.25f;
	/** Tambahan hitungan saat menyambung skill yang belum dipakai di kombo itu. */
	public static final int LINK_HITS = 3;
	/** Damage penutup langkah 3 dan 6, dikali damage dasar senjatanya. */
	public static final float FINISH_SMALL = 0.5f, FINISH_BIG = 1;
	/** Bagian damage tusukan yang juga mengenai sasaran yang dibidik. */
	public static final float THRUST_TARGET = 0.6f;
	/** Energi penutup senjata jarak dekat, kecil dan besar. Kurang = penutupnya tidak keluar. */
	public static final int FINISH_SMALL_ENERGY = 6, FINISH_BIG_ENERGY = 12;
	/** Blok per tick: lebih pelan dari ini dianggap diam. */
	public static final double BRANCH_SPEED = 0.03;

	// Tongkat Pemula, lanjutan
	/** Tahan klik kanan selama ini untuk Tombak Bintang. */
	public static final int LANCE_CHARGE = 24;
	public static final double LANCE_WIDTH = 1.2;
	public static final float LANCE_DAMAGE = 18;
	/** Bantuan bidik: target diperbesar segini blok. Penting untuk layar sentuh. */
	public static final double WAND_AIM_ASSIST = 0.6;

	public static final int LANCE_MANA = 25;

	// Mana dan energi pemain, penuh = 100
	/** Tidak ada jeda per skill. Yang membatasi hanya mana dan energi, dan satu skill baru bisa keluar sesudah gerakan sebelumnya selesai. */
	public static final int TEMPO = 10;
	public static final float MANA_REGEN = 5; // per detik
	/** Mana kembali tiap pukulan tongkat yang kena, supaya menyerang biasa tetap berguna. */
	public static final float MANA_PER_HIT = 1.5f;
	public static final float ENERGY_REGEN = 15; // per detik
	/** Energi baru pulih sesudah selama ini tidak menghindar atau memakai skill senjata. Pukulan biasa tidak menahannya. */
	public static final int ENERGY_REST = 20;
	/** Energi tiap detik memukul terus dengan senjata Mineadd, senjata cepat maupun lambat. Lebih besar dari ENERGY_REGEN, jadi habis sesudah sekitar 14 detik. */
	public static final float SWING_ENERGY = 22;
	/** Bagian damage yang tersisa kalau energinya habis; efek khas senjatanya juga tidak keluar. */
	public static final float TIRED_DAMAGE = 0.5f;

	/** Jeda tombol makan cepat, karena makannya langsung selesai. Makan biasa sambil dipegang tidak ikut kena. Angkanya masih tebakan. */
	public static final int MEAL_REST = 100;

	// Rantai Bintang
	public static final int CHAIN_MANA = 20;
	/** Damage tiap lompatan, jadi panjangnya juga jumlah sasaran terbanyak. */
	public static final float[] CHAIN_DAMAGE = {12, 9, 7, 5};
	public static final double CHAIN_JUMP = 7;

	// Ledakan Bintang
	public static final int NOVA_MANA = 30;
	public static final double NOVA_RADIUS = 5;
	public static final float NOVA_DAMAGE = 14;

	// Skill kombo. Angkanya masih tebakan: yang kena banyak musuh lebih mahal daripada yang kena satu.
	public static final double SPELL_RANGE = 18;
	public static final float METEOR_DAMAGE = 24;
	public static final double METEOR_RADIUS = 4;
	public static final float ICE_DAMAGE = 11;
	public static final int ICE_STEPS = 9, ICE_SLOW = 70;
	public static final double WARD_RADIUS = 7;
	/** Tingkat Absorption: 2 = tiga hati ganda. */
	public static final int WARD_POWER = 2, WARD_TICKS = 200;
	public static final float MEND_PLAYER = 8, MEND_COMPANION = 20;
	public static final double MEND_RADIUS = 12;
	public static final float STORM_DAMAGE = 15;
	public static final int STORM_TARGETS = 6;
	public static final double STORM_RANGE = 13;
	public static final float VOID_DAMAGE = 20;
	public static final double VOID_RADIUS = 6.5;
	public static final int VOID_TICKS = 40;
	public static final float GALE_DAMAGE = 7;
	public static final int GALE_WAVES = 3, GALE_REACH = 6;
	public static final float QUAKE_DAMAGE = 12;
	public static final float COMET_STAR_DAMAGE = 9, COMET_DAMAGE = 38;
	public static final double COMET_RADIUS = 6.5;
	public static final int COMET_STARS = 9;

	// Tongkat memperkuat spell. Urutannya biasa, langka, legenda; angkanya masih tebakan.
	/** Pengali damage untuk elemen mana pun, dan untuk elemen tongkatnya sendiri. Batasnya sengaja di bawah penguat senjata ke skill (1,75). */
	public static final float[] WAND_ANY = {1.05f, 1.1f, 1.2f}, WAND_OWN = {1.15f, 1.25f, 1.5f};
	/** Biaya mana spell seelemen di tongkat legenda. */
	public static final float WAND_THRIFT = 0.85f;

	// Rank jurus. Tabel rank-nya di magic/art/Rank.
	/** Satu monster hanya bernilai sekian kali untuk satu jurus, supaya memukuli satu monster terus tidak menaikkan rank. */
	public static final int RANK_PER_MOB = 4, RANK_PER_BOSS = 30;
	/** Tempat berburu yang kesegarannya di bawah ini (lihat level/LevelRules) tidak menaikkan rank. */
	public static final double RANK_FRESH = 0.5;

	// Menghindar
	public static final int DODGE_ENERGY = 30;
	public static final int DODGE_SAFE = 10;
	public static final double DODGE_SPEED = 1.1;
	public static final int BLINK_ENERGY = 45;
	public static final double BLINK_REACH = 7;
	/** Menangkis: lama jendelanya, jeda sesudah menekan (hilang kalau kena), kebal sesudah berhasil, energi yang kembali, lama musuh goyah, dan damage balasan. */
	public static final int PARRY_ENERGY = 12, PARRY_WINDOW = 8, PARRY_REST = 22, PARRY_SAFE = 6, PARRY_REWARD = 25, PARRY_STAGGER = 30;
	public static final float PARRY_COUNTER = 5;
	/** Bagian ketahanan senjata yang hilang tiap menangkis musuh yang rank-nya 1, 2, 3, ... di atas senjata itu. Rank sama atau di bawah: aus 1 seperti memukul biasa. */
	public static final float[] PARRY_WEAR = {0.1f, 0.2f, 0.35f, 0.5f, 0.7f, 1};
	/** Tongkat tidak punya ketahanan, jadi yang hilang energinya: sekian tiap selisih rank. */
	public static final int PARRY_STRAIN = 20;

	// Tumbang di dungeon
	public static final int FALL_SAFE = 60;
	public static final float BOSS_HEAL_ON_FALL = 0.05f;

	// Mana dan energi pendamping, penuh = 100
	public static final float COMPANION_REGEN = 4; // per detik
	/** Biaya skill utama per detik jedanya. Sedikit di atas pemulihan, jadi mereka melambat kalau pertarungannya lama. */
	public static final float COMPANION_COST = 5.5f;

	// Aria
	public static final double ARIA_HEALTH = 120;
	public static final int ARIA_SKILL_INTERVAL = 100;
	public static final double ARIA_SKILL_RANGE = 12;
	public static final float ARIA_SKILL_DAMAGE = 7;
	/** HP bos (0 sampai 1) saat ultimate-nya keluar. Berurutan, supaya pemain tetap sempat bertarung di antaranya. */
	public static final float ARIA_ULTIMATE_AT = 0.2f;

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
	public static final float KAEL_ULTIMATE_AT = 0.6f;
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

	// Selin
	public static final double SELIN_HEALTH = 130;
	public static final int SELIN_SKILL_INTERVAL = 90;
	public static final double SELIN_SKILL_RANGE = 12;
	public static final float SELIN_HEAL = 8;
	/** Teman dengan HP di bawah ini (0 sampai 1) disembuhkan dulu sebelum dia menyerang. */
	public static final float SELIN_HEAL_BELOW = 0.85f;
	public static final float SELIN_SKILL_DAMAGE = 3; // dua kali lipat ke mayat hidup
	public static final double BLOOM_RADIUS = 8;
	public static final float BLOOM_DAMAGE = 50; // separuhnya ke yang bukan mayat hidup

	// Mira
	public static final double MIRA_HEALTH = 130;
	public static final int MIRA_SKILL_INTERVAL = 60;
	public static final double MIRA_SKILL_RANGE = 15;
	public static final double MIRA_PIERCE_LENGTH = 20;
	public static final float MIRA_SKILL_DAMAGE = 6;
	public static final int RAIN_WAVES = 9;
	public static final double RAIN_RADIUS = 6.5;
	public static final float RAIN_DAMAGE = 4;
	public static final float THUNDER_DAMAGE = 24;

	// Nesha
	public static final double NESHA_HEALTH = 130;
	public static final int NESHA_SKILL_INTERVAL = 90;
	public static final double NESHA_SKILL_RANGE = 12;
	public static final float NESHA_SKILL_DAMAGE = 2; // tiga serpihan
	public static final int NESHA_SLOW = 60;
	public static final double WINTER_RADIUS = 8;
	public static final float WINTER_DAMAGE = 55;
	public static final int WINTER_SLOW = 100;

	/** Tamu yang gilirannya tampil membuka deretan ultimate, sebelum Garran. */
	public static final float GUEST_ULTIMATE_AT = 0.92f;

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
	public static final double BOSS_HEALTH = 2000; // sepuluh pendamping: simulasi pemain yang menyerang terus dan tidak menghindar sekitar 4 menit
	public static final double BOSS_DAMAGE = 11;
	/** Serangan biasa pendamping ke bos dikali ini, supaya pemain yang menentukan. Ultimate tetap penuh. */
	public static final float BOSS_FROM_COMPANION = 0.4f;
	/** Sisa HP (0 sampai 1) saat fase 2 dan fase 3 mulai. */
	public static final float[] BOSS_PHASE_AT = {0.7f, 0.4f};
	/** Per fase: jeda antar jurus dalam tick, dan kecepatan jalan. */
	public static final int[] BOSS_REST = {100, 70, 50};
	public static final double[] BOSS_SPEED = {0.26, 0.29, 0.32};
	public static final double ROAR_RADIUS = 9;
	public static final int SLAM_WINDUP = 20;
	public static final double SLAM_RADIUS = 5;
	public static final float SLAM_DAMAGE = 9;
	public static final int AFTERSHOCK_DELAY = 14;
	public static final double AFTERSHOCK_RADIUS = 9;
	public static final int SPIKE_COUNT = 14;
	public static final float SPIKE_DAMAGE = 8;
	public static final int GRAVE_COUNT = 5;
	public static final double GRAVE_RADIUS = 2.2;
	public static final float GRAVE_DAMAGE = 8;
	public static final double SWEEP_RADIUS = 5;
	public static final float SWEEP_DAMAGE = 10; // tiap sapuan, ada dua
	public static final float KICK_DAMAGE = 6;
	public static final double LEAP_RANGE = 14, LEAP_RADIUS = 3.6;
	public static final float LEAP_DAMAGE = 13;
	public static final double CHARGE_RANGE = 12;
	public static final float CHARGE_DAMAGE = 13;
	public static final double SPIN_RADIUS = 4.4, SPIN_SPEED = 0.17; // blok per tick, lebih pelan dari pemain yang berjalan
	public static final float SPIN_DAMAGE = 7; // tiap putaran, ada tiga
	public static final double BREATH_RANGE = 9;
	public static final float BREATH_DAMAGE = 11;
	public static final double TOMB_RADIUS = 1.8;
	public static final float TOMB_DAMAGE = 9;
	public static final int CROSS_COUNT = 10; // duri tiap lengan salib
	public static final float CROSS_DAMAGE = 10;
	/** Jari-jari lingkaran nisan Liang Lahat, dari yang pertama meletus. */
	public static final double[] BURIAL_RINGS = {10, 7.5, 5, 2.5};
	public static final double BURIAL_GAP = 40; // setengah lebar celah aman di belakang bos, derajat
	public static final float BURIAL_DAMAGE = 11;

	// Ultimate Aria
	public static final int STAR_COUNT = 7;
	public static final double STAR_RADIUS = 5;
	public static final float STAR_DAMAGE = 12;
	public static final double FINAL_RADIUS = 8;
	public static final float FINAL_DAMAGE = 30;

	// Lantai labirin sebelum aula bos
	/** Jeda antar kelahiran monster dari dinding di sekitar pemain, dan jumlahnya sekali lahir (bertambah tiap tiga lantai). */
	public static final int BIRTH_INTERVAL = 260;
	public static final int BIRTH_GROUP = 3;
	/** Monster yang lahir sekaligus saat pemain masuk ruang sarang. */
	public static final int NEST_GROUP = 7;
	/** Lama dinding retak sebelum monsternya keluar, dan lama lubangnya sebelum menutup lagi. */
	public static final int BIRTH_CRACK = 30;
	public static final int BIRTH_HEAL = 80;
	/** HP dan damage monster bertambah sebesar ini tiap lantai lebih dalam. */
	public static final double FLOOR_POWER = 0.12;
	// Dungeon Hydra: semua angka ini tebakan, dan bertambah dari lantai 1 ke lantai 99
	/** Tambahan di lantai 99: HP jadi 1 + 7 kali, damage 1 + 2,5 kali, kecepatan 1 + 0,2 kali. */
	public static final double HYDRA_HEALTH = 7, HYDRA_DAMAGE = 2.5, HYDRA_SPEED = 0.2;
	/** Monster hidup paling banyak di seluruh dungeon, dan jarak dari semua pemain sampai ia kembali menjadi batu. */
	public static final int HYDRA_ALIVE = 60, HYDRA_FORGET = 72;

	/** Pukulan pemain saat kelemahan musuh terbuka dikali ini. Bos dungeon punya angkanya sendiri di tiap jendela lengahnya. */
	public static final float CRIT = 1.5f;
	/** Bos kecil Hydra: jeda antar jurus di fase satu dalam tick, sisa nyawa saat fase dua mulai, tambahan nyawa untuk tiap pemain sesudah yang pertama. */
	public static final int HYDRA_BOSS_REST = 46;
	public static final float HYDRA_BOSS_RAGE = 0.5f;
	public static final double HYDRA_BOSS_CROWD = 0.6;
	/** Nyawa bos = bawaan x kekuatan pemain pangkat ini (lihat combat/Might). 0 = tidak ikut naik, 1 = semua kenaikan pemain terhapus. */
	public static final double FOE_KEEPS_UP = 0.7;
	/** Kekuatan jurus dihitung dari rata-rata sekian jurus terkuat. */
	public static final int FOE_ARTS = 3;
	/** Bos bangkit lagi sesudah satu jam bermain, dan kembali tidur kalau arenanya kosong selama ini, dalam tick. */
	public static final int HYDRA_BOSS_RETURN = 72000, HYDRA_BOSS_SLEEP = 200;

	/**
	 * Hydra di lantai 100. Bar-nya 1 juta, tapi yang dipukul adalah nyawa tiap kepala: satu kepala biasa bernilai 12% bar, raja 28%.
	 * Totalnya setara bos bernyawa 7900, tanpa menghitung kepala yang sempat tumbuh lagi.
	 */
	public static final double HYDRA_KING = 2500, HYDRA_NECK = 900, HYDRA_LEG = 260, HYDRA_HEART = 150;
	public static final double HYDRA_NECK_SHARE = 0.12;
	/** Sisa nyawa kepala yang tumbuh lagi, lama jantungnya bertahan sebelum itu, dan jeda sebelum kakinya bisa dipatahkan lagi, dalam tick. */
	public static final double HYDRA_REGROWN = 0.5;
	public static final int HYDRA_HEART_LIFE = 360, HYDRA_LEG_REST = 1200;

	/** Bahaya zona: damage dasar sebelum dikali HYDRA_DAMAGE, jari-jari, lama tandanya terlihat, dan jedanya dalam tick. */
	public static final double HYDRA_STRIKE = 5, HYDRA_STRIKE_RADIUS = 2.4;
	public static final int HYDRA_WARNING = 30, HYDRA_STRIKE_EVERY = 200;
	/** Detik sampai kabut racun melukai tanpa udara bersih, dan detik diam sampai mulai membeku. */
	public static final int HYDRA_BREATH = 15, HYDRA_STILL = 4;

	/** Monster yang lahir sekaligus: 2 di lantai 1, 8 di lantai 99. */
	public static int hydraGroup(int floor) {
		return 2 + floor / 15;
	}

	/** Monster paling banyak di sekitar satu pemain: 6 di lantai 1, 22 di lantai 99. */
	public static int hydraCrowd(int floor) {
		return 6 + floor / 6;
	}

	/** Jeda antar kelahiran dalam tick: 13 detik di lantai 1, 7 detik di lantai 99. */
	public static int hydraInterval(int floor) {
		return 260 - floor * 6 / 5;
	}

	// Prolog bagian dua: para pengejar tidak dimaksudkan untuk dikalahkan
	public static final double HUNTER_HEALTH = 60000, HUNTER_DAMAGE = 9, HUNTER_SPEED = 0.33;
	/** Lama paling sedikit bertarung di lorong sesudah ruang harta sebelum jebakannya terinjak. */
	public static final int TRAP_AFTER = 200;

	/** Waktu paling lama per tick untuk membangun lantai, dalam milidetik (satu tick = 50). */
	public static final int BUILD_MILLIS = 8;
}
