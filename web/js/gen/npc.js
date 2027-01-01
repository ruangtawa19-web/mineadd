import { ID_RE, clamp, constName, isHex, json, jsString, langText, num, ref } from "../util.js";
import { autoModelSpec, modelAsUpload } from "./model.js";
import { dataUrlToBytes, readGeoIdentifier, resolveGenModel, visualFiles } from "./visual.js";

export { dataUrlToBytes, readGeoIdentifier };

export const NPC_DEFAULTS = {
  id: "",
  name: "",
  health: 120,
  attack: 6,
  speed: 0.3,
  scale: 0.9375,
  tameItem: "minecraft:diamond",
  followStart: 8,
  followStop: 3,
  aggroRadius: 16,
  eggBase: "#6e32aa",
  eggOverlay: "#f0c85a",
  // "humanoid" = pakai geometry.humanoid.custom bawaan game (skin ala Steve)
  // "custom"   = pakai .geo.json hasil Blockbench yang di-upload
  model: "auto",
  autoTemplate: "humanoid",
  autoDetail: "",
  autoPattern: "",
  autoGlowPattern: "none",
  autoGlow: "#c77dff",
  autoBreath: "none",
  modelRef: "", // id model dari tab Model (kalau model = "gen")
  geoFile: null, // { name, text } kalau model custom
  animFile: null, // { name, text } .animation.json dari Blockbench
  humanoidBones: false, // true kalau model custom pakai nama bone standar (head, body, rightArm, ...)
  textureFile: null, // { name, dataUrl } png
  soundAmbient: "",
  soundHurt: "",
  soundDeath: "",
  skill: {
    name: "",
    intervalTicks: 100,
    range: 12,
    damage: 7,
    particle: "mineadd:arcane_spark",
    sounds: "mob.evocation_illager.cast_spell, random.orb",
  },
};

/**
 * @param {typeof NPC_DEFAULTS} input
 * @param {{namespace: string}} project
 */
export function generateNpc(input, project, ctx = {}) {
  const ns = project.namespace;
  const n = { ...NPC_DEFAULTS, ...input, skill: { ...NPC_DEFAULTS.skill, ...(input.skill ?? {}) } };
  const errors = [];
  const warnings = [];

  if (!ID_RE.test(n.id)) errors.push("ID NPC wajib diisi, hanya huruf kecil, angka, dan _.");
  if (!langText(n.name)) errors.push("Nama tampilan NPC wajib diisi.");

  const health = clamp(Math.round(num(n.health, 120)), 1, 2048);
  const attack = clamp(num(n.attack, 6), 0, 1000);
  const speed = clamp(num(n.speed, 0.3), 0.05, 2);
  const scale = clamp(num(n.scale, 1), 0.1, 10);
  const aggro = clamp(num(n.aggroRadius, 16), 1, 64);
  const tameItem = ref(n.tameItem);
  if (speed > 0.6) warnings.push("Speed di atas 0.6 itu sangat cepat (pemain jalan ~0.1 di skala ini). Cek lagi.");
  if (!isHex(n.eggBase) || !isHex(n.eggOverlay)) errors.push("Warna spawn egg harus format #rrggbb.");

  const fullId = `${ns}:companion_${n.id}`;
  const base = `companion_${n.id}`;

  // ---------- model, animasi, tekstur ----------
  const vis = visualFiles({ ...resolveGenModel(n, ctx.models, modelAsUpload, errors, warnings, autoModelSpec), scale }, { ns, fileId: base, fullId, label: "NPC" });
  errors.push(...vis.errors);
  warnings.push(...vis.warnings);
  // path file lama tetap: model/tekstur pakai id pendek
  const files = vis.files.map((f) => ({ ...f, path: f.path.replace(`/${base}.`, `/${n.id}.`) }));
  const client = JSON.parse(vis.client.content);
  client["minecraft:client_entity"].description.textures.default = `textures/entity/${ns}/${n.id}`;

  // ---------- behavior pack ----------
  const bp = {
    format_version: "1.21.90",
    "minecraft:entity": {
      description: { identifier: fullId, is_spawnable: true, is_summonable: true },
      component_groups: {
        [`${ns}:tamed`]: {
          "minecraft:is_tamed": {},
          "minecraft:behavior.follow_owner": {
            priority: 6,
            speed_multiplier: 1.1,
            start_distance: clamp(num(n.followStart, 8), 2, 32),
            stop_distance: clamp(num(n.followStop, 3), 1, 16),
          },
          "minecraft:behavior.owner_hurt_by_target": { priority: 2 },
          "minecraft:behavior.owner_hurt_target": { priority: 3 },
        },
      },
      components: {
        "minecraft:type_family": { family: [`${ns}_companion`, "mob"] },
        "minecraft:health": { value: health, max: health },
        "minecraft:attack": { damage: attack },
        "minecraft:collision_box": { width: round(0.6 * scale / 0.9375), height: round(1.8 * scale / 0.9375) },
        "minecraft:movement": { value: speed },
        "minecraft:movement.basic": {},
        "minecraft:jump.static": {},
        "minecraft:navigation.walk": { can_path_over_water: true, avoid_damage_blocks: true, can_open_doors: true },
        "minecraft:can_climb": {},
        "minecraft:physics": {},
        "minecraft:pushable": { is_pushable: true, is_pushable_by_piston: true },
        "minecraft:persistent": {},
        "minecraft:nameable": { always_show: true, allow_name_tag_renaming: false },
        "minecraft:tameable": {
          probability: 1.0,
          tame_items: tameItem,
          tame_event: { event: `${ns}:on_tame`, target: "self" },
        },
        "minecraft:damage_sensor": {
          triggers: [
            {
              on_damage: {
                filters: {
                  any_of: [
                    { test: "is_family", subject: "other", value: "player" },
                    { test: "is_family", subject: "other", value: `${ns}_companion` },
                  ],
                },
              },
              deals_damage: "no",
            },
            { cause: "fall", deals_damage: "no" },
          ],
        },
        "minecraft:behavior.float": { priority: 0 },
        "minecraft:behavior.melee_box_attack": { priority: 4, speed_multiplier: 1.2, track_target: true },
        "minecraft:behavior.hurt_by_target": {
          priority: 1,
          entity_types: { filters: { test: "is_family", subject: "other", value: "monster" } },
        },
        "minecraft:behavior.nearest_attackable_target": {
          priority: 5,
          must_see: true,
          reselect_targets: true,
          within_radius: aggro,
          entity_types: [{ filters: { test: "is_family", subject: "other", value: "monster" }, max_dist: aggro }],
        },
        "minecraft:behavior.look_at_player": { priority: 8, look_distance: 8 },
        "minecraft:behavior.random_look_around": { priority: 9 },
      },
      events: { [`${ns}:on_tame`]: { add: { component_groups: [`${ns}:tamed`] } } },
    },
  };
  files.unshift({ path: `behavior_pack/entities/${base}.json`, content: json(bp) });

  files.splice(1, 0, { path: vis.client.path, content: json(client) });

  // ---------- data skill (dibaca script add-on) ----------
  const sounds = String(n.skill.sounds ?? "")
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean);
  const skill = {
    name: langText(n.skill.name) || "Serangan Dasar",
    intervalTicks: clamp(Math.round(num(n.skill.intervalTicks, 100)), 20, 12000),
    range: clamp(num(n.skill.range, 12), 1, 48),
    damage: clamp(num(n.skill.damage, 7), 0, 1000),
    particle: ref(n.skill.particle, ns),
    sounds,
  };
  if (skill.intervalTicks < 40) warnings.push("Skill lebih cepat dari 2 detik: kalau 10 NPC begini semua, bisa berat dan terlalu kuat.");
  const C = constName(n.id);
  const dataJs =
    `// Dibuat oleh Mineadd Generator. Aman diedit manual.\n` +
    `export const COMPANION_${C} = {\n` +
    `  id: ${jsString(fullId)},\n` +
    `  name: ${jsString(langText(n.name))},\n` +
    `  skill: ${JSON.stringify(skill, null, 2).replace(/\n/g, "\n  ")},\n` +
    `};\n`;
  files.push({ path: `behavior_pack/scripts/data/companions/${n.id}.js`, content: dataJs });

  const name = langText(n.name);
  const snippets = [
    {
      target: "resource_pack/texts/id_ID.lang (dan en_US.lang)",
      text: `entity.${fullId}.name=${name}\nitem.spawn_egg.entity.${fullId}.name=Telur Spawn ${name}`,
    },
    { target: "behavior_pack/scripts/config.js → IDS", text: `${n.id}: "${fullId}",` },
  ];

  return { files, snippets, errors, warnings };
}

function round(v) {
  return Math.round(v * 100) / 100;
}

