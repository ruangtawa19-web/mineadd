// Tab Skill: serangan untuk mob dan tongkat di mod Java. Bentuknya dijalankan mod (com.mineadd.studio.skill),
// di sini hanya angka dan warnanya.
import { ID_RE, REF_RE, clamp, isHex, langText, num, presetIdentity, ref } from "../util.js";

/** Field mana yang berarti untuk tiap bentuk. damage: arti angkanya. */
export const SKILL_KINDS = {
  projectile: { label: "Peluru (terbang lurus)", uses: ["range", "radius", "count", "knockback"], count: "Jumlah peluru" },
  beam: { label: "Sinar", uses: ["range", "radius", "knockback"] },
  cone: { label: "Semburan (kerucut di depan)", uses: ["range", "radius", "knockback"] },
  nova: { label: "Ledakan di sekitar perapal", uses: ["radius", "knockback"] },
  area: { label: "Pusaran di tanah", uses: ["range", "radius", "seconds", "knockback"], per: "per detik" },
  rain: { label: "Hujan / meteor", uses: ["range", "radius", "count", "knockback"], count: "Jumlah jatuhan" },
  wall: { label: "Dinding", uses: ["range", "radius", "seconds", "knockback"], per: "per detik" },
  chain: { label: "Petir berantai", uses: ["range", "radius", "count"], count: "Lompatan" },
  trap: { label: "Jebakan di tanah", uses: ["range", "radius", "seconds", "knockback"] },
  dash: { label: "Terjangan", uses: ["range", "radius", "knockback"] },
  buff: { label: "Perkuat / sembuhkan", uses: ["radius", "heal"], self: true },
  summon: { label: "Panggil makhluk", uses: ["radius", "count", "summon"], count: "Jumlah makhluk", self: true },
};
export const uses = (e, field) => Boolean(SKILL_KINDS[e.kind]?.uses.includes(field));

/** Efek yang ada di Minecraft Java 1.21.1. */
export const EFFECTS = [
  ["slowness", "Lambat"], ["poison", "Racun"], ["wither", "Wither"], ["weakness", "Lemah"], ["blindness", "Buta"], ["darkness", "Kegelapan"], ["levitation", "Melayang"], ["nausea", "Pusing"],
  ["mining_fatigue", "Lelah menambang"], ["hunger", "Lapar"], ["glowing", "Menyala"], ["infested", "Terinfestasi"], ["oozing", "Berlendir"], ["weaving", "Berjaring"], ["wind_charged", "Bermuatan angin"],
  ["speed", "Cepat"], ["strength", "Kuat"], ["resistance", "Tahan serangan"], ["regeneration", "Regenerasi"], ["absorption", "Penyerapan"], ["fire_resistance", "Tahan api"], ["haste", "Tangkas"],
  ["jump_boost", "Lompat tinggi"], ["invisibility", "Tak terlihat"], ["slow_falling", "Jatuh pelan"], ["water_breathing", "Napas air"], ["night_vision", "Penglihatan malam"], ["health_boost", "Tambahan nyawa"],
];

export const SKILL_DEFAULTS = {
  id: "", name: "", preset: "", kind: "projectile", color: "#ff7a1a", color2: "#ffd060",
  damage: 6, range: 20, radius: 1.5, count: 1, seconds: 4, castSeconds: 0.6, cooldownSeconds: 4,
  knockback: 0.4, fire: 0, heal: 0, effect: "", effectSeconds: 4, effectLevel: 1, summon: "",
};

export const SKILL_PRESETS = {
  bola_api: { label: "Bola api", v: { name: "Bola Api", kind: "projectile", color: "#ff7a1a", color2: "#ffd060", damage: 6, range: 24, radius: 2, castSeconds: 0.5, cooldownSeconds: 3, fire: 4 } },
  hujan_panah: { label: "Kipas belati (5 peluru)", v: { name: "Kipas Belati", kind: "projectile", color: "#cfd6e6", color2: "#7a86a0", damage: 3, count: 5, range: 16, radius: 0.6, castSeconds: 0.3, cooldownSeconds: 3 } },
  sinar_es: { label: "Sinar es", v: { name: "Sinar Es", kind: "beam", color: "#8fd8ff", color2: "#ffffff", damage: 7, range: 24, radius: 0.8, castSeconds: 0.8, cooldownSeconds: 5, effect: "slowness", effectSeconds: 4, effectLevel: 2 } },
  napas_racun: { label: "Napas racun", v: { name: "Napas Racun", kind: "cone", color: "#7ad13a", color2: "#e6ff7a", damage: 3, range: 8, radius: 3, castSeconds: 0.7, cooldownSeconds: 6, effect: "poison", effectSeconds: 5 } },
  hentakan: { label: "Hentakan bumi", v: { name: "Hentakan Bumi", kind: "nova", color: "#b58a4a", color2: "#6a4a2a", damage: 8, radius: 6, castSeconds: 0.9, cooldownSeconds: 7, knockback: 1.4 } },
  lubang_gelap: { label: "Pusaran gelap (menarik)", v: { name: "Pusaran Gelap", kind: "area", color: "#8a3ad0", color2: "#1c0a30", damage: 3, range: 16, radius: 5, seconds: 5, castSeconds: 1, cooldownSeconds: 12, knockback: -0.5 } },
  meteor: { label: "Hujan meteor", v: { name: "Hujan Meteor", kind: "rain", color: "#ff5a20", color2: "#ffb040", damage: 8, range: 24, radius: 6, count: 10, castSeconds: 1.2, cooldownSeconds: 14, fire: 3 } },
  dinding_es: { label: "Dinding duri", v: { name: "Dinding Duri", kind: "wall", color: "#6ad0ff", color2: "#e8fbff", damage: 4, range: 8, radius: 4, seconds: 6, castSeconds: 0.6, cooldownSeconds: 10, effect: "slowness", effectSeconds: 2 } },
  petir_rantai: { label: "Petir berantai", v: { name: "Petir Berantai", kind: "chain", color: "#fff27a", color2: "#8ad0ff", damage: 6, range: 18, radius: 6, count: 4, castSeconds: 0.5, cooldownSeconds: 6 } },
  jebakan: { label: "Jebakan rune", v: { name: "Jebakan Rune", kind: "trap", color: "#ff4a7a", color2: "#ffd0e0", damage: 10, range: 12, radius: 2.5, seconds: 15, castSeconds: 0.6, cooldownSeconds: 8, knockback: 1 } },
  tebas_kilat: { label: "Tebasan kilat", v: { name: "Tebasan Kilat", kind: "dash", color: "#ffffff", color2: "#9fd0ff", damage: 7, range: 9, radius: 1.5, castSeconds: 0.3, cooldownSeconds: 5 } },
  penyembuh: { label: "Doa penyembuh", v: { name: "Doa Penyembuh", kind: "buff", color: "#7affa0", color2: "#fff6b0", heal: 8, radius: 6, castSeconds: 1, cooldownSeconds: 20, effect: "regeneration", effectSeconds: 5 } },
  panggil: { label: "Panggil prajurit", v: { name: "Panggil Prajurit", kind: "summon", color: "#6affd0", color2: "#205a4a", count: 2, radius: 3, castSeconds: 1.5, cooldownSeconds: 25, summon: "minecraft:husk" } },
};

export function applySkillPreset(entry, key) {
  const p = SKILL_PRESETS[key];
  if (!p) return entry;
  const who = presetIdentity(entry, SKILL_PRESETS[entry.preset]?.v, p.v);
  for (const k of Object.keys(SKILL_DEFAULTS)) entry[k] = SKILL_DEFAULTS[k];
  Object.assign(entry, p.v, { preset: key, ...who });
  return entry;
}

/** Entri tab Skill -> bentuk yang dibaca mod. */
function skillJson(s, ns) {
  const out = {
    id: s.id, kind: s.kind, color: isHex(s.color) ? s.color : "#b366ff", color2: isHex(s.color2) ? s.color2 : s.color,
    damage: clamp(num(s.damage, 6), 0, 1000), range: clamp(num(s.range, 16), 1, 48), radius: clamp(num(s.radius, 2), 0.3, 16),
    castTicks: clamp(Math.round(num(s.castSeconds, 0.6) * 20), 0, 100), cooldown: clamp(Math.round(num(s.cooldownSeconds, 4) * 20), 5, 12000),
    knockback: uses(s, "knockback") ? clamp(num(s.knockback, 0.4), -3, 5) : 0,
  };
  if (SKILL_KINDS[s.kind].self) out.damage = 0;
  if (uses(s, "count")) out.count = clamp(Math.round(num(s.count, 1)), 1, 24);
  if (uses(s, "seconds")) out.seconds = clamp(num(s.seconds, 4), 0.5, 30);
  if (uses(s, "heal")) out.heal = clamp(num(s.heal, 0), 0, 1000);
  if (!SKILL_KINDS[s.kind].self && num(s.fire, 0) > 0) out.fire = clamp(Math.round(num(s.fire, 0)), 1, 60);
  if (s.effect && s.kind !== "summon") out.effect = { id: `minecraft:${s.effect}`, seconds: clamp(num(s.effectSeconds, 4), 0.5, 120), level: clamp(Math.round(num(s.effectLevel, 1)), 1, 10) };
  if (s.kind === "summon") out.summon = ref(s.summon, ns);
  return out;
}

export function generateSkill(input, project) {
  const s = { ...SKILL_DEFAULTS, ...input };
  const ns = project.namespace;
  const errors = [];
  const warnings = [];
  if (!ID_RE.test(s.id)) errors.push("ID skill wajib diisi, hanya huruf kecil, angka, dan _.");
  if (!langText(s.name)) errors.push("Nama skill wajib diisi.");
  if (!SKILL_KINDS[s.kind]) errors.push(`Bentuk "${s.kind}" tidak dikenal.`);
  if (s.effect && !EFFECTS.some(([k]) => k === s.effect)) errors.push(`Efek "${s.effect}" tidak ada di Minecraft Java.`);
  if (s.kind === "summon") {
    const id = ref(s.summon, ns);
    if (!REF_RE.test(id)) errors.push("Pilih makhluk yang dipanggil.");
    else if (id.startsWith(`${ns}:`) && !(project.mobs ?? []).some((m) => `${ns}:${m.id}` === id)) errors.push(`Mob "${id}" belum ada di tab Mob.`);
  }
  if (errors.length) return { files: [], snippets: [], errors, warnings, java: null };
  const skill = skillJson(s, ns);
  const users = usersOf(s.id, project);
  if (!users.length) warnings.push("Belum dipakai siapa pun. Pilih skill ini di tab Mob (Skill) atau di tab Item untuk jenis Tongkat.");
  if (skill.damage >= 20) warnings.push(`Damage ${skill.damage}: pemain tanpa zirah punya 20 nyawa, jadi sekali kena langsung mati.`);
  if (skill.castTicks < 6 && !SKILL_KINDS[s.kind].self && skill.damage >= 8) warnings.push("Ancang-ancang di bawah 0,3 detik untuk damage sebesar ini: lawan tidak sempat menghindar.");
  if (s.kind === "summon" && /^(minecraft:)?(zombie|skeleton|stray|bogged|drowned|phantom)$/.test(s.summon)) warnings.push("Makhluk ini terbakar kalau dipanggil di luar ruangan siang hari. Husk atau mob buatanmu tidak.");
  if (s.kind === "buff" && !skill.heal && !skill.effect) warnings.push("Skill ini belum melakukan apa-apa: isi penyembuhan atau pilih efek.");
  return { files: [], snippets: [], errors, warnings, java: { files: [], lang: { [`skill.${ns}.${s.id}`]: langText(s.name) }, skills: [skill] } };
}

/** Nama mob dan tongkat yang memakai skill ini. */
export function usersOf(id, project) {
  return [
    ...(project.mobs ?? []).filter((m) => (m.skills ?? []).includes(id) || (m.skillPhases ?? []).some((p) => p.skill === id)),
    ...(project.items ?? []).filter((i) => i.kind === "wand" && i.skill === id),
  ].map((e) => e.name || e.id);
}

/** Damage rata-rata per detik kalau semuanya kena, untuk membandingkan skill. */
export function skillDps(input) {
  const s = { ...SKILL_DEFAULTS, ...input };
  const k = SKILL_KINDS[s.kind];
  if (!k || k.self) return 0;
  const hits = k.per ? num(s.seconds, 4) : s.kind === "projectile" ? num(s.count, 1) : 1; // meteor dan rantai jarang kena orang yang sama dua kali
  return (num(s.damage, 0) * hits) / Math.max(0.25, num(s.cooldownSeconds, 4) + num(s.castSeconds, 0));
}

// ---------------- dari tab lama ----------------

const ELEMENT_EXTRA = {
  ignis: { fire: 3 }, glacies: { effect: "slowness" }, venenum: { effect: "poison" }, umbra: { effect: "wither" }, aqua: { knockback: 1.2 },
};
const hex = (rgb) => "#" + (rgb ?? [1, 1, 1]).map((v) => Math.round(clamp(v, 0, 1) * 255).toString(16).padStart(2, "0")).join("");

/** Sihir dari tab Sihir (format Bedrock) -> skill Java. */
export function spellToSkill(spell, cfg, ns) {
  const els = spell.elements.map((k) => cfg.elements.find((e) => e.key === k));
  const s = {
    ...SKILL_DEFAULTS, id: `sihir_${spell.id.toLowerCase().replace(/[^a-z0-9]+/g, "_")}`, name: spell.name, kind: spell.kind, color: hex(els[0]?.rgb), color2: hex((els[1] ?? els[0])?.rgb),
    damage: spell.dmg, range: spell.range || 8, radius: spell.radius || 1, castSeconds: spell.castTicks / 20, cooldownSeconds: spell.cooldownTicks / 20,
    count: { rain: 8, chain: 3 }[spell.kind] ?? 1, heal: spell.heal ?? 0, ...ELEMENT_EXTRA[spell.elements[0]],
  };
  return { json: skillJson(s, ns), name: s.name };
}

const BREATH_SKILL = {
  api: { name: "Semburan Api", fire: 4 }, es: { name: "Semburan Es", effect: "slowness", effectLevel: 2 }, racun: { name: "Semburan Racun", effect: "poison" },
  petir: { name: "Semburan Petir" }, air: { name: "Semburan Air", knockback: 1.5 }, gelap: { name: "Semburan Kegelapan", effect: "wither" },
};

/** Semburan dari mulut (tab Mob / Model) -> skill Java. */
export function breathToSkill(kind, mob, colors, ns) {
  const b = BREATH_SKILL[kind];
  if (!b) return null;
  const s = { ...SKILL_DEFAULTS, ...b, id: `semburan_${mob.id}`, kind: "cone", color: colors[1], color2: colors[0], damage: num(mob.attack, 4), range: 5 + 3 * clamp(num(mob.scale, 1), 0.5, 4), radius: 2 + clamp(num(mob.scale, 1), 0.5, 4), castSeconds: 0.8, cooldownSeconds: 6 };
  return { json: skillJson(s, ns), name: s.name };
}
