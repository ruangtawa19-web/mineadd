// Mekanik pertarungan tambahan: gigitan menukik + titik lemah, serangan tubuh, dan fase.
import { EntityDamageCause, system } from "@minecraft/server";
import { ACT, CORE_SLOT, HEADS, IDS, PARTICLES as P, PROP, SCALE, VANILLA as V } from "./config.js";
import { DIVE, DIVE_TICKS } from "./dive.js";
import { FX } from "./spells.js";
import { scar } from "./scar.js";
import { add, distance, headAt, isAlive, localToWorld, normalize, playLayered, rand, safe, scale, shake, sub, tinted, tintedRing, vanilla, yawTo } from "./util.js";

/**
 * @typedef {import("@minecraft/server").Entity} Entity
 */

/** Faktor area di sekitar pemain (sama dengan spells.js). */
const A = SCALE * 0.7;
const WHITE = { red: 1, green: 1, blue: 1, alpha: 1 };
const EARTH = { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 };

export const BITE_RADIUS = 2.4 * A;
/** Kerusakan ke titik lemah dikali ini sebelum diteruskan ke kepala. */
const WEAKPOINT_BONUS = 1.5;
/** Pasangan kombo di fase 2+: setelah kepala kiri merapal, kepala kanan menyusul. */
const COMBO = { 1: 2, 0: 3, 4: 0, 5: 1 };

/** id titik lemah -> { bodyId, slot } */
export const weakpoints = new Map();

function hit(e, amount, source, cause = EntityDamageCause.entityAttack) {
  if (!isAlive(e)) return;
  safe("damage", () => e.applyDamage(amount, { cause, damagingEntity: source }));
}

const flatDist = (a, b) => Math.hypot(a.x - b.x, a.z - b.z);

/** Posisi dunia -> ruang tubuh (x = kiri, z = depan), kebalikan localToWorld. */
export function toLocal(body, p) {
  const t = (body.getRotation().y * Math.PI) / 180;
  const d = { x: p.x - body.location.x, z: p.z - body.location.z };
  return { x: d.x * Math.cos(t) + d.z * Math.sin(t), y: p.y - body.location.y, z: -d.x * Math.sin(t) + d.z * Math.cos(t) };
}

/** Animasi reaksi tubuh (lihat ACT). Kembali ke 0 setelah `ticks`. */
export function bodyAct(h, kind, ticks) {
  // animasi skill tubuh (6..10) tidak boleh dipotong raung/hentak biasa dari kepala; tumbang tetap menang
  if (kind >= 6) h.actLock = system.currentTick + ticks;
  else if (kind !== ACT.collapse && (h.actLock ?? 0) > system.currentTick) return;
  const token = (h.actToken = (h.actToken ?? 0) + 1);
  safe("act", () => h.body.setProperty(PROP.act, kind));
  system.runTimeout(() => {
    if (h.actToken !== token || !isAlive(h.body)) return;
    safe("act off", () => h.body.setProperty(PROP.act, ACT.none));
  }, ticks);
}

export function initBattle(h) {
  h.diving = [0, 0, 0, 0, 0, 0, 0];
  h.diveCd = [60, 90, 120, 150, 180, 210, 240];
  h.bodyCd = 80;
  h.charging = 0;
  h.phase = h.state.phase ?? 1;
}

// ---------------------------------------------------------------- gigitan menukik

function divePoint(h, s) {
  return localToWorld(h.body.location, h.body.getRotation().y, DIVE[s]);
}

/** Mulai gigitan menukik kalau ada musuh di dekat titik jatuh kepala ini. */
export function tryDive(h, s, head, enemies) {
  if (h.diving[s] > 0 || h.diveCd[s] > 0) return false;
  if (s === CORE_SLOT && !h.state.coreExposed) return false;
  const point = divePoint(h, s);
  const victim = enemies.find((e) => isAlive(e) && flatDist(e.location, point) < BITE_RADIUS + 4 && Math.abs(e.location.y - h.body.location.y) < 4 * SCALE);
  if (!victim) return false;
  const dim = head.dimension;
  const ground = { x: point.x, y: h.body.location.y + 0.06, z: point.z };
  h.diving[s] = DIVE_TICKS;
  h.diveCd[s] = Math.floor(rand(200, 300));
  h.lastLook[s] = -1;
  safe("dive on", () => {
    head.setProperty(PROP.dive, true);
    head.setProperty(PROP.yaw, 0);
    head.setProperty(PROP.pitch, 0);
  });
  // tanda bahaya di tanah: pemain punya 0,6 detik untuk minggir
  tinted(dim, P.rune, ground, HEADS[s].color);
  tinted(dim, P.runeTri, { x: point.x, y: point.y + 2, z: point.z }, HEADS[s].color);
  playLayered(dim, ["mob.ravager.roar"], headAt(head), 3, 1.2);
  system.runTimeout(() => safe("bite", () => bite(h, s, head, point, ground)), 12);
  return true;
}

function bite(h, s, head, point, ground) {
  if (!isAlive(head) || !isAlive(h.body)) return;
  const dim = head.dimension;
  playLayered(dim, ["mob.ravager.bite", "random.anvil_land", "mace.smash_ground"], point, 3, 0.7);
  vanilla(dim, V.boom, ground);
  vanilla(dim, V.crit, point);
  shake(dim, point, 10 * A, 0.45, 0.5);
  tinted(dim, P.dread, ground, { red: 0.1, green: 0.05, blue: 0.12, alpha: 1 });
  scar(dim, ground, BITE_RADIUS, "crush", 0.6);
  tinted(dim, P.crack, ground, EARTH);
  tinted(dim, P.dust, { ...ground, y: ground.y + 0.3 }, EARTH);
  tinted(dim, P.rock, { ...ground, y: ground.y + 0.5 }, EARTH);
  tinted(dim, P.burst, point, HEADS[s].color);
  tinted(dim, P.streak, point, HEADS[s].color);
  for (const e of h.lastEnemies ?? []) {
    if (!isAlive(e) || flatDist(e.location, point) > BITE_RADIUS) continue;
    hit(e, 9 * (1 + 0.1 * (h.phase - 1)), head);
    const away = normalize(sub(e.location, h.body.location));
    safe("kb", () => e.applyKnockback({ x: away.x * 1.4, z: away.z * 1.4 }, 0.5));
  }
  // titik lemah: kepala tertahan di tanah sampai detik 2,6
  const wp = safe("wp", () => dim.spawnEntity(IDS.weakpoint, { x: point.x, y: point.y - 0.85 * SCALE, z: point.z }));
  if (wp) {
    weakpoints.set(wp.id, { bodyId: h.body.id, slot: s });
    wp.nameTag = `§e${HEADS[s].name} — tebas sekarang!`;
    system.runTimeout(() => {
      weakpoints.delete(wp.id);
      if (isAlive(wp)) safe("wp remove", () => wp.remove());
    }, 40);
  }
}

/** Dipanggil tiap think. Mengembalikan true kalau kepala sedang menukik (jangan merapal/menoleh). */
export function tickDive(h, s, head, dt) {
  h.diveCd[s] -= dt;
  if (h.diving[s] <= 0) return false;
  h.diving[s] -= dt;
  if (h.diving[s] <= 0) safe("dive off", () => head.setProperty(PROP.dive, false));
  return true;
}

/** Kerusakan ke titik lemah diteruskan ke kepalanya (x1,5). */
export function onWeakpointHurt(hydras, wp, damage, source) {
  const info = weakpoints.get(wp.id);
  safe("wp heal", () => /** @type {any} */ (wp.getComponent("minecraft:health"))?.resetToMaxValue());
  if (!info) return;
  const h = hydras.get(info.bodyId);
  const head = h?.heads[info.slot];
  if (!h || !isAlive(head) || !head) return;
  hit(head, damage * WEAKPOINT_BONUS, source);
  tinted(wp.dimension, P.burst, { x: wp.location.x, y: wp.location.y + 0.85 * SCALE, z: wp.location.z }, { red: 0.45, green: 0.02, blue: 0.05, alpha: 1 });
}

// ---------------------------------------------------------------- serangan tubuh

export function bodyAttacks(h, enemies, dt) {
  const body = h.body;
  const dim = body.dimension;
  if (h.charging > 0) return chargeTick(h, enemies);
  h.bodyCd -= dt;
  if (h.bodyCd > 0 || (h.actLock ?? 0) > system.currentTick) return; // sedang memakai skill tubuh
  const near = enemies.filter((e) => isAlive(e)).map((e) => ({ e, l: toLocal(body, e.location) }));

  // hentakan: musuh di bawah perut / di antara kaki
  const under = near.filter(({ l }) => Math.hypot(l.x, l.z) < 6 * SCALE && l.y < 4 * SCALE);
  if (under.length) {
    h.bodyCd = 120;
    bodyAct(h, ACT.stomp, 22);
    playLayered(dim, ["mob.ravager.roar"], body.location, 4, 0.6);
    system.runTimeout(() => {
      if (!isAlive(body)) return;
      const c = body.location;
      playLayered(dim, ["mace.heavy_smash_ground", "random.explode"], c, 5, 0.5);
      vanilla(dim, V.roar, { x: c.x, y: c.y + 1, z: c.z });
      for (let k = 0; k < 4; k++) vanilla(dim, V.boom, localToWorld(c, body.getRotation().y, { x: (k % 2 ? 1 : -1) * 3 * SCALE, y: 0.5, z: (k < 2 ? 1 : -1) * 3 * SCALE }));
      shake(dim, c, 12 * SCALE, 0.8, 0.8);
      tinted(dim, P.dread, { x: c.x, y: c.y + 0.5, z: c.z }, EARTH);
      scar(dim, c, 12, "crush", 0.45);
      tinted(dim, P.shockwave, { x: c.x, y: c.y + 0.3, z: c.z }, EARTH);
      tinted(dim, P.crack, { x: c.x, y: c.y + 0.06, z: c.z }, EARTH);
      tintedRing(dim, P.dust, { x: c.x, y: c.y + 0.3, z: c.z }, 4 * SCALE, EARTH, 14);
      for (const { e } of under) {
        if (!isAlive(e)) continue;
        hit(e, 8, body);
        const away = normalize(sub(e.location, c));
        safe("kb", () => e.applyKnockback({ x: away.x * 2.5, z: away.z * 2.5 }, 1.1));
      }
    }, 9);
    return;
  }

  // sapuan ekor: musuh di belakang
  const behind = near.filter(({ l }) => l.z < -3 * SCALE && Math.hypot(l.x, l.z) < 16 * SCALE);
  if (behind.length) {
    h.bodyCd = 140;
    bodyAct(h, ACT.tailSweep, 28);
    playLayered(dim, ["mob.enderdragon.flap", "mace.smash_air"], body.location, 4, 0.6);
    system.runTimeout(() => {
      if (!isAlive(body)) return;
      const tip = localToWorld(body.location, body.getRotation().y, { x: 0, y: 2 * SCALE, z: -10 * SCALE });
      tinted(dim, P.streak, tip, WHITE);
      vanilla(dim, V.wind, { x: tip.x, y: body.location.y + 1, z: tip.z });
      shake(dim, tip, 8 * SCALE, 0.4, 0.4);
      tinted(dim, P.dust, { x: tip.x, y: body.location.y + 0.4, z: tip.z }, EARTH);
      for (const e of enemies) {
        if (!isAlive(e)) continue;
        const l = toLocal(body, e.location);
        if (l.z > -1 * SCALE || Math.hypot(l.x, l.z) > 15 * SCALE) continue;
        hit(e, 10, body);
        const side = l.x >= 0 ? 1 : -1;
        const push = localToWorld({ x: 0, y: 0, z: 0 }, body.getRotation().y, { x: side * 3, y: 0, z: -1 });
        safe("kb", () => e.applyKnockback({ x: push.x, z: push.z }, 0.7));
      }
    }, 11);
    return;
  }

  // serudukan (fase 2+): musuh jauh di depan
  if (h.phase >= 2) {
    const ahead = near.find(({ l }) => l.z > 8 * SCALE && Math.abs(l.x) < 8 * SCALE && Math.hypot(l.x, l.z) < 70);
    if (ahead) {
      h.bodyCd = 400;
      safe("face", () => body.setRotation({ x: 0, y: yawTo(body.location, ahead.e.location) }));
      bodyAct(h, ACT.roar, 24);
      playLayered(dim, ["mob.ravager.roar", "mob.enderdragon.growl"], body.location, 5, 0.6);
      h.chargeHit = new Set();
      system.runTimeout(() => (h.charging = 30), 20);
    }
  }
}

function chargeTick(h, enemies) {
  const body = h.body;
  const dim = body.dimension;
  h.charging -= 5;
  const yaw = body.getRotation().y;
  const fwd = localToWorld({ x: 0, y: 0, z: 0 }, yaw, { x: 0, y: 0, z: 1 });
  // think berjalan tiap 5 tick: dorong 5 kali sekaligus supaya rata
  for (let i = 0; i < 5; i++) system.runTimeout(() => isAlive(body) && safe("impulse", () => body.applyImpulse(scale(fwd, 0.22))), i);
  const front = localToWorld(body.location, yaw, { x: 0, y: 0, z: 5.5 * SCALE });
  tinted(dim, P.dust, { x: front.x, y: body.location.y + 0.4, z: front.z }, EARTH);
  playLayered(dim, ["mob.ravager.step"], body.location, 3, 0.5);
  shake(dim, body.location, 10 * SCALE, 0.25, 0.3);
  for (const e of enemies) {
    if (!isAlive(e) || h.chargeHit.has(e.id) || flatDist(e.location, front) > 6 * SCALE) continue;
    h.chargeHit.add(e.id);
    hit(e, 14, body);
    const away = add(scale(fwd, 1), { x: 0, y: 0, z: 0 });
    safe("kb", () => e.applyKnockback({ x: away.x * 3.5, z: away.z * 3.5 }, 0.9));
    playLayered(dim, ["random.explode"], e.location, 2, 0.8);
    vanilla(dim, V.boom, e.location);
    shake(dim, e.location, 6, 0.6, 0.5);
  }
}

// ---------------------------------------------------------------- fase

/** Fase 1 normal, 2 setelah 3 kepala luar hilang, 3 saat Umbra terbuka. Mengembalikan pengali cooldown. */
export function updatePhase(h, outerGone, onChange) {
  let p = 1;
  if (outerGone >= 3) p = 2;
  if (h.state.coreExposed) p = 3;
  if (p > h.phase) {
    h.phase = p;
    h.state.phase = p;
    onChange(p);
  }
  return h.phase === 3 ? 0.7 : h.phase === 2 ? 0.8 : 1;
}

/** Di fase 2+, setelah kepala `s` merapal, pasangannya menyusul. */
export function comboFollow(h, s, wait) {
  if (h.phase < 2) return;
  const p = COMBO[s];
  if (p === undefined || !isAlive(h.heads[p]) || h.diving[p] > 0) return;
  h.cd[p] = Math.min(h.cd[p], wait + 8);
}
