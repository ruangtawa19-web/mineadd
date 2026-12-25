// Pembuat shader Java (Iris / OptiFine). Isi entri -> shaderpack lengkap (folder shaders/).
// GLSL-nya ada di shader_glsl.js; di sini hanya pengaturan, daftar program, dan daftar blok.
import { ID_RE, clamp, isHex, langText, num } from "../util.js";
import { LIB, PROGRAMS } from "./shader_glsl.js";

export const SHADER_DEFAULTS = {
  id: "", name: "", preset: "",
  skyTop: "#5a9bf0", skyHorizon: "#bcdcf8", sunColor: "#ffedd0", sunPower: 1, duskColor: "#ff8a45",
  nightColor: "#7f9ee6", nightPower: 1, ambient: 1, stars: 1, fog: 0.4, rays: 0.5,
  shadows: true, shadowPixels: true, shadowSoft: 0.3, shadowStrength: 0.95, shadowDistance: 96, shadowRes: 2048, lightSteps: 0,
  torchColor: "#ffb066", torchPower: 1, caveLight: 0.4, glow: 1, handLight: true,
  waterColor: "#2f7fc4", waterAlpha: 0.55, waterWave: 1, waterReflect: 2, wind: 1,
  exposure: 1, contrast: 0.25, saturation: 1.1, warmth: 0, bloom: 0.5, vignette: 0.15, outline: 0,
};

const LIGHT = { shadowSoft: 0, shadowDistance: 64, shadowRes: 1024, waterReflect: 1, bloom: 0, rays: 0 };
export const SHADER_PRESETS = {
  cerah: { label: "Cerah alami", set: {} },
  senja: { label: "Senja hangat", set: { skyTop: "#5d86d8", skyHorizon: "#ffd9ae", sunColor: "#ffd79a", duskColor: "#ff6a3a", sunPower: 1.1, fog: 0.8, rays: 1, warmth: 0.35, bloom: 0.7, vignette: 0.25, waterColor: "#3f7fa8" } },
  kartun: { label: "Kartun (garis tepi)", set: { skyTop: "#3f9dff", skyHorizon: "#c8f0ff", sunColor: "#fff6dc", ambient: 1.2, lightSteps: 2, shadowSoft: 0, fog: 0.15, saturation: 1.4, contrast: 0.35, outline: 0.8, bloom: 0.25, vignette: 0, waterColor: "#22a6e8", waterAlpha: 0.7 } },
  horor: { label: "Malam horor", set: { skyTop: "#4d5a66", skyHorizon: "#8b979b", sunColor: "#cfd6cc", sunPower: 0.6, duskColor: "#a5452f", nightColor: "#5b7f8e", nightPower: 0.45, ambient: 0.7, fog: 2.2, caveLight: 0.12, torchColor: "#ff8a3c", torchPower: 1.15, saturation: 0.6, contrast: 0.5, vignette: 0.6, rays: 0.3, waterColor: "#2b4a4a", waterAlpha: 0.8 } },
  arkana: { label: "Arkana (ungu ajaib)", set: { skyTop: "#5b4fd6", skyHorizon: "#d9b8ff", sunColor: "#ffe3f4", duskColor: "#ff5fa8", nightColor: "#9a7bff", nightPower: 1.5, stars: 2.5, fog: 0.8, torchColor: "#d08bff", glow: 1.6, bloom: 1, saturation: 1.2, waterColor: "#5a4fd0", rays: 0.8, caveLight: 0.5 } },
  ringan: { label: "Ringan (PC biasa)", set: { ...LIGHT, vignette: 0 } },
  sangat_ringan: { label: "Sangat ringan (tanpa bayangan)", set: { ...LIGHT, shadows: false, waterReflect: 0, vignette: 0 } },
};

/** Preset mengganti semua pengaturan, kecuali nama dan ID. */
export function applyShaderPreset(entry, key) {
  const { id, name, preset, ...look } = SHADER_DEFAULTS;
  Object.assign(entry, look, SHADER_PRESETS[key].set, { preset: key });
}

/** Angka yang juga bisa digeser di dalam game (menu shader Iris): [field, nama di GLSL, min, maks, langkah, label]. */
export const SHADER_NUMBERS = [
  ["sunPower", "SUN_POWER", 0, 3, 0.1, "Terang matahari"],
  ["nightPower", "NIGHT_POWER", 0, 3, 0.1, "Terang malam"],
  ["ambient", "AMBIENT", 0, 2, 0.1, "Terang tempat teduh"],
  ["stars", "STARS", 0, 4, 0.5, "Terang bintang"],
  ["fog", "FOG", 0, 5, 0.1, "Tebal kabut"],
  ["rays", "RAYS", 0, 2, 0.1, "Sinar matahari"],
  ["shadowSoft", "SHADOW_SOFT", 0, 2, 0.1, "Lembut tepi bayangan"],
  ["shadowStrength", "SHADOW_STRENGTH", 0, 1, 0.05, "Gelap bayangan"],
  ["lightSteps", "LIGHT_STEPS", 0, 5, 1, "Tingkat cahaya (0 = halus)"],
  ["torchPower", "TORCH_POWER", 0, 3, 0.1, "Terang obor"],
  ["caveLight", "CAVE_LIGHT", 0, 2, 0.05, "Terang di gua gelap"],
  ["glow", "GLOW", 0, 3, 0.1, "Blok menyala"],
  ["waterAlpha", "WATER_ALPHA", 0.1, 1, 0.05, "Pekat air"],
  ["waterWave", "WATER_WAVE", 0, 3, 0.1, "Ombak air"],
  ["wind", "WIND", 0, 3, 0.1, "Angin di daun dan rumput"],
  ["exposure", "EXPOSURE", 0.3, 3, 0.05, "Terang keseluruhan"],
  ["contrast", "CONTRAST", 0, 1, 0.05, "Kontras"],
  ["saturation", "SATURATION", 0, 2, 0.05, "Pekat warna"],
  ["warmth", "WARMTH", -1, 1, 0.05, "Hangat (+) atau dingin (-)"],
  ["bloom", "BLOOM_POWER", 0, 2, 0.1, "Cahaya berpendar"],
  ["vignette", "VIGNETTE", 0, 1, 0.05, "Tepi layar gelap"],
  ["outline", "OUTLINE_POWER", 0, 1, 0.1, "Garis tepi"],
];
const COLORS = [["skyTop", "SKY_TOP"], ["skyHorizon", "SKY_HORIZON"], ["sunColor", "SUN_COLOR"], ["duskColor", "DUSK_COLOR"], ["nightColor", "NIGHT_COLOR"], ["torchColor", "TORCH_COLOR"], ["waterColor", "WATER_COLOR"]];
const SWITCHES = [["shadows", "SHADOWS", "Bayangan"], ["shadowPixels", "SHADOW_PIXELS", "Bayangan kotak-kotak"], ["handLight", "HAND_LIGHT", "Obor di tangan menerangi"]];
export const SHADOW_SIZES = [1024, 2048, 3072, 4096];
export const SHADOW_DISTANCES = [48, 64, 96, 128, 192];

const digits = (step) => Math.max(1, (String(step).split(".")[1] ?? "").length);
/** Pilihan untuk menu dalam game. Nilai entri selalu termasuk. */
function choices(value, min, max, step) {
  const d = digits(step), list = [];
  for (let i = 0; min + i * step <= max + 1e-9; i++) list.push((min + i * step).toFixed(d));
  const now = clamp(value, min, max).toFixed(d);
  return { now, list: [...new Set([...list, now])].sort((a, b) => a - b) };
}
const vec = (hex) => `vec3(${[1, 3, 5].map((i) => ((parseInt(hex.slice(i, i + 2), 16) / 255) ** 2.2).toFixed(4)).join(", ")})`;
const nearest = (list, v) => list.reduce((a, b) => (Math.abs(b - v) < Math.abs(a - v) ? b : a));

/** lib/settings.glsl: satu-satunya file yang berbeda antar shader. */
export function settingsGlsl(entry) {
  const e = { ...SHADER_DEFAULTS, ...entry };
  const lines = ["// Dibuat Mineadd Studio.", ""];
  for (const [key, name] of COLORS) lines.push(`const vec3 ${name} = ${vec(isHex(e[key]) ? e[key] : SHADER_DEFAULTS[key])};`);
  lines.push("");
  for (const [key, name, min, max, step] of SHADER_NUMBERS) {
    const { now, list } = choices(num(e[key], SHADER_DEFAULTS[key]), min, max, step);
    lines.push(`#define ${name} ${now} //[${list.join(" ")}]`);
  }
  lines.push(`#define WATER_REFLECT ${clamp(Math.round(num(e.waterReflect, 2)), 0, 2)} //[0 1 2]`);
  for (const [key, name] of SWITCHES) lines.push(`${e[key] ? "" : "//"}#define ${name}`);
  // Dimatikan seluruhnya kalau nolnya dipilih, supaya tidak memakan FPS.
  if (num(e.bloom, 0) > 0) lines.push("#define BLOOM");
  if (num(e.rays, 0) > 0) lines.push("#define GOD_RAYS");
  if (num(e.outline, 0) > 0) lines.push("#define OUTLINE");
  const size = nearest(SHADOW_SIZES, num(e.shadowRes, 2048)), distance = nearest(SHADOW_DISTANCES, num(e.shadowDistance, 96));
  lines.push(
    "",
    `const int shadowMapResolution = ${size}; //[${SHADOW_SIZES.join(" ")}]`,
    `const float shadowDistance = ${distance}.0; //[${SHADOW_DISTANCES.map((d) => `${d}.0`).join(" ")}]`,
    "const float sunPathRotation = -25.0;",
    "const bool shadowHardwareFiltering = true;",
    "const vec4 colortex0ClearColor = vec4(0.0, 0.0, 0.0, 1.0);",
    "/*",
    "const int colortex0Format = R11F_G11F_B10F;",
    "const int colortex3Format = RGBA8;",
    "const int colortex4Format = R11F_G11F_B10F;",
    "*/",
    "",
  );
  return lines.join("\n");
}

// Program Iris -> [sumber, tanda untuk sumber itu]. Yang tidak disebut memakai pengganti menurut aturan Iris.
const GBUFFERS = {
  gbuffers_basic: ["world", ["UNTEXTURED", "UNLIT 1.0"]],
  gbuffers_textured: ["world", ["UNLIT 1.0"]],
  gbuffers_textured_lit: ["world", ["PARTICLE"]],
  gbuffers_weather: ["world", ["PARTICLE"]],
  gbuffers_terrain: ["world", ["TERRAIN"]],
  gbuffers_damagedblock: ["world", ["UNLIT 1.0"]],
  gbuffers_water: ["world", ["TERRAIN", "WATER"]],
  gbuffers_block: ["world", []],
  gbuffers_entities: ["world", ["ENTITY"]],
  gbuffers_hand: ["world", []],
  gbuffers_clouds: ["world", ["CLOUDS"]],
  gbuffers_beaconbeam: ["world", ["UNLIT 2.5"]],
  gbuffers_spidereyes: ["world", ["ADDITIVE", "UNLIT (0.6 + GLOW * 1.4)"]],
  gbuffers_lightning: ["world", ["UNTEXTURED", "UNLIT 3.0"]],
  gbuffers_armor_glint: ["world", ["GLINT", "UNLIT 1.0"]],
  gbuffers_skybasic: ["stars", []],
  gbuffers_skytextured: ["sun", []],
};
const SCREEN = { deferred: ["deferred", []], composite: ["composite", []] };
const BLOOM = { composite1: ["composite1", []], composite2: ["blur", ["BLUR vec2(1.0, 0.0)"]], composite3: ["blur", ["BLUR vec2(0.0, 1.0)"]] };

const VERSION = "#version 330 compatibility\n";
/** Isi satu program, dengan #include. Dipakai juga oleh pratinjau. */
export function programSource(source, stage, flags = []) {
  const own = PROGRAMS[source][stage] ? source : "screen";
  return flags.map((f) => `#define ${f}\n`).join("") + `#include "/program/${own}.${stage}"\n`;
}
/** Semua program yang dipakai entri ini. */
export function shaderPrograms(entry, sky = true) {
  const e = { ...SHADER_DEFAULTS, ...entry };
  return {
    ...(sky && e.shadows ? { shadow: ["shadow", []] } : {}),
    ...GBUFFERS,
    ...SCREEN,
    ...(num(e.bloom, 0) > 0 ? BLOOM : {}),
    final: ["final", []],
  };
}
/** Semua file .glsl selain pintu masuk program: path di dalam shaders/ -> isi. */
export function shaderLibrary(entry) {
  const files = { "lib/settings.glsl": settingsGlsl(entry), ...LIB };
  for (const [name, p] of Object.entries(PROGRAMS)) for (const stage of ["vsh", "fsh"]) if (p[stage]) files[`program/${name}.${stage}`] = p[stage];
  return files;
}
/** Menggabungkan #include, seperti yang dilakukan Iris. */
export function resolveIncludes(source, files, depth = 0) {
  if (depth > 8) throw new Error("include berputar");
  return source.replace(/^#include "\/(.+)"$/gm, (_, path) => {
    if (!(path in files)) throw new Error(`include tidak ada: ${path}`);
    return resolveIncludes(files[path], files, depth + 1);
  });
}

const BLOCKS = {
  10001: ["Air", "water flowing_water"],
  10002: ["Tanaman yang bergoyang di ujung atasnya",
    "short_grass fern dead_bush dandelion poppy blue_orchid allium azure_bluet red_tulip orange_tulip white_tulip pink_tulip oxeye_daisy cornflower lily_of_the_valley wither_rose torchflower sweet_berry_bush wheat carrots potatoes beetroots nether_wart crimson_roots warped_roots nether_sprouts oak_sapling spruce_sapling birch_sapling jungle_sapling acacia_sapling dark_oak_sapling cherry_sapling tall_grass:half=lower large_fern:half=lower sunflower:half=lower lilac:half=lower rose_bush:half=lower peony:half=lower"],
  10003: ["Daun, seluruhnya bergoyang",
    "oak_leaves spruce_leaves birch_leaves jungle_leaves acacia_leaves dark_oak_leaves mangrove_leaves cherry_leaves azalea_leaves flowering_azalea_leaves vine tall_grass:half=upper large_fern:half=upper sunflower:half=upper lilac:half=upper rose_bush:half=upper peony:half=upper"],
  10004: ["Blok menyala",
    "torch wall_torch soul_torch soul_wall_torch lantern:hanging=false lantern:hanging=true soul_lantern glowstone sea_lantern shroomlight jack_o_lantern lava flowing_lava fire soul_fire magma_block campfire:lit=true soul_campfire:lit=true redstone_lamp:lit=true redstone_torch:lit=true redstone_wall_torch:lit=true furnace:lit=true blast_furnace:lit=true smoker:lit=true end_rod crying_obsidian ochre_froglight verdant_froglight pearlescent_froglight glow_lichen cave_vines:berries=true cave_vines_plant:berries=true amethyst_cluster beacon candle:lit=true mineadd:crypt_lantern mineadd:soul_brazier mineadd:crypt_rune mineadd:warden_rune"],
};

const blockProperties = () => Object.entries(BLOCKS).map(([id, [note, list]]) => `# ${note}\nblock.${id}=${list}\n`).join("\n");

function shaderProperties(e) {
  const lines = [
    `# ${langText(e.name) || e.id}, dibuat Mineadd Studio`,
    "clouds=fast", "oldLighting=false", "underwaterOverlay=false", "vignette=false", "shadow.culling=true",
    "blend.gbuffers_water.colortex3=off",
    "size.buffer.colortex4=0.25 0.25",
    "",
    "screen=[CAHAYA] [BAYANGAN] [AIR] [WARNA]",
    "screen.CAHAYA=SUN_POWER NIGHT_POWER AMBIENT TORCH_POWER CAVE_LIGHT GLOW STARS FOG HAND_LIGHT" + (num(e.rays, 0) > 0 ? " RAYS" : ""),
    "screen.BAYANGAN=SHADOWS SHADOW_PIXELS shadowDistance shadowMapResolution SHADOW_SOFT SHADOW_STRENGTH LIGHT_STEPS",
    "screen.AIR=WATER_ALPHA WATER_WAVE WATER_REFLECT WIND",
    "screen.WARNA=EXPOSURE CONTRAST SATURATION WARMTH VIGNETTE" + (num(e.bloom, 0) > 0 ? " BLOOM_POWER" : "") + (num(e.outline, 0) > 0 ? " OUTLINE_POWER" : ""),
    `sliders=${[...SHADER_NUMBERS.map((n) => n[1]), "WATER_REFLECT", "shadowDistance", "shadowMapResolution"].join(" ")}`,
  ];
  return lines.join("\n") + "\n";
}

function shaderLang() {
  const lines = [
    ...SHADER_NUMBERS.map(([, name, , , , label]) => `option.${name}=${label}`),
    ...SWITCHES.map(([, name, label]) => `option.${name}=${label}`),
    "option.WATER_REFLECT=Pantulan air", "value.WATER_REFLECT.0=Mati", "value.WATER_REFLECT.1=Langit saja", "value.WATER_REFLECT.2=Langit dan benda",
    "option.shadowDistance=Jarak bayangan", "option.shadowMapResolution=Ketajaman bayangan",
    "screen.CAHAYA=Cahaya dan langit", "screen.BAYANGAN=Bayangan", "screen.AIR=Air dan angin", "screen.WARNA=Warna akhir",
  ];
  return lines.join("\n") + "\n";
}

/** Perkiraan kasar dari jumlah pekerjaan kartu grafis, bukan hasil pengukuran. */
export function shaderCost(entry) {
  const e = { ...SHADER_DEFAULTS, ...entry };
  let cost = 0;
  if (e.shadows) cost += 1 + (num(e.shadowRes, 2048) / 2048) ** 2 * 0.8 + num(e.shadowDistance, 96) / 96;
  cost += [0, 0.2, 1.2][clamp(Math.round(num(e.waterReflect, 2)), 0, 2)];
  if (num(e.bloom, 0) > 0) cost += 0.4;
  if (num(e.rays, 0) > 0) cost += 0.4;
  if (num(e.outline, 0) > 0) cost += 0.2;
  return cost < 1 ? "sangat ringan" : cost < 2.6 ? "ringan" : cost < 5 ? "sedang" : "berat";
}

/** File shaderpack dengan path mulai dari shaders/. */
export function shaderFiles(entry) {
  const e = { ...SHADER_DEFAULTS, ...entry };
  const files = Object.entries(shaderLibrary(e)).map(([path, content]) => ({ path: `shaders/${path}`, content }));
  // world0 = dimensi dengan matahari, world1 = Nether, End, dan dungeon Mineadd.
  for (const [folder, sky] of [["world0", true], ["world1", false]]) {
    for (const [name, [source, flags]] of Object.entries(shaderPrograms(e, sky))) {
      for (const stage of ["vsh", "fsh"]) files.push({ path: `shaders/${folder}/${name}.${stage}`, content: VERSION + programSource(source, stage, sky ? flags : ["NO_SKY", ...flags]) });
    }
  }
  files.push(
    { path: "shaders/dimension.properties", content: "dimension.world0=*\ndimension.world1=minecraft:the_nether minecraft:the_end mineadd:dungeon\n" },
    { path: "shaders/block.properties", content: blockProperties() },
    { path: "shaders/shaders.properties", content: shaderProperties(e) },
    { path: "shaders/lang/en_us.lang", content: shaderLang() },
    { path: "shaders/lang/id_id.lang", content: shaderLang() },
  );
  return files;
}

export function generateShader(entry) {
  const errors = [], warnings = [];
  if (!String(entry.name ?? "").trim()) errors.push("Nama wajib diisi.");
  if (!ID_RE.test(entry.id ?? "")) errors.push("ID wajib huruf kecil, angka, atau _.");
  for (const [key] of COLORS) if (entry[key] !== undefined && !isHex(entry[key])) errors.push(`Warna ${key} tidak valid.`);
  if (shaderCost(entry) === "berat") warnings.push("Shader ini berat. Untuk laptop tanpa kartu grafis khusus, kecilkan jarak dan ketajaman bayangan.");
  if (num(entry.nightPower, 1) < 0.3 && num(entry.caveLight, 0.4) < 0.1) warnings.push("Malam dan gua akan hampir hitam total.");
  // root: bukan bagian add-on Bedrock.
  const files = errors.length ? [] : shaderFiles(entry).map((f) => ({ path: `shaderpacks/${entry.id}/${f.path}`, content: f.content, root: true }));
  return { files, snippets: [], errors, warnings };
}
