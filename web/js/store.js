// Penyimpanan proyek.
// - Di claude.ai (versi Artifact): database artifact (db). Claude di thread mana pun bisa membaca
//   dan mengubah data yang sama lewat tool db_*, dan perubahan dari Claude langsung muncul di sini.
// - Di tempat lain (GitHub Pages, lokal): IndexedDB browser ini saja.
//
// Susunan dokumen di db (penting untuk Claude yang membaca/menulis langsung):
//   proj/meta                 { namespace, version }
//   proj/spells               konfigurasi sihir tanpa overrides { elements, shapes, classes, combos, rules }
//   proj/spell_overrides      { overrides: { "<id sihir>": {...} } }
//   proj/chat                 { messages: [{ role: "user"|"claude", text, t, tab }] }  riwayat chat Claude di web
//   proj/memory               { notes: ["..."] }  hal yang diminta diingat (gaya, aturan, preferensi Zero)
//   npcs/<_uid>, mobs/<_uid>, items/<_uid>, recipes/<_uid>, models/<_uid>, shaders/<_uid>, skills/<_uid>, worldgen/<_uid>   satu entri per dokumen

export const PROJ_DOCS = ["proj/meta", "proj/spells", "proj/spell_overrides", "proj/chat", "proj/memory"];
export const KIND_KEYS = ["npcs", "mobs", "items", "recipes", "models", "vfx", "sfx", "shaders", "skills", "worldgen"];

// ---------------- IndexedDB ----------------
const IDB = "mineadd-generator";
const STORE = "projects";
const KEY = "current";

function idbOpen() {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(IDB, 1);
    req.onupgradeneeded = () => req.result.createObjectStore(STORE);
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

async function idbTx(mode, fn) {
  const db = await idbOpen();
  try {
    return await new Promise((resolve, reject) => {
      const t = db.transaction(STORE, mode);
      const req = fn(t.objectStore(STORE));
      t.oncomplete = () => resolve(req?.result);
      t.onerror = () => reject(t.error);
      t.onabort = () => reject(t.error);
    });
  } finally {
    db.close();
  }
}

const idbStore = {
  kind: "browser",
  load: () => idbTx("readonly", (s) => s.get(KEY)),
  save: (p) => idbTx("readwrite", (s) => s.put(p, KEY)),
  subscribe: () => {},
};

// ---------------- db artifact ----------------

/** Pecah proyek jadi {path -> data}. Dipakai juga oleh tes. */
export function projectToDocs(project) {
  const docs = new Map();
  docs.set("proj/meta", { namespace: project.namespace, version: project.version });
  const { overrides, ...spells } = project.spells ?? {};
  docs.set("proj/spells", spells);
  docs.set("proj/spell_overrides", { overrides: overrides ?? {} });
  docs.set("proj/chat", { messages: project.chat ?? [] });
  docs.set("proj/memory", { notes: project.memory ?? [] });
  for (const k of KIND_KEYS) for (const e of project[k] ?? []) docs.set(`${k}/${e._uid}`, e);
  return docs;
}

/** Kebalikan projectToDocs. Urutan entri mengikuti field _order. */
export function docsToProject(docs) {
  const meta = docs.get("proj/meta") ?? {};
  const spells = docs.get("proj/spells");
  const p = {
    version: meta.version ?? 1,
    namespace: meta.namespace ?? "mineadd",
    spells: spells ? { ...spells, overrides: docs.get("proj/spell_overrides")?.overrides ?? {} } : undefined,
    chat: docs.get("proj/chat")?.messages ?? [],
    memory: docs.get("proj/memory")?.notes ?? [],
  };
  for (const k of KIND_KEYS) {
    p[k] = [...docs]
      .filter(([path]) => path.startsWith(`${k}/`))
      .map(([, d]) => d)
      .sort((a, b) => (a._order ?? 0) - (b._order ?? 0));
  }
  return p;
}

/** Data dari db dibekukan (read-only). Salin dalam supaya web bisa mengubahnya. */
function thaw(d) {
  return d == null ? d : JSON.parse(JSON.stringify(d));
}

function makeDbStore(db) {
  /** path -> JSON terakhir yang diketahui sama di server */
  const known = new Map();
  let writing = Promise.resolve();
  let onRemote = () => {};
  let applyingRemote = false;

  async function readAll() {
    const docs = new Map();
    for (const path of PROJ_DOCS) {
      const snap = await db.doc(path).get();
      if (snap.exists) docs.set(path, thaw(snap.data()));
    }
    for (const k of KIND_KEYS) {
      const q = await db.collection(k).get();
      for (const s of q.docs) docs.set(`${k}/${s.id}`, thaw(s.data()));
    }
    return docs;
  }

  return {
    kind: "claude",
    async load() {
      const docs = await readAll();
      for (const [path, d] of docs) known.set(path, JSON.stringify(d));
      if (!docs.has("proj/meta")) return undefined; // db kosong: proyek baru
      return docsToProject(docs);
    },
    save(project) {
      if (applyingRemote) return writing;
      const docs = projectToDocs(project);
      writing = writing.then(async () => {
        for (const [path, d] of docs) {
          const s = JSON.stringify(d);
          if (known.get(path) === s) continue;
          await db.doc(path).set(JSON.parse(s));
          known.set(path, s);
        }
        for (const path of [...known.keys()]) {
          if (!docs.has(path) && !path.startsWith("proj/")) {
            await db.doc(path).delete();
            known.delete(path);
          }
        }
      });
      return writing;
    },
    /** Panggil cb(project) kalau data diubah dari luar (Claude / perangkat lain). */
    subscribe(cb) {
      onRemote = cb;
      let timer;
      const changed = (path, data) => {
        const s = data === undefined ? undefined : JSON.stringify(data);
        if (known.get(path) === s) return;
        clearTimeout(timer);
        timer = setTimeout(async () => {
          const docs = await readAll();
          known.clear();
          for (const [p, d] of docs) known.set(p, JSON.stringify(d));
          applyingRemote = true;
          try {
            onRemote(docsToProject(docs));
          } finally {
            applyingRemote = false;
          }
        }, 400);
      };
      for (const path of PROJ_DOCS) {
        db.doc(path).onSnapshot((snap) => {
          if (snap.metadata?.hasPendingWrites) return;
          changed(path, snap.exists ? snap.data() : undefined);
        });
      }
      for (const k of KIND_KEYS) {
        db.collection(k).onSnapshot((q) => {
          if (q.metadata?.hasPendingWrites) return;
          const seen = new Set();
          for (const s of q.docs) {
            seen.add(`${k}/${s.id}`);
            changed(`${k}/${s.id}`, s.data());
          }
          for (const path of known.keys()) if (path.startsWith(`${k}/`) && !seen.has(path)) changed(path, undefined);
        });
      }
    },
  };
}

const memoryStore = {
  kind: "memory",
  load: async () => undefined,
  save: async () => {},
  subscribe: () => {},
};

/**
 * Pilih penyimpanan: db artifact kalau ada, selain itu IndexedDB, selain itu memori saja.
 * Di HP, claude.use("db") bisa lama (>15 dtk), jadi tunggu sampai timeoutMs dan beri kabar lewat onWait.
 * Di dalam artifact IndexedDB sering diblokir, jadi jangan diam-diam jatuh ke sana sebelum db benar-benar gagal.
 */
export async function openStore({ onWait = () => {}, timeoutMs = 90000 } = {}) {
  const c = /** @type {any} */ (globalThis).claude;
  if (c && typeof c.use === "function") {
    const slow = setTimeout(onWait, 8000);
    const db = await Promise.race([
      Promise.resolve(c.use("db")).catch(() => null),
      new Promise((r) => setTimeout(() => r(null), timeoutMs)),
    ]);
    clearTimeout(slow);
    if (db) return makeDbStore(db);
  }
  try {
    await idbStore.load();
    return idbStore;
  } catch {
    return memoryStore;
  }
}

/** Gabungkan entri yang dibuat sebelum penyimpanan tersambung ke proyek yang dimuat (tanpa menimpa). */
export function mergeLocalEntries(loaded, local) {
  let added = 0;
  for (const k of KIND_KEYS) {
    const have = new Set((loaded[k] ?? []).map((e) => e._uid));
    for (const e of local[k] ?? []) {
      if (e._uid && !have.has(e._uid)) {
        (loaded[k] ??= []).push(e);
        added++;
      }
    }
  }
  return added;
}
