// Pratinjau tab Dunia: potongan bioma, bangunan yang bisa diputar dan dipotong, dan letak ore.
import { drawIso } from "./iso.js";
import { DIMENSIONS, WORLD_DEFAULTS, biomeScene, biomeTint } from "./gen/world.js";
import { Vox, buildStructure, rng } from "./gen/voxel.js";
import { blockError } from "./gen/blocks.js";
import { clamp, num, ref } from "./util.js";

const view = { uid: "", turn: 0, cut: 0, variant: 0 };

export function renderWorldPreview(box, { entry, project, el }) {
  if (view.uid !== entry._uid) Object.assign(view, { uid: entry._uid, turn: 0, cut: 0, variant: 0 });
  const w = { ...WORLD_DEFAULTS, ...entry };
  const stage = el("div", { class: "stage" });
  const bar = el("div", { class: "animbar" });
  const title = { ore: "Letak ore", blok: "Blok", struktur: "Bangunan", bioma: "Potongan bioma" }[w.type] ?? "Pratinjau";
  box.replaceChildren(el("h3", {}, title), stage, bar);
  const canvas = el("canvas", { class: "iso", role: "img", "aria-label": `Pratinjau ${w.name || title}` });
  const scale = Math.min(2, window.devicePixelRatio || 1);
  const width = Math.max(260, stage.clientWidth || 420);
  canvas.width = Math.round(width * scale);
  canvas.height = Math.round(width * 0.78 * scale);
  stage.append(canvas);
  const again = () => renderWorldPreview(box, { entry, project, el });
  const rotate = el("button", { type: "button", onclick: () => ((view.turn = (view.turn + 1) % 4), again()) }, "Putar");
  const note = (t) => el("span", { class: "muted" }, ` ${t}`);
  // blok yang belum benar tidak boleh menghentikan pratinjau
  const safe = (v) => (v && !blockError(ref(v), project) ? ref(v) : "");

  if (w.type === "struktur") {
    if (w.source === "file") return void stage.replaceChildren(el("p", { class: "muted" }, w.nbtFile ? `${w.nbtFile.name} dipakai apa adanya. Bentuknya baru terlihat di game.` : "Pilih file .nbt dari Structure Block."));
    for (const k of ["wallBlock", "floorBlock", "pillarBlock"]) w[k] = safe(w[k]);
    const total = clamp(Math.round(num(w.variants, 3)), 1, 5);
    view.variant = Math.min(view.variant, total - 1);
    const built = buildStructure(w, view.variant);
    const H = built.size[1];
    const marks = built.extra.filter((e) => e.kind !== "boss" || w.bossMob).filter((e) => e.kind !== "spawner" || w.spawnerMob);
    const draw = () => drawIso(canvas, built, { project, turn: view.turn, cut: view.cut ? H - view.cut : undefined, marks, sky: w.place === "underground" ? ["#1b1a22", "#2a2833"] : w.place === "nether" ? ["#3a1212", "#1a0808"] : w.place === "end" ? ["#120d1f", "#2a2140"] : undefined });
    draw();
    bar.append(rotate, el("label", {}, "Buka atap ", el("input", { type: "range", min: 0, max: H - 1, value: view.cut, "aria-label": "Potong bangunan dari atas", oninput: (ev) => ((view.cut = Number(ev.target.value)), draw()) })));
    if (total > 1) for (let i = 0; i < total; i++) bar.append(el("button", { type: "button", class: i === view.variant ? "active" : "", onclick: () => ((view.variant = i), again()) }, `Versi ${i + 1}`));
    const n = (k) => marks.filter((m) => m.kind === k).length;
    bar.append(note(`${built.size.join(" × ")} blok · ${n("chest")} peti, ${n("spawner")} spawner${n("boss") ? ", 1 penghuni (merah)" : ""}`));
  } else if (w.type === "bioma") {
    const clean = (list, keys) => (list ?? []).map((r) => ({ ...r, ...Object.fromEntries(keys.map((k) => [k, safe(r[k])])) }));
    const scene = biomeScene({ ...w, groundTop: safe(w.groundTop), groundUnder: safe(w.groundUnder), groundRock: safe(w.groundRock), trees: clean(w.trees, ["trunk", "leaves"]), plants: clean(w.plants, ["block"]), rocks: clean(w.rocks, ["block"]) }, view.variant + 1);
    drawIso(canvas, scene, { project, turn: view.turn, tint: biomeTint(w), sky: [w.skyColor, w.fogColor] });
    bar.append(rotate, el("button", { type: "button", onclick: () => (view.variant++, again()) }, "Contoh lain"), note("Kira-kira 1,6 × 1,6 chunk. Bukit dan sungainya mengikuti bioma vanilla yang ditumpangi."));
  } else {
    const size = w.type === "ore" ? 7 : 3;
    drawIso(canvas, blockScene(w, project, size), { project, turn: view.turn, sky: ["#23212e", "#34313f"] });
    bar.append(rotate);
    if (w.type === "ore") stage.append(heightChart(w, el));
  }
}

/** Bongkahan batu dengan satu gumpalan ore di mukanya, atau tumpukan blok. */
function blockScene(w, project, n) {
  const v = new Vox();
  const ns = project.namespace || "mineadd";
  const own = `${ns}:${w.id || "x"}`;
  const block = w.type === "ore" && w.sourceBlock && !blockError(ref(w.sourceBlock), project) ? ref(w.sourceBlock) : own;
  if (w.type !== "ore") {
    for (let x = 0; x < n; x++) for (let z = 0; z < n; z++) for (let y = 0; y < (x === 0 && z === 0 ? 3 : x === 0 || z === 0 ? 2 : 1); y++) v.set(x, y, z, block);
    return { size: [n, 3, n], blocks: v.map };
  }
  const host = { overworld: "stone", nether: "netherrack", end: "end_stone" }[w.dimension];
  for (let x = 0; x < n; x++) for (let y = 0; y < n - 1; y++) for (let z = 0; z < n; z++) v.set(x, y, z, `minecraft:${host}`);
  const r = rng(5);
  let [x, y, z] = [n - 1, 3, n - 1];
  for (let i = 0, k = clamp(Math.round(num(w.veinSize, 6)), 1, 24); i < k; ) {
    if (v.get(x, y, z) !== block) (v.set(x, y, z, block), i++);
    const a = Math.floor(r() * 3), s = r() < 0.5 ? -1 : 1;
    if (a === 0) x = clamp(x + s, 2, n - 1);
    else if (a === 1) y = clamp(y + s, 1, n - 2);
    else z = clamp(z + s, 2, n - 1);
  }
  return { size: [n, n - 1, n], blocks: v.map };
}

/** Batang ketinggian: makin lebar makin sering ditemukan. */
function heightChart(w, el) {
  const over = w.dimension === "overworld";
  const [lo, hi] = over ? [-64, 200] : [0, 128];
  const a = clamp(Math.min(num(w.minY, -60), num(w.maxY, 40)), lo, hi);
  const b = clamp(Math.max(num(w.minY, -60), num(w.maxY, 40)), lo, hi);
  const H = 210, X = 44, W = 120;
  const y = (v) => 10 + ((hi - v) / (hi - lo)) * (H - 20);
  const svg = (tag, attrs, text) => {
    const n = document.createElementNS("http://www.w3.org/2000/svg", tag);
    for (const [k, v] of Object.entries(attrs)) n.setAttribute(k, v);
    if (text) n.textContent = text;
    return n;
  };
  const s = svg("svg", { viewBox: `0 0 300 ${H}`, class: "heights", role: "img", "aria-label": `Muncul di ketinggian ${a} sampai ${b}` });
  s.append(svg("rect", { x: X, y: 10, width: W, height: H - 20, class: "hbase" }));
  if (over) s.append(svg("rect", { x: X, y: y(0), width: W, height: y(-64) - y(0), class: "hdeep" }));
  // kotak-kotak, bukan segitiga mulus
  const rows = 16;
  for (let i = 0; i < rows; i++) {
    const t = (i + 0.5) / rows;
    const k = w.spread === "trapezoid" ? 1 - Math.abs(t - 0.5) * 2 : 1;
    const top = y(a + ((b - a) * (i + 1)) / rows), bottom = y(a + ((b - a) * i) / rows);
    const width = Math.max(4, Math.round((W * k) / 8) * 8);
    s.append(svg("rect", { x: X + (W - width) / 2, y: top, width, height: Math.max(1, bottom - top + 0.3), fill: w.color || "#4aa3ff" }));
  }
  for (const v of [...new Set([a, b])]) s.append(svg("text", { x: X - 6, y: y(v) + 4, "text-anchor": "end" }, String(v)));
  const marks = over ? [[63, "permukaan laut"], [0, "deepslate ke bawah"]] : w.dimension === "nether" ? [[31, "laut lava"]] : [[60, "pulau End"]];
  for (const [v, label] of marks) s.append(svg("line", { x1: X, x2: X + W + 6, y1: y(v), y2: y(v), class: "hline" }), svg("text", { x: X + W + 10, y: y(v) + 4, class: "hmuted" }, `${v} ${label}`));
  return el("div", { class: "heightbox" }, el("small", { class: "muted" }, `Ketinggian di ${DIMENSIONS[w.dimension] ?? "Overworld"}. Bagian yang lebar paling sering ditemukan.`), s);
}
