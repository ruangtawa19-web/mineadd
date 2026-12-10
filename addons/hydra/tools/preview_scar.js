// Pengganti scar.js untuk preview: bekas tanah & pilar digambar sebagai partikel, tidak ada blok.
export const SCAR = {};
export function scar(dim, c, radius, kind) { globalThis.__MC.scar(c, radius, kind); return 0; }
export function pillar(dim, x, y, z, height, type) { globalThis.__MC.pillar({ x, y, z }, height, type); return height; }
export function crater(dim, c, radius, depth, kind) { globalThis.__MC.scar(c, radius, kind ?? "crush"); globalThis.__MC.crater?.(c, radius, depth); }
export function raise(dim, c, radius, height, type, shape = "mound") {
  const n = shape === "spikes" ? 10 : shape === "ring" ? 14 : 8;
  for (let i = 0; i < n; i++) {
    const a = (i / n) * Math.PI * 2, d = shape === "ring" ? radius * 0.8 : Math.random() * radius;
    globalThis.__MC.pillar({ x: c.x + Math.cos(a) * d, y: c.y, z: c.z + Math.sin(a) * d }, Math.max(1, Math.round(height * (shape === "mound" ? 1 - d / radius : 0.7 + Math.random() * 0.3))), type);
  }
}
export function startScars() {}
