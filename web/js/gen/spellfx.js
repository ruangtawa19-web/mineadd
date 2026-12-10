// VFX otomatis untuk sihir: per elemen x peran (bukan per sihir), supaya 1400 sihir cukup ~35 file partikel.
// Runtime memilih peran sesuai bentuk (kind) dan memunculkannya di posisi yang tepat.
// Pratinjau web memutar partikel yang SAMA dengan jalur gerak tiruan per bentuk.
import { VFX_DEFAULTS, buildVfx } from "./vfx.js";
import { SFX_DEFAULTS, SFX_PRESETS, encodeWav, renderSfx, soundDefinitions } from "./sfx.js";

/** Gaya butiran per elemen (gaya kotak-kotak). Elemen buatan sendiri memakai DEFAULT_STYLE. */
export const ELEMENT_STYLE = {
  ignis: { pixel: "inti", gravity: -3, glow: true, extras: "minecraft:basic_flame_particle" },
  glacies: { pixel: "bingkai", gravity: 8, glow: false, extras: "minecraft:snowflake_particle" },
  fulgur: { pixel: "plus", gravity: 0, glow: true, drag: 6, extras: "minecraft:electric_spark_particle" },
  venenum: { pixel: "serpih", gravity: -0.5, glow: false, extras: "" },
  terra: { texSource: "blok", block: "dirt", gravity: 16, glow: false, extras: "" },
  aqua: { pixel: "penuh", gravity: 12, glow: false, extras: "minecraft:water_splash_particle" },
  umbra: { pixel: "inti", gravity: -1, glow: true, extras: "minecraft:portal_directional" },
};
const DEFAULT_STYLE = { pixel: "inti", gravity: 0, glow: true, extras: "" };

/** Peran partikel. Ukuran dalam blok; runtime boleh memperbesar sesuai kelas (scale). */
export const FX_ROLES = {
  trail: { label: "Jejak proyektil", v: { mode: "ledakan", count: 6, shape: "bola", radius: 0.15, direction: "acak", speed: 0.6, drag: 3, lifeMin: 0.25, lifeMax: 0.45, sizeStart: 0.3, sizeEnd: 0.05 } },
  burst: { label: "Ledakan kena", v: { mode: "ledakan", count: 45, shape: "bola", radius: 0.3, direction: "keluar", speed: 7, drag: 4, lifeMin: 0.35, lifeMax: 0.8, sizeStart: 0.4, sizeEnd: 0.08 } },
  spark: { label: "Titik sinar", v: { mode: "ledakan", count: 3, shape: "titik", radius: 0, direction: "acak", speed: 0.4, drag: 2, lifeMin: 0.15, lifeMax: 0.3, sizeStart: 0.35, sizeEnd: 0.2 } },
  ring: { label: "Cincin tanah", v: { mode: "ledakan", count: 40, shape: "cincin", radius: 1, direction: "keluar", speed: 0.6, drag: 1, lifeMin: 0.5, lifeMax: 0.9, sizeStart: 0.3, sizeEnd: 0.1 } },
  aura: { label: "Aura naik", v: { mode: "ledakan", count: 10, shape: "cincin", radius: 0.6, direction: "atas", speed: 1.4, drag: 0.4, lifeMin: 0.6, lifeMax: 1.1, sizeStart: 0.2, sizeEnd: 0 } },
};

const hex = (rgb) => "#" + (rgb ?? [1, 1, 1]).map((x) => Math.round(Math.max(0, Math.min(1, x)) * 255).toString(16).padStart(2, "0")).join("");
const mix = (a, b, k) => a.map((x, i) => x + ((b?.[i] ?? x) - x) * k);

/** Spesifikasi VFX (format generator VFX) untuk satu elemen + peran. */
export function elementFxSpec(element, role, ns = "mineadd") {
  const st = { ...DEFAULT_STYLE, ...(ELEMENT_STYLE[element.key] ?? {}) };
  const r = FX_ROLES[role];
  const rgb = element.rgb ?? [1, 1, 1];
  const v = { ...VFX_DEFAULTS, ...r.v, id: `spell_${element.key}_${role}`, name: `${element.name} ${r.label}` };
  v.colorStart = hex(mix(rgb, [1, 1, 1], 0.45));
  v.colorEnd = hex(mix(rgb, [0, 0, 0], 0.35));
  v.pixel = st.pixel;
  v.glow = st.glow;
  v.texSource = st.texSource ?? "piksel";
  v.block = st.block ?? "stone";
  v.tint = false;
  // gravitasi elemen hanya terasa pada partikel yang hidup cukup lama
  v.gravity = role === "spark" ? 0 : st.gravity;
  if (st.drag !== undefined && role !== "aura") v.drag = st.drag;
  v.extras = role === "burst" ? st.extras : "";
  return v;
}

/** Semua partikel sihir: { id, spec, built } per elemen x peran. */
export function buildSpellFx(cfg, ns = "mineadd") {
  const out = [];
  for (const e of cfg.elements)
    for (const role of Object.keys(FX_ROLES)) {
      const spec = elementFxSpec(e, role, ns);
      out.push({ element: e.key, role, spec, built: buildVfx(spec, ns) });
    }
  return out;
}

/** File ekspor untuk add-on sihir (path dari root repo). */
export function spellFxFiles(cfg, ns = "mineadd") {
  const files = [];
  const map = {};
  for (const f of buildSpellFx(cfg, ns)) {
    if (f.built.errors.length) continue;
    const id = f.spec.id;
    files.push({ root: true, path: `addons/sihir/resource_pack/particles/${ns}/${id}.particle.json`, content: JSON.stringify(f.built.particle, null, 2) + "\n" });
    if (f.built.png) files.push({ root: true, path: `addons/sihir/resource_pack/${f.built.texPath}.png`, content: f.built.png });
    (map[f.element] ??= {})[f.role] = { particle: f.built.fullId, extras: f.built.extras };
  }
  files.push({
    root: true,
    path: "addons/sihir/behavior_pack/scripts/data/spells/fx.js",
    content:
      "// Dibuat oleh Mineadd Generator. File ini DITIMPA setiap ekspor, jangan edit manual.\n" +
      "// FX[elemen][peran] = { particle, extras }. Peran: trail (jejak tiap tick), burst (kena), spark (titik sinar), ring (cincin tanah), aura (naik dari kaki).\n" +
      "// Gabungan dua elemen: pakai FX elemen pertama untuk jejak, keduanya untuk burst.\n" +
      `export const FX = ${JSON.stringify(map, null, 2)};\n` +
      "// SOUND[elemen] = { cast, hit }: nama event untuk player.playSound / dimension.playSound.\n" +
      `export const SOUND = ${JSON.stringify(Object.fromEntries(cfg.elements.map((e) => [e.key, { cast: `${ns}.spell_${e.key}_cast`, hit: `${ns}.spell_${e.key}_hit` }])), null, 2)};\n`,
  });
  return files;
}

/**
 * Rencana pratinjau satu sihir: daftar emitter { el, role, at(t) -> [x,y,z] | null, delay } dalam satuan blok.
 * Perapal di (0,0,0) menghadap -Z. Sasaran di depan sejauh jangkauan (maks 16 supaya muat layar).
 */
export function spellPreviewPlan(spell) {
  const els = spell.elements;
  const e1 = els[0];
  const e2 = els[1] ?? els[0];
  const range = Math.max(4, Math.min(16, spell.range || 8));
  const r = Math.max(0.5, spell.radius || 1);
  const cast = (spell.castTicks || 0) / 20;
  const plan = [];
  const T = [0, 0, -range]; // titik sasaran
  const at = (p) => () => p;
  // rapalan: aura di kaki perapal selama charge
  for (let t = 0; t < Math.max(0.3, cast); t += 0.15) plan.push({ el: e1, role: "aura", at: at([0, 0.05, 0]), delay: t });
  const t0 = Math.max(0.3, cast);
  const burstAt = (p, d, el = e2, scale = 1) => {
    plan.push({ el, role: "burst", at: at(p), delay: d, scale });
    if (el !== e1) plan.push({ el: e1, role: "burst", at: at(p), delay: d + 0.05, scale: scale * 0.8 });
  };
  switch (spell.kind) {
    case "projectile": {
      const speed = 18;
      const dur = range / speed;
      for (let t = 0; t < dur; t += 0.04) {
        const k = t / dur;
        plan.push({ el: e1, role: "trail", at: at([0, 1.5 - 0.5 * k, -range * k]), delay: t0 + t, scale: Math.max(1, r / 2) });
      }
      burstAt([0, 1, -range], t0 + dur, e2, r / 2);
      break;
    }
    case "beam":
      for (let d = 1; d <= range; d += 0.5) plan.push({ el: (d * 2) % 2 ? e2 : e1, role: "spark", at: at([0, 1.4, -d]), delay: t0 + d * 0.01 });
      burstAt([0, 1, -range], t0 + 0.2, e2, r);
      break;
    case "cone":
      for (let d = 1; d <= spell.range; d += 1) {
        const w = (d / spell.range) * r;
        for (let i = -1; i <= 1; i++) plan.push({ el: i ? e2 : e1, role: "trail", at: at([i * w * 0.6, 1.2, -d]), delay: t0 + d * 0.04, scale: 1 + w * 0.3 });
      }
      break;
    case "nova":
      for (let i = 0; i < 3; i++) plan.push({ el: i % 2 ? e2 : e1, role: "ring", at: at([0, 0.1, 0]), delay: t0 + i * 0.12, ringRadius: r * (0.4 + i * 0.3) });
      burstAt([0, 1, 0], t0, e1, r / 2);
      break;
    case "rain":
      const drops = Math.min(60, Math.round(8 + r * 2));
      for (let i = 0; i < drops; i++) {
        const x = Math.sin(i * 12.9) * r;
        const z = -range + Math.cos(i * 7.3) * r;
        const d = t0 + (i * 0.11) % 1.2;
        for (let h = 8; h > 0; h -= 1) plan.push({ el: e1, role: "trail", at: at([x, h, z]), delay: d + (8 - h) * 0.03, scale: Math.max(1, r / 4) });
        plan.push({ el: e2, role: "burst", at: at([x, 0.2, z]), delay: d + 0.25, scale: Math.max(0.4, r / 12) });
      }
      break;
    case "wall": {
      const d = Math.min(range, spell.range || 6);
      for (let x = -r; x <= r; x += 0.7) for (let y = 0.2; y < 3; y += 0.8) plan.push({ el: y > 1.5 ? e2 : e1, role: "spark", at: at([x, y, -d]), delay: t0 + Math.abs(x) * 0.05 + y * 0.05 });
      break;
    }
    case "area":
      for (let t = 0; t < 2; t += 0.2) plan.push({ el: t % 0.4 < 0.2 ? e1 : e2, role: "ring", at: at([0, 0.1, -range]), delay: t0 + t, ringRadius: r });
      for (let t = 0; t < 2; t += 0.25) plan.push({ el: e2, role: "aura", at: at([0, 0.1, -range]), delay: t0 + t, scale: r / 1.5 });
      break;
    case "chain": {
      const pts = [[0, 1, -range * 0.5], [2.5, 1, -range * 0.75], [-2, 1, -range]];
      let prev = [0, 1.4, 0];
      pts.forEach((p, i) => {
        for (let k = 0; k <= 1; k += 0.1) plan.push({ el: e1, role: "spark", at: at(prev.map((v, j) => v + (p[j] - v) * k)), delay: t0 + i * 0.25 });
        burstAt(p, t0 + i * 0.25 + 0.05, e2, 0.6);
        prev = p;
      });
      break;
    }
    case "trap":
      for (let t = 0; t < 1.2; t += 0.3) plan.push({ el: e1, role: "ring", at: at([0, 0.05, -range]), delay: t0 + t, ringRadius: r * 0.8, scale: 0.5 });
      burstAt([0, 0.5, -range], t0 + 1.3, e2, r);
      break;
    case "dash":
      for (let d = 0; d <= range; d += 0.6) plan.push({ el: e1, role: "trail", at: at([0, 0.8, -d]), delay: t0 + d * 0.02, scale: 1.5 });
      burstAt([0, 0.8, -range], t0 + range * 0.02, e2, 0.6);
      break;
    case "buff":
    case "summon":
    default:
      for (let t = 0; t < 1.5; t += 0.12) plan.push({ el: t % 0.24 < 0.12 ? e1 : e2, role: "aura", at: at([0, 0.05, 0]), delay: t0 + t, scale: 1.3 });
      plan.push({ el: e2, role: "ring", at: at([0, 0.1, 0]), delay: t0, ringRadius: Math.max(1.5, r) });
  }
  const length = Math.max(...plan.map((p) => p.delay)) + 1.2;
  const D = Math.max(range, r * 1.8);
  const camera = [D * 0.55 + 2, D * 0.4 + 2, -range / 2 + D * 0.65];
  const bursts = plan.filter((p) => p.role === "burst").map((p) => p.delay);
  const hitAt = bursts.length ? Math.min(...bursts) : t0;
  return { plan, target: T, range, length, camera, castAt: 0, hitAt, cast: t0 };
}

/** Partikel untuk satu langkah rencana (ukuran & radius cincin disesuaikan). */
export function planParticle(cache, cfg, step, ns = "mineadd") {
  const key = `${step.el}|${step.role}|${step.scale ?? 1}|${step.ringRadius ?? ""}`;
  if (cache.has(key)) return cache.get(key);
  const e = cfg.elements.find((x) => x.key === step.el) ?? { key: step.el, name: step.el, rgb: [1, 1, 1] };
  const spec = elementFxSpec(e, step.role, ns);
  const s = step.scale ?? 1;
  spec.sizeStart *= Math.sqrt(s);
  spec.sizeEnd *= Math.sqrt(s);
  if (step.ringRadius) spec.radius = step.ringRadius;
  if (step.role === "burst") {
    spec.speed *= Math.max(0.6, Math.sqrt(s));
    spec.count = Math.round(spec.count * Math.min(3, Math.max(0.5, s)));
  }
  if (step.role === "aura" && s !== 1) spec.radius *= s;
  const b = buildVfx(spec, ns);
  cache.set(key, b);
  return b;
}

// ---------------- suara sihir otomatis ----------------

/** Preset suara kena per elemen; rapal = "rapal" dengan nada dasar beda per elemen. */
export const ELEMENT_SOUND = { ignis: "api", glacies: "es", fulgur: "petir", venenum: "racun", terra: "bumi", aqua: "air", umbra: "bayangan" };
const CAST_PITCH = { ignis: 1, glacies: 1.5, fulgur: 2, venenum: 0.8, terra: 0.6, aqua: 1.2, umbra: 0.5 };

export function elementSfxSpec(element, role) {
  const preset = role === "cast" ? "rapal" : ELEMENT_SOUND[element.key] ?? "tembak";
  const v = { ...SFX_DEFAULTS, ...SFX_PRESETS[preset].v, id: `spell_${element.key}_${role}`, name: `${element.name} ${role === "cast" ? "rapal" : "kena"}`, category: "player" };
  if (role === "cast") {
    const k = CAST_PITCH[element.key] ?? 1;
    v.freq *= k;
    v.freqEnd *= k;
    v.sustain = 0.15;
  }
  return v;
}

/** File suara sihir (.wav + sound_definitions.json khusus add-on sihir). */
export function spellSfxFiles(cfg, ns = "mineadd") {
  const files = [];
  const list = [];
  for (const e of cfg.elements)
    for (const role of ["cast", "hit"]) {
      const v = elementSfxSpec(e, role);
      list.push(v);
      files.push({ root: true, path: `addons/sihir/resource_pack/sounds/${ns}/${v.id}.wav`, content: encodeWav(renderSfx(v)) });
    }
  files.push({ root: true, path: "addons/sihir/resource_pack/sounds/sound_definitions.json", content: JSON.stringify(soundDefinitions(list, ns), null, 2) + "\n" });
  return files;
}
