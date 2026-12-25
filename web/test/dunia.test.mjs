// Jalankan: node --test web/test/dunia.test.mjs
import assert from "node:assert/strict";
import { test } from "node:test";
import { applyEntryAnswer } from "../js/ask_entry.js";
import { blockError, parseState } from "../js/gen/blocks.js";
import { SKILL_DEFAULTS, SKILL_KINDS, SKILL_PRESETS, applySkillPreset, generateSkill } from "../js/gen/skill.js";
import { BUILDINGS, STYLES, buildStructure } from "../js/gen/voxel.js";
import { WORLD_DEFAULTS, WORLD_PRESETS, applyWorldPreset, biomeScene, generateWorld } from "../js/gen/world.js";
import { buildJava } from "../js/java.js";
import { emptyProject, generateAll, normalizeProject } from "../js/project.js";
import { SCHEMAS } from "../js/schema.js";
import { contoh } from "./contoh.mjs";

const P = { ...emptyProject(), namespace: "uji" };
const export_ = (p) => buildJava(p, generateAll(p));
const world = (o) => generateWorld({ ...WORLD_DEFAULTS, id: "x", name: "X", ...o }, P);
const skill = (o) => generateSkill({ ...SKILL_DEFAULTS, id: "x", name: "X", ...o }, P);

test("Semua contoh lolos tanpa error dan semua yang dirujuk ikut dikirim", () => {
  const p = contoh();
  const r = generateAll(p);
  assert.deepEqual(r.problems.filter((x) => x.errors.length), []);
  assert.deepEqual(r.projectErrors, []);
  const { files, content } = buildJava(p, r);
  const paths = new Set(files.map((f) => f.path));
  assert.equal(paths.size, files.length, "tidak ada path kembar");
  assert.equal(content.skills.length, Object.keys(SKILL_PRESETS).length + 1, "ditambah semburan bos");
  assert.deepEqual(new Set(content.skills.map((s) => s.kind)), new Set(Object.keys(SKILL_KINDS)));
  for (const b of content.blocks) assert.ok(paths.has(`assets/contoh/textures/block/${b.id}.png`), b.id);
  for (const s of content.structures) for (const v of s.variants) assert.ok(paths.has(`data/contoh/mineadd/structure/${v}.json`), v);
  const lang = JSON.parse(files.find((f) => f.path.endsWith("id_id.json")).content);
  for (const s of content.skills) assert.ok(lang[`skill.contoh.${s.id}`], s.id);
  for (const b of content.biomes) assert.ok(lang[`biome.contoh.${b.id}`], b.id);
  const boss = content.mobs[0];
  assert.deepEqual(boss.skills, ["bola_api", "hentakan_bumi", "semburan_raja"]);
  assert.deepEqual(boss.phases, [{ hp: 50, skills: ["hujan_meteor"] }]);
  assert.equal(boss.skillInterval, 60);
});

test("Hasil Bedrock tidak berubah karena tab Skill dan Dunia", () => {
  const p = contoh();
  const with_ = generateAll(p).files.map((f) => f.path);
  const without = generateAll({ ...p, skills: [], worldgen: [] }).files.map((f) => f.path);
  assert.deepEqual(with_, without);
});

test("Bangunan: semua bentuk x bahan x ukuran muat di batas 48 blok dan memakai blok yang ada", () => {
  for (const template of Object.keys(BUILDINGS)) for (const style of Object.keys(STYLES)) for (const size of [5, 21, 41]) for (const floors of [1, 8]) {
    const b = buildStructure({ ...WORLD_DEFAULTS, template, style, size, floors, worn: 50 }, 1);
    assert.ok(Math.max(...b.size) <= 48, `${template} ${style} ${size}/${floors}: ${b.size}`);
    for (const s of new Set(b.blocks.values())) assert.equal(blockError(parseState(s).id, P), "", `${template} ${style}`);
    for (const e of b.extra) assert.ok(e.at.every((v, i) => v >= 0 && v < b.size[i]), `${template}: ${e.kind} di luar bangunan`);
  }
});

test("Ore: jarang jadi rarity, ketinggian terbalik dirapikan, blok yang ada tidak dibuat ulang", () => {
  const rare = world({ type: "ore", perChunk: 0.25, minY: 50, maxY: -20 }).java;
  assert.equal(rare.ores[0].rarity, 4);
  assert.deepEqual([rare.ores[0].minY, rare.ores[0].maxY], [-20, 50]);
  assert.deepEqual(rare.blocks.map((b) => b.id), ["x", "deepslate_x"]);
  const more = world({ type: "ore", sourceBlock: "minecraft:diamond_ore" }).java;
  assert.equal(more.blocks, undefined);
  assert.equal(more.ores[0].deepslate, "minecraft:deepslate_diamond_ore");
  assert.equal(world({ type: "ore", dimension: "nether" }).java.blocks[0].base, "netherrack");
  assert.match(world({ type: "ore", dimension: "nether" }).warnings.join(" "), /ditutup/);
});

test("Kesalahan isian ditolak dengan pesan, bukan diteruskan ke game", () => {
  assert.match(world({ type: "ore", sourceBlock: "minecraft:tidak_ada" }).errors[0], /tidak ada/);
  assert.match(world({ type: "bioma", hosts: [] }).errors[0], /minimal satu bioma/);
  assert.match(world({ type: "bioma", mobs: [{ mob: "uji:hantu" }] }).errors[0], /belum ada di tab Mob/);
  assert.match(world({ type: "struktur", source: "file" }).errors[0], /\.nbt/);
  assert.match(world({ type: "struktur", source: "file", nbtFile: { dataUrl: "data:;base64,AAAA" } }).errors[0], /bukan struktur Java/);
  assert.match(skill({ kind: "summon" }).errors[0], /makhluk yang dipanggil/);
  assert.match(skill({ effect: "fatal_poison" }).errors[0], /tidak ada di Minecraft Java/);
  assert.match(skill({ id: "Bola Api" }).errors[0], /ID skill/);
});

test("Skill yang hilang atau salah tidak ikut terpasang di mob dan tongkat, dan dilaporkan", () => {
  const p = { ...emptyProject(), namespace: "uji" };
  p.skills.push({ ...SKILL_DEFAULTS, id: "rusak", name: "Rusak", kind: "summon" });
  p.mobs.push({ id: "m", name: "M", model: "humanoid", skills: ["rusak"], skillPhases: [{ hp: 30, skill: "hilang" }] });
  p.items.push({ id: "t", name: "T", kind: "wand", skill: "rusak" });
  const { content, notes } = export_(p);
  assert.deepEqual([content.mobs[0].skills, content.mobs[0].phases, content.items[0].skill], [[], [], undefined]);
  assert.ok(notes.some((n) => n.includes("rusak, hilang")) && notes.some((n) => n.includes("Tongkat t")));
});

test("Sihir lama di mob diubah jadi skill, termasuk fasenya", () => {
  const p = { ...emptyProject(), namespace: "uji" };
  p.mobs.push({ id: "m", name: "M", model: "humanoid", spells: "ignis.bola.C", phases: "50%: glacies.semburan.B" });
  const { content } = export_(p);
  assert.deepEqual(content.mobs[0].skills, ["sihir_ignis_bola_c"]);
  assert.deepEqual(content.mobs[0].phases, [{ hp: 50, skills: ["sihir_glacies_semburan_b"] }]);
  assert.deepEqual(content.skills.map((s) => s.kind), ["projectile", "cone"]);
});

test("Ganti contoh: nama yang diketik sendiri tetap, sisa contoh lama hilang", () => {
  const a = applySkillPreset(applySkillPreset({ ...SKILL_DEFAULTS }, "bola_api"), "sinar_es");
  assert.deepEqual([a.name, a.id, a.fire], ["Sinar Es", "sinar_es", 0]);
  const b = applySkillPreset({ ...applySkillPreset({ ...SKILL_DEFAULTS }, "bola_api"), name: "Punyaku", id: "punyaku" }, "sinar_es");
  assert.deepEqual([b.name, b.id], ["Punyaku", "punyaku"]);
  const w = applyWorldPreset(applyWorldPreset({ ...structuredClone(WORLD_DEFAULTS), type: "bioma" }, "lava"), "sakura_ungu");
  assert.deepEqual([w.name, w.rain, w.rocks.length], ["Hutan Senja", true, 0]);
  w.trees[0].height = 29;
  assert.notEqual(WORLD_PRESETS.bioma.sakura_ungu.v.trees[0].height, 29, "contoh tidak ikut berubah");
});

test("Pratinjau bioma tidak rusak oleh angka kosong", () => {
  const s = biomeScene({ ...WORLD_DEFAULTS, trees: [{ shape: "raksasa", height: "", radius: "", count: "" }], plants: [{ block: "" }], rocks: [{}] }, 2);
  assert.ok(s.blocks.size > 500 && s.size.every(Number.isFinite));
});

test("Proyek lama tanpa tab baru tetap terbuka; jawaban Claude untuk daftar dibersihkan", () => {
  const old = normalizeProject({ namespace: "lama", mobs: [{ id: "m", name: "M" }] });
  assert.deepEqual([old.skills, old.worldgen], [[], []]);
  const e = { ...structuredClone(WORLD_DEFAULTS), type: "bioma" };
  applyEntryAnswer(SCHEMAS.worldgen, e, JSON.stringify({ trees: [{ shape: "aneh", height: 900, jahat: 1 }], hosts: ["plains", "bulan"] }), P);
  assert.deepEqual(e.hosts, ["plains"]);
  assert.deepEqual([e.trees[0].shape, e.trees[0].height, e.trees[0].jahat], ["bulat", 30, undefined]);
});
