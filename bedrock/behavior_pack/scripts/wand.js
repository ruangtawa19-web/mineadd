import { EntityDamageCause, system, world } from "@minecraft/server";
import { IDS, PARTICLES, SFX, WAND } from "./config.js";
import { openDebugMenu } from "./menu.js";
import { add, particleLine, playLayered, scale } from "./util.js";

// Sihir dasar pemain: "Bola Arkana" dari Tongkat Pemula.
// Jongkok + pakai tongkat = buka menu prolog/debug.

/** @type {Map<string, number>} */
const lastCast = new Map();

/** @param {import("@minecraft/server").Player} player */
function castBolt(player) {
  const now = system.currentTick;
  if (now - (lastCast.get(player.id) ?? -9999) < WAND.cooldownTicks) return;
  lastCast.set(player.id, now);

  const dim = player.dimension;
  const eye = player.getHeadLocation();
  const dir = player.getViewDirection();
  const hit = player
    .getEntitiesFromViewDirection({ maxDistance: WAND.range, excludeFamilies: ["mineadd_companion", "inanimate"] })
    .find((h) => h.entity.typeId !== "minecraft:player");

  const endDist = hit ? hit.distance : WAND.range;
  particleLine(dim, PARTICLES.spark, add(eye, scale(dir, 1)), add(eye, scale(dir, endDist)), 0.8);
  playLayered(dim, SFX.wandCast, player.location, 0.8, 1.6);

  if (hit) {
    hit.entity.applyDamage(WAND.damage, { cause: EntityDamageCause.magic, damagingEntity: player });
    playLayered(dim, SFX.wandHit, hit.entity.location, 1, 1.2);
  }
}

export function startWand() {
  world.afterEvents.itemUse.subscribe((ev) => {
    if (ev.itemStack.typeId !== IDS.wand) return;
    if (ev.source.isSneaking) openDebugMenu(ev.source);
    else castBolt(ev.source);
  });
}
