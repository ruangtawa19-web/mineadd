// Pembuat bangunan: tiap template mengisi blok satu per satu, lalu hasilnya dikirim ke mod sebagai daftar blok.
// Koordinat: x = barat ke timur, z = utara ke selatan (pintu menghadap utara, -z), y = 0 lantai (menggantikan rumput).
import { clamp, num } from "../util.js";

const AIR = "minecraft:air";
const mc = (id) => (id.includes(":") ? id : `minecraft:${id}`);

/** Acak dengan benih, supaya bangunan yang sama selalu keluar dari angka yang sama. */
export function rng(seed) {
  let a = (seed * 2654435761) >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/** Gaya bahan. kayu = lantai atas, pintu, perabot; atap = tangga untuk atap. */
export const STYLES = {
  batu: { label: "Bata batu tua", wall: "stone_bricks", worn: ["cracked_stone_bricks", "mossy_stone_bricks"], floor: "stone_bricks", pillar: "chiseled_stone_bricks", trim: "stone_brick", wood: "spruce", roof: "dark_oak", light: "lantern", plant: "mossy_cobblestone" },
  hutan: { label: "Kayu & batu berlumut", wall: "cobblestone", worn: ["mossy_cobblestone"], floor: "oak_planks", pillar: "oak_log", trim: "cobblestone", wood: "oak", roof: "spruce", light: "lantern", plant: "moss_block" },
  gurun: { label: "Batu pasir gurun", wall: "cut_sandstone", worn: ["sandstone", "chiseled_sandstone"], floor: "smooth_sandstone", pillar: "chiseled_sandstone", trim: "sandstone", wood: "acacia", roof: "smooth_sandstone", light: "lantern", plant: "sand" },
  deepslate: { label: "Deepslate gelap", wall: "deepslate_bricks", worn: ["cracked_deepslate_bricks", "deepslate_tiles"], floor: "polished_deepslate", pillar: "chiseled_deepslate", trim: "deepslate_brick", wood: "dark_oak", roof: "deepslate_tile", light: "soul_lantern", plant: "cobbled_deepslate" },
  makam: { label: "Batu makam Mineadd", wall: "mineadd:crypt_bricks", worn: ["mineadd:cracked_crypt_bricks", "mineadd:mossy_crypt_bricks"], floor: "mineadd:crypt_tiles", pillar: "mineadd:crypt_pillar", trim: "deepslate_brick", wood: "dark_oak", roof: "deepslate_tile", light: "soul_lantern", plant: "mineadd:mossy_crypt_bricks", rune: "mineadd:crypt_rune" },
  blackstone: { label: "Blackstone nether", wall: "polished_blackstone_bricks", worn: ["cracked_polished_blackstone_bricks", "gilded_blackstone"], floor: "polished_blackstone", pillar: "chiseled_polished_blackstone", trim: "polished_blackstone_brick", wood: "crimson", roof: "blackstone", light: "lantern", plant: "magma_block" },
  es: { label: "Es & salju", wall: "packed_ice", worn: ["blue_ice", "snow_block"], floor: "polished_diorite", pillar: "quartz_pillar", trim: "diorite", wood: "birch", roof: "quartz", light: "soul_lantern", plant: "snow_block" },
  kristal: { label: "Kristal amethyst", wall: "calcite", worn: ["amethyst_block", "smooth_basalt"], floor: "smooth_basalt", pillar: "amethyst_block", trim: "polished_andesite", wood: "cherry", roof: "purpur", light: "soul_lantern", plant: "amethyst_block" },
  end: { label: "Purpur & End", wall: "purpur_block", worn: ["end_stone_bricks"], floor: "end_stone_bricks", pillar: "purpur_pillar", trim: "purpur", wood: "birch", roof: "purpur", light: "end_rod", plant: "end_stone" },
};

export class Vox {
  constructor() {
    this.map = new Map();
    this.extra = [];
  }
  set(x, y, z, b) {
    this.map.set(`${x},${y},${z}`, mc(b));
  }
  get(x, y, z) {
    return this.map.get(`${x},${y},${z}`);
  }
  box(x0, y0, z0, x1, y1, z1, b) {
    for (let y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
      for (let z = Math.min(z0, z1); z <= Math.max(z0, z1); z++)
        for (let x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
          const v = typeof b === "function" ? b(x, y, z) : b;
          if (v) this.set(x, y, z, v);
        }
  }
  /** Dinding keliling tanpa isi. */
  ring(x0, y0, z0, x1, y1, z1, b) {
    this.box(x0, y0, z0, x1, y1, z1, (x, y, z) => (x === x0 || x === x1 || z === z0 || z === z1 ? (typeof b === "function" ? b(x, y, z) : b) : null));
  }
  chest(x, y, z, facing) {
    this.set(x, y, z, `chest[facing=${facing}]`);
    this.extra.push({ kind: "chest", at: [x, y, z] });
  }
  spawner(x, y, z) {
    this.extra.push({ kind: "spawner", at: [x, y, z] });
  }
  boss(x, y, z) {
    this.extra.push({ kind: "boss", at: [x, y, z] });
  }
  bounds() {
    const lo = [Infinity, Infinity, Infinity];
    const hi = [-Infinity, -Infinity, -Infinity];
    for (const k of this.map.keys()) k.split(",").forEach((v, i) => ((lo[i] = Math.min(lo[i], +v)), (hi[i] = Math.max(hi[i], +v))));
    return { lo, hi, size: hi.map((v, i) => v - lo[i] + 1) };
  }
}

const stairs = (kind, facing, half = "bottom") => `${kind}_stairs[facing=${facing},half=${half}]`;

function menara(v, s, r, o) {
  const R = clamp(Math.round(o.size / 2), 3, 9);
  const floors = o.floors;
  const H = 5;
  // Sudutnya dipotong supaya siluetnya bukan kotak polos.
  const inside = (x, z, R) => Math.abs(x) <= R && Math.abs(z) <= R && Math.abs(x) + Math.abs(z) <= R * 2 - 1;
  const edge = (x, z, R) => inside(x, z, R) && !(inside(x + 1, z, R) && inside(x - 1, z, R) && inside(x, z + 1, R) && inside(x, z - 1, R) && inside(x + 1, z + 1, R) && inside(x - 1, z - 1, R) && inside(x + 1, z - 1, R) && inside(x - 1, z + 1, R));
  const top = floors * H;
  v.box(-R - 1, 0, -R - 1, R + 1, 0, R + 1, (x, y, z) => (inside(x, z, R + 1) ? (edge(x, z, R + 1) ? s.wall : s.floor) : null));
  v.box(-R, 1, -R, R, top, R, (x, y, z) => {
    if (!inside(x, z, R)) return null;
    if (!edge(x, z, R)) return y % H === 0 ? `${s.wood}_planks` : AIR;
    const corner = Math.abs(x) + Math.abs(z) >= R * 2 - 1;
    return corner || y % H === 0 ? s.pillar : s.wall;
  });
  // Kaki menara melebar, lalu mahkota yang menonjol.
  for (let x = -R - 1; x <= R + 1; x++) for (let z = -R - 1; z <= R + 1; z++) {
    if (!edge(x, z, R + 1)) continue;
    const f = Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : z > 0 ? "north" : "south";
    v.set(x, 1, z, stairs(s.trim, f));
    v.set(x, top, z, stairs(s.trim, f, "top"));
    v.set(x, top + 1, z, s.wall);
    if ((x + z + 40) % 2 === 0) v.set(x, top + 2, z, `${s.trim}_slab`);
  }
  v.box(-R, top + 1, -R, R, top + 4, R, (x, y, z) => (inside(x, z, R) ? AIR : null));
  // Jendela di tiap lantai, di keempat sisi.
  for (let f = 0; f < floors; f++) {
    for (const y of [f * H + 2, f * H + 3]) {
      if (f > 0) v.set(0, y, -R, AIR);
      v.set(0, y, R, AIR); v.set(R, y, 0, AIR); v.set(-R, y, 0, AIR);
    }
    v.set(0, f * H + 4, 0, `${s.light}${s.light.includes("lantern") ? "[hanging=true]" : ""}`);
  }
  // Pintu
  v.set(0, 1, -R - 1, AIR); v.set(0, 1, -R, AIR); v.set(0, 2, -R, AIR);
  v.set(0, 3, -R, stairs(s.trim, "south", "top"));
  // Tangga panjat di dinding selatan
  for (let y = 1; y <= top; y++) {
    v.set(1, y, R - 1, "ladder[facing=north]");
    v.set(1, y, R, s.wall);
  }
  for (let f = 1; f < floors; f++) if (f % 2 === 1) v.spawner(-1, f * H + 1, 0);
  v.chest(-1, (floors - 1) * H + 1, R - 1, "north");
  v.set(-R + 1, 1, 0, "barrel[facing=up]");
  v.boss(0, top + 1, 0);
  if (o.roof) {
    for (let k = 0; k <= R; k++) {
      const q = R - k;
      const y = top + 5 + k;
      for (let x = -q; x <= q; x++) for (let z = -q; z <= q; z++) {
        if (Math.max(Math.abs(x), Math.abs(z)) !== q) continue;
        const f = Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : z > 0 ? "north" : "south";
        v.set(x, y, z, q === 0 ? s.pillar : stairs(s.roof, f));
      }
    }
    for (const [x, z] of [[-R + 1, -R + 1], [R - 1, -R + 1], [-R + 1, R - 1], [R - 1, R - 1]]) v.box(x, top + 1, z, x, top + 5, z, `${s.wood}_fence`);
  }
}

function reruntuhan(v, s, r, o) {
  const W = clamp(Math.round(o.size / 2), 4, 14);
  const D = clamp(Math.round(o.size / 2 * 0.75), 3, 12);
  const H = 3 + Math.floor(o.floors * 1.5);
  v.box(-W, 0, -D, W, 0, D, () => (r() < 0.62 ? s.floor : r() < 0.5 ? s.plant : null));
  // Tinggi dinding naik turun pelan, jadi terlihat runtuh dan bukan acak per blok.
  let h = H;
  const step = () => (h = clamp(h + Math.round((r() - 0.5) * 2.6), 0, H));
  const wall = (x, z, face) => {
    step();
    for (let y = 1; y <= h; y++) v.set(x, y, z, s.wall);
    if (h < H && h > 0 && r() < 0.45) v.set(x, h + 1, z, r() < 0.5 ? `${s.trim}_slab` : stairs(s.trim, face));
  };
  for (let x = -W; x <= W; x++) wall(x, -D, "south");
  for (let z = -D + 1; z <= D; z++) wall(W, z, "west");
  for (let x = W - 1; x >= -W; x--) wall(x, D, "north");
  for (let z = D - 1; z > -D; z--) wall(-W, z, "east");
  v.box(-1, 1, -D, 1, H + 1, -D, AIR);
  // Deretan tiang di dalam, sebagian patah
  for (let x = -W + 3; x <= W - 3; x += 4) for (const z of [-D + 2, D - 2]) {
    const t = r() < 0.4 ? 1 + Math.floor(r() * 2) : H;
    v.set(x, 0, z, s.floor);
    for (let y = 1; y <= t; y++) v.set(x, y, z, s.pillar);
    if (t === H) v.set(x, t + 1, z, `${s.trim}_slab`);
    else v.set(x + 1, 1, z, stairs(s.trim, "west"));
  }
  for (let i = 0; i < W; i++) {
    const x = Math.round((r() - 0.5) * 2 * (W + 1)), z = Math.round((r() - 0.5) * 2 * (D + 1));
    if (!v.get(x, 1, z)) (v.set(x, 0, z, s.floor), v.set(x, 1, z, r() < 0.5 ? s.plant : `${s.trim}_slab`));
  }
  for (const [x, z] of [[0, D - 1], [0, 0]]) v.box(x, 1, z, x, 2, z, AIR), v.set(x, 0, z, s.floor);
  v.chest(0, 1, D - 1, "north");
  v.spawner(-W + 2, 1, 0);
  v.set(-W + 2, 0, 0, s.floor);
  v.boss(0, 1, 0);
}

function kuil(v, s, r, o) {
  const R = clamp(Math.round(o.size / 2), 6, 14);
  const steps = 3;
  // Undakan bertingkat, tiap tingkat berujung tangga
  for (let k = 0; k <= steps; k++) {
    const q = R + steps - k;
    v.box(-q, k, -q, q, k, q, (x, y, z) => (k === steps ? ((x + z) % 2 ? s.floor : s.wall) : s.wall));
    if (k > 0) v.ring(-q, k, -q, q, k, q, (x, y, z) => stairs(s.trim, Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : z > 0 ? "north" : "south"));
  }
  const b = steps + 1;
  const H = 5 + o.floors;
  v.box(-R + 1, b, -R + 1, R - 1, b + H, R - 1, AIR);
  for (let i = -R + 2; i <= R - 2; i += 3) for (const [x, z] of [[i, -R + 2], [i, R - 2], [-R + 2, i], [R - 2, i]]) {
    v.box(x, b, z, x, b + H - 1, z, s.pillar);
    v.set(x, b, z, s.wall);
    v.set(x, b + H - 1, z, s.wall);
  }
  // Ruang dalam dengan pintu di empat sisi
  const q = R - 5;
  if (q >= 2) {
    v.ring(-q, b, -q, q, b + H - 1, q, s.wall);
    v.box(-1, b, -q, 1, b + 2, -q, AIR);
    v.box(-1, b, q, 1, b + 2, q, AIR);
    v.box(-q, b, -1, -q, b + 2, 1, AIR);
    v.box(q, b, -1, q, b + 2, 1, AIR);
    for (const [x, z] of [[-q + 1, -q + 1], [q - 1, -q + 1], [-q + 1, q - 1], [q - 1, q - 1]]) v.set(x, b, z, s.rune ?? s.light.replace("[hanging=true]", ""));
  }
  // Atap berundak dengan lubang cahaya
  v.box(-R + 1, b + H, -R + 1, R - 1, b + H, R - 1, s.wall);
  v.ring(-R + 1, b + H, -R + 1, R - 1, b + H, R - 1, (x, y, z) => stairs(s.trim, Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : z > 0 ? "north" : "south"));
  for (let k = 1; k <= Math.max(2, R - 5); k++) {
    const w = R - 1 - k * 2;
    if (w < 1) break;
    v.box(-w, b + H + k, -w, w, b + H + k, w, (x, y, z) => (Math.max(Math.abs(x), Math.abs(z)) >= w - 1 ? (Math.max(Math.abs(x), Math.abs(z)) === w ? stairs(s.trim, Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : z > 0 ? "north" : "south") : s.wall) : AIR));
    v.box(-w + 2, b + H + k - 1, -w + 2, w - 2, b + H + k - 1, w - 2, AIR);
  }
  // Altar
  v.set(0, b - 1, 0, s.rune ?? s.pillar);
  v.boss(0, b, 0);
  v.chest(0, b, Math.max(1, q - 1), "north");
  if (q >= 2) v.chest(-Math.max(1, q - 1), b, 0, "east");
  v.spawner(Math.max(1, q - 1), b, 0);
}

function rumah(v, s, r, o) {
  const W = clamp(Math.round(o.size / 2), 3, 8);
  const D = clamp(Math.round(o.size / 2) - 1, 3, 7);
  const H = 4;
  const n = clamp(o.floors, 1, 3);
  v.box(-W, 0, -D, W, 0, D, (x, y, z) => (Math.abs(x) === W || Math.abs(z) === D ? s.wall : `${s.wood}_planks`));
  const top = n * H;
  v.box(-W, 1, -D, W, top, D, (x, y, z) => {
    const ex = Math.abs(x) === W, ez = Math.abs(z) === D;
    if (ex && ez) return s.wood === "crimson" ? "crimson_stem" : `${s.wood}_log`;
    if (!ex && !ez) return y % H === 0 && y < top ? `${s.wood}_planks` : AIR;
    if (y === 1) return s.wall;
    return y % H === 0 ? `${s.wood === "crimson" ? "crimson_stem" : s.wood + "_log"}[axis=${ez ? "x" : "z"}]` : `${s.wood}_planks`;
  });
  for (let f = 0; f < n; f++) {
    const y = f * H + 2;
    for (const x of [-W + 2, W - 2]) for (const z of [-D, D]) v.set(x, y, z, "glass_pane[east=true,west=true]");
    for (const x of [-W, W]) v.set(x, y, 0, "glass_pane[north=true,south=true]");
    v.set(0, f * H + 3, 0, s.light.includes("lantern") ? `${s.light}[hanging=true]` : s.light);
    if (f > 0) for (let k = f * H - 3; k <= f * H; k++) v.set(W - 1, k, D - 1, "ladder[facing=north]");
  }
  v.set(0, 1, -D, `${s.wood}_door[facing=south,half=lower]`);
  v.set(0, 2, -D, `${s.wood}_door[facing=south,half=upper]`);
  v.set(0, 0, -D - 1, s.wall);
  v.set(0, 1, -D - 1, AIR); v.set(0, 2, -D - 1, AIR);
  // Atap pelana dengan tritisan
  for (let k = 0; k <= D + 1; k++) {
    const z = D + 1 - k;
    const y = top + k;
    for (let x = -W - 1; x <= W + 1; x++) {
      if (z === 0) v.set(x, y, 0, `${s.roof}_slab`);
      else (v.set(x, y, z, stairs(s.roof, "north")), v.set(x, y, -z, stairs(s.roof, "south")));
    }
    for (const x of [-W, W]) for (let q = -z + 1; q < z; q++) if (y > top) v.set(x, y, q, `${s.wood}_planks`);
    if (k > 0) v.box(-W + 1, y, -z + 1, W - 1, y, z - 1, AIR);
  }
  // Cerobong dan perabot
  v.box(W - 1, 1, 0, W - 1, top + D + 2, 0, (x, y) => (y === 1 ? "furnace[facing=west]" : s.wall));
  v.set(W - 1, top + D + 3, 0, "campfire[lit=true]");
  v.set(-W + 1, 1, D - 1, "crafting_table");
  v.set(-W + 1, 1, D - 2, "bookshelf");
  v.chest(-W + 2, 1, D - 1, "north");
  v.spawner(1, 1, D - 1);
  v.boss(0, 1, 0);
}

function makam(v, s, r, o) {
  const L = clamp(o.size, 11, 31);
  const W = 5;
  const H = 5;
  const deep = 9;
  const y0 = -deep;
  // Aula bawah tanah: x -W..W, z 0..L
  v.box(-W - 1, y0, -1, W + 1, y0 + H + 1, L + 1, s.wall);
  v.box(-W, y0 + 1, 0, W, y0 + H, L, AIR);
  v.box(-1, y0, 0, 1, y0, L, s.floor);
  for (let z = 2; z <= L - 5; z += 4) {
    for (const x of [-W + 1, W - 1]) {
      v.box(x, y0 + 1, z, x, y0 + H, z, s.pillar);
      v.set(x + Math.sign(-x), y0 + H, z, stairs(s.trim, x < 0 ? "west" : "east", "top"));
    }
    v.set(0, y0 + H, z, s.light.includes("lantern") ? `${s.light}[hanging=true]` : s.light);
    // Peti batu di sela tiang
    if (z + 2 <= L - 5) for (const x of [-W + 1, W - 1]) {
      const f = x < 0 ? "west" : "east";
      v.box(Math.min(x, x - Math.sign(-x)), y0 + 1, z + 1, Math.max(x, x - Math.sign(-x)), y0 + 1, z + 3, s.floor);
      v.set(x, y0 + 1, z + 1, stairs(s.trim, f)); v.set(x, y0 + 1, z + 3, stairs(s.trim, f));
    }
  }
  // Panggung ujung untuk bosnya
  v.box(-W, y0 + 1, L - 3, W, y0 + 1, L, s.floor);
  for (let x = -W; x <= W; x++) v.set(x, y0 + 1, L - 4, stairs(s.trim, "south"));
  v.box(-1, y0 + 2, L, 1, y0 + 4, L, s.rune ?? s.pillar);
  v.boss(0, y0 + 2, L - 2);
  v.chest(-3, y0 + 2, L - 1, "north");
  v.chest(3, y0 + 2, L - 1, "north");
  v.spawner(0, y0 + 1, Math.floor(L / 2));
  // Tangga turun dari permukaan, menuju utara
  if (o.entrance) {
    for (let k = 0; k < deep; k++) {
      const y = -k, z = -1 - (deep - 1 - k);
      v.box(-2, y - 1, z, 2, y + 3, z, (x, yy) => (Math.abs(x) === 2 ? s.wall : yy === y - 1 ? s.wall : yy === y + 3 && k > 2 ? s.wall : null));
      v.box(-1, y, z, 1, y + 2 + (k > 2 ? 0 : 1), z, AIR);
      for (let x = -1; x <= 1; x++) v.set(x, y, z, stairs(s.trim, "north"));
    }
    v.box(-1, y0 + 1, -1, 1, y0 + 3, 0, AIR);
    // Rumah makam kecil di atas pintunya
    const z1 = -deep;
    for (const x of [-3, 3]) for (const z of [z1 - 1, z1 + 4]) (v.set(x, 0, z, s.wall), v.box(x, 1, z, x, 4, z, s.pillar));
    v.box(-4, 5, z1 - 2, 4, 5, z1 + 5, (x, y, z) => (Math.abs(x) === 4 ? stairs(s.roof, x > 0 ? "west" : "east") : s.wall));
    v.box(-3, 6, z1 - 2, 3, 6, z1 + 5, (x) => (Math.abs(x) === 3 ? stairs(s.roof, x > 0 ? "west" : "east") : `${s.trim}_slab`));
    v.box(-3, 1, z1 + 4, 3, 4, z1 + 4, (x, y) => (Math.abs(x) < 3 ? s.wall : null));
    v.box(-2, 1, z1 - 1, 2, 4, z1 + 3, (x, y, z) => (v.get(x, y, z) ? null : AIR));
    v.box(-2, 0, z1 - 2, 2, 0, z1 - 1, s.floor);
  }
}

function arena(v, s, r, o) {
  const rows = clamp(o.floors + 1, 2, 5);
  const R = clamp(Math.round(o.size / 2), 7, 23 - rows * 2); // batas bangunan 48 blok
  const dist = (x, z) => Math.hypot(x, z);
  const out = R + rows * 2;
  for (let x = -out; x <= out; x++) for (let z = -out; z <= out; z++) {
    const d = dist(x, z);
    if (d > out + 0.4) continue;
    if (d <= R + 0.4) {
      const ring = Math.abs(d - R * 0.6) < 0.6;
      v.set(x, 0, z, ring ? s.rune ?? s.pillar : (x + z) % 2 ? s.floor : s.wall);
      for (let y = 1; y <= rows + 3; y++) v.set(x, y, z, AIR);
      continue;
    }
    // Tribun bertingkat dua blok per baris
    const k = Math.min(rows, Math.floor((d - R - 0.4) / 2) + 1);
    const gate = Math.abs(x) <= 1 && z < 0;
    for (let y = 0; y <= (gate ? 0 : k); y++) v.set(x, y, z, y === k ? s.floor : s.wall);
    for (let y = (gate ? 0 : k) + 1; y <= rows + 3; y++) v.set(x, y, z, AIR);
    if (!gate && d > out - 0.8) v.set(x, k + 1, z, s.wall);
  }
  for (let i = 0; i < 8; i++) {
    const a = (Math.PI / 4) * i + Math.PI / 8;
    const x = Math.round(Math.cos(a) * (R - 1.5)), z = Math.round(Math.sin(a) * (R - 1.5));
    const t = r() < 0.3 ? 2 : rows + 3;
    v.box(x, 1, z, x, t, z, s.pillar);
    if (t > 2) v.set(x, t + 1, z, s.light);
  }
  v.boss(0, 1, 0);
  v.chest(0, 1, R - 1, "north");
  v.spawner(-R + 3, 1, 0);
  v.spawner(R - 3, 1, 0);
}

function obelisk(v, s, r, o) {
  const H = 6 + o.floors * 4;
  v.box(-3, 0, -3, 3, 0, 3, (x, y, z) => (Math.abs(x) + Math.abs(z) < 6 ? s.floor : null));
  v.box(-2, 1, -2, 2, 1, 2, (x, y, z) => (Math.max(Math.abs(x), Math.abs(z)) === 2 ? stairs(s.trim, Math.abs(x) > Math.abs(z) ? (x > 0 ? "west" : "east") : z > 0 ? "north" : "south") : s.wall));
  v.box(-1, 2, -1, 1, Math.round(H * 0.6), 1, (x, y, z) => (Math.abs(x) + Math.abs(z) === 2 ? s.wall : y % 4 === 0 ? s.rune ?? s.pillar : s.wall));
  v.box(0, Math.round(H * 0.6) + 1, 0, 0, H, 0, s.pillar);
  for (const [x, z, f] of [[1, 0, "west"], [-1, 0, "east"], [0, 1, "north"], [0, -1, "south"]]) v.set(x, Math.round(H * 0.6) + 1, z, stairs(s.trim, f));
  v.set(0, H + 1, 0, s.light);
  for (const [x, z] of [[-3, -3], [3, -3], [-3, 3], [3, 3]]) {
    v.set(x, 0, z, s.wall);
    v.box(x, 1, z, x, 1 + Math.floor(r() * 3), z, s.pillar);
  }
  v.chest(0, 1, 3, "south");
  v.set(0, 0, 3, s.floor);
  v.spawner(3, 1, 0);
  v.boss(0, 1, -3);
}

export const BUILDINGS = {
  menara: { label: "Menara", make: menara, size: 11, floors: 3 },
  reruntuhan: { label: "Reruntuhan aula", make: reruntuhan, size: 17, floors: 2 },
  kuil: { label: "Kuil bertiang", make: kuil, size: 17, floors: 2 },
  rumah: { label: "Rumah / pondok", make: rumah, size: 11, floors: 1 },
  makam: { label: "Makam bawah tanah", make: makam, size: 19, floors: 1 },
  arena: { label: "Arena bos", make: arena, size: 21, floors: 2 },
  obelisk: { label: "Obelisk kecil", make: obelisk, size: 7, floors: 2 },
};

/**
 * @param {any} w entri tab Dunia (type struktur)
 * @param {number} variant 0, 1, 2, ... tiap varian memakai benih lain
 * @returns {{size: number[], blocks: Map<string, string>, extra: {kind: string, at: number[]}[], sink: number}}
 */
export function buildStructure(w, variant = 0) {
  const def = BUILDINGS[w.template] ?? BUILDINGS.menara;
  const style = { ...(STYLES[w.style] ?? STYLES.batu) };
  if (w.wallBlock) (style.wall = w.wallBlock), (style.worn = []);
  if (w.floorBlock) style.floor = w.floorBlock;
  if (w.pillarBlock) style.pillar = w.pillarBlock;
  const r = rng(num(w.seed, 1) * 97 + variant * 13 + 5);
  const v = new Vox();
  const surface = w.place !== "underground" && w.place !== "nether";
  def.make(v, style, r, { size: clamp(Math.round(num(w.size, def.size)), 5, 31), floors: clamp(Math.round(num(w.floors, def.floors)), 1, 6), roof: w.roof !== false, entrance: surface });

  // Usang: sebagian dinding retak atau berlumut, lalu bagian atasnya rontok.
  const worn = clamp(num(w.worn, 20), 0, 100) / 100;
  const { lo, hi } = v.bounds();
  const wall = mc(style.wall);
  const keep = new Set(v.extra.map((e) => e.at.join(",")));
  for (const [k, b] of [...v.map]) {
    if (b === AIR) continue;
    const y = +k.split(",")[1];
    if (b === wall && style.worn.length && r() < 0.12 + worn * 0.6) v.map.set(k, mc(style.worn[Math.floor(r() * style.worn.length)]));
    const high = (y - lo[1]) / Math.max(1, hi[1] - lo[1]);
    if (worn > 0.35 && high > 0.45 && !keep.has(k) && r() < (worn - 0.35) * (high - 0.35) * 0.7) v.map.set(k, AIR);
  }

  const { lo: min, size } = v.bounds();
  const at = (p) => p.map((n, i) => n - min[i]);
  const blocks = new Map([...v.map].map(([k, b]) => [at(k.split(",").map(Number)).join(","), b]));
  return { size, blocks, extra: v.extra.map((e) => ({ kind: e.kind, at: at(e.at) })), sink: Math.abs(min[1]) };
}

/** Bentuk yang dibaca mod: daftar jumlah + indeks, urut x lalu z lalu y. -1 = biarkan isi dunia. */
export function structureJson(built, { loot, spawner, boss }) {
  const [sx, sy, sz] = built.size;
  const palette = [];
  const index = new Map();
  const extra = [];
  const blocks = new Map(built.blocks);
  let bosses = 0;
  for (const e of built.extra) {
    if (e.kind === "chest") extra.push({ pos: e.at, loot });
    else if (e.kind === "spawner" && spawner) (blocks.set(e.at.join(","), "minecraft:spawner"), extra.push({ pos: e.at, mob: spawner, spawner: true }));
    else if (e.kind === "boss" && boss && !bosses++) extra.push({ pos: e.at, mob: boss });
  }
  const runs = [];
  for (let y = 0; y < sy; y++) for (let z = 0; z < sz; z++) for (let x = 0; x < sx; x++) {
    const b = blocks.get(`${x},${y},${z}`);
    let i = -1;
    if (b) {
      if (!index.has(b)) (index.set(b, palette.length), palette.push(b));
      i = index.get(b);
    }
    if (runs.length && runs[runs.length - 1] === i) runs[runs.length - 2]++;
    else runs.push(1, i);
  }
  return { size: built.size, palette, runs, extra };
}
