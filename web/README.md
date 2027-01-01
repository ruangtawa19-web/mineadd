# Mineadd Studio (web)

Web app statis untuk membuat konten add-on Bedrock mineadd tanpa menulis JSON manual.
Tidak ada server dan tidak ada build: cuma HTML + JS (ES modules). Aturan gaya: semua model,
partikel, dan suara bergaya kotak-kotak / piksel / 8-bit ala Minecraft.

## Cara buka

- **claude.ai (tersambung Claude)**: artifact "Mineadd Studio"
  (slug `781464c6-851a-4d2b-b4fc-03315bacaee3`). Data disimpan di db artifact, jadi Claude bisa
  membaca/menulis proyek (db_list/db_get/db_write) dan tombol **Minta Claude** muncul di form.
- **Online**: GitHub Pages (workflow `.github/workflows/web.yml`). Sekali saja, buka
  repo Settings → Pages → Source: **GitHub Actions**. Alamatnya `https://<user>.github.io/mineadd/`.
  Di sini data disimpan di IndexedDB browser.
- **Lokal**: dari folder ini jalankan `python3 -m http.server 8000`, lalu buka
  `http://localhost:8000`. Membuka `index.html` langsung (file://) **tidak jalan**.

## Tab

| Tab | Hasil |
|---|---|
| Model | Model kotak-kotak dari template (humanoid, hewan, naga berleher banyak, slime, laba-laba, terbang, golem, tentakel) + bagian bebas. Tekstur piksel & animasi idle/walk/attack dibuat otomatis. Pratinjau 3D. |
| VFX | Partikel Bedrock (`resource_pack/particles/<ns>/<id>.particle.json` + tekstur). Butiran piksel atau serpihan tekstur blok vanilla/buatan sendiri, plus partikel vanilla tambahan. Indeks `scripts/data/vfx/index.js`. Pratinjau Wintersky. |
| SFX | Suara sintetis 8-bit → `resource_pack/sounds/<ns>/<id>.wav` (mono 16-bit) + `sound_definitions.json` (DITIMPA tiap ekspor). Bisa diputar di web. |
| NPC / Mob | Entity BP+RP, loot, spawn rule, data script. Model bawaan **Otomatis** (template + warna spawn egg), bisa disalin ke tab Model untuk diedit. |
| Sihir | 1400 sihir dari rumus (elemen × bentuk × kelas + gabungan) → `addons/sihir/behavior_pack/scripts/data/spells/`. Tombol ▶ memutar pratinjau efek + suara. Ekspor juga menulis partikel & suara sihir per elemen (`fx.js` berisi `FX` dan `SOUND`). |
| Item / Resep | Item BP + ikon; resep vanilla atau data grid 5x5/7x7/masak. |
| Skill | 12 bentuk serangan untuk mob dan tongkat di mod Java (`js/gen/skill.js`). Dipilih di tab Mob dan Item. |
| Dunia | Ore, blok, struktur (7 bangunan × 9 bahan, atau `.nbt` sendiri), dan bioma untuk mod Java (`js/gen/world.js`, `voxel.js`, `blocks.js`). Pratinjau isometrik (`js/iso.js`, `js/world_ui.js`). |
| Ekspor | **`.mcaddon`** (BP+RP, langsung dibuka di Minecraft) atau `.mcpack` per pack (`js/pack.js`): manifest dibuat otomatis (UUID tetap per namespace, versi naik tiap unduh), `.lang` dan `item_texture.json` ikut. Data script (skill NPC, resep grid, sihir mob, data sihir) tidak ikut karena butuh add-on Mineadd utama. Di claude.ai ekstensi `.mcaddon` ditolak, jadi web menyimpan `<nama>.mcaddon.zip` dan menampilkan cara ganti nama; atau Claude membuatnya dengan `node web/tools/pack.mjs <proyek.json|docs.json> <keluar.mcaddon>`. Untuk repo: `.zip` berisi `bedrock/...`, `addons/sihir/...`, `TEMPEL_MANUAL.md`, salinan proyek. |

## Ekspor langsung ke repo (CLI)

```
node web/tools/export.mjs <proyek.json | docs.json> [root-repo] [--dry-run]
```

- `proyek.json` = file dari tombol **Simpan proyek**.
- `docs.json` = dump db artifact: objek `{ "<path dokumen>": <isi> }`. Tata letak dokumen:
  `proj/meta` (namespace, versi), `proj/spells` (konfigurasi sihir tanpa overrides),
  `proj/spell_overrides` (`{ overrides }`), dan satu dokumen per entri:
  `models|vfx|sfx|npcs|mobs|items|recipes|shaders|skills|worldgen/<_uid>` (urutan dari `_order`).
- `TEMPEL_MANUAL.md` dan salinan proyek masuk ke `exports/`.
- File milik `tools/gen_ui.py` di `addons/sihir` (item_texture.json, ui/, textures/ui/mineadd_roda_*,
  particles/ts_dot.json) tidak pernah ditimpa.

## Batasan yang perlu diketahui

- Hasil Bedrock belum dites di dalam Minecraft. Hasil Java dites di game asli (`java/README.md`).
- Tab Skill dan Dunia hanya ada di mod Java, tidak ikut ke `.mcaddon`.
- File indeks (`data/*/index.js`, `sound_definitions.json`, `spells/*.js`, `fx.js`) **ditimpa** tiap
  ekspor: proyek generator adalah sumber kebenaran.
- Pratinjau partikel memakai Wintersky (format yang sama dengan game) tapi tanpa cahaya/kabut game.
  Tekstur blok & partikel vanilla tidak disertakan (milik Mojang): di pratinjau tampil sebagai warna mirip.
- Suara vanilla tidak bisa diputar di web; SFX di sini murni sintetis.
- Di game, resep 5x5/7x7 hanya mengecek jumlah bahan, bukan posisi.

## Tes

```
node --test web/test/generators.test.mjs web/test/dunia.test.mjs bedrock/test/recipe_logic.test.mjs
```

## Struktur

- `js/gen/*.js` — generator murni (input → daftar file), bisa dites di Node: `model`, `vfx`, `sfx`,
  `spell`, `spellfx` (partikel/suara/rencana pratinjau sihir), `npc`, `mob`, `item`, `recipe`, `png`.
- `js/schema.js` — definisi form. `js/project.js` — gabung generator, susun ekspor.
- `js/app.js` — UI. `js/spells_ui.js` — tab Sihir. `js/store.js` — db artifact / IndexedDB.
- `js/preview3d.js`, `js/vfx_preview.js`, `js/audio.js` — pratinjau model, partikel, suara.
- `vendor/` — bundel pihak ketiga (MIT, lisensi di `vendor/LICENSES.md`): bridge-model-viewer,
  three, molang, wintersky, molangjs, tinycolor2.
- `tools/export.mjs` — CLI ekspor ke repo. `tools/java.mjs` — CLI paket mod Java.
- `tools/pack.mjs` — CLI buat `.mcaddon` dari proyek / dump db.
