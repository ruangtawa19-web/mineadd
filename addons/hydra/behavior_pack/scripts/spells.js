import { FXQ } from "./util.js";
import { big, cataclysm, geyserColumn, giantProjectile, skyRain, toxicCloud, within } from "./giant.js";
import { EntityDamageCause, system } from "@minecraft/server";
import { pillar, scar } from "./scar.js";
import { CHARGE_TICKS, HEADS, PARTICLES, SCALE, SFX, VANILLA as V } from "./config.js";
import {
  add,
  center,
  distance,
  dot,
  health,
  hpRatio,
  isAlive,
  normalize,
  playLayered,
  rand,
  safe,
  scale,
  sub,
  tinted,
  tintedLine,
  tintedRing,
  tintedDir,
  tintedScatter,
  shake,
  vanilla,
} from "./util.js";

/**
 * Setiap sihir punya 3 tahap:
 *   1. charge  : energi tersedot ke mulut + suara charge (CHARGE_TICKS[slot] tick). Pemain dapat tanda.
 *   2. release : serangan keluar (fungsi di SPELLS).
 *   3. impact  : efek di titik kena.
 * hydra.js memanggil canCast() dulu; kalau true -> charge() -> tunggu -> SPELLS[slot]().
 *
 * @typedef {import("@minecraft/server").Entity} Entity
 * @typedef {{
 *   hydra: any,
 *   head: Entity,
 *   slot: number,
 *   target: Entity | undefined,
 *   enemies: Entity[],
 *   power: number,
 * }} CastContext
 */

const P = PARTICLES;
/** Faktor area efek sihir di sekitar target: akar SCALE, sama dengan faktor ukuran partikel. */
const A = SCALE * 0.7; // area sihir sebanding badan (5x -> 3,5)

/** Benturan seram: asap hitam membubung + percikan roh warna elemen. */
function dread(dim, p, c) {
  tinted(dim, P.dread, p, { red: 0.1, green: 0.05, blue: 0.12, alpha: 1 });
  tinted(dim, P.soul, p, c);
  if (!FXQ.ultra) return;
  // ultra: percikan memanjang + asap hitam kedua yang tertinggal, supaya benturan terasa berat
  tinted(dim, P.streak, p, c);
  later(8, () => {
    tinted(dim, P.dread, { x: p.x, y: p.y + 0.6 * SCALE, z: p.z }, { red: 0.08, green: 0.04, blue: 0.1, alpha: 1 });
    tinted(dim, P.ember, p, c);
  });
}
const WHITE = { red: 1, green: 1, blue: 1, alpha: 1 };
const BLOOD = { red: 0.45, green: 0.02, blue: 0.05, alpha: 1 };

function hit(target, amount, source, cause = EntityDamageCause.entityAttack) {
  if (!isAlive(target)) return;
  safe("damage", () => target.applyDamage(amount, { cause, damagingEntity: source }));
}

/** Posisi mulut: sedikit di depan kepala, ke arah target kalau ada. */
export function mouth(head, target) {
  const l = head.location;
  const base = { x: l.x, y: l.y + 0.6 * SCALE, z: l.z };
  let dir;
  if (target && isAlive(target)) dir = normalize(sub(center(target), base));
  else {
    const v = head.getViewDirection();
    dir = normalize({ x: v.x, y: 0, z: v.z });
  }
  return add(base, scale(dir, 1.3 * SCALE));
}

function later(ticks, fn) {
  system.runTimeout(() => safe("spell delay", fn), ticks);
}

/** Ulangi fn tiap `every` tick sebanyak `times` kali. */
function repeat(times, every, fn, offset = 0) {
  for (let i = 0; i < times; i++) later(offset + i * every, () => fn(i));
}

const color = (slot) => HEADS[slot].color;
const flat = (p, dy = 0.1) => ({ x: p.x, y: p.y + dy, z: p.z });
const ground = (p) => flat(p, 0.06);
const darker = (c, k = 0.45) => ({ red: c.red * k, green: c.green * k, blue: c.blue * k, alpha: 1 });

/** Duri kristal melingkar di tanah. */
function spikeRing(dim, c, r, n, col) {
  for (let i = 0; i < n; i++) {
    const a = (i / n) * Math.PI * 2 + Math.random() * 0.4;
    tinted(dim, P.spike, { x: c.x + Math.cos(a) * r, y: c.y + 1.2 * A, z: c.z + Math.sin(a) * r }, col);
  }
}

// ---------------------------------------------------------------- tahap 1: charge

/** Apakah kepala ini punya alasan untuk merapal sekarang. Murah, tanpa efek. */
export function canCast(ctx) {
  const { slot, target, enemies, hydra, head } = ctx;
  switch (slot) {
    case 4:
      return enemies.some((e) => isAlive(e));
    case 5:
      return !!target || hydra.heads.some((h) => isAlive(h) && h !== head && hpRatio(h) < 0.6);
    case 6:
      return enemies.some((e) => isAlive(e) && distance(e.location, hydra.body.location) <= 14 * SCALE);
    default:
      return !!target;
  }
}

/** Efek charge di mulut. Mengembalikan lama charge (tick). */
export function charge(ctx) {
  const { head, slot, target, hydra } = ctx;
  const dim = head.dimension;
  const ticks = CHARGE_TICKS[slot];
  playLayered(dim, SFX.charge[slot], head.location, 2.2, slot === 6 ? 0.6 : 1);
  tinted(dim, P.runeTri, mouth(head, target), color(slot));
  if (slot === 6) tinted(dim, P.runeBig, ground(hydra.body.location), color(slot));
  if (slot === 4) tinted(dim, P.rune, ground(hydra.body.location), color(slot));
  repeat(Math.ceil(ticks / 2), 2, (i) => {
    if (!isAlive(head)) return;
    const m = mouth(head, target);
    tinted(dim, P.charge, m, color(slot));
    if (i % 2 === 0) tinted(dim, P.spark, m, color(slot));
    if (FXQ.ultra) {
      // ultra: tiga percikan berputar mengelilingi mulut, lingkaran sihir berdenyut tiap 6 tick
      const r = 0.9 * SCALE;
      for (let k = 0; k < 3; k++) {
        const a = i * 0.9 + (k * Math.PI * 2) / 3;
        tinted(dim, P.spark, { x: m.x + Math.cos(a) * r, y: m.y + Math.sin(a * 0.5) * r * 0.4, z: m.z + Math.sin(a) * r }, color(slot));
      }
      if (i % 3 === 0) tinted(dim, P.runeTri, m, color(slot));
    }
    switch (slot) {
      case 0:
        tinted(dim, P.flame, m, color(slot));
        if (i % 2) tinted(dim, P.smoke, add(m, { x: 0, y: 0.4, z: 0 }), color(slot));
        break;
      case 1:
        tinted(dim, P.frost, m, color(slot));
        break;
      case 2:
        tintedScatter(dim, P.bolt, m, 0.6, color(slot), 2);
        break;
      case 3:
        tinted(dim, P.bubble, m, color(slot));
        tinted(dim, P.drop, m, color(slot));
        break;
      case 4:
        tinted(dim, P.dust, flat(hydra.body.location, 0.2), color(slot));
        break;
      case 5:
        tinted(dim, P.bubble, m, color(slot));
        break;
      case 6:
        if (i % 2 === 0) tinted(dim, P.vortex, flat(hydra.body.location, 0.3), color(slot));
        break;
    }
  });
  return ticks;
}

// ---------------------------------------------------------------- tahap 2+3: sihir

/** 0 Ignis: semburan api berbentuk kerucut, 6 gelombang. */
function fireBreath(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const from = mouth(head, target);
  const dir0 = normalize(sub(center(target), from));
  const gy = target.location.y;
  /** Semburan menyapu kiri-kanan ±20 derajat selama 6 gelombang. */
  const swept = (wave) => {
    const a = ((wave - 2.5) / 2.5) * 0.35;
    const c = Math.cos(a), s = Math.sin(a);
    return normalize({ x: dir0.x * c - dir0.z * s, y: dir0.y, z: dir0.x * s + dir0.z * c });
  };
  const dir = dir0;
  playLayered(dim, SFX.fire, from, 2.5, 0.7);
  tinted(dim, P.flash, from, color(slot));
  const reach = Math.min(distance(from, center(target)) + 3 * A, 60);
  repeat(6, 2, (wave) => {
    const dir = swept(wave);
    for (let j = 0; j < 2; j++) tintedDir(dim, P.jet, from, color(slot), dir);
    for (let d = 0.8; d <= reach; d += 1.1 * A) {
      const spread = 0.2 + Math.min(d, 11 * A) * 0.16;
      const p = add(from, scale(dir, d));
      tinted(dim, P.flame, { x: p.x + rand(-spread, spread), y: p.y + rand(-spread, spread), z: p.z + rand(-spread, spread) }, color(slot));
      if (wave % 2 === 0 && Math.random() < 0.3) tinted(dim, P.ember, p, color(slot));
    }
    const end = add(from, scale(dir, reach));
    tinted(dim, P.smoke, end, color(slot));
    // tanah di ujung semburan meledak satu per satu sepanjang sapuan
    const gEnd = { x: end.x, y: gy, z: end.z };
    tinted(dim, P.burst, flat(gEnd, 0.5), color(slot));
    tinted(dim, P.dread, flat(gEnd, 0.5), color(slot));
    if (wave % 2 === 1) {
      vanilla(dim, V.lava, end);
      vanilla(dim, V.boom, flat(gEnd, 0.5));
      scar(dim, gEnd, 1.5 * A, "fire", 0.7);
    }
    if (wave === 5) {
      vanilla(dim, V.boom, end);
      shake(dim, end, 10 * A, 0.25, 0.4);
      dread(dim, end, color(slot));
      scar(dim, { x: end.x, y: gy, z: end.z }, 3 * A, "fire");
      tinted(dim, P.burst, end, color(slot));
      tinted(dim, P.streak, end, color(slot));
      tintedScatter(dim, P.ember, end, 1, color(slot), 3);
      tinted(dim, P.decal, ground({ x: end.x, y: gy, z: end.z }), darker(color(slot), 0.35));
    }
  });
  for (const e of enemies) {
    const to = sub(center(e), from);
    const d = Math.sqrt(dot(to, to));
    if (d > reach + 0.5) continue;
    if (dot(normalize(to), dir) < 0.82) continue; // di luar kerucut sapuan (±35°)
    hit(e, 6 * power, head, EntityDamageCause.fire);
    safe("fire", () => e.setOnFire(4, true));
  }
  return true;
}

/** 1 Glacies: tanda es di bawah target, 0.6 dtk kemudian duri es meledak. Bisa dihindari. */
function iceSpike(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const spot = { ...target.location };
  const from = mouth(head, target);
  tintedLine(dim, P.spark, from, flat(spot, 0.3), color(slot), 0.8);
  playLayered(dim, SFX.iceWarn, spot, 2, 0.6);
  tinted(dim, P.rune, ground(spot), color(slot));
  repeat(3, 4, (i) => {
    tinted(dim, P.ring, flat(spot), color(slot));
    tinted(dim, P.frost, flat(spot), color(slot));
    tintedRing(dim, P.spark, flat(spot), (2.2 - i * 0.4) * A, color(slot), 12);
  });
  later(12, () => {
    playLayered(dim, SFX.ice, spot, 2.5, 0.8);
    vanilla(dim, V.wind, flat(spot, 0.5));
    shake(dim, spot, 8 * A, 0.2, 0.3);
    scar(dim, spot, 2.6 * A, "ice", 0.7);
    for (let y = 0; y < 3.2 * A; y += 0.5 * A) tinted(dim, P.burst, { x: spot.x, y: spot.y + y, z: spot.z }, color(slot));
    for (let i = 0; i < 5; i++) {
      const a = (i / 5) * Math.PI * 2;
      const p = { x: spot.x + Math.cos(a) * 1.2 * A, y: spot.y + 0.3, z: spot.z + Math.sin(a) * 1.2 * A };
      for (let y = 0; y < 1.8 * A; y += 0.45 * A) tinted(dim, P.spark, { x: p.x, y: p.y + y, z: p.z }, color(slot));
    }
    tinted(dim, P.shard, flat(spot, 1), color(slot));
    tinted(dim, P.shard, flat(spot, 2), color(slot));
    tinted(dim, P.flash, flat(spot, 1), color(slot));
    tinted(dim, P.frost, flat(spot, 0.3), color(slot));
    tinted(dim, P.spike, flat(spot, 1.2 * A), color(slot));
    spikeRing(dim, spot, 1.3 * A, 6, color(slot));
    later(3, () => spikeRing(dim, spot, 2.2 * A, 8, color(slot)));
    // gelombang duri es merambat keluar
    for (let k = 0; k < 3; k++) {
      later(6 + k * 4, () => {
        spikeRing(dim, spot, (3.2 + k) * A, 10 + k * 3, color(slot));
        tintedRing(dim, P.frost, flat(spot, 0.3), (3.2 + k) * A, color(slot), 8);
        playLayered(dim, ["random.glass", "break.amethyst_cluster"], spot, 2, 0.7 + k * 0.1);
        for (const e of enemies) {
          if (!isAlive(e)) continue;
          const d = distance(e.location, spot);
          if (Math.abs(d - (3.2 + k) * A) > 0.8 * A) continue;
          hit(e, 2.5 * power, head, EntityDamageCause.freezing);
          safe("ice2", () => e.addEffect("slowness", 60, { amplifier: 1 }));
        }
      });
    }
    tinted(dim, P.decal, ground(spot), darker(color(slot), 0.6));
    tinted(dim, P.streak, flat(spot, 1), color(slot));
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > 2.5 * A) continue;
      hit(e, 5 * power, head, EntityDamageCause.freezing);
      safe("ice", () => {
        e.addEffect("slowness", 100, { amplifier: 2 });
        e.addEffect("mining_fatigue", 100, { amplifier: 1 });
      });
    }
  });
  return true;
}

/** Garis petir zig-zag dari a ke b. */
function boltPath(dim, a, b, c, segments = 8) {
  let prev = a;
  for (let i = 1; i <= segments; i++) {
    const t = i / segments;
    const jitter = i === segments ? 0 : 0.9;
    const p = {
      x: a.x + (b.x - a.x) * t + rand(-jitter, jitter),
      y: a.y + (b.y - a.y) * t,
      z: a.z + (b.z - a.z) * t + rand(-jitter, jitter),
    };
    tintedLine(dim, P.bolt, prev, p, c, 0.45);
    prev = p;
  }
}

/** 2 Fulgur: tandai titik, 1 detik kemudian petir jatuh. Pemain yang lincah bisa kabur. */
function lightning(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const spot = { ...target.location };
  playLayered(dim, SFX.thunderWarn, spot, 2, 1.6);
  tinted(dim, P.rune, ground(spot), color(slot));
  later(10, () => tinted(dim, P.rune, ground(spot), color(slot)));
  boltPath(dim, mouth(head, target), { x: head.location.x, y: head.location.y + 6, z: head.location.z }, color(slot), 4);
  repeat(4, 5, (i) => {
    tintedRing(dim, P.spark, flat(spot), (2.5 - i * 0.5) * A, color(slot), 12);
    tinted(dim, P.bolt, flat(spot, 0.2), color(slot));
  });
  skyRain(dim, spot, 4 * A, 2.2, { red: 0.7, green: 0.8, blue: 1, alpha: 1 }, "streak", 0.5);
  later(20, () => {
    const sky = { x: spot.x, y: spot.y + 16 * A, z: spot.z };
    boltPath(dim, sky, spot, color(slot));
    boltPath(dim, sky, spot, WHITE, 6);
    tinted(dim, P.flash, flat(spot, 1), color(slot));
    tinted(dim, P.burst, flat(spot, 0.5), color(slot));
    tinted(dim, P.shockwave, flat(spot, 0.2), color(slot));
    tinted(dim, P.ring, flat(spot), color(slot));
    tinted(dim, P.streak, flat(spot, 0.5), color(slot));
    tinted(dim, P.streak, flat(spot, 0.5), WHITE);
    tinted(dim, P.crack, ground(spot), darker(color(slot), 0.8));
    playLayered(dim, SFX.thunder, spot, 4, 1);
    vanilla(dim, V.boom, flat(spot, 0.5));
    vanilla(dim, V.crit, flat(spot, 1));
    shake(dim, spot, 14 * A, 0.45, 0.5);
    dread(dim, flat(spot, 0.5), color(slot));
    scar(dim, spot, 2.6 * A, "thunder", 0.6);
    later(3, () => tintedScatter(dim, P.bolt, flat(spot, 0.6), 1.5, color(slot), 6));
    // badai: petir susulan di sekitar titik utama
    for (let k = 0; k < 5; k++) {
      later(5 + k * 4, () => {
        const a = Math.random() * Math.PI * 2;
        const r = (1.5 + Math.random() * 2.5) * A;
        const p = { x: spot.x + Math.cos(a) * r, y: spot.y, z: spot.z + Math.sin(a) * r };
        boltPath(dim, { x: p.x, y: p.y + 14 * A, z: p.z }, p, k % 2 ? WHITE : color(slot), 6);
        tinted(dim, P.flash, flat(p, 1), color(slot));
        tinted(dim, P.crack, ground(p), darker(color(slot), 0.8));
        vanilla(dim, V.boom, flat(p, 0.5));
        playLayered(dim, ["ambient.weather.lightning.impact"], p, 3, 0.9 + Math.random() * 0.3);
        shake(dim, p, 8 * A, 0.3, 0.3);
        for (const e of enemies) {
          if (!isAlive(e) || distance(e.location, p) > 1.3 * A) continue;
          hit(e, 4 * power, head, EntityDamageCause.lightning);
        }
      });
    }
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > 2.8 * A) continue;
      hit(e, 9 * power, head, EntityDamageCause.lightning);
    }
  });
  return true;
}

/** 3 Venenum: bola racun dilempar melengkung, lalu jadi awan beracun 3 detik. */
function poisonCloud(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const from = mouth(head, target);
  const spot = { ...target.location };
  playLayered(dim, SFX.poison, from, 2, 0.6);
  giantProjectile(dim, from, spot, 10, 3, 0.5 * SCALE, color(slot), "fire", () => cataclysm(dim, spot, 2 * A, color(slot)));
  later(8, () => skyRain(dim, spot, 3.5 * A, 2.4, color(slot), "streak", 0.8));
  // hujan racun: gumpalan tambahan jatuh di sekitar sasaran
  for (let k = 0; k < 4; k++) {
    later(12 + k * 4, () => {
      const p = { x: spot.x + rand(-3, 3) * A, y: spot.y, z: spot.z + rand(-3, 3) * A };
      for (let y = 8; y >= 0; y -= 2) tinted(dim, P.drop, flat(p, y * A * 0.4), color(slot));
      tinted(dim, P.burst, flat(p, 0.4), color(slot));
      tinted(dim, P.decal, ground(p), darker(color(slot), 0.5));
      tinted(dim, P.mist, flat(p, 0.6), color(slot));
      playLayered(dim, ["mob.slime.big", "random.fizz"], p, 1.5, 0.6);
      scar(dim, p, 1.2 * A, "poison", 0.6);
      for (const e of enemies) {
        if (!isAlive(e) || distance(e.location, p) > 1.4 * A) continue;
        hit(e, 2 * power, head, EntityDamageCause.magic);
        safe("poison2", () => e.addEffect("poison", 60, { amplifier: 0 }));
      }
    });
  }
  later(10, () => {
    playLayered(dim, SFX.poisonLand, spot, 2, 0.7);
    scar(dim, spot, 2.6 * A, "poison", 0.6);
    tinted(dim, P.flash, flat(spot, 0.5), color(slot));
    tinted(dim, P.ring, flat(spot), color(slot));
    tinted(dim, P.drop, flat(spot, 0.4), color(slot));
    tinted(dim, P.drop, flat(spot, 0.4), color(slot));
    tinted(dim, P.streak, flat(spot, 0.4), color(slot));
    tinted(dim, P.decal, ground(spot), darker(color(slot), 0.5));
  });
  repeat(3, 20, (pulse) => {
    later(10, () => {
      for (let i = 0; i < 7; i++) tinted(dim, P.mist, { x: spot.x + rand(-2.5, 2.5) * A, y: spot.y + rand(0, 1.2) * A, z: spot.z + rand(-2.5, 2.5) * A }, color(slot));
      tintedScatter(dim, P.bubble, flat(spot, 0.4), 2 * A, color(slot), 3);
      if (pulse > 0) tinted(dim, P.decal, ground({ x: spot.x + rand(-1, 1), y: spot.y, z: spot.z + rand(-1, 1) }), darker(color(slot), 0.5));
      if (pulse > 0) playLayered(dim, ["bubble.pop"], spot, 1, 0.6);
      for (const e of enemies) {
        if (!isAlive(e) || distance(e.location, spot) > 3.2 * A) continue;
        hit(e, 2 * power, head, EntityDamageCause.magic);
        safe("poison", () => {
          e.addEffect("poison", 80, { amplifier: 1 });
          e.addEffect("nausea", 120, { amplifier: 0 });
        });
      }
    });
  });
  return true;
}

/** 4 Terra: kalau ada yang terlalu dekat tubuh -> hantaman tanah. Kalau tidak -> lempar batu ke yang terjauh. */
function earth(ctx) {
  const { hydra, head, enemies, power, slot } = ctx;
  const dim = head.dimension;
  const body = hydra.body;
  const near = enemies.filter((e) => isAlive(e) && distance(e.location, body.location) < 7 * SCALE);
  if (near.length > 0) {
    const c = body.location;
    playLayered(dim, SFX.slam, c, 3, 0.6);
    vanilla(dim, V.roar, flat(c, 0.5));
    vanilla(dim, V.boom, flat(c, 0.5));
    shake(dim, c, 10 * SCALE, 0.6, 0.7);
    dread(dim, flat(c, 0.5), color(slot));
    scar(dim, c, 4 * A, "earth", 0.5);
    tinted(dim, P.shockwave, flat(c, 0.2), color(slot));
    tinted(dim, P.ring, flat(c, 0.15), color(slot));
    tinted(dim, P.crack, ground(c), darker(color(slot), 0.7));
    tinted(dim, P.runeBig, ground(c), darker(color(slot), 0.8));
    later(2, () => spikeRing(dim, c, 4.5 * SCALE, 7 + 2 * SCALE, color(slot)));
    later(5, () => spikeRing(dim, c, 6.5 * SCALE, 9 + 3 * SCALE, color(slot)));
    for (let r = SCALE; r <= 7 * SCALE; r += 1.5 * SCALE) {
      later(r, () => {
        tintedRing(dim, P.dust, flat(c, 0.2), r, color(slot), Math.round(4 + r));
        tintedRing(dim, P.rock, flat(c, 0.3), r, color(slot), Math.round(3 + r * 0.8));
      });
    }
    for (const e of near) {
      hit(e, 7 * power, head, EntityDamageCause.entityAttack);
      const away = normalize(sub(e.location, c));
      safe("knockback", () => e.applyKnockback({ x: away.x * 2.2, z: away.z * 2.2 }, 0.7));
    }
    return true;
  }
  let far;
  for (const e of enemies) if (isAlive(e) && (!far || distance(e.location, head.location) > distance(far.location, head.location))) far = e;
  if (!far) return false;
  const from = mouth(head, far);
  const to = center(far);
  playLayered(dim, SFX.rockThrow, from, 2, 0.7);
  tinted(dim, P.rock, from, color(slot));
  const lift = Math.min(4, distance(from, to) * 0.2);
  repeat(7, 1, (i) => {
    const t = (i + 1) / 7;
    const p = add(from, scale(sub(to, from), t));
    const q = { x: p.x, y: p.y + Math.sin(t * Math.PI) * lift, z: p.z };
    tinted(dim, P.burst, q, color(slot));
    tinted(dim, P.dust, q, color(slot));
  });
  later(6, () => {
    playLayered(dim, SFX.rockHit, to, 2, 0.8);
    vanilla(dim, V.boom, to);
    shake(dim, to, 8 * A, 0.3, 0.4);
    scar(dim, to, 1.6 * A, "earth", 0.7);
    tinted(dim, P.streak, to, color(slot));
    tinted(dim, P.crack, ground({ x: to.x, y: to.y - 0.9, z: to.z }), darker(color(slot), 0.7));
    tinted(dim, P.rock, to, color(slot));
    tinted(dim, P.rock, to, color(slot));
    tinted(dim, P.dust, { x: to.x, y: to.y - 0.7, z: to.z }, color(slot));
    if (!isAlive(far)) return;
    hit(far, 6 * power, head, EntityDamageCause.projectile);
    const away = normalize(sub(far.location, head.location));
    safe("knockback", () => far.applyKnockback({ x: away.x * 1.2, z: away.z * 1.2 }, 0.3));
  });
  return true;
}

/** 5 Aqua: sembuhkan kepala lain yang terluka. Kalau semua sehat, semprotan air. */
function water(ctx) {
  const { hydra, head, target, enemies, power, slot } = ctx;
  const dim = head.dimension;
  /** @type {Entity | undefined} */
  let weakest;
  for (const h of hydra.heads) {
    if (!isAlive(h) || h === head) continue;
    if (!weakest || hpRatio(h) < hpRatio(weakest)) weakest = h;
  }
  if (weakest && hpRatio(weakest) < 0.6) {
    const hc = health(weakest);
    if (hc) safe("heal", () => hc.setCurrentValue(Math.min(hc.effectiveMax, hc.currentValue + 30 * power)));
    const wc = center(weakest);
    tintedLine(dim, P.spark, mouth(head, weakest), wc, color(slot), 0.4);
    playLayered(dim, SFX.heal, weakest.location, 2, 1.2);
    // spiral naik di sekitar kepala yang disembuhkan
    repeat(10, 1, (i) => {
      const a = i * 0.9;
      tinted(dim, P.spark, { x: wc.x + Math.cos(a) * 1.1, y: wc.y - 1 + i * 0.25, z: wc.z + Math.sin(a) * 1.1 }, color(slot));
      tinted(dim, P.bubble, { x: wc.x - Math.cos(a) * 1.1, y: wc.y - 1 + i * 0.25, z: wc.z - Math.sin(a) * 1.1 }, color(slot));
    });
    tinted(dim, P.ring, wc, color(slot));
    tinted(dim, P.runeTri, wc, color(slot));
    later(10, () => {
      tinted(dim, P.burst, wc, WHITE);
      tinted(dim, P.streak, wc, color(slot));
    });
    return true;
  }
  if (!target || !isAlive(target)) return false;
  const from = mouth(head, target);
  const to = center(target);
  playLayered(dim, SFX.water, from, 2, 0.8);
  const wdir = normalize(sub(to, from));
  repeat(4, 2, () => {
    tintedDir(dim, P.jet, from, color(slot), wdir);
    tintedLine(dim, P.drop, from, to, color(slot), 0.9);
    tintedLine(dim, P.mist, from, to, color(slot), 1.6);
  });
  later(4, () => {
    tinted(dim, P.drop, to, color(slot));
    tinted(dim, P.drop, to, color(slot));
    tinted(dim, P.ring, to, color(slot));
    tinted(dim, P.bubble, to, color(slot));
    tinted(dim, P.streak, to, color(slot));
    tinted(dim, P.decal, ground({ x: to.x, y: to.y - 0.9, z: to.z }), darker(color(slot), 0.6));
  });
  hit(target, 4 * power, head, EntityDamageCause.drowning);
  const away = normalize(sub(target.location, head.location));
  safe("knockback", () => target.applyKnockback({ x: away.x * 1.6, z: away.z * 1.6 }, 0.4));
  safe("extinguish", () => target.extinguishFire(false));
  // gelombang pasang: dinding air bergerak dari bawah kepala ke arah sasaran dan melewatinya
  const flatDir = normalize({ x: wdir.x, y: 0, z: wdir.z });
  const side = { x: -flatDir.z, y: 0, z: flatDir.x };
  const startP = { x: head.location.x, y: target.location.y, z: head.location.z };
  const len = Math.min(distance(startP, target.location) + 3 * A, 50);
  const swept = new Set();
  playLayered(dim, ["random.splash", "bucket.empty_water", "mob.elderguardian.hit"], target.location, 3, 0.5);
  for (let k = 0; k <= 8; k++) {
    later(4 + k * 2, () => {
      const front = add(startP, scale(flatDir, (k / 8) * len));
      for (let w = -2; w <= 2; w++) {
        const p = add(front, scale(side, w * 1.1 * A));
        tintedDir(dim, P.jet, flat(p, 0.3), color(slot), { x: flatDir.x * 0.4, y: 1, z: flatDir.z * 0.4 });
        tinted(dim, P.drop, flat(p, 1.2 * A), color(slot));
        big(dim, "mineadd:hydra_trail", flat(p, 0.8 * SCALE), color(slot), { size: 0.7 * SCALE }); // badan ombak
        if (k % 2 === 0) tinted(dim, P.bubble, flat(p, 0.5), color(slot));
      }
      if (k % 3 === 0) vanilla(dim, V.wind, flat(front, 0.5));
      if (k === 8) scar(dim, front, 2 * A, "water", 0.5);
      for (const e of enemies) {
        if (!isAlive(e) || swept.has(e.id)) continue;
        const rel = sub(e.location, front);
        if (Math.abs(rel.x * flatDir.x + rel.z * flatDir.z) > 1.2 * A) continue;
        if (Math.abs(rel.x * side.x + rel.z * side.z) > 2.8 * A) continue;
        swept.add(e.id);
        hit(e, 3 * power, head, EntityDamageCause.drowning);
        safe("wave kb", () => e.applyKnockback({ x: flatDir.x * 2.4, z: flatDir.z * 2.4 }, 0.6));
      }
    });
  }
  return true;
}

/** 6 Umbra: denyut kegelapan ke semua musuh di sekitar tubuh. */
function voidPulse(ctx) {
  const { hydra, head, enemies, power, slot } = ctx;
  const dim = head.dimension;
  const c = hydra.body.location;
  let any = false;
  for (const e of enemies) {
    if (!isAlive(e) || distance(e.location, c) > 14 * SCALE) continue;
    any = true;
    hit(e, 5 * power, head, EntityDamageCause.magic);
    safe("void", () => {
      e.addEffect("darkness", 120, { amplifier: 0 });
      e.addEffect("wither", 60, { amplifier: 0 });
    });
    tintedLine(dim, P.spark, mouth(head, e), center(e), color(slot), 1.2);
  }
  playLayered(dim, SFX.void, c, 3, 0.7);
  vanilla(dim, V.sonic, flat(c, 1));
  shake(dim, c, 14 * SCALE, 0.35, 0.6);
  dread(dim, flat(c, 0.5), color(slot));
  scar(dim, c, 10, "void", 0.35);
  tinted(dim, P.flash, flat(c, 3 * SCALE), color(slot));
  tinted(dim, P.shockwave, flat(c, 0.6), color(slot));
  tinted(dim, P.streak, flat(c, 3 * SCALE), color(slot));
  tinted(dim, P.crack, ground(c), color(slot));
  later(3, () => tinted(dim, P.shockwave, flat(c, 1.6), color(slot)));
  for (let r = 2; r <= 14 * SCALE; r += 4) later(r / 2, () => tintedRing(dim, P.spark, flat(c, 0.6), r, color(slot), 8 + r));
  return any;
}

export const SPELLS = [fireBreath, iceSpike, lightning, poisonCloud, earth, water, voidPulse];

// ---------------------------------------------------------------- ultimate

/** Ultimate Kepala Abadi: 1.5 dtk menghisap energi, lalu semua kepala meraung serentak. */
export function sevenfoldRoar(hydra, enemies) {
  const body = hydra.body;
  const dim = body.dimension;
  const c = { ...body.location };
  playLayered(dim, SFX.ultimateCharge, c, 4, 0.6);
  tinted(dim, P.runeBig, ground(c), HEADS[6].color);
  later(15, () => tinted(dim, P.runeBig, ground(c), HEADS[6].color));
  hydra.heads.forEach((h, s) => {
    if (isAlive(h)) tinted(dim, P.runeTri, { x: h.location.x, y: h.location.y + 0.6 * SCALE, z: h.location.z }, HEADS[s].color);
  });
  // charge: pusaran ungu + tiap kepala menyedot warnanya sendiri
  repeat(6, 5, (i) => {
    tinted(dim, P.vortex, flat(c, (0.4 + i * 0.5) * SCALE), HEADS[6].color);
    hydra.heads.forEach((h, s) => {
      if (isAlive(h)) tinted(dim, P.charge, { x: h.location.x, y: h.location.y + 0.6 * SCALE, z: h.location.z }, HEADS[s].color);
    });
  });
  later(30, () => {
    playLayered(dim, SFX.ultimate, c, 5, 0.6);
    vanilla(dim, V.sonic, flat(c, 1));
    vanilla(dim, V.roar, flat(c, 1));
    for (let i = 0; i < 4; i++) later(i * 4, () => vanilla(dim, V.boom, flat(c, 2 + i * 2)));
    shake(dim, c, 20 * SCALE, 0.9, 1.5);
    for (let i = 0; i < 6; i++) dread(dim, flat({ x: c.x + Math.cos(i) * 4 * A, y: c.y, z: c.z + Math.sin(i) * 4 * A }, 0.5), HEADS[i].color);
    scar(dim, c, 12, "void", 0.6);
    tinted(dim, P.flash, flat(c, 6 * SCALE), HEADS[6].color);
    tinted(dim, P.flash, flat(c, 6 * SCALE), WHITE);
    tinted(dim, P.crack, ground(c), HEADS[6].color);
    for (let i = 0; i < 3; i++) tinted(dim, P.streak, flat(c, (4 + i * 2) * SCALE), HEADS[i * 3].color);
    spikeRing(dim, c, 8 * SCALE, 12 + 4 * SCALE, HEADS[6].color);
    for (let i = 0; i < 3; i++) later(i * 3, () => tinted(dim, P.shockwave, flat(c, 0.3 + i), HEADS[6].color));
    for (let i = 0; i < 7; i++) later(i * 2, () => tintedRing(dim, P.burst, flat(c, 6 * SCALE), (3 + i * 2) * SCALE, HEADS[i].color, 14));
    hydra.heads.forEach((h, s) => {
      if (!isAlive(h)) return;
      const m = { x: h.location.x, y: h.location.y + 0.6 * SCALE, z: h.location.z };
      tinted(dim, P.burst, m, HEADS[s].color);
      tinted(dim, P.ring, m, HEADS[s].color);
    });
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, c) > 30 * SCALE) continue;
      safe("ult fx", () => {
        e.addEffect("darkness", 80, { amplifier: 0 });
        e.addEffect("slowness", 40, { amplifier: 1 });
      });
      try {
        e.runCommand("camerashake add @s 1.2 2 rotational");
      } catch {
        // bukan pemain
      }
    }
  });
}

// ---------------------------------------------------------------- efek peristiwa tubuh

export const FX = {
  /** Panah/sihir memantul dari sisik kristal. */
  deflect(head) {
    const dim = head.dimension;
    const p = { x: head.location.x, y: head.location.y + 0.6 * SCALE, z: head.location.z };
    tinted(dim, P.shard, p, { red: 0.7, green: 0.4, blue: 1, alpha: 1 });
    tinted(dim, P.spark, p, WHITE);
    playLayered(dim, ["hit.amethyst_block", "random.glass"], p, 1.5, 1.2);
  },
  /** Kepala putus: darah gelap + serpihan kristal warna kepala. */
  sever(dim, where, slot) {
    const c = color(slot);
    tinted(dim, P.flash, where, BLOOD);
    tinted(dim, P.burst, where, BLOOD);
    tinted(dim, P.streak, where, BLOOD);
    for (let i = 0; i < 3; i++) tinted(dim, P.drop, where, BLOOD);
    tinted(dim, P.shard, where, c);
    tinted(dim, P.shard, where, c);
    tinted(dim, P.ring, where, c);
    repeat(4, 5, () => tinted(dim, P.drop, where, BLOOD));
  },
  /** Leher hampir tumbuh lagi (dipanggil berkali-kali). */
  regrowWarn(dim, where, slot, left) {
    tinted(dim, P.charge, where, color(slot));
    if (left % 20 < 5) {
      tinted(dim, P.ring, where, color(slot));
      playLayered(dim, SFX.regrowWarn, where, 1.5, 1);
    }
  },
  regrow(dim, stump, where, slot) {
    const c = color(slot);
    tintedLine(dim, P.spark, stump, where, c, 0.5);
    tinted(dim, P.flash, where, c);
    tinted(dim, P.burst, where, c);
    tinted(dim, P.burst, where, WHITE);
    tinted(dim, P.shard, where, c);
    tinted(dim, P.ring, where, c);
    tintedScatter(dim, P.spark, where, 1.2, c, 8);
  },
  burn(dim, where) {
    tinted(dim, P.flash, where, HEADS[0].color);
    repeat(6, 4, (i) => {
      tinted(dim, P.flame, where, WHITE);
      tinted(dim, P.ember, where, WHITE);
      if (i % 2 === 0) tinted(dim, P.smoke, add(where, { x: 0, y: 0.5, z: 0 }), WHITE);
    });
  },
  coreExposed(dim, where) {
    tinted(dim, P.flash, where, HEADS[6].color);
    tinted(dim, P.shard, where, HEADS[6].color);
    tinted(dim, P.shard, where, WHITE);
    tinted(dim, P.ring, where, HEADS[6].color);
    tinted(dim, P.shockwave, where, HEADS[6].color);
  },
  death(dim, loc) {
    tinted(dim, P.flash, flat(loc, 5 * SCALE), WHITE);
    tinted(dim, P.shockwave, flat(loc, 0.3), HEADS[6].color);
    tinted(dim, P.runeBig, ground(loc), HEADS[6].color);
    tinted(dim, P.crack, ground(loc), HEADS[6].color);
    for (let i = 0; i < 7; i++) {
      later(i * 3, () => {
        const p = { x: loc.x + rand(-2, 2) * SCALE, y: loc.y + (3 + rand(0, 6)) * SCALE, z: loc.z + rand(-2, 2) * SCALE };
        tinted(dim, P.burst, p, HEADS[i].color);
        tinted(dim, P.shard, p, HEADS[i].color);
        tinted(dim, P.ring, p, HEADS[i].color);
      });
    }
    later(24, () => {
      for (let i = 0; i < 6; i++) tinted(dim, P.smoke, { x: loc.x + rand(-3, 3) * SCALE, y: loc.y + rand(0, 4) * SCALE, z: loc.z + rand(-3, 3) * SCALE }, WHITE);
      tinted(dim, P.dust, flat(loc, 0.2), WHITE);
    });
  },
};

// ---------------------------------------------------------------- skill kedua tiap kepala
// Dipilih bergantian dengan sihir utama (lihat hydra.js). Semua punya tanda peringatan dulu.

const RED = { red: 1, green: 0.25, blue: 0.08, alpha: 1 };

/** Titik acak di sekitar p (bidang datar). */
const around = (p, r) => {
  const a = Math.random() * Math.PI * 2;
  const d = Math.sqrt(Math.random()) * r;
  return { x: p.x + Math.cos(a) * d, y: p.y, z: p.z + Math.sin(a) * d };
};

/** 0 Ignis: Hujan Meteor. */
function meteorRain(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const base = { ...target.location };
  const c = color(slot);
  playLayered(dim, ["mob.blaze.shoot", "mob.ghast.charge", "mob.enderdragon.growl"], head.location, 6, 0.5);
  // langit terbakar: awan + hujan api di seluruh area selama meteor berjatuhan
  skyRain(dim, base, 6 * A, 4.5, c, "fire", 0.5);
  // 5 meteor sedang (lebar ~5 blok) dulu
  const spots = Array.from({ length: 5 }, () => around(base, 5 * A));
  spots.forEach((p, k) => {
    later(k * 6, () => {
      tinted(dim, P.runeBig, ground(p), RED);
      tintedRing(dim, P.spark, flat(p, 0.3), 2.5 * A, RED, 14);
    });
    const sky = { x: p.x + rand(-6, 6) * A, y: p.y + 22 * A, z: p.z + rand(-6, 6) * A };
    later(6 + k * 6, () =>
      giantProjectile(dim, sky, p, 20, 0, 0.9 * SCALE, c, "fire", () => {
        cataclysm(dim, p, 3.5 * A, c, "fire");
        for (const e of within(enemies, p, 2.5 * A)) {
          hit(e, 7 * power, head, EntityDamageCause.fire);
          safe("meteor fire", () => e.setOnFire(4, true));
        }
      })
    );
  });
  // lalu SATU meteor raksasa selebar badan Hydra; tanda bahaya raksasa 3 detik sebelumnya
  // jangkauan visual 35 blok; damage penuh hanya di tengah, makin ke tepi makin kecil (pemain sempat menjauh)
  const R = 10 * A;
  later(20, () => {
    tinted(dim, P.runeBig, ground(base), RED);
    tintedRing(dim, P.flame, flat(base, 0.4), R, RED, 24);
    for (const e of enemies) if (e.typeId === "minecraft:player") safe("warn", () => /** @type {any} */ (e).onScreenDisplay.setTitle("§4§l! METEOR !", { subtitle: "§cLari keluar lingkaran merah", fadeInDuration: 2, stayDuration: 30, fadeOutDuration: 6 }));
  });
  later(40, () => tintedRing(dim, P.flame, flat(base, 0.4), R, RED, 24));
  const sky = { x: base.x + 14 * A, y: base.y + 45 * A, z: base.z - 8 * A };
  later(38, () => {
    playLayered(dim, ["mob.enderdragon.growl", "mob.wither.spawn"], base, 10, 0.35);
    giantProjectile(dim, sky, base, 40, 0, 3.2 * SCALE, c, "fire", () => {
      cataclysm(dim, base, R, c, "fire");
      later(6, () => cataclysm(dim, base, R * 0.6, RED));
      for (const e of within(enemies, base, R)) {
        const k = 1 - distance(e.location, base) / R;
        hit(e, (4 + 22 * k * k) * power, head, EntityDamageCause.fire);
        safe("meteor fire", () => e.setOnFire(6, true));
        const away = normalize(sub(e.location, base));
        safe("kb", () => e.applyKnockback({ x: away.x * 3.5, z: away.z * 3.5 }, 1.1));
      }
    });
  });
  return true;
}

/** 1 Glacies: Penjara Es. Lingkaran es mengecil; yang masih di dalam membeku 2 detik. */
function icePrison(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const spot = { ...target.location };
  const R0 = 3.2 * A;
  playLayered(dim, ["chime.amethyst_block", "mob.elderguardian.curse"], spot, 3, 0.5);
  tinted(dim, P.runeBig, ground(spot), color(slot));
  repeat(7, 5, (i) => {
    const r = R0 * (1 - i / 7) + 1.2 * A * (i / 7);
    tintedRing(dim, P.frost, flat(spot, 0.3), r, color(slot), 10);
    tintedRing(dim, P.spark, flat(spot, 0.5), r, WHITE, 10);
  });
  later(35, () => {
    playLayered(dim, ["random.glass", "break.amethyst_cluster", "mob.wither.break_block"], spot, 4, 0.5);
    spikeRing(dim, spot, 1.2 * A, 10, color(slot));
    tinted(dim, P.flash, flat(spot, 1), WHITE);
    tinted(dim, P.shard, flat(spot, 1), color(slot));
    scar(dim, spot, 1.6 * A, "ice", 0.9);
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > 1.4 * A) continue;
      hit(e, 3 * power, head, EntityDamageCause.freezing);
      safe("freeze", () => {
        e.addEffect("slowness", 40, { amplifier: 10, showParticles: false });
        e.addEffect("mining_fatigue", 40, { amplifier: 3 });
        e.addEffect("weakness", 40, { amplifier: 1 });
      });
      repeat(4, 10, () => tinted(dim, P.frost, center(e), color(slot)));
    }
  });
  return true;
}

/** 2 Fulgur: Rantai Petir, melompat ke musuh terdekat sampai 5 kali. */
function chainLightning(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const hitIds = new Set();
  let prev = mouth(head, target);
  let cur = target;
  playLayered(dim, ["beacon.activate", "item.trident.thunder"], head.location, 3, 1.4);
  for (let k = 0; k < 6 && cur; k++) {
    const from = prev;
    const e = cur;
    later(k * 3, () => {
      if (!isAlive(e)) return;
      const to = center(e);
      boltPath(dim, from, to, k % 2 ? WHITE : color(slot), 5);
      tinted(dim, P.flash, to, color(slot));
      tinted(dim, P.burst, to, color(slot));
      vanilla(dim, V.crit, to);
      playLayered(dim, ["ambient.weather.lightning.impact"], to, 2, 1.2 + k * 0.1);
      hit(e, 6 * power * Math.pow(0.85, k), head, EntityDamageCause.lightning);
    });
    hitIds.add(e.id);
    prev = center(e);
    let next;
    for (const o of enemies) {
      if (!isAlive(o) || hitIds.has(o.id)) continue;
      const d = distance(o.location, e.location);
      if (d > 4 * A) continue;
      if (!next || d < distance(next.location, e.location)) next = o;
    }
    cur = next;
  }
  return true;
}

/** 3 Venenum: Rawa Busuk, area racun besar 10 detik yang memperlambat. */
function rotSwamp(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const spot = { ...target.location };
  const R = 6 * A;
  playLayered(dim, ["mob.slime.big", "mob.zombie.unfect", "mob.ghast.moan", "mob.wither.ambient"], spot, 6, 0.4);
  tinted(dim, P.runeBig, ground(spot), color(slot));
  big(dim, "mineadd:hydra_sigil_ground", flat(spot, 0.15), color(slot), { size: R, life: 10 });
  toxicCloud(dim, spot, R, color(slot), 10);
  skyRain(dim, spot, R, 3, color(slot), "streak", 0.5);
  // gelembung busuk raksasa pecah di permukaan rawa
  repeat(12, 15, () => {
    const q = around(spot, R * 0.8);
    big(dim, "mineadd:hydra_meteor_glow", flat(q, 1), color(slot), { size: 0.4 * SCALE });
    later(6, () => big(dim, "mineadd:hydra_inferno", flat(q, 1), color(slot), { size: 1.2 * A }));
  }, 10);
  scar(dim, spot, R, "poison", 0.45);
  repeat(10, 20, (i) => {
    for (let k = 0; k < 4; k++) tinted(dim, P.mist, flat(around(spot, R), rand(0.3, 1.2) * A * 0.5), color(slot));
    tinted(dim, P.bubble, flat(around(spot, R), 0.3), color(slot));
    if (i % 3 === 0) tinted(dim, P.decal, ground(around(spot, R)), darker(color(slot), 0.5));
    if (i % 2 === 0) playLayered(dim, ["bubble.pop", "random.fizz"], spot, 1.5, 0.5);
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > R) continue;
      hit(e, 1.5 * power, head, EntityDamageCause.magic);
      safe("swamp", () => {
        e.addEffect("slowness", 30, { amplifier: 2 });
        e.addEffect("poison", 40, { amplifier: 0 });
      });
    }
  });
  return true;
}

/** 4 Terra: Pilar Bumi mengurung sasaran, lalu runtuh lagi. */
function earthPillars(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const spot = { ...target.location };
  const R = 2.2 * A;
  const n = 12;
  playLayered(dim, ["mob.warden.dig", "mace.heavy_smash_ground"], spot, 4, 0.5);
  tinted(dim, P.crack, ground(spot), darker(color(slot), 0.7));
  tintedRing(dim, P.dust, flat(spot, 0.3), R, color(slot), 12);
  later(12, () => {
    shake(dim, spot, 8 * A, 0.5, 0.6);
    vanilla(dim, V.roar, flat(spot, 0.5));
    for (let i = 0; i < n; i++) {
      const a = (i / n) * Math.PI * 2;
      const p = { x: spot.x + Math.cos(a) * R, y: spot.y, z: spot.z + Math.sin(a) * R };
      const h = 5 + Math.floor(Math.random() * 4);
      later(i, () => {
        pillar(dim, p.x, p.y, p.z, h, i % 3 ? "minecraft:cobbled_deepslate" : "minecraft:tuff");
        tinted(dim, P.rock, flat(p, 1), color(slot));
        tinted(dim, P.dust, flat(p, 0.3), color(slot));
      });
    }
    for (const e of enemies) {
      if (!isAlive(e)) continue;
      const d = distance(e.location, spot);
      if (Math.abs(d - R) > 1.5) continue;
      hit(e, 6 * power, head, EntityDamageCause.entityAttack);
      safe("pillar kb", () => e.applyKnockback({ x: 0, z: 0 }, 1.2));
    }
  });
  // runtuh: suara dan debu sebelum pilar hilang
  later(12 + 20 * 7, () => {
    playLayered(dim, ["dig.stone", "random.break"], spot, 3, 0.6);
    tintedRing(dim, P.dust, flat(spot, 1), R, color(slot), 10);
  });
  return true;
}

/** 5 Aqua: Pusaran menarik ke tengah, lalu meledak. */
function whirlpool(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const spot = { ...target.location };
  const R = 7 * A;
  playLayered(dim, ["bucket.fill_water", "conduit.activate", "item.trident.riptide_3", "mob.elderguardian.curse"], spot, 6, 0.5);
  tinted(dim, P.runeBig, ground(spot), color(slot));
  big(dim, "mineadd:hydra_sigil_ground", flat(spot, 0.15), color(slot), { size: R, life: 2.3 });
  // dinding pusaran: cincin air raksasa yang berputar menyempit
  repeat(10, 4, (i) => {
    const rr = R * (1 - i / 14);
    for (let k = 0; k < 8; k++) {
      const a = i * 0.5 + (k / 8) * Math.PI * 2;
      big(dim, "mineadd:hydra_trail", { x: spot.x + Math.cos(a) * rr, y: spot.y + 1 + (k % 2) * 0.6 * SCALE, z: spot.z + Math.sin(a) * rr }, color(slot), { size: 0.55 * SCALE });
    }
  });
  repeat(10, 4, (i) => {
    for (let k = 0; k < 6; k++) {
      const a = i * 0.7 + (k / 6) * Math.PI * 2;
      const r = R * (1 - k / 8);
      const p = { x: spot.x + Math.cos(a) * r, y: spot.y + 0.4, z: spot.z + Math.sin(a) * r };
      tintedDir(dim, P.jet, p, color(slot), normalize({ x: -Math.sin(a), y: 0.15, z: Math.cos(a) }));
    }
    tinted(dim, P.bubble, flat(spot, 0.5), color(slot));
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > R + 2) continue;
      const pull = normalize(sub(spot, e.location));
      safe("pull", () => e.applyKnockback({ x: pull.x * 0.55, z: pull.z * 0.55 }, 0));
    }
  });
  later(42, () => {
    geyserColumn(dim, spot, 8 * SCALE, color(slot));
    cataclysm(dim, spot, 3 * A, color(slot), "water");
    playLayered(dim, ["random.splash", "random.explode", "mob.elderguardian.hit"], spot, 4, 0.6);
    vanilla(dim, V.wind, flat(spot, 1));
    tinted(dim, P.flash, flat(spot, 1), color(slot));
    tinted(dim, P.shockwave, flat(spot, 0.3), color(slot));
    tinted(dim, P.drop, flat(spot, 1), color(slot));
    tinted(dim, P.streak, flat(spot, 1), color(slot));
    shake(dim, spot, 8 * A, 0.4, 0.4);
    scar(dim, spot, 1.8 * A, "water", 0.6);
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > 3 * A) continue;
      hit(e, 8 * power, head, EntityDamageCause.drowning);
      safe("whirl up", () => e.applyKnockback({ x: 0, z: 0 }, 1.4));
    }
  });
  return true;
}

/** 6 Umbra: Tatapan Kehampaan, sinar menyapu. Berlindung di balik blok untuk selamat. */
function voidGaze(ctx) {
  const { hydra, head, target, enemies, power, slot } = ctx;
  if (!target || !isAlive(target)) return false;
  const dim = head.dimension;
  const from = mouth(head, target);
  const toT = sub(center(target), from);
  const base = Math.atan2(toT.z, toT.x);
  const pitch = Math.atan2(toT.y, Math.hypot(toT.x, toT.z));
  const range = Math.min(Math.hypot(toT.x, toT.y, toT.z) + 6 * A, 70);
  playLayered(dim, ["mob.warden.sonic_charge", "mob.warden.heartbeat", "mob.elderguardian.curse"], head.location, 5, 0.5);
  for (const e of enemies) {
    if (e.typeId === "minecraft:player") safe("gaze warn", () => /** @type {any} */ (e).onScreenDisplay.setActionBar("§5Umbra menatapmu... §fberlindung di balik blok!"));
  }
  tinted(dim, P.runeTri, from, color(slot));
  const sweep = 1.1; // radian, total sapuan
  const steps = 14;
  const hitIds = new Set();
  repeat(steps, 2, (i) => {
    const a = base - sweep / 2 + (sweep * i) / (steps - 1);
    const dir = { x: Math.cos(a) * Math.cos(pitch), y: Math.sin(pitch), z: Math.sin(a) * Math.cos(pitch) };
    // seberapa jauh sinar sampai sebelum menabrak blok
    const block = safe("ray", () => dim.getBlockFromRay(from, dir, { maxDistance: range, includeLiquidBlocks: false, includePassableBlocks: false }));
    const len = block ? distance(from, block.block.location) : range;
    const end = add(from, scale(dir, len));
    tintedLine(dim, P.bolt, from, end, color(slot), Math.max(1.5, len / 30));
    tinted(dim, P.dread, end, color(slot));
    tinted(dim, P.burst, end, color(slot));
    if (i % 3 === 0) {
      vanilla(dim, V.sonic, end);
      playLayered(dim, ["mob.warden.sonic_boom"], end, 3, 0.6);
      scar(dim, end, 1.2 * A, "void", 0.6);
    }
    for (const e of enemies) {
      if (!isAlive(e) || hitIds.has(e.id)) continue;
      const v = sub(center(e), from);
      const d = Math.hypot(v.x, v.y, v.z);
      if (d > len + 1) continue; // terlindung blok
      const along = (v.x * dir.x + v.y * dir.y + v.z * dir.z);
      const off = Math.sqrt(Math.max(0, d * d - along * along));
      if (along < 0 || off > 1.4 * A) continue;
      hitIds.add(e.id);
      hit(e, 9 * power, head, EntityDamageCause.magic);
      safe("gaze", () => {
        e.addEffect("wither", 60, { amplifier: 1 });
        e.addEffect("darkness", 80, { amplifier: 0 });
      });
    }
  }, 30);
  later(30, () => shake(dim, hydra.body.location, 20 * A, 0.5, 1.4));
  return true;
}

/** Skill kedua tiap kepala (urutan sama dengan SPELLS). */
export const SKILLS2 = [meteorRain, icePrison, chainLightning, rotSwamp, earthPillars, whirlpool, voidGaze];
export const SKILL2_NAMES = ["Hujan Meteor", "Penjara Es", "Rantai Petir", "Rawa Busuk", "Pilar Bumi", "Pusaran", "Tatapan Kehampaan"];

// ---------------------------------------------------------------- kombo dua kepala (fase 2+)

/** Ignis + Aqua: Uap Mendidih, kabut panas yang membutakan dan melukai pelan-pelan. */
function steamCombo(h, enemies, target) {
  const dim = h.body.dimension;
  const spot = { ...target.location };
  const R = 4 * A;
  const head = h.heads[0] ?? h.heads[5];
  playLayered(dim, ["random.fizz", "bucket.empty_lava", "mob.ghast.moan"], spot, 4, 0.5);
  vanilla(dim, V.wind, flat(spot, 1));
  repeat(6, 20, (i) => {
    for (let k = 0; k < 5; k++) tinted(dim, P.mist, flat(around(spot, R), rand(0.3, 2) * A * 0.4), WHITE);
    tinted(dim, P.ember, flat(around(spot, R), 1), color(0));
    if (i % 2 === 0) playLayered(dim, ["random.fizz"], spot, 2, 0.6);
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > R) continue;
      hit(e, 1.5, head, EntityDamageCause.fire);
      safe("steam", () => e.addEffect("blindness", 40, { amplifier: 0 }));
    }
  });
  scar(dim, spot, R * 0.6, "water", 0.4);
}

/** Glacies + Fulgur: Badai Es Petir, duri es lalu disambar petir berantai. */
function frostStormCombo(h, enemies, target) {
  const dim = h.body.dimension;
  const head = h.heads[2] ?? h.heads[1];
  const base = { ...target.location };
  const pts = [base, ...Array.from({ length: 5 }, () => around(base, 3.5 * A))];
  playLayered(dim, ["chime.amethyst_block", "beacon.activate"], base, 3, 0.7);
  pts.forEach((p, k) => {
    later(k * 2, () => {
      tinted(dim, P.spike, flat(p, 1.2 * A), color(1));
      tinted(dim, P.rune, ground(p), color(2));
    });
    later(18 + k * 3, () => {
      boltPath(dim, { x: p.x, y: p.y + 14 * A, z: p.z }, p, k % 2 ? WHITE : color(2), 6);
      tinted(dim, P.shard, flat(p, 1), color(1));
      tinted(dim, P.burst, flat(p, 1), WHITE);
      vanilla(dim, V.boom, flat(p, 0.5));
      playLayered(dim, ["ambient.weather.lightning.impact", "random.glass"], p, 3, 0.9);
      scar(dim, p, 1.2 * A, k % 2 ? "ice" : "thunder", 0.7);
      for (const e of enemies) {
        if (!isAlive(e) || distance(e.location, p) > 1.4 * A) continue;
        hit(e, 5, head, EntityDamageCause.lightning);
        safe("frost", () => e.addEffect("slowness", 40, { amplifier: 1 }));
      }
    });
  });
}

/** Terra + Venenum: Tanah Busuk, retakan dari tubuh ke sasaran yang menyemburkan racun. */
function rotGroundCombo(h, enemies, target) {
  const dim = h.body.dimension;
  const head = h.heads[4] ?? h.heads[3];
  const from = { ...h.body.location };
  const to = { ...target.location };
  const len = Math.min(distance(from, to) + 3 * A, 60);
  const dir = normalize({ x: to.x - from.x, y: 0, z: to.z - from.z });
  playLayered(dim, ["mob.warden.dig", "mob.slime.big"], to, 4, 0.5);
  shake(dim, to, 10 * A, 0.4, 1);
  for (let d = 2 * A, k = 0; d <= len; d += 1.4 * A, k++) {
    const p = { x: from.x + dir.x * d, y: to.y, z: from.z + dir.z * d };
    later(k * 2, () => {
      tinted(dim, P.crack, ground(p), darker(color(4), 0.7));
      tinted(dim, P.dust, flat(p, 0.3), color(4));
    });
    later(10 + k * 2, () => {
      tintedDir(dim, P.jet, flat(p, 0.3), color(3), { x: 0, y: 1, z: 0 });
      tinted(dim, P.mist, flat(p, 1), color(3));
      scar(dim, p, 0.8 * A, "poison", 0.6);
      for (const e of enemies) {
        if (!isAlive(e) || distance(e.location, p) > 1.2 * A) continue;
        hit(e, 4, head, EntityDamageCause.magic);
        safe("rot", () => e.addEffect("poison", 60, { amplifier: 1 }));
        safe("rot kb", () => e.applyKnockback({ x: 0, z: 0 }, 0.6));
      }
    });
  }
}

/** Pasangan kepala dan kombonya. */
export const COMBOS = [
  { a: 0, b: 5, name: "Uap Mendidih", run: steamCombo },
  { a: 1, b: 2, name: "Badai Es Petir", run: frostStormCombo },
  { a: 4, b: 3, name: "Tanah Busuk", run: rotGroundCombo },
];

// ---------------------------------------------------------------- Gerhana (fase 3)

/**
 * Langit gelap, lalu ketujuh kepala merapal sihir utamanya berurutan ke musuh bergiliran.
 * @param {(slot: number) => any} ctxFor membuat ctx sihir untuk kepala `slot` (atau undefined kalau tidak bisa)
 */
export function eclipse(h, enemies, ctxFor) {
  const dim = h.body.dimension;
  const c = h.body.location;
  playLayered(dim, ["mob.wither.spawn", "mob.warden.roar", "mob.endermen.scream", "ambient.weather.thunder"], c, 6, 0.5);
  vanilla(dim, V.sonic, flat(c, 2));
  tinted(dim, P.runeBig, ground(c), HEADS[6].color);
  for (const e of enemies) {
    if (e.typeId !== "minecraft:player") continue;
    safe("eclipse dark", () => e.addEffect("darkness", 20 * 12, { amplifier: 0 }));
    safe("eclipse msg", () => /** @type {any} */ (e).onScreenDisplay.setTitle("§5§lGERHANA", { subtitle: "§fTujuh kepala merapal bersamaan", fadeInDuration: 5, stayDuration: 40, fadeOutDuration: 10 }));
  }
  shake(dim, c, 24 * A, 0.6, 3);
  const order = [0, 1, 2, 3, 4, 5, 6];
  order.forEach((s, k) => {
    later(30 + k * 12, () => {
      const ctx = ctxFor(s);
      if (!ctx) return;
      tinted(dim, P.runeTri, mouth(ctx.head, ctx.target), color(s));
      SPELLS[s](ctx);
    });
  });
  return 30 + order.length * 12 + 20;
}

// dipakai skills3.js
export { A, P, RED, WHITE, around, boltPath, color, darker, dread, flat, ground, hit, later, repeat, spikeRing };
