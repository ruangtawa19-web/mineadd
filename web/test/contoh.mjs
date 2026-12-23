// Proyek berisi semua contoh di tab Skill dan Dunia, plus satu bos dan tongkat untuk tiap skill.
// Dipakai tes web dan tes di game asli (java/models/alat/dunia.sh).
import { SKILL_DEFAULTS, SKILL_PRESETS, applySkillPreset } from "../js/gen/skill.js";
import { WORLD_DEFAULTS, WORLD_PRESETS, applyWorldPreset } from "../js/gen/world.js";
import { emptyProject } from "../js/project.js";

export function contoh(namespace = "contoh") {
  const p = { ...emptyProject(), namespace };
  p.skills = Object.keys(SKILL_PRESETS).map((k) => applySkillPreset(structuredClone(SKILL_DEFAULTS), k));
  p.worldgen = Object.entries(WORLD_PRESETS).flatMap(([type, list]) => Object.keys(list).map((k) => applyWorldPreset({ ...structuredClone(WORLD_DEFAULTS), type }, k)));
  const id = (kind) => p.skills.find((s) => s.kind === kind).id;
  p.mobs.push({ id: "raja", name: "Raja", rank: "bos", model: "auto", autoTemplate: "humanoid", autoBreath: "es", health: 200, attack: 6, eggBase: "#3b2a4a", eggOverlay: "#c0392b", drops: "minecraft:bone 1-3", skills: [id("projectile"), id("nova")], skillIntervalSeconds: 3, skillPhases: [{ hp: 50, skill: id("rain") }] });
  p.items.push(...p.skills.filter((s) => s.kind !== "summon").map((s) => ({ id: `tongkat_${s.id}`, name: `Tongkat ${s.name}`, kind: "wand", skill: s.id, iconShape: "tongkat", iconColor: s.color, iconColor2: s.color2 })));
  Object.assign(p.worldgen.find((w) => w.template === "arena"), { bossMob: `${namespace}:raja` });
  // Bioma dengan tanah dan batu buatan sendiri
  Object.assign(p.worldgen.find((w) => w.preset === "sakura_ungu"), { groundUnder: `${namespace}:tanah_ungu`, mobs: [{ mob: `${namespace}:raja`, weight: 1, min: 1, max: 1 }] });
  return p;
}
