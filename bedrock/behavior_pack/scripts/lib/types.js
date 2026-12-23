// Bentuk data yang dihasilkan Mineadd Generator (web/). Cuma untuk cek tipe, tidak ada isi.

/**
 * @typedef {Object} CompanionSkill
 * @property {string} name
 * @property {number} intervalTicks
 * @property {number} range
 * @property {number} damage
 * @property {string} particle
 * @property {string[]} sounds
 */

/**
 * @typedef {Object} CompanionDef
 * @property {string} id       contoh "mineadd:companion_lyra"
 * @property {string} name
 * @property {CompanionSkill} skill
 */

/**
 * @typedef {Object} GridRecipe
 * @property {string} id
 * @property {string} station  "arcane_table_5" | "arcane_table_7" | "cooking_pot_3"
 * @property {number} size
 * @property {string[]} pattern
 * @property {Record<string, {item: string}>} key
 * @property {{item: string, count: number}} result
 */

export {};
