// Generator model kotak-kotak ala Minecraft, dirakit dari bagian (badan + kepala, leher, kaki, ...).
// Aturan dari Zero: HANYA kubus, tekstur piksel, tidak ada bentuk bulat/mulus.
// Output: .geo.json (1.12.0), .animation.json (idle/walk/attack), tekstur PNG (box UV).
import { ID_RE, clamp, isHex, json, num } from "../util.js";
import { encodePng } from "./png.js";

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
  duri: "Duri punggung",
  mata: "Mata (di tiap kepala)",
};
export const PATTERNS = { polos: "Polos", sisik: "Sisik", bulu: "Bulu", batu: "Batu", kristal: "Kristal", garis: "Garis" };
export const DETAILS = { biasa: "Biasa", tinggi: "Tinggi", bos: "Bos (paling detail)" };
const COLORS = ["main", "second", "accent"];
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
    body: { w: 10, h: 8, d: 16, upright: false },
    parts: [P("kepala", 1, 8, 7, 8), P("kaki", 4, 3, 8, 3, 1, "second"), P("ekor", 1, 2, 2, 5, 3), P("mata", 2, 1, 1, 1, 1, "accent")],
  },
  naga: {
    // Proporsi mengikuti naga besar Minecraft (badan panjang, kepala besar bermoncong panjang,
    // sayap sangat lebar, kaki belakang lebih besar dari depan, ekor panjang) tapi dirakit sendiri.
    label: "Naga bersayap",
    body: { w: 12, h: 12, d: 32, upright: false },
    parts: [
      P("leher", 1, 6, 6, 6, 5),
      P("kepala", 1, 10, 9, 10),
      P("moncong", 1, 8, 4, 10),
      P("kaki", 4, 5, 10, 5, 2, "second"),
      P("sayap", 2, 30, 1, 28, 2, "second"),
      P("ekor", 1, 6, 6, 6, 10),
      P("tanduk", 2, 2, 3, 2, 3, "accent"),
      P("mata", 1, 2, 2, 1, 1, "accent"),
      P("duri", 4, 2, 5, 8, 1, "accent"),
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
  eye: "#ff3b3b",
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
    color: COLORS.includes(p.color) ? p.color : "main",
  }));
  const get = (t) => parts.find((p) => p.type === t && p.count > 0);
  const bones = [];
  const bone = (name, parent, pivot, rot) => {
    const b = { name, parent, pivot: pivot.map(r), cubes: [] };
    if (rot) b.rot = rot;
    bones.push(b);
    return b;
  };
  const cube = (b, x, y, z, w, h, d, color, role = "") => {
    b.cubes.push({ origin: [r(x), r(y), r(z)], size: [sz(w), sz(h), sz(d)], color, role });
  };

  // tinggi kaki menentukan posisi badan
  const legs = get("kaki");
  const side = get("kaki_samping");
  const tent = get("tentakel");
  let lift = 0;
  if (legs) lift = legs.h * legs.seg;
  else if (side) lift = Math.max(2, side.h * 2);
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
          cube(b, x - legs.w / 2, 0, z - legs.d / 2 - 2, legs.w, 2, 2, legs.color, "foot");
          for (let t = 0; t < Math.max(2, Math.floor(legs.w / 2)); t++) cube(b, x - legs.w / 2 + t * 2, 0, z - legs.d / 2 - 3, 1, 1, 1, "tooth", "claw");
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
      const shin = bone(`side${i}_2`, knee.name, [fx, kneeY, fz]);
      cube(shin, sgn < 0 ? fx - t : fx, 0, fz - t / 2, t, kneeY + t, t, side.color, "leg");
      if (boss) cube(shin, sgn < 0 ? fx - t - 1 : fx, 0, fz - t / 2 - 1, t + 1, 1, t + 1, "accent", "claw");
    }
  }

  // ---------- tentakel ----------
  if (tent) {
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
        cube(b, x - nw / 2, y, z - necks.d / 2, nw, nh, necks.d, necks.color, "neck");
        if (hi) cube(b, x - nw / 2 + 1, y - 1, z - necks.d / 2, Math.max(1, nw - 2), 1, necks.d, "second", "belly");
        if (boss || get("duri")) cube(b, x - 0.5, y + nh, z - 1, 1, s % 2 === 0 ? 2 : 1, 2, "accent", "spike");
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
    if (snout) {
      // moncong panjang di depan kepala + rahang bawah + gigi + lubang hidung
      const sw = Math.min(snout.w, hw), sh = Math.min(snout.h, hh), sd = snout.d;
      const jh = Math.max(1, Math.floor(hh / 3));
      const sy = hy + jh;
      cube(hb, x - sw / 2, sy, hz - sd, sw, sh, sd, headP ? headP.color : "main", "snout");
      // rahang bawah = bone sendiri supaya bisa membuka saat menyerang
      const jb = bone(`jaw${i}`, hb.name, [x, sy, hz + hd * 0.6]);
      cube(jb, x - sw / 2 + 0.5, hy, hz - sd + 1, sw - 1, jh, sd + hd * 0.6 - 1, "second", "jaw");
      for (let t = 0; t < Math.max(2, Math.floor(sd / 2)); t++) {
        cube(hb, x - sw / 2, sy - 1, hz - sd + 1 + t * 2, 1, 1, 1, "tooth", "tooth");
        cube(hb, x + sw / 2 - 1, sy - 1, hz - sd + 1 + t * 2, 1, 1, 1, "tooth", "tooth");
        cube(jb, x - sw / 2 + 1, sy, hz - sd + 2 + t * 2, 1, 1, 1, "tooth", "tooth");
        cube(jb, x + sw / 2 - 2, sy, hz - sd + 2 + t * 2, 1, 1, 1, "tooth", "tooth");
      }
      cube(hb, x - sw / 2 + 1, sy + sh, hz - sd, 1, 1, 1, "second", "nostril");
      cube(hb, x + sw / 2 - 2, sy + sh, hz - sd, 1, 1, 1, "second", "nostril");
      if (hi) cube(hb, x - sw / 2, sy + sh, hz - sd + 2, sw, 1, Math.max(1, sd - 3), "main", "ridge");
    } else if (hi) {
      // rahang + gigi
      const jh = Math.max(1, Math.floor(hh / 3));
      cube(hb, x - hw / 2 + 1, hy - jh, hz - 1, Math.max(1, hw - 2), jh, Math.max(2, hd - 2), "second", "jaw");
      for (let t = 0; t < Math.max(1, Math.floor((hw - 2) / 2)); t++) cube(hb, x - hw / 2 + 1 + t * 2, hy - 1, hz - 1, 1, 1, 1, "tooth", "tooth");
    }
    if (boss || snout) cube(hb, x - hw / 2 - 0.5, hy + hh - 2, hz - 0.5, hw + 1, 1, 3, "accent", "brow");
    heads.push({ bone: hb, x, y: hy, z: hz, w: hw, h: hh, d: hd, snout: Boolean(snout) });
  }

  // kalau tidak ada kepala, mata/tanduk menempel di badan bagian depan
  const anchors = heads.length ? heads : [{ bone: B, x: 0, y: lift, z: upright ? bz : bz, w, h, d, body: true }];

  // ---------- mata ----------
  const eyes = get("mata");
  if (eyes) {
    anchors.forEach((a, hi2) => {
      if (a.snout) {
        // kepala naga: mata di sisi kiri-kanan, dekat depan atas
        for (const sg of [-1, 1]) {
          const ex = sg < 0 ? a.x - a.w / 2 - eyes.d : a.x + a.w / 2;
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
  const horns = get("tanduk");
  if (horns) {
    anchors.forEach((a, k) => {
      for (let i = 0; i < horns.count; i++) {
        const n = horns.count;
        let x = n === 1 ? a.x : a.x - a.w / 2 + horns.w / 2 + ((a.w - horns.w) * i) / (n - 1);
        let y = a.y + a.h;
        let z = a.snout ? a.z + a.d - horns.d : a.z + a.d / 2;
        const sgn = x < a.x ? -1 : x > a.x ? 1 : 0;
        let parent = a.bone.name;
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
        cube(b, x - tw / 2, y - th / 2, z, tw, th, tail.d, tail.color, "tail");
        if (boss || (get("duri") && s < tail.seg - 1)) cube(b, x - 0.5, y + th / 2, z + 1, 1, s % 2 === 0 ? 2 : 1, 2, "accent", "spike");
        if (hi && tail.seg >= 6 && s === tail.seg - 1) {
          // sirip ujung ekor (sekop)
          cube(b, x - 3, y - 0.5, z + 1, 6, 1, tail.d, "accent", "fin");
          cube(b, x - 2, y - 0.5, z + tail.d, 4, 1, 2, "accent", "fin");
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
        if (hi) cube(b, x0, y + wings.h, z, wings.w, 1, 1, "accent", "wingbone");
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
    const cw = 3; // lebar lajur selaput
    for (let i = 0; i < wp.count; i++) {
      const sgn = i % 2 === 0 ? -1 : 1;
      const pair = Math.floor(i / 2);
      const x0 = sgn * (w / 2);
      const y = top - 2 - pair * 2;
      const z0 = bz + d * 0.16 + pair * D * 0.5;
      const X = (u) => x0 + sgn * u;
      const shoulder = bone(`wing${i}_0`, "body", [x0, y, z0], [0, 0, sgn * -22]);
      const outer = bone(`wing${i}_1`, shoulder.name, [X(elbowU), y, z0], [0, 0, sgn * 14]);
      // selaput (lajur bertangga). Lajur dalam ikut bahu, lajur luar ikut siku.
      for (let u = 0; u < S; u += cw) {
        const r2 = vRange(u + cw / 2);
        if (!r2) continue;
        const [v0, v1] = r2;
        const len = Math.max(1, Math.round(v1 - v0));
        const xs = sgn < 0 ? X(u) - cw : X(u);
        cube(u + cw / 2 < elbowU ? shoulder : outer, xs, y, z0 + v0, cw, wp.h, len, wp.color, "membrane");
      }
      // lengan atas (tebal) dan lengan bawah
      const ua = 3;
      cube(shoulder, sgn < 0 ? X(elbowU) : x0, y, z0 - 0.08 * D * 0.5 - ua / 2, elbowU, ua, ua, "main", "wingbone");
      const fa = 2;
      cube(outer, sgn < 0 ? X(wristU) : X(elbowU), y + 0.5, z0 - 0.06 * D - fa / 2, wristU - elbowU, fa, fa, "main", "wingbone");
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
        const fb = bone(`wingf${i}_${k}`, outer.name, [px, y + 1, pz], [0, -sgn * ang, 0]);
        const th = k === 0 ? 2 : 1;
        cube(fb, sgn < 0 ? px - len : px, y + 1, pz - th / 2, len, th, th, "main", "finger");
      });
    }
  }

  // ---------- duri punggung ----------
  const spikes = get("duri");
  if (spikes) {
    const n = spikes.count + (boss ? 2 : 0);
    for (let i = 0; i < n; i++) {
      const zz = upright ? 0 : bz + ((d - spikes.d) * (i + 0.5)) / n;
      const yy = upright ? lift + ((h - spikes.d) * (i + 0.5)) / n : top;
      const sh = spikes.h + (boss && i % 2 === 0 ? 1 : 0);
      if (upright) cube(B, -spikes.w / 2, yy, -bz, spikes.w, spikes.d, sh, spikes.color, "spike");
      else cube(B, -spikes.w / 2, yy, zz, spikes.w, sh, spikes.d, spikes.color, "spike");
    }
  }

  return { bones, body, lift };
}

// ---------------- tekstur ----------------

function hexRgb(h) {
  const s = isHex(h) ? h : "#888888";
  return [1, 3, 5].map((i) => parseInt(s.slice(i, i + 2), 16));
}

function hash(x, y, seed) {
  let n = (x * 374761393 + y * 668265263 + seed * 1442695041) | 0;
  n = Math.imul(n ^ (n >>> 13), 1274126177);
  return ((n ^ (n >>> 16)) >>> 0) / 4294967295;
}

function packUv(cubes) {
  const items = cubes.map((c, i) => ({ i, w: 2 * (c.size[2] + c.size[0]), h: c.size[2] + c.size[1] }));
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
      pos.set(it.i, [x, y]);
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

/** Lukis tekstur box-UV: warna per bagian, sisi atas terang, bawah gelap, pola piksel. */
function paint(cubes, uv, spec) {
  const { W, H } = uv;
  const px = new Uint8Array(W * H * 4);
  const pal = { main: hexRgb(spec.main), second: hexRgb(spec.second), accent: hexRgb(spec.accent), eye: hexRgb(spec.eye), tooth: [236, 232, 214] };
  const seed = Math.round(num(spec.seed, 1));
  const hi = (spec.detail ?? "biasa") !== "biasa";
  const pattern = spec.pattern ?? "polos";
  cubes.forEach((c, ci) => {
    const [u0, v0] = uv.pos.get(ci);
    const [w, h, d] = c.size;
    const base = pal[c.color] ?? pal.main;
    const glow = c.color === "eye";
    const faces = [
      [u0 + d, v0, w, d, 1.18], // atas
      [u0 + d + w, v0, w, d, 0.68], // bawah
      [u0, v0 + d, d, h, 0.86], // samping
      [u0 + d, v0 + d, w, h, 1.0], // depan
      [u0 + d + w, v0 + d, d, h, 0.86], // samping
      [u0 + 2 * d + w, v0 + d, w, h, 0.94], // belakang
    ];
    for (const [fx, fy, fw, fh, shade] of faces) {
      for (let y = 0; y < fh; y++) {
        for (let x = 0; x < fw; x++) {
          const gx = fx + x;
          const gy = fy + y;
          if (gx >= W || gy >= H) continue;
          let k = shade;
          if (!glow) {
            const n = hash(gx, gy, seed);
            if (pattern === "polos") k *= 0.95 + n * 0.1;
            else if (pattern === "sisik") {
              const s = (x + (Math.floor(y / 2) % 2) * 2) % 4;
              k *= s === 0 ? 0.78 : s === 2 ? 1.08 : 0.95 + n * 0.06;
            } else if (pattern === "bulu") k *= 0.85 + hash(gx, 0, seed) * 0.15 + n * 0.08;
            else if (pattern === "batu") k *= 0.8 + hash(Math.floor(gx / 2), Math.floor(gy / 2), seed) * 0.3;
            else if (pattern === "kristal") k *= (x + y) % 5 === 0 ? 1.3 : 0.82 + n * 0.08;
            else if (pattern === "garis") k *= y % 3 === 0 ? 0.75 : 1 + n * 0.05;
            if (hi && c.role !== "membrane" && (x === 0 || y === 0 || x === fw - 1 || y === fh - 1) && fw > 2 && fh > 2) k *= 0.72;
            if (c.role === "membrane") k *= 0.92 + hash(Math.floor(gx / 3), gy, seed) * 0.12; // urat selaput halus
          } else {
            k = x === 0 && y === 0 ? 1.25 : 1.05;
          }
          const o = (gy * W + gx) * 4;
          px[o] = clamp(Math.round(base[0] * k), 0, 255);
          px[o + 1] = clamp(Math.round(base[1] * k), 0, 255);
          px[o + 2] = clamp(Math.round(base[2] * k), 0, 255);
          px[o + 3] = 255;
        }
      }
    }
  });
  return { W, H, png: encodePng(W, H, px) };
}

// ---------------- animasi (Molang, sudut dalam derajat) ----------------

function animations(id, bones) {
  const idle = {};
  const walk = {};
  const attack = {};
  idle.body = { position: [0, "math.sin(q.anim_time * 90) * 0.3", 0] };
  walk.body = { position: [0, "math.abs(math.sin(q.anim_time * 360)) * 0.6", 0] };
  for (const b of bones) {
    const m = b.name.match(/^([a-z]+)(\d+)(?:_(\d+))?(?:_(\d+))?$/);
    if (!m) continue;
    const [, kind, iS, s1] = m;
    const i = Number(iS);
    const s = Number(s1 ?? 0);
    if (kind === "leg" && s === 0) {
      const phase = (Math.floor(i / 2) + (i % 2)) % 2 === 0 ? 0 : 180;
      walk[b.name] = { rotation: [`math.sin(q.anim_time * 400 + ${phase}) * 32`, 0, 0] };
    } else if (kind === "side" && s === 0) {
      const phase = i % 2 === 0 ? 0 : 180;
      walk[b.name] = { rotation: [0, `math.sin(q.anim_time * 400 + ${phase + i * 30}) * 18`, 0] };
    } else if (kind === "arm" && s === 0) {
      const phase = i % 2 === 0 ? 180 : 0;
      walk[b.name] = { rotation: [`math.sin(q.anim_time * 400 + ${phase}) * 26`, 0, 0] };
      attack[b.name] = { rotation: { "0.0": [0, 0, 0], "0.15": [-80, 0, 0], "0.45": [0, 0, 0] } };
    } else if (kind === "neck") {
      idle[b.name] = { rotation: [`math.sin(q.anim_time * 80 + ${i * 70 + s * 35}) * 4`, `math.sin(q.anim_time * 55 + ${i * 90}) * ${s === 0 ? 8 : 3}`, 0] };
    } else if (kind === "jaw") {
      idle[b.name] = { rotation: [`math.max(0, math.sin(q.anim_time * 60 + ${i * 40})) * 6`, 0, 0] };
      attack[b.name] = { rotation: { "0.0": [0, 0, 0], "0.1": [28, 0, 0], "0.3": [28, 0, 0], "0.42": [0, 0, 0] } };
    } else if (kind === "head") {
      idle[b.name] = { rotation: [`math.sin(q.anim_time * 70 + ${i * 50}) * 3`, 0, 0] };
      attack[b.name] = { rotation: { "0.0": [0, 0, 0], "0.12": [-22, 0, 0], "0.28": [18, 0, 0], "0.5": [0, 0, 0] } };
    } else if (kind === "tail") {
      idle[b.name] = { rotation: [0, `math.sin(q.anim_time * 90 + ${s * 35}) * ${6 + s * 2}`, 0] };
    } else if (kind === "tent") {
      idle[b.name] = { rotation: [`math.sin(q.anim_time * 100 + ${i * 60 + s * 40}) * 10`, 0, `math.cos(q.anim_time * 80 + ${i * 60 + s * 40}) * 8`] };
    } else if (kind === "wing") {
      const sgn = i % 2 === 0 ? 1 : -1;
      idle[b.name] = { rotation: [0, 0, `math.sin(q.anim_time * 240) * ${s === 0 ? 25 : 12} * ${sgn}`] };
    }
  }
  return {
    format_version: "1.8.0",
    animations: {
      [`animation.${id}.idle`]: { loop: true, bones: idle },
      [`animation.${id}.walk`]: { loop: true, bones: walk },
      [`animation.${id}.attack`]: { animation_length: 0.5, bones: attack },
    },
  };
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
          if (b.cubes.length) {
            out.cubes = b.cubes.map((c) => {
              const [u, v] = uv.pos.get(ci++);
              return { origin: c.origin, size: c.size, uv: [u, v] };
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
    anim: animations(spec.id, bones),
    png: tex.png,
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
    textureBytes: m.png,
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
export function autoModelSpec(n) {
  const base = /^#[0-9a-fA-F]{6}$/.test(n.eggBase ?? "") ? n.eggBase : MODEL_DEFAULTS.main;
  const over = /^#[0-9a-fA-F]{6}$/.test(n.eggOverlay ?? "") ? n.eggOverlay : MODEL_DEFAULTS.accent;
  const detail = n.autoDetail || (n.rank === "bos" ? "bos" : n.rank === "minibos" || n.rank === "elit" ? "tinggi" : "biasa");
  const spec = { ...structuredClone(MODEL_DEFAULTS), id: `auto_${n.id || "x"}`, name: n.name || "", main: base, second: shade(base, 0.7), accent: over, detail, seed: n.autoSeed ?? 1 };
  if (n.autoPattern) spec.pattern = n.autoPattern;
  return applyTemplate(spec, TEMPLATES[n.autoTemplate] ? n.autoTemplate : "humanoid");
}
