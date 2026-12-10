// Semua angka penyeimbang ada di sini. Ubah di sini dulu sebelum menyentuh logika.

export const IDS = {
  body: "mineadd:hydra",
  head: "mineadd:hydra_head",
  headFamily: "mineadd_hydra_head",
  hydraFamily: "mineadd_hydra",
};

export const PROP = {
  // tubuh
  stumps: "mineadd:stumps", // bitmask leher yang putus dan belum dibakar
  burnt: "mineadd:burnt", // bitmask leher yang sudah dibakar (tidak bisa tumbuh lagi)
  rage: "mineadd:rage", // 0..3, naik setiap kali ada kepala yang tumbuh lagi
  // kepala
  element: "mineadd:element",
  slot: "mineadd:slot",
  yaw: "mineadd:yaw",
  pitch: "mineadd:pitch",
  cast: "mineadd:cast",
};

export const BALANCE = {
  /** Berapa tick sampai leher yang putus menumbuhkan kepala baru (20 tick = 1 detik). */
  regrowTicks: 20 * 15,
  /** Kepala tumbuhan ke-N mendapat health_boost N*boostPerGen level (1 level = +4 HP). */
  boostPerGen: 5,
  maxGen: 3,
  /** Jarak pandang kepala untuk mencari target. */
  senseRange: 28,
  /** Seberapa sering otak kepala berpikir (tick). */
  thinkInterval: 5,
  /** Detik jeda awal setelah hydra muncul sebelum mulai menyerang. */
  warmupTicks: 40,
};

/** Indeks slot = indeks seat di entity tubuh. Slot 6 adalah Kepala Abadi. */
export const CORE_SLOT = 6;

/**
 * Tujuh kepala. Urutan = slot = elemen.
 * personality menentukan cara kepala memilih target (lihat brain.js).
 */
export const HEADS = [
  {
    key: "ignis",
    name: "Ignis",
    title: "Kepala Api",
    color: { red: 1.0, green: 0.45, blue: 0.1, alpha: 1 },
    personality: "pemarah", // serang yang paling dekat, tidak mau ikut perintah
    cooldown: 100,
  },
  {
    key: "glacies",
    name: "Glacies",
    title: "Kepala Es",
    color: { red: 0.55, green: 0.85, blue: 1.0, alpha: 1 },
    personality: "pendendam", // serang yang terakhir melukai hydra
    cooldown: 120,
  },
  {
    key: "fulgur",
    name: "Fulgur",
    title: "Kepala Petir",
    color: { red: 1.0, green: 0.95, blue: 0.3, alpha: 1 },
    personality: "oportunis", // serang yang HP-nya paling rendah
    cooldown: 140,
  },
  {
    key: "venenum",
    name: "Venenum",
    title: "Kepala Racun",
    color: { red: 0.45, green: 0.95, blue: 0.25, alpha: 1 },
    personality: "penyiksa", // serang yang HP-nya paling tinggi dan belum keracunan
    cooldown: 160,
  },
  {
    key: "terra",
    name: "Terra",
    title: "Kepala Bumi",
    color: { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 },
    personality: "pelindung", // usir yang terlalu dekat dengan tubuh
    cooldown: 120,
  },
  {
    key: "aqua",
    name: "Aqua",
    title: "Kepala Air",
    color: { red: 0.2, green: 0.75, blue: 0.85, alpha: 1 },
    personality: "penyembuh", // sembuhkan kepala lain dulu, baru menyerang
    cooldown: 100,
  },
  {
    key: "umbra",
    name: "Umbra",
    title: "Kepala Abadi",
    color: { red: 0.6, green: 0.2, blue: 0.95, alpha: 1 },
    personality: "otak", // menandai target fokus untuk kepala lain, punya ultimate
    cooldown: 200,
  },
];

/**
 * Posisi seat kepala relatif ke tubuh. Harus sama persis dengan urutan seat
 * di behavior_pack/entities/hydra.json.
 */
export const SEATS = [
  { x: -5.6, y: 7.6, z: 2.4 },
  { x: 5.6, y: 7.6, z: 2.4 },
  { x: -3.8, y: 9.2, z: 4.0 },
  { x: 3.8, y: 9.2, z: 4.0 },
  { x: -1.8, y: 10.2, z: 5.0 },
  { x: 1.8, y: 10.2, z: 5.0 },
  { x: 0.0, y: 11.4, z: 3.8 },
];

export const SFX = {
  roar: ["mob.enderdragon.growl", "mob.ravager.roar"],
  sever: ["mob.ravager.hurt", "random.break", "mob.enderdragon.hit"],
  regrow: ["mob.zombie.unfect", "block.sculk_catalyst.bloom", "mob.ravager.roar"],
  burn: ["random.fizz", "mob.ghast.fireball", "mob.blaze.hurt"],
  fire: ["mob.blaze.shoot", "mob.ghast.fireball"],
  ice: ["random.glass", "block.amethyst_block.chime"],
  thunderWarn: ["block.beacon.activate"],
  thunder: ["ambient.weather.thunder", "ambient.weather.lightning.impact"],
  poison: ["mob.witch.throw", "bubble.pop"],
  slam: ["random.explode", "dig.stone", "mob.irongolem.throw"],
  heal: ["block.beacon.power_select", "random.levelup"],
  water: ["bucket.empty_water", "random.splash"],
  void: ["mob.warden.sonic_boom", "mob.elderguardian.curse"],
  ultimate: ["mob.wither.spawn", "mob.enderdragon.growl", "mob.warden.roar"],
  coreExposed: ["mob.wither.spawn", "block.end_portal.spawn"],
  death: ["mob.enderdragon.death", "random.explode"],
};

export const PARTICLES = {
  spark: "mineadd:hydra_spark",
  burst: "mineadd:hydra_burst",
  mist: "mineadd:hydra_mist",
};
