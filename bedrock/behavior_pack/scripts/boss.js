import { EntityDamageCause, system, world } from "@minecraft/server";
import { BOSS, IDS, PARTICLES, SFX } from "./config.js";
import { findAria } from "./companion.js";
import { openTreasureDoor } from "./dungeon.js";
import { isShowcaseRunning, runShowcase } from "./showcase.js";
import { state } from "./state.js";
import { add, isValid, overworld, particle, playLayered } from "./util.js";

/** Bos memukul tanah: knockback + damage ke pemain dan companion di sekitar. */
function slam(boss) {
  const dim = boss.dimension;
  const loc = boss.location;
  particle(dim, PARTICLES.burst, add(loc, { x: 0, y: 0.5, z: 0 }));
  particle(dim, PARTICLES.vanillaExplosion, loc);
  playLayered(dim, SFX.bossSlam, loc, 2, 0.6);
  for (const e of dim.getEntities({ location: loc, maxDistance: BOSS.slamRadius, excludeFamilies: ["monster", "inanimate"] })) {
    const dx = e.location.x - loc.x;
    const dz = e.location.z - loc.z;
    const len = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
    try {
      e.applyKnockback({ x: (dx / len) * 1.5, z: (dz / len) * 1.5 }, 0.6);
    } catch {
      /* beberapa entity tidak bisa di-knockback */
    }
    e.applyDamage(BOSS.slamDamage, { cause: EntityDamageCause.entityAttack, damagingEntity: boss });
  }
}

/** Picu ultimate Aria. Dipanggil otomatis saat HP bos <= 50%, atau manual dari menu debug. */
export function triggerAriaUltimate(force = false) {
  if (!force && state.ultimateDone) return false;
  const aria = findAria();
  const boss = overworld().getEntities({ type: IDS.boss, closest: 1, location: aria?.location })[0];
  if (!isValid(aria) || !isValid(boss)) return false;
  const ok = runShowcase("aria_starfall", aria, boss);
  if (ok) state.ultimateDone = true;
  return ok;
}

let ultimatePending = false;

export function startBossLoop() {
  system.runInterval(() => {
    if (isShowcaseRunning()) return;
    for (const boss of overworld().getEntities({ type: IDS.boss })) slam(boss);
  }, BOSS.slamIntervalTicks);

  world.afterEvents.entityHurt.subscribe((ev) => {
    const boss = ev.hurtEntity;
    if (boss.typeId !== IDS.boss || state.ultimateDone || ultimatePending || isShowcaseRunning()) return;
    const hp = boss.getComponent("minecraft:health");
    if (hp && hp.currentValue / hp.effectiveMax <= BOSS.ultimateAtHealthRatio) {
      world.sendMessage(`${findAria()?.nameTag ?? "Aria"}§f: "Mundur! Biar aku yang urus ini!"`);
      ultimatePending = true;
      system.runTimeout(() => {
        ultimatePending = false;
        triggerAriaUltimate();
      }, 20);
    }
  });

  world.afterEvents.entityDie.subscribe((ev) => {
    if (ev.deadEntity.typeId !== IDS.boss) return;
    if (state.phase !== "boss") return;
    state.phase = "treasure";
    openTreasureDoor();
    for (const p of world.getPlayers()) {
      p.onScreenDisplay.setTitle("§6Minibos Dikalahkan", {
        subtitle: "§ePintu ruang harta terbuka",
        fadeInDuration: 10,
        stayDuration: 60,
        fadeOutDuration: 20,
      });
    }
    world.sendMessage(`${findAria()?.nameTag ?? "Aria"}§f: "Kita istirahat dulu di ruang harta. Nanti aku ajari cara pakai meja kerjanya."`);
  });
}
