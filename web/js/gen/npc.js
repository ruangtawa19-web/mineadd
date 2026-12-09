import { ID_RE, clamp, constName, isHex, json, jsString, langText, num, ref } from "../util.js";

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
  model: "humanoid",
  geoFile: null, // { name, text } kalau model custom
  humanoidBones: false, // true kalau model custom pakai nama bone standar (head, body, rightArm, ...)
  textureFile: null, // { name, dataUrl } png
  skill: {
    name: "",
    intervalTicks: 100,
    range: 12,
    damage: 7,
    particle: "mineadd:arcane_spark",
    sounds: "mob.evocation_illager.cast_spell, random.orb",
  },
};

/** Ambil identifier geometry dari file .geo.json (format 1.12+ dan format lama 1.8). */
export function readGeoIdentifier(text) {
  let data;
  try {
    data = JSON.parse(text);
  } catch {
    return { error: "File model bukan JSON yang valid." };
  }
  const list = data["minecraft:geometry"];
  if (Array.isArray(list) && list[0]?.description?.identifier) {
    if (list.length > 1) {
      return { id: list[0].description.identifier, warning: "File model berisi lebih dari 1 geometry, yang dipakai cuma yang pertama." };
    }
    return { id: list[0].description.identifier };
  }
  const legacy = Object.keys(data).find((k) => k.startsWith("geometry."));
  if (legacy) return { id: legacy.split(":")[0], warning: "Model format lama (1.8). Disarankan export ulang dari Blockbench sebagai Bedrock Entity terbaru." };
  return { error: "Tidak menemukan identifier geometry di file model." };
}

/**
 * @param {typeof NPC_DEFAULTS} input
 * @param {{namespace: string}} project
 */
export function generateNpc(input, project) {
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

  // ---------- model ----------
  let geometryId = "geometry.humanoid.custom";
  let animated = true;
  const files = [];
  if (n.model === "custom") {
    if (!n.geoFile?.text) {
      errors.push("Model custom dipilih tapi file .geo.json belum di-upload.");
    } else {
      const geo = readGeoIdentifier(n.geoFile.text);
      if (geo.error) errors.push(geo.error);
      if (geo.warning) warnings.push(geo.warning);
      if (geo.id) geometryId = geo.id;
      files.push({ path: `resource_pack/models/entity/${n.id}.geo.json`, content: n.geoFile.text });
    }
    animated = Boolean(n.humanoidBones);
    if (!animated) {
      warnings.push("Model custom tanpa bone humanoid: NPC tidak akan punya animasi jalan. Buat animasi di Blockbench lalu daftarkan manual, atau pakai nama bone standar (head, body, rightArm, leftArm, rightLeg, leftLeg).");
    }
  }

  if (n.textureFile?.dataUrl) {
    files.push({ path: `resource_pack/textures/entity/${ns}/${n.id}.png`, content: dataUrlToBytes(n.textureFile.dataUrl) });
  } else {
    warnings.push(`Tekstur belum di-upload. Siapkan sendiri di resource_pack/textures/entity/${ns}/${n.id}.png, kalau tidak NPC tampil ungu-hitam.`);
  }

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

  // ---------- resource pack ----------
  const desc = {
    identifier: fullId,
    materials: { default: "entity_alphatest" },
    textures: { default: `textures/entity/${ns}/${n.id}` },
    geometry: { default: geometryId },
    scripts: { scale: String(scale) },
    render_controllers: [`controller.render.${ns}.simple`],
    spawn_egg: { base_color: n.eggBase, overlay_color: n.eggOverlay },
  };
  if (animated) {
    desc.scripts = {
      scale: String(scale),
      initialize: ["v.gliding_speed_value = 1.0;"],
      pre_animation: [
        "v.tcos0 = (math.cos(q.modified_distance_moved * 38.17) * q.modified_move_speed / v.gliding_speed_value) * 57.3;",
      ],
      animate: ["look_at_target", "move", "bob"],
    };
    desc.animations = {
      look_at_target: "animation.humanoid.look_at_target.default",
      move: "animation.humanoid.move",
      bob: "animation.humanoid.bob",
    };
  }
  files.splice(1, 0, {
    path: `resource_pack/entity/${base}.entity.json`,
    content: json({ format_version: "1.10.0", "minecraft:client_entity": { description: desc } }),
  });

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

export function dataUrlToBytes(dataUrl) {
  const b64 = String(dataUrl).split(",")[1] ?? "";
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}
