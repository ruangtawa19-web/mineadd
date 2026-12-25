import { generateItem } from "./gen/item.js";
import { generateNpc } from "./gen/npc.js";
import { generateMob } from "./gen/mob.js";
import { MODEL_DEFAULTS, generateModel } from "./gen/model.js";
import { generateRecipe } from "./gen/recipe.js";
import { generateSkill } from "./gen/skill.js";
import { generateWorld } from "./gen/world.js";
import { generateVfx, vfxIndex } from "./gen/vfx.js";
import { spellFxFiles, spellSfxFiles } from "./gen/spellfx.js";
import { entitySoundsJson, generateSfx, soundDefinitions } from "./gen/sfx.js";
import { buildSpells, defaultSpellConfig, generateSpellFiles, syncCombos } from "./gen/spell.js";
import { generateShader } from "./gen/shader.js";
import { ID_RE, json } from "./util.js";
import { glowControllerFile, glowControllerId } from "./gen/visual.js";

export const PROJECT_VERSION = 1;

export const CHAT_MAX = 1500;
export const MEMORY_MAX = 60;

export function emptyProject() {
  return { version: PROJECT_VERSION, namespace: "mineadd", models: [], vfx: [], sfx: [], npcs: [], mobs: [], items: [], recipes: [], skills: [], worldgen: [], shaders: [], spells: defaultSpellConfig(), chat: [], memory: [] };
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
    skills: Array.isArray(p.skills) ? p.skills : [],
    worldgen: Array.isArray(p.worldgen) ? p.worldgen : [],
    mobs: Array.isArray(p.mobs) ? p.mobs : [],
    models: Array.isArray(p.models) ? p.models : [],
    vfx: Array.isArray(p.vfx) ? p.vfx : [],
    sfx: Array.isArray(p.sfx) ? p.sfx : [],
    shaders: Array.isArray(p.shaders) ? p.shaders : [],
    spells: normalizeSpells(p.spells),
    chat: Array.isArray(p.chat) ? p.chat.filter((m) => m && typeof m.text === "string").slice(-CHAT_MAX) : [],
    memory: Array.isArray(p.memory) ? p.memory.filter((m) => typeof m === "string").slice(0, MEMORY_MAX) : [],
  };
}

function normalizeSpells(sp) {
  const d = defaultSpellConfig();
  if (!sp || typeof sp !== "object") return d;
  const out = {
    elements: Array.isArray(sp.elements) && sp.elements.length ? sp.elements : d.elements,
    shapes: Array.isArray(sp.shapes) && sp.shapes.length ? sp.shapes : d.shapes,
    classes: Array.isArray(sp.classes) && sp.classes.length ? sp.classes : d.classes,
    combos: Array.isArray(sp.combos) ? sp.combos : d.combos,
    rules: { ...d.rules, ...(sp.rules ?? {}) },
    overrides: sp.overrides && typeof sp.overrides === "object" ? sp.overrides : {},
  };
  return syncCombos(out);
}

export const KINDS = {
  models: { label: "Model", gen: generateModel },
  vfx: { label: "VFX", gen: generateVfx },
  sfx: { label: "SFX", gen: generateSfx },
  npcs: { label: "NPC", gen: generateNpc },
  mobs: { label: "Mob", gen: generateMob },
  items: { label: "Item", gen: generateItem },
  recipes: { label: "Resep", gen: generateRecipe },
  // Hanya untuk mod Java: hasilnya di .java, bukan .files
  skills: { label: "Skill", gen: generateSkill },
  worldgen: { label: "Dunia", gen: generateWorld },
  shaders: { label: "Shader", gen: generateShader },
};

/** Jalankan semua generator, kumpulkan file, snippet, error per entri. */
export function generateAll(project) {
  const out = { files: [], snippets: [], problems: [], projectErrors: [] };
  if (!ID_RE.test(project.namespace)) {
    out.projectErrors.push("Namespace wajib huruf kecil/angka/_ (contoh: mineadd).");
    return out;
  }
  if (project.namespace === "minecraft") out.projectErrors.push('Namespace tidak boleh "minecraft".');

  const spellIds = new Set(buildSpells(project.spells).map((s) => s.id));
  const models = modelMap(project);
  for (const [kind, { label, gen }] of Object.entries(KINDS)) {
    const seen = new Set();
    for (const entry of project[kind] ?? []) {
      const res = gen(entry, project, { spellIds, models });
      const errors = [...res.errors];
      if (entry.id && seen.has(entry.id)) errors.push(`ID "${entry.id}" dipakai lebih dari sekali.`);
      seen.add(entry.id);
      out.problems.push({ kind, label, id: entry.id || "(tanpa id)", errors, warnings: res.warnings });
      if (errors.length) continue;
      out.files.push(...res.files);
      out.snippets.push(...res.snippets.map((s) => ({ ...s, from: `${label} ${entry.id}` })));
    }
  }

  // File index supaya script add-on bisa memuat semua data (Bedrock tidak bisa "baca isi folder").
  const companions = out.files.filter((f) => /^behavior_pack\/scripts\/data\/companions\/[a-z0-9_]+\.js$/.test(f.path));
  const recipes = out.files.filter((f) => /^behavior_pack\/scripts\/data\/recipes\/[a-z0-9_]+\.js$/.test(f.path));
  out.files.push({ path: "behavior_pack/scripts/data/companions/index.js", content: companionIndex(companions) });
  out.files.push({ path: "behavior_pack/scripts/data/recipes/index.js", content: recipeIndex(recipes) });
  const mobs = out.files.filter((f) => /^behavior_pack\/scripts\/data\/mobs\/[a-z0-9_]+\.js$/.test(f.path));
  out.files.push({ path: "behavior_pack/scripts/data/mobs/index.js", content: recipeIndex(mobs).replace("RECIPES", "MOBS") });

  out.files.push({ path: "behavior_pack/scripts/data/vfx/index.js", content: vfxIndex(project.vfx ?? [], project.namespace) });

  // Sihir: file di addons/sihir (path dari root repo, bukan bedrock/)
  const sp = generateSpellFiles(project.spells);
  out.problems.push({ kind: "spells", label: "Sihir", id: `${sp.count} sihir`, errors: sp.errors, warnings: sp.warnings });
  out.files.push(...sp.files);
  // Partikel sihir otomatis per elemen x peran (+ data/spells/fx.js)
  if (!sp.errors.length) out.files.push(...spellFxFiles(project.spells, project.namespace), ...spellSfxFiles(project.spells, project.namespace));
  if ((project.sfx ?? []).length)
    out.files.push({ path: "resource_pack/sounds/sound_definitions.json", content: JSON.stringify(soundDefinitions(project.sfx, project.namespace), null, 2) + "\n" });

  // Suara entity (mob/NPC) -> resource_pack/sounds.json
  const ents = [
    ...(project.mobs ?? []).filter((m) => m.id).map((m) => ({ fullId: `${project.namespace}:${m.id}`, ambient: m.soundAmbient, hurt: m.soundHurt, death: m.soundDeath })),
    ...(project.npcs ?? []).filter((m) => m.id).map((m) => ({ fullId: `${project.namespace}:companion_${m.id}`, ambient: m.soundAmbient, hurt: m.soundHurt, death: m.soundDeath })),
  ];
  const es = entitySoundsJson(ents, project.sfx, project.namespace);
  if (es.missing.length) out.problems.push({ kind: "sfx", label: "Suara entity", id: "sounds.json", errors: [], warnings: es.missing });
  if (es.json) out.files.push({ path: "resource_pack/sounds.json", content: JSON.stringify(es.json, null, 2) + "\n" });

  if (out.files.some((f) => f.path.startsWith("resource_pack/entity/") && String(f.content).includes(glowControllerId(project.namespace)))) out.files.push(glowControllerFile(project.namespace));

  // Bentrok path antar jenis (misal item & NPC menulis file yang sama)
  const paths = new Map();
  // file bersama (mis. tekstur partikel kotak) cukup satu
  const sharedSeen = new Set();
  out.files = out.files.filter((f) => !f.shared || (!sharedSeen.has(f.path) && sharedSeen.add(f.path)));
  for (const f of out.files) {
    if (paths.has(f.path)) out.projectErrors.push(`Dua entri menulis file yang sama: ${f.path}`);
    paths.set(f.path, true);
  }
  return out;
}

const HEADER = "// Dibuat oleh Mineadd Generator. File ini DITIMPA setiap ekspor, jangan edit manual.\n";
const baseName = (path) => path.split("/").pop().replace(/\.js$/, "");

function companionIndex(files) {
  const ids = files.map((f) => baseName(f.path));
  return (
    HEADER +
    ids.map((id) => `import { COMPANION_${id.toUpperCase()} } from "./${id}.js";\n`).join("") +
    `\nexport const COMPANIONS = [${ids.map((id) => `COMPANION_${id.toUpperCase()}`).join(", ")}];\n`
  );
}

function recipeIndex(files) {
  const ids = files.map((f) => baseName(f.path));
  return (
    HEADER +
    ids.map((id, i) => `import r${i} from "./${id}.js";\n`).join("") +
    `\nexport const RECIPES = [${ids.map((_, i) => `r${i}`).join(", ")}];\n`
  );
}

/** id model -> spesifikasi lengkap (dipakai mob/NPC yang memilih "Dari generator model"). */
export function modelMap(project) {
  return new Map((project.models ?? []).filter((m) => m.id).map((m) => [m.id, { ...MODEL_DEFAULTS, ...m }]));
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
  const files = result.files.map((f) => ({ path: f.root ? f.path : `bedrock/${f.path}`, content: f.content }));
  if (result.snippets.length) files.push({ path: "TEMPEL_MANUAL.md", content: mergeGuide(result.snippets) });
  files.push({ path: "mineadd-generator-project.json", content: json(project) });
  return files;
}

