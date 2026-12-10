// Kotak "Minta Claude" di atas form NPC/Mob/Item/Resep (hanya muncul di versi claude.ai).
import { extractJson } from "./gen/spell.js";

/** Field yang boleh diisi Claude: semua kecuali file upload dan field internal. */
export function fillableFields(schema) {
  return schema.sections.flatMap((s) => s.fields).filter((f) => f.type !== "file" && f.type !== "grid");
}

export function entryPrompt(kindLabel, schema, entry, request, extra = "") {
  const fields = fillableFields(schema).map((f) => {
    const opts = f.options ? ` pilihan: ${f.options.map((o) => o[0]).join("|")}` : "";
    return `- ${f.key} (${f.type}): ${f.label}${opts}`;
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
export function applyEntryAnswer(schema, entry, text) {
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
    if (f.type === "number") val = Number(v);
    if (f.type === "checkbox") val = Boolean(v);
    if (f.type === "select" && !f.options.some((o) => o[0] === v)) continue;
    if (f.type === "number" && !Number.isFinite(val)) continue;
    const keys = key.split(".");
    let o = entry;
    for (const k of keys.slice(0, -1)) o = o[k] ??= {};
    o[keys[keys.length - 1]] = typeof val === "string" || typeof val === "number" || typeof val === "boolean" ? val : String(val);
    changed.push(key);
  }
  return changed;
}
