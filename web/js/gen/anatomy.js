// Drop "sesuai logika tubuh": dari bentuk model (bagian tubuh, pola kulit, zirah) + ukuran + tingkat mob,
// buat daftar drop yang masuk akal (daging, tulang, mata, jantung, taring, tanduk, cakar, sisik, selaput sayap,
// duri, pecahan zirah ...) lengkap dengan item baru + ikon. Murni tanpa DOM supaya bisa dites di Node.
import { slug } from "../util.js";
import { ITEM_DEFAULTS } from "./item.js";
import { MODEL_DEFAULTS, TEMPLATES } from "./model.js";

const RANK_MUL = { biasa: 1, elit: 1.5, minibos: 2.5, bos: 4 };

// kata kunci untuk mengenali drop yang sudah ada (dari Claude atau buatan sendiri) supaya tidak dobel
export const ANATOMY_KEYS = {
  daging: ["daging", "meat", "flesh", "beef", "porkchop", "mutton", "chicken", "rabbit"],
  tulang: ["tulang", "bone"],
  mata: ["mata", "eye"],
  jantung: ["jantung", "hati", "heart", "core", "inti"],
  taring: ["taring", "fang", "tooth", "gigi"],
  tanduk: ["tanduk", "horn"],
  cakar: ["cakar", "claw", "kuku"],
  sisik: ["sisik", "scale", "scute"],
  kristal: ["kristal", "crystal", "shard"],
  kulit: ["kulit", "leather", "hide"],
  bulu: ["bulu", "feather", "fur"],
  selaput: ["selaput", "membrane", "wing", "sayap", "phantom_membrane"],
  duri: ["duri", "spike", "spine"],
  zirah: ["zirah", "armor", "plate", "pelat"],
  besi: ["iron_nugget", "potongan_besi"],
  besi_batang: ["iron_ingot"],
  lendir: ["slime", "lendir"],
  tinta: ["ink", "tinta"],
  batu: ["cobblestone", "stone", "batu"],
};

/** Bentuk tubuh yang dipakai entri (model auto / dari tab Model / humanoid). */
export function bodyOf(entry, project) {
  if (entry.model === "gen") {
    const m = (project?.models ?? []).find((x) => x.id === entry.modelRef);
    if (m) return { template: m.template, body: m.body, parts: m.parts ?? [], pattern: m.pattern, colors: m };
  }
  const key = entry.model === "auto" && TEMPLATES[entry.autoTemplate] ? entry.autoTemplate : "humanoid";
  const t = TEMPLATES[key];
  return { template: key, body: t.body, parts: t.parts, pattern: entry.autoPattern || "polos", colors: { main: entry.eggBase, second: entry.eggBase, accent: entry.eggOverlay, armor: MODEL_DEFAULTS.armor } };
}

const isHex = (v) => typeof v === "string" && /^#[0-9a-f]{6}$/i.test(v);
const col = (v, d) => (isHex(v) ? v : d);

/**
 * Daftar drop anatomis.
 * @returns {{key: string, item?: string, newItem?: object, min: number, max: number, chance: number}[]}
 */
export function anatomyPlan(entry, project) {
  const b = bodyOf(entry, project);
  const has = (t) => (b.parts ?? []).some((p) => p?.type === t && Number(p.count ?? 1) > 0);
  const part = (t) => (b.parts ?? []).find((p) => p?.type === t);
  const vol = Math.max(1, (b.body?.w ?? 8) * (b.body?.h ?? 12) * (b.body?.d ?? 4));
  const scale = Math.max(0.1, Number(entry.scale) || 1);
  const big = Math.max(0.5, Math.cbrt(vol / 384) * scale); // 1 = seukuran manusia
  const rank = RANK_MUL[entry.rank] ?? 1;
  const name = String(entry.name || entry.id || "Makhluk").trim();
  const c = b.colors ?? {};
  const main = col(c.main, "#7a5a3a");
  const accent = col(c.accent, "#e8d36a");
  const n = (k) => Math.max(1, Math.round(k));
  const pct = (p) => Math.min(100, Math.round(p * rank));
  const out = [];
  const add = (key, o) => out.push({ key, ...o });
  const neu = (key, label, icon, color, color2 = "", extra = {}) => ({ id: `${slug(entry.id || name)}_${key}`, name: `${label} ${name}`, iconShape: icon, iconColor: color, iconColor2: color2, ...extra });

  const template = b.template;
  const stone = template === "golem" || b.pattern === "batu";
  const slime = template === "slime";
  const upright = Boolean(b.body?.upright);

  if (slime) add("lendir", { item: "minecraft:slime_ball", min: 1, max: n(2 * big), chance: 100 });
  else if (stone) {
    add("batu", { item: "minecraft:cobblestone", min: 1, max: n(3 * big), chance: 100 });
    add("besi", { item: "minecraft:iron_ingot", min: 0, max: n(big), chance: pct(25) });
  } else {
    // makhluk berdaging: daging (bisa dimakan, makin besar makin banyak), tulang
    add("daging", { newItem: neu("daging", "Daging", "daging", "#b5473a", "#e8a090", { kind: "food", nutrition: Math.min(12, n(3 + big)), saturation: 0.6 }), min: 1, max: n(2 * big), chance: 100 });
    if (big >= 1.5) add("tulang", { newItem: neu("tulang", "Tulang", "tulang", "#e8e2cc", "#b9b29a", { kind: "material" }), min: 1, max: n(1.5 * big), chance: 100 });
    else add("tulang", { item: "minecraft:bone", min: 0, max: n(2 * big), chance: 100 });
    // organ: jarang, kecuali bos
    if (has("kepala") || has("mata")) add("mata", { newItem: neu("mata", "Mata", "permata", col(c.eye, "#ff3b3b"), "#ffffff", { kind: "material" }), min: 1, max: has("mata") ? Math.min(2, Number(part("mata")?.count) || 1) : 1, chance: pct(12) });
    add("jantung", { newItem: neu("jantung", "Jantung", "hati", "#c0283a", accent, { kind: "material", glint: rank >= 2.5 }), min: 1, max: 1, chance: pct(rank >= 4 ? 25 : 6) });
  }
  if (has("moncong") || (has("kepala") && !upright && !slime && !stone)) add("taring", { newItem: neu("taring", "Taring", "taring", "#f2ecd8", "#c9c0a0", { kind: "material" }), min: 1, max: n(1 + big / 2), chance: pct(30) });
  if (has("tanduk")) add("tanduk", { newItem: neu("tanduk", "Tanduk", "taring", col(c.accent, "#d9c28a"), "#8a7a50", { kind: "material" }), min: 1, max: Math.min(2, Number(part("tanduk")?.count) || 1), chance: pct(20) });
  if (has("kaki") && !upright && !stone) add("cakar", { newItem: neu("cakar", "Cakar", "taring", "#3a3a3a", "#9a9a9a", { kind: "material" }), min: 1, max: n(big), chance: pct(25) });
  // kulit luar ikut pola tekstur
  if (!slime && !stone) {
    if (b.pattern === "sisik") add("sisik", { newItem: neu("sisik", "Sisik", "sisik", main, accent, { kind: "material" }), min: 1, max: n(3 * big), chance: 100 });
    else if (b.pattern === "kristal") add("kristal", { newItem: neu("kristal", "Pecahan Kristal", "permata", main, accent, { kind: "material" }), min: 1, max: n(2 * big), chance: 100 });
    else if (b.pattern === "bulu") add("bulu", { item: has("sayap") ? "minecraft:feather" : "minecraft:leather", min: 0, max: n(2 * big), chance: 100 });
    else if (!upright) add("kulit", { item: "minecraft:leather", min: 0, max: n(2 * big), chance: 100 });
  }
  if (has("sayap") && b.pattern !== "bulu") add("selaput", { newItem: neu("selaput", "Selaput Sayap", "bulu", col(c.second, main), main, { kind: "material" }), min: 1, max: n(big), chance: pct(40) });
  if (has("duri")) add("duri", { newItem: neu("duri", "Duri", "taring", accent, main, { kind: "material" }), min: 1, max: n(2 * big), chance: pct(30) });
  if (has("tentakel")) add("tinta", { item: "minecraft:ink_sac", min: 1, max: n(2 * big), chance: 100 });
  if (has("zirah")) {
    // zirah yang dipakai makhluk ini rusak saat mati: pecah jadi potongan besi + kadang pelatnya utuh
    const armor = col(c.armor, MODEL_DEFAULTS.armor);
    add("besi", { item: "minecraft:iron_nugget", min: n(2 * big), max: n(6 * big), chance: 100 });
    add("besi_batang", { item: "minecraft:iron_ingot", min: 0, max: n(big), chance: pct(30) });
    add("zirah", { newItem: neu("zirah", "Pelat Zirah", "koin", armor, "#5a6068", { kind: "material" }), min: 1, max: n(big / 1.5), chance: pct(20) });
  }
  return out;
}

const hasKey = (lines, key) => {
  const words = ANATOMY_KEYS[key] ?? [key];
  return lines.some((l) => words.some((w) => l.split(/\s/)[0].toLowerCase().includes(w)));
};

/**
 * Isi drop entri dari anatomi. Item baru ditambahkan ke project.items (yang id-nya sudah ada dipakai ulang).
 * replace=false: drop lama dipertahankan, hanya bagian tubuh yang belum ada yang ditambah.
 * @returns {{added: string[], items: object[]}}
 */
export function applyAnatomyDrops(entry, project, { replace = false } = {}) {
  const ns = project.namespace || "mineadd";
  project.items ??= [];
  const lines = replace ? [] : String(entry.drops ?? "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
  const added = [];
  const items = [];
  for (const d of anatomyPlan(entry, project)) {
    if (hasKey(lines, d.key)) continue;
    let ref = d.item;
    if (d.newItem) {
      let it = project.items.find((x) => x.id === d.newItem.id);
      if (!it) {
        it = { ...structuredClone(ITEM_DEFAULTS), category: "items", ...d.newItem, textureFile: null };
        project.items.push(it);
        items.push(it);
      }
      ref = `${ns}:${it.id}`;
    }
    const line = `${ref} ${d.min === d.max ? d.min : `${d.min}-${d.max}`}${d.chance < 100 ? ` ${d.chance}%` : ""}`;
    lines.push(line);
    added.push(line);
  }
  entry.drops = lines.join("\n");
  return { added, items };
}

/** Aturan singkat untuk prompt Claude. */
export const ANATOMY_RULES =
  "Drop HARUS masuk akal dari tubuh makhluknya: daging (bisa dimakan), tulang, kulit/sisik/bulu sesuai kulitnya, organ langka (mata, jantung; bos lebih sering), taring kalau bermoncong/bergigi, tanduk/cakar/duri/selaput sayap kalau punya bagian itu. Kalau berzirah: potongan besi (minecraft:iron_nugget), kadang minecraft:iron_ingot, dan pelat zirah sebagai item baru. Jumlah naik sesuai ukuran & tingkat; organ langka chance kecil.";
