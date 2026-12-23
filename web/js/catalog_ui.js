// Tab "Minecraft": katalog semua item/blok, mob, dan partikel vanilla + buatanmu, dengan pencarian.
import { VANILLA_MOBS, VANILLA_PARTICLE_IDS } from "./data/vanilla_items.js";
import { VANILLA_PARTICLES } from "./gen/vfx.js";
import { VANILLA_BIOMES, VANILLA_EFFECTS, VANILLA_ENCHANTMENTS, VANILLA_SOUNDS } from "./data/vanilla_more.js";
import { ITEM_FILTERS, allItems, itemThumb, searchItems } from "./item_picker.js";

const LIMIT = 300;

export function renderCatalog(main, { project, el, copy, state }) {
  state.cat ??= { tab: "items", q: "", filter: "semua" };
  const c = state.cat;
  const box = el("section", { class: "export catalog" });
  const ns = project.namespace;
  const sections = { items: "Item & blok", mobs: "Mob", particles: "Partikel", sounds: "Suara", effects: "Efek status", enchants: "Enchant", biomes: "Bioma" };
  // daftar sederhana: [baris [id, nama, jenis], perintah untuk disalin]
  const simple = {
    sounds: () => [
      [...(project.sfx ?? []).filter((x) => x.id).map((x) => [`${ns}.${x.id}`, x.name || x.id, "Buatanmu (tab SFX)"]), ...VANILLA_SOUNDS.map(([id, cat]) => [id, "", cat || "—"])],
      (id) => `/playsound ${id} @s`,
    ],
    effects: () => [VANILLA_EFFECTS.map(([id, n]) => [id, n, "Efek"]), (id) => `/effect @s ${id} 10 0`],
    enchants: () => [VANILLA_ENCHANTMENTS.map(([id, n]) => [id, n, "Enchant"]), (id) => `/enchant @s ${id} 1`],
    biomes: () => [VANILLA_BIOMES.map(([id, n]) => [`minecraft:${id}`, n, "Bioma"]), (id) => id],
  };
  const head = el(
    "div",
    { class: "chips filters" },
    Object.entries(sections).map(([k, label]) => el("button", { type: "button", class: k === c.tab ? "active" : "", onclick: () => ((c.tab = k), (c.filter = "semua"), draw()) }, label)),
  );
  const search = el("input", { type: "search", placeholder: "Cari nama atau ID…", value: c.q, oninput: (ev) => ((c.q = ev.target.value), drawBody()) });
  const sub = el("div", { class: "chips filters" });
  const info = el("p", { class: "muted" });
  const body = el("div", { class: "scroll" });
  const words = () => c.q.toLowerCase().split(/\s+/).filter(Boolean);
  const match = (...t) => words().every((w) => t.some((x) => String(x).toLowerCase().includes(w)));
  const copyBtn = (id) => el("button", { type: "button", onclick: () => copy(id) }, "Salin");

  function drawSub() {
    const opts =
      simple[c.tab] ? { semua: "Semua" } : c.tab === "items" ? ITEM_FILTERS : c.tab === "mobs" ? { semua: "Semua", own: "Buatanmu", vanilla: "Vanilla" } : { semua: "Semua", jalan: "Bisa langsung dipanggil", entity: "Butuh entity" };
    sub.replaceChildren(...Object.entries(opts).map(([k, label]) => el("button", { type: "button", class: k === c.filter ? "active" : "", onclick: () => ((c.filter = k), drawSub(), drawBody()) }, label)));
  }

  function drawBody() {
    let rows = [];
    let total = 0;
    if (simple[c.tab]) {
      const [all, cmd] = simple[c.tab]();
      const list = all.filter(([id, name, kind]) => match(id, name, kind));
      total = list.length;
      rows = list.slice(0, LIMIT).map(([id, name, kind]) => el("tr", {}, el("td", {}, name || "—"), el("td", {}, kind), el("td", {}, el("code", {}, id)), el("td", {}, copyBtn(cmd(id)))));
    } else if (c.tab === "items") {
      const r = searchItems(allItems(project), c.q, LIMIT, c.filter);
      total = r.total;
      rows = r.hits.map((it) => el("tr", {}, el("td", {}, itemThumb(it)), el("td", {}, it.name), el("td", {}, it.own ? "Buatanmu" : it.block ? "Blok (3D)" : "Item (2D)"), el("td", {}, el("code", {}, it.id)), el("td", {}, copyBtn(it.id))));
    } else if (c.tab === "mobs") {
      const own = [...(project.mobs ?? []).map((m) => [`${ns}:${m.id}`, m.name || m.id, "Mob buatanmu"]), ...(project.npcs ?? []).map((m) => [`${ns}:companion_${m.id}`, m.name || m.id, "NPC buatanmu"])].filter((x) => !x[0].endsWith(":") && !x[0].endsWith("_"));
      const van = VANILLA_MOBS.map(([id, name]) => [`minecraft:${id}`, name, "Vanilla"]);
      const list = (c.filter === "own" ? own : c.filter === "vanilla" ? van : [...own, ...van]).filter(([id, name]) => match(id, name));
      total = list.length;
      rows = list.slice(0, LIMIT).map(([id, name, kind]) => el("tr", {}, el("td", {}, name), el("td", {}, kind), el("td", {}, el("code", {}, id)), el("td", {}, copyBtn(id))));
    } else {
      const known = new Map(VANILLA_PARTICLE_IDS.map(([id, ok]) => [`minecraft:${id}`, ok]));
      for (const id of Object.keys(VANILLA_PARTICLES)) if (!known.has(id)) known.set(id, 1);
      const own = (project.vfx ?? []).filter((v) => v.id).map((v) => [`${ns}:${v.id}`, v.name || v.id, "Buatanmu (tab VFX)"]);
      const van = [...known].map(([id, ok]) => [id, VANILLA_PARTICLES[id] ?? "", ok ? "Bisa langsung dipanggil" : "Butuh entity (molang)"]);
      let list = [...own, ...van];
      if (c.filter === "jalan") list = van.filter((x) => x[2].startsWith("Bisa"));
      if (c.filter === "entity") list = van.filter((x) => x[2].startsWith("Butuh"));
      list = list.filter(([id, name]) => match(id, name));
      total = list.length;
      rows = list.slice(0, LIMIT).map(([id, name, kind]) => el("tr", {}, el("td", {}, name || "—"), el("td", {}, kind), el("td", {}, el("code", {}, id)), el("td", {}, copyBtn(`/particle ${id} ~ ~1 ~`))));
    }
    info.textContent = total > rows.length ? `${total} cocok, tampil ${rows.length}. Ketik untuk menyaring.` : `${total} cocok.`;
    body.replaceChildren(el("table", { class: `cat-${c.tab}` }, rows));
  }

  function draw() {
    head.querySelectorAll("button").forEach((b, i) => b.classList.toggle("active", Object.keys(sections)[i] === c.tab));
    drawSub();
    drawBody();
  }

  box.append(
    el("h2", {}, "Katalog Minecraft"),
    el("p", { class: "muted" }, "Semua item, blok, mob, partikel, suara, efek status, enchant, dan bioma Bedrock vanilla, ditambah buatanmu. Gambar ikon dan file suara asli Minecraft tidak bisa ditampilkan (milik Mojang, dan halaman ini menolak file dari luar): blok ditandai kubus, item kotak datar, dan suara dites di game lewat perintah yang disalin."),
    head,
    search,
    sub,
    info,
    body,
  );
  main.append(box);
  draw();
}
