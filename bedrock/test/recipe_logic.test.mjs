// Jalankan: node --test bedrock/test/
import assert from "node:assert/strict";
import { test } from "node:test";
import { missingItems, planConsume, requiredItems, validateRecipe } from "../behavior_pack/scripts/lib/recipe_logic.js";

const recipe = {
  id: "mineadd:x",
  station: "arcane_table_5",
  size: 5,
  pattern: ["A A", " B ", "AAA"],
  key: { A: { item: "minecraft:iron_ingot" }, B: { item: "minecraft:diamond" } },
  result: { item: "mineadd:x", count: 1 },
};

test("requiredItems menghitung bahan dari pola", () => {
  assert.deepEqual([...requiredItems(recipe)], [["minecraft:iron_ingot", 5], ["minecraft:diamond", 1]]);
});

test("missingItems", () => {
  const need = requiredItems(recipe);
  assert.deepEqual(missingItems(need, new Map([["minecraft:iron_ingot", 3]])), [
    { item: "minecraft:iron_ingot", need: 5, have: 3 },
    { item: "minecraft:diamond", need: 1, have: 0 },
  ]);
});

test("planConsume mengambil dari beberapa slot dan menolak kalau kurang", () => {
  const need = requiredItems(recipe);
  const slots = [
    { typeId: "minecraft:iron_ingot", amount: 3 },
    undefined,
    { typeId: "minecraft:diamond", amount: 4 },
    { typeId: "minecraft:iron_ingot", amount: 10 },
  ];
  assert.deepEqual(planConsume(need, slots), [
    { slot: 0, take: 3 },
    { slot: 2, take: 1 },
    { slot: 3, take: 2 },
  ]);
  assert.equal(planConsume(need, [{ typeId: "minecraft:iron_ingot", amount: 5 }]), undefined);
});

test("validateRecipe menangkap data rusak", () => {
  assert.deepEqual(validateRecipe(recipe), []);
  assert.ok(validateRecipe({ ...recipe, station: "x" }).length);
  assert.ok(validateRecipe({ ...recipe, key: {} }).some((p) => p.includes("simbol")));
  assert.ok(validateRecipe(null).length);
});
