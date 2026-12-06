// Semua angka yang sering di-tweak dikumpulkan di sini.
// Ubah nilai di file ini dulu sebelum mengubah logika di file lain.

export const IDS = {
  aria: "mineadd:companion_aria",
  boss: "mineadd:gravewarden",
  magicCircle: "mineadd:fx_magic_circle",
  wand: "mineadd:wand_beginner",
};

export const TAGS = {
  dungeonMob: "mineadd_dungeon_mob",
  companion: "mineadd_companion",
  boss: "mineadd_boss",
};

// 20 tick = 1 detik
export const DUNGEON = {
  spawnIntervalTicks: 2400, // 2 menit, sesuai cerita
  maxAlive: 18, // batas monster hidup sekaligus (biar nggak lag)
  waveSize: 5, // maksimal monster per gelombang
  mobPool: ["minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:husk"],
};

export const WAND = {
  cooldownTicks: 15,
  range: 24,
  damage: 6,
};

export const ARIA = {
  name: "§dAria§r",
  skillIntervalTicks: 100, // skill kecil tiap 5 detik
  skillRange: 12,
  skillDamage: 7,
};

export const BOSS = {
  name: "§4Gravewarden§r",
  ultimateAtHealthRatio: 0.5, // ultimate showcase dipicu saat HP bos <= 50%
  slamIntervalTicks: 160,
  slamRadius: 5,
  slamDamage: 6,
};

export const PARTICLES = {
  burst: "mineadd:arcane_burst",
  pillar: "mineadd:arcane_pillar",
  spark: "mineadd:arcane_spark",
  vanillaExplosion: "minecraft:huge_explosion_emitter",
};

// Sound placeholder: semuanya sound vanilla yang ditumpuk.
// Kalau nanti punya sound sendiri, daftarkan di resource_pack/sounds/sound_definitions.json
// lalu ganti id di sini (misal "mineadd.ult.impact").
export const SFX = {
  wandCast: ["mob.evocation_illager.cast_spell"],
  wandHit: ["random.orb"],
  ariaSkill: ["mob.evocation_illager.cast_spell", "random.orb"],
  ultCharge: ["beacon.activate", "mob.evocation_illager.prepare_summon"],
  ultImpact: ["random.explode", "ambient.weather.thunder"],
  ultFinal: ["mob.wither.spawn", "random.explode"],
  bossSpawn: ["mob.wither.spawn"],
  bossSlam: ["mob.irongolem.hit", "random.explode"],
  doorOpen: ["random.door_open", "random.levelup"],
};
