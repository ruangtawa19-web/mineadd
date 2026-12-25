// Putar sampel Float32 (hasil renderSfx) lewat WebAudio. Browser HP butuh ketukan pengguna dulu.
import { SAMPLE_RATE } from "./gen/sfx.js";

let ctx;
const playing = new Set();
export function playSamples(samples, delay = 0) {
  ctx ??= new (window.AudioContext || window.webkitAudioContext)();
  if (ctx.state === "suspended") ctx.resume();
  const buf = ctx.createBuffer(1, samples.length, SAMPLE_RATE);
  buf.copyToChannel(samples, 0);
  const src = ctx.createBufferSource();
  src.buffer = buf;
  src.connect(ctx.destination);
  src.start(ctx.currentTime + Math.max(0, delay));
  playing.add(src);
  src.onended = () => playing.delete(src);
  return src;
}
export function stopAll() {
  for (const s of playing) {
    try {
      s.stop();
    } catch {}
  }
  playing.clear();
}

/** Gambar bentuk gelombang di kanvas. */
export function drawWave(canvas, samples) {
  const g = canvas.getContext("2d");
  const w = canvas.width;
  const h = canvas.height;
  g.fillStyle = "#14121c";
  g.fillRect(0, 0, w, h);
  g.fillStyle = "#b892ff";
  const step = samples.length / w;
  for (let x = 0; x < w; x++) {
    let mn = 1, mx = -1;
    for (let i = Math.floor(x * step); i < Math.floor((x + 1) * step); i++) {
      const v = samples[i] ?? 0;
      if (v < mn) mn = v;
      if (v > mx) mx = v;
    }
    if (mx < mn) continue;
    const y0 = ((1 - mx) / 2) * h;
    const y1 = ((1 - mn) / 2) * h;
    g.fillRect(x, y0, 1, Math.max(1, y1 - y0));
  }
}
