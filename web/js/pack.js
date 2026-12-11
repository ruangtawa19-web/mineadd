// Paket siap pasang: .mcaddon (BP + RP sekaligus) dan .mcpack (satu pack).
// .mcaddon/.mcpack sebenarnya file zip biasa dengan susunan khusus:
//   .mcpack  -> manifest.json langsung di akar zip
//   .mcaddon -> beberapa folder pack, tiap folder punya manifest.json
// Minecraft (HP/PC) mengimpornya otomatis saat file dibuka.
import { makeZip } from "./zip.js";

const json = (o) => JSON.stringify(o, null, 2) + "\n";
const MIN_ENGINE = [1, 21, 90];

/** Hash 128-bit sederhana (cyrb128) -> UUID v4 yang SAMA untuk teks yang sama.
 *  UUID harus tetap antar ekspor supaya Minecraft menganggapnya pack yang sama (update, bukan pack baru). */
export function stableUuid(text) {
  let h1 = 1779033703, h2 = 3144134277, h3 = 1013904242, h4 = 2773480762;
  for (let i = 0; i < text.length; i++) {
    const k = text.charCodeAt(i);
    h1 = h2 ^ Math.imul(h1 ^ k, 597399067);
    h2 = h3 ^ Math.imul(h2 ^ k, 2869860233);
    h3 = h4 ^ Math.imul(h3 ^ k, 951274213);
    h4 = h1 ^ Math.imul(h4 ^ k, 2716044179);
  }
  h1 = Math.imul(h3 ^ (h1 >>> 18), 597399067);
  h2 = Math.imul(h4 ^ (h2 >>> 22), 2869860233);
  h3 = Math.imul(h1 ^ (h3 >>> 17), 951274213);
  h4 = Math.imul(h2 ^ (h4 >>> 19), 2716044179);
  const hex = [h1 ^ h2 ^ h3 ^ h4, h2 ^ h1, h3 ^ h1, h4 ^ h1].map((h) => (h >>> 0).toString(16).padStart(8, "0")).join("");
  const v = hex.split("");
  v[12] = "4"; // versi 4
  v[16] = "89ab"[parseInt(v[16], 16) & 3]; // varian RFC 4122
  const s = v.join("");
  return `${s.slice(0, 8)}-${s.slice(8, 12)}-${s.slice(12, 16)}-${s.slice(16, 20)}-${s.slice(20, 32)}`;
}

/** Versi pack naik tiap ekspor (menit sejak 2026-01-01). Kalau versi sama, Minecraft bisa tetap memakai salinan lama. */
export function packVersion(now = new Date()) {
  const min = Math.max(1, Math.floor((now.getTime() - Date.UTC(2026, 0, 1)) / 60000));
  return [1, Math.floor(min / 100000), min % 100000];
}

function manifest({ name, description, uuid, moduleUuid, type, version, deps }) {
  return {
    format_version: 2,
    header: { name, description, uuid, version, min_engine_version: MIN_ENGINE },
    modules: [{ type, uuid: moduleUuid, version }],
    ...(deps.length ? { dependencies: deps.map((u) => ({ uuid: u, version })) } : {}),
  };
}

/** Isi file .lang dari snippet "entity.x.name=..." / "item.x.name=...". */
function langFromSnippets(snippets) {
  const lines = snippets.filter((s) => s.target.includes(".lang")).flatMap((s) => s.text.split("\n")).filter(Boolean);
  return [...new Set(lines)].join("\n") + "\n";
}

/** item_texture.json dari snippet baris `"ikon": { "textures": "..." },`. */
function itemTextureFromSnippets(ns, snippets) {
  const rows = snippets.filter((s) => s.target.includes("item_texture.json")).map((s) => s.text.trim().replace(/,$/, ""));
  if (!rows.length) return null;
  const texture_data = JSON.parse(`{${rows.join(",")}}`);
  return { resource_pack_name: ns, texture_name: "atlas.items", texture_data };
}

/**
 * Susun BP & RP mandiri dari hasil generateAll.
 * Yang TIDAK ikut (butuh add-on Mineadd utama / add-on sihir): file script data (behavior_pack/scripts/...) dan file addons/....
 * @returns {{ bp: {path, content}[], rp: {path, content}[], left: string[], notes: string[] }}
 */
export function buildPacks(project, result, now = new Date()) {
  const ns = project.namespace;
  const title = `Mineadd Studio: ${ns}`;
  const ver = packVersion(now);
  const ids = {
    bp: stableUuid(`${ns}/bp`),
    bpMod: stableUuid(`${ns}/bp/data`),
    rp: stableUuid(`${ns}/rp`),
    rpMod: stableUuid(`${ns}/rp/resources`),
  };
  const bp = [], rp = [], left = [];
  for (const f of result.files) {
    if (f.root || f.path.startsWith("behavior_pack/scripts/")) left.push(f.path);
    else if (f.path.startsWith("behavior_pack/")) bp.push({ path: f.path.slice("behavior_pack/".length), content: f.content });
    else if (f.path.startsWith("resource_pack/")) rp.push({ path: f.path.slice("resource_pack/".length), content: f.content });
    else left.push(f.path);
  }
  const lang = langFromSnippets(result.snippets);
  if (lang.trim()) {
    rp.push({ path: "texts/en_US.lang", content: lang }, { path: "texts/id_ID.lang", content: lang });
    rp.push({ path: "texts/languages.json", content: json(["en_US", "id_ID"]) });
  }
  const itex = itemTextureFromSnippets(ns, result.snippets);
  if (itex) rp.push({ path: "textures/item_texture.json", content: json(itex) });

  const desc = `Dibuat Mineadd Studio (${ns}).`;
  bp.unshift({ path: "manifest.json", content: json(manifest({ name: `${title} (BP)`, description: desc, uuid: ids.bp, moduleUuid: ids.bpMod, type: "data", version: ver, deps: [ids.rp] })) });
  rp.unshift({ path: "manifest.json", content: json(manifest({ name: `${title} (RP)`, description: desc, uuid: ids.rp, moduleUuid: ids.rpMod, type: "resources", version: ver, deps: [] })) });

  const notes = [];
  const real = (dir) => left.some((p) => p.startsWith(dir) && !p.endsWith("/index.js"));
  if (real("behavior_pack/scripts/data/companions/")) notes.push("Skill NPC companion jalan lewat script add-on Mineadd utama, tidak ikut di paket ini.");
  if (real("behavior_pack/scripts/data/recipes/")) notes.push("Resep grid 5x5/7x7/masak butuh script crafting Mineadd utama.");
  if (real("behavior_pack/scripts/data/mobs/")) notes.push("Mob tetap bisa spawn, jalan, dan menyerang. Sihir & fase bos mob butuh script Mineadd utama.");
  if (ns === "mineadd") notes.push('Namespace "mineadd" sama dengan add-on Mineadd utama. Kalau keduanya aktif di satu dunia, ID yang sama bisa bentrok: pakai namespace lain untuk paket uji.');
  if (left.some((p) => p.startsWith("addons/"))) notes.push("Data sihir untuk add-on sihir tidak ikut (pakai .zip untuk itu).");
  return { bp, rp, left, notes };
}

const prefix = (dir, files) => files.map((f) => ({ path: `${dir}/${f.path}`, content: f.content }));
const safe = (s) => String(s).replace(/[^a-z0-9_-]+/gi, "_");

/** Bytes file .mcaddon (BP + RP). */
export function mcaddonBytes(project, packs) {
  const n = safe(project.namespace);
  return makeZip([...prefix(`${n}_BP`, packs.bp), ...prefix(`${n}_RP`, packs.rp)]);
}

/** Bytes file .mcpack satu pack ("bp" atau "rp"). */
export function mcpackBytes(packs, which) {
  return makeZip(packs[which]);
}
