// Deskripsi form tiap jenis konten. app.js membangun form dari sini.
import { ITEM_DEFAULTS } from "./gen/item.js";
import { MOB_DEFAULTS, PERSONALITIES } from "./gen/mob.js";
import { BREATHS, DETAILS, GLOW_PATTERNS, MODEL_DEFAULTS, PATTERNS, SHAPE_FIELDS, SHAPE_OPTIONS, TEMPLATES, autoModelSpec } from "./gen/model.js";
import { NPC_DEFAULTS } from "./gen/npc.js";
import { SFX_CATEGORIES, SFX_DEFAULTS, SFX_PRESETS, WAVES, applySfxPreset } from "./gen/sfx.js";
import { BLOCK_TEXTURES, VANILLA_PARTICLES, VFX_DEFAULTS, VFX_DIRS, VFX_MODES, VFX_PIXELS, VFX_PRESETS, VFX_SHAPES, applyVfxPreset } from "./gen/vfx.js";
import { RECIPE_DEFAULTS, STATIONS } from "./gen/recipe.js";
import { SHADER_DEFAULTS, SHADER_NUMBERS, SHADER_PRESETS, SHADOW_DISTANCES, SHADOW_SIZES, applyShaderPreset } from "./gen/shader.js";
import { ICON_SHAPES } from "./gen/icon.js";
import { applyAnatomyDrops } from "./gen/anatomy.js";
import { VANILLA_PARTICLE_IDS } from "./data/vanilla_items.js";

/** Salin model otomatis ke tab Model, lalu entri ini memakai model itu. */
function copyAutoModel(entry, project) {
  if (!entry.id) return "Isi ID dulu.";
  let id = entry.id;
  for (let i = 2; project.models.some((m) => m.id === id); i++) id = `${entry.id}_${i}`;
  const spec = autoModelSpec(entry);
  spec.id = id;
  spec.name = entry.name || id;
  project.models.push(spec);
  entry.model = "gen";
  entry.modelRef = id;
  return `Model "${id}" dibuat di tab Model.`;
}

/** Pilihan model diisi dari proyek saat form digambar (lihat app.js: options boleh fungsi). */
const sfxOptions = (project) => [["", "— tanpa suara —"], ...(project?.sfx ?? []).filter((x) => x.id).map((x) => [x.id, x.name || x.id])];
const soundSection = {
  title: "Suara (dari tab SFX)",
  fields: [
    { key: "soundAmbient", label: "Suara diam / mengaum", type: "select", options: sfxOptions },
    { key: "soundHurt", label: "Suara kena pukul", type: "select", options: sfxOptions },
    { key: "soundDeath", label: "Suara mati", type: "select", options: sfxOptions },
  ],
};
const modelOptions = (project) => [["", "— pilih —"], ...(project?.models ?? []).filter((m) => m.id).map((m) => [m.id, m.name || m.id])];

// pilihan variasi bentuk (mob/NPC otomatis): "acak" = tetap-acak dari ID, jadi tiap makhluk beda
const shapeFields = () =>
  Object.entries(SHAPE_OPTIONS).map(([k, def]) => ({
    key: SHAPE_FIELDS[k],
    label: def.label,
    type: "select",
    options: [["", "Acak (tetap per ID, sesuai template)"], ...Object.entries(def.opts)],
    show: (e) => e.model === "auto",
    help: k === "build" ? "Beberapa pilihan hanya berpengaruh pada template tertentu (mis. kaki panjang untuk laba-laba, sayap lebar untuk makhluk terbang)." : undefined,
  }));
// untuk tab Model (ukuran badan/kepala diatur langsung, jadi hanya tanduk/punggung/ekor)
const modelShapeFields = () =>
  [["hornStyle", "horn"], ["spineStyle", "spine"], ["tailTip", "tailTip"], ["ears", "ears"]].map(([key, k]) => ({
    key,
    label: SHAPE_OPTIONS[k].label,
    type: "select",
    options: [["", "Bawaan"], ...Object.entries(SHAPE_OPTIONS[k].opts)],
  }));

/** Penggeser untuk angka shader; batas dan labelnya sama dengan menu di dalam game. */
const shaderNumber = (key, extra = {}) => {
  const [, , min, max, step, label] = SHADER_NUMBERS.find((n) => n[0] === key);
  return { key, label, type: "range", min, max, step, ...extra };
};
const shadowOn = { show: (e) => e.shadows };

export const SCHEMAS = {
  shaders: {
    defaults: SHADER_DEFAULTS,
    title: (e) => e.name || e.id || "Shader baru",
    sections: [
      {
        title: "Shader",
        fields: [
          { key: "name", label: "Nama", type: "text", placeholder: "Senja Mineadd", autoId: true },
          { key: "id", label: "ID", type: "text", help: "Jadi nama file di folder shaderpacks. ID yang sama menimpa versi sebelumnya." },
          { key: "preset", label: "Mulai dari gaya", type: "template", options: Object.entries(SHADER_PRESETS).map(([k, p]) => [k, p.label]), apply: applyShaderPreset, confirm: "Ganti gaya? Semua pengaturan shader ini akan ditimpa." },
        ],
      },
      {
        title: "Langit dan matahari",
        fields: [
          { key: "skyTop", label: "Langit atas", type: "color" },
          { key: "skyHorizon", label: "Langit dekat cakrawala", type: "color" },
          { key: "sunColor", label: "Cahaya siang", type: "color" },
          { key: "duskColor", label: "Senja dan fajar", type: "color" },
          { key: "nightColor", label: "Malam", type: "color" },
          shaderNumber("sunPower"), shaderNumber("nightPower"), shaderNumber("ambient"), shaderNumber("stars"), shaderNumber("fog"), shaderNumber("rays"),
        ],
      },
      {
        title: "Bayangan",
        fields: [
          { key: "shadows", label: "Bayangan matahari", type: "checkbox", help: "Bagian paling berat. Matikan untuk PC tanpa kartu grafis khusus." },
          { key: "shadowPixels", label: "Tepi bayangan kotak-kotak, mengikuti piksel blok", type: "checkbox", ...shadowOn },
          shaderNumber("shadowSoft", shadowOn), shaderNumber("shadowStrength", shadowOn),
          { key: "shadowDistance", label: "Jarak bayangan", type: "select", options: SHADOW_DISTANCES.map((d) => [d, `${d} blok`]), ...shadowOn },
          { key: "shadowRes", label: "Ketajaman bayangan", type: "select", options: SHADOW_SIZES.map((d) => [d, `${d} px`]), ...shadowOn },
          shaderNumber("lightSteps", { help: "2 atau 3 memberi kesan kartun." }),
        ],
      },
      {
        title: "Obor, gua, dan blok menyala",
        fields: [
          { key: "torchColor", label: "Warna cahaya obor", type: "color" },
          shaderNumber("torchPower"), shaderNumber("glow"),
          shaderNumber("caveLight", { help: "Berlaku juga di dungeon Mineadd. Nol berarti gelap gulita tanpa obor." }),
          { key: "handLight", label: "Obor di tangan menerangi sekitar", type: "checkbox" },
        ],
      },
      {
        title: "Air dan angin",
        fields: [
          { key: "waterColor", label: "Warna air", type: "color" },
          shaderNumber("waterAlpha"), shaderNumber("waterWave"),
          { key: "waterReflect", label: "Pantulan", type: "select", options: [[0, "Mati"], [1, "Langit saja (ringan)"], [2, "Langit dan benda (berat)"]] },
          shaderNumber("wind"),
        ],
      },
      {
        title: "Warna akhir",
        fields: [shaderNumber("exposure"), shaderNumber("contrast"), shaderNumber("saturation"), shaderNumber("warmth"), shaderNumber("bloom"), shaderNumber("vignette"), shaderNumber("outline")],
      },
    ],
  },
  sfx: {
    defaults: SFX_DEFAULTS,
    title: (e) => e.name || e.id || "SFX baru",
    sections: [
      {
        title: "Suara",
        fields: [
          { key: "name", label: "Nama", type: "text", placeholder: "Bola api meledak", autoId: true },
          { key: "id", label: "ID", type: "text", help: "Jadi event <namespace>.<id> (contoh: /playsound mineadd.bola_api @s)." },
          { key: "preset", label: "Mulai dari preset", type: "template", options: Object.entries(SFX_PRESETS).map(([k, p]) => [k, p.label]), apply: applySfxPreset, confirm: "Ganti preset? Pengaturan suara ini akan ditimpa." },
          { key: "category", label: "Kategori (pengaturan volume di game)", type: "select", options: Object.entries(SFX_CATEGORIES) },
          { key: "volume", label: "Volume (0-1)", type: "number", min: 0, max: 1, step: 0.05 },
          { key: "pitchVar", label: "Variasi nada acak di game (0-0.5)", type: "number", min: 0, max: 0.5, step: 0.05, help: "Supaya suara yang sering diputar tidak terdengar sama persis." },
        ],
      },
      {
        title: "Nada",
        fields: [
          { key: "wave", label: "Gelombang", type: "select", options: Object.entries(WAVES) },
          { key: "freq", label: "Nada awal (Hz)", type: "number", min: 20, max: 12000, step: 10 },
          { key: "freqEnd", label: "Nada akhir (Hz)", type: "number", min: 20, max: 12000, step: 10, help: "Lebih rendah = turun (jatuh/ledakan), lebih tinggi = naik (mengumpulkan tenaga)." },
          { key: "duty", label: "Lebar pulsa (gelombang kotak)", type: "number", min: 0.05, max: 0.95, step: 0.05, show: (e) => (e.wave ?? "kotak") === "kotak" },
          { key: "vibrato", label: "Getar (0-1)", type: "number", min: 0, max: 1, step: 0.05 },
          { key: "vibratoSpeed", label: "Kecepatan getar (Hz)", type: "number", min: 0.1, max: 40, step: 0.5 },
          { key: "noise", label: "Campuran desis (0-1)", type: "number", min: 0, max: 1, step: 0.05, show: (e) => e.wave !== "desis" },
        ],
      },
      {
        title: "Bentuk suara (detik)",
        fields: [
          { key: "attack", label: "Naik", type: "number", min: 0, max: 5, step: 0.01 },
          { key: "sustain", label: "Tahan", type: "number", min: 0, max: 10, step: 0.01 },
          { key: "decay", label: "Pudar", type: "number", min: 0.005, max: 10, step: 0.01 },
          { key: "repeat", label: "Ulang (ketukan)", type: "number", min: 1, max: 16 },
          { key: "repeatGap", label: "Jeda antar ketukan", type: "number", min: 0, max: 2, step: 0.01, show: (e) => Number(e.repeat) > 1 },
          { key: "lowpass", label: "Terang (1) ↔ teredam (0)", type: "number", min: 0.01, max: 1, step: 0.05 },
          { key: "crush", label: "Kasar 8-bit (0-1)", type: "number", min: 0, max: 1, step: 0.05 },
          { key: "seed", label: "Variasi desis (angka acak)", type: "number", min: 1 },
        ],
      },
    ],
  },
  vfx: {
    defaults: VFX_DEFAULTS,
    title: (e) => e.name || e.id || "VFX baru",
    sections: [
      {
        title: "Efek partikel",
        fields: [
          { key: "name", label: "Nama", type: "text", placeholder: "Ledakan api", autoId: true },
          { key: "id", label: "ID", type: "text", help: "Jadi <namespace>:<id> di game." },
          { key: "preset", label: "Mulai dari preset", type: "template", options: Object.entries(VFX_PRESETS).map(([k, p]) => [k, p.label]), apply: applyVfxPreset, confirm: "Ganti preset? Pengaturan efek ini akan ditimpa." },
          { key: "mode", label: "Cara muncul", type: "select", options: Object.entries(VFX_MODES) },
          { key: "count", label: "Jumlah partikel", type: "number", min: 1, max: 2000, show: (e) => e.mode !== "aliran" },
          { key: "rate", label: "Partikel per detik", type: "number", min: 1, max: 1000, show: (e) => e.mode === "aliran" },
          { key: "duration", label: "Lama aliran (detik)", type: "number", min: 0.05, max: 30, step: 0.05, show: (e) => e.mode === "aliran" },
        ],
      },
      {
        title: "Bentuk & gerak (satuan blok)",
        fields: [
          { key: "shape", label: "Bentuk sumber", type: "select", options: Object.entries(VFX_SHAPES) },
          { key: "radius", label: "Radius / setengah lebar", type: "number", min: 0, max: 64, step: 0.05 },
          { key: "height", label: "Tinggi tiang", type: "number", min: 0, max: 64, step: 0.1, show: (e) => e.shape === "tiang" },
          { key: "direction", label: "Arah", type: "select", options: Object.entries(VFX_DIRS) },
          { key: "speed", label: "Kecepatan (blok/detik)", type: "number", min: 0, max: 100, step: 0.1 },
          { key: "gravity", label: "Gravitasi (+ jatuh, - naik)", type: "number", min: -50, max: 50, step: 0.5 },
          { key: "drag", label: "Hambatan udara", type: "number", min: 0, max: 20, step: 0.1 },
          { key: "lifeMin", label: "Umur partikel min (detik)", type: "number", min: 0.05, max: 20, step: 0.05 },
          { key: "lifeMax", label: "Umur partikel maks (detik)", type: "number", min: 0.05, max: 20, step: 0.05 },
        ],
      },
      {
        title: "Tampilan",
        fields: [
          { key: "texSource", label: "Butiran", type: "select", options: [["piksel", "Piksel kotak buatan generator"], ["blok", "Serpihan tekstur blok"]] },
          { key: "pixel", label: "Bentuk piksel", type: "select", options: Object.entries(VFX_PIXELS), show: (e) => e.texSource !== "blok" },
          {
            key: "block",
            label: "Blok",
            type: "select",
            options: (project) => [
              ...Object.keys(BLOCK_TEXTURES).map((k) => [k, k.split("/").pop().replace(/_/g, " ")]),
              ...(project?.blocks ?? []).filter((b) => b.id).map((b) => [`textures/blocks/${project.namespace}/${b.id}`, `${b.name || b.id} (buatanmu)`]),
            ],
            show: (e) => e.texSource === "blok",
            help: "Di game memakai tekstur asli blok. Di pratinjau web blok vanilla tampil sebagai warna mirip.",
          },
          { key: "tint", label: "Warnai serpihan blok dengan warna di bawah", type: "checkbox", show: (e) => e.texSource === "blok" },
          { key: "sizeStart", label: "Ukuran awal (blok)", type: "number", min: 0, max: 16, step: 0.05 },
          { key: "sizeEnd", label: "Ukuran akhir (blok)", type: "number", min: 0, max: 16, step: 0.05 },
          { key: "colorStart", label: "Warna awal", type: "color" },
          { key: "colorEnd", label: "Warna akhir", type: "color" },
          { key: "fade", label: "Memudar di akhir", type: "checkbox" },
          { key: "glow", label: "Menyala (tidak terpengaruh gelap)", type: "checkbox" },
          { key: "seed", label: "Variasi (angka acak)", type: "number", min: 1 },
        ],
      },
      {
        title: "Partikel vanilla tambahan",
        fields: [{ key: "extras", label: "Ikut dimunculkan bersama efek ini", type: "extras", options: [...Object.entries(VANILLA_PARTICLES), ...VANILLA_PARTICLE_IDS.filter(([id, ok]) => ok && !VANILLA_PARTICLES["minecraft:" + id]).map(([id]) => ["minecraft:" + id, id.replace(/_/g, " ")])] }],
      },
    ],
  },
  models: {
    defaults: MODEL_DEFAULTS,
    title: (e) => e.name || e.id || "Model baru",
    sections: [
      {
        title: "Model kotak-kotak",
        fields: [
          { key: "name", label: "Nama", type: "text", placeholder: "Golem Batu", autoId: true },
          { key: "id", label: "ID", type: "text" },
          { key: "template", label: "Mulai dari template", type: "template", options: Object.entries(TEMPLATES).map(([k, t]) => [k, t.label]), help: "Mengganti template menimpa badan & bagian." },
          { key: "detail", label: "Detail", type: "select", options: Object.entries(DETAILS) },
          { key: "pattern", label: "Pola tekstur", type: "select", options: Object.entries(PATTERNS) },
          { key: "main", label: "Warna utama", type: "color" },
          { key: "second", label: "Warna kedua", type: "color" },
          { key: "accent", label: "Warna aksen (tanduk, duri)", type: "color" },
          { key: "armor", label: "Warna zirah / armor (logam)", type: "color" },
          { key: "eye", label: "Warna mata", type: "color" },
          { key: "glowPattern", label: "Pola menyala", type: "select", options: Object.entries(GLOW_PATTERNS), help: "Seperti urat ungu kraken / retakan lava golem: tetap terang di tempat gelap (material emissive). Mata ikut menyala." },
          { key: "glow", label: "Warna menyala", type: "color", show: (e) => e.glowPattern && e.glowPattern !== "none" },
          { key: "breath", label: "Semburan dari mulut", type: "select", options: Object.entries(BREATHS).map(([k, b]) => [k, b.label]), help: "Menambah serangan semburan (animasi + partikel kotak). Butuh kepala." },
          ...modelShapeFields(),
          { key: "seed", label: "Variasi pola (angka acak)", type: "number", min: 1 },
        ],
      },
      {
        title: "Badan (piksel, 16 = 1 blok)",
        fields: [
          { key: "body.w", label: "Lebar", type: "number", min: 2, max: 64 },
          { key: "body.h", label: "Tinggi", type: "number", min: 2, max: 64 },
          { key: "body.d", label: "Panjang", type: "number", min: 2, max: 96 },
          { key: "body.upright", label: "Badan tegak (seperti manusia)", type: "checkbox" },
        ],
      },
      { title: "Bagian tubuh", fields: [{ key: "parts", label: "Tambah, hapus, atau ubah bagian. Ruas = jumlah segmen (leher, ekor, tentakel).", type: "parts" }] },
    ],
  },
  npcs: {
    defaults: NPC_DEFAULTS,
    title: (e) => e.name || e.id || "NPC baru",
    sections: [
      {
        title: "Identitas",
        fields: [
          { key: "name", label: "Nama tampilan", type: "text", placeholder: "Aria", autoId: true },
          { key: "id", label: "ID", type: "text", help: "Jadi mineadd:companion_<id>. Huruf kecil, angka, _." },
          { key: "eggBase", label: "Warna dasar spawn egg", type: "color" },
          { key: "eggOverlay", label: "Warna bintik spawn egg", type: "color" },
        ],
      },
      {
        title: "Status",
        fields: [
          { key: "health", label: "HP", type: "number", min: 1, max: 2048 },
          { key: "attack", label: "Damage pukulan", type: "number", min: 0, step: 0.5 },
          { key: "speed", label: "Kecepatan", type: "number", min: 0.05, max: 2, step: 0.01, help: "Aria pakai 0.3." },
          { key: "aggroRadius", label: "Jarak cari musuh (blok)", type: "number", min: 1, max: 64 },
          { key: "tameItem", label: "Item untuk menjinakkan", type: "text", placeholder: "minecraft:diamond" },
          { key: "followStart", label: "Mulai ikut kalau jauh (blok)", type: "number", min: 2, max: 32 },
          { key: "followStop", label: "Berhenti di jarak (blok)", type: "number", min: 1, max: 16 },
        ],
      },
      {
        title: "Model & tekstur",
        fields: [
          {
            key: "model",
            label: "Model",
            type: "select",
            options: [
              ["auto", "Otomatis (kotak-kotak dari template)"],
              ["gen", "Dari tab Model (bisa diedit detail)"],
              ["humanoid", "Humanoid bawaan Minecraft"],
              ["custom", "Model sendiri dari Blockbench (.geo.json)"],
            ],
          },
          { key: "autoTemplate", label: "Bentuk tubuh", type: "select", options: Object.entries(TEMPLATES).map(([k, t]) => [k, t.label]), show: (e) => e.model === "auto" },
          { key: "autoDetail", label: "Detail model", type: "select", options: [["", "Ikut tingkat (bos = paling detail)"], ...Object.entries(DETAILS)], show: (e) => e.model === "auto" },
          { key: "autoPattern", label: "Pola kulit", type: "select", options: [["", "Polos"], ...Object.entries(PATTERNS).filter(([k]) => k !== "polos")], show: (e) => e.model === "auto" },
          { key: "autoGlowPattern", label: "Pola menyala", type: "select", options: Object.entries(GLOW_PATTERNS), show: (e) => e.model === "auto" },
          { key: "autoGlow", label: "Warna menyala", type: "color", show: (e) => e.model === "auto" && e.autoGlowPattern && e.autoGlowPattern !== "none" },
          { key: "autoBreath", label: "Semburan dari mulut", type: "select", options: Object.entries(BREATHS).map(([k, b]) => [k, b.label]), show: (e) => e.model === "auto" },
          { key: "autoParts", label: "Hiasan & bagian tambahan (ditambahkan ke bentuk tubuh)", type: "parts", show: (e) => e.model === "auto", help: "Contoh: Hiasan bebas, tempel di Ekor, bentuk Gugus kristal, warna #9fe8ff, menyala. Chat Claude juga bisa mengisi ini." },
          ...shapeFields(),
          { key: "_makeModel", label: "Ingin ubah bagian tubuh satu per satu?", type: "action", button: "Salin ke tab Model untuk diedit", run: copyAutoModel, show: (e) => e.model === "auto", help: "Warna model diambil dari warna spawn egg." },
          { key: "modelRef", label: "Model dari tab Model", type: "select", options: modelOptions, show: (e) => e.model === "gen" },
          { key: "geoFile", label: "File model .geo.json", type: "file", accept: ".json", read: "text", show: (e) => e.model === "custom" },
          { key: "animFile", label: "Animasi .animation.json (opsional)", type: "file", accept: ".json", read: "text", show: (e) => e.model === "custom", help: "Dari Blockbench. Nama animasi berisi idle / walk / attack dipakai otomatis." },
          {
            key: "humanoidBones",
            label: "Model pakai nama bone humanoid (head, body, rightArm, ...)",
            type: "checkbox",
            show: (e) => e.model === "custom",
            help: "Centang hanya kalau benar. Kalau salah, animasi jalan tidak jalan atau error di content log.",
          },
          { key: "scale", label: "Skala", type: "number", min: 0.1, max: 10, step: 0.0625 },
          { key: "textureFile", label: "Tekstur .png", type: "file", accept: "image/png", read: "dataUrl", help: "Kosongkan kalau model dari generator (teksturnya ikut dibuat)." },
        ],
      },
      soundSection,
      {
        title: "Skill kecil (otomatis berkala)",
        fields: [
          { key: "skill.name", label: "Nama skill", type: "text", placeholder: "Tombak Percikan" },
          { key: "skill.intervalTicks", label: "Jeda (tick, 20 = 1 detik)", type: "number", min: 20, max: 12000 },
          { key: "skill.range", label: "Jangkauan (blok)", type: "number", min: 1, max: 48 },
          { key: "skill.damage", label: "Damage", type: "number", min: 0, step: 0.5 },
          { key: "skill.particle", label: "Partikel", type: "text", placeholder: "mineadd:arcane_spark" },
          { key: "skill.sounds", label: "Sound (pisah koma)", type: "text" },
        ],
      },
    ],
  },
  mobs: {
    defaults: MOB_DEFAULTS,
    title: (e) => e.name || e.id || "Mob baru",
    sections: [
      {
        title: "Identitas",
        fields: [
          { key: "name", label: "Nama tampilan", type: "text", placeholder: "Goblin Gua", autoId: true },
          { key: "id", label: "ID", type: "text", help: "Jadi mineadd:<id>." },
          { key: "rank", label: "Tingkat", type: "select", options: [["biasa", "Biasa"], ["elit", "Elit"], ["minibos", "Mini-bos (boss bar)"], ["bos", "Bos (boss bar + langit gelap)"]] },
          { key: "eggBase", label: "Warna dasar spawn egg", type: "color" },
          { key: "eggOverlay", label: "Warna bintik spawn egg", type: "color" },
        ],
      },
      {
        title: "Status",
        fields: [
          { key: "health", label: "HP", type: "number", min: 1 },
          { key: "attack", label: "Damage pukulan", type: "number", min: 0, step: 0.5 },
          { key: "speed", label: "Kecepatan", type: "number", min: 0.05, max: 2, step: 0.01, help: "Zombie 0.23, Aria 0.3." },
          { key: "followRange", label: "Jarak kejar (blok)", type: "number", min: 4, max: 64 },
          { key: "armor", label: "Tahan knockback (0-1)", type: "number", min: 0, max: 1, step: 0.1 },
          { key: "xp", label: "XP saat mati", type: "number", min: 0 },
          { key: "burnsInDaylight", label: "Terbakar kena matahari", type: "checkbox" },
          { key: "fireImmune", label: "Kebal api", type: "checkbox" },
          { key: "attackCompanions", label: "Juga menyerang NPC companion", type: "checkbox" },
        ],
      },
      {
        title: "Model & tekstur",
        fields: [
          { key: "model", label: "Model", type: "select", options: [
              ["auto", "Otomatis (kotak-kotak dari template)"],
              ["gen", "Dari tab Model (bisa diedit detail)"],
              ["humanoid", "Humanoid bawaan Minecraft"],
              ["custom", "Model sendiri dari Blockbench (.geo.json)"],
            ] },
          { key: "autoTemplate", label: "Bentuk tubuh", type: "select", options: Object.entries(TEMPLATES).map(([k, t]) => [k, t.label]), show: (e) => e.model === "auto" },
          { key: "autoDetail", label: "Detail model", type: "select", options: [["", "Ikut tingkat (bos = paling detail)"], ...Object.entries(DETAILS)], show: (e) => e.model === "auto" },
          { key: "autoPattern", label: "Pola kulit", type: "select", options: [["", "Polos"], ...Object.entries(PATTERNS).filter(([k]) => k !== "polos")], show: (e) => e.model === "auto" },
          { key: "autoGlowPattern", label: "Pola menyala", type: "select", options: Object.entries(GLOW_PATTERNS), show: (e) => e.model === "auto" },
          { key: "autoGlow", label: "Warna menyala", type: "color", show: (e) => e.model === "auto" && e.autoGlowPattern && e.autoGlowPattern !== "none" },
          { key: "autoBreath", label: "Semburan dari mulut", type: "select", options: Object.entries(BREATHS).map(([k, b]) => [k, b.label]), show: (e) => e.model === "auto" },
          { key: "autoParts", label: "Hiasan & bagian tambahan (ditambahkan ke bentuk tubuh)", type: "parts", show: (e) => e.model === "auto", help: "Contoh: Hiasan bebas, tempel di Ekor, bentuk Gugus kristal, warna #9fe8ff, menyala. Chat Claude juga bisa mengisi ini." },
          ...shapeFields(),
          { key: "_makeModel", label: "Ingin ubah bagian tubuh satu per satu?", type: "action", button: "Salin ke tab Model untuk diedit", run: copyAutoModel, show: (e) => e.model === "auto", help: "Warna model diambil dari warna spawn egg." },
          { key: "modelRef", label: "Model dari tab Model", type: "select", options: modelOptions, show: (e) => e.model === "gen" },
          { key: "geoFile", label: "File model .geo.json", type: "file", accept: ".json", read: "text", show: (e) => e.model === "custom" },
          { key: "animFile", label: "Animasi .animation.json (opsional)", type: "file", accept: ".json", read: "text", show: (e) => e.model === "custom", help: "Nama animasi berisi idle / walk / attack dipakai otomatis." },
          { key: "humanoidBones", label: "Model pakai nama bone humanoid", type: "checkbox", show: (e) => e.model === "custom" && !e.animFile },
          { key: "scale", label: "Skala", type: "number", min: 0.1, max: 20, step: 0.1 },
          { key: "textureFile", label: "Tekstur .png", type: "file", accept: "image/png", read: "dataUrl", help: "Kosongkan kalau model dari generator (teksturnya ikut dibuat)." },
        ],
      },
      soundSection,
      {
        title: "Drop",
        fields: [
          { key: "drops", label: "Item yang dijatuhkan", type: "drops", help: "Pilih dari semua item Minecraft atau item buatanmu (tab Item)." },
          {
            key: "_anatomy",
            label: "Drop sesuai tubuh",
            type: "action",
            button: "Tambah drop dari anatomi tubuh",
            help: "Dari bentuk model: daging, tulang, mata, jantung, taring, tanduk, cakar, sisik/kulit, selaput sayap, duri; kalau berzirah: potongan besi + pelat zirah. Jumlah ikut ukuran & tingkat. Drop yang sudah ada tidak dihapus.",
            run: (e, project) => {
              const r = applyAnatomyDrops(e, project);
              return r.added.length ? `Ditambah ${r.added.length} drop (${r.items.length} item baru di tab Item).` : "Semua bagian tubuh sudah punya drop.";
            },
          },
        ],
      },
      {
        title: "Spawn alami",
        fields: [
          { key: "spawn.natural", label: "Muncul sendiri di dunia", type: "checkbox", help: "Mati = cuma lewat spawner dungeon atau spawn egg (disarankan untuk dungeon, cap mob tetap terjaga)." },
          { key: "spawn.biomeTag", label: "Tag bioma", type: "text", placeholder: "monster", show: (e) => e.spawn?.natural },
          { key: "spawn.surface", label: "Di permukaan", type: "checkbox", show: (e) => e.spawn?.natural },
          { key: "spawn.underground", label: "Di bawah tanah", type: "checkbox", show: (e) => e.spawn?.natural },
          { key: "spawn.maxLight", label: "Cahaya maksimal (0-15)", type: "number", min: 0, max: 15, show: (e) => e.spawn?.natural },
          { key: "spawn.weight", label: "Bobot (zombie = 100)", type: "number", min: 1, show: (e) => e.spawn?.natural },
          { key: "spawn.herdMin", label: "Rombongan min", type: "number", min: 1, max: 10, show: (e) => e.spawn?.natural },
          { key: "spawn.herdMax", label: "Rombongan maks", type: "number", min: 1, max: 10, show: (e) => e.spawn?.natural },
        ],
      },
      {
        title: "Sihir & perilaku (pola Hydra)",
        fields: [
          { key: "personality", label: "Sifat memilih target", type: "select", options: Object.entries(PERSONALITIES) },
          { key: "spells", label: "Sihir (ID dari tab Sihir, pisah koma)", type: "text", placeholder: "ignis.bola.C, ignis.semburan.B" },
          { key: "spellIntervalTicks", label: "Jeda sihir (tick)", type: "number", min: 20 },
          { key: "phases", label: "Fase (per baris: HP%: sihir tambahan)", type: "textarea", placeholder: "50%: ignis.hujan.A\n20%: ignis+fulgur.ledakan.S" },
          { key: "resistProjectile", label: "Tahan panah/proyektil (%)", type: "number", min: 0, max: 95 },
          { key: "resistMagic", label: "Tahan sihir (%)", type: "number", min: 0, max: 95 },
        ],
      },
    ],
  },
  items: {
    defaults: ITEM_DEFAULTS,
    title: (e) => e.name || e.id || "Item baru",
    sections: [
      {
        title: "Item",
        fields: [
          { key: "name", label: "Nama tampilan", type: "text", placeholder: "Tongkat Pemula", autoId: true },
          { key: "id", label: "ID", type: "text", help: "Jadi mineadd:<id>." },
          {
            key: "kind",
            label: "Jenis",
            type: "select",
            options: [
              ["basic", "Biasa"],
              ["material", "Bahan crafting"],
              ["wand", "Tongkat/senjata (dipegang tegak, stack 1)"],
              ["food", "Makanan"],
            ],
          },
          {
            key: "category",
            label: "Tab creative",
            type: "select",
            options: [
              ["items", "Items"],
              ["equipment", "Equipment"],
              ["nature", "Nature"],
              ["construction", "Construction"],
            ],
          },
          { key: "stackSize", label: "Maks stack", type: "number", min: 1, max: 64, show: (e) => e.kind !== "wand" },
          { key: "glint", label: "Berkilau (efek enchant)", type: "checkbox" },
          { key: "iconShape", label: "Ikon otomatis: bentuk", type: "select", options: Object.entries(ICON_SHAPES).map(([k, v]) => [k, v.label]), show: (e) => !e.textureFile },
          { key: "iconColor", label: "Ikon otomatis: warna utama", type: "color", show: (e) => !e.textureFile },
          { key: "iconColor2", label: "Ikon otomatis: warna sisi gelap (opsional)", type: "color", show: (e) => !e.textureFile },
          { key: "textureFile", label: "Atau upload ikon .png (16x16)", type: "file", accept: "image/png", read: "dataUrl" },
        ],
      },
      {
        title: "Makanan",
        show: (e) => e.kind === "food",
        fields: [
          { key: "nutrition", label: "Nutrisi (0-20)", type: "number", min: 0, max: 20 },
          { key: "saturation", label: "Saturasi", type: "number", min: 0, max: 2, step: 0.1 },
          { key: "useSeconds", label: "Lama makan (detik)", type: "number", min: 0.1, max: 10, step: 0.1 },
          { key: "canAlwaysEat", label: "Bisa dimakan walau kenyang", type: "checkbox" },
        ],
      },
    ],
  },
  recipes: {
    defaults: RECIPE_DEFAULTS,
    title: (e) => e.id || "Resep baru",
    sections: [
      {
        title: "Resep",
        fields: [
          { key: "id", label: "ID resep", type: "text", placeholder: "tongkat_pemula" },
          {
            key: "type",
            label: "Tipe",
            type: "select",
            options: [
              ["shaped", "Meja crafting vanilla 3x3 (berpola)"],
              ["shapeless", "Meja crafting vanilla (tanpa pola)"],
              ["furnace", "Tungku / smoker / campfire vanilla"],
              ["grid", "Custom mineadd 5x5 / 7x7 / masak 3x3"],
            ],
          },
          {
            key: "station",
            label: "Stasiun custom",
            type: "select",
            options: Object.entries(STATIONS).map(([k, v]) => [k, v.label]),
            show: (e) => e.type === "grid",
          },
          { key: "grid", label: "Pola (isi ID item per kotak; kosong = tidak ada)", type: "grid", show: (e) => e.type === "shaped" || e.type === "grid" },
          {
            key: "ingredients",
            label: "Bahan (satu per baris, contoh: minecraft:stick x2)",
            type: "textarea",
            show: (e) => e.type === "shapeless",
          },
          { key: "input", label: "Bahan masuk", type: "text", placeholder: "minecraft:raw_iron", show: (e) => e.type === "furnace" },
          {
            key: "furnaceTags",
            label: "Bisa di",
            type: "multi",
            options: [
              ["furnace", "Furnace"],
              ["blast_furnace", "Blast furnace"],
              ["smoker", "Smoker"],
              ["campfire", "Campfire"],
              ["soul_campfire", "Soul campfire"],
            ],
            show: (e) => e.type === "furnace",
          },
          { key: "resultItem", label: "Item hasil", type: "text", placeholder: "mineadd:wand_beginner", help: "Tanpa namespace dianggap mineadd:." },
          { key: "resultCount", label: "Jumlah hasil", type: "number", min: 1, max: 64 },
        ],
      },
    ],
  },
};
