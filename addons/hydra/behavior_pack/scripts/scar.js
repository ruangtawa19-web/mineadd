// Bekas kehancuran sementara: tanah di sekitar benturan berubah (hangus, membeku, retak, dll),
// lalu pulih sendiri. Blok tidak pernah dihancurkan, jadi tidak ada item yang jatuh.
import { BlockPermutation, system, world } from "@minecraft/server";
import { safe } from "./util.js";

const KEY = "mineadd:scars";
const LIFE = 20 * 25; // pulih setelah 25 detik (diacak sedikit per blok)
const MAX = 1800; // batas total blok yang sedang berubah, supaya tidak berat

/** Hanya blok alam sederhana yang boleh diubah (tidak ada peti, tanaman, redstone, dsb). */
const NATURAL = new Set([
  "minecraft:grass_block", "minecraft:grass", "minecraft:hardened_clay", "minecraft:dirt", "minecraft:coarse_dirt", "minecraft:podzol", "minecraft:mycelium",
  "minecraft:dirt_with_roots", "minecraft:grass_path", "minecraft:sand", "minecraft:red_sand", "minecraft:sandstone",
  "minecraft:red_sandstone", "minecraft:stone", "minecraft:andesite", "minecraft:diorite", "minecraft:granite",
  "minecraft:deepslate", "minecraft:tuff", "minecraft:calcite", "minecraft:snow", "minecraft:moss_block",
  "minecraft:mud", "minecraft:clay", "minecraft:terracotta", "minecraft:netherrack", "minecraft:end_stone",
  "minecraft:polished_deepslate", "minecraft:cobblestone", "minecraft:mossy_cobblestone", "minecraft:packed_ice",
]);

/** Blok bekas per jenis serangan. Tengah memakai blok pertama, pinggir acak dari sisanya. */
export const SCAR = {
  fire: ["minecraft:magma", "minecraft:blackstone", "minecraft:basalt", "minecraft:netherrack"],
  ice: ["minecraft:blue_ice", "minecraft:packed_ice", "minecraft:snow", "minecraft:ice"],
  thunder: ["minecraft:obsidian", "minecraft:blackstone", "minecraft:tuff", "minecraft:smooth_basalt"],
  poison: ["minecraft:sculk", "minecraft:moss_block", "minecraft:mud", "minecraft:warped_wart_block"],
  earth: ["minecraft:cobbled_deepslate", "minecraft:coarse_dirt", "minecraft:cobblestone", "minecraft:tuff"],
  water: ["minecraft:mud", "minecraft:prismarine", "minecraft:clay", "minecraft:packed_mud"],
  void: ["minecraft:crying_obsidian", "minecraft:blackstone", "minecraft:sculk", "minecraft:obsidian"],
  crush: ["minecraft:cobbled_deepslate", "minecraft:coarse_dirt", "minecraft:tuff", "minecraft:cobblestone"],
  // tanah gosong: hitam, arang, sisa bara
  scorch: ["minecraft:coal_block", "minecraft:blackstone", "minecraft:basalt", "minecraft:magma"],
  // kaca petir (fulgurit)
  glass: ["minecraft:tinted_glass", "minecraft:obsidian", "minecraft:blackstone", "minecraft:smooth_basalt"],
};
// Sengaja tidak memakai pasir/gravel (bisa jatuh dan memecah obor jadi item) atau powder snow (pemain terperosok).

/** @type {{d: string, x: number, y: number, z: number, t: string, s: Record<string, any>, now: string, at: number}[]} */
let scars = [];
let dirty = false;
let tick = 0;

function surface(dim, x, y, z, water = false) {
  for (let dy = 4; dy >= -5; dy--) {
    const b = safe("getBlock", () => dim.getBlock({ x, y: y + dy, z }));
    if (!b) return undefined; // chunk belum termuat
    if (b.isAir) continue;
    if (b.typeId === "minecraft:water") {
      if (!water) return undefined;
      const up = b.above();
      return up && up.isAir && b.permutation.getState("liquid_depth") === 0 ? b : undefined; // hanya air diam (sumber)
    }
    const up = b.above();
    if (!up || !up.isAir) return undefined; // ada tanaman/blok di atas: lewati, supaya tidak ada yang rontok
    return NATURAL.has(b.typeId) ? b : undefined;
  }
  return undefined;
}

/**
 * Ubah tanah di sekitar `c` menjadi bekas serangan, lalu pulih sendiri.
 * @param {import("@minecraft/server").Dimension} dim
 * @param {{x: number, y: number, z: number}} c
 * @param {number} radius
 * @param {keyof typeof SCAR} kind
 * @param {number} [density] 0..1, seberapa rapat blok yang berubah
 */
export function scar(dim, c, radius, kind, density = 0.55, maxBlocks = 70) {
  const pal = SCAR[kind];
  if (!pal || scars.length >= MAX) return;
  const r = Math.min(radius, 20);
  const cx = Math.floor(c.x);
  const cy = Math.floor(c.y);
  const cz = Math.floor(c.z);
  let budget = Math.min(maxBlocks, MAX - scars.length);
  for (let dx = -r; dx <= r && budget > 0; dx++) {
    for (let dz = -r; dz <= r && budget > 0; dz++) {
      const d = Math.hypot(dx, dz);
      if (d > r) continue;
      // pinggir makin jarang, supaya bentuknya seperti cipratan, bukan lingkaran rapi
      if (Math.random() > density * (1 - (d / r) * 0.75)) continue;
      const b = surface(dim, cx + dx, cy, cz + dz, kind === "ice");
      if (!b) continue;
      let pick = d < r * 0.35 ? pal[0] : pal[1 + Math.floor(Math.random() * (pal.length - 1))];
      if (b.typeId === "minecraft:water") pick = d < r * 0.5 ? "minecraft:packed_ice" : "minecraft:ice"; // air membeku
      const old = b.permutation;
      const ok = safe("scar set", () => {
        b.setPermutation(BlockPermutation.resolve(pick));
        return true;
      });
      if (!ok) continue;
      budget--;
      scars.push({
        d: dim.id, x: b.x, y: b.y, z: b.z, t: old.type.id, s: old.getAllStates(), now: pick,
        at: tick + LIFE + Math.floor(Math.random() * 120) + Math.floor(d * 6),
      });
      dirty = true;
    }
  }
}

/**
 * Pilar batu sementara: hanya mengisi blok udara, lalu kembali jadi udara. Tidak ada item yang jatuh.
 * @param {import("@minecraft/server").Dimension} dim
 */
export function pillar(dim, x, y, z, height, type, life = 20 * 7) {
  const base = surface(dim, Math.floor(x), Math.floor(y), Math.floor(z));
  if (!base) return 0;
  let n = 0;
  for (let k = 1; k <= height && scars.length < MAX; k++) {
    const b = safe("getBlock", () => dim.getBlock({ x: base.x, y: base.y + k, z: base.z }));
    if (!b || !b.isAir) break;
    // jangan menimbun entity (pemain bisa tercekik di dalam blok)
    const busy = safe("busy", () => dim.getEntities({ location: { x: b.x + 0.5, y: b.y + 0.5, z: b.z + 0.5 }, maxDistance: 1.2 }).length > 0);
    if (busy) break;
    const ok = safe("pillar set", () => {
      b.setPermutation(BlockPermutation.resolve(type));
      return true;
    });
    if (!ok) break;
    scars.push({ d: dim.id, x: b.x, y: b.y, z: b.z, t: "minecraft:air", s: {}, now: type, at: tick + life + (height - k) * 4 });
    dirty = true;
    n++;
  }
  return n;
}

/**
 * Kawah: tanah di tengah dilubangi (jadi udara) makin dalam ke tengah, dasarnya diberi bekas `kind`.
 * Semua pulih sendiri. Tidak ada blok yang di-drop.
 * @param {import("@minecraft/server").Dimension} dim
 * @param {{x: number, y: number, z: number}} c
 */
export function crater(dim, c, radius, depth, kind = "crush", maxBlocks = 220) {
  const r = Math.min(radius, 14);
  const cx = Math.floor(c.x), cy = Math.floor(c.y), cz = Math.floor(c.z);
  const pal = SCAR[kind] ?? SCAR.crush;
  let budget = Math.min(maxBlocks, MAX - scars.length);
  for (let dx = -r; dx <= r && budget > 0; dx++) {
    for (let dz = -r; dz <= r && budget > 0; dz++) {
      const d = Math.hypot(dx, dz);
      if (d > r) continue;
      const dep = Math.round(depth * (1 - (d / r) ** 2) + (Math.random() - 0.5));
      const top = surface(dim, cx + dx, cy, cz + dz);
      if (!top) continue;
      let k = 0;
      for (; k < dep && budget > 0; k++) {
        const b = safe("getBlock", () => dim.getBlock({ x: top.x, y: top.y - k, z: top.z }));
        if (!b || !NATURAL.has(b.typeId)) break;
        if (!change(dim, b, "minecraft:air", d)) break;
        budget--;
      }
      // dasar kawah: bekas serangan (hangus, beku, retak, ...)
      const floor = safe("getBlock", () => dim.getBlock({ x: top.x, y: top.y - k, z: top.z }));
      if (floor && NATURAL.has(floor.typeId) && budget > 0 && Math.random() < 0.8) {
        if (change(dim, floor, d < r * 0.4 ? pal[0] : pal[1 + Math.floor(Math.random() * (pal.length - 1))], d)) budget--;
      }
    }
  }
}

/**
 * Tanah terangkat: gundukan/duri batu dari tanah, tinggi menurun ke pinggir. Hanya mengisi udara.
 * @param {import("@minecraft/server").Dimension} dim
 * @param {{x: number, y: number, z: number}} c
 * @param {"mound" | "spikes" | "ring"} shape
 */
export function raise(dim, c, radius, height, type, shape = "mound", life = 20 * 12) {
  const r = Math.min(radius, 14);
  let budget = Math.min(260, MAX - scars.length);
  const cols = [];
  for (let dx = -r; dx <= r; dx++) for (let dz = -r; dz <= r; dz++) {
    const d = Math.hypot(dx, dz);
    if (d > r) continue;
    let h;
    if (shape === "spikes") h = Math.random() < 0.18 ? height * (0.5 + Math.random() * 0.5) * (1 - d / r * 0.5) : 0;
    else if (shape === "ring") h = Math.abs(d - r * 0.8) < 1.3 ? height * (0.6 + Math.random() * 0.4) : 0;
    else h = height * (1 - (d / r) ** 1.5) + Math.random() * 0.8;
    if (h >= 1) cols.push([dx, dz, Math.round(h), d]);
  }
  // muncul dari tengah ke luar, beberapa tick, supaya terlihat "naik"
  cols.sort((a, b) => a[3] - b[3]);
  cols.forEach(([dx, dz, h, d]) => {
    if (budget <= 0) return;
    budget -= h;
    system.runTimeout(() => pillar(dim, c.x + dx, c.y, c.z + dz, h, type, life), Math.floor(d * 1.5));
  });
}

function change(dim, b, to, d = 0) {
  const old = b.permutation;
  const ok = safe("scar set", () => {
    b.setPermutation(BlockPermutation.resolve(to));
    return true;
  });
  if (!ok) return false;
  scars.push({ d: dim.id, x: b.x, y: b.y, z: b.z, t: old.type.id, s: old.getAllStates(), now: to, at: tick + LIFE + Math.floor(Math.random() * 120) + Math.floor(d * 6) });
  dirty = true;
  return true;
}

function restore(rec) {
  const dim = world.getDimension(rec.d);
  const b = safe("getBlock", () => dim.getBlock({ x: rec.x, y: rec.y, z: rec.z }));
  if (!b) return false; // chunk tidak termuat: coba lagi nanti
  // jangan menimbun makhluk yang sedang berdiri di lubang: tunda
  if (rec.now === "minecraft:air" && b.isAir) {
    const busy = safe("busy", () => dim.getEntities({ location: { x: rec.x + 0.5, y: rec.y + 0.5, z: rec.z + 0.5 }, maxDistance: 1.3 }).length > 0);
    if (busy) {
      rec.at = tick + 40;
      return false;
    }
  }
  // kalau pemain sudah mengubah blok itu, biarkan
  if (b.typeId === rec.now) safe("scar restore", () => b.setPermutation(BlockPermutation.resolve(rec.t, rec.s)));
  return true;
}

export function startScars() {
  // pulihkan sisa bekas dari sesi sebelumnya (misal dunia ditutup sebelum sempat pulih)
  system.run(() => {
    const n = /** @type {number} */ (world.getDynamicProperty(KEY + "_n") ?? 0);
    let raw = n > 0 ? "" : world.getDynamicProperty(KEY);
    for (let i = 0; i < n; i++) raw += /** @type {string} */ (world.getDynamicProperty(`${KEY}_${i}`) ?? "");
    if (typeof raw === "string" && raw) {
      const old = safe("scar load", () => JSON.parse(raw)) ?? [];
      for (const r of old) r.at = 40 + Math.floor(Math.random() * 200);
      scars = old.concat(scars);
    }
  });
  system.runInterval(() => {
    tick += 10;
    if (scars.length) {
      const keep = [];
      let done = 0;
      for (const r of scars) {
        if (r.at <= tick && done < 40 && restore(r)) {
          done++;
          dirty = true;
        } else keep.push(r);
      }
      scars = keep;
    }
    if (dirty && tick % 40 === 0) {
      dirty = false;
      // simpan tick relatif supaya setelah load tetap pulih
      // dynamic property maksimal ~32 rb karakter, jadi dipecah per 30 rb
      safe("scar save", () => {
        const str = JSON.stringify(scars.map((r) => ({ ...r, at: r.at - tick })));
        const parts = Math.ceil(str.length / 30000);
        for (let i = 0; i < parts; i++) world.setDynamicProperty(`${KEY}_${i}`, str.slice(i * 30000, (i + 1) * 30000));
        world.setDynamicProperty(KEY + "_n", parts);
        world.setDynamicProperty(KEY, undefined);
      });
    }
  }, 10);
}
