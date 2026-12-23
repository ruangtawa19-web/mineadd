// Generator SFX sintetis (gaya retro/8-bit, cocok dengan gaya kotak-kotak).
// Murni JS tanpa WebAudio: hasilnya sama di browser, di Node (tes), dan di file WAV yang masuk game.
// Bedrock menerima .wav/.ogg/.fsb (wiki.bedrock.dev/concepts/sounds).
import { ID_RE } from "../util.js";

export const SAMPLE_RATE = 22050;
export const WAVES = { kotak: "Kotak (8-bit)", segitiga: "Segitiga (lembut)", gergaji: "Gergaji (kasar)", sinus: "Sinus (bersih)", desis: "Desis (noise)" };
export const SFX_CATEGORIES = { player: "Pemain", hostile: "Musuh", neutral: "Netral", block: "Blok", ambient: "Suasana", ui: "Antarmuka" };

export const SFX_DEFAULTS = {
  name: "",
  id: "",
  preset: "",
  wave: "kotak",
  freq: 440, // Hz awal
  freqEnd: 220, // Hz akhir (luncuran nada)
  attack: 0.01,
  sustain: 0.1,
  decay: 0.25,
  duty: 0.5, // lebar pulsa (gelombang kotak)
  vibrato: 0, // kedalaman (0-1)
  vibratoSpeed: 8, // Hz
  noise: 0, // campuran desis 0-1
  crush: 0, // bit crush 0-1 (makin kasar)
  lowpass: 1, // 0-1, 1 = tanpa filter
  repeat: 1, // ulang (misal 3 = tiga ketukan)
  repeatGap: 0.06,
  volume: 0.8,
  category: "player",
  pitchVar: 0.1, // variasi nada acak di game (0 = selalu sama)
  seed: 1,
};

export const SFX_PRESETS = {
  tembak: { label: "Tembakan sihir", v: { wave: "kotak", freq: 900, freqEnd: 200, attack: 0, sustain: 0.05, decay: 0.2, duty: 0.3 } },
  ledakan: { label: "Ledakan", v: { wave: "desis", freq: 300, freqEnd: 40, attack: 0, sustain: 0.1, decay: 0.7, noise: 1, lowpass: 0.5, crush: 0.2 } },
  petir: { label: "Petir menyambar", v: { wave: "desis", freq: 2000, freqEnd: 100, attack: 0, sustain: 0.05, decay: 0.5, noise: 1, crush: 0.5, repeat: 3, repeatGap: 0.05 } },
  es: { label: "Es pecah", v: { wave: "segitiga", freq: 2400, freqEnd: 1600, attack: 0, sustain: 0.02, decay: 0.15, noise: 0.4, repeat: 4, repeatGap: 0.04 } },
  api: { label: "Semburan api", v: { wave: "desis", freq: 600, freqEnd: 300, attack: 0.05, sustain: 0.3, decay: 0.4, noise: 1, lowpass: 0.35 } },
  air: { label: "Cipratan air", v: { wave: "sinus", freq: 500, freqEnd: 1200, attack: 0, sustain: 0.03, decay: 0.2, noise: 0.5, lowpass: 0.6, repeat: 3, repeatGap: 0.07 } },
  racun: { label: "Gelembung racun", v: { wave: "sinus", freq: 200, freqEnd: 500, attack: 0, sustain: 0.04, decay: 0.08, repeat: 5, repeatGap: 0.09, vibrato: 0.3 } },
  bayangan: { label: "Bisikan bayangan", v: { wave: "gergaji", freq: 120, freqEnd: 60, attack: 0.2, sustain: 0.4, decay: 0.5, vibrato: 0.5, vibratoSpeed: 5, lowpass: 0.3 } },
  bumi: { label: "Hantaman tanah", v: { wave: "desis", freq: 150, freqEnd: 30, attack: 0, sustain: 0.08, decay: 0.5, noise: 1, lowpass: 0.25, crush: 0.3 } },
  rapal: { label: "Mengumpulkan tenaga", v: { wave: "kotak", freq: 150, freqEnd: 900, attack: 0.3, sustain: 0.3, decay: 0.1, vibrato: 0.2, vibratoSpeed: 12, duty: 0.25 } },
  pukul: { label: "Kena pukul", v: { wave: "desis", freq: 800, freqEnd: 200, attack: 0, sustain: 0.02, decay: 0.12, noise: 0.8, crush: 0.3 } },
  raung: { label: "Raungan monster", v: { wave: "gergaji", freq: 90, freqEnd: 55, attack: 0.1, sustain: 0.6, decay: 0.6, vibrato: 0.4, vibratoSpeed: 14, noise: 0.3, lowpass: 0.4, category: "hostile" } },
  koin: { label: "Dapat item", v: { wave: "kotak", freq: 990, freqEnd: 990, attack: 0, sustain: 0.05, decay: 0.2, repeat: 2, repeatGap: 0.0, category: "ui" } },
  naik: { label: "Naik level", v: { wave: "segitiga", freq: 400, freqEnd: 1600, attack: 0.02, sustain: 0.3, decay: 0.3, vibrato: 0.1, category: "ui" } },
};

export function applySfxPreset(entry, key) {
  const p = SFX_PRESETS[key];
  if (!p) return entry;
  Object.assign(entry, structuredClone({ ...SFX_DEFAULTS, ...p.v }), { preset: key, name: entry.name, id: entry.id });
  return entry;
}

const num = (v, d) => (Number.isFinite(Number(v)) ? Number(v) : d);
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));

/** Render suara ke Float32Array mono (-1..1). */
export function renderSfx(input) {
  const v = { ...SFX_DEFAULTS, ...input };
  const sr = SAMPLE_RATE;
  const attack = clamp(num(v.attack, 0), 0, 5);
  const sustain = clamp(num(v.sustain, 0.1), 0, 10);
  const decay = clamp(num(v.decay, 0.2), 0.005, 10);
  const one = attack + sustain + decay;
  const rep = clamp(Math.round(num(v.repeat, 1)), 1, 16);
  const gap = clamp(num(v.repeatGap, 0), 0, 2);
  const total = Math.min(10, one * rep + gap * (rep - 1));
  const n = Math.max(1, Math.round(total * sr));
  const out = new Float32Array(n);
  const f0 = clamp(num(v.freq, 440), 20, 12000);
  const f1 = clamp(num(v.freqEnd, f0), 20, 12000);
  const duty = clamp(num(v.duty, 0.5), 0.05, 0.95);
  const vib = clamp(num(v.vibrato, 0), 0, 1);
  const vibHz = clamp(num(v.vibratoSpeed, 8), 0.1, 40);
  const noiseMix = v.wave === "desis" ? 1 : clamp(num(v.noise, 0), 0, 1);
  const crush = clamp(num(v.crush, 0), 0, 1);
  const lp = clamp(num(v.lowpass, 1), 0.01, 1);
  const vol = clamp(num(v.volume, 0.8), 0, 1);
  let seed = (Math.abs(Math.round(num(v.seed, 1))) * 2654435761) >>> 0 || 1;
  const rnd = () => ((seed = (seed * 1664525 + 1013904223) >>> 0) / 4294967296) * 2 - 1;
  let phase = 0;
  let noiseVal = 0;
  let noisePhase = 0;
  let filt = 0;
  let hold = 0;
  const holdN = Math.max(1, Math.round(1 + crush * 12)); // sample-and-hold = suara 8-bit kasar
  for (let i = 0; i < n; i++) {
    const t = i / sr;
    const period = one + gap;
    const k = Math.floor(t / period);
    const lt = t - k * period; // waktu dalam satu ketukan
    if (k >= rep || lt > one) {
      out[i] = 0;
      continue;
    }
    const env = lt < attack ? lt / Math.max(attack, 1e-4) : lt < attack + sustain ? 1 : Math.max(0, 1 - (lt - attack - sustain) / decay);
    const prog = lt / one;
    let f = f0 * Math.pow(f1 / f0, prog); // luncuran eksponensial
    if (vib) f *= 1 + vib * 0.25 * Math.sin(2 * Math.PI * vibHz * t);
    phase = (phase + f / sr) % 1;
    let s;
    switch (v.wave) {
      case "segitiga":
        s = 1 - 4 * Math.abs(phase - 0.5);
        break;
      case "gergaji":
        s = 2 * phase - 1;
        break;
      case "sinus":
        s = Math.sin(2 * Math.PI * phase);
        break;
      case "desis":
        s = 0;
        break;
      default:
        s = phase < duty ? 1 : -1;
    }
    // desis: nilai acak baru tiap siklus nada (nada desis ikut freq, seperti chip lama)
    noisePhase += (f * 2) / sr;
    if (noisePhase >= 1) {
      noisePhase %= 1;
      noiseVal = rnd();
    }
    s = s * (1 - noiseMix) + noiseVal * noiseMix;
    filt += (s - filt) * lp;
    s = filt;
    if (i % holdN === 0) hold = s;
    s = hold;
    if (crush > 0) {
      const steps = Math.round(2 + (1 - crush) * 30);
      s = Math.round(s * steps) / steps;
    }
    out[i] = clamp(s * env * vol * 0.9, -1, 1);
  }
  return out;
}

/** Float32 mono -> file WAV PCM 16-bit. */
export function encodeWav(samples, sr = SAMPLE_RATE) {
  const n = samples.length;
  const buf = new Uint8Array(44 + n * 2);
  const dv = new DataView(buf.buffer);
  const str = (o, s) => [...s].forEach((c, i) => (buf[o + i] = c.charCodeAt(0)));
  str(0, "RIFF");
  dv.setUint32(4, 36 + n * 2, true);
  str(8, "WAVE");
  str(12, "fmt ");
  dv.setUint32(16, 16, true);
  dv.setUint16(20, 1, true); // PCM
  dv.setUint16(22, 1, true); // mono (suara 3D di Bedrock)
  dv.setUint32(24, sr, true);
  dv.setUint32(28, sr * 2, true);
  dv.setUint16(32, 2, true);
  dv.setUint16(34, 16, true);
  str(36, "data");
  dv.setUint32(40, n * 2, true);
  for (let i = 0; i < n; i++) dv.setInt16(44 + i * 2, Math.round(clamp(samples[i], -1, 1) * 32767), true);
  return buf;
}

export function sfxEventName(ns, id) {
  return `${ns}.${id}`;
}

/** Generator jenis "sfx" (per entri): file .wav. sound_definitions.json dibuat sekali di generateAll. */
export function generateSfx(input, project) {
  const ns = project?.namespace || "mineadd";
  const v = { ...SFX_DEFAULTS, ...input };
  const errors = [];
  if (!ID_RE.test(v.id ?? "")) errors.push("ID wajib diisi, hanya huruf kecil, angka, dan _.");
  if (!SFX_CATEGORIES[v.category]) errors.push("Kategori suara tidak dikenal.");
  if (errors.length) return { files: [], snippets: [], errors, warnings: [] };
  const samples = renderSfx(v);
  const sec = samples.length / SAMPLE_RATE;
  return {
    files: [{ path: `resource_pack/sounds/${ns}/${v.id}.wav`, content: encodeWav(samples) }],
    snippets: [{ target: "tes di game (chat)", text: `/playsound ${sfxEventName(ns, v.id)} @s` }],
    errors: [],
    warnings: [`Info: ${sec.toFixed(2)} detik, ${Math.round((44 + samples.length * 2) / 1024)} KB. Panggil: player.playSound("${sfxEventName(ns, v.id)}") atau dimension.playSound(...).`],
  };
}

/** sound_definitions.json berisi semua SFX proyek (+ SFX sihir). File ini DITIMPA tiap ekspor. */
export function soundDefinitions(list, ns, extra = {}) {
  const defs = { ...extra };
  for (const s of list) {
    if (!s?.id || !ID_RE.test(s.id)) continue;
    const v = { ...SFX_DEFAULTS, ...s };
    // pitch di sound_definitions HARUS angka tunggal (contoh resmi Mojang tidak pernah pakai rentang).
    // Variasi acak dipasang di sounds.json (event entity) dan lewat opsi pitch saat script memutar suara.
    defs[sfxEventName(ns, s.id)] = {
      category: v.category,
      sounds: [{ name: `sounds/${ns}/${s.id}`, volume: 1 }],
    };
  }
  return { format_version: "1.14.0", sound_definitions: defs };
}

/**
 * sounds.json: suara entity (diam/sakit/mati) dari pilihan SFX di mob/NPC. File ini DITIMPA tiap ekspor.
 * entries: [{ fullId, ambient, hurt, death }] dengan nilai = id SFX proyek. Mengembalikan null kalau kosong.
 */
export function entitySoundsJson(entries, sfxList, ns) {
  const have = new Set((sfxList ?? []).map((s) => s.id).filter(Boolean));
  const varOf = new Map((sfxList ?? []).map((s) => [s.id, clamp(num(s.pitchVar ?? SFX_DEFAULTS.pitchVar, 0), 0, 0.5)]));
  const entities = {};
  const missing = [];
  for (const e of entries) {
    const events = {};
    for (const ev of ["ambient", "hurt", "death"]) {
      const id = e[ev];
      if (!id) continue;
      if (!have.has(id)) missing.push(`${e.fullId} ${ev}: SFX "${id}" tidak ada di tab SFX`);
      else events[ev] = sfxEventName(ns, id);
    }
    if (!Object.keys(events).length) continue;
    // Rentang pitch di sounds.json = variasi acak (format resmi: "pitch": [min, max]).
    const pv = Math.max(0, ...["ambient", "hurt", "death"].map((ev) => varOf.get(e[ev]) ?? 0));
    entities[e.fullId] = { volume: 1, pitch: pv ? [+(1 - pv).toFixed(2), +(1 + pv).toFixed(2)] : 1, events };
  }
  if (!Object.keys(entities).length) return { json: null, missing };
  return { json: { entity_sounds: { entities } }, missing };
}
