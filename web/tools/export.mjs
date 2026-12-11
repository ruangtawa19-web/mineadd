#!/usr/bin/env node
// Tulis hasil generator ke repo (tanpa browser).
//
//   node web/tools/export.mjs <proyek.json | docs.json> [root-repo] [--dry-run]
//
// Masukan:
//   - file "Simpan proyek" dari web (mineadd-generator-project.json), atau
//   - dump dokumen db versi claude.ai: { "proj/meta": {...}, "mobs/<uid>": {...}, ... }
//     (Claude bisa membuatnya dari db_list/db_get artifact Mineadd Studio).
// File ditulis relatif ke root repo: bedrock/... dan addons/sihir/...
// TEMPEL_MANUAL.md dan salinan proyek ditulis ke exports/ (bukan ke pack).
import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, resolve, sep } from "node:path";
import { exportFiles, generateAll, normalizeProject } from "../js/project.js";
import { docsToProject } from "../js/store.js";

// File milik generator lain (tools/gen_ui.py di addons/sihir): jangan pernah ditimpa.
const PROTECTED = [
  /^addons\/sihir\/resource_pack\/textures\/item_texture\.json$/,
  /^addons\/sihir\/resource_pack\/ui\//,
  /^addons\/sihir\/resource_pack\/textures\/ui\/mineadd_roda_/,
  /^addons\/sihir\/resource_pack\/particles\/ts_dot\.json$/,
];

const args = process.argv.slice(2);
const dry = args.includes("--dry-run");
const [input, rootArg = "."] = args.filter((a) => !a.startsWith("--"));
if (!input) {
  console.error("Pakai: node web/tools/export.mjs <proyek.json|docs.json> [root-repo] [--dry-run]");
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
const bad = result.problems.filter((p) => p.errors.length);
for (const p of bad) console.warn(`! ${p.label} ${p.id}: ${p.errors.join(" ")} (dilewati)`);

const root = resolve(rootArg);
let written = 0;
let skipped = 0;
for (const f of exportFiles(project, result)) {
  let path = f.path;
  if (path === "TEMPEL_MANUAL.md" || path === "mineadd-generator-project.json") path = `exports/${path}`;
  if (PROTECTED.some((re) => re.test(path))) {
    console.warn(`- lewati (milik generator lain): ${path}`);
    skipped++;
    continue;
  }
  const abs = resolve(root, path);
  if (!abs.startsWith(root + sep)) throw new Error(`Path keluar dari repo: ${path}`);
  if (dry) console.log(path);
  else {
    mkdirSync(dirname(abs), { recursive: true });
    writeFileSync(abs, f.content);
  }
  written++;
}
console.log(`${dry ? "Akan ditulis" : "Ditulis"}: ${written} file, dilewati: ${skipped}, entri bermasalah: ${bad.length}.`);
