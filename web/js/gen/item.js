import { ID_RE, clamp, json, langText, num } from "../util.js";
import { dataUrlToBytes } from "./npc.js";
import { ICON_SHAPES, itemIcon } from "./icon.js";

// kategori menu kreatif yang diterima Bedrock; nilai lain (mis. "food" dari chat) jadi "items"
export const MENU_CATEGORIES = ["construction", "equipment", "items", "nature", "none"];

export const ITEM_DEFAULTS = {
  id: "",
  name: "",
  kind: "basic", // basic | wand | food | material
  stackSize: 64,
  category: "items", // construction | equipment | items | nature
  glint: false,
  nutrition: 4,
  saturation: 0.6,
  canAlwaysEat: false,
  useSeconds: 1.6,
  textureFile: null,
  // Ikon otomatis (dipakai kalau tidak upload png)
  iconShape: "bijih",
  iconColor: "#8a8a8a",
  iconColor2: "",
};

/** @param {typeof ITEM_DEFAULTS} input @param {{namespace: string}} project */
export function generateItem(input, project) {
  const ns = project.namespace;
  const it = { ...ITEM_DEFAULTS, ...input };
  const errors = [];
  const warnings = [];
  if (!ID_RE.test(it.id)) errors.push("ID item wajib diisi, hanya huruf kecil, angka, dan _.");
  if (!langText(it.name)) errors.push("Nama tampilan item wajib diisi.");

  const fullId = `${ns}:${it.id}`;
  const icon = `${ns}_${it.id}`;
  let stack = clamp(Math.round(num(it.stackSize, 64)), 1, 64);
  if (it.kind === "wand") stack = 1;

  const components = {
    "minecraft:icon": icon,
    "minecraft:display_name": { value: `item.${fullId}.name` },
    "minecraft:max_stack_size": stack,
  };
  if (it.glint) components["minecraft:glint"] = true;
  if (it.kind === "wand") components["minecraft:hand_equipped"] = true;
  if (it.kind === "food") {
    components["minecraft:food"] = {
      nutrition: clamp(Math.round(num(it.nutrition, 4)), 0, 20),
      saturation_modifier: clamp(num(it.saturation, 0.6), 0, 2),
      can_always_eat: Boolean(it.canAlwaysEat),
    };
    components["minecraft:use_animation"] = "eat";
    components["minecraft:use_modifiers"] = {
      use_duration: clamp(num(it.useSeconds, 1.6), 0.1, 10),
      movement_modifier: 0.35,
    };
  }

  const files = [
    {
      path: `behavior_pack/items/${it.id}.json`,
      content: json({
        format_version: "1.21.90",
        "minecraft:item": {
          description: { identifier: fullId, menu_category: { category: MENU_CATEGORIES.includes(it.category) ? it.category : "items" } },
          components,
        },
      }),
    },
  ];
  if (it.textureFile?.dataUrl) {
    files.push({ path: `resource_pack/textures/items/${it.id}.png`, content: dataUrlToBytes(it.textureFile.dataUrl) });
  } else {
    if (!ICON_SHAPES[it.iconShape]) warnings.push(`Bentuk ikon "${it.iconShape}" tidak dikenal, dipakai bongkah.`);
    files.push({ path: `resource_pack/textures/items/${it.id}.png`, content: itemIcon(it.iconShape, it.iconColor, it.iconColor2) });
  }
  if (it.kind === "wand") {
    if (!it.skill) warnings.push("Tongkat ini belum punya skill. Pilih satu di \"Skill saat klik kanan\" (dibuat di tab Skill).");
  }

  const snippets = [
    { target: "resource_pack/texts/id_ID.lang (dan en_US.lang)", text: `item.${fullId}.name=${langText(it.name)}` },
    {
      target: "resource_pack/textures/item_texture.json → texture_data",
      text: `"${icon}": { "textures": "textures/items/${it.id}" },`,
    },
  ];
  return { files, snippets, errors, warnings };
}
