import { GameMode, MolangVariableMap, Player } from "@minecraft/server";
import { HEAD_OFF, IDS } from "./config.js";

/**
 * Kualitas efek. "ultra" (bawaan) menambah lapisan partikel di tiap benturan, rapal, dan tanda bahaya.
 * "normal" untuk HP yang berat: /scriptevent mineadd:hydra_fx normal (kembali: ... ultra). Disimpan di dunia.
 */
export const FXQ = { ultra: true };

export const add = (a, b) => ({ x: a.x + b.x, y: a.y + b.y, z: a.z + b.z });
export const sub = (a, b) => ({ x: a.x - b.x, y: a.y - b.y, z: a.z - b.z });
export const scale = (v, s) => ({ x: v.x * s, y: v.y * s, z: v.z * s });
export const length = (v) => Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
export const distance = (a, b) => length(sub(a, b));
export function normalize(v) {
  const len = length(v);
  return len === 0 ? { x: 0, y: 0, z: 0 } : scale(v, 1 / len);
}
export const dot = (a, b) => a.x * b.x + a.y * b.y + a.z * b.z;
export const clamp = (v, lo, hi) => Math.max(lo, Math.min(hi, v));
export const rand = (lo, hi) => lo + Math.random() * (hi - lo);

/** Titik tengah badan entity (bukan kaki). */
export function center(entity) {
  const l = entity.location;
  return { x: l.x, y: l.y + 0.9, z: l.z };
}

/** Ubah offset lokal (x = kiri, z = depan) jadi posisi dunia, mengikuti arah hadap tubuh. */
/** Posisi kepala Hydra yang sebenarnya (entity kepala dipasang di pangkal lehernya). */
export function headAt(head) {
  const slot = /** @type {number} */ (head.getProperty("mineadd:slot") ?? 0);
  return localToWorld(head.location, head.getRotation().y, HEAD_OFF[slot] ?? HEAD_OFF[0]);
}

export function localToWorld(origin, yawDeg, offset) {
  const t = (yawDeg * Math.PI) / 180;
  const fwd = { x: -Math.sin(t), z: Math.cos(t) };
  const left = { x: Math.cos(t), z: Math.sin(t) };
  return {
    x: origin.x + offset.x * left.x + offset.z * fwd.x,
    y: origin.y + offset.y,
    z: origin.z + offset.x * left.z + offset.z * fwd.z,
  };
}

/** Sudut yaw Minecraft (derajat) dari a menghadap b. */
export function yawTo(a, b) {
  return (Math.atan2(-(b.x - a.x), b.z - a.z) * 180) / Math.PI;
}

/** Sudut pitch Minecraft (positif = menunduk) dari a ke b. */
export function pitchTo(a, b) {
  const dx = b.x - a.x;
  const dz = b.z - a.z;
  return (-Math.atan2(b.y - a.y, Math.sqrt(dx * dx + dz * dz)) * 180) / Math.PI;
}

export function wrapDeg(d) {
  let r = d % 360;
  if (r > 180) r -= 360;
  if (r < -180) r += 360;
  return r;
}

export function isAlive(entity) {
  return !!entity && entity.isValid;
}

export function health(entity) {
  return /** @type {import("@minecraft/server").EntityHealthComponent | undefined} */ (
    entity.getComponent("minecraft:health")
  );
}

export function hpRatio(entity) {
  const h = health(entity);
  if (!h) return 1;
  return h.currentValue / Math.max(1, h.effectiveMax);
}

/** Target sah: pemain survival/adventure, atau entity yang pernah melukai hydra. */
export function isValidTarget(entity, threat) {
  if (!isAlive(entity)) return false;
  if (entity instanceof Player) {
    const mode = entity.getGameMode();
    return mode === GameMode.Survival || mode === GameMode.Adventure;
  }
  if (entity.typeId === IDS.body || entity.typeId === IDS.head) return false;
  return threat.has(entity.id);
}

export function playLayered(dimension, ids, location, volume = 1, pitch = 1) {
  for (const id of ids) {
    try {
      dimension.playSound(id, location, { volume, pitch: pitch * (0.92 + Math.random() * 0.16) });
    } catch {
      // sound tidak ada di versi game ini: abaikan
    }
  }
}

/** Partikel berwarna. Warna dikirim lewat variable.color ke file partikel. */
export function tinted(dimension, id, location, color) {
  try {
    const vars = new MolangVariableMap();
    vars.setColorRGBA("variable.color", color);
    dimension.spawnParticle(id, location, vars);
  } catch {
    // chunk belum ter-load: aman diabaikan
  }
}

/** Partikel berwarna dengan arah (variable.dir), untuk semburan memanjang seperti hydra_jet. */
export function tintedDir(dimension, id, location, color, dir) {
  try {
    const vars = new MolangVariableMap();
    vars.setColorRGBA("variable.color", color);
    vars.setVector3("variable.dir", dir);
    dimension.spawnParticle(id, location, vars);
  } catch {
    // chunk belum ter-load: aman diabaikan
  }
}

/** Garis partikel. Jumlah titik dibatasi 40 supaya garis panjang (kepala setinggi 60 blok) tidak bikin lag. */
export function tintedLine(dimension, id, a, b, color, step = 0.7) {
  const dir = sub(b, a);
  const len = length(dir);
  step = Math.max(step, len / 40);
  const n = normalize(dir);
  for (let d = 0; d <= len; d += step) tinted(dimension, id, add(a, scale(n, d)), color);
}

export function tintedRing(dimension, id, c, radius, color, count = 16) {
  for (let i = 0; i < count; i++) {
    const t = (i / count) * Math.PI * 2;
    tinted(dimension, id, { x: c.x + Math.cos(t) * radius, y: c.y, z: c.z + Math.sin(t) * radius }, color);
  }
}

/** Beberapa partikel sekaligus di sekitar satu titik, diacak dalam radius r. */
export function tintedScatter(dimension, id, c, r, color, count) {
  for (let i = 0; i < count; i++) {
    tinted(dimension, id, { x: c.x + (Math.random() * 2 - 1) * r, y: c.y + (Math.random() * 2 - 1) * r, z: c.z + (Math.random() * 2 - 1) * r }, color);
  }
}

export function actionBar(dimension, location, text, range = 48) {
  for (const p of dimension.getPlayers({ location, maxDistance: range })) {
    try {
      p.onScreenDisplay.setActionBar(text);
    } catch {
      // pemain keluar di tengah jalan
    }
  }
}

export function safe(label, fn) {
  try {
    return fn();
  } catch (e) {
    console.warn(`[hydra] ${label}: ${e}`);
    return undefined;
  }
}

/** Partikel vanilla (ID sudah dicek ke bedrock-samples). Tidak diwarnai. */
export function vanilla(dimension, id, location) {
  try {
    dimension.spawnParticle(id, location);
  } catch {
    // di luar chunk termuat: abaikan
  }
}

/** Guncang kamera pemain di sekitar titik; makin dekat makin kuat. */
export function shake(dimension, location, radius, intensity, seconds = 0.5) {
  let players = [];
  try {
    players = dimension.getPlayers({ location, maxDistance: radius });
  } catch {
    return;
  }
  for (const p of players) {
    const k = 1 - Math.min(1, Math.hypot(p.location.x - location.x, p.location.z - location.z) / radius) * 0.7;
    const v = Math.max(0.05, Math.min(1, intensity * k)).toFixed(2);
    try {
      p.runCommand(`camerashake add @s ${v} ${seconds} positional`);
    } catch {
      // perintah gagal: abaikan
    }
  }
}
