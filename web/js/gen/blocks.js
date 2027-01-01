// Blok: nama, warna pratinjau, dan tekstur piksel 16x16 untuk blok buatan sendiri.
// Tekstur Mojang tidak disertakan. Pratinjau memakai warna rata-rata + pola buatan sendiri.
import { JAVA_BLOCKS } from "../data/java_blocks.js";
import { clamp, isHex } from "../util.js";

/** Blok dungeon milik mod Mineadd, selalu tersedia. */
export const MOD_BLOCKS = {
  crypt_bricks: "#4a5058", cracked_crypt_bricks: "#454a52", mossy_crypt_bricks: "#4b5a4a", crypt_tiles: "#3c4149", crypt_pillar: "#555b64",
  chiseled_crypt: "#565d68", crypt_rune: "#4f8f96", warden_bricks: "#46384f", cracked_warden_bricks: "#3f3348", warden_tiles: "#372c40",
  warden_pillar: "#54425f", chiseled_warden: "#5a4766", warden_rune: "#9a5fd0", royal_bricks: "#6d5a45", royal_tiles: "#5c4a38",
  soul_brazier: "#5fd8e0", crypt_lantern: "#6fd0c8", crypt_chain: "#40444c", crypt_gate: "#3a3e46", gravestone: "#5d6269",
};

const FURNITURE = /(torch|lantern|chain|candle|brazier|iron_bars|fence|_wall|rod|pot|head|skull|campfire|cobweb|ladder|vine|gate|pressure_plate|button|rail|lever|sign|banner)$/;
const PLANTS = /(sapling|flower|tulip|orchid|allium|bluet|daisy|poppy|dandelion|cornflower|lily_of_the_valley|wither_rose|rose_bush|peony|lilac|sunflower|fern|short_grass|tall_grass|seagrass|dead_bush|mushroom|fungus|roots|sprouts|torchflower|pitcher_plant|sugar_cane|bamboo|berry_bush|pink_petals|azalea|wheat|carrots|potatoes|beetroots|amethyst_cluster|_bud|kelp|coral|coral_fan|hanging_roots|spore_blossom|crimson_fungus|warped_fungus)$/;

/** "minecraft:oak_stairs[facing=east]" -> {id, name, props} */
export function parseState(state) {
  const m = String(state).match(/^([^[]+)(?:\[(.*)\])?$/);
  const props = Object.fromEntries((m?.[2] ?? "").split(",").filter(Boolean).map((p) => p.split("=")));
  const id = m?.[1] ?? "minecraft:air";
  return { id, name: id.slice(id.indexOf(":") + 1), props };
}

/** Blok yang dibuat di tab Dunia: id -> entri. */
export function ownBlocks(project) {
  const out = new Map();
  const ns = project?.namespace || "mineadd";
  for (const w of project?.worldgen ?? []) {
    if (!w.id || (w.type !== "ore" && w.type !== "blok") || (w.type === "ore" && w.sourceBlock)) continue;
    out.set(`${ns}:${w.id}`, w);
    if (w.type === "ore" && (w.dimension || "overworld") === "overworld") out.set(`${ns}:deepslate_${w.id}`, w);
  }
  return out;
}

/** Kosong kalau blok ini ada di Java 1.21.1, di mod Mineadd, atau dibuat di proyek ini. */
export function blockError(id, project) {
  if (id.startsWith("minecraft:") && JAVA_BLOCKS.has(id.slice(10))) return "";
  if (id.startsWith("mineadd:") && MOD_BLOCKS[id.slice(8)]) return "";
  if (ownBlocks(project).has(id)) return "";
  return `Blok "${id}" tidak ada di Minecraft Java 1.21.1${id.startsWith("minecraft:") ? "" : " maupun di tab Dunia"}.`;
}

/** Bentuk + pola untuk pratinjau. */
export function blockLook(state, project) {
  const { id, name, props } = parseState(state);
  const own = ownBlocks(project).get(id);
  if (own) return { color: own.color, pattern: "own", shape: "full", own, deep: name.startsWith("deepslate_"), props };
  const color = (id.startsWith("mineadd:") ? MOD_BLOCKS[name] : JAVA_BLOCKS.get(name)) || "#8a8a8a";
  let shape = "full";
  if (/(^|_)(air|void)$/.test(name)) shape = "air";
  else if (name.endsWith("_stairs")) shape = "stairs";
  else if (name.endsWith("_slab")) shape = "slab";
  else if (/^(water|lava)$/.test(name)) shape = "fluid";
  else if (name.endsWith("_carpet") || name === "snow" || name === "lily_pad") shape = "carpet";
  else if (name.endsWith("_door")) shape = "door";
  else if (/chest$/.test(name)) shape = "chest";
  else if (/^ladder$|vine$/.test(name)) shape = "panel";
  else if (FURNITURE.test(name) || name === "gravestone") shape = "post";
  else if (PLANTS.test(name)) shape = "plant";
  const pattern = /leaves|moss|wart_block/.test(name) ? "daun"
    : /brick|crypt_|warden_|royal_/.test(name) ? "bata"
    : /planks|_stairs|_slab|_fence|_door|chest|barrel|bookshelf/.test(name) && !/stone|brick|quartz|purpur|tuff|deepslate|prismarine|andesite|granite|diorite/.test(name) ? "papan"
    : /_log|_stem|_pillar|_wood|basalt|quartz_pillar/.test(name) ? "kayu"
    : /glass|ice/.test(name) ? "kaca"
    : /polished|smooth|quartz|concrete$|copper|_tiles|purpur/.test(name) ? "halus"
    : "bintik";
  return { color, pattern, shape, props };
}

const rgb = (hex) => { const n = parseInt((isHex(hex) ? hex : "#8a8a8a").slice(1), 16); return [n >> 16, (n >> 8) & 255, n & 255]; };
const shade = (c, k) => c.map((v) => clamp(Math.round(k > 1 ? v + (255 - v) * (k - 1) : v * k), 0, 255));
/** Acak yang selalu sama untuk masukan yang sama. */
export const hash = (x, y, s = 0) => { const v = Math.sin(x * 127.1 + y * 311.7 + s * 74.7) * 43758.5453; return v - Math.floor(v); };

export const ORE_PATTERNS = { bongkah: "Bongkah (seperti besi)", kristal: "Kristal runcing", urat: "Urat retakan", bintik: "Bintik kecil (seperti emas)" };
export const BLOCK_PATTERNS = { bintik: "Batu / tanah berbintik", bata: "Bata", ubin: "Ubin besar", papan: "Papan kayu", kayu: "Batang bergaris", halus: "Halus dengan bingkai", kristal: "Kristal", rumput: "Rumput / bulu" };

// Posisi bongkah dibuat tangan supaya menyebar rata seperti ore vanilla. l terang, b dasar, d gelap.
const ORES = {
  bongkah: [
    "................", "..ll........l...", ".lbbd......lbd..", ".bbdd......bdd..", "..dd............", "........ll......", ".......lbbd.....", "..l....bbbdd....",
    ".lbd....ddd.....", ".bdd.........ll.", "............lbbd", ".....ll.....bbdd", "....lbbd.....dd.", "....bbdd........", ".....dd.........", "................"],
  kristal: [
    "................", "...l.......l....", "...lb.....lbd...", "..lbb.....bbd...", "..lbbd.....dd...", "...bdd..........", "....d....l......", "........lb...l..",
    ".l......lbbd.lb.", ".lb....lbbbd.bd.", "lbbd....bbd...d.", ".bdd.....d......", "..d..l..........", ".....lb.....l...", "....lbbd...lbd..", ".....dd.....d..."],
  urat: [
    "................", "l...............", ".lb..........lb.", "..bd........lbd.", "...lb......lbd..", "....bd....lb....", "....lbd..lbd....", ".....blllbd.....",
    "......lbbb......", ".....lbd.lb.....", "....lbd...bd....", "...lbd....lb....", "..lb.......bd...", ".lbd.......lbd..", ".bd.........lbd.", "............ .b."],
  bintik: [
    "................", "...lb.......l...", "...bd......lb...", "................", ".l......lb......", "lb......bd...lb.", ".............bd.", "....l...........",
    "...lbd....l.....", "....d....lb.....", "..............l.", ".lb..........lb.", ".bd...lb........", "......bd...l....", "..........lbd...", "................"],
};

/** Piksel RGBA 16x16. Transparan di antara bongkah, karena batunya digambar game. */
export function orePixels(w) {
  const base = rgb(w.color);
  const dark = isHex(w.color2) ? rgb(w.color2) : shade(base, 0.6);
  const pal = { l: shade(base, 1.45), b: base, d: dark };
  const out = new Uint8Array(16 * 16 * 4);
  (ORES[w.pattern] ?? ORES.bongkah).forEach((row, y) => [...row].forEach((c, x) => pal[c] && out.set([...pal[c], 255], (y * 16 + x) * 4)));
  return out;
}

/** Piksel RGBA 16x16 satu blok penuh. */
export function blockPixels(color, pattern, color2 = "", seed = 1) {
  const base = rgb(color);
  const other = isHex(color2) ? rgb(color2) : shade(base, 0.62);
  const out = new Uint8Array(16 * 16 * 4);
  const tone = (x, y) => [0.86, 0.94, 1, 1.07][Math.floor(hash(x, y, seed) * 4)];
  const at = (x, y) => {
    switch (pattern) {
      case "bata": {
        const row = Math.floor(y / 4);
        const bx = (x + (row % 2) * 4) % 8;
        if (y % 4 === 3 || bx === 7) return other;
        return shade(base, (y % 4 === 0 ? 1.12 : 1) * (0.92 + hash(Math.floor((x + (row % 2) * 4) / 8), row, seed) * 0.14));
      }
      case "ubin": {
        const e = x % 8 === 7 || y % 8 === 7;
        return e ? other : shade(base, x % 8 === 0 || y % 8 === 0 ? 1.15 : tone(x >> 1, y >> 1) * 0.98);
      }
      case "papan": {
        if (y % 4 === 3) return other;
        if ((x + Math.floor(y / 4) * 5) % 16 === 15) return other;
        return shade(base, 0.92 + hash(x >> 2, y, seed) * 0.16);
      }
      case "kayu":
        return shade(base, [0.72, 0.95, 1.08, 1, 0.84][Math.floor(hash(x, y >> 2, seed) * 5)]);
      case "halus": {
        const e = Math.min(x, y, 15 - x, 15 - y);
        return e === 0 ? (x === 0 || y === 0 ? shade(base, 1.18) : other) : shade(base, 0.97 + hash(x >> 1, y >> 1, seed) * 0.06);
      }
      case "kaca": {
        const e = Math.min(x, y, 15 - x, 15 - y);
        return e === 0 ? shade(base, 0.8) : (x + y) % 11 < 2 ? shade(base, 1.4) : base;
      }
      case "kristal": {
        const k = (x * 2 + y * 3 + Math.floor(hash(x >> 2, y >> 2, seed) * 6)) % 12;
        return k < 2 ? shade(base, 1.45) : k < 6 ? base : k < 9 ? shade(base, 0.82) : other;
      }
      case "daun":
        return hash(x, y, seed) < 0.22 ? shade(base, 0.55) : shade(base, tone(x, y) * 1.02);
      case "rumput":
        return hash(x, y, seed) < 0.3 ? shade(base, 1.18) : hash(x + 9, y, seed) < 0.25 ? other : shade(base, tone(x, y));
      default:
        return shade(base, tone(x >> (hash(y, 1, seed) > 0.5 ? 1 : 0), y));
    }
  };
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) out.set([...at(x, y), 255], (y * 16 + x) * 4);
  return out;
}

/** Tekstur satu blok untuk pratinjau, termasuk blok buatan sendiri. */
export function lookPixels(look) {
  if (look.pattern !== "own") return blockPixels(look.color, look.pattern);
  if (look.own.type === "blok") return blockPixels(look.own.color, look.own.blockPattern, look.own.color2);
  const stone = { nether: "#612626", end: "#dbde9e" }[look.own.dimension] ?? (look.deep ? "#505052" : "#7d7d7d");
  const px = blockPixels(stone, "bintik");
  const ore = orePixels(look.own);
  for (let i = 0; i < px.length; i += 4) if (ore[i + 3]) px.set(ore.subarray(i, i + 4), i);
  return px;
}
