// Tab Sihir: bagian (elemen/bentuk/kelas), gabungan, aturan, daftar sihir, dan bantuan Claude.
import { confirmDialog } from "./dialog.js";
import { COMBO_EFFECTS, SHAPE_KINDS, applySpellImport, buildSpells, spellPrompt, syncCombos, validateSpellConfig } from "./gen/spell.js";

const PAGE = 100;
const ui = { sub: "bagian", q: "", el: "", cls: "", page: 0, sound: true };

const rgbToHex = (rgb) => "#" + (rgb ?? [1, 1, 1]).map((v) => Math.round(Math.max(0, Math.min(1, v)) * 255).toString(16).padStart(2, "0")).join("");
const hexToRgb = (h) => [1, 3, 5].map((i) => Math.round((parseInt(h.slice(i, i + 2), 16) / 255) * 100) / 100);

/**
 * @param {HTMLElement} main
 * @param {{ cfg: () => any, setCfg: (c:any) => void, save: () => void, el: Function, setStatus: Function, copy: Function, sample: () => Promise<any> }} ctx
 */
/** Hentikan pratinjau sihir (dipanggil saat pindah tab / gambar ulang). */
export function disposeSpellPreview() {
  ui.stage?.dispose();
  ui.stage = null;
}

export function renderSpells(main, ctx) {
  disposeSpellPreview();
  const { el } = ctx;
  const cfg = ctx.cfg();
  const rerender = () => renderSpells(main, ctx);
  const changed = (structural = false) => {
    ctx.save();
    if (structural) rerender();
    else updateSummary();
  };

  main.replaceChildren();
  const tabs = [
    ["bagian", "Bagian"],
    ["gabungan", "Gabungan"],
    ["aturan", "Aturan & resep"],
    ["daftar", "Daftar sihir"],
    ["claude", "Bantuan Claude"],
  ];
  const nav = el("div", { class: "subnav" }, tabs.map(([k, label]) => el("button", { class: ui.sub === k ? "active" : "", onclick: () => ((ui.sub = k), rerender()) }, label)));
  const summary = el("div", { class: "msgs", id: "spell-summary" });
  const body = el("div", { class: "spellbody" });
  main.append(el("section", { class: "spells" }, el("h2", {}, "Generator Sihir"), nav, summary, body));

  function updateSummary() {
    const spells = buildSpells(cfg);
    const v = validateSpellConfig(cfg, spells);
    summary.replaceChildren(
      el("p", {}, `${spells.length} sihir: ${cfg.elements.length} elemen × ${cfg.shapes.length} bentuk × ${cfg.classes.length} kelas` + (cfg.rules.makeCombos ? ` + ${cfg.combos.filter((c) => c.enabled).length} gabungan` : "") + `. ${Object.keys(cfg.overrides).length} diubah manual.`),
      ...v.errors.map((e) => el("p", { class: "err" }, "✕ ", e)),
      ...v.warnings.map((w) => el("p", { class: "warn" }, "! ", w)),
    );
  }
  updateSummary();

  // ---------- tabel umum ----------
  function table(rows, cols, opts = {}) {
    const t = el("table", { class: "ptable" }, el("tr", {}, cols.map((c) => el("th", { title: c.help ?? "" }, c.label)), opts.remove ? el("th") : null));
    rows.forEach((row, i) => {
      const tr = el("tr");
      for (const c of cols) {
        let input;
        const v = c.get ? c.get(row) : row[c.key];
        const set = (val) => {
          c.set ? c.set(row, val) : (row[c.key] = val);
          changed(c.structural);
        };
        if (c.type === "select") {
          input = el("select", { onchange: (e) => set(e.target.value) }, c.options.map((o) => el("option", { value: o, selected: o === v }, o)));
        } else if (c.type === "checkbox") {
          input = el("input", { type: "checkbox", checked: Boolean(v), onchange: (e) => set(e.target.checked) });
        } else if (c.type === "label") {
          input = el("span", {}, String(v));
        } else {
          input = el("input", {
            type: c.type ?? "text",
            value: v ?? "",
            step: c.type === "number" ? "any" : undefined,
            style: c.width ? `width:${c.width}` : undefined,
            [c.structural ? "onchange" : "oninput"]: (e) => set(c.type === "number" ? Number(e.target.value) : e.target.value),
          });
        }
        tr.append(el("td", {}, input));
      }
      if (opts.remove) tr.append(el("td", {}, el("button", { class: "icon danger", title: "Hapus", onclick: () => opts.remove(i) }, "✕")));
      t.append(tr);
    });
    return el("div", { class: "tablewrap" }, t);
  }

  if (ui.sub === "bagian") {
    const keyWarn = "Mengganti key mengubah ID sihir. Loadout pemain yang menyimpan ID lama akan hilang.";
    body.append(
      el("h3", {}, "Elemen"),
      el("p", { class: "muted" }, keyWarn),
      table(
        cfg.elements,
        [
          { key: "key", label: "key", structural: true, width: "90px", set: (r, v) => ((r.key = v), syncCombos(cfg)) },
          { key: "name", label: "Nama", width: "110px" },
          { key: "rgb", label: "Warna", type: "color", get: (r) => rgbToHex(r.rgb), set: (r, v) => (r.rgb = hexToRgb(v)) },
          { key: "rune", label: "Bahan rune", width: "170px" },
        ],
        { remove: (i) => confirmRemove(`elemen ${cfg.elements[i].key}`, () => (cfg.elements.splice(i, 1), syncCombos(cfg))) },
      ),
      el("button", { onclick: () => (cfg.elements.push({ key: `elemen${cfg.elements.length + 1}`, name: "Baru", rgb: [1, 1, 1], rune: "mineadd:rune_baru" }), syncCombos(cfg), changed(true)) }, "+ Elemen"),
      el("h3", {}, "Bentuk"),
      table(
        cfg.shapes,
        [
          { key: "key", label: "key", structural: true, width: "90px" },
          { key: "name", label: "Nama", width: "100px" },
          { key: "kind", label: "Jenis efek", type: "select", options: SHAPE_KINDS, structural: true },
          { key: "range", label: "Jarak", type: "number", width: "60px" },
          { key: "radius", label: "Radius", type: "number", width: "60px" },
          { key: "castTicks", label: "Rapal (tick)", type: "number", width: "60px" },
          { key: "dmgMul", label: "×Dmg", type: "number", width: "55px" },
          { key: "costMul", label: "×Mana", type: "number", width: "55px" },
          { key: "cdMul", label: "×Cooldown", type: "number", width: "55px" },
          { key: "heal", label: "Heal (buff)", type: "number", width: "55px" },
        ],
        { remove: (i) => confirmRemove(`bentuk ${cfg.shapes[i].key}`, () => cfg.shapes.splice(i, 1)) },
      ),
      el("button", { onclick: () => (cfg.shapes.push({ key: `bentuk${cfg.shapes.length + 1}`, name: "Baru", kind: "projectile", range: 16, radius: 2, castTicks: 8, dmgMul: 1, costMul: 1, cdMul: 1 }), changed(true)) }, "+ Bentuk"),
      el("h3", {}, "Kelas"),
      table(
        cfg.classes,
        [
          { key: "key", label: "Kelas", structural: true, width: "50px" },
          { key: "dmg", label: "Damage", type: "number", width: "60px" },
          { key: "cost", label: "Mana", type: "number", width: "60px" },
          { key: "cooldownTicks", label: "Cooldown", type: "number", width: "65px" },
          { key: "scale", label: "×Ukuran", type: "number", width: "55px" },
          { key: "unlockHits", label: "Buka setelah N kena", type: "number", width: "70px", help: "0 = langsung terbuka" },
          { key: "runes", label: "Rune", type: "number", width: "50px" },
          { key: "extra", label: "Bahan tambahan", width: "180px" },
        ],
        { remove: (i) => confirmRemove(`kelas ${cfg.classes[i].key}`, () => cfg.classes.splice(i, 1)) },
      ),
      el("button", { onclick: () => (cfg.classes.push({ key: "SSS", dmg: 120, cost: 150, cooldownTicks: 600, scale: 4, unlockHits: 3000, runes: 32, extra: "" }), changed(true)) }, "+ Kelas"),
    );
  }

  if (ui.sub === "gabungan") {
    const names = Object.fromEntries(cfg.elements.map((e) => [e.key, e.name]));
    body.append(
      el("p", { class: "muted" }, "Satu baris = satu pasangan elemen. Sihir gabungan dibuat untuk setiap bentuk × kelas."),
      el("label", { class: "check" }, el("input", { type: "checkbox", checked: cfg.rules.makeCombos, onchange: (e) => ((cfg.rules.makeCombos = e.target.checked), changed(true)) }), " Buat sihir gabungan"),
      table(cfg.combos, [
        { key: "pair", label: "Pasangan", type: "label", get: (r) => `${names[r.a] ?? r.a} + ${names[r.b] ?? r.b}` },
        { key: "enabled", label: "Aktif", type: "checkbox" },
        { key: "name", label: "Nama", width: "130px" },
        { key: "effect", label: "Efek", type: "select", options: COMBO_EFFECTS },
        { key: "dmgMul", label: "×Dmg", type: "number", width: "55px" },
      ]),
    );
  }

  if (ui.sub === "aturan") {
    const r = cfg.rules;
    const row = (label, input, help) => el("div", { class: "field" }, el("label", {}, label), input, help ? el("small", { class: "help" }, help) : null);
    const numIn = (k) => el("input", { type: "number", step: "any", value: r[k], oninput: (e) => ((r[k] = Number(e.target.value)), changed()) });
    body.append(
      el(
        "div",
        { class: "form" },
        row("Stasiun racik", el("input", { value: r.station, oninput: (e) => ((r.station = e.target.value.trim()), changed()) }), "Blok meja racik di add-on."),
        row("Pengali bahan kalau resep belum terbuka", numIn("lockedRecipeMul"), "Tanpa resep tetap bisa dibuat, tapi bahannya × angka ini."),
        row("Minimal 'kena musuh' untuk buka gabungan", numIn("comboMinHits"), "Dihitung per elemen pembentuknya."),
        row("Pengali damage gabungan", numIn("comboDmgMul")),
        row("Pengali mana gabungan", numIn("comboCostMul")),
        el("p", { class: "muted" }, "Cara buka: setiap sihir terbuka setelah elemennya kena musuh hostile sebanyak angka 'Buka setelah N kena' di tab Bagian → Kelas. Resep dibuat di meja racik dengan rune elemen + bahan tambahan per kelas."),
      ),
    );
  }

  if (ui.sub === "daftar") renderList(body, cfg, ctx, changed);
  if (ui.sub === "claude") renderClaude(body, cfg, ctx, rerender);

  async function confirmRemove(what, fn) {
    if (!(await confirmDialog(`Hapus ${what}? Semua sihir yang memakainya ikut hilang.`))) return;
    fn();
    changed(true);
  }
}

function renderList(body, cfg, ctx, changed) {
  const { el } = ctx;
  const all = buildSpells({ ...cfg, overrides: Object.fromEntries(Object.entries(cfg.overrides).map(([k, v]) => [k, { ...v, disabled: false }])) });
  const filters = el(
    "div",
    { class: "filters" },
    el("input", { type: "search", id: "spell-search", placeholder: "Cari nama / id", value: ui.q, oninput: (e) => ((ui.q = e.target.value), (ui.page = 0), draw()) }),
    el("select", { onchange: (e) => ((ui.el = e.target.value), (ui.page = 0), draw()) }, el("option", { value: "" }, "Semua elemen"), cfg.elements.map((e) => el("option", { value: e.key, selected: ui.el === e.key }, e.name))),
    el("select", { onchange: (e) => ((ui.cls = e.target.value), (ui.page = 0), draw()) }, el("option", { value: "" }, "Semua kelas"), cfg.classes.map((c) => el("option", { value: c.key, selected: ui.cls === c.key }, c.key))),
  );
  const holder = el("div");
  const pv = el("div", { class: "spell-preview" });
  body.append(filters, pv, holder);
  draw();
  if (ui.preview) showPreview(all.find((s) => s.id === ui.preview));

  async function showPreview(s) {
    stopPreview();
    if (!s) return pv.replaceChildren();
    ui.preview = s.id;
    const stage = el("div", { class: "stage" });
    const info = el("p", { class: "muted" });
    pv.replaceChildren(
      el("div", { class: "pv-head" }, el("strong", {}, s.name), el("span", { class: "mono muted" }, " " + s.id), el("button", { type: "button", class: "icon", title: "Tutup", onclick: () => (stopPreview(), (ui.preview = ""), pv.replaceChildren()) }, "✕")),
      stage,
      el(
        "div",
        { class: "animbar" },
        el("button", { type: "button", onclick: () => showPreview(s) }, "Putar ulang"),
        el("label", { class: "check" }, el("input", { type: "checkbox", checked: ui.sound, onchange: (e) => (ui.sound = e.target.checked) }), " Suara"),
        info,
      ),
    );
    try {
      const [{ createStage }, fx] = await Promise.all([import("./vfx_preview.js"), import("./gen/spellfx.js")]);
      const { plan, range, length, camera, hitAt } = fx.spellPreviewPlan(s);
      const st = await createStage(stage, { dummyAt: [0, 0, -range], caster: true, target: [0, 1, -range / 2], camera, height: 360 });
      const cache = new Map();
      for (const step of plan) {
        const b = fx.planParticle(cache, cfg, step);
        if (b.errors?.length) continue;
        st.add(b.particle, b.previewPng, { pos: step.at(0), delay: step.delay, repeat: length });
      }
      // suara: rapal di awal, kena saat ledakan pertama (file WAV yang sama dengan di game)
      const sfx = await import("./gen/sfx.js");
      const { playSamples, stopAll } = await import("./audio.js");
      const elOf = (k) => cfg.elements.find((e) => e.key === k);
      const castS = sfx.renderSfx(fx.elementSfxSpec(elOf(s.elements[0]), "cast"));
      const hitS = s.elements.map((k) => sfx.renderSfx(fx.elementSfxSpec(elOf(k), "hit")));
      const playSound = () => {
        if (!ui.sound) return;
        stopAll();
        playSamples(castS, 0);
        hitS.forEach((h, i) => playSamples(h, hitAt + i * 0.05));
      };
      playSound();
      const timer = setInterval(playSound, length * 1000);
      const origDispose = st.dispose;
      st.dispose = () => (clearInterval(timer), stopAll(), origDispose());
      ui.stage = st;
      info.textContent = ` ${s.kind} · jangkauan ${s.range} blok · radius ${s.radius} blok · rapal ${(s.castTicks / 20).toFixed(1)} dtk · ungu = perapal, abu-abu = sasaran, 1 kotak lantai = 1 blok`;
    } catch (e) {
      stage.replaceChildren(el("p", { class: "err" }, String(e?.message ?? e)));
    }
  }
  function stopPreview() {
    ui.stage?.dispose();
    ui.stage = null;
  }

  function draw() {
    const q = ui.q.trim().toLowerCase();
    const list = all.filter((s) => (!ui.el || s.elements.includes(ui.el)) && (!ui.cls || s.cls === ui.cls) && (!q || s.id.toLowerCase().includes(q) || s.name.toLowerCase().includes(q)));
    const pages = Math.max(1, Math.ceil(list.length / PAGE));
    ui.page = Math.min(ui.page, pages - 1);
    const t = el("table", { class: "ptable" }, el("tr", {}, ["", "ID", "Nama", "Damage", "Mana", "Buka", "FX khusus", "Mati", ""].map((h) => el("th", {}, h))));
    for (const s of list.slice(ui.page * PAGE, ui.page * PAGE + PAGE)) {
      const o = () => (cfg.overrides[s.id] ??= {});
      const tidy = () => {
        const v = cfg.overrides[s.id];
        if (v && !Object.values(v).some((x) => x !== undefined && x !== "" && x !== false)) delete cfg.overrides[s.id];
      };
      const edited = Boolean(cfg.overrides[s.id]);
      const inp = (key, type = "text", width = "") =>
        el("input", {
          type,
          step: type === "number" ? "any" : undefined,
          value: s[key] ?? "",
          style: width ? `width:${width}` : undefined,
          oninput: (e) => {
            o()[key] = type === "number" ? Number(e.target.value) : e.target.value;
            tidy();
            changed();
          },
        });
      t.append(
        el(
          "tr",
          { class: edited ? "edited" : "" },
          el("td", {}, el("button", { type: "button", class: "icon play", title: "Putar pratinjau", onclick: () => (showPreview(s), pv.scrollIntoView({ block: "nearest" })) }, "▶")),
          el("td", { class: "mono" }, s.id),
          el("td", {}, inp("name", "text", "170px")),
          el("td", {}, inp("dmg", "number", "60px")),
          el("td", {}, inp("cost", "number", "55px")),
          el("td", { class: "mono" }, s.unlock ? Object.values(s.unlock.hits)[0] + "×" : "awal"),
          el("td", {}, inp("fx", "text", "110px")),
          el("td", {}, el("input", { type: "checkbox", checked: Boolean(cfg.overrides[s.id]?.disabled), onchange: (e) => ((o().disabled = e.target.checked), tidy(), changed()) })),
          el("td", {}, edited ? el("button", { class: "icon", title: "Kembalikan ke rumus", onclick: () => (delete cfg.overrides[s.id], changed(), draw()) }, "↺") : null),
        ),
      );
    }
    holder.replaceChildren(
      el("p", { class: "muted" }, `${list.length} sihir cocok. Kolom yang diubah jadi "ubahan manual" dan tidak ikut rumus lagi.`),
      el("div", { class: "tablewrap" }, t),
      el(
        "div",
        { class: "pager" },
        el("button", { disabled: ui.page === 0, onclick: () => (ui.page--, draw()) }, "‹"),
        ` ${ui.page + 1} / ${pages} `,
        el("button", { disabled: ui.page >= pages - 1, onclick: () => (ui.page++, draw()) }, "›"),
      ),
    );
  }
}

function renderClaude(body, cfg, ctx, rerender) {
  const { el } = ctx;
  const req = el("textarea", { rows: 3, id: "claude-request", placeholder: "Contoh: beri nama keren + deskripsi untuk semua sihir kelas SS, dan buat bentuk baru 'meteor'." });
  const answer = el("textarea", { rows: 8, id: "claude-answer", placeholder: "Tempel jawaban JSON dari Claude di sini." });
  const result = el("div", { class: "msgs" });
  const ask = el("button", { class: "primary", id: "ask-claude", hidden: true }, "Minta Claude");

  const apply = () => {
    const res = applySpellImport(cfg, answer.value);
    if (res.error) {
      result.replaceChildren(el("p", { class: "err" }, "✕ ", res.error));
      return;
    }
    ctx.setCfg(res.cfg);
    ctx.save();
    ctx.setStatus(`Diterapkan: ${res.summary}.`);
    rerender();
  };

  body.append(
    el("p", {}, "Claude bisa membantu memberi nama, deskripsi, mengatur angka, atau menambah bentuk. Hasilnya JSON yang diterapkan ke proyek."),
    el("div", { class: "field" }, el("label", {}, "Permintaan"), req),
    el(
      "div",
      { class: "row" },
      ask,
      el("button", { onclick: () => ctx.copy(spellPrompt(cfg, req.value)) }, "Salin prompt untuk chat Claude"),
    ),
    el("p", { class: "muted", id: "claude-mode" }, "Di versi GitHub Pages: salin prompt, tempel ke chat Claude, lalu tempel jawabannya di bawah."),
    el("div", { class: "field" }, el("label", {}, "Jawaban Claude"), answer),
    el("button", { onclick: apply }, "Terapkan jawaban"),
    result,
  );

  ctx.sample().then((sample) => {
    if (!sample) return;
    ask.hidden = false;
    document.getElementById("claude-mode").textContent = "Versi claude.ai: tombol Minta Claude langsung bertanya ke Claude. Cek hasilnya dulu sebelum diterapkan.";
    ask.onclick = async () => {
      ask.disabled = true;
      result.replaceChildren(el("p", { class: "muted" }, "Claude sedang menyusun…"));
      try {
        const out = await sample(spellPrompt(cfg, req.value), {
          modelTier: "default",
          cache: false,
          onText: ({ text }) => (answer.value = text),
        });
        answer.value = out.text;
        const preview = applySpellImport(cfg, out.text);
        result.replaceChildren(preview.error ? el("p", { class: "err" }, "✕ ", preview.error) : el("p", { class: "ok" }, `Siap diterapkan: ${preview.summary}. Klik "Terapkan jawaban".`));
      } catch (e) {
        const msg = e?.code === "rate_limited" ? "Terlalu sering, coba lagi sebentar." : e?.code === "not_granted" ? "Izin bertanya ke Claude ditolak." : e?.message ?? String(e);
        result.replaceChildren(el("p", { class: "err" }, "✕ ", msg));
      } finally {
        ask.disabled = false;
      }
    };
  });
}
