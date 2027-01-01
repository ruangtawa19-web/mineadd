// Generator mob musuh: entity BP + client entity + loot table + spawn rules (+ data skill sihir).
import { ID_RE, REF_RE, clamp, isHex, json, jsString, langText, num, ref } from "../util.js";
import { autoModelSpec, modelAsUpload } from "./model.js";
import { ATTACK_KINDS, breathProjectileFiles, resolveGenModel, visualFiles } from "./visual.js";

export const MOB_DEFAULTS = {
  id: "",
  name: "",
  rank: "biasa", // biasa | elit | minibos | bos
  health: 30,
  attack: 4,
  speed: 0.25,
  followRange: 24,
  armor: 0, // 0..0.8 pengurang knockback
  xp: 5,
  burnsInDaylight: false,
  fireImmune: false,
  scale: 1,
  eggBase: "#3b2a4a",
  eggOverlay: "#c0392b",
  model: "auto",
  autoTemplate: "humanoid",
  autoDetail: "",
  autoPattern: "",
  autoGlowPattern: "none",
  autoGlow: "#c77dff",
  autoBreath: "none",
  modelRef: "", // id model dari tab Model (kalau model = "gen")
  geoFile: null,
  animFile: null,
  humanoidBones: false,
  textureFile: null,
  attackCompanions: true,
  drops: "minecraft:bone 0-2 100%\nminecraft:rotten_flesh 0-1 50%",
  spawn: {
    natural: false, // false = cuma lewat spawner dungeon / spawn egg
    biomeTag: "monster",
    surface: true,
    underground: true,
    maxLight: 7,
    weight: 40,
    herdMin: 1,
    herdMax: 3,
  },
  soundAmbient: "",
  soundHurt: "",
  soundDeath: "",
  spells: "", // id sihir dari Spell Generator, pisah koma (contoh: ignis.bola.C)
  spellIntervalTicks: 100,
  // Pola dari Hydra: cara memilih target, fase per HP, ketahanan
  personality: "terdekat", // terdekat | pendendam | oportunis | pemanggil
  phases: "", // per baris: "50%: ignis.hujan.A, fulgur.rantai.B"
  resistProjectile: 0, // persen pengurangan damage panah/proyektil
  resistMagic: 0, // persen pengurangan damage sihir
};

export const PERSONALITIES = {
  terdekat: "Serang yang paling dekat",
  pendendam: "Serang yang terakhir melukainya",
  oportunis: "Serang yang HP-nya paling rendah",
  pemanggil: "Jaga jarak, utamakan sihir",
};

/** "50%: a.b.C, d.e.S" -> {hp: 0.5, spells: [...]} */
export function parsePhaseLine(line) {
  const m = String(line).trim().match(/^(\d{1,3})\s*%\s*:\s*(.+)$/);
  if (!m) return null;
  const hp = Number(m[1]);
  if (hp <= 0 || hp >= 100) return null;
  return { hp: hp / 100, spells: m[2].split(",").map((s) => s.trim()).filter(Boolean) };
}

const RANK_BAR = { biasa: false, elit: false, minibos: true, bos: true };

/** "minecraft:bone 0-2 50%" -> {item,min,max,chance} */
export function parseDropLine(line) {
  const m = String(line).trim().match(/^(\S+)(?:\s+(\d+)(?:-(\d+))?)?(?:\s+(\d+(?:\.\d+)?)%)?$/);
  if (!m) return null;
  const min = m[2] ? Number(m[2]) : 1;
  const max = m[3] ? Number(m[3]) : min;
  return { item: ref(m[1]), min: Math.min(min, max), max: Math.max(min, max), chance: m[4] ? Number(m[4]) / 100 : 1 };
}

/** @param {typeof MOB_DEFAULTS} input @param {{namespace: string}} project @param {{spellIds?: Set<string>}} [ctx] */
export function generateMob(input, project, ctx = {}) {
  const ns = project.namespace;
  const m = { ...MOB_DEFAULTS, ...input, spawn: { ...MOB_DEFAULTS.spawn, ...(input.spawn ?? {}) } };
  const errors = [];
  const warnings = [];
  if (!ID_RE.test(m.id)) errors.push("ID mob wajib diisi, hanya huruf kecil, angka, dan _.");
  if (!langText(m.name)) errors.push("Nama tampilan mob wajib diisi.");
  if (!isHex(m.eggBase) || !isHex(m.eggOverlay)) errors.push("Warna spawn egg harus format #rrggbb.");

  const fullId = `${ns}:${m.id}`;
  const health = clamp(Math.round(num(m.health, 20)), 1, 100000);
  const scale = clamp(num(m.scale, 1), 0.1, 20);
  if (health > 1024 && m.rank !== "bos") warnings.push("HP di atas 1024 untuk mob non-bos. Yakin?");
  if (scale > 4) warnings.push("Skala di atas 4: hitbox besar susah jalan di dungeon sempit (Hydra pakai hitbox terbatas + custom_hit_test).");

  // ---------- drops -> loot table ----------
  const pools = [];
  for (const line of String(m.drops ?? "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean)) {
    const d = parseDropLine(line);
    if (!d || !REF_RE.test(d.item)) {
      errors.push(`Baris drop tidak terbaca: "${line}" (contoh: minecraft:bone 0-2 50%)`);
      continue;
    }
    const pool = {
      rolls: 1,
      entries: [{ type: "item", name: d.item, weight: 1, functions: [{ function: "set_count", count: { min: d.min, max: d.max } }] }],
    };
    if (d.chance < 1) pool.conditions = [{ condition: "random_chance_with_looting", chance: d.chance, looting_multiplier: 0.05 }];
    pools.push(pool);
  }
  const lootPath = `loot_tables/entities/${ns}/${m.id}.json`;

  // ---------- target ----------
  const targets = [{ filters: { test: "is_family", subject: "other", value: "player" }, max_dist: num(m.followRange, 24) }];
  if (m.attackCompanions) targets.push({ filters: { test: "is_family", subject: "other", value: `${ns}_companion` }, max_dist: num(m.followRange, 24) });

  const components = {
    "minecraft:type_family": { family: ["monster", "mob", `${ns}_mob`, `${ns}_rank_${m.rank}`] },
    "minecraft:health": { value: health, max: health },
    "minecraft:attack": { damage: clamp(num(m.attack, 4), 0, 10000) },
    "minecraft:collision_box": { width: round(0.6 * Math.min(scale, 4)), height: round(1.9 * Math.min(scale, 4)) },
    "minecraft:movement": { value: clamp(num(m.speed, 0.25), 0.05, 2) },
    "minecraft:movement.basic": {},
    "minecraft:jump.static": {},
    "minecraft:navigation.walk": { can_path_over_water: true, avoid_water: false, can_open_doors: m.rank !== "biasa" },
    "minecraft:can_climb": {},
    "minecraft:physics": {},
    "minecraft:pushable": { is_pushable: scale < 2, is_pushable_by_piston: true },
    "minecraft:follow_range": { value: num(m.followRange, 24), max: num(m.followRange, 24) },
    "minecraft:knockback_resistance": { value: clamp(num(m.armor, 0), 0, 1) },
    "minecraft:loot": { table: lootPath },
    "minecraft:experience_reward": { on_death: `q.last_hit_by_player ? ${Math.max(0, Math.round(num(m.xp, 5)))} : 0` },
    "minecraft:nameable": {},
    "minecraft:behavior.float": { priority: 0 },
    "minecraft:behavior.melee_box_attack": { priority: 3, speed_multiplier: 1.2, track_target: true },
    "minecraft:behavior.hurt_by_target": { priority: 1 },
    "minecraft:behavior.nearest_attackable_target": { priority: 2, must_see: true, reselect_targets: true, within_radius: num(m.followRange, 24), entity_types: targets },
    "minecraft:behavior.random_stroll": { priority: 6, speed_multiplier: 0.8 },
    "minecraft:behavior.look_at_player": { priority: 7, look_distance: 8 },
    "minecraft:behavior.random_look_around": { priority: 8 },
  };
  if (m.rank === "biasa" || m.rank === "elit") components["minecraft:despawn"] = { despawn_from_distance: {} };
  else components["minecraft:persistent"] = {};
  if (m.burnsInDaylight) components["minecraft:burns_in_daylight"] = {};
  if (m.fireImmune) components["minecraft:fire_immune"] = true;
  if (RANK_BAR[m.rank]) components["minecraft:boss"] = { should_darken_sky: m.rank === "bos", hud_range: 55, name: langText(m.name) };

  const resolved = resolveGenModel(m, ctx.models, modelAsUpload, errors, warnings, autoModelSpec);
  const vis = visualFiles({ ...resolved, scale }, { ns, fileId: m.id, fullId, label: "mob", attackProp: `${ns}:atk` });
  errors.push(...vis.errors);
  warnings.push(...vis.warnings);

  // ---------- pola serangan (beberapa jenis, dipilih server) ----------
  const description = { identifier: fullId, is_spawnable: true, is_summonable: true };
  const entity = { description, components };
  const extraFiles = [];
  if (vis.attacks?.length > 1) {
    const att = attackBehavior(vis.attacks, { ns, id: m.id, damage: components["minecraft:attack"].damage, scale, breath: resolved.breath });
    delete components["minecraft:behavior.melee_box_attack"];
    description.properties = att.properties;
    entity.component_groups = att.groups;
    entity.events = att.events;
    Object.assign(components, att.components);
    extraFiles.push(...att.files);
  }
  const files = [{ path: `behavior_pack/entities/${m.id}.json`, content: json({ format_version: "1.21.90", "minecraft:entity": entity }) }];
  files.push(vis.client, ...vis.files, ...extraFiles);
  files.push({ path: `behavior_pack/${lootPath}`, content: json({ pools }) });

  // ---------- spawn alami ----------
  if (m.spawn.natural) {
    if (m.rank === "minibos" || m.rank === "bos") warnings.push("Mini-bos/bos spawn alami di dunia jarang diinginkan. Biasanya lewat dungeon/arena saja.");
    const cond = {
      "minecraft:brightness_filter": { min: 0, max: clamp(Math.round(num(m.spawn.maxLight, 7)), 0, 15), adjust_for_weather: true },
      "minecraft:difficulty_filter": { min: "easy", max: "hard" },
      "minecraft:weight": { default: clamp(Math.round(num(m.spawn.weight, 40)), 1, 1000) },
      "minecraft:herd": { min_size: clamp(num(m.spawn.herdMin, 1), 1, 10), max_size: clamp(num(m.spawn.herdMax, 3), 1, 10) },
      "minecraft:biome_filter": { test: "has_biome_tag", value: String(m.spawn.biomeTag || "monster") },
    };
    if (m.spawn.surface) cond["minecraft:spawns_on_surface"] = {};
    if (m.spawn.underground) cond["minecraft:spawns_underground"] = {};
    if (!m.spawn.surface && !m.spawn.underground) errors.push("Spawn alami aktif tapi permukaan dan bawah tanah dua-duanya mati.");
    files.push({
      path: `behavior_pack/spawn_rules/${m.id}.json`,
      content: json({ format_version: "1.8.0", "minecraft:spawn_rules": { description: { identifier: fullId, population_control: "monster" }, conditions: [cond] } }),
    });
  }

  // ---------- skill sihir (data untuk script) ----------
  const spells = String(m.spells ?? "").split(",").map((s) => s.trim()).filter(Boolean);
  const phases = [];
  for (const line of String(m.phases ?? "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean)) {
    const p = parsePhaseLine(line);
    if (!p) errors.push(`Baris fase tidak terbaca: "${line}" (contoh: 50%: ignis.hujan.A, fulgur.rantai.B)`);
    else phases.push(p);
  }
  phases.sort((a, b) => b.hp - a.hp);
  if (!(m.personality in PERSONALITIES)) errors.push(`Sifat "${m.personality}" tidak dikenal.`);
  const allSpells = [...spells, ...phases.flatMap((p) => p.spells)];
  if (ctx.spellIds) {
    const unknown = [...new Set(allSpells)].filter((s) => !ctx.spellIds.has(s));
    if (unknown.length) warnings.push(`ID sihir tidak ada di Spell Generator: ${unknown.join(", ")}`);
  }
  files.push({
    path: `behavior_pack/scripts/data/mobs/${m.id}.js`,
    content:
      "// Dibuat oleh Mineadd Generator. Aman diedit manual.\n" +
      `export default {\n  id: ${jsString(fullId)},\n  name: ${jsString(langText(m.name))},\n  rank: ${jsString(m.rank)},\n` +
      `  spells: ${JSON.stringify(spells)},\n  spellIntervalTicks: ${clamp(Math.round(num(m.spellIntervalTicks, 100)), 20, 12000)},\n` +
      `  personality: ${jsString(m.personality)},\n  phases: ${JSON.stringify(phases)},\n` +
      `  resist: ${JSON.stringify({ projectile: clamp(num(m.resistProjectile, 0), 0, 95) / 100, magic: clamp(num(m.resistMagic, 0), 0, 95) / 100 })},\n};\n`,
  });
  if (allSpells.length || phases.length || num(m.resistProjectile, 0) || num(m.resistMagic, 0)) warnings.push("Sihir, fase, sifat, dan ketahanan dijalankan script yang membaca data/mobs. Runtime-nya belum ada (menyusul bersama runtime sihir).");

  const snippets = [
    { target: "resource_pack/texts/id_ID.lang (dan en_US.lang)", text: `entity.${fullId}.name=${langText(m.name)}\nitem.spawn_egg.entity.${fullId}.name=Telur Spawn ${langText(m.name)}` },
  ];
  return { files, snippets, errors, warnings };
}

function round(v) {
  return Math.round(v * 100) / 100;
}

/**
 * Perilaku serangan profesional (dipelajari dari add-on mob populer + mob vanilla):
 * - melee pakai behavior.delayed_attack: damage jatuh di detik benturan animasi (hit_delay_pct), bukan di frame pertama;
 * - hentak pakai behavior.knockback_roar (damage area + terpental);
 * - semburan pakai behavior.ranged_attack + shooter proyektil tak terlihat (efek sesuai elemen);
 * - tiap 3-6 detik timer memilih jenis serangan berikutnya secara acak (semburan/hentak hanya saat ada target),
 *   lalu menyimpan pilihannya di entity property supaya klien memutar animasi yang sama.
 */
export function attackBehavior(attacks, { ns, id, damage, scale, breath }) {
  const prop = `${ns}:atk`;
  const groups = {};
  const names = attacks.map((_, i) => `${ns}:serang_${i}`);
  const entries = [];
  const files = [];
  attacks.forEach((a, i) => {
    const K = ATTACK_KINDS[a.kind] ?? ATTACK_KINDS.bite;
    const len = Math.max(0.2, a.length);
    const dmg = Math.max(1, Math.round(damage * K.dmg));
    let g;
    if (a.kind === "stomp") {
      g = {
        "minecraft:behavior.knockback_roar": {
          priority: 3,
          duration: round(len),
          attack_time: round(Math.min(len, K.impact)),
          knockback_damage: dmg,
          knockback_horizontal_strength: 3,
          knockback_vertical_strength: 2,
          knockback_range: Math.round(3 + scale * 1.5),
          knockback_filters: { test: "is_family", subject: "other", operator: "!=", value: `${ns}_mob` },
          damage_filters: { test: "is_family", subject: "other", operator: "!=", value: `${ns}_mob` },
          cooldown_time: 4,
        },
      };
    } else if (a.kind === "breath") {
      const kind = breath && breath !== "none" ? breath : "api";
      files.push(...breathProjectileFiles(kind, ns, id, damage * K.dmg));
      g = {
        "minecraft:shooter": { def: `${ns}:${id}_semburan` },
        "minecraft:behavior.ranged_attack": {
          priority: 3,
          attack_interval_min: round(len * 0.9),
          attack_interval_max: round(len * 1.3),
          attack_radius: round(8 + scale * 2),
          burst_shots: 5,
          burst_interval: 0.15,
          speed_multiplier: 1,
        },
      };
    } else {
      g = {
        "minecraft:behavior.delayed_attack": {
          priority: 3,
          track_target: true,
          speed_multiplier: 1.2,
          reach_multiplier: K.reach ?? 1.5,
          attack_duration: round(len),
          hit_delay_pct: round(Math.min(0.95, K.impact / len)),
        },
        "minecraft:attack": { damage: dmg },
      };
    }
    groups[names[i]] = g;
    const entry = { weight: a.kind === "bite" ? 30 : 20, add: { component_groups: [names[i]] }, remove: { component_groups: names.filter((n) => n !== names[i]) }, set_property: { [prop]: i } };
    if (a.kind === "breath" || a.kind === "stomp") entry.filters = { test: "has_target", value: true };
    entries.push(entry);
  });
  const first = Math.max(0, attacks.findIndex((a) => a.kind !== "breath" && a.kind !== "stomp"));
  return {
    properties: { [prop]: { type: "int", range: [0, attacks.length - 1], default: first, client_sync: true } },
    groups,
    components: { "minecraft:timer": { looping: true, time: [3, 6], randomInterval: true, time_down_event: { event: `${ns}:pilih_serangan` } } },
    events: {
      "minecraft:entity_spawned": { add: { component_groups: [names[first]] }, set_property: { [prop]: first } },
      [`${ns}:pilih_serangan`]: { randomize: entries },
    },
    files,
  };
}
