"use strict";

const $ = id => document.getElementById(id);
const host = window.chrome.webview;
const waiting = new Map();
const meshes = new Map(), contents = new Map();
let state, page = "home", detail = null, search = "", busy = false, drawn = "", spinning = [], update = null, notes = [];

// ---------- hubungan ke aplikasi ----------

host.addEventListener("message", event => {
	const { id, state: next, error, result, progress, done, total } = event.data;
	if (progress !== undefined) {
		const request = waiting.get(progress);
		if (request && request.step && total > 0) request.step(done / total);
		return;
	}
	if (next) {
		if (next.playing) next.lastPlayed = null; // berubah terus selama game jalan
		state = next;
	}
	if (id !== undefined) {
		const { resolve, reject } = waiting.get(id);
		waiting.delete(id);
		error ? reject(new Error(error)) : resolve(result);
	}
	render();
	if (next) identify();
});

let lastId = 0;
function ask(action, value = null, files = [], step = null) {
	return new Promise((resolve, reject) => {
		const id = ++lastId;
		waiting.set(id, { resolve, reject, step });
		const message = { id, action, value };
		if (!files.length) return host.postMessage(message);
		try {
			host.postMessageWithAdditionalObjects(message, files);
		} catch {
			// Misalnya diseret langsung dari dalam browser atau dari dalam .zip lain.
			waiting.delete(id);
			reject(new Error("File itu belum tersimpan di komputer. Simpan dulu, lalu seret lagi."));
		}
	});
}

/** Menjalankan satu tindakan, menahan klik ganda, dan menampilkan hasilnya. */
async function act(action, value, done, files) {
	if (busy) return;
	busy = true;
	document.body.classList.add("busy");
	render(true);
	try {
		const result = await ask(action, value, files);
		const text = typeof done === "function" ? done(result) : done;
		if (text) toast(text);
		return true;
	} catch (error) {
		toast(error.message, true);
		return false;
	} finally {
		busy = false;
		render(true);
	}
}

const added = packs => !packs.length ? "" : packs.some(p => p.waiting)
	? "Paket siap. Tutup lalu buka lagi Minecraft supaya isinya muncul."
	: packs.length > 1 ? packs.length + " paket terpasang." : `Paket "${packs[0].ns}" terpasang.`;

// ---------- alat bantu tampilan ----------

function el(tag, props = {}, ...children) {
	const node = document.createElement(tag);
	for (const [key, value] of Object.entries(props)) {
		if (key.startsWith("on")) node.addEventListener(key.slice(2), value);
		else if (key in node) node[key] = value;
		else node.setAttribute(key, value);
	}
	node.append(...children.flat().filter(c => c !== null && c !== undefined && c !== false));
	return node;
}

const button = (text, onclick, kind = "") => el("button", { className: "button " + kind, disabled: busy, onclick }, text);

function toast(text, bad = false) {
	const node = el("div", { className: "toast" + (bad ? " bad" : "") }, text);
	$("toasts").append(node);
	setTimeout(() => node.remove(), bad ? 14000 : 5000);
}

function confirmed(title, text, yes, kind = "danger") {
	const dialog = $("dialog");
	dialog.className = "";
	dialog.replaceChildren(el("h2", {}, title), el("p", {}, text), el("footer", {},
		el("button", { className: "button", autofocus: true, onclick: () => dialog.close() }, "Batal"),
		el("button", { className: "button " + kind, onclick: () => dialog.close("ya") }, yes)));
	dialog.returnValue = "";
	dialog.showModal();
	return new Promise(resolve => dialog.addEventListener("close", () => resolve(dialog.returnValue === "ya"), { once: true }));
}

function ago(time) {
	const minutes = Math.round((Date.now() - new Date(time)) / 60000);
	if (minutes < 2) return "Baru saja";
	if (minutes < 60) return minutes + " menit lalu";
	if (minutes < 24 * 60) return Math.round(minutes / 60) + " jam lalu";
	if (minutes < 30 * 24 * 60) return Math.round(minutes / 1440) + " hari lalu";
	return new Date(time).toLocaleDateString("id-ID", { day: "numeric", month: "long", year: "numeric" });
}

const count = p => [`${p.items} item`, `${p.mobs} mob`, p.skills && `${p.skills} skill`, p.world && `${p.world} isi dunia`].filter(Boolean).join(", ");
const icon = path => {
	const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
	svg.setAttribute("viewBox", "0 0 16 16");
	const shape = document.createElementNS("http://www.w3.org/2000/svg", "path");
	shape.setAttribute("d", path);
	svg.append(shape);
	return svg;
};
const PLAY = "M4 2h2v1h2v1h2v1h2v1h1v1h1v2h-1v1h-1v1h-2v1H8v1H6v1H4z", DOWN = "M7 1h2v7h3v1h-1v1h-1v1H9v1H7v-1H6v-1H5V9H4V8h3zM2 13h12v2H2z", BACK = "M8 3h2v2H8v2H6v2h2v2h2v2H8v-2H6v-2H4V7h2V5h2z", BIN = "M6 1h4v1h4v2H2V2h4zM3 5h10v10H3zm2 2v6h1V7zm2.5 0v6h1V7zM10 7v6h1V7z";
const searchBox = placeholder => el("input", { className: "search", id: "search", type: "search", placeholder, value: search, "aria-label": placeholder, oninput: e => { search = e.target.value; render(true); } });

function photo(src, alt) {
	const dialog = $("dialog");
	dialog.className = "photo";
	dialog.replaceChildren(el("img", { alt, src, onclick: () => dialog.close() }));
	dialog.showModal();
}

// ---------- isi paket ----------

const url = (pack, path) => `paket/${pack.key}/${path}?v=${encodeURIComponent(pack.time)}`;
const asset = (id, folder, end) => { const [ns, path] = id.split(":"); return `assets/${ns}/${folder}${path}${end}`; };

function contentOf(pack) {
	const key = pack.key + pack.time;
	if (!contents.has(key)) {
		contents.set(key, (async () => {
			const json = path => fetch(url(pack, path)).then(r => r.ok ? r.json() : {});
			const [data, names] = await Promise.all([json(`data/${pack.ns}/mineadd/content.json`), json(`assets/${pack.ns}/lang/id_id.json`)]);
			return { items: data.items || [], mobs: data.mobs || [], names };
		})());
	}
	return contents.get(key);
}

function image(source) {
	return new Promise((resolve, reject) => {
		const img = new Image();
		img.onload = () => resolve(img);
		img.onerror = reject;
		img.src = source;
	});
}

function meshOf(pack, mob) {
	const key = pack.key + pack.time + mob.id;
	if (!meshes.has(key)) {
		meshes.set(key, (async () => {
			const [geo, texture] = await Promise.all([fetch(url(pack, asset(mob.model.geo, "", ""))).then(r => r.json()), image(url(pack, asset(mob.model.texture, "", "")))]);
			return Model.load(geo, texture);
		})());
	}
	return meshes.get(key);
}

/** Potret mob. Kalau modelnya tidak bisa digambar, bingkainya dibiarkan kosong. */
async function portrait(pack, mob, canvas, spin = false) {
	try {
		const mesh = await meshOf(pack, mob);
		if (spin && !matchMedia("(prefers-reduced-motion: reduce)").matches) spinning.push({ mesh, canvas });
		else Model.draw(mesh, canvas, 145);
	} catch (error) {
		console.warn("Model " + mob.id + " tidak tampil", error);
	}
}

const itemTexture = (pack, item) => el("img", { className: "item", alt: "", src: url(pack, `assets/${pack.ns}/textures/item/${item.id}.png`), onerror: e => e.target.remove() });

/** Gambar kartu: maksimal dua mob terkuat, atau item kalau paketnya tanpa mob. */
async function cover(pack, art) {
	const { items, mobs } = await contentOf(pack);
	const best = mobs.filter(m => m.model).sort((a, b) => b.health - a.health).slice(0, 2);
	for (const mob of best) {
		const canvas = el("canvas", { width: 296, height: 296 });
		art.append(canvas);
		portrait(pack, mob, canvas);
	}
	if (!best.length) art.append(...items.slice(0, 3).map(item => itemTexture(pack, item)));
}

(function spin(time) {
	for (const { mesh, canvas } of spinning) if (canvas.isConnected) Model.draw(mesh, canvas, 145 + time / 40, true);
	requestAnimationFrame(spin);
})(0);

// ---------- halaman ----------

function status(pack) {
	return pack.waiting ? el("span", { className: "tag wait" }, "Aktif setelah Minecraft dibuka lagi")
		: pack.enabled ? el("span", { className: "tag" }, "Aktif") : el("span", { className: "tag off" }, "Dimatikan");
}

async function toggle(pack) {
	if (pack.enabled && !await confirmed(`Matikan "${pack.ns}"?`, "Item dan mob dari paket ini hilang dari world yang kamu buka selama paketnya mati, dan tidak kembali saat dinyalakan lagi. Cadangkan world-nya dulu kalau penting.", "Matikan")) return;
	act(pack.enabled ? "disable" : "enable", pack.key, pack.enabled ? "Paket dimatikan." : "Paket dinyalakan. Berlaku saat Minecraft dibuka lagi.");
}

async function remove(pack) {
	if (!await confirmed(`Hapus "${pack.ns}"?`, "Item dan mob dari paket ini akan hilang dari world yang memakainya. File paketnya disimpan di folder .lama.", "Hapus")) return;
	if (await act("remove", pack.key, "Paket dihapus.")) go("packs");
}

const toggler = pack => el("button", { className: "switch", role: "switch", "aria-checked": String(pack.enabled), "aria-label": "Aktifkan " + pack.ns, disabled: busy || pack.waiting, onclick: () => toggle(pack) });

function packCard(pack) {
	const art = el("button", { className: "art", "aria-label": "Buka " + pack.ns, onclick: () => go("packs", pack.key) });
	cover(pack, art);
	return el("article", { className: "card click" + (pack.enabled ? "" : " off") }, art, el("div", { className: "info" },
		el("h3", {}, pack.ns), el("p", { className: "muted" }, count(pack)),
		el("div", { className: "row" }, status(pack), el("div", { className: "grow" }), toggler(pack))));
}

function downloadCard(pack) {
	const art = el("div", { className: "art" });
	cover(pack, art);
	const update = state.packs.some(p => p.ns === pack.ns);
	return el("article", { className: "card" }, art, el("div", { className: "info" },
		el("h3", {}, pack.ns), el("p", { className: "muted" }, count(pack) + ", diunduh " + ago(pack.time).toLowerCase()),
		el("div", { className: "row" }, el("div", { className: "grow" }), button(update ? "Perbarui" : "Pasang", () => act("install-pack", pack.key, added), "main"))));
}

const emptyPacks = () => el("div", { className: "empty" }, el("h2", {}, "Belum ada paket"),
	el("p", { className: "muted" }, "Buat mob atau item sendiri di halaman Buat, lalu klik \"Pasang ke Minecraft\"."),
	button("Buat sekarang", () => go("make"), "main"));

const notice = (kind, title, text, ...actions) => el("div", { className: "notice " + kind }, el("div", {}, el("b", {}, title), el("p", { className: "muted" }, text)), actions);
const section = (title, more, ...content) => el("section", {}, el("div", { className: "bar" }, el("h2", {}, title), more && el("button", { className: "link", onclick: more }, "Lihat semua")), content);

let popular = null;
function loadPopular() {
	popular = [];
	find("mod", { sort: "downloads", tag: "adventure", limit: 6 }).then(({ hits }) => { popular = hits; if (page === "home") render(true); }).catch(() => setTimeout(() => { popular = null; }, 60000));
}

function home() {
	if (!popular) loadPopular();
	const label = busy ? "Sebentar..." : state.playing ? "Sedang main" : state.installed ? "Main" : state.outdated ? "Perbarui" : "Pasang";
	const play = el("button", { className: "play", disabled: busy || !state.minecraft || state.playing, onclick: () => state.installed
		? act("play", null, "Minecraft Launcher dibuka. Pilih profil \"Mineadd\", lalu klik Play.")
		: act("install", null, "Mineadd terpasang. Klik Main untuk mulai.") }, icon(state.installed ? PLAY : DOWN), label);
	const total = state.worlds.reduce((sum, w) => sum + w.played, 0), mods = state.entries.filter(e => e.kind === "mod" && e.enabled).length;
	const facts = [["Minecraft", "1.21.1"], ["Mod aktif", mods || "-"], ["RAM", state.memory + " GB"], ["Waktu main", total < 60 ? "-" : hours(total).replace(" dimainkan", "")], ["Terakhir main", state.playing ? "Sekarang" : state.lastPlayed ? ago(state.lastPlayed) : "Belum pernah"]];
	const updates = state.entries.filter(updateOf);
	return [
		el("section", { className: "hero" }, el("h1", {}, "Mineadd"),
			el("p", {}, "Masuk dungeon bersama sepuluh pendamping, lawan Gravewarden, dan saksikan ultimate mereka."),
			el("div", { className: "launch" }, play, el("dl", { className: "facts" }, facts.map(([name, value]) => el("div", {}, el("dt", {}, name), el("dd", {}, value)))))),
		el("div", { className: "home" },
			!state.minecraft && notice("bad", "Minecraft Java belum ditemukan", "Pasang Minecraft Launcher, masuk dengan akunmu, buka sekali, lalu kembali ke sini."),
			state.crashed && notice("bad", "Game terakhir berhenti karena crash", "Lihat laporannya untuk tahu kemungkinan penyebabnya.", button("Lihat laporan", () => showReport("crash"))),
			updates.length > 0 && notice("", `${updates.length} pembaruan tersedia`, updates.map(e => e.name).join(", "), button("Perbarui semua", () => updates.forEach(updateEntry), "main")),
			state.downloads.length > 0 && section("Baru di folder Unduhan", null, el("div", { className: "cards" }, state.downloads.map(downloadCard))),
			state.worlds.length > 0 && section("World terakhir", () => go("worlds"), el("div", { className: "tiles" }, state.worlds.slice(0, 3).map(world => el("article", { className: "tile" }, worldIcon(world),
				el("div", {}, el("h3", {}, world.name), el("p", { className: "muted" }, ago(world.time))), button("Cadangkan", () => backup(world)))))),
			section("Paket Studio", state.packs.length ? () => go("packs") : null, state.packs.length ? el("div", { className: "cards" }, state.packs.slice(0, 3).map(packCard)) : emptyPacks()),
			popular && popular.length > 0 && section("Mod petualangan populer", () => { browse.sort = "downloads"; Object.assign(browse, { kind: "mod", tag: "adventure", query: "" }); go("browse"); searchNow(); },
				el("div", { className: "tiles" }, popular.map(hit => el("article", { className: "tile" }, el("button", { className: "open", onclick: () => openProject(hit.project_id, "mod") }, picture(hit.icon_url, hit.title), el("div", {}, el("h3", {}, hit.title), el("p", { className: "muted" }, number(hit.downloads) + " unduhan"))), installButton(hitItem(hit, "mod")))))),
			notes.length > 0 && section("Catatan versi", null, el("div", { className: "notes" }, notes.slice(0, 3).map(n => el("article", {}, el("h3", {}, n.title), el("ul", {}, n.points.map(p => el("li", {}, p)))))))),
	];
}

function packs() {
	const match = p => p.ns.includes(search.toLowerCase());
	const list = state.packs.filter(match);
	return el("div", { className: "page" },
		el("div", { className: "top" }, el("h1", {}, "Paket Studio"), state.packs.length > 5 && searchBox("Cari paket"), button("Pilih file...", () => act("browse", null, added))),
		state.downloads.length > 0 && el("section", { style: "margin-bottom:32px" }, el("h2", {}, "Baru di folder Unduhan"), el("div", { className: "cards" }, state.downloads.map(downloadCard))),
		state.packs.length > 0 && el("h2", {}, "Terpasang"),
		!state.packs.length ? emptyPacks() : list.length ? el("div", { className: "cards" }, list.map(packCard)) : el("p", { className: "muted" }, `Tidak ada paket bernama "${search}".`));
}

const RANKS = { biasa: "Mob biasa", elit: "Elit", bos: "Bos" };
const KINDS = { material: "Bahan", food: "Makanan", wand: "Tongkat" };

function packDetail(pack) {
	const body = el("div", {});
	contentOf(pack).then(({ items, mobs, names }) => {
		const stat = (name, value) => [el("dt", {}, name), el("dd", {}, value)];
		if (mobs.length) body.append(el("h2", {}, "Mob"), el("div", { className: "mobs" }, mobs.map(mob => {
			const art = el("div", { className: "art" });
			if (mob.model) {
				const canvas = el("canvas", { width: 420, height: 420 });
				art.append(canvas);
				portrait(pack, mob, canvas, true);
			}
			return el("article", { className: "mob" }, art, el("div", { className: "info" },
				el("h3", {}, names[`entity.${pack.ns}.${mob.id}`] || mob.id), el("p", { className: "muted" }, RANKS[mob.rank] || mob.rank || ""),
				el("dl", { className: "stats" }, stat("Nyawa", mob.health), stat("Serangan", mob.attack), stat("Muncul", mob.spawn ? "Alami" : "Lewat telur"))));
		})));
		if (items.length) body.append(el("h2", {}, "Item"), el("div", { className: "items" }, items.map(item => el("div", {},
			el("span", { className: "slot" }, itemTexture(pack, item)),
			el("div", {}, el("b", {}, names[`item.${pack.ns}.${item.id}`] || item.id), el("span", { className: "muted" }, KINDS[item.kind] || item.kind || ""))))));
	}).catch(() => body.append(el("p", { className: "muted" }, "Isi paket ini tidak terbaca.")));
	const back = el("button", { className: "button back", "aria-label": "Kembali", onclick: () => go("packs") }, icon(BACK));
	return el("div", { className: "page" },
		el("div", { className: "top" }, back, el("div", { className: "grow" }, el("h1", {}, pack.ns), el("p", {}, status(pack), el("span", { className: "muted" }, ` · ${count(pack)} · ${Math.max(1, Math.round(pack.size / 1024))} KB`))),
			toggler(pack), button("Hapus", () => remove(pack))), body);
}

function shots() {
	return el("div", { className: "page" },
		el("div", { className: "top" }, el("h1", {}, "Galeri"), state.shots.length > 0 && button("Buka folder", () => act("folder", "screenshots"))),
		state.shots.length ? el("div", { className: "shots" }, state.shots.map(shot => el("button", { title: ago(shot.time), onclick: () => photo("layar/" + encodeURIComponent(shot.name), shot.name) }, el("img", { loading: "lazy", alt: shot.name, src: "layar/" + encodeURIComponent(shot.name) }))))
			: el("div", { className: "empty" }, el("h2", {}, "Belum ada screenshot"), el("p", { className: "muted" }, "Tekan F2 di dalam game. Gambarnya muncul di sini.")));
}

function settings() {
	const output = el("output", {}, state.memory + " GB");
	const slider = el("input", { type: "range", min: 2, max: state.maxMemory, value: state.memory, disabled: busy || !state.installed, "aria-label": "RAM untuk Minecraft",
		oninput: e => { output.textContent = e.target.value + " GB"; }, onchange: e => act("memory", Number(e.target.value), `RAM diatur ke ${e.target.value} GB.`) });
	const folder = (text, name) => button(text, () => act("folder", name));
	const license = el("pre", { hidden: true });
	return el("div", { className: "page" }, el("div", { className: "top" }, el("h1", {}, "Pengaturan")),
		el("section", { className: "setting" }, el("h2", {}, "RAM untuk Minecraft"),
			el("p", {}, state.installed ? `Komputer ini punya ${state.totalMemory} GB. Saran untuk Mineadd: ${state.suggestedMemory} GB. Terlalu besar justru bisa membuat game tersendat.` : "Bisa diatur setelah Mineadd dipasang."),
			el("div", { className: "wide" }, slider, output)),
		el("section", { className: "setting" }, el("h2", {}, "Pintasan"), el("p", {}, "Menaruh Mineadd di Desktop dan menu Start, supaya tidak perlu dicari di folder Unduhan."),
			el("div", { className: "side" }, button("Buat pintasan", () => act("shortcut", null, "Pintasan Mineadd ada di Desktop dan menu Start.")))),
		el("section", { className: "setting" }, el("h2", {}, "Pasang ulang"), el("p", {}, "Kalau game tidak mau terbuka. World, paket, dan setelanmu tidak berubah."),
			el("div", { className: "side" }, button("Pasang ulang", () => act("install", null, "Mineadd sudah dipasang ulang.")))),
		el("section", { className: "setting" }, el("h2", {}, "Laporan"), el("p", {}, "Kalau game bermasalah, salin laporannya dan kirim ke Claude."),
			el("div", { className: "side" }, state.hasReport && button("Crash terakhir", () => showReport("crash")), button("Catatan game", () => showReport("log")))),
		el("section", { className: "setting" }, el("h2", {}, "Folder"), el("p", {}, "Tidak perlu dibuka untuk main."),
			el("div", { className: "side" }, folder("World", "saves"), folder("Mod", "mods"), folder("Semua", null))),
		el("section", { className: "setting" }, el("h2", {}, "Tentang"), el("p", {}, `Mod ${state.version}, aplikasi ${state.app}. Tidak berafiliasi dengan Mojang, Microsoft, atau Modrinth. Memakai Fabric, GeckoLib, dan Microsoft WebView2.`),
			el("div", { className: "side" }, button("Cari pembaruan", () => checkUpdate(true)), button("Lisensi WebView2", async () => {
				license.textContent = await (await fetch("lisensi-webview2.txt")).text();
				license.hidden = !license.hidden;
			}))), license);
}

/** Pembaruan aplikasi. Tanpa internet atau tanpa rilis baru, tidak ada yang ditampilkan kecuali diminta. */
async function checkUpdate(asked) {
	try {
		update = await ask("check-update");
		if (asked && !update) toast("Aplikasi sudah versi terbaru.");
	} catch (error) {
		if (asked) toast(error.message, true);
	}
	const bar = $("update");
	bar.hidden = !update;
	if (update) bar.replaceChildren(el("b", {}, "Versi " + update.version + " tersedia"), button("Perbarui aplikasi", async () => {
		if (await confirmed("Perbarui ke versi " + update.version + "?", (update.notes ? update.notes.slice(0, 400) + "\n\n" : "") + "Aplikasi akan menutup dan terbuka lagi sendiri.", "Perbarui", "main")) act("update");
	}, "main"));
}

function go(next, key = null) {
	search = "";
	page = next;
	detail = key;
	render(true);
	$("main").scrollTop = 0;
}

function render(force = false) {
	if (!state) return;
	// Jendela yang diaktifkan lagi mengirim keadaan yang sama; jangan ganti halaman yang sedang dipakai.
	const now = JSON.stringify(state);
	if (!force && now === drawn) return;
	drawn = now;
	// Halaman Buat tidak pernah digambar ulang, supaya isian yang belum selesai tidak hilang.
	const making = page === "make", maker = $("maker");
	if (making && !maker.src) maker.src = "studio/index.html?app";
	maker.hidden = !making;
	$("main").hidden = making;
	// Teks yang disorot harus tetap disorot, supaya ketikan berikutnya menggantikannya, bukan menempel di depannya.
	const typing = document.activeElement?.id === "search" && [document.activeElement.selectionStart, document.activeElement.selectionEnd];
	const main = $("main"), scroll = main.scrollTop;
	spinning = [];
	const pack = page === "packs" && state.packs.find(p => p.key === detail);
	main.replaceChildren(...[making ? [] : pack ? packDetail(pack) : { home, packs, shots, settings, browse: browsePage, project: projectPage, worlds: worldsPage, mods: libraryPage, textures: libraryPage, shaders: libraryPage }[page]()].flat().filter(Boolean));
	main.scrollTop = scroll;
	if (typing) { $("search").focus(); $("search").setSelectionRange(...typing); }
	for (const b of document.querySelectorAll("nav [data-page]")) {
		const on = b.dataset.page === (page === "project" ? detail.from : page), count = { packs: state.downloads.length, mods: updatesOf("mod").length, textures: updatesOf("resourcepack").length, shaders: updatesOf("shader").length }[b.dataset.page];
		b.classList.toggle("on", on);
		b.setAttribute("aria-current", on ? "page" : "false");
		const badge = b.querySelector("i");
		if (badge) { badge.hidden = !count; badge.textContent = count; }
	}
	$("versions").textContent = `Mod ${state.version} · Aplikasi ${state.app}`;
	drawQueue();
}

/** Shader dari halaman Buat. Iris (dan Sodium) dipasang atau dinyalakan sekalian kalau belum. */
async function installShader({ name, file }, zip) {
	if (!state.installed) return toast("Pasang Mineadd dulu di Beranda.", true);
	const iris = ["sodium", "iris"].map(id => state.entries.find(e => e.id === id));
	const ready = iris[1] && iris.every(e => !e || e.enabled);
	if (!ready && state.playing) return toast("Shader butuh Iris, yang baru bisa dipasang setelah Minecraft ditutup. Tutup dulu, lalu klik lagi.", true);
	const playing = state.playing;
	if (!await act("make-shader", { file, zip }, chosen => !playing ? `Shader "${name}" terpasang dan dinyalakan.`
		: chosen ? `Shader "${name}" diperbarui. Tekan R di dalam game untuk melihatnya.`
		: `Shader "${name}" terpasang. Di dalam game tekan O, lalu pilih ${file}.`)) return;
	for (const entry of iris) if (entry && !entry.enabled) await act("entry-on", { kind: "mod", file: entry.file });
	if (!iris[1]) await installProject({ project: IRIS, title: "Iris", kind: "mod" });
}

// ---------- mulai ----------

for (const b of document.querySelectorAll("nav [data-page]")) b.onclick = () => go(b.dataset.page);

addEventListener("message", async event => {
	if (event.source !== $("maker").contentWindow || event.origin !== location.origin || !["pasang", "pasang-shader"].includes(event.data.mineadd)) return;
	const data = await new Promise(resolve => {
		const reader = new FileReader();
		reader.onload = () => resolve(reader.result.split(",")[1]);
		reader.readAsDataURL(new Blob([event.data.zip]));
	});
	if (event.data.mineadd === "pasang-shader") return installShader(event.data, data);
	act("make", data, packs => added(packs) + (state.playing && !packs[0].waiting ? " Buka ulang Minecraft supaya isinya muncul." : ""));
});

let depth = 0;
const files = e => e.dataTransfer && [...e.dataTransfer.types].includes("Files");
addEventListener("dragenter", e => { if (files(e)) { depth++; $("drop").classList.add("on"); } });
addEventListener("dragleave", e => { if (files(e) && --depth <= 0) { depth = 0; $("drop").classList.remove("on"); } });
addEventListener("dragover", e => e.preventDefault());
addEventListener("drop", e => {
	e.preventDefault();
	depth = 0;
	$("drop").classList.remove("on");
	if (files(e)) act("add", null, added, [...e.dataTransfer.files]);
});

ask("state").catch(error => toast(error.message, true));
fetch("notes.json").then(r => r.json()).then(list => { notes = list; render(true); });
checkUpdate(false);
// Menangkap game yang dibuka atau ditutup, world baru, dan unduhan baru tanpa perlu diklik.
setInterval(() => { if (!document.hidden && !busy) ask("state").catch(() => {}); }, 5000);
