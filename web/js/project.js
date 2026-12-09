import { generateItem } from "./gen/item.js";
import { generateNpc } from "./gen/npc.js";
import { generateRecipe } from "./gen/recipe.js";
import { ID_RE, json } from "./util.js";

export const PROJECT_VERSION = 1;

export function emptyProject() {
  return { version: PROJECT_VERSION, namespace: "mineadd", npcs: [], items: [], recipes: [] };
}

/** Rapikan proyek hasil import supaya field yang hilang tidak bikin crash. */
export function normalizeProject(p) {
  const base = emptyProject();
  if (!p || typeof p !== "object") return base;
  return {
    version: PROJECT_VERSION,
    namespace: typeof p.namespace === "string" ? p.namespace : base.namespace,
    npcs: Array.isArray(p.npcs) ? p.npcs : [],
    items: Array.isArray(p.items) ? p.items : [],
    recipes: Array.isArray(p.recipes) ? p.recipes : [],
  };
}

export const KINDS = {
  npcs: { label: "NPC", gen: generateNpc },
  items: { label: "Item", gen: generateItem },
  recipes: { label: "Resep", gen: generateRecipe },
};

/** Jalankan semua generator, kumpulkan file, snippet, error per entri. */
export function generateAll(project) {
  const out = { files: [], snippets: [], problems: [], projectErrors: [] };
  if (!ID_RE.test(project.namespace)) {
    out.projectErrors.push("Namespace wajib huruf kecil/angka/_ (contoh: mineadd).");
    return out;
  }
  if (project.namespace === "minecraft") out.projectErrors.push('Namespace tidak boleh "minecraft".');

  for (const [kind, { label, gen }] of Object.entries(KINDS)) {
    const seen = new Set();
    for (const entry of project[kind]) {
      const res = gen(entry, project);
      const errors = [...res.errors];
      if (entry.id && seen.has(entry.id)) errors.push(`ID "${entry.id}" dipakai lebih dari sekali.`);
      seen.add(entry.id);
      out.problems.push({ kind, label, id: entry.id || "(tanpa id)", errors, warnings: res.warnings });
      if (errors.length) continue;
      out.files.push(...res.files);
      out.snippets.push(...res.snippets.map((s) => ({ ...s, from: `${label} ${entry.id}` })));
    }
  }

  // Bentrok path antar jenis (misal item & NPC menulis file yang sama)
  const paths = new Map();
  for (const f of out.files) {
    if (paths.has(f.path)) out.projectErrors.push(`Dua entri menulis file yang sama: ${f.path}`);
    paths.set(f.path, true);
  }
  return out;
}

/** Gabungkan snippet per file tujuan jadi satu dokumen panduan. */
export function mergeGuide(snippets) {
  const byTarget = new Map();
  for (const s of snippets) {
    if (!byTarget.has(s.target)) byTarget.set(s.target, []);
    byTarget.get(s.target).push(s);
  }
  let md =
    "# Tempel manual ke file yang sudah ada\n\n" +
    "File di bawah ini dipakai bersama oleh banyak konten, jadi generator tidak menimpanya.\n" +
    "Salin tiap blok ke file yang disebut.\n";
  for (const [target, list] of byTarget) {
    md += `\n## ${target}\n\n\`\`\`\n${list.map((s) => s.text).join("\n")}\n\`\`\`\n`;
  }
  return md;
}

/** Daftar file akhir untuk zip: semua di bawah bedrock/, plus panduan dan file proyek. */
export function exportFiles(project, result) {
  const files = result.files.map((f) => ({ path: `bedrock/${f.path}`, content: f.content }));
  if (result.snippets.length) files.push({ path: "TEMPEL_MANUAL.md", content: mergeGuide(result.snippets) });
  files.push({ path: "mineadd-generator-project.json", content: json(project) });
  return files;
}

