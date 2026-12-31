# Membuat tokoh baru untuk mod Java

## Menyiapkan alat (sekali per mesin)
- `apt install openjdk-25-jdk-headless xvfb` (Gradle butuh JDK 25: `export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64`)
- Node 24 dari nodejs.org, lalu `git clone https://github.com/sigee-min/ashfox`, checkout `1ac1558`, `npm ci`, bangun CLI-nya, dan
  `export ASHFOX=<repo ashfox>/apps/cli/dist/ashfox.cjs`

## Minecraft 26.4.1

- Skrip di `models/` masih menulis bentuk 1.21.1. Sesudah menjalankannya, selalu jalankan `python3 port/data.py` (aman diulang) supaya hasilnya jadi bentuk 26.4.1.
- Game bergambar di mesin tanpa kartu grafis butuh `mesa-vulkan-drivers` dan `XDG_RUNTIME_DIR` yang menunjuk ke folder yang ada.
- World rilis lama: `bash models/alat/naik.sh` membuat world dengan rilis 1.21.1 lalu membukanya dengan kode sekarang. Data mod yang disimpan mob atau wadah baru diterjemahkan di `registry/OldWorlds.java`; tambahkan di sana kalau ada item tunggal baru di luar `Items`.

## Alur
1. Cari referensi dulu (aturan Zero): proporsi, siluet, dan senjata. Hanya ide, jangan menyalin model atau tekstur mod lain.
2. Tulis `java/models/<nama>.py` dengan mencontoh `garran.py` (zirah), `kael.py` (ringan), `toren.py` (penyihir api). Badan, kepala, dan gerakan dasar dari `manusia.py`.
   Animasi wajib: `idle`, `walk`, `cast`, `ultimate`.
3. `alat/model.sh <nama> /tmp/a.jpg "idle@0@30@10,walk@0.2@30@10,cast@0.4@30@10,ultimate@1@30@10" 4`, lalu lihat gambarnya.
4. Entity: turunan `CompanionEntity` (contoh `KaelEntity`), daftar di `ModEntities` dan `MineaddClient`, nama dan dialog di `lang/id_id.json` dan `en_us.json`.
5. Ultimate: kelas di `showcase/` memakai `Stage` (contoh `TorenSecondSun`). Tekstur efek dari `efek.py`, jenis efek di `ArcaneFxEntity.Kind`.
6. Potret untuk panel tim: `alat/potret.py <nama> <naik> <putar> <zoom>` (hasilnya `gui/sprites/portrait/<nama>.png`).
7. Tes di `DungeonTests`, `./gradlew build runGametest`, lalu `alat/autopilot.sh` dan LIHAT fotonya.

## Monster gua
Model: `<nama>.py` dengan pembantu `monster.py`; animasi wajib `idle`, `walk`, `attack`, `special`, `death`. Tingkah: turunan `CaveMob` di `entity/monster/`, tick kena harus sama
dengan animasinya. Angka dan pendaftaran: satu baris di `ModMonsters`, lalu nama di dua berkas lang, model telur spawn, drop di `MOBS` (`item.py`), dan daftar monster di `FloorTheme` atau `HydraZone`. Tes: `MonsterTests`. Foto: `alat/mob.sh`.

## Racikan skill senjata
Semua di `magic/craft/`. Elemen, efek, atau penguat baru: tambah di AKHIR enum (`Extra`, `Boost`), perilakunya di `CraftCast.apply` atau `Formula`, ikon di `racik.py`, teks di dua berkas lang.
Bentuk baru: satu baris di `Shape` (angka dan nama gerakan dari `client/anim/Moves`) dan satu metode di `CraftCast`. Nama yang sudah dirilis tersimpan di dunia pemain, jangan dihapus atau diganti.
Tes `CraftTests` memeriksa keseimbangan semua gabungan dan damage tiap bentuk. Foto: `alat/racik.sh`.

## Buku Jurus (skill per senjata, rank)
Semua di `magic/art/`. Satu jurus = bentuk (`Form`) x elemen, id-nya `bentuk/elemen`, tersimpan di dunia dan setelan pemain: boleh menambah, jangan mengganti atau menghapus.
Yang benar-benar berbeda adalah bentuknya; elemen mengganti warna, suara, efek, dan kelemahan. Menambah jurus sesungguhnya = menambah bentuk: satu baris ketukan di `Form.java`, lalu ikon dan teks di `FORMS` (`jurus.py`).
Damage bentuk dihitung dari biaya dan jenis areanya (`Area`), dibagi ke ketukannya, jadi ketukan lebih banyak tidak lebih kuat. Elemen yang boleh untuk tiap senjata: `Form.allows`. Sihir ada di Grimoire (`magic/fuse/`), bukan di sini.
Rank: `Rank` (angka) dan `Mastery` (aturan anti-farming). Tongkat: `Wands` (tingkat), gambar dan resepnya di `item.py` (`wand`, `wand_recipes`), nama legenda di `jurus.py`. Coba rank tanpa menunggu: `/jurus rank SSS twin_cut/holy`.
Tangkis (`magic/Parry.java`) bukan jurus dan tidak naik rank, tapi mengadu rank senjata dengan rank musuh (`magic/Grade.java`; rank senjata di tag `mineadd:rank/...`, dibuat `item.py`): jendela 8 tick, angkanya `PARRY_*` di `Balance`. Klik kanannya didaftarkan di `VitalsHud.registerParry`; senjata yang punya klik kanan sendiri harus dikecualikan di sana.
Tes `ArtTests`; foto semua layar dan bentuk: `alat/jurus.sh` (PENDEK=1 untuk layar dan tangkis saja).

## Meja racik 5x5, 7x7, dan Tungku Paduan Arkana
Kode di `lab/`, layar di `client/ui/LabScreen` dan turunannya. Resep baru: satu baris di `GRID` atau `MELT` (`matriks.py`), lalu `python3 models/matriks.py`; JSON hasilnya jangan diedit tangan. Item baru: `Lab.java`, ikonnya di `matriks.py`, teks di dua berkas lang.
Senjata baru masuk `FORGED` di `blok.py` (lalu jalankan `blok.py` dan `item.py`) supaya dapat gerakan dan enchant. Nomor resep di tombol menu adalah urutan `LabRecipe.sorted`, sama di server dan client.
Cerita dan dungeon memakai `LabBook.made(player, id)` dan `LabBook.teach(player, id)`; id berupa `mineadd:matrix/<nama>` atau `mineadd:alloy/<nama>`. Nama kolom `LabBook` dan isi `Outcome` tersimpan di dunia, jangan diganti.
Tes `LabTests`. Foto: `alat/matriks.sh`.

## Masakan
Masakan baru: satu baris di `Kitchen.java`, gambar di `DISHES` dan resep di `RECIPES` (`models/dapur.py`), nama di dua berkas lang, lalu jalankan `python3 models/dapur.py` dan `python3 port/data.py`. Paling banyak empat bahan dan satu alat api. Ubah juga jumlah resep di `StationTests.everyDishHasItsRecipe`; tes itu menolak resep yang direbut resep lain.
Alat baru: tambah di AKHIR enum `Tool`. Nomor slot bahan bakar dan hasil bergeser kalau jumlah alat berubah, jadi stasiun yang sudah ada di dunia pemain harus dipindahkan isinya di `loadAdditional`.
Bahan masak baru: tambahkan itemnya ke `FOOD` di `dapur.py` (satu golongan saja). Mob baru: `parts`, `color`, dan `toxic` di `data/mineadd/fuse/mob.json`; hidangannya langsung ada tanpa kode.
Level stasiun: manfaat dan biaya di `Upgrade.java`, tulisannya `mineadd.station.level.<n>` di dua berkas lang, hiasannya `trim` di `dapur.py` (tinggi model paling jauh 32).
Stasiun yang sudah lengkap alatnya untuk bangunan: `CookingStationBlockEntity.furnish()`. Peti dapur: `mineadd:chests/pantry`. Foto: `alat/dapur.sh`.

## Suara dan partikel
Semua SFX dibuat `python3 models/suara.py [nama ...]` (butuh numpy dan ffmpeg). Bahannya sintesis sendiri ditambah potongan rekaman CC0 di `suara-bahan/`; asal tiap berkas dicatat di `suara-bahan/SUMBER.md`, dan hanya CC0 yang boleh masuk.
Suara baru: satu resep di `SOUNDS`, satu event di `ModSounds`, dan `mineadd.sound.<nama>` di dua berkas lang. `SoundTests` menolak yang belum lengkap. `REACH` dan `FAR` di skrip harus sama dengan `ModSounds`.
Resep yang terasa renyah: jentik tajam (naik di bawah 3 ms), retakan khas bahannya, pukulan rendah pendek, serpihan, lalu gema tipis. Volume di atas 1 di Minecraft hanya menambah jarak, bukan keras.
Ganti atau tambah elemen: `Element.hit/flash/bit` di `ModParticles`, gambarnya di `partikel.py`, suaranya `hit_`, `blast_`, dan `cast_`.
Lingkaran sihir dibuat `python3 models/lingkaran.py`, satu `sigil_<elemen>.png` per elemen; elemen baru wajib punya resep di sana. Memunculkannya: `Fx.cast` (tangan dan lantai) atau `ArcaneFxEntity.sigil`. Fotonya `SIHIR=1 bash models/alat/racik.sh`.
Musik ada di `sounds/music/` dan entri `music.*`; `suara.py` tidak menyentuhnya.
Merekam suara game: tulis berkas alsoft berisi `drivers=wave` di `[general]` dan `[wave] file=...`, lalu jalankan alat foto dengan `ALSOFT_CONF` ke berkas itu.

## Pelajaran
- Tekstur batu yang diulang di dinding besar: pakai beberapa variasi (`rocks` di `blok.py`) dan hindari baris gelap mendatar, hasilnya mirip papan kayu. Cek dengan `alat/gua.sh`.
- Satu bentuk dominan per tokoh (perisai, pedang panjang, topi). Zirah: tengah terang, tepi gelap. Senjata sekitar 1,5 kali badan.
- Harus ada minimal satu bagian yang menyala. Glowmask kosong membuat seluruh tokoh hitam di dalam game.
- Ayunan naik turun saat jalan ditaruh di `root.position`; idle 4 detik, walk 0,9 detik (gerbang mutu Ashfox).
- Tanpa pendar bulat atau mulus: semua efek kotak-kotak ala Minecraft.
- Arah putaran sendi (dicek dengan angka dan render, bukan dari dokumentasi Ashfox): z dihitung dulu, lalu y, lalu x.
  x negatif = ke depan; y negatif = menoleh ke kanan tokoh; z negatif = lengan kanan membuka keluar, z positif = lengan kiri membuka keluar.
  `rotate` pada KUBUS berlawanan tanda dengan sendi untuk x dan z. Kalau satu bagian miring ke arah yang salah, cek ini dulu.
- Tangan yang harus menempel ke benda (tali busur, gagang dua tangan) dihitung, jangan dikira-kira: lihat `archer` dan `shoot` di `mira.py`.
- Bagian yang berputar terus saat idle (kepingan salju Nesha) harus berputar 360 derajat penuh, supaya awal dan akhir idle sama.

## Menu utama dan inventori
Semua di `client/menu/`. Ukuran memakai satuan `Stage` (tinggi layar selalu 247,75, x = 0 di tengah, lebar yang pasti terlihat 424), bukan piksel GUI. `Menus` menukar layar bawaan; layar mod lain yang mewarisi layar bawaan tidak ikut ditukar.
Gaya inventori baru: tambah di `InventoryStyle` (namanya tersimpan di config pemain, jangan diganti), letak kotaknya di `SceneInventoryScreen`, latar dan pratinjaunya di `textures/gui/inventori/`. Tes dan foto: `alat/menu.sh`.

## HUD pemain

Gambarnya `models/hud.py`, letak dan angkanya `client/ui/StatusPanel.java`. Panel memakai piksel dua kali lebih rapat daripada tampilan, dan ukurannya selalu kelipatan bulat piksel layar. Angka di `hud.py` dan `StatusPanel` harus sama. Hati dan zirah bawaan dimatikan di `GuiMixin`. Apa pun yang ditaruh di kiri atas harus mulai dari `StatusPanel.bottom()`. Potret semua keadaan: `models/alat/hud.sh` (KECIL=1 untuk layar kecil).

## Kamera blok dan animasi Stasiun Masak

- `client/cutscene/WorldCamera.java`: tampilan F5 per world (`mineadd-kamera.txt` di folder world). World baru = orang ketiga dari belakang.
- `client/cutscene/BlockCamera.java`: jauh di belakang saat memilih, bahu kanan saat proses. Layar bloknya memanggil `show(...)` tiap tick; menutup blok mengembalikan kamera sendiri. Angkanya di `config/mineadd-kamera-blok.json`.
- `client/render/StationRenderer.java`: bahan dan alat yang bergerak, dihitung dari kemajuan memasak. Gerakan pemain `cook_*` ada di `Moves.java`.
- Periksa dengan `models/alat/kamera.sh` (aturan kamera) dan `models/alat/dapur.sh` (foto lima cara masak).
