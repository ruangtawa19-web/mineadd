import { EntityDamageCause, system } from "@minecraft/server";
import { HEADS, PARTICLES, SFX } from "./config.js";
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
} from "./util.js";

/**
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

function hit(target, amount, source, cause = EntityDamageCause.entityAttack) {
  if (!isAlive(target)) return;
  safe("damage", () => target.applyDamage(amount, { cause, damagingEntity: source }));
}

function mouth(head) {
  const l = head.location;
  const v = head.getViewDirection();
  return { x: l.x + v.x * 0.9, y: l.y + 0.6, z: l.z + v.z * 0.9 };
}

function later(ticks, fn) {
  system.runTimeout(() => safe("spell delay", fn), ticks);
}

const color = (slot) => HEADS[slot].color;

/** 0 Ignis: semburan api berbentuk kerucut. */
function fireBreath(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target) return false;
  const dim = head.dimension;
  const from = mouth(head);
  const dir = normalize(sub(center(target), from));
  playLayered(dim, SFX.fire, from, 2.5, 0.7);
  for (let wave = 0; wave < 3; wave++) {
    later(wave * 4, () => {
      for (let d = 1; d <= 11; d += 0.8) {
        const spread = d * 0.18;
        const p = add(from, scale(dir, d));
        tinted(dim, PARTICLES.spark, { x: p.x + rand(-spread, spread), y: p.y + rand(-spread, spread), z: p.z + rand(-spread, spread) }, color(slot));
      }
      tinted(dim, PARTICLES.burst, add(from, scale(dir, 11)), color(slot));
    });
  }
  for (const e of enemies) {
    const to = sub(center(e), from);
    const d = Math.sqrt(dot(to, to));
    if (d > 11.5) continue;
    if (dot(normalize(to), dir) < 0.9) continue; // di luar kerucut ±25°
    hit(e, 6 * power, head, EntityDamageCause.fire);
    safe("fire", () => e.setOnFire(4, true));
  }
  return true;
}

/** 1 Glacies: duri es muncul di bawah target setelah peringatan singkat. Bisa dihindari. */
function iceSpike(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target) return false;
  const dim = head.dimension;
  const spot = { ...target.location };
  tintedRing(dim, PARTICLES.spark, { x: spot.x, y: spot.y + 0.1, z: spot.z }, 2.2, color(slot), 18);
  playLayered(dim, ["block.amethyst_block.chime"], spot, 2, 0.6);
  later(12, () => {
    playLayered(dim, SFX.ice, spot, 2.5, 0.8);
    for (let y = 0; y < 3; y += 0.4) tinted(dim, PARTICLES.burst, { x: spot.x, y: spot.y + y, z: spot.z }, color(slot));
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > 2.5) continue;
      hit(e, 5 * power, head, EntityDamageCause.freezing);
      safe("ice", () => {
        e.addEffect("slowness", 100, { amplifier: 2 });
        e.addEffect("mining_fatigue", 100, { amplifier: 1 });
      });
    }
  });
  return true;
}

/** 2 Fulgur: tandai titik, 1 detik kemudian petir jatuh. Pemain yang lincah bisa kabur. */
function lightning(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target) return false;
  const dim = head.dimension;
  const spot = { ...target.location };
  playLayered(dim, SFX.thunderWarn, spot, 2, 1.6);
  for (let i = 0; i < 4; i++) later(i * 5, () => tintedRing(dim, PARTICLES.spark, { x: spot.x, y: spot.y + 0.1, z: spot.z }, 2.5 - i * 0.5, color(slot), 14));
  later(20, () => {
    tintedLine(dim, PARTICLES.spark, { x: spot.x, y: spot.y + 14, z: spot.z }, spot, color(slot), 0.5);
    tinted(dim, PARTICLES.burst, spot, color(slot));
    playLayered(dim, SFX.thunder, spot, 4, 1);
    for (const e of enemies) {
      if (!isAlive(e) || distance(e.location, spot) > 2.8) continue;
      hit(e, 9 * power, head, EntityDamageCause.lightning);
    }
  });
  return true;
}

/** 3 Venenum: bola racun dilempar, lalu jadi awan beracun 3 detik. */
function poisonCloud(ctx) {
  const { head, target, enemies, power, slot } = ctx;
  if (!target) return false;
  const dim = head.dimension;
  const from = mouth(head);
  const spot = { ...target.location };
  playLayered(dim, SFX.poison, from, 2, 0.6);
  // lintasan melengkung
  for (let i = 0; i <= 10; i++) {
    later(i, () => {
      const t = i / 10;
      const p = add(from, scale(sub(spot, from), t));
      tinted(dim, PARTICLES.spark, { x: p.x, y: p.y + Math.sin(t * Math.PI) * 3, z: p.z }, color(slot));
    });
  }
  for (let pulse = 0; pulse < 3; pulse++) {
    later(10 + pulse * 20, () => {
      for (let i = 0; i < 8; i++) tinted(dim, PARTICLES.mist, { x: spot.x + rand(-2.5, 2.5), y: spot.y + rand(0, 1.2), z: spot.z + rand(-2.5, 2.5) }, color(slot));
      for (const e of enemies) {
        if (!isAlive(e) || distance(e.location, spot) > 3.2) continue;
        hit(e, 2 * power, head, EntityDamageCause.magic);
        safe("poison", () => {
          e.addEffect("poison", 80, { amplifier: 1 });
          e.addEffect("nausea", 120, { amplifier: 0 });
        });
      }
    });
  }
  return true;
}

/** 4 Terra: kalau ada yang terlalu dekat tubuh -> hantaman tanah. Kalau tidak -> lempar batu ke yang terjauh. */
function earth(ctx) {
  const { hydra, head, enemies, power, slot } = ctx;
  const dim = head.dimension;
  const body = hydra.body;
  const near = enemies.filter((e) => isAlive(e) && distance(e.location, body.location) < 7);
  if (near.length > 0) {
    const c = body.location;
    playLayered(dim, SFX.slam, c, 3, 0.6);
    for (let r = 1; r <= 7; r += 1.5) later(r, () => tintedRing(dim, PARTICLES.burst, { x: c.x, y: c.y + 0.2, z: c.z }, r, color(slot), 10 + r * 3));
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
  const from = mouth(head);
  const to = center(far);
  tintedLine(dim, PARTICLES.burst, from, to, color(slot), 1.2);
  playLayered(dim, ["mob.irongolem.throw", "dig.stone"], from, 2, 0.7);
  later(6, () => {
    if (!isAlive(far)) return;
    hit(far, 6 * power, head, EntityDamageCause.projectile);
    const away = normalize(sub(far.location, head.location));
    safe("knockback", () => far.applyKnockback({ x: away.x * 1.2, z: away.z * 1.2 }, 0.3));
  });
  return true;
}

/** 5 Aqua: sembuhkan kepala lain yang terluka. Kalau semua sehat, semprotan air. */
function water(ctx) {
  const { hydra, head, target, power, slot } = ctx;
  const dim = head.dimension;
  /** @type {Entity | undefined} */
  let weakest;
  for (const h of hydra.heads) {
    if (!isAlive(h)) continue;
    if (!weakest || hpRatio(h) < hpRatio(weakest)) weakest = h;
  }
  if (weakest && hpRatio(weakest) < 0.6) {
    const hc = health(weakest);
    if (hc) safe("heal", () => hc.setCurrentValue(Math.min(hc.effectiveMax, hc.currentValue + 30 * power)));
    tintedLine(dim, PARTICLES.spark, mouth(head), center(weakest), color(slot), 0.4);
    tinted(dim, PARTICLES.burst, center(weakest), color(slot));
    playLayered(dim, SFX.heal, weakest.location, 2, 1.2);
    return true;
  }
  if (!target) return false;
  const from = mouth(head);
  tintedLine(dim, PARTICLES.mist, from, center(target), color(slot), 0.5);
  playLayered(dim, SFX.water, from, 2, 0.8);
  hit(target, 4 * power, head, EntityDamageCause.drowning);
  const away = normalize(sub(target.location, head.location));
  safe("knockback", () => target.applyKnockback({ x: away.x * 1.6, z: away.z * 1.6 }, 0.4));
  safe("extinguish", () => target.extinguishFire(false));
  return true;
}

/** 6 Umbra: denyut kegelapan ke semua musuh di sekitar tubuh. */
function voidPulse(ctx) {
  const { hydra, head, enemies, power, slot } = ctx;
  const dim = head.dimension;
  const c = hydra.body.location;
  playLayered(dim, SFX.void, c, 3, 0.7);
  for (let r = 2; r <= 14; r += 3) later(r / 2, () => tintedRing(dim, PARTICLES.mist, { x: c.x, y: c.y + 1, z: c.z }, r, color(slot), 12 + r * 2));
  let any = false;
  for (const e of enemies) {
    if (!isAlive(e) || distance(e.location, c) > 14) continue;
    any = true;
    hit(e, 5 * power, head, EntityDamageCause.magic);
    safe("void", () => {
      e.addEffect("darkness", 120, { amplifier: 0 });
      e.addEffect("wither", 60, { amplifier: 0 });
    });
  }
  return any;
}

export const SPELLS = [fireBreath, iceSpike, lightning, poisonCloud, earth, water, voidPulse];

/** Ultimate Kepala Abadi: semua kepala yang tersisa menyerang serentak. */
export function sevenfoldRoar(hydra, enemies) {
  const body = hydra.body;
  const dim = body.dimension;
  const c = body.location;
  playLayered(dim, SFX.ultimate, c, 5, 0.6);
  for (const e of enemies) {
    if (!isAlive(e) || distance(e.location, c) > 30) continue;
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
  for (let i = 0; i < 6; i++) later(i * 3, () => tintedRing(dim, PARTICLES.burst, { x: c.x, y: c.y + 6, z: c.z }, 3 + i * 2, HEADS[6].color, 24));
}
