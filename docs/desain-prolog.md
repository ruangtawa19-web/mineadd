# Dokumen Desain: Prolog Dungeon (Bedrock)

Status: draf v0.1. Tahap 1 (prototipe) sudah ada di `bedrock/`. Semua angka di sini masih kasar dan bakal berubah setelah dites di game.

## 1. Batasan yang dipegang dari awal

Bedrock punya batas nyata. Desain ini sengaja menyesuaikan diri, bukan melawan:

| Ide awal | Yang dipakai | Alasan |
|---|---|---|
| 10 NPC semua pakai skill masif bersamaan | Ultimate **bergiliran** ("showcase"), 3-4 NPC aktif bertarung, sisanya support | Ratusan partikel + entity sekaligus bikin HP kentang lag, dan secara visual malah kacau |
| Monster spawn terus tiap 2 menit | Tetap tiap 2 menit, tapi **maksimal 18 hidup** (bisa diatur di `config.js`) | Tanpa batas, dungeon jadi penuh mob dan lag |
| Crafting grid drag-and-drop 5x5 / 7x7 | Custom block + **form UI Script API** | Grid drag-drop cuma bisa lewat trik JSON UI yang gampang rusak tiap update game |
| Video penutup | Cutscene kamera + fade + fog + judul | Bedrock tidak bisa memutar video |
| Monster misterius terlihat | Tidak pernah terlihat: gelap total + raungan 3D + mati instan | Lebih murah dan justru lebih seram |

## 2. Alur prolog

| # | Adegan | Isi | Teknis utama |
|---|---|---|---|
| 0 | Desa | Kepala guild mengajak pemain ikut ekspedisi. 10 NPC diperkenalkan satu per satu (nama + kalimat khas). | Dialog NPC (`minecraft:npc` atau form UI), kamera `/camera` per NPC |
| 1 | Masuk dungeon | Fade hitam, pindah ke pintu dungeon. Pemain diberi Tongkat Pemula. | `camera.fade`, teleport |
| 2 | Eksplorasi | Monster spawn tiap 2 menit (maks 18). Pemain mencoba sihir dasar. NPC pakai skill kecil. | `dungeon.js` spawner, HUD action bar |
| 3 | Minibos | Gravewarden. Saat HP <= 50%, NPC tampil bergiliran dengan ultimate masing-masing. | `showcase.js` |
| 4 | Ruang harta | Pintu besi terbuka. Istirahat. NPC mengajarkan Mega/Master Crafting Matrix, Cooking Station, Arcane Alloy Smelter. | Custom block + form UI |
| 5 | Lanjut | Bertarung lagi. Satu NPC menginjak trap, semua terteleport. | Trigger area, partikel portal, fade putih |
| 6 | Dungeon kedua | Ruangan sangat besar, monster jauh lebih kuat. Pemain dan NPC lari. | Struktur besar (.mcstructure), mob elite, NPC mode "kabur" |
| 7 | Mencari tempat sembunyi | Tulang besar, bekas cakaran, tidak ada monster sama sekali. Suasana sunyi. | Dekorasi blok/entity statis, ambient sound, fog gelap |
| 8 | Ruang gelap | Lampu mati total, efek darkness, raungan memutar di sekitar pemain, semua mati instan. | Efek `darkness`, `playSound` di beberapa titik mengelilingi pemain, `kill` + fade |
| 9 | Penutup | Layar hitam. Kamera terbang pelan di atas desa pertama lalu kerajaan pertama, fog tebal di kejauhan, judul muncul. | `camera` dengan ease panjang, fog definition, title |

Catatan adegan 8: kematian dibuat sebagai cutscene (bukan mati beneran) supaya inventory tidak tercecer dan pemain bisa langsung lanjut ke adegan 9.

## 3. Sepuluh NPC companion

Skala 1-10. **Kekuatan** = damage fisik, **Sihir** = kekuatan sihir dan mana, **Kepintaran** = seberapa pintar AI-nya (pilih target, mundur saat sekarat, menolong teman), **Ketahanan** = HP dan pertahanan.

| NPC | Peran | Kekuatan | Sihir | Kepintaran | Ketahanan |
|---|---|---|---|---|---|
| Aria | Penyihir bintang (damage area) | 3 | 10 | 8 | 4 |
| Garran | Perisai / tank | 7 | 2 | 6 | 10 |
| Selin | Penyembuh | 2 | 8 | 9 | 5 |
| Kael | Ahli pedang | 9 | 3 | 7 | 7 |
| Mira | Pemanah | 6 | 4 | 8 | 5 |
| Toren | Penyihir api | 4 | 9 | 5 | 5 |
| Nesha | Penyihir es (kontrol) | 3 | 8 | 9 | 5 |
| Rhodan | Berserker | 10 | 1 | 3 | 8 |
| Lio | Pembunuh bayangan | 8 | 5 | 8 | 4 |
| Eldwyn | Pemanggil tua | 2 | 9 | 10 | 4 |

### Skill per NPC

| NPC | Skill dasar | Sihir | Ultimate (showcase) |
|---|---|---|---|
| **Aria** | Tombak Percikan: sinar arkana ke 1 musuh | Rantai Bintang: memantul ke 3 musuh | **Hujan Bintang Arkana**: lingkaran sihir raksasa di bawah musuh, 7 bintang jatuh, ledakan akhir. *(sudah ada di prototipe)* |
| **Garran** | Hantaman Perisai: knockback | Provokasi: semua musuh mengincar dia | **Benteng Gunung**: kubah pelindung, pemain dan NPC kebal 5 detik, gelombang kejut saat kubah pecah |
| **Selin** | Sentuhan Pulih: heal 1 teman | Berkah: regenerasi area | **Mekar Cahaya Suci**: pilar cahaya dari langit, heal penuh semua sekutu, damage besar ke undead |
| **Kael** | Tebasan Ganda | Langkah Angin: dash menembus musuh | **Seribu Tebasan**: teleport kilat antar musuh, jejak tebasan, waktu melambat, semua terbelah sekaligus |
| **Mira** | Panah Tembus | Panah Jerat: musuh tertahan | **Hujan Panah Badai**: ratusan panah dari langit disertai petir |
| **Toren** | Bola Api | Dinding Api | **Matahari Kedua**: bola api membesar di atas kepala, lalu jatuh menghantam arena |
| **Nesha** | Pecahan Es: slow | Penjara Es: bekukan 1 musuh | **Musim Dingin Abadi**: arena membeku, duri es bermunculan dari tanah, musuh membeku lalu pecah |
| **Rhodan** | Ayunan Kapak | Raungan Perang: buff kekuatan tim | **Amukan Raksasa**: tubuh membesar 2x, hantaman tanah 3 kali, gempa |
| **Lio** | Tusukan Belakang | Langkah Bayangan: menghilang | **Tarian Bayangan**: 5 klon bayangan muncul dan menyerang bersamaan |
| **Eldwyn** | Peluru Roh | Rune Penjara | **Gerbang Penjaga**: gerbang batu terbuka, golem roh raksasa keluar dan bertarung 20 detik |

### Kepintaran AI (yang realistis di Bedrock)

AI dasar (jalan, ikut pemain, serang) dari komponen behavior vanilla. "Kepintaran" ditambah lewat script:

- Kepintaran tinggi: pilih target dengan HP terendah, mundur saat HP < 30%, pakai sihir saat ada 3+ musuh berkumpul.
- Kepintaran rendah (Rhodan): selalu serang yang terdekat, tidak pernah mundur.
- Selin dan Eldwyn menjaga jarak dari musuh.

Pathfinding canggih (misalnya mengepung) **tidak** realistis di Bedrock. Cukup sampai level ini.

### Rangkaian showcase saat minibos

Saat HP minibos <= 50%, urutan 10 ultimate @ ~6-8 detik = sekitar 70 detik. Itu terlalu lama untuk satu momen. Rekomendasi: **tampilkan 4 ultimate** di prolog (Garran, Kael, Toren, Aria sebagai penutup), sisanya disimpan untuk momen lain atau ditampilkan di chapter berikutnya. Ini bisa diubah nanti.

Di mod Java: semua NPC ikut bertarung, dan selain empat ultimate itu ada **satu tamu** yang membuka deretan. Tamunya bergiliran setiap kali prolog diulang.

## 4. Monster

| Monster | Tempat | Catatan |
|---|---|---|
| Zombie, skeleton, spider, husk (vanilla) | Dungeon 1 | Placeholder prototipe. Nanti diganti monster custom |
| Gravewarden (minibos) | Arena dungeon 1 | HP 300, hantaman tanah tiap 8 detik |
| Monster elite | Dungeon 2 | HP dan damage 4-5x, tidak bisa dilawan realistis |
| "Penghuni" | Ruang gelap | Tidak pernah ditampilkan. Hanya suara + efek |

## 5. Sistem kerja (stasiun)

Gambar referensi user: Mega Crafting Matrix 5x5, Master Crafting Matrix 7x7, Arcane Alloy Smelter, Cooking Station 3x3.

### Cara kerja di Bedrock

Setiap stasiun adalah **custom block**. Saat diklik, script membuka form UI:

1. Menu utama: pilih resep yang sudah ditemukan, atau "Eksperimen".
2. Eksperimen: pemain memilih bahan dari inventory per slot (dropdown), plus slot tambahan (Spell, Rune, Catalyst, Tool, Modifier, Energy).
3. Script menghitung nilai seperti di gambar, lalu menampilkan hasil.

Kelemahannya jujur saja: ini **bukan** grid drag-and-drop yang terlihat seperti gambar. Pemain memilih dari daftar. Untuk 7x7 (49 slot) memilih satu-satu terlalu melelahkan, jadi desainnya:

- Grid 5x5 / 7x7 diisi lewat **pola** (resep yang sudah ditemukan otomatis menyusun bahannya) dan eksperimen memakai "bahan utama + bahan pendukung", bukan 49 slot manual.
- Kalau nanti ingin grid visual, opsi JSON UI bisa dicoba sebagai tahap terpisah, dengan risiko rusak di update game.

### Nilai yang dihitung (dari gambar referensi)

| Stasiun | Nilai | Pengaruh |
|---|---|---|
| Crafting Matrix | Stability, Compatibility, Material Synergy, Magical Synergy, Structural Balance, Energy | Stability rendah = peluang gagal / hasil cacat |
| Master Matrix | Center Influence, Pattern Balance, Overall Stability, Reaction | Simetri pola menaikkan Pattern Balance |
| Arcane Alloy Smelter | Temperature, Pressure, Stability, Energy, Pollution; input Fuel, Cooling, Exhaust, Pressure Valve; output + Slag | Campuran bijih menentukan ingot baru. Pollution tinggi = slag lebih banyak |
| Cooking Station | Food Tags (Protein, Spice, Water, Carb, Medicinal), Heat "Perfect Zone", alat (pisau, talenan, panci, kukusan, lumpang) | Alat menentukan jenis masakan, heat menentukan kualitas |

Setiap bahan punya **tag** (misalnya Iron: `metal`, `conductive`; Fire Crystal: `fire`, `unstable`). Hasil dihitung dari kombinasi tag, jadi resep baru bisa ditemukan lewat eksperimen. Experiment Log menyimpan percobaan per pemain di dynamic property.

Kegagalan punya konsekuensi (sesuai gambar): "Unstable" menghasilkan barang cacat, "Catastrophic Failure" merusak stasiun sementara.

## 6. Anggaran performa

| Hal | Batas |
|---|---|
| Monster hidup di dungeon | 18 |
| Partikel per burst | 60-80, umur < 1,5 detik |
| Entity efek (lingkaran sihir dll) | maks 3 sekaligus, hapus otomatis |
| NPC yang aktif bertarung | 3-4, sisanya mode support |

## 7. Aset yang harus kamu siapkan

Kode dan JSON bisa aku tulis. Yang di bawah ini perlu dibuat atau dicari sendiri:

- **Model 3D** (Blockbench): 10 NPC, Gravewarden, monster custom, 4 stasiun kerja, prop dungeon (tulang besar, bekas cakaran).
- **Tekstur**: semua model di atas, ikon item, blok dungeon.
- **Sound**: dentuman, gema, bass untuk ultimate, raungan makhluk misterius, ambient dungeon. Bisa dari situs sound gratis (cek lisensinya).
- **Animasi**: serangan dan cast skill tiap NPC.

Prototipe sekarang memakai placeholder: tekstur warna polos, model humanoid vanilla, dan sound vanilla yang ditumpuk.

## 8. Tahapan

1. **Tahap 1 (sekarang)**: 1 NPC (Aria), 1 ultimate showcase, dungeon kecil + spawner, minibos, ruang harta.
2. Tahap 2: sistem showcase untuk 4 NPC, dialog di desa.
3. Tahap 3: Crafting Matrix 5x5 + Cooking Station (form UI).
4. Tahap 4: Arcane Alloy Smelter + 7x7 + Experiment Log.
5. Tahap 5: trap teleport, dungeon kedua, adegan ruang gelap.
6. Tahap 6: cutscene penutup, polish, ganti aset placeholder.
7. Versi Java: terpisah, di folder `java/`, setelah Bedrock stabil.
