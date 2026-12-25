#!/usr/bin/env node
// Buat paket mod Java (.zip untuk folder mineadd-studio) tanpa browser.
//
//   node web/tools/java.mjs <proyek.json | docs.json | contoh> <keluar.zip>
//
// "contoh" = semua contoh di tab Skill dan Dunia, untuk tes di game asli.
import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { buildJava } from "../js/java.js";
import { generateAll, normalizeProject } from "../js/project.js";
import { docsToProject } from "../js/store.js";
import { makeZip } from "../js/zip.js";

const [input, out] = process.argv.slice(2);
if (!input || !out) {
  console.error("Pakai: node web/tools/java.mjs <proyek.json|docs.json|contoh> <keluar.zip>");
  process.exit(2);
}
let project;
if (input === "contoh") project = (await import("../test/contoh.mjs")).contoh();
else {
  const raw = JSON.parse(readFileSync(input, "utf8"));
  const isDocs = raw && typeof raw === "object" && Object.keys(raw).some((k) => k.startsWith("proj/"));
  project = normalizeProject(isDocs ? docsToProject(new Map(Object.entries(raw))) : raw);
}
const result = generateAll(project);
if (result.projectErrors.length) {
  console.error("Proyek bermasalah:\n- " + result.projectErrors.join("\n- "));
  process.exit(1);
}
for (const p of result.problems.filter((p) => p.errors.length)) console.warn(`! ${p.label} ${p.id}: ${p.errors.join(" ")} (dilewati)`);
const { files, notes, content } = buildJava(project, result);
for (const n of notes) console.warn(`! ${n}`);
const abs = resolve(out);
mkdirSync(dirname(abs), { recursive: true });
writeFileSync(abs, makeZip(files));
console.log(`${abs}: ${files.length} file, ${Object.entries(content).filter(([, v]) => Array.isArray(v)).map(([k, v]) => `${v.length} ${k}`).join(", ")}`);
