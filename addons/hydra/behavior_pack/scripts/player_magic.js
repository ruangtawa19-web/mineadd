// Sihir player: 7 kitab sihir (1 per elemen Hydra), tiap kitab 3 sihir.
//   ketuk            = sihir 1 (murah, cepat)
//   jongkok + ketuk  = sihir 2 (area)
//   tahan >= 1,5 dtk = ULTIMATE (butuh mana penuh), lingkaran sihir raksasa muncul selama ditahan
// Mana 0..100 disimpan di dynamic property pemain, terisi 5/detik. Efeknya memakai giant.js yang sama dengan Hydra.
import { EntityDamageCause as DC, system, world } from "@minecraft/server";
import { ActionFormData } from "@minecraft/server-ui";
import { HEADS, SCALE, VANILLA as V } from "./config.js";
import { big, cataclysm, geyserColumn, giantBolt, giantProjectile, skyRain, toxicCloud, waterWall } from "./giant.js";
import { scar } from "./scar.js";
import { add, distance, isAlive, normalize, playLayered, rand, safe, scale, shake, sub, vanilla } from "./util.js";

const KEYS = ["ignis", "glacies", "fulgur", "venenum", "terra", "aqua", "umbra"];
export const TOME = (k) => `mineadd:tome_${k}`;
const MANA = "mineadd:mana";
const COST = [12, 30, 100];
const CD = [12, 80, 20 * 30];
const HOLD_ULT = 30; // tick tahan untuk ultimate
const SKIP = new Set(["minecraft:item", "minecraft:xp_orb", "minecraft:arrow", "minecraft:armor_stand", "minecraft:painting"]);

/** @type {Map<string, {slot: number, start: number, timer?: number}>} */
const holding = new Map();
/** @type {Map<string, number[]>} cooldown berakhir di tick berapa, per pemain per sihir */
const cooldown = new Map();

const later = (t, fn) => system.runTimeout(() => safe("player magic", fn), t);
const col = (s) => HEADS[s].color;
const WHITE = { red: 1, green: 1, blue: 1, alpha: 1 };

function mana(p) {
  return /** @type {number} */ (p.getDynamicProperty(MANA) ?? 100);
}
function setMana(p, v) {
  p.setDynamicProperty(MANA, Math.max(0, Math.min(100, v)));
}

/** Musuh di sekitar titik: semua makhluk hidup kecuali pemain (tidak ada friendly fire). */
function foes(caster, p, r) {
  return caster.dimension.getEntities({ location: p, maxDistance: r, excludeTypes: ["minecraft:player"] })
    .filter((e) => isAlive(e) && !SKIP.has(e.typeId) && e.getComponent("minecraft:health"));
}
function hurt(caster, e, amount, cause) {
  safe("pdmg", () => e.applyDamage(amount, { cause, damagingEntity: caster }));
}
function hurtAll(caster, p, r, amount, cause, extra) {
  for (const e of foes(caster, p, r)) {
    const k = 1 - Math.min(1, distance(e.location, p) / r) * 0.6; // tengah lebih sakit
    hurt(caster, e, amount * k, cause);
    if (extra) safe("pextra", () => extra(e));
  }
}

/** Titik bidik: makhluk yang dilihat, atau blok yang dilihat, atau 40 blok ke depan. */
function aim(p) {
  const hit = safe("aim e", () => p.getEntitiesFromViewDirection({ maxDistance: 80 }).find((h) => h.entity.typeId !== "minecraft:player"));
  if (hit) return { ...hit.entity.location };
  const b = safe("aim b", () => p.getBlockFromViewDirection({ maxDistance: 80 }));
  if (b) return { x: b.block.location.x + 0.5, y: b.block.location.y + 1, z: b.block.location.z + 0.5 };
  const v = p.getViewDirection();
  const h = p.getHeadLocation();
  return { x: h.x + v.x * 40, y: p.location.y, z: h.z + v.z * 40 };
}
const hand = (p) => {
  const h = p.getHeadLocation();
  const v = p.getViewDirection();
  return { x: h.x + v.x * 1.2, y: h.y - 0.2 + v.y * 1.2, z: h.z + v.z * 1.2 };
};
const flat = (q, dy = 0.1) => ({ x: q.x, y: q.y + dy, z: q.z });
const around = (q, r) => {
  const a = Math.random() * Math.PI * 2, d = Math.sqrt(Math.random()) * r;
  return { x: q.x + Math.cos(a) * d, y: q.y, z: q.z + Math.sin(a) * d };
};
const fwd = (p) => normalize({ x: p.getViewDirection().x, y: 0, z: p.getViewDirection().z });

// ---------------------------------------------------------------- 21 sihir: SPELLS[elemen] = [sihir1, sihir2, ultimate]

export const SPELLS = [
  // 0 Ignis
  [
    (p) => { // Bola Api
      const to = aim(p), c = col(0);
      playLayered(p.dimension, ["mob.blaze.shoot", "mob.ghast.fireball"], p.location, 3, 0.8);
      giantProjectile(p.dimension, hand(p), to, 10, 1.5, 1.4, c, "fire", () => {
        cataclysm(p.dimension, to, 4, c, "fire");
        hurtAll(p, to, 4, 10, DC.fire, (e) => e.setOnFire(4, true));
      });
    },
    (p) => { // Hujan Meteor
      const to = aim(p), c = col(0);
      skyRain(p.dimension, to, 9, 2.5, c, "fire", 0.6);
      for (let k = 0; k < 6; k++) {
        const q = around(to, 8);
        later(k * 5, () => giantProjectile(p.dimension, { x: q.x + rand(-6, 6), y: q.y + 40, z: q.z + rand(-6, 6) }, q, 14, 0, 1.8, c, "fire", () => {
          cataclysm(p.dimension, q, 4, c, "fire");
          hurtAll(p, q, 4, 9, DC.fire, (e) => e.setOnFire(4, true));
        }));
      }
    },
    (p) => { // ULT: Matahari Jatuh, meteor selebar ~24 blok
      const to = aim(p), c = col(0);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), { red: 1, green: 0.2, blue: 0.05, alpha: 1 }, { size: 18, life: 2.2 });
      skyRain(p.dimension, to, 18, 3, c, "fire", 0.5);
      later(8, () => giantProjectile(p.dimension, { x: to.x + 30, y: to.y + 90, z: to.z - 20 }, to, 36, 0, 12, c, "fire", () => {
        cataclysm(p.dimension, to, 22, c, "fire");
        later(6, () => cataclysm(p.dimension, to, 12, { red: 1, green: 0.95, blue: 0.7, alpha: 1 }));
        hurtAll(p, to, 22, 60, DC.fire, (e) => e.setOnFire(8, true));
      }));
    },
  ],
  // 1 Glacies
  [
    (p) => { // Tombak Es
      const to = aim(p), c = col(1);
      playLayered(p.dimension, ["random.glass", "random.bow"], p.location, 3, 0.7);
      giantBolt(p.dimension, hand(p), { x: to.x, y: to.y + 1, z: to.z }, c, 0.6, 4, 0, 0.35);
      later(2, () => {
        cataclysm(p.dimension, to, 3, c, "ice");
        hurtAll(p, to, 3, 9, DC.freezing, (e) => e.addEffect("slowness", 60, { amplifier: 2 }));
      });
    },
    (p) => { // Badai Salju
      const to = aim(p), c = col(1);
      skyRain(p.dimension, to, 11, 4, { red: 0.9, green: 0.97, blue: 1, alpha: 1 }, "shard", 0.8);
      for (let i = 0; i < 8; i++) later(i * 10, () => hurtAll(p, to, 11, 2.5, DC.freezing, (e) => e.addEffect("slowness", 30, { amplifier: 3 })));
      later(10, () => scar(p.dimension, to, 7, "ice", 0.3));
    },
    (p) => { // ULT: Zaman Es, semua di radius 24 membeku
      const to = p.location, c = col(1);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), c, { size: 24, life: 2 });
      playLayered(p.dimension, ["mob.elderguardian.curse", "random.glass", "mob.warden.sonic_boom"], to, 10, 0.4);
      for (let k = 1; k <= 4; k++) later(k * 4, () => big(p.dimension, "mineadd:hydra_nova", flat(to, 0.4), c, { size: k * 7 }));
      skyRain(p.dimension, to, 22, 3, c, "shard", 0.5);
      later(16, () => {
        cataclysm(p.dimension, to, 16, c, "ice");
        hurtAll(p, to, 24, 40, DC.freezing, (e) => {
          e.addEffect("slowness", 120, { amplifier: 6 });
          e.addEffect("mining_fatigue", 120, { amplifier: 2 });
        });
      });
    },
  ],
  // 2 Fulgur
  [
    (p) => { // Sambaran
      const to = aim(p), c = col(2);
      giantBolt(p.dimension, { x: to.x + rand(-2, 2), y: to.y + 45, z: to.z + rand(-2, 2) }, to, c, 1.6, 9, 2);
      cataclysm(p.dimension, to, 3.5, c, "thunder");
      hurtAll(p, to, 3.5, 11, DC.lightning);
    },
    (p) => { // Rantai Petir: lompat ke 6 musuh
      const c = col(2);
      let from = hand(p);
      const hit = new Set();
      for (let k = 0; k < 6; k++) {
        const next = foes(p, from, 18).filter((e) => !hit.has(e.id)).sort((a, b) => distance(a.location, from) - distance(b.location, from))[0];
        if (!next) break;
        hit.add(next.id);
        const a = from, b = { x: next.location.x, y: next.location.y + 1, z: next.location.z };
        later(k * 3, () => {
          giantBolt(p.dimension, a, b, c, 0.9, 6, 1);
          big(p.dimension, "mineadd:hydra_meteor_glow", b, c, { size: 2.5 });
          hurt(p, next, 9, DC.lightning);
          playLayered(p.dimension, ["ambient.weather.lightning.impact"], b, 3, 1.2);
        });
        from = b;
      }
    },
    (p) => { // ULT: Penghakiman Langit
      const to = aim(p), c = col(2);
      skyRain(p.dimension, to, 20, 3.5, { red: 0.7, green: 0.8, blue: 1, alpha: 1 }, "streak", 0.4);
      for (let k = 0; k < 14; k++) {
        later(6 + k * 3, () => {
          const q = around(to, 18);
          giantBolt(p.dimension, { x: q.x + rand(-5, 5), y: q.y + 70, z: q.z + rand(-5, 5) }, q, c, 2.5, 11, 3, 0.4);
          cataclysm(p.dimension, q, 4, c, k % 3 === 0 ? "thunder" : undefined);
          hurtAll(p, q, 4, 12, DC.lightning);
        });
      }
      later(52, () => {
        giantBolt(p.dimension, { x: to.x, y: to.y + 90, z: to.z }, to, c, 7, 14, 4, 0.6);
        cataclysm(p.dimension, to, 14, c, "thunder");
        hurtAll(p, to, 14, 35, DC.lightning);
      });
    },
  ],
  // 3 Venenum
  [
    (p) => { // Bola Asam
      const to = aim(p), c = col(3);
      playLayered(p.dimension, ["mob.witch.throw", "mob.slime.attack"], p.location, 3, 0.7);
      giantProjectile(p.dimension, hand(p), to, 10, 3, 1.3, c, "fire", () => {
        cataclysm(p.dimension, to, 3.5, c, "poison");
        toxicCloud(p.dimension, to, 4, c, 3);
        hurtAll(p, to, 4, 7, DC.magic, (e) => e.addEffect("poison", 100, { amplifier: 1 }));
      });
    },
    (p) => { // Kabut Racun di sekitar diri
      const to = p.location, c = col(3);
      toxicCloud(p.dimension, to, 10, c, 5);
      playLayered(p.dimension, ["mob.ghast.moan", "random.fizz"], to, 5, 0.6);
      for (let i = 0; i < 10; i++) later(i * 10, () => hurtAll(p, to, 10, 2, DC.magic, (e) => {
        e.addEffect("poison", 60, { amplifier: 1 });
        e.addEffect("weakness", 60, { amplifier: 0 });
      }));
    },
    (p) => { // ULT: Rawa Maut
      const to = aim(p), c = col(3);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), c, { size: 20, life: 6 });
      skyRain(p.dimension, to, 18, 4, c, "streak", 0.6);
      toxicCloud(p.dimension, to, 18, c, 6);
      for (let k = 0; k < 8; k++) later(10 + k * 12, () => {
        const q = around(to, 15);
        cataclysm(p.dimension, q, 5, c, "poison");
        hurtAll(p, q, 5, 10, DC.magic);
      });
      for (let i = 0; i < 12; i++) later(i * 10, () => hurtAll(p, to, 18, 3, DC.magic, (e) => {
        e.addEffect("wither", 60, { amplifier: 1 });
        e.addEffect("slowness", 40, { amplifier: 2 });
      }));
    },
  ],
  // 4 Terra
  [
    (p) => { // Lempar Batu
      const to = aim(p), c = col(4);
      playLayered(p.dimension, ["mob.irongolem.throw"], p.location, 3, 0.7);
      giantProjectile(p.dimension, hand(p), to, 12, 4, 1.8, c, "rock", () => {
        cataclysm(p.dimension, to, 4, { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 }, "earth");
        hurtAll(p, to, 4, 12, DC.entityAttack);
      });
    },
    (p) => { // Gempa di sekitar diri
      const to = p.location, c = col(4);
      playLayered(p.dimension, ["mace.heavy_smash_ground", "mob.warden.dig"], to, 6, 0.5);
      shake(p.dimension, to, 30, 0.8, 1.2);
      for (let k = 1; k <= 5; k++) later(k * 3, () => {
        big(p.dimension, "mineadd:hydra_nova", flat(to, 0.3), c, { size: k * 3.2 });
        vanilla(p.dimension, V.roar, flat(around(to, k * 3), 0.5));
      });
      later(6, () => scar(p.dimension, to, 8, "earth", 0.4));
      hurtAll(p, to, 16, 10, DC.entityAttack, (e) => e.applyKnockback({ x: 0, z: 0 }, 1.2));
    },
    (p) => { // ULT: Hantaman Gunung, bongkah batu selebar ~28 blok
      const to = aim(p), c = { red: 0.65, green: 0.45, blue: 0.25, alpha: 1 };
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, 0.2), col(4), { size: 18, life: 2.4 });
      later(10, () => giantProjectile(p.dimension, { x: to.x - 25, y: to.y + 80, z: to.z + 15 }, to, 38, 0, 14, c, "rock", () => {
        cataclysm(p.dimension, to, 20, c, "earth");
        for (let k = 0; k < 8; k++) later(k * 2, () => vanilla(p.dimension, V.boom, flat(around(to, 16), 1)));
        hurtAll(p, to, 20, 55, DC.entityAttack, (e) => e.applyKnockback({ x: 0, z: 0 }, 1.5));
      }));
    },
  ],
  // 5 Aqua
  [
    (p) => { // Peluru Air x3
      const c = col(5);
      for (let k = 0; k < 3; k++) later(k * 4, () => {
        const to = aim(p);
        playLayered(p.dimension, ["random.splash", "item.trident.throw"], p.location, 3, 1);
        giantProjectile(p.dimension, hand(p), to, 6, 0, 0.9, c, "fire", () => {
          cataclysm(p.dimension, to, 2.5, c);
          hurtAll(p, to, 2.5, 6, DC.drowning);
        });
      });
    },
    (p) => { // Mata Air Penyembuh: pulihkan diri & pemain sekitar
      const to = p.location, c = col(5);
      geyserColumn(p.dimension, to, 14, c);
      playLayered(p.dimension, ["beacon.power", "random.totem"], to, 4, 0.9);
      for (const q of p.dimension.getPlayers({ location: to, maxDistance: 12 })) {
        safe("heal", () => q.addEffect("regeneration", 120, { amplifier: 2 }));
        safe("heal2", () => q.addEffect("instant_health", 1, { amplifier: 1 }));
        safe("fire", () => q.extinguishFire(false));
      }
    },
    (p) => { // ULT: Tsunami selebar ~36 blok setinggi ~16 blok
      const c = col(5), d = fwd(p);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(p.location, 0.2), c, { size: 14, life: 1.5 });
      const hit = new Set();
      later(10, () => waterWall(p.dimension, add(p.location, scale(d, 4)), d, 60, 36, 16, c, 20, 2, (f) => {
        for (const e of foes(p, f, 20)) {
          if (hit.has(e.id)) continue;
          const rel = sub(e.location, f);
          if (Math.abs(rel.x * d.x + rel.z * d.z) > 5 || Math.abs(rel.x * -d.z + rel.z * d.x) > 18) continue;
          hit.add(e.id);
          hurt(p, e, 40, DC.drowning);
          safe("wave", () => e.applyKnockback({ x: d.x * 5, z: d.z * 5 }, 1));
        }
      }));
    },
  ],
  // 6 Umbra
  [
    (p) => { // Tombak Bayangan
      const to = aim(p), c = col(6);
      playLayered(p.dimension, ["mob.endermen.portal", "mob.wither.shoot"], p.location, 3, 0.7);
      giantBolt(p.dimension, hand(p), { x: to.x, y: to.y + 1, z: to.z }, c, 1.2, 3, 0, 0.4);
      big(p.dimension, "mineadd:hydra_meteor_glow", flat(to, 1), c, { size: 3 });
      hurtAll(p, to, 3, 12, DC.magic, (e) => e.addEffect("darkness", 60, { amplifier: 0 }));
    },
    (p) => { // Langkah Bayangan: teleport ke titik bidik (maks 24 blok)
      const c = col(6), from = p.location;
      let to = aim(p);
      if (distance(to, from) > 24) to = add(from, scale(normalize(sub(to, from)), 24));
      big(p.dimension, "mineadd:hydra_inferno_smoke", flat(from, 1), c, { size: 4 });
      safe("tp", () => p.teleport({ x: to.x, y: to.y + 0.2, z: to.z }));
      big(p.dimension, "mineadd:hydra_nova", flat(to, 0.3), c, { size: 8 });
      playLayered(p.dimension, ["mob.endermen.portal"], to, 3, 0.6);
      hurtAll(p, to, 5, 8, DC.magic);
    },
    (p) => { // ULT: Lubang Hitam, menyedot 4 detik lalu meledak
      const to = flat(aim(p), 6), c = col(6);
      big(p.dimension, "mineadd:hydra_sigil_ground", flat(to, -5.8), c, { size: 20, life: 4.5 });
      playLayered(p.dimension, ["mob.wither.spawn", "portal.trigger"], to, 8, 0.4);
      for (let i = 0; i < 40; i++) later(i * 2, () => {
        big(p.dimension, "mineadd:hydra_meteor", to, { red: 0.02, green: 0, blue: 0.05, alpha: 1 }, { size: 4 + i * 0.08 });
        if (i % 2 === 0) big(p.dimension, "mineadd:hydra_gather", to, c, { size: 20 });
        if (i % 4 === 0) for (const e of foes(p, to, 22)) {
          const pull = normalize(sub(to, e.location));
          safe("pull", () => e.applyKnockback({ x: pull.x * 1.4, z: pull.z * 1.4 }, 0.15));
          hurt(p, e, 2, DC.magic);
        }
      });
      later(82, () => {
        cataclysm(p.dimension, to, 16, c, "void");
        hurtAll(p, to, 16, 45, DC.magic);
      });
    },
  ],
];
export const SPELL_NAMES = [
  ["Bola Api", "Hujan Meteor", "Matahari Jatuh"],
  ["Tombak Es", "Badai Salju", "Zaman Es"],
  ["Sambaran", "Rantai Petir", "Penghakiman Langit"],
  ["Bola Asam", "Kabut Racun", "Rawa Maut"],
  ["Lempar Batu", "Gempa", "Hantaman Gunung"],
  ["Peluru Air", "Mata Air Penyembuh", "Tsunami"],
  ["Tombak Bayangan", "Langkah Bayangan", "Lubang Hitam"],
];

// ---------------------------------------------------------------- input & mana

function cast(p, slot, n) {
  const cds = cooldown.get(p.id) ?? [0, 0, 0];
  const now = system.currentTick;
  if (cds[n] > now) {
    p.onScreenDisplay.setActionBar(`§7${SPELL_NAMES[slot][n]} siap dalam ${Math.ceil((cds[n] - now) / 20)} dtk`);
    return;
  }
  if (mana(p) < COST[n]) {
    p.onScreenDisplay.setActionBar(`§9Mana kurang (${Math.floor(mana(p))}/${COST[n]})`);
    playLayered(p.dimension, ["note.bass"], p.location, 1, 0.5);
    return;
  }
  setMana(p, mana(p) - COST[n]);
  cds[n] = now + CD[n];
  cooldown.set(p.id, cds);
  if (n === 2) p.onScreenDisplay.setTitle(`§l${SPELL_NAMES[slot][n]}`, { fadeInDuration: 2, stayDuration: 20, fadeOutDuration: 8, subtitle: "" });
  else p.onScreenDisplay.setActionBar(`§d${SPELL_NAMES[slot][n]}`);
  // lingkaran sihir di depan tangan untuk tiap rapalan
  big(p.dimension, "mineadd:hydra_sigil", hand(p), col(slot), { size: n === 0 ? 0.8 : 1.5, life: 0.5 });
  playLayered(p.dimension, n === 2 ? ["mob.evocation_illager.cast_spell", "mob.enderdragon.growl"] : ["mob.evocation_illager.cast_spell"], p.location, 3, n === 2 ? 0.5 : 1.2);
  safe("spell", () => SPELLS[slot][n](p));
}

/** Menu sihir: semua sihir dari kitab yang dibawa, dengan ikon. Dibuka dengan mengetuk kitab sambil menatap ke bawah. */
function openMenu(p) {
  const inv = p.getComponent("minecraft:inventory")?.container;
  const owned = new Set();
  if (inv) for (let i = 0; i < inv.size; i++) { const s = slotOf(inv.getItem(i)); if (s >= 0) owned.add(s); }
  const list = [];
  const form = new ActionFormData().title("§l§5Sihir").body(`§bMana ${Math.floor(mana(p))}/100`);
  for (const slot of [...owned].sort()) {
    for (let n = 0; n < 3; n++) {
      const ready = (cooldown.get(p.id)?.[n] ?? 0) <= system.currentTick && mana(p) >= COST[n];
      form.button(`${ready ? "§f" : "§8"}${n === 2 ? "§l" : ""}${SPELL_NAMES[slot][n]}\n§7${["ketuk", "area", "ULTIMATE"][n]} - ${COST[n]} mana`, `textures/items/mineadd_tome_${KEYS[slot]}`);
      list.push([slot, n]);
    }
  }
  form.show(/** @type {any} */ (p)).then((r) => {
    if (r.canceled || r.selection === undefined) return;
    const [slot, n] = list[r.selection];
    cast(p, slot, n);
  }).catch(() => {});
}

function slotOf(item) {
  if (!item) return -1;
  return KEYS.findIndex((k) => item.typeId === TOME(k));
}

export function startPlayerMagic() {
  world.afterEvents.itemStartUse.subscribe(({ itemStack, source }) => {
    const slot = slotOf(itemStack);
    if (slot < 0 || source.typeId !== "minecraft:player") return;
    const p = source;
    const st = { slot, start: system.currentTick, timer: 0 };
    holding.set(p.id, st);
    // selama ditahan: energi berkumpul; setelah HOLD_ULT tick, lingkaran ultimate raksasa
    st.timer = system.runInterval(() => {
      if (!isAlive(p) || holding.get(p.id) !== st) return system.clearRun(st.timer ?? 0);
      const t = system.currentTick - st.start;
      if (t < 6) return;
      big(p.dimension, "mineadd:hydra_gather", hand(p), col(slot), { size: t >= HOLD_ULT ? 6 : 3 });
      if (t === HOLD_ULT) {
        const full = mana(p) >= COST[2];
        p.onScreenDisplay.setActionBar(full ? `§l§6ULTIMATE SIAP: ${SPELL_NAMES[slot][2]} §r§7(lepas)` : "§9Mana belum penuh untuk ultimate");
        if (full) {
          big(p.dimension, "mineadd:hydra_sigil_ground", flat(p.location, 0.2), col(slot), { size: 8, life: 3 });
          playLayered(p.dimension, ["beacon.activate", "mob.warden.sonic_charge"], p.location, 3, 0.8);
        }
      }
    }, 3);
  });
  /** @param {{ itemStack?: any, source: any }} ev */
  const release = ({ itemStack, source }) => {
    if (source.typeId !== "minecraft:player") return;
    const st = holding.get(source.id);
    if (!st) return;
    holding.delete(source.id);
    safe("clear", () => system.clearRun(st.timer ?? 0));
    if (itemStack && slotOf(itemStack) !== st.slot) return;
    const t = system.currentTick - st.start;
    const p = /** @type {import("@minecraft/server").Player} */ (source);
    if (t < HOLD_ULT && p.getRotation().x > 70) return openMenu(p); // menatap ke bawah + ketuk = menu
    if (t >= HOLD_ULT) cast(p, st.slot, 2);
    else cast(p, st.slot, p.isSneaking ? 1 : 0);
  };
  world.afterEvents.itemReleaseUse.subscribe(release);
  world.afterEvents.itemStopUse.subscribe(release);

  // mana terisi + bar mana saat memegang kitab
  system.runInterval(() => {
    for (const p of world.getAllPlayers()) {
      const m = mana(p);
      if (m < 100) setMana(p, m + 2.5);
      const held = safe("held", () => p.getComponent("minecraft:inventory")?.container?.getItem(p.selectedSlotIndex));
      const slot = slotOf(held);
      if (slot < 0 || holding.has(p.id)) continue;
      const bars = Math.round(mana(p) / 5);
      safe("bar", () => p.onScreenDisplay.setActionBar(`§b${"|".repeat(bars)}§8${"|".repeat(20 - bars)} §f${Math.floor(mana(p))} §7mana  §8ketuk/jongkok/tahan/lihat bawah=menu`));
    }
  }, 10);
}

