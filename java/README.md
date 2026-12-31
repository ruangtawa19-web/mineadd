# Mineadd (mod Java)

Mod Fabric untuk **Minecraft Java 26.4.1**. Tahap 1: prolog dungeon.

- **Tongkat Pemula**: klik kanan menembak Bola Arkana. Di world baru (mode bertahan hidup) prolog mulai sendiri dan tongkat ini diberikan. Jongkok + klik kanan memulai prolog lagi, ulangi dua kali untuk keluar.
- **Dungeon** di dimensi sendiri, jadi world kamu tidak tertimpa. Delapan lantai gua 320x320 blok dengan bentuk baru tiap masuk, lalu aula dan arena bos. Ikuti kristal biru untuk turun. Monster lahir dari dinding, maksimal 18 hidup. Lantai 5 aman, dan sesudah dicapai batu pulang di pintu masuk langsung mengantar ke sana.
- **Dungeon seratus lantai** (belum selesai): seratus lantai di dimensi `mineadd:abyss`, dari 240 blok di lantai 1 sampai 1500 di lantai 99, lalu sarang 3000 blok. Tiap potongan dibentuk saat pemain mendekat. Masuk dengan melompat ke lubang gerbang yang muncul di wilayah Overworld baru (`/locate structure mineadd:abyss_gate`), keluar lewat batu pulang. Untuk mencoba: `/jurang`, `/jurang <lantai>`, `/jurang keluar` (perlu izin perintah). Monster lahir dari dinding, tiap zona punya bahaya sendiri. Lantai terakhir tiap zona dan lantai 99 dijaga bos kecil yang menutup jalan turun sampai dikalahkan; lantai 10 (Penjaga Akar), 20 (Ratu Laba-laba), 30 (Cacing Pelahap), 40 (Gurita Palung), 50 (Ratu Spora), 60 (Pemangsa Beku), 70 (Mata Badai), 80 (Lipan Bara), 90 (Bayangan Tanpa Wajah), dan 99 (Naga Kubur). Belut Purba, Kepala Hydra, Golem Retak, Ksatria Beku, Penunggang Badai, dan Raja Bara disimpan: masih ada sebagai telur spawn, tapi tidak muncul di dungeon. Tiap jalan masuk ruang bos punya gerbang bertengkorak yang terangkat saat didekati. Peta kecil di kiri atas mencatat yang sudah dijelajahi, panahnya mengikuti lorong ke ruang bos atau lubang turun, dan **M** membuka peta satu lantai. Bloknya tidak bisa dihancurkan kecuali yang ada di tag `mineadd:dungeon_mineable`. Hydra adalah rahasia: jangan ada nama atau gambarnya yang terlihat pemain sebelum lantai 100. Di sana ada Hydra: pukul kepalanya saat menerkam, hancurkan jantung kepala yang putus sebelum tumbuh lagi, dan patahkan kaki depannya supaya semua kepala terkulai. Kepala raja baru bisa dilukai saat enam lainnya putus. Angkanya di `Balance.HYDRA_*`. Arena tiap bos penjaga adalah rumah alaminya sendiri (`HydraDen`): akar pohon purba, jaring raksasa, liang cacing, laut dalam yang terendam penuh (gerbangnya dinding air, pemain diberi napas selama di sana, dan gurita berenang mengejar), hutan jamur, gudang mangsa beku, batu melayang, kulit lipan di tepi lava, batu tetes mirip orang, dan rangka naga leluhur.
- **Aria** ikut bertarung. Kalau tumbang, dia kembali setelah 30 detik.
- **Gravewarden** (minibos): sebelas jurus yang terbuka per fase (4, 8, lalu 11), semuanya bertanda di lantai dan tidak pernah sama dua kali berturut-turut. Saat HP-nya setengah, Aria memakai ultimate "Hujan Bintang Arkana" dengan kamera sinematik.
- Ruang harta terbuka setelah Gravewarden kalah.
- **Level pemain** (1 sampai 100, terpisah dari XP enchant): naik dari membunuh monster dan pertama kali menginjak lantai dungeon seratus lantai. Tiap level menambah damage 1% dan kecepatan 0,2%, dan tiap sepuluh level satu hati. Mob dari spawner, telur, dan perintah tidak bernilai; monster yang 15 level lebih lemah juga tidak; nilainya turun di tempat yang sama sesudah 25 kill; dan hanya damage milik pemain yang dihitung. `/level` menampilkan angkanya, `/level atur <n>` untuk mencoba (perlu izin perintah). Angkanya di `level/LevelRules.java`. Nyawa bos penjaga dan Hydra di dungeon seratus lantai mengikuti level, rank jurus, dan tongkat pemain yang membangunkannya (`combat/Might`): pemain baru melawan nyawa bawaan, dan kenaikannya lebih lambat daripada damage pemain (`Balance.FOE_KEEPS_UP`).
- **Nether dan End ditutup.** Portal tidak bisa dinyalakan, portal lama mati, mata ender tidak terpasang di bingkainya, dan `/tp` ke sana ditolak. Pemain yang tersimpan di sana dipulangkan ke kasur atau titik awal world, bersama tunggangannya. Isi kedua dimensi tidak dihapus: `/gamerule mineaddNetherEnd true` membukanya lagi, `false` menutupnya dan memulangkan semua orang. Bahannya pindah ke monster dan peti dungeon (`realm/Substitutes.java`) dan ke resep pengganti (`models/pengganti.py`).

Model tokoh, blok, dan tampilan dibuat skrip di `models/` (panduan: `models/alat/PANDUAN.md`).
Musik latar karangan sendiri: 39 lagu medieval di `models/lagu.py`, `lagu_permukaan.py`, dan `lagu_dungeon.py`, ditambah 12 lagu tenang untuk alam terbuka di `lagu_alami.py`. Semuanya dimainkan `models/musik.py` dengan MuseScore General SoundFont (MIT). Tempat dan jedanya diatur di `client/sound/Backsound.java`.

## Paket dari Mineadd Studio

1. Di Studio, tekan **Unduh paket Java (.zip)**.
2. Seret file itu ke jendela Minecraft yang sedang terbuka, atau pakai aplikasi Windows. Cara manual: taruh file itu, tanpa diekstrak, di folder `mineadd-studio` di dalam folder game (sejajar dengan `mods`). Mod membuat folder ini saat pertama kali dijalankan.
3. Tutup lalu buka lagi game-nya. Item dan telur spawn ada di tab Creative **Mineadd Studio**.

Yang sudah dibaca: item, makanan, resep vanilla, drop, statistik mob, spawn alami, model dan animasi 3D, tekstur menyala, boss bar, skill untuk mob dan tongkat, blok, ore, struktur, bioma.
Yang belum: resep grid 5x5/7x7, partikel dari tab VFX, suara, NPC.

Isi dunia (tab **Dunia**):

- Ore, struktur, dan bioma hanya muncul di chunk yang belum pernah dibuat: dunia baru, atau daerah yang belum didatangi.
- Bioma mengambil sebagian wilayah bioma vanilla yang dipilih, hanya di Overworld. Bentuk bukit dan sungainya tidak berubah.
- Mod membuat sendiri semua file world generation dari angka di `content.json`. File `worldgen/` dan `dimension/` mentah di dalam paket diabaikan, karena satu file yang salah membuat dunia tidak bisa dibuka.
- Skill di Java memakai jeda, tidak memakai mana.

- Kalau ada isi paket yang rusak, bagian itu dilewati dan alasannya muncul di chat saat masuk world.
- Paket yang dihapus membuat item, mob, dan bloknya hilang dari world. Cadangkan world dulu.
- Untuk main bersama, server dan semua pemain harus punya paket yang sama.

## Shader buatan sendiri

Di halaman Buat, tab **Shader**: pilih gaya, atur langit, bayangan, air, dan warna sambil melihat pratinjaunya, lalu klik **Pasang shader**. Iris dan Sodium ikut dipasang kalau belum ada. Kalau Minecraft sedang terbuka, tekan **R** di dalam game untuk memuat versi terbarunya, atau **O** untuk memilih shader dan menggeser angkanya.

- Pratinjau menjalankan GLSL yang sama dengan yang masuk ke game (`web/js/gen/shader_glsl.js`), hanya dunianya yang contoh.
- `node ../web/tools/shader.mjs <folder>` menulis semua gaya bawaan sebagai .zip.
- Belum didukung: Distant Horizons.

## Pasang

**Windows:** jalankan `Mineadd.exe`, klik **Pasang**, lalu **Main**. Aplikasi ini memasang Fabric, Fabric API, dan mod ke folder game terpisah (`%appdata%\.mineadd`), lalu menambah profil "Mineadd" di Minecraft Launcher. Paket Studio di folder Unduhan muncul di sana dan dipasang dengan satu klik. Di sana juga ada katalog mod, tekstur, dan shader dari Modrinth, pengelola mod yang terpasang, cadangan world, galeri, laporan crash, dan pengaturan RAM. Tampilannya (`launcher/ui`) memakai WebView2, yang sudah ada di Windows 11 dan hampir semua Windows 10.

Aplikasi yang terpasang memperbarui dirinya dari GitHub Releases. Rilis dibuat otomatis saat `AssemblyVersion` di `launcher/Window.cs` naik dan perubahannya masuk ke `main`; catatannya diambil dari `launcher/ui/notes.json`.

**Manual:** pasang Fabric Loader dan [Fabric API](https://modrinth.com/mod/fabric-api) untuk 26.4.1, Java 25, lalu taruh `mineadd-fabric-26.4.1-*.jar` dan Fabric API di folder `mods`. GeckoLib sudah ada di dalam jar.

Ambil tongkat dari tab Combat di Creative, `/give @s mineadd:wand_beginner`, atau rakit dari 1 Amethyst Shard di atas 2 Stick.

## Logam

Tungku biasa mengubah besi, emas, dan tembaga mentah menjadi logam kasar. Ingot didapat dari Tungku Lebur (5 bata, 1 tungku, 3 batu halus): 2 logam kasar + 1 arang = 1 ingot.

| Logam | Tempat | Beliung minimal | Lebur jadi 1 ingot |
|---|---|---|---|
| Glasium | Puncak gunung bersalju, Y 80 sampai 220 | Besi | 2 mentah + ingot besi |
| Solarit | Gurun dan badlands, Y -40 sampai 50 | Besi | 2 mentah + ingot emas |
| Viridium | Gua rimbun | Besi | 2 mentah + 2 ingot tembaga |
| Abisit | Deep Dark | Berlian | 3 mentah + berlian |
| Infernit | Eroded Badlands, di bawah Y -5 | Berlian | 3 mentah + 2 blok magma |
| Astralit | Pulau jamur, Y 5 sampai 60 | Berlian | 3 mentah + 8 pecahan ametis |
| Mitril | Dinding dungeon seratus lantai mulai lantai 31, kecuali lantai aman dan lantai terakhir | Berlian | 3 mentah + ingot arcane |

Semua angka, resep, dan tekstur dihasilkan `python3 models/logam.py`. Empat logam terakhir kira-kira satu urat kecil tiap beberapa chunk dan tidak digandakan Fortune. Bijih hanya muncul di chunk yang belum pernah didatangi.

## Stasiun masak
Dibuat di meja kerja, dan butuh satu blok kosong di atasnya. Satu sampai empat bahan di kotak 2x2, dan satu slot untuk tiap alat. Alat yang dipilih menentukan cara masaknya: panci (rebus), wajan (goreng), panggangan, kukusan, atau pisau (iris, tanpa api). Alat aus setiap dipakai.
Suhu mengikuti bahan bakarnya, seperti Tungku Lanjutan. Di bawah garis kuning masakannya menunggu; di atas garis merah, atau hasil matang yang ditinggal 15 sampai 30 detik di atas api, gosong. Mulai level 7 tidak bisa gosong.
Gabungan bahan yang tidak cocok dengan 39 resep bernama menjadi hidangan dari rumus: 9 golongan bahan, 8 rempah, dan bagian tubuh mob. Efeknya dihitung dari isinya, dan yang belum pernah dibuat tampil sebagai "???". Semua angkanya di `data/mineadd/masak/aturan.json`, golongannya di tag `mineadd:bahan_masak/*`, dan bagian tiap mob di `data/mineadd/fuse/mob.json`; ketiganya bisa dimuat ulang dengan `/reload`.
Tombol Lv menaikkan stasiunnya sampai level 10 dengan logam dan kristal. Bloknya berhias emas di level 5 dan kristal di level 10. Levelnya ikut terbawa saat bloknya dibongkar.
Semua gambar, model, dan resepnya dihasilkan `python3 models/dapur.py`, lalu `python3 port/data.py`.

## Desa dan kerajaan

Dimensi `mineadd:horizon` berisi desa awal, desa pertama, dan kerajaan pertama. Tanah sampai belasan ribu blok digambar sendiri oleh mod ini, tanpa menaikkan jarak pandang. Dengan shader Iris menyala, bagian jauh itu tidak digambar.

Untuk mencoba tanpa prolog (perlu cheat): `/desa awal`, `/desa pertama`, `/desa kerajaan`, `/desa penutup` untuk adegan kameranya, dan `/desa keluar` untuk pulang.

Bentuk tanah ada di `vista/Relief`, bangunan di `vista/Builds` dan `vista/Places`. Tekstur bloknya dibuat `python3 models/desa.py`.

## Pengembangan

| Perintah | Fungsi |
|---|---|
| `./gradlew build` | Jar ada di `build/libs/` |
| `./launcher/build.sh` | Membuat `Mineadd.exe` setelah `build` |
| `./gradlew runClient` | Buka game dengan mod |
| `./gradlew runGametest` | Tes logika di server |
| `./gradlew prodAutopilot -Ptur -PmodLain=<folder>` | Memotret tempat yang sama dengan tiap shader di `build/autopilot/shaderpacks` (folder berisi Iris dan Sodium) |
| `models/alat/dunia.sh` | Terbang keliling dunia biasa memakai semua contoh tab Skill dan Dunia, lalu menyusun fotonya di `/tmp`. `DUNIA=skill` (atau `bioma`, `struktur`, `ore`) untuk satu bagian saja |
| `models/alat/musik.sh` | Mendatangi semua tempat yang punya musik, memeriksa lagunya, dan merekam suara gamenya ke `/tmp/musik.wav` |
| `models/alat/hydra.sh` | Mendatangi beberapa lantai dungeon Hydra dan menyusun fotonya di `/tmp/hydra-<n>.jpg`. `LANTAI="1 100"` hanya lantai itu, `SARANG="10"` arena bosnya saja, `BOS="10"` (atau `100` untuk Hydra) memotret semua jurus bos lantai itu di `/tmp/hydra-bos-<n>.jpg`. `PINTU`, `PETA`, dan `POTRET` memotret gerbang, peta, dan bosnya dari dekat |
| `models/pengganti.py` | Menulis resep pengganti balok Nether dan End, dan menyembunyikan pencapaian yang tidak bisa diraih lagi |
| `models/alat/desa.sh` | Memotret desa awal, desa pertama, dan kerajaan, memutar penutup prolog, dan mencoba keluar dari game di tengahnya. `DESA=k` hanya kerajaan. Foto di `/tmp/desa-*.jpg` |
| `models/alat/menu.sh` | Dari menu utama memilih gaya inventori, masuk dunia, lalu mencoba semua kotak di tiga gaya dengan klik sungguhan. Foto di `/tmp/menu.jpg`. `KECIL=1` layar 427x240, `SEMPIT=1` layar 4:3 |
| `models/alat/naik.sh` | World dari rilis lama dibuka dengan kode sekarang. `NAIK_DI=the_nether` atau `the_end`: pemainnya disimpan di sana dan harus dipulangkan |
| `models/alat/bos.sh` | Memotret semua jurus Gravewarden di game asli, satu lembar tiap jurus di `/tmp`. `JURUS=LEAP,SPIN` hanya jurus itu |
| `models/alat/level.sh` | Memotret tampilan level di game asli dan mencoba spawner sungguhan, disusun di `/tmp/level.jpg` |
| `models/alat/gua.sh` | Menuruni delapan lantai gua dan menyusun fotonya di `/tmp`. `GUA=13` hanya lantai 1 dan 3, `RAMAI=1` dengan HUD dan pendamping |
| `models/alat/mob.sh` | Memotret semua monster gua di game asli: diam, serangan, aba-aba, dan jurusnya kena. `MOB=hydra` hanya enam monster khusus dungeon Hydra |
| `models/alat/logam.sh` | Menghitung bijih langka per chunk di dunia biasa, lalu memotret bijih, Tungku Lebur, dan alatnya di `/tmp/logam-*.jpg` |
| `models/alat/dapur.sh` | Memotret stasiun masak, layarnya, dan masakannya di `/tmp/dapur-*.jpg`; `KECIL=1` untuk layar 427x240 |
| `./gradlew runAutopilot` | Memainkan prolog dan memunculkan mob paket contoh, lalu mengambil screenshot |

Angka yang sering diubah (damage, jarak, jeda) ada di `Balance.java`. GitHub Actions menjalankan build dan kedua tes itu di setiap pull request. Paket contoh untuk tes ada di `src/gametest/studio`; `tes-studio.zip` adalah hasil ekspor asli Studio.
