// Skill tambahan: 5 per kepala + 5 untuk tubuh.
// Semua disusun dari beberapa pola dasar (tanda di tanah, hujan serangan, zona, garis, proyektil, gelombang)
// supaya ringan: tiap pola memakai sedikit partikel berukuran besar, dan hydra.js hanya menjalankan
// satu serangan besar dalam satu waktu.
import { EntityDamageCause as DC } from "@minecraft/server";
import { ACT, HEADS, IDS, SCALE, VANILLA as V } from "./config.js";
import { pillar, scar } from "./scar.js";
import { big, cataclysm, geyserColumn, giantBolt, giantProjectile, skyRain, toxicCloud, waterWall, within } from "./giant.js";
import {
  A,
  P,
  RED,
  WHITE,
  around,
  boltPath,
  color,
  darker,
  dread,
  flat,
  ground,
  hit,
  later,
  mouth,
  repeat,
  spikeRing,
} from "./spells.js";
import { FXQ, add, center, distance, health, isAlive, localToWorld, normalize, playLayered, rand, safe, scale, shake, sub, tinted, tintedDir, tintedLine, tintedRing, vanilla } from "./util.js";

const DARK = { red: 0.1, green: 0.05, blue: 0.12, alpha: 1 };
const EARTH = { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 };

// ---------------------------------------------------------------- pola dasar

/** Musuh dalam radius r dari p. */
function inside(enemies, p, r) {
  return enemies.filter((e) => isAlive(e) && distance(e.location, p) <= r);
}

/** Tanda bahaya di tanah. */
function warn(dim, p, r, c) {
  tinted(dim, r > 2 * A ? P.runeBig : P.rune, ground(p), c);
  tintedRing(dim, P.spark, flat(p, 0.3), r, c, Math.min(16, 6 + Math.round(r)));
  if (!FXQ.ultra) return;
  // ultra: cincin dalam berdenyut lalu menyusut ke tengah, jadi tanda bahaya terasa "mengisi"
  later(6, () => tintedRing(dim, P.spark, flat(p, 0.5), r * 0.6, c, Math.min(12, 5 + Math.round(r / 2))));
  later(12, () => tinted(dim, P.ring, flat(p, 0.2), c));
}

/**
 * Hujan serangan: tiap titik diberi tanda dulu, lalu meledak `delay` tick kemudian.
 * @param {(p: any, k: number) => void} impact
 */
function barrage(dim, points, every, delay, r, c, impact) {
  points.forEach((p, k) => {
    later(k * every, () => warn(dim, p, r, c));
    later(k * every + delay, () => impact(p, k));
  });
}

/**
 * Zona yang bertahan: tiap `every` tick memanggil fx dan efek ke musuh di dalam.
 * @param {(i: number) => void} fx
 * @param {(e: any) => void} effect
 */
function zone(dim, spot, r, pulses, every, enemies, fx, effect) {
  repeat(pulses, every, (i) => {
    fx(i);
    for (const e of inside(enemies, spot, r)) effect(e);
  });
}

/** Titik-titik di sepanjang garis dari a ke b, jarak antar titik `step`. */
function pointsAlong(a, b, step, extra = 0) {
  const d = sub(b, a);
  const len = Math.hypot(d.x, d.z) + extra;
  const dir = normalize({ x: d.x, y: 0, z: d.z });
  const out = [];
  for (let s = step; s <= len; s += step) out.push({ x: a.x + dir.x * s, y: b.y, z: a.z + dir.z * s });
  return out;
}

/** Proyektil lurus/melengkung dari a ke b dalam `ticks`, lalu onHit. */
function projectile(dim, a, b, ticks, arc, fx, onHit) {
  repeat(ticks, 1, (i) => {
    const t = (i + 1) / ticks;
    const p = add(a, scale(sub(b, a), t));
    fx({ x: p.x, y: p.y + Math.sin(t * Math.PI) * arc, z: p.z }, i);
  });
  later(ticks, onHit);
}

/** Gelombang cincin yang melebar dari c; musuh kena sekali saat cincin melewatinya. */
function ringWave(dim, c, maxR, steps, every, col, enemies, onHit, fxId = P.burst) {
  const done = new Set();
  repeat(steps, every, (i) => {
    const r = ((i + 1) / steps) * maxR;
    tintedRing(dim, fxId, flat(c, 0.4), r, col, Math.min(24, 8 + Math.round(r / 2)));
    for (const e of enemies) {
      if (!isAlive(e) || done.has(e.id)) continue;
      if (Math.abs(distance(e.location, c) - r) > maxR / steps + 1) continue;
      done.add(e.id);
      onHit(e);
    }
  });
}

/** Ledakan standar di titik p. */
function blast(dim, p, r, c, kind) {
  tinted(dim, P.flash, flat(p, 1), c);
  tinted(dim, P.shockwave, flat(p, 0.3), c);
  vanilla(dim, V.boom, flat(p, 0.5));
  dread(dim, flat(p, 0.5), c);
  shake(dim, p, 8 * A, 0.4, 0.4);
  if (kind) scar(dim, p, r, kind, 0.6);
  if (!FXQ.ultra) return;
  // ultra: gelombang kedua, cincin serpihan selebar ledakan, retakan, dan percikan kritis
  tinted(dim, P.crack, ground(p), darker(c, 0.7));
  tinted(dim, P.streak, flat(p, 1), c);
  vanilla(dim, V.crit, flat(p, 1));
  later(4, () => {
    tinted(dim, P.shockwave, flat(p, 0.5), WHITE);
    tintedRing(dim, P.shard, flat(p, 0.8), r, c, Math.min(14, 6 + Math.round(r / 2)));
  });
  later(7, () => tinted(dim, P.ring, flat(p, 0.2), c));
}

const fx = (dim, id, p, c) => tinted(dim, id, p, c);
const tgt = (ctx) => (ctx.target && isAlive(ctx.target) ? ctx.target : undefined);

// ---------------------------------------------------------------- 0 Ignis

const ignis = [
  { name: "Lautan Api", run(ctx) {
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    playLayered(dim, ["mob.blaze.shoot", "fire.ignite", "mob.enderdragon.growl"], c, 5, 0.5);
    warn(dim, c, 3 * A, color(0));
    later(15, () => ringWave(dim, c, 9 * A, 8, 3, color(0), enemies, (e) => {
      hit(e, 6 * power, head, DC.fire);
      safe("burn", () => e.setOnFire(4, true));
    }, P.flame));
    later(15, () => scar(dim, c, 12, "fire", 0.3));
    return true;
  } },
  { name: "Pilar Api", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const pts = pointsAlong(hydra.body.location, t.location, 2.2 * A, 3 * A).slice(0, 9);
    playLayered(dim, ["mob.blaze.shoot"], head.location, 3, 0.6);
    barrage(dim, pts, 3, 14, 1.2 * A, color(0), (p) => {
      for (let y = 0; y < 5; y++) fx(dim, P.flame, flat(p, y * A * 0.8), color(0));
      vanilla(dim, V.lava, flat(p, 1));
      playLayered(dim, ["mob.ghast.fireball"], p, 2, 0.6);
      scar(dim, p, 1 * A, "fire", 0.8);
      for (const e of inside(enemies, p, 1.3 * A)) {
        hit(e, 5 * power, head, DC.fire);
        safe("burn", () => e.setOnFire(3, true));
        safe("up", () => e.applyKnockback({ x: 0, z: 0 }, 0.9));
      }
    });
    return true;
  } },
  { name: "Bola Api Raksasa", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const a = mouth(head, t);
    const b = { ...t.location };
    const R = 6 * A;
    warn(dim, b, R, RED);
    later(10, () => warn(dim, b, R, RED));
    playLayered(dim, ["mob.ghast.charge", "mob.blaze.shoot", "mob.enderdragon.growl"], a, 6, 0.35);
    // bola api selebar ~11 blok, terbang melengkung lalu meledak seperti bom
    giantProjectile(dim, a, b, 26, 3 * A, 1.8 * SCALE, color(0), "fire", () => {
      cataclysm(dim, b, R, color(0), "fire");
      vanilla(dim, V.lava, flat(b, 1));
      for (const e of inside(enemies, b, 4 * A)) {
        hit(e, 10 * power, head, DC.fire);
        const away = normalize(sub(e.location, b));
        safe("kb", () => e.applyKnockback({ x: away.x * 2.5, z: away.z * 2.5 }, 0.8));
        safe("burn", () => e.setOnFire(5, true));
      }
    });
    return true;
  } },
  { name: "Napas Neraka", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    playLayered(dim, ["mob.enderdragon.growl", "mob.blaze.shoot"], head.location, 5, 0.5);
    // semburan 3 detik yang terus mengikuti sasaran (bisa dihindari dengan berlindung/lari memutar)
    repeat(15, 4, (i) => {
      if (!isAlive(t) || !isAlive(head)) return;
      const from = mouth(head, t);
      const to = center(t);
      const dir = normalize(sub(to, from));
      tintedDir(dim, P.jet, from, color(0), dir);
      tintedLine(dim, P.flame, from, to, color(0), 2.2 * A);
      if (i % 3 === 0) playLayered(dim, ["fire.fire"], to, 2, 0.6);
      if (i % 5 === 0) scar(dim, t.location, 1.2 * A, "fire", 0.5);
      for (const e of inside(enemies, t.location, 1.4 * A)) {
        hit(e, 2 * power, head, DC.fire);
        safe("burn", () => e.setOnFire(2, true));
      }
    });
    return true;
  } },
  { name: "Hujan Bara", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const spot = { ...t.location };
    playLayered(dim, ["mob.blaze.breathe", "fire.fire"], spot, 4, 0.5);
    warn(dim, spot, 5 * A, color(0));
    skyRain(dim, spot, 5 * A, 3.2, color(0), "fire", 1);
    // bola api jatuh dari awan di beberapa titik
    for (let k = 0; k < 5; k++) {
      const p = around(spot, 4.5 * A);
      later(8 + k * 10, () => {
        warn(dim, p, 1.6 * A, RED);
        giantProjectile(dim, { x: p.x + rand(-3, 3), y: p.y + 20 * A, z: p.z + rand(-3, 3) }, p, 14, 0, 0.7 * SCALE, color(0), "fire", () => {
          cataclysm(dim, p, 2.5 * A, color(0), "fire");
          for (const e of within(enemies, p, 1.6 * A)) { hit(e, 5 * power, head, DC.fire); safe("burn", () => e.setOnFire(3, true)); }
        });
      });
    }
    zone(dim, spot, 5 * A, 12, 5, enemies, (i) => {
      for (let k = 0; k < 4; k++) fx(dim, P.ember, flat(around(spot, 5 * A), 6 * A), color(0));
      if (i % 3 === 0) fx(dim, P.flame, flat(around(spot, 4 * A), 0.5), color(0));
    }, (e) => {
      if (Math.random() < 0.5) hit(e, 1.5 * power, head, DC.fire);
    });
    return true;
  } },
];

// ---------------------------------------------------------------- 1 Glacies

const glacies = [
  { name: "Hujan Es", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const pts = Array.from({ length: 14 }, () => around(t.location, 5 * A));
    playLayered(dim, ["chime.amethyst_block", "mob.elderguardian.curse"], t.location, 3, 0.6);
    skyRain(dim, t.location, 5.5 * A, 3, color(1), "shard", 1);
    barrage(dim, pts, 2, 16, 1.2 * A, color(1), (p) => {
      giantProjectile(dim, { x: p.x, y: p.y + 12 * A, z: p.z }, p, 4, 0, 0.5 * SCALE, color(1), "fire", () => {});
      fx(dim, P.spike, flat(p, 1.2 * A), color(1));
      later(4, () => cataclysm(dim, p, 1.8 * A, color(1)));
      fx(dim, P.shard, flat(p, 1), color(1));
      playLayered(dim, ["random.glass"], p, 2, 0.8);
      scar(dim, p, 0.8 * A, "ice", 0.8);
      for (const e of inside(enemies, p, 1.1 * A)) {
        hit(e, 4 * power, head, DC.freezing);
        safe("slow", () => e.addEffect("slowness", 40, { amplifier: 1 }));
      }
    });
    return true;
  } },
  { name: "Tombak Es", run(ctx) {
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const victims = enemies.filter((e) => isAlive(e)).slice(0, 3);
    if (!victims.length) return false;
    playLayered(dim, ["random.bow", "chime.amethyst_block"], head.location, 3, 0.6);
    victims.forEach((e, k) => {
      later(k * 4, () => {
        if (!isAlive(e)) return;
        const a = mouth(head, e);
        const b = center(e);
        projectile(dim, a, b, 6, 0, (p) => fx(dim, P.streak, p, color(1)), () => {
          fx(dim, P.shard, b, color(1));
          fx(dim, P.burst, b, WHITE);
          if (isAlive(e) && distance(e.location, b) < 1.5 * A) {
            hit(e, 7 * power, head, DC.freezing);
            safe("slow", () => e.addEffect("slowness", 60, { amplifier: 2 }));
          }
        });
      });
    });
    return true;
  } },
  { name: "Badai Salju", run(ctx) {
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    const R = 7 * A;
    playLayered(dim, ["mob.elderguardian.curse", "item.trident.riptide_1"], c, 5, 0.5);
    skyRain(dim, c, R, 4, { red: 0.9, green: 0.97, blue: 1, alpha: 1 }, "shard", 0.6);
    zone(dim, c, R, 16, 5, enemies, (i) => {
      for (let k = 0; k < 4; k++) fx(dim, P.frost, flat(around(c, R), rand(0.5, 3) * A * 0.5), WHITE);
      if (i % 4 === 0) playLayered(dim, ["item.trident.riptide_1"], c, 2, 0.5);
    }, (e) => {
      safe("blizzard", () => e.addEffect("slowness", 30, { amplifier: 2 }));
      if (Math.random() < 0.4) hit(e, 1.5 * power, head, DC.freezing);
    });
    later(10, () => scar(dim, c, 12, "ice", 0.25));
    return true;
  } },
  { name: "Dinding Es", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { hydra, head } = ctx;
    const dim = head.dimension;
    // dinding melintang di belakang pemain: menutup jalan mundur
    const away = normalize(sub(t.location, hydra.body.location));
    const back = add(t.location, scale({ x: away.x, y: 0, z: away.z }, 2.2 * A));
    const side = { x: -away.z, y: 0, z: away.x };
    playLayered(dim, ["random.glass", "break.amethyst_cluster", "mob.wither.break_block"], back, 4, 0.6);
    for (let k = -6; k <= 6; k++) {
      const p = add(back, scale(side, k * 1.6));
      later(Math.abs(k), () => {
        pillar(dim, p.x, p.y, p.z, 5, k % 2 ? "minecraft:packed_ice" : "minecraft:blue_ice", 20 * 8);
        fx(dim, P.frost, flat(p, 1), color(1));
      });
    }
    return true;
  } },
  { name: "Napas Beku", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const from = mouth(head, t);
    const dir = normalize(sub(center(t), from));
    const reach = Math.min(distance(from, center(t)) + 3 * A, 60);
    playLayered(dim, ["item.trident.riptide_1", "random.glass", "mob.elderguardian.curse"], from, 4, 0.6);
    repeat(6, 2, () => {
      tintedDir(dim, P.jet, from, color(1), dir);
      for (let d = 1; d <= reach; d += 1.4 * A) fx(dim, P.frost, add(from, scale(dir, d)), WHITE);
    });
    later(8, () => {
      for (const e of enemies) {
        if (!isAlive(e)) continue;
        const v = sub(center(e), from);
        const d = Math.hypot(v.x, v.y, v.z);
        if (d > reach || (v.x * dir.x + v.y * dir.y + v.z * dir.z) / d < 0.85) continue;
        hit(e, 6 * power, head, DC.freezing);
        safe("freeze", () => e.addEffect("slowness", 60, { amplifier: 4 }));
        scar(dim, e.location, 1 * A, "ice", 0.8);
      }
    });
    return true;
  } },
];

// ---------------------------------------------------------------- 2 Fulgur

const fulgur = [
  { name: "Bola Plasma", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    let p = mouth(head, t);
    playLayered(dim, ["beacon.activate", "respawn_anchor.charge", "mob.warden.sonic_charge"], p, 6, 0.8);
    // bola plasma raksasa (lebar ~12 blok) melayang mengejar, menyambar semua yang dekat dengan petir tebal
    const S2 = 1.2 * SCALE;
    repeat(36, 2, (i) => {
      if (isAlive(t)) p = add(p, scale(normalize(sub(center(t), p)), 0.45 * A));
      big(dim, "mineadd:hydra_meteor", p, color(2), { size: S2 * (0.85 + Math.random() * 0.3) });
      big(dim, "mineadd:hydra_meteor_glow", p, color(2), { size: S2 });
      // busur listrik liar di permukaan bola
      if (i % 2 === 0) giantBolt(dim, p, add(p, { x: rand(-1, 1) * S2 * 2, y: rand(-1, 1) * S2 * 2, z: rand(-1, 1) * S2 * 2 }), color(2), 0.5, 3, 0);
      if (i % 5 === 0) {
        for (const e of inside(enemies, p, 3.5 * A)) {
          giantBolt(dim, p, center(e), color(2), 0.9, 5, 1);
          hit(e, 3 * power, head, DC.lightning);
        }
        playLayered(dim, ["ambient.weather.lightning.impact"], p, 4, 1.2);
      }
    });
    later(72, () => {
      cataclysm(dim, p, 3.5 * A, color(2), "thunder");
      for (let k = 0; k < 6; k++) giantBolt(dim, p, { x: p.x + rand(-1, 1) * 5 * A, y: p.y - 2, z: p.z + rand(-1, 1) * 5 * A }, color(2), 0.8, 5, 1);
      for (const e of inside(enemies, p, 3.5 * A)) hit(e, 8 * power, head, DC.lightning);
    });
    return true;
  } },
  { name: "Jaring Petir", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = { ...t.location };
    const R = 3 * A;
    const corners = [0, 1, 2, 3].map((k) => ({ x: c.x + Math.cos(k * Math.PI / 2 + 0.4) * R, y: c.y, z: c.z + Math.sin(k * Math.PI / 2 + 0.4) * R }));
    corners.forEach((p) => warn(dim, p, 1 * A, color(2)));
    playLayered(dim, ["beacon.activate"], c, 3, 1.4);
    repeat(8, 6, (i) => {
      // keempat garis tetap digambar penuh, tapi tiap garis di tick berbeda supaya beban tersebar
      for (let k = 0; k < 4; k++) later(k, () => boltPath(dim, flat(corners[k], 1), flat(corners[(k + 1) % 4], 1), i % 2 ? WHITE : color(2), 5));
      if (i % 2 === 0) playLayered(dim, ["ambient.weather.lightning.impact"], c, 2, 1.3);
      // yang berdiri di garis jaring tersetrum
      for (const e of enemies) {
        if (!isAlive(e)) continue;
        for (let k = 0; k < 4; k++) {
          const a = corners[k];
          const b = corners[(k + 1) % 4];
          const ab = sub(b, a);
          const ae = sub(e.location, a);
          const u = Math.max(0, Math.min(1, (ae.x * ab.x + ae.z * ab.z) / (ab.x * ab.x + ab.z * ab.z)));
          const off = Math.hypot(ae.x - ab.x * u, ae.z - ab.z * u);
          if (off < 0.9 * A) {
            hit(e, 3 * power, head, DC.lightning);
            break;
          }
        }
      }
    }, 10);
    return true;
  } },
  { name: "Petir Berjalan", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const pts = pointsAlong(hydra.body.location, t.location, 2.5 * A, 6 * A).slice(0, 12);
    skyRain(dim, t.location, 6 * A, 3, { red: 0.7, green: 0.8, blue: 1, alpha: 1 }, "streak", 0.3);
    barrage(dim, pts, 3, 12, 1.4 * A, color(2), (p, k) => {
      giantBolt(dim, { x: p.x + rand(-3, 3), y: p.y + 26 * A, z: p.z + rand(-3, 3) }, p, color(2), 3.2, 10, 2);
      if (k % 3 === 0) cataclysm(dim, p, 2 * A, color(2));
      fx(dim, P.flash, flat(p, 1), color(2));
      fx(dim, P.crack, ground(p), darker(color(2), 0.8));
      if (k % 2 === 0) playLayered(dim, ["ambient.weather.lightning.impact"], p, 3, 1);
      if (k % 3 === 0) scar(dim, p, 0.8 * A, "thunder", 0.7);
      for (const e of inside(enemies, p, 1.5 * A)) hit(e, 5 * power, head, DC.lightning);
    });
    return true;
  } },
  { name: "Medan Statis", run(ctx) {
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    const R = 8 * A;
    const last = new Map();
    for (const e of enemies) last.set(e.id, { ...e.location });
    playLayered(dim, ["beacon.ambient", "respawn_anchor.charge"], c, 5, 0.8);
    for (const e of enemies) {
      if (e.typeId === "minecraft:player") safe("static msg", () => /** @type {any} */ (e).onScreenDisplay.setActionBar("§eMedan statis! §fJangan bergerak!"));
    }
    // yang bergerak di dalam medan tersetrum
    zone(dim, c, R, 10, 6, enemies, () => {
      for (let k = 0; k < 4; k++) fx(dim, P.bolt, flat(around(c, R), rand(0.5, 2) * A), color(2));
    }, (e) => {
      const before = last.get(e.id);
      const now = { ...e.location };
      last.set(e.id, now);
      if (before && Math.hypot(now.x - before.x, now.z - before.z) > 0.6) {
        boltPath(dim, flat(now, 8 * A), now, WHITE, 4);
        hit(e, 3 * power, head, DC.lightning);
      }
    });
    return true;
  } },
  { name: "Halilintar", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const spot = { ...t.location };
    const R = 3.2 * A;
    playLayered(dim, ["beacon.activate", "ambient.weather.thunder"], spot, 5, 0.6);
    repeat(4, 10, () => warn(dim, spot, R, RED));
    later(40, () => {
      // satu sambaran raksasa (tebal ~4 blok) + 3 sambaran pengiring
      giantBolt(dim, { x: spot.x, y: spot.y + 40 * A, z: spot.z }, spot, color(2), 8, 12, 4, 0.5);
      for (let k = 0; k < 3; k++) later(k + 1, () => giantBolt(dim, { x: spot.x + rand(-8, 8) * A, y: spot.y + 30 * A, z: spot.z + rand(-8, 8) * A }, spot, color(2), 3, 10, 2));
      cataclysm(dim, spot, R, color(2), "thunder");
      playLayered(dim, ["ambient.weather.thunder", "ambient.weather.lightning.impact", "random.explode"], spot, 6, 0.6);
      shake(dim, spot, 14 * A, 0.8, 0.8);
      for (const e of inside(enemies, spot, R)) hit(e, 16 * power, head, DC.lightning);
    });
    return true;
  } },
];

// ---------------------------------------------------------------- 3 Venenum

const venenum = [
  { name: "Ludah Asam", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const a = mouth(head, t);
    playLayered(dim, ["mob.witch.throw", "mob.slime.attack", "mob.ravager.roar"], a, 5, 0.5);
    // tiga gumpalan asam raksasa (lebar ~8 blok) menyebar, meninggalkan kolam asam mendidih
    for (let k = -1; k <= 1; k++) {
      const side = normalize({ x: -(t.location.z - a.z), y: 0, z: t.location.x - a.x });
      const b = add(t.location, scale(side, k * 3.2 * A));
      later(Math.abs(k) * 4, () => {
        warn(dim, b, 2.5 * A, color(3));
        giantProjectile(dim, a, b, 16, 3 * A, 0.8 * SCALE, color(3), "fire", () => {
          cataclysm(dim, b, 2.5 * A, color(3), "poison");
          toxicCloud(dim, b, 2.5 * A, color(3), 3);
          zone(dim, b, 2.2 * A, 6, 10, enemies, () => fx(dim, P.bubble, flat(around(b, 2 * A), 0.3), color(3)), (e) => {
            hit(e, 2 * power, head, DC.magic);
            safe("acid", () => e.addEffect("poison", 40, { amplifier: 1 }));
          });
        });
      });
    }
    return true;
  } },
  { name: "Kabut Racun", run(ctx) {
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    const R = 10 * A;
    playLayered(dim, ["mob.ghast.moan", "random.fizz", "mob.wither.ambient"], c, 8, 0.4);
    // gelombang kabut raksasa menggulung keluar dari badan, lalu menutup seluruh arena
    for (let k = 1; k <= 4; k++) later(k * 4, () => big(dim, "mineadd:hydra_inferno_smoke", flat(c, 1), color(3), { size: k * 2.5 * A }));
    toxicCloud(dim, c, R, color(3), 5);
    zone(dim, c, R, 12, 8, enemies, () => {
      for (let k = 0; k < 3; k++) fx(dim, P.bubble, flat(around(c, R), 0.5), color(3));
    }, (e) => {
      safe("fog", () => {
        e.addEffect("poison", 30, { amplifier: 0 });
        e.addEffect("nausea", 80, { amplifier: 0 });
        e.addEffect("blindness", 30, { amplifier: 0 });
      });
      if (Math.random() < 0.3) hit(e, 1 * power, head, DC.magic);
    });
    return true;
  } },
  { name: "Duri Racun", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    // barisan duri raksasa mengejar posisi pemain; tiap duri menyemburkan racun
    let p = { ...hydra.body.location };
    playLayered(dim, ["mob.warden.dig", "mob.slime.big"], t.location, 5, 0.6);
    repeat(14, 3, (i) => {
      if (!isAlive(t)) return;
      const step = normalize({ x: t.location.x - p.x, y: 0, z: t.location.z - p.z });
      p = { x: p.x + step.x * 2 * A, y: t.location.y, z: p.z + step.z * 2 * A };
      spikeRing(dim, p, 0.9 * A, 4, color(3));
      fx(dim, P.spike, flat(p, 1.2 * A), color(3));
      big(dim, "mineadd:hydra_column", flat(p, 1.5 * A), color(3), { size: 2.2 * A });
      big(dim, "mineadd:hydra_trail", flat(p, 1), color(3), { size: 0.9 * A });
      fx(dim, P.crack, ground(p), darker(color(3), 0.6));
      if (i % 3 === 0) playLayered(dim, ["mob.warden.dig", "random.fizz"], p, 3, 0.7);
      for (const e of inside(enemies, p, 1.3 * A)) {
        hit(e, 4 * power, head, DC.magic);
        safe("spike poison", () => e.addEffect("poison", 60, { amplifier: 1 }));
      }
    }, 8);
    return true;
  } },
  { name: "Kutukan Busuk", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    playLayered(dim, ["mob.evocation_illager.cast_spell", "mob.zombie.unfect", "mob.wither.ambient"], t.location, 5, 0.5);
    if (t.typeId === "minecraft:player") safe("curse msg", () => /** @type {any} */ (t).onScreenDisplay.setActionBar("§2Kutukan busuk! §fMenjauh dari temanmu!"));
    safe("curse", () => t.addEffect("wither", 100, { amplifier: 0 }));
    // tanda kutukan: lingkaran busuk raksasa mengikuti pemain, makin cepat berdenyut
    repeat(20, 5, (i) => {
      if (!isAlive(t)) return;
      fx(dim, P.soul, center(t), color(3));
      if (i % 4 === 0) big(dim, "mineadd:hydra_sigil_ground", flat(t.location, 0.15), color(3), { size: 3 * A, life: 1 });
    });
    later(100, () => {
      if (!isAlive(t)) return;
      const p = { ...t.location };
      cataclysm(dim, p, 3.5 * A, color(3), "poison");
      toxicCloud(dim, p, 3 * A, color(3), 3);
      for (const e of inside(enemies, p, 3 * A)) {
        hit(e, 8 * power, head, DC.magic);
        safe("curse poison", () => e.addEffect("poison", 80, { amplifier: 1 }));
      }
    });
    return true;
  } },
  { name: "Telur Racun", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const a = mouth(head, t);
    const eggs = Array.from({ length: 4 }, () => around(t.location, 5 * A));
    playLayered(dim, ["mob.slime.big", "mob.witch.throw"], a, 5, 0.4);
    // telur raksasa (lebar ~7 blok) dilontarkan, berdenyut 3 detik, lalu menetas jadi ledakan racun
    eggs.forEach((p, k) => {
      later(k * 4, () => giantProjectile(dim, a, p, 14, 4 * A, 0.7 * SCALE, color(3), "fire", () => {
        warn(dim, p, 2.5 * A, color(3));
        repeat(12, 5, (i) => big(dim, "mineadd:hydra_meteor_glow", flat(p, 0.35 * SCALE), color(3), { size: 0.35 * SCALE * (1 + i * 0.05) }));
      }));
      later(k * 4 + 14 + 60, () => {
        cataclysm(dim, p, 2.5 * A, color(3), "poison");
        toxicCloud(dim, p, 2.5 * A, color(3), 2.5);
        for (const e of inside(enemies, p, 2.5 * A)) {
          hit(e, 5 * power, head, DC.magic);
          safe("egg", () => e.addEffect("poison", 60, { amplifier: 1 }));
        }
      });
    });
    return true;
  } },
];

// ---------------------------------------------------------------- 4 Terra

const terra = [
  { name: "Gempa", run(ctx) {
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    const R = 9 * A;
    playLayered(dim, ["mob.warden.dig", "mace.heavy_smash_ground", "ambient.weather.thunder"], c, 6, 0.4);
    for (let k = 0; k < 8; k++) {
      const a = (k / 8) * Math.PI * 2;
      later(k, () => fx(dim, P.crack, ground({ x: c.x + Math.cos(a) * R * 0.5, y: c.y, z: c.z + Math.sin(a) * R * 0.5 }), darker(EARTH, 0.7)));
    }
    zone(dim, c, R, 8, 8, enemies, (i) => {
      shake(dim, c, R + 10, 0.6, 0.5);
      tintedRing(dim, P.dust, flat(c, 0.3), R * ((i % 4) + 1) / 4, EARTH, 12);
    }, (e) => {
      hit(e, 2 * power, head, DC.entityAttack);
      safe("quake", () => e.applyKnockback({ x: rand(-0.3, 0.3), z: rand(-0.3, 0.3) }, 0.35));
    });
    later(5, () => scar(dim, c, 12, "earth", 0.3));
    return true;
  } },
  { name: "Batu Raksasa", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const a = { x: head.location.x, y: head.location.y + 2 * SCALE, z: head.location.z };
    const b = { ...t.location };
    playLayered(dim, ["mob.irongolem.throw", "mob.warden.dig"], head.location, 4, 0.5);
    repeat(10, 2, () => { fx(dim, P.rock, a, color(4)); fx(dim, P.dust, a, EARTH); });
    later(20, () => {
      warn(dim, b, 5.5 * A, RED);
      // bongkahan batu selebar ~20 blok
      giantProjectile(dim, a, b, 22, 5 * A, 2 * SCALE, EARTH, "rock", () => {
        cataclysm(dim, b, 5.5 * A, EARTH, "earth");
        playLayered(dim, ["random.anvil_land", "random.explode", "mace.heavy_smash_ground"], b, 8, 0.4);
        for (const e of inside(enemies, b, 4.5 * A)) {
          hit(e, 11 * power, head, DC.entityAttack);
          const away = normalize(sub(e.location, b));
          safe("kb", () => e.applyKnockback({ x: away.x * 2, z: away.z * 2 }, 0.7));
        }
      });
    });
    return true;
  } },
  { name: "Retakan Bumi", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const pts = pointsAlong(hydra.body.location, t.location, 1.6 * A, 4 * A).slice(0, 16);
    playLayered(dim, ["mob.warden.dig", "mace.heavy_smash_ground"], t.location, 4, 0.5);
    pts.forEach((p, k) => {
      later(k * 2, () => fx(dim, P.crack, ground(p), darker(EARTH, 0.7)));
      later(10 + k * 2, () => {
        spikeRing(dim, p, 0.5 * A, 2, color(4));
        fx(dim, P.rock, flat(p, 0.5), color(4));
        if (k % 3 === 0) scar(dim, p, 0.9 * A, "earth", 0.8);
        for (const e of inside(enemies, p, 1.1 * A)) {
          hit(e, 5 * power, head, DC.entityAttack);
          safe("up", () => e.applyKnockback({ x: 0, z: 0 }, 1));
        }
      });
    });
    return true;
  } },
  { name: "Kulit Batu", run(ctx) {
    const { hydra, head } = ctx;
    const dim = head.dimension;
    playLayered(dim, ["mob.irongolem.repair", "dig.stone", "mob.warden.dig"], hydra.body.location, 4, 0.5);
    for (const hd of hydra.heads) {
      if (!isAlive(hd) || !hd) continue;
      safe("stone skin", () => hd.addEffect("resistance", 20 * 10, { amplifier: 1, showParticles: false }));
      const p = { x: hd.location.x, y: hd.location.y + 0.6 * SCALE, z: hd.location.z };
      tintedRing(dim, P.rock, p, 1.2 * A, color(4), 8);
    }
    for (const e of ctx.enemies) {
      if (e.typeId === "minecraft:player") safe("skin msg", () => /** @type {any} */ (e).onScreenDisplay.setActionBar("§6Terra mengeraskan kulit semua kepala! §f(10 detik)"));
    }
    repeat(5, 40, () => hydra.heads.forEach((hd) => isAlive(hd) && hd && fx(dim, P.dust, hd.location, EARTH)));
    return true;
  } },
  { name: "Longsoran", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const pts = Array.from({ length: 9 }, (_, k) => {
      const a = (k / 9) * Math.PI * 2;
      return { x: t.location.x + Math.cos(a) * 2.6 * A, y: t.location.y, z: t.location.z + Math.sin(a) * 2.6 * A };
    });
    pts.push({ ...t.location });
    playLayered(dim, ["mob.warden.dig", "dig.stone"], t.location, 4, 0.5);
    barrage(dim, pts, 2, 16, 1.2 * A, color(4), (p) => {
      for (let y = 4; y >= 0; y--) fx(dim, P.rock, flat(p, y * A), color(4));
      blast(dim, p, 1 * A, EARTH, "earth");
      for (const e of inside(enemies, p, 1.3 * A)) hit(e, 6 * power, head, DC.entityAttack);
    });
    return true;
  } },
];

// ---------------------------------------------------------------- 5 Aqua

const aqua = [
  { name: "Tsunami", run(ctx) {
    const t = tgt(ctx);
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    const to = t ? t.location : localToWorld(c, hydra.body.getRotation().y, { x: 0, y: 0, z: 10 * A });
    const dir = normalize({ x: to.x - c.x, y: 0, z: to.z - c.z });
    const H = 5 * SCALE; // tinggi ombak ~25 blok, setinggi badan Hydra
    playLayered(dim, ["random.splash", "item.trident.riptide_3", "mob.elderguardian.hit", "mob.enderdragon.growl"], c, 8, 0.35);
    // air dihisap ke badan dulu, lalu dinding ombak raksasa selebar ~40 blok menyapu ke arah sasaran
    big(dim, "mineadd:hydra_sigil_ground", flat(c, 0.15), color(5), { size: 4 * SCALE, life: 1.2 });
    repeat(4, 3, () => big(dim, "mineadd:hydra_gather", flat(c, 2 * SCALE), color(5), { size: 4 * SCALE }));
    const hitIds = new Set();
    later(14, () => waterWall(dim, flat(c, 0), dir, 18 * A, 14 * A, H, color(5), 18, 2, (f) => {
      for (const e of enemies) {
        if (!isAlive(e) || hitIds.has(e.id)) continue;
        const rel = sub(e.location, f);
        if (Math.abs(rel.x * dir.x + rel.z * dir.z) > 1.4 * A || Math.abs(rel.x * -dir.z + rel.z * dir.x) > 7 * A) continue;
        hitIds.add(e.id);
        hit(e, 9 * power, head, DC.drowning);
        safe("tsunami", () => e.applyKnockback({ x: dir.x * 4, z: dir.z * 4 }, 0.9));
      }
    }));
    later(14 + 32, () => skyRain(dim, add(c, scale(dir, 12 * A)), 6 * A, 1.5, color(5), "streak", 0.6));
    return true;
  } },
  { name: "Peluru Air", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    // rentetan bola air bertekanan (lebar ~5 blok) yang meledak jadi semburan
    repeat(6, 5, () => {
      if (!isAlive(t) || !isAlive(head)) return;
      const a = mouth(head, t);
      const b = add(t.location, { x: rand(-1.2, 1.2) * A, y: 0, z: rand(-1.2, 1.2) * A });
      playLayered(dim, ["random.splash", "item.trident.throw"], a, 3, 0.8);
      giantProjectile(dim, a, b, 7, 0, 0.5 * SCALE, color(5), "fire", () => {
        cataclysm(dim, b, 1.6 * A, color(5), "water");
        for (const e of inside(enemies, b, 1.4 * A)) hit(e, 3 * power, head, DC.drowning);
      });
    });
    return true;
  } },
  { name: "Penyembuhan Massal", run(ctx) {
    const { hydra, head, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    playLayered(dim, ["beacon.power", "conduit.activate", "random.totem"], c, 6, 0.6);
    // pilar cahaya air raksasa dari badan + lingkaran di tanah + hujan berkah
    big(dim, "mineadd:hydra_sigil_ground", flat(c, 0.15), color(5), { size: 4 * SCALE, life: 2 });
    big(dim, "mineadd:hydra_column", flat(c, 6 * SCALE), color(5), { size: 9 * SCALE });
    skyRain(dim, c, 5 * SCALE, 2.5, { red: 0.75, green: 1, blue: 0.95, alpha: 1 }, "streak", 0.4);
    for (const hd of hydra.heads) {
      if (!isAlive(hd) || !hd) continue;
      const hc = health(hd);
      if (hc) safe("mass heal", () => hc.setCurrentValue(Math.min(hc.effectiveMax, hc.currentValue + hc.effectiveMax * 0.12 * power)));
      safe("regen", () => hd.addEffect("regeneration", 20 * 8, { amplifier: 1, showParticles: false }));
      const p = { x: hd.location.x, y: hd.location.y + 0.6 * SCALE, z: hd.location.z };
      tintedLine(dim, P.spark, mouth(head, hd), p, color(5), 2 * A);
      big(dim, "mineadd:hydra_meteor_glow", p, color(5), { size: 0.6 * SCALE });
      fx(dim, P.ring, p, color(5));
    }
    return true;
  } },
  { name: "Gelembung Penjara", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const spot = { ...t.location };
    const R = 2.4 * A;
    playLayered(dim, ["bubble.pop", "bucket.fill_water", "item.trident.riptide_2"], spot, 5, 0.4);
    warn(dim, spot, R, color(5));
    // gelembung raksasa menelan area, mengangkat semua yang di dalamnya, lalu pecah
    later(16, () => {
      const caught = inside(enemies, spot, R);
      for (const e of caught) {
        safe("bubble", () => e.addEffect("levitation", 50, { amplifier: 1 }));
        hit(e, 3 * power, head, DC.drowning);
      }
      repeat(10, 5, (i) => {
        big(dim, "mineadd:hydra_meteor_glow", flat(spot, R * 0.6 + i * 0.25), color(5), { size: R * 0.55 });
        for (const e of caught) if (isAlive(e)) fx(dim, P.bubble, center(e), color(5));
      });
      later(52, () => {
        cataclysm(dim, flat(spot, R * 0.6 + 2.5), R, color(5));
        for (const e of inside(enemies, spot, R + 2)) hit(e, 4 * power, head, DC.drowning);
      });
    });
    return true;
  } },
  { name: "Geyser", run(ctx) {
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const pts = enemies.filter((e) => isAlive(e)).slice(0, 4).map((e) => ({ ...e.location }));
    if (!pts.length) return false;
    while (pts.length < 6) pts.push(around(pts[0], 5 * A));
    // semburan air setinggi ~30 blok di bawah tiap pemain
    barrage(dim, pts, 5, 22, 1.8 * A, color(5), (p) => {
      geyserColumn(dim, p, 6 * SCALE, color(5));
      vanilla(dim, V.wind, flat(p, 0.5));
      playLayered(dim, ["random.splash", "item.trident.riptide_3", "random.explode"], p, 6, 0.5);
      shake(dim, p, 10 * A, 0.5, 0.6);
      scar(dim, p, 1.4 * A, "water", 0.7);
      for (const e of inside(enemies, p, 1.8 * A)) {
        hit(e, 6 * power, head, DC.drowning);
        safe("geyser", () => e.applyKnockback({ x: 0, z: 0 }, 2));
      }
    });
    return true;
  } },
];

// ---------------------------------------------------------------- 6 Umbra

const umbra = [
  { name: "Panggilan Bayangan", run(ctx) {
    const { hydra, head } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    const near = safe("vex count", () => dim.getEntities({ type: "minecraft:vex", location: c, maxDistance: 40 * A }).length) ?? 0;
    if (near >= 6) return false; // batas supaya tidak lag
    playLayered(dim, ["mob.evocation_illager.prepare_summon", "mob.wither.ambient"], c, 5, 0.5);
    for (let k = 0; k < 3; k++) {
      const p = localToWorld(c, hydra.body.getRotation().y, { x: (k - 1) * 3 * A, y: 3 * SCALE, z: 3 * SCALE });
      later(k * 6, () => {
        fx(dim, P.dread, p, DARK);
        fx(dim, P.runeTri, p, color(6));
        safe("vex", () => dim.spawnEntity("minecraft:vex", p));
      });
    }
    return true;
  } },
  { name: "Kutukan Kegelapan", run(ctx) {
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    playLayered(dim, ["mob.elderguardian.curse", "mob.warden.heartbeat", "mob.endermen.stare"], c, 6, 0.5);
    tinted(dim, P.runeBig, ground(c), color(6));
    for (const e of inside(enemies, c, 12 * A)) {
      fx(dim, P.dread, e.location, DARK);
      hit(e, 2 * power, head, DC.magic);
      safe("dark curse", () => {
        e.addEffect("darkness", 20 * 8, { amplifier: 0 });
        e.addEffect("weakness", 20 * 8, { amplifier: 1 });
        e.addEffect("slowness", 20 * 3, { amplifier: 0 });
      });
    }
    return true;
  } },
  { name: "Lubang Hitam", run(ctx) {
    const t = tgt(ctx);
    if (!t) return false;
    const { head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = flat(t.location, 2 * A);
    const R = 7 * A;
    playLayered(dim, ["mob.warden.sonic_charge", "portal.trigger"], c, 5, 0.4);
    repeat(15, 4, (i) => {
      fx(dim, P.vortex, c, color(6));
      fx(dim, P.dread, c, DARK);
      if (i % 3 === 0) fx(dim, P.charge, c, color(6));
      for (const e of inside(enemies, c, R)) {
        const pull = normalize(sub(c, e.location));
        safe("hole", () => e.applyKnockback({ x: pull.x * 0.7, z: pull.z * 0.7 }, 0.05));
      }
    });
    later(62, () => {
      vanilla(dim, V.sonic, c);
      blast(dim, t.location, 2 * A, color(6), "void");
      playLayered(dim, ["mob.warden.sonic_boom", "random.explode"], c, 6, 0.5);
      for (const e of inside(enemies, c, 2.5 * A)) hit(e, 12 * power, head, DC.magic);
    });
    return true;
  } },
  { name: "Hisap Jiwa", run(ctx) {
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const victims = inside(enemies, hydra.body.location, 12 * A);
    if (!victims.length) return false;
    playLayered(dim, ["mob.wither.ambient", "mob.warden.heartbeat"], head.location, 5, 0.5);
    let drained = 0;
    repeat(10, 6, () => {
      for (const e of victims) {
        if (!isAlive(e) || !isAlive(head)) continue;
        tintedLine(dim, P.soul, center(e), mouth(head, e), color(6), 2.5 * A);
        hit(e, 1.5 * power, head, DC.magic);
        drained += 1.5 * power;
      }
    });
    later(62, () => {
      // hasil hisapan menyembuhkan kepala yang paling terluka
      let worst;
      for (const hd of hydra.heads) if (isAlive(hd) && hd && (!worst || (health(hd)?.currentValue ?? 0) < (health(worst)?.currentValue ?? 0))) worst = hd;
      const hc = worst && health(worst);
      if (hc) safe("drain heal", () => hc.setCurrentValue(Math.min(hc.effectiveMax, hc.currentValue + drained * 3)));
    });
    return true;
  } },
  { name: "Hujan Kristal Hampa", run(ctx) {
    const { hydra, head, enemies, power } = ctx;
    const dim = head.dimension;
    const c = hydra.body.location;
    const pts = Array.from({ length: 14 }, () => around(c, 12 * A));
    for (const e of enemies.slice(0, 4)) if (isAlive(e)) pts.push({ ...e.location });
    playLayered(dim, ["mob.wither.spawn", "break.amethyst_cluster"], c, 6, 0.5);
    skyRain(dim, c, 12 * A, 3.5, color(6), "shard", 0.35);
    // kristal hampa raksasa jatuh tepat ke tiap pemain
    enemies.slice(0, 4).forEach((e, k) => {
      if (!isAlive(e)) return;
      const p = { ...e.location };
      later(10 + k * 8, () => {
        warn(dim, p, 4 * A, color(6));
        giantProjectile(dim, { x: p.x, y: p.y + 30 * A, z: p.z }, p, 24, 0, 1.4 * SCALE, color(6), "fire", () => {
          cataclysm(dim, p, 4 * A, color(6), "void");
          for (const v of within(enemies, p, 3 * A)) hit(v, 9 * power, head, DC.magic);
        });
      });
    });
    barrage(dim, pts, 2, 20, 1.2 * A, color(6), (p) => {
      fx(dim, P.spike, flat(p, 1.2 * A), color(6));
      fx(dim, P.shard, flat(p, 1), color(6));
      fx(dim, P.burst, flat(p, 0.5), color(6));
      playLayered(dim, ["break.amethyst_cluster"], p, 2, 0.7);
      scar(dim, p, 0.8 * A, "void", 0.7);
      for (const e of inside(enemies, p, 1.3 * A)) hit(e, 6 * power, head, DC.magic);
    });
    return true;
  } },
];

/** HEAD_SKILLS[slot] = 5 skill tambahan kepala itu. */
export const HEAD_SKILLS = [ignis, glacies, fulgur, venenum, terra, aqua, umbra];

// ---------------------------------------------------------------- tubuh

/** Skill tubuh. bodyAct dioper dari hydra.js supaya tidak ada import melingkar. */
export const BODY_SKILLS = [
  { name: "Lompatan Bumi", run(h, enemies, bodyAct) {
    const body = h.body;
    const dim = body.dimension;
    const t = enemies.find((e) => isAlive(e));
    if (!t) return false;
    bodyAct(h, ACT.leap, 68); // jongkok 1 dtk, melayang, mendarat di tick 45
    warn(dim, t.location, 4 * A, RED);
    playLayered(dim, ["mob.ravager.roar", "mob.enderdragon.flap"], body.location, 6, 0.5);
    later(20, () => {
      const d = normalize(sub(t.location, body.location));
      const dist = Math.min(distance(t.location, body.location), 40);
      safe("leap", () => body.applyImpulse({ x: d.x * dist * 0.09, y: 1.6, z: d.z * dist * 0.09 }));
    });
    later(45, () => {
      const c = body.location;
      blast(dim, c, 4 * A, EARTH, "crush");
      vanilla(dim, V.roar, flat(c, 1));
      playLayered(dim, ["mace.heavy_smash_ground", "random.explode", "mob.warden.dig"], c, 6, 0.4);
      shake(dim, c, 16 * A, 0.9, 1);
      for (const e of inside(enemies, c, 5 * A)) {
        hit(e, 12, body, DC.entityAttack);
        const away = normalize(sub(e.location, c));
        safe("kb", () => e.applyKnockback({ x: away.x * 2.6, z: away.z * 2.6 }, 1));
      }
    });
    return true;
  } },
  { name: "Ekor Berputar", run(h, enemies, bodyAct) {
    const body = h.body;
    const dim = body.dimension;
    playLayered(dim, ["mob.enderdragon.flap", "mob.ravager.roar"], body.location, 5, 0.6);
    warn(dim, body.location, 6 * A, RED);
    bodyAct(h, ACT.spin, 64);
    // badan benar-benar diputar satu putaran penuh (kepala ikut karena yaw kepala disamakan tiap tick di hydra.js)
    const yaw0 = body.getRotation().y;
    repeat(54, 1, (i) => safe("spin", () => body.setRotation({ x: 0, y: yaw0 + (i + 1) * (360 / 54) })), 10);
    // tiap 3 tick, ujung ekor (di belakang badan) menyapu; kena siapa pun dalam radius ekor
    const hitIds = new Set();
    repeat(18, 3, (i) => {
      const yaw = yaw0 + (i + 1) * 20;
      const tip = localToWorld(body.location, yaw, { x: 0, y: 1.5 * SCALE, z: -9 * SCALE });
      fx(dim, P.streak, tip, WHITE);
      fx(dim, P.dust, { x: tip.x, y: body.location.y + 0.4, z: tip.z }, EARTH);
      if (i % 4 === 0) playLayered(dim, ["mace.smash_air"], tip, 3, 0.5);
      for (const e of inside(enemies, tip, 3 * SCALE)) {
        if (hitIds.has(e.id)) continue;
        hitIds.add(e.id);
        hit(e, 10, body, DC.entityAttack);
        const away = normalize(sub(e.location, body.location));
        safe("kb", () => e.applyKnockback({ x: away.x * 3, z: away.z * 3 }, 0.8));
      }
    }, 10);
    return true;
  } },
  { name: "Raungan Pengusir", run(h, enemies, bodyAct) {
    const body = h.body;
    const dim = body.dimension;
    const c = body.location;
    bodyAct(h, ACT.rearRoar, 46);
    playLayered(dim, ["mob.enderdragon.growl", "mob.warden.roar", "mob.ravager.roar"], c, 7, 0.4);
    vanilla(dim, V.roar, flat(c, 2));
    vanilla(dim, V.sonic, flat(c, 3 * SCALE));
    shake(dim, c, 20 * A, 0.7, 1.2);
    ringWave(dim, c, 9 * A, 6, 2, color(6), enemies, (e) => {
      hit(e, 4, body, DC.sonicBoom);
      const away = normalize(sub(e.location, c));
      safe("fear", () => {
        e.applyKnockback({ x: away.x * 3.2, z: away.z * 3.2 }, 0.6);
        e.addEffect("slowness", 60, { amplifier: 1 });
        e.addEffect("weakness", 100, { amplifier: 0 });
      });
    }, P.ring);
    return true;
  } },
  { name: "Hentakan Beruntun", run(h, enemies, bodyAct) {
    const body = h.body;
    const dim = body.dimension;
    bodyAct(h, ACT.stompChain, 72); // kiri, kanan, lalu keduanya; tiap hentakan 24 tick, kaki turun di tick ke-9
    for (let k = 0; k < 3; k++) {
      later(k * 24, () => {
        playLayered(dim, ["mob.ravager.roar"], body.location, 4, 0.6 + k * 0.1);
      });
      later(k * 24 + 9, () => {
        const c = body.location;
        blast(dim, c, 3 * A, EARTH, k === 2 ? "crush" : undefined);
        playLayered(dim, ["mace.heavy_smash_ground", "random.explode"], c, 5, 0.5);
        ringWave(dim, c, (5 + k * 2) * A, 5, 1, EARTH, enemies, (e) => {
          hit(e, 6 + k * 2, body, DC.entityAttack);
          safe("up", () => e.applyKnockback({ x: 0, z: 0 }, 0.8));
        }, P.dust);
      });
    }
    return true;
  } },
  { name: "Duri Punggung", run(h, enemies, bodyAct) {
    const body = h.body;
    const dim = body.dimension;
    const c = body.location;
    bodyAct(h, ACT.spikeArch, 34);
    playLayered(dim, ["break.amethyst_cluster", "mob.wither.shoot"], c, 6, 0.5);
    const back = flat(c, 5 * SCALE);
    repeat(6, 2, () => fx(dim, P.shard, back, color(6)));
    const pts = Array.from({ length: 12 }, () => around(c, 10 * A));
    for (const e of enemies.slice(0, 4)) if (isAlive(e)) pts.push({ ...e.location });
    barrage(dim, pts, 1, 22, 1 * A, color(6), (p) => {
      projectile(dim, back, flat(p, 0.5), 1, 0, () => {}, () => {});
      fx(dim, P.spike, flat(p, 1.2 * A), color(6));
      fx(dim, P.burst, flat(p, 0.5), color(6));
      playLayered(dim, ["break.amethyst_cluster"], p, 2, 0.8);
      for (const e of inside(enemies, p, 1.2 * A)) hit(e, 6, body, DC.projectile);
    });
    return true;
  } },
];



/**
 * Gaya gerak kepala saat merapal skill khusus (property mineadd:style):
 * 1 semburan (rahang menganga lama, leher menyapu), 2 panggil langit (kepala mendongak),
 * 3 hantam tanah (angkat lalu hantam), 4 lempar/ludah (sentakan cepat), 5 kanal (leher melingkar).
 */
export const STYLE = {
  "Hujan Meteor": 2, "Lautan Api": 3, "Pilar Api": 2, "Bola Api Raksasa": 4, "Napas Neraka": 1, "Hujan Bara": 2,
  "Penjara Es": 5, "Hujan Es": 2, "Tombak Es": 4, "Badai Salju": 5, "Dinding Es": 3, "Napas Beku": 1,
  "Rantai Petir": 4, "Bola Plasma": 4, "Jaring Petir": 5, "Petir Berjalan": 3, "Medan Statis": 5, "Halilintar": 2,
  "Rawa Busuk": 3, "Ludah Asam": 4, "Kabut Racun": 1, "Duri Racun": 3, "Kutukan Busuk": 5, "Telur Racun": 4,
  "Pilar Bumi": 3, "Gempa": 3, "Batu Raksasa": 4, "Retakan Bumi": 3, "Kulit Batu": 2, "Longsoran": 3,
  "Pusaran": 5, "Tsunami": 3, "Peluru Air": 4, "Penyembuhan Massal": 2, "Gelembung Penjara": 5, "Geyser": 3,
  "Tatapan Kehampaan": 1, "Panggilan Bayangan": 2, "Kutukan Kegelapan": 5, "Lubang Hitam": 5, "Hisap Jiwa": 1, "Hujan Kristal Hampa": 2,
};
/** Gaya 1 dan 5 ditahan lebih lama (tick tambahan setelah sihir keluar). */
export const STYLE_HOLD = [25, 45, 30, 25, 20, 45];
