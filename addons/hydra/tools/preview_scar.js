// Pengganti scar.js untuk preview: bekas tanah & pilar digambar sebagai partikel, tidak ada blok.
export const SCAR = {};
export function scar(dim, c, radius, kind) { globalThis.__MC.scar(c, radius, kind); return 0; }
export function pillar(dim, x, y, z, height, type) { globalThis.__MC.pillar({ x, y, z }, height, type); return height; }
export function startScars() {}
