// Sihir player: TONGKAT SIHIR (5 tingkat kualitas) + 35 sihir (7 elemen x 5 tingkat sihir).
//   ketuk                 = buka roda sihir (elemen lalu kelas, lihat openSpellUI); ketuk kelas = rapal
//   tahan lalu lepas      = rapal sihir aktif (kelas S 1,5 dtk, SS 2,5 dtk, Legendaris 5 dtk)
// Tongkat menentukan: kekuatan sihir, biaya mana, cooldown, isi ulang mana, dan tingkat sihir tertinggi
// yang bisa dipakai. Mana 0..100 disimpan di dynamic property pemain.
// Tiap sihir mengubah tanah sementara (gosong, beku, kawah, tanah terangkat, ...) lewat scar.js; semuanya pulih sendiri.
import { EntityDamageCause as DC, system, world } from "@minecraft/server";
import { ActionFormData } from "@minecraft/server-ui";
import { HEADS, IDS, SCALE, VANILLA as V } from "./config.js";
import { big, cataclysm, geyserColumn, giantBolt, giantProjectile, skyRain, toxicCloud, waterWall } from "./giant.js";
import { crater, raise, scar } from "./scar.js";
import { add, distance, headAt, isAlive, normalize, playLayered, rand, safe, scale, shake, sub, vanilla } from "./util.js";

const KEYS = ["ignis", "glacies", "fulgur", "venenum", "terra", "aqua", "umbra"];
const EL_NAMES = ["Api", "Es", "Petir", "Racun", "Bumi", "Air", "Bayangan"];
// Kelas sihir dari lemah ke terkuat: C, B, A, S, SS. Kelas S = Ultimate, SS = Super Ultimate.
export const RANK_NAMES = ["Kelas C", "Kelas B", "Kelas A", "Kelas S", "Kelas SS"];

/**
 * 5 tongkat. dmg = pengali kerusakan, cost = pengali biaya mana, cd = pengali cooldown,
 * regen = pengali isi ulang mana, rank = tingkat sihir tertinggi yang bisa dirapal.
 */
export const STAFFS = [
  { id: "mineadd:staff_kayu", name: "Tongkat Kayu", dmg: 1.0, cost: 1.0, cd: 1.0, regen: 1.0, rank: 1 },
  { id: "mineadd:staff_besi", name: "Tongkat Besi", dmg: 1.3, cost: 0.9, cd: 0.9, regen: 1.2, rank: 2 },
  { id: "mineadd:staff_kristal", name: "Tongkat Kristal", dmg: 1.7, cost: 0.8, cd: 0.8, regen: 1.4, rank: 3 },
  { id: "mineadd:staff_arcane", name: "Tongkat Arcane", dmg: 2.2, cost: 0.65, cd: 0.7, regen: 1.7, rank: 4 },
  { id: "mineadd:staff_legenda", name: "Tongkat Legenda", dmg: 3.0, cost: 0.45, cd: 0.55, regen: 2.2, rank: 5 },
];
const MANA = "mineadd:mana";
const PICK = "mineadd:spell"; // pilihan sihir pemain: elemen * 5 + tingkat
const COST = [10, 20, 35, 60, 100];
const CD = [10, 30, 80, 20 * 25, 20 * 60];
const HOLD = [0, 0, 0, 30, 50]; // tick tahan untuk Ultimate / Super Ultimate
const SKIP = new Set(["minecraft:item", "minecraft:xp_orb", "minecraft:arrow", "minecraft:armor_stand", "minecraft:painting"]);

/** @type {Map<string, any>} pegangan tongkat yang sedang ditahan (lihat roda sihir) */
const holding = new Map();
/** @type {Map<string, number[]>} cooldown berakhir di tick berapa, per pemain per sihir (35) */
const cooldown = new Map();
/** @type {Map<string, number>} pengali kerusakan tongkat saat sihir terakhir dirapal */
const power = new Map();

const later = (t, fn) => system.runTimeout(() => safe("player magic", fn), t);
const col = (s) => HEADS[s].color;

function mana(p) {
  return /** @type {number} */ (p.getDynamicProperty(MANA) ?? 100);
}
function setMana(p, v) {
  p.setDynamicProperty(MANA, Math.max(0, Math.min(100, v)));
}

/** Posisi bagian tubuh yang sebenarnya (entity kepala Hydra dipasang di pangkal lehernya). */
function posOf(e) {
  if (e.typeId === IDS.head) {
    const h = headAt(e);
    return { x: h.x, y: h.y + 0.6 * SCALE, z: h.z };
  }
  return { x: e.location.x, y: e.location.y + 0.9, z: e.location.z };
}

/** Jarak titik ke permukaan makhluk. Bagian Hydra besar, jadi dihitung dari ukurannya, bukan dari kakinya. */
function partDist(e, p) {
  if (e.typeId === IDS.head) return Math.max(0, distance(posOf(e), p) - 1.2 * SCALE);
  if (e.typeId === IDS.body) {
    const c = { x: e.location.x, y: e.location.y + 2.6 * SCALE, z: e.location.z };
    return Math.max(0, distance(c, p) - 3 * SCALE);
  }
  if (e.typeId === IDS.weakpoint) return Math.max(0, distance({ x: e.location.x, y: e.location.y + 0.85 * SCALE, z: e.location.z }, p) - 1 * SCALE);
  return distance(e.location, p);
}

/** Musuh di sekitar titik: semua makhluk hidup kecuali pemain (tidak ada friendly fire). */
function foes(caster, p, r) {
  return caster.dimension.getEntities({ location: p, maxDistance: r + 12 * SCALE, excludeTypes: ["minecraft:player"] })
    .filter((e) => isAlive(e) && !SKIP.has(e.typeId) && e.getComponent("minecraft:health") && partDist(e, p) <= r);
}
function hurt(caster, e, amount, cause) {
  const k = power.get(caster.id) ?? 1;
  safe("pdmg", () => e.applyDamage(amount * k, { cause, damagingEntity: caster }));
}
function hurtAll(caster, p, r, amount, cause, extra) {
  let body;
  let headHit = false;
  for (const e of foes(caster, p, r)) {
    const k = 1 - Math.min(1, partDist(e, p) / r) * 0.6; // tengah lebih sakit
    hurt(caster, e, amount * k, cause);
    if (e.typeId === IDS.head) headHit = true;
    if (e.typeId === IDS.body) body = e;
    if (extra) safe("pextra", () => extra(e));
  }
  // Badan Hydra kebal selama masih punya kepala. Sihir yang kena badan merambat ke kepala terdekat (60%).
  if (body && !headHit) {
    const heads = caster.dimension.getEntities({ type: IDS.head, location: body.location, maxDistance: 20 * SCALE }).filter(isAlive);
    heads.sort((a, b) => distance(posOf(a), p) - distance(posOf(b), p));
    if (heads[0]) hurt(caster, heads[0], amount * 0.6, cause);
  }
}

/** Titik bidik: makhluk yang dilihat, atau blok yang dilihat, atau 40 blok ke depan. */
function aim(p) {
  const fixed = aimDir.get(p.id);
  if (fixed) return aimAlong(p, fixed);
  const hit = safe("aim e", () => p.getEntitiesFromViewDirection({ maxDistance: 120 }).find((h) => h.entity.typeId !== "minecraft:player"));
  if (hit) return hit.entity.typeId === IDS.head ? posOf(hit.entity) : { ...hit.entity.location };
  const b = safe("aim b", () => p.getBlockFromViewDirection({ maxDistance: 120 }));
  if (b) return { x: b.block.location.x + 0.5, y: b.block.location.y + 1, z: b.block.location.z + 0.5 };
  const v = p.getViewDirection();
  const h = p.getHeadLocation();
  return { x: h.x + v.x * 40, y: p.location.y, z: h.z + v.z * 40 };
}
/** Sama dengan aim(), tapi ke arah tertentu (arah kamera saat roda sihir mulai ditahan). */
function aimAlong(p, d) {
  const h = p.getHeadLocation();
  const hit = safe("aim re", () => p.dimension.getEntitiesFromRay(h, d, { maxDistance: 120 }).find((x) => x.entity.typeId !== "minecraft:player"));
  if (hit) return hit.entity.typeId === IDS.head ? posOf(hit.entity) : { ...hit.entity.location };
  const b = safe("aim rb", () => p.dimension.getBlockFromRay(h, d, { maxDistance: 120 }));
  if (b) return { x: b.block.location.x + 0.5, y: b.block.location.y + 1, z: b.block.location.z + 0.5 };
  return { x: h.x + d.x * 40, y: p.location.y, z: h.z + d.z * 40 };
}
const hand = (p) => {
  const h = p.getHeadLocation();
  const v = p.getViewDirection();
  return { x: h.x + v.x * 1.2, y: h.y - 0.2 + v.y * 1.2, z: h.z + v.z * 1.2 };
};
const flat = (q, dy = 0.1) => ({ x: q.x, y: q.y + dy, z: q.z });
const around = (q, r) => {
  const a = Math.random() * Math.PI * 2, d = Math.sqrt(Math.random()) * r;
  return { x: q.x + Math.cos(a) * d, y: q.y, z: q.z + Math.sin(a) * d };
};
const fwd = (p) => normalize({ x: p.getViewDirection().x, y: 0, z: p.getViewDirection().z });

/** Pembukaan Super Ultimate: langit bergemuruh, lingkaran sihir raksasa di tanah dan di langit. */
function superIntro(p, to, c, size) {
  p.onScreenDisplay.setTitle("§l§6KELAS SS", { fadeInDuration: 2, stayDuration: 30, fadeOutDuration: 10, subtitle: "" });
  big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), c, { size, life: 3 });
  big(p.dimension, "mineadd:hydra_sigil", flat(to, 40), c, { size: size * 0.8, life: 2.5 });
  big(p.dimension, "mineadd:hydra_column", flat(p.location, 10), c, { size: 6 });
  playLayered(p.dimension, ["mob.enderdragon.growl", "ambient.weather.thunder", "beacon.activate", "mob.warden.sonic_charge"], p.location, 12, 0.4);
  shake(p.dimension, to, size * 3, 0.8, 2);
}

// ---------------------------------------------------------------- 35 sihir: SPELLS[elemen][tingkat 0..4]

export const SPELLS = [
  // 0 Ignis
  [
    (p) => { // Bola Api
      const to = aim(p), c = col(0);
      playLayered(p.dimension, ["mob.blaze.shoot", "mob.ghast.fireball"], p.location, 3, 0.8);
      giantProjectile(p.dimension, hand(p), to, 10, 1.5, 1.4, c, "fire", () => {
        cataclysm(p.dimension, to, 4, c, "scorch");
        crater(p.dimension, to, 2.5, 1.5, "scorch", 30);
        hurtAll(p, to, 4, 10, DC.fire, (e) => e.setOnFire(4, true));
      });
    },
    (p) => { // Semburan Api: kerucut api 20 blok, tanah gosong
      const c = col(0), d = fwd(p), o = hand(p);
      playLayered(p.dimension, ["mob.blaze.breathe", "mob.ghast.fireball", "fire.ignite"], p.location, 4, 0.7);
      for (let i = 1; i <= 8; i++) later(i * 2, () => {
        const q = { x: o.x + d.x * i * 2.5, y: p.location.y + 1, z: o.z + d.z * i * 2.5 };
        big(p.dimension, "mineadd:hydra_trail", q, c, { size: 1.2 + i * 0.45 });
        if (i % 2 === 0) big(p.dimension, "mineadd:hydra_inferno", q, c, { size: 1 + i * 0.4 });
        hurtAll(p, q, 1.5 + i * 0.35, 5, DC.fire, (e) => e.setOnFire(5, true));
        scar(p.dimension, flat(q, -1), 1 + i * 0.3, "scorch", 0.6, 12);
      });
    },
    (p) => { // Hujan Meteor
      const to = aim(p), c = col(0);
      skyRain(p.dimension, to, 9, 2.5, c, "fire", 0.6);
      for (let k = 0; k < 6; k++) {
        const q = around(to, 8);
        later(k * 5, () => giantProjectile(p.dimension, { x: q.x + rand(-6, 6), y: q.y + 40, z: q.z + rand(-6, 6) }, q, 14, 0, 1.8, c, "fire", () => {
          cataclysm(p.dimension, q, 4, c, "scorch");
          crater(p.dimension, q, 2.5, 2, "scorch", 30);
          hurtAll(p, q, 4, 9, DC.fire, (e) => e.setOnFire(4, true));
        }));
      }
    },
    (p) => { // ULTIMATE: Matahari Jatuh, meteor selebar ~24 blok
      const to = aim(p), c = col(0);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), { red: 1, green: 0.2, blue: 0.05, alpha: 1 }, { size: 18, life: 2.2 });
      skyRain(p.dimension, to, 18, 3, c, "fire", 0.5);
      later(8, () => giantProjectile(p.dimension, { x: to.x + 30, y: to.y + 90, z: to.z - 20 }, to, 36, 0, 12, c, "fire", () => {
        cataclysm(p.dimension, to, 22, c, "scorch");
        crater(p.dimension, to, 9, 5, "scorch");
        later(4, () => scar(p.dimension, to, 18, "scorch", 0.5, 160));
        later(6, () => cataclysm(p.dimension, to, 12, { red: 1, green: 0.95, blue: 0.7, alpha: 1 }));
        hurtAll(p, to, 22, 60, DC.fire, (e) => e.setOnFire(8, true));
      }));
    },
    (p) => { // SUPER: Kiamat Surya, 4 meteor raksasa lalu matahari jatuh, kawah gosong selebar 30 blok
      const to = aim(p), c = col(0), white = { red: 1, green: 0.95, blue: 0.7, alpha: 1 };
      superIntro(p, to, c, 30);
      skyRain(p.dimension, to, 28, 5, c, "fire", 0.7);
      for (let k = 0; k < 4; k++) later(10 + k * 8, () => {
        const q = around(to, 18);
        giantProjectile(p.dimension, { x: q.x + 20, y: q.y + 80, z: q.z - 15 }, q, 26, 0, 7, c, "fire", () => {
          cataclysm(p.dimension, q, 12, c, "scorch");
          crater(p.dimension, q, 5, 3, "scorch", 90);
          hurtAll(p, q, 12, 40, DC.fire, (e) => e.setOnFire(8, true));
        });
      });
      later(40, () => giantProjectile(p.dimension, { x: to.x + 40, y: to.y + 120, z: to.z - 30 }, to, 44, 0, 20, c, "fire", () => {
        cataclysm(p.dimension, to, 30, c, "scorch");
        later(5, () => cataclysm(p.dimension, to, 18, white));
        later(12, () => cataclysm(p.dimension, to, 10, white));
        crater(p.dimension, to, 12, 7, "scorch");
        later(6, () => scar(p.dimension, to, 20, "scorch", 0.6, 220));
        hurtAll(p, to, 30, 150, DC.fire, (e) => e.setOnFire(12, true));
      }));
    },
  ],
  // 1 Glacies
  [
    (p) => { // Tombak Es
      const to = aim(p), c = col(1);
      playLayered(p.dimension, ["random.glass", "random.bow"], p.location, 3, 0.7);
      giantBolt(p.dimension, hand(p), { x: to.x, y: to.y + 1, z: to.z }, c, 0.6, 4, 0, 0.35);
      later(2, () => {
        cataclysm(p.dimension, to, 3, c, "ice");
        hurtAll(p, to, 3, 9, DC.freezing, (e) => e.addEffect("slowness", 60, { amplifier: 2 }));
      });
    },
    (p) => { // Duri Es: barisan duri es mencuat dari tanah menuju titik bidik
      const c = col(1), to = aim(p), from = p.location;
      const dir = normalize({ x: to.x - from.x, y: 0, z: to.z - from.z });
      const len = Math.min(30, Math.max(8, Math.hypot(to.x - from.x, to.z - from.z)));
      playLayered(p.dimension, ["random.glass", "chime.amethyst_block", "mob.elderguardian.curse"], from, 4, 0.8);
      for (let k = 1; k <= len / 3; k++) later(k * 2, () => {
        const q = { x: from.x + dir.x * k * 3, y: from.y, z: from.z + dir.z * k * 3 };
        raise(p.dimension, q, 1.6, 4 + k * 0.25, "minecraft:packed_ice", "spikes", 20 * 6);
        big(p.dimension, "mineadd:hydra_nova", flat(q, 0.3), c, { size: 3 });
        scar(p.dimension, q, 2.5, "ice", 0.7, 14);
        hurtAll(p, q, 2.5, 8, DC.freezing, (e) => {
          e.addEffect("slowness", 80, { amplifier: 3 });
          safe("up", () => e.applyKnockback({ x: 0, z: 0 }, 0.9));
        });
      });
    },
    (p) => { // Badai Salju
      const to = aim(p), c = col(1);
      skyRain(p.dimension, to, 11, 4, { red: 0.9, green: 0.97, blue: 1, alpha: 1 }, "shard", 0.8);
      for (let i = 0; i < 8; i++) later(i * 10, () => hurtAll(p, to, 11, 2.5, DC.freezing, (e) => e.addEffect("slowness", 30, { amplifier: 3 })));
      later(10, () => scar(p.dimension, to, 7, "ice", 0.3));
    },
    (p) => { // ULTIMATE: Zaman Es, semua di radius 24 membeku
      const to = p.location, c = col(1);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), c, { size: 24, life: 2 });
      playLayered(p.dimension, ["mob.elderguardian.curse", "random.glass", "mob.warden.sonic_boom"], to, 10, 0.4);
      for (let k = 1; k <= 4; k++) later(k * 4, () => big(p.dimension, "mineadd:hydra_nova", flat(to, 0.4), c, { size: k * 7 }));
      skyRain(p.dimension, to, 22, 3, c, "shard", 0.5);
      later(16, () => {
        cataclysm(p.dimension, to, 16, c, "ice");
        scar(p.dimension, to, 18, "ice", 0.7, 200);
        raise(p.dimension, to, 12, 7, "minecraft:packed_ice", "spikes");
        hurtAll(p, to, 24, 40, DC.freezing, (e) => {
          e.addEffect("slowness", 120, { amplifier: 6 });
          e.addEffect("mining_fatigue", 120, { amplifier: 2 });
        });
      });
    },
    (p) => { // SUPER: Musim Dingin Abadi, badai es raksasa, hutan duri es, semua air membeku
      const to = aim(p), c = col(1), white = { red: 0.92, green: 0.98, blue: 1, alpha: 1 };
      superIntro(p, to, c, 30);
      skyRain(p.dimension, to, 30, 7, white, "shard", 0.9);
      for (let k = 1; k <= 6; k++) later(k * 5, () => big(p.dimension, "mineadd:hydra_nova", flat(to, 0.4), c, { size: k * 6 }));
      later(12, () => scar(p.dimension, to, 20, "ice", 0.8, 260));
      later(20, () => raise(p.dimension, to, 14, 12, "minecraft:blue_ice", "spikes", 20 * 15));
      later(26, () => raise(p.dimension, to, 13, 9, "minecraft:packed_ice", "ring", 20 * 15));
      for (let i = 0; i < 14; i++) later(i * 10, () => hurtAll(p, to, 28, 5, DC.freezing, (e) => {
        e.addEffect("slowness", 60, { amplifier: 5 });
        e.addEffect("mining_fatigue", 60, { amplifier: 3 });
      }));
      later(40, () => {
        cataclysm(p.dimension, to, 26, c, "ice");
        later(6, () => cataclysm(p.dimension, to, 14, white));
        hurtAll(p, to, 28, 120, DC.freezing, (e) => e.addEffect("slowness", 200, { amplifier: 8 }));
      });
    },
  ],
  // 2 Fulgur
  [
    (p) => { // Sambaran
      const to = aim(p), c = col(2);
      giantBolt(p.dimension, { x: to.x + rand(-2, 2), y: to.y + 45, z: to.z + rand(-2, 2) }, to, c, 1.6, 9, 2);
      cataclysm(p.dimension, to, 3.5, c, "glass");
      crater(p.dimension, to, 2, 1.5, "glass", 20);
      hurtAll(p, to, 3.5, 11, DC.lightning);
    },
    (p) => { // Tombak Petir: sinar petir lurus menembus semua di jalurnya
      const c = col(2), a = hand(p), to = aim(p);
      const b = { x: to.x, y: to.y + 1, z: to.z };
      playLayered(p.dimension, ["item.trident.thunder", "ambient.weather.lightning.impact"], p.location, 4, 1.1);
      giantBolt(p.dimension, a, b, c, 1.4, 10, 2, 0.45);
      const L = distance(a, b), dir = normalize(sub(b, a));
      for (let s = 2; s < L; s += 3) hurtAll(p, add(a, scale(dir, s)), 2.2, 9, DC.lightning);
      cataclysm(p.dimension, to, 4, c, "glass");
      crater(p.dimension, to, 3, 2, "glass", 40);
    },
    (p) => { // Rantai Petir: lompat ke 6 musuh
      const c = col(2);
      let from = hand(p);
      const hit = new Set();
      for (let k = 0; k < 6; k++) {
        const next = foes(p, from, 18).filter((e) => !hit.has(e.id)).sort((a, b) => distance(a.location, from) - distance(b.location, from))[0];
        if (!next) break;
        hit.add(next.id);
        const a = from, b = { x: next.location.x, y: next.location.y + 1, z: next.location.z };
        later(k * 3, () => {
          giantBolt(p.dimension, a, b, c, 0.9, 6, 1);
          big(p.dimension, "mineadd:hydra_meteor_glow", b, c, { size: 2.5 });
          hurt(p, next, 9, DC.lightning);
          playLayered(p.dimension, ["ambient.weather.lightning.impact"], b, 3, 1.2);
        });
        from = b;
      }
    },
    (p) => { // ULTIMATE: Penghakiman Langit
      const to = aim(p), c = col(2);
      skyRain(p.dimension, to, 20, 3.5, { red: 0.7, green: 0.8, blue: 1, alpha: 1 }, "streak", 0.4);
      for (let k = 0; k < 14; k++) {
        later(6 + k * 3, () => {
          const q = around(to, 18);
          giantBolt(p.dimension, { x: q.x + rand(-5, 5), y: q.y + 70, z: q.z + rand(-5, 5) }, q, c, 2.5, 11, 3, 0.4);
          cataclysm(p.dimension, q, 4, c, k % 3 === 0 ? "thunder" : undefined);
          hurtAll(p, q, 4, 12, DC.lightning);
        });
      }
      later(52, () => {
        giantBolt(p.dimension, { x: to.x, y: to.y + 90, z: to.z }, to, c, 7, 14, 4, 0.6);
        cataclysm(p.dimension, to, 14, c, "glass");
        crater(p.dimension, to, 7, 4, "glass");
        hurtAll(p, to, 14, 35, DC.lightning);
      });
    },
    (p) => { // SUPER: Murka Dewa Petir, 36 sambaran 6 detik lalu 3 tiang petir raksasa, tanah jadi kaca
      const to = aim(p), c = col(2), pale = { red: 0.75, green: 0.85, blue: 1, alpha: 1 };
      superIntro(p, to, c, 30);
      skyRain(p.dimension, to, 30, 6, pale, "streak", 0.7);
      for (let k = 0; k < 36; k++) later(8 + k * 3, () => {
        const q = around(to, 26);
        giantBolt(p.dimension, { x: q.x + rand(-6, 6), y: q.y + 80, z: q.z + rand(-6, 6) }, q, c, 3, 12, 3, 0.4);
        cataclysm(p.dimension, q, 5, c, k % 2 === 0 ? "glass" : undefined);
        if (k % 4 === 0) crater(p.dimension, q, 2.5, 2, "glass", 30);
        hurtAll(p, q, 5, 16, DC.lightning);
      });
      for (let j = 0; j < 3; j++) later(118 + j * 6, () => {
        const q = j === 1 ? to : around(to, 8);
        giantBolt(p.dimension, { x: q.x, y: q.y + 110, z: q.z }, q, c, 10, 16, 5, 0.8);
        cataclysm(p.dimension, q, 18, c, "glass");
        crater(p.dimension, q, 8, 4, "glass", 160);
        hurtAll(p, q, 18, 60, DC.lightning);
      });
    },
  ],
  // 3 Venenum
  [
    (p) => { // Bola Asam
      const to = aim(p), c = col(3);
      playLayered(p.dimension, ["mob.witch.throw", "mob.slime.attack"], p.location, 3, 0.7);
      giantProjectile(p.dimension, hand(p), to, 10, 3, 1.3, c, "fire", () => {
        cataclysm(p.dimension, to, 3.5, c, "poison");
        toxicCloud(p.dimension, to, 4, c, 3);
        hurtAll(p, to, 4, 7, DC.magic, (e) => e.addEffect("poison", 100, { amplifier: 1 }));
      });
    },
    (p) => { // Semprotan Racun: 5 gumpalan asam menyebar seperti kipas
      const c = col(3), d = fwd(p), to0 = aim(p);
      const dist = Math.min(28, Math.max(10, distance(p.location, to0)));
      playLayered(p.dimension, ["mob.witch.throw", "mob.slime.big", "random.fizz"], p.location, 4, 0.6);
      for (let k = -2; k <= 2; k++) {
        const ang = k * 0.22;
        const dd = { x: d.x * Math.cos(ang) - d.z * Math.sin(ang), y: 0, z: d.x * Math.sin(ang) + d.z * Math.cos(ang) };
        const to = { x: p.location.x + dd.x * dist, y: to0.y, z: p.location.z + dd.z * dist };
        later((k + 2) * 2, () => giantProjectile(p.dimension, hand(p), to, 9, 3, 1, c, "fire", () => {
          cataclysm(p.dimension, to, 3, c, "poison");
          toxicCloud(p.dimension, to, 3.5, c, 3);
          crater(p.dimension, to, 1.8, 1, "poison", 10);
          hurtAll(p, to, 3.5, 7, DC.magic, (e) => e.addEffect("poison", 120, { amplifier: 2 }));
        }));
      }
    },
    (p) => { // Kabut Racun di sekitar diri
      const to = p.location, c = col(3);
      toxicCloud(p.dimension, to, 10, c, 5);
      playLayered(p.dimension, ["mob.ghast.moan", "random.fizz"], to, 5, 0.6);
      for (let i = 0; i < 10; i++) later(i * 10, () => hurtAll(p, to, 10, 2, DC.magic, (e) => {
        e.addEffect("poison", 60, { amplifier: 1 });
        e.addEffect("weakness", 60, { amplifier: 0 });
      }));
    },
    (p) => { // ULTIMATE: Rawa Maut
      const to = aim(p), c = col(3);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), c, { size: 20, life: 6 });
      skyRain(p.dimension, to, 18, 4, c, "streak", 0.6);
      toxicCloud(p.dimension, to, 18, c, 6);
      for (let k = 0; k < 8; k++) later(10 + k * 12, () => {
        const q = around(to, 15);
        cataclysm(p.dimension, q, 5, c, "poison");
        hurtAll(p, q, 5, 10, DC.magic);
      });
      for (let i = 0; i < 12; i++) later(i * 10, () => hurtAll(p, to, 18, 3, DC.magic, (e) => {
        e.addEffect("wither", 60, { amplifier: 1 });
        e.addEffect("slowness", 40, { amplifier: 2 });
      }));
    },
    (p) => { // SUPER: Wabah Hitam, awan racun 30 blok 8 detik, tanah membusuk & meletus
      const to = aim(p), c = col(3), dark = { red: 0.15, green: 0.25, blue: 0.05, alpha: 1 };
      superIntro(p, to, c, 28);
      toxicCloud(p.dimension, to, 28, c, 8);
      skyRain(p.dimension, to, 26, 6, c, "streak", 0.7);
      later(8, () => scar(p.dimension, to, 20, "poison", 0.75, 240));
      for (let k = 0; k < 16; k++) later(14 + k * 9, () => {
        const q = around(to, 24);
        cataclysm(p.dimension, q, 7, k % 2 ? c : dark, "poison");
        crater(p.dimension, q, 3, 2, "poison", 30);
        hurtAll(p, q, 7, 14, DC.magic);
      });
      for (let i = 0; i < 16; i++) later(i * 10, () => hurtAll(p, to, 28, 4, DC.magic, (e) => {
        e.addEffect("wither", 60, { amplifier: 2 });
        e.addEffect("poison", 60, { amplifier: 3 });
        e.addEffect("weakness", 60, { amplifier: 1 });
      }));
      later(160, () => {
        cataclysm(p.dimension, to, 24, c, "poison");
        hurtAll(p, to, 26, 100, DC.magic);
      });
    },
  ],
  // 4 Terra
  [
    (p) => { // Lempar Batu
      const to = aim(p), c = col(4);
      playLayered(p.dimension, ["mob.irongolem.throw"], p.location, 3, 0.7);
      giantProjectile(p.dimension, hand(p), to, 12, 4, 1.8, c, "rock", () => {
        cataclysm(p.dimension, to, 4, { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 }, "earth");
        hurtAll(p, to, 4, 12, DC.entityAttack);
        crater(p.dimension, to, 2.5, 2, "crush", 30);
      });
    },
    (p) => { // Duri Bumi: tanah mencuat jadi duri batu di titik bidik, musuh terlempar ke atas
      const c = { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 }, to = aim(p);
      playLayered(p.dimension, ["mob.warden.dig", "mace.heavy_smash_ground", "dig.stone"], to, 6, 0.5);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), col(4), { size: 7, life: 0.8 });
      later(8, () => {
        raise(p.dimension, to, 6, 7, "minecraft:dripstone_block", "spikes", 20 * 10);
        raise(p.dimension, to, 4, 3, "minecraft:coarse_dirt", "mound", 20 * 10);
        cataclysm(p.dimension, to, 6, c, "earth");
        shake(p.dimension, to, 30, 0.7, 1);
        hurtAll(p, to, 7, 16, DC.entityAttack, (e) => safe("up", () => e.applyKnockback({ x: 0, z: 0 }, 1.6)));
      });
    },
    (p) => { // Gempa di sekitar diri
      const to = p.location, c = col(4);
      playLayered(p.dimension, ["mace.heavy_smash_ground", "mob.warden.dig"], to, 6, 0.5);
      shake(p.dimension, to, 30, 0.8, 1.2);
      for (let k = 1; k <= 5; k++) later(k * 3, () => {
        big(p.dimension, "mineadd:hydra_nova", flat(to, 0.3), c, { size: k * 3.2 });
        vanilla(p.dimension, V.roar, flat(around(to, k * 3), 0.5));
      });
      later(6, () => scar(p.dimension, to, 8, "earth", 0.4));
      later(4, () => raise(p.dimension, to, 10, 4, "minecraft:cobbled_deepslate", "ring", 20 * 8));
      hurtAll(p, to, 16, 10, DC.entityAttack, (e) => e.applyKnockback({ x: 0, z: 0 }, 1.2));
    },
    (p) => { // ULTIMATE: Hantaman Gunung, bongkah batu selebar ~28 blok
      const to = aim(p), c = { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 };
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), col(4), { size: 18, life: 2.4 });
      later(10, () => giantProjectile(p.dimension, { x: to.x - 25, y: to.y + 80, z: to.z + 15 }, to, 38, 0, 14, c, "rock", () => {
        cataclysm(p.dimension, to, 20, c, "earth");
        crater(p.dimension, to, 11, 6, "crush");
        later(10, () => raise(p.dimension, to, 14, 6, "minecraft:tuff", "ring"));
        for (let k = 0; k < 8; k++) later(k * 2, () => vanilla(p.dimension, V.boom, flat(around(to, 16), 1)));
        hurtAll(p, to, 20, 55, DC.entityAttack, (e) => e.applyKnockback({ x: 0, z: 0 }, 1.5));
      }));
    },
    (p) => { // SUPER: Runtuhnya Gunung, cincin gunung terangkat, lalu bongkah batu raksasa menghantam
      const to = aim(p), c = { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 };
      superIntro(p, to, col(4), 30);
      shake(p.dimension, to, 60, 1.2, 4);
      later(6, () => raise(p.dimension, to, 14, 12, "minecraft:stone", "ring", 20 * 15));
      later(12, () => raise(p.dimension, to, 13, 9, "minecraft:dripstone_block", "spikes", 20 * 15));
      for (let k = 1; k <= 5; k++) later(k * 6, () => {
        big(p.dimension, "mineadd:hydra_nova", flat(to, 0.3), c, { size: k * 6 });
        hurtAll(p, to, k * 6, 10, DC.entityAttack, (e) => safe("up", () => e.applyKnockback({ x: 0, z: 0 }, 1.2)));
      });
      later(30, () => giantProjectile(p.dimension, { x: to.x - 35, y: to.y + 110, z: to.z + 20 }, to, 46, 0, 22, c, "rock", () => {
        cataclysm(p.dimension, to, 28, c, "earth");
        later(5, () => cataclysm(p.dimension, to, 16, c, "crush"));
        crater(p.dimension, to, 13, 8, "crush");
        for (let k = 0; k < 10; k++) later(k * 2, () => vanilla(p.dimension, V.boom, flat(around(to, 22), 1)));
        hurtAll(p, to, 28, 160, DC.entityAttack, (e) => safe("kb", () => e.applyKnockback({ x: 0, z: 0 }, 2)));
      }));
    },
  ],
  // 5 Aqua
  [
    (p) => { // Peluru Air x3
      const c = col(5);
      for (let k = 0; k < 3; k++) later(k * 4, () => {
        const to = aim(p);
        playLayered(p.dimension, ["random.splash", "item.trident.throw"], p.location, 3, 1);
        giantProjectile(p.dimension, hand(p), to, 6, 0, 0.9, c, "fire", () => {
          cataclysm(p.dimension, to, 2.5, c);
          hurtAll(p, to, 2.5, 6, DC.drowning);
        });
      });
    },
    (p) => { // Pusaran Air: pusaran di titik bidik menyedot & menenggelamkan 4 detik
      const c = col(5), to = aim(p);
      playLayered(p.dimension, ["random.splash", "bubble.upinside", "ambient.weather.rain"], to, 6, 0.6);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), c, { size: 9, life: 4 });
      crater(p.dimension, to, 4, 2, "water", 50);
      for (let i = 0; i < 16; i++) later(i * 5, () => {
        for (let k = 0; k < 6; k++) {
          const a = i * 0.7 + (k / 6) * Math.PI * 2, r = 8 - (i % 4) * 1.6;
          big(p.dimension, "mineadd:hydra_trail", { x: to.x + Math.cos(a) * r, y: to.y + 1 + k * 0.4, z: to.z + Math.sin(a) * r }, c, { size: 1.6 });
        }
        for (const e of foes(p, to, 10)) {
          const pull = normalize(sub(to, e.location));
          safe("pull", () => e.applyKnockback({ x: pull.x * 0.7, z: pull.z * 0.7 }, 0.1));
        }
        if (i % 2 === 0) hurtAll(p, to, 9, 3, DC.drowning);
      });
      later(80, () => geyserColumn(p.dimension, to, 18, c));
    },
    (p) => { // Mata Air Penyembuh: pulihkan diri & pemain sekitar
      const to = p.location, c = col(5);
      geyserColumn(p.dimension, to, 14, c);
      playLayered(p.dimension, ["beacon.power", "random.totem"], to, 4, 0.9);
      for (const q of p.dimension.getPlayers({ location: to, maxDistance: 12 })) {
        safe("heal", () => q.addEffect("regeneration", 120, { amplifier: 2 }));
        safe("heal2", () => q.addEffect("instant_health", 1, { amplifier: 1 }));
        safe("fire", () => q.extinguishFire(false));
      }
    },
    (p) => { // ULTIMATE: Tsunami selebar ~36 blok setinggi ~16 blok
      const c = col(5), d = fwd(p);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(p.location, 0.2), c, { size: 14, life: 1.5 });
      const hit = new Set();
      for (let k = 1; k <= 6; k++) later(10 + k * 6, () => scar(p.dimension, add(p.location, scale(d, k * 9)), 8, "water", 0.4, 40));
      later(10, () => waterWall(p.dimension, add(p.location, scale(d, 4)), d, 60, 36, 16, c, 20, 2, (f) => {
        for (const e of foes(p, f, 20)) {
          if (hit.has(e.id)) continue;
          const rel = sub(e.location, f);
          if (Math.abs(rel.x * d.x + rel.z * d.z) > 5 || Math.abs(rel.x * -d.z + rel.z * d.x) > 18) continue;
          hit.add(e.id);
          hurt(p, e, 40, DC.drowning);
          safe("wave", () => e.applyKnockback({ x: d.x * 5, z: d.z * 5 }, 1));
        }
      }));
    },
    (p) => { // SUPER: Banjir Bandang, 3 gelombang raksasa beruntun + semburan air, tanah terkikis
      const c = col(5), d = fwd(p), base = p.location;
      superIntro(p, base, c, 22);
      for (let w = 0; w < 3; w++) {
        const hit = new Set();
        const start = add(base, scale(d, 4 + w * 6));
        later(14 + w * 22, () => waterWall(p.dimension, start, d, 70, 48, 22, c, 22, 2, (f) => {
          for (const e of foes(p, f, 26)) {
            if (hit.has(e.id)) continue;
            const rel = sub(e.location, f);
            if (Math.abs(rel.x * d.x + rel.z * d.z) > 6 || Math.abs(rel.x * -d.z + rel.z * d.x) > 24) continue;
            hit.add(e.id);
            hurt(p, e, 55, DC.drowning);
            safe("wave", () => e.applyKnockback({ x: d.x * 6, z: d.z * 6 }, 1.2));
          }
        }));
      }
      for (let k = 1; k <= 8; k++) later(20 + k * 8, () => {
        const q = add(base, scale(d, k * 8));
        scar(p.dimension, q, 10, "water", 0.5, 60);
        crater(p.dimension, q, 3, 2, "water", 30);
        geyserColumn(p.dimension, around(q, 6), 22, c);
      });
    },
  ],
  // 6 Umbra
  [
    (p) => { // Tombak Bayangan
      const to = aim(p), c = col(6);
      playLayered(p.dimension, ["mob.endermen.portal", "mob.wither.shoot"], p.location, 3, 0.7);
      giantBolt(p.dimension, hand(p), { x: to.x, y: to.y + 1, z: to.z }, c, 1.2, 3, 0, 0.4);
      big(p.dimension, "mineadd:hydra_meteor_glow", flat(to, 1), c, { size: 3 });
      scar(p.dimension, to, 3, "void", 0.6, 20);
      hurtAll(p, to, 3, 12, DC.magic, (e) => e.addEffect("darkness", 60, { amplifier: 0 }));
    },
    (p) => { // Rantai Bayangan: 4 rantai gelap mengikat musuh terdekat titik bidik
      const c = col(6), to = aim(p);
      playLayered(p.dimension, ["mob.wither.shoot", "mob.endermen.portal"], p.location, 4, 0.5);
      const list = foes(p, to, 16).sort((a, b) => distance(posOf(a), to) - distance(posOf(b), to)).slice(0, 4);
      if (!list.length) big(p.dimension, "mineadd:hydra_nova", flat(to, 0.3), c, { size: 6 });
      list.forEach((e, k) => later(k * 3, () => {
        const q = posOf(e);
        giantBolt(p.dimension, hand(p), q, c, 0.8, 7, 0, 0.6);
        big(p.dimension, "mineadd:hydra_sigil_ground", flat(e.location, 0.2), c, { size: 3, life: 3 });
        scar(p.dimension, e.location, 2.5, "void", 0.7, 14);
        hurt(p, e, 14, DC.magic);
        safe("root", () => e.addEffect("slowness", 70, { amplifier: 8 }));
        safe("dark", () => e.addEffect("darkness", 80, { amplifier: 0 }));
      }));
    },
    (p) => { // Langkah Bayangan: teleport ke titik bidik (maks 24 blok)
      const c = col(6), from = p.location;
      let to = aim(p);
      if (distance(to, from) > 24) to = add(from, scale(normalize(sub(to, from)), 24));
      big(p.dimension, "mineadd:hydra_inferno_smoke", flat(from, 1), c, { size: 4 });
      safe("tp", () => p.teleport({ x: to.x, y: to.y + 0.2, z: to.z }));
      big(p.dimension, "mineadd:hydra_nova", flat(to, 0.3), c, { size: 8 });
      playLayered(p.dimension, ["mob.endermen.portal"], to, 3, 0.6);
      hurtAll(p, to, 5, 8, DC.magic);
    },
    (p) => { // ULTIMATE: Lubang Hitam, menyedot 4 detik lalu meledak
      const to = flat(aim(p), 6), c = col(6);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, -5.8), c, { size: 20, life: 4.5 });
      playLayered(p.dimension, ["mob.wither.spawn", "portal.trigger"], to, 8, 0.4);
      for (let i = 0; i < 40; i++) later(i * 2, () => {
        big(p.dimension, "mineadd:hydra_meteor", to, { red: 0.02, green: 0, blue: 0.05, alpha: 1 }, { size: 4 + i * 0.08 });
        if (i % 2 === 0) big(p.dimension, "mineadd:hydra_gather", to, c, { size: 20 });
        if (i % 4 === 0) for (const e of foes(p, to, 22)) {
          const pull = normalize(sub(to, e.location));
          safe("pull", () => e.applyKnockback({ x: pull.x * 1.4, z: pull.z * 1.4 }, 0.15));
          hurt(p, e, 2, DC.magic);
        }
      });
      later(82, () => {
        cataclysm(p.dimension, to, 16, c, "void");
        crater(p.dimension, flat(to, -6), 9, 5, "void");
        hurtAll(p, to, 16, 45, DC.magic);
      });
    },
    (p) => { // SUPER: Gerhana Abadi, bola hitam raksasa menyedot 6 detik lalu runtuh ke dalam
      const to = flat(aim(p), 12), c = col(6), black = { red: 0.02, green: 0, blue: 0.05, alpha: 1 };
      superIntro(p, flat(to, -12), c, 30);
      playLayered(p.dimension, ["mob.wither.spawn", "portal.trigger", "mob.warden.heartbeat"], to, 10, 0.3);
      for (const q of p.dimension.getPlayers({ location: to, maxDistance: 60 })) safe("dark", () => q.addEffect("darkness", 160, { amplifier: 0 }));
      for (let i = 0; i < 60; i++) later(i * 2, () => {
        big(p.dimension, "mineadd:hydra_meteor", to, black, { size: 6 + i * 0.15 });
        if (i % 2 === 0) big(p.dimension, "mineadd:hydra_gather", to, c, { size: 30 });
        if (i % 4 === 0) for (const e of foes(p, to, 34)) {
          const pull = normalize(sub(to, e.location));
          safe("pull", () => e.applyKnockback({ x: pull.x * 1.8, z: pull.z * 1.8 }, 0.3));
          hurt(p, e, 3, DC.magic);
        }
      });
      later(122, () => {
        cataclysm(p.dimension, flat(to, -12), 28, c, "void");
        later(4, () => cataclysm(p.dimension, flat(to, -12), 14, black, "void"));
        crater(p.dimension, flat(to, -12), 13, 8, "void");
        hurtAll(p, flat(to, -12), 30, 170, DC.magic);
      });
    },
  ],
];
export const SPELL_NAMES = [
  ["Bola Api", "Semburan Api", "Hujan Meteor", "Matahari Jatuh", "Kiamat Surya"],
  ["Tombak Es", "Duri Es", "Badai Salju", "Zaman Es", "Musim Dingin Abadi"],
  ["Sambaran", "Tombak Petir", "Rantai Petir", "Penghakiman Langit", "Murka Dewa Petir"],
  ["Bola Asam", "Semprotan Racun", "Kabut Racun", "Rawa Maut", "Wabah Hitam"],
  ["Lempar Batu", "Duri Bumi", "Gempa", "Hantaman Gunung", "Runtuhnya Gunung"],
  ["Peluru Air", "Pusaran Air", "Mata Air Penyembuh", "Tsunami", "Banjir Bandang"],
  ["Tombak Bayangan", "Rantai Bayangan", "Langkah Bayangan", "Lubang Hitam", "Gerhana Abadi"],
];

// ---------------------------------------------------------------- sihir legendaris

/**
 * Sihir Legendaris: gabungan 7 elemen, kerusakan 10.000 di tengah (tidak dikali tongkat).
 * Hanya Tongkat Legenda, butuh mana penuh, ditahan 5 detik, cooldown 10 menit,
 * dan perapalnya lemas 30 detik sesudahnya (harga sihir sebesar ini).
 */
export const LEGEND = { name: "Runtuhnya Tujuh Langit", cost: 100, cd: 20 * 600, hold: 100, damage: 10000 };
const LEGEND_PICK = 35;

export function legendSpell(p) {
  const to = aim(p), white = { red: 1, green: 1, blue: 0.95, alpha: 1 };
  p.onScreenDisplay.setTitle("§l§cLEGENDARIS", { fadeInDuration: 2, stayDuration: 50, fadeOutDuration: 15, subtitle: `§6${LEGEND.name}` });
  playLayered(p.dimension, ["mob.enderdragon.death", "mob.wither.spawn", "ambient.weather.thunder", "beacon.activate"], p.location, 16, 0.3);
  for (const q of p.dimension.getPlayers({ location: to, maxDistance: 120 })) safe("dark", () => q.addEffect("darkness", 120, { amplifier: 0 }));
  shake(p.dimension, to, 120, 1.5, 7);
  big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), white, { size: 44, life: 7 });
  // 7 lingkaran elemen di langit, melingkari titik sasaran
  const sky = HEADS.map((_, i) => {
    const a = (i / 7) * Math.PI * 2;
    return { x: to.x + Math.cos(a) * 40, y: to.y + 70, z: to.z + Math.sin(a) * 40 };
  });
  sky.forEach((q, i) => later(i * 4, () => {
    big(p.dimension, "mineadd:hydra_sigil", q, col(i), { size: 16, life: 5 });
    big(p.dimension, "mineadd:hydra_gather", q, col(i), { size: 18 });
    playLayered(p.dimension, ["beacon.power", "mob.warden.sonic_charge"], q, 10, 0.5 + i * 0.05);
  }));
  // tiap elemen menembakkan serangannya ke tengah
  sky.forEach((q, i) => later(36 + i * 6, () => {
    if (i === 2) giantBolt(p.dimension, q, to, col(i), 8, 16, 5, 0.8);
    else giantProjectile(p.dimension, q, to, 18, 0, 9, col(i), i === 4 ? "rock" : "fire", () => cataclysm(p.dimension, to, 16, col(i)));
  }));
  skyRain(p.dimension, to, 40, 6, white, "streak", 0.6);
  later(36, () => skyRain(p.dimension, to, 36, 4, col(0), "fire", 0.5));
  // bintang putih raksasa jatuh, lalu ledakan berlapis 40 blok
  later(84, () => giantProjectile(p.dimension, { x: to.x, y: to.y + 150, z: to.z }, to, 40, 0, 30, white, "fire", () => {
    cataclysm(p.dimension, to, 40, white);
    HEADS.forEach((_, i) => later(3 + i * 3, () => cataclysm(p.dimension, around(to, 18), 18, col(i))));
    later(25, () => cataclysm(p.dimension, to, 24, col(6)));
    crater(p.dimension, to, 14, 10, "void", 400);
    const kinds = ["scorch", "ice", "glass", "poison", "earth", "water", "void"];
    kinds.forEach((k, i) => later(6 + i * 3, () => {
      const a = (i / 7) * Math.PI * 2;
      scar(p.dimension, { x: to.x + Math.cos(a) * 18, y: to.y, z: to.z + Math.sin(a) * 18 }, 10, /** @type {any} */ (k), 0.7, 90);
    }));
    later(12, () => raise(p.dimension, to, 14, 14, "minecraft:obsidian", "ring", 20 * 20));
    power.set(p.id, 1); // 10.000 tetap, tidak dikali tongkat
    hurtAll(p, to, 40, LEGEND.damage, DC.override);
  }));
  later(10, () => {
    safe("cost1", () => p.addEffect("weakness", 600, { amplifier: 2 }));
    safe("cost2", () => p.addEffect("slowness", 600, { amplifier: 1 }));
    safe("cost3", () => p.addEffect("hunger", 600, { amplifier: 2 }));
  });
}

// ---------------------------------------------------------------- tongkat, pilihan, mana

function tierOf(item) {
  if (!item) return -1;
  return STAFFS.findIndex((s) => s.id === item.typeId);
}
function picked(p) {
  const v = /** @type {number} */ (p.getDynamicProperty(PICK) ?? 0);
  if (v === LEGEND_PICK) return { el: 6, rank: 5 }; // rank 5 = Legendaris
  return { el: Math.floor(v / 5) % 7, rank: v % 5 };
}
const nameOf = (el, rank) => (rank === 5 ? LEGEND.name : SPELL_NAMES[el][rank]);
const holdOf = (rank) => (rank === 5 ? LEGEND.hold : HOLD[rank]);
const classOf = (rank) => (rank === 5 ? "LEGENDA" : RANK_NAMES[rank].slice(6));

function castLegend(p, tier) {
  if (tier < 4) {
    p.onScreenDisplay.setActionBar(`§c${LEGEND.name} hanya bisa dengan Tongkat Legenda`);
    return;
  }
  const cds = cooldown.get(p.id) ?? new Array(36).fill(0);
  const now = system.currentTick;
  if ((cds[35] ?? 0) > now) {
    p.onScreenDisplay.setActionBar(`§7${LEGEND.name} siap dalam ${Math.ceil((cds[35] - now) / 20)} dtk`);
    return;
  }
  if (mana(p) < LEGEND.cost) {
    p.onScreenDisplay.setActionBar(`§9Butuh mana penuh (${Math.floor(mana(p))}/100)`);
    return;
  }
  setMana(p, 0);
  cds[35] = now + LEGEND.cd;
  cooldown.set(p.id, cds);
  power.set(p.id, 1);
  safe("legend", () => legendSpell(p));
}

function cast(p, tier, el, rank) {
  const st = STAFFS[tier];
  const name = SPELL_NAMES[el][rank];
  if (rank + 1 > st.rank) {
    p.onScreenDisplay.setActionBar(`§c${name} butuh ${STAFFS[rank].name} atau lebih tinggi`);
    return;
  }
  const idx = el * 5 + rank;
  const cds = cooldown.get(p.id) ?? new Array(36).fill(0);
  const now = system.currentTick;
  if (cds[idx] > now) {
    p.onScreenDisplay.setActionBar(`§7${name} siap dalam ${Math.ceil((cds[idx] - now) / 20)} dtk`);
    return;
  }
  const cost = Math.round(COST[rank] * st.cost);
  if (mana(p) < cost) {
    p.onScreenDisplay.setActionBar(`§9Mana kurang (${Math.floor(mana(p))}/${cost})`);
    playLayered(p.dimension, ["note.bass"], p.location, 1, 0.5);
    return;
  }
  setMana(p, mana(p) - cost);
  cds[idx] = now + Math.round(CD[rank] * st.cd);
  cooldown.set(p.id, cds);
  power.set(p.id, st.dmg);
  if (rank === 3) p.onScreenDisplay.setTitle(`§l${name}`, { fadeInDuration: 2, stayDuration: 20, fadeOutDuration: 8, subtitle: "§6Kelas S" });
  else if (rank === 4) p.onScreenDisplay.setSubtitle(`§l§e${name}`);
  else p.onScreenDisplay.setActionBar(`§d${name}`);
  // lingkaran sihir di ujung tongkat, makin besar untuk sihir tingkat tinggi
  big(p.dimension, "mineadd:hydra_sigil", hand(p), col(el), { size: 0.7 + rank * 0.5, life: 0.5 + rank * 0.15 });
  playLayered(p.dimension, rank >= 3 ? ["mob.evocation_illager.cast_spell", "mob.enderdragon.growl"] : ["mob.evocation_illager.cast_spell"], p.location, 3, rank >= 3 ? 0.5 : 1.2);
  safe("spell", () => SPELLS[el][rank](p));
}

const TAP = 6; // tick: lebih singkat dari ini = ketuk
// Penanda judul form: resource_pack/ui/server_form.json menampilkan form bertanda ini sebagai roda
// transparan (seperti roda emote). §p§w§r = roda 8 slot (elemen), §p§v§r = roda 6 slot (kelas).
const WHEEL8 = "§p§w§r";
const WHEEL6 = "§p§v§r";

// Roda = grid 3x3 di server_form.json; tombol ke-i jatuh di sel ke-i (kiri-atas ke kanan-bawah).
// Sel tengah (4) kosong untuk info mana. Urutan searah jarum jam mulai atas.
const CELLS8 = [1, 2, 5, 8, 7, 6, 3, 0]; // 7 elemen + Legendaris
const CELLS6 = [1, 2, 5, 8, 7, 3]; // C, B, A, S, SS, Kembali (Kembali di kiri)
/**
 * Isi 9 tombol sesuai sel; sel tanpa isi = tombol teks kosong (disembunyikan JSON UI).
 * @param {ActionFormData} form @param {[string, string?][]} items @param {number[]} cells
 * @returns {Record<number, number>} sel -> indeks item
 */
function layout(form, items, cells) {
  /** @type {Record<number, number>} */
  const map = {};
  items.forEach((_, i) => (map[cells[i]] = i));
  for (let c = 0; c < 9; c++) {
    const i = map[c];
    if (i === undefined) form.button("");
    else if (items[i][1]) form.button(items[i][0], items[i][1]);
    else form.button(items[i][0]);
  }
  return map;
}

/**
 * Tampilkan form; kalau pemain masih "sibuk" (baru melepas tongkat, layar lain terbuka) coba lagi
 * sampai ~3 dtk. Dulu error ditelan diam-diam, jadi layar bisa tidak muncul tanpa tanda apa pun.
 * @param {any} p @param {ActionFormData} form @param {(r: any) => void} done
 */
function showForm(p, form, done, tries = 0) {
  form.show(p).then((r) => {
    if (r.canceled) {
      if (String(r.cancelationReason) === "UserBusy" && tries < 15) {
        system.runTimeout(() => isAlive(p) && showForm(p, form, done, tries + 1), 4);
      } else if (String(r.cancelationReason) === "UserBusy") {
        p.onScreenDisplay.setActionBar("§cLayar sihir gagal dibuka (pemain sibuk). Coba ketuk lagi.");
      }
      return;
    }
    done(r);
  }).catch((e) => {
    console.warn(`[mineadd] layar sihir error: ${e}`);
    p.onScreenDisplay.setActionBar(`§cLayar sihir error: ${String(e).slice(0, 60)}`);
  });
}

/**
 * Roda sihir, 2 langkah: roda elemen (7 elemen + Legendaris), lalu roda kelas (C, B, A, S, SS + Kembali).
 * Ketuk kelas C/B/A = langsung rapal; S/SS/Legendaris = jadi sihir aktif, lalu tahan tongkat.
 * Tanpa resource pack (atau kalau JSON UI gagal) form ini tetap tampil sebagai daftar tombol biasa.
 */
export function openSpellUI(p, tier) {
  const st = STAFFS[tier];
  const cur = picked(p);
  const m = Math.floor(mana(p));
  const form = new ActionFormData()
    .title(`${WHEEL8}§l${st.name}`)
    .body(`§bMana ${m}\n§7Aktif:\n§e${nameOf(cur.el, cur.rank)}`);
  const legendOpen = tier >= 4;
  /** @type {[string, string?][]} */
  const items = KEYS.map((k, i) => [`${i === cur.el && cur.rank < 5 ? "§e" : ""}${EL_NAMES[i]}`, `textures/items/mineadd_el_${k}`]);
  items.push([legendOpen ? "§cLegendaris" : "§8Legendaris", legendOpen ? "textures/items/mineadd_sp_legend" : "textures/items/mineadd_lock"]);
  const cellOf = layout(form, items, CELLS8);
  showForm(p, form, (r) => {
    const sel = cellOf[r.selection ?? -1];
    if (sel === undefined) return;
    if (sel === 7) {
      if (!legendOpen) return p.onScreenDisplay.setActionBar("§cTerkunci: butuh Tongkat Legenda");
      p.setDynamicProperty(PICK, LEGEND_PICK);
      return p.onScreenDisplay.setActionBar(`§c§l${LEGEND.name} §r§7aktif: tahan tongkat 5 dtk lalu lepas`);
    }
    openClassWheel(p, tier, sel);
  });
}

function openClassWheel(p, tier, el) {
  const st = STAFFS[tier];
  const cur = picked(p);
  const cds = cooldown.get(p.id) ?? [];
  const now = system.currentTick;
  const form = new ActionFormData().title(`${WHEEL6}§l${EL_NAMES[el]}`).body(`§bMana ${Math.floor(mana(p))}\n§7pilih kelas`);
  /** @type {[string, string?][]} */
  const items = [];
  for (let rank = 0; rank < 5; rank++) {
    const open = rank + 1 <= st.rank;
    const cd = (cds[el * 5 + rank] ?? 0) > now;
    const color = !open ? "§8" : cur.el === el && cur.rank === rank ? "§e" : cd ? "§7" : "§f";
    items.push([`${color}${RANK_NAMES[rank].slice(6)}\n${SPELL_NAMES[el][rank]}`, open ? `textures/items/mineadd_sp_${KEYS[el]}_${rank}` : "textures/items/mineadd_lock"]);
  }
  items.push(["§7Kembali", `textures/items/mineadd_el_${KEYS[el]}`]);
  const cellOf = layout(form, items, CELLS6);
  showForm(p, form, (r) => {
    const sel = cellOf[r.selection ?? -1];
    if (sel === undefined) return;
    if (sel === 5) return openSpellUI(p, tier);
    const rank = sel;
    if (rank + 1 > st.rank) return p.onScreenDisplay.setActionBar(`§cTerkunci: butuh ${STAFFS[rank].name}`);
    p.setDynamicProperty(PICK, el * 5 + rank);
    if (rank >= 3) {
      p.onScreenDisplay.setActionBar(`§d${SPELL_NAMES[el][rank]} §7aktif: tahan tongkat ${HOLD[rank] / 20} dtk lalu lepas`);
      playLayered(p.dimension, ["chime.amethyst_block"], p.location, 1, 1.2);
      return;
    }
    cast(p, tier, el, rank);
  });
}

// ---------------------------------------------------------------- pilih sihir (tahan + geser)
//
// Tahan tongkat terus dari awal sampai merapal (seperti jurus God Hand):
//   geser atas/bawah = gulir daftar (1 langkah tiap STEP derajat), daftar tampil di tengah layar
//   geser kanan      = pilih (elemen -> kelas -> mulai mengumpulkan energi)
//   geser kiri       = kembali satu langkah
//   lepas            = rapal (kelas S/SS/Legendaris harus penuh dulu)
// Arah dibaca dari perubahan rotasi kamera selama menahan. Setelah dilepas kamera dikembalikan
// ke arah semula dan sihir dibidik ke arah itu.

// Dimatikan 2026-12-10: Zero merasa geser masih susah dan memilih layar sihir (openSpellUI).
const SWIPE = false;
const STEP = 14; // derajat geser atas/bawah per langkah daftar
const SIDE = 22; // derajat geser kanan/kiri untuk pilih/kembali
const START = 6; // derajat geser sebelum dianggap mulai memilih

const wrap = (d) => ((((d + 180) % 360) + 360) % 360) - 180;
function dirOf(rot) {
  const y = (rot.y * Math.PI) / 180, x = (rot.x * Math.PI) / 180;
  return { x: -Math.sin(y) * Math.cos(x), y: -Math.sin(x), z: Math.cos(y) * Math.cos(x) };
}

/** Daftar di tengah layar: pilihan sekarang besar, sebelum/sesudahnya kecil di bawahnya. */
function showList(p, labels, i, head) {
  const prev = i > 0 ? `§7▲ ${labels[i - 1]}` : "§8▲ -";
  const next = i < labels.length - 1 ? `§7▼ ${labels[i + 1]}` : "§8▼ -";
  p.onScreenDisplay.setTitle(`§l§e${labels[i]}`, { fadeInDuration: 0, stayDuration: 12, fadeOutDuration: 4, subtitle: `${prev}   §f${head}   ${next}` });
}

/** @type {Map<string, {x: number, y: number, z: number}>} arah bidik pengganti saat merapal dari pilihan geser */
const aimDir = new Map();

export function startPlayerMagic() {
  world.afterEvents.itemStartUse.subscribe(({ itemStack, source }) => {
    const tier = tierOf(itemStack);
    if (tier < 0 || source.typeId !== "minecraft:player") return;
    const p = /** @type {import("@minecraft/server").Player} */ (source);
    const r0 = p.getRotation();
    const cur = picked(p);
    const elN = tier >= 4 ? 8 : 7;
    const st = { tier, start: system.currentTick, timer: 0, base: { x: r0.x, y: r0.y }, anchor: { x: r0.x, y: r0.y },
      stage: 1, idx: cur.rank === 5 ? 7 : cur.el, from: cur.rank === 5 ? 7 : cur.el, moved: false,
      el: cur.el, rank: cur.rank, chargeFrom: -1, ready: false, shown: "" };
    holding.set(p.id, st);
    const elLabels = [...EL_NAMES, "§cLEGENDARIS"].slice(0, elN);
    const goto = (stage, r, idx) => {
      st.stage = stage;
      st.anchor = { x: r.x, y: r.y };
      st.idx = st.from = idx;
      st.ready = false;
      st.shown = "";
    };
    st.timer = system.runInterval(() => {
      if (!isAlive(p) || holding.get(p.id) !== st) return system.clearRun(st.timer ?? 0);
      const t = system.currentTick - st.start;
      const r = p.getRotation();
      const dyaw = wrap(r.y - st.anchor.y), dpitch = r.x - st.anchor.x;
      if (SWIPE && !st.moved && (Math.abs(dyaw) > START || Math.abs(dpitch) > START)) st.moved = true;
      if (st.moved) {
        const lock = [0, 1, 2, 3, 4].map((k) => k + 1 > STAFFS[tier].rank);
        if (st.stage < 3 && Math.abs(dyaw) < SIDE * 0.6) {
          // gulir: geser bawah = turun daftar
          const n = st.stage === 1 ? elN : 5;
          const i = Math.max(0, Math.min(n - 1, st.from + Math.round(dpitch / STEP)));
          if (i !== st.idx) {
            st.idx = i;
            playLayered(p.dimension, ["random.click"], p.location, 1, 1 + i * 0.08);
          }
        }
        if (dyaw > SIDE && st.stage < 3) {
          // geser kanan = pilih
          if (st.stage === 1) {
            if (st.idx === 7) {
              st.el = 6; st.rank = 5;
              goto(3, r, 0);
              st.chargeFrom = t;
            } else {
              st.el = st.idx;
              goto(2, r, Math.min(st.rank < 5 ? st.rank : 0, STAFFS[tier].rank - 1));
            }
          } else if (lock[st.idx]) {
            p.onScreenDisplay.setActionBar(`§cTerkunci: butuh ${STAFFS[st.idx].name}`);
            st.anchor = { x: r.x, y: r.y };
          } else {
            st.rank = st.idx;
            goto(3, r, 0);
            st.chargeFrom = t;
          }
          playLayered(p.dimension, ["chime.amethyst_block", "beacon.power"], p.location, 2, 1.2);
          if (st.stage === 3) p.setDynamicProperty(PICK, st.rank === 5 ? LEGEND_PICK : st.el * 5 + st.rank);
        } else if (dyaw < -SIDE && st.stage > 1) {
          // geser kiri = kembali
          if (st.stage === 3 && st.rank !== 5) goto(2, r, st.rank);
          else goto(1, r, st.rank === 5 ? 7 : st.el);
          playLayered(p.dimension, ["random.click"], p.location, 1, 0.6);
        }
        if (st.stage === 1) {
          const key = `1:${st.idx}`;
          if (key !== st.shown || t % 8 === 0) showList(p, elLabels, st.idx, "§7geser kanan = pilih");
          st.shown = key;
          p.onScreenDisplay.setActionBar("§7Pilih ELEMEN: geser atas/bawah, kanan = pilih");
          return;
        }
        if (st.stage === 2) {
          const labels = RANK_NAMES.map((n2, k) => `${lock[k] ? "§8" : ""}${n2.slice(6)} ${SPELL_NAMES[st.el][k]}${lock[k] ? " (terkunci)" : ""}`);
          const key = `2:${st.idx}`;
          if (key !== st.shown || t % 8 === 0) showList(p, labels, st.idx, `§7${EL_NAMES[st.el]}`);
          st.shown = key;
          p.onScreenDisplay.setActionBar("§7Pilih KELAS: geser atas/bawah, kanan = pilih, kiri = kembali");
          return;
        }
      }
      // mengumpulkan energi: sihir terpilih (tahap 3), atau sihir aktif kalau ditahan tanpa digeser
      const rank = st.rank, el = st.el;
      const from = st.stage === 3 ? st.chargeFrom : 0;
      const H = holdOf(rank), k = t - from;
      if (rank < 3 && st.stage !== 3) return;
      if (k < 2) return;
      const c = rank === 5 ? col(t % 7) : col(el);
      big(p.dimension, "mineadd:hydra_gather", hand(p), c, { size: k >= H ? 7 : 3 + k * 0.08 });
      if (rank === 5 && t % 12 === 0) big(p.dimension, "mineadd:hydra_sigil_ground", flat(p.location, 0.2), c, { size: 4 + k * 0.12, life: 0.8 });
      if (!st.ready) {
        const pct = Math.min(100, Math.round((k / Math.max(1, H)) * 100));
        if (st.stage === 3) p.onScreenDisplay.setTitle(`§l§d${nameOf(el, rank)}`, { fadeInDuration: 0, stayDuration: 12, fadeOutDuration: 4, subtitle: `§b${"|".repeat(Math.round(pct / 5))}§8${"|".repeat(20 - Math.round(pct / 5))} §f${pct}%` });
        p.onScreenDisplay.setActionBar(`§d${nameOf(el, rank)} §7mengumpulkan ${pct}%${st.stage === 3 ? "  (kiri = kembali)" : ""}`);
      }
      if (k >= H && !st.ready) {
        st.ready = true;
        p.onScreenDisplay.setTitle(`§l§6${nameOf(el, rank)}`, { fadeInDuration: 0, stayDuration: 30, fadeOutDuration: 6, subtitle: "§eSIAP, lepas untuk merapal" });
        if (rank >= 3) big(p.dimension, "mineadd:hydra_sigil_ground", flat(p.location, 0.2), c, { size: rank >= 4 ? 14 : 8, life: 3 });
        playLayered(p.dimension, ["beacon.activate", "mob.warden.sonic_charge"], p.location, 3, 0.8);
      }
    }, 2);
  });
  /** @param {{ itemStack?: any, source: any }} ev */
  const release = ({ itemStack, source }) => {
    if (source.typeId !== "minecraft:player") return;
    const st = holding.get(source.id);
    if (!st) return;
    holding.delete(source.id);
    safe("clear", () => system.clearRun(st.timer ?? 0));
    if (itemStack && tierOf(itemStack) !== st.tier) return;
    const t = system.currentTick - st.start;
    const p = /** @type {import("@minecraft/server").Player} */ (source);
    if (!st.moved) {
      // ketuk = buka layar sihir; tahan sebentar = rapal sihir aktif (S/SS/Legendaris harus penuh)
      if (t < TAP) {
        p.onScreenDisplay.setActionBar("§7membuka layar sihir...");
        return openSpellUI(p, st.tier);
      }
      const { el, rank } = picked(p);
      if (rank >= 3 && t < holdOf(rank)) {
        p.onScreenDisplay.setActionBar(`§7Tahan ${holdOf(rank) / 20} dtk untuk ${nameOf(el, rank)}, atau tahan + geser untuk memilih sihir`);
        return;
      }
      return rank === 5 ? castLegend(p, st.tier) : cast(p, st.tier, el, rank);
    }
    // dari pilihan geser: kembalikan kamera ke arah semula, bidik ke arah itu
    safe("cam back", () => p.teleport(p.location, { rotation: { x: st.base.x, y: st.base.y } }));
    if (st.stage < 3) {
      p.onScreenDisplay.setActionBar("§7Pilihan sihir dibatalkan");
      return;
    }
    if (!st.ready) {
      p.onScreenDisplay.setActionBar(`§7${nameOf(st.el, st.rank)} jadi sihir aktif (belum penuh, belum dirapal)`);
      return;
    }
    aimDir.set(p.id, dirOf(st.base));
    try {
      if (st.rank === 5) castLegend(p, st.tier);
      else cast(p, st.tier, st.el, st.rank);
    } finally {
      aimDir.delete(p.id);
    }
  };
  // cadangan kalau ketuk tongkat tidak terbaca: /scriptevent mineadd:sihir (butuh cheat)
  system.afterEvents.scriptEventReceive.subscribe(({ id, sourceEntity }) => {
    if (id !== "mineadd:sihir" || sourceEntity?.typeId !== "minecraft:player") return;
    const p = /** @type {import("@minecraft/server").Player} */ (sourceEntity);
    const held = safe("held", () => p.getComponent("minecraft:inventory")?.container?.getItem(p.selectedSlotIndex));
    openSpellUI(p, Math.max(0, held ? tierOf(held) : 0));
  });
  world.afterEvents.itemReleaseUse.subscribe(release);
  world.afterEvents.itemStopUse.subscribe(release);

  // mana terisi (dipercepat tongkat yang dipegang) + bar mana
  system.runInterval(() => {
    for (const p of world.getAllPlayers()) {
      const held = safe("held", () => p.getComponent("minecraft:inventory")?.container?.getItem(p.selectedSlotIndex));
      const tier = tierOf(held);
      const m = mana(p);
      if (m < 100) setMana(p, m + 2.5 * (tier >= 0 ? STAFFS[tier].regen : 1));
      if (tier < 0 || holding.has(p.id)) continue;
      const { el, rank } = picked(p);
      // cincin rune di ujung tongkat, warnanya = elemen sihir aktif (pelangi untuk Legendaris)
      big(p.dimension, "mineadd:hydra_sigil", hand(p), rank === 5 ? col(Math.floor(system.currentTick / 10) % 7) : col(el), { size: 0.35 + tier * 0.05, life: 0.55 });
      const bars = Math.round(mana(p) / 5);
      const lock = Math.min(rank, 4) + 1 > STAFFS[tier].rank ? " §c(terkunci)" : "";
      safe("bar", () => p.onScreenDisplay.setActionBar(`§d[${classOf(rank)}] ${nameOf(el, rank)}${lock} §b${"|".repeat(bars)}§8${"|".repeat(20 - bars)} §f${Math.floor(mana(p))}  §7ketuk=layar sihir, tahan=rapal`));
    }
  }, 10);
}
