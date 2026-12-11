// Bagian tampilan yang dipakai bersama NPC dan mob: model Blockbench, animasi, tekstur, client entity.
import { json } from "../util.js";
import { BREATHS } from "./model.js";
import { encodePng } from "./png.js";

/** Partikel semburan (kotak piksel, ikut kepala lewat locator mulut). */
export function breathFiles(kind, ns, fileId) {
  const B = BREATHS[kind];
  if (!B?.colors) return [];
  const id = `${ns}:${fileId}_breath`;
  const [s0, s1] = B.size;
  const particle = {
    format_version: "1.10.0",
    particle_effect: {
      description: { identifier: id, basic_render_parameters: { material: "particles_alpha", texture: `textures/particle/${ns}_kotak` } },
      components: {
        // Tanpa emitter_local_space: titik semburan tetap ikut locator mulut, tapi butiran yang sudah keluar
        // bergerak bebas di dunia (api "tertinggal" saat kepala menyapu, gravitasi benar walau kepala menunduk).
        // Arah -Z = depan kepala; konvensi sama dipakai add-on naga populer (Dragon Mounts 2, dipelajari saja).
        "minecraft:emitter_rate_steady": { spawn_rate: 90, max_particles: 240 },
        "minecraft:emitter_lifetime_once": { active_time: 1.6 },
        "minecraft:emitter_shape_point": { direction: ["math.random(-0.22, 0.22)", "math.random(-0.18, 0.12)", -1] },
        "minecraft:particle_initial_speed": `math.random(${(B.speed * 0.8).toFixed(1)}, ${(B.speed * 1.2).toFixed(1)})`,
        "minecraft:particle_lifetime_expression": { max_lifetime: "math.random(0.45, 0.8)" },
        "minecraft:particle_motion_dynamic": { linear_acceleration: [0, -B.gravity, 0], linear_drag_coefficient: 2.2 },
        "minecraft:particle_motion_collision": { collision_radius: 0.1, coefficient_of_restitution: 0.1, collision_drag: 4 },
        "minecraft:particle_appearance_billboard": {
          size: [`math.lerp(${s0}, ${s1}, v.particle_age / v.particle_lifetime)`, `math.lerp(${s0}, ${s1}, v.particle_age / v.particle_lifetime)`],
          facing_camera_mode: "lookat_xyz",
          uv: { texture_width: 4, texture_height: 4, uv: [0, 0], uv_size: [4, 4] },
        },
        "minecraft:particle_appearance_tinting": {
          color: { gradient: { "0.0": B.colors[0], "0.25": B.colors[1], "0.65": B.colors[2], "1.0": B.colors[3] }, interpolant: "v.particle_age / v.particle_lifetime" },
        },
      },
    },
  };
  // tekstur 4x4 putih (diwarnai oleh tinting): partikel tetap kotak sesuai gaya Minecraft
  const px = new Uint8Array(4 * 4 * 4).fill(255);
  return [
    { path: `resource_pack/particles/${fileId}_breath.json`, content: json(particle) },
    { path: `resource_pack/textures/particle/${ns}_kotak.png`, content: encodePng(4, 4, px), shared: true },
  ];
}

/**
 * Proyektil semburan (yang benar-benar memberi damage): entity BP tak terlihat + jejak partikel kotak.
 * Pola sama dengan naga di add-on mitologi populer: behavior.ranged_attack + shooter menembak beberapa
 * proyektil beruntun, sementara animasi semburan diputar di klien.
 */
export const BREATH_HIT = {
  api: { fire: true },
  es: { effect: { effect: "slowness", duration: 4, amplifier: 2 } },
  racun: { effect: { effect: "poison", duration: 5, amplifier: 1 } },
  petir: { knock: 1.5 },
  air: { knock: 2.2 },
  gelap: { effect: { effect: "wither", duration: 4, amplifier: 1 } },
};
export function breathProjectileFiles(kind, ns, fileId, damage) {
  const B = BREATHS[kind];
  if (!B?.colors) return [];
  const hit = BREATH_HIT[kind] ?? {};
  const pid = `${ns}:${fileId}_semburan`;
  const on_hit = {
    impact_damage: { damage: Math.max(1, Math.round(damage)), knockback: true, catch_fire: Boolean(hit.fire), destroy_on_hit: true },
    remove_on_hit: {},
  };
  if (hit.effect) on_hit.mob_effect = { effect: hit.effect.effect, duration: hit.effect.duration * 20, durationeasy: hit.effect.duration * 10, durationnormal: hit.effect.duration * 20, durationhard: hit.effect.duration * 30, amplifier: hit.effect.amplifier };
  const bp = {
    format_version: "1.21.90",
    "minecraft:entity": {
      description: { identifier: pid, is_spawnable: false, is_summonable: true },
      component_groups: { hilang: { "minecraft:instant_despawn": {} } },
      components: {
        "minecraft:collision_box": { width: 0.4, height: 0.4 },
        "minecraft:projectile": {
          on_hit,
          power: B.speed / 12,
          gravity: B.gravity > 0 ? 0.02 : 0,
          inertia: 1,
          liquid_inertia: kind === "api" ? 0.5 : 1,
          anchor: 1,
          offset: [0, -0.2, 0],
          uncertainty_base: 7,
          uncertainty_multiplier: 0,
          reflect_on_hurt: false,
          knockback: true,
        },
        "minecraft:physics": {},
        "minecraft:pushable": { is_pushable: false, is_pushable_by_piston: false },
        // jarak semburan terbatas: proyektil hilang setelah ~0,9 detik
        "minecraft:timer": { looping: false, time: 0.9, time_down_event: { event: `${ns}:hilang` } },
      },
      events: { [`${ns}:hilang`]: { add: { component_groups: ["hilang"] } } },
    },
  };
  const trailId = `${ns}:${fileId}_semburan_jejak`;
  const [s0, s1] = B.size;
  const trail = {
    format_version: "1.10.0",
    particle_effect: {
      description: { identifier: trailId, basic_render_parameters: { material: "particles_alpha", texture: `textures/particle/${ns}_kotak` } },
      components: {
        "minecraft:emitter_rate_steady": { spawn_rate: 40, max_particles: 60 },
        "minecraft:emitter_lifetime_looping": { active_time: 1 },
        "minecraft:emitter_shape_sphere": { radius: 0.3, direction: "outwards" },
        "minecraft:particle_initial_speed": 0.4,
        "minecraft:particle_lifetime_expression": { max_lifetime: "math.random(0.3, 0.55)" },
        "minecraft:particle_motion_dynamic": { linear_acceleration: [0, -B.gravity * 0.5, 0], linear_drag_coefficient: 1.5 },
        "minecraft:particle_appearance_billboard": {
          size: [`math.lerp(${s0}, ${s1}, v.particle_age / v.particle_lifetime)`, `math.lerp(${s0}, ${s1}, v.particle_age / v.particle_lifetime)`],
          facing_camera_mode: "lookat_xyz",
          uv: { texture_width: 4, texture_height: 4, uv: [0, 0], uv_size: [4, 4] },
        },
        "minecraft:particle_appearance_tinting": {
          color: { gradient: { "0.0": B.colors[0], "0.4": B.colors[1], "0.75": B.colors[2], "1.0": B.colors[3] }, interpolant: "v.particle_age / v.particle_lifetime" },
        },
      },
    },
  };
  const ctrlId = `controller.animation.${ns}.${fileId}_semburan`;
  const ctrl = { format_version: "1.10.0", animation_controllers: { [ctrlId]: { initial_state: "terbang", states: { terbang: { particle_effects: [{ effect: "jejak" }] } } } } };
  // client entity tanpa geometri/render controller = tidak terlihat; yang tampak hanya jejak partikel
  const client = {
    format_version: "1.10.0",
    "minecraft:client_entity": {
      description: { identifier: pid, particle_effects: { jejak: trailId }, animations: { jejak_ctrl: ctrlId }, scripts: { animate: ["jejak_ctrl"] } },
    },
  };
  return [
    { path: `behavior_pack/entities/${fileId}_semburan.json`, content: json(bp) },
    { path: `resource_pack/entity/${fileId}_semburan.entity.json`, content: json(client) },
    { path: `resource_pack/particles/${fileId}_semburan_jejak.json`, content: json(trail) },
    { path: `resource_pack/animation_controllers/${fileId}_semburan.ac.json`, content: json(ctrl) },
  ];
}

/**
 * Jenis serangan dari nama animasi. impact = detik saat pukulan mengenai (dipakai delayed_attack supaya damage
 * jatuh tepat di frame benturan, pola add-on mob profesional), dmg = pengali damage, reach = pengali jangkauan.
 */
export const ATTACK_KINDS = {
  breath: { re: /breath|sembur/i, impact: 0.8, dmg: 0.5, label: "Semburan" },
  stomp: { re: /stomp|hentak|slam/i, impact: 0.6, dmg: 1.2, label: "Hentak" },
  tail: { re: /tail|ekor/i, impact: 0.6, dmg: 1.2, reach: 2.4, label: "Sabet ekor" },
  claw: { re: /claw|cakar/i, impact: 0.45, dmg: 0.9, reach: 1.6, label: "Cakar" },
  wing: { re: /wing|sayap/i, impact: 0.5, dmg: 0.8, reach: 2.0, label: "Kepak sayap" },
  tentacle: { re: /tentacle|tentakel/i, impact: 0.55, dmg: 1.0, reach: 2.2, label: "Cambuk tentakel" },
  bite: { re: /./, impact: 0.15, dmg: 1.0, reach: 1.5, label: "Gigit" },
};
export function attackKind(name) {
  return Object.keys(ATTACK_KINDS).find((k) => ATTACK_KINDS[k].re.test(name));
}

/** Panjang animasi (detik) dari file animation.json; default 0,5. */
export function animLengths(text) {
  try {
    const a = JSON.parse(text).animations ?? {};
    return Object.fromEntries(Object.entries(a).map(([k, v]) => [k, Number(v.animation_length) || 0.5]));
  } catch {
    return {};
  }
}

/**
 * Animation controller serangan.
 * - prop kosong: tiap kali menyerang pilih acak di klien (cocok untuk NPC/model upload).
 * - prop = "<ns>:atk": jenis serangan dipilih SERVER (entity property), klien hanya mengikuti, jadi animasi,
 *   damage, semburan, dan hentakan selalu cocok satu sama lain.
 */
export function attackController(ns, fileId, keys, kinds = [], prop = "") {
  const id = `controller.animation.${ns}.${fileId}.attack`;
  const sel = prop ? `q.property('${prop}')` : "(v.atk ?? 0)";
  // pemicu per jenis (query yang dipakai mob vanilla): delayed_attack -> q.is_delayed_attacking (ravager/warden),
  // knockback_roar -> q.is_roaring (ravager), ranged_attack -> selama punya target.
  const trig = (i) => {
    if (!prop) return `v.attack_time > 0 && ${sel} == ${i}`;
    if (kinds[i] === "stomp") return `q.is_roaring && ${sel} == ${i}`;
    if (kinds[i] === "breath") return `q.has_target && ${sel} == ${i}`;
    return `(v.attack_time > 0 || q.is_delayed_attacking) && ${sel} == ${i}`;
  };
  const states = {
    default: {
      transitions: keys.map((k, i) => ({ [k]: trig(i) })),
    },
  };
  if (!prop) states.default.on_entry = [`v.atk = math.random_integer(0, ${keys.length - 1});`];
  for (const k of keys) states[k] = { animations: [k], transitions: [{ default: "q.all_animations_finished" }], blend_transition: 0.15 };
  return { id, file: { path: `resource_pack/animation_controllers/${fileId}.attack.ac.json`, content: json({ format_version: "1.10.0", animation_controllers: { [id]: { initial_state: "default", states } } }) } };
}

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

export const glowControllerId = (ns) => `controller.render.${ns}.studio_glow`;

/** Render controller untuk model menyala: bone "wing*" memakai material terpisah. */
export function glowControllerFile(ns) {
  return {
    path: `resource_pack/render_controllers/${ns}_studio_glow.render_controllers.json`,
    content: JSON.stringify(
      {
        format_version: "1.8.0",
        render_controllers: {
          [glowControllerId(ns)]: {
            geometry: "Geometry.default",
            materials: [{ "*": "Material.default" }, { "wing*": "Material.wing" }],
            textures: ["Texture.default"],
          },
        },
      },
      null,
      2,
    ) + "\n",
  };
}

/** Daftar nama animasi dari .animation.json Blockbench. */
export function readAnimations(text) {
  try {
    const data = JSON.parse(text);
    return Object.keys(data.animations ?? {});
  } catch {
    return null;
  }
}

/** Pilih animasi diam/jalan/serang dari nama (Blockbench bebas memberi nama). */
export function pickAnimations(names) {
  const find = (...words) => names.find((n) => words.some((w) => n.toLowerCase().includes(w)));
  const out = { idle: find("idle", "diam"), walk: find("walk", "move", "jalan", "run"), attack: find("attack", "serang", "bite") };
  const fly = find("fly", "terbang");
  if (fly) out.fly = fly;
  // lebih dari satu animasi serangan -> dipilih acak lewat animation controller
  const attacks = names.filter((n) => /attack|serang|bite|breath|sembur/i.test(n));
  if (attacks.length > 1) out.attacks = attacks;
  return out;
}

export function dataUrlToBytes(dataUrl) {
  const b64 = String(dataUrl).split(",")[1] ?? "";
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

/**
 * File model/animasi/tekstur + client entity.
 * @param {object} n  entri (model, geoFile, animFile, humanoidBones, textureFile, scale, eggBase, eggOverlay)
 * @param {{ns: string, fileId: string, fullId: string, label: string}} o
 */
export function visualFiles(n, o) {
  const errors = [];
  const warnings = [];
  const files = [];
  let geometryId = "geometry.humanoid.custom";
  let animated = true;
  let custom = null;
  let attackMeta = null; // [{anim, kind, length}] untuk perilaku serangan di BP

  if (n.model === "custom") {
    if (!n.geoFile?.text) {
      errors.push("Model custom dipilih tapi file .geo.json belum di-upload.");
    } else {
      const geo = readGeoIdentifier(n.geoFile.text);
      if (geo.error) errors.push(geo.error);
      if (geo.warning) warnings.push(geo.warning);
      if (geo.id) geometryId = geo.id;
      files.push({ path: `resource_pack/models/entity/${o.fileId}.geo.json`, content: n.geoFile.text });
    }
    animated = Boolean(n.humanoidBones);
    if (n.animFile?.text) {
      const names = readAnimations(n.animFile.text);
      if (!names) errors.push("File animasi bukan JSON yang valid.");
      else {
        custom = pickAnimations(names);
        files.push({ path: `resource_pack/animations/${o.fileId}.animation.json`, content: n.animFile.text });
        if (!custom.idle && !custom.walk) warnings.push(`Animasi tidak dikenali (${names.join(", ") || "kosong"}). Beri nama yang mengandung idle / walk / attack di Blockbench.`);
        animated = false;
      }
    } else if (!animated) {
      warnings.push(`Model custom tanpa animasi: ${o.label} akan kaku. Upload .animation.json dari Blockbench (nama berisi idle/walk/attack), atau pakai nama bone humanoid.`);
    }
  }

  if (n.textureFile?.dataUrl) {
    files.push({ path: `resource_pack/textures/entity/${o.ns}/${o.fileId}.png`, content: dataUrlToBytes(n.textureFile.dataUrl) });
  } else if (n.textureBytes) {
    files.push({ path: `resource_pack/textures/entity/${o.ns}/${o.fileId}.png`, content: n.textureBytes });
  } else {
    warnings.push(`Tekstur belum di-upload. Siapkan sendiri di resource_pack/textures/entity/${o.ns}/${o.fileId}.png, kalau tidak ${o.label} tampil ungu-hitam.`);
  }

  const scale = String(n.scale);
  const desc = {
    identifier: o.fullId,
    // model dengan pola menyala: badan pakai entity_emissive_alpha, bone sayap tetap alphatest (selaput transparan)
    materials: n.glowMaterial ? { default: "entity_emissive_alpha", wing: "entity_alphatest" } : { default: "entity_alphatest" },
    textures: { default: `textures/entity/${o.ns}/${o.fileId}` },
    geometry: { default: geometryId },
    scripts: { scale },
    render_controllers: [n.glowMaterial ? glowControllerId(o.ns) : `controller.render.${o.ns}.simple`],
    spawn_egg: { base_color: n.eggBase, overlay_color: n.eggOverlay },
  };
  if (animated) {
    desc.scripts = {
      scale,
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
  } else if (custom) {
    desc.animations = {};
    const animate = [];
    if (custom.idle) {
      desc.animations.idle = custom.idle;
      animate.push("idle");
    }
    if (custom.walk) {
      desc.animations.walk = custom.walk;
      animate.push({ walk: custom.fly ? "q.is_on_ground ? q.modified_move_speed * 4 : 0" : "q.modified_move_speed * 4" });
    }
    if (custom.fly) {
      // kepakan sayap hanya saat tidak menapak (melompat / jatuh / terbang)
      desc.animations.fly = custom.fly;
      animate.push({ fly: "!q.is_on_ground" });
    }
    if (custom.attacks) {
      const keys = custom.attacks.map((n, i) => `atk${i}`);
      custom.attacks.forEach((n, i) => (desc.animations[keys[i]] = n));
      const kinds = custom.attacks.map(attackKind);
      const len = animLengths(n.animFile?.text ?? "{}");
      attackMeta = custom.attacks.map((name, i) => ({ anim: name, kind: kinds[i], length: len[name] ?? 0.5 }));
      const ctrl = attackController(o.ns, o.fileId, keys, kinds, o.attackProp ?? "");
      desc.animations.attack_ctrl = ctrl.id;
      animate.push("attack_ctrl");
      files.push(ctrl.file);
    } else if (custom.attack) {
      desc.animations.attack = custom.attack;
      animate.push({ attack: "v.attack_time" });
    }
    if (n.breath && custom.attacks?.some((a) => /breath|sembur/.test(a))) {
      desc.particle_effects = { breath: `${o.ns}:${o.fileId}_breath` };
      files.push(...breathFiles(n.breath, o.ns, o.fileId));
    }
    desc.scripts = { scale, animate };
  }
  const client = { path: `resource_pack/entity/${o.fileId}.entity.json`, content: json({ format_version: "1.10.0", "minecraft:client_entity": { description: desc } }) };
  return { files, client, errors, warnings, attacks: attackMeta };
}

/**
 * Kalau entri memakai model dari generator model (model === "gen"), ganti jadi data upload biasa.
 * @param {object} n entri NPC/mob
 * @param {Map<string, object> | undefined} models id model -> spesifikasi
 * @param {(spec: object) => any} modelAsUpload
 */
export function resolveGenModel(n, models, modelAsUpload, errors, warnings, autoSpec) {
  if (n.model !== "gen" && n.model !== "auto") return n;
  const spec = n.model === "auto" ? autoSpec?.(n) : models?.get(n.modelRef);
  if (!spec) {
    errors.push(n.modelRef ? `Model "${n.modelRef}" tidak ada di tab Model.` : "Pilih model dari tab Model.");
    return { ...n, model: "humanoid" };
  }
  const up = modelAsUpload(spec);
  errors.push(...up.errors.map((e) => `Model ${n.model === "auto" ? "otomatis" : n.modelRef}: ${e}`));
  warnings.push(...up.warnings);
  return { ...n, model: "custom", geoFile: up.geoFile, animFile: up.animFile, textureBytes: up.textureBytes, humanoidBones: false, glowMaterial: Boolean(up.glow), breath: up.breath || "" };
}
