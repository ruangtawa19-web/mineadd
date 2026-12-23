import { ItemStack } from "@minecraft/server";
import { ActionFormData, MessageFormData } from "@minecraft/server-ui";
import { RECIPES } from "./data/recipes/index.js";
import { STATION_LABELS, missingItems, planConsume, prettyItem, requiredItems, validateRecipe } from "./lib/recipe_logic.js";

// Crafting 5x5 / 7x7 / masak 3x3 lewat form UI (pengganti grid besar yang tidak ada di Bedrock).
// Pemain memilih stasiun, lalu resep. Posisi bahan di pola tidak dipakai: cukup punya bahannya.

/** Resep yang lolos validasi, dikelompokkan per stasiun. */
const byStation = new Map();
for (const r of RECIPES) {
  const problems = validateRecipe(r);
  if (problems.length) {
    console.warn(`[mineadd] resep dilewati (${r?.id ?? "?"}): ${problems.join(", ")}`);
    continue;
  }
  if (!byStation.has(r.station)) byStation.set(r.station, []);
  byStation.get(r.station).push(r);
}

/** @param {import("@minecraft/server").Player} player */
function inventorySlots(player) {
  const inv = player.getComponent("minecraft:inventory")?.container;
  /** @type {({typeId: string, amount: number} | undefined)[]} */
  const slots = [];
  if (!inv) return { inv, slots };
  for (let i = 0; i < inv.size; i++) {
    const it = inv.getItem(i);
    slots.push(it ? { typeId: it.typeId, amount: it.amount } : undefined);
  }
  return { inv, slots };
}

function countHave(slots) {
  const have = new Map();
  for (const s of slots) if (s) have.set(s.typeId, (have.get(s.typeId) ?? 0) + s.amount);
  return have;
}

/** @param {import("@minecraft/server").Player} player */
export function openCraftingMenu(player) {
  const stations = Object.keys(STATION_LABELS).filter((s) => byStation.has(s));
  if (!stations.length) {
    player.sendMessage("§7Belum ada resep custom. Buat di Mineadd Generator, ekspor, lalu salin ke add-on.");
    return;
  }
  const form = new ActionFormData().title("Crafting").body("Pilih stasiun:");
  for (const s of stations) form.button(`${STATION_LABELS[s]} (${byStation.get(s).length})`);
  form.show(player).then((res) => {
    if (res.canceled || res.selection === undefined) return;
    openStation(player, stations[res.selection]);
  });
}

/** @param {import("@minecraft/server").Player} player @param {string} station */
export function openStation(player, station) {
  const list = byStation.get(station) ?? [];
  const have = countHave(inventorySlots(player).slots);
  const form = new ActionFormData().title(STATION_LABELS[station]).body("§a✔§r = bahan cukup");
  for (const r of list) {
    const ok = missingItems(requiredItems(r), have).length === 0;
    form.button(`${ok ? "§a✔ " : "§7"}${prettyItem(r.result.item)} x${r.result.count}`);
  }
  form.show(player).then((res) => {
    if (res.canceled || res.selection === undefined) return;
    showRecipe(player, list[res.selection], station);
  });
}

/** @param {import("@minecraft/server").Player} player */
function showRecipe(player, recipe, station) {
  const need = requiredItems(recipe);
  const have = countHave(inventorySlots(player).slots);
  const lines = [...need].map(([item, n]) => {
    const h = have.get(item) ?? 0;
    return `${h >= n ? "§a" : "§c"}${prettyItem(item)}: ${h}/${n}§r`;
  });
  const form = new MessageFormData()
    .title(`${prettyItem(recipe.result.item)} x${recipe.result.count}`)
    .body(`Bahan:\n${lines.join("\n")}`)
    .button1("Buat")
    .button2("Kembali");
  form.show(player).then((res) => {
    if (res.canceled) return;
    if (res.selection === 1) return openStation(player, station);
    craft(player, recipe);
  });
}

/** @param {import("@minecraft/server").Player} player */
export function craft(player, recipe) {
  // Cek ulang saat tombol ditekan: inventory bisa berubah selama form terbuka.
  const { inv, slots } = inventorySlots(player);
  const plan = inv && planConsume(requiredItems(recipe), slots);
  if (!inv || !plan) {
    player.sendMessage("§cBahan tidak cukup.");
    return false;
  }
  let result;
  try {
    result = new ItemStack(recipe.result.item, recipe.result.count);
  } catch {
    player.sendMessage(`§cItem hasil tidak dikenal: ${recipe.result.item}. Cek ID di generator.`);
    return false;
  }
  for (const { slot, take } of plan) {
    const it = inv.getItem(slot);
    if (!it) continue;
    if (it.amount <= take) inv.setItem(slot, undefined);
    else {
      it.amount -= take;
      inv.setItem(slot, it);
    }
  }
  const leftover = inv.addItem(result);
  if (leftover) player.dimension.spawnItem(leftover, player.location);
  player.playSound("random.anvil_use", { volume: 0.6, pitch: 1.4 });
  player.sendMessage(`§aBerhasil membuat ${prettyItem(recipe.result.item)} x${recipe.result.count}.`);
  return true;
}
