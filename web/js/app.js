import { COLOR_KEYS, DECOR_ON, DECOR_SHAPES, PART_TYPES, applyTemplate, autoModelSpec, buildModel } from "./gen/model.js";
import { gridSize } from "./gen/recipe.js";
import { buildSpells } from "./gen/spell.js";
import { fieldOptions } from "./ask_entry.js";
import { VFX_DEFAULTS, buildVfx } from "./gen/vfx.js";
import { KINDS, emptyProject, exportFiles, generateAll, modelMap, normalizeProject } from "./project.js";
import { SCHEMAS } from "./schema.js";
import { renderSpells, disposeSpellPreview } from "./spells_ui.js";
import { json, slug } from "./util.js";
import { confirmDialog } from "./dialog.js";
import { allBlocks, allItems, openItemPicker } from "./item_picker.js";
import { renderCatalog } from "./catalog_ui.js";
import { BUNDLE_KINDS } from "./gen/bundle.js";
import { applyChatAnswer, chatFor, chatKey, chatPrompt, msgKey, pushChat } from "./gen/chat.js";
import { parseDropLine } from "./gen/mob.js";
import { breathLayers } from "./gen/visual.js";
import { SKILL_DEFAULTS, skillDps, usersOf } from "./gen/skill.js";
import { renderWorldPreview } from "./world_ui.js";
import { KIND_KEYS, mergeLocalEntries, openStore } from "./store.js";
import { makeZip } from "./zip.js";
import { buildPacks, mcaddonBytes, mcpackBytes } from "./pack.js";
import { JAVA_TARGET, buildJava } from "./java.js";
import { shaderCost, shaderFiles } from "./gen/shader.js";

/** Dibuka di dalam aplikasi Mineadd (Windows). Hanya yang sudah dibaca mod Java yang ditampilkan. */
const IN_APP = window.parent !== window && new URLSearchParams(location.search).has("app");
if (IN_APP) document.documentElement.dataset.app = "";

/** Tab yang punya panel gambar di atas hasil. */
const HAS_VIEW = ["models", "vfx", "sfx", "mobs", "npcs", "shaders", "skills", "worldgen"];
const perKind = (v) => Object.fromEntries(KIND_KEYS.map((k) => [k, v]));

const LIST_LIMIT = 200; // batas entri yang digambar di daftar, sisanya lewat pencarian

const state = {
  project: emptyProject(),
  search: perKind(""),
  tab: IN_APP ? "mobs" : "npcs",
  selected: perKind(0),
  previewFile: 0,
};

const $ = (sel, root = document) => root.querySelector(sel);
const el = (tag, attrs = {}, ...children) => {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (v === undefined || v === null || v === false) continue;
    if (k.startsWith("on")) node.addEventListener(k.slice(2), v);
    else if (k === "class") node.className = v;
    else if (v === true) node.setAttribute(k, "");
    else node.setAttribute(k, v);
  }
  for (const c of children.flat()) if (c != null) node.append(c);
  return node;
};

// ---------------- penyimpanan ----------------
let saveTimer;
/** @type {{kind: string, load: () => Promise<any>, save: (p: any) => Promise<any>, subscribe: (cb: (p: any) => void) => void}} */
let store;
const newUid = () => Math.random().toString(36).slice(2, 10) + Date.now().toString(36).slice(-4);
/** Beri tiap entri _uid (kunci dokumen db) dan _order (urutan). */
function stampEntries(p) {
  for (const k of KIND_KEYS) (p[k] ?? []).forEach((e, i) => ((e._uid ??= newUid()), (e._order = i)));
  return p;
}
/** Ada perubahan sebelum penyimpanan tersambung? (digabung setelah data termuat) */
let dirtyBeforeLoad = false;
function save() {
  if (!store) {
    dirtyBeforeLoad = true;
    return;
  }
  clearTimeout(saveTimer);
  saveTimer = setTimeout(async () => {
    try {
      await store.save(state.project);
      if (store.kind !== "memory") setStatus(store.kind === "claude" ? "Tersimpan (tersambung Claude)." : "Tersimpan otomatis di browser ini.");
    } catch (err) {
      setStatus(`Gagal simpan otomatis (${err?.message || err?.name || "error"}). Pakai tombol Simpan proyek supaya tidak hilang.`, true);
    }
  }, 600);
}

function setStatus(text, bad = false) {
  const s = $("#status");
  s.textContent = text;
  s.classList.toggle("bad", bad);
}

// ---------------- kemampuan claude.ai (hanya ada di versi Artifact) ----------------
/** Kembalikan fungsi yang me-resolve namespace capability, atau null di luar claude.ai. */
function claudeCapability(name) {
  return () => {
    const c = /** @type {any} */ (window).claude;
    if (!c || typeof c.use !== "function") return Promise.resolve(null);
    return c.use(name).catch(() => null);
  };
}

// ---------------- akses field "a.b" ----------------
function getPath(obj, path) {
  return path.split(".").reduce((o, k) => (o == null ? undefined : o[k]), obj);
}
function setPath(obj, path, value) {
  const keys = path.split(".");
  let o = obj;
  for (const k of keys.slice(0, -1)) o = o[k] ??= {};
  o[keys[keys.length - 1]] = value;
}

function currentEntry() {
  const list = state.project[state.tab];
  return list?.[state.selected[state.tab]];
}

// ---------------- render utama ----------------
function render() {
  disposeSpellPreview();
  viewer3d?.dispose();
  viewer3d = undefined;
  for (const b of document.querySelectorAll("[data-tab]")) b.classList.toggle("active", b.dataset.tab === state.tab);
  $("#install-java").hidden = !IN_APP && state.tab !== "shaders";
  $("#install-java").textContent = state.tab !== "shaders" ? "Pasang ke Minecraft" : IN_APP ? "Pasang shader" : "Unduh shader (.zip)";
  $("#namespace").value = state.project.namespace;
  const main = $("#main");
  main.replaceChildren();
  main.removeAttribute("data-pane");
  if (state.tab === "export") return renderExport(main);
  if (state.tab === "catalog") return renderCatalog(main, { project: state.project, el, copy, state });
  if (state.tab === "spells") {
    return renderSpells(main, {
      cfg: () => state.project.spells,
      setCfg: (c) => (state.project.spells = c),
      save,
      el,
      setStatus,
      copy,
      sample: claudeCapability("sample"),
    });
  }
  const has3d = HAS_VIEW.includes(state.tab);
  // HP: satu panel sekaligus (Daftar / Edit / Pratinjau). Di layar lebar tombol ini disembunyikan CSS.
  if (!state.project[state.tab].length && !BUNDLE_KINDS.includes(state.tab)) state.pane = "list";
  state.pane ??= "edit";
  main.dataset.pane = state.pane;
  const paneBtn = (k, label) => el("button", { type: "button", class: state.pane === k ? "active" : "", onclick: () => ((state.pane = k), (main.dataset.pane = k), [...main.querySelectorAll(".panes button")].forEach((b) => b.classList.toggle("active", b.dataset.k === k)), k === "view" && has3d && schedule3d(0)), "data-k": k }, label);
  main.append(el("div", { class: "panes" }, paneBtn("list", `Daftar (${state.project[state.tab].length})`), paneBtn("edit", "Edit"), paneBtn("view", has3d ? "Pratinjau" : "Hasil")));
  main.append(renderList(), el("div", { class: "editor" }, renderForm(), el("div", { class: "side" }, has3d ? el("div", { id: "view3d" }) : null, el("div", { id: "preview" }))));
  if (has3d) schedule3d(0);
  renderPreview();
}

function renderList() {
  const kind = state.tab;
  const list = state.project[kind];
  const schema = SCHEMAS[kind];
  const ul = el("ul", { class: "entries" });
  const q = state.search[kind].trim().toLowerCase();
  let shown = 0;
  let matched = 0;
  list.forEach((e, i) => {
    const title = schema.title(e);
    if (q && !`${title} ${e.id ?? ""}`.toLowerCase().includes(q)) return;
    matched++;
    if (shown >= LIST_LIMIT && i !== state.selected[kind]) return;
    shown++;
    ul.append(
      el(
        "li",
        { class: i === state.selected[kind] ? "sel" : "" },
        el("button", { class: "entry", onclick: () => select(i) }, title),
        el("button", { class: "icon", title: "Duplikat", onclick: () => duplicate(i) }, "⧉"),
        el("button", { class: "icon danger", title: "Hapus", onclick: () => remove(i) }, "✕"),
      ),
    );
  });
  const search = el("input", {
    type: "search",
    id: "search",
    placeholder: `Cari ${KINDS[kind].label} (${list.length})`,
    value: state.search[kind],
    oninput: (ev) => {
      state.search[kind] = ev.target.value;
      const side = renderList();
      $(".sidebar").replaceWith(side);
      const s = $("#search");
      s.focus();
      s.setSelectionRange(s.value.length, s.value.length);
    },
  });
  const more = matched > shown ? el("p", { class: "muted" }, `${matched - shown} lagi tidak ditampilkan. Persempit pencarian.`) : null;
  return el(
    "aside",
    { class: "sidebar" },
    el("button", { class: "primary", id: "add", onclick: add }, `+ Tambah ${KINDS[kind].label}`),
    list.length ? search : null,
    list.length ? ul : el("p", { class: "muted" }, `Belum ada ${KINDS[kind].label}.`),
    more,
  );
}

function select(i) {
  state.selected[state.tab] = i;
  state.previewFile = 0;
  state.pane = "edit";
  render();
}
function add() {
  const list = state.project[state.tab];
  list.push({ ...structuredClone(SCHEMAS[state.tab].defaults), _uid: newUid() });
  stampEntries(state.project);
  select(list.length - 1);
  save();
}
function duplicate(i) {
  const list = state.project[state.tab];
  const copy = structuredClone(list[i]);
  copy.id = copy.id ? `${copy.id}_salin` : "";
  copy._uid = newUid();
  list.splice(i + 1, 0, copy);
  stampEntries(state.project);
  select(i + 1);
  save();
}
async function remove(i) {
  const list = state.project[state.tab];
  const name = SCHEMAS[state.tab].title(list[i]);
  if (!(await confirmDialog(`Hapus "${name}"?`))) return;
  list.splice(i, 1);
  stampEntries(state.project);
  state.selected[state.tab] = Math.max(0, Math.min(i, list.length - 1));
  render();
  save();
}

// ---------------- form ----------------
function renderForm() {
  const entry = currentEntry();
  const form = el("form", { class: "form", onsubmit: (ev) => ev.preventDefault() });
  if (!entry) {
    if (BUNDLE_KINDS.includes(state.tab)) form.append(renderAskBox(null));
    form.append(el("p", { class: "muted" }, "Pilih atau tambah entri di kiri."));
    return form;
  }
  form.append(renderAskBox(entry));
  for (const section of SCHEMAS[state.tab].sections) {
    if (section.show && !section.show(entry)) continue;
    if (section.bedrock && IN_APP) continue;
    const fs = el("fieldset", {}, el("legend", {}, section.title));
    for (const f of section.fields) {
      if (f.show && !f.show(entry)) continue;
      fs.append(renderField(entry, f));
    }
    form.append(fs);
  }
  return form;
}

/** Kotak Minta Claude: disembunyikan sampai capability sample tersedia (versi claude.ai). */
function renderAskBox(entry) {
  const kind = state.tab;
  const p = state.project;
  const key = chatKey(kind, entry);
  const who = entry ? entry.name || entry.id || "entri ini" : "entri baru";
  const list = el("div", { class: "chat-list", role: "log", "aria-live": "polite" });
  const req = el("textarea", { rows: 2, placeholder: BUNDLE_KINDS.includes(kind) ? "Contoh: buat naga tanah lengkap · ingat: semua naga sayapnya kelelawar · ubah HP jadi 300" : "Tanya atau minta ubah entri ini…" });
  const send = el("button", { type: "button", class: "primary" }, "Kirim");
  const memBox = el("details", { class: "memory" });
  const box = el("fieldset", { class: "askbox chat", hidden: true }, el("legend", {}, `Chat Claude · ${who}`), list, el("div", { class: "chat-input" }, req, send), memBox);
  const drawList = () => {
    const msgs = chatFor(p, key);
    list.replaceChildren(
      ...(msgs.length
        ? msgs.slice(-30).map((m) => el("div", { class: `msg ${m.role}` }, el("small", {}, m.role === "user" ? "Kamu" : "Claude"), el("p", {}, m.text)))
        : [el("p", { class: "muted" }, `Belum ada chat untuk ${who}. Tiap mob/model/NPC/item punya chat sendiri; Memori di bawah berlaku untuk semuanya.`)]),
    );
    requestAnimationFrame(() => (list.scrollTop = list.scrollHeight));
  };
  const drawMem = () => {
    const mem = p.memory ?? [];
    memBox.replaceChildren(
      el("summary", {}, `Memori Claude (${mem.length})`),
      mem.length
        ? el("ol", {}, mem.map((m, i) => el("li", {}, m, " ", el("button", { type: "button", class: "icon danger", title: "Lupakan", onclick: () => (p.memory.splice(i, 1), save(), drawMem()) }, "✕"))))
        : el("p", { class: "muted" }, 'Kosong. Tulis misalnya "ingat: semua naga sayapnya kelelawar".'),
      el("div", { class: "row" },
        el("input", { type: "text", placeholder: "Tambah ingatan manual…", onkeydown: (ev) => {
          if (ev.key !== "Enter" || !ev.target.value.trim()) return;
          (p.memory ??= []).push(ev.target.value.trim());
          save();
          drawMem();
        } }),
        el("button", { type: "button", onclick: async () => {
          if (!(await confirmDialog(`Hapus riwayat chat ${who}? Chat entri lain dan Memori tetap disimpan.`, "Hapus chat"))) return;
          p.chat = (p.chat ?? []).filter((m) => msgKey(m) !== key);
          save();
          drawList();
        } }, "Hapus chat entri ini"),
      ),
    );
  };
  drawList();
  drawMem();
  claudeCapability("sample")().then((sample) => {
    if (!sample) return;
    box.hidden = false;
    const go = async () => {
      const message = req.value.trim();
      if (!message) return;
      send.disabled = req.disabled = true;
      list.append(el("div", { class: "msg user" }, el("small", {}, "Kamu"), el("p", {}, message)), el("p", { class: "muted typing" }, "Claude sedang menulis…"));
      list.scrollTop = list.scrollHeight;
      try {
        const spellIds = kind === "mobs" ? buildSpells(p.spells).map((s) => s.id) : [];
        const o = { kind, kindLabel: KINDS[kind]?.label ?? kind, schema: SCHEMAS[kind], entry, project: p, message, spellIds, chatKey: key };
        const out = await sample(chatPrompt(o), { modelTier: "default", cache: false });
        const res = applyChatAnswer(o, out.text);
        stampEntries(p);
        // entri yang baru dibuat Claude membawa awal percakapannya sendiri
        if (res.created) pushChat(p, res.messages.map((m) => ({ ...m, key: chatKey(kind, res.created.main) })));
        if (res.created) state.selected[kind] = p[kind].indexOf(res.created.main);
        save();
        render();
        const parts = [];
        if (res.changed.length) parts.push(`${res.changed.length} field diubah`);
        if (res.created) parts.push(`${res.created.main.name} dibuat`);
        if (res.remembered.length) parts.push(`${res.remembered.length} hal diingat`);
        setStatus(parts.length ? `Claude: ${parts.join(", ")}. Cek sebelum ekspor.` : "Claude menjawab.");
      } catch (e) {
        list.querySelector(".typing")?.remove();
        list.append(el("p", { class: "err" }, "✕ ", e?.code === "rate_limited" ? "Terlalu sering, tunggu sebentar." : e?.code === "not_granted" ? "Izin bertanya ke Claude ditolak." : `Gagal: ${e?.message ?? e}`));
        send.disabled = req.disabled = false;
      }
    };
    send.onclick = go;
    req.onkeydown = (ev) => {
      if (ev.key === "Enter" && !ev.shiftKey && !matchMedia("(pointer: coarse)").matches) {
        ev.preventDefault();
        go();
      }
    };
  });
  return box;
}

function onEdit(rerenderForm = false) {
  save();
  if (state.tab === "shaders") schedule3d(rerenderForm ? 600 : 40);
  else if (HAS_VIEW.includes(state.tab)) schedule3d();
  if (rerenderForm) render();
  else {
    renderPreview();
    // judul di daftar ikut berubah
    const li = document.querySelector(".entries li.sel .entry");
    if (li) li.textContent = SCHEMAS[state.tab].title(currentEntry());
  }
}

function renderField(entry, f) {
  const pick = f.pick ?? (ITEM_FIELDS.has(f.key) ? "item" : "");
  const id = `f-${f.key.replace(/\./g, "-")}`;
  const value = getPath(entry, f.key);
  const help = f.help ? el("small", { class: "help" }, f.help) : null;
  let input;

  switch (f.type) {
    case "text":
    case "number":
    case "color":
      input = el("input", {
        id,
        type: f.type,
        value: value ?? "",
        placeholder: f.placeholder,
        min: f.min,
        max: f.max,
        step: f.step ?? (f.type === "number" ? "any" : undefined),
        list: pick ? `${pick}-ids` : undefined,
        oninput: (ev) => {
          const v = f.type === "number" ? (ev.target.value === "" ? "" : Number(ev.target.value)) : ev.target.value;
          if (f.autoId) {
            const idInput = $("#f-id");
            const prevAuto = slug(getPath(entry, f.key));
            if (idInput && (!entry.id || entry.id === prevAuto)) {
              entry.id = slug(v);
              idInput.value = entry.id;
            }
          }
          setPath(entry, f.key, v);
          onEdit();
        },
        // kolom lain ikut muncul/hilang setelah blok atau barang dipilih
        onchange: pick && f.pick ? () => onEdit(true) : undefined,
      });
      if (pick) {
        const field = input;
        input = el("div", { class: "pickrow" }, field, el("button", { type: "button", onclick: async () => {
          const v = await openItemPicker(state.project, field.value, pick === "block");
          if (!v) return;
          field.value = v;
          setPath(entry, f.key, v);
          onEdit(Boolean(f.pick));
        } }, "Pilih…"));
      }
      break;
    case "range": {
      const out = el("output", { for: id }, String(value));
      input = el(
        "div",
        { class: "range" },
        el("input", { id, type: "range", min: f.min, max: f.max, step: f.step, value, oninput: (ev) => ((out.textContent = ev.target.value), setPath(entry, f.key, Number(ev.target.value)), onEdit()) }),
        out,
      );
      break;
    }
    case "textarea":
      input = el("textarea", { id, rows: 5, oninput: (ev) => (setPath(entry, f.key, ev.target.value), onEdit()) });
      input.value = value ?? "";
      break;
    case "select":
      input = el(
        "select",
        { id, onchange: (ev) => (setPath(entry, f.key, typeof value === "number" ? Number(ev.target.value) : ev.target.value), onEdit(true)) },
        fieldOptions(f, state.project).map(([v, label]) => el("option", { value: v, selected: v === value }, label)),
      );
      break;
    case "template":
      input = el(
        "select",
        {
          id,
          onchange: async (ev) => {
            const v = ev.target.value;
            if (!v) return;
            const dirty = f.apply ? true : entry.parts?.length;
            if (dirty && !(await confirmDialog(f.confirm ?? "Ganti template? Badan dan bagian yang sudah diatur akan ditimpa.", "Ya, ganti"))) {
              ev.target.value = value ?? "";
              return;
            }
            (f.apply ?? applyTemplate)(entry, v);
            onEdit(true);
          },
        },
        el("option", { value: "", selected: !value }, "— pilih —"),
        f.options.map(([v, label]) => el("option", { value: v, selected: v === value }, label)),
      );
      break;
    case "extras": {
      const list = () => String(entry[f.key] ?? "").split(/[\s,]+/).filter(Boolean);
      const options = fieldOptions(f, state.project);
      const chips = el("div", { class: "chips" });
      const draw = () =>
        chips.replaceChildren(
          ...list().map((x) =>
            el("span", { class: "chip" }, (options.find(([k]) => k === x || k === "minecraft:" + x)?.[1] ?? x) + " ", el("button", { type: "button", class: "icon", title: "Hapus", onclick: () => ((entry[f.key] = list().filter((y) => y !== x).join(", ")), draw(), onEdit()) }, "✕")),
          ),
        );
      draw();
      const pick = el(
        "select",
        {
          id,
          onchange: (ev) => {
            const v = ev.target.value;
            ev.target.value = "";
            if (!v || list().includes(v)) return;
            entry[f.key] = [...list(), v].join(", ");
            draw();
            onEdit();
          },
        },
        el("option", { value: "" }, f.add ?? "+ tambah partikel vanilla…"),
        options.map(([k, l]) => el("option", { value: k }, `${l} (${k.replace("minecraft:", "")})`)),
      );
      input = el("div", {}, chips, pick);
      break;
    }
    case "drops":
      input = renderDrops(entry, f.key, id, f.add);
      break;
    case "rows":
      input = renderRows(entry, f, id);
      break;
    case "parts":
      input = renderParts(entry);
      break;
    case "action":
      input = el(
        "button",
        {
          id,
          type: "button",
          onclick: () => {
            const msg = f.run(entry, state.project);
            if (msg) setStatus(msg);
            onEdit(true);
          },
        },
        f.button,
      );
      break;
    case "checkbox":
      return el(
        "div",
        { class: "field check" },
        el("label", {}, el("input", { id, type: "checkbox", checked: Boolean(value), onchange: (ev) => (setPath(entry, f.key, ev.target.checked), onEdit(true)) }), " ", f.label),
        help,
      );
    case "multi": {
      const cur = new Set(value ?? []);
      const options = fieldOptions(f, state.project);
      if (!options.length && f.empty) {
        input = el("p", { class: "muted", id }, f.empty);
        break;
      }
      input = el(
        "div",
        { class: "multi", id },
        options.map(([v, label]) =>
          el(
            "label",
            {},
            el("input", {
              type: "checkbox",
              checked: cur.has(v),
              onchange: (ev) => {
                ev.target.checked ? cur.add(v) : cur.delete(v);
                setPath(entry, f.key, [...cur]);
                onEdit(Boolean(f.empty));
              },
            }),
            " ",
            label,
          ),
        ),
      );
      break;
    }
    case "file": {
      const info = value?.name ? el("span", { class: "muted" }, ` ${value.name} `) : null;
      const clear = value ? el("button", { type: "button", class: "icon danger", onclick: () => (setPath(entry, f.key, null), onEdit(true)) }, "hapus") : null;
      const thumb = value?.dataUrl ? el("img", { class: "thumb", src: value.dataUrl, alt: "" }) : null;
      input = el(
        "div",
        { class: "filebox" },
        el("input", {
          id,
          type: "file",
          accept: f.accept,
          onchange: async (ev) => {
            const file = ev.target.files?.[0];
            if (!file) return;
            if (file.size > 2 * 1024 * 1024) {
              setStatus(`File ${file.name} lebih dari 2 MB, terlalu besar untuk disimpan di proyek.`, true);
              return;
            }
            const data = f.read === "text" ? await file.text() : await readDataUrl(file);
            setPath(entry, f.key, f.read === "text" ? { name: file.name, text: data } : { name: file.name, dataUrl: data });
            onEdit(true);
          },
        }),
        thumb,
        info,
        clear,
      );
      break;
    }
    case "grid":
      input = renderGrid(entry, id);
      break;
    default:
      input = el("span", {}, `field ${f.type}?`);
  }
  return el("div", { class: "field" }, el("label", { for: id }, f.label), input, help);
}

function readDataUrl(file) {
  return new Promise((resolve, reject) => {
    const r = new FileReader();
    r.onload = () => resolve(r.result);
    r.onerror = reject;
    r.readAsDataURL(file);
  });
}

/** Daftar baris dengan kolom tetap (pohon, tanaman, mob, fase). */
function renderRows(entry, f, id) {
  const rows = (entry[f.key] ??= []);
  const cell = (row, c) => {
    if (c.type === "number") return el("input", { type: "number", min: c.min, max: c.max, step: c.step ?? 1, value: row[c.key], "aria-label": c.label, oninput: (ev) => ((row[c.key] = ev.target.value === "" ? "" : Number(ev.target.value)), onEdit()) });
    if (c.type === "select") return el("select", { "aria-label": c.label, onchange: (ev) => ((row[c.key] = ev.target.value), onEdit()) }, fieldOptions(c, state.project).map(([k, l]) => el("option", { value: k, selected: k === row[c.key] }, l)));
    const b = el("button", { type: "button", class: "blockpick", title: row[c.key], onclick: async () => {
      const v = await openItemPicker(state.project, row[c.key], true);
      if (v) ((row[c.key] = v), (b.textContent = v.replace("minecraft:", "")), onEdit());
    } }, String(row[c.key] || "pilih…").replace("minecraft:", ""));
    return b;
  };
  const table = el(
    "table",
    { class: "ptable" },
    el("tr", {}, f.columns.map((c) => el("th", {}, c.label)), el("th", {})),
    rows.map((row, i) => el("tr", {}, f.columns.map((c) => el("td", {}, cell(row, c))), el("td", {}, el("button", { type: "button", class: "icon danger", title: "Hapus", onclick: () => (rows.splice(i, 1), onEdit(true)) }, "✕")))),
  );
  return el("div", { id }, rows.length ? el("div", { class: "tablewrap" }, table) : null, el("button", { type: "button", onclick: () => (rows.push(f.make(state.project)), onEdit(true)) }, f.add));
}

function renderParts(entry) {
  entry.parts ??= [];
  const colorOpts = [["main", "utama"], ["second", "kedua"], ["accent", "aksen"], ["armor", "zirah"]];
  const num = (p, k, min, max) =>
    el("input", { type: "number", min, max, value: p[k], oninput: (ev) => ((p[k] = Number(ev.target.value)), onEdit()) });
  const t = el("table", { class: "ptable parts" }, el("tr", {}, ["Bagian", "Jumlah", "Ruas", "Lebar", "Tinggi", "Panjang", "Warna", ""].map((h) => el("th", {}, h))));
  entry.parts.forEach((p, i) => {
    t.append(
      el(
        "tr",
        {},
        el("td", {}, el("select", { onchange: (ev) => ((p.type = ev.target.value), onEdit(true)) }, Object.entries(PART_TYPES).map(([k, l]) => el("option", { value: k, selected: k === p.type }, l)))),
        el("td", {}, num(p, "count", 0, 16)),
        el("td", {}, num(p, "seg", 1, 12)),
        el("td", {}, num(p, "w", 1, 64)),
        el("td", {}, num(p, "h", 1, 64)),
        el("td", {}, num(p, "d", 1, 64)),
        el("td", {}, el("select", { onchange: (ev) => ((p.color = ev.target.value), onEdit()) }, [...colorOpts, ...(/^#[0-9a-f]{6}$/i.test(p.color ?? "") ? [[p.color, "sendiri"]] : [])].map(([k, l]) => el("option", { value: k, selected: k === p.color }, l)))),
        el("td", {}, el("button", { type: "button", class: "icon danger", title: "Hapus", onclick: () => (entry.parts.splice(i, 1), onEdit(true)) }, "✕")),
      ),
    );
    if (p.type === "hiasan") {
      // baris kedua khusus hiasan: tempel di mana, bentuk apa, warna sendiri, menyala
      t.append(
        el(
          "tr",
          { class: "decor" },
          el(
            "td",
            { colspan: 8 },
            "Tempel di ",
            el("select", { onchange: (ev) => ((p.on = ev.target.value), onEdit()) }, Object.entries(DECOR_ON).map(([k, l]) => el("option", { value: k, selected: k === (p.on ?? "punggung") }, l))),
            " bentuk ",
            el("select", { onchange: (ev) => ((p.shape = ev.target.value), onEdit()) }, Object.entries(DECOR_SHAPES).map(([k, l]) => el("option", { value: k, selected: k === (p.shape ?? "kristal") }, l))),
            " warna sendiri ",
            el("input", { type: "color", value: /^#[0-9a-f]{6}$/i.test(p.color) ? p.color : "#9fe8ff", oninput: (ev) => ((p.color = ev.target.value), onEdit()) }),
            " ",
            el("label", {}, el("input", { type: "checkbox", checked: Boolean(p.glow), onchange: (ev) => ((p.glow = ev.target.checked), onEdit()) }), " menyala"),
          ),
        ),
      );
    }
  });
  const addBtn = el("button", { type: "button", onclick: () => (entry.parts.push({ type: "duri", count: 3, seg: 1, w: 2, h: 3, d: 2, color: "accent" }), onEdit(true)) }, "+ Bagian");
  return el("div", {}, el("div", { class: "tablewrap" }, t), addBtn);
}

// ---------------- pratinjau SFX ----------------
async function updateSfxPanel(box) {
  const entry = currentEntry();
  box.replaceChildren(el("h3", {}, "Dengar"));
  if (!entry) return box.append(el("p", { class: "muted" }, "Pilih atau tambah suara."));
  const { renderSfx, SAMPLE_RATE } = await import("./gen/sfx.js");
  const { playSamples, drawWave, stopAll } = await import("./audio.js");
  const samples = renderSfx(entry);
  const cv = el("canvas", { class: "wave", width: 600, height: 120 });
  drawWave(cv, samples);
  const play = () => (stopAll(), playSamples(samples));
  box.append(
    cv,
    el(
      "div",
      { class: "animbar" },
      el("button", { type: "button", class: "primary", onclick: play }, "▶ Putar"),
      el("button", { type: "button", onclick: () => { for (let i = 0; i < 3; i++) playSamples(samples, i * 0.18); } }, "Putar 3x cepat"),
      el("span", { class: "muted" }, ` ${(samples.length / SAMPLE_RATE).toFixed(2)} detik · suara di game sama dengan yang ini (file WAV yang sama)`),
    ),
  );
  if (state.autoplay) play();
  state.autoplay = false;
}

// ---------------- pratinjau skill ----------------
async function updateSkill3d(box) {
  const s = { ...SKILL_DEFAULTS, ...currentEntry() };
  const stage = el("div", { class: "stage" });
  const bar = el("div", { class: "animbar" });
  box.replaceChildren(el("h3", {}, "Pratinjau skill"), stage, bar);
  if (!currentEntry()) return stage.append(el("p", { class: "muted" }, "Pilih atau tambah skill."));
  stage.append(el("p", { class: "muted" }, "Memuat penampil…"));
  const rgb = (hex) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255);
  const cfg = { elements: [{ key: "utama", name: "utama", rgb: rgb(s.color) }, { key: "kedua", name: "kedua", rgb: rgb(s.color2) }] };
  try {
    const [{ createStage }, fx] = await Promise.all([import("./vfx_preview.js"), import("./gen/spellfx.js")]);
    const { plan, range, length, camera } = fx.spellPreviewPlan({ elements: ["utama", "kedua"], kind: s.kind, range: Number(s.range) || 8, radius: Number(s.radius) || 1, castTicks: (Number(s.castSeconds) || 0) * 20 });
    if (!stage.isConnected) return;
    const st = await createStage(stage, { dummyAt: [0, 0, -range], caster: true, target: [0, 1, -range / 2], camera });
    // Tab sudah berpindah selagi penampil dimuat
    if (!stage.isConnected) return st.dispose();
    const cache = new Map();
    for (const step of plan) {
      const b = fx.planParticle(cache, cfg, step);
      if (!b.errors?.length) st.add(b.particle, b.previewPng, { pos: step.at(0), delay: step.delay, repeat: length });
    }
    viewer3d?.dispose();
    viewer3d = st;
  } catch (e) {
    stage.replaceChildren(el("p", { class: "err" }, String(e?.message ?? e)));
  }
  const dps = skillDps(s);
  const users = usersOf(s.id, state.project);
  bar.append(
    el("button", { type: "button", onclick: () => update3d() }, "Putar ulang"),
    el("span", { class: "muted" }, ` ${dps ? `Rata-rata ${dps.toFixed(1)} damage per detik kalau semua kena (zombie sekitar 3) · ` : ""}${users.length ? `dipakai ${users.join(", ")} · ` : ""}gambaran bentuk dan warna, efek di game sedikit berbeda. Ungu = perapal, abu-abu = sasaran, 1 kotak lantai = 1 blok.`),
  );
}

// ---------------- pratinjau VFX ----------------
async function updateVfx3d(box) {
  const entry = currentEntry();
  const stage = el("div", { class: "stage" });
  const bar = el("div", { class: "animbar" });
  box.replaceChildren(el("h3", {}, "Pratinjau efek"), stage, bar);
  if (!entry) return stage.append(el("p", { class: "muted" }, "Pilih atau tambah efek."));
  const b = buildVfx({ ...VFX_DEFAULTS, ...entry, id: entry.id || "pratinjau" }, state.project.namespace);
  if (b.errors.length) return stage.append(el("p", { class: "err" }, b.errors.join(" ")));
  stage.append(el("p", { class: "muted" }, "Memuat penampil…"));
  try {
    const { createStage, flatPng } = await import("./vfx_preview.js");
    const st = await createStage(stage, { view: Math.max(6, (Number(entry.radius) || 1) * 3 + 4) });
    const v = { ...VFX_DEFAULTS, ...entry };
    const len = (v.mode === "aliran" ? Number(v.duration) : 0.1) + Number(v.lifeMax) + 0.6;
    st.add(b.particle, b.previewPng, { pos: [0, 0.1, 0], repeat: len });
    // partikel vanilla: hanya penanda kira-kira (tekstur & gerak asli ada di game)
    for (const x of b.extras) {
      const mark = buildVfx({ ...VFX_DEFAULTS, id: "x", mode: "ledakan", count: 12, shape: "bola", radius: 0.3, speed: 2, drag: 2, lifeMin: 0.4, lifeMax: 0.8, sizeStart: 0.2, sizeEnd: 0.05, colorStart: "#ffffff", colorEnd: "#ffffff", glow: true }, "pv");
      st.add(mark.particle, flatPng("#cccccc"), { pos: [0, 0.6, 0], repeat: len });
    }
    viewer3d = st;
    bar.replaceChildren(
      el("button", { type: "button", onclick: () => update3d() }, "Putar ulang"),
      el("span", { class: "muted" }, ` ±${b.total} partikel · kotak grid = 1 blok · boneka = tinggi pemain` + (b.extras.length ? ` · partikel vanilla hanya ditandai titik abu-abu` : "")),
    );
  } catch (e) {
    stage.replaceChildren(el("p", { class: "err" }, String(e?.message ?? e)));
  }
}

// ---------------- pratinjau shader ----------------
async function updateShaderPanel(box) {
  const entry = currentEntry();
  // Selama entrinya sama cukup nilainya yang diganti, supaya penggeser terasa langsung.
  if (viewer3d?.kind === "shader" && viewer3d.canvas.isConnected) {
    try {
      viewer3d.update(entry);
      $("#shader-cost").textContent = shaderCost(entry);
    } catch (e) {
      setStatus(String(e?.message ?? e), true);
    }
    return;
  }
  const stage = el("div", { class: "stage" }), bar = el("div", { class: "animbar" });
  box.replaceChildren(el("h3", {}, "Pratinjau shader"), stage, bar);
  if (!entry) return stage.append(el("p", { class: "muted" }, "Pilih atau tambah shader."));
  stage.append(el("p", { class: "muted" }, "Memuat pratinjau…"));
  try {
    const { createShaderPreview } = await import("./shader_preview.js");
    if (state.tab !== "shaders" || !stage.isConnected || currentEntry() !== entry) return;
    viewer3d = createShaderPreview(stage, entry);
    const { view } = viewer3d;
    const clock = (h) => `${String(Math.floor(h)).padStart(2, "0")}.${String(Math.round((h % 1) * 60)).padStart(2, "0")}`;
    const time = el("output", {}, clock(view.hour));
    const slider = el("input", { type: "range", min: 0, max: 23.75, step: 0.25, value: view.hour, "aria-label": "Jam", oninput: (ev) => ((view.hour = Number(ev.target.value)), (time.textContent = clock(view.hour))) });
    const jump = (label, hour) => el("button", { type: "button", onclick: () => ((slider.value = view.hour = hour), (time.textContent = clock(hour))) }, label);
    const cave = el("button", { type: "button", class: view.cave ? "active" : "", onclick: () => ((view.cave = !view.cave), cave.classList.toggle("active", view.cave)) }, "Dalam gua");
    bar.replaceChildren(
      el("label", { class: "range" }, "Jam", slider, time),
      jump("Pagi", 7), jump("Siang", 11), jump("Senja", 17.5), jump("Malam", 23), cave,
      el("span", { class: "muted" }, " Perkiraan beban: ", el("b", { id: "shader-cost" }, shaderCost(entry)), ". Geser untuk memutar, roda untuk mendekat. Rumus cahayanya sama dengan di game; dunia dan teksturnya hanya contoh."),
    );
  } catch (e) {
    stage.replaceChildren(el("p", { class: "err" }, String(e?.message ?? e)));
  }
}

// ---------------- pratinjau 3D ----------------
let viewer3d;
let timer3d;
let anim3d = "";
function schedule3d(delay = 600) {
  clearTimeout(timer3d);
  timer3d = setTimeout(update3d, delay);
}

/** Data model untuk pratinjau dari entri yang sedang dibuka (atau null). */
function previewSource(entry) {
  if (!entry) return null;
  if (state.tab === "models") {
    const m = buildModel({ ...SCHEMAS.models.defaults, ...entry, id: entry.id || "pratinjau" });
    return m.errors.length ? { error: m.errors.join(" ") } : { geo: m.geo, png: m.png, anim: m.anim, info: m.stats, breath: m.breath };
  }
  if (entry.model === "auto") {
    const m = buildModel(autoModelSpec({ ...SCHEMAS[state.tab].defaults, ...entry }));
    if (m.errors.length) return { error: m.errors.join(" ") };
    return { geo: m.geo, png: entry.textureFile?.dataUrl ?? m.png, anim: m.anim, info: m.stats, breath: m.breath };
  }
  if (entry.model === "gen") {
    const spec = modelMap(state.project).get(entry.modelRef);
    if (!spec) return { error: "Pilih model dari tab Model untuk melihat pratinjau." };
    const m = buildModel(spec);
    if (m.errors.length) return { error: m.errors.join(" ") };
    return { geo: m.geo, png: entry.textureFile?.dataUrl ?? m.png, anim: m.anim, info: m.stats, breath: m.breath };
  }
  if (entry.model === "custom" && entry.geoFile?.text) {
    if (!entry.textureFile?.dataUrl) return { error: "Upload tekstur .png untuk melihat pratinjau." };
    try {
      return { geo: JSON.parse(entry.geoFile.text), png: entry.textureFile.dataUrl, anim: entry.animFile?.text ? JSON.parse(entry.animFile.text) : undefined };
    } catch {
      return { error: "File model/animasi bukan JSON yang valid." };
    }
  }
  return { error: "Pratinjau 3D tersedia untuk model dari generator model atau model Blockbench + tekstur." };
}

async function update3d() {
  const box = $("#view3d");
  if (!box) return;
  if (state.tab === "shaders") return updateShaderPanel(box);
  viewer3d?.dispose();
  viewer3d = undefined;
  if (state.tab === "vfx") return updateVfx3d(box);
  if (state.tab === "sfx") return updateSfxPanel(box);
  if (state.tab === "skills") return updateSkill3d(box);
  if (state.tab === "worldgen") {
    const entry = currentEntry();
    if (!entry) return box.replaceChildren(el("p", { class: "muted" }, "Pilih atau tambah isi dunia."));
    return renderWorldPreview(box, { entry, project: state.project, el });
  }
  const src = previewSource(currentEntry());
  const stage = el("div", { class: "stage" });
  const bar = el("div", { class: "animbar" });
  box.replaceChildren(el("h3", {}, "Pratinjau 3D"), stage, bar);
  if (!src || src.error) {
    stage.append(el("p", { class: "muted" }, src?.error ?? "Pilih atau tambah entri."));
    return;
  }
  stage.append(el("p", { class: "muted" }, "Memuat penampil…"));
  try {
    const { showModel } = await import("./preview3d.js");
    // partikel semburan = file .particle.json yang SAMA dengan yang masuk ke game (diputar Wintersky)
    const particles = {};
    if (src.breath && src.breath !== "none") {
      const { layers, texture } = breathLayers(src.breath, "mineadd", "pratinjau");
      for (const l of layers) particles[l.key] = { json: l.json, png: texture.png };
    }
    viewer3d = await showModel(stage, { geo: src.geo, png: src.png, anim: src.anim, particles });
    const ATK = { attack: "Serang", attack_claw: "Cakar", attack_tail: "Sabet ekor", attack_stomp: "Hentak", attack_wing: "Kepak sayap", attack_tentacle: "Cambuk tentakel", attack_breath: "Semburan", idle: "Diam", walk: "Jalan", fly: "Terbang" };
    const label = (n) => ATK[n.split(".").pop()] ?? n.split(".").pop();
    const btns = [["", "Pose"], ...viewer3d.animations.map((n) => [n, label(n)])];
    const draw = () =>
      bar.replaceChildren(
        ...btns.map(([n, l]) => el("button", { type: "button", class: n === anim3d ? "active" : "", onclick: () => ((anim3d = n), viewer3d?.play(n), draw()) }, l)),
        src.info ? el("span", { class: "muted" }, ` ${src.info.cubes} kubus · tekstur ${src.info.texture}`) : null,
      );
    if (!viewer3d.animations.includes(anim3d)) anim3d = "";
    viewer3d.play(anim3d);
    draw();
  } catch (e) {
    stage.replaceChildren(el("p", { class: "err" }, String(e?.message ?? e)));
  }
}

const ITEM_FIELDS = new Set(["tameItem", "resultItem", "input"]);

/** Editor drop: baris item + jumlah + peluang. Disimpan sebagai teks "item min-max peluang%" per baris. */
function renderDrops(entry, key, id, add = "+ Tambah drop") {
  const rows = String(entry[key] ?? "")
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean)
    .map((l) => parseDropLine(l) ?? { item: l, min: 1, max: 1, chance: 1, bad: true });
  const names = new Map(allItems(state.project).map((it) => [it.id, it.name]));
  const write = () => {
    entry[key] = rows.map((r) => `${r.item} ${r.min === r.max ? r.min : `${r.min}-${r.max}`}${r.chance < 1 ? ` ${Math.round(r.chance * 1000) / 10}%` : ""}`).join("\n");
    onEdit();
  };
  const box = el("div", { class: "drops", id });
  const draw = () => {
    box.replaceChildren(
      ...rows.map((r, i) =>
        el(
          "div",
          { class: "droprow" },
          el("button", { type: "button", class: "dropitem", onclick: async () => {
            const v = await openItemPicker(state.project, r.item);
            if (v) ((r.item = v), write(), draw());
          } }, el("span", {}, names.get(r.item) ?? (r.bad ? "baris tidak terbaca" : "item tidak dikenal")), el("small", {}, r.item)),
          el("label", {}, "jumlah ", el("input", { type: "number", min: 0, max: 64, value: r.min, "aria-label": "jumlah minimal", oninput: (ev) => ((r.min = Math.max(0, Number(ev.target.value) || 0)), (r.max = Math.max(r.max, r.min)), write()) }),
            "–", el("input", { type: "number", min: 0, max: 64, value: r.max, "aria-label": "jumlah maksimal", oninput: (ev) => ((r.max = Math.max(r.min, Number(ev.target.value) || 0)), write()) })),
          el("label", {}, "peluang ", el("input", { type: "number", min: 1, max: 100, value: Math.round(r.chance * 1000) / 10, "aria-label": "peluang persen", oninput: (ev) => ((r.chance = Math.min(100, Math.max(0.1, Number(ev.target.value) || 100)) / 100), write()) }), "%"),
          el("button", { type: "button", class: "icon danger", title: "Hapus", onclick: () => (rows.splice(i, 1), write(), draw()) }, "✕"),
        ),
      ),
      el("button", { type: "button", onclick: async () => {
        const v = await openItemPicker(state.project, "");
        if (v) (rows.push({ item: v, min: 1, max: 1, chance: 1 }), write(), draw());
      } }, add),
    );
  };
  draw();
  return box;
}

function renderGrid(entry, id) {
  const size = gridSize(entry);
  entry.grid ??= [];
  const table = el("table", { class: `grid g${size}`, id });
  for (let y = 0; y < size; y++) {
    const tr = el("tr");
    for (let x = 0; x < size; x++) {
      const v = entry.grid[y]?.[x] ?? "";
      tr.append(
        el(
          "td",
          {},
          el("input", {
            value: v,
            list: "item-ids",
            "aria-label": `baris ${y + 1} kolom ${x + 1}`,
            "data-x": x,
            "data-y": y,
            oninput: (ev) => {
              entry.grid[y] ??= [];
              entry.grid[y][x] = ev.target.value.trim();
              onEdit();
            },
          }),
        ),
      );
    }
    table.append(tr);
  }
  const clear = el("button", { type: "button", onclick: () => ((entry.grid = []), onEdit(true)) }, "Kosongkan pola");
  return el("div", {}, table, clear);
}

// ---------------- pratinjau ----------------
function renderPreview() {
  const box = $("#preview");
  if (!box) return;
  const entry = currentEntry();
  box.replaceChildren();
  updateDatalist();
  if (!entry) return;
  const spellIds = state.tab === "mobs" ? new Set(buildSpells(state.project.spells).map((s) => s.id)) : undefined;
  const res = KINDS[state.tab].gen(entry, state.project, { spellIds, models: modelMap(state.project) });
  const msgs = el("div", { class: "msgs" });
  for (const e of res.errors) msgs.append(el("p", { class: "err" }, "✕ ", e));
  for (const w of res.warnings) msgs.append(el("p", { class: "warn" }, "! ", w));
  box.append(el("h3", {}, "Hasil"), msgs);
  if (res.errors.length) return;
  // Skill dan Dunia hanya ada di mod Java. Pintu masuk tiap program shader hanya berisi satu #include, jadi tidak perlu ditampilkan.
  const files = res.java ? javaView(res.java, state.project.namespace) : res.files.filter((f) => !/^shaderpacks\/.+\/world\d\//.test(f.path));
  if (!files.length) return;
  if (state.previewFile >= files.length) state.previewFile = 0;
  const tabs = el(
    "div",
    { class: "filetabs" },
    files.map((f, i) =>
      el("button", { type: "button", class: i === state.previewFile ? "active" : "", onclick: () => ((state.previewFile = i), renderPreview()) }, f.path.split("/").pop()),
    ),
  );
  const f = files[state.previewFile];
  const content = typeof f.content === "string" ? f.content : `(file biner, ${f.content.length} byte)`;
  box.append(
    tabs,
    el("div", { class: "path" }, f.root || res.java ? f.path : `bedrock/${f.path}`, " ", typeof f.content === "string" ? el("button", { type: "button", onclick: () => copy(content) }, "Salin") : null),
    el("pre", { class: "code" }, content),
  );
  for (const s of res.snippets) {
    box.append(el("div", { class: "path" }, `Tempel ke ${s.target}`, " ", el("button", { type: "button", onclick: () => copy(s.text) }, "Salin")), el("pre", { class: "code small" }, s.text));
  }
}

/** Potongan content.json + file lain dari satu entri Java. */
function javaView({ files, lang, ...lists }, ns) {
  return [
    { path: `data/${ns}/mineadd/content.json`, content: json(lists) },
    { path: `assets/${ns}/lang/id_id.json`, content: json(lang) },
    ...files.map((f) => (typeof f.content === "string" && f.content.length > 20000 ? { ...f, content: `${f.content.slice(0, 20000)}…` } : f)),
  ];
}

function updateDatalist() {
  const dl = $("#item-ids");
  const key = [...state.project.items, ...state.project.worldgen].map((i) => i.id + i.name + i.type).join("|");
  if (dl.dataset.key === key) return;
  dl.dataset.key = key;
  const fill = (node, list) => node.replaceChildren(...list.map((it) => el("option", { value: it.id, label: it.name })));
  fill(dl, allItems(state.project));
  fill($("#block-ids"), allBlocks(state.project));
}

async function copy(text) {
  try {
    await navigator.clipboard.writeText(text);
    setStatus("Disalin.");
  } catch {
    setStatus("Browser menolak akses clipboard. Blok teks lalu salin manual.", true);
  }
}

// ---------------- ekspor ----------------
function renderExport(main) {
  const result = generateAll(state.project);
  const box = el("section", { class: "export" });
  box.append(el("h2", {}, "Ekspor"));
  for (const e of result.projectErrors) box.append(el("p", { class: "err" }, "✕ ", e));
  const table = el("table", { class: "problems" }, el("tr", {}, el("th", {}, "Jenis"), el("th", {}, "ID"), el("th", {}, "Status")));
  for (const p of result.problems) {
    const status = p.errors.length
      ? el("span", { class: "err" }, `✕ ${p.errors.join(" ")}`)
      : p.warnings.length
        ? el("span", { class: "warn" }, `! ${p.warnings.length} peringatan`)
        : el("span", { class: "ok" }, "✓ siap");
    table.append(el("tr", {}, el("td", {}, p.label), el("td", {}, p.id), el("td", {}, status)));
  }
  box.append(result.problems.length ? table : el("p", { class: "muted" }, "Belum ada konten."));

  const blocked = result.projectErrors.length > 0;
  const skipped = result.problems.filter((p) => p.errors.length).length;
  const files = blocked ? [] : exportFiles(state.project, result);
  box.append(
    el("p", {}, `${result.files.length} file add-on akan dibuat.`, skipped ? ` ${skipped} entri dilewati karena error.` : ""),
  );
  const off = blocked || !result.files.length;
  const built = off ? null : buildPacks(state.project, result);
  // hanya manifest = belum ada isi yang bisa dipasang (sihir saja ikut add-on sihir, bukan paket ini)
  const packs = built && (built.bp.length > 1 || built.rp.length > 1) ? built : null;
  const ns = state.project.namespace;
  box.append(
    el("h3", {}, "Pasang langsung ke Minecraft"),
    el(
      "div",
      { class: "row export-buttons" },
      el("button", { class: "primary", id: "download-mcaddon", disabled: !packs, onclick: () => downloadPack(`${ns}.mcaddon`, mcaddonBytes(state.project, packs)) }, "Unduh .mcaddon"),
      el("button", { id: "download-bp", disabled: !packs || packs.bp.length < 2, onclick: () => downloadPack(`${ns}_BP.mcpack`, mcpackBytes(packs, "bp")) }, "BP .mcpack"),
      el("button", { id: "download-rp", disabled: !packs || packs.rp.length < 2, onclick: () => downloadPack(`${ns}_RP.mcpack`, mcpackBytes(packs, "rp")) }, "RP .mcpack"),
    ),
    el(
      "p",
      { class: "muted" },
      "Buka file .mcaddon di HP/PC, Minecraft akan mengimpornya sendiri. Lalu aktifkan pack di pengaturan dunia (Behavior + Resource). Versi pack naik tiap unduhan, jadi Minecraft memakai yang terbaru.",
    ),
    ...(!off && !packs ? [el("p", { class: "muted" }, "Belum ada mob, NPC, item, model, VFX, atau SFX untuk dipaket.")] : []),
    ...(packs ? packs.notes.map((n) => el("p", { class: "warn" }, "! ", n)) : []),
    el("h3", {}, `Mod Java (${JAVA_TARGET.loader} ${JAVA_TARGET.minecraft})`),
    el("button", { id: "download-java", disabled: off, onclick: () => downloadJava() }, "Unduh paket Java (.zip)"),
    el(
      "p",
      { class: "muted" },
      "Isi: resep, loot, bahasa, ikon & model item, model/tekstur/animasi mob (format GeckoLib), blok, skill, dan isi dunia (ore, struktur, bioma). Semua dibaca mod Mineadd lewat content.json.",
    ),
    ...(off ? [] : buildJava(state.project, result).notes.map((n) => el("p", { class: "warn" }, "! ", n))),
    el("h3", {}, "Untuk repo (developer)"),
    el("button", { id: "download-zip", disabled: off, onclick: () => downloadZip(files) }, "Unduh .zip"),
    el(
      "p",
      { class: "muted" },
      "Isi zip: folder bedrock/ (salin ke repo, timpa/ tambah file), TEMPEL_MANUAL.md (baris yang harus ditempel ke file bersama seperti .lang), dan file proyek untuk dibuka lagi.",
    ),
    el("ul", { class: "filelist" }, files.map((f) => el("li", {}, f.path))),
  );
  main.append(box);
}

async function downloadBlob(blob, name, { quiet = false } = {}) {
  const dl = await claudeCapability("downloads")();
  if (dl) {
    try {
      await dl.save({ filename: name, data: blob });
      setStatus(`${name} disimpan.`);
      return "ok";
    } catch (e) {
      const code = e?.code;
      if (quiet && code !== "declined") return code ?? "error";
      setStatus(
        code === "declined"
          ? "Unduhan dibatalkan."
          : code === "host_unavailable"
            ? "Aplikasi ini tidak bisa menyimpan file. Buka halaman ini di browser (claude.ai) untuk mengunduh."
            : `Unduhan gagal (${code ?? "error"}).`,
        code !== "declined",
      );
      return code ?? "error";
    }
  }
  const a = el("a", { href: URL.createObjectURL(blob), download: name });
  document.body.append(a);
  a.click();
  setTimeout(() => (URL.revokeObjectURL(a.href), a.remove()), 1000);
  return "ok";
}

// claude.ai hanya mengizinkan ekstensi tertentu (zip boleh, mcaddon/mcpack tidak).
// Isi .mcaddon memang zip, jadi kalau ditolak simpan sebagai <nama>.zip lalu ganti nama.
async function downloadPack(name, bytes) {
  const blob = new Blob([bytes], { type: "application/octet-stream" });
  const first = await downloadBlob(blob, name, { quiet: true });
  if (first === "ok" || first === "declined") {
    if (first === "declined") setStatus("Unduhan dibatalkan.");
    return;
  }
  const alt = `${name}.zip`;
  const second = await downloadBlob(new Blob([bytes], { type: "application/zip" }), alt);
  if (second === "ok") packRenameHelp(name, alt);
}

function packRenameHelp(name, alt) {
  document.querySelector(".pack-rename")?.remove();
  const box = el(
    "div",
    { class: "card pack-rename" },
    el("b", {}, `Tersimpan sebagai ${alt}`),
    el("p", {}, "claude.ai tidak mengizinkan unduhan berakhiran .mcaddon/.mcpack, jadi file disimpan sebagai .zip. Isinya sama persis."),
    el(
      "ol",
      {},
      el("li", {}, "Buka aplikasi File / Pengelola File di HP, folder Download."),
      el("li", {}, `Ganti nama ${alt} menjadi ${name} (hapus .zip di belakang). JANGAN diekstrak.`),
      el("li", {}, "Ketuk file itu, pilih buka dengan Minecraft."),
    ),
    el("p", { class: "muted" }, "Kalau HP tidak bisa ganti ekstensi: minta Claude di chat untuk membuatkan .mcaddon dari proyek ini, nanti dikirim sebagai lampiran."),
  );
  const host = document.querySelector(".export-buttons")?.parentElement ?? document.body;
  host.insertBefore(box, document.querySelector(".export-buttons")?.nextSibling ?? null);
}

/** Shader yang sedang dibuka: dipasang lewat aplikasi, atau diunduh kalau dibuka di peramban. */
function installShader() {
  const entry = currentEntry();
  if (!entry) return setStatus("Belum ada shader. Buat satu dulu.", true);
  const { errors } = KINDS.shaders.gen(entry);
  if (errors.length) return setStatus(errors[0], true);
  const zip = makeZip(shaderFiles(entry)), file = `${entry.id}.zip`;
  if (IN_APP) window.parent.postMessage({ mineadd: "pasang-shader", name: entry.name, file, zip }, location.origin);
  else downloadBlob(new Blob([zip], { type: "application/zip" }), file);
}

/** Menyerahkan paket Java ke aplikasi Mineadd, yang memasangnya ke folder game. */
function installJava() {
  if (state.tab === "shaders") return installShader();
  const result = generateAll(state.project);
  const { files, content } = buildJava(state.project, result);
  if (result.projectErrors.length) return setStatus(result.projectErrors[0], true);
  const bad = result.problems.filter((p) => ["mobs", "items", "recipes", "models", "skills", "worldgen"].includes(p.kind) && p.errors.length);
  const counts = [["mobs", "mob"], ["items", "item"], ["skills", "skill"], ["blocks", "blok"], ["ores", "ore"], ["structures", "struktur"], ["biomes", "bioma"]].filter(([k]) => content[k]?.length).map(([k, l]) => `${content[k].length} ${l}`);
  if (!counts.length) return setStatus(bad.length ? `${bad[0].id}: ${bad[0].errors[0]}` : "Belum ada isi. Buat mob, item, skill, atau isi dunia dulu.", true);
  if (bad.length) setStatus(`${bad.length} isian dilewati karena belum benar: ${bad.map((p) => p.id).join(", ")}`, true);
  else setStatus(`${counts.join(", ")} dikirim ke Minecraft.${content.biomes || content.structures || content.ores ? " Isi dunia hanya muncul di daerah yang belum pernah didatangi, atau di dunia baru." : ""}`);
  window.parent.postMessage({ mineadd: "pasang", zip: makeZip(files) }, location.origin);
}

function downloadJava() {
  const result = generateAll(state.project);
  const { files } = buildJava(state.project, result);
  downloadBlob(new Blob([makeZip(files)], { type: "application/zip" }), `${state.project.namespace}-java.zip`);
}

function downloadZip(files) {
  const bytes = makeZip(files);
  downloadBlob(new Blob([bytes], { type: "application/zip" }), `${state.project.namespace}-generated.zip`);
}

// ---------------- tombol atas ----------------
function init() {
  for (const b of document.querySelectorAll("[data-tab]")) {
    b.addEventListener("click", () => {
      state.tab = b.dataset.tab;
      state.previewFile = 0;
      state.pane = undefined;
      render();
    });
  }
  const top = $(".top");
  $("#menu-toggle").addEventListener("click", () => {
    const open = top.classList.toggle("open");
    $("#menu-toggle").setAttribute("aria-expanded", String(open));
  });
  $("#actions").addEventListener("click", (ev) => {
    if (ev.target.closest("button, label")) top.classList.remove("open");
  });
  $("#namespace").addEventListener("input", (ev) => {
    state.project.namespace = ev.target.value.trim();
    save();
    if (state.tab === "export") render();
    else renderPreview();
  });
  $("#save-project").addEventListener("click", () => {
    downloadBlob(new Blob([json(state.project)], { type: "application/json" }), "mineadd-generator-project.json");
  });
  $("#open-project").addEventListener("change", async (ev) => {
    const file = ev.target.files?.[0];
    if (!file) return;
    try {
      state.project = stampEntries(normalizeProject(JSON.parse(await file.text())));
      state.selected = perKind(0);
      save();
      render();
      setStatus(`Proyek ${file.name} dibuka.`);
    } catch {
      setStatus("File proyek tidak bisa dibaca (bukan JSON yang valid).", true);
    }
    ev.target.value = "";
  });
  $("#reset").addEventListener("click", async () => {
    if (!(await confirmDialog("Hapus semua isi proyek? Simpan proyek dulu kalau masih perlu.", "Ya, reset"))) return;
    state.project = stampEntries(emptyProject());
    state.selected = perKind(0);
    save();
    render();
  });
  $("#install-java").hidden = !IN_APP;
  $("#install-java").addEventListener("click", installJava);
  setStatus("Memuat proyek…");
  openStore({ onWait: () => setStatus("Masih menyambung ke penyimpanan Claude (di HP bisa sampai 1 menit). Boleh mulai mengisi, nanti digabung.") })
    .then(async (st) => {
      const p = await st.load();
      store = st;
      if (p) {
        const local = state.project;
        state.project = normalizeProject(p);
        if (dirtyBeforeLoad) mergeLocalEntries(state.project, local);
      }
      stampEntries(state.project);
      document.body.dataset.store = store.kind;
      if (store.kind === "memory") {
        setStatus("Penyimpanan otomatis tidak tersedia di sini. Pakai Proyek ▾ > Simpan proyek supaya data tidak hilang.", true);
      } else {
        setStatus(store.kind === "claude" ? "Siap. Tersambung Claude: perubahanmu bisa dibaca Claude, dan ubahan Claude muncul di sini." : "Siap.");
      }
      if (dirtyBeforeLoad) save();
      store.subscribe((remote) => {
        state.project = stampEntries(normalizeProject(remote));
        render();
        setStatus("Data diperbarui dari luar (Claude atau perangkat lain).");
      });
    })
    .catch((err) => {
      console.warn(err);
      setStatus(`Penyimpanan tidak bisa dibuka (${err?.message || err}). Pakai Proyek ▾ > Simpan proyek supaya data tidak hilang.`, true);
      store = { kind: "memory", load: async () => undefined, save: async () => {}, subscribe: () => {} };
    })
    .finally(render);
}

init();
