import { BlockVolume, system } from "@minecraft/server";
import { DUNGEON, IDS, TAGS, BOSS, SFX, PARTICLES } from "./config.js";
import { state } from "./state.js";
import { add, overworld, playLayered, particle } from "./util.js";

// Layout relatif terhadap origin (lantai dalam ada di y = 0, lantai batu di y = -1).
// Sumbu +X = makin dalam ke dungeon.
//
//   [pintu masuk] HALL (x 0..24) -> ARENA MINIBOS (x 24..44) -> [pintu besi] RUANG HARTA (x 44..54)
//
export const LAYOUT = {
  hall: { min: { x: 0, y: -1, z: -9 }, max: { x: 24, y: 6, z: 9 } },
  arena: { min: { x: 24, y: -1, z: -11 }, max: { x: 44, y: 9, z: 11 } },
  treasure: { min: { x: 44, y: -1, z: -5 }, max: { x: 54, y: 6, z: 5 } },
  entrance: { min: { x: 0, y: 0, z: -1 }, max: { x: 0, y: 2, z: 1 } },
  arenaGate: { min: { x: 24, y: 0, z: -2 }, max: { x: 24, y: 3, z: 2 } },
  treasureDoor: { min: { x: 44, y: 0, z: -1 }, max: { x: 44, y: 2, z: 1 } },
  playerStart: { x: 3.5, y: 0, z: 0.5 },
  ariaStart: { x: 3.5, y: 0, z: 2.5 },
  bossSpawn: { x: 38.5, y: 0, z: 0.5 },
  treasureChest: { x: 52, y: 0, z: 0 },
  hallSpawnPoints: [
    { x: 10.5, y: 0, z: -6.5 },
    { x: 10.5, y: 0, z: 6.5 },
    { x: 16.5, y: 0, z: 0.5 },
    { x: 21.5, y: 0, z: -5.5 },
    { x: 21.5, y: 0, z: 5.5 },
  ],
  lights: [
    { x: 6, y: 5, z: 0 },
    { x: 12, y: 5, z: -6 },
    { x: 12, y: 5, z: 6 },
    { x: 18, y: 5, z: 0 },
    { x: 30, y: 8, z: -8 },
    { x: 30, y: 8, z: 8 },
    { x: 38, y: 8, z: -8 },
    { x: 38, y: 8, z: 8 },
    { x: 49, y: 5, z: 0 },
  ],
};

function abs(rel) {
  const o = state.origin;
  if (!o) throw new Error("Dungeon belum dibangun");
  return add(o, rel);
}

function fill(box, block) {
  overworld().fillBlocks(new BlockVolume(abs(box.min), abs(box.max)), block);
}

/** Kotak berongga: dinding batu, dalamnya udara. */
function room(box, wallBlock) {
  fill(box, wallBlock);
  fill(
    {
      min: { x: box.min.x + 1, y: box.min.y + 1, z: box.min.z + 1 },
      max: { x: box.max.x - 1, y: box.max.y - 1, z: box.max.z - 1 },
    },
    "minecraft:air"
  );
}

/**
 * Bangun dungeon di depan pemain. Pemain harus berdiri dekat lokasi
 * (sekitar 60 blok ke arah +X harus sudah ter-load).
 * @param {import("@minecraft/server").Vector3} origin
 */
export function buildDungeon(origin) {
  state.origin = origin;
  room(LAYOUT.hall, "minecraft:deepslate_bricks");
  room(LAYOUT.arena, "minecraft:polished_blackstone_bricks");
  room(LAYOUT.treasure, "minecraft:deepslate_tiles");
  // Buka lubang antar ruangan
  fill(LAYOUT.entrance, "minecraft:air");
  fill(LAYOUT.arenaGate, "minecraft:air");
  fill(LAYOUT.treasureDoor, "minecraft:iron_bars");
  const dim = overworld();
  for (const l of LAYOUT.lights) dim.setBlockType(abs(l), "minecraft:sea_lantern");
  dim.setBlockType(abs(LAYOUT.treasureChest), "minecraft:chest");
}

export function absPos(rel) {
  return abs(rel);
}

/** Apakah lokasi ada di dalam kotak (relatif)? */
export function inBox(loc, box) {
  const o = state.origin;
  if (!o) return false;
  return (
    loc.x >= o.x + box.min.x &&
    loc.x <= o.x + box.max.x + 1 &&
    loc.y >= o.y + box.min.y &&
    loc.y <= o.y + box.max.y + 1 &&
    loc.z >= o.z + box.min.z &&
    loc.z <= o.z + box.max.z + 1
  );
}

export function inDungeon(loc) {
  return inBox(loc, LAYOUT.hall) || inBox(loc, LAYOUT.arena) || inBox(loc, LAYOUT.treasure);
}

export function countDungeonMobs() {
  return overworld().getEntities({ tags: [TAGS.dungeonMob] }).length;
}

/** Spawn satu gelombang, tapi nggak pernah lewat dari DUNGEON.maxAlive. */
export function spawnWave() {
  const dim = overworld();
  const alive = countDungeonMobs();
  const free = Math.max(0, DUNGEON.maxAlive - alive);
  const n = Math.min(DUNGEON.waveSize, free);
  for (let i = 0; i < n; i++) {
    const point = LAYOUT.hallSpawnPoints[Math.floor(Math.random() * LAYOUT.hallSpawnPoints.length)];
    const type = DUNGEON.mobPool[Math.floor(Math.random() * DUNGEON.mobPool.length)];
    try {
      const loc = abs(point);
      const mob = dim.spawnEntity(type, loc);
      mob.addTag(TAGS.dungeonMob);
      particle(dim, PARTICLES.burst, add(loc, { x: 0, y: 1, z: 0 }));
    } catch (e) {
      console.warn(`[mineadd] gagal spawn ${type}: ${e}`);
    }
  }
  return { spawned: n, alive: alive + n };
}

export function spawnBoss() {
  const dim = overworld();
  const loc = abs(LAYOUT.bossSpawn);
  const boss = dim.spawnEntity(IDS.boss, loc);
  boss.nameTag = BOSS.name;
  boss.addTag(TAGS.boss);
  playLayered(dim, SFX.bossSpawn, loc, 2);
  return boss;
}

export function openTreasureDoor() {
  fill(LAYOUT.treasureDoor, "minecraft:air");
  const dim = overworld();
  const loc = abs({ x: 44, y: 1, z: 0 });
  playLayered(dim, SFX.doorOpen, loc, 2);
  particle(dim, PARTICLES.pillar, loc);
}

export function killDungeonEntities() {
  const dim = overworld();
  for (const tag of [TAGS.dungeonMob, TAGS.boss, TAGS.companion]) {
    for (const e of dim.getEntities({ tags: [tag] })) {
      try {
        e.remove();
      } catch {
        /* sudah hilang */
      }
    }
  }
}

export function ticksUntilNextWave() {
  return Math.max(0, state.nextWaveTick - system.currentTick);
}
