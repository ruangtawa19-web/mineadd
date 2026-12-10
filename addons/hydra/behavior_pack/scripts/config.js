// Semua angka penyeimbang ada di sini. Ubah di sini dulu sebelum menyentuh logika.
import { SCALE } from "./scale.js";

export { SCALE };

export const IDS = {
  body: "mineadd:hydra",
  head: "mineadd:hydra_head",
  weakpoint: "mineadd:hydra_weakpoint",
  headFamily: "mineadd_hydra_head",
  hydraFamily: "mineadd_hydra",
};

export const ACT = { none: 0, roar: 1, stomp: 2, flinch: 3, tailSweep: 4, collapse: 5, leap: 6, spin: 7, rearRoar: 8, stompChain: 9, spikeArch: 10 };

export const PROP = {
  // tubuh
  stumps: "mineadd:stumps", // bitmask leher yang putus dan belum dibakar
  burnt: "mineadd:burnt", // bitmask leher yang sudah dibakar (tidak bisa tumbuh lagi)
  rage: "mineadd:rage", // 0..3, naik setiap kali ada kepala yang tumbuh lagi
  act: "mineadd:act", // animasi reaksi tubuh: 0 tidak ada, 1 raung, 2 hentak, 3 tersentak
  // kepala
  element: "mineadd:element",
  slot: "mineadd:slot",
  yaw: "mineadd:yaw",
  pitch: "mineadd:pitch",
  cast: "mineadd:cast",
  style: "mineadd:style", // gaya gerak kepala saat merapal skill khusus (0 = gerak bawaan elemen)
  dive: "mineadd:dive", // kepala sedang menukik menggigit
};

export const BALANCE = {
  /** Berapa tick sampai leher yang putus menumbuhkan kepala baru (20 tick = 1 detik). */
  regrowTicks: 20 * 15,
  /** Kepala tumbuhan ke-N mendapat health_boost N*boostPerGen level (1 level = +4 HP). */
  boostPerGen: 5,
  maxGen: 3,
  /** Jarak pandang kepala untuk mencari target. */
  senseRange: 22 + 6 * SCALE,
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
const BASE_SEATS = [
  { x: -5.6, y: 7.6, z: 2.4 },
  { x: 5.6, y: 7.6, z: 2.4 },
  { x: -3.8, y: 9.2, z: 4.0 },
  { x: 3.8, y: 9.2, z: 4.0 },
  { x: -1.8, y: 10.2, z: 5.0 },
  { x: 1.8, y: 10.2, z: 5.0 },
  { x: 0.0, y: 11.4, z: 3.8 },
];

/** Seat dalam blok, sudah dikali SCALE (sama dengan hydra.json yang ditulis gen_assets.py). */
/**
 * Pangkal leher di punggung (blok, belum dikali SCALE). Sama dengan neck_base() di tools/gen_assets.py.
 * Kepala DIPASANG di titik ini, bukan di posisi kepalanya: kalau arah hadap rider sempat beda dengan
 * tubuh (interpolasi klien), leher cuma berayun di pangkalnya dan tidak terlihat lepas dari punggung.
 */
const NECK_BASES = BASE_SEATS.map((s) => ({ x: s.x * 0.4, y: 4.5, z: 2.6 + (s.z - 2.4) * 0.4 }));

/** Seat di hydra.json (= pangkal leher), dalam blok, sudah dikali SCALE. */
export const SEATS = NECK_BASES.map((s) => ({ x: s.x * SCALE, y: s.y * SCALE, z: s.z * SCALE }));

/** Geser dari entity kepala (pangkal leher) ke posisi kepala sebenarnya, ruang lokal, blok. */
export const HEAD_OFF = BASE_SEATS.map((s, i) => ({
  x: (s.x - NECK_BASES[i].x) * SCALE,
  y: (s.y - NECK_BASES[i].y) * SCALE,
  z: (s.z - NECK_BASES[i].z) * SCALE,
}));

/**
 * Semua ID di bawah sudah dicek ada di sound_definitions.json vanilla (bedrock-samples 1.26.70).
 * playLayered memutar semuanya sekaligus dengan pitch sedikit diacak supaya tidak monoton.
 */
/** Pangkal leher di punggung (tempat leher putus/dibakar). Harus sama dengan neck_base() di tools/gen_assets.py. */
export const STUMPS = BASE_SEATS.map((s) => ({ x: s.x * 0.4 * SCALE, y: 5.4 * SCALE, z: (2.6 + (s.z - 2.4) * 0.4) * SCALE }));

export const SFX = {
  roar: ["mob.enderdragon.growl", "mob.ravager.roar", "mob.warden.roar", "mob.hoglin.angry"],
  sever: ["mob.ravager.hurt", "random.break", "mob.enderdragon.hit", "break.amethyst_cluster", "mob.wither.hurt", "mob.ghast.death"],
  regrowWarn: ["mob.warden.heartbeat"],
  regrow: ["mob.zombie.unfect", "bloom.sculk_catalyst", "mob.ravager.roar", "place.amethyst_cluster"],
  burn: ["random.fizz", "fire.fire", "mob.blaze.hit", "mob.ghast.scream"],
  // fase charge tiap kepala (di mulut, sebelum serangan keluar)
  charge: [
    ["mob.blaze.breathe", "mob.ghast.charge"],
    ["chime.amethyst_block", "resonate.amethyst_block"],
    ["beacon.activate", "respawn_anchor.charge"],
    ["bubble.pop", "mob.evocation_illager.prepare_attack"],
    ["mob.ravager.stun", "dig.stone"],
    ["bucket.fill_water", "conduit.activate"],
    ["mob.warden.heartbeat", "mob.evocation_illager.prepare_summon"],
  ],
  fire: ["mob.blaze.shoot", "mob.ghast.fireball", "fire.fire", "mob.wither.shoot", "mob.enderdragon.growl"],
  iceWarn: ["chime.amethyst_block"],
  ice: ["random.glass", "break.amethyst_cluster", "hit.amethyst_block", "mace.smash_ground", "mob.wither.break_block"],
  thunderWarn: ["beacon.activate"],
  thunder: ["ambient.weather.thunder", "ambient.weather.lightning.impact", "item.trident.thunder", "random.explode"],
  poison: ["mob.witch.throw", "mob.ghast.moan", "mob.vex.charge"],
  poisonLand: ["mob.slime.big", "random.fizz", "bubble.pop", "mob.zombie.unfect", "mob.endermen.stare"],
  slam: ["mace.heavy_smash_ground", "random.explode", "mob.irongolem.throw", "mob.warden.dig", "mob.enderdragon.growl"],
  rockThrow: ["mob.irongolem.throw", "mob.ravager.bite"],
  rockHit: ["random.anvil_land", "dig.stone", "random.explode"],
  heal: ["beacon.power", "random.orb", "mob.allay.item_given"],
  water: ["bucket.empty_water", "random.splash", "item.trident.riptide_1", "mob.elderguardian.hit"],
  void: ["mob.warden.sonic_boom", "mob.elderguardian.curse", "mob.wither.shoot", "mob.warden.listening_angry"],
  ultimateCharge: ["mob.warden.emerge", "mob.warden.heartbeat"],
  ultimate: ["mob.wither.spawn", "mob.enderdragon.growl", "mob.warden.roar", "mace.heavy_smash_ground", "mob.endermen.scream", "ambient.weather.thunder"],
  coreExposed: ["mob.wither.spawn", "block.end_portal.spawn", "break.amethyst_block"],
  death: ["mob.enderdragon.death", "random.explode", "mob.elderguardian.death"],
};

/** Lihat tools/gen_particles.py. Yang ditandai (warna) diwarnai dari script lewat variable.color. */
export const PARTICLES = {
  spark: "mineadd:hydra_spark", // (warna) percikan kecil
  burst: "mineadd:hydra_burst", // (warna) ledakan bintang
  mist: "mineadd:hydra_mist", // (warna) kabut
  charge: "mineadd:hydra_charge", // (warna) energi tersedot ke dalam
  flash: "mineadd:hydra_flash", // (warna) kilat cahaya besar sesaat
  shockwave: "mineadd:hydra_shockwave", // (warna) gelombang datar melebar
  vortex: "mineadd:hydra_vortex", // (warna) pusaran tersedot ke tengah
  ring: "mineadd:hydra_ring", // (warna) cincin membesar
  shard: "mineadd:hydra_shard", // (warna) serpihan kristal jatuh
  bolt: "mineadd:hydra_bolt", // (warna) titik petir
  bubble: "mineadd:hydra_bubble", // (warna) gelembung naik
  drop: "mineadd:hydra_drop", // (warna) tetesan jatuh
  flame: "mineadd:hydra_flame", // api (gradasi sendiri)
  ember: "mineadd:hydra_ember", // bara
  smoke: "mineadd:hydra_smoke", // asap gelap
  frost: "mineadd:hydra_frost", // kabut es
  rock: "mineadd:hydra_rock", // pecahan batu
  dust: "mineadd:hydra_dust", // debu tanah
  rune: "mineadd:hydra_rune", // (warna) lingkaran sihir rebah di tanah
  runeBig: "mineadd:hydra_rune_big", // (warna) lingkaran sihir besar di tanah
  runeTri: "mineadd:hydra_rune_tri", // (warna) lingkaran kecil menghadap kamera, di mulut saat charge
  crack: "mineadd:hydra_crack", // (warna) retakan di tanah
  decal: "mineadd:hydra_decal", // (warna) bekas/genangan di tanah
  streak: "mineadd:hydra_streak", // (warna) percikan memanjang ke segala arah
  jet: "mineadd:hydra_jet", // (warna) semburan memanjang searah variable.dir
  spike: "mineadd:hydra_spike", // (warna) duri kristal mencuat dari tanah
  dread: "mineadd:hydra_dread", // asap hitam pekat membubung di titik benturan
  soul: "mineadd:hydra_soul", // (warna) percikan roh naik berliku
};

/** Lama fase charge tiap kepala (tick) sebelum serangan keluar. */
export const CHARGE_TICKS = [12, 8, 10, 8, 10, 8, 14];

/** Partikel vanilla untuk benturan besar (dicek ada di bedrock-samples resource_pack/particles). */
export const VANILLA = {
  boom: "minecraft:explosion_manual",
  sonic: "minecraft:sonic_explosion",
  roar: "minecraft:knockback_roar_particle",
  wind: "minecraft:wind_explosion_emitter",
  lava: "minecraft:lava_particle",
  crit: "minecraft:critical_hit_emitter",
};
