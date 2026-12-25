// Ekspor untuk mod Java (Fabric 1.21.1).
//
// Hasilnya berlapis sesuai struktur resources mod Java:
//   assets/<ns>/lang/{en_us,id_id}.json        nama item, mob, spawn egg
//   assets/<ns>/models/item/<id>.json          model item 2D (generated / handheld)
//   assets/<ns>/textures/item/<id>.png         ikon item
//   assets/<ns>/geo/<id>.geo.json              model mob (format Blockbench/Bedrock, dibaca GeckoLib)
//   assets/<ns>/animations/<id>.animation.json animasi mob (format Bedrock, dibaca GeckoLib)
//   assets/<ns>/textures/entity/<id>.png       tekstur mob
//   data/<ns>/recipe/<id>.json                 resep vanilla Java 1.21 (shaped/shapeless/smelting/...)
//   data/<ns>/loot_table/entities/<id>.json    drop mob
//   data/<ns>/mineadd/grid_recipe/<id>.json    resep grid 5x5/7x7/masak (dibaca mod, bukan vanilla)
//   data/<ns>/mineadd/content.json             item, mob, skill, blok, ore, struktur, bioma (dibaca mod saat game dibuka)
//   data/<ns>/mineadd/structure/<id>_<n>.json  blok tiap bangunan (disusun mod jadi struktur Minecraft)
//   assets/<ns>/textures/block/<id>.png        tekstur blok; model, loot, dan tag-nya dibuat mod
//
// Di Java, item & mob harus didaftarkan lewat kode mod. content.json adalah "pesanan"-nya:
// mod Mineadd membaca file ini dan mendaftarkan item/mob generik dengan angka dari Studio.
// File world generation juga dibuat mod dari angka ini, supaya satu file salah tidak membuat dunia gagal dibuka.
// Partikel Bedrock tidak berlaku di Java dan suara harus .ogg (Studio membuat .wav), jadi keduanya
// belum ikut dan dicatat di notes.
import { breathToSkill, generateSkill, spellToSkill } from "./gen/skill.js";
import { generateWorld } from "./gen/world.js";
import { BREATHS } from "./gen/model.js";
import { buildSpells } from "./gen/spell.js";
import { generateItem } from "./gen/item.js";
import { parseDropLine, parsePhaseLine } from "./gen/mob.js";
import { STATIONS, gridSize, parseIngredientLine, toPattern, trimGrid } from "./gen/recipe.js";
import { ID_RE, REF_RE, clamp, json, langText, num, ref } from "./util.js";

export const JAVA_TARGET = { minecraft: "1.21.1", loader: "Fabric", format: 1 };

const FURNACES = {
  furnace: { type: "minecraft:smelting", time: 200 },
  blast_furnace: { type: "minecraft:blasting", time: 100 },
  smoker: { type: "minecraft:smoking", time: 100 },
  campfire: { type: "minecraft:campfire_cooking", time: 600 },
  soul_campfire: { type: "minecraft:campfire_cooking", time: 600 },
};

const splitIds = (v) => String(v ?? "").split(",").map((s) => s.trim()).filter(Boolean);
const count = (min, max) => (min === max ? min : { type: "minecraft:uniform", min, max });

/** Resep Studio -> file resep Java. @returns {{files: {path, content}[], errors: string[]}} */
export function javaRecipe(r, ns) {
  const errors = [];
  const files = [];
  if (!ID_RE.test(r.id ?? "")) return { files, errors: ["ID resep tidak valid."] };
  const result = ref(r.resultItem, ns);
  const n = clamp(Math.round(num(r.resultCount, 1)), 1, 64);
  if (!REF_RE.test(result)) return { files, errors: ["Item hasil tidak valid."] };
  const base = `data/${ns}/recipe/${r.id}`;
  if (r.type === "shaped" || r.type === "grid") {
    const size = gridSize(r);
    const src = Array.isArray(r.grid) ? r.grid : [];
    const grid = trimGrid(Array.from({ length: size }, (_, y) => Array.from({ length: size }, (_, x) => src[y]?.[x] || "")));
    if (!grid.length) return { files, errors: ["Pola resep kosong."] };
    const { pattern, key } = toPattern(grid);
    if (r.type === "shaped") {
      files.push({ path: `${base}.json`, content: json({ type: "minecraft:crafting_shaped", category: "misc", pattern, key, result: { id: result, count: n } }) });
    } else {
      const station = STATIONS[r.station] ? r.station : "arcane_table_5";
      files.push({
        path: `data/${ns}/mineadd/grid_recipe/${r.id}.json`,
        content: json({ station: `${ns}:${station}`, size: STATIONS[station].size, pattern, key, result: { id: result, count: n } }),
      });
    }
  } else if (r.type === "shapeless") {
    const ingredients = [];
    for (const line of String(r.ingredients ?? "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean)) {
      const p = parseIngredientLine(line);
      if (!p) continue;
      for (let i = 0; i < p.count; i++) ingredients.push({ item: p.item });
    }
    if (!ingredients.length) errors.push("Bahan kosong.");
    if (ingredients.length > 9) errors.push(`Total bahan ${ingredients.length}, meja crafting maksimal 9.`);
    if (!errors.length) files.push({ path: `${base}.json`, content: json({ type: "minecraft:crafting_shapeless", category: "misc", ingredients, result: { id: result, count: n } }) });
  } else if (r.type === "furnace") {
    const input = ref(r.input);
    if (!REF_RE.test(input)) return { files, errors: ["Bahan tungku tidak valid."] };
    const types = [...new Set((r.furnaceTags ?? ["furnace"]).map((t) => FURNACES[t]).filter(Boolean))];
    for (const f of types) {
      const suffix = types.length > 1 ? `_${f.type.split(":")[1]}` : "";
      files.push({
        path: `${base}${suffix}.json`,
        content: json({ type: f.type, category: "misc", ingredient: { item: input }, result: { id: result }, experience: 0.1, cookingtime: f.time }),
      });
    }
  } else errors.push(`Tipe resep tidak dikenal: ${r.type}`);
  return { files, errors };
}

/** Drop mob ("minecraft:bone 0-2 50%" per baris) -> loot table Java 1.21. */
export function javaLoot(drops) {
  const pools = [];
  for (const line of String(drops ?? "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean)) {
    const d = parseDropLine(line);
    if (!d || !REF_RE.test(d.item)) continue;
    const pool = {
      rolls: 1,
      entries: [
        {
          type: "minecraft:item",
          name: d.item,
          functions: [
            { function: "minecraft:set_count", count: count(d.min, d.max) },
            { function: "minecraft:enchanted_count_increase", enchantment: "minecraft:looting", count: { type: "minecraft:uniform", min: 0, max: 1 } },
          ],
        },
      ],
    };
    if (d.chance < 1) {
      pool.conditions = [
        {
          condition: "minecraft:random_chance_with_enchanted_bonus",
          enchantment: "minecraft:looting",
          unenchanted_chance: +d.chance.toFixed(3),
          enchanted_chance: { type: "minecraft:linear", base: +Math.min(1, d.chance + 0.05).toFixed(3), per_level_above_first: 0.05 },
        },
      ];
    }
    pools.push(pool);
  }
  return { type: "minecraft:entity", pools };
}

/**
 * Semua file Java dari proyek + hasil generateAll (dipakai untuk ikon item, model, tekstur, animasi mob).
 * @returns {{files: {path: string, content: any}[], notes: string[], content: object}}
 */
export function buildJava(project, result) {
  const ns = project.namespace;
  const files = [];
  const notes = [];
  const lang = {};
  const bad = new Set(result.problems.filter((p) => p.errors.length).map((p) => `${p.kind}/${p.id}`));
  const byPath = new Map(result.files.map((f) => [f.path, f.content]));

  // ---------- skill & dunia ----------
  const lists = { skills: [], blocks: [], ores: [], structures: [], biomes: [] };
  for (const [kind, gen] of [["skills", generateSkill], ["worldgen", generateWorld]]) {
    for (const e of project[kind] ?? []) {
      const j = bad.has(`${kind}/${e.id}`) ? null : gen(e, project).java;
      if (!j) continue;
      files.push(...j.files);
      Object.assign(lang, j.lang);
      for (const k of Object.keys(lists)) lists[k].push(...(j[k] ?? []));
    }
  }
  const addSkill = (made) => {
    if (!made || lists.skills.some((s) => s.id === made.json.id)) return made?.json.id;
    lists.skills.push(made.json);
    lang[`skill.${ns}.${made.json.id}`] = langText(made.name);
    return made.json.id;
  };
  const spells = new Map(buildSpells(project.spells ?? { elements: [], shapes: [], classes: [], combos: [], rules: {} }).map((s) => [s.id, s]));
  const hasSkill = (id) => lists.skills.some((s) => s.id === id);

  // ---------- item ----------
  const items = [];
  for (const it of project.items ?? []) {
    if (!ID_RE.test(it.id ?? "") || bad.has(`items/${it.id}`)) continue;
    const g = generateItem(it, project);
    const png = g.files.find((f) => f.path.endsWith(".png"));
    if (png) files.push({ path: `assets/${ns}/textures/item/${it.id}.png`, content: png.content });
    const handheld = it.kind === "wand";
    files.push({ path: `assets/${ns}/models/item/${it.id}.json`, content: json({ parent: handheld ? "minecraft:item/handheld" : "minecraft:item/generated", textures: { layer0: `${ns}:item/${it.id}` } }) });
    lang[`item.${ns}.${it.id}`] = langText(it.name);
    const entry = { id: it.id, kind: it.kind || "material", stack: it.kind === "wand" ? 1 : clamp(Math.round(num(it.stackSize, 64)), 1, 99), glint: Boolean(it.glint), tab: it.category || "items" };
    if (it.kind === "wand" && it.skill) {
      if (hasSkill(it.skill)) entry.skill = it.skill;
      else notes.push(`Tongkat ${it.id}: skill "${it.skill}" tidak ada atau belum benar, jadi tongkatnya tanpa skill.`);
    }
    if (it.kind === "food") {
      entry.food = { nutrition: clamp(Math.round(num(it.nutrition, 4)), 0, 20), saturation: clamp(num(it.saturation, 0.6), 0, 20), alwaysEdible: Boolean(it.canAlwaysEat), eatSeconds: clamp(num(it.useSeconds, 1.6), 0.1, 10) };
    }
    items.push(entry);
  }

  // ---------- resep ----------
  for (const r of project.recipes ?? []) {
    const j = javaRecipe(r, ns);
    if (j.errors.length) notes.push(`Resep ${r.id || "(tanpa id)"} dilewati: ${j.errors.join(" ")}`);
    files.push(...j.files);
  }

  // ---------- mob ----------
  const mobs = [];
  for (const m of project.mobs ?? []) {
    if (!ID_RE.test(m.id ?? "") || bad.has(`mobs/${m.id}`)) continue;
    files.push({ path: `data/${ns}/loot_table/entities/${m.id}.json`, content: json(javaLoot(m.drops)) });
    lang[`entity.${ns}.${m.id}`] = langText(m.name);
    lang[`item.${ns}.${m.id}_spawn_egg`] = `Telur ${langText(m.name)}`;
    // model, tekstur, animasi dari hasil Bedrock (format geometri sama dengan yang dibaca GeckoLib)
    const geo = [...byPath.keys()].find((p) => p.startsWith("resource_pack/models/entity/") && p.endsWith(`/${m.id}.geo.json`)) ?? (byPath.has(`resource_pack/models/entity/${m.id}.geo.json`) ? `resource_pack/models/entity/${m.id}.geo.json` : null);
    const tex = [`resource_pack/textures/entity/${ns}/${m.id}.png`, `resource_pack/textures/entity/${m.id}.png`].find((p) => byPath.has(p));
    const anim = `resource_pack/animations/${m.id}.animation.json`;
    let model = null;
    if (geo && tex) {
      files.push({ path: `assets/${ns}/geo/${m.id}.geo.json`, content: byPath.get(geo) });
      files.push({ path: `assets/${ns}/textures/entity/${m.id}.png`, content: byPath.get(tex) });
      if (byPath.has(anim)) files.push({ path: `assets/${ns}/animations/${m.id}.animation.json`, content: byPath.get(anim) });
      model = { geo: `${ns}:geo/${m.id}.geo.json`, texture: `${ns}:textures/entity/${m.id}.png`, animations: byPath.has(anim) ? `${ns}:animations/${m.id}.animation.json` : null };
    } else notes.push(`Mob ${m.id}: model/tekstur tidak ditemukan, mod akan memakai model sementara.`);
    const skills = (m.skills ?? []).filter(hasSkill);
    const fromSpells = (ids) => ids.filter((id) => spells.has(id)).map((id) => addSkill(spellToSkill(spells.get(id), project.spells, ns)));
    skills.push(...fromSpells(splitIds(m.spells)));
    const breath = m.model === "auto" ? m.autoBreath : m.model === "gen" ? (project.models ?? []).find((x) => x.id === m.modelRef)?.breath : "";
    if (breath && breath !== "none" && BREATHS[breath]) skills.push(addSkill(breathToSkill(breath, m, BREATHS[breath].colors, ns)));
    const phases = new Map();
    const addPhase = (hp, ids) => ids.length && phases.set(hp, [...(phases.get(hp) ?? []), ...ids]);
    for (const p of m.skillPhases ?? []) addPhase(clamp(Math.round(num(p.hp, 50)), 1, 99), [p.skill].filter(hasSkill));
    for (const line of String(m.phases ?? "").split(/\r?\n/)) {
      const p = parsePhaseLine(line);
      if (p) addPhase(Math.round(p.hp * 100), fromSpells(p.spells));
    }
    const lost = [...(m.skills ?? []), ...(m.skillPhases ?? []).map((p) => p.skill)].filter((id) => id && !hasSkill(id));
    if (lost.length) notes.push(`Mob ${m.id}: skill ${[...new Set(lost)].join(", ")} tidak ada atau belum benar, jadi tidak dipakai.`);
    const sp = m.spawn ?? {};
    mobs.push({
      id: m.id,
      rank: m.rank || "biasa",
      health: clamp(Math.round(num(m.health, 20)), 1, 100000),
      attack: clamp(num(m.attack, 4), 0, 10000),
      speed: clamp(num(m.speed, 0.25), 0.05, 2),
      armor: clamp(num(m.armor, 0), 0, 1),
      followRange: clamp(num(m.followRange, 24), 4, 128),
      scale: clamp(num(m.scale, 1), 0.1, 20),
      fireImmune: Boolean(m.fireImmune),
      burnsInDaylight: Boolean(m.burnsInDaylight),
      xp: clamp(Math.round(num(m.xp, 5)), 0, 100000),
      egg: { base: m.eggBase, overlay: m.eggOverlay },
      spawn: sp.natural ? { biomeTag: sp.biomeTag, weight: sp.weight, min: sp.herdMin, max: sp.herdMax, maxLight: sp.maxLight, surface: sp.surface, underground: sp.underground } : null,
      loot: `${ns}:entities/${m.id}`,
      model,
      skills: [...new Set(skills)],
      skillInterval: clamp(Math.round(m.skillIntervalSeconds ? num(m.skillIntervalSeconds, 4) * 20 : num(m.spellIntervalTicks, 80)), 20, 1200),
      phases: [...phases].map(([hp, ids]) => ({ hp, skills: [...new Set(ids)] })),
    });
  }

  for (const code of ["en_us", "id_id"]) files.push({ path: `assets/${ns}/lang/${code}.json`, content: json(lang) });
  const content = { format: JAVA_TARGET.format, minecraft: JAVA_TARGET.minecraft, namespace: ns, items, mobs, ...Object.fromEntries(Object.entries(lists).filter(([, v]) => v.length)) };
  files.push({ path: `data/${ns}/mineadd/content.json`, content: json(content) });

  if (ns === "minecraft") notes.unshift('Namespace "minecraft" ditolak mod. Ganti namespace proyek sebelum mengunduh paket Java.');
  if (ns === "mineadd") notes.push("Namespace \"mineadd\" boleh, tapi id aria, gravewarden, arcane_fx, wand_beginner dilewati mod karena sudah dipakai mod.");
  if ((project.sfx ?? []).length) notes.push("Suara belum ikut: Java hanya menerima .ogg, Studio masih membuat .wav.");
  if ((project.vfx ?? []).length || (project.mobs ?? []).some((m) => m.autoBreath && m.autoBreath !== "none")) notes.push("Partikel dari tab VFX tidak berlaku di Java. Semburan mob diganti skill semburan dengan warna yang sama.");
  if ((project.npcs ?? []).length) notes.push("NPC companion belum ikut ke paket Java.");
  if (lists.ores.length || lists.structures.length || lists.biomes.length) notes.push("Isi dunia hanya muncul di chunk yang belum pernah dibuat. Pakai dunia baru, atau jalan ke daerah yang belum didatangi. Bloknya hilang dari dunia kalau paket ini dilepas, jadi cadangkan dunianya dulu.");
  if (mobs.length || items.length || Object.values(lists).some((l) => l.length)) notes.push("Cara pakai: taruh .zip ini di folder mineadd-studio di folder game (butuh mod Mineadd dan Fabric API; skill dan isi dunia butuh versi mod yang lebih baru dari 0.3.0), lalu buka ulang game.");
  if ((project.recipes ?? []).some((r) => r.type === "grid")) notes.push("Belum dibaca mod: resep grid 5x5/7x7.");
  notes.push("Tag bioma spawn yang tidak dikenal dilaporkan di chat game; \"minecraft:nama_bioma\" juga bisa.");
  return { files, notes, content };
}
