// Chat Claude di web: riwayat percakapan + memori proyek (preferensi yang diingat lintas permintaan).
// Murni (tanpa DOM) supaya bisa dites di Node. Claude menjawab JSON berisi balasan + aksi.
import { extractJson } from "./spell.js";
import { BUNDLE_KINDS, applyBundle, bundlePrompt } from "./bundle.js";
import { applyEntryAnswer, entryPrompt } from "../ask_entry.js";
import { STYLE_RULES } from "./style.js";

const HISTORY = 12; // pesan terakhir yang ikut dikirim
export const CHAT_PER_KEY = 60; // pesan yang disimpan per mob/model/NPC/item

/**
 * Tiap entri punya percakapan sendiri (mob A dan mob B tidak tercampur); memori tetap satu untuk semua.
 * Tanpa entri terbuka = percakapan "baru" di tab itu. Pesan lama tanpa key dianggap milik "baru" di tab-nya.
 */
export function chatKey(kind, entry) {
  return entry ? `${kind}/${entry._uid ?? entry.id ?? "?"}` : `${kind}/_baru`;
}
export const msgKey = (m) => m.key ?? `${m.tab ?? "?"}/_baru`;
export const chatFor = (project, key) => (project.chat ?? []).filter((m) => msgKey(m) === key);

/**
 * @param {{kind: string, kindLabel: string, schema: any, entry: any, project: any, message: string, spellIds?: string[]}} o
 */
export function chatPrompt(o) {
  const { kind, kindLabel, schema, entry, project, message, spellIds = [] } = o;
  const memory = (project.memory ?? []).map((m, i) => `${i + 1}. ${m}`);
  const history = chatFor(project, o.chatKey ?? chatKey(kind, entry)).slice(-HISTORY).map((m) => `${m.role === "user" ? "Zero" : "Claude"}: ${m.text}`);
  const canCreate = BUNDLE_KINDS.includes(kind);
  const lines = [
    `Kamu Claude, asisten di web "Mineadd Studio" untuk add-on Minecraft Bedrock "${project.namespace}". Bahasa Indonesia santai, jujur, singkat.`,
    "ATURAN GAYA TETAP: semua model/efek kotak-kotak ala Minecraft, jangan bulat/realistis. Kerjakan seperti modeler & texture artist Minecraft berpengalaman:\n- " + STYLE_RULES,
    kind === "models" || canCreate ? 'Untuk model/mob/NPC/item: di "reply" selalu sebut referensi yang kamu pakai (mis. "anatomi: kelelawar & komodo; proporsi: Ender Dragon"), lalu pilih template, bagian, pola, dan warna yang sesuai referensi itu.' : "",
    memory.length ? `MEMORI (hal yang pernah diminta untuk diingat, WAJIB dipatuhi):\n${memory.join("\n")}` : "MEMORI: (kosong)",
    history.length ? `PERCAKAPAN SEBELUMNYA:\n${history.join("\n")}` : "",
    `Tab yang sedang dibuka: ${kindLabel}. Percakapan ini khusus untuk ${entry ? `entri "${entry.name || entry.id || "tanpa nama"}"` : `membuat ${kindLabel} baru`}; entri lain punya chat sendiri, MEMORI berlaku untuk semua.`,
  ];
  if (entry) {
    lines.push("Entri yang sedang dibuka (bisa kamu ubah lewat \"fill\"):", entryPrompt(kindLabel, schema, entry, "(lihat pesan)", "", project).split("\n").slice(2, -2).join("\n"));
  }
  if (canCreate) {
    lines.push(
      `Kamu juga bisa membuat ${kindLabel} BARU lengkap lewat "create" dengan format berikut (isi bagian JSON-nya saja):`,
      ((bp) => bp.slice(bp.indexOf("{"), -1).join("\n"))(bundlePrompt(kind, "(lihat pesan)", project, spellIds).split("\n")),
    );
  }
  lines.push(
    `Pesan Zero sekarang: ${message}`,
    "Jawab HANYA satu objek JSON tanpa teks lain:",
    `{ "reply": "balasan untuk Zero", "fill": {field: nilai} atau null${entry ? "" : " (tidak ada entri terbuka: harus null)"}, "create": ${canCreate ? "objek paket baru atau null" : "null"}, "remember": ["hal baru yang perlu diingat permanen"], "forget": [nomor memori yang dihapus] }`,
    'Isi "remember" HANYA kalau Zero meminta mengingat sesuatu, atau menyatakan preferensi/aturan yang jelas berlaku seterusnya. Jangan mengulang memori yang sudah ada.',
    'Pakai "fill" kalau Zero minta mengubah entri yang terbuka; "create" kalau minta membuat yang baru. Kalau cuma bertanya, keduanya null.',
  );
  return lines.filter(Boolean).join("\n");
}

/**
 * Terapkan jawaban ke proyek. Mengembalikan { reply, changed, created, remembered, forgotten }.
 * Riwayat chat & memori proyek ikut diperbarui.
 */
export function applyChatAnswer(o, text) {
  const { kind, schema, entry, project, message, spellIds = [] } = o;
  let data;
  try {
    data = JSON.parse(extractJson(text));
  } catch {
    data = { reply: String(text ?? "").trim() };
  }
  const out = { reply: String(data.reply ?? "").trim() || "(Claude tidak memberi balasan)", changed: [], created: null, remembered: [], forgotten: [] };
  if (entry && data.fill && typeof data.fill === "object") out.changed = applyEntryAnswer(schema, entry, JSON.stringify(data.fill), project);
  if (BUNDLE_KINDS.includes(kind) && data.create && typeof data.create === "object") out.created = applyBundle(kind, data.create, project, new Set(spellIds));
  project.memory ??= [];
  const forget = (Array.isArray(data.forget) ? data.forget : []).map(Number).filter((n) => n >= 1 && n <= project.memory.length);
  out.forgotten = forget.map((n) => project.memory[n - 1]);
  project.memory = project.memory.filter((_, i) => !forget.includes(i + 1));
  for (const r of Array.isArray(data.remember) ? data.remember : []) {
    const note = String(r).trim().slice(0, 300);
    if (note && !project.memory.some((m) => m.toLowerCase() === note.toLowerCase())) {
      project.memory.push(note);
      out.remembered.push(note);
    }
  }
  project.memory = project.memory.slice(-60);
  const t = Date.now();
  const key = o.chatKey ?? chatKey(kind, entry);
  const notes = [];
  if (out.changed.length) notes.push(`mengubah ${out.changed.length} field`);
  if (out.created) notes.push(`membuat ${out.created.main.name} + ${out.created.created.length} lainnya`);
  if (out.remembered.length) notes.push(`mengingat ${out.remembered.length} hal`);
  if (out.forgotten.length) notes.push(`melupakan ${out.forgotten.length} hal`);
  out.messages = [
    { role: "user", text: message, t, tab: kind, key },
    { role: "claude", text: out.reply + (notes.length ? `\n(${notes.join(", ")})` : ""), t: t + 1, tab: kind, key },
  ];
  pushChat(project, out.messages);
  return out;
}

/** Tambah pesan, batasi jumlah per entri (bukan total), supaya chat entri lain tidak terhapus. */
export function pushChat(project, msgs) {
  project.chat = [...(project.chat ?? []), ...msgs];
  const count = new Map();
  const keep = [];
  for (let i = project.chat.length - 1; i >= 0; i--) {
    const k = msgKey(project.chat[i]);
    const n = (count.get(k) ?? 0) + 1;
    count.set(k, n);
    if (n <= CHAT_PER_KEY) keep.push(project.chat[i]);
  }
  project.chat = keep.reverse().slice(-1500);
}
