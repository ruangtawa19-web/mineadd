// Jalankan: node --test web/test/generators.test.mjs
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { generateItem } from "../js/gen/item.js";
import { generateNpc, readGeoIdentifier } from "../js/gen/npc.js";
import { generateRecipe, trimGrid } from "../js/gen/recipe.js";
import { generateMob, parseDropLine } from "../js/gen/mob.js";
import { applySpellImport, buildSpells, defaultSpellConfig, extractJson, generateSpellFiles, syncCombos } from "../js/gen/spell.js";
import { pickAnimations } from "../js/gen/visual.js";
import { MODEL_DEFAULTS, TEMPLATES, applyTemplate, buildModel } from "../js/gen/model.js";
import { emptyProject, exportFiles, generateAll, normalizeProject } from "../js/project.js";
import { crc32, makeZip } from "../js/zip.js";

const P = { namespace: "mineadd" };
const fixture = (name) => JSON.parse(readFileSync(new URL(`./fixtures/${name}`, import.meta.url), "utf8"));
const parse = (res, suffix) => JSON.parse(res.files.find((f) => f.path.endsWith(suffix)).content);

test("NPC default dengan id aria sama persis dengan entity Aria buatan tangan di prototipe", () => {
  const res = generateNpc({ id: "aria", name: "Aria", model: "humanoid" }, P);
  assert.deepEqual(res.errors, []);
  assert.deepEqual(parse(res, "entities/companion_aria.json"), fixture("companion_aria.json"));
  assert.deepEqual(parse(res, "companion_aria.entity.json"), fixture("companion_aria.entity.json"));
});

test("NPC: id tidak valid ditolak", () => {
  const res = generateNpc({ id: "Aria Bintang", name: "Aria" }, P);
  assert.ok(res.errors.some((e) => e.includes("ID NPC")));
});

test("NPC: model custom memakai identifier dari .geo.json dan tanpa animasi humanoid", () => {
  const geo = JSON.stringify({ format_version: "1.12.0", "minecraft:geometry": [{ description: { identifier: "geometry.lyra" }, bones: [] }] });
  const res = generateNpc({ id: "lyra", name: "Lyra", model: "custom", geoFile: { name: "lyra.geo.json", text: geo } }, P);
  assert.deepEqual(res.errors, []);
  const rp = parse(res, "companion_lyra.entity.json")["minecraft:client_entity"].description;
  assert.equal(rp.geometry.default, "geometry.lyra");
  assert.equal(rp.animations, undefined);
  assert.ok(res.files.some((f) => f.path === "resource_pack/models/entity/lyra.geo.json"));
});

test("NPC: model custom tanpa file = error", () => {
  const res = generateNpc({ id: "lyra", name: "Lyra", model: "custom" }, P);
  assert.ok(res.errors.some((e) => e.includes(".geo.json")));
});

test("readGeoIdentifier: JSON rusak", () => {
  assert.ok(readGeoIdentifier("{").error);
});

test("NPC: tekstur png ikut jadi file biner", () => {
  const png = "data:image/png;base64," + Buffer.from([137, 80, 78, 71]).toString("base64");
  const res = generateNpc({ id: "aria", name: "Aria", textureFile: { name: "a.png", dataUrl: png } }, P);
  const f = res.files.find((f) => f.path === "resource_pack/textures/entity/mineadd/aria.png");
  assert.deepEqual([...f.content], [137, 80, 78, 71]);
});

test("NPC: data skill jadi modul JS yang valid", async () => {
  const res = generateNpc({ id: "aria", name: 'Aria "Bintang"', skill: { name: "Tombak", damage: 9 } }, P);
  const js = res.files.find((f) => f.path.endsWith("data/companions/aria.js")).content;
  const mod = await import("data:text/javascript," + encodeURIComponent(js));
  assert.equal(mod.COMPANION_ARIA.name, 'Aria "Bintang"');
  assert.equal(mod.COMPANION_ARIA.skill.damage, 9);
  assert.deepEqual(mod.COMPANION_ARIA.skill.sounds, ["mob.evocation_illager.cast_spell", "random.orb"]);
});

test("Item tongkat: stack 1 dan hand_equipped, sama dengan wand_beginner prototipe", () => {
  const res = generateItem({ id: "wand_beginner", name: "Tongkat Pemula", kind: "wand", category: "equipment" }, P);
  const item = parse(res, "items/wand_beginner.json")["minecraft:item"];
  assert.equal(item.components["minecraft:max_stack_size"], 1);
  assert.equal(item.components["minecraft:hand_equipped"], true);
  assert.equal(item.components["minecraft:icon"], "mineadd_wand_beginner");
});

test("Item makanan punya komponen food", () => {
  const res = generateItem({ id: "sup", name: "Sup", kind: "food", nutrition: 8 }, P);
  const c = parse(res, "items/sup.json")["minecraft:item"].components;
  assert.equal(c["minecraft:food"].nutrition, 8);
  assert.equal(c["minecraft:use_animation"], "eat");
});

test("Resep shaped: pola dipotong, key otomatis, namespace minecraft ditambahkan", () => {
  const grid = [
    ["", "", ""],
    ["", "amethyst_shard", ""],
    ["", "stick", ""],
  ];
  const res = generateRecipe({ id: "wand", type: "shaped", grid, resultItem: "wand_beginner" }, P);
  assert.deepEqual(res.errors, []);
  const r = parse(res, "recipes/wand.json")["minecraft:recipe_shaped"];
  assert.deepEqual(r.pattern, ["A", "B"]);
  assert.deepEqual(r.key, { A: { item: "minecraft:amethyst_shard" }, B: { item: "minecraft:stick" } });
  assert.deepEqual(r.result, { item: "mineadd:wand_beginner" });
  assert.deepEqual(r.tags, ["crafting_table"]);
});

test("Resep grid bolong/null dari UI tetap terbaca", () => {
  const grid = [];
  grid[1] = [null, "stick"]; // baris 0 tidak pernah diisi
  const res = generateRecipe({ id: "x", type: "grid", station: "arcane_table_5", grid, resultItem: "a" }, P);
  assert.deepEqual(res.errors, []);
  const viaJson = generateRecipe(JSON.parse(JSON.stringify({ id: "x", type: "shaped", grid, resultItem: "a" })), P);
  assert.deepEqual(viaJson.errors, []);
});

test("Resep shaped kosong = error", () => {
  const res = generateRecipe({ id: "x", type: "shaped", grid: [], resultItem: "a" }, P);
  assert.ok(res.errors.some((e) => e.includes("kosong")));
});

test("Resep grid 7x7 jadi data JS, bukan resep vanilla", async () => {
  const grid = Array.from({ length: 7 }, (_, y) => Array.from({ length: 7 }, (_, x) => (x === y ? "minecraft:diamond" : "")));
  const res = generateRecipe({ id: "pedang", type: "grid", station: "arcane_table_7", grid, resultItem: "pedang", resultCount: 2 }, P);
  assert.deepEqual(res.errors, []);
  const f = res.files[0];
  assert.equal(f.path, "behavior_pack/scripts/data/recipes/pedang.js");
  const mod = await import("data:text/javascript," + encodeURIComponent(f.content));
  assert.equal(mod.default.pattern.length, 7);
  assert.equal(mod.default.result.count, 2);
});

test("Resep shapeless: lebih dari 9 bahan ditolak", () => {
  const res = generateRecipe({ id: "x", type: "shapeless", ingredients: "stick x5\ndiamond x5", resultItem: "a" }, P);
  assert.ok(res.errors.some((e) => e.includes("maksimal 9")));
});

test("Resep furnace", () => {
  const res = generateRecipe({ id: "ingot", type: "furnace", input: "raw_iron", furnaceTags: ["furnace", "blast_furnace"], resultItem: "minecraft:iron_ingot" }, P);
  const r = parse(res, "recipes/ingot.json")["minecraft:recipe_furnace"];
  assert.equal(r.input, "minecraft:raw_iron");
  assert.deepEqual(r.tags, ["furnace", "blast_furnace"]);
});

test("trimGrid membuang pinggiran kosong", () => {
  assert.deepEqual(trimGrid([["", ""], ["", "a:b"]]), [["a:b"]]);
});

test("generateAll: id ganda ditandai, entri error dilewati", () => {
  const p = { ...emptyProject(), items: [{ id: "a", name: "A" }, { id: "a", name: "A2" }, { id: "", name: "" }] };
  const out = generateAll(p);
  assert.equal(out.problems[1].errors.some((e) => e.includes("lebih dari sekali")), true);
  assert.equal(out.files.filter((f) => f.path.startsWith("behavior_pack/items/")).length, 1);
});

test("generateAll: namespace minecraft ditolak", () => {
  assert.ok(generateAll({ ...emptyProject(), namespace: "minecraft" }).projectErrors.length);
});

test("Index: NPC dan resep grid masuk daftar, resep vanilla tidak", async () => {
  const p = {
    ...emptyProject(),
    npcs: [{ id: "lyra", name: "Lyra" }],
    recipes: [
      { id: "a", type: "grid", station: "arcane_table_5", grid: [["minecraft:diamond"]], resultItem: "x" },
      { id: "b", type: "shaped", grid: [["minecraft:stick"]], resultItem: "x" },
    ],
  };
  const out = generateAll(p);
  const ci = out.files.find((f) => f.path.endsWith("data/companions/index.js")).content;
  const ri = out.files.find((f) => f.path.endsWith("data/recipes/index.js")).content;
  assert.match(ci, /import \{ COMPANION_LYRA \} from "\.\/lyra\.js";/);
  assert.match(ci, /COMPANIONS = \[COMPANION_LYRA\]/);
  assert.match(ri, /import r0 from "\.\/a\.js";/);
  assert.doesNotMatch(ri, /b\.js/);
});

test("Kontrak dengan add-on: resep grid hasil generator lolos validasi runtime bedrock", async () => {
  const logic = await import("../../bedrock/behavior_pack/scripts/lib/recipe_logic.js");
  const grid = [["minecraft:diamond", "", "minecraft:diamond"], ["", "minecraft:stick", ""]];
  const res = generateRecipe({ id: "x", type: "grid", station: "arcane_table_7", grid, resultItem: "pedang", resultCount: 1 }, P);
  const mod = await import("data:text/javascript," + encodeURIComponent(res.files[0].content));
  assert.deepEqual(logic.validateRecipe(mod.default), []);
  assert.deepEqual([...logic.requiredItems(mod.default)], [["minecraft:diamond", 2], ["minecraft:stick", 1]]);
});

test("Skala: 3000 NPC + 3000 item diekspor dalam waktu wajar", () => {
  const p = emptyProject();
  for (let i = 0; i < 3000; i++) {
    p.npcs.push({ id: `mob_${i}`, name: `Mob ${i}`, model: "humanoid" });
    p.items.push({ id: `item_${i}`, name: `Item ${i}` });
  }
  const t0 = Date.now();
  const out = generateAll(p);
  const files = exportFiles(p, out);
  const zip = makeZip(files);
  const ms = Date.now() - t0;
  assert.equal(out.files.length, 3000 * 3 + 3000 + 4 + 9 + 66 + 15); // + 4 index + 9 file sihir + 66 partikel sihir (35 json, 30 png, fx.js) + 15 suara sihir (14 wav + sound_definitions)
  assert.ok(zip.length > 0);
  assert.ok(ms < 15000, `terlalu lambat: ${ms} ms`);
});

test("crc32 cocok dengan nilai standar", () => {
  assert.equal(crc32(new TextEncoder().encode("123456789")), 0xcbf43926);
});

// ---------------- mob ----------------

test("Mob: entity, loot table, data; spawn rules hanya kalau spawn alami", () => {
  const r = generateMob({ id: "goblin", name: "Goblin", drops: "minecraft:bone 1-3 50%\nemerald" }, P);
  assert.deepEqual(r.errors, []);
  const paths = r.files.map((f) => f.path);
  assert.ok(paths.includes("behavior_pack/entities/goblin.json"));
  assert.ok(!paths.some((p) => p.includes("spawn_rules")));
  const loot = parse(r, "loot_tables/entities/mineadd/goblin.json");
  assert.equal(loot.pools.length, 2);
  assert.equal(loot.pools[0].conditions[0].chance, 0.5);
  assert.equal(loot.pools[1].entries[0].name, "minecraft:emerald");
  const ent = parse(r, "entities/goblin.json")["minecraft:entity"].components;
  assert.equal(ent["minecraft:loot"].table, "loot_tables/entities/mineadd/goblin.json");
  assert.ok(ent["minecraft:type_family"].family.includes("monster"));
  const r2 = generateMob({ id: "goblin", name: "Goblin", spawn: { natural: true } }, P);
  assert.ok(r2.files.some((f) => f.path === "behavior_pack/spawn_rules/goblin.json"));
});

test("Mob bos punya boss bar dan persistent", () => {
  const c = parse(generateMob({ id: "raja", name: "Raja", rank: "bos" }, P), "entities/raja.json")["minecraft:entity"].components;
  assert.equal(c["minecraft:boss"].should_darken_sky, true);
  assert.ok(c["minecraft:persistent"]);
  assert.equal(c["minecraft:despawn"], undefined);
});

test("Mob: fase dan sihir tak dikenal diberi peringatan", async () => {
  const r = generateMob({ id: "g", name: "G", spells: "ignis.bola.C", phases: "50%: zzz.y.S\n70%: ignis.bola.C" }, P, { spellIds: new Set(["ignis.bola.C"]) });
  assert.ok(r.warnings.some((w) => w.includes("zzz.y.S")));
  const mod = await import("data:text/javascript," + encodeURIComponent(r.files.find((f) => f.path.endsWith("data/mobs/g.js")).content));
  assert.deepEqual(mod.default.phases.map((p) => p.hp), [0.7, 0.5]);
});

test("Mob: baris fase rusak = error", () => {
  assert.ok(generateMob({ id: "g", name: "G", phases: "setengah: a" }, P).errors.length);
});

test("parseDropLine", () => {
  assert.deepEqual(parseDropLine("bone 2-1 25%"), { item: "minecraft:bone", min: 1, max: 2, chance: 0.25 });
  assert.equal(parseDropLine("a b c"), null);
});

test("Animasi Blockbench dipilih dari nama", () => {
  assert.deepEqual(pickAnimations(["animation.x.idle", "animation.x.walk", "animation.x.attack"]), {
    idle: "animation.x.idle",
    walk: "animation.x.walk",
    attack: "animation.x.attack",
  });
  const anim = JSON.stringify({ format_version: "1.8.0", animations: { "animation.lyra.walk": {} } });
  const geo = JSON.stringify({ "minecraft:geometry": [{ description: { identifier: "geometry.lyra" } }] });
  const r = generateMob({ id: "lyra", name: "L", model: "custom", geoFile: { text: geo }, animFile: { text: anim } }, P);
  const d = parse(r, "lyra.entity.json")["minecraft:client_entity"].description;
  assert.equal(d.animations.walk, "animation.lyra.walk");
  assert.deepEqual(d.scripts.animate, [{ walk: "q.modified_move_speed * 4" }]);
});

// ---------------- sihir ----------------

test("Sihir default: 7x10x5 + 21x10x5 = 1400, id unik dan stabil", () => {
  const s = buildSpells(defaultSpellConfig());
  assert.equal(s.length, 1400);
  assert.equal(new Set(s.map((x) => x.id)).size, 1400);
  assert.ok(s.some((x) => x.id === "ignis.bola.C" && x.unlock === null));
  const combo = s.find((x) => x.id === "ignis+aqua.bola.A");
  assert.ok(combo, "elemen gabungan urut sesuai ELEMENTS");
  assert.deepEqual(Object.keys(combo.unlock.hits), ["ignis", "aqua"]);
  assert.equal(combo.recipe.station, "mineadd:meja_racik");
  assert.ok(combo.effect);
});

test("Sihir: override mengganti nilai dan disabled menghapus", () => {
  const cfg = defaultSpellConfig();
  cfg.overrides["ignis.bola.C"] = { name: "Bola Api Kecil", dmg: 99 };
  cfg.overrides["ignis.bola.B"] = { disabled: true };
  const s = buildSpells(cfg);
  assert.equal(s.find((x) => x.id === "ignis.bola.C").dmg, 99);
  assert.equal(s.find((x) => x.id === "ignis.bola.B"), undefined);
});

test("Sihir: file per elemen + combos + index bisa di-import dan isinya cocok", async () => {
  const out = generateSpellFiles(defaultSpellConfig());
  assert.deepEqual(out.errors, []);
  assert.equal(out.files.length, 9);
  const dir = await import("node:fs").then((fs) => fs.mkdtempSync("/tmp/spells-"));
  const { writeFileSync } = await import("node:fs");
  for (const f of out.files) writeFileSync(`${dir}/${f.path.split("/").pop()}`, f.content);
  const idx = await import(`${dir}/index.js`);
  assert.equal(idx.SPELLS.length, 1400);
  assert.equal(idx.ELEMENTS.length, 7);
  assert.equal(idx.COMBOS.length, 21);
  assert.equal(idx.CONFIG.lockedRecipeMul, 3);
});

test("Sihir: syncCombos mengikuti elemen", () => {
  const cfg = defaultSpellConfig();
  cfg.elements.push({ key: "lux", name: "Cahaya", rgb: [1, 1, 1], rune: "mineadd:rune_lux" });
  syncCombos(cfg);
  assert.equal(cfg.combos.length, 28);
  assert.equal(cfg.combos.find((c) => c.a === "ignis" && c.b === "glacies").name, "Kabut Uap");
});

test("Impor jawaban Claude: fence json, override, gabungan, bentuk baru", () => {
  const cfg = defaultSpellConfig();
  const text = 'Ini hasilnya:\n```json\n{"overrides":{"ignis.bola.SS":{"name":"Matahari Kecil","desc":"..."}},"combos":[{"a":"aqua","b":"ignis","name":"Kabut Panas"}],"shapes":[{"key":"meteor","name":"Meteor","kind":"rain"}]}\n```';
  const res = applySpellImport(cfg, text);
  assert.equal(res.error, undefined);
  assert.equal(res.cfg.overrides["ignis.bola.SS"].name, "Matahari Kecil");
  assert.equal(res.cfg.combos.find((c) => c.a === "ignis" && c.b === "aqua").name, "Kabut Panas");
  assert.ok(res.cfg.shapes.some((s) => s.key === "meteor"));
  assert.equal(cfg.shapes.some((s) => s.key === "meteor"), false, "cfg asli tidak berubah");
  assert.ok(applySpellImport(cfg, "bukan json").error);
  assert.ok(applySpellImport(cfg, '{"shapes":[{"key":"x","name":"X","kind":"laser"}]}').error, "kind tak dikenal ditolak");
});

test("extractJson", () => {
  assert.equal(extractJson('a {"x":1} b'), '{"x":1}');
});

test("normalizeProject proyek lama (tanpa mobs/spells) tetap jalan", () => {
  const p = normalizeProject({ namespace: "mineadd", npcs: [] });
  assert.deepEqual(p.mobs, []);
  assert.equal(p.spells.elements.length, 7);
});

test("Ekspor: file sihir di addons/sihir, sisanya di bedrock/", () => {
  const p = emptyProject();
  const files = exportFiles(p, generateAll(p)).map((f) => f.path);
  assert.ok(files.includes("addons/sihir/behavior_pack/scripts/data/spells/index.js"));
  assert.ok(files.includes("bedrock/behavior_pack/scripts/data/mobs/index.js"));
});

test("Dokumen db: projectToDocs -> docsToProject bolak-balik utuh", async () => {
  const { projectToDocs, docsToProject } = await import("../js/store.js");
  const p = normalizeProject({ namespace: "mineadd", npcs: [{ _uid: "b", _order: 1, id: "y" }, { _uid: "a", _order: 0, id: "x" }] });
  p.spells.overrides["ignis.bola.C"] = { name: "Z" };
  const docs = projectToDocs(p);
  assert.ok(docs.has("npcs/a") && docs.has("proj/spells") && docs.has("proj/spell_overrides"));
  assert.equal(docs.get("proj/spells").overrides, undefined, "overrides dipisah dari konfigurasi");
  const back = docsToProject(new Map(JSON.parse(JSON.stringify([...docs]))));
  assert.deepEqual(back.npcs.map((e) => e.id), ["x", "y"]);
  assert.equal(back.spells.overrides["ignis.bola.C"].name, "Z");
});

test("Minta Claude: jawaban diterapkan hanya ke field yang ada & valid", async () => {
  const { applyEntryAnswer } = await import("../js/ask_entry.js");
  const { SCHEMAS } = await import("../js/schema.js");
  const e = { id: "g", name: "G", spawn: { natural: false } };
  const changed = applyEntryAnswer(SCHEMAS.mobs, e, '```json\n{"health": "45", "rank": "dewa", "spawn": {"natural": true}, "hack": 1, "textureFile": "x"}\n```');
  assert.deepEqual(changed.sort(), ["health", "spawn.natural"]);
  assert.equal(e.health, 45);
  assert.equal(e.rank, undefined, "pilihan di luar daftar ditolak");
  assert.equal(e.textureFile, undefined);
});

test("model: semua template x detail menghasilkan geo valid, bone unik, PNG valid", () => {
  for (const t of Object.keys(TEMPLATES)) {
    for (const detail of ["biasa", "tinggi", "bos"]) {
      const spec = applyTemplate({ ...structuredClone(MODEL_DEFAULTS), id: "uji_" + t, name: "Uji" }, t);
      spec.detail = detail;
      const m = buildModel(spec);
      assert.deepEqual(m.errors, [], `${t}/${detail}`);
      const g = m.geo["minecraft:geometry"][0];
      const names = g.bones.map((b) => b.name);
      assert.equal(new Set(names).size, names.length, `bone unik ${t}/${detail}`);
      for (const b of g.bones) if (b.parent) assert.ok(names.includes(b.parent), `parent ada ${t}`);
      for (const b of g.bones) for (const c of b.cubes ?? []) assert.ok(!c.rotation, "kubus tanpa rotasi (gaya kotak)");
      const png = Buffer.from(typeof m.png === "string" ? m.png.split(",")[1] : m.png, typeof m.png === "string" ? "base64" : undefined);
      assert.equal(png.subarray(1, 4).toString(), "PNG");
    }
  }
});

test("mob: model dari generator jadi geo + png + animasi", () => {
  const spec = applyTemplate({ ...structuredClone(MODEL_DEFAULTS), id: "naga_x", name: "Naga" }, "naga");
  const project = { ...emptyProject(), models: [spec] };
  const res = generateMob({ name: "Naga Mob", id: "naga_mob", model: "gen", modelRef: "naga_x" }, project, { models: new Map([["naga_x", spec]]) });
  assert.deepEqual(res.errors, []);
  const paths = res.files.map((f) => f.path);
  assert.ok(paths.some((p) => p.endsWith(".geo.json")));
  assert.ok(paths.some((p) => p.endsWith(".png")));
  const bad = generateMob({ name: "X", id: "x", model: "gen", modelRef: "tidak_ada" }, project, { models: new Map() });
  assert.ok(bad.errors.length > 0);
});

test("vfx: preset & butiran blok jadi partikel Bedrock valid", async () => {
  const { VFX_DEFAULTS, VFX_PRESETS, applyVfxPreset, generateVfx, buildVfx } = await import("../js/gen/vfx.js");
  for (const k of Object.keys(VFX_PRESETS)) {
    const e = applyVfxPreset({ ...structuredClone(VFX_DEFAULTS), id: "fx_" + k }, k);
    const r = generateVfx(e, { namespace: "mineadd" });
    assert.deepEqual(r.errors, [], k);
    const p = JSON.parse(r.files[0].content);
    assert.equal(p.particle_effect.description.identifier, "mineadd:fx_" + k);
    assert.equal(r.files[0].path, `resource_pack/particles/mineadd/fx_${k}.particle.json`);
    assert.equal(Buffer.from(r.files[1].content).subarray(1, 4).toString(), "PNG");
  }
  const blk = generateVfx({ ...VFX_DEFAULTS, id: "batu", texSource: "blok", block: "stone" }, { namespace: "mineadd" });
  assert.equal(blk.files.length, 1, "tekstur blok vanilla tidak ikut diekspor");
  assert.equal(JSON.parse(blk.files[0].content).particle_effect.description.basic_render_parameters.texture, "textures/blocks/stone");
  assert.ok(buildVfx({ ...VFX_DEFAULTS, id: "x", texSource: "blok", block: "gak_ada" }).errors.length);
});

test("mob/NPC baru otomatis punya model kotak-kotak", async () => {
  const { MOB_DEFAULTS } = await import("../js/gen/mob.js");
  const P2 = emptyProject();
  const res = generateMob({ ...structuredClone(MOB_DEFAULTS), id: "goblin", name: "Goblin", autoTemplate: "laba", rank: "bos" }, P2, { models: new Map() });
  assert.deepEqual(res.errors, []);
  assert.ok(res.files.some((f) => f.path.endsWith("goblin.geo.json")));
  const npc = generateNpc({ id: "lyra", name: "Lyra", model: "auto" }, P2, { models: new Map() });
  assert.deepEqual(npc.errors, []);
  assert.ok(npc.files.some((f) => f.path.endsWith(".png")));
});

test("partikel sihir: semua elemen x peran valid, rencana pratinjau tiap bentuk tidak kosong", async () => {
  const fx = await import("../js/gen/spellfx.js");
  const cfg = defaultSpellConfig();
  const files = fx.spellFxFiles(cfg);
  const jsons = files.filter((f) => f.path.endsWith(".particle.json"));
  assert.equal(jsons.length, cfg.elements.length * Object.keys(fx.FX_ROLES).length);
  for (const f of jsons) assert.ok(JSON.parse(f.content).particle_effect.description.identifier.startsWith("mineadd:spell_"));
  assert.ok(files.some((f) => f.path === "addons/sihir/behavior_pack/scripts/data/spells/fx.js"));
  const spells = buildSpells(cfg);
  for (const kind of new Set(spells.map((s) => s.kind))) {
    const s = spells.find((x) => x.kind === kind);
    const p = fx.spellPreviewPlan(s);
    assert.ok(p.plan.length > 0, kind);
    const cache = new Map();
    for (const st of p.plan) assert.deepEqual(fx.planParticle(cache, cfg, st).errors, [], kind);
  }
});

test("sfx: semua preset jadi WAV mono 16-bit valid, sound_definitions benar", async () => {
  const { SFX_DEFAULTS, SFX_PRESETS, applySfxPreset, generateSfx, renderSfx, soundDefinitions } = await import("../js/gen/sfx.js");
  for (const k of Object.keys(SFX_PRESETS)) {
    const e = applySfxPreset({ ...structuredClone(SFX_DEFAULTS), id: "s_" + k, name: k }, k);
    assert.equal(e.id, "s_" + k);
    const r = generateSfx(e, { namespace: "mineadd" });
    assert.deepEqual(r.errors, [], k);
    const wav = Buffer.from(r.files[0].content);
    assert.equal(wav.subarray(0, 4).toString(), "RIFF");
    assert.equal(wav.readUInt16LE(22), 1, "mono");
    assert.equal(wav.readUInt16LE(34), 16);
    const s = renderSfx(e);
    let peak = 0;
    for (const x of s) peak = Math.max(peak, Math.abs(x));
    assert.ok(peak > 0.05 && peak <= 1, `${k} tidak sunyi dan tidak clipping (${peak})`);
  }
  const d = soundDefinitions([{ id: "bola_api", category: "player", pitchVar: 0.1 }], "mineadd");
  assert.deepEqual(d.sound_definitions["mineadd.bola_api"].sounds[0], { name: "sounds/mineadd/bola_api", volume: 1, pitch: [0.9, 1.1] });
});

test("CLI export: dump db dan file proyek menghasilkan file yang sama", async () => {
  const { execFileSync } = await import("node:child_process");
  const { mkdtempSync, writeFileSync, readdirSync } = await import("node:fs");
  const { tmpdir } = await import("node:os");
  const { join } = await import("node:path");
  const { projectToDocs } = await import("../js/store.js");
  const p = emptyProject();
  p.mobs.push({ id: "golem", name: "Golem", _uid: "a1", _order: 0 });
  p.sfx.push({ id: "dor", name: "Dor", _uid: "b1", _order: 0 });
  const dir = mkdtempSync(join(tmpdir(), "mx-"));
  writeFileSync(join(dir, "p.json"), JSON.stringify(p));
  writeFileSync(join(dir, "d.json"), JSON.stringify(Object.fromEntries(projectToDocs(p))));
  const cli = new URL("../tools/export.mjs", import.meta.url).pathname;
  const a = execFileSync("node", [cli, join(dir, "p.json"), join(dir, "A"), "--dry-run"]).toString();
  const b = execFileSync("node", [cli, join(dir, "d.json"), join(dir, "B"), "--dry-run"]).toString();
  assert.equal(a.replace(/exports\/mineadd-generator-project.json\n/, ""), b.replace(/exports\/mineadd-generator-project.json\n/, ""));
  assert.match(a, /bedrock\/behavior_pack\/entities\/golem\.json/);
  assert.match(a, /addons\/sihir\/behavior_pack\/scripts\/data\/spells\/fx\.js/);
});

test("Minta Claude: field dengan options fungsi tidak error", async () => {
  const { entryPrompt, applyEntryAnswer } = await import("../js/ask_entry.js");
  const { SCHEMAS } = await import("../js/schema.js");
  const project = { models: [{ _uid: "m1", id: "naga" }], blocks: [] };
  for (const kind of ["mobs", "npcs", "vfx"]) {
    const prompt = entryPrompt(kind, SCHEMAS[kind], {}, "naga api hitam", "", project);
    assert.match(prompt, /naga api hitam/);
  }
  const entry = { model: "auto" };
  const changed = applyEntryAnswer(SCHEMAS.mobs, entry, '{"name":"Naga Api Hitam","model":"gen","modelRef":"tidak_ada"}', project);
  assert.equal(entry.name, "Naga Api Hitam");
  assert.ok(changed.includes("model"));
  assert.ok(!changed.includes("modelRef"));
});

test("penyimpanan: entri sebelum tersambung digabung tanpa menimpa", async () => {
  const { mergeLocalEntries } = await import("../js/store.js");
  const loaded = { mobs: [{ _uid: "a", name: "lama" }] };
  const local = { mobs: [{ _uid: "a", name: "lokal" }, { _uid: "b", name: "baru" }] };
  assert.equal(mergeLocalEntries(loaded, local), 1);
  assert.deepEqual(loaded.mobs.map((e) => e.name), ["lama", "baru"]);
});
