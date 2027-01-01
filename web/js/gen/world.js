// Tab Dunia: ore, blok, struktur, dan bioma untuk mod Java. Di sini hanya angka dan pilihan yang dikirim;
// file world generation-nya dibuat mod, karena satu file yang salah bisa membuat dunia gagal dibuka.
import { ID_RE, REF_RE, clamp, isHex, json, langText, num, presetIdentity, ref } from "../util.js";
import { blockError, blockPixels, orePixels } from "./blocks.js";
import { parseDropLine } from "./mob.js";
import { encodePng } from "./png.js";
import { dataUrlToBytes } from "./visual.js";
import { BUILDINGS, Vox, buildStructure, rng, structureJson } from "./voxel.js";

export const WORLD_TYPES = { ore: "Ore (bijih di bawah tanah)", blok: "Blok bangunan / tanah", struktur: "Struktur (bangunan di dunia)", bioma: "Bioma (wilayah baru)" };
// Nether dan End ditutup di mod sejak 2026-12-25. Tetap ada di daftar supaya paket lama masih terbaca.
export const DIMENSIONS = { overworld: "Overworld", nether: "Nether (ditutup di mod)", end: "The End (ditutup di mod)" };
const CLOSED = "Nether dan End ditutup di mod Mineadd, jadi pemain tidak akan menemukan ini. Pakai Overworld.";
export const TREE_SHAPES = { bulat: "Bulat (seperti oak)", besar: "Bercabang besar", cemara: "Cemara", payung: "Payung (seperti acacia)", raksasa: "Raksasa (batang 2x2)", jamur: "Jamur raksasa", mati: "Mati tanpa daun" };

/** Bioma darat overworld yang boleh ditumpangi bioma baru. */
export const HOSTS = [
  ["plains", "Padang rumput"], ["sunflower_plains", "Padang bunga matahari"], ["forest", "Hutan"], ["flower_forest", "Hutan bunga"], ["birch_forest", "Hutan birch"],
  ["old_growth_birch_forest", "Hutan birch tua"], ["dark_forest", "Hutan gelap"], ["taiga", "Taiga"], ["old_growth_pine_taiga", "Taiga pinus tua"], ["old_growth_spruce_taiga", "Taiga cemara tua"],
  ["snowy_plains", "Padang salju"], ["snowy_taiga", "Taiga salju"], ["ice_spikes", "Paku es"], ["meadow", "Padang gunung"], ["cherry_grove", "Kebun sakura"], ["grove", "Hutan lereng salju"],
  ["savanna", "Savana"], ["savanna_plateau", "Dataran tinggi savana"], ["desert", "Gurun"], ["jungle", "Rimba"], ["sparse_jungle", "Rimba jarang"], ["bamboo_jungle", "Rimba bambu"],
  ["swamp", "Rawa"], ["mangrove_swamp", "Rawa bakau"], ["badlands", "Badlands"], ["wooded_badlands", "Badlands berhutan"], ["windswept_hills", "Bukit berangin"], ["windswept_forest", "Hutan berangin"], ["stony_peaks", "Puncak batu"], ["jagged_peaks", "Puncak runcing"],
];
/** Nama kelompok bioma yang dikenal mod. */
export const BIOME_GROUPS = [
  ["darat", "Semua daratan"], ["overworld", "Semua overworld, termasuk laut"], ["plains", "Padang rumput"], ["forest", "Hutan"], ["birch", "Hutan birch"], ["taiga", "Taiga"], ["jungle", "Rimba"], ["savanna", "Savana"], ["desert", "Gurun"],
  ["mesa", "Badlands"], ["swamp", "Rawa"], ["mountains", "Gunung"], ["ice_plains", "Padang salju"], ["beach", "Pantai"], ["ocean", "Laut"], ["nether", "Nether (ditutup di mod)"], ["end", "The End (ditutup di mod)"],
];

export const WORLD_DEFAULTS = {
  id: "", name: "", type: "ore", preset: "",
  // ore & blok
  color: "#4aa3ff", color2: "", pattern: "bongkah", blockPattern: "bintik", textureFile: null,
  hardness: 3, tool: "pickaxe", level: "iron", light: 0, sound: "stone", xpMin: 0, xpMax: 0, falling: false, soil: false,
  dropItem: "", dropMin: 1, dropMax: 1,
  // letak ore
  sourceBlock: "", dimension: "overworld", veinSize: 6, perChunk: 6, minY: -60, maxY: 40, spread: "uniform", hidden: 0,
  // struktur
  source: "template", nbtFile: null, template: "menara", style: "batu", size: 11, floors: 3, worn: 20, roof: true, seed: 1, variants: 3,
  wallBlock: "", floorBlock: "", pillarBlock: "",
  place: "surface", biomes: "darat", spacing: 32, undergroundMin: -40, undergroundMax: 10, sinkExtra: 0,
  loot: "minecraft:iron_ingot 2-5\nminecraft:gold_ingot 1-3 60%\nminecraft:diamond 1-2 25%\nminecraft:bread 1-4 70%", spawnerMob: "minecraft:zombie", bossMob: "",
  // bioma
  hosts: ["plains", "forest"], share: 35, temperature: 0.7, downfall: 0.6, rain: true, village: "", keepPlants: false, keepAnimals: true, keepMonsters: true,
  skyColor: "#7ba4ff", fogColor: "#c0d8ff", waterColor: "#3f76e4", waterFogColor: "#050533", grassColor: "#79c05a", foliageColor: "#59ae30",
  particleOn: false, particleColor: "#ffffff", particleAmount: 5, particleFall: "melayang",
  groundTop: "minecraft:grass_block", groundUnder: "minecraft:dirt", groundRock: "",
  trees: [{ shape: "bulat", trunk: "minecraft:oak_log", leaves: "minecraft:oak_leaves", height: 5, radius: 2, count: 4 }],
  plants: [{ block: "minecraft:short_grass", count: 6 }],
  rocks: [],
  mobs: [],
};

const T = (shape, trunk, leaves, height, radius, count) => ({ shape, trunk: `minecraft:${trunk}`, leaves: `minecraft:${leaves}`, height, radius, count });
const P = (block, count) => ({ block: `minecraft:${block}`, count });

export const WORLD_PRESETS = {
  ore: {
    safir: { label: "Safir (langka, dalam)", v: { name: "Bijih Safir", color: "#3f7bff", pattern: "kristal", level: "iron", veinSize: 5, perChunk: 4, minY: -60, maxY: 20, spread: "trapezoid", xpMin: 3, xpMax: 7, dropItem: "minecraft:diamond" } },
    perak: { label: "Perak (umum)", v: { name: "Bijih Perak", color: "#d5dbe6", pattern: "bongkah", level: "stone", veinSize: 9, perChunk: 14, minY: -30, maxY: 90, spread: "uniform", dropItem: "" } },
    mithril: { label: "Mithril (sangat langka, menyala)", v: { name: "Bijih Mithril", color: "#58f0d0", pattern: "urat", level: "diamond", hardness: 6, light: 5, veinSize: 3, perChunk: 1, minY: -63, maxY: -30, spread: "uniform", hidden: 50, xpMin: 5, xpMax: 10, dropItem: "" } },
    api: { label: "Batu api (dalam, dekat lava)", v: { name: "Bijih Bara", color: "#ff7a1a", pattern: "bintik", level: "stone", light: 7, sound: "nether", veinSize: 5, perChunk: 4, minY: -60, maxY: -20, dropItem: "minecraft:blaze_powder" } },
    kosmik: { label: "Bijih bintang (puncak gunung)", v: { name: "Bijih Bintang", color: "#e58bff", pattern: "kristal", level: "diamond", light: 9, veinSize: 4, perChunk: 6, minY: 140, maxY: 256, dropItem: "minecraft:ender_pearl" } },
  },
  blok: {
    bata: { label: "Bata berwarna", v: { name: "Bata Arcane", color: "#6a5a9a", blockPattern: "bata", hardness: 2.5, tool: "pickaxe", level: "none", sound: "stone" } },
    tanah: { label: "Tanah bioma (bisa ditanami)", v: { name: "Tanah Ungu", color: "#7a4a9e", blockPattern: "rumput", hardness: 0.6, tool: "shovel", level: "none", sound: "grass", soil: true } },
    kristal: { label: "Kristal menyala", v: { name: "Blok Kristal", color: "#62e6ff", blockPattern: "kristal", hardness: 1.5, tool: "pickaxe", level: "none", sound: "amethyst", light: 12 } },
    papan: { label: "Papan kayu", v: { name: "Papan Kelam", color: "#5a3a52", blockPattern: "papan", hardness: 2, tool: "axe", level: "none", sound: "wood" } },
    pasir: { label: "Pasir (jatuh)", v: { name: "Pasir Abu", color: "#8f8a94", blockPattern: "bintik", hardness: 0.5, tool: "shovel", level: "none", sound: "sand", falling: true } },
  },
  struktur: Object.fromEntries(Object.entries({
    menara: { name: "Menara Penyihir", style: "batu", spawnerMob: "minecraft:skeleton", spacing: 30 },
    reruntuhan: { name: "Reruntuhan Aula", style: "hutan", spawnerMob: "minecraft:zombie", spacing: 22, worn: 45 },
    kuil: { name: "Kuil Pasir", style: "gurun", biomes: "desert, mesa", spawnerMob: "minecraft:husk", spacing: 34, worn: 25 },
    rumah: { name: "Pondok Hutan", style: "hutan", biomes: "forest, taiga", spawnerMob: "", spacing: 24, worn: 5 },
    makam: { name: "Makam Kuno", style: "makam", spawnerMob: "minecraft:skeleton", spacing: 34, worn: 40 },
    arena: { name: "Arena Bos", style: "deepslate", spawnerMob: "minecraft:zombie", spacing: 48, worn: 25 },
    obelisk: { name: "Obelisk", style: "kristal", spawnerMob: "", spacing: 18, worn: 10 },
  }).map(([k, v]) => [k, { label: BUILDINGS[k].label, v: { template: k, size: BUILDINGS[k].size, floors: BUILDINGS[k].floors, ...v } }])),
  bioma: {
    sakura_ungu: { label: "Hutan ungu ajaib", v: { name: "Hutan Senja", hosts: ["plains", "forest", "flower_forest"], share: 35, temperature: 0.7, downfall: 0.7, skyColor: "#a98bff", fogColor: "#dcc6ff", waterColor: "#7a4dff", waterFogColor: "#1d0a40", grassColor: "#b57bff", foliageColor: "#d985ff", particleOn: true, particleColor: "#e8b0ff", particleAmount: 6, particleFall: "melayang", trees: [T("besar", "dark_oak_log", "oak_leaves", 7, 2, 5), T("bulat", "cherry_log", "cherry_leaves", 5, 2, 3)], plants: [P("short_grass", 8), P("allium", 2), P("fern", 2)], rocks: [], mobs: [] } },
    es: { label: "Padang es abadi", v: { name: "Padang Beku", hosts: ["snowy_plains", "snowy_taiga"], share: 45, temperature: -0.5, downfall: 0.6, skyColor: "#a8d4ff", fogColor: "#e6f4ff", waterColor: "#6ad0ff", waterFogColor: "#0a2a4a", grassColor: "#9ad0c8", foliageColor: "#8ad8e0", particleOn: true, particleColor: "#ffffff", particleAmount: 8, particleFall: "turun", groundTop: "minecraft:snow_block", groundUnder: "minecraft:packed_ice", groundRock: "minecraft:blue_ice", trees: [T("cemara", "spruce_log", "spruce_leaves", 9, 2, 2), T("mati", "birch_log", "birch_leaves", 5, 2, 1)], plants: [], rocks: [P("packed_ice", 1)], mobs: [{ mob: "minecraft:stray", weight: 60, min: 1, max: 3 }] } },
    lava: { label: "Tanah hangus", v: { name: "Tanah Hangus", hosts: ["badlands", "savanna", "desert"], share: 35, temperature: 2, downfall: 0, rain: false, skyColor: "#7a3a2a", fogColor: "#4a201a", waterColor: "#a04020", waterFogColor: "#2a0a05", grassColor: "#5a4a3a", foliageColor: "#6a3a2a", particleOn: true, particleColor: "#ff8a30", particleAmount: 10, particleFall: "naik", groundTop: "minecraft:basalt", groundUnder: "minecraft:blackstone", groundRock: "minecraft:blackstone", trees: [T("mati", "dark_oak_log", "oak_leaves", 6, 2, 3)], plants: [], rocks: [P("magma_block", 2), P("blackstone", 1)], keepAnimals: false, mobs: [{ mob: "minecraft:husk", weight: 80, min: 1, max: 4 }] } },
    jamur: { label: "Hutan jamur menyala", v: { name: "Hutan Spora", hosts: ["dark_forest", "birch_forest", "forest"], share: 45, temperature: 0.8, downfall: 0.9, skyColor: "#4a7a7a", fogColor: "#3a5a5a", waterColor: "#2fbfa0", waterFogColor: "#06302a", grassColor: "#3f8f7a", foliageColor: "#4fb59a", particleOn: true, particleColor: "#7fffd0", particleAmount: 8, particleFall: "naik", groundTop: "minecraft:mycelium", groundUnder: "minecraft:dirt", trees: [T("jamur", "mushroom_stem", "red_mushroom_block", 6, 2, 3), T("jamur", "mushroom_stem", "warped_wart_block", 6, 3, 2)], plants: [P("red_mushroom", 2), P("brown_mushroom", 2)], rocks: [P("mossy_cobblestone", 1)], mobs: [] } },
    kristal: { label: "Lembah kristal", v: { name: "Lembah Kristal", hosts: ["meadow", "windswept_hills", "plains"], share: 30, temperature: 0.5, downfall: 0.4, skyColor: "#8ad0ff", fogColor: "#d8f0ff", waterColor: "#40e0ff", waterFogColor: "#053a4a", grassColor: "#9affda", foliageColor: "#a0f0ff", particleOn: true, particleColor: "#b0f0ff", particleAmount: 4, particleFall: "melayang", groundRock: "minecraft:calcite", trees: [T("payung", "birch_log", "azalea_leaves", 5, 2, 2)], plants: [P("short_grass", 6), P("azure_bluet", 2)], rocks: [P("amethyst_block", 2), P("calcite", 1)], mobs: [] } },
  },
};

/** Mengganti pengaturan jenis ini dengan preset. ID yang sudah diketik tetap. */
export function applyWorldPreset(entry, key) {
  const p = WORLD_PRESETS[entry.type]?.[key];
  if (!p) return entry;
  const before = Object.values(WORLD_PRESETS).find((g) => g[entry.preset])?.[entry.preset].v;
  const who = presetIdentity(entry, before, p.v);
  // Mulai dari nilai awal supaya sisa contoh sebelumnya tidak tertinggal
  for (const k of Object.keys(WORLD_DEFAULTS)) if (k !== "type" && k !== "textureFile" && k !== "nbtFile") entry[k] = structuredClone(WORLD_DEFAULTS[k]);
  Object.assign(entry, structuredClone(p.v), { preset: key, ...who });
  return entry;
}

/** Semua bioma darat, termasuk buatan sendiri: bangunan tidak muncul di tengah laut. */
const land = (project) => [...HOSTS.map(([k]) => `minecraft:${k}`), ...(project.worldgen ?? []).filter((b) => b.type === "bioma" && ID_RE.test(b.id ?? "")).map((b) => `${project.namespace}:${b.id}`)];
const list = (v) => String(v ?? "").split(/[\s,]+/).filter(Boolean);
const FALL = { melayang: -0.01, turun: 0.08, naik: -0.08 };

/** Peti: tiap baris drop jadi satu undian. */
function chestLoot(text) {
  const pools = [];
  for (const line of String(text ?? "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean)) {
    const d = parseDropLine(line);
    if (!d || !REF_RE.test(d.item)) continue;
    const pool = { rolls: 1, entries: [{ type: "minecraft:item", name: d.item, functions: [{ function: "minecraft:set_count", count: d.min === d.max ? d.min : { type: "minecraft:uniform", min: d.min, max: d.max } }] }] };
    if (d.chance < 1) pool.conditions = [{ condition: "minecraft:random_chance", chance: +d.chance.toFixed(3) }];
    pools.push(pool);
  }
  return { type: "minecraft:chest", pools };
}

function blockEntry(w, id, base, ns) {
  const hard = clamp(num(w.hardness, 3), 0, 100);
  const out = {
    id, base, hardness: base === "deepslate" ? +(hard * 1.5).toFixed(2) : hard, tool: w.tool, level: w.level, light: clamp(Math.round(num(w.light, 0)), 0, 15),
    sound: base === "deepslate" ? "deepslate" : w.sound, xp: [clamp(Math.round(num(w.xpMin, 0)), 0, 100), clamp(Math.round(num(w.xpMax, 0)), 0, 100)].sort((a, b) => a - b),
  };
  if (w.type === "blok") Object.assign(out, { falling: Boolean(w.falling), soil: Boolean(w.soil) });
  const drop = ref(w.dropItem, ns);
  if (drop) {
    const min = clamp(Math.round(num(w.dropMin, 1)), 0, 64);
    out.drop = { item: drop, min, max: clamp(Math.round(num(w.dropMax, 1)), min, 64) };
  }
  return out;
}

/**
 * @returns {{files: any[], snippets: any[], errors: string[], warnings: string[], java: null | {files: {path: string, content: any}[], lang: Record<string, string>, blocks?: any[], ores?: any[], structures?: any[], biomes?: any[]}}}
 *   files kosong karena ini tidak ada di Bedrock; hasilnya di java.
 */
export function generateWorld(input, project) {
  const w = { ...WORLD_DEFAULTS, ...input };
  const ns = project.namespace;
  const errors = [];
  const warnings = [];
  const java = { files: [], lang: {} };
  const out = { files: [], snippets: [], errors, warnings, java };
  if (!ID_RE.test(w.id)) errors.push("ID wajib diisi, hanya huruf kecil, angka, dan _.");
  if (!langText(w.name)) errors.push("Nama wajib diisi.");
  if (!WORLD_TYPES[w.type]) errors.push(`Jenis "${w.type}" tidak dikenal.`);
  if ((project.items ?? []).some((i) => i.id && (i.id === w.id || `deepslate_${w.id}` === i.id)) && (w.type === "ore" || w.type === "blok")) errors.push(`ID "${w.id}" sudah dipakai di tab Item.`);
  const needBlock = (v, what) => {
    const id = ref(v);
    const e = REF_RE.test(id) ? blockError(id, project) : `${what}: "${v}" bukan id blok.`;
    if (e) errors.push(e.startsWith("Blok") ? `${what}: ${e}` : e);
    return id;
  };
  const needMob = (v, what) => {
    const id = ref(v, ns);
    if (!REF_RE.test(id)) errors.push(`${what}: "${v}" bukan id mob.`);
    else if (id.startsWith(`${ns}:`) && !(project.mobs ?? []).some((m) => `${ns}:${m.id}` === id)) errors.push(`${what}: mob "${id}" belum ada di tab Mob.`);
    return id;
  };
  if (w.type === "ore") oreEntry(w, ns, java, warnings, needBlock);
  else if (w.type === "blok") blockOnly(w, ns, java);
  else if (w.type === "struktur") structureEntry(w, ns, java, errors, warnings, needBlock, needMob, project);
  else if (w.type === "bioma") biomeEntry(w, ns, java, errors, warnings, needBlock, needMob);
  if (errors.length) out.java = null;
  return out;
}

const texture = (w, pixels) => (w.textureFile?.dataUrl ? dataUrlToBytes(w.textureFile.dataUrl) : encodePng(16, 16, pixels));

function blockOnly(w, ns, java) {
  java.blocks = [blockEntry(w, w.id, "full", ns)];
  java.lang[`block.${ns}.${w.id}`] = langText(w.name);
  java.files.push({ path: `assets/${ns}/textures/block/${w.id}.png`, content: texture(w, blockPixels(w.color, w.blockPattern, w.color2)) });
}

function oreEntry(w, ns, java, warnings, needBlock) {
  const over = w.dimension === "overworld";
  const ore = {
    id: w.id, dimension: w.dimension, size: clamp(Math.round(num(w.veinSize, 6)), 1, 64), minY: Math.round(num(w.minY, -60)), maxY: Math.round(num(w.maxY, 40)),
    shape: w.spread, hidden: clamp(num(w.hidden, 0), 0, 100) / 100,
  };
  if (ore.minY > ore.maxY) [ore.minY, ore.maxY] = [ore.maxY, ore.minY];
  const per = clamp(num(w.perChunk, 6), 0.01, 100);
  if (per >= 1) ore.count = Math.round(per);
  else ore.rarity = Math.round(1 / per);
  if (w.sourceBlock) {
    ore.block = needBlock(w.sourceBlock, "Blok ore");
    const deep = ore.block.replace("minecraft:", "minecraft:deepslate_");
    if (over && !blockError(deep, {})) ore.deepslate = deep;
  } else {
    const base = { overworld: "stone", nether: "netherrack", end: "end_stone" }[w.dimension] ?? "stone";
    java.blocks = [blockEntry(w, w.id, base, ns)];
    java.lang[`block.${ns}.${w.id}`] = langText(w.name);
    const png = texture(w, orePixels(w));
    java.files.push({ path: `assets/${ns}/textures/block/${w.id}.png`, content: png });
    ore.block = `${ns}:${w.id}`;
    if (over) {
      java.blocks.push(blockEntry(w, `deepslate_${w.id}`, "deepslate", ns));
      java.lang[`block.${ns}.deepslate_${w.id}`] = `${langText(w.name)} Deepslate`;
      java.files.push({ path: `assets/${ns}/textures/block/deepslate_${w.id}.png`, content: png });
      ore.deepslate = `${ns}:deepslate_${w.id}`;
    }
    if (!w.dropItem) warnings.push("Barang yang keluar kosong, jadi yang didapat adalah blok ore-nya sendiri. Isi \"Barang yang keluar\" atau buat resep tungku dari blok ini.");
  }
  if (per * ore.size > 300) warnings.push(`Sampai ${Math.round(per * ore.size)} blok per chunk: ore ini akan memenuhi gua. Sebagai patokan, besi bawah tanah vanilla 10 gumpalan berisi 9.`);
  if (!over) warnings.push(CLOSED);
  const lo = over ? -64 : 0, hi = over ? 319 : 127;
  if (ore.minY < lo || ore.maxY > hi) warnings.push(`Ketinggian di ${DIMENSIONS[w.dimension]} hanya ${lo} sampai ${hi}, sisanya dipotong.`);
  java.ores = [ore];
}

function structureEntry(w, ns, java, errors, warnings, needBlock, needMob, project) {
  for (const [k, what] of [["wallBlock", "Blok dinding"], ["floorBlock", "Blok lantai"], ["pillarBlock", "Blok tiang"]]) if (w[k]) w[k] = needBlock(w[k], what);
  const spawner = w.spawnerMob ? needMob(w.spawnerMob, "Spawner") : "";
  const boss = w.bossMob ? needMob(w.bossMob, "Penghuni") : "";
  const s = { id: w.id, place: w.place, spacing: clamp(Math.round(num(w.spacing, 32)), 2, 512), biomes: list(w.biomes).flatMap((b) => (b === "darat" ? land(project) : [b])) };
  let sink = 0;
  if (w.source === "file") {
    if (!w.nbtFile?.dataUrl) return void errors.push("Pilih file .nbt dari Structure Block dulu.");
    const bytes = dataUrlToBytes(w.nbtFile.dataUrl);
    if (bytes[0] !== 0x1f || bytes[1] !== 0x8b) return void errors.push("File ini bukan struktur Java (.nbt dari Structure Block). File .mcstructure milik Bedrock tidak bisa dipakai.");
    java.files.push({ path: `data/${ns}/structure/${w.id}.nbt`, content: bytes });
    s.variants = [w.id];
  } else {
    if (errors.length) return;
    s.variants = [];
    const n = clamp(Math.round(num(w.variants, 3)), 1, 5);
    for (let i = 0; i < n; i++) {
      const built = buildStructure(w, i);
      if (Math.max(...built.size) > 48) return void errors.push(`Bangunan ${built.size.join(" x ")} blok, batas Minecraft 48 per sisi. Kecilkan ukurannya.`);
      sink = built.sink;
      const name = `${w.id}_${i + 1}`;
      s.variants.push(name);
      java.files.push({ path: `data/${ns}/mineadd/structure/${name}.json`, content: JSON.stringify(structureJson(built, { loot: `${ns}:chests/${w.id}`, spawner, boss })) });
    }
    java.files.push({ path: `data/${ns}/loot_table/chests/${w.id}.json`, content: json(chestLoot(w.loot)) });
  }
  s.sink = clamp(sink + Math.round(num(w.sinkExtra, 0)), 0, 40);
  if (w.place === "underground" || w.place === "nether") {
    s.minY = Math.round(num(w.undergroundMin, -40));
    s.maxY = Math.round(num(w.undergroundMax, 10));
    if (w.place === "nether") (s.minY = Math.max(32, s.minY)), (s.maxY = Math.max(s.minY, s.maxY, 70));
  }
  if (["nether", "end"].includes(w.place)) warnings.push(CLOSED);
  if (s.spacing < 10) warnings.push("Jarak di bawah 10 chunk: bangunannya akan muncul di mana-mana.");
  java.structures = [s];
  java.lang[`structure.${ns}.${w.id}`] = langText(w.name);
}

function biomeEntry(w, ns, java, errors, warnings, needBlock, needMob) {
  const hosts = (w.hosts ?? []).filter((h) => HOSTS.some(([k]) => k === h));
  if (!hosts.length) errors.push("Pilih minimal satu bioma vanilla yang wilayahnya dipakai.");
  const count = (v, d) => clamp(num(v, d), 0.01, 60);
  const b = {
    id: w.id, hosts: hosts.map((h) => `minecraft:${h}`), share: clamp(num(w.share, 35), 1, 100),
    temperature: clamp(num(w.temperature, 0.7), -1, 2), downfall: clamp(num(w.downfall, 0.5), 0, 1), rain: Boolean(w.rain), village: w.village || "",
    colors: { sky: w.skyColor, fog: w.fogColor, water: w.waterColor, water_fog: w.waterFogColor, grass: w.grassColor, foliage: w.foliageColor },
    ground: { top: needBlock(w.groundTop || "grass_block", "Permukaan tanah"), under: needBlock(w.groundUnder || "dirt", "Bawah permukaan") },
    keepPlants: Boolean(w.keepPlants), keepAnimals: Boolean(w.keepAnimals), keepMonsters: Boolean(w.keepMonsters),
    trees: (w.trees ?? []).map((t) => ({ shape: TREE_SHAPES[t.shape] ? t.shape : "bulat", trunk: needBlock(t.trunk || "oak_log", "Batang pohon"), leaves: needBlock(t.leaves || "oak_leaves", "Daun pohon"), height: clamp(Math.round(num(t.height, 5)), 2, 30), radius: clamp(Math.round(num(t.radius, 2)), 1, 4), count: count(t.count, 3) })),
    plants: (w.plants ?? []).filter((p) => p.block).map((p) => ({ block: needBlock(p.block, "Tanaman"), count: count(p.count, 2) })),
    rocks: (w.rocks ?? []).filter((p) => p.block).map((p) => ({ block: needBlock(p.block, "Bongkahan"), count: count(p.count, 1) })),
    mobs: (w.mobs ?? []).filter((m) => m.mob).map((m) => { const min = clamp(Math.round(num(m.min, 1)), 1, 10); return { mob: needMob(m.mob, "Mob bioma"), weight: clamp(Math.round(num(m.weight, 40)), 1, 1000), min, max: clamp(Math.round(num(m.max, 3)), min, 10) }; }),
  };
  if (w.groundRock) b.ground.rock = needBlock(w.groundRock, "Batu bawah");
  if (w.particleOn) b.particle = { color: isHex(w.particleColor) ? w.particleColor : "#ffffff", amount: clamp(num(w.particleAmount, 5), 0, 50) / 1000, scale: 0.7, gravity: FALL[w.particleFall] ?? 0 };
  if (b.temperature < 0.15 && b.rain) warnings.push("Suhu di bawah 0,15: hujannya jadi salju dan air membeku.");
  const trees = b.trees.reduce((s, t) => s + t.count, 0);
  if (trees > 25) warnings.push(`${Math.round(trees)} pohon per chunk. Hutan gelap sekitar 16, lebih dari itu berat di HP dan komputer lama.`);
  if (b.trees.length && !/grass_block|dirt|podzol|mycelium|moss/.test(b.ground.top) && !b.ground.top.startsWith(`${ns}:`)) warnings.push("Permukaan ini bukan tanah: pohon tetap tumbuh saat dunia dibuat, tapi bunga dan bibit tidak bisa hidup di atasnya.");
  java.biomes = [b];
  java.lang[`biome.${ns}.${w.id}`] = langText(w.name);
}

// ---------------- pratinjau bioma ----------------

/** Sepotong wilayah bioma untuk digambar: tanah berbukit, kolam, pohon, tanaman, dan batu. */
export function biomeScene(w, seed = 1) {
  const N = 26;
  const r = rng(seed * 31 + 7);
  const v = new Vox();
  const top = ref(w.groundTop || "grass_block");
  const under = ref(w.groundUnder || "dirt");
  const rock = ref(w.groundRock || "stone");
  const height = (x, z) => Math.round(4 + Math.sin(x * 0.23 + seed) * 1.5 + Math.cos(z * 0.19 + seed * 2) * 1.6 + Math.sin((x + z) * 0.11) * 1.2);
  const level = 3;
  for (let x = 0; x < N; x++) for (let z = 0; z < N; z++) {
    const h = height(x, z);
    for (let y = 0; y <= h; y++) v.set(x, y, z, y === h ? (h < level ? under : top) : y > h - 3 ? under : rock);
    for (let y = h + 1; y <= level; y++) v.set(x, y, z, "water");
  }
  const spots = [];
  const spot = (gap) => {
    for (let i = 0; i < 40; i++) {
      const x = 3 + Math.floor(r() * (N - 6)), z = 3 + Math.floor(r() * (N - 6));
      if (height(x, z) < level || spots.some((s) => Math.hypot(s[0] - x, s[1] - z) < gap)) continue;
      spots.push([x, z]);
      return [x, height(x, z) + 1, z];
    }
    return null;
  };
  // Potongan ini sekitar 2,6 chunk, dibatasi supaya bentuk pohonnya masih terlihat.
  for (const t of w.trees ?? []) {
    const n = Math.min(5, Math.max(1, Math.round(num(t.count, 1) * 1.3)));
    for (let i = 0; i < n; i++) {
      const p = spot(4);
      if (p) tree(v, p, t, r);
    }
  }
  for (const o of w.rocks ?? []) for (let i = 0; i < Math.min(4, Math.max(1, Math.round(num(o.count, 1) * 2))); i++) {
    const p = o.block && spot(3);
    if (p) for (let x = -1; x <= 1; x++) for (let y = -1; y <= 1; y++) for (let z = -1; z <= 1; z++) if (Math.abs(x) + Math.abs(y) + Math.abs(z) < 3 - r()) v.set(p[0] + x, p[1] + y, p[2] + z, o.block);
  }
  for (const o of w.plants ?? []) for (let i = 0; i < Math.min(60, Math.round(num(o.count, 1) * 7)); i++) {
    const x = Math.floor(r() * N), z = Math.floor(r() * N), y = height(x, z) + 1;
    if (o.block && y > level && !v.get(x, y, z)) v.set(x, y, z, o.block);
  }
  const { size, lo } = v.bounds();
  return { size, blocks: new Map([...v.map].map(([k, b]) => { const [x, y, z] = k.split(",").map(Number); return [`${x - lo[0]},${y - lo[1]},${z - lo[2]}`, b]; })) };
}

function tree(v, [x, y, z], t, r) {
  const trunk = t.trunk || "oak_log";
  const leaves = t.leaves || "oak_leaves";
  const R = clamp(Math.round(num(t.radius, 2)), 1, 4);
  const H = clamp(Math.round(num(t.height, 5)), 2, 30) + Math.floor(r() * 3);
  const leaf = (a, b, c) => { if (!v.get(a, b, c)) v.set(a, b, c, leaves); };
  const disc = (cy, q, cx = x, cz = z, corner = false) => { for (let a = -q; a <= q; a++) for (let c = -q; c <= q; c++) if (corner || q === 0 || Math.abs(a) + Math.abs(c) < q * 2) leaf(cx + a, cy, cz + c); };
  const post = (n, cx = x, cz = z, from = 0) => { for (let i = from; i < n; i++) v.set(cx, y + i, cz, trunk); };
  switch (t.shape) {
    case "cemara": {
      post(H);
      let q = 0;
      for (let cy = y + H; cy > y + 1; cy--) (disc(cy, q), (q = q >= R ? 0 : q + 1));
      break;
    }
    case "besar":
      post(H);
      for (const [a, c] of [[0, 0], [2, 1], [-2, -1], [1, -2]]) for (const [dy, q] of [[-1, R - 1], [0, R], [1, R], [2, R - 1]]) disc(y + H - (a ? 2 : 0) + dy, q, x + a, z + c);
      break;
    case "payung":
    case "mati": {
      const dx = r() < 0.5 ? 1 : -1;
      post(H - 2);
      v.set(x + dx, y + H - 2, z, trunk); v.set(x + dx * 2, y + H - 1, z, trunk);
      v.set(x - dx, y + H - 3, z, trunk); v.set(x - dx * 2, y + H - 2, z, trunk);
      if (t.shape === "payung") (disc(y + H, R + 1, x + dx * 2), disc(y + H + 1, R - 1, x + dx * 2, z, true), disc(y + H - 1, R, x - dx * 2));
      break;
    }
    case "raksasa":
      for (const [a, c] of [[0, 0], [1, 0], [0, 1], [1, 1]]) post(H, x + a, z + c);
      for (let k = 0; k <= Math.max(3, H / 2); k++) { const q = Math.min(4, Math.floor(k / 2)); for (let a = -q; a <= q + 1; a++) for (let c = -q; c <= q + 1; c++) if (q === 0 || Math.abs(a - 0.5) + Math.abs(c - 0.5) < q * 2) leaf(x + a, y + H + 1 - k, z + c); }
      break;
    case "jamur": {
      const h = 5 + Math.floor(r() * 2);
      post(h);
      for (let a = -R; a <= R; a++) for (let c = -R; c <= R; c++) {
        const edge = Math.max(Math.abs(a), Math.abs(c));
        if (edge < R) leaf(x + a, y + h, z + c);
        else if (Math.abs(a) !== Math.abs(c)) for (let k = 1; k <= 3; k++) leaf(x + a, y + h - k, z + c);
      }
      break;
    }
    default:
      post(H);
      disc(y + H - 2, R); disc(y + H - 1, R); disc(y + H, Math.max(1, R - 1), x, z, true); disc(y + H + 1, Math.max(1, R - 1));
  }
}

/** Warna rumput dan daun ikut bioma. Di game warnanya dikalikan tekstur abu-abu, jadi selalu lebih gelap dari yang dipilih. */
export function biomeTint(w) {
  const dim = (hex, k) => (isHex(hex) ? "#" + [1, 3, 5].map((i) => Math.round(parseInt(hex.slice(i, i + 2), 16) * k).toString(16).padStart(2, "0")).join("") : hex);
  const grass = dim(w.grassColor, 0.6);
  const t = { "minecraft:grass_block": grass, "minecraft:short_grass": grass, "minecraft:tall_grass": grass, "minecraft:fern": grass, "minecraft:large_fern": grass, "minecraft:water": w.waterColor };
  for (const k of ["oak", "jungle", "acacia", "dark_oak", "mangrove"]) t[`minecraft:${k}_leaves`] = dim(w.foliageColor, 0.55);
  return t;
}
