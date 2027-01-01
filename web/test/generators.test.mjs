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
  assert.equal(out.files.length, 3000 * 3 + 3000 * 2 + 4 + 9 + 66 + 15); // item = json + ikon otomatis; + 4 index + 9 file sihir + 66 partikel sihir (35 json, 30 png, fx.js) + 15 suara sihir (14 wav + sound_definitions)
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
  assert.deepEqual(d.sound_definitions["mineadd.bola_api"].sounds[0], { name: "sounds/mineadd/bola_api", volume: 1 }); // pitch rentang tidak sah di sound_definitions
  assert.equal(typeof (d.sound_definitions["mineadd.bola_api"].sounds[0].pitch ?? 1), "number");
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

test("Buat lengkap: mob naga tanah + item, resep, suara, sihir", async () => {
  const { applyBundle, bundlePrompt } = await import("../js/gen/bundle.js");
  const { emptyProject, generateAll } = await import("../js/project.js");
  const { buildSpells } = await import("../js/gen/spell.js");
  const p = emptyProject();
  p.items.push({ id: "sisik_naga", name: "Sisik lama" });
  const ids = buildSpells(p.spells).map((s) => s.id);
  const prompt = bundlePrompt("mobs", "naga tanah", p, ids);
  assert.match(prompt, /terra/);
  const answer = "```json\n" + JSON.stringify({
    main: { name: "Naga Tanah", id: "naga_tanah", rank: "minibos", health: 300, attack: 12, speed: 0.2, eggBase: "#6b4a2b", eggOverlay: "#3f7a2a", autoTemplate: "naga", personality: "pendendam", hacker: 1 },
    items: [
      { name: "Sisik Naga", id: "sisik_naga", kind: "material", iconShape: "sisik", iconColor: "#7a5a33" },
      { name: "Jantung Bumi", id: "jantung_bumi", kind: "material", iconShape: "hati", iconColor: "#a0522d", glint: true },
    ],
    drops: [{ item: "mineadd:sisik_naga", min: 2, max: 5, chance: 100 }, { item: "jantung_bumi", min: 1, max: 1, chance: 25 }, { item: "minecraft:bone", min: 0, max: 3, chance: 50 }],
    recipes: [
      { id: "zirah_sisik", type: "shaped", grid: [["mineadd:sisik_naga", "", "mineadd:sisik_naga"], ["mineadd:sisik_naga", "mineadd:sisik_naga", "mineadd:sisik_naga"]], resultItem: "minecraft:iron_chestplate", resultCount: 1 },
      { id: "tongkat_bumi", type: "shapeless", ingredients: "jantung_bumi\nminecraft:stick x2", resultItem: "mineadd:jantung_bumi", resultCount: 1 },
    ],
    sounds: { ambient: { name: "Raung naga", preset: "raung", freq: 120 }, hurt: { preset: "bumi" }, death: { preset: "tidak_ada" } },
    spells: ["terra.ledakan.A", "terra.hujan.S", "palsu.bola.C"],
    phases: [{ hp: 40, spells: ["terra.pusaran.SS"] }],
  }) + "\n```";
  const res = applyBundle("mobs", answer, p, new Set(ids));
  const mob = res.main;
  assert.equal(mob.id, "naga_tanah");
  assert.equal(mob.model, "auto");
  assert.equal(mob.autoTemplate, "naga");
  assert.equal(mob.hacker, undefined);
  assert.equal(p.items[1].id, "sisik_naga_2", "id bentrok diberi akhiran");
  // bagian tubuh yang belum ada dropnya dilengkapi; yang sudah ada (sisik, jantung, tulang) tidak dobel
  assert.match(mob.drops, /^mineadd:naga_tanah_daging 1-\d+$/m);
  assert.match(mob.drops, /^mineadd:naga_tanah_taring /m);
  assert.doesNotMatch(mob.drops, /naga_tanah_(sisik|jantung|tulang)/);
  assert.match(mob.drops, /^mineadd:sisik_naga_2 2-5$/m);
  assert.match(mob.drops, /^mineadd:jantung_bumi 1 25%$/m);
  assert.equal(mob.spells, "terra.ledakan.A, terra.hujan.S");
  assert.equal(mob.phases, "40%: terra.pusaran.SS");
  assert.ok(res.notes.some((n) => n.includes("1 sihir")));
  assert.deepEqual([mob.soundAmbient, mob.soundHurt, mob.soundDeath], ["naga_tanah_ambient", "naga_tanah_hurt", "naga_tanah_death"]);
  assert.equal(p.sfx.find((s) => s.id === "naga_tanah_death").preset, "ledakan");
  assert.equal(p.recipes[0].grid[0][0], "mineadd:sisik_naga_2");
  assert.match(p.recipes[1].ingredients, /^mineadd:jantung_bumi\nminecraft:stick x2$/);
  // semuanya bisa diekspor tanpa error
  const out = generateAll(p);
  const bad = out.problems.filter((x) => x.errors.length);
  assert.deepEqual(bad, []);
  const paths = out.files.map((f) => f.path);
  assert.ok(paths.includes("resource_pack/textures/items/jantung_bumi.png"));
  const sounds = JSON.parse(out.files.find((f) => f.path === "resource_pack/sounds.json").content);
  assert.equal(sounds.entity_sounds.entities["mineadd:naga_tanah"].events.hurt, "mineadd.naga_tanah_hurt");
  const loot = JSON.parse(out.files.find((f) => f.path.endsWith("loot_tables/entities/mineadd/naga_tanah.json")).content);
  assert.equal(loot.pools.length, mob.drops.split("\n").length);
});

test("Drop anatomis: naga berarmor jatuhkan bagian tubuh + potongan besi", async () => {
  const { applyAnatomyDrops, anatomyPlan } = await import("../js/gen/anatomy.js");
  const { emptyProject } = await import("../js/project.js");
  const p = emptyProject();
  const mob = { id: "naga_besi", name: "Naga Besi", model: "auto", autoTemplate: "naga_zirah", autoPattern: "sisik", rank: "bos", scale: 2, eggBase: "#555555", eggOverlay: "#aa3322", drops: "minecraft:bone 1-2" };
  const r = applyAnatomyDrops(mob, p);
  const ids = mob.drops.split("\n").map((l) => l.split(" ")[0]);
  for (const k of ["daging", "mata", "jantung", "taring", "tanduk", "cakar", "sisik", "selaput", "duri", "zirah"]) assert.ok(ids.includes(`mineadd:naga_besi_${k}`), k);
  assert.ok(ids.includes("minecraft:iron_nugget") && ids.includes("minecraft:iron_ingot"));
  assert.ok(!ids.includes("mineadd:naga_besi_tulang"), "tulang sudah ada (minecraft:bone)");
  assert.equal(p.items.length, r.items.length);
  assert.equal(p.items.find((i) => i.id === "naga_besi_daging").kind, "food");
  // dijalankan lagi: tidak dobel
  assert.equal(applyAnatomyDrops(mob, p).added.length, 0);
  // slime cuma lendir, golem batu + besi, tanpa daging
  assert.deepEqual(anatomyPlan({ model: "auto", autoTemplate: "slime" }, p).map((d) => d.item), ["minecraft:slime_ball"]);
  assert.ok(!anatomyPlan({ model: "auto", autoTemplate: "golem" }, p).some((d) => d.key === "daging"));
});

test("Model: selaput sayap bidang tipis transparan, zirah, animasi terbang", async () => {
  const { buildModel, MODEL_DEFAULTS, applyTemplate } = await import("../js/gen/model.js");
  const spec = applyTemplate({ ...structuredClone(MODEL_DEFAULTS), id: "naga_z", detail: "tinggi" }, "naga_zirah");
  const m = buildModel(spec);
  assert.deepEqual(m.errors, []);
  const cubes = m.geo["minecraft:geometry"][0].bones.flatMap((b) => b.cubes ?? []);
  const planes = cubes.filter((c) => c.size[1] === 0);
  assert.equal(planes.length, 4, "2 sayap x (bahu + siku)");
  for (const c of planes) assert.deepEqual(Object.keys(c.uv).sort(), ["down", "up"]);
  assert.ok(Object.keys(m.anim.animations).includes("animation.naga_z.fly"));
  assert.ok(m.geo["minecraft:geometry"][0].bones.filter((b) => b.name.startsWith("neck")).length >= 8);
});

test("Buat lengkap: item dan NPC", async () => {
  const { applyBundle } = await import("../js/gen/bundle.js");
  const { emptyProject, generateAll } = await import("../js/project.js");
  const p = emptyProject();
  applyBundle("items", { main: { name: "Pedang Batu Bara", kind: "wand", iconShape: "tongkat", iconColor: "#333333" }, items: [{ name: "Inti Bara", iconShape: "permata" }], recipes: [{ type: "furnace", input: "minecraft:coal_block", resultItem: "inti_bara" }] }, p, new Set());
  assert.deepEqual(p.items.map((i) => i.id), ["inti_bara", "pedang_batu_bara"]);
  assert.equal(p.recipes[0].resultItem, "mineadd:inti_bara");
  const r = applyBundle("npcs", { main: { name: "Penjaga Hutan", autoTemplate: "golem", tameItem: "inti_bara", skill: { name: "Akar", damage: 5 } }, sounds: { hurt: { preset: "pukul" } } }, p, new Set());
  assert.equal(r.main.tameItem, "mineadd:inti_bara");
  assert.equal(r.main.skill.intervalTicks, 100);
  const out = generateAll(p);
  assert.deepEqual(out.problems.filter((x) => x.errors.length), []);
});

test("ikon item otomatis 16x16 dan katalog vanilla", async () => {
  const { itemIcon, ICON_SHAPES } = await import("../js/gen/icon.js");
  for (const [k, v] of Object.entries(ICON_SHAPES)) {
    assert.equal(v.rows.length, 16, k);
    for (const r of v.rows) assert.equal(r.length, 16, `${k}: ${r}`);
  }
  const png = itemIcon("sisik", "#6b4a2b");
  assert.deepEqual([...png.slice(1, 4)].map((c) => String.fromCharCode(c)).join(""), "PNG");
  const { VANILLA_ITEMS, VANILLA_MOBS, VANILLA_PARTICLE_IDS } = await import("../js/data/vanilla_items.js");
  assert.ok(VANILLA_ITEMS.length > 1500 && VANILLA_MOBS.length > 100 && VANILLA_PARTICLE_IDS.length > 100);
  const { allItems, searchItems } = await import("../js/item_picker.js");
  const list = allItems({ namespace: "mineadd", items: [{ id: "sisik_naga", name: "Sisik Naga" }] });
  assert.equal(searchItems(list, "tulang").hits[0].id, "minecraft:bone");
  assert.equal(searchItems(list, "", 10, "own").total, 1);
  assert.ok(searchItems(list, "stone", 500, "block").hits.every((x) => x.block));
});

test("Chat Claude: riwayat, memori, isi form, buat baru", async () => {
  const { chatPrompt, applyChatAnswer } = await import("../js/gen/chat.js");
  const { emptyProject, normalizeProject } = await import("../js/project.js");
  const { SCHEMAS } = await import("../js/schema.js");
  const { projectToDocs, docsToProject } = await import("../js/store.js");
  const p = emptyProject();
  const mob = { id: "goblin", name: "Goblin", health: 20 };
  p.mobs.push(mob);
  const o = (message) => ({ kind: "mobs", kindLabel: "Mob", schema: SCHEMAS.mobs, entry: mob, project: p, message, spellIds: ["terra.bola.C"] });
  let r = applyChatAnswer(o("ingat: sayap naga selalu kelelawar. HP goblin jadi 30"), JSON.stringify({ reply: "Siap", fill: { health: 30 }, create: null, remember: ["Sayap naga selalu seperti kelelawar asli"] }));
  assert.equal(mob.health, 30);
  assert.deepEqual(p.memory, ["Sayap naga selalu seperti kelelawar asli"]);
  assert.equal(p.chat.length, 2);
  const prompt = chatPrompt(o("buat naga"));
  assert.match(prompt, /1\. Sayap naga selalu seperti kelelawar asli/);
  assert.match(prompt, /Zero: ingat: sayap naga/);
  assert.match(prompt, /"main": \{ "name"/);
  r = applyChatAnswer(o("buat naga"), "```json\n" + JSON.stringify({ reply: "Ini nagamu", create: { main: { name: "Naga Kelelawar", autoTemplate: "naga" } }, remember: ["Sayap naga selalu seperti kelelawar asli"], forget: [] }) + "\n```");
  assert.equal(r.created.main.id, "naga_kelelawar");
  assert.equal(p.memory.length, 1, "memori kembar tidak ditambah");
  r = applyChatAnswer(o("lupakan itu"), JSON.stringify({ reply: "Oke", forget: [1] }));
  assert.equal(p.memory.length, 0);
  // jawaban bukan JSON tetap jadi balasan
  r = applyChatAnswer(o("halo"), "Halo juga!");
  assert.equal(r.reply, "Halo juga!");
  // ikut tersimpan & termuat lewat db
  const back = normalizeProject(docsToProject(projectToDocs(p)));
  assert.equal(back.chat.length, 8);
  // tiap mob punya chat sendiri, memori dipakai bersama
  const { chatKey, chatFor } = await import("../js/gen/chat.js");
  const mobB = { id: "orc", name: "Orc", _uid: "u2" };
  p.mobs.push(mobB);
  p.memory = ["Semua naga bersayap kelelawar"];
  const promptB = chatPrompt({ ...o("halo orc"), entry: mobB });
  assert.doesNotMatch(promptB, /HP goblin/);
  assert.match(promptB, /Semua naga bersayap kelelawar/);
  applyChatAnswer({ ...o("halo orc"), entry: mobB }, JSON.stringify({ reply: "Halo dari orc" }));
  assert.equal(chatFor(p, chatKey("mobs", mobB)).length, 2);
  assert.equal(chatFor(p, chatKey("mobs", mob)).length, 8);
});

test("Pola menyala: material emissive, sayap tetap alphatest, render controller sekali", async () => {
  const { emptyProject, generateAll } = await import("../js/project.js");
  const { buildModel, MODEL_DEFAULTS, applyTemplate } = await import("../js/gen/model.js");
  const spec = applyTemplate({ ...structuredClone(MODEL_DEFAULTS), id: "golem_lava", pattern: "batu", glowPattern: "retak", glow: "#ff7a1a" }, "golem");
  const m = buildModel(spec);
  assert.equal(m.glow, true);
  assert.notDeepEqual(m.png, m.gamePng, "pratinjau beda dari tekstur game");
  const p = emptyProject();
  for (const id of ["golem_lava", "naga_api"]) p.mobs.push({ id, name: id, model: "auto", autoTemplate: id === "golem_lava" ? "golem" : "naga", autoGlowPattern: "retak", autoGlow: "#ff7a1a", eggBase: "#333333", eggOverlay: "#ff7a1a" });
  const out = generateAll(p);
  assert.deepEqual(out.projectErrors, []);
  const ent = JSON.parse(out.files.find((f) => f.path === "resource_pack/entity/naga_api.entity.json").content)["minecraft:client_entity"].description;
  assert.deepEqual(ent.materials, { default: "entity_emissive_alpha", wing: "entity_alphatest" });
  assert.deepEqual(ent.render_controllers, ["controller.render.mineadd.studio_glow"]);
  assert.equal(out.files.filter((f) => f.path.includes("studio_glow.render_controllers")).length, 1);
});

test("Serangan banyak + semburan: controller acak, partikel, locator mulut", async () => {
  const { emptyProject, generateAll } = await import("../js/project.js");
  const { buildModel, MODEL_DEFAULTS, applyTemplate } = await import("../js/gen/model.js");
  const m = buildModel(applyTemplate({ ...structuredClone(MODEL_DEFAULTS), id: "naga_x", breath: "api" }, "naga"));
  const names = Object.keys(m.anim.animations).map((n) => n.split(".").pop());
  for (const k of ["attack", "attack_claw", "attack_tail", "attack_stomp", "attack_wing", "attack_breath"]) assert.ok(names.includes(k), k);
  const head = m.geo["minecraft:geometry"][0].bones.find((b) => b.name === "head0");
  assert.ok(head.locators.mouth0);
  assert.ok(m.anim.animations["animation.naga_x.attack_breath"].particle_effects);
  // humanoid: tanpa ekor/sayap -> tidak ada sabet ekor / kepak sayap
  const hu = buildModel(applyTemplate({ ...structuredClone(MODEL_DEFAULTS), id: "orang" }, "humanoid"));
  const hn = Object.keys(hu.anim.animations).join(" ");
  assert.doesNotMatch(hn, /attack_tail|attack_wing|attack_breath/);
  assert.match(hn, /attack_claw/);
  const p = emptyProject();
  for (const id of ["naga_a", "naga_b"]) p.mobs.push({ id, name: id, model: "auto", autoTemplate: "naga", autoBreath: "api", eggBase: "#553322", eggOverlay: "#ffaa00" });
  const out = generateAll(p);
  assert.deepEqual(out.projectErrors, []);
  const ent = JSON.parse(out.files.find((f) => f.path === "resource_pack/entity/naga_a.entity.json").content)["minecraft:client_entity"].description;
  assert.equal(ent.particle_effects.breath, "mineadd:naga_a_breath");
  for (const k of ["breath_in", "breath_b", "breath_c"]) assert.equal(ent.particle_effects[k], `mineadd:naga_a_${k}`);
  assert.ok(ent.scripts.animate.includes("attack_ctrl"));
  const ac = JSON.parse(out.files.find((f) => f.path === "resource_pack/animation_controllers/naga_a.attack.ac.json").content);
  const st = ac.animation_controllers["controller.animation.mineadd.naga_a.attack"].states;
  assert.ok(Object.keys(st).length >= 7);
  assert.ok(out.files.some((f) => f.path === "resource_pack/particles/naga_a_breath.json"));
  // atlas sprite per elemen, satu file walau dua naga
  assert.equal(out.files.filter((f) => f.path === "resource_pack/textures/particle/mineadd_sembur_api.png").length, 1);
  for (const f of out.files.filter((f) => /particles\/naga_a_(breath|semburan)/.test(f.path))) {
    const tex = JSON.parse(f.content).particle_effect.description.basic_render_parameters.texture;
    assert.ok(out.files.some((g) => g.path === `resource_pack/${tex}.png`), `tekstur ${tex} ada`);
  }
});

test("model: tidak ada sisi sebidang yang berkedip (z-fighting) di semua template", async () => {
  const M = await import("../js/gen/model.js");
  const faces = (c) => {
    const inf = c.inflate || 0;
    const [x, y, z] = c.origin.map((v) => v - inf);
    const [w, h, d] = c.size.map((v) => v + 2 * inf);
    return [["x", -1, x, [y, y + h, z, z + d]], ["x", 1, x + w, [y, y + h, z, z + d]], ["y", -1, y, [x, x + w, z, z + d]],
      ["y", 1, y + h, [x, x + w, z, z + d]], ["z", -1, z, [x, x + w, y, y + h]], ["z", 1, z + d, [x, x + w, y, y + h]]];
  };
  const ov = (a, b) => Math.min(a[1], b[1]) - Math.max(a[0], b[0]) > 0.01 && Math.min(a[3], b[3]) - Math.max(a[2], b[2]) > 0.01;
  for (const key of Object.keys(M.TEMPLATES)) {
    const g = M.buildModel(M.applyTemplate({ ...M.MODEL_DEFAULTS, id: "t" }, key)).geo["minecraft:geometry"][0];
    let n = 0;
    for (const b of g.bones) {
      const cs = (b.cubes ?? []).filter((c) => c.size.every((v) => v > 0));
      for (let i = 0; i < cs.length; i++) for (let j = i + 1; j < cs.length; j++)
        for (const fa of faces(cs[i])) for (const fb of faces(cs[j]))
          if (fa[0] === fb[0] && fa[1] === fb[1] && Math.abs(fa[2] - fb[2]) < 1e-3 && ov(fa[3], fb[3])) n++;
    }
    assert.equal(n, 0, `template ${key}: ${n} sisi sebidang`);
  }
});

test("mob: pola serangan dipilih server, damage sinkron animasi, semburan jadi proyektil", () => {
  const r = generateMob({ id: "naga_t", name: "Naga T", model: "auto", autoTemplate: "naga", autoBreath: "es", attack: 10 }, P);
  assert.deepEqual(r.errors, []);
  const ent = JSON.parse(r.files.find((f) => f.path === "behavior_pack/entities/naga_t.json").content)["minecraft:entity"];
  assert.equal(ent.description.properties["mineadd:atk"].client_sync, true);
  assert.equal(ent.components["minecraft:behavior.melee_box_attack"], undefined);
  const groups = Object.values(ent.component_groups);
  const melee = groups.map((g) => g["minecraft:behavior.delayed_attack"]).filter(Boolean);
  assert.ok(melee.length >= 2);
  for (const d of melee) assert.ok(d.hit_delay_pct > 0 && d.hit_delay_pct < 1);
  assert.ok(groups.some((g) => g["minecraft:behavior.knockback_roar"]));
  const shoot = groups.find((g) => g["minecraft:shooter"]);
  assert.equal(shoot["minecraft:shooter"].def, "mineadd:naga_t_semburan");
  const proj = JSON.parse(r.files.find((f) => f.path === "behavior_pack/entities/naga_t_semburan.json").content)["minecraft:entity"];
  assert.equal(proj.components["minecraft:projectile"].on_hit.mob_effect.effect, "slowness");
  assert.ok(r.files.some((f) => f.path === "resource_pack/entity/naga_t_semburan.entity.json"));
  // tiap pilihan acak menukar grup dan menyimpan pilihannya di property
  const pick = ent.events["mineadd:pilih_serangan"].randomize;
  assert.equal(pick.length, groups.length);
  for (const e of pick) assert.equal(typeof e.set_property["mineadd:atk"], "number");
  const ac = r.files.find((f) => f.path.endsWith("naga_t.attack.ac.json")).content;
  assert.match(ac, /q\.property\('mineadd:atk'\)/);
  assert.match(ac, /q\.is_roaring/);
  assert.match(ac, /q\.is_delayed_attacking/);
});

test("Ekspor .mcaddon/.mcpack: manifest valid, BP bergantung ke RP, lang & item_texture ikut, script tidak ikut", async () => {
  const { applyAnatomyDrops } = await import("../js/gen/anatomy.js");
  const { buildPacks, mcaddonBytes, mcpackBytes, stableUuid, packVersion } = await import("../js/pack.js");
  const p = emptyProject();
  const mob = { id: "naga_besi", name: "Naga Besi", model: "auto", autoTemplate: "naga_zirah", rank: "bos", health: 200, attack: 10, speed: 0.25, eggBase: "#555555", eggOverlay: "#aa3322", drops: "minecraft:bone 1-2" };
  applyAnatomyDrops(mob, p);
  p.mobs.push(mob);
  const out = generateAll(p);
  assert.deepEqual(out.problems.filter((x) => x.errors.length), []);
  const packs = buildPacks(p, out, new Date(Date.UTC(2026, 11, 11, 12)));
  const bpm = JSON.parse(packs.bp[0].content), rpm = JSON.parse(packs.rp[0].content);
  assert.equal(packs.bp[0].path, "manifest.json");
  assert.equal(bpm.modules[0].type, "data");
  assert.equal(rpm.modules[0].type, "resources");
  assert.equal(bpm.dependencies[0].uuid, rpm.header.uuid);
  assert.deepEqual(bpm.dependencies[0].version, rpm.header.version);
  const uu = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/;
  for (const u of [bpm.header.uuid, bpm.modules[0].uuid, rpm.header.uuid, rpm.modules[0].uuid]) assert.match(u, uu);
  assert.equal(new Set([bpm.header.uuid, bpm.modules[0].uuid, rpm.header.uuid, rpm.modules[0].uuid]).size, 4);
  assert.equal(stableUuid("mineadd/bp"), bpm.header.uuid, "UUID tetap antar ekspor");
  const v1 = packVersion(new Date(Date.UTC(2026, 11, 11, 12))), v2 = packVersion(new Date(Date.UTC(2026, 11, 11, 12, 5)));
  assert.ok(v2[1] > v1[1] || (v2[1] === v1[1] && v2[2] > v1[2]), "versi naik");
  const rpPaths = packs.rp.map((f) => f.path);
  assert.ok(rpPaths.includes("texts/en_US.lang") && rpPaths.includes("texts/languages.json"));
  assert.match(packs.rp.find((f) => f.path === "texts/en_US.lang").content, /^entity\.mineadd:naga_besi\.name=Naga Besi$/m);
  const itex = JSON.parse(packs.rp.find((f) => f.path === "textures/item_texture.json").content);
  assert.equal(itex.texture_name, "atlas.items");
  assert.ok(Object.keys(itex.texture_data).length >= p.items.length);
  assert.ok(packs.bp.some((f) => f.path === "entities/naga_besi.json" || f.path.startsWith("entities/")));
  assert.ok(!packs.bp.some((f) => f.path.startsWith("scripts/")), "script data tidak ikut");
  // zip: .mcaddon berisi 2 folder dengan manifest masing-masing; .mcpack manifest di akar
  const names = (bytes) => {
    const dec = new TextDecoder(), v = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength), r = [];
    for (let i = 0; i + 4 <= bytes.length; i++) if (v.getUint32(i, true) === 0x02014b50) { const n = v.getUint16(i + 28, true); r.push(dec.decode(bytes.subarray(i + 46, i + 46 + n))); i += 45 + n; }
    return r;
  };
  const add = names(mcaddonBytes(p, packs));
  assert.ok(add.includes("mineadd_BP/manifest.json") && add.includes("mineadd_RP/manifest.json"));
  assert.ok(names(mcpackBytes(packs, "rp")).includes("manifest.json"));
});

test("Template kraken: mantel bertingkat miring + 8 tentakel menyebar di tanah", () => {
  const m = applyTemplate({ ...MODEL_DEFAULTS, id: "kraken", name: "Kraken", detail: "tinggi" }, "kraken");
  assert.equal(m.pattern, "kontur");
  const r = buildModel(m);
  assert.deepEqual(r.errors, []);
  const bones = r.geo["minecraft:geometry"][0].bones;
  const mantle = bones.filter((b) => /^mantle\d$/.test(b.name));
  assert.equal(mantle.length, 4);
  assert.ok(mantle.every((b) => b.rotation?.[0] > 0), "mantel miring ke belakang");
  const roots = bones.filter((b) => /^tent\d+_0$/.test(b.name));
  assert.equal(roots.length, 8);
  // menyebar: arah (yaw) tiap tentakel berbeda, dan semuanya dekat tanah (bukan menggantung)
  assert.equal(new Set(roots.map((b) => b.rotation?.[1])).size, 8);
  assert.ok(roots.every((b) => b.pivot[1] <= 4));
});

test("Hiasan bebas: chat bisa menambah kristal es di ekor (parts tetap array) dan model menempelkannya", async () => {
  const { applyEntryAnswer } = await import("../js/ask_entry.js");
  const { SCHEMAS } = await import("../js/schema.js");
  const { autoModelSpec } = await import("../js/gen/model.js");
  const mob = { id: "naga_es", name: "Naga Es", model: "auto", autoTemplate: "naga", eggBase: "#8b2a1a", eggOverlay: "#f0a020" };
  const ans = JSON.stringify({ autoParts: [{ type: "hiasan", on: "ekor", shape: "kristal", count: 5, w: 3, h: 8, d: 3, color: "#9fe8ff", glow: true }, { type: "palsu" }] });
  const changed = applyEntryAnswer(SCHEMAS.mobs, mob, ans, emptyProject());
  assert.deepEqual(changed, ["autoParts"]);
  assert.ok(Array.isArray(mob.autoParts) && mob.autoParts.length === 1, "array, bagian tak dikenal dibuang");
  const spec = autoModelSpec(mob);
  const r = buildModel(spec);
  assert.deepEqual(r.errors, []);
  const bones = r.geo["minecraft:geometry"][0].bones;
  const decor = bones.filter((b) => /^decor0_\d+$/.test(b.name));
  assert.equal(decor.length, 5);
  assert.ok(decor.every((b) => /^tail/.test(b.parent)), "menempel di ruas ekor");
  assert.ok(r.glow, "kristal menyala -> material emissive");
});

test("Variasi bentuk naga: tiap ID beda, pilihan eksplisit dipakai, item kategori aneh jadi items", async () => {
  const { autoModelSpec, pickShape, SHAPE_OPTIONS } = await import("../js/gen/model.js");
  const ids = ["naga_kristal_es", "naga_inferno_kuno", "naga_tanah", "naga_besi", "naga_hitam", "naga_angin"];
  const sigs = new Set(ids.map((id) => JSON.stringify(pickShape({ id }))));
  assert.ok(sigs.size >= 5, "ID berbeda -> bentuk berbeda");
  assert.deepEqual(pickShape({ id: "x" }), pickShape({ id: "x" }), "tetap untuk ID sama");
  const mob = { id: "naga_x", model: "auto", autoTemplate: "naga", autoDetail: "tinggi", autoHorn: "rusa", autoTailTip: "gada", autoBuild: "ular" };
  const spec = autoModelSpec(mob);
  assert.equal(spec.hornStyle, "rusa");
  assert.equal(spec.tailTip, "gada");
  const bones = buildModel(spec).geo["minecraft:geometry"][0].bones;
  const tipCubes = (m) => buildModel(autoModelSpec(m)).geo["minecraft:geometry"][0].bones.find((b) => b.name === "tail0_11").cubes.length;
  assert.ok(tipCubes(mob) >= tipCubes({ ...mob, autoTailTip: "runcing" }) + 5, "ujung ekor gada = balok + duri");
  assert.equal(bones.filter((b) => /^tail0_/.test(b.name)).length, 12, "badan ular = ekor 12 ruas");
  for (const [k, def] of Object.entries(SHAPE_OPTIONS)) assert.ok(Object.keys(def.opts).length >= 4, k);
  const { generateItem } = await import("../js/gen/item.js");
  const files = generateItem({ id: "daging", name: "Daging", kind: "food", category: "food" }, { namespace: "mineadd" });
  const bp = (files.files ?? files).find((f) => f.path.includes("behavior_pack/items/"));
  assert.equal(JSON.parse(bp.content)["minecraft:item"].description.menu_category.category, "items");
});

test("Variasi bentuk untuk semua template (bukan hanya naga) + tanpa sisi sebidang", async () => {
  const { autoModelSpec, pickShape, TEMPLATES, TEMPLATE_SHAPES } = await import("../js/gen/model.js");
  for (const t of Object.keys(TEMPLATES)) assert.ok(TEMPLATE_SHAPES[t], `template ${t} punya variasi`);
  // hewan: 12 ID harus menghasilkan banyak bentuk berbeda
  const sig = new Set(Array.from({ length: 12 }, (_, i) => JSON.stringify(pickShape({ id: `serigala_${i}` }, "hewan"))));
  assert.ok(sig.size >= 9);
  // humanoid dgn tanduk iblis & telinga runcing -> ada bone tanduk & kubus telinga
  const spec = autoModelSpec({ id: "iblis", model: "auto", autoTemplate: "humanoid", autoHorn: "iblis", autoEars: "runcing" });
  const bones = buildModel(spec).geo["minecraft:geometry"][0].bones;
  assert.ok(bones.some((b) => /^horn0_/.test(b.name)), "tanduk ditambahkan");
  const coplanar = (geo) => {
    const faces = (c) => { const i = c.inflate || 0; const [x, y, z] = c.origin.map((v) => v - i), [w, h, d] = c.size.map((v) => v + 2 * i);
      return [["x", -1, x, [y, y + h, z, z + d]], ["x", 1, x + w, [y, y + h, z, z + d]], ["y", -1, y, [x, x + w, z, z + d]], ["y", 1, y + h, [x, x + w, z, z + d]], ["z", -1, z, [x, x + w, y, y + h]], ["z", 1, z + d, [x, x + w, y, y + h]]]; };
    const ov = (a, b) => Math.min(a[1], b[1]) - Math.max(a[0], b[0]) > 0.01 && Math.min(a[3], b[3]) - Math.max(a[2], b[2]) > 0.01;
    let n = 0;
    for (const b of geo["minecraft:geometry"][0].bones) { const cs = (b.cubes ?? []).filter((c) => c.size.every(Boolean));
      for (let i = 0; i < cs.length; i++) for (let j = i + 1; j < cs.length; j++) for (const fa of faces(cs[i])) for (const fb of faces(cs[j]))
        if (fa[0] === fb[0] && fa[1] === fb[1] && Math.abs(fa[2] - fb[2]) < 0.001 && ov(fa[3], fb[3])) n++; }
    return n;
  };
  const tpls = Object.keys(TEMPLATES);
  for (let i = 0; i < 120; i++) {
    const m = { id: `acak${i}`, model: "auto", autoTemplate: tpls[i % tpls.length], autoDetail: ["biasa", "tinggi", "bos"][i % 3] };
    assert.equal(coplanar(buildModel(autoModelSpec(m)).geo), 0, `sebidang pada ${m.id} ${m.autoTemplate}`);
  }
});

test("Ekspor mod Java 1.21.1: resep, loot, bahasa, item, model mob, content.json", async () => {
  const { buildJava, javaLoot, javaRecipe } = await import("../js/java.js");
  const p = emptyProject();
  p.items.push({ id: "sisik", name: "Sisik", kind: "material", iconShape: "sisik", iconColor: "#8fd3f4", iconColor2: "#2c2f6b" });
  p.items.push({ id: "daging", name: "Daging", kind: "food", nutrition: 6, saturation: 1.2, iconShape: "daging", iconColor: "#b5473a", iconColor2: "#e8a090" });
  p.recipes.push({ id: "r1", type: "shaped", grid: [["", "mineadd:sisik", ""], ["", "minecraft:stick", ""]], resultItem: "minecraft:diamond_sword", resultCount: 1 });
  p.recipes.push({ id: "r2", type: "furnace", input: "mineadd:daging", furnaceTags: ["furnace", "smoker", "campfire"], resultItem: "minecraft:cooked_beef" });
  p.recipes.push({ id: "r3", type: "shapeless", ingredients: "minecraft:stick x2\nmineadd:sisik", resultItem: "minecraft:arrow", resultCount: 4 });
  p.mobs.push({ id: "naga", name: "Naga", model: "auto", autoTemplate: "naga", eggBase: "#8b2a1a", eggOverlay: "#f0a020", drops: "minecraft:bone 1-3\nmineadd:sisik 1 50%" });
  const r = generateAll(p);
  const j = buildJava(p, r);
  const get = (path) => { const f = j.files.find((x) => x.path === path); assert.ok(f, `ada ${path}`); return f.content; };
  const shaped = JSON.parse(get("data/mineadd/recipe/r1.json"));
  assert.equal(shaped.type, "minecraft:crafting_shaped");
  assert.deepEqual(shaped.result, { id: "minecraft:diamond_sword", count: 1 });
  assert.deepEqual(shaped.pattern, ["A", "B"]);
  assert.equal(JSON.parse(get("data/mineadd/recipe/r2_smelting.json")).cookingtime, 200);
  assert.equal(JSON.parse(get("data/mineadd/recipe/r2_smoking.json")).type, "minecraft:smoking");
  assert.equal(JSON.parse(get("data/mineadd/recipe/r2_campfire_cooking.json")).type, "minecraft:campfire_cooking");
  assert.equal(JSON.parse(get("data/mineadd/recipe/r3.json")).ingredients.length, 3);
  const loot = JSON.parse(get("data/mineadd/loot_table/entities/naga.json"));
  assert.equal(loot.type, "minecraft:entity");
  assert.equal(loot.pools[1].conditions[0].condition, "minecraft:random_chance_with_enchanted_bonus");
  const lang = JSON.parse(get("assets/mineadd/lang/id_id.json"));
  assert.equal(lang["item.mineadd.sisik"], "Sisik");
  assert.equal(lang["entity.mineadd.naga"], "Naga");
  assert.equal(JSON.parse(get("assets/mineadd/models/item/sisik.json")).parent, "minecraft:item/generated");
  get("assets/mineadd/textures/item/sisik.png");
  assert.ok(JSON.parse(get("assets/mineadd/geo/naga.geo.json"))["minecraft:geometry"]);
  get("assets/mineadd/textures/entity/naga.png");
  get("assets/mineadd/animations/naga.animation.json");
  const content = JSON.parse(get("data/mineadd/mineadd/content.json"));
  assert.equal(content.items.length, 2);
  assert.equal(content.items[1].food.nutrition, 6);
  assert.equal(content.mobs[0].model.geo, "mineadd:geo/naga.geo.json");
  assert.equal(javaRecipe({ id: "x", type: "shapeless", ingredients: "minecraft:stick x10", resultItem: "minecraft:arrow" }, "mineadd").errors.length, 1);
  assert.equal(javaLoot("minecraft:bone 2").pools[0].entries[0].functions[0].count, 2);
  assert.ok(j.notes.some((n) => /mineadd-studio/.test(n)));
  assert.ok(!j.notes.some((n) => /ditolak/.test(n)));
});

test("Shader: semua gaya menghasilkan paket lengkap, include ketemu, pilihan dalam game memuat nilainya", async () => {
  const S = await import("../js/gen/shader.js");
  for (const key of Object.keys(S.SHADER_PRESETS)) {
    const e = { ...S.SHADER_DEFAULTS, id: "uji", name: "Uji", fog: 9 };
    S.applyShaderPreset(e, key);
    assert.equal(e.name, "Uji");
    const res = S.generateShader(e);
    assert.deepEqual(res.errors, []);
    const files = Object.fromEntries(S.shaderFiles(e).map((f) => [f.path.replace("shaders/", ""), f.content]));
    for (const [path, text] of Object.entries(files)) if (/\.[vf]sh$/.test(path)) assert.ok(!S.resolveIncludes(text, files).includes("#include"), path);
    assert.equal("world0/shadow.fsh" in files, e.shadows);
    assert.ok(!("world1/shadow.fsh" in files), "Nether tidak punya matahari");
    for (const [, name, now, list] of files["lib/settings.glsl"].matchAll(/^#define (\w+) (\S+) \/\/\[(.*)\]$/gm)) assert.ok(list.split(" ").includes(now), `${name} ${now}`);
    // Setiap pilihan di menu dalam game harus benar-benar ada di settings.glsl.
    for (const [, names] of files["shaders.properties"].matchAll(/^screen\.\w+=(.*)$/gm)) for (const n of names.split(" ")) assert.match(files["lib/settings.glsl"], new RegExp(`\\b${n}\\b`));
  }
  assert.match(S.generateShader({ id: "A b", name: "" }).errors.join(" "), /Nama.*ID/);
  assert.ok(S.settingsGlsl({ fog: 99, warmth: "rusak", skyTop: "x" }).includes("#define FOG 5.0 "));
});

test("Shader ikut disimpan bersama proyek dan tidak masuk paket Bedrock", () => {
  const p = normalizeProject({ shaders: [{ id: "uji", name: "Uji" }] });
  assert.equal(p.shaders.length, 1);
  assert.deepEqual(normalizeProject({}).shaders, []);
  const res = generateAll(p);
  assert.ok(res.files.filter((f) => f.path.startsWith("shaderpacks/")).every((f) => f.root));
});
