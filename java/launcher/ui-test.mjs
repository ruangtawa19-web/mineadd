// Memakai Mineadd.exe seperti pemain, di Windows sungguhan (dijalankan GitHub Actions). Butuh playwright-core.
import { chromium } from "playwright-core";
import { execFileSync, spawn } from "node:child_process";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";

const minecraft = path.join(process.env.APPDATA, ".minecraft"), game = path.join(process.env.APPDATA, ".mineadd");
const profiles = path.join(minecraft, "launcher_profiles.json"), packs = path.join(game, "mineadd-studio");
const downloads = path.join(os.homedir(), "Downloads"), pack = path.resolve("tes-studio.zip");
fs.mkdirSync(minecraft, { recursive: true });
fs.mkdirSync(downloads, { recursive: true });
fs.mkdirSync("layar", { recursive: true });
fs.writeFileSync(profiles, '{"profiles":{},"settings":{},"version":3}');
fs.copyFileSync(pack, path.join(downloads, "mineadd-java.zip"));

const app = spawn(path.resolve("Mineadd.exe"), { env: { ...process.env, WEBVIEW2_ADDITIONAL_BROWSER_ARGUMENTS: "--remote-debugging-port=9222" } });
let browser, page;
const desktop = name => execFileSync("powershell", ["-NoProfile", "-Command", `Add-Type -AssemblyName System.Windows.Forms,System.Drawing
	$area = [Windows.Forms.Screen]::PrimaryScreen.Bounds; $image = New-Object Drawing.Bitmap $area.Width, $area.Height
	[Drawing.Graphics]::FromImage($image).CopyFromScreen($area.Location, [Drawing.Point]::Empty, $area.Size); $image.Save("$pwd\\layar\\${name}.png")`]);
try {
	for (let i = 0; !page; i++) {
		assert.ok(i < 40, "jendela tidak pernah siap");
		await new Promise(resolve => setTimeout(resolve, 1000));
		// Sambungan yang dibuat sebelum halamannya ada tidak pernah melihat halaman itu, jadi disambung ulang.
		browser = await chromium.connectOverCDP("http://127.0.0.1:9222").catch(() => null);
		page = browser && browser.contexts().flatMap(c => c.pages()).find(p => p.url().endsWith("/index.html"));
		if (browser && !page) await browser.close();
	}
	page.setDefaultTimeout(15000);
	const problems = [];
	page.on("pageerror", error => problems.push(error.message));
	const shot = name => page.screenshot({ path: `layar/${name}.png` });
	const says = text => page.locator(".toast", { hasText: text }).last().waitFor();
	const main = page.locator("main");

	await main.getByText("Baru di folder Unduhan").waitFor();
	await page.waitForTimeout(1500);
	await shot("1-awal");
	await page.locator(".play", { hasText: "Pasang" }).click();
	await says("Mineadd terpasang");
	await page.locator(".play", { hasText: "Main" }).waitFor();
	assert.equal(fs.readdirSync(path.join(game, "mods")).length, 2);
	const profile = () => JSON.parse(fs.readFileSync(profiles, "utf8")).profiles.mineadd;
	assert.equal(profile().gameDir, game);

	await page.locator(".card .button", { hasText: "Pasang" }).click();
	await says('Paket "tesstudio" terpasang');
	assert.ok(fs.existsSync(path.join(packs, "studio-tesstudio.zip")));
	await page.waitForTimeout(6000); // pesan hilang dulu
	await shot("2-terpasang");

	await page.locator("[data-page=packs]").click();
	await page.locator(".switch").click();
	await page.locator("dialog .danger").click();
	await says("Paket dimatikan");
	assert.ok(!fs.existsSync(path.join(packs, "studio-tesstudio.zip")));
	await page.locator(".switch[aria-checked=false]").click();
	await says("Paket dinyalakan");
	assert.ok(fs.existsSync(path.join(packs, "studio-tesstudio.zip")));
	await page.locator(".card .art").click();
	await main.getByText("Naga Es").waitFor();
	await page.waitForTimeout(6000);
	assert.ok(await page.locator(".mob canvas").first().evaluate(c => c.getContext("2d").getImageData(0, 0, c.width, c.height).data.some(v => v)), "model mob kosong");
	await shot("3-isi-paket");

	await page.locator(".top .button", { hasText: "Hapus" }).click();
	await page.locator("dialog .danger").click();
	await says("Paket dihapus");
	assert.ok(!fs.existsSync(path.join(packs, "studio-tesstudio.zip")));

	// Seperti menyeret file ke jendela: halaman menerima File, aplikasi mencari letak aslinya.
	await page.evaluate(() => { document.body.append(Object.assign(document.createElement("input"), { type: "file", id: "tes" })); });
	const devtools = await page.context().newCDPSession(page); // setInputFiles mengirim salinan, bukan file di disk
	const { root } = await devtools.send("DOM.getDocument");
	const { nodeId } = await devtools.send("DOM.querySelector", { nodeId: root.nodeId, selector: "#tes" });
	await devtools.send("DOM.setFileInputFiles", { nodeId, files: [pack] });
	await page.evaluate(() => act("add", null, added, [...document.getElementById("tes").files]));
	assert.ok(fs.existsSync(path.join(packs, "studio-tesstudio.zip")), "seret file gagal");
	await page.evaluate(() => document.getElementById("tes").remove());

	// Halaman Buat: merancang mob lalu memasangnya tanpa keluar dari aplikasi.
	await page.locator("[data-page=make]").click();
	const maker = page.frameLocator("#maker");
	await maker.getByText("+ Tambah Mob").click();
	await maker.getByPlaceholder("Goblin Gua").fill("Penjaga Uji");
	await maker.locator(".stage canvas").waitFor();
	await page.waitForTimeout(2000);
	await maker.locator("#install-java").click();
	await says('Paket "mineadd" terpasang');
	assert.ok(fs.existsSync(path.join(packs, "studio-mineadd.zip")), "mob buatan tidak terpasang");
	await shot("3b-buat");

	// Katalog, dengan Modrinth yang sesungguhnya.
	const mods = () => fs.readdirSync(path.join(game, "mods")).join(" ");
	await page.locator("[data-page=browse]").click();
	await page.locator("#search").fill("sodium");
	await page.locator(".hit h3", { hasText: /^Sodium oleh/ }).waitFor();
	await page.waitForTimeout(1500);
	await shot("4-jelajahi");
	// Versi lama dulu, supaya pembaruannya juga dicoba.
	await page.evaluate(async () => {
		// Minecraft yang baru terbit bisa baru punya satu versi Sodium, jadi yang lama diambil dari semua versi Minecraft.
		const all = (await modrinth('project/sodium/version?loaders=["fabric"]')).filter(v => v.version_type === "release");
		const latest = all.find(v => v.game_versions.includes(GAME));
		await installProject({ project: latest.project_id, title: "Sodium", kind: "mod", version: all.find(v => v.date_published < latest.date_published) });
	});
	assert.match(mods(), /sodium/);
	const before = mods();
	await page.locator("[data-page=mods]").click();
	await page.locator(".hit .button", { hasText: "Perbarui ke" }).click({ timeout: 30000 });
	await page.locator(".toast", { hasText: "Sodium diperbarui" }).waitFor({ timeout: 60000 });
	assert.notEqual(mods(), before);
	assert.equal(mods().match(/sodium/g).length, 1, "versi lama Sodium tertinggal");
	await page.evaluate(() => browseKind("shader"));
	await page.locator("#search").fill("complementary");
	await page.locator(".hit h3", { hasText: "Complementary" }).first().waitFor();
	await page.locator(".hit .button.install").first().click();
	await page.locator(".toast", { hasText: "terpasang, bersama" }).waitFor({ timeout: 90000 });
	assert.match(mods(), /iris/);
	assert.match(fs.readFileSync(path.join(game, "config", "iris.properties"), "utf8"), /shaderPack=Complementary.*\r?\nenableShaders=true/);
	await page.locator(".hit .open").first().click();
	await page.locator(".prose p").first().waitFor();
	await page.waitForTimeout(2000);
	await shot("5-halaman-mod");
	// Dipakai CI untuk membuka game bersama mod yang persis sama.
	fs.writeFileSync("terpasang.json", JSON.stringify(await page.evaluate(() => state.entries.filter(e => identified.has(e.sha512) && !e.required).map(e => ({ kind: e.kind, name: e.file, version: identified.get(e.sha512).version_number,
		needs: identified.get(e.sha512).dependencies, url: identified.get(e.sha512).files.find(f => f.hashes.sha512 === e.sha512).url }))), null, 1));
	console.log(fs.readFileSync("terpasang.json", "utf8"));
	await page.locator("[data-page=mods]").click();
	await page.waitForTimeout(6000);
	await shot("6-mod");

	// Shader buatan sendiri: Iris sudah ada dari langkah di atas, jadi langsung dinyalakan.
	await page.locator("[data-page=make]").click();
	await maker.locator("[data-tab=shaders]").click();
	await maker.getByText("+ Tambah Shader").click();
	await maker.getByPlaceholder("Senja Mineadd").fill("Senja Uji");
	await page.waitForTimeout(4000);
	await shot("6b-buat-shader");
	await maker.locator("#install-java").click();
	await says('Shader "Senja Uji" terpasang');
	assert.ok(fs.existsSync(path.join(game, "shaderpacks", "senja_uji.zip")), "shader buatan tidak terpasang");
	assert.match(fs.readFileSync(path.join(game, "config", "iris.properties"), "utf8"), /shaderPack=senja_uji\.zip\r?\nenableShaders=true/);

	await page.locator("[data-page=settings]").click();
	await page.locator(".button", { hasText: "Catatan game" }).click();
	await says("Belum ada catatan");
	await page.locator(".button", { hasText: "Cari pembaruan" }).click();
	await says("sudah versi terbaru");
	await page.locator("input[type=range]").fill("3");
	await says("RAM diatur ke 3 GB");
	assert.match(profile().javaArgs, /^-Xmx3G .*G1GC/);
	await page.locator(".button", { hasText: "Buat pintasan" }).click();
	await says("Pintasan Mineadd");
	assert.ok(fs.existsSync(path.join(os.homedir(), "Desktop", "Mineadd.lnk")));
	await page.waitForTimeout(6000);
	await shot("7-pengaturan");
	await page.locator("[data-page=home]").click();
	await page.waitForTimeout(3000);
	await shot("8-beranda");
	desktop("9-desktop");
	assert.deepEqual(problems, []);
	console.log("lulus: semua langkah di jendela asli");
} catch (error) {
	console.log("Gagal:", error);
	desktop("gagal-desktop");
	const log = path.join(process.env.LOCALAPPDATA, "Mineadd", "error.log");
	console.log(fs.existsSync(log) ? fs.readFileSync(log, "utf8") : "error.log tidak ada");
	console.log(await fetch("http://127.0.0.1:9222/json/list").then(r => r.text()).catch(String));
	console.log(execFileSync("powershell", ["-NoProfile", "-Command", "Get-Process Mineadd,msedgewebview2 -ErrorAction SilentlyContinue | Format-Table Id, ProcessName, MainWindowTitle | Out-String"]).toString());
	if (page) {
		await page.screenshot({ path: "layar/gagal.png" });
		console.log(await page.locator("body").innerText());
	}
	throw error;
} finally {
	app.kill();
	// Gambar kecil di log, supaya hasilnya bisa dilihat tanpa mengunduh artifact.
	for (const file of fs.readdirSync("layar")) {
		console.log(`GAMBAR ${file} ` + execFileSync("powershell", ["-NoProfile", "-Command", `Add-Type -AssemblyName System.Drawing
			$in = [Drawing.Image]::FromFile("$pwd\\layar\\${file}"); $out = New-Object Drawing.Bitmap $in, 1000, ([int] (1000 * $in.Height / $in.Width))
			$memory = New-Object IO.MemoryStream; $out.Save($memory, [Drawing.Imaging.ImageFormat]::Jpeg); [Convert]::ToBase64String($memory.ToArray())`]).toString().trim());
	}
}
process.exit(0);
