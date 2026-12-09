// Simpan proyek di IndexedDB. Kuota jauh lebih besar dari localStorage (~5 MB),
// jadi tetap muat untuk ribuan entri plus gambar tekstur.
const DB = "mineadd-generator";
const STORE = "projects";
const KEY = "current";

function open() {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB, 1);
    req.onupgradeneeded = () => req.result.createObjectStore(STORE);
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

async function tx(mode, fn) {
  const db = await open();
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

export function loadProject() {
  return tx("readonly", (s) => s.get(KEY));
}

export function saveProject(project) {
  return tx("readwrite", (s) => s.put(project, KEY));
}
