#!/usr/bin/env node
// Buat .mcaddon langsung dari proyek (tanpa browser).
//
//   node web/tools/pack.mjs <proyek.json | docs.json> <keluar.mcaddon>
//
// Masukan sama seperti export.mjs: file "Simpan proyek" atau dump dokumen db claude.ai.
import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { generateAll, normalizeProject } from "../js/project.js";
import { docsToProject } from "../js/store.js";
import { buildPacks, mcaddonBytes } from "../js/pack.js";

const [input, out] = process.argv.slice(2);
if (!input || !out) {
  console.error("Pakai: node web/tools/pack.mjs <proyek.json|docs.json> <keluar.mcaddon>");
  process.exit(2);
}
const raw = JSON.parse(readFileSync(input, "utf8"));
const isDocs = raw && typeof raw === "object" && Object.keys(raw).some((k) => k.startsWith("proj/"));
const project = normalizeProject(isDocs ? docsToProject(new Map(Object.entries(raw))) : raw);
const result = generateAll(project);
if (result.projectErrors.length) {
  console.error("Proyek bermasalah:\n- " + result.projectErrors.join("\n- "));
  process.exit(1);
}
for (const p of result.problems.filter((p) => p.errors.length)) console.warn(`! ${p.label} ${p.id}: ${p.errors.join(" ")} (dilewati)`);
const packs = buildPacks(project, result);
if (packs.bp.length < 2 && packs.rp.length < 2) {
  console.error("Tidak ada isi untuk dipaket.");
  process.exit(1);
}
for (const n of packs.notes) console.warn(`! ${n}`);
const abs = resolve(out);
mkdirSync(dirname(abs), { recursive: true });
writeFileSync(abs, mcaddonBytes(project, packs));
console.log(`${abs}: BP ${packs.bp.length} file, RP ${packs.rp.length} file`);
