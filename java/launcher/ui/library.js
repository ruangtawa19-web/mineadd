// Yang sudah terpasang: mod, tekstur, shader, world, cadangan, dan laporan crash.
"use strict";

const megabytes = size => size >= 1e9 ? (size / 1e9).toLocaleString("id-ID", { maximumFractionDigits: 1 }) + " GB" : size >= 1e6 ? Math.round(size / 1e6) + " MB" : Math.max(1, Math.round(size / 1e3)) + " KB";
const LIBRARY = {
	mods: { kind: "mod", folder: "mods", title: "Mod", empty: "Belum ada mod tambahan", hint: "Mod bisa menambah isi game atau membuatnya lebih lancar." },
	textures: { kind: "resourcepack", folder: "resourcepacks", title: "Tekstur", empty: "Belum ada paket tekstur", hint: "Paket tekstur mengubah tampilan blok, item, dan menu." },
	shaders: { kind: "shader", folder: "shaderpacks", title: "Shader", empty: "Belum ada shader", hint: "Shader mengubah cahaya, bayangan, dan air. Butuh kartu grafis yang kuat. Iris dan Sodium ikut terpasang otomatis." },
};

const updatesOf = kind => state.entries.filter(e => e.kind === kind && updateOf(e));

function updateEntry(entry) {
	const version = updateOf(entry);
	return installProject({ project: version.project_id, title: entry.name, kind: entry.kind, version, replaces: entry });
}

function entryRow(entry) {
	const version = identified.get(entry.sha512), update = updateOf(entry);
	const remove = async () => {
		if (await confirmed(`Hapus ${entry.name}?`, entry.kind === "mod" ? "Blok, item, dan mob dari mod ini akan hilang dari world yang memakainya. Filenya masuk Recycle Bin." : "Filenya masuk Recycle Bin.", "Hapus")) act("entry-delete", { kind: entry.kind, file: entry.file }, entry.name + " dihapus.");
	};
	const about = el("div", {}, el("h3", {}, entry.name, el("small", {}, " " + entry.version)), el("p", {}, entry.description || entry.file));
	const logo = picture(entry.icon && `ikon/${entry.kind}/${encodeURIComponent(entry.file)}?v=${entry.sha512.slice(0, 12)}`, entry.name);
	return el("article", { className: "hit" + (entry.enabled || entry.required ? "" : " off") },
		version ? el("button", { className: "open", onclick: () => openProject(version.project_id, entry.kind) }, logo, about) : el("div", { className: "open" }, logo, about),
		entry.required ? el("span", { className: "tag off" }, "Wajib") : [
			update && (jobOf(update.project_id) ? el("span", { className: "tag" }, "Mengunduh...") : button("Perbarui ke " + update.version_number, () => updateEntry(entry), "main")),
			el("button", { className: "switch", role: "switch", "aria-checked": String(entry.enabled), "aria-label": "Aktifkan " + entry.name, disabled: busy, onclick: () => act(entry.enabled ? "entry-off" : "entry-on", { kind: entry.kind, file: entry.file }) }),
			el("button", { className: "button icon", "aria-label": "Hapus " + entry.name, title: "Hapus", disabled: busy, onclick: remove }, icon(BIN))]);
}

function libraryPage() {
	const { kind, folder, title, empty, hint } = LIBRARY[page];
	const all = state.entries.filter(e => e.kind === kind), list = all.filter(e => (e.name + " " + e.description).toLowerCase().includes(search.toLowerCase())), updates = updatesOf(kind);
	const own = all.filter(e => !e.required);
	return el("div", { className: "page" },
		el("div", { className: "top" }, el("h1", {}, title), all.length > 5 && searchBox("Cari " + title.toLowerCase()), button("Buka folder", () => act("folder", folder)),
			updates.length > 1 && button(`Perbarui semua (${updates.length})`, () => updates.forEach(updateEntry), "main"), own.length > 0 && button("Tambah " + title.toLowerCase(), () => browseKind(kind), updates.length > 1 ? "" : "main")),
		all.length > 0 && el("div", { className: "hits" }, list.map(entryRow)),
		!own.length && el("div", { className: "empty" }, el("h2", {}, empty), el("p", { className: "muted" }, hint), button("Jelajahi " + title.toLowerCase(), () => browseKind(kind), "main")));
}

// ---------- world ----------

const hours = seconds => seconds < 60 ? "" : seconds < 3600 ? Math.round(seconds / 60) + " menit dimainkan" : (seconds / 3600).toLocaleString("id-ID", { maximumFractionDigits: 1 }) + " jam dimainkan";
const worldIcon = world => picture(world.icon && `dunia/${encodeURIComponent(world.folder)}?v=${encodeURIComponent(world.time)}`, world.name);
const backup = world => act("world-backup", world.folder, `World "${world.name}" sudah dicadangkan.`);

function worldsPage() {
	const remove = async world => {
		if (await confirmed(`Hapus world "${world.name}"?`, "World-nya masuk Recycle Bin. Cadangan yang sudah kamu buat tidak ikut terhapus.", "Hapus")) act("world-delete", world.folder, `World "${world.name}" dihapus.`);
	};
	const restore = async file => {
		if (await confirmed("Pulihkan cadangan ini?", "Cadangan muncul sebagai world baru. World yang sekarang tidak berubah.", "Pulihkan", "main")) act("backup-restore", file.name, name => `World "${name}" sudah kembali.`);
	};
	const drop = async file => {
		if (await confirmed("Hapus cadangan ini?", file.name + " masuk Recycle Bin.", "Hapus")) act("backup-delete", file.name, "Cadangan dihapus.");
	};
	return el("div", { className: "page" },
		el("div", { className: "top" }, el("h1", {}, "World"), button("Buka folder", () => act("folder", "saves"))),
		state.worlds.length ? el("div", { className: "hits" }, state.worlds.map(world => el("article", { className: "hit" }, el("div", { className: "open" }, worldIcon(world),
			el("div", {}, el("h3", {}, world.name), el("p", {}, [world.hardcore ? "Hardcore" : world.mode, hours(world.played), megabytes(world.size)].filter(Boolean).join(" · ")), el("p", { className: "meta" }, "Terakhir dibuka " + ago(world.time).toLowerCase()))),
			button("Cadangkan", () => backup(world)), el("button", { className: "button icon", "aria-label": "Hapus " + world.name, title: "Hapus", disabled: busy, onclick: () => remove(world) }, icon(BIN)))))
			: el("div", { className: "empty" }, el("h2", {}, "Belum ada world"), el("p", { className: "muted" }, "World dibuat di dalam game. Setelah itu kamu bisa mencadangkannya di sini.")),
		state.backups.length > 0 && el("section", { className: "after" }, el("h2", {}, "Cadangan"), el("div", { className: "hits" }, state.backups.map(file => el("article", { className: "hit small" },
			el("div", { className: "open" }, el("div", {}, el("h3", {}, file.name.replace(/^\d{4}-\d\d-\d\d_\d\d-\d\d-\d\d_|\.zip$/g, "")), el("p", { className: "meta" }, `${new Date(file.time).toLocaleString("id-ID", { dateStyle: "long", timeStyle: "short" })} · ${megabytes(file.size)}`))),
			button("Pulihkan", () => restore(file)), el("button", { className: "button icon", "aria-label": "Hapus cadangan", title: "Hapus", disabled: busy, onclick: () => drop(file) }, icon(BIN)))))));
}

// ---------- laporan ----------

function advice(text) {
	if (/OutOfMemoryError/.test(text)) return "Minecraft kehabisan RAM. Naikkan RAM di Pengaturan, atau matikan shader dan mod yang berat.";
	if (/Incompatible mods found|requires .+ of .+, which is missing|ModResolutionException/.test(text)) return "Ada mod yang tidak cocok atau kekurangan mod lain. Matikan mod yang terakhir kamu pasang, lalu coba lagi.";
	if (/GLFW error|OpenGL|NoSuchDriver|EXCEPTION_ACCESS_VIOLATION/.test(text)) return "Kemungkinan dari kartu grafis. Perbarui driver-nya, dan matikan shader dulu.";
	if (/Mixin apply .*failed|MixinApplyError/.test(text)) return "Dua mod bentrok. Matikan mod yang terakhir kamu pasang, lalu coba lagi.";
	return "Kalau ini terjadi setelah memasang mod baru, matikan mod itu dulu. Kalau tidak, salin laporannya dan kirim ke Claude.";
}

async function showReport(which) {
	try {
		const text = await ask("report", which), dialog = $("dialog");
		dialog.className = "report";
		dialog.replaceChildren(el("h2", {}, which === "crash" ? "Laporan crash" : "Catatan game terakhir"), which === "crash" && el("p", {}, advice(text)) || "", el("pre", { tabIndex: 0 }, text),
			el("footer", {}, el("button", { className: "button", onclick: () => dialog.close() }, "Tutup"), el("button", { className: "button main", onclick: () => navigator.clipboard.writeText(text).then(() => { dialog.close(); toast("Laporan disalin."); }) }, "Salin laporan")));
		dialog.showModal();
	} catch (error) {
		toast(error.message, true);
	}
}
