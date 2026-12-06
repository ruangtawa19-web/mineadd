import { world } from "@minecraft/server";

// State prolog disimpan di dynamic property dunia, jadi tetap ada setelah world di-reload.
// phase: "idle" | "explore" | "boss" | "treasure"

const KEY = {
  phase: "mineadd:phase",
  origin: "mineadd:origin",
  ultimateDone: "mineadd:ultimate_done",
  nextWaveTick: "mineadd:next_wave_tick",
};

export const state = {
  get phase() {
    return /** @type {string} */ (world.getDynamicProperty(KEY.phase) ?? "idle");
  },
  set phase(v) {
    world.setDynamicProperty(KEY.phase, v);
  },
  /** @returns {import("@minecraft/server").Vector3 | undefined} */
  get origin() {
    const v = world.getDynamicProperty(KEY.origin);
    return typeof v === "object" ? v : undefined;
  },
  set origin(v) {
    world.setDynamicProperty(KEY.origin, v);
  },
  get ultimateDone() {
    return world.getDynamicProperty(KEY.ultimateDone) === true;
  },
  set ultimateDone(v) {
    world.setDynamicProperty(KEY.ultimateDone, v);
  },
  get nextWaveTick() {
    const v = world.getDynamicProperty(KEY.nextWaveTick);
    return typeof v === "number" ? v : 0;
  },
  set nextWaveTick(v) {
    world.setDynamicProperty(KEY.nextWaveTick, v);
  },
  reset() {
    for (const k of Object.values(KEY)) world.setDynamicProperty(k, undefined);
  },
};
