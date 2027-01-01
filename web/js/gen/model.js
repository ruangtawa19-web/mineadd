// Generator model kotak-kotak ala Minecraft, dirakit dari bagian (badan + kepala, leher, kaki, ...).
// Aturan dari Zero: HANYA kubus, tekstur piksel, tidak ada bentuk bulat/mulus.
// Output: .geo.json (1.12.0), .animation.json (idle/walk/attack), tekstur PNG (box UV).
import { ID_RE, clamp, isHex, json, num } from "../util.js";
import { encodePng } from "./png.js";

// Inflate meruncing untuk leher/ekor: kelipatan 0.04 + 0.01, jadi tidak pernah sama
// dengan siklus inflate zirah/duri (0.10 + 0.04k) -> tidak ada sisi sebidang yang berkedip.
const taperInf = (f) => +(0.01 + 0.04 * Math.round((0.7 * f) / 0.04)).toFixed(2);

export const PART_TYPES = {
  kepala: "Kepala",
  leher: "Leher",
  kaki: "Kaki",
  kaki_samping: "Kaki samping (laba-laba)",
  tangan: "Tangan",
  ekor: "Ekor",
  sayap: "Sayap",
  moncong: "Moncong + rahang (di tiap kepala)",
  tanduk: "Tanduk (di tiap kepala)",
  tentakel: "Tentakel",
  mantel: "Mantel (kerucut bertingkat ala cumi/kraken; tentakel jadi menyebar di tanah)",
  duri: "Duri punggung",
  mata: "Mata (di tiap kepala)",
  zirah: "Zirah / armor (pelat di kepala, leher, badan, kaki, ekor)",
  hiasan: "Hiasan bebas (kristal, duri, sirip, lempeng) di bagian mana saja",
};
// Hiasan: menempel di bagian tubuh yang dipilih ("on"), bentuknya "shape". Dipakai chat untuk permintaan bebas
// seperti "kristal es di ekor", "duri di kaki", "sirip di leher".
export const DECOR_ON = { ekor: "Ekor", leher: "Leher", punggung: "Punggung", kepala: "Kepala", kaki: "Kaki", tangan: "Tangan", sayap: "Sayap", tentakel: "Tentakel", mantel: "Mantel", badan: "Sisi badan" };
export const DECOR_SHAPES = { kristal: "Gugus kristal", duri: "Duri runcing", sirip: "Sirip tipis", lempeng: "Lempeng / sisik besar", tanduk: "Tanduk melengkung" };
export const PATTERNS = { polos: "Polos", sisik: "Sisik", bulu: "Bulu", batu: "Batu", kristal: "Kristal", garis: "Garis", kontur: "Kontur / lingkar (kulit monster laut)" };
// Pola menyala (emissive): di game piksel ini tetap terang di tempat gelap.
export const GLOW_PATTERNS = { none: "Tidak ada", urat: "Urat / rune bergelombang", retak: "Retakan (lava / energi)", garis: "Garis tajam (iblis / mesin)", titik: "Bintik bercahaya" };
export const DETAILS = { biasa: "Biasa", tinggi: "Tinggi", bos: "Bos (paling detail)" };
const COLORS = ["main", "second", "accent", "armor"];
export const COLOR_KEYS = COLORS;

const P = (type, count, w, h, d, seg = 1, color = "main") => ({ type, count, w, h, d, seg, color });

export const TEMPLATES = {
  humanoid: {
    label: "Humanoid",
    body: { w: 8, h: 12, d: 4, upright: true },
    parts: [P("kepala", 1, 8, 8, 8), P("tangan", 2, 4, 12, 4), P("kaki", 2, 4, 12, 4, 1, "second"), P("mata", 2, 2, 1, 1, 1, "accent")],
  },
  hewan: {
    label: "Hewan berkaki 4",
    pattern: "bulu",
    body: { w: 10, h: 8, d: 16, upright: false },
    parts: [P("kepala", 1, 8, 7, 8), P("kaki", 4, 3, 8, 3, 1, "second"), P("ekor", 1, 2, 2, 5, 3), P("mata", 2, 1, 1, 1, 1, "accent")],
  },
  naga: {
    // Proporsi mengikuti naga besar Minecraft (badan panjang, kepala besar bermoncong panjang,
    // sayap sangat lebar, kaki belakang lebih besar dari depan, ekor panjang) tapi dirakit sendiri.
    label: "Naga bersayap",
    pattern: "sisik",
    body: { w: 12, h: 12, d: 32, upright: false },
    parts: [
      P("leher", 1, 6, 6, 4, 8),
      P("kepala", 1, 10, 9, 10),
      P("moncong", 1, 8, 4, 10),
      P("kaki", 4, 5, 10, 5, 2, "second"),
      P("sayap", 2, 30, 1, 28, 2, "second"),
      P("ekor", 1, 6, 6, 5, 12),
      P("tanduk", 2, 2, 3, 2, 3, "accent"),
      P("mata", 1, 2, 2, 1, 1, "accent"),
      P("duri", 4, 2, 5, 8, 1, "accent"),
    ],
  },
  naga_zirah: {
    // Naga yang sama + pelat zirah logam (warna "Zirah"). Drop otomatisnya ikut: pecahan zirah, besi.
    label: "Naga berarmor",
    pattern: "sisik",
    body: { w: 12, h: 12, d: 32, upright: false },
    parts: [
      P("leher", 1, 6, 6, 4, 8),
      P("kepala", 1, 10, 9, 10),
      P("moncong", 1, 8, 4, 10),
      P("kaki", 4, 5, 10, 5, 2, "second"),
      P("sayap", 2, 30, 1, 28, 2, "second"),
      P("ekor", 1, 6, 6, 5, 12),
      P("tanduk", 2, 2, 3, 2, 3, "accent"),
      P("mata", 1, 2, 2, 1, 1, "accent"),
      P("duri", 4, 2, 5, 8, 1, "accent"),
      P("zirah", 1, 4, 1, 2, 1, "armor"),
    ],
  },
  hydra: {
    label: "Hydra (leher banyak)",
    body: { w: 20, h: 14, d: 28, upright: false },
    parts: [
      P("leher", 3, 6, 6, 6, 5),
      P("kepala", 3, 8, 7, 9),
      P("moncong", 1, 6, 4, 6),
      P("kaki", 4, 6, 10, 6, 1, "second"),
      P("ekor", 1, 6, 6, 8, 5),
      P("tanduk", 2, 2, 3, 2, 2, "accent"),
      P("mata", 1, 2, 2, 1, 1, "accent"),
      P("duri", 6, 2, 3, 2, 1, "accent"),
    ],
  },
  slime: {
    label: "Slime / gumpalan",
    body: { w: 16, h: 16, d: 16, upright: false },
    parts: [P("mata", 2, 2, 3, 1, 1, "accent")],
  },
  laba: {
    label: "Laba-laba",
    body: { w: 10, h: 6, d: 14, upright: false },
    parts: [P("kepala", 1, 7, 5, 6), P("kaki_samping", 8, 2, 3, 6, 2, "second"), P("mata", 4, 1, 1, 1, 1, "accent")],
  },
  terbang: {
    label: "Makhluk terbang",
    body: { w: 6, h: 6, d: 10, upright: false },
    parts: [P("kepala", 1, 5, 5, 5), P("sayap", 2, 6, 1, 8, 2, "second"), P("kaki", 2, 1, 4, 1, 1, "accent"), P("ekor", 1, 4, 1, 5, 1, "second"), P("mata", 2, 1, 1, 1, 1, "accent")],
  },
  golem: {
    label: "Golem",
    body: { w: 14, h: 14, d: 8, upright: true },
    parts: [P("kepala", 1, 8, 8, 8), P("tangan", 2, 5, 9, 5, 2), P("kaki", 2, 5, 10, 5, 1, "second"), P("mata", 2, 2, 1, 1, 1, "accent"), P("duri", 3, 2, 3, 2, 1, "accent")],
  },
  tentakel: {
    label: "Makhluk tentakel",
    body: { w: 12, h: 12, d: 12, upright: false },
    parts: [P("tentakel", 6, 3, 4, 3, 4, "second"), P("mata", 1, 4, 3, 1, 1, "accent")],
  },  kraken: {
    // Mengacu referensi kraken kiriman Zero (ref-frames/zero-2026-12-11/kraken.jpg): kepala rendah,
    // mantel kerucut bertingkat yang naik miring ke belakang, 8 tentakel meruncing menyebar di tanah,
    // kulit "kontur" (lingkar seperti serat kayu) + urat menyala (atur di Pola menyala).
    label: "Kraken / cumi raksasa",
    pattern: "kontur",
    body: { w: 14, h: 9, d: 14, upright: false },
    parts: [P("mantel", 1, 13, 9, 13, 4), P("tentakel", 8, 4, 6, 4, 5), P("mata", 2, 2, 2, 1, 1, "accent")],
  },
};

export const MODEL_DEFAULTS = {
  id: "",
  name: "",
  template: "hewan",
  detail: "biasa",
  pattern: "polos",
  main: "#5a7d3a",
  second: "#3e5a28",
  accent: "#e8d36a",
  armor: "#a9b0b8",
  eye: "#ff3b3b",
  glow: "#c77dff",
  glowPattern: "none",
  breath: "none",
  seed: 1,
  body: structuredClone(TEMPLATES.hewan.body),
  parts: structuredClone(TEMPLATES.hewan.parts),
};

export function applyTemplate(m, key) {
  const t = TEMPLATES[key];
  if (!t) return m;
  m.template = key;
  m.body = structuredClone(t.body);
  m.parts = structuredClone(t.parts);
  // pola kulit bawaan template (naga = sisik), hanya kalau pengguna belum memilih pola sendiri
  if (t.pattern && (!m.pattern || m.pattern === "polos")) m.pattern = t.pattern;
  return m;
}

// ---------------- perakitan kubus ----------------

const r = (v) => Math.round(v);
const sz = (v, min = 1) => Math.max(min, Math.round(num(v, 1)));

/**
 * Rakit model: daftar bone dengan kubus. Semua kubus sejajar sumbu (tanpa rotasi): gaya Minecraft.
 * Koordinat dalam piksel model (16 = 1 blok). Depan = -Z.
 */
export function assemble(spec) {
  const detail = spec.detail ?? "biasa";
  const hi = detail !== "biasa";
  const boss = detail === "bos";
  const body = { w: sz(spec.body?.w, 2), h: sz(spec.body?.h, 2), d: sz(spec.body?.d, 2), upright: Boolean(spec.body?.upright) };
  const parts = (spec.parts ?? []).filter((p) => p && PART_TYPES[p.type]).map((p) => ({
    ...p,
    count: clamp(Math.round(num(p.count, 1)), 0, 16),
    seg: clamp(Math.round(num(p.seg, 1)), 1, 12),
    w: sz(p.w),
    h: sz(p.h),
    d: sz(p.d),
    // hiasan boleh warna sendiri (#rrggbb), mis. kristal es biru muda di naga merah
    color: COLORS.includes(p.color) || (p.type === "hiasan" && isHex(p.color)) ? p.color : "main",
  }));
  const get = (t) => parts.find((p) => p.type === t && p.count > 0);
  const bones = [];
  const bone = (name, parent, pivot, rot) => {
    const b = { name, parent, pivot: pivot.map(r), cubes: [] };
    if (rot) b.rot = rot;
    bones.push(b);
    return b;
  };
  const cube = (b, x, y, z, w, h, d, color, role = "", extra) => {
    const c = { origin: [r(x), r(y), r(z)], size: [sz(w), sz(h), sz(d)], color, role };
    b.cubes.push(Object.assign(c, extra));
    return c;
  };
  // bidang setipis kertas (tebal 0), dipakai selaput sayap: piksel di luar mask jadi transparan
  const plane = (b, x, y, z, w, d, color, role, mask) => {
    b.cubes.push({ origin: [r(x), r(y), r(z)], size: [sz(w), 0, sz(d)], color, role, mask });
  };

  // tinggi kaki menentukan posisi badan
  const legs = get("kaki");
  const side = get("kaki_samping");
  const tent = get("tentakel");
  let lift = 0;
  if (legs) lift = legs.h * legs.seg;
  else if (side) lift = Math.max(2, side.h * 2);
  else if (tent && get("mantel")) lift = tent.w; // kraken: tentakel menyebar di tanah
  else if (tent) lift = tent.h * tent.seg;
  const { w, h, d, upright } = body;
  const bx = -w / 2;
  const bz = -d / 2;
  const top = lift + h;

  bones.push({ name: "root", pivot: [0, 0, 0], cubes: [] });
  const B = bone("body", "root", [0, lift + h / 2, 0]);
  cube(B, bx, lift, bz, w, h, d, "main", "body");
  if (hi) {
    // pelat perut warna kedua
    if (!upright) cube(B, bx + 1, lift - 1, bz + 2, w - 2, 1, Math.max(1, d - 4), "second", "belly");
    else cube(B, bx + 1, lift + 1, bz - 1, w - 2, Math.max(1, h - 2), 1, "second", "belly");
  }
  if (boss) {
    // pelat zirah di sisi badan
    const ph = Math.max(2, Math.floor(h / 2));
    for (const s of [-1, 1]) cube(B, s < 0 ? bx - 1 : bx + w, lift + h - ph - 1, bz + 2, 1, ph, Math.max(2, d - 4), "accent", "armor");
  }

  // ---------- kaki ----------
  if (legs) {
    const n = legs.count;
    const rows = Math.ceil(n / 2);
    for (let i = 0; i < n; i++) {
      const row = Math.floor(i / 2);
      const sideSign = i % 2 === 0 ? -1 : 1;
      const lone = n % 2 === 1 && i === n - 1;
      const x = lone ? 0 : sideSign * (upright ? Math.max(legs.w / 2, w / 4) : w / 2 - legs.w / 2);
      const z = rows === 1 ? 0 : bz + legs.d / 2 + ((d - legs.d) * row) / (rows - 1);
      let parent = "body";
      for (let s = 0; s < legs.seg; s++) {
        const yTop = lift - s * legs.h;
        // paha lebih tebal dari betis (kaki berotot); kaki belakang hewan/naga lebih besar dari depan
        const rear = !upright && rows >= 2 && row === rows - 1 && legs.seg > 1;
        const thick = (legs.seg > 1 && s === 0 ? 2 : 0) + (rear ? Math.round(legs.w * 0.5) : 0);
        const b = bone(`leg${i}_${s}`, parent, [x, yTop, z]);
        cube(b, x - legs.w / 2 - thick / 2, yTop - legs.h, z - legs.d / 2 - thick / 2, legs.w + thick, legs.h, legs.d + thick, legs.color, "leg");
        if (s === legs.seg - 1 && (hi || legs.seg > 1)) {
          // telapak + cakar di depan
          // telapak mulai tepat di depan kaki (ikut tebal paha) supaya alasnya tidak sebidang dengan alas kaki
          const fz = z - legs.d / 2 - Math.ceil(thick / 2);
          cube(b, x - legs.w / 2, 0, fz - 2, legs.w, 2, 2, legs.color, "foot");
          for (let t = 0; t < Math.max(2, Math.floor(legs.w / 2)); t++) cube(b, x - legs.w / 2 + t * 2, 0, fz - 3, 1, 1, 1, "tooth", "claw");
        }
        parent = b.name;
      }
    }
  }

  // ---------- kaki samping (laba-laba) ----------
  // Tiap kaki: naik keluar dulu (paha), lalu turun ke tanah (betis). Semua kotak tegak lurus.
  if (side) {
    const n = side.count;
    const rows = Math.ceil(n / 2);
    const t = side.w; // tebal kaki
    for (let i = 0; i < n; i++) {
      const row = Math.floor(i / 2);
      const sgn = i % 2 === 0 ? -1 : 1;
      const z = rows === 1 ? 0 : bz + t / 2 + ((d - t) * row) / (rows - 1);
      const reach = side.d * Math.max(1, Math.floor(side.seg / 2)); // panjang paha keluar
      const hipY = lift + h / 2;
      const kneeY = hipY + side.h * 2;
      const x0 = sgn * (w / 2);
      // paha: mendatar keluar dari sisi badan
      const thigh = bone(`side${i}_0`, "body", [x0, hipY, z]);
      cube(thigh, sgn < 0 ? x0 - reach : x0, hipY, z - t / 2, reach, t, t, side.color, "leg");
      // lutut: naik
      const kx = x0 + sgn * reach;
      const knee = bone(`side${i}_1`, thigh.name, [kx, hipY, z]);
      cube(knee, sgn < 0 ? kx - t : kx, hipY, z - t / 2, t, kneeY - hipY, t, side.color, "leg");
      // betis: keluar sedikit (kaki depan condong ke depan, belakang ke belakang) lalu turun sampai tanah
      const fx = kx + sgn * t;
      const fz = z + (row - (rows - 1) / 2) * t * 1.5;
      // betis miring keluar (seperti laba-laba vanilla), bukan tiang tegak; panjang dikompensasi supaya tetap menyentuh tanah
      const SL = 22;
      const shinL = Math.round((kneeY + t) / Math.cos((SL * Math.PI) / 180));
      const shin = bone(`side${i}_2`, knee.name, [fx, kneeY, fz], [0, 0, -sgn * SL]);
      cube(shin, sgn < 0 ? fx - t : fx, kneeY + t - shinL, fz - t / 2, t, shinL, t, side.color, "leg");
      if (boss) cube(shin, sgn < 0 ? fx - t - 1 : fx, kneeY + t - shinL, fz - t / 2 - 1, t + 1, 1, t + 1, "accent", "claw", { inflate: 0.05 });
    }
  }

  // ---------- tentakel ----------
  const mantle = get("mantel");
  if (mantle) {
    // kerucut bertingkat: tiap ruas lebih kecil, sendi miring ke belakang (+Z) sehingga ujungnya condong seperti
    // mantel cumi yang terangkat. Rotasi rantai dijumlah: total miring ~55°.
    let parent = "body";
    let y = lift + h;
    let z = 0;
    const tilt = 55 / mantle.seg;
    for (let s = 0; s < mantle.seg; s++) {
      const k = Math.pow(0.74, s);
      const mw = Math.max(2, mantle.w * k);
      const md = Math.max(2, mantle.d * k);
      const mh = Math.max(2, mantle.h * (s === mantle.seg - 1 ? 1.2 : 1) * Math.pow(0.9, s));
      const b = bone(`mantle${s}`, parent, [0, y, z], [tilt, 0, 0]);
      cube(b, -mw / 2, y, z - md / 2, mw, mh, md, mantle.color, "mantle", s ? { inflate: 0.05 } : undefined);
      parent = b.name;
      y += mh;
      z += 0;
    }
  }
  if (tent && mantle) {
    // tentakel menyebar seperti bintang di depan & samping badan, menempel tanah, ujung melengkung naik
    const n = tent.count;
    for (let i = 0; i < n; i++) {
      const yaw = -110 + (220 * (i + 0.5)) / n; // derajat, 0 = lurus ke depan (-Z)
      const ar = (yaw * Math.PI) / 180;
      const rx = Math.sin(ar) * (w / 2 - tent.w);
      const rz = -Math.cos(ar) * (d / 2 - tent.w);
      let parent = "body";
      let z = rz;
      for (let s = 0; s < tent.seg; s++) {
        const k = Math.max(0.34, 1 - s * 0.16);
        const tw = Math.max(1, Math.round(tent.w * k));
        const L = Math.max(2, Math.round(tent.h * (1 - s * 0.08)));
        const y = lift - tent.w / 2;
        // ruas pertama berputar (yaw) mengikuti arah sebar, ruas ujung melengkung naik
        const rot = s === 0 ? [6, -yaw, 0] : [s >= tent.seg - 2 ? -14 : -3, 0, 0];
        const b = bone(`tent${i}_${s}`, parent, [rx, y, z], rot);
        cube(b, rx - tw / 2, y - tw / 2, z - L, tw, tw, L, tent.color, "tentacle", { inflate: +(0.01 + 0.04 * ((s + i) % 3)).toFixed(2) });
        parent = b.name;
        z -= L;
      }
    }
  } else if (tent) {
    const n = tent.count;
    for (let i = 0; i < n; i++) {
      const a = (i / n) * Math.PI * 2;
      const x = Math.cos(a) * (w / 2 - tent.w / 2) * 0.8;
      const z = Math.sin(a) * (d / 2 - tent.d / 2) * 0.8;
      let parent = "body";
      for (let s = 0; s < tent.seg; s++) {
        const k = Math.max(0.5, 1 - s * 0.12);
        const tw = Math.max(1, tent.w * k);
        const yTop = lift - s * tent.h;
        const b = bone(`tent${i}_${s}`, parent, [x, yTop, z]);
        cube(b, x - tw / 2, yTop - tent.h, z - tw / 2, tw, tent.h, tw, tent.color, "tentacle");
        parent = b.name;
      }
    }
  }

  // ---------- tangan ----------
  const arms = get("tangan");
  if (arms) {
    for (let i = 0; i < arms.count; i++) {
      const sgn = i % 2 === 0 ? -1 : 1;
      const pair = Math.floor(i / 2);
      const x = sgn * (w / 2 + arms.w / 2);
      const yStart = upright ? top - pair * (arms.h * 0.6) : lift + h * 0.6;
      const z = upright ? 0 : bz + arms.d / 2 + pair * arms.d;
      let parent = "body";
      for (let s = 0; s < arms.seg; s++) {
        const yTop = yStart - s * arms.h;
        const b = bone(`arm${i}_${s}`, parent, [x, yTop, z]);
        cube(b, x - arms.w / 2, Math.max(0, yTop - arms.h), z - arms.d / 2, arms.w, arms.h, arms.d, arms.color, "arm");
        if (boss && s === arms.seg - 1) cube(b, x - arms.w / 2 - 1, Math.max(0, yTop - arms.h), z - arms.d / 2 - 1, arms.w + 2, 2, 1, "accent", "claw");
        parent = b.name;
      }
    }
  }

  // ---------- leher + kepala ----------
  const necks = get("leher");
  const headP = get("kepala");
  const snout = get("moncong");
  const heads = []; // {bone, x, y, z, w, h, d, snout}
  const neckCount = necks ? necks.count : 0;
  const headCount = necks ? neckCount : headP ? headP.count : 0;
  const hw = headP ? headP.w : 6;
  const hh = headP ? headP.h : 6;
  const hd = headP ? headP.d : 6;
  for (let i = 0; i < headCount; i++) {
    let parent = "body";
    // titik pangkal
    const spreadN = Math.max(1, headCount);
    const off = spreadN === 1 ? 0 : -w / 2 + (w * (i + 0.5)) / spreadN;
    let x = off;
    let y = upright ? top : lift + h * 0.7;
    let z = upright ? 0 : bz;
    if (necks) {
      y = lift + h - necks.h;
      z = bz + necks.d / 2;
      const lean = spreadN === 1 ? 0 : (i - (spreadN - 1) / 2) / ((spreadN - 1) / 2 || 1);
      for (let s = 0; s < necks.seg; s++) {
        // leher melengkung seperti huruf S: awalnya maju, lalu naik, ujungnya maju lagi ke kepala
        const t = necks.seg === 1 ? 0.5 : s / (necks.seg - 1);
        const rise = spreadN === 1 ? 0.35 + Math.sin(t * Math.PI) * 0.45 : 0.85;
        const fwd = spreadN === 1 ? 0.8 - Math.sin(t * Math.PI) * 0.35 : 0.35;
        const k = 1 - s * (spreadN === 1 ? 0.06 : boss ? 0.04 : 0);
        const nw = Math.max(2, necks.w * k);
        const nh = Math.max(2, necks.h * k);
        const b = bone(`neck${i}_${s}`, parent, [x, y + nh / 2, z]);
        // inflate menurun dari pangkal ke kepala (teknik Dragon Mounts 2): leher meruncing halus tanpa tangga kasar
        const nInf = taperInf(1 - t);
        cube(b, x - nw / 2, y, z - necks.d / 2, nw, nh, necks.d, necks.color, "neck", nInf ? { inflate: nInf } : undefined);
        if (hi) cube(b, x - nw / 2 + 1, y - 1, z - necks.d / 2, Math.max(1, nw - 2), 1, necks.d, "second", "belly");
        if (spec.spineStyle === "surai") {
          // surai menjuntai di atas & sisi leher (1 px di luar leher supaya tidak sebidang)
          cube(b, x - nw / 2 - 1, y + nh - Math.min(3, nh - 1), z - necks.d / 2 + 1, nw + 2, Math.min(3, nh - 1) + 1, Math.max(1, necks.d - 2), "accent", "mane");
        } else if (boss || get("duri")) cube(b, x - 0.5, y + nh, z - 1, 1, s % 2 === 0 ? 2 : 1, 2, "accent", "spike");
        parent = b.name;
        y += necks.h * rise;
        z -= necks.d * fwd;
        x += lean * necks.w * 0.45;
      }
    }
    const hy = upright && !necks ? top : y;
    const hz = upright && !necks ? -hd / 2 : z - hd / 2;
    const hb = bone(`head${i}`, parent, [x, hy + hh / 2, hz + hd]);
    cube(hb, x - hw / 2, hy, hz, hw, hh, hd, headP ? headP.color : "main", "head");
    // titik mulut untuk semburan (partikel menempel di sini & ikut gerak kepala)
    hb.locators = { [`mouth${i}`]: [r(x), r(hy + Math.max(1, Math.floor(hh / 3))), r(hz - (snout ? snout.d : 0) - 1)] };
    if (snout) {
      // moncong panjang di depan kepala + rahang bawah + gigi + lubang hidung
      const sw = Math.min(snout.w, hw), sh = Math.min(snout.h, hh), sd = snout.d;
      const jh = Math.max(1, Math.floor(hh / 3));
      const sy = hy + jh;
      cube(hb, x - sw / 2, sy, hz - sd, sw, sh, sd, headP ? headP.color : "main", "snout");
      // rahang bawah = bone sendiri supaya bisa membuka saat menyerang
      const jb = bone(`jaw${i}`, hb.name, [x, sy, hz + hd * 0.6]);
      cube(jb, x - sw / 2 + 0.5, hy, hz - sd + 1, sw - 1, jh, sd + hd * 0.6 - 1, "second", "jaw");
      const big = sw >= 4 && sh >= 2 && sd >= 3; // paruh/moncong kecil: tanpa gigi & lubang hidung
      for (let t = 0; big && t < Math.max(1, Math.floor((sd - 1) / 2)); t++) { // gigi tetap di dalam panjang moncong
        cube(hb, x - sw / 2, sy - 1, hz - sd + 1 + t * 2, 1, 1, 1, "tooth", "tooth");
        cube(hb, x + sw / 2 - 1, sy - 1, hz - sd + 1 + t * 2, 1, 1, 1, "tooth", "tooth");
        cube(jb, x - sw / 2 + 1, sy, hz - sd + 2 + t * 2, 1, 1, 1, "tooth", "tooth");
        cube(jb, x + sw / 2 - 2, sy, hz - sd + 2 + t * 2, 1, 1, 1, "tooth", "tooth");
      }
      if (big) cube(hb, x - sw / 2 + 1, sy + sh, hz - sd, 1, 1, 1, "second", "nostril");
      if (big) cube(hb, x + sw / 2 - 2, sy + sh, hz - sd, 1, 1, 1, "second", "nostril");
      if (hi && big) cube(hb, x - sw / 2, sy + sh, hz - sd + 2, sw, 1, Math.max(1, sd - 3), "main", "ridge");
    } else if (hi) {
      // rahang + gigi
      const jh = Math.max(1, Math.floor(hh / 3));
      cube(hb, x - hw / 2 + 1, hy - jh, hz - 1, Math.max(1, hw - 2), jh, Math.max(2, hd - 2), "second", "jaw");
      // gigi menonjol 1 px di depan rahang (sisi depan tidak sebidang dengan rahang)
      for (let t = 0; t < Math.max(1, Math.floor((hw - 2) / 2)); t++) cube(hb, x - hw / 2 + 1 + t * 2, hy - 1, hz - 2, 1, 1, 1, "tooth", "tooth");
    }
    if (boss || snout) cube(hb, x - hw / 2 - 1, hy + hh - 2, hz - 1, hw + 2, 1, 3, "accent", "brow", { inflate: 0.05 }); // lebih lebar 1px tiap sisi: tidak sebidang dengan sisi kepala
    heads.push({ bone: hb, x, y: hy, z: hz, w: hw, h: hh, d: hd, snout: Boolean(snout) });
  }

  // kalau tidak ada kepala, mata/tanduk menempel di badan bagian depan
  const anchors = heads.length ? heads : [{ bone: B, x: 0, y: lift, z: upright ? bz : bz, w, h, d, body: true }];

  // ---------- mata ----------
  const eyes = get("mata");
  if (eyes) {
    anchors.forEach((a, hi2) => {
      if (a.snout || (a.body && mantle)) {
        // kepala naga / kraken: mata di sisi kiri-kanan, dekat depan atas
        for (const sg of [-1, 1]) {
          const left = r(a.x - a.w / 2);
          const out = a.body && boss ? 1 : 0; // badan bos punya pelat samping 1 px: mata di luarnya
          const ex = sg < 0 ? left - eyes.d - out : left + sz(a.w) + out;
          cube(a.bone, ex, a.y + a.h - 2 - eyes.h, a.z + 1, eyes.d, eyes.h, eyes.w, "eye", `eye${hi2}`);
        }
        return;
      }
      for (let e = 0; e < eyes.count; e++) {
        const n = eyes.count;
        const ex = a.x - a.w / 2 + ((a.w * (e + 0.5)) / n) - eyes.w / 2;
        const ey = a.body ? a.y + a.h * 0.6 : a.y + a.h * 0.55;
        cube(a.bone, ex, ey, a.z - eyes.d, eyes.w, eyes.h, eyes.d, "eye", `eye${hi2}`);
      }
    });
  }

  // ---------- tanduk ----------
  const horns = spec.hornStyle === "tidak" ? null : get("tanduk");
  const hornStyle = spec.hornStyle && spec.hornStyle !== "belakang" ? spec.hornStyle : null;
  // satu ruas tanduk = balok sepanjang L ke arah sumbu yang paling dominan (tetap kotak, tanpa rotasi)
  const hornSeg = (b, x, y, z, dx, dy, dz, tw, L, color) => {
    const ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
    if (ay >= ax && ay >= az) cube(b, x - tw / 2, dy >= 0 ? y : y - L, z - tw / 2, tw, L, tw, color, "horn");
    else if (az >= ax) cube(b, x - tw / 2, y - tw / 2, dz >= 0 ? z : z - L, tw, tw, L, color, "horn");
    else cube(b, dx >= 0 ? x : x - L, y - tw / 2, z - tw / 2, L, tw, tw, color, "horn");
  };
  if (horns && hornStyle === "mahkota") {
    // mahkota duri: deret duri pendek di tepi belakang kepala, mengipas ke belakang-atas
    anchors.forEach((a, k) => {
      const n = boss ? 7 : 5;
      for (let i = 0; i < n; i++) {
        const t = n === 1 ? 0.5 : i / (n - 1);
        const x = a.x - a.w / 2 + 1 + (a.w - 2) * t;
        const mid = 1 - Math.abs(t - 0.5) * 2; // duri tengah paling panjang
        const L = Math.max(2, Math.round(horns.h * (0.8 + mid * 0.9)));
        const y = a.y + a.h - 1 - (1 - mid) * 2;
        const z = a.z + a.d - 1;
        const b = bone(`horn${k}_${i}_0`, a.bone.name, [x, y, z]);
        if (a.snout) {
          // naga: mengipas ke belakang
          cube(b, x - 0.5, y, z, 1, Math.max(1, Math.round(L * 0.4)), L, horns.color, "horn");
          cube(b, x - 0.5, y + 1, z + L, 1, 1, Math.max(1, Math.round(L * 0.5)), horns.color, "horn");
        } else {
          // kepala tegak/biasa: mahkota duri berdiri di tepi atas kepala
          const cz = a.z + Math.floor(a.d / 2) - 0.5;
          cube(b, x - 0.5, a.y + a.h, cz, 1, Math.max(1, Math.round(L * 0.6)), 1, horns.color, "horn");
          cube(b, x - 0.5, a.y + a.h + Math.max(1, Math.round(L * 0.6)), cz, 1, Math.max(1, Math.round(L * 0.4)), 1, horns.color, "horn");
        }
      }
    });
  } else if (horns) {
    anchors.forEach((a, k) => {
      for (let i = 0; i < horns.count; i++) {
        const n = horns.count;
        let x = n === 1 ? a.x : a.x - a.w / 2 + horns.w / 2 + ((a.w - horns.w) * i) / (n - 1);
        let y = a.y + a.h;
        let z = a.snout ? a.z + a.d - horns.d : a.z + a.d / 2;
        const sgn = x < a.x ? -1 : x > a.x ? 1 : n === 1 ? 0 : 1;
        let parent = a.bone.name;
        if (hornStyle) {
          const L = horns.h;
          const segs = hornStyle === "domba" ? Math.max(5, horns.seg + 2) : horns.seg + (boss ? 2 : 1);
          for (let s = 0; s < segs; s++) {
            const tw = Math.max(1, Math.round(horns.w * Math.max(0.45, 1 - s * (hornStyle === "domba" ? 0.12 : 0.22))));
            let dx = 0, dy = 0, dz = 0;
            if (hornStyle === "domba") {
              // spiral: naik-belakang, turun, maju ke depan pipi, lalu naik lagi; sambil melebar keluar
              const th = (-35 + (s * 300) / (segs - 1)) * (Math.PI / 180);
              dz = Math.cos(th) * L * 0.8;
              dy = -Math.sin(th) * L * 0.8;
              dx = sgn * 0.6;
            } else if (hornStyle === "banteng") {
              if (s === 0) dx = sgn * L * 0.9, dy = 0.3;
              else dy = L * 0.7, dz = -L * 0.35, dx = sgn * 0.4;
            } else if (hornStyle === "rusa") {
              dy = L * 0.8; dz = L * 0.35; dx = sgn * 0.6;
            } else if (hornStyle === "cula") {
              // cula badak/unicorn: tegak sedikit condong ke depan
              dy = L * 0.85; dz = -L * 0.25;
            } else if (hornStyle === "iblis") {
              if (s === 0) dx = sgn * L * 0.6, dy = L * 0.5;
              else dy = L * 0.8, dz = L * 0.2, dx = sgn * 0.3;
            } else {
              // lurus (kambing/antelop): rebah ke belakang, sedikit naik
              dz = L * 0.85; dy = L * 0.25; dx = sgn * 0.3;
            }
            const b = bone(`horn${k}_${i}_${s}`, parent, [x, y, z]);
            hornSeg(b, x, y, z, dx, dy, dz, tw, L, horns.color);
            if (hornStyle === "rusa" && s >= 1) {
              // cabang: bergantian ke depan dan ke luar
              // cabang dimulai tepat di permukaan batang (bersentuhan, tidak menumpuk -> tidak berkedip)
              const tl = Math.max(2, Math.round(L * 0.6));
              const hx0 = r(x - tw / 2), hz0 = r(z - tw / 2);
              if (s % 2) cube(b, hx0, y + L * 0.4, hz0 - tl, 1, 1, tl, horns.color, "horn");
              else cube(b, sgn < 0 ? hx0 - tl : hx0 + tw, y + L * 0.4, hz0, tl, 1, 1, horns.color, "horn");
            }
            parent = b.name;
            x += dx; y += dy; z += dz;
          }
          continue;
        }
        const segs = horns.seg + (boss ? 1 : 0);
        for (let s = 0; s < segs; s++) {
          const k2 = Math.max(0.4, 1 - s * 0.25);
          const tw = Math.max(1, horns.w * k2);
          const b = bone(`horn${k}_${i}_${s}`, parent, [x, y, z]);
          cube(b, x - tw / 2, y, z - tw / 2, tw, horns.h, tw, horns.color, "horn");
          parent = b.name;
          if (a.snout) {
            // tanduk naga melengkung ke belakang
            y += horns.h * 0.6;
            z += horns.h * 0.9;
            x += sgn * 0.5;
          } else {
            y += horns.h;
            x += sgn * 1;
            z += 1;
          }
        }
      }
    });
  }

  // ---------- telinga ----------
  // di sudut atas kepala, mulai tepat di atas permukaan kepala (tidak sebidang dengan sisi kepala)
  if (spec.ears) {
    anchors.forEach((a) => {
      if (a.body) return;
      const [ew0, eh, ed] = spec.ears === "panjang" ? [2, Math.max(4, Math.round(a.h * 0.8)), 1] : spec.ears === "lebar" ? [3, 2, 2] : [2, Math.max(2, Math.round(a.h * 0.4)), 1];
      const ew = Math.min(ew0, Math.floor(a.w / 2) - 1); // dua telinga tidak boleh bertumpuk di kepala kecil
      if (ew < 1) return;
      for (const sg of [-1, 1]) {
        const ex = sg < 0 ? r(a.x - a.w / 2) : r(a.x - a.w / 2) + sz(a.w) - ew;
        const ez = a.z + Math.round(a.d * 0.55);
        cube(a.bone, ex, a.y + a.h, ez, ew, eh, ed, "main", "ear");
        if (spec.ears === "runcing") cube(a.bone, sg < 0 ? ex : ex + ew - 1, a.y + a.h + eh, ez, 1, 1, ed, "main", "ear");
        if (spec.ears !== "lebar" && ew > 1) cube(a.bone, sg < 0 ? ex + 1 : ex, a.y + a.h, ez - 1, 1, Math.max(1, eh - 1), 1, "second", "ear");
      }
    });
  }

  // ---------- ekor ----------
  const tail = get("ekor");
  if (tail) {
    for (let i = 0; i < tail.count; i++) {
      let x = tail.count === 1 ? 0 : -w / 2 + (w * (i + 0.5)) / tail.count;
      let y = lift + h / 2;
      let z = -bz;
      let parent = "body";
      for (let s = 0; s < tail.seg; s++) {
        const k = Math.max(0.3, 1 - s * (tail.seg >= 6 ? 0.1 : 0.15));
        const tw = Math.max(1, tail.w * k);
        const th = Math.max(1, tail.h * k);
        const b = bone(`tail${i}_${s}`, parent, [x, y, z]);
        const tInf = taperInf(1 - s / Math.max(1, tail.seg - 1)); // ekor meruncing halus ke ujung
        cube(b, x - tw / 2, y - th / 2, z, tw, th, tail.d, tail.color, "tail", tInf ? { inflate: tInf } : undefined);
        const tip = spec.tailTip || (hi && tail.seg >= 6 ? "sekop" : null);
        const tipHere = tip && tip !== "runcing" && tail.seg >= 4 && s === tail.seg - 1;
        if ((boss && !tipHere) || (get("duri") && s < tail.seg - 1)) cube(b, x - 0.5, y + th / 2, z + 1, 1, s % 2 === 0 ? 2 : 1, 2, "accent", "spike");
        if (tipHere) {
          const e = z + tail.d; // ujung ruas terakhir
          if (tip === "sekop") {
            cube(b, x - 3, y - 0.5, z + 1, 6, 1, tail.d, "accent", "fin");
            cube(b, x - 2, y - 0.5, e + 1, 4, 1, 2, "accent", "fin");
          } else if (tip === "gada") {
            // gada tulang berduri (ankylosaurus)
            cube(b, x - 3, y - 2.5, e - 2, 6, 5, 5, "accent", "club", { inflate: 0.05 });
            for (const [sx, sy] of [[-1, 0], [1, 0], [0, 1], [0, -1]]) {
              const px = sx < 0 ? x - 5 : sx > 0 ? x + 3 : x - 0.5;
              const py = sy > 0 ? y + 2.5 : sy < 0 ? y - 4.5 : y - 0.5;
              cube(b, px, py, e, sx ? 2 : 1, sy ? 2 : 1, 1, "accent", "spike");
            }
            cube(b, x - 0.5, y - 0.5, e + 3, 1, 1, 2, "accent", "spike");
          } else if (tip === "bilah") {
            // bilah tegak seperti kapak, atas lebih panjang
            cube(b, x - 0.5, y - 3, z + 1, 1, 8, tail.d + 1, "accent", "fin");
            cube(b, x - 0.5, y + 1, e + 2, 1, 4, 2, "accent", "fin");
          } else if (tip === "duri") {
            // kipas 3 duri (thagomizer)
            cube(b, x - 0.5, y - 0.5, e, 1, 1, 4, "accent", "spike");
            cube(b, x - 3, y - 0.5, e - 1, 2, 1, 1, "accent", "spike");
            cube(b, x + 1, y - 0.5, e - 1, 2, 1, 1, "accent", "spike");
            cube(b, x - 0.5, y + 1, e - 2, 1, 2, 1, "accent", "spike");
          } else if (tip === "sirip") {
            cube(b, x - 5, y - 0.5, z + 1, 10, 1, tail.d, "accent", "fin");
            cube(b, x - 3, y - 0.5, e + 1, 6, 1, 3, "accent", "fin");
          }
        }
        parent = b.name;
        z += tail.d;
        y -= th * 0.25;
      }
    }
  }

  // ---------- sayap ----------
  // Sayap naga: tulang lengan di depan (warna aksen), selaput di belakangnya makin ke ujung makin pendek,
  // jari-jari tulang menyusur selaput. Pangkal sayap diangkat ~30 derajat.
  const wings = get("sayap");
  if (wings && wings.w >= 20) batWings(wings);
  else if (wings) {
    for (let i = 0; i < wings.count; i++) {
      const sgn = i % 2 === 0 ? -1 : 1;
      const pair = Math.floor(i / 2);
      let x = sgn * (w / 2);
      const y = top - 1 - pair * 2;
      const z = bz + 1 + pair * wings.d * 0.6;
      let parent = "body";
      for (let s = 0; s < wings.seg; s++) {
        const k = Math.max(0.5, 1 - s * 0.2);
        const wd = Math.max(1, wings.d * k);
        const b = bone(`wing${i}_${s}`, parent, [x, y, z]);
        const x0 = sgn < 0 ? x - wings.w : x;
        cube(b, x0, y, z, wings.w, wings.h, wd, wings.color, "wing");
        if (hi) {
          // sayap berbulu (burung): bulu penutup warna badan di tepi depan atas, bulu terbang bertangga di tepi
          // belakang yang makin panjang ke arah ujung sayap (bukan batang tulang oranye)
          cube(b, x0, y + wings.h, z, wings.w, 1, Math.max(1, Math.round(wd * 0.4)), "main", "wing");
          const nf = Math.max(2, Math.min(4, Math.round(wings.w / 2)));
          const bx0 = r(x0);
          for (let f = 0; f < nf; f++) {
            const outward = sgn < 0 ? nf - 1 - f : f; // 0 = dekat badan
            const len = 1 + Math.round(((outward + 1) / nf) * (s + 1) * 1.5);
            // batas bulu dibulatkan dulu: bulu bersebelahan bersentuhan, tidak menumpuk 1 px
            const fa = bx0 + Math.round((f * wings.w) / nf), fb = bx0 + Math.round(((f + 1) * wings.w) / nf);
            cube(b, fa, y, z + wd, fb - fa, wings.h, len, wings.color, "wing");
          }
        }
        parent = b.name;
        x += sgn * wings.w;
      }
    }
  }

  /**
   * Sayap kelelawar (anatomi asli): lengan atas -> siku -> lengan bawah -> pergelangan dengan ibu jari bercakar,
   * lalu 4 jari sangat panjang menyebar seperti kipas. Selaput terbentang di antara jari, tepi belakangnya
   * melengkung ke dalam di antara ujung jari (bergelombang), dan menempel ke sisi badan.
   * Selaput dirakit dari lajur kubus bertangga (tetap kotak-kotak); jari = bone berotasi.
   */
  function batWings(wp) {
    const S = wp.w * wp.seg; // bentang satu sayap
    const D = wp.d; // kedalaman selaput
    const elbowU = S * 0.3;
    const wristU = S * 0.52;
    // titik (u = jarak keluar dari badan, v = ke belakang dari tepi depan)
    const wrist = [wristU, -0.04 * D];
    const tips = [
      [S, 0.12 * D],
      [S * 0.9, 0.62 * D],
      [S * 0.72, 1.0 * D],
      [S * 0.52, 1.12 * D],
    ];
    const bodyBack = [0, 0.85 * D];
    // tepi depan: bahu -> siku -> pergelangan -> ujung jari pertama
    const lead = [[0, 0], [elbowU, -0.08 * D], wrist, tips[0]];
    // tepi belakang: ujung jari -> lengkung ke dalam -> ujung jari berikutnya ... -> sisi badan
    const trail = [tips[0]];
    const sag = (a, b, k) => {
      const m = [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2];
      return [m[0] + (wrist[0] - m[0]) * k, m[1] + (wrist[1] - m[1]) * k];
    };
    for (let f = 0; f < tips.length - 1; f++) trail.push(sag(tips[f], tips[f + 1], 0.32), tips[f + 1]);
    trail.push(sag(tips[tips.length - 1], bodyBack, 0.18), bodyBack);
    // poligon tertutup: lead (maju) lalu trail dari ujung jari 1 sampai badan
    const ring = [...lead.slice(0, -1), ...trail];
    const vRange = (u) => {
      const hits = [];
      for (let k = 0; k < ring.length; k++) {
        const [a, b] = [ring[k], ring[(k + 1) % ring.length]];
        if ((a[0] <= u && b[0] > u) || (b[0] <= u && a[0] > u)) hits.push(a[1] + ((u - a[0]) / (b[0] - a[0])) * (b[1] - a[1]));
      }
      if (hits.length < 2) return null;
      return [Math.min(...hits), Math.max(...hits)];
    };
    const inside = (u, v) => {
      let c = false;
      for (let k = 0, j = ring.length - 1; k < ring.length; j = k++) {
        const [ua, va] = ring[k];
        const [ub, vb] = ring[j];
        if (va > v !== vb > v && u < ((ub - ua) * (v - va)) / (vb - va) + ua) c = !c;
      }
      return c;
    };
    let vMin = Infinity;
    let vMax = -Infinity;
    for (const [, v] of ring) (vMin = Math.min(vMin, v)), (vMax = Math.max(vMax, v));
    vMin = Math.floor(vMin);
    vMax = Math.ceil(vMax);
    for (let i = 0; i < wp.count; i++) {
      const sgn = i % 2 === 0 ? -1 : 1;
      const pair = Math.floor(i / 2);
      const x0 = sgn * (w / 2);
      const y = top - 2 - pair * 2;
      const z0 = r(bz + d * 0.16 + pair * D * 0.5);
      const X = (u) => x0 + sgn * u;
      const shoulder = bone(`wing${i}_0`, "body", [x0, y, z0], [0, 0, sgn * -22]);
      const outer = bone(`wing${i}_1`, shoulder.name, [X(elbowU), y, z0], [0, 0, sgn * 14]);
      // selaput = bidang tebal 0 dengan tekstur transparan di luar bentuk sayap (seperti selaput Ender Dragon).
      // mask menerima koordinat dunia (x, z) pusat piksel.
      // diperlebar 1 px ke depan (tertutup tulang lengan) supaya tidak ada celah putus-putus di tepi depan
      const mask = (wx, wz) => inside(sgn * (wx - x0), wz - z0) || inside(sgn * (wx - x0), wz - z0 + 1);
      const eU = Math.round(elbowU);
      const SU = Math.ceil(S);
      plane(shoulder, sgn < 0 ? x0 - eU : x0, y, z0 + vMin, eU, vMax - vMin, wp.color, "membrane", mask);
      plane(outer, sgn < 0 ? x0 - SU : x0 + eU, y, z0 + vMin, SU - eU, vMax - vMin, wp.color, "membrane", mask);
      // lengan atas (tebal) dan lengan bawah
      const ua = boss ? 3 : 2;
      cube(shoulder, sgn < 0 ? X(elbowU) : x0, y, z0 - 0.08 * D * 0.5 - ua / 2, elbowU, ua, ua, "main", "wingbone");
      const fa = boss ? 2 : 1;
      cube(outer, sgn < 0 ? X(wristU) : X(elbowU), y, z0 - 0.06 * D - fa / 2, wristU - elbowU, fa, fa, "main", "wingbone");
      // ibu jari bercakar di pergelangan, menghadap depan
      cube(outer, X(wristU) - 1, y + 1, z0 + wrist[1] - 4, 2, 2, 3, "main", "thumb");
      cube(outer, X(wristU) - 0.5, y + 1, z0 + wrist[1] - 5, 1, 1, 1, "tooth", "claw");
      // jari-jari: bone berotasi dari pergelangan ke tiap ujung
      tips.forEach((t, k) => {
        const du = t[0] - wrist[0];
        const dv = t[1] - wrist[1];
        const len = Math.hypot(du, dv);
        // sudut di bidang datar: 0 = lurus keluar, positif = condong ke belakang
        const ang = (Math.atan2(dv, du) * 180) / Math.PI;
        const px = X(wristU);
        const pz = z0 + wrist[1];
        const fb = bone(`wingf${i}_${k}`, outer.name, [px, y, pz], [0, -sgn * ang, 0]);
        const th = k === 0 ? 2 : 1;
        cube(fb, sgn < 0 ? px - len : px, y, pz - th / 2, len, th, th, "main", "finger");
      });
    }
  }

  // ---------- duri punggung ----------
  const spikes = spec.spineStyle === "tidak" ? null : get("duri");
  if (spikes) {
    const n = spikes.count + (boss ? 2 : 0);
    for (let i = 0; i < n; i++) {
      const zz = upright ? 0 : bz + ((d - spikes.d) * (i + 0.5)) / n;
      const yy = upright ? lift + ((h - spikes.d) * (i + 0.5)) / n : top;
      const sh = spikes.h + (boss && i % 2 === 0 ? 1 : 0);
      // panjang duri dibatasi jarak antar-duri supaya sisi duri tidak saling tumpang (z-fighting),
      // lalu ujungnya diruncingkan bertingkat (pangkal lebar -> ujung kecil) seperti duri mob vanilla.
      const gap = upright ? (h - spikes.d) / n : (d - spikes.d) / n;
      const dd = Math.max(1, Math.min(spikes.d, Math.floor(gap) - 1)); // jarak sempit -> duri tipis, tidak menumpuk
      const tip = sh >= 3 ? Math.ceil(sh / 3) : 0;
      if (upright) {
        cube(B, -spikes.w / 2, yy, -bz, spikes.w, dd, sh - tip, spikes.color, "spike");
        if (tip) cube(B, -spikes.w / 2 + (spikes.w > 1 ? 0.5 : 0), yy + Math.floor(dd / 4), -bz + sh - tip, Math.max(1, spikes.w - 1), Math.max(1, Math.ceil(dd / 2)), tip, spikes.color, "spike");
      } else if (spec.spineStyle === "sirip") {
        // sirip tipis menyambung (layar punggung): tinggi naik ke tengah badan, sisi tidak sebidang (tebal 1)
        const mid = 1 - Math.abs((i + 0.5) / n - 0.5) * 2;
        const fh = Math.max(2, Math.round(sh * (0.6 + mid * 0.8)));
        cube(B, -0.5, yy, zz, 1, fh, Math.max(1, Math.floor(gap)), spikes.color, "spike");
        cube(B, -0.5, yy + fh, zz + Math.floor(gap / 3), 1, 1, 1, spikes.color, "spike");
      } else if (spec.spineStyle === "lempeng") {
        // lempeng bertingkat kiri-kanan bergantian (stegosaurus)
        const sx = i % 2 ? 0.5 : -1.5;
        cube(B, sx, yy, zz, 1, sh + 1, dd + 1, spikes.color, "spike");
        cube(B, sx, yy + sh + 1, zz + 1, 1, 1, Math.max(1, dd - 1), spikes.color, "spike");
      } else if (spec.spineStyle === "surai") {
        // surai: jumbai rendah 2 piksel (rambut kaku), kepadatan dari jumlah duri
        cube(B, -1.5, yy, zz, 3, Math.max(1, Math.round(sh / 2)), dd, "accent", "mane");
      } else {
        cube(B, -spikes.w / 2, yy, zz, spikes.w, sh - tip, dd, spikes.color, "spike");
        if (tip) cube(B, -spikes.w / 2 + (spikes.w > 1 ? 0.5 : 0), yy + sh - tip, zz + Math.floor(dd / 4), Math.max(1, spikes.w - 1), tip, Math.max(1, Math.ceil(dd / 2)), spikes.color, "spike");
      }
    }
  }

  // ---------- zirah ----------
  // Pelat logam dipasang di bone yang sama dengan bagian yang dilindunginya, jadi ikut bergerak.
  // Bentuknya cangkang di atas + sisi (perut & sendi tetap terbuka supaya masuk akal untuk bergerak).
  const armor = get("zirah");
  if (armor) {
    // Ukuran bagian "Zirah": lebar (w) = seberapa jauh pelat melebar keluar badan (1 tipis .. 8 megah),
    // tinggi (h) = tebal pelat, panjang (d) = tingkat hiasan 1..3 (pauldron, sirip helm, duri pelat, tanduk helm).
    const t = clamp(armor.h, 1, 3);
    const fl = clamp(armor.w, 1, 8);
    const orn = clamp(armor.d, 1, 3) + (boss ? 1 : 0);
    // inflate kecil (0,1 / 0,15 px) memisahkan permukaan yang sebidang dengan badan atau pelat lain,
    // jadi tidak berkedip (z-fighting). Trik sama dipakai lapisan baju/jaket pada model vanilla.
    // Pelat yang ditumpuk di bone sama dapat inflate bergiliran (0,10..0,26) supaya sisi yang sebidang
    // antar-pelat (rok vs pelana, lapisan pauldron) juga tidak berkedip.
    const layer = new Map();
    const inf = (b) => {
      const k = layer.get(b) ?? 0;
      layer.set(b, k + 1);
      return +(0.1 + (k % 8) * 0.04 + (Math.floor(k / 8) % 2) * 0.01).toFixed(2); // putaran ke-2 bergeser 0,01: tidak sama dengan putaran pertama
    };
    const A = (b, x, y, z, w2, h2, d2) => cube(b, x, y, z, w2, h2, d2, "armor", "armor", { inflate: inf(b) });
    const T = (b, x, y, z, w2, h2, d2) => cube(b, x, y, z, w2, h2, d2, "accent", "armortrim", { inflate: +(inf(b) + 0.02).toFixed(2) });
    const covers = (b, c) => {
      const m = b.name.match(/^([a-z]+)(\d+)?(?:_(\d+))?/);
      const kind = b.name === "body" ? "body" : m?.[1];
      const s = Number(m?.[3] ?? 0);
      if (c.role === "body" || c.role === "head") return true;
      if (c.role === "neck") return s % 2 === 0 || boss; // selang-seling = sendi leher tetap lentur
      if (c.role === "leg") return kind === "leg" && s === 0;
      if (c.role === "arm") return kind === "arm" && s === 0;
      if (c.role === "tail") return s < 6 && s % 2 === 0;
      return false;
    };
    const legRows = legs ? Math.ceil(legs.count / 2) : 0;
    for (const b of bones) {
      for (const c of [...b.cubes]) {
        if (!covers(b, c)) continue;
        const [x, y, z] = c.origin;
        const [cw2, ch, cd] = c.size;
        const idx = Number(b.name.match(/^[a-z]+(\d+)/)?.[1] ?? 0);
        const seg = Number(b.name.match(/_(\d+)$/)?.[1] ?? 0);
        if (c.role === "leg" || c.role === "arm") {
          const sgn = x + cw2 / 2 < 0 ? -1 : 1;
          // pelindung paha / lengan
          A(b, x - t, y + Math.floor(ch / 3), z - t, cw2 + 2 * t, Math.ceil((ch * 2) / 3), cd + 2 * t);
          const front = c.role === "arm" || upright || Math.floor(idx / 2) === 0 || legRows <= 1;
          if (front && orn >= 2) {
            // pauldron: pelat bahu lebar berlapis yang mencuat keluar
            const pw = cw2 + fl + t;
            const px0 = sgn < 0 ? x - fl - t : x;
            for (let k = 0; k < Math.min(3, orn); k++) A(b, sgn < 0 ? px0 - k : px0 + k, y + ch - 2 - k * 2, z - t - 1, pw, 2 + (k === 0 ? 1 : 0), cd + 2 * t + 2);
            T(b, sgn < 0 ? px0 - 1 : px0 + pw - 2 + 1, y + ch, z - t - 1, 2, 1, cd + 2 * t + 2);
            if (orn >= 3) A(b, sgn < 0 ? px0 - 1 : px0 + pw - 1, y + ch + 1, z + cd / 2 - 1, 2, 3 + orn, 2);
          }
          continue;
        }
        if (c.role === "body") {
          // pelana besar: tiap pelat melebar ke samping (rok zirah) + list tepi berukir + duri di punggung
          const n = Math.max(2, Math.round(cd / 7));
          const len = cd / n;
          for (let k = 0; k < n; k++) {
            const zz = z + k * len + 0.5;
            const mid = 1 - Math.abs((k + 0.5) / n - 0.5); // pelat tengah paling lebar
            const f = Math.round(fl * (0.6 + 0.6 * mid));
            const top = upright ? y + ch - 2 : y + Math.floor(ch * 0.45);
            A(b, x - f, top, zz, cw2 + 2 * f, y + ch + t - top, len - 1);
            if (orn >= 2) {
              // rok samping turun ke bawah, ujungnya list warna aksen
              const skirt = Math.round(ch * 0.4);
              for (const sg of [-1, 1]) {
                const sx = sg < 0 ? x - f : x + cw2 + f - t;
                A(b, sx, top - skirt, zz, t, skirt, len - 1);
                T(b, sx, top - skirt - 1, zz, t, 1, len - 1);
              }
              // duri / sirip di tulang punggung
              const sh = 2 + orn + (k % 2 === 0 ? 1 : 0);
              A(b, x + cw2 / 2 - 1, y + ch + t, zz + 1, 2, sh, Math.max(2, len - 3));
              T(b, x + cw2 / 2 - 1, y + ch + t + sh, zz + 1, 2, 1, Math.max(1, len - 4));
            }
          }
          continue;
        }
        if (c.role === "head") {
          // helm: menutup atas & sisi, pipi melebar, sirip tengah, tanduk helm; mata tetap terlihat
          const cheek = Math.max(1, Math.round(fl / 2));
          A(b, x - t, y + Math.ceil(ch * 0.6), z - t, cw2 + 2 * t, Math.floor(ch * 0.4) + t, cd + 2 * t);
          A(b, x - t - cheek, y + 1, z + Math.floor(cd * 0.4), cheek, Math.ceil(ch * 0.7), Math.ceil(cd * 0.6));
          A(b, x + cw2 + t, y + 1, z + Math.floor(cd * 0.4), cheek, Math.ceil(ch * 0.7), Math.ceil(cd * 0.6));
          T(b, x - t, y + Math.ceil(ch * 0.6) - 1, z - t, cw2 + 2 * t, 1, 1);
          if (orn >= 2) A(b, x + cw2 / 2 - 1, y + ch + t, z, 2, 2 + orn, cd); // sirip helm
          if (orn >= 3)
            for (const sg of [-1, 1]) {
              const hx = sg < 0 ? x - t - 2 : x + cw2 + t;
              A(b, hx, y + ch, z + cd - 2, 2, 2, 4);
              A(b, hx + sg, y + ch + 2, z + cd + 1, 2, 2, 4);
              T(b, hx + sg * 2, y + ch + 4, z + cd + 4, 2, 2, 2);
            }
          continue;
        }
        if (c.role === "neck") {
          const f = seg === 0 ? Math.round(fl * 0.8) + t : t; // kerah lebar di pangkal leher
          A(b, x - f, y + Math.floor(ch / 2), z + 0.5, cw2 + 2 * f, Math.ceil(ch / 2) + t, Math.max(1, cd - 1));
          if (orn >= 2) A(b, x + cw2 / 2 - 0.5, y + ch + t, z + 1, 1, 1 + Math.ceil(orn / 2), Math.max(1, cd - 2));
          continue;
        }
        // ekor
        A(b, x - t, y + Math.floor(ch / 2), z + 0.5, cw2 + 2 * t, Math.ceil(ch / 2) + t, Math.max(1, cd - 1));
        if (orn >= 2) A(b, x + cw2 / 2 - 0.5, y + ch + t, z + 1, 1, orn, Math.max(1, cd - 2));
      }
    }
  }

  // ---------- hiasan bebas ----------
  const DECOR_BONES = {
    ekor: /^tail\d+_\d+$/, leher: /^neck\d+_\d+$/, kepala: /^head\d+$/, kaki: /^leg\d+_0$/, tangan: /^arm\d+_0$/,
    sayap: /^wing\d+_0$/, tentakel: /^tent\d+_\d+$/, mantel: /^mantle\d+$/, punggung: /^body$/, badan: /^body$/,
  };
  const MAIN_ROLES = new Set(["body", "tail", "neck", "head", "leg", "arm", "tentacle", "mantle", "wingbone", "wing"]);
  parts.filter((p) => p.type === "hiasan").forEach((p, pi) => {
    const re = DECOR_BONES[p.on] ?? DECOR_BONES.punggung;
    const targets = bones.filter((b) => re.test(b.name) && b.cubes.some((c) => MAIN_ROLES.has(c.role)));
    if (!targets.length || !p.count) return;
    const shape = DECOR_SHAPES[p.shape] ? p.shape : "kristal";
    const extra = p.glow ? { emit: true } : undefined;
    for (let k = 0; k < p.count; k++) {
      // sebar rata sepanjang bagian (mis. ekor 12 ruas, 5 kristal -> ruas 0, 3, 6, 8, 11)
      const tb = targets[Math.min(targets.length - 1, Math.floor(((k + 0.5) * targets.length) / p.count))];
      const mc = tb.cubes.find((c) => MAIN_ROLES.has(c.role));
      const [ox, oy, oz] = mc.origin;
      const [cw, ch, cd] = mc.size;
      const side = p.on === "badan" ? (k % 2 === 0 ? -1 : 1) : 0;
      // titik tempel: atas tengah (sisi kiri/kanan untuk "badan"); kalau lebih dari 1 per ruas, geser sepanjang Z
      const perBone = Math.max(1, Math.ceil(p.count / targets.length));
      const along = perBone > 1 ? ((k % perBone) + 0.5) / perBone : 0.5;
      // di punggung/ekor yang sudah punya duri tengah: geser kiri-kanan bergantian supaya tidak bertumpuk
      const shift = !side && cw >= 4 && p.on !== "kepala" ? (k % 2 === 0 ? -1 : 1) * Math.max(1, Math.round(cw / 4)) : 0;
      const bx = side ? (side < 0 ? ox : ox + cw) : ox + cw / 2 + shift;
      const by = side ? oy + ch * 0.6 : oy + ch;
      const bz = oz + cd * along;
      const lean = (k % 2 === 0 ? 1 : -1) * 14; // condong bergantian supaya tidak kaku seperti pagar
      const rootRot = side ? [0, 0, side * -70] : [lean * 0.5, 0, lean];
      const db = bone(`decor${pi}_${k}`, tb.name, [bx, by, bz], rootRot);
      const w = Math.max(1, p.w), h = Math.max(1, p.h), d = Math.max(1, p.d);
      const shard = (b, x, y, z, sw, sh) => {
        // satu bilah kristal: batang + ujung lebih kecil (runcing, tetap kotak)
        cube(b, x - sw / 2, y, z - sw / 2, sw, sh, sw, p.color, "crystal", extra);
        if (sw > 1) cube(b, x - Math.max(1, sw - 2) / 2, y + sh, z - Math.max(1, sw - 2) / 2, Math.max(1, sw - 2), Math.max(1, Math.round(sh * 0.35)), Math.max(1, sw - 2), p.color, "crystal", extra);
      };
      if (shape === "kristal") {
        shard(db, bx, by - 1, bz, w, h);
        // dua bilah kecil di samping, miring keluar -> gugus kristal
        for (const sg of [-1, 1]) {
          const sb = bone(`decor${pi}_${k}_${sg < 0 ? "a" : "b"}`, db.name, [bx + sg * (w / 2), by - 1, bz + sg * 0.5], [sg * 8, 0, sg * -28]);
          shard(sb, bx + sg * (w / 2), by - 1, bz + sg * 0.5, Math.max(1, w - 1), Math.max(2, Math.round(h * (sg < 0 ? 0.7 : 0.55))));
        }
      } else if (shape === "duri") {
        let yy = by - 1, ww = w;
        for (let t = 0; t < 3 && ww >= 1; t++) {
          const hh = Math.max(1, Math.round(h / 3));
          cube(db, bx - ww / 2, yy, bz - ww / 2, ww, hh, ww, p.color, "crystal", extra);
          yy += hh;
          ww = Math.max(1, ww - Math.max(1, Math.round(w / 3)));
          if (ww === 1 && t === 2) break;
        }
      } else if (shape === "sirip") {
        cube(db, bx - 0.5, by - 1, bz - d / 2, 1, h, d, p.color, "crystal", extra);
        cube(db, bx - 0.5, by - 1 + h, bz - d / 2, 1, Math.max(1, Math.round(h / 3)), Math.max(1, Math.round(d / 2)), p.color, "crystal", extra);
      } else if (shape === "lempeng") {
        cube(db, bx - w / 2, by - 1, bz - d / 2, w, Math.max(1, Math.min(h, 2)), d, p.color, "crystal", extra);
      } else if (shape === "tanduk") {
        cube(db, bx - w / 2, by - 1, bz - w / 2, w, Math.max(1, Math.round(h / 2)), w, p.color, "crystal", extra);
        const tb2 = bone(`decor${pi}_${k}_t`, db.name, [bx, by - 1 + Math.round(h / 2), bz], [30, 0, 0]);
        cube(tb2, bx - Math.max(1, w - 1) / 2, by - 1 + Math.round(h / 2), bz - Math.max(1, w - 1) / 2, Math.max(1, w - 1), Math.max(1, Math.round(h / 2)), Math.max(1, w - 1), p.color, "crystal", extra);
      }
    }
  });

  return { bones, body, lift };
}

// ---------------- tekstur ----------------

function hexRgb(h) {
  const s = isHex(h) ? h : "#888888";
  return [1, 3, 5].map((i) => parseInt(s.slice(i, i + 2), 16));
}

function rgbToHsl([r, g, b]) {
  r /= 255;
  g /= 255;
  b /= 255;
  const mx = Math.max(r, g, b);
  const mn = Math.min(r, g, b);
  const l = (mx + mn) / 2;
  if (mx === mn) return [0, 0, l];
  const dd = mx - mn;
  const sat = l > 0.5 ? dd / (2 - mx - mn) : dd / (mx + mn);
  const hue = mx === r ? (g - b) / dd + (g < b ? 6 : 0) : mx === g ? (b - r) / dd + 2 : (r - g) / dd + 4;
  return [hue / 6, sat, l];
}
function hslToRgb([hh, ss, ll]) {
  if (ss === 0) return [ll, ll, ll].map((v) => Math.round(v * 255));
  const q = ll < 0.5 ? ll * (1 + ss) : ll + ss - ll * ss;
  const p = 2 * ll - q;
  const f = (t) => {
    t = ((t % 1) + 1) % 1;
    if (t < 1 / 6) return p + (q - p) * 6 * t;
    if (t < 1 / 2) return q;
    if (t < 2 / 3) return p + (q - p) * (2 / 3 - t) * 6;
    return p;
  };
  return [f(hh + 1 / 3), f(hh), f(hh - 1 / 3)].map((v) => Math.round(clamp(v, 0, 1) * 255));
}
/**
 * Warna bertingkat ala pixel art: k = 1 warna asli, k < 1 bayangan, k > 1 sorotan.
 * Terang/gelap ditambah (bukan dikali) supaya warna sangat gelap tetap punya gradasi,
 * bayangan bergeser ke ungu/biru & lebih jenuh, sorotan ke kuning & sedikit pudar. Dipatok ke beberapa tingkat.
 */
const rampCache = new Map();
function ramp(base, k) {
  // palet terbatas: paling banyak 5 tingkat bayangan + 3 tingkat sorotan per warna
  const step = clamp(Math.round((k - 1) / 0.06), -5, 3);
  const key = base.join(",") + ":" + step;
  let v = rampCache.get(key);
  if (v) return v;
  const dlt = step * 0.06;
  const [hh, ss, ll] = rgbToHsl(base);
  // sorotan condong ke kuning (0.14), bayangan condong ke ungu-biru (0.7), lewat jalur hue terpendek
  const target = dlt > 0 ? 0.14 : 0.7;
  let dh = target - hh;
  if (dh > 0.5) dh -= 1;
  if (dh < -0.5) dh += 1;
  const nh = hh + dh * Math.min(0.35, Math.abs(dlt) * 0.45) * (ss > 0.05 ? 1 : 0);
  const ns = clamp(ss * (dlt > 0 ? 1 - dlt * 0.6 : 1 - dlt * 0.5), 0, 1);
  // bayangan pada warna gelap tidak boleh jatuh ke hitam rata: paling gelap 64% dari terang dasarnya
  let nl = ll + dlt * (0.38 + 0.25 * (1 - ll));
  if (dlt < 0) nl = Math.max(nl, ll * (1 + dlt * 1.2));
  nl = clamp(nl, 0.02, 0.96);
  v = hslToRgb([nh, ns, nl]);
  rampCache.set(key, v);
  return v;
}

function hash(x, y, seed) {
  let n = (x * 374761393 + y * 668265263 + seed * 1442695041) | 0;
  n = Math.imul(n ^ (n >>> 13), 1274126177);
  return ((n ^ (n >>> 16)) >>> 0) / 4294967295;
}

function packUv(cubes) {
  // bidang tipis (tinggi 0) diberi 1 baris kosong transparan: sisi-sisinya yang setipis garis membaca baris itu
  // + celah 1 px di sekelilingnya supaya tepi bidang tidak "bocor" mengambil warna kubus tetangga (garis tipis)
  const items = cubes.map((c, i) => {
    const pad = c.mask ? 2 : 0;
    // +1 kolom kosong di antara sisi atas & bawah bidang: tanpa itu tepi sisi atas "membaca" kolom pertama
    // sisi bawah (dan sebaliknya) sehingga muncul garis tipis memanjang di ujung sayap.
    return { i, pad: pad / 2, w: 2 * (c.size[2] + c.size[0]) + pad + (c.mask ? 1 : 0), h: c.size[2] + Math.max(c.size[1], c.mask ? 1 : 0) + pad };
  });
  const order = [...items].sort((a, b) => b.h - a.h || b.w - a.w);
  const maxW = Math.max(...items.map((x) => x.w), 16);
  for (let W = 16; W <= 2048; W *= 2) {
    if (W < maxW) continue;
    let x = 0;
    let y = 0;
    let rowH = 0;
    const pos = new Map();
    for (const it of order) {
      if (x + it.w > W) {
        x = 0;
        y += rowH;
        rowH = 0;
      }
      pos.set(it.i, [x + it.pad, y + it.pad]);
      x += it.w;
      rowH = Math.max(rowH, it.h);
    }
    const H = y + rowH;
    if (H <= W * 2) {
      let TH = 16;
      while (TH < H) TH *= 2;
      return { W, H: TH, pos };
    }
  }
  throw new Error("Model terlalu besar untuk satu tekstur 2048 px.");
}

// Semburan dari mulut (partikel kotak). Warna awal -> akhir, kecepatan, ukuran, gravitasi.
export const BREATHS = {
  none: { label: "Tidak ada" },
  api: { label: "Api", colors: ["#fff3a0", "#ffb020", "#ff4a10", "#3a2a2a"], speed: 14, size: [0.15, 0.42], gravity: -2 },
  es: { label: "Es / beku", colors: ["#ffffff", "#bfefff", "#5ab4ff", "#c8e8ff"], speed: 15, size: [0.12, 0.33], gravity: 1 },
  racun: { label: "Racun", colors: ["#e6ff7a", "#7ad13a", "#3a7a2a", "#2a3a1a"], speed: 8, size: [0.18, 0.48], gravity: -0.5 },
  petir: { label: "Petir", colors: ["#ffffff", "#a8f0ff", "#4a8aff", "#2a2a6a"], speed: 22, size: [0.07, 0.18], gravity: 0 },
  air: { label: "Air", colors: ["#e8fbff", "#6ad0ff", "#2a7aff", "#1a4a9a"], speed: 13, size: [0.12, 0.27], gravity: 6 },
  gelap: { label: "Kegelapan", colors: ["#c77dff", "#6a2aa8", "#2a1040", "#0a0510"], speed: 9, size: [0.18, 0.54], gravity: -1 },
};

// Bagian tubuh yang boleh diberi pola menyala (bukan gigi, cakar, selaput).
const GLOW_ROLES = new Set(["body", "head", "neck", "tail", "leg", "arm", "snout", "tentacle", "armor", "spike", "horn", "belly"]);
const fract = (v) => v - Math.floor(v);

/** true kalau piksel (x, y) di sisi selebar fw x fh kena pola menyala. */
function glowAt(kind, x, y, fw, fh, seed, ci) {
  const s = seed * 7.13 + ci * 1.7;
  if (kind === "urat") {
    // garis bergelombang memanjang + cabang pendek
    const wave = Math.sin(y * 0.55 + s) * 1.6 + Math.sin(y * 0.21 + s * 2) * 2.2;
    const lane = (x - wave) / 7;
    if (Math.abs(fract(lane) - 0.5) < 0.07 && hash(Math.floor(lane), Math.floor(y / 6), seed + ci) > 0.25) return true;
    return hash(x, y, seed + ci) > 0.992;
  }
  if (kind === "retak") {
    // sel Voronoi: retakan = batas antar sel
    const cs = 7;
    const cx = Math.floor(x / cs);
    const cy = Math.floor(y / cs);
    let d1 = 1e9;
    let d2 = 1e9;
    for (let j = -1; j <= 1; j++)
      for (let i = -1; i <= 1; i++) {
        const px = (cx + i + hash(cx + i, cy + j, seed + ci)) * cs;
        const py = (cy + j + hash(cy + j, cx + i, seed + ci + 9)) * cs;
        const dd = Math.hypot(x + 0.5 - px, y + 0.5 - py);
        if (dd < d1) (d2 = d1), (d1 = dd);
        else if (dd < d2) d2 = dd;
      }
    return d2 - d1 < 0.75 && hash(cx, cy, seed + ci + 5) > 0.2;
  }
  if (kind === "garis") {
    // chevron / pita tajam seperti zirah iblis
    const v = (y + Math.abs(x - fw / 2) * 0.8 + Math.floor(s)) % 7;
    return v < 1 && fh > 3;
  }
  if (kind === "titik") return hash(x, y, seed + ci * 3) > 0.94;
  return false;
}

/** Lukis tekstur box-UV: warna per bagian, sisi atas terang, bawah gelap, pola piksel. */
function paint(cubes, uv, spec) {
  const { W, H } = uv;
  const px = new Uint8Array(W * H * 4);
  const view = new Uint8Array(W * H * 4); // salinan untuk pratinjau (tanpa alpha emissive)
  const glowKind = GLOW_PATTERNS[spec.glowPattern] && spec.glowPattern !== "none" ? spec.glowPattern : "";
  const glowRgb = hexRgb(isHex(spec.glow) ? spec.glow : MODEL_DEFAULTS.glow);
  let anyEmit = false;
  const EMIT = 24; // alpha kecil = makin menyala (material entity_emissive_alpha)
  const pal = { main: hexRgb(spec.main), second: hexRgb(spec.second), accent: hexRgb(spec.accent), eye: hexRgb(spec.eye), tooth: [236, 232, 214], armor: hexRgb(spec.armor || MODEL_DEFAULTS.armor) };
  const seed = Math.round(num(spec.seed, 1));
  const hi = (spec.detail ?? "biasa") !== "biasa";
  // perut: leher, ekor, dan badan yang memanjang (bukan badan tegak humanoid)
  // hanya kulit reptil (pola sisik) atau kalau diminta eksplisit; hewan berbulu/kraken tidak punya pelat perut
  const bellyOn = spec.belly === true || (spec.belly !== false && spec.pattern === "sisik");
  const bellyOf = (c) => bellyOn && (c.role === "neck" || c.role === "tail" || (c.role === "body" && c.size[2] >= c.size[1]));
  const bellyCache = new Map();
  const bellyRgb = (b) => {
    const key = b.join();
    if (!bellyCache.has(key)) bellyCache.set(key, b.map((v, i) => Math.round(v * 0.55 + pal.accent[i] * 0.3 + 235 * 0.15)));
    return bellyCache.get(key);
  };
  const pattern = spec.pattern ?? "polos";
  cubes.forEach((c, ci) => {
    const [u0, v0] = uv.pos.get(ci);
    const [w, h, d] = c.size;
    const base = pal[c.color] ?? (isHex(c.color) ? hexRgb(c.color) : pal.main);
    const glow = c.color === "eye";
    const faces = [
      // panduan gaya Minecraft: atas & depan lebih terang dari bawah & belakang, cahaya dari kiri atas
      [u0 + d, v0, w, d, 1.15], // atas
      [u0 + d + w + (c.mask ? 1 : 0), v0, w, d, 0.7], // bawah (bidang tipis: geser 1 px, lihat packUv)
      [u0, v0 + d, d, h, 0.92], // samping kena cahaya
      [u0 + d, v0 + d, w, h, 1.0], // depan
      [u0 + d + w, v0 + d, d, h, 0.82], // samping bayangan
      [u0 + 2 * d + w, v0 + d, w, h, 0.8], // belakang
    ];
    for (const [fi, [fx, fy, fw, fh, shade]] of faces.entries()) {
      for (let y = 0; y < fh; y++) {
        for (let x = 0; x < fw; x++) {
          const gx = fx + x;
          const gy = fy + y;
          if (gx >= W || gy >= H) continue;
          let k = shade;
          let trim = false;
          let belly = false;
          const o0 = (gy * W + gx) * 4;
          if (c.mask && fi < 2) {
            // sisi atas/bawah bidang tipis: x = sumbu X, y = sumbu Z (sisi bawah terbalik di Z)
            const wx = c.origin[0] + x + 0.5;
            const wz = fi === 0 ? c.origin[2] + y + 0.5 : c.origin[2] + d - y - 0.5;
            if (!c.mask(wx, wz)) {
              px[o0 + 3] = 0;
              continue;
            }
          }
          if (c.role === "armor") {
            // logam berukir: tepi atas mengkilap, tepi bawah gelap, list emas di pinggir, ukiran wajik di tengah, paku keling
            k *= 0.96 + Math.round(hash(Math.floor(gx / 2), Math.floor(gy / 2), seed) * 2) * 0.03;
            const edge = x === 0 || y === 0 || x === fw - 1 || y === fh - 1;
            const big = fw >= 5 && fh >= 4;
            if (big && y === 1 && x > 0 && x < fw - 1) trim = true; // list emas tipis di bawah tepi atas
            else if (y === 0) k *= 1.32;
            else if (y === fh - 1 && fh > 2) k *= 0.6;
            else if (x === 0 || x === fw - 1) k *= 0.8;
            else if (big && fw >= 7 && Math.abs(x - (fw - 1) / 2) + Math.abs(y - (fh + 1) / 2) === Math.min(3, Math.floor(fh / 2) - 1)) k *= 0.7; // ukiran wajik di tengah pelat
            else if (fi >= 2) k *= 1.08 - (0.2 * y) / Math.max(1, fh - 1); // logam: kilap atas, redup bawah
            else if (big && x % 4 === 2 && y === 2) k *= 1.5; // paku keling
          } else if (c.role === "armortrim") {
            k *= y === 0 ? 1.35 : 1.05 + hash(gx, gy, seed) * 0.1;
          } else if (c.role === "crystal") {
            // kristal: bidang terang di kiri (cahaya kiri atas), garis kilap tegak, sisi kanan gelap, ujung paling terang
            if (fi === 0) k = 1.3;
            else if (fi === 1) k = 0.7;
            else {
              const fx2 = fw <= 1 ? 0.5 : x / (fw - 1);
              k = fx2 < 0.34 ? 1.22 : fx2 > 0.66 ? 0.84 : 1.02;
              if (x === 1 && fw >= 3) k = 1.4; // garis kilap
              k *= 1.08 - (0.16 * y) / Math.max(1, fh - 1);
            }
          } else if (!glow && bellyOf(c) && (fi === 1 || (fi >= 2 && fh >= 4 && y >= Math.ceil(fh * 0.62)))) {
            // Sisik perut (ventral scutes) seperti reptil/naga asli & naga vanilla: perut lebih terang dan hangat
            // (counter-shading), pelat melintang tiap 3 px. Garis pelat tegak lurus sumbu badan.
            belly = true;
            const top = fi >= 2 && y === Math.ceil(fh * 0.62);
            const line = fi === 1 ? y % 3 === 0 : (fi === 2 || fi === 4) && x % 3 === 0;
            k = shade * (top ? 0.82 : line ? 0.8 : 1.04 + ((x + y) % 2 ? 0.02 : -0.02));
          } else if (!glow) {
            // bukan noise acak per piksel (dilarang di panduan gaya): gumpalan 2x2 dengan 3 tingkat saja
            const n = Math.round(hash(Math.floor(gx / 2), Math.floor(gy / 2), seed) * 2) / 2;
            if (pattern === "polos") k *= 0.95 + n * 0.1;
            else if (pattern === "sisik") {
              // sisik ikan/naga (scallop) 4x4, baris berselang setengah sisik. Tepi bawah gelap berbentuk "U"
              // (bukan garis lurus menerus seperti bata), sorotan di puncak tiap sisik (cahaya dari atas).
              //   . L L .
              //   . M M .
              //   D M M D
              //   . D D .
              const row = Math.floor(y / 4);
              const tx = (x + (row % 2) * 2) % 4;
              const ty = y % 4;
              const edge = tx === 0 || tx === 3;
              // kaki: warna dasarnya sudah gelap, kontras penuh membuatnya tampak seperti tembok bata -> lebih lembut
              const soft = c.role === "leg" || c.role === "foot";
              if ((ty === 2 && edge) || (ty === 3 && !edge)) k *= soft ? 0.86 : 0.74;
              else if (ty === 0 && !edge) k *= soft ? 1.1 : 1.15;
              else k *= 0.98 + n * 0.04;
            } else if (pattern === "bulu") {
              // helai bulu pendek 1x3 berselang (gaya serigala/kucing Minecraft): pangkal terang, ujung gelap,
              // tiap kolom mulai di tinggi berbeda supaya tidak jadi garis lurus
              const off = Math.floor(hash(Math.floor(gx / 2), 1, seed) * 4);
              const ty = (y + off) % 4;
              k *= ty === 0 ? 1.08 : ty === 3 ? 0.86 : 1;
            }
            else if (pattern === "batu") k *= 0.8 + hash(Math.floor(gx / 2), Math.floor(gy / 2), seed) * 0.3;
            else if (pattern === "kristal") k *= (x + y) % 5 === 0 ? 1.3 : 0.82 + n * 0.08;
            else if (pattern === "garis") k *= y % 3 === 0 ? 0.75 : 1 + n * 0.05;
            else if (pattern === "kontur") {
              // lingkar-lingkar seperti serat kayu / kulit kraken
              const cx = fw / 2 + Math.sin(ci * 1.3 + seed) * fw * 0.2;
              const cy = fh / 2 + Math.cos(ci * 0.7 + seed) * fh * 0.2;
              const rr = Math.hypot((x - cx) * 0.9, (y - cy) * 1.3) + Math.sin(x * 0.7 + y * 0.3 + seed) * 0.8;
              k *= Math.floor(rr) % 3 === 0 ? 0.74 : 0.98 + n * 0.06;
            }
            // gradasi atas terang -> bawah gelap di sisi tegak (cahaya dari atas), sisi atas sedikit lebih terang di tengah
            if (fi >= 2 && fh > 2 && c.role !== "membrane") k *= 1.08 - (0.2 * y) / (fh - 1) + ((x + y) % 2 ? 0.02 : -0.02); // + dither papan catur di batas tingkat
            // bukan pillow shading (semua tepi digelapkan): hanya baris paling bawah sisi tegak yang tertutup bayangan
            if (hi && c.role !== "membrane" && fi >= 2 && y === fh - 1 && fh > 3) k *= 0.88;
            if (c.role === "membrane") {
              // selaput: halus (tanpa pola sisik), sedikit bintik, lebih terang di tengah bentangan
              // + serat elastin tipis searah bentang sayap (seperti selaput kelelawar asli), tiap 5 px, putus-putus
              k = 1.02 + (hash(Math.floor(gx / 4), Math.floor(gy / 4), seed + 3) - 0.5) * 0.06;
              if (fi < 2) {
                const wz = fi === 0 ? c.origin[2] + y : c.origin[2] + d - y - 1;
                if (((wz % 5) + 5) % 5 === 0 && hash(Math.floor(gx / 3), gy, seed + 7) > 0.25) k *= 0.9;
              }
            }
          } else {
            k = x === 0 && y === 0 ? 1.25 : 1.05;
          }
          const o = (gy * W + gx) * 4;
          let rgb = trim ? pal.accent : belly ? bellyRgb(base) : base;
          if (trim) k *= 1.1;
          let alpha = 255;
          // inti lava di dada (golem lava referensi Zero): wajik menyala di depan badan tegak, lebih terang ke tengah,
          // dibingkai 1 px batu gelap seperti rongga
          let core = 0;
          if (glowKind === "retak" && (c.role === "body" || c.role === "belly") && fi === 3 && fw >= 8 && c.size[1] >= c.size[2]) {
            const R = Math.floor(Math.min(fw, fh) * 0.3);
            const dist = Math.abs(x + 0.5 - fw / 2) + Math.abs(y + 0.5 - fh * 0.4);
            if (dist <= R) core = 1 + (1 - dist / R);
            else if (dist <= R + 1) k *= 0.6;
          }
          if (core) {
            rgb = glowRgb;
            k = 0.95 + core * 0.15;
            alpha = EMIT;
          } else if (c.emit) {
            // hiasan bercahaya (mis. kristal es menyala): warnanya sendiri, sedikit lebih terang
            k = Math.max(k, 1) * 1.05;
            alpha = EMIT;
            anyEmit = true;
          } else if (glowKind && (glow || (GLOW_ROLES.has(c.role) && glowAt(glowKind, x, y, fw, fh, seed, ci + fi * 31)))) {
            if (!glow) (rgb = glowRgb), (k = 1.05 + hash(gx, gy, seed) * 0.2);
            alpha = EMIT;
          }
          const col = ramp(rgb, k);
          px[o] = view[o] = col[0];
          px[o + 1] = view[o + 1] = col[1];
          px[o + 2] = view[o + 2] = col[2];
          px[o + 3] = alpha;
          view[o + 3] = 255;
        }
      }
    }
  });
  const lit = Boolean(glowKind) || anyEmit;
  return { W, H, png: encodePng(W, H, px), previewPng: lit ? encodePng(W, H, view) : null, glow: lit };
}

// ---------------- animasi (Molang, sudut dalam derajat) ----------------

function animations(id, bones, breath = "") {
  // Gerak lentur: tiap ruas rantai (leher, ekor, tentakel, sayap) memakai fase tertunda,
  // jadi gerakannya merambat dari pangkal ke ujung seperti cambuk, bukan kaku satu batang.
  const idle = {};
  const walk = {};
  const attack = {};
  const fly = {};
  idle.body = { position: [0, "math.sin(q.anim_time * 90) * 0.3", 0], rotation: ["math.sin(q.anim_time * 90) * 0.6", 0, 0] };
  walk.body = { position: [0, "math.abs(math.sin(q.anim_time * 360)) * 0.6", 0], rotation: [0, "math.sin(q.anim_time * 200) * 2", "math.sin(q.anim_time * 200) * 1.5"] };
  fly.body = { position: [0, "math.sin(q.anim_time * 240 - 60) * 1.2", 0], rotation: ["-4 + math.sin(q.anim_time * 240) * 2", 0, 0] };
  const neckSegs = Math.max(1, bones.filter((b) => /^neck0_\d+$/.test(b.name)).length);
  for (const b of bones) {
    const m = b.name.match(/^([a-z]+)(\d+)(?:_(\d+))?(?:_(\d+))?$/);
    if (!m) continue;
    const [, kind, iS, s1] = m;
    const i = Number(iS);
    const s = Number(s1 ?? 0);
    if (kind === "leg") {
      const phase = (Math.floor(i / 2) + (i % 2)) % 2 === 0 ? 0 : 180;
      if (s === 0) {
        walk[b.name] = { rotation: [`math.sin(q.anim_time * 400 + ${phase}) * 32`, 0, 0] };
        fly[b.name] = { rotation: [`38 + math.sin(q.anim_time * 120 + ${phase}) * 4`, 0, 0] };
      } else {
        // lutut menekuk saat kaki terangkat (fase tertunda), lurus saat menapak
        walk[b.name] = { rotation: [`math.max(0, math.sin(q.anim_time * 400 + ${phase} - 70)) * -34`, 0, 0] };
        fly[b.name] = { rotation: [-45, 0, 0] };
      }
    } else if (kind === "side" && s === 0) {
      const phase = i % 2 === 0 ? 0 : 180;
      walk[b.name] = { rotation: [0, `math.sin(q.anim_time * 400 + ${phase + i * 30}) * 18`, 0] };
    } else if (kind === "side") {
      const phase = i % 2 === 0 ? 0 : 180;
      walk[b.name] = { rotation: [0, 0, `math.max(0, math.sin(q.anim_time * 400 + ${phase + i * 30} - 60)) * ${i % 2 === 0 ? 14 : -14}`] };
    } else if (kind === "arm") {
      const phase = i % 2 === 0 ? 180 : 0;
      if (s === 0) {
        walk[b.name] = { rotation: [`math.sin(q.anim_time * 400 + ${phase}) * 26`, 0, 0] };
        attack[b.name] = { rotation: { "0.0": [0, 0, 0], "0.15": [-80, 0, 0], "0.45": [0, 0, 0] } };
      } else {
        walk[b.name] = { rotation: [`math.max(0, math.sin(q.anim_time * 400 + ${phase} - 60)) * -20`, 0, 0] };
        attack[b.name] = { rotation: { "0.0": [0, 0, 0], "0.1": [-30, 0, 0], "0.25": [10, 0, 0], "0.45": [0, 0, 0] } };
      }
    } else if (kind === "neck") {
      const amp = 2 + s * 0.8;
      idle[b.name] = { rotation: [`math.sin(q.anim_time * 80 - ${s * 28 + i * 70}) * ${amp.toFixed(1)}`, `math.sin(q.anim_time * 55 - ${s * 22 + i * 90}) * ${(1.5 + s * 0.7).toFixed(1)}`, 0] };
      walk[b.name] = { rotation: [`math.sin(q.anim_time * 400 - ${s * 30}) * 1.5`, `math.sin(q.anim_time * 200 - ${s * 25}) * 2`, 0] };
      // serang: leher ditarik ke belakang lalu menyambar, ruas ujung menyusul belakangan
      const dl = (s * 0.012).toFixed(3);
      // sudut dijumlah sepanjang leher: bagi rata ke semua ruas (leher 8 ruas tidak menekuk 96°)
      const kN = Math.min(1, 3 / neckSegs);
      attack[b.name] = { rotation: { "0.0": [0, 0, 0], [`${(0.08 + +dl).toFixed(3)}`]: [+(8 * kN).toFixed(1), 0, 0], [`${(0.2 + +dl).toFixed(3)}`]: [+(-12 * kN).toFixed(1), 0, 0], "0.5": [0, 0, 0] } };
      fly[b.name] = { rotation: [`${+(-6 * kN).toFixed(1)} + math.sin(q.anim_time * 240 - ${60 + s * 30}) * 2`, 0, 0] };
    } else if (kind === "jaw") {
      idle[b.name] = { rotation: [`math.max(0, math.sin(q.anim_time * 60 + ${i * 40})) * 6`, 0, 0] };
      attack[b.name] = { rotation: { "0.0": [0, 0, 0], "0.1": [28, 0, 0], "0.3": [28, 0, 0], "0.42": [0, 0, 0] } };
    } else if (kind === "head") {
      idle[b.name] = { rotation: [`math.sin(q.anim_time * 70 + ${i * 50}) * 3`, `math.sin(q.anim_time * 40 + ${i * 50}) * 4`, 0] };
      attack[b.name] = { rotation: { "0.0": [0, 0, 0], "0.12": [-22, 0, 0], "0.28": [18, 0, 0], "0.5": [0, 0, 0] } };
    } else if (kind === "tail") {
      // gelombang merambat ke ujung: amplitudo naik, fase tertunda per ruas
      idle[b.name] = { rotation: [`math.sin(q.anim_time * 70 - ${s * 30}) * ${(1 + s * 0.4).toFixed(1)}`, `math.sin(q.anim_time * 90 - ${s * 35}) * ${(3 + s * 1.2).toFixed(1)}`, 0] };
      walk[b.name] = { rotation: [0, `math.sin(q.anim_time * 200 - ${s * 40}) * ${(2 + s * 1.5).toFixed(1)}`, 0] };
      fly[b.name] = { rotation: [`math.sin(q.anim_time * 240 - ${90 + s * 35}) * ${(1 + s * 0.6).toFixed(1)}`, `math.sin(q.anim_time * 60 - ${s * 30}) * 2`, 0] };
    } else if (kind === "tent") {
      idle[b.name] = { rotation: [`math.sin(q.anim_time * 100 - ${i * 60 + s * 40}) * ${8 + s * 2}`, 0, `math.cos(q.anim_time * 80 - ${i * 60 + s * 40}) * ${6 + s * 2}`] };
    } else if (kind === "wing") {
      const sgn = i % 2 === 0 ? 1 : -1;
      if (s === 0) {
        idle[b.name] = { rotation: [0, 0, `math.sin(q.anim_time * 60) * 3 * ${sgn}`] };
        fly[b.name] = { rotation: [0, 0, `math.sin(q.anim_time * 240) * 38 * ${sgn}`] };
        attack[b.name] = { rotation: { "0.0": [0, 0, 0], "0.15": [0, 0, -30 * sgn], "0.4": [0, 0, 0] } };
      } else {
        // siku menyusul bahu (follow-through), sayap menekuk saat mengayun ke atas
        idle[b.name] = { rotation: [0, 0, `math.sin(q.anim_time * 60 - 40) * 2 * ${sgn}`] };
        fly[b.name] = { rotation: [0, `math.sin(q.anim_time * 240 - 50) * 6 * ${sgn}`, `math.sin(q.anim_time * 240 - 50) * 24 * ${sgn}`] };
      }
    } else if (kind === "wingf") {
      // jari membuka-menutup sedikit, selaput ikut terlihat menegang
      fly[b.name] = { rotation: [0, `math.sin(q.anim_time * 240 - 90) * ${(3 + s * 2) * (i % 2 === 0 ? 1 : -1)}`, 0] };
    }
  }
  // makhluk tanpa kepala/rahang (kraken, slime): serangan dasar = badan menerjang ke depan, bukan animasi kosong
  if (!Object.keys(attack).length && bones.some((b) => b.name === "body"))
    attack.body = { rotation: { "0.0": [0, 0, 0], "0.12": [-10, 0, 0], "0.26": [14, 0, 0], "0.5": [0, 0, 0] }, position: { "0.0": [0, 0, 0], "0.26": [0, 0, -2], "0.5": [0, 0, 0] } };
  const extra = attackSet(bones, breath);
  // Langkah digerakkan JARAK tempuh, bukan waktu (pola animation.quadruped.walk vanilla:
  // anim_time_update = q.modified_distance_moved, 38.17°/satuan untuk kaki 12 px). Kaki tidak "meluncur"
  // di kecepatan berapa pun; kaki panjang melangkah lebih jarang. 400°/dtk lama dipetakan ke 38.17 x (12/kaki).
  const legLen = bones.filter((b) => /^leg\d+_\d+$/.test(b.name) && b.name.startsWith("leg0_")).reduce((a, b) => a + (b.cubes.find((c) => c.role === "leg")?.size[1] ?? 0), 0) || 12;
  const f = (38.17 / 400) * (12 / clamp(legLen, 4, 48));
  const byDist = (v) => (typeof v === "string" ? v.replace(/q\.anim_time \* ([0-9.]+)/g, (_, n) => `q.anim_time * ${+(Number(n) * f).toFixed(3)}`) : v);
  const walkDist = Object.fromEntries(
    Object.entries(walk).map(([k, ch]) => [k, Object.fromEntries(Object.entries(ch).map(([t, arr]) => [t, Array.isArray(arr) ? arr.map(byDist) : arr]))]),
  );
  return {
    format_version: "1.8.0",
    animations: {
      [`animation.${id}.idle`]: { loop: true, bones: idle },
      [`animation.${id}.walk`]: { loop: true, anim_time_update: "q.modified_distance_moved", bones: walkDist },
      [`animation.${id}.attack`]: { animation_length: 0.5, bones: attack },
      ...Object.fromEntries(Object.entries(extra).map(([k, v]) => [`animation.${id}.attack_${k}`, v])),
      ...(bones.some((b) => b.name.startsWith("wing")) ? { [`animation.${id}.fly`]: { loop: true, bones: fly } } : {}),
    },
  };
}

/**
 * Variasi serangan sesuai bagian tubuh yang ada (bukan pajangan): cakar, sabet ekor, hentak, kepak sayap,
 * tentakel, sambar lengan, dan semburan. Keyframe dalam detik; sudut derajat, ditambahkan ke pose dasar.
 * Di game dipilih acak oleh animation controller tiap kali mob menyerang.
 */
function attackSet(bones, breath) {
  const has = (re) => bones.filter((b) => re.test(b.name)).map((b) => b.name);
  const legs0 = has(/^leg\d+_0$/);
  const legs1 = has(/^leg\d+_1$/);
  const tail = has(/^tail0_\d+$/);
  const necks = has(/^neck0_\d+$/);
  const wings0 = has(/^wing\d+_0$/);
  const wings1 = has(/^wing\d+_1$/);
  const arms0 = has(/^arm\d+_0$/);
  const tents = has(/^tent\d+_\d+$/);
  const heads = has(/^head\d+$/);
  const jaws = has(/^jaw\d+$/);
  const segOf = (n) => Number(n.match(/_(\d+)$/)?.[1] ?? 0);
  const idxOf = (n) => Number(n.match(/^[a-z]+(\d+)/)?.[1] ?? 0);
  const K = (frames) => Object.fromEntries(frames.map(([t, v]) => [t.toFixed(2), v]));
  const out = {};

  // cakar: kaki/lengan depan kanan terangkat lalu menyabet ke bawah-dalam, badan condong
  const front = arms0.length ? arms0.slice(0, 1) : legs0.filter((n) => idxOf(n) === 1);
  if (front.length) {
    const b = {};
    b.body = { rotation: K([[0, [0, 0, 0]], [0.25, [-8, -6, 0]], [0.45, [6, 4, 0]], [0.8, [0, 0, 0]]]) };
    for (const n of front) b[n] = { rotation: K([[0, [0, 0, 0]], [0.25, [-95, 0, -20]], [0.42, [35, 0, 10]], [0.55, [25, 0, 5]], [0.8, [0, 0, 0]]]) };
    for (const n of legs1.filter((m) => idxOf(m) === 1)) b[n] = { rotation: K([[0, [0, 0, 0]], [0.25, [40, 0, 0]], [0.45, [-10, 0, 0]], [0.8, [0, 0, 0]]]) };
    if (necks.length) b[necks[0]] = { rotation: K([[0, [0, 0, 0]], [0.25, [0, -12, 0]], [0.45, [6, 8, 0]], [0.8, [0, 0, 0]]]) };
    out.claw = { animation_length: 0.8, bones: b };
  }
  // sabet ekor: badan berputar, ekor menyapu besar dengan rambatan (ujung paling telat & paling jauh)
  if (tail.length >= 3) {
    const b = { body: { rotation: K([[0, [0, 0, 0]], [0.3, [0, 25, 0]], [0.55, [0, -40, 0]], [0.75, [0, -30, 0]], [1.1, [0, 0, 0]]]) } };
    // Sudut per ruas DIJUMLAH sepanjang rantai (tiap ruas anak ruas sebelumnya). Total puncak dibatasi ~120°
    // supaya ekor 12 ruas menyabet, bukan melingkar jadi gulungan.
    const sumT = tail.reduce((a, n) => a + 6 + segOf(n) * 2.2, 0);
    const kT = Math.min(1, 120 / (1.4 * sumT));
    for (const n of tail) {
      const s = segOf(n);
      const dl = s * 0.025;
      const a = +((6 + s * 2.2) * kT).toFixed(1);
      b[n] = { rotation: K([[0, [0, 0, 0]], [0.3 + dl, [0, -a, 0]], [0.55 + dl, [-3, a * 1.4, 0]], [0.8 + dl, [0, a * 0.5, 0]], [1.1, [0, 0, 0]]]) };
    }
    out.tail = { animation_length: 1.1, bones: b };
  }
  // hentak: badan bangkit (kaki depan terangkat) lalu menghantam tanah
  if (legs0.length >= 4) {
    const b = { body: { position: K([[0, [0, 0, 0]], [0.4, [0, 4, 2]], [0.55, [0, -1.5, -1]], [0.7, [0, 0, 0]], [1.0, [0, 0, 0]]]), rotation: K([[0, [0, 0, 0]], [0.4, [-22, 0, 0]], [0.55, [6, 0, 0]], [1.0, [0, 0, 0]]]) } };
    for (const n of legs0.filter((m) => idxOf(m) < 2)) b[n] = { rotation: K([[0, [0, 0, 0]], [0.4, [-50, 0, 0]], [0.55, [10, 0, 0]], [1.0, [0, 0, 0]]]) };
    const kN = Math.min(1, 3 / Math.max(1, necks.length)); // total leher ≈ 3 ruas x sudut asal
    for (const n of necks) b[n] = { rotation: K([[0, [0, 0, 0]], [0.4, [-6 * kN, 0, 0]], [0.55, [10 * kN, 0, 0]], [1.0, [0, 0, 0]]]) };
    out.stomp = { animation_length: 1.0, bones: b };
  }
  // kepak sayap: sayap diangkat lalu dihempaskan ke depan (angin), badan sedikit terangkat
  if (wings0.length) {
    const b = { body: { position: K([[0, [0, 0, 0]], [0.35, [0, 2, 0]], [0.6, [0, 0.5, 0]], [0.9, [0, 0, 0]]]) } };
    for (const n of wings0) {
      const sg = idxOf(n) % 2 === 0 ? 1 : -1;
      b[n] = { rotation: K([[0, [0, 0, 0]], [0.35, [0, -25 * sg, 55 * sg]], [0.55, [0, 35 * sg, -30 * sg]], [0.9, [0, 0, 0]]]) };
    }
    for (const n of wings1) {
      const sg = idxOf(n) % 2 === 0 ? 1 : -1;
      b[n] = { rotation: K([[0, [0, 0, 0]], [0.4, [0, -10 * sg, 25 * sg]], [0.6, [0, 20 * sg, -25 * sg]], [0.9, [0, 0, 0]]]) };
    }
    out.wing = { animation_length: 0.9, bones: b };
  }
  // tentakel: semua tentakel ditarik lalu dicambukkan bergantian
  if (tents.length) {
    const b = {};
    const segsT = Math.max(1, ...tents.map(segOf)) + 1;
    const sumC = Array.from({ length: segsT }, (_, s) => 30 + s * 8).reduce((a, b) => a + b, 0);
    const kC = Math.min(1, 110 / sumC); // satu tentakel melengkung paling banyak ~110°
    for (const n of tents) {
      const s = segOf(n);
      const i = idxOf(n);
      const dl = s * 0.04 + (i % 3) * 0.05;
      b[n] = { rotation: K([[0, [0, 0, 0]], [0.25 + dl, [+((-25 - s * 6) * kC).toFixed(1), 0, 0]], [0.5 + dl, [+((30 + s * 8) * kC).toFixed(1), 0, (i % 2 ? 1 : -1) * 10 * kC]], [1.0, [0, 0, 0]]]) };
    }
    out.tentacle = { animation_length: 1.0, bones: b };
  }
  // semburan: kepala ditarik ke belakang (menghirup), lalu maju, rahang terbuka lebar, menyapu kiri-kanan
  if (breath && heads.length) {
    const b = {};
    necks.forEach((n) => {
      const s = segOf(n);
      // dibagi rata ke semua ruas: total tarik ≈ -35°, tunduk ≈ +18°, sapuan kiri-kanan ≈ ±30°
      const kB = Math.min(1, 3 / Math.max(1, necks.length));
      const f = (v) => +(v * kB).toFixed(1);
      b[n] = { rotation: K([[0, [0, 0, 0]], [0.5, [f(-10 - s), 0, 0]], [0.8, [f(6), 0, 0]], [1.4, [f(6), f(-10), 0]], [2.0, [f(6), f(10), 0]], [2.4, [f(4), 0, 0]], [2.8, [0, 0, 0]]]) };
    });
    for (const n of heads) b[n] = { rotation: K([[0, [0, 0, 0]], [0.5, [-25, 0, 0]], [0.8, [10, 0, 0]], [2.4, [10, 0, 0]], [2.8, [0, 0, 0]]]) };
    for (const n of jaws) b[n] = { rotation: K([[0, [0, 0, 0]], [0.5, [8, 0, 0]], [0.8, [35, 0, 0]], [2.4, [35, 0, 0]], [2.8, [0, 0, 0]]]) };
    b.body = { rotation: K([[0, [0, 0, 0]], [0.5, [-5, 0, 0]], [0.8, [3, 0, 0]], [2.8, [0, 0, 0]]]) };
    const loc = heads.map((h) => `mouth${idxOf(h)}`);
    // 0,35 dtk: energi terhisap ke mulut; 0,8 dtk: arus + kepingan + kilau keluar bersamaan
    out.breath = {
      animation_length: 2.8,
      bones: b,
      particle_effects: {
        "0.35": loc.map((l) => ({ effect: "breath_in", locator: l })),
        "0.8": loc.flatMap((l) => ["breath", "breath_b", "breath_c"].map((effect) => ({ effect, locator: l }))),
      },
    };
  }
  return out;
}

// ---------------- hasil akhir ----------------

/**
 * Bangun semua file model.
 * @returns {{errors: string[], warnings: string[], geo?: object, anim?: object, png?: Uint8Array, stats?: object}}
 */
export function buildModel(spec) {
  const errors = [];
  const warnings = [];
  if (!ID_RE.test(spec.id ?? "")) errors.push("ID model wajib diisi, hanya huruf kecil, angka, dan _.");
  for (const k of ["main", "second", "accent", "eye"]) if (!isHex(spec[k])) errors.push(`Warna ${k} harus format #rrggbb.`);
  if (errors.length) return { errors, warnings };
  const { bones } = assemble(spec);
  const cubes = bones.flatMap((b) => b.cubes);
  if (!cubes.length) return { errors: ["Model tidak punya kubus."], warnings };
  let uv;
  try {
    uv = packUv(cubes);
  } catch (e) {
    return { errors: [String(e.message ?? e)], warnings };
  }
  if (uv.W > 512 || uv.H > 512) warnings.push(`Tekstur ${uv.W}×${uv.H} px: besar. Model raksasa sebaiknya dibuat kecil lalu diperbesar lewat Skala di form mob.`);
  if (cubes.length > 400) warnings.push(`${cubes.length} kubus: bisa berat kalau mob ini muncul banyak sekaligus.`);
  const tex = paint(cubes, uv, spec);
  let ci = 0;
  const geoId = `geometry.mineadd.${spec.id}`;
  const geo = {
    format_version: "1.12.0",
    "minecraft:geometry": [
      {
        description: {
          identifier: geoId,
          texture_width: uv.W,
          texture_height: uv.H,
          visible_bounds_width: Math.ceil(Math.max(2, ...cubes.map((c) => Math.abs(c.origin[0]) + c.size[0])) / 8) + 1,
          visible_bounds_height: Math.ceil(Math.max(...cubes.map((c) => c.origin[1] + c.size[1])) / 16) + 1,
          visible_bounds_offset: [0, 1, 0],
        },
        bones: bones.map((b) => {
          const out = { name: b.name, pivot: b.pivot };
          if (b.parent) out.parent = b.parent;
          if (b.rot) out.rotation = b.rot;
          if (b.locators) out.locators = b.locators;
          if (b.cubes.length) {
            out.cubes = b.cubes.map((c) => {
              const [u, v] = uv.pos.get(ci++);
              if (c.mask) {
                // bidang tipis: hanya sisi atas & bawah (sisi setebal 0 tidak digambar, jadi tidak ada garis aneh)
                const [w, , d] = c.size;
                return { origin: c.origin, size: c.size, uv: { up: { uv: [u + d, v + d], uv_size: [w, -d] }, down: { uv: [u + d + w + 1, v], uv_size: [w, d] } } };
              }
              const out = { origin: c.origin, size: c.size, uv: [u, v] };
              if (c.inflate) out.inflate = c.inflate; // pelat zirah sedikit mengembang = tidak z-fighting dengan badan
              return out;
            });
          }
          return out;
        }),
      },
    ],
  };
  return {
    errors,
    warnings,
    geo,
    geoId,
    anim: animations(spec.id, bones, BREATHS[spec.breath] && spec.breath !== "none" ? spec.breath : ""),
    breath: BREATHS[spec.breath] && spec.breath !== "none" ? spec.breath : "",
    png: tex.previewPng ?? tex.png, // pratinjau: piksel menyala tampil penuh
    gamePng: tex.png, // untuk game: piksel menyala ber-alpha kecil (entity_emissive_alpha)
    glow: tex.glow,
    stats: { cubes: cubes.length, bones: bones.length, texture: `${uv.W}×${uv.H}` },
  };
}

/** Untuk generator lain: hasil model dalam bentuk yang diterima visualFiles. */
export function modelAsUpload(spec) {
  const m = buildModel(spec);
  if (m.errors.length) return { errors: m.errors, warnings: m.warnings };
  return {
    errors: [],
    warnings: m.warnings,
    geoFile: { name: `${spec.id}.geo.json`, text: json(m.geo) },
    animFile: { name: `${spec.id}.animation.json`, text: json(m.anim) },
    textureBytes: m.gamePng,
    glow: m.glow,
    breath: m.breath,
  };
}

/**
 * Generator jenis "models". Model tidak diekspor sendiri: file-nya ikut mob/NPC yang memakainya
 * (supaya identifier geometry tidak dobel). Di sini cuma validasi + info.
 */
export function generateModel(input) {
  const spec = { ...MODEL_DEFAULTS, ...input };
  const m = buildModel(spec);
  if (m.errors.length) return { files: [], snippets: [], errors: m.errors, warnings: m.warnings };
  return {
    files: [],
    snippets: [],
    errors: [],
    warnings: [...m.warnings, `Info: ${m.stats.cubes} kubus, ${m.stats.bones} bone, tekstur ${m.stats.texture}. Pakai di form Mob/NPC: Model → "Dari generator model".`],
  };
}

const shade = (hex, k) =>
  "#" + [1, 3, 5].map((i) => Math.max(0, Math.min(255, Math.round(parseInt(hex.slice(i, i + 2), 16) * k))).toString(16).padStart(2, "0")).join("");

/**
 * Model otomatis untuk mob/NPC yang belum punya model sendiri: dari template + warna spawn egg.
 * Bos/minibos otomatis memakai detail tinggi.
 */
// Variasi bentuk supaya tiap makhluk tidak "template". Ciri diambil dari checklist desain naga
// (Dragon's Pen) + tips desain makhluk (CreativeBloq: siluet jelas, pinjam ciri hewan nyata,
// ubah proporsi kepala/badan, tukar bahan/ciri). "acak" = dipilih tetap dari ID: makhluk berbeda
// bentuknya beda, makhluk yang sama tidak berubah tiap dibuka.
export const SHAPE_OPTIONS = {
  build: {
    label: "Bentuk badan",
    opts: {
      sedang: "Sedang", ramping: "Ramping / kaki panjang", kekar: "Kekar & berat", ular: "Panjang seperti ular (naga)",
      panjang: "Badan panjang kaki pendek (musang)", raksasa: "Lengan panjang bungkuk (gorila/ogre)", pendek: "Pendek gempal (kurcaci)",
      menara: "Tinggi menjulang", gemuk: "Gemuk / perut besar", kaki_panjang: "Kaki/tentakel sangat panjang",
      pipih: "Pipih melebar", sayap_lebar: "Sayap sangat lebar (elang)",
    },
  },
  head: {
    label: "Bentuk kepala",
    opts: { sedang: "Sedang", runcing: "Runcing, moncong panjang", lebar: "Lebar & kotak", tumpul: "Pendek & tumpul", besar: "Besar", kecil: "Kecil", tinggi: "Tinggi lonjong", moncong: "Bermoncong (serigala/paruh)" },
  },
  horn: {
    label: "Jenis tanduk",
    opts: { tidak: "Tanpa tanduk", belakang: "Melengkung ke belakang", domba: "Melingkar (domba)", banteng: "Ke samping lalu depan (banteng)", rusa: "Bercabang (rusa)", mahkota: "Mahkota duri", lurus: "Lurus ke belakang (kambing)", cula: "Satu cula di tengah", iblis: "Tanduk iblis pendek" },
  },
  ears: { label: "Telinga", opts: { tidak: "Tanpa telinga", runcing: "Runcing (rubah/elf)", panjang: "Panjang (kelinci)", lebar: "Lebar pendek (beruang)" } },
  spine: { label: "Punggung", opts: { tidak: "Polos", duri: "Deret duri", sirip: "Sirip tipis menyambung", surai: "Surai", lempeng: "Lempeng bertingkat" } },
  tail: { label: "Ekor", opts: { bawaan: "Bawaan template", tidak: "Tanpa ekor", pendek: "Pendek", panjang: "Panjang", lebat: "Tebal / lebat" } },
  tailTip: { label: "Ujung ekor", opts: { sekop: "Sekop", gada: "Gada berduri", bilah: "Bilah tegak", duri: "Kipas duri", sirip: "Sirip lebar", runcing: "Runcing saja" } },
};
export const SHAPE_FIELDS = { build: "autoBuild", head: "autoHead", horn: "autoHorn", ears: "autoEars", spine: "autoSpine", tail: "autoTail", tailTip: "autoTailTip" };

// ciri yang masuk akal per template (nilai ganda = lebih sering terpilih saat acak)
const NAGA_SHAPES = {
  build: ["sedang", "ramping", "kekar", "ular"],
  head: ["sedang", "runcing", "lebar", "tumpul"],
  horn: ["belakang", "domba", "banteng", "rusa", "mahkota", "lurus"],
  spine: ["duri", "sirip", "surai", "lempeng"],
  tailTip: ["sekop", "gada", "bilah", "duri", "sirip", "runcing"],
};
export const TEMPLATE_SHAPES = {
  naga: NAGA_SHAPES,
  naga_zirah: NAGA_SHAPES,
  hydra: { ...NAGA_SHAPES, build: ["sedang", "kekar", "ramping"] },
  humanoid: {
    build: ["sedang", "ramping", "kekar", "raksasa", "pendek"],
    head: ["sedang", "besar", "kecil", "tinggi"],
    horn: ["tidak", "tidak", "tidak", "iblis", "domba", "banteng", "cula", "mahkota"],
    ears: ["tidak", "tidak", "runcing", "panjang", "lebar"],
    spine: ["tidak", "tidak", "duri"],
  },
  hewan: {
    build: ["sedang", "ramping", "kekar", "panjang"],
    head: ["sedang", "moncong", "moncong", "besar", "kecil"],
    horn: ["tidak", "tidak", "tidak", "rusa", "banteng", "cula", "domba"],
    ears: ["runcing", "runcing", "panjang", "lebar", "tidak"],
    spine: ["tidak", "tidak", "surai", "duri", "lempeng"],
    tail: ["panjang", "pendek", "lebat"],
  },
  golem: {
    build: ["sedang", "raksasa", "menara", "kekar"],
    head: ["sedang", "kecil", "besar", "tinggi"],
    horn: ["tidak", "tidak", "cula", "banteng", "mahkota"],
    spine: ["duri", "tidak"],
  },
  laba: {
    build: ["sedang", "kaki_panjang", "gemuk", "ramping"],
    head: ["sedang", "besar", "kecil"],
    horn: ["tidak", "tidak", "cula", "mahkota"],
    spine: ["tidak", "duri"],
  },
  terbang: {
    build: ["sedang", "sayap_lebar", "kekar", "ramping"],
    head: ["sedang", "besar", "kecil", "moncong"],
    horn: ["tidak", "tidak", "iblis", "cula"],
    ears: ["tidak", "runcing", "lebar"],
    tail: ["pendek", "panjang", "lebat"],
  },
  slime: { build: ["sedang", "pipih", "menara", "gemuk"], horn: ["tidak", "tidak", "tidak", "cula", "iblis"] },
  tentakel: { build: ["sedang", "gemuk", "ramping", "kaki_panjang"], horn: ["tidak", "tidak", "mahkota", "cula"] },
  kraken: { build: ["sedang", "gemuk", "ramping", "kaki_panjang"], horn: ["tidak", "tidak", "mahkota"] },
};

function strHash(t) {
  let h = 2166136261;
  for (const ch of String(t)) h = Math.imul(h ^ ch.charCodeAt(0), 16777619) >>> 0;
  // pengaduk akhir (murmur3 fmix32): bit bawah FNV kurang acak untuk "mod 4"
  h ^= h >>> 16; h = Math.imul(h, 0x85ebca6b) >>> 0;
  h ^= h >>> 13; h = Math.imul(h, 0xc2b2ae35) >>> 0;
  h ^= h >>> 16;
  return h >>> 0;
}

/** Pilih variasi: nilai dari entri kalau ada, selain itu tetap-acak dari ID, hanya dari ciri yang cocok untuk templatenya. */
export function pickShape(n, template = n.autoTemplate || "naga") {
  const allowed = TEMPLATE_SHAPES[template] ?? {};
  const out = {};
  for (const [k, def] of Object.entries(SHAPE_OPTIONS)) {
    const v = n[SHAPE_FIELDS[k]];
    if (def.opts[v]) out[k] = v;
    else if (allowed[k]) out[k] = allowed[k][strHash(`${n.id || n.name || "x"}:${k}`) % allowed[k].length];
  }
  return out;
}

/** Terapkan variasi ke ukuran & daftar bagian (dipakai mob/NPC otomatis). */
export function applyShape(spec, shape) {
  const P2 = (t) => spec.parts.find((p) => p.type === t);
  const mul = (o, k, f, min = 1) => o && (o[k] = Math.max(min, Math.round(o[k] * f)));
  const scale = (o, f, keys = ["w", "h", "d"]) => o && keys.forEach((k) => mul(o, k, f));
  const b = spec.body, neck = P2("leher"), leg = P2("kaki"), arm = P2("tangan"), head = P2("kepala"), sn = P2("moncong");
  const side = P2("kaki_samping"), tent = P2("tentakel"), wing = P2("sayap"), mantle = P2("mantel");
  let tail = P2("ekor");
  switch (shape.build) {
    case "ramping":
      mul(b, "w", 0.8, 2); mul(b, "h", 0.85, 2); mul(b, "d", 1.05, 2);
      if (neck) neck.seg = Math.min(12, neck.seg + 2), mul(neck, "w", 0.85, 2), mul(neck, "h", 0.85, 2);
      if (leg) mul(leg, "w", 0.8), mul(leg, "h", 1.25);
      if (arm) mul(arm, "w", 0.8), mul(arm, "h", 1.1);
      if (side) mul(side, "w", 0.7), mul(side, "d", 1.2);
      if (tent) mul(tent, "w", 0.75), mul(tent, "h", 1.2);
      break;
    case "kekar":
      mul(b, "w", 1.3, 2); mul(b, "h", 1.15, 2); mul(b, "d", b.upright ? 1.2 : 0.85, 2);
      if (neck) neck.seg = Math.max(2, neck.seg - 3), mul(neck, "w", 1.25, 2), mul(neck, "h", 1.25, 2);
      if (leg) mul(leg, "w", 1.3), mul(leg, "h", 0.9);
      if (arm) mul(arm, "w", 1.35), mul(arm, "d", 1.3);
      if (head) mul(head, "w", 1.15);
      if (wing) mul(wing, "w", 0.85);
      break;
    case "ular":
      mul(b, "w", 0.75, 2); mul(b, "h", 0.7, 2); mul(b, "d", 1.3, 2);
      if (neck) neck.seg = Math.min(12, neck.seg + 3), mul(neck, "w", 0.85, 2), mul(neck, "h", 0.85, 2);
      if (tail) tail.seg = 12;
      if (leg) mul(leg, "h", 0.65), mul(leg, "w", 0.8);
      break;
    case "panjang": // musang/berang-berang
      mul(b, "d", 1.45, 2); mul(b, "h", 0.8, 2); mul(b, "w", 0.85, 2);
      if (leg) mul(leg, "h", 0.6);
      if (tail) tail.seg = Math.max(tail.seg, 5);
      break;
    case "raksasa": // ogre/gorila: lengan menjuntai, kaki pendek, kepala kecil
      mul(b, "w", 1.25, 2); mul(b, "h", 0.95, 2); mul(b, "d", 1.3, 2);
      if (arm) mul(arm, "h", 1.55), mul(arm, "w", 1.3), mul(arm, "d", 1.3);
      if (leg) mul(leg, "h", 0.7), mul(leg, "w", 1.2);
      if (head) scale(head, 0.8);
      break;
    case "pendek": // kurcaci: gempal, kaki pendek, kepala relatif besar
      mul(b, "w", 1.2, 2); mul(b, "h", 0.75, 2); mul(b, "d", 1.4, 2);
      if (leg) mul(leg, "h", 0.55), mul(leg, "w", 1.1);
      if (arm) mul(arm, "h", 0.8), mul(arm, "w", 1.1);
      if (head) scale(head, 1.1);
      break;
    case "menara":
      mul(b, "h", 1.4, 2); mul(b, "w", 0.8, 2);
      if (leg) mul(leg, "h", 1.2);
      if (arm) mul(arm, "h", 1.25);
      if (head) scale(head, 0.85);
      break;
    case "gemuk":
      mul(b, "w", 1.3, 2); mul(b, "h", 1.25, 2); mul(b, "d", 1.2, 2);
      if (side) mul(side, "w", 1.3), mul(side, "d", 0.8);
      if (tent) mul(tent, "w", 1.25), mul(tent, "h", 0.85);
      if (mantle) scale(mantle, 1.15);
      break;
    case "kaki_panjang":
      if (side) mul(side, "d", 1.8), mul(side, "w", 0.6), mul(b, "h", 0.85, 2);
      if (tent) tent.seg = Math.min(12, tent.seg + 3), mul(tent, "w", 0.8);
      if (mantle) mul(mantle, "h", 1.3);
      break;
    case "pipih":
      mul(b, "h", 0.5, 2); mul(b, "w", 1.3, 2); mul(b, "d", 1.3, 2);
      break;
    case "sayap_lebar":
      if (wing) mul(wing, "w", 1.7), mul(wing, "d", 1.15);
      if (tail) mul(tail, "w", 1.3);
      break;
  }
  if (head && sn) {
    if (shape.head === "runcing") { mul(sn, "d", 1.35); mul(sn, "w", 0.75, 2); mul(head, "h", 0.9, 3); }
    else if (shape.head === "lebar") { mul(head, "w", 1.25); mul(sn, "w", 1.3, 2); mul(sn, "d", 0.75); mul(sn, "h", 1.25); }
    else if (shape.head === "tumpul") { mul(sn, "d", 0.55); mul(sn, "h", 1.4); mul(head, "h", 1.1); }
  } else if (head) {
    if (shape.head === "besar") scale(head, 1.25);
    else if (shape.head === "kecil") scale(head, 0.75);
    else if (shape.head === "tinggi") mul(head, "h", 1.35), mul(head, "w", 0.85);
    else if (shape.head === "lebar") mul(head, "w", 1.3), mul(head, "h", 0.85);
    else if (shape.head === "moncong") {
      // moncong serigala / paruh: gigi + lubang hidung ikut dari perakitan moncong
      spec.parts.push(P("moncong", 1, Math.max(2, Math.round(head.w * 0.55)), Math.max(2, Math.round(head.h * 0.45)), Math.max(2, Math.round(head.d * 0.6))));
    }
  }
  // tanduk: tambah bagian kalau template belum punya, buang kalau "tidak"
  if (shape.horn === "tidak") spec.parts = spec.parts.filter((p) => p.type !== "tanduk");
  else if (shape.horn && !P2("tanduk")) {
    const hw = head ? head.w : b.w;
    const hh = head ? head.h : b.h;
    spec.parts.push(P("tanduk", shape.horn === "cula" ? 1 : 2, Math.max(1, Math.round(hw / 5)), Math.max(2, Math.round(hh / 3)), Math.max(1, Math.round(hw / 5)), 2, "accent"));
  }
  if (shape.horn === "cula") { const t = spec.parts.find((p) => p.type === "tanduk"); if (t) t.count = 1, t.w = Math.max(t.w, 2); }
  // punggung
  if (shape.spine === "tidak") spec.parts = spec.parts.filter((p) => p.type !== "duri");
  else if (shape.spine && !P2("duri")) {
    const len = b.upright ? b.h : b.d;
    spec.parts.push(P("duri", Math.max(3, Math.round(len / 5)), 2, shape.spine === "surai" ? 2 : 3, 2, 1, "accent"));
  }
  // ekor
  if (shape.tail && shape.tail !== "bawaan") {
    spec.parts = spec.parts.filter((p) => p.type !== "ekor");
    tail = null;
    const base = Math.max(2, Math.round(Math.min(b.w, b.h) / 4));
    if (shape.tail === "pendek") spec.parts.push(P("ekor", 1, base, base, 2, 1));
    else if (shape.tail === "panjang") spec.parts.push(P("ekor", 1, Math.max(1, base - 1), Math.max(1, base - 1), 4, 6));
    else if (shape.tail === "lebat") spec.parts.push(P("ekor", 1, Math.round(base * 1.5), Math.round(base * 1.5), 4, 2, "second")); // ekor rubah: tebal tapi pendek
  }
  spec.hornStyle = shape.horn && shape.horn !== "tidak" ? shape.horn : spec.hornStyle;
  spec.spineStyle = shape.spine;
  spec.tailTip = shape.tailTip;
  spec.ears = shape.ears && shape.ears !== "tidak" ? shape.ears : undefined;
  return spec;
}

export function autoModelSpec(n) {
  const base = /^#[0-9a-fA-F]{6}$/.test(n.eggBase ?? "") ? n.eggBase : MODEL_DEFAULTS.main;
  const over = /^#[0-9a-fA-F]{6}$/.test(n.eggOverlay ?? "") ? n.eggOverlay : MODEL_DEFAULTS.accent;
  const detail = n.autoDetail || (n.rank === "bos" ? "bos" : n.rank === "minibos" || n.rank === "elit" ? "tinggi" : "biasa");
  const spec = { ...structuredClone(MODEL_DEFAULTS), id: `auto_${n.id || "x"}`, name: n.name || "", main: base, second: shade(base, 0.7), accent: over, detail, seed: n.autoSeed ?? 1 };
  if (n.autoPattern && PATTERNS[n.autoPattern]) spec.pattern = n.autoPattern;
  if (GLOW_PATTERNS[n.autoGlowPattern]) spec.glowPattern = n.autoGlowPattern;
  if (isHex(n.autoGlow)) spec.glow = n.autoGlow;
  if (BREATHS[n.autoBreath]) spec.breath = n.autoBreath;
  applyTemplate(spec, TEMPLATES[n.autoTemplate] ? n.autoTemplate : "humanoid");
  applyShape(spec, pickShape(n, TEMPLATES[n.autoTemplate] ? n.autoTemplate : "humanoid"));
  // hiasan / bagian tambahan dari form mob (mis. kristal es di ekor) ditambahkan ke bagian template
  if (Array.isArray(n.autoParts)) spec.parts.push(...structuredClone(n.autoParts.filter((p) => p && PART_TYPES[p.type])));
  return spec;
}
