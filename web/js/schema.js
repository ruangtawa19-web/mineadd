// Deskripsi form tiap jenis konten. app.js membangun form dari sini.
import { ITEM_DEFAULTS } from "./gen/item.js";
import { NPC_DEFAULTS } from "./gen/npc.js";
import { RECIPE_DEFAULTS, STATIONS } from "./gen/recipe.js";

export const SCHEMAS = {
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
              ["humanoid", "Humanoid bawaan (bentuk skin pemain)"],
              ["custom", "Model sendiri dari Blockbench (.geo.json)"],
            ],
          },
          { key: "geoFile", label: "File model .geo.json", type: "file", accept: ".json", read: "text", show: (e) => e.model === "custom" },
          {
            key: "humanoidBones",
            label: "Model pakai nama bone humanoid (head, body, rightArm, ...)",
            type: "checkbox",
            show: (e) => e.model === "custom",
            help: "Centang hanya kalau benar. Kalau salah, animasi jalan tidak jalan atau error di content log.",
          },
          { key: "scale", label: "Skala", type: "number", min: 0.1, max: 10, step: 0.0625 },
          { key: "textureFile", label: "Tekstur .png", type: "file", accept: "image/png", read: "dataUrl" },
        ],
      },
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
          { key: "textureFile", label: "Ikon .png (16x16)", type: "file", accept: "image/png", read: "dataUrl" },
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
