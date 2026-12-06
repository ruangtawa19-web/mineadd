import { ItemStack, system, world } from "@minecraft/server";
import { DUNGEON, IDS } from "./config.js";
import { spawnAria } from "./companion.js";
import {
  LAYOUT,
  absPos,
  buildDungeon,
  countDungeonMobs,
  inBox,
  inDungeon,
  killDungeonEntities,
  spawnBoss,
  spawnWave,
  ticksUntilNextWave,
} from "./dungeon.js";
import { state } from "./state.js";
import { floorVec } from "./util.js";

/**
 * Mulai prolog: bangun dungeon di depan pemain (arah +X), munculkan Aria,
 * teleport pemain ke pintu masuk, dan mulai timer spawn.
 * @param {import("@minecraft/server").Player} player
 */
export function startPrologue(player) {
  killDungeonEntities();
  state.reset();
  const origin = floorVec(player.location);
  origin.x += 4;
  try {
    buildDungeon(origin);
  } catch (e) {
    player.sendMessage(
      `§cGagal membangun dungeon: ${e}\n§7Berdiri di area datar, jangan terlalu jauh, dan pastikan 60 blok ke arah timur (+X) sudah ter-load.`
    );
    state.reset();
    return;
  }

  spawnAria(player, absPos(LAYOUT.ariaStart));
  player.teleport(absPos(LAYOUT.playerStart), { facingLocation: absPos({ x: 20, y: 1, z: 0 }) });

  const inv = player.getComponent("minecraft:inventory")?.container;
  let hasWand = false;
  if (inv) {
    for (let i = 0; i < inv.size; i++) if (inv.getItem(i)?.typeId === IDS.wand) hasWand = true;
    if (!hasWand) inv.addItem(new ItemStack(IDS.wand, 1));
  }

  state.phase = "explore";
  state.nextWaveTick = system.currentTick + 100; // gelombang pertama 5 detik setelah masuk

  player.onScreenDisplay.setTitle("§lPROLOG", {
    subtitle: "§7Dungeon Pertama",
    fadeInDuration: 10,
    stayDuration: 50,
    fadeOutDuration: 20,
  });
  world.sendMessage('§dAria§f: "Ayo masuk. Coba sihir dasarmu dulu, klik kanan pakai tongkat."');
}

export function resetPrologue() {
  killDungeonEntities();
  state.reset();
  for (const p of world.getPlayers()) {
    try {
      p.camera.clear();
    } catch {
      /* abaikan */
    }
  }
}

function formatTicks(t) {
  const s = Math.ceil(t / 20);
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
}

/** Loop utama: timer gelombang, HUD action bar, dan pemicu masuk arena bos. */
export function startPrologueLoop() {
  system.runInterval(() => {
    const phase = state.phase;
    const origin = state.origin;
    if (phase === "idle" || !origin) return;

    const players = world.getPlayers().filter((p) => inDungeon(p.location));
    if (players.length === 0) return;

    // Gelombang monster tiap 2 menit selama eksplorasi dan pertarungan bos
    if ((phase === "explore" || phase === "boss") && system.currentTick >= state.nextWaveTick) {
      spawnWave();
      state.nextWaveTick = system.currentTick + DUNGEON.spawnIntervalTicks;
    }

    // Masuk arena pertama kali -> bos muncul
    if (phase === "explore" && players.some((p) => inBox(p.location, LAYOUT.arena) && p.location.x > origin.x + 26)) {
      state.phase = "boss";
      spawnBoss();
      for (const p of world.getPlayers()) {
        p.onScreenDisplay.setTitle("§4§lGRAVEWARDEN", {
          subtitle: "§cPenjaga lantai pertama",
          fadeInDuration: 5,
          stayDuration: 50,
          fadeOutDuration: 15,
        });
      }
    }

    if (phase === "explore" || phase === "boss") {
      const hud = `§7Gelombang berikutnya: §f${formatTicks(ticksUntilNextWave())}  §7Monster: §f${countDungeonMobs()}/${DUNGEON.maxAlive}`;
      for (const p of players) p.onScreenDisplay.setActionBar(hud);
    }
  }, 20);
}
