// Dunia kecil untuk pratinjau shader: pantai, bukit dengan gua, pohon, rumah, dan lampion.
// Teksturnya digambar kode ini sendiri (tekstur Mojang tidak boleh disertakan).
const X = 48, Y = 34, Z = 48, SEA = 9;
export const SPAWN = [24, SEA + 5, 24];
export const CAVE = [37.5, 13.2, 38.5];

const TILES = ["dirt", "grass_side", "grass_top", "stone", "sand", "log", "log_top", "leaves", "planks", "water", "lantern", "glass", "bricks", "short_grass", "flower", "cloud", "rune", "sun", "moon"];
const TILE = Object.fromEntries(TILES.map((n, i) => [n, i]));
const COLS = 8;

/** id untuk block.properties: 10001 air, 10002 tanaman, 10003 daun, 10004 menyala. */
const BLOCKS = {
  dirt: {}, stone: {}, sand: {}, planks: {}, bricks: {},
  grass: { side: "grass_side", top: "grass_top", bottom: "dirt" },
  log: { side: "log", top: "log_top", bottom: "log_top" },
  leaves: { id: 10003, clear: true },
  water: { id: 10001, clear: true, glassy: true },
  lantern: { id: 10004, emit: 15 },
  rune: { id: 10004, emit: 7 },
  glass: { clear: true, glassy: true },
  short_grass: { id: 10002, clear: true, cross: true },
  flower: { id: 10002, clear: true, cross: true },
};
const NAMES = [null, ...Object.keys(BLOCKS)];

function random(seed) {
  return () => ((seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0) / 4294967296);
}

/** Atlas tekstur 16 px per blok sebagai ImageData. */
export function atlas() {
  const rows = Math.ceil(TILES.length / COLS), w = COLS * 16, image = new ImageData(w, rows * 16);
  const put = (tile, x, y, [r, g, b], a = 255) => {
    const i = (((Math.floor(tile / COLS) * 16 + y) * w + (tile % COLS) * 16 + x) * 4);
    image.data.set([r, g, b, a], i);
  };
  const shade = (c, k) => c.map((v) => Math.max(0, Math.min(255, v * k)));
  const pick = (r, list) => list[Math.floor(r() * list.length)];
  const DIRT = [[134, 96, 67], [121, 85, 58], [150, 108, 74], [104, 74, 52]], GRASS = [[104, 159, 56], [94, 146, 50], [116, 173, 64], [86, 134, 46]];
  const draw = {
    dirt: (r) => pick(r, DIRT),
    grass_top: (r) => pick(r, GRASS),
    grass_side: (r, x, y) => pick(r, y < 3 + ((x * 7) % 3) ? GRASS : DIRT),
    stone: (r, x, y) => shade([126, 126, 128], (y + (x >> 2)) % 5 ? 0.94 + r() * 0.1 : 0.82),
    sand: (r) => shade([219, 207, 160], 0.93 + r() * 0.1),
    log: (r, x) => shade([104, 82, 50], (x * 5) % 4 ? 0.95 + r() * 0.15 : 0.7),
    log_top: (r, x, y) => shade([176, 142, 88], Math.round(Math.hypot(x - 7.5, y - 7.5)) % 2 ? 0.8 : 1),
    leaves: (r) => (r() < 0.2 ? null : shade([72, 126, 40], 0.7 + r() * 0.5)),
    planks: (r, x, y) => shade([172, 138, 84], y % 4 === 3 || (x === ((y >> 2) * 7) % 16) ? 0.68 : 0.93 + r() * 0.1),
    water: (r, x, y) => [...shade([150, 170, 190], 0.85 + 0.2 * Math.sin(x * 0.8 + y * 0.4) * 0.6 + r() * 0.12), 170],
    lantern: (r, x, y) => (x < 2 || x > 13 || y < 2 || y > 13 ? shade([92, 62, 40], 0.9 + r() * 0.2) : shade([255, 214, 128], 0.9 + r() * 0.1)),
    glass: (r, x, y) => (x === 0 || y === 0 || x === 15 || y === 15 ? [214, 84, 190, 230] : [224, 96, 200, 120]),
    bricks: (r, x, y) => shade([104, 98, 116], y % 8 === 7 || (x + (y >> 3) * 8) % 16 === 15 ? 0.6 : 0.92 + r() * 0.14),
    short_grass: (r, x, y) => (y > 3 + ((x * 11) % 9) && x % 3 !== 1 ? shade(pick(r, GRASS), 1.05) : null),
    flower: (r, x, y) => (y < 8 && Math.abs(x - 7.5) + Math.abs(y - 4.5) < 4 ? (Math.hypot(x - 7.5, y - 4.5) < 1.3 ? [250, 214, 70] : [226, 62, 72]) : y >= 8 && (x === 7 || x === 8) ? [84, 140, 48] : null),
    cloud: () => [255, 255, 255],
    rune: (r, x, y) => (((x === 4 || x === 11) && y > 2 && y < 13) || ((y === 3 || y === 8) && x > 3 && x < 12) ? [120, 250, 230] : shade([84, 80, 98], 0.9 + r() * 0.2)),
    sun: (r, x, y) => (x > 3 && x < 12 && y > 3 && y < 12 ? [255, 244, 200] : [0, 0, 0]),
    moon: (r, x, y) => (x > 4 && x < 11 && y > 4 && y < 11 ? shade([210, 218, 236], r() < 0.25 ? 0.75 : 1) : [0, 0, 0]),
  };
  TILES.forEach((name, tile) => {
    const r = random(tile * 7919 + 17);
    for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
      const c = draw[name](r, x, y);
      put(tile, x, y, c ?? [60, 90, 40], c ? (c[3] ?? 255) : 0);
    }
  });
  return { image, rows };
}

const at = (x, y, z) => (y * Z + z) * X + x;
const inside = (x, y, z) => x >= 0 && y >= 0 && z >= 0 && x < X && y < Y && z < Z;

function build() {
  const cells = new Uint8Array(X * Y * Z), r = random(42);
  const set = (x, y, z, name) => { if (inside(x, y, z)) cells[at(x, y, z)] = name ? NAMES.indexOf(name) : 0; };
  const get = (x, y, z) => (inside(x, y, z) ? NAMES[cells[at(x, y, z)]] : null);
  const height = (x, z) => {
    const hill = 13 * Math.exp(-((x - 38) ** 2 + (z - 39) ** 2) / 110), shore = (x * 0.5 + z * 0.75 - 24) * 0.22;
    const bumps = Math.sin(x * 0.35) * 0.7 + Math.cos(z * 0.3 + x * 0.1) * 0.8;
    const edge = Math.min(x, z, X - 1 - x, Z - 1 - z);
    return Math.round(Math.max(3, Math.min(SEA + shore + bumps + hill, SEA + 2.5 + hill + bumps * 0.6) - Math.max(0, 5 - edge) * 1.6));
  };
  for (let x = 0; x < X; x++) for (let z = 0; z < Z; z++) {
    const h = height(x, z);
    for (let y = 0; y <= h; y++) set(x, y, z, y < h - 3 ? "stone" : h <= SEA ? "sand" : y === h ? "grass" : "dirt");
    for (let y = h + 1; y <= SEA; y++) set(x, y, z, "water");
    if (h > SEA) { const v = r(); if (v < 0.16) set(x, h + 1, z, "short_grass"); else if (v < 0.19) set(x, h + 1, z, "flower"); }
  }
  // Gua batu di dalam bukit, terbuka ke arah pantai.
  for (let x = 32; x <= 43; x++) for (let z = 33; z <= 44; z++) for (let y = 10; y <= 17; y++) {
    const wall = x === 32 || x === 43 || z === 33 || z === 44 || y === 10 || y === 17;
    set(x, y, z, wall ? "bricks" : null);
  }
  for (const [x, z] of [[33, 34], [42, 34], [33, 43], [42, 43]]) for (let y = 11; y < 17; y++) set(x, y, z, y === 14 ? "rune" : "bricks");
  for (let z = 24; z <= 33; z++) for (let x = 36; x <= 38; x++) for (let y = 11; y <= 13; y++) set(x, y, z, null);
  set(38, 11, 42, "lantern");
  // Pohon.
  for (const [tx, tz, tall] of [[17, 32, 6], [28, 38, 7], [13, 40, 5], [42, 22, 5]]) {
    const base = height(tx, tz) + 1;
    for (let y = 2; y <= 5; y++) for (let x = -2; x <= 2; x++) for (let z = -2; z <= 2; z++) {
      const size = y > 3 ? 1 : 2;
      if (Math.abs(x) <= size && Math.abs(z) <= size && (Math.abs(x) + Math.abs(z) < size * 2 || r() < 0.4)) set(tx + x, base + tall - 5 + y, tz + z, "leaves");
    }
    for (let y = 0; y < tall; y++) set(tx, base + y, tz, "log");
  }
  // Rumah dengan jendela kaca berwarna.
  const f = height(24, 31) + 1;
  for (let x = 21; x <= 27; x++) for (let z = 28; z <= 33; z++) {
    for (let y = f - 3; y < f; y++) set(x, y, z, "bricks");
    for (let y = f; y <= f + 5; y++) {
      const wall = x === 21 || x === 27 || z === 28 || z === 33, corner = (x === 21 || x === 27) && (z === 28 || z === 33);
      set(x, y, z, y > f + 3 ? null : wall ? (corner ? "log" : "planks") : null);
    }
    set(x, f + 4, z, "planks");
  }
  for (const y of [f + 1, f + 2]) { set(22, y, 28, "glass"); set(23, y, 28, "glass"); set(21, y, 30, "glass"); set(21, y, 31, "glass"); }
  for (const y of [f, f + 1]) set(25, y, 28, null);
  set(24, f + 3, 31, "lantern");
  for (const [x, z] of [[19, 25], [30, 27]]) { const y = height(x, z) + 1; set(x, y, z, "log"); set(x, y + 1, z, "lantern"); }
  return { cells, get };
}

/** Cahaya langit dan cahaya blok, disebar satu tingkat per blok seperti di Minecraft. */
function spread({ get }) {
  const sky = new Uint8Array(X * Y * Z), torch = new Uint8Array(X * Y * Z);
  const passes = (x, y, z) => { const b = get(x, y, z); return !b || BLOCKS[b].clear; };
  const flood = (light, queue) => {
    for (let i = 0; i < queue.length; i++) {
      const [x, y, z] = queue[i], level = light[at(x, y, z)] - 1;
      if (level < 1) continue;
      for (const [dx, dy, dz] of DIRS) {
        const a = x + dx, b = y + dy, c = z + dz;
        if (inside(a, b, c) && passes(a, b, c) && light[at(a, b, c)] < level) { light[at(a, b, c)] = level; queue.push([a, b, c]); }
      }
    }
  };
  const open = [], lamps = [];
  for (let x = 0; x < X; x++) for (let z = 0; z < Z; z++) {
    for (let y = Y - 1, level = 15; y >= 0 && passes(x, y, z) && level > 0; y--) {
      const b = get(x, y, z);
      if (b === "leaves" || b === "water") level--;
      sky[at(x, y, z)] = level;
      open.push([x, y, z]);
    }
    for (let y = 0; y < Y; y++) { const b = get(x, y, z); if (b && BLOCKS[b].emit) { torch[at(x, y, z)] = BLOCKS[b].emit; lamps.push([x, y, z]); } }
  }
  flood(sky, open);
  flood(torch, lamps);
  return { sky, torch };
}

const DIRS = [[1, 0, 0], [-1, 0, 0], [0, 1, 0], [0, -1, 0], [0, 0, 1], [0, 0, -1]];
// Sudut tiap sisi, berlawanan arah jarum jam dilihat dari luar: [x, y, z, u, v].
const FACES = [
  [[1, 0, 1, 0, 1], [1, 0, 0, 1, 1], [1, 1, 0, 1, 0], [1, 1, 1, 0, 0]],
  [[0, 0, 0, 0, 1], [0, 0, 1, 1, 1], [0, 1, 1, 1, 0], [0, 1, 0, 0, 0]],
  [[0, 1, 1, 0, 1], [1, 1, 1, 1, 1], [1, 1, 0, 1, 0], [0, 1, 0, 0, 0]],
  [[0, 0, 0, 0, 1], [1, 0, 0, 1, 1], [1, 0, 1, 1, 0], [0, 0, 1, 0, 0]],
  [[0, 0, 1, 0, 1], [1, 0, 1, 1, 1], [1, 1, 1, 1, 0], [0, 1, 1, 0, 0]],
  [[1, 0, 0, 0, 1], [0, 0, 0, 1, 1], [0, 1, 0, 1, 0], [1, 1, 0, 0, 0]],
];
/** Tiap titik: posisi 3, uv 2, cahaya 2, warna 4, normal 3, id blok 1, tengah tekstur 2. */
export const STRIDE = 17;

export function scene() {
  const world = build(), { sky, torch } = spread(world), { get } = world;
  const rows = Math.ceil(TILES.length / COLS), solid = [], glassy = [], clouds = [];
  const uvOf = (tile, u, v) => [((tile % COLS) + u * 0.998 + 0.001) / COLS, (Math.floor(tile / COLS) + v * 0.998 + 0.001) / rows];
  const lm = (level) => (level / 15) * 0.9375 + 0.03125;
  const quad = (out, points, tile, normal, id, light, color) => {
    const mid = uvOf(tile, 0.5, 0.5), v = points.map((p, i) => [p[0], p[1], p[2], ...uvOf(tile, p[3], p[4]), lm(light[i][0]), lm(light[i][1]), ...color(i), ...normal, id, ...mid]);
    out.push(...v[0], ...v[1], ...v[2], ...v[0], ...v[2], ...v[3]);
  };
  const opaque = (x, y, z) => { const b = get(x, y, z); return Boolean(b) && !BLOCKS[b].clear; };
  const lightAt = (x, y, z) => (inside(x, y, z) ? [torch[at(x, y, z)], sky[at(x, y, z)]] : [0, 15]);
  for (let y = 0; y < Y; y++) for (let z = 0; z < Z; z++) for (let x = 0; x < X; x++) {
    const name = get(x, y, z);
    if (!name) continue;
    const b = BLOCKS[name], out = b.glassy ? glassy : solid, id = b.id ?? 0;
    if (b.cross) {
      const l = lightAt(x, y, z), k = 0.7071;
      for (const [ax, az, bx, bz] of [[0.15, 0.15, 0.85, 0.85], [0.85, 0.85, 0.15, 0.15], [0.15, 0.85, 0.85, 0.15], [0.85, 0.15, 0.15, 0.85]])
        quad(out, [[x + ax, y, z + az, 0, 1], [x + bx, y, z + bz, 1, 1], [x + bx, y + 1, z + bz, 1, 0], [x + ax, y + 1, z + az, 0, 0]], TILE[name], [(az - bz) * k, 0, (bx - ax) * k], id, [l, l, l, l], () => [1, 1, 1, 1]);
      continue;
    }
    DIRS.forEach((d, face) => {
      const nx = x + d[0], ny = y + d[1], nz = z + d[2], next = get(nx, ny, nz);
      if (!inside(nx, ny, nz) && face !== 2) return;
      if (opaque(nx, ny, nz) || (next === name && name !== "leaves")) return;
      if (name === "water" && face !== 2 && next !== null) return;
      const tile = TILE[face === 2 ? (b.top ?? name) : face === 3 ? (b.bottom ?? name) : (b.side ?? name)];
      // Air permukaan sedikit lebih rendah dari satu blok, seperti di game.
      const drop = name === "water" && get(x, y + 1, z) !== "water" ? 0.11 : 0;
      const [u, v] = [0, 1, 2].filter((i) => !d[i]), light = [], ao = [];
      const points = FACES[face].map((c) => {
        const a = [nx, ny, nz], e = [nx, ny, nz], f = [nx, ny, nz];
        a[u] += c[u] ? 1 : -1; e[v] += c[v] ? 1 : -1; f[u] = a[u]; f[v] = e[v];
        const sides = [opaque(...a), opaque(...e)], hidden = sides[0] && sides[1];
        const near = [[nx, ny, nz], a, e, ...(hidden ? [] : [f])].filter((p) => !opaque(...p)).map((p) => lightAt(...p));
        light.push([0, 1].map((i) => near.reduce((s, l) => s + l[i], 0) / near.length));
        ao.push(1 - 0.2 * (hidden ? 3 : sides[0] + sides[1] + opaque(...f)));
        return [x + c[0], y + c[1] - (c[1] ? drop : 0), z + c[2], c[3], c[4]];
      });
      quad(out, points, tile, d, id, b.emit ? light.map((l) => [b.emit, l[1]]) : light, (i) => (b.emit ? [1, 1, 1, 1] : [ao[i], ao[i], ao[i], 1]));
    });
  }
  // Laut sampai ke cakrawala, di luar pulau.
  const full = [[0, 15], [0, 15], [0, 15], [0, 15]], white = () => [1, 1, 1, 1], R = 16, FAR = 144;
  for (let x = -FAR; x < FAR; x += R) for (let z = -FAR; z < FAR; z += R) {
    if (x >= 0 && x < X && z >= 0 && z < Z) continue;
    const flat = (y) => [[x, y, z + R, 0, 1], [x + R, y, z + R, 1, 1], [x + R, y, z, 1, 0], [x, y, z, 0, 0]];
    quad(solid, flat(3), TILE.sand, [0, 1, 0], 0, [[0, 9], [0, 9], [0, 9], [0, 9]], white);
    quad(glassy, flat(SEA + 0.89), TILE.water, [0, 1, 0], 10001, full, white);
  }
  // Awan kotak.
  const r = random(9);
  for (let i = 0; i < 26; i++) {
    const w = 10 + Math.floor(r() * 3) * 6, l = 8 + Math.floor(r() * 3) * 6, x = Math.floor(r() * 30 - 15) * 12, z = Math.floor(r() * 30 - 15) * 12;
    FACES.forEach((face, i) => quad(clouds, face.map((c) => [x + c[0] * w, 62 + c[1] * 4, z + c[2] * l, c[3], c[4]]), TILE.cloud, DIRS[i], 0, full, () => [1, 1, 1, 0.8]));
  }
  const sprite = (tile) => {
    const out = [], s = 22;
    quad(out, [[-s, -s, 0, 0, 1], [s, -s, 0, 1, 1], [s, s, 0, 1, 0], [-s, s, 0, 0, 0]], tile, [0, 0, 1], 0, full, white);
    return out;
  };
  const stars = [];
  for (let i = 0; i < 700; i++) {
    const a = r() * Math.PI * 2, h = r() * 2 - 1, k = Math.sqrt(1 - h * h), d = [k * Math.cos(a), h, k * Math.sin(a)], s = 0.16 + r() * 0.18;
    const side = [-Math.sin(a), 0, Math.cos(a)], up = [d[1] * side[2], d[2] * side[0] - d[0] * side[2], -d[1] * side[0]];
    const p = (m, n) => [0, 1, 2].map((j) => d[j] * 100 + side[j] * m * s + up[j] * n * s);
    quad(stars, [[...p(-1, -1), 0, 1], [...p(1, -1), 1, 1], [...p(1, 1), 1, 0], [...p(-1, 1), 0, 0]], TILE.cloud, [0, 0, 1], 0, full, white);
  }
  const mesh = Object.fromEntries(Object.entries({ solid, glassy, clouds, stars, sun: sprite(TILE.sun), moon: sprite(TILE.moon) }).map(([k, v]) => [k, new Float32Array(v)]));
  return { mesh, blocked: (x, y, z) => opaque(Math.floor(x), Math.floor(y), Math.floor(z)) };
}
