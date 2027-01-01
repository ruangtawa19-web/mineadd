// Generator sihir massal: elemen x bentuk x kelas (+ gabungan 2 elemen).
// Format output disepakati dengan runtime addons/sihir (thread "Rancang ulang cara pakai sihir di HP").
import { ID_RE, REF_RE, clamp, num, ref } from "../util.js";

export const SPELL_ROOT = "addons/sihir/behavior_pack/scripts/data/spells";

export const SHAPE_KINDS = ["projectile", "beam", "cone", "area", "wall", "rain", "nova", "chain", "trap", "dash", "buff", "summon"];
export const COMBO_EFFECTS = ["dot", "slow", "root", "blind", "weakness", "wither", "chain", "knockback", "pull", "pierce", "stun"];

export function defaultSpellConfig() {
  return {
    elements: [
      { key: "ignis", name: "Api", rgb: [1, 0.45, 0.1] },
      { key: "glacies", name: "Es", rgb: [0.55, 0.85, 1] },
      { key: "fulgur", name: "Petir", rgb: [1, 0.95, 0.3] },
      { key: "venenum", name: "Racun", rgb: [0.4, 1, 0.3] },
      { key: "terra", name: "Bumi", rgb: [0.8, 0.55, 0.25] },
      { key: "aqua", name: "Air", rgb: [0.2, 0.8, 0.9] },
      { key: "umbra", name: "Bayangan", rgb: [0.7, 0.3, 1] },
    ].map((e) => ({ ...e, rune: `mineadd:rune_${e.key}` })),
    shapes: [
      { key: "bola", name: "Bola", kind: "projectile", range: 24, radius: 2, castTicks: 6, dmgMul: 1, costMul: 1, cdMul: 1 },
      { key: "tombak", name: "Tombak", kind: "beam", range: 32, radius: 1, castTicks: 8, dmgMul: 1.2, costMul: 1.1, cdMul: 1 },
      { key: "semburan", name: "Semburan", kind: "cone", range: 10, radius: 4, castTicks: 10, dmgMul: 0.9, costMul: 1.2, cdMul: 1.2 },
      { key: "ledakan", name: "Ledakan", kind: "nova", range: 0, radius: 6, castTicks: 14, dmgMul: 1.1, costMul: 1.4, cdMul: 1.5 },
      { key: "hujan", name: "Hujan", kind: "rain", range: 24, radius: 7, castTicks: 20, dmgMul: 1.3, costMul: 1.6, cdMul: 2 },
      { key: "dinding", name: "Dinding", kind: "wall", range: 8, radius: 5, castTicks: 12, dmgMul: 0.6, costMul: 1.2, cdMul: 2 },
      { key: "pusaran", name: "Pusaran", kind: "area", range: 16, radius: 5, castTicks: 16, dmgMul: 1, costMul: 1.4, cdMul: 1.6 },
      { key: "rantai", name: "Rantai", kind: "chain", range: 20, radius: 6, castTicks: 8, dmgMul: 0.8, costMul: 1.2, cdMul: 1.2 },
      { key: "jebakan", name: "Jebakan", kind: "trap", range: 12, radius: 3, castTicks: 10, dmgMul: 1.4, costMul: 1, cdMul: 1.5 },
      { key: "langkah", name: "Langkah", kind: "dash", range: 10, radius: 2, castTicks: 2, dmgMul: 0.5, costMul: 0.8, cdMul: 1 },
    ],
    classes: [
      { key: "C", dmg: 6, cost: 10, cooldownTicks: 20, scale: 1, unlockHits: 0, runes: 1, extra: "" },
      { key: "B", dmg: 12, cost: 20, cooldownTicks: 40, scale: 1.3, unlockHits: 50, runes: 2, extra: "" },
      { key: "A", dmg: 22, cost: 35, cooldownTicks: 80, scale: 1.7, unlockHits: 150, runes: 4, extra: "minecraft:diamond x1" },
      { key: "S", dmg: 40, cost: 60, cooldownTicks: 160, scale: 2.3, unlockHits: 400, runes: 8, extra: "minecraft:diamond x4" },
      { key: "SS", dmg: 70, cost: 100, cooldownTicks: 300, scale: 3, unlockHits: 1000, runes: 16, extra: "minecraft:nether_star x1" },
    ],
    combos: defaultCombos(),
    rules: { station: "mineadd:meja_racik", lockedRecipeMul: 3, comboMinHits: 100, comboDmgMul: 1.35, comboCostMul: 1.5, makeCombos: true },
    overrides: {}, // id -> field yang diubah manual (name, dmg, cost, fx, icon, disabled, ...)
  };
}

const COMBO_TABLE = [
  ["ignis", "glacies", "uap", "Kabut Uap", "blind"],
  ["ignis", "fulgur", "plasma", "Plasma", "dot"],
  ["ignis", "venenum", "asap", "Asap Beracun", "dot"],
  ["ignis", "terra", "magma", "Magma", "dot"],
  ["ignis", "aqua", "didih", "Uap Mendidih", "blind"],
  ["ignis", "umbra", "apihitam", "Api Hitam", "wither"],
  ["glacies", "fulgur", "badaies", "Badai Es", "slow"],
  ["glacies", "venenum", "embunracun", "Embun Racun", "slow"],
  ["glacies", "terra", "permafrost", "Permafrost", "root"],
  ["glacies", "aqua", "airbeku", "Air Beku", "root"],
  ["glacies", "umbra", "esgelap", "Es Kegelapan", "weakness"],
  ["fulgur", "venenum", "racunsaraf", "Racun Saraf", "stun"],
  ["fulgur", "terra", "badaipasir", "Badai Pasir", "blind"],
  ["fulgur", "aqua", "arus", "Arus Listrik", "chain"],
  ["fulgur", "umbra", "petirhitam", "Petir Hitam", "pierce"],
  ["venenum", "terra", "rawa", "Rawa", "slow"],
  ["venenum", "aqua", "airbusuk", "Air Busuk", "dot"],
  ["venenum", "umbra", "kutukan", "Kutukan", "weakness"],
  ["terra", "aqua", "lumpur", "Lumpur", "slow"],
  ["terra", "umbra", "kubur", "Kubur", "root"],
  ["aqua", "umbra", "lautdalam", "Laut Dalam", "pull"],
];

export function defaultCombos() {
  return COMBO_TABLE.map(([a, b, key, name, effect]) => ({ a, b, key, name, effect, dmgMul: 1, enabled: true }));
}

/** Pastikan tabel gabungan berisi tepat semua pasangan elemen (dipanggil kalau elemen diubah). */
export function syncCombos(cfg) {
  const keys = cfg.elements.map((e) => e.key);
  const old = new Map(cfg.combos.map((c) => [`${c.a}+${c.b}`, c]));
  const out = [];
  for (let i = 0; i < keys.length; i++) {
    for (let j = i + 1; j < keys.length; j++) {
      const id = `${keys[i]}+${keys[j]}`;
      out.push(old.get(id) ?? { a: keys[i], b: keys[j], key: `${keys[i]}_${keys[j]}`, name: "", effect: "dot", dmgMul: 1, enabled: true });
    }
  }
  cfg.combos = out;
  return cfg;
}

function parseItems(text) {
  return String(text ?? "")
    .split(/[,\n]/)
    .map((s) => s.trim())
    .filter(Boolean)
    .map((s) => {
      const m = s.match(/^(\S+?)(?:\s*[x*]\s*(\d+))?$/i);
      return m ? { item: ref(m[1]), count: m[2] ? Number(m[2]) : 1 } : null;
    })
    .filter(Boolean);
}

const r1 = (v) => Math.round(v * 10) / 10;

/** Semua sihir hasil rumus + override. Tidak menyentuh DOM. */
export function buildSpells(cfg) {
  const spells = [];
  const elIndex = new Map(cfg.elements.map((e, i) => [e.key, i]));
  const base = (els, shape, cls, combo) => {
    const id = `${els.join("+")}.${shape.key}.${cls.key}`;
    const isCombo = els.length > 1;
    const dmgMul = num(shape.dmgMul, 1) * (isCombo ? num(cfg.rules.comboDmgMul, 1.35) * num(combo.dmgMul, 1) : 1);
    const costMul = num(shape.costMul, 1) * (isCombo ? num(cfg.rules.comboCostMul, 1.5) : 1);
    const hits = isCombo ? Math.max(num(cls.unlockHits, 0), num(cfg.rules.comboMinHits, 100)) : num(cls.unlockHits, 0);
    const items = els.map((k) => ({ item: cfg.elements[elIndex.get(k)].rune, count: Math.max(1, Math.round(num(cls.runes, 1))) }));
    items.push(...parseItems(cls.extra));
    const what = isCombo ? combo.name || combo.key : cfg.elements[elIndex.get(els[0])].name;
    const s = {
      id,
      name: `${shape.name} ${what} ${cls.key}`,
      elements: els,
      shape: shape.key,
      kind: shape.kind,
      cls: cls.key,
      dmg: r1(num(cls.dmg, 0) * dmgMul),
      cost: Math.round(num(cls.cost, 0) * costMul),
      cooldownTicks: Math.round(num(cls.cooldownTicks, 20) * num(shape.cdMul, 1)),
      range: num(shape.range, 0),
      radius: r1(num(shape.radius, 0) * num(cls.scale, 1)),
      castTicks: num(shape.castTicks, 0),
      unlock: hits > 0 ? { hits: Object.fromEntries(els.map((k) => [k, hits])) } : null,
      recipe: { station: cfg.rules.station, items },
    };
    if (isCombo) s.effect = combo.effect;
    if (shape.kind === "buff" && num(shape.heal, 0) > 0) s.heal = num(shape.heal, 0);
    const o = cfg.overrides?.[id];
    if (o) {
      if (o.disabled) return;
      Object.assign(s, pick(o, ["name", "dmg", "cost", "cooldownTicks", "range", "radius", "castTicks", "fx", "icon", "heal", "effect", "desc"]));
      if (o.unlock !== undefined) s.unlock = o.unlock;
      if (o.recipe !== undefined) s.recipe = o.recipe;
    }
    spells.push(s);
  };

  for (const el of cfg.elements) for (const shape of cfg.shapes) for (const cls of cfg.classes) base([el.key], shape, cls, null);
  if (cfg.rules.makeCombos) {
    for (const combo of cfg.combos) {
      if (!combo.enabled) continue;
      // urutan elemen dalam id selalu mengikuti urutan ELEMENTS (disepakati dengan runtime)
      const els = [combo.a, combo.b].sort((x, y) => elIndex.get(x) - elIndex.get(y));
      for (const shape of cfg.shapes) for (const cls of cfg.classes) base(els, shape, cls, combo);
    }
  }
  return spells;
}

function pick(o, keys) {
  const out = {};
  for (const k of keys) if (o[k] !== undefined && o[k] !== "") out[k] = o[k];
  return out;
}

/** Validasi konfigurasi + daftar hasil. */
export function validateSpellConfig(cfg, spells = buildSpells(cfg)) {
  const errors = [];
  const warnings = [];
  const uniq = (list, label) => {
    const seen = new Set();
    for (const x of list) {
      if (!ID_RE.test(x.key ?? "")) errors.push(`${label}: key "${x.key}" harus huruf kecil/angka/_.`);
      if (seen.has(x.key)) errors.push(`${label}: key "${x.key}" dobel.`);
      seen.add(x.key);
    }
  };
  uniq(cfg.elements, "Elemen");
  uniq(cfg.shapes, "Bentuk");
  const clsSeen = new Set();
  for (const c of cfg.classes) {
    if (!/^[A-Z]{1,3}$/.test(c.key ?? "")) errors.push(`Kelas: "${c.key}" harus huruf besar (C, B, A, S, SS).`);
    if (clsSeen.has(c.key)) errors.push(`Kelas "${c.key}" dobel.`);
    clsSeen.add(c.key);
  }
  for (const e of cfg.elements) if (!REF_RE.test(e.rune ?? "")) errors.push(`Elemen ${e.key}: rune "${e.rune}" bukan ID item.`);
  for (const s of cfg.shapes) if (!SHAPE_KINDS.includes(s.kind)) errors.push(`Bentuk ${s.key}: kind "${s.kind}" tidak dikenal runtime.`);
  const elKeys = new Set(cfg.elements.map((e) => e.key));
  for (const c of cfg.combos) {
    if (!elKeys.has(c.a) || !elKeys.has(c.b)) errors.push(`Gabungan ${c.a}+${c.b}: elemen tidak ada.`);
    if (c.enabled && !c.name) warnings.push(`Gabungan ${c.a}+${c.b} belum diberi nama.`);
    if (!COMBO_EFFECTS.includes(c.effect)) errors.push(`Gabungan ${c.a}+${c.b}: efek "${c.effect}" tidak dikenal.`);
  }
  const ids = new Set();
  for (const s of spells) {
    if (ids.has(s.id)) errors.push(`ID sihir dobel: ${s.id}`);
    ids.add(s.id);
  }
  const orphan = Object.keys(cfg.overrides ?? {}).filter((id) => !ids.has(id) && !cfg.overrides[id].disabled);
  if (orphan.length) warnings.push(`${orphan.length} ubahan manual tidak cocok dengan sihir mana pun (key bentuk/elemen diganti?): ${orphan.slice(0, 3).join(", ")}${orphan.length > 3 ? ", ..." : ""}`);
  if (spells.length > 3000) warnings.push(`${spells.length} sihir. Cek apakah loading add-on di HP masih wajar.`);
  return { errors, warnings };
}

const HEADER = "// Dibuat oleh Mineadd Generator (web/). DITIMPA setiap ekspor, ubah lewat web app.\n";
const constOf = (key) => key.toUpperCase();

/** File data untuk addons/sihir: satu file per elemen utama + combos.js + index.js. */
export function generateSpellFiles(cfg) {
  const spells = buildSpells(cfg);
  const { errors, warnings } = validateSpellConfig(cfg, spells);
  if (errors.length) return { files: [], errors, warnings, count: spells.length };
  const files = [];
  const singles = spells.filter((s) => s.elements.length === 1);
  const combos = spells.filter((s) => s.elements.length > 1);
  for (const el of cfg.elements) {
    const list = singles.filter((s) => s.elements[0] === el.key);
    files.push({ path: `${SPELL_ROOT}/${el.key}.js`, root: true, content: HEADER + `export const ${constOf(el.key)} = ${lines(list)};\n` });
  }
  files.push({ path: `${SPELL_ROOT}/combos.js`, root: true, content: HEADER + `export const COMBO_SPELLS = ${lines(combos)};\n` });

  const parts = {
    ELEMENTS: cfg.elements.map(({ key, name, rgb, rune }) => ({ key, name, rgb, rune })),
    SHAPES: cfg.shapes.map(({ key, name, kind, range, radius, castTicks, heal }) => clean({ key, name, kind, range, radius, castTicks, heal })),
    CLASSES: cfg.classes.map(({ key, dmg, cost, cooldownTicks, scale }) => ({ key, dmg, cost, cooldownTicks, scale })),
    COMBOS: cfg.combos.filter((c) => c.enabled).map(({ a, b, key, name, effect, dmgMul }) => ({ a, b, key, name, effect, dmgMul })),
    CONFIG: { lockedRecipeMul: num(cfg.rules.lockedRecipeMul, 3), station: cfg.rules.station },
  };
  let index = HEADER;
  for (const el of cfg.elements) index += `import { ${constOf(el.key)} } from "./${el.key}.js";\n`;
  index += `import { COMBO_SPELLS } from "./combos.js";\n\n`;
  for (const [k, v] of Object.entries(parts)) index += `export const ${k} = ${JSON.stringify(v)};\n`;
  index += `\nexport const SPELLS = [${cfg.elements.map((e) => `...${constOf(e.key)}`).join(", ")}, ...COMBO_SPELLS];\n`;
  files.push({ path: `${SPELL_ROOT}/index.js`, root: true, content: index });
  return { files, errors, warnings, count: spells.length };
}

/** Satu sihir per baris: diff git tetap mudah dibaca. */
function lines(list) {
  return list.length ? `[\n${list.map((s) => "  " + JSON.stringify(s)).join(",\n")},\n]` : "[]";
}

function clean(o) {
  return Object.fromEntries(Object.entries(o).filter(([, v]) => v !== undefined && v !== "" && v !== 0 || false));
}

// ---------------- impor dari Claude / chat ----------------

/**
 * Terima JSON dari chat. Bentuk yang diterima:
 *  { "overrides": { "<id>": { name, dmg, desc, fx, ... } }, "combos": [ {a,b,name,effect,dmgMul} ], "shapes": [...] }
 * Semua bagian opsional. Mengembalikan cfg baru + ringkasan, tanpa mengubah cfg asli.
 */
export function applySpellImport(cfg, text) {
  let data;
  try {
    data = JSON.parse(extractJson(text));
  } catch {
    return { error: "Bukan JSON yang valid. Tempel blok JSON dari Claude apa adanya." };
  }
  const next = structuredClone(cfg);
  const summary = [];
  if (Array.isArray(data.shapes)) {
    let added = 0;
    for (const s of data.shapes) {
      if (!s?.key || next.shapes.some((x) => x.key === s.key)) continue;
      next.shapes.push({ range: 16, radius: 3, castTicks: 10, dmgMul: 1, costMul: 1, cdMul: 1, ...s });
      added++;
    }
    summary.push(`${added} bentuk baru`);
  }
  if (Array.isArray(data.combos)) {
    let n = 0;
    for (const c of data.combos) {
      const t = next.combos.find((x) => (x.a === c.a && x.b === c.b) || (x.a === c.b && x.b === c.a));
      if (!t) continue;
      Object.assign(t, pick(c, ["name", "key", "effect", "dmgMul"]));
      n++;
    }
    summary.push(`${n} gabungan diubah`);
  }
  if (data.overrides && typeof data.overrides === "object") {
    let n = 0;
    for (const [id, o] of Object.entries(data.overrides)) {
      if (!o || typeof o !== "object") continue;
      next.overrides[id] = { ...(next.overrides[id] ?? {}), ...o };
      n++;
    }
    summary.push(`${n} sihir diubah`);
  }
  if (!summary.length) return { error: 'JSON tidak berisi "overrides", "combos", atau "shapes".' };
  const v = validateSpellConfig(next);
  if (v.errors.length) return { error: `Hasil impor tidak valid: ${v.errors.slice(0, 3).join(" ")}` };
  return { cfg: next, summary: summary.join(", "), warnings: v.warnings };
}

/** Ambil JSON dari teks yang mungkin dibungkus ```json ... ``` atau kalimat lain. */
export function extractJson(text) {
  const s = String(text ?? "");
  const fence = s.match(/```(?:json)?\s*([\s\S]*?)```/);
  if (fence) return fence[1];
  const a = s.indexOf("{");
  const b = s.lastIndexOf("}");
  return a >= 0 && b > a ? s.slice(a, b + 1) : s;
}

/** Prompt untuk ditempel ke chat Claude (atau dipakai tombol Minta Claude). */
export function spellPrompt(cfg, request) {
  const parts = {
    elements: cfg.elements.map((e) => `${e.key} (${e.name})`),
    shapes: cfg.shapes.map((s) => `${s.key} (${s.name}, kind ${s.kind})`),
    classes: cfg.classes.map((c) => c.key),
    combos: cfg.combos.map((c) => `${c.a}+${c.b} = ${c.name || "?"} [${c.effect}]`),
  };
  return [
    "Kamu membantu merancang sihir untuk add-on Minecraft Bedrock bernama mineadd.",
    "Sihir dirakit dari elemen x bentuk x kelas. ID sihir: <elemen>[+<elemen2>].<bentuk>.<kelas>, elemen urut sesuai daftar elemen.",
    `Elemen: ${parts.elements.join(", ")}`,
    `Bentuk: ${parts.shapes.join(", ")}`,
    `Kelas (lemah ke kuat): ${parts.classes.join(", ")}`,
    `Gabungan: ${parts.combos.join("; ")}`,
    `Kind bentuk yang dikenal runtime: ${SHAPE_KINDS.join(", ")}. Efek gabungan: ${COMBO_EFFECTS.join(", ")}.`,
    "",
    `Permintaan: ${request || "beri nama khas dan deskripsi satu kalimat (bahasa Indonesia) untuk sihir kelas S dan SS semua elemen."}`,
    "",
    "Jawab HANYA dengan satu blok JSON, tanpa teks lain, dengan bentuk:",
    '{"overrides": {"<id sihir>": {"name": "...", "desc": "...", "dmg": 0}}, "combos": [{"a": "...", "b": "...", "name": "...", "effect": "..."}], "shapes": [{"key": "...", "name": "...", "kind": "..."}]}',
    "Semua bagian opsional. Jangan mengarang id: pakai hanya elemen/bentuk/kelas di atas (atau bentuk baru yang kamu tambahkan di shapes). Isi dmg hanya kalau memang perlu diubah.",
  ].join("\n");
}

export { clamp };
