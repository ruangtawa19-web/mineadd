// Gambar isometrik kotak-kotak untuk struktur dan bioma. Kanvas 2D biasa, jadi ringan dan jalan tanpa WebGL.
import { blockLook, lookPixels } from "./gen/blocks.js";

/** Balok-balok kecil penyusun satu blok: [x0, y0, z0, x1, y1, z1] dalam satuan blok. */
function parts(look) {
  const f = look.props.facing;
  const top = look.props.half === "top";
  switch (look.shape) {
    case "slab": return [look.props.type === "top" ? [0, 0.5, 0, 1, 1, 1] : [0, 0, 0, 1, 0.5, 1]];
    case "stairs": {
      const back = { east: [0.5, 0, 1, 1], west: [0, 0, 0.5, 1], south: [0, 0.5, 1, 1], north: [0, 0, 1, 0.5] }[f] ?? [0, 0, 1, 0.5];
      const step = [back[0], top ? 0 : 0.5, back[1], back[2], top ? 0.5 : 1, back[3]];
      return top ? [step, [0, 0.5, 0, 1, 1, 1]] : [[0, 0, 0, 1, 0.5, 1], step];
    }
    case "carpet": return [[0, 0, 0, 1, 0.1, 1]];
    case "fluid": return [[0, 0, 0, 1, 0.88, 1]];
    case "chest": return [[0.06, 0, 0.06, 0.94, 0.88, 0.94]];
    case "post": return [[0.34, 0, 0.34, 0.66, 1, 0.66]];
    case "door": return [f === "north" || f === "south" ? [0, 0, 0.4, 1, 1, 0.6] : [0.4, 0, 0, 0.6, 1, 1]];
    case "panel": return [f === "north" ? [0.1, 0, 0.88, 0.9, 1, 1] : f === "south" ? [0.1, 0, 0, 0.9, 1, 0.12] : f === "west" ? [0.88, 0, 0.1, 1, 1, 0.9] : [0, 0, 0.1, 0.12, 1, 0.9]];
    case "plant": return [[0.44, 0, 0.44, 0.56, 0.5, 0.56], [0.28, 0.42, 0.28, 0.72, 0.8, 0.72]];
    case "boss": return [[0.2, 0, 0.2, 0.8, 1.35, 0.8], [0.15, 1.35, 0.15, 0.85, 2, 0.85]];
    default: return [[0, 0, 0, 1, 1, 1]];
  }
}

/** Putar titik x,z sebanyak q kali 90 derajat di dalam kotak w x d. */
const turn = (x, z, w, d, q) => (q === 0 ? [x, z] : q === 1 ? [d - z, x] : q === 2 ? [w - x, d - z] : [z, w - x]);

function tile(pixels, k) {
  const c = document.createElement("canvas");
  c.width = c.height = 16;
  const g = c.getContext("2d");
  const img = g.createImageData(16, 16);
  for (let i = 0; i < pixels.length; i += 4) {
    img.data[i] = pixels[i] * k;
    img.data[i + 1] = pixels[i + 1] * k;
    img.data[i + 2] = pixels[i + 2] * k;
    img.data[i + 3] = pixels[i + 3];
  }
  g.putImageData(img, 0, 0);
  return c;
}

/**
 * @param {HTMLCanvasElement} canvas
 * @param {{size: number[], blocks: Map<string, string>}} world
 * @param {{project?: any, turn?: number, cut?: number, sky?: string[], tint?: Record<string, string>, marks?: {at: number[], kind: string}[]}} [opt]
 *   cut: hanya gambar sampai ketinggian ini. tint: ganti warna blok tertentu (rumput dan daun ikut warna bioma).
 */
export function drawIso(canvas, world, opt = {}) {
  const [sx, sy, sz] = world.size;
  const q = (opt.turn ?? 0) % 4;
  const w = q % 2 ? sz : sx;
  const d = q % 2 ? sx : sz;
  const cut = opt.cut ?? sy;
  const g = canvas.getContext("2d");
  const W = canvas.width;
  const H = canvas.height;
  g.setTransform(1, 0, 0, 1, 0, 0);
  const sky = g.createLinearGradient(0, 0, 0, H);
  sky.addColorStop(0, opt.sky?.[0] ?? "#1b1826");
  sky.addColorStop(1, opt.sky?.[1] ?? "#2b2640");
  g.fillStyle = sky;
  g.fillRect(0, 0, W, H);
  g.imageSmoothingEnabled = false;

  const tall = Math.min(sy, cut) + 1;
  const u = Math.max(2, Math.min((W * 0.94) / (w + d), (H * 0.94) / ((w + d) / 2 + tall * 1.1)));
  const h = u * 1.1;
  const ox = W / 2 - ((w - d) * u) / 2;
  const oy = (H - ((w + d) * u) / 2 - tall * h) / 2 + tall * h;
  const px = (x, z) => ox + (x - z) * u;
  const py = (x, y, z) => oy + ((x + z) * u) / 2 - y * h;

  const looks = new Map();
  const lookOf = (b) => {
    if (!looks.has(b)) {
      const l = blockLook(b, opt.project);
      const t = opt.tint?.[b.replace(/\[.*/, "")];
      if (t) l.color = t;
      const p = l.shape === "air" ? null : lookPixels(l);
      looks.set(b, { ...l, tiles: p && [tile(p, 1), tile(p, 0.8), tile(p, 0.62)], parts: parts(l) });
    }
    return looks.get(b);
  };

  const cells = [];
  const solid = new Set();
  for (const [k, b] of world.blocks) {
    const [x, y, z] = k.split(",").map(Number);
    if (y >= cut) continue;
    const l = lookOf(b);
    if (l.shape === "air") continue;
    const [rx, rz] = turn(x + 0.5, z + 0.5, sx, sz, q);
    const c = { x: Math.floor(rx), y, z: Math.floor(rz), l, id: b };
    cells.push(c);
    if (l.shape === "full") solid.add(`${c.x},${c.y},${c.z}`);
  }
  for (const m of opt.marks ?? []) {
    if (m.at[1] >= cut) continue;
    const [rx, rz] = turn(m.at[0] + 0.5, m.at[2] + 0.5, sx, sz, q);
    const shape = m.kind === "boss" ? "boss" : "chest";
    const l = blockLook("minecraft:stone", opt.project);
    const color = m.kind === "boss" ? "#d8455a" : "#2c3a52";
    const p = lookPixels({ ...l, color, pattern: m.kind === "boss" ? "halus" : "kaca" });
    cells.push({ x: Math.floor(rx), y: m.at[1], z: Math.floor(rz), l: { shape, props: {}, tiles: [tile(p, 1), tile(p, 0.8), tile(p, 0.62)], parts: parts({ shape, props: {} }) } });
  }
  // Dari belakang ke depan, supaya yang dekat menutupi yang jauh.
  cells.sort((a, b) => a.x - b.x || a.z - b.z || a.y - b.y);

  const e = 0.6; // tumpang tindih tipis supaya tidak ada garis di antara blok
  for (const c of cells) {
    const full = c.l.shape === "full";
    g.globalAlpha = c.l.shape === "fluid" ? 0.78 : 1;
    for (const p of c.l.parts) {
      let [x0, z0] = turn(p[0] - 0.5, p[2] - 0.5, 0, 0, q);
      let [x1, z1] = turn(p[3] - 0.5, p[5] - 0.5, 0, 0, q);
      [x0, x1] = [Math.min(x0, x1) + 0.5 + c.x, Math.max(x0, x1) + 0.5 + c.x];
      [z0, z1] = [Math.min(z0, z1) + 0.5 + c.z, Math.max(z0, z1) + 0.5 + c.z];
      const y0 = c.y + p[1];
      const y1 = c.y + p[4];
      const dx = x1 - x0, dz = z1 - z0, dy = y1 - y0;
      const [top, south, east] = c.l.tiles;
      const tw = (v) => Math.max(1, Math.min(16, Math.round(v * 16)));
      if (!(full && solid.has(`${c.x},${c.y},${c.z + 1}`))) {
        g.setTransform(u / 16, u / 32, 0, h / 16, px(x0, z1), py(x0, y1, z1));
        g.drawImage(south, 0, 0, tw(dx), tw(dy), 0, 0, dx * 16 + e, dy * 16 + e);
      }
      if (!(full && solid.has(`${c.x + 1},${c.y},${c.z}`))) {
        g.setTransform(u / 16, -u / 32, 0, h / 16, px(x1, z1), py(x1, y1, z1));
        g.drawImage(east, 0, 0, tw(dz), tw(dy), 0, 0, dz * 16 + e, dy * 16 + e);
      }
      if (!(full && solid.has(`${c.x},${c.y + 1},${c.z}`))) {
        g.setTransform(u / 16, u / 32, -u / 16, u / 32, px(x0, z0), py(x0, y1, z0));
        g.drawImage(top, 0, 0, tw(dx), tw(dz), 0, 0, dx * 16 + e, dz * 16 + e);
      }
    }
  }
  g.globalAlpha = 1;
  g.setTransform(1, 0, 0, 1, 0, 0);
  return { cells: cells.length, scale: u };
}
