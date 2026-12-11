import { system, world } from "@minecraft/server";
import { startBossLoop } from "./boss.js";
import { startCompanionLoop } from "./companion.js";
import { startGenericCompanions } from "./companions_generic.js";
import { openCraftingMenu } from "./crafting.js";
import { resetPrologue, startPrologue, startPrologueLoop } from "./prologue.js";
import { spawnWave } from "./dungeon.js";
import { triggerAriaUltimate } from "./boss.js";
import { startWand } from "./wand.js";

// Titik masuk script. Di @minecraft/server 2.x, dunia belum siap saat file ini
// pertama kali dijalankan, jadi semua loop dimulai setelah worldLoad.

let started = false;

function init() {
  if (started) return;
  started = true;
  startWand();
  startCompanionLoop();
  startGenericCompanions();
  startBossLoop();
  startPrologueLoop();
  console.log("[mineadd] Prolog Dungeon siap.");
}

world.afterEvents.worldLoad.subscribe(init);

// Perintah cadangan lewat chat: /scriptevent mineadd:start (dan lainnya)
system.afterEvents.scriptEventReceive.subscribe((ev) => {
  const player = ev.sourceEntity?.typeId === "minecraft:player" ? ev.sourceEntity : undefined;
  switch (ev.id) {
    case "mineadd:start":
      if (player) startPrologue(/** @type {import("@minecraft/server").Player} */ (player));
      break;
    case "mineadd:wave":
      spawnWave();
      break;
    case "mineadd:ultimate":
      triggerAriaUltimate(true);
      break;
    case "mineadd:craft":
      if (player) openCraftingMenu(/** @type {import("@minecraft/server").Player} */ (player));
      break;
    case "mineadd:reset":
      resetPrologue();
      break;
  }
});
