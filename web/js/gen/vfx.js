// Generator VFX: partikel Bedrock (.particle.json) + tekstur piksel kotak.
// Aturan gaya Zero: partikel kotak/piksel, bukan bulat atau mulus.
import { encodePng } from "./png.js";
import { ID_RE, json } from "../util.js";

export const VFX_SHAPES = { titik: "Titik", bola: "Bola (dari tengah ke luar)", kotak: "Kotak", cincin: "Cincin datar", tiang: "Tiang (vertikal)" };
export const VFX_DIRS = { keluar: "Menyebar keluar", atas: "Naik", bawah: "Turun", acak: "Acak", masuk: "Menyedot ke tengah" };
export const VFX_MODES = { ledakan: "Ledakan (sekali)", aliran: "Aliran (terus selama durasi)" };
export const VFX_PIXELS = { penuh: "Kotak penuh", bingkai: "Kotak berbingkai", plus: "Tanda plus", serpih: "Serpihan acak", inti: "Kotak dengan inti terang" };

/** Partikel vanilla yang id-nya sudah dicek ke Mojang/bedrock-samples (resource_pack/particles). */
export const VANILLA_PARTICLES = {
  "minecraft:basic_flame_particle": "Api kecil", "minecraft:blue_flame_particle": "Api biru", "minecraft:colored_flame_particle": "Api berwarna",
  "minecraft:lava_particle": "Percik lava", "minecraft:explosion_manual": "Ledakan", "minecraft:sonic_explosion": "Gelombang sonik (Warden)",
  "minecraft:wind_explosion_emitter": "Ledakan angin", "minecraft:breeze_wind_explosion_emitter": "Ledakan angin Breeze", "minecraft:knockback_roar_particle": "Raungan (Ravager)",
  "minecraft:totem_particle": "Totem", "minecraft:electric_spark_particle": "Percik listrik", "minecraft:snowflake_particle": "Kepingan salju",
  "minecraft:ice_evaporation_emitter": "Uap es", "minecraft:soul_particle": "Jiwa", "minecraft:sculk_soul_particle": "Jiwa sculk", "minecraft:sculk_charge_particle": "Muatan sculk",
  "minecraft:villager_happy": "Kilau hijau", "minecraft:heart_particle": "Hati", "minecraft:note_particle": "Not musik",
  "minecraft:dragon_breath_trail": "Napas naga (jejak)", "minecraft:dragon_breath_fire": "Napas naga (api)", "minecraft:dragon_destroy_block": "Blok hancur (naga)",
  "minecraft:portal_directional": "Portal", "minecraft:basic_portal_particle": "Portal kecil", "minecraft:endrod": "End rod",
  "minecraft:campfire_smoke_particle": "Asap api unggun", "minecraft:basic_smoke_particle": "Asap", "minecraft:falling_dust": "Debu jatuh",
  "minecraft:critical_hit_emitter": "Pukulan kritis", "minecraft:water_splash_particle": "Cipratan air", "minecraft:bubble_column_up_particle": "Gelembung naik",
  "minecraft:ink_emitter": "Tinta", "minecraft:wax_particle": "Lilin", "minecraft:obsidian_glow_dust_particle": "Debu obsidian", "minecraft:witchspell_emitter": "Sihir penyihir",
  "minecraft:sparkler_emitter": "Kembang api kecil", "minecraft:stunned_emitter": "Pusing", "minecraft:shulker_bullet": "Peluru shulker",
};

/** Tekstur blok vanilla (path dicek ke bedrock-samples) + warna rata-rata untuk pratinjau.
 *  Tekstur asli milik Mojang tidak disertakan di web; game memakai tekstur aslinya. */
export const BLOCK_TEXTURES = {
  stone: "#7d7d7d", cobblestone: "#7f7f7f", dirt: "#866043", sand: "#dbcfa3", gravel: "#837f7e", "deepslate/deepslate": "#505052",
  netherrack: "#612626", obsidian: "#0f0a18", amethyst_block: "#8561bf", ice: "#91b7fd", ice_packed: "#8db4fa", snow: "#f9fefe",
  magma: "#8e3f1f", end_stone: "#dbde9e", blackstone: "#2a2328", crying_obsidian: "#200a3c", glowstone: "#ab8354", prismarine_rough: "#639c97",
  quartz_block_side: "#ebe5de", gold_block: "#f6d03d", diamond_block: "#62ede4", emerald_block: "#2acb57", redstone_block: "#af1805",
  lapis_block: "#1e438c", planks_oak: "#a2824e", log_oak: "#6d5532", sculk: "#0c1d24", soul_sand: "#513e32", calcite: "#dfe0dc",
  tuff: "#6c6d66", basalt_side: "#49484d", mud: "#3c393c", copper_block: "#c06b4f", moss_block: "#596d2d", bedrock: "#555555",
  clay: "#a0a6b3", coal_block: "#100f0f", iron_block: "#dcdcdc",
};

export const VFX_DEFAULTS = {
  name: "",
  id: "",
  preset: "",
  mode: "ledakan",
  count: 40,
  rate: 30,
  duration: 1,
  shape: "bola",
  radius: 0.5,
  height: 3,
  direction: "keluar",
  speed: 4,
  gravity: 0,
  drag: 2,
  lifeMin: 0.5,
  lifeMax: 1,
  sizeStart: 0.25,
  sizeEnd: 0.05,
  colorStart: "#ffcc33",
  colorEnd: "#ff3300",
  fade: true,
  glow: true,
  pixel: "inti",
  texSource: "piksel",
  block: "stone",
  tint: false,
  extras: "",
  seed: 1,
};

/** "a, b c" -> daftar id partikel vanilla. */
export function parseExtras(text) {
  return String(text ?? "")
    .split(/[\s,]+/)
    .map((x) => x.trim())
    .filter(Boolean)
    .map((x) => (x.includes(":") ? x : "minecraft:" + x));
}

/** Tekstur pratinjau untuk butiran blok: warna rata-rata + noise kotak 4x4 (bukan tekstur Mojang). */
export function blockPreviewTexture(block, seed = 1) {
  const hex = BLOCK_TEXTURES[block] ?? "#888888";
  const [r, g, b] = rgb(hex);
  const S = 16;
  const a = new Uint8Array(S * S * 4);
  for (let y = 0; y < S; y++)
    for (let x = 0; x < S; x++) {
      const h = Math.sin((Math.floor(x / 2) * 12.9898 + Math.floor(y / 2) * 78.233 + seed) * 43758.5453);
      const k = 0.8 + 0.4 * (h - Math.floor(h));
      const i = (y * S + x) * 4;
      a[i] = Math.min(255, r * k);
      a[i + 1] = Math.min(255, g * k);
      a[i + 2] = Math.min(255, b * k);
      a[i + 3] = 255;
    }
  return encodePng(S, S, a);
}

/** Preset awal. Nilai yang tidak disebut memakai VFX_DEFAULTS. */
export const VFX_PRESETS = {
  api: { label: "Api / semburan bara", v: { mode: "aliran", rate: 40, duration: 1, shape: "cincin", radius: 0.4, direction: "atas", speed: 2, gravity: -2, drag: 1, colorStart: "#ffe066", colorEnd: "#c0300a", pixel: "inti" } },
  ledakan: { label: "Ledakan", v: { mode: "ledakan", count: 80, shape: "bola", radius: 0.3, direction: "keluar", speed: 9, drag: 4, lifeMin: 0.4, lifeMax: 0.9, sizeStart: 0.4, sizeEnd: 0.1, colorStart: "#fff2a8", colorEnd: "#5a1a00" } },
  air: { label: "Cipratan air", v: { mode: "ledakan", count: 50, shape: "cincin", radius: 0.5, direction: "atas", speed: 6, gravity: 18, drag: 0.5, colorStart: "#bfe8ff", colorEnd: "#2a6bd1", glow: false, pixel: "penuh" } },
  petir: { label: "Percikan petir", v: { mode: "ledakan", count: 60, shape: "tiang", radius: 0.15, height: 6, direction: "acak", speed: 3, drag: 6, lifeMin: 0.15, lifeMax: 0.35, sizeStart: 0.2, sizeEnd: 0.2, colorStart: "#ffffff", colorEnd: "#8fd3ff", pixel: "plus" } },
  racun: { label: "Kabut racun", v: { mode: "aliran", rate: 25, duration: 2, shape: "cincin", radius: 2, direction: "atas", speed: 0.6, drag: 0.5, lifeMin: 1.2, lifeMax: 2, sizeStart: 0.5, sizeEnd: 0.8, colorStart: "#9be15d", colorEnd: "#3a5a1a", glow: false, pixel: "serpih" } },
  es: { label: "Serpih es", v: { mode: "ledakan", count: 45, shape: "bola", radius: 0.4, direction: "keluar", speed: 5, gravity: 10, drag: 1, sizeStart: 0.2, sizeEnd: 0.1, colorStart: "#ffffff", colorEnd: "#7fd8ff", glow: false, pixel: "bingkai" } },
  aura: { label: "Aura naik", v: { mode: "aliran", rate: 20, duration: 2, shape: "cincin", radius: 1, direction: "atas", speed: 1.2, drag: 0.2, lifeMin: 0.8, lifeMax: 1.4, sizeStart: 0.15, sizeEnd: 0, colorStart: "#d6a8ff", colorEnd: "#5b1fa8", pixel: "penuh" } },
  sedot: { label: "Mengumpulkan tenaga", v: { mode: "aliran", rate: 50, duration: 1.5, shape: "bola", radius: 3, direction: "masuk", speed: 5, drag: 0, lifeMin: 0.5, lifeMax: 0.6, sizeStart: 0.1, sizeEnd: 0.25, colorStart: "#ffffff", colorEnd: "#ff4fd8", pixel: "inti" } },
  tanah: { label: "Debu & batu", v: { mode: "ledakan", count: 50, shape: "cincin", radius: 1, direction: "keluar", speed: 4, gravity: 14, drag: 1, sizeStart: 0.3, sizeEnd: 0.2, colorStart: "#a07a4f", colorEnd: "#4e3a26", glow: false, fade: false, pixel: "serpih" } },
};

export function applyVfxPreset(entry, key) {
  const p = VFX_PRESETS[key];
  if (!p) return entry;
  Object.assign(entry, structuredClone(p.v), { preset: key });
  return entry;
}

const n = (v, d) => (Number.isFinite(Number(v)) ? Number(v) : d);
const isHex = (s) => typeof s === "string" && /^#[0-9a-fA-F]{6}$/.test(s);
const rgb = (hex) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16));
const r3 = (v) => Math.round(v * 1000) / 1000;

/** Tekstur 16x16 putih (diwarnai lewat tinting) dengan bentuk piksel kotak. */
export function vfxTexture(pixel, seed = 1) {
  const S = 16;
  const a = new Uint8Array(S * S * 4);
  let s = (Number(seed) | 0) * 9301 + 49297;
  const rnd = () => ((s = (s * 9301 + 49297) % 233280) / 233280);
  const put = (x, y, v, al = 255) => {
    const i = (y * S + x) * 4;
    a[i] = a[i + 1] = a[i + 2] = v;
    a[i + 3] = al;
  };
  for (let y = 0; y < S; y++)
    for (let x = 0; x < S; x++) {
      const edge = x < 2 || y < 2 || x > 13 || y > 13;
      const mid = x >= 5 && x <= 10 && y >= 5 && y <= 10;
      switch (pixel) {
        case "bingkai":
          if (edge) put(x, y, 255);
          else put(x, y, 200, 110);
          break;
        case "plus":
          if ((x >= 6 && x <= 9) || (y >= 6 && y <= 9)) put(x, y, mid ? 255 : 220);
          break;
        case "serpih": {
          const cx = Math.floor(x / 4), cy = Math.floor(y / 4);
          // blok 4x4 acak, tetap kotak
          s = (Number(seed) | 0) * 7 + cx * 31 + cy * 17;
          if (rnd() > 0.35) put(x, y, 180 + Math.floor(rnd() * 75));
          break;
        }
        case "inti":
          put(x, y, mid ? 255 : 190, mid ? 255 : 200);
          break;
        default:
          put(x, y, 255);
      }
    }
  return encodePng(S, S, a);
}

/** Bangun JSON partikel Bedrock dari spesifikasi. */
export function buildVfx(input, ns = "mineadd") {
  const v = { ...VFX_DEFAULTS, ...input };
  const errors = [];
  if (!ID_RE.test(v.id ?? "")) errors.push("ID wajib diisi, hanya huruf kecil, angka, dan _.");
  if (!isHex(v.colorStart) || !isHex(v.colorEnd)) errors.push("Warna harus format #rrggbb.");
  if (errors.length) return { errors, warnings: [] };
  const warnings = [];
  const radius = Math.max(0, n(v.radius, 0.5));
  const height = Math.max(0, n(v.height, 3));
  const speed = n(v.speed, 4);
  const lifeMin = Math.max(0.05, n(v.lifeMin, 0.5));
  const lifeMax = Math.max(lifeMin, n(v.lifeMax, 1));
  const duration = Math.max(0.05, n(v.duration, 1));
  const count = Math.max(1, Math.round(n(v.count, 40)));
  const rate = Math.max(1, n(v.rate, 30));
  const total = v.mode === "aliran" ? Math.ceil(rate * Math.min(duration, lifeMax)) : count;
  if (total > 400) warnings.push(`Sekitar ${total} partikel hidup bersamaan. Di HP bisa berat; pertimbangkan dikurangi.`);

  const dirExpr = {
    keluar: "outwards",
    masuk: "inwards",
    atas: [0, 1, 0],
    bawah: [0, -1, 0],
    acak: ["math.random(-1,1)", "math.random(-1,1)", "math.random(-1,1)"],
  }[v.direction] ?? "outwards";
  // bentuk titik tidak kenal outwards/inwards: pakai arah acak
  const pointDir = typeof dirExpr === "string" ? ["math.random(-1,1)", "math.random(-1,1)", "math.random(-1,1)"] : dirExpr;

  const c = {};
  if (v.mode === "aliran") {
    c["minecraft:emitter_rate_steady"] = { spawn_rate: r3(rate), max_particles: Math.max(1, Math.ceil(rate * lifeMax) + 5) };
    c["minecraft:emitter_lifetime_once"] = { active_time: r3(duration) };
  } else {
    c["minecraft:emitter_rate_instant"] = { num_particles: count };
    c["minecraft:emitter_lifetime_once"] = { active_time: 0.05 };
  }
  switch (v.shape) {
    case "titik":
      c["minecraft:emitter_shape_point"] = { direction: pointDir };
      break;
    case "kotak":
      c["minecraft:emitter_shape_box"] = { half_dimensions: [r3(radius), r3(radius), r3(radius)], direction: dirExpr };
      break;
    case "cincin":
      c["minecraft:emitter_shape_disc"] = { radius: r3(radius), plane_normal: "y", surface_only: v.direction !== "atas", direction: dirExpr };
      break;
    case "tiang":
      c["minecraft:emitter_shape_box"] = { offset: [0, r3(height / 2), 0], half_dimensions: [r3(radius), r3(height / 2), r3(radius)], direction: dirExpr };
      break;
    default:
      c["minecraft:emitter_shape_sphere"] = { radius: r3(radius), surface_only: v.direction === "masuk", direction: dirExpr };
  }
  c["minecraft:particle_lifetime_expression"] = { max_lifetime: lifeMin === lifeMax ? r3(lifeMax) : `math.random(${r3(lifeMin)}, ${r3(lifeMax)})` };
  c["minecraft:particle_initial_speed"] = speed === 0 ? 0 : `math.random(${r3(speed * 0.6)}, ${r3(speed)})`;
  c["minecraft:particle_motion_dynamic"] = { linear_acceleration: [0, r3(-n(v.gravity, 0)), 0], linear_drag_coefficient: r3(Math.max(0, n(v.drag, 0))) };
  const t = "v.particle_age / v.particle_lifetime";
  const s0 = r3(Math.max(0, n(v.sizeStart, 0.25)) / 2);
  const s1 = r3(Math.max(0, n(v.sizeEnd, 0.05)) / 2);
  const size = s0 === s1 ? s0 : `math.lerp(${s0}, ${s1}, ${t})`;
  const useBlock = v.texSource === "blok";
  c["minecraft:particle_appearance_billboard"] = {
    size: [size, size],
    facing_camera_mode: "rotate_xyz",
    // butiran blok: potongan 4x4 acak dari tekstur blok, seperti partikel blok pecah
    uv: useBlock
      ? { texture_width: 16, texture_height: 16, uv: ["math.floor(v.particle_random_1 * 12)", "math.floor(v.particle_random_2 * 12)"], uv_size: [4, 4] }
      : { texture_width: 16, texture_height: 16, uv: [0, 0], uv_size: [16, 16] },
  };
  const col = (hex, a) => [...rgb(hex).map((x) => r3(x / 255)), a];
  const c0 = useBlock && !v.tint ? "#ffffff" : v.colorStart;
  const c1 = useBlock && !v.tint ? "#ffffff" : v.colorEnd;
  c["minecraft:particle_appearance_tinting"] = {
    color: { interpolant: t, gradient: { "0.0": col(c0, 1), "1.0": col(c1, v.fade ? 0 : 1) } },
  };
  if (!v.glow) c["minecraft:particle_appearance_lighting"] = {};

  const fullId = `${ns}:${v.id}`;
  let texPath = `textures/particle/${ns}/${v.id}`;
  let png = null;
  if (useBlock) {
    const blk = String(v.block ?? "").trim();
    if (blk.startsWith("textures/")) texPath = blk; // blok buatan sendiri: path tekstur di resource pack
    else if (BLOCK_TEXTURES[blk]) texPath = `textures/blocks/${blk}`;
    else errors.push(`Tekstur blok "${blk}" tidak dikenal. Pilih dari daftar atau tulis path lengkap textures/...`);
  } else png = vfxTexture(v.pixel, v.seed);
  const extras = parseExtras(v.extras);
  for (const e of extras) if (!VANILLA_PARTICLES[e]) warnings.push(`Partikel ${e} tidak ada di daftar yang sudah dicek. Pastikan id-nya benar.`);
  if (errors.length) return { errors, warnings };
  const particle = {
    format_version: "1.10.0",
    particle_effect: {
      description: {
        identifier: fullId,
        basic_render_parameters: { material: v.glow ? "particles_add" : "particles_alpha", texture: texPath },
      },
      components: c,
    },
  };
  const previewPng = png ?? blockPreviewTexture(v.block, v.seed);
  return { errors, warnings, particle, png, previewPng, fullId, texPath, total, extras };
}

/** Generator jenis "vfx" untuk app/ekspor. */
export function generateVfx(input, project) {
  const ns = project?.namespace || "mineadd";
  const b = buildVfx(input, ns);
  if (b.errors.length) return { files: [], snippets: [], errors: b.errors, warnings: b.warnings };
  const id = input.id;
  const files = [{ path: `resource_pack/particles/${ns}/${id}.particle.json`, content: json(b.particle) }];
  if (b.png) files.push({ path: `resource_pack/${b.texPath}.png`, content: b.png });
  return {
    files,
    snippets: [{ target: "script (contoh pemakaian)", text: `dimension.spawnParticle("${b.fullId}", location);` }],
    errors: [],
    warnings: [...b.warnings, `Info: ±${b.total} partikel. Panggil dengan id ${b.fullId}.`],
  };
}

/** Index VFX untuk script: id -> partikel utama + partikel vanilla tambahan. */
export function vfxIndex(list, ns) {
  const map = {};
  for (const v of list) if (v?.id && ID_RE.test(v.id)) map[v.id] = { particle: `${ns}:${v.id}`, extras: parseExtras(v.extras) };
  return "// Dibuat oleh Mineadd Generator. File ini DITIMPA setiap ekspor, jangan edit manual.\nexport const VFX = " + JSON.stringify(map, null, 2) + ";\n";
}
