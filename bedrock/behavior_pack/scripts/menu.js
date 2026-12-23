import { ActionFormData } from "@minecraft/server-ui";
import { triggerAriaUltimate } from "./boss.js";
import { findAria, spawnAria } from "./companion.js";
import { spawnWave, countDungeonMobs } from "./dungeon.js";
import { resetPrologue, startPrologue } from "./prologue.js";
import { DUNGEON } from "./config.js";
import { openCraftingMenu } from "./crafting.js";

/** @param {import("@minecraft/server").Player} player */
export function openDebugMenu(player) {
  const form = new ActionFormData()
    .title("Prolog Dungeon (prototipe)")
    .body(`Monster hidup: ${countDungeonMobs()}/${DUNGEON.maxAlive}`)
    .button("Mulai prolog di sini")
    .button("Spawn gelombang sekarang")
    .button("Paksa ultimate Aria")
    .button("Panggil ulang Aria")
    .button("Reset prolog")
    .button("Crafting (resep custom)");

  form.show(player).then((res) => {
    if (res.canceled || res.selection === undefined) return;
    switch (res.selection) {
      case 0:
        startPrologue(player);
        break;
      case 1: {
        const r = spawnWave();
        player.sendMessage(`§7Spawn ${r.spawned} monster (total ${r.alive}).`);
        break;
      }
      case 2:
        if (!triggerAriaUltimate(true)) player.sendMessage("§cButuh Aria dan Gravewarden yang masih hidup.");
        break;
      case 3:
        findAria()?.remove();
        spawnAria(player, player.location);
        break;
      case 4:
        resetPrologue();
        player.sendMessage("§7Prolog di-reset. Bangunan dungeon tidak dihapus.");
        break;
      case 5:
        openCraftingMenu(player);
        break;
    }
  });
}
