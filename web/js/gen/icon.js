// Ikon item piksel 16x16 otomatis (gaya kotak-kotak Minecraft), supaya item baru tidak wajib upload png.
// Tiap bentuk = 16 baris x 16 kolom. '.' kosong, o garis luar, d gelap, b dasar, l terang, w kilap.
import { encodePng } from "./png.js";

export const ICON_SHAPES = {
  permata: { label: "Permata / kristal", rows: [
    "................", "................", ".....oooooo.....", "....olwwllbo....", "...olwllllbdo...", "..olwllllbbddo..", "..obbbbbbbbbdo..", "...obbbbbbbdo...",
    "....obbbbbdo....", ".....obbbdo.....", "......obdo......", ".......oo.......", "................", "................", "................", "................"] },
  sisik: { label: "Sisik", rows: [
    "................", "................", "......oooo......", "....oollllo.....", "...olwwlllbo....", "..olwllllbbbo...", "..olllllbbbbo...", "..obllbbbbbdo...",
    "..obbbbbbbddo...", "...obbbbbddo....", "...obbbbddo.....", "....obbddo......", ".....oddo.......", "......oo........", "................", "................"] },
  taring: { label: "Taring / cakar", rows: [
    "................", "...........oo...", "..........owo...", ".........owlo...", "........owlbo...", ".......owlbdo...", "......owlbbo....", ".....owlbbdo....",
    "....owlbbdo.....", "...owlbbdo......", "...olbbdo.......", "..olbddo........", "..obddo.........", "..oddo..........", "..ooo...........", "................"] },
  tulang: { label: "Tulang / batang", rows: [
    "................", "..oo............", ".owlo...........", ".olbbo..........", "..obbdo.........", "...obldo........", "....obldo.......", ".....obldo......",
    "......obldo.....", ".......obldo....", "........obldo...", ".........obbdo..", "..........obbdo.", "...........odo..", "............o...", "................"] },
  bijih: { label: "Bongkah / bijih", rows: [
    "................", "................", "................", ".....ooooo......", "...oolllbbo.....", "..olwlbbbbdoo...", "..olllbbbbbddo..", ".olllbbbbbbbddo.",
    ".obllbbbbbbbbdo.", ".obbbbbbbbbbddo.", "..obbbbbbbbddo..", "..oobbbbbddoo...", "....ooddddo.....", "......oooo......", "................", "................"] },
  bubuk: { label: "Bubuk / debu", rows: [
    "................", "................", "................", "................", "......w.........", "....l...b.......", ".......l...d....", "...b..wl.b......",
    "......lbbl..l...", "..l..lbbbbd.....", ".....bbbbbbd.b..", "...dbbbbbbbbd...", "..obbbbbbbbbbdo.", "..oddddddddddo..", "...oooooooooo...", "................"] },
  daging: { label: "Daging / makanan", rows: [
    "................", "................", "......oooo......", "....oollllo.....", "...olwllllbo....", "..olwlllbbbbo...", "..ollllbbbbbdo..", "..olllbbbbbbdo..",
    "..obllbbbbbddo..", "...obbbbbbddo...", "....obbbdddoo...", ".....oddddo.ow..", "......oooo.owwo.", "...........owo..", "............o...", "................"] },
  bulu: { label: "Bulu", rows: [
    "................", "..........oo....", ".........olwo...", "........olwlo...", ".......olwlbo...", "......olwlbo....", ".....olwlbdo....", "....olwlbdo.....",
    "....olwbbdo.....", "...olwbbdo......", "...olbbdo.......", "..olbddo........", "..obdoo.........", ".odo............", ".oo.............", "................"] },
  botol: { label: "Botol / ramuan", rows: [
    "................", "......oooo......", "......odbo......", "......olbo......", "......oooo......", ".....olwbbo.....", "....olwbbbbo....", "...olwlbbbbdo...",
    "...olllbbbbdo...", "...obllbbbbdo...", "...obbbbbbbdo...", "...obbbbbbddo...", "....obbbbddo....", ".....oooooo.....", "................", "................"] },
  koin: { label: "Koin / lencana", rows: [
    "................", "................", ".....oooooo.....", "....owwllllo....", "...owllbbllbo...", "..owlbbbbbblbo..", "..olbbllllbbbo..", "..olblbbbblbbo..",
    "..olblbbbblbdo..", "..olbbllllbbdo..", "..obbbbbbbbbdo..", "...obbbbbbbdo...", "....obddddddo...", ".....oooooo.....", "................", "................"] },
  tongkat: { label: "Tongkat / batang sihir", rows: [
    "................", "...........ooo..", "..........owwlo.", "..........olbbo.", "...........obdo.", "..........obdo..", ".........odbo...", "........odbo....",
    ".......odbo.....", "......odbo......", ".....odbo.......", "....odbo........", "...odbo.........", "..oddo..........", "..ooo...........", "................"] },
  hati: { label: "Hati / inti", rows: [
    "................", "................", "...ooo....ooo...", "..owllo..owllo..", ".owwlllooolllbo.", ".owllllllllbbbo.", ".olllllllbbbbdo.", ".olllllbbbbbbdo.",
    "..olllbbbbbbdo..", "...obbbbbbbdo...", "....obbbbbdo....", ".....obbbdo.....", "......obdo......", ".......oo.......", "................", "................"] },
};

function hexRgb(hex) {
  const m = String(hex ?? "").match(/^#?([0-9a-f]{6})$/i);
  const n = m ? parseInt(m[1], 16) : 0x8a8a8a;
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}
const mix = (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t));

/** Palet dari 1 warna utama (+ warna kedua opsional untuk sisi gelap). */
export function iconPalette(color, color2) {
  const base = hexRgb(color);
  const dark = color2 ? hexRgb(color2) : mix(base, [0, 0, 0], 0.4);
  return {
    o: mix(dark, [0, 0, 0], 0.55),
    d: dark,
    b: base,
    l: mix(base, [255, 255, 255], 0.3),
    w: mix(base, [255, 255, 255], 0.65),
  };
}

/** Kembalikan bytes PNG 16x16. */
export function itemIcon(shape, color, color2) {
  const rows = (ICON_SHAPES[shape] ?? ICON_SHAPES.bijih).rows;
  const pal = iconPalette(color, color2);
  const rgba = new Uint8Array(16 * 16 * 4);
  for (let y = 0; y < 16; y++) {
    for (let x = 0; x < 16; x++) {
      const c = pal[rows[y][x]];
      if (!c) continue;
      const i = (y * 16 + x) * 4;
      rgba.set([...c, 255], i);
    }
  }
  return encodePng(16, 16, rgba);
}

/** data URL untuk pratinjau di browser. */
export function itemIconDataUrl(shape, color, color2) {
  const bytes = itemIcon(shape, color, color2);
  let s = "";
  for (const b of bytes) s += String.fromCharCode(b);
  return "data:image/png;base64," + btoa(s);
}
