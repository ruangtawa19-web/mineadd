// Bekas kehancuran sementara: tanah di sekitar benturan berubah (hangus, membeku, retak, dll),
// lalu pulih sendiri. Blok tidak pernah dihancurkan, jadi tidak ada item yang jatuh.
import { BlockPermutation, system, world } from "@minecraft/server";
import { safe } from "./util.js";

const KEY = "mineadd:scars";
const LIFE = 20 * 25; // pulih setelah 25 detik (diacak sedikit per blok)
const MAX = 600; // batas total blok yang sedang berubah, supaya tidak berat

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
};
// Sengaja tidak memakai pasir/gravel (bisa jatuh dan memecah obor jadi item) atau powder snow (pemain terperosok).

/** @type {{d: string, x: number, y: number, z: number, t: string, s: Record<string, any>, now: string, at: number}[]} */
let scars = [];
let dirty = false;
let tick = 0;

function surface(dim, x, y, z) {
  for (let dy = 4; dy >= -5; dy--) {
    const b = safe("getBlock", () => dim.getBlock({ x, y: y + dy, z }));
    if (!b) return undefined; // chunk belum termuat
    if (b.isAir) continue;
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
export function scar(dim, c, radius, kind, density = 0.55) {
  const pal = SCAR[kind];
  if (!pal || scars.length >= MAX) return;
  const r = Math.min(radius, 12);
  const cx = Math.floor(c.x);
  const cy = Math.floor(c.y);
  const cz = Math.floor(c.z);
  let budget = Math.min(70, MAX - scars.length);
  for (let dx = -r; dx <= r && budget > 0; dx++) {
    for (let dz = -r; dz <= r && budget > 0; dz++) {
      const d = Math.hypot(dx, dz);
      if (d > r) continue;
      // pinggir makin jarang, supaya bentuknya seperti cipratan, bukan lingkaran rapi
      if (Math.random() > density * (1 - (d / r) * 0.75)) continue;
      const b = surface(dim, cx + dx, cy, cz + dz);
      if (!b) continue;
      const pick = d < r * 0.35 ? pal[0] : pal[1 + Math.floor(Math.random() * (pal.length - 1))];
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

function restore(rec) {
  const dim = world.getDimension(rec.d);
  const b = safe("getBlock", () => dim.getBlock({ x: rec.x, y: rec.y, z: rec.z }));
  if (!b) return false; // chunk tidak termuat: coba lagi nanti
  // kalau pemain sudah mengubah blok itu, biarkan
  if (b.typeId === rec.now) safe("scar restore", () => b.setPermutation(BlockPermutation.resolve(rec.t, rec.s)));
  return true;
}

export function startScars() {
  // pulihkan sisa bekas dari sesi sebelumnya (misal dunia ditutup sebelum sempat pulih)
  system.run(() => {
    const raw = world.getDynamicProperty(KEY);
    if (typeof raw === "string") {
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
      safe("scar save", () => world.setDynamicProperty(KEY, JSON.stringify(scars.map((r) => ({ ...r, at: r.at - tick })))));
    }
  }, 10);
}
