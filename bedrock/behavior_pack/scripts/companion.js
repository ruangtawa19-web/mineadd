import { EntityDamageCause, system, world } from "@minecraft/server";
import { ARIA, IDS, PARTICLES, SFX, TAGS } from "./config.js";
import { isShowcaseRunning } from "./showcase.js";
import { add, isValid, overworld, particleLine, playLayered } from "./util.js";

/**
 * Munculkan Aria dan jinakkan ke pemain, supaya dia mengikuti dan membela pemain.
 * @param {import("@minecraft/server").Player} owner
 * @param {import("@minecraft/server").Vector3} location
 */
export function spawnAria(owner, location) {
  const aria = owner.dimension.spawnEntity(IDS.aria, location);
  aria.nameTag = ARIA.name;
  aria.addTag(TAGS.companion);
  const tameable = aria.getComponent("minecraft:tameable");
  if (tameable) tameable.tame(owner);
  // Jaga-jaga kalau tame() dari script tidak memicu tame_event di versi game tertentu
  aria.triggerEvent("mineadd:on_tame");
  return aria;
}

export function findAria() {
  return overworld().getEntities({ type: IDS.aria, tags: [TAGS.companion] })[0];
}

/** Skill kecil Aria: "Tombak Percikan" ke monster terdekat. */
function castSparkLance(aria) {
  const dim = aria.dimension;
  const target = dim.getEntities({
    location: aria.location,
    maxDistance: ARIA.skillRange,
    families: ["monster"],
    closest: 1,
  })[0];
  if (!target) return;
  const from = add(aria.location, { x: 0, y: 1.5, z: 0 });
  const to = add(target.location, { x: 0, y: 1, z: 0 });
  particleLine(dim, PARTICLES.spark, from, to);
  playLayered(dim, SFX.ariaSkill, aria.location, 1, 1.4);
  target.applyDamage(ARIA.skillDamage, { cause: EntityDamageCause.magic, damagingEntity: aria });
}

export function startCompanionLoop() {
  system.runInterval(() => {
    if (isShowcaseRunning()) return;
    for (const aria of overworld().getEntities({ type: IDS.aria })) {
      if (isValid(aria)) castSparkLance(aria);
    }
  }, ARIA.skillIntervalTicks);

  world.afterEvents.entityDie.subscribe((ev) => {
    if (ev.deadEntity.typeId !== IDS.aria) return;
    world.sendMessage(`${ARIA.name} §7tumbang. Pakai menu tongkat (jongkok + pakai) untuk memanggil ulang.`);
  });
}
