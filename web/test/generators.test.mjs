// Jalankan: node --test web/test/
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { generateItem } from "../js/gen/item.js";
import { generateNpc, readGeoIdentifier } from "../js/gen/npc.js";
import { generateRecipe, trimGrid } from "../js/gen/recipe.js";
import { emptyProject, exportFiles, generateAll } from "../js/project.js";
import { crc32, makeZip } from "../js/zip.js";

const P = { namespace: "mineadd" };
const fixture = (name) => JSON.parse(readFileSync(new URL(`./fixtures/${name}`, import.meta.url), "utf8"));
const parse = (res, suffix) => JSON.parse(res.files.find((f) => f.path.endsWith(suffix)).content);

test("NPC default dengan id aria sama persis dengan entity Aria buatan tangan di prototipe", () => {
  const res = generateNpc({ id: "aria", name: "Aria" }, P);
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
    p.npcs.push({ id: `mob_${i}`, name: `Mob ${i}` });
    p.items.push({ id: `item_${i}`, name: `Item ${i}` });
  }
  const t0 = Date.now();
  const out = generateAll(p);
  const files = exportFiles(p, out);
  const zip = makeZip(files);
  const ms = Date.now() - t0;
  assert.equal(out.files.length, 3000 * 3 + 3000 + 2);
  assert.ok(zip.length > 0);
  assert.ok(ms < 15000, `terlalu lambat: ${ms} ms`);
});

test("crc32 cocok dengan nilai standar", () => {
  assert.equal(crc32(new TextEncoder().encode("123456789")), 0xcbf43926);
});
