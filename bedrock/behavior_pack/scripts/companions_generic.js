import { EntityDamageCause, system } from "@minecraft/server";
import { IDS } from "./config.js";
import { COMPANIONS } from "./data/companions/index.js";
import { isShowcaseRunning } from "./showcase.js";
import { add, isValid, overworld, particleLine, playLayered } from "./util.js";

// Skill kecil berkala untuk NPC hasil Mineadd Generator.
// Aria tidak lewat sini karena skill-nya ditulis manual di companion.js.

/** @param {import("@minecraft/server").Entity} caster @param {import("./lib/types.js").CompanionDef} def */
function castSkill(caster, def) {
  const dim = caster.dimension;
  const target = dim.getEntities({
    location: caster.location,
    maxDistance: def.skill.range,
    families: ["monster"],
    closest: 1,
  })[0];
  if (!target) return;
  particleLine(dim, def.skill.particle, add(caster.location, { x: 0, y: 1.5, z: 0 }), add(target.location, { x: 0, y: 1, z: 0 }));
  playLayered(dim, def.skill.sounds, caster.location, 1, 1.2);
  target.applyDamage(def.skill.damage, { cause: EntityDamageCause.magic, damagingEntity: caster });
}

export function startGenericCompanions() {
  let count = 0;
  for (const def of COMPANIONS) {
    if (!def?.id || def.id === IDS.aria) continue;
    const interval = Math.max(20, Math.floor(def.skill?.intervalTicks ?? 100));
    system.runInterval(() => {
      if (isShowcaseRunning()) return;
      for (const e of overworld().getEntities({ type: def.id })) {
        if (!isValid(e)) continue;
        try {
          castSkill(e, def);
        } catch (err) {
          console.warn(`[mineadd] skill ${def.id} gagal: ${err}`);
        }
      }
    }, interval);
    count++;
  }
  if (count) console.log(`[mineadd] ${count} NPC generator aktif.`);
}
