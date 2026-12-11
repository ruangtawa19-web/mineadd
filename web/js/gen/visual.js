// Bagian tampilan yang dipakai bersama NPC dan mob: model Blockbench, animasi, tekstur, client entity.
import { json } from "../util.js";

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
    if (custom.attack) {
      desc.animations.attack = custom.attack;
      animate.push({ attack: "v.attack_time" });
    }
    desc.scripts = { scale, animate };
  }
  const client = { path: `resource_pack/entity/${o.fileId}.entity.json`, content: json({ format_version: "1.10.0", "minecraft:client_entity": { description: desc } }) };
  return { files, client, errors, warnings };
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
  return { ...n, model: "custom", geoFile: up.geoFile, animFile: up.animFile, textureBytes: up.textureBytes, humanoidBones: false, glowMaterial: Boolean(up.glow) };
}
