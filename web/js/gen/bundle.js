// "Buat lengkap": satu permintaan -> Claude membuat entri utama (mob / NPC / item) beserta
// item baru (drop / bahan), resep, suara (SFX sintetis dari preset), model otomatis, dan sihir.
// File ini murni (tanpa DOM) supaya bisa dites di Node.
import { slug } from "../util.js";
import { extractJson } from "./spell.js";
import { ITEM_DEFAULTS } from "./item.js";
import { ICON_SHAPES } from "./icon.js";
import { MOB_DEFAULTS, PERSONALITIES } from "./mob.js";
import { NPC_DEFAULTS } from "./npc.js";
import { BREATHS, GLOW_PATTERNS, PATTERNS, TEMPLATES } from "./model.js";
import { ANATOMY_RULES, applyAnatomyDrops } from "./anatomy.js";
import { STYLE_RULES } from "./style.js";
import { RECIPE_DEFAULTS, STATIONS } from "./recipe.js";
import { SFX_CATEGORIES, SFX_DEFAULTS, SFX_PRESETS, applySfxPreset } from "./sfx.js";

export const BUNDLE_KINDS = ["mobs", "npcs", "items"];

const keys = (o) => Object.keys(o).join("|");

/**
 * Prompt untuk Claude. spellIds = contoh id sihir yang valid, vanillaHint = contoh item vanilla.
 * @param {"mobs"|"npcs"|"items"} kind
 */
export function bundlePrompt(kind, request, project, spellIds = []) {
  const ns = project?.namespace || "mineadd";
  const parts = [new Set(), new Set(), new Set()];
  for (const id of spellIds) id.split(".").forEach((x, i) => !x.includes("+") && parts[i]?.add(x));
  const spellHelp = `elemen ${[...parts[0]].join("|")}, bentuk ${[...parts[1]].join("|")}, kelas ${[...parts[2]].join("|")} (C lemah .. SS terkuat). Gabungan 2 elemen: "ignis+terra.ledakan.A"`;
  const ownItems = (project?.items ?? []).filter((i) => i.id).map((i) => `${ns}:${i.id}`);
  const main = {
    mobs: `"main": { "name", "id", "rank": "biasa|elit|minibos|bos", "health", "attack", "speed" (zombie 0.23), "followRange", "armor" (0-1), "xp", "burnsInDaylight", "fireImmune", "scale", "eggBase" "#rrggbb", "eggOverlay" "#rrggbb", "autoTemplate": "${keys(TEMPLATES)}", "autoPattern": "${keys(PATTERNS)}", "autoGlowPattern": "${keys(GLOW_PATTERNS)}" (pola menyala, untuk makhluk sihir/lava/iblis), "autoGlow" "#rrggbb", "autoBreath": "${keys(BREATHS)}" (semburan dari mulut sesuai elemen makhluknya), "personality": "${keys(PERSONALITIES)}", "spellIntervalTicks", "resistProjectile" (0-95), "resistMagic" (0-95), "spawn": { "natural", "biomeTag", "surface", "underground", "maxLight", "weight", "herdMin", "herdMax" } }`,
    npcs: `"main": { "name", "id", "health", "attack", "speed" (0.3), "scale", "eggBase", "eggOverlay", "autoTemplate": "${keys(TEMPLATES)}", "autoPattern": "${keys(PATTERNS)}", "autoGlowPattern": "${keys(GLOW_PATTERNS)}", "autoGlow" "#rrggbb", "tameItem" (id item), "aggroRadius", "skill": { "name", "intervalTicks", "range", "damage" } }`,
    items: `"main": { "name", "id", "kind": "basic|material|wand|food", "category": "items|equipment|nature|construction", "stackSize", "glint", "iconShape": "${keys(ICON_SHAPES)}", "iconColor" "#rrggbb", "iconColor2" "#rrggbb", "nutrition", "saturation" }`,
  }[kind];
  return [
    `Kamu merancang konten add-on Minecraft Bedrock "${ns}" (bahasa Indonesia). Gaya visual WAJIB kotak-kotak ala Minecraft.`,
    "Gaya & proses (seperti artis Minecraft berpengalaman):\n- " + STYLE_RULES,
    "Buat paket LENGKAP dan seimbang untuk Minecraft (zombie: HP 20, damage 3; ender dragon: HP 200; berlian = langka).",
    "Jawab HANYA satu objek JSON (tanpa teks lain) dengan bentuk:",
    "{",
    `  ${main},`,
    `  "items": [ item BARU yang terkait (drop, bahan, hasil olahan). Tiap item: { "name", "id", "kind": "basic|material|wand|food", "category", "stackSize", "glint", "iconShape": "${keys(ICON_SHAPES)}", "iconColor", "iconColor2", "nutrition", "saturation" } ],`,
    kind === "items" ? "" : `  "drops": [ { "item": "${ns}:<id item baru> atau minecraft:<id>", "min", "max", "chance" (1-100) } ],`,
    `  "recipes": [ resep yang MEMAKAI item baru: { "id", "type": "shaped|shapeless|furnace|grid", "station": "${keys(STATIONS)}" (hanya type grid), "grid": [["minecraft:stick",""],...] (shaped maks 3x3, grid maks ukuran stasiun), "ingredients": "satu per baris, contoh minecraft:stick x2" (shapeless), "input" (furnace), "resultItem", "resultCount" } ],`,
    kind === "items" ? "" : `  "sounds": { "ambient": SUARA, "hurt": SUARA, "death": SUARA }  dengan SUARA = { "name", "preset": "${keys(SFX_PRESETS)}", "freq", "freqEnd", "decay", "volume", "category": "${keys(SFX_CATEGORIES)}" } (suara sintetis retro),`,
    kind === "mobs" ? `  "spells": [ id sihir, format <elemen>[+<elemen>].<bentuk>.<kelas>. ${spellHelp}. Sesuaikan elemen dengan makhluknya, kelas dengan tingkatnya ],` : "",
    kind === "mobs" ? `  "phases": [ { "hp": 50, "spells": [id sihir tambahan] } ]` : "",
    "}",
    `ID: huruf kecil/angka/_ saja. Item baru dirujuk sebagai ${ns}:<id>. Item yang sudah ada di proyek: ${ownItems.slice(0, 80).join(", ") || "(belum ada)"}.`,
    kind === "items" ? "" : ANATOMY_RULES + ' Makhluk berarmor pakai autoTemplate "naga_zirah" (atau template lain + sebut zirah).',
    "Minimal: 1-3 item baru, 1-3 resep yang memakai item itu (mis. sisik -> zirah/perisai, taring -> senjata, jantung -> ramuan), semua stats diisi.",
    `Permintaan: ${request}`,
  ]
    .filter(Boolean)
    .join("\n");
}

function uniqueId(base, taken) {
  let id = slug(base) || "baru";
  let n = 2;
  while (taken.has(id)) id = `${slug(base) || "baru"}_${n++}`;
  taken.add(id);
  return id;
}

const pick = (obj, allowed) => Object.fromEntries(Object.entries(obj ?? {}).filter(([k]) => k in allowed));
const isHexColor = (v) => typeof v === "string" && /^#[0-9a-f]{6}$/i.test(v);
const clampNum = (v, a, b, d) => (Number.isFinite(Number(v)) ? Math.min(b, Math.max(a, Number(v))) : d);

/**
 * Terapkan jawaban Claude ke proyek (mengubah project). Mengembalikan ringkasan.
 * @returns {{ main: any, kind: string, created: {kind: string, id: string, name: string}[], notes: string[] }}
 */
export function applyBundle(kind, text, project, spellIds) {
  const data = typeof text === "string" ? JSON.parse(extractJson(text)) : text;
  const ns = project.namespace || "mineadd";
  const created = [];
  const notes = [];
  for (const k of ["items", "recipes", "sfx", "mobs", "npcs"]) project[k] ??= [];
  const taken = (k) => new Set(project[k].map((e) => e.id).filter(Boolean));
  const idMap = new Map(); // id dari Claude -> id final (kalau bentrok)

  // ---- item baru ----
  const itemIds = taken("items");
  for (const raw of Array.isArray(data.items) ? data.items : []) {
    if (!raw?.name && !raw?.id) continue;
    const want = slug(raw.id || raw.name);
    const id = uniqueId(want, itemIds);
    if (id !== want) idMap.set(`${ns}:${want}`, `${ns}:${id}`);
    const it = { ...structuredClone(ITEM_DEFAULTS), ...pick(raw, ITEM_DEFAULTS), id, name: String(raw.name || id) };
    if (!ICON_SHAPES[it.iconShape]) it.iconShape = "bijih";
    if (!isHexColor(it.iconColor)) it.iconColor = "#8a8a8a";
    if (!isHexColor(it.iconColor2)) it.iconColor2 = "";
    it.textureFile = null;
    project.items.push(it);
    created.push({ kind: "items", id, name: it.name });
  }
  const fixRef = (r) => {
    let v = String(r ?? "").trim();
    if (!v) return "";
    if (!v.includes(":")) v = `${ns}:${slug(v)}`;
    return idMap.get(v) ?? v;
  };

  // ---- suara ----
  const sfxIds = taken("sfx");
  const soundIds = {};
  const base = slug(data.main?.id || data.main?.name || "baru");
  for (const ev of ["ambient", "hurt", "death"]) {
    const raw = data.sounds?.[ev];
    if (!raw) continue;
    const e = { ...structuredClone(SFX_DEFAULTS) };
    applySfxPreset(e, SFX_PRESETS[raw.preset] ? raw.preset : { ambient: "raung", hurt: "pukul", death: "ledakan" }[ev]);
    for (const k of ["freq", "freqEnd", "decay", "volume"]) if (Number.isFinite(Number(raw[k]))) e[k] = Number(raw[k]);
    e.freq = clampNum(e.freq, 20, 8000, 440);
    e.freqEnd = clampNum(e.freqEnd, 20, 8000, 220);
    e.decay = clampNum(e.decay, 0.01, 3, 0.25);
    e.volume = clampNum(e.volume, 0.05, 1, 0.8);
    e.category = SFX_CATEGORIES[raw.category] ? raw.category : kind === "mobs" ? "hostile" : "neutral";
    e.id = uniqueId(`${base}_${ev}`, sfxIds);
    e.name = String(raw.name || `${data.main?.name ?? base} (${ev})`);
    project.sfx.push(e);
    soundIds[ev] = e.id;
    created.push({ kind: "sfx", id: e.id, name: e.name });
  }

  // ---- entri utama ----
  let main;
  if (kind === "items") {
    const raw = data.main ?? {};
    const want = slug(raw.id || raw.name);
    const id = uniqueId(want, itemIds);
    if (id !== want) idMap.set(`${ns}:${want}`, `${ns}:${id}`);
    main = { ...structuredClone(ITEM_DEFAULTS), ...pick(raw, ITEM_DEFAULTS), id, name: String(raw.name || id), textureFile: null };
    if (!ICON_SHAPES[main.iconShape]) main.iconShape = "bijih";
    if (!isHexColor(main.iconColor)) main.iconColor = "#8a8a8a";
    if (!isHexColor(main.iconColor2)) main.iconColor2 = "";
    project.items.push(main);
  } else {
    const defaults = kind === "mobs" ? MOB_DEFAULTS : NPC_DEFAULTS;
    const raw = data.main ?? {};
    const id = uniqueId(raw.id || raw.name, taken(kind));
    main = { ...structuredClone(defaults), ...pick(raw, defaults), id, name: String(raw.name || id) };
    if (raw.spawn && kind === "mobs") main.spawn = { ...structuredClone(MOB_DEFAULTS.spawn), ...pick(raw.spawn, MOB_DEFAULTS.spawn) };
    if (raw.skill && kind === "npcs") main.skill = { ...structuredClone(NPC_DEFAULTS.skill), ...pick(raw.skill, NPC_DEFAULTS.skill) };
    main.model = "auto";
    if (!TEMPLATES[main.autoTemplate]) main.autoTemplate = "humanoid";
    if (main.autoPattern && !PATTERNS[main.autoPattern]) main.autoPattern = "";
    if (!GLOW_PATTERNS[main.autoGlowPattern]) main.autoGlowPattern = "none";
    if (!isHexColor(main.autoGlow)) main.autoGlow = defaults.autoGlow;
    if (!BREATHS[main.autoBreath]) main.autoBreath = "none";
    for (const c of ["eggBase", "eggOverlay"]) if (!isHexColor(main[c])) main[c] = defaults[c];
    main.geoFile = main.animFile = main.textureFile = null;
    if (kind === "mobs" && !PERSONALITIES[main.personality]) main.personality = "terdekat";
    if (kind === "npcs" && main.tameItem) main.tameItem = fixRef(main.tameItem);
    main.soundAmbient = soundIds.ambient ?? "";
    main.soundHurt = soundIds.hurt ?? "";
    main.soundDeath = soundIds.death ?? "";
    if (kind === "mobs") {
      const drops = (Array.isArray(data.drops) ? data.drops : [])
        .filter((d) => d?.item)
        .map((d) => {
          const min = Math.round(clampNum(d.min, 0, 64, 1));
          const max = Math.max(min, Math.round(clampNum(d.max, 0, 64, min)));
          const ch = clampNum(d.chance, 0.1, 100, 100);
          return `${fixRef(d.item)} ${min === max ? min : `${min}-${max}`}${ch < 100 ? ` ${ch}%` : ""}`;
        });
      main.drops = drops.join("\n");
      // lengkapi bagian tubuh yang belum punya drop (tidak menghapus pilihan Claude)
      const before = project.items.length;
      const an = applyAnatomyDrops(main, project);
      for (const it of project.items.slice(before)) created.push({ kind: "items", id: it.id, name: it.name });
      if (an.added.length) notes.push(`${an.added.length} drop anatomis ditambahkan (bagian tubuh yang belum ada dropnya).`);
      const valid = spellIds instanceof Set ? spellIds : new Set(spellIds ?? []);
      const okSpells = (list) => (Array.isArray(list) ? list : String(list ?? "").split(",")).map((s) => String(s).trim()).filter((s) => valid.has(s));
      const sp = okSpells(data.spells);
      const dropped = (Array.isArray(data.spells) ? data.spells.length : 0) - sp.length;
      if (dropped > 0) notes.push(`${dropped} sihir dari Claude tidak ada di tab Sihir, dilewati.`);
      main.spells = sp.join(", ");
      main.phases = (Array.isArray(data.phases) ? data.phases : [])
        .map((p) => ({ hp: Math.round(clampNum(p?.hp, 1, 99, 50)), s: okSpells(p?.spells) }))
        .filter((p) => p.s.length)
        .map((p) => `${p.hp}%: ${p.s.join(", ")}`)
        .join("\n");
    }
    project[kind].push(main);
  }

  // ---- resep ----
  const recipeIds = taken("recipes");
  for (const raw of Array.isArray(data.recipes) ? data.recipes : []) {
    if (!raw?.resultItem) continue;
    const r = { ...structuredClone(RECIPE_DEFAULTS), ...pick(raw, RECIPE_DEFAULTS) };
    if (!["shaped", "shapeless", "furnace", "grid"].includes(r.type)) r.type = "shapeless";
    if (!STATIONS[r.station]) r.station = "arcane_table_5";
    const size = r.type === "shaped" ? 3 : r.type === "grid" ? STATIONS[r.station].size : 0;
    r.grid = size
      ? (Array.isArray(raw.grid) ? raw.grid : []).slice(0, size).map((row) => (Array.isArray(row) ? row : []).slice(0, size).map((c) => (c ? fixRef(c) : "")))
      : [];
    r.ingredients = String(raw.ingredients ?? "")
      .split(/\r?\n/)
      .map((l) => l.trim())
      .filter(Boolean)
      .map((l) => l.replace(/^(\S+)/, (m) => fixRef(m)))
      .join("\n");
    r.input = r.input ? fixRef(r.input) : "";
    r.resultItem = fixRef(r.resultItem);
    r.resultCount = Math.round(clampNum(r.resultCount, 1, 64, 1));
    if (!Array.isArray(r.furnaceTags) || !r.furnaceTags.length) r.furnaceTags = ["furnace"];
    r.id = uniqueId(raw.id || r.resultItem.split(":").pop(), recipeIds);
    project.recipes.push(r);
    created.push({ kind: "recipes", id: r.id, name: r.id });
  }

  if (kind !== "items") notes.push("Model kotak-kotak dibuat otomatis dari bentuk tubuh + warna spawn egg.");
  return { kind, main, created, notes };
}
