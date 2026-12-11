import { ID_RE, REF_RE, clamp, json, num, ref } from "../util.js";

// Tipe resep:
//  shaped     -> resep vanilla meja crafting (maks 3x3)
//  shapeless  -> resep vanilla tanpa pola
//  furnace    -> resep tungku vanilla (furnace/blast_furnace/smoker/campfire)
//  grid       -> resep custom 3x3/5x5/7x7 untuk stasiun mineadd (dibaca script, BUKAN fitur vanilla)
export const STATIONS = {
  arcane_table_5: { label: "Meja Arkana 5x5", size: 5 },
  arcane_table_7: { label: "Meja Arkana 7x7", size: 7 },
  cooking_pot_3: { label: "Panci Masak 3x3", size: 3 },
};

export const RECIPE_DEFAULTS = {
  id: "",
  type: "shaped",
  station: "arcane_table_5",
  furnaceTags: ["furnace"],
  grid: [], // array baris, isi item id atau ""
  ingredients: "", // shapeless: satu item per baris, boleh "minecraft:stick x2"
  input: "",
  resultItem: "",
  resultCount: 1,
};

export function gridSize(r) {
  if (r.type === "shaped") return 3;
  if (r.type === "grid") return STATIONS[r.station]?.size ?? 5;
  return 0;
}

/** Potong baris/kolom kosong di pinggir supaya pola bisa ditaruh di mana saja di grid. */
export function trimGrid(grid) {
  let rows = grid.map((row) => row.map((c) => ref(c)));
  while (rows.length && rows[0].every((c) => !c)) rows.shift();
  while (rows.length && rows[rows.length - 1].every((c) => !c)) rows.pop();
  if (!rows.length) return [];
  const width = Math.max(...rows.map((r) => r.length));
  rows = rows.map((r) => [...r, ...Array(width - r.length).fill("")]);
  let left = 0;
  while (left < width && rows.every((r) => !r[left])) left++;
  let right = width - 1;
  while (right >= left && rows.every((r) => !r[right])) right--;
  return rows.map((r) => r.slice(left, right + 1));
}

const KEY_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

/** Ubah grid item jadi pattern + key ala vanilla. */
export function toPattern(grid) {
  const key = {};
  const byItem = new Map();
  const pattern = grid.map((row) =>
    row
      .map((cell) => {
        if (!cell) return " ";
        if (!byItem.has(cell)) {
          const ch = KEY_CHARS[byItem.size];
          byItem.set(cell, ch);
          key[ch] = { item: cell };
        }
        return byItem.get(cell);
      })
      .join(""),
  );
  return { pattern, key, distinct: byItem.size };
}

/** "minecraft:stick x2" -> { item, count } */
export function parseIngredientLine(line) {
  const m = String(line).trim().match(/^(\S+?)(?:\s*[x*]\s*(\d+))?$/i);
  if (!m) return null;
  return { item: ref(m[1]), count: m[2] ? Number(m[2]) : 1 };
}

/** @param {typeof RECIPE_DEFAULTS} input @param {{namespace: string}} project */
export function generateRecipe(input, project) {
  const ns = project.namespace;
  const r = { ...RECIPE_DEFAULTS, ...input };
  const errors = [];
  const warnings = [];
  if (!ID_RE.test(r.id)) errors.push("ID resep wajib diisi, hanya huruf kecil, angka, dan _.");
  const fullId = `${ns}:${r.id}`;
  const result = ref(r.resultItem, ns);
  const count = clamp(Math.round(num(r.resultCount, 1)), 1, 64);
  if (!REF_RE.test(result)) errors.push("Item hasil wajib diisi (contoh: mineadd:wand_beginner).");
  const checkRef = (item) => {
    if (item && !REF_RE.test(item)) errors.push(`ID item tidak valid: "${item}"`);
  };

  const files = [];
  const resultObj = count > 1 ? { item: result, count } : { item: result };

  if (r.type === "shaped" || r.type === "grid") {
    const size = gridSize(r);
    // Grid dari UI bisa "bolong" (baris belum pernah diisi) atau berisi null setelah lewat JSON.
    const src = Array.isArray(r.grid) ? r.grid : [];
    const raw = Array.from({ length: size }, (_, y) => Array.from({ length: size }, (_, x) => src[y]?.[x] || ""));
    if (src.some((row, y) => Array.isArray(row) && row.some((c, x) => c && (x >= size || y >= size)))) {
      warnings.push(`Ada isi di luar grid ${size}x${size}, sudah dibuang.`);
    }
    const grid = trimGrid(raw);
    if (!grid.length) errors.push("Pola resep masih kosong.");
    grid.flat().forEach(checkRef);
    const { pattern, key, distinct } = toPattern(grid);
    if (distinct > KEY_CHARS.length) errors.push("Terlalu banyak jenis bahan.");

    if (r.type === "shaped") {
      const firstItem = Object.values(key)[0]?.item;
      files.push({
        path: `behavior_pack/recipes/${r.id}.json`,
        content: json({
          format_version: "1.20.10",
          "minecraft:recipe_shaped": {
            description: { identifier: fullId },
            tags: ["crafting_table"],
            pattern,
            key,
            unlock: firstItem ? [{ item: firstItem }] : undefined,
            result: resultObj,
          },
        }),
      });
    } else {
      const station = STATIONS[r.station] ? r.station : "arcane_table_5";
      const data = { id: fullId, station, size, pattern, key, result: { item: result, count } };
      files.push({
        path: `behavior_pack/scripts/data/recipes/${r.id}.js`,
        content:
          `// Dibuat oleh Mineadd Generator. Resep custom untuk ${STATIONS[station].label}.\n` +
          `// Ini BUKAN resep vanilla: perlu sistem crafting form UI di script add-on yang membacanya.\n` +
          `export default ${JSON.stringify(data, null, 2)};\n`,
      });
    }
  } else if (r.type === "shapeless") {
    const lines = String(r.ingredients ?? "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
    const ingredients = [];
    for (const line of lines) {
      const p = parseIngredientLine(line);
      if (!p) {
        errors.push(`Baris bahan tidak terbaca: "${line}"`);
        continue;
      }
      checkRef(p.item);
      ingredients.push(p.count > 1 ? p : { item: p.item });
    }
    const total = ingredients.reduce((s, i) => s + (i.count ?? 1), 0);
    if (!ingredients.length) errors.push("Bahan resep shapeless masih kosong.");
    if (total > 9) errors.push(`Total bahan ${total}, maksimal 9 untuk meja crafting vanilla.`);
    files.push({
      path: `behavior_pack/recipes/${r.id}.json`,
      content: json({
        format_version: "1.20.10",
        "minecraft:recipe_shapeless": {
          description: { identifier: fullId },
          tags: ["crafting_table"],
          ingredients,
          unlock: ingredients.length ? [{ item: ingredients[0].item }] : undefined,
          result: resultObj,
        },
      }),
    });
  } else if (r.type === "furnace") {
    const input = ref(r.input);
    if (!input) errors.push("Bahan tungku wajib diisi.");
    checkRef(input);
    const allowed = ["furnace", "blast_furnace", "smoker", "campfire", "soul_campfire"];
    const tags = (r.furnaceTags ?? []).filter((t) => allowed.includes(t));
    if (!tags.length) errors.push("Pilih minimal satu jenis tungku.");
    files.push({
      path: `behavior_pack/recipes/${r.id}.json`,
      content: json({
        format_version: "1.20.10",
        "minecraft:recipe_furnace": {
          description: { identifier: fullId },
          // Format resmi (bedrock-samples furnace_beef.json): output = string id, ada unlock.
          unlock: [{ item: input }],
          tags,
          input,
          output: result,
        },
      }),
    });
  } else {
    errors.push(`Tipe resep tidak dikenal: ${r.type}`);
  }

  return { files, snippets: [], errors, warnings };
}
