// Pemilih item: semua item Minecraft + item buatan proyek (tab Item), dengan pencarian.
import { VANILLA_ITEMS } from "./data/vanilla_items.js";
import { itemIconDataUrl } from "./gen/icon.js";

/** [{id, name, own}] item proyek dulu, lalu vanilla. */
export function allItems(project) {
  const ns = project?.namespace || "mineadd";
  const own = (project?.items ?? []).filter((i) => i.id).map((i) => ({ id: `${ns}:${i.id}`, name: i.name || i.id, own: true, block: false, entry: i }));
  return [...own, ...VANILLA_ITEMS.map(([id, name, block]) => ({ id: `minecraft:${id}`, name, own: false, block: Boolean(block) }))];
}

export const ITEM_FILTERS = { semua: "Semua", own: "Buatanmu", item: "Item (2D)", block: "Blok (3D)" };

export function searchItems(list, q, limit = 150, filter = "semua") {
  const words = String(q ?? "").toLowerCase().split(/\s+/).filter(Boolean);
  if (filter === "own") list = list.filter((it) => it.own);
  else if (filter === "item") list = list.filter((it) => !it.block);
  else if (filter === "block") list = list.filter((it) => it.block);
  const hits = words.length ? list.filter((it) => words.every((w) => it.id.includes(w) || it.name.toLowerCase().includes(w))) : list;
  return { hits: hits.slice(0, limit), total: hits.length };
}

/** Buka dialog. Resolve id item yang dipilih, atau null kalau batal. */
export function openItemPicker(project, current = "") {
  return new Promise((resolve) => {
    const list = allItems(project);
    const wrap = document.createElement("div");
    wrap.className = "modal";
    const box = document.createElement("div");
    box.className = "modal-box picker";
    box.setAttribute("role", "dialog");
    const title = document.createElement("h3");
    title.textContent = `Pilih item (${list.length})`;
    const input = document.createElement("input");
    input.type = "search";
    input.placeholder = "Cari: tulang, diamond, sisik…";
    input.value = current.replace(/^minecraft:/, "");
    const info = document.createElement("small");
    info.className = "muted";
    let filter = "semua";
    const chips = document.createElement("div");
    chips.className = "chips filters";
    const drawChips = () =>
      chips.replaceChildren(
        ...Object.entries(ITEM_FILTERS).map(([k, label]) => {
          const b = document.createElement("button");
          b.type = "button";
          b.textContent = label;
          b.className = k === filter ? "active" : "";
          b.onclick = () => ((filter = k), drawChips(), draw());
          return b;
        }),
      );
    drawChips();
    const ul = document.createElement("ul");
    ul.className = "picker-list";
    const cancel = document.createElement("button");
    cancel.type = "button";
    cancel.textContent = "Batal";
    const done = (v) => {
      wrap.remove();
      document.removeEventListener("keydown", onKey);
      resolve(v);
    };
    const onKey = (e) => e.key === "Escape" && done(null);
    const draw = () => {
      const { hits, total } = searchItems(list, input.value, 150, filter);
      info.textContent = total > hits.length ? `${total} cocok, tampil ${hits.length}. Ketik lebih spesifik.` : `${total} cocok`;
      ul.replaceChildren(
        ...hits.map((it) => {
          const li = document.createElement("li");
          const b = document.createElement("button");
          b.type = "button";
          b.className = it.own ? "own" : "";
          b.append(itemThumb(it));
          const n = document.createElement("span");
          n.textContent = it.name;
          const id = document.createElement("small");
          id.textContent = (it.own ? "buatanmu · " : it.block ? "blok 3D · " : "item 2D · ") + it.id;
          b.append(n, id);
          b.onclick = () => done(it.id);
          li.append(b);
          return li;
        }),
      );
    };
    input.oninput = draw;
    cancel.onclick = () => done(null);
    wrap.onclick = (e) => e.target === wrap && done(null);
    document.addEventListener("keydown", onKey);
    box.append(title, input, chips, info, ul, cancel);
    wrap.append(box);
    document.body.append(wrap);
    draw();
    input.focus();
  });
}

/** Gambar kecil: ikon piksel untuk item buatanmu, kubus 3D untuk blok vanilla, kotak datar untuk item vanilla.
 *  (Ikon asli Minecraft tidak bisa dipakai: milik Mojang, dan halaman claude.ai menolak gambar dari luar.) */
export function itemThumb(it) {
  if (it.own && it.entry) {
    const img = document.createElement("img");
    img.className = "ithumb";
    img.alt = "";
    img.src = it.entry.textureFile?.dataUrl || itemIconDataUrl(it.entry.iconShape, it.entry.iconColor, it.entry.iconColor2);
    return img;
  }
  const s = document.createElement("span");
  s.className = it.block ? "ithumb cube" : "ithumb flat";
  s.setAttribute("aria-hidden", "true");
  return s;
}
