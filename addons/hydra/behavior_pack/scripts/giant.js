// Efek RAKSASA: meteor seukuran Hydra, ledakan bencana, hujan dari langit, awan badai.
// Partikelnya (gen_particles.py giant()) menerima ukuran lewat variable.*, jadi satu panggilan = satu efek besar.
// Hemat untuk script: meteor = 3-4 partikel per tick, hujan = 2 emitter yang jalan sendiri selama beberapa detik.
import { MolangVariableMap, system } from "@minecraft/server";
import { SCALE, VANILLA as V } from "./config.js";
import { scar } from "./scar.js";
import { FXQ, distance, isAlive, playLayered, rand, safe, shake, vanilla } from "./util.js";

const WHITE = { red: 1, green: 1, blue: 1, alpha: 1 };

/** Spawn partikel dengan warna + variabel angka (size, radius, speed, fall, rate, life). */
export function big(dim, id, loc, color, vars = {}) {
  try {
    const m = new MolangVariableMap();
    m.setColorRGBA("variable.color", color);
    for (const [k, v] of Object.entries(vars)) m.setFloat(`variable.${k}`, v);
    dim.spawnParticle(id, loc, m);
  } catch {
    // chunk belum ter-load: abaikan
  }
}

function later(t, fn) {
  system.runTimeout(() => safe("giant", fn), t);
}

/**
 * Proyektil raksasa (meteor/bola api/batu) dari `a` ke `b` dalam `ticks`, melengkung setinggi `arc`.
 * size = jari-jari inti dalam blok. look: "fire" | "rock" | "orb".
 */
export function giantProjectile(dim, a, b, ticks, arc, size, color, look, onImpact) {
  const core = look === "rock" ? "mineadd:hydra_boulder" : "mineadd:hydra_meteor";
  for (let i = 0; i <= ticks; i++) {
    later(i, () => {
      const t = i / ticks;
      const p = { x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t + Math.sin(t * Math.PI) * arc, z: a.z + (b.z - a.z) * t };
      big(dim, core, p, color, { size });
      if (look !== "rock") big(dim, "mineadd:hydra_meteor_glow", p, color, { size });
      big(dim, "mineadd:hydra_trail", p, color, { size: size * 0.9 });
      if (i % 2 === 0) big(dim, "mineadd:hydra_trail_smoke", p, color, { size: size * (look === "rock" ? 0.8 : 1) });
      if (i % 6 === 0) playLayered(dim, look === "rock" ? ["mob.warden.dig"] : ["mob.ghast.fireball", "mob.blaze.shoot"], p, 6, 0.4);
    });
  }
  later(ticks, onImpact);
}

/**
 * Ledakan bencana di titik p, radius R blok: bola api mengembang, jamur asap, 2 cincin rata, tiang cahaya,
 * ledakan vanilla di sekeliling, gempa kamera, bekas tanah. kind = jenis bekas (scar.js) atau undefined.
 */
/**
 * Kilat layar sesaat di momen benturan besar (gaya anime): layar memutih 0,1 dtk lalu memudar,
 * hanya untuk pemain dalam radius. Warna sedikit ditarik ke warna sihirnya.
 */
export function flash(dim, p, radius, color) {
  let players = [];
  try {
    players = dim.getPlayers({ location: p, maxDistance: radius });
  } catch {
    return;
  }
  const c = color ?? WHITE;
  const tint = { red: 0.75 + c.red * 0.25, green: 0.75 + c.green * 0.25, blue: 0.75 + c.blue * 0.25 };
  for (const pl of players) {
    try {
      pl.camera.fade({ fadeTime: { fadeInTime: 0.05, holdTime: 0.08, fadeOutTime: 0.45 }, fadeColor: tint });
    } catch {}
  }
}

export function cataclysm(dim, p, R, color, kind) {
  const g = { x: p.x, y: p.y + 0.3, z: p.z };
  big(dim, "mineadd:hydra_inferno", { x: p.x, y: p.y + R * 0.15, z: p.z }, color, { size: R });
  big(dim, "mineadd:hydra_column", { x: p.x, y: p.y + R * 0.8, z: p.z }, color, { size: R });
  big(dim, "mineadd:hydra_nova", g, color, { size: R * 1.1 });
  big(dim, "mineadd:hydra_meteor_glow", { x: p.x, y: p.y + 2, z: p.z }, color, { size: R * 0.5 });
  vanilla(dim, V.boom, { x: p.x, y: p.y + 1, z: p.z });
  vanilla(dim, V.sonic, { x: p.x, y: p.y + 1, z: p.z });
  playLayered(dim, ["random.explode", "mob.warden.sonic_boom", "mace.heavy_smash_ground", "ambient.weather.thunder"], p, 10, 0.45);
  shake(dim, p, R * 4, 1, 1.4);
  if (R >= 10) flash(dim, p, R * 3, color);
  if (kind) scar(dim, p, Math.min(R, 6 * SCALE) * 0.7, kind, 0.55);
  later(3, () => {
    big(dim, "mineadd:hydra_inferno_smoke", { x: p.x, y: p.y + R * 0.2, z: p.z }, color, { size: R });
    big(dim, "mineadd:hydra_nova", { x: p.x, y: p.y + 0.6, z: p.z }, WHITE, { size: R * 0.8 });
  });
  // ledakan susulan di tepi radius
  const n = FXQ.ultra ? 6 : 3;
  for (let k = 0; k < n; k++) {
    later(4 + k * 2, () => {
      const a = (k / n) * Math.PI * 2 + rand(-0.3, 0.3);
      const q = { x: p.x + Math.cos(a) * R * rand(0.5, 0.9), y: p.y + 1, z: p.z + Math.sin(a) * R * rand(0.5, 0.9) };
      vanilla(dim, V.boom, q);
      big(dim, "mineadd:hydra_trail", q, color, { size: R * 0.25 });
    });
  }
  later(8, () => playLayered(dim, ["mob.enderdragon.growl", "mob.wither.break_block"], p, 8, 0.4));
  // ledakan berantai yang membesar lalu reda, supaya ledakan raksasa terasa lama (bukan sekejap)
  later(6, () => big(dim, "mineadd:hydra_inferno", { x: p.x + rand(-0.2, 0.2) * R, y: p.y + R * 0.3, z: p.z + rand(-0.2, 0.2) * R }, color, { size: R * 0.8 }));
  if (FXQ.ultra) later(13, () => big(dim, "mineadd:hydra_inferno", { x: p.x, y: p.y + R * 0.45, z: p.z }, color, { size: R * 0.6 }));
  // sisa bara/energi di tanah selama ~2 detik
  for (let k = 0; k < (FXQ.ultra ? 8 : 4); k++) {
    later(10 + k * 5, () => {
      const a = Math.random() * Math.PI * 2, d = Math.sqrt(Math.random()) * R * 0.8;
      big(dim, "mineadd:hydra_trail", { x: p.x + Math.cos(a) * d, y: p.y + 0.8, z: p.z + Math.sin(a) * d }, color, { size: R * 0.18 });
    });
  }
}

/**
 * Hujan dari langit di atas `c`: radius R, selama `secs` detik. kind: "streak" (petir/air/racun), "shard" (es/kristal), "fire".
 * Awan badai gelap ikut muncul di atasnya. Mengembalikan tinggi awan (untuk efek tambahan).
 */
export function skyRain(dim, c, R, secs, color, kind = "streak", density = 1) {
  const H = Math.max(18, 4 * SCALE + R * 0.6);
  const top = { x: c.x, y: c.y + H, z: c.z };
  const id = kind === "shard" ? "mineadd:hydra_rain_shard" : kind === "fire" ? "mineadd:hydra_rain_fire" : "mineadd:hydra_rain";
  const rate = Math.min(260, R * R * 0.35 * density) * (FXQ.ultra ? 1 : 0.5);
  const size = kind === "streak" ? 2 + SCALE * 0.5 : 1 + SCALE * 0.45;
  big(dim, id, top, color, { radius: R, rate, life: secs, speed: kind === "fire" ? 26 : 38, fall: H, size });
  big(dim, "mineadd:hydra_cloud", { x: top.x, y: top.y + 3, z: top.z }, color, { radius: R * 1.1, rate: Math.max(40, rate), life: secs + 0.5, size: 1.5 + SCALE * 0.7 });
  playLayered(dim, kind === "fire" ? ["fire.ignite", "mob.blaze.breathe"] : ["ambient.weather.rain", "ambient.weather.thunder"], c, 8, 0.5);
  return H;
}

/** Musuh dalam radius r dari p. */
export function within(enemies, p, r) {
  return enemies.filter((e) => isAlive(e) && distance(e.location, p) <= r);
}

/**
 * Tahap "merapal" skill besar: lingkaran sihir raksasa di depan mulut, energi tersedot dari sekitar,
 * lingkaran besar di tanah bawah Hydra. `ticks` = lamanya (biasanya jeda charge + 20).
 * mouthAt() dipanggil ulang tiap kali supaya mengikuti gerak kepala.
 */
export function invoke(dim, mouthAt, ground, color, ticks) {
  const life = ticks / 20;
  const m0 = mouthAt();
  big(dim, "mineadd:hydra_sigil", m0, color, { size: 2 * SCALE, life });
  big(dim, "mineadd:hydra_sigil_ground", { x: ground.x, y: ground.y + 0.15, z: ground.z }, color, { size: 3.2 * SCALE, life: life + 0.4 });
  for (let i = 0; i < ticks; i += 3) {
    later(i, () => {
      const m = mouthAt();
      big(dim, "mineadd:hydra_gather", m, color, { size: 2.2 * SCALE });
      if (i % 9 === 0) big(dim, "mineadd:hydra_meteor_glow", m, color, { size: 0.35 * SCALE * (0.4 + i / ticks) });
    });
  }
  later(ticks - 1, () => {
    const m = mouthAt();
    big(dim, "mineadd:hydra_nova", ground, color, { size: 4 * SCALE });
    big(dim, "mineadd:hydra_meteor", m, color, { size: 0.5 * SCALE });
  });
}

/**
 * Dinding air raksasa (tsunami) dari `from` ke arah `dir` sejauh `len`, lebar `width`, tinggi `height`.
 * onFront(p) dipanggil tiap langkah dengan posisi depan gelombang (untuk damage).
 */
export function waterWall(dim, from, dir, len, width, height, color, steps, every, onFront) {
  const side = { x: -dir.z, y: 0, z: dir.x };
  const foam = { red: 0.92, green: 0.97, blue: 1, alpha: 1 };
  for (let k = 0; k <= steps; k++) {
    later(k * every, () => {
      const d = (k / steps) * len;
      const f = { x: from.x + dir.x * d, y: from.y, z: from.z + dir.z * d };
      const n = Math.max(3, Math.round(width / (0.9 * SCALE)));
      for (let w = 0; w <= n; w++) {
        const o = (w / n - 0.5) * width;
        const p = { x: f.x + side.x * o, y: f.y, z: f.z + side.z * o };
        big(dim, "mineadd:hydra_trail", { x: p.x, y: p.y + height * 0.25, z: p.z }, color, { size: height * 0.3 });
        if (w % 2 === k % 2) big(dim, "mineadd:hydra_trail", { x: p.x, y: p.y + height * 0.65, z: p.z }, color, { size: height * 0.24 });
        if (w % 2 === 0) big(dim, "mineadd:hydra_trail", { x: p.x - dir.x * 2, y: p.y + height * 0.95, z: p.z - dir.z * 2 }, foam, { size: height * 0.14 });
      }
      if (k % 3 === 0) playLayered(dim, ["random.splash", "item.trident.riptide_3"], f, 8, 0.4);
      onFront(f);
    });
  }
}

/** Semburan air/racun raksasa dari tanah setinggi H. */
export function geyserColumn(dim, p, H, color) {
  big(dim, "mineadd:hydra_column", { x: p.x, y: p.y + H * 0.5, z: p.z }, color, { size: H * 0.6 });
  big(dim, "mineadd:hydra_inferno", { x: p.x, y: p.y + H * 0.3, z: p.z }, color, { size: H * 0.35 });
  big(dim, "mineadd:hydra_nova", { x: p.x, y: p.y + 0.3, z: p.z }, color, { size: H * 0.5 });
  for (let k = 0; k < 4; k++) later(k * 3, () => big(dim, "mineadd:hydra_trail", { x: p.x, y: p.y + H * (0.3 + k * 0.2), z: p.z }, color, { size: H * 0.18 }));
  // air yang jatuh kembali
  later(8, () => big(dim, "mineadd:hydra_rain", { x: p.x, y: p.y + H, z: p.z }, color, { radius: H * 0.35, rate: 120, life: 1.2, speed: 30, fall: H, size: 2 + SCALE * 0.4 }));
}

/** Kabut beracun raksasa yang menggulung di permukaan tanah. */
export function toxicCloud(dim, c, R, color, secs) {
  const n = Math.round(secs * 20 / 12);
  for (let k = 0; k < n; k++) {
    later(k * 12, () => {
      const a = Math.random() * Math.PI * 2, d = Math.sqrt(Math.random()) * R * 0.7;
      big(dim, "mineadd:hydra_inferno_smoke", { x: c.x + Math.cos(a) * d, y: c.y + 1, z: c.z + Math.sin(a) * d }, color, { size: R * 0.45 });
    });
  }
  big(dim, "mineadd:hydra_cloud", { x: c.x, y: c.y + 2, z: c.z }, color, { radius: R, rate: 70, life: secs, size: 1.5 + SCALE * 0.7 });
}

/**
 * Petir tebal dari a ke b: jalur zig-zag dari ruas-ruas billboard tebal (inti putih + cahaya warna), dengan cabang.
 * Jauh lebih sedikit partikel daripada rangkaian titik, tapi terlihat seperti sambaran sungguhan.
 * w = tebal inti (blok); 0 = otomatis dari panjang.
 */
export function giantBolt(dim, a, b, color, w = 0, segs = 0, branches = 2, life = 0.28) {
  const dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
  const len = Math.hypot(dx, dy, dz);
  if (len < 0.5) return;
  const width = w || Math.min(4, 1 + len * 0.04);
  const n = segs || Math.max(4, Math.min(12, Math.round(len / 5)));
  const jit = len * 0.07;
  let prev = a;
  for (let i = 1; i <= n; i++) {
    const t = i / n;
    const p = i === n ? b : { x: a.x + dx * t + rand(-jit, jit), y: a.y + dy * t + rand(-jit, jit) * 0.4, z: a.z + dz * t + rand(-jit, jit) };
    segment(dim, prev, p, color, width, life);
    if (branches > 0 && i < n && Math.random() < branches / n) {
      const q = { x: p.x + rand(-1, 1) * len * 0.18, y: p.y - len * rand(0.05, 0.15), z: p.z + rand(-1, 1) * len * 0.18 };
      segment(dim, p, q, color, width * 0.45, life * 0.8);
    }
    prev = p;
  }
}

function segment(dim, p, q, color, w, life) {
  const d = { x: q.x - p.x, y: q.y - p.y, z: q.z - p.z };
  const len = Math.hypot(d.x, d.y, d.z) || 1;
  const mid = { x: (p.x + q.x) / 2, y: (p.y + q.y) / 2, z: (p.z + q.z) / 2 };
  const dir = { x: d.x / len, y: d.y / len, z: d.z / len };
  for (const id of ["mineadd:hydra_beam", "mineadd:hydra_beam_glow"]) {
    try {
      const m = new MolangVariableMap();
      m.setColorRGBA("variable.color", color);
      m.setVector3("variable.dir", dir);
      m.setFloat("variable.len", len);
      m.setFloat("variable.w", w);
      m.setFloat("variable.life", life);
      dim.spawnParticle(id, mid, m);
    } catch {
      // abaikan
    }
  }
}
