# Pengetahuan Bedrock untuk generator Mineadd Studio

Catatan hasil belajar 2026-12-11. Isinya aturan yang **sudah diterapkan** di generator, beserta sumbernya.
Kalau ada yang belum dites di game, ditandai **(belum dites di game)**.

Sumber yang dipakai:
- Contoh resmi Mojang: [bedrock-samples](https://github.com/Mojang/bedrock-samples) (player, zombie, ravager, warden,
  blaze, small_fireball, cow + quadruped.animation.json, furnace_beef, sound_definitions).
- Skema JSON komunitas: [Blockception Minecraft-bedrock-json-schemas](https://github.com/Blockception/Minecraft-bedrock-json-schemas) (BSD-3).
  Skema ini mengikuti versi TERBARU. Jadi setiap temuan dicek ulang ke contoh Mojang sebelum dianggap bug.
- Dokumen partikel resmi: <https://mojang.github.io/bedrock-samples/Particles.html>.
- Add-on referensi di Drive Zero. Hanya **dipelajari**, tidak ada aset/kode yang disalin. Dragon Mounts 2 berlisensi ARR.
  - Dragon Mounts 2: model naga 93 bone, sayap 4 jari + selaput tebal 0, animasi, partikel semburan.
  - Mythological Craft: pola perilaku serangan.
- Daftar add-on naga CurseForge: [blog CurseForge](https://blog.curseforge.com/best-minecraft-bedrock-dragon-mods/).

## 1. Validasi otomatis

- Semua file hasil ekspor divalidasi dengan skema Blockception. Alatnya ada di sesi, belum dimasukkan ke repo.
- Temuan yang ternyata BUG ASLI dan sudah dibetulkan:
  - `sound_definitions.json`: `pitch` harus angka tunggal. Variasi acak `[min, max]` hanya sah di `sounds.json`
    (event entity). Contoh Mojang tidak pernah memakai rentang di sound_definitions.
  - Resep tungku: `output` harus string id dan perlu `unlock`, sesuai `furnace_beef.json`.
- Temuan yang ternyata BUKAN bug (skema terlalu baru atau terlalu ketat):
  - Gradien warna partikel dengan nilai array RGBA dipakai vanilla `dragon_breath_trail.json`.
  - `minecraft:pushable` di format 1.21.90.
    - Vanilla terbaru (1.26.x) memakai `pushable_by_entity` / `pushable_by_block`.
    - Kalau format_version dinaikkan, komponen ini harus diganti.
  - Bentuk lama `attack_interval_min`, `time: [a, b]`, dan `damage: n` sah untuk format 1.21.90.
    - Vanilla 1.26.x memakai objek `{min, max}`.

## 2. Model

- **Z-fighting**: dua sisi kubus yang sebidang dan searah akan berkedip di game.
  - Pelat zirah memakai `inflate` bergiliran 0,10..0,26 per bone.
  - Duri dibatasi panjangnya supaya tidak tumpang, telapak dan alis digeser.
  - Hasilnya 94 sisi berkedip menjadi 0 di semua template. Tes regresi ada di `web/test/generators.test.mjs`, dan
    `web/tools/cek-sebidang.mjs` bisa dipakai untuk cek manual.
- **Bidang tipis (selaput)**: tebal 0 + UV per sisi (up/down). DM2 memakai teknik yang sama untuk sayap.
  - Sisi atas dan bawah di tekstur WAJIB diberi celah 1 px. Tanpa celah, tepi sisi atas "membaca" kolom sisi bawah
    dan muncul garis tipis memanjang di ujung sayap.
- **Locator**: koordinat model absolut di dalam bone.
  - Depan model = -Z, seperti kepala babi/naga vanilla.
  - bridge-model-viewer menaruh locator relatif pivot. Pratinjau mengoreksinya di salinan khusus pratinjau saja.
- Ide dari DM2 yang belum dipakai: inflate menurun per ruas (1,9 → -0,1) supaya leher/ekor meruncing halus tanpa
  menambah kubus.

## 3. Animasi

- **Jalan digerakkan jarak**, seperti `animation.quadruped.walk` vanilla:
  - `anim_time_update: "q.modified_distance_moved"` dengan 38,17°/satuan untuk kaki 12 px.
  - Generator menskalakan nilainya terhadap panjang kaki, jadi kaki tidak meluncur dan kaki panjang melangkah lebih jarang.
- **Transisi**: `blend_transition` 0,15 di state serangan. DM2 memakai 0,75 untuk gerak besar (terbang ↔ darat).
- **Query vanilla untuk serangan**:
  - `q.is_delayed_attacking` (ravager, warden) untuk `behavior.delayed_attack`.
  - `q.is_roaring` (ravager) untuk `behavior.knockback_roar`.
  - `v.attack_time` untuk serangan melee biasa.

## 4. Perilaku serangan

Pola ini dipakai add-on mob populer: Mythological Craft memakai 62× `delayed_attack` dan event acak per serangan.

- `behavior.delayed_attack`: `attack_duration` = panjang animasi, `hit_delay_pct` = detik benturan / panjang.
  Damage jatuh tepat saat cakar/ekor mengenai, bukan di frame pertama.
- Hentak: `behavior.knockback_roar`, berupa damage area dan terpental. Sesama mob proyek dikecualikan lewat filter family.
- Semburan: `behavior.ranged_attack` + `minecraft:shooter` yang menembakkan proyektil tak terlihat dengan jejak partikel.
  - api membakar (`catch_fire`)
  - es memberi slowness
  - racun memberi poison
  - gelap memberi wither
  - air dan petir mendorong mundur
- Pemilihan serangan:
  - `minecraft:timer` 3-6 dtk memanggil event acak.
  - Event menukar component group dan menulis `entity property` `<ns>:atk` dengan `client_sync`.
  - Klien membaca `q.property('<ns>:atk')`, jadi animasi selalu cocok dengan serangan server.
  - Semburan dan hentak hanya dipilih saat ada target (filter `has_target`).
- **(belum dites di game)** Butuh dicek di game:
  - kecepatan dan jarak proyektil;
  - apakah knockback_roar terlalu sering;
  - apakah animasi semburan terus berulang selama ada target walau target di luar jangkauan.

## 5. Partikel

- Semburan tanpa `emitter_local_space`, sama seperti DM2.
  - Titik semburan ikut locator mulut, tapi butiran bebas di dunia, jadi api "tertinggal" saat kepala menyapu.
  - Arah `-Z` = depan kepala, sama dengan DM2.
- Ukuran billboard Bedrock = setengah lebar. Ukuran semburan diperkecil 40% supaya sebanding kepala.
- Pratinjau memutar file `.particle.json` yang SAMA dengan yang masuk ke game. Wintersky ada di bundel penampil model;
  three hanya satu salinan, lihat `web/vendor/LICENSES.md`.

## 6. Ide dari daftar add-on naga CurseForge (belum dibuat)

- Tiap naga punya gaya bertarung sendiri (Age of Dragons). Generator sudah memilih serangan dari bagian tubuh, jadi
  tinggal bobot per sifat.
- Sarang/lair berisi loot. Bahan dari tubuh monster dibuat jadi gear (Mythological Craft, Frost & Flames).
  Drop anatomi sudah ada; resep gear dari drop belum.
- Tahap tumbuh bayi → dewasa dan sisik yang bisa digunting (Alylica's Dragons).
