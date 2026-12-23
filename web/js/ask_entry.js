// Kotak "Minta Claude" di atas form NPC/Mob/Item/Resep (hanya muncul di versi claude.ai).
import { extractJson } from "./gen/spell.js";
import { DECOR_ON, DECOR_SHAPES, PART_TYPES } from "./gen/model.js";

// Penjelasan format field "parts" untuk Claude (dulu tidak ada, jadi permintaan seperti "kristal es di ekor" tidak bisa)
const PARTS_HELP =
  `daftar bagian, array objek {"type","count","seg","w","h","d","color"}. type: ${Object.keys(PART_TYPES).join("|")}. ` +
  `color: main|second|accent|armor (hiasan boleh "#rrggbb"). Untuk type "hiasan" tambahkan "on": ${Object.keys(DECOR_ON).join("|")}, ` +
  `"shape": ${Object.keys(DECOR_SHAPES).join("|")}, "glow": true/false (menyala). w/h/d dalam piksel (16 = 1 blok); kristal di ekor naga: w 2-3, h 4-7. ` +
  "Kirim SELURUH daftar (bagian lama tetap disertakan, hanya yang diminta yang berubah).";

/** Rapikan array bagian dari jawaban Claude; buang yang tidak dikenal. */
export function cleanParts(v) {
  if (!Array.isArray(v)) return null;
  const n = (x, lo, hi, def) => (Number.isFinite(Number(x)) ? Math.min(hi, Math.max(lo, Math.round(Number(x)))) : def);
  return v
    .filter((p) => p && typeof p === "object" && PART_TYPES[p.type])
    .map((p) => {
      const o = { type: p.type, count: n(p.count, 0, 16, 1), seg: n(p.seg, 1, 12, 1), w: n(p.w, 1, 64, 2), h: n(p.h, 1, 64, 2), d: n(p.d, 1, 64, 2), color: typeof p.color === "string" ? p.color : "main" };
      if (p.type === "hiasan") {
        o.on = DECOR_ON[p.on] ? p.on : "punggung";
        o.shape = DECOR_SHAPES[p.shape] ? p.shape : "kristal";
        o.glow = Boolean(p.glow);
      }
      return o;
    });
}

/** Field yang boleh diisi Claude: semua kecuali file upload dan field internal. */
export function fillableFields(schema) {
  return schema.sections.flatMap((s) => s.fields).filter((f) => !["file", "grid", "template", "action"].includes(f.type));
}

/** options bisa berupa array atau fungsi(project) (mis. daftar model / blok proyek). */
export function fieldOptions(f, project) {
  const o = typeof f.options === "function" ? f.options(project ?? {}) : f.options;
  return Array.isArray(o) ? o : [];
}

const rowsHelp = (f, project) =>
  `array objek { ${f.columns.map((c) => `"${c.key}": ${c.type === "number" ? `angka ${c.min}-${c.max}` : c.type === "block" ? '"minecraft:id_blok_java"' : fieldOptions(c, project).map((o) => o[0]).filter(Boolean).join("|")}`).join(", ")} }. Kirim seluruh daftar.`;

/** Baris dari jawaban Claude: hanya kolom yang dikenal, dengan jenis dan rentang yang benar. */
export function cleanRows(v, f, project) {
  if (!Array.isArray(v)) return null;
  return v.filter((r) => r && typeof r === "object").slice(0, 40).map((r) => {
    const row = f.make(project);
    for (const c of f.columns) {
      if (c.type === "number") {
        if (Number.isFinite(Number(r[c.key] ?? NaN))) row[c.key] = Math.min(c.max, Math.max(c.min, Number(r[c.key])));
      } else if (typeof r[c.key] === "string" && (c.type === "block" || fieldOptions(c, project).some((o) => o[0] === r[c.key]))) row[c.key] = r[c.key];
    }
    return row;
  });
}

export function entryPrompt(kindLabel, schema, entry, request, extra = "", project) {
  const fields = fillableFields(schema).map((f) => {
    const list = f.options ? fieldOptions(f, project) : [];
    const opts = list.length ? ` pilihan: ${list.map((o) => o[0]).join("|")}` : "";
    return `- ${f.key} (${f.type}): ${f.label}${opts}${f.type === "parts" ? ` — ${PARTS_HELP}` : ""}${f.type === "rows" ? ` — ${rowsHelp(f, project)}` : ""}${f.type === "multi" ? " — array berisi nilai pilihan" : ""}`;
  });
  const current = Object.fromEntries(fillableFields(schema).map((f) => [f.key, getPath(entry, f.key)]));
  return [
    `Kamu membantu mengisi form ${kindLabel} untuk add-on Minecraft Bedrock "mineadd" (bahasa Indonesia).`,
    "Gaya visual wajib kotak-kotak ala Minecraft. Angka harus masuk akal untuk Minecraft (zombie: HP 20, damage 3, speed 0.23).",
    "Field yang tersedia:",
    ...fields,
    extra,
    `Isi saat ini: ${JSON.stringify(current)}`,
    `Permintaan: ${request}`,
    'Jawab HANYA satu objek JSON berisi field yang diubah, memakai nama field persis (boleh pakai titik seperti "spawn.natural"). Tanpa teks lain.',
  ].join("\n");
}

function getPath(obj, path) {
  return path.split(".").reduce((o, k) => (o == null ? undefined : o[k]), obj);
}

/** Terapkan jawaban Claude ke entri. Mengembalikan daftar field yang berubah. */
export function applyEntryAnswer(schema, entry, text, project) {
  const data = JSON.parse(extractJson(text));
  const allowed = new Map(fillableFields(schema).map((f) => [f.key, f]));
  const changed = [];
  const flat = {};
  const walk = (o, prefix) => {
    for (const [k, v] of Object.entries(o)) {
      const key = prefix ? `${prefix}.${k}` : k;
      if (allowed.has(key)) flat[key] = v;
      else if (v && typeof v === "object" && !Array.isArray(v)) walk(v, key);
    }
  };
  walk(data, "");
  for (const [key, v] of Object.entries(flat)) {
    const f = allowed.get(key);
    let val = v;
    const numeric = f.type === "number" || f.type === "range";
    if (numeric) val = Number(v);
    if (f.type === "checkbox") val = Boolean(v);
    if (f.type === "select" && !fieldOptions(f, project).some((o) => o[0] === v)) continue;
    if (numeric && !Number.isFinite(val)) continue;
    if (f.type === "rows" || f.type === "multi") {
      const list = f.type === "rows" ? cleanRows(v, f, project) : Array.isArray(v) ? v.filter((x) => fieldOptions(f, project).some((o) => o[0] === x)) : null;
      if (!list) continue;
      entry[key] = list;
      changed.push(key);
      continue;
    }
    if (f.type === "parts") {
      // array bagian harus tetap array (dulu diubah jadi teks "[object Object]" -> perubahan bentuk tubuh hilang)
      const parts = cleanParts(v);
      if (!parts) continue;
      const keys = key.split(".");
      let o = entry;
      for (const k of keys.slice(0, -1)) o = o[k] ??= {};
      o[keys[keys.length - 1]] = parts;
      changed.push(key);
      continue;
    }
    const keys = key.split(".");
    let o = entry;
    for (const k of keys.slice(0, -1)) o = o[k] ??= {};
    o[keys[keys.length - 1]] = typeof val === "string" || typeof val === "number" || typeof val === "boolean" ? val : String(val);
    changed.push(key);
  }
  return changed;
}
