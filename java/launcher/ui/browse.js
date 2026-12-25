// Katalog Modrinth: cari, lihat, pasang, dan perbarui.
"use strict";

const API = "https://api.modrinth.com/v2/", GAME = "1.21.1";
const FABRIC_API = "P7dR8mSH", IRIS = "YL57xq9U";
const KINDS_OF = {
	mod: { name: "Mod", many: "Mod", loader: "fabric", facets: ["categories:fabric"], tags: { optimization: "Performa", adventure: "Petualangan", mobs: "Mob", magic: "Sihir", worldgen: "Dunia", equipment: "Senjata", decoration: "Dekorasi", technology: "Teknologi", storage: "Penyimpanan", food: "Makanan", utility: "Alat bantu" } },
	resourcepack: { name: "Tekstur", many: "Tekstur", loader: "minecraft", facets: [], tags: { "vanilla-like": "Mirip asli", themed: "Bertema", realistic: "Realistis", "16x": "16x", "32x": "32x", "64x": "64x", "128x": "128x", gui: "Menu", audio: "Suara" } },
	shader: { name: "Shader", many: "Shader", loader: "iris", facets: ["categories:iris"], tags: { potato: "Sangat ringan", low: "Ringan", medium: "Sedang", high: "Berat", "vanilla-like": "Mirip asli", "semi-realistic": "Semi realistis", realistic: "Realistis", fantasy: "Fantasi", cartoon: "Kartun" } },
};
const SORTS = { relevance: "Paling cocok", downloads: "Paling banyak diunduh", follows: "Paling disukai", newest: "Terbaru", updated: "Baru diperbarui" };

const answers = new Map();
/** Jawaban GET disimpan selama aplikasi terbuka, supaya pindah halaman tidak mengunduh ulang. */
function modrinth(path, body) {
	const key = path + JSON.stringify(body || "");
	if (!answers.has(key)) {
		const request = fetch(API + path, body && { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) }).then(r => {
			if (!r.ok) throw new Error(r.status === 429 ? "Terlalu banyak permintaan ke Modrinth. Tunggu semenit, lalu coba lagi." : `Modrinth menjawab ${r.status}. Coba lagi nanti.`);
			return r.json();
		}, () => { throw new Error("Modrinth tidak bisa dihubungi. Periksa internetmu."); });
		answers.set(key, request);
		request.catch(() => answers.delete(key));
	}
	return answers.get(key);
}

const find = (kind, { query = "", tag = "", sort = "relevance", offset = 0, limit = 20 } = {}) => modrinth("search?" + new URLSearchParams({
	query, index: sort, offset, limit,
	facets: JSON.stringify([["project_type:" + kind], ["versions:" + GAME], ...KINDS_OF[kind].facets.map(f => [f]), ...(tag ? [["categories:" + tag]] : [])]),
}));

// ---------- mencocokkan file terpasang dengan Modrinth ----------

const identified = new Map(), newer = new Map(); // sha512 → versi
let checked = "";

/** Dipanggil tiap daftar file berubah. Tanpa internet, daftar tetap tampil tanpa info pembaruan. */
async function identify() {
	const list = state.entries.filter(e => e.sha512 && !e.required), key = list.map(e => e.sha512).sort().join();
	if (key === checked) return;
	checked = key;
	try {
		if (list.length) {
			const found = await modrinth("version_files", { hashes: list.map(e => e.sha512), algorithm: "sha512" });
			for (const hash in found) identified.set(hash, found[hash]);
			for (const kind in KINDS_OF) {
				const hashes = list.filter(e => e.kind === kind && found[e.sha512]).map(e => e.sha512);
				if (!hashes.length) continue;
				const latest = await modrinth("version_files/update", { hashes, algorithm: "sha512", loaders: [KINDS_OF[kind].loader], game_versions: [GAME] });
				for (const hash in latest) if (latest[hash].id !== found[hash].id && latest[hash].date_published > found[hash].date_published) newer.set(hash, latest[hash]);
			}
		}
		render(true);
	} catch (error) {
		checked = "";
		console.warn(error);
	}
}

const updateOf = entry => newer.get(entry.sha512);
const entryOf = project => state.entries.find(e => (identified.get(e.sha512) || {}).project_id === project) || (project === FABRIC_API && state.entries.find(e => e.id === "fabric-api"));

// ---------- unduhan ----------

const queue = [];
const jobOf = project => queue.find(j => j.project === project && (j.status === "menunggu" || j.status === "jalan"));

async function pickVersion(project, kind) {
	const list = await modrinth(`project/${project}/version?` + new URLSearchParams({ loaders: JSON.stringify([KINDS_OF[kind].loader]), game_versions: JSON.stringify([GAME]) }));
	const version = list.find(v => v.version_type === "release") || list[0];
	if (!version) throw new Error("Belum ada versi untuk Minecraft " + GAME + ".");
	return version;
}

/** Versi yang diminta beserta semua mod lain yang diwajibkannya dan belum terpasang. */
async function gather(version, kind, out = []) {
	if (out.some(o => o.version.project_id === version.project_id)) return out;
	out.push({ version, kind });
	for (const need of version.dependencies.filter(d => d.dependency_type === "required")) {
		if (!need.project_id && !need.version_id) continue;
		const wanted = need.version_id && !need.project_id ? await modrinth("version/" + need.version_id) : null;
		const project = need.project_id || wanted.project_id;
		if (project === FABRIC_API || entryOf(project)) continue;
		await gather(wanted || (need.version_id ? await modrinth("version/" + need.version_id) : await pickVersion(project, "mod")), "mod", out);
	}
	if (kind === "shader" && !state.entries.some(e => e.id === "iris")) await gather(await pickVersion(IRIS, "mod"), "mod", out);
	return out;
}

/** replaces: entri lama yang diganti versi baru. */
async function installProject({ project, title, kind, version, replaces }) {
	if (jobOf(project)) return;
	if (!state.installed) return toast("Pasang Mineadd dulu di Beranda.", true);
	const job = { project, title, status: "menunggu", part: 0, extra: [] };
	queue.push(job);
	render(true);
	await (installProject.last = (installProject.last || Promise.resolve()).then(async () => {
		job.status = "jalan";
		render(true);
		try {
			const all = await gather(version || await pickVersion(project, kind), kind);
			// Yang diwajibkan lebih dulu, supaya mod-nya tidak pernah terpasang tanpa kelengkapannya.
			for (const [i, item] of all.reverse().entries()) {
				const file = item.version.files.find(f => f.primary) || item.version.files[0], main = item.version.project_id === project;
				job.step = part => { job.part = (i + part) / all.length; drawQueue(); };
				await ask("download", { kind: item.kind, url: file.url, name: file.filename, sha512: file.hashes.sha512, enable: item.kind !== "mod" && (!replaces || replaces.enabled), replaces: main && replaces ? replaces.file : null }, [], job.step);
				identified.set(file.hashes.sha512, item.version);
				if (!main) job.extra.push(item.version.name);
			}
			job.status = "selesai";
			toast(`${title} ${replaces ? "diperbarui" : "terpasang"}` + (job.extra.length ? `, bersama ${job.extra.length} mod yang dibutuhkannya.` : "."));
		} catch (error) {
			job.status = "gagal";
			toast(`${title}: ${error.message}`, true);
		}
		render(true);
	}));
}

function drawQueue() {
	const active = queue.filter(j => j.status === "menunggu" || j.status === "jalan"), now = active.find(j => j.status === "jalan");
	$("queue").hidden = !active.length;
	if (!now) return;
	$("queue").replaceChildren(el("b", {}, "Mengunduh " + now.title), el("progress", { max: 1, value: now.part }), active.length > 1 && el("span", { className: "muted" }, active.length - 1 + " lagi menunggu") || "");
}

// ---------- tampilan ----------

const number = n => n >= 1e6 ? (n / 1e6).toLocaleString("id-ID", { maximumFractionDigits: 1 }) + " jt" : n >= 1e3 ? Math.round(n / 1e3) + " rb" : String(n);
/** Tanpa gambar, huruf pertama namanya yang ditampilkan. */
const picture = (src, name, className = "logo") => {
	const letter = () => el("span", { className }, name.trim().charAt(0).toUpperCase());
	return src ? el("img", { className, src, alt: "", loading: "lazy", onerror: e => e.target.replaceWith(letter()) }) : letter();
};

function installButton(item) {
	if (jobOf(item.project)) return el("button", { className: "button", disabled: true }, "Mengunduh...");
	const entry = entryOf(item.project);
	if (!entry) return button("Pasang", () => installProject(item), "install");
	const update = updateOf(entry);
	return update ? button("Perbarui", () => installProject({ ...item, version: update, replaces: entry }), "main") : el("button", { className: "button", disabled: true }, "Terpasang");
}

const browse = { kind: "mod", query: "", tag: "", sort: "relevance", hits: null, total: 0, error: "", id: 0 };

async function searchNow(more = false) {
	const id = ++browse.id;
	if (!more) browse.hits = null;
	browse.error = "";
	render(true);
	try {
		const { hits, total_hits: total } = await find(browse.kind, { ...browse, offset: more ? browse.hits.length : 0 });
		if (id !== browse.id) return;
		browse.hits = more ? browse.hits.concat(hits) : hits;
		browse.total = total;
	} catch (error) {
		if (id !== browse.id) return;
		browse.error = error.message;
	}
	if (page === "browse") render(true);
}

function browseKind(kind) {
	Object.assign(browse, { kind, tag: "" });
	go("browse");
	searchNow();
}

const hitItem = (hit, kind) => ({ project: hit.project_id, title: hit.title, kind });

function hitRow(hit) {
	const labels = (hit.display_categories || []).map(c => KINDS_OF[browse.kind].tags[c]).filter(Boolean).slice(0, 3);
	return el("article", { className: "hit" },
		el("button", { className: "open", onclick: () => openProject(hit.project_id, browse.kind) }, picture(hit.icon_url, hit.title),
			el("div", {}, el("h3", {}, hit.title, el("small", {}, " oleh " + hit.author)), el("p", {}, hit.description),
				el("p", { className: "meta" }, el("span", {}, number(hit.downloads) + " unduhan"), el("span", {}, "Diperbarui " + ago(hit.date_modified).toLowerCase()), labels.map(l => el("span", { className: "label" }, l))))),
		installButton(hitItem(hit, browse.kind)));
}

let typing;
function browsePage() {
	if (!browse.hits && !browse.error && !browse.id) searchNow();
	const { tags } = KINDS_OF[browse.kind];
	const input = el("input", { className: "search wide", id: "search", type: "search", placeholder: `Cari ${KINDS_OF[browse.kind].name.toLowerCase()} di Modrinth`, "aria-label": "Cari", value: browse.query,
		oninput: e => { browse.query = e.target.value; clearTimeout(typing); typing = setTimeout(searchNow, 350); } });
	const sort = el("select", { "aria-label": "Urutkan", onchange: e => { browse.sort = e.target.value; searchNow(); } }, Object.entries(SORTS).map(([value, text]) => el("option", { value, selected: value === browse.sort }, text)));
	return el("div", { className: "page" },
		el("div", { className: "top" }, el("h1", {}, "Jelajahi"), el("div", { className: "tabs", role: "tablist" }, Object.entries(KINDS_OF).map(([kind, k]) =>
			el("button", { role: "tab", "aria-selected": String(kind === browse.kind), onclick: () => browseKind(kind) }, k.many)))),
		el("div", { className: "filters" }, input, sort),
		el("div", { className: "chips" }, Object.entries(tags).map(([tag, text]) => el("button", { "aria-pressed": String(browse.tag === tag), onclick: () => { browse.tag = browse.tag === tag ? "" : tag; searchNow(); } }, text))),
		browse.error ? el("div", { className: "empty" }, el("h2", {}, "Katalog tidak bisa dibuka"), el("p", { className: "muted" }, browse.error), button("Coba lagi", () => searchNow(), "main"))
			: !browse.hits ? el("div", { className: "hits" }, Array.from({ length: 6 }, () => el("div", { className: "hit ghost" })))
			: !browse.hits.length ? el("div", { className: "empty" }, el("h2", {}, "Tidak ketemu"), el("p", { className: "muted" }, "Coba kata lain dalam bahasa Inggris, atau hapus kategorinya."))
			: [el("p", { className: "muted count" }, `${browse.total.toLocaleString("id-ID")} hasil untuk Minecraft ${GAME}`), el("div", { className: "hits" }, browse.hits.map(hitRow)),
				browse.hits.length < browse.total && el("div", { className: "more" }, button("Muat lagi", () => searchNow(true)))]);
}

function openProject(project, kind) {
	go("project", { project, kind, from: page });
	modrinth("project/" + project).then(data => {
		if (page !== "project" || detail.project !== project) return;
		detail.data = data;
		render(true);
		return modrinth(`project/${project}/members`).then(m => { detail.author = m.map(x => x.user.username).slice(0, 3).join(", "); if (page === "project") render(true); });
	}).catch(error => { detail.error = error.message; if (page === "project") render(true); });
}

function projectPage() {
	const { data, kind, project, from, author, error } = detail;
	const back = el("button", { className: "button back", "aria-label": "Kembali", onclick: () => go(from === "project" ? "browse" : from) }, icon(BACK));
	if (!data) return el("div", { className: "page" }, el("div", { className: "top" }, back, el("h1", {}, error ? "Tidak bisa dibuka" : "Memuat...")), error && el("p", { className: "muted" }, error));
	const fact = (name, value) => value && el("div", {}, el("dt", {}, name), el("dd", {}, value));
	const link = (text, href) => href && el("button", { className: "link", onclick: () => act("link", href) }, text);
	return el("div", { className: "page" },
		el("div", { className: "top project" }, back, picture(data.icon_url, data.title, "logo big"), el("div", { className: "grow" }, el("h1", {}, data.title), el("p", { className: "muted" }, data.description)), installButton({ project, title: data.title, kind })),
		data.gallery.length > 0 && el("div", { className: "strip" }, data.gallery.slice().sort((a, b) => b.featured - a.featured).slice(0, 8).map(g => el("button", { onclick: () => photo(g.raw_url || g.url, g.title || data.title) }, el("img", { src: g.url, alt: g.title || "", loading: "lazy" })))),
		el("div", { className: "columns" }, el("div", { className: "prose" }, markdown(data.body)),
			el("aside", {}, el("dl", {}, fact("Pembuat", author), fact("Unduhan", data.downloads.toLocaleString("id-ID")), fact("Pengikut", data.followers.toLocaleString("id-ID")), fact("Diperbarui", ago(data.updated)), fact("Lisensi", data.license && (data.license.name || data.license.id))),
				link("Buka di Modrinth", `https://modrinth.com/${kind}/${data.slug}`), link("Kode sumber", data.source_url), link("Laporkan masalah", data.issues_url))));
}

// ---------- markdown ----------

/** Deskripsi ditulis orang lain, jadi hanya disusun dari teks dan elemen yang dikenal, tidak pernah sebagai HTML. */
function markdown(source) {
	const text = new DOMParser().parseFromString(source.replace(/<img[^>]*?src=["']([^"']+)["'][^>]*>/gi, "\n\n![]($1)\n\n").replace(/<br\s*\/?>/gi, "\n").replace(/<h([1-6])[^>]*>/gi, (_, n) => "\n\n" + "#".repeat(n) + " ").replace(/<li[^>]*>/gi, "\n- ").replace(/<\/(p|div|h\d|li|ul|center|details|summary)>/gi, "\n\n"), "text/html").body.textContent;
	const inline = part => {
		const out = [], pattern = /!\[([^\]]*)\]\((\S+?)(?:\s+"[^"]*")?\)|\[((?:!\[[^\]]*\]\([^)]*\)|[^\]])+)\]\((\S+?)(?:\s+"[^"]*")?\)|\*\*(.+?)\*\*|__(.+?)__|`([^`]+)`|\*([^*\s][^*]*)\*|(https?:\/\/[^\s)>]+)/g;
		let at = 0;
		for (const m of part.matchAll(pattern)) {
			out.push(part.slice(at, m.index));
			at = m.index + m[0].length;
			if (m[2]) out.push(m[2].startsWith("https://cdn.modrinth.com/") ? el("img", { src: m[2], alt: m[1], loading: "lazy" }) : "");
			else if (m[4]) out.push(el("button", { className: "link", onclick: () => act("link", m[4]) }, inline(m[3])));
			else if (m[5] || m[6]) out.push(el("b", {}, inline(m[5] || m[6])));
			else if (m[7]) out.push(el("code", {}, m[7]));
			else if (m[8]) out.push(el("em", {}, m[8]));
			else if (m[9]) out.push(el("button", { className: "link", onclick: () => act("link", m[9]) }, m[9]));
		}
		out.push(part.slice(at));
		return out;
	};
	const blocks = [];
	let code = null, list = null;
	for (const line of text.split("\n")) {
		if (/^\s*```/.test(line)) {
			if (code) code = null; else blocks.push(code = el("pre"));
			list = null;
			continue;
		}
		if (code) { code.append(line + "\n"); continue; }
		const head = line.match(/^\s*(#{1,6})\s+(.*?)\s*#*$/), bullet = line.match(/^\s*(?:[-*+]|\d+\.)\s+(.*)$/);
		if (head) blocks.push(el(head[1].length < 3 ? "h2" : "h3", {}, inline(head[2])));
		else if (bullet) { if (!list) blocks.push(list = el("ul")); list.append(el("li", {}, inline(bullet[1]))); continue; }
		else if (/^\s*([-*_=]\s*){3,}$/.test(line) || /^\s*\|/.test(line)) { /* garis dan tabel dilewati */ }
		else if (line.trim()) { const p = el("p", {}, inline(line.replace(/^\s*>\s?/, ""))); if (p.childNodes.length && (p.textContent.trim() || p.querySelector("img"))) blocks.push(p); }
		list = null;
	}
	return blocks;
}
