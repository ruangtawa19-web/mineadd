// Logika resep tanpa API Minecraft, supaya bisa dites di Node.

export const STATION_LABELS = {
  arcane_table_5: "Meja Arkana 5x5",
  arcane_table_7: "Meja Arkana 7x7",
  cooking_pot_3: "Panci Masak 3x3",
};

/**
 * Hitung bahan yang dibutuhkan dari pattern + key.
 * Di form UI posisi tidak dipakai, jadi resep berpola sama dengan "kumpulkan bahan ini".
 * @param {import("./types.js").GridRecipe} recipe
 * @returns {Map<string, number>} itemId -> jumlah
 */
export function requiredItems(recipe) {
  const need = new Map();
  for (const row of recipe.pattern) {
    for (const ch of row) {
      if (ch === " ") continue;
      const item = recipe.key[ch]?.item;
      if (!item) throw new Error(`Resep ${recipe.id}: simbol "${ch}" tidak ada di key`);
      need.set(item, (need.get(item) ?? 0) + 1);
    }
  }
  return need;
}

/**
 * @param {Map<string, number>} need
 * @param {Map<string, number>} have
 * @returns {{item: string, need: number, have: number}[]} bahan yang kurang
 */
export function missingItems(need, have) {
  const out = [];
  for (const [item, n] of need) {
    const h = have.get(item) ?? 0;
    if (h < n) out.push({ item, need: n, have: h });
  }
  return out;
}

/**
 * Rencana pengambilan bahan dari slot inventory.
 * @param {Map<string, number>} need
 * @param {({typeId: string, amount: number} | undefined)[]} slots
 * @returns {{slot: number, take: number}[] | undefined} undefined kalau bahan kurang
 */
export function planConsume(need, slots) {
  const left = new Map(need);
  const plan = [];
  slots.forEach((s, slot) => {
    if (!s) return;
    const n = left.get(s.typeId);
    if (!n) return;
    const take = Math.min(n, s.amount);
    plan.push({ slot, take });
    left.set(s.typeId, n - take);
  });
  for (const n of left.values()) if (n > 0) return undefined;
  return plan;
}

/** Cek data resep dari generator; kembalikan daftar masalah (kosong = aman). */
export function validateRecipe(r) {
  const problems = [];
  if (!r || typeof r !== "object") return ["bukan objek"];
  if (typeof r.id !== "string") problems.push("id hilang");
  if (!(r.station in STATION_LABELS)) problems.push(`stasiun tidak dikenal: ${r.station}`);
  if (!Array.isArray(r.pattern) || !r.pattern.length) problems.push("pattern kosong");
  if (!r.result?.item) problems.push("hasil kosong");
  if (!problems.length) {
    try {
      requiredItems(r);
    } catch (e) {
      problems.push(e instanceof Error ? e.message : String(e));
    }
  }
  return problems;
}

/** "minecraft:iron_ingot" -> "iron ingot" untuk teks tombol. */
export function prettyItem(id) {
  return String(id).replace(/^minecraft:/, "").replace(/_/g, " ");
}
