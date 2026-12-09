// Fungsi kecil yang dipakai semua generator. Tidak menyentuh DOM supaya bisa dites di Node.

export const ID_RE = /^[a-z0-9_]+$/;
export const REF_RE = /^[a-z0-9_.-]+:[a-z0-9_./-]+$/;

/** Ubah teks bebas jadi id aman: "Aria Bintang" -> "aria_bintang". */
export function slug(text) {
  return String(text ?? "")
    .toLowerCase()
    .normalize("NFKD")
    .replace(/[̀-ͯ]/g, "")
    .replace(/[^a-z0-9]+/g, "_")
    .replace(/^_+|_+$/g, "");
}

export function json(obj) {
  return JSON.stringify(obj, null, 2) + "\n";
}

export function num(v, fallback) {
  const n = Number(v);
  return Number.isFinite(n) ? n : fallback;
}

export function clamp(v, min, max) {
  return Math.min(max, Math.max(min, v));
}

/** "#6e32aa" valid? */
export function isHex(c) {
  return /^#[0-9a-fA-F]{6}$/.test(String(c));
}

/** Nama konstanta JS: "aria_bintang" -> "ARIA_BINTANG". */
export function constName(id) {
  return String(id).toUpperCase();
}

/** Tambahkan namespace kalau user lupa: "stick" -> "minecraft:stick". */
export function ref(v, defaultNs = "minecraft") {
  const s = String(v ?? "").trim().toLowerCase();
  if (!s) return "";
  return s.includes(":") ? s : `${defaultNs}:${s}`;
}

/** Escape teks yang masuk ke file .lang (satu baris, tanpa newline). */
export function langText(s) {
  return String(s ?? "").replace(/[\r\n]+/g, " ").trim();
}

/** Escape untuk string di file JS yang di-generate. */
export function jsString(s) {
  return JSON.stringify(String(s ?? ""));
}
