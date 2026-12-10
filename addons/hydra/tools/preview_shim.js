// Pengganti @minecraft/server khusus preview browser.
// Kode skill asli (skills3.js) dibundel bersama file ini oleh build_preview.py, jadi preview
// memutar skill yang SAMA dengan di game, bukan salinan manual. Semua panggilan diteruskan
// ke globalThis.__MC yang disiapkan preview_template.html (emit partikel, jadwal tick).
const mc = () => globalThis.__MC;

export const system = {
  get currentTick() { return mc().tick(); },
  run(fn) { mc().later(0, fn); return 0; },
  runTimeout(fn, ticks = 0) { mc().later(ticks, fn); return 0; },
  runInterval() { return 0; },
  clearRun() {},
  afterEvents: { scriptEventReceive: { subscribe() {} } },
};
const events = new Proxy({}, { get: () => ({ subscribe() {}, unsubscribe() {} }) });
export const world = {
  afterEvents: events,
  beforeEvents: events,
  getDynamicProperty() { return undefined; },
  setDynamicProperty() {},
  getDimension() { return mc().dim; },
  getAllPlayers() { return []; },
};
export const EntityDamageCause = new Proxy({}, { get: (_, k) => String(k) });
export const EquipmentSlot = { Mainhand: "Mainhand" };
export const GameMode = { Survival: "survival", Adventure: "adventure", Creative: "creative", Spectator: "spectator" };
export class Player {}
export class MolangVariableMap {
  constructor() { this.vars = {}; }
  setColorRGBA(k, c) { this.vars[k] = c; }
  setColorRGB(k, c) { this.vars[k] = c; }
  setVector3(k, v) { this.vars[k] = v; }
  setFloat(k, v) { this.vars[k] = v; }
  setSpeedAndDirection(k, s, d) { this.vars[k] = d; }
}
export const BlockPermutation = { resolve: (type) => ({ type }) };
