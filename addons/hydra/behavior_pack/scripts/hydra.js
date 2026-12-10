import { EquipmentSlot, system, world } from "@minecraft/server";
import { ACT, BALANCE, CORE_SLOT, HEADS, IDS, PROP, SCALE, SEATS, SFX, STUMPS } from "./config.js";
import { COMBOS, FX, SKILL2_NAMES, SKILLS2, SPELLS, canCast, charge, eclipse, mouth, sevenfoldRoar } from "./spells.js";
import { bodyAct, bodyAttacks, comboFollow, initBattle, onWeakpointHurt, tickDive, tryDive, updatePhase } from "./battle.js";
import { buildArena, deathShow, intro, phaseShow } from "./show.js";
import { BODY_SKILLS, HEAD_SKILLS, STYLE, STYLE_HOLD } from "./skills3.js";
import { invoke } from "./giant.js";
import {
  FXQ,
  actionBar,
  clamp,
  distance,
  headAt,
  health,
  hpRatio,
  isAlive,
  isValidTarget,
  localToWorld,
  pitchTo,
  playLayered,
  rand,
  safe,
  wrapDeg,
  yawTo,
} from "./util.js";

/**
 * @typedef {import("@minecraft/server").Entity} Entity
 * @typedef {{
 *   gen: number[],
 *   regrowLeft: number[],
 *   regrows: number,
 *   coreExposed: boolean,
 *   phase: number,
 * }} SavedState
 * @typedef {{
 *   body: Entity,
 *   heads: (Entity | undefined)[],
 *   state: SavedState,
 *   cd: number[],
 *   castTicks: number[],
 *   threat: Map<string, number>,
 *   lastAttacker: string | undefined,
 *   focus: string | undefined,
 *   warmup: number,
 *   recheck: number,
 *   ultCooldown: number,
 *   lastLook: number[],
 *   [key: string]: any,
 * }} Hydra
 */

const STATE_KEY = "mineadd:state";
const OWNER_KEY = "mineadd:owner";
const ALL = (1 << 7) - 1;
const OUTER_MASK = ALL & ~(1 << CORE_SLOT);

/** @type {Map<string, Hydra>} */
const hydras = new Map();
/** id kepala -> { bodyId, slot } supaya tahu slot mana yang putus walau entity sudah mati. */
const headIndex = new Map();

function freshState() {
  return { gen: [0, 0, 0, 0, 0, 0, 0], regrowLeft: [-1, -1, -1, -1, -1, -1, -1], regrows: 0, coreExposed: false, phase: 1 };
}

function save(h) {
  safe("save", () => h.body.setDynamicProperty(STATE_KEY, JSON.stringify(h.state)));
}

function bits(h, prop) {
  return /** @type {number} */ (h.body.getProperty(prop) ?? 0);
}

function setBit(h, prop, slot, on) {
  const v = bits(h, prop);
  safe("setBit", () => h.body.setProperty(prop, on ? v | (1 << slot) : v & ~(1 << slot)));
}

const isBurnt = (h, slot) => (bits(h, PROP.burnt) & (1 << slot)) !== 0;

function rideable(body) {
  return /** @type {import("@minecraft/server").EntityRideableComponent | undefined} */ (
    body.getComponent("minecraft:rideable")
  );
}

/** Kekuatan sihir naik sesuai rage dan generasi kepala. */
function power(h, slot) {
  return 1 + 0.12 * h.state.gen[slot] + 0.08 * (h.body.getProperty(PROP.rage) ?? 0);
}

// ---------------------------------------------------------------- kepala

function spawnHead(h, slot) {
  const body = h.body;
  const pos = localToWorld(body.location, body.getRotation().y, SEATS[slot]);
  const head = body.dimension.spawnEntity(IDS.head, pos);
  head.setProperty(PROP.element, slot);
  head.setProperty(PROP.slot, slot);
  head.triggerEvent(`mineadd:hit_${slot}`); // hitbox di posisi kepala (entity-nya di pangkal leher)
  head.setDynamicProperty(OWNER_KEY, body.id);
  if (slot === CORE_SLOT) head.triggerEvent(h.state.coreExposed ? "mineadd:become_core_exposed" : "mineadd:become_core");
  const gen = h.state.gen[slot];
  if (gen > 0) {
    head.addEffect("health_boost", 20000000, { amplifier: gen * BALANCE.boostPerGen - 1, showParticles: false });
    system.runTimeout(() => {
      const hc = isAlive(head) ? health(head) : undefined;
      if (hc) hc.resetToMaxValue();
    }, 2);
  }
  head.nameTag = gen > 0 ? `${HEADS[slot].title} +${gen}` : HEADS[slot].title;
  rideable(body)?.addRider(head);
  h.heads[slot] = head;
  headIndex.set(head.id, { bodyId: body.id, slot });
  return head;
}

function remount(h) {
  const ride = rideable(h.body);
  if (!ride) return;
  for (const head of h.heads) {
    if (!isAlive(head)) continue;
    const riding = /** @type {any} */ (head.getComponent("minecraft:riding"));
    if (!riding || riding.entityRidingOn?.id !== h.body.id) safe("remount", () => ride.addRider(head));
  }
}

// ---------------------------------------------------------------- adopsi (spawn baru / load dari disk)

function adopt(body) {
  if (hydras.has(body.id)) return;
  const raw = body.getDynamicProperty(STATE_KEY);
  const loaded = typeof raw === "string";
  safe("act reset", () => body.setProperty(PROP.act, ACT.none));
  /** @type {Hydra} */
  const h = {
    body,
    heads: [undefined, undefined, undefined, undefined, undefined, undefined, undefined],
    state: loaded ? { ...freshState(), ...JSON.parse(raw) } : freshState(),
    cd: HEADS.map((x) => Math.floor(x.cooldown * rand(0.3, 1))),
    castTicks: [0, 0, 0, 0, 0, 0, 0],
    threat: new Map(),
    lastAttacker: undefined,
    focus: undefined,
    warmup: BALANCE.warmupTicks,
    recheck: loaded ? 60 : 0,
    ultCooldown: 0,
    lastLook: [0, 0, 0, 0, 0, 0, 0],
  };
  initBattle(h);
  hydras.set(body.id, h);
  for (const r of rideable(body)?.getRiders() ?? []) {
    if (r.typeId !== IDS.head) continue;
    const slot = /** @type {number} */ (r.getProperty(PROP.slot));
    h.heads[slot] = r;
    headIndex.set(r.id, { bodyId: body.id, slot });
  }
  if (!loaded) {
    for (let s = 0; s < 7; s++) spawnHead(h, s);
    playLayered(body.dimension, SFX.roar, body.location, 5, 0.7);
    actionBar(body.dimension, body.location, "§5Hydra Tujuh Kepala §fbangkit!");
    save(h);
    h.warmup = Math.max(BALANCE.warmupTicks, safe("intro", () => intro(h)) ?? 0);
  }
}

/** Setelah load dari disk, kepala bisa ter-load belakangan. Cari yang lepas, baru spawn yang benar-benar hilang. */
function recheckHeads(h) {
  const body = h.body;
  for (const e of body.dimension.getEntities({ type: IDS.head, location: body.location, maxDistance: 20 * SCALE })) {
    if (e.getDynamicProperty(OWNER_KEY) !== body.id) continue;
    const slot = /** @type {number} */ (e.getProperty(PROP.slot));
    if (!isAlive(h.heads[slot])) {
      h.heads[slot] = e;
      headIndex.set(e.id, { bodyId: body.id, slot });
    }
  }
  const stumps = bits(h, PROP.stumps);
  for (let s = 0; s < 7; s++) {
    if (isAlive(h.heads[s]) || isBurnt(h, s) || stumps & (1 << s)) continue;
    spawnHead(h, s);
  }
  remount(h);
}

// ---------------------------------------------------------------- putus, tumbuh, bakar

function onHeadDied(info) {
  const h = hydras.get(info.bodyId);
  if (!h || !isAlive(h.body) || h.dying) return;
  const slot = info.slot;
  h.heads[slot] = undefined;
  const dim = h.body.dimension;
  const where = localToWorld(h.body.location, h.body.getRotation().y, STUMPS[slot]);
  playLayered(dim, SFX.sever, where, 3, 0.8);
  FX.sever(dim, where, slot);
  if (slot !== CORE_SLOT) bodyAct(h, ACT.flinch, 20);

  if (slot === CORE_SLOT) {
    killHydra(h);
    return;
  }
  setBit(h, PROP.stumps, slot, true);
  h.state.regrowLeft[slot] = BALANCE.regrowTicks;
  save(h);
  actionBar(dim, h.body.location, `§c${HEADS[slot].title} putus! §eBakar lehernya (flint and steel / fire charge / senjata Fire Aspect) sebelum tumbuh lagi.`);
}

function regrow(h, slot) {
  h.state.regrowLeft[slot] = -1;
  h.state.gen[slot] = Math.min(BALANCE.maxGen, h.state.gen[slot] + 1);
  h.state.regrows += 1;
  safe("rage", () => h.body.setProperty(PROP.rage, Math.min(3, h.state.regrows)));
  setBit(h, PROP.stumps, slot, false);
  const head = spawnHead(h, slot);
  h.cd[slot] = 20;
  const dim = h.body.dimension;
  playLayered(dim, SFX.regrow, headAt(head), 4, 0.8);
  const stump = localToWorld(h.body.location, h.body.getRotation().y, STUMPS[slot]);
  bodyAct(h, ACT.roar, 36);
  FX.regrow(dim, stump, { x: headAt(head).x, y: headAt(head).y + 0.6 * SCALE, z: headAt(head).z }, slot);
  actionBar(dim, h.body.location, `§4${HEADS[slot].title} tumbuh kembali, lebih kuat! §7(rage ${Math.min(3, h.state.regrows)})`);
  save(h);
}

/** Bakar leher yang paling dekat waktunya untuk tumbuh lagi. */
export function cauterize(body, player) {
  const h = hydras.get(body.id);
  if (!h) return;
  let pick = -1;
  for (let s = 0; s < 7; s++) {
    const left = h.state.regrowLeft[s];
    if (left < 0) continue;
    if (pick < 0 || left < h.state.regrowLeft[pick]) pick = s;
  }
  const dim = body.dimension;
  if (pick < 0) {
    if (player) safe("msg", () => player.onScreenDisplay.setActionBar("§7Tidak ada leher putus yang perlu dibakar."));
    return;
  }
  h.state.regrowLeft[pick] = -1;
  setBit(h, PROP.stumps, pick, false);
  setBit(h, PROP.burnt, pick, true);
  const where = localToWorld(body.location, body.getRotation().y, STUMPS[pick]);
  playLayered(dim, SFX.burn, where, 3, 0.9);
  FX.burn(dim, where);
  actionBar(dim, body.location, `§6Leher ${HEADS[pick].name} dibakar. §fKepala itu tidak akan tumbuh lagi.`);
  save(h);
  checkCore(h);
}

function checkCore(h) {
  if (h.state.coreExposed) return;
  if ((bits(h, PROP.burnt) & OUTER_MASK) !== OUTER_MASK) return;
  h.state.coreExposed = true;
  save(h);
  const core = h.heads[CORE_SLOT];
  if (isAlive(core)) safe("expose", () => core?.triggerEvent("mineadd:become_core_exposed"));
  playLayered(h.body.dimension, SFX.coreExposed, h.body.location, 5, 0.8);
  if (isAlive(core) && core) FX.coreExposed(h.body.dimension, { x: core.location.x, y: core.location.y + 0.6 * SCALE, z: core.location.z });
  actionBar(h.body.dimension, h.body.location, "§d§lKepala Abadi kehilangan perlindungannya! §r§fSerang Umbra sekarang!");
}

function killHydra(h) {
  if (h.dying) return;
  const body = h.body;
  actionBar(body.dimension, body.location, "§6§lKepala Abadi tumbang!");
  deathShow(h, () => {
    hydras.delete(body.id);
    for (const head of h.heads) if (isAlive(head)) safe("kill head", () => head?.remove());
    safe("kill body", () => {
      if (!isAlive(body)) return;
      body.triggerEvent("mineadd:expose_body");
      system.runTimeout(() => {
        if (isAlive(body)) body.kill();
      }, 1);
    });
  });
}

// ---------------------------------------------------------------- otak tiap kepala

function enemiesOf(h) {
  const body = h.body;
  const list = [];
  for (const e of body.dimension.getEntities({ location: body.location, maxDistance: BALANCE.senseRange + 6, excludeFamilies: [IDS.hydraFamily], excludeTypes: ["minecraft:item", "minecraft:xp_orb"] })) {
    if (isValidTarget(e, h.threat)) list.push(e);
  }
  return list;
}

function byId(list, id) {
  return id ? list.find((e) => e.id === id) : undefined;
}

function nearest(list, from) {
  let best;
  for (const e of list) if (!best || distance(e.location, from) < distance(best.location, from)) best = e;
  return best;
}

function hp(e) {
  return health(e)?.currentValue ?? 0;
}

/** Tiap kepala memilih target dengan caranya sendiri. */
function chooseTarget(h, slot, head, enemies) {
  if (enemies.length === 0) return undefined;
  const p = HEADS[slot].personality;
  const focus = byId(enemies, h.focus);
  const obeys = p !== "pemarah" && p !== "pelindung" && p !== "penyembuh";
  if (obeys && focus && Math.random() < 0.6) return focus;
  switch (p) {
    case "pemarah":
      return nearest(enemies, headAt(head));
    case "pendendam":
      return byId(enemies, h.lastAttacker) ?? nearest(enemies, headAt(head));
    case "oportunis":
      return enemies.reduce((a, b) => (hp(b) < hp(a) ? b : a));
    case "penyiksa": {
      const clean = enemies.filter((e) => !e.getEffect("poison"));
      const pool = clean.length > 0 ? clean : enemies;
      return pool.reduce((a, b) => (hp(b) > hp(a) ? b : a));
    }
    case "otak": {
      let best;
      let bestThreat = -1;
      for (const e of enemies) {
        const t = h.threat.get(e.id) ?? 0;
        if (t > bestThreat) {
          best = e;
          bestThreat = t;
        }
      }
      return bestThreat > 0 ? best : nearest(enemies, h.body.location);
    }
    default:
      return nearest(enemies, headAt(head));
  }
}

function look(h, slot, head, target) {
  let yaw = 0;
  let pitch = 0;
  if (target) {
    const from = { x: headAt(head).x, y: headAt(head).y + 0.6 * SCALE, z: headAt(head).z };
    const to = { x: target.location.x, y: target.location.y + 1, z: target.location.z };
    yaw = clamp(wrapDeg(yawTo(from, to) - h.body.getRotation().y), -80, 80);
    pitch = clamp(pitchTo(from, to), -50, 85); // kepala setinggi puluhan blok perlu menunduk tajam
    // Target di punggung atau di belakang tubuh: jangan tekuk leher ke belakang (semua kepala jadi
    // menumpuk di tengah). Kepala tetap menghadap depan, cukup menunduk sedikit.
    const by = (h.body.getRotation().y * Math.PI) / 180;
    const rx = target.location.x - h.body.location.x;
    const rz = target.location.z - h.body.location.z;
    const ahead = -Math.sin(by) * rx + Math.cos(by) * rz; // jarak ke depan tubuh
    if (ahead < 3 * SCALE) {
      yaw = clamp(yaw, -25, 25);
      pitch = clamp(pitch, -20, 30);
    }
  }
  // kirim ke klien hanya kalau berubah cukup jauh (hemat jaringan)
  const key = Math.round(yaw / 4) * 1000 + Math.round(pitch / 4);
  if (key === h.lastLook[slot]) return;
  h.lastLook[slot] = key;
  safe("look", () => {
    head.setProperty(PROP.yaw, yaw);
    head.setProperty(PROP.pitch, pitch);
  });
}

function think(h) {
  const body = h.body;
  const dt = BALANCE.thinkInterval;
  if (h.dying) return;

  if (h.recheck > 0) {
    h.recheck -= dt;
    if (h.recheck <= 0) recheckHeads(h);
  }

  // regenerasi leher
  for (let s = 0; s < 7; s++) {
    const left = h.state.regrowLeft[s];
    if (left < 0) continue;
    h.state.regrowLeft[s] = left - dt;
    const stump = localToWorld(body.location, body.getRotation().y, STUMPS[s]);
    if (left < 60) FX.regrowWarn(body.dimension, stump, s, left);
    if (h.state.regrowLeft[s] <= 0) regrow(h, s);
  }

  // HP tubuh = total HP kepala, supaya boss bar ada artinya
  let total = 0;
  for (const head of h.heads) if (isAlive(head)) total += hp(head);
  const bh = health(body);
  if (bh) safe("bodyhp", () => bh.setCurrentValue(clamp(total, 1, bh.effectiveMax)));

  remount(h);

  if (h.warmup > 0) {
    h.warmup -= dt;
    return;
  }

  const enemies = enemiesOf(h);
  const severed = h.heads.filter((x, i) => !isAlive(x) && i !== CORE_SLOT).length;
  h.lastEnemies = enemies;
  const outerGone = severed;
  const phaseMul = updatePhase(h, outerGone, (p) => {
    phaseShow(h, p);
    if (p === 3) h.eclipseCd = 80; // gerhana menyusul setelah judul fase
    save(h);
  });
  safe("body attacks", () => bodyAttacks(h, enemies, dt));

  // satu serangan besar (skill kedua / kombo / gerhana) dalam satu waktu, supaya tidak lag dan tetap terbaca
  h.altCd ??= [200, 260, 320, 380, 440, 500, 560];
  h.bigBusy = Math.max(0, (h.bigBusy ?? 0) - dt);
  h.comboCd = Math.max(0, (h.comboCd ?? 300) - dt);
  h.eclipseCd = Math.max(0, (h.eclipseCd ?? 0) - dt);
  if (h.phase >= 3 && h.eclipseCd === 0 && h.bigBusy === 0 && enemies.length > 0) {
    h.eclipseCd = 20 * 90;
    bodyAct(h, ACT.roar, 50);
    for (let s = 0; s < 7; s++) {
      const hd = h.heads[s];
      if (isAlive(hd)) safe("eclipse cast", () => { hd?.setProperty(PROP.cast, true); hd?.setProperty(PROP.style, 2); });
      h.castTicks[s] = 30 + s * 12 + 30;
      h.cd[s] = h.castTicks[s] + 20;
    }
    h.bigBusy = safe("eclipse", () =>
      eclipse(h, enemies, (s) => {
        const hd = h.heads[s];
        if (!isAlive(hd) || !hd) return undefined;
        const fresh = enemiesOf(h);
        if (!fresh.length) return undefined;
        return { hydra: h, head: hd, slot: s, target: fresh[s % fresh.length], enemies: fresh, power: power(h, s) };
      })
    ) ?? 120;
  } else if (h.phase >= 2 && h.comboCd === 0 && h.bigBusy === 0 && enemies.length > 0) {
    const ready = COMBOS.filter((c) => isAlive(h.heads[c.a]) && isAlive(h.heads[c.b]) && !h.diving[c.a] && !h.diving[c.b]);
    const combo = ready[Math.floor(Math.random() * ready.length)];
    const target = combo && chooseTarget(h, combo.a, /** @type {Entity} */ (h.heads[combo.a]), enemies);
    if (combo && target) {
      h.comboCd = 20 * 25;
      h.bigBusy = 70;
      actionBar(body.dimension, body.location, `§c§lKOMBO: ${combo.name}!`);
      for (const s of [combo.a, combo.b]) {
        const hd = /** @type {Entity} */ (h.heads[s]);
        safe("combo charge", () => charge({ hydra: h, head: hd, slot: s, target, enemies, power: power(h, s) }));
        safe("combo cast", () => { hd.setProperty(PROP.cast, true); hd.setProperty(PROP.style, 5); });
        h.castTicks[s] = 16 + 25;
        h.cd[s] = Math.max(h.cd[s], 60);
      }
      system.runTimeout(() => {
        if (!isAlive(h.body) || hydras.get(h.body.id) !== h || !isAlive(target)) return;
        safe("combo", () => combo.run(h, enemiesOf(h), target));
      }, 16);
    }
  }

  // skill tubuh: 2 di fase 1, 4 di fase 2, semua (5) di fase 3; tetap ikut kunci serangan besar
  h.bodySkillCd = Math.max(0, (h.bodySkillCd ?? 400) - dt);
  if (h.bodySkillCd === 0 && h.bigBusy === 0 && enemies.length > 0) {
    const open = BODY_SKILLS.slice(0, h.phase >= 3 ? 5 : h.phase >= 2 ? 4 : 2);
    const pick = open.filter((_, k) => k !== h.lastBody);
    const k = BODY_SKILLS.indexOf(pick[Math.floor(Math.random() * pick.length)]);
    if (k >= 0) {
      h.lastBody = k;
      h.bodySkillCd = Math.floor(20 * 20 * (1 - 0.15 * (body.getProperty(PROP.rage) ?? 0)) * phaseMul);
      h.bigBusy = 60;
      actionBar(body.dimension, body.location, `§6§lHydra: ${BODY_SKILLS[k].name}!`);
      safe("body skill", () => BODY_SKILLS[k].run(h, enemies, bodyAct));
    }
  }

  // Kepala Abadi: menentukan target fokus
  const core = h.heads[CORE_SLOT];
  if (isAlive(core)) h.focus = chooseTarget(h, CORE_SLOT, core, enemies)?.id;

  // Ultimate: saat 3+ kepala putus, sekali tiap 45 detik
  h.ultCooldown = Math.max(0, h.ultCooldown - dt);
  if (isAlive(core) && severed >= 3 && h.ultCooldown === 0 && enemies.length > 0) {
    h.ultCooldown = 20 * 45;
    actionBar(body.dimension, body.location, "§5§lUmbra: RAUNGAN TUJUH!");
    bodyAct(h, ACT.roar, 40);
    sevenfoldRoar(h, enemies);
    for (let s = 0; s < 7; s++) h.cd[s] = 20 + s * 4;
  }

  const rageMul = (1 - 0.15 * (body.getProperty(PROP.rage) ?? 0)) * phaseMul;
  let castsThisTick = 0;
  for (let s = 0; s < 7; s++) {
    const head = h.heads[s];
    if (!isAlive(head) || !head) continue;
    if (safe("dive tick", () => tickDive(h, s, head, dt))) continue;
    const target = chooseTarget(h, s, head, enemies);
    look(h, s, head, target);

    if (h.castTicks[s] > 0) {
      h.castTicks[s] -= dt;
      if (h.castTicks[s] <= 0) safe("cast off", () => { head.setProperty(PROP.cast, false); head.setProperty(PROP.style, 0); });
    }
    h.cd[s] -= dt;
    h.altCd[s] -= dt;
    if (h.cd[s] > 0 || castsThisTick >= 2) continue;
    // kepala yang hampir mati menunggu disembuhkan Aqua dulu (kalau Aqua masih ada)
    if (s !== 5 && hpRatio(head) < 0.25 && isAlive(h.heads[5]) && Math.random() < 0.5) {
      h.cd[s] = 20;
      continue;
    }
    // gigitan menukik: hanya kalau ada musuh di titik jatuh kepala ini
    if (h.castTicks[s] <= 0 && castsThisTick < 2 && safe("dive", () => tryDive(h, s, head, enemies))) {
      castsThisTick++;
      h.cd[s] = Math.max(h.cd[s], 70);
      continue;
    }
    const ctx = { hydra: h, head, slot: s, target, enemies, power: power(h, s) };
    if (!safe("canCast", () => canCast(ctx))) {
      h.cd[s] = 10;
      continue;
    }
    castsThisTick++;
    h.cd[s] = Math.floor(HEADS[s].cooldown * rageMul * rand(0.85, 1.15));
    // skill kedua: sesekali, kalau tidak ada serangan besar lain yang sedang jalan
    const useAlt = !!target && h.altCd[s] <= 0 && h.bigBusy === 0 && Math.random() < 0.45;
    // kumpulan skill khusus kepala ini: [skill kedua, 5 skill tambahan]; makin tinggi fase makin banyak yang terbuka
    let alt = -1;
    let style = 0;
    if (useAlt) {
      const n = h.phase >= 3 ? 6 : h.phase >= 2 ? 4 : 2;
      h.lastAlt ??= [-1, -1, -1, -1, -1, -1, -1];
      const pool = Array.from({ length: n }, (_, k) => k).filter((k) => k !== h.lastAlt[s]);
      alt = pool[Math.floor(Math.random() * pool.length)];
      h.lastAlt[s] = alt;
      h.altCd[s] = Math.floor(20 * 18 * rageMul);
      h.bigBusy = 50;
      const name = alt === 0 ? SKILL2_NAMES[s] : HEAD_SKILLS[s][alt - 1].name;
      actionBar(body.dimension, body.location, `§d${HEADS[s].name}: §l${name}`);
      style = STYLE[name] ?? 0;
    }
    let wait = safe("charge", () => charge(ctx)) ?? 0;
    if (alt >= 0) {
      // skill besar: rapalan lebih lama + lingkaran sihir raksasa, badan ikut meraung
      wait += 20;
      safe("invoke", () => invoke(head.dimension, () => mouth(head, ctx.target), body.location, HEADS[s].color, wait));
      bodyAct(h, ACT.roar, 30);
    }
    h.castTicks[s] = wait + STYLE_HOLD[style];
    safe("style", () => head.setProperty(PROP.style, style));
    comboFollow(h, s, wait);
    if (s === 6) bodyAct(h, ACT.roar, 36);
    if (s === 4 && enemies.some((e) => isAlive(e) && distance(e.location, body.location) < 7 * SCALE)) bodyAct(h, ACT.stomp, 22);
    safe("cast on", () => head.setProperty(PROP.cast, true));
    // serangan keluar setelah charge; target dicek ulang karena bisa sudah mati/kabur
    system.runTimeout(() => {
      if (!isAlive(head) || !isAlive(h.body) || hydras.get(h.body.id) !== h) return;
      const fresh = enemiesOf(h);
      const t = ctx.target && isAlive(ctx.target) && fresh.some((e) => e.id === ctx.target?.id) ? ctx.target : chooseTarget(h, s, head, fresh);
      const c = { ...ctx, target: t, enemies: fresh };
      safe("spell", () => (alt >= 0 && (alt === 0 ? SKILLS2[s](c) : HEAD_SKILLS[s][alt - 1].run(c))) || SPELLS[s](c));
    }, wait);
  }
}

// ---------------------------------------------------------------- event

function trackThreat(hurtEntity, source, amount) {
  let bodyId;
  if (hurtEntity.typeId === IDS.head) bodyId = headIndex.get(hurtEntity.id)?.bodyId;
  else if (hurtEntity.typeId === IDS.body) bodyId = hurtEntity.id;
  const h = bodyId ? hydras.get(bodyId) : undefined;
  if (!h || !source) return;
  if (source.typeId === IDS.head || source.typeId === IDS.body) return;
  h.threat.set(source.id, (h.threat.get(source.id) ?? 0) + amount);
  h.lastAttacker = source.id;
}

const RESISTED = new Set(["projectile", "magic", "sonic_boom", "fireworks"]);

function hasFireAspect(player) {
  const eq = /** @type {import("@minecraft/server").EntityEquippableComponent | undefined} */ (player.getComponent("minecraft:equippable"));
  const item = eq?.getEquipment(EquipmentSlot.Mainhand);
  const ench = /** @type {any} */ (item?.getComponent("minecraft:enchantable"));
  return !!ench?.getEnchantment("fire_aspect");
}

export function start() {
  world.afterEvents.entitySpawn.subscribe(({ entity }) => {
    if (entity.typeId === IDS.body) system.run(() => isAlive(entity) && adopt(entity));
  });

  world.afterEvents.entityDie.subscribe(({ deadEntity }) => {
    if (deadEntity.typeId === IDS.head) {
      const info = headIndex.get(deadEntity.id);
      headIndex.delete(deadEntity.id);
      if (info) onHeadDied(info);
    } else if (deadEntity.typeId === IDS.body) {
      const h = hydras.get(deadEntity.id);
      if (h) {
        hydras.delete(deadEntity.id);
        for (const head of h.heads) if (isAlive(head)) safe("cleanup", () => head?.remove());
      }
    }
  });

  world.afterEvents.entityHurt.subscribe(({ hurtEntity, damageSource, damage }) => {
    if (hurtEntity.typeId === IDS.weakpoint) {
      safe("weakpoint", () => onWeakpointHurt(hydras, hurtEntity, damage, damageSource.damagingEntity));
      return;
    }
    trackThreat(hurtEntity, damageSource.damagingEntity, damage);
    // Pasif sisik kristal: panah dan sihir hanya masuk separuh. Pemain dipaksa maju ke titik lemah.
    if (hurtEntity.typeId === IDS.head && RESISTED.has(damageSource.cause)) {
      safe("crystal scales", () => {
        const hc = health(hurtEntity);
        if (hc && hc.currentValue > 0) hc.setCurrentValue(Math.min(hc.effectiveMax, hc.currentValue + damage * 0.5));
      });
      if (Math.random() < 0.5) FX.deflect(hurtEntity);
    }
  });

  // Klik tubuh dengan flint and steel / fire charge (lihat komponen minecraft:interact di hydra.json)
  world.afterEvents.dataDrivenEntityTrigger.subscribe(
    ({ entity, eventId }) => {
      if (eventId !== "mineadd:burn_stump") return;
      const p = entity.dimension.getPlayers({ location: entity.location, maxDistance: 10, closest: 1 })[0];
      cauterize(entity, p);
    },
    { entityTypes: [IDS.body] }
  );

  // Pukul tubuh atau kepala dengan senjata Fire Aspect juga membakar leher
  world.afterEvents.entityHitEntity.subscribe(({ damagingEntity, hitEntity }) => {
    if (damagingEntity.typeId !== "minecraft:player") return;
    if (hitEntity.typeId !== IDS.body) return;
    if (hasFireAspect(damagingEntity)) cauterize(hitEntity, damagingEntity);
  });

  // Kepala menunggang tubuh, tapi arah hadap rider tidak selalu ikut berputar bersama tubuh.
  // Kalau beda, model leher ikut berputar di sekitar seat dan terlihat lepas dari punggung.
  // Jadi tiap tick arah kepala disamakan dengan arah tubuh (menoleh tetap lewat animasi).
  system.runInterval(() => {
    for (const h of hydras.values()) {
      if (!h.body.isValid) continue;
      const yaw = h.body.getRotation().y;
      for (const head of h.heads) {
        if (!head || !head.isValid) continue;
        if (Math.abs(wrapDeg(head.getRotation().y - yaw)) > 0.5) safe("sync yaw", () => head.setRotation({ x: 0, y: yaw }));
      }
    }
  }, 1);

  // /scriptevent mineadd:hydra_arena  -> bangun arena di posisi pemain lalu panggil Hydra
  system.run(() => safe("fxq", () => (FXQ.ultra = world.getDynamicProperty("mineadd:fxq") !== "normal")));
  system.afterEvents.scriptEventReceive.subscribe(({ id, sourceEntity, message }) => {
    if (id === "mineadd:hydra_fx") {
      FXQ.ultra = message.trim() !== "normal";
      world.setDynamicProperty("mineadd:fxq", FXQ.ultra ? "ultra" : "normal");
      world.sendMessage(`§dHydra: kualitas efek ${FXQ.ultra ? "§lULTRA" : "normal"}`);
      return;
    }
    if (id !== "mineadd:hydra_arena") return;
    if (sourceEntity?.typeId !== "minecraft:player") return;
    safe("arena", () => buildArena(/** @type {import("@minecraft/server").Player} */ (sourceEntity)));
  });

  system.runInterval(() => {
    for (const [id, h] of hydras) {
      if (!h.body.isValid) {
        // chunk ter-unload: lupakan dulu, nanti diadopsi lagi saat ter-load
        hydras.delete(id);
        continue;
      }
      safe("think", () => think(h));
    }
  }, BALANCE.thinkInterval);

  // Adopsi hydra yang sudah ada di dunia (setelah load / reload script)
  system.runInterval(() => {
    for (const dimId of ["minecraft:overworld", "minecraft:nether", "minecraft:the_end"]) {
      safe("scan", () => {
        for (const body of world.getDimension(dimId).getEntities({ type: IDS.body })) adopt(body);
      });
    }
  }, 40);
}
