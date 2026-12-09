# Mineadd Generator (web)

Web app statis untuk membuat konten add-on Bedrock mineadd tanpa menulis JSON manual.
Tidak ada server dan tidak ada build: cuma HTML + JS (ES modules). Data proyek disimpan di
IndexedDB browser, jadi muat ribuan entri plus gambar.

## Cara buka

- **Online**: GitHub Pages (workflow `.github/workflows/web.yml`). Sekali saja, buka
  repo Settings → Pages → Source: **GitHub Actions**. Setelah merge ke `main`, alamatnya
  `https://<user>.github.io/mineadd/`.
- **Lokal**: dari folder ini jalankan `python3 -m http.server 8000`, lalu buka
  `http://localhost:8000`. Membuka `index.html` langsung (file://) **tidak jalan** karena
  browser memblokir ES modules dari file lokal.

## Yang bisa dibuat sekarang

| Generator | Hasil |
|---|---|
| NPC companion | `behavior_pack/entities/companion_<id>.json`, `resource_pack/entity/companion_<id>.entity.json`, data skill `scripts/data/companions/<id>.js`, plus model `.geo.json` dan tekstur `.png` kalau di-upload |
| Item | `behavior_pack/items/<id>.json` (biasa, bahan, tongkat, makanan) + ikon `.png` |
| Resep | vanilla 3x3 berpola, tanpa pola, tungku/smoker/campfire → `behavior_pack/recipes/`; custom 5x5 / 7x7 / masak 3x3 → `scripts/data/recipes/<id>.js` |

Tab **Ekspor** menghasilkan satu `.zip`:

- `bedrock/...` → salin ke folder `bedrock/` di repo.
- `TEMPEL_MANUAL.md` → baris yang harus ditempel ke file bersama (`.lang`, `item_texture.json`,
  `IDS` di `config.js`). Generator sengaja tidak menimpa file bersama.
- `mineadd-generator-project.json` → cadangan proyek, bisa dibuka lagi lewat **Buka proyek**.

## Model 3D

Generator ini **bukan** modeler. Buat model di [Blockbench](https://web.blockbench.net)
(Bedrock Entity), export `.geo.json` + tekstur `.png`, lalu upload di form NPC.
Centang "nama bone humanoid" hanya kalau bone-nya memang `head`, `body`, `rightArm`,
`leftArm`, `rightLeg`, `leftLeg`; kalau tidak, animasi jalan bawaan tidak bisa dipakai.

## Batasan yang perlu diketahui

- File hasil belum pernah dites di dalam Minecraft oleh generator ini; tes di game tetap perlu.
- Ekspor juga menulis `scripts/data/companions/index.js` dan `scripts/data/recipes/index.js`.
  Dua file ini **ditimpa** tiap ekspor, jadi proyek generator adalah sumber kebenaran: NPC/resep
  yang tidak ada di proyek akan hilang dari add-on setelah ekspor berikutnya.
- Di game, resep 5x5/7x7 tidak memakai posisi: form UI cuma mengecek jumlah bahan di inventory.
- Ultimate showcase belum ada generatornya: tiap ultimate masih kode tangan di `showcase.js`.
- Penyimpanan hanya di browser yang dipakai. Ganti browser/perangkat atau hapus data situs =
  proyek hilang, kecuali sudah disimpan pakai **Simpan proyek**.

## Tes

```
node --test web/test/generators.test.mjs bedrock/test/recipe_logic.test.mjs
```

Tes membandingkan hasil generator NPC default dengan `companion_aria.json` buatan tangan
(fixture di `test/fixtures/`), plus cek resep, item, zip, dan skala 3000+3000 entri.

## Struktur

- `js/gen/*.js` — generator murni (input objek → daftar file). Tidak menyentuh DOM, jadi bisa dites di Node.
- `js/schema.js` — definisi form tiap jenis konten. Tambah field di sini dulu.
- `js/project.js` — gabung semua generator, cek ID ganda, susun isi zip.
- `js/app.js` — UI. `js/store.js` — IndexedDB. `js/zip.js` — pembuat zip tanpa library.
