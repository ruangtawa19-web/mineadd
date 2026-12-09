import { world } from "@minecraft/server";

export const OVERWORLD_ID = "minecraft:overworld";

export function overworld() {
  return world.getDimension(OVERWORLD_ID);
}

export function add(a, b) {
  return { x: a.x + b.x, y: a.y + b.y, z: a.z + b.z };
}

export function sub(a, b) {
  return { x: a.x - b.x, y: a.y - b.y, z: a.z - b.z };
}

export function scale(v, s) {
  return { x: v.x * s, y: v.y * s, z: v.z * s };
}

export function length(v) {
  return Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
}

export function distance(a, b) {
  return length(sub(a, b));
}

export function normalize(v) {
  const len = length(v);
  return len === 0 ? { x: 0, y: 0, z: 0 } : scale(v, 1 / len);
}

export function floorVec(v) {
  return { x: Math.floor(v.x), y: Math.floor(v.y), z: Math.floor(v.z) };
}

/** Mainkan beberapa sound sekaligus (efek "berlapis"). */
export function playLayered(dimension, soundIds, location, volume = 1, pitch = 1) {
  for (const id of soundIds) {
    try {
      dimension.playSound(id, location, { volume, pitch });
    } catch (e) {
      console.warn(`[mineadd] sound gagal: ${id}: ${e}`);
    }
  }
}

/** Spawn partikel tanpa bikin script crash kalau partikelnya belum ada di resource pack. */
export function particle(dimension, id, location) {
  try {
    dimension.spawnParticle(id, location);
  } catch (e) {
    // Biasanya terjadi kalau chunk belum ter-load. Aman diabaikan.
  }
}

/** Partikel berjajar dari a ke b, untuk jejak sihir. */
export function particleLine(dimension, id, a, b, step = 0.6) {
  const dir = sub(b, a);
  const len = length(dir);
  const n = normalize(dir);
  for (let d = 0; d <= len; d += step) {
    particle(dimension, id, add(a, scale(n, d)));
  }
}

/** Jalankan daftar langkah [delayTick, fn] secara berurutan. Dipakai untuk cutscene. */
export function timeline(system, steps) {
  for (const [delay, fn] of steps) {
    system.runTimeout(() => {
      try {
        fn();
      } catch (e) {
        console.warn(`[mineadd] langkah timeline gagal: ${e}`);
      }
    }, delay);
  }
}

export function broadcast(message) {
  world.sendMessage(message);
}

export function isValid(entity) {
  return entity !== undefined && entity.isValid;
}
