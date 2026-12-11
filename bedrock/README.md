# Prolog Dungeon: prototipe Bedrock (tahap 1)

Isi tahap ini:

- **Aria**, NPC companion: mengikuti kamu, menyerang monster, pakai skill kecil "Tombak Percikan" tiap 5 detik.
- **Ultimate showcase** "Hujan Bintang Arkana": kamera pindah ke Aria, lingkaran sihir raksasa, 7 bintang jatuh, screen shake, ledakan akhir. Dipicu otomatis saat HP minibos <= 50%.
- **Dungeon kecil** yang dibangun otomatis: aula, arena minibos, ruang harta dengan pintu besi.
- **Spawner** tiap 2 menit, maksimal 18 monster hidup.
- **Gravewarden** (minibos): HP 300, hantaman tanah tiap 8 detik. Kalau mati, pintu ruang harta terbuka.
- **Tongkat Pemula**: sihir dasar pemain (klik kanan = bola arkana; jongkok + klik kanan = menu prolog).

Butuh **Minecraft Bedrock 1.21.90 atau lebih baru**.

## Instalasi

### Cara cepat (file .mcaddon)

1. Ambil `mineadd-prolog.mcaddon` (dari lampiran, atau build sendiri: `python3 tools/build_mcaddon.py` dari root repo, hasilnya di `dist/`).
2. Buka file itu di HP/PC. Minecraft akan otomatis import dua pack: **Mineadd: Prolog Dungeon (BP)** dan **(RP)**.

### Buat world tes

1. Create New World.
2. Game mode **Creative**, World type **Flat** (disarankan supaya dungeon tidak menabrak bukit).
3. Cheats: **ON**.
4. Behavior Packs: aktifkan **Mineadd: Prolog Dungeon (BP)** (resource pack ikut aktif otomatis).
5. Kalau ada opsi Experiments, **tidak perlu** dinyalakan. Pack ini cuma pakai API stabil.

## Cara tes

1. Masuk world. Ambil tongkat: `/give @s mineadd:wand_beginner`
2. Hadap ke arah **timur (+X)**, berdiri di tanah datar.
3. **Jongkok + klik kanan** tongkat, pilih **Mulai prolog di sini**. (Alternatif lewat chat: `/scriptevent mineadd:start`)
4. Dungeon dibangun, kamu dan Aria muncul di pintu masuk. Gelombang monster pertama keluar 5 detik kemudian.
5. Coba **klik kanan** tongkat untuk menembak bola arkana.
6. Ganti ke **Survival** (`/gamemode s`) supaya monster benar-benar menyerang.
7. Jalan ke ruangan kedua (arena). Gravewarden muncul.
8. Pukul sampai HP-nya setengah. Aria akan memakai ultimate (sekitar 8 detik, kamera dikunci, kamu kebal selama itu).
9. Kalahkan Gravewarden. Pintu besi ruang harta terbuka.

### Perintah tes cepat

| Perintah | Fungsi |
|---|---|
| `/scriptevent mineadd:start` | Mulai prolog di posisi kamu |
| `/scriptevent mineadd:wave` | Spawn gelombang sekarang |
| `/scriptevent mineadd:ultimate` | Paksa ultimate Aria (butuh Aria dan Gravewarden hidup) |
| `/scriptevent mineadd:craft` | Buka menu crafting resep custom |
| `/scriptevent mineadd:reset` | Hapus semua mob prolog dan reset state (bangunan tidak dihapus) |

Semua angka (damage, batas monster, interval spawn) ada di `behavior_pack/scripts/config.js`.

## Yang perlu kamu laporkan setelah tes

Aku tidak bisa menjalankan Minecraft, jadi bagian ini belum pernah dites di game. Tolong cek:

- [ ] Pack ter-import tanpa error (lihat Settings > Creator > Content Log, nyalakan "Content Log GUI").
- [ ] Aria muncul, punya nama, dan mengikuti kamu.
- [ ] Tongkat menembak (ada partikel ungu + suara).
- [ ] HUD di atas hotbar menunjukkan hitung mundur gelombang dan jumlah monster.
- [ ] Monster tidak pernah lebih dari 18.
- [ ] Ultimate: kamera pindah, lingkaran sihir terlihat, ada guncangan layar, kamera kembali normal.
- [ ] Pintu besi terbuka setelah Gravewarden mati.
- [ ] Performa di HP kamu (ada lag atau tidak saat ultimate).

Kalau ada error, kirim screenshot Content Log-nya.

## Konten dari Mineadd Generator (web/)

- Ekstrak zip dari tab Ekspor, salin isi folder `bedrock/` ke folder ini, lalu tempel isi `TEMPEL_MANUAL.md`.
- **NPC**: skill kecilnya dijalankan `companions_generic.js` (Aria tetap lewat `companion.js`).
  Jinakkan NPC dengan item yang diatur di generator (default diamond).
- **Resep 5x5 / 7x7 / masak 3x3**: buka lewat menu tongkat (jongkok + klik kanan) lalu **Crafting**,
  atau `/scriptevent mineadd:craft`. Form UI cuma mengecek **jumlah** bahan di inventory, posisi di pola tidak dipakai.
- Resep yang datanya rusak dilewati dan muncul peringatan di Content Log.

## Batasan yang sudah diketahui

- **Aset masih placeholder**: Aria dan Gravewarden pakai model humanoid vanilla dengan tekstur warna polos. Sound adalah sound vanilla yang ditumpuk. Lihat bagian "Aset" di `docs/desain-prolog.md`.
- Dungeon dibangun sekitar 58 blok ke arah +X. Kalau area itu belum ter-load, pembangunan gagal dan muncul pesan merah. Mundur sedikit atau naikkan simulation distance.
- Reset tidak menghapus bangunan dungeon. Pindah tempat atau hapus manual.
- Lingkaran sihir pakai material tanpa glow. Kalau terlalu gelap di dungeon, bisa diganti nanti.

## Struktur

```
behavior_pack/
  entities/   Aria, Gravewarden, entity efek lingkaran sihir
  items/      Tongkat Pemula
  scripts/    config.js (angka), prologue.js (alur), dungeon.js (layout + spawner),
              showcase.js (ultimate), companion.js, boss.js, wand.js, menu.js
resource_pack/
  entity/, models/, animations/, render_controllers/   tampilan entity
  particles/  arcane_burst, arcane_pillar, arcane_spark
  textures/   placeholder (dibuat oleh tools/gen_placeholder_textures.py)
```

## Untuk pengembang

`npm install` lalu `npm run check` di folder `bedrock/` untuk cek tipe script terhadap `@minecraft/server` 2.0.0. `node_modules` tidak ikut ke game.
