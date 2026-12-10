# Hydra Tujuh Kepala (add-on Bedrock)

Add-on mandiri, terpisah dari prolog dungeon. Bisa dipasang sendiri untuk dites.

## Cara pasang dan tes

1. Build: `python3 tools/build_mcaddon.py` (dari folder ini). Hasilnya `dist/mineadd-hydra.mcaddon`.
2. Buka file itu di HP/PC, Minecraft akan meng-import dua pack (BP + RP).
3. Buat dunia baru, aktifkan kedua pack. Tidak perlu toggle eksperimen (Script API stable 2.0.0).
4. Minimal Minecraft 1.21.90.
5. Ambil **Telur Spawn Hydra Tujuh Kepala** dari inventory kreatif, atau `/summon mineadd:hydra`.
6. Pindah ke mode survival (`/gamemode s`). Hydra tidak menyerang pemain kreatif.

## Cara kerjanya

Hydra terdiri dari **1 tubuh + 7 kepala**. Setiap kepala adalah entity sendiri yang "menunggang" tubuh di seat masing-masing, jadi punya hitbox, HP, dan otak sendiri.

| Slot | Kepala | Kepribadian (cara pilih target) | Sihir |
|---|---|---|---|
| 0 | Ignis (api) | Pemarah: serang yang paling dekat, tidak mau ikut perintah | Semburan api kerucut, membakar |
| 1 | Glacies (es) | Pendendam: serang yang terakhir melukai hydra | Duri es di bawah target (ada peringatan, bisa dihindari), slow |
| 2 | Fulgur (petir) | Oportunis: serang yang HP-nya paling rendah | Tanda di tanah, 1 detik kemudian petir jatuh |
| 3 | Venenum (racun) | Penyiksa: serang HP tertinggi yang belum keracunan | Bola racun, jadi awan beracun 3 detik |
| 4 | Terra (bumi) | Pelindung: usir yang terlalu dekat tubuh | Hantaman tanah + knockback, atau lempar batu ke yang terjauh |
| 5 | Aqua (air) | Penyembuh: sembuhkan kepala lain yang HP < 60% dulu | Heal kepala lain, atau semprotan air |
| 6 | Umbra (Kepala Abadi) | Otak: menandai target fokus untuk kepala lain | Denyut kegelapan (darkness + wither). Ultimate **Raungan Tujuh** saat 3+ kepala putus |

Perilaku tambahan:
- Kepala yang "patuh" mengikuti target fokus Umbra 60% dari waktu.
- Kepala yang HP-nya < 25% kadang menahan serangan, menunggu disembuhkan Aqua.
- Maksimal 2 kepala merapal sihir di tick yang sama, supaya tidak jadi kembang api acak dan tidak berat.
- Kepala menoleh ke targetnya (yaw/pitch dikirim lewat entity property).

### Putus, tumbuh lagi, dan cara membunuhnya

- Kepala yang HP-nya habis **putus**. Lehernya terlihat sebagai potongan merah di punggung.
- Setelah **15 detik**, kepala itu **tumbuh lagi lebih kuat** (+HP, sihir lebih kuat, hydra naik rage sampai level 3 dan merapal lebih sering).
- Untuk mencegahnya, **bakar lehernya** sebelum 15 detik: klik kanan tubuh dengan flint and steel atau fire charge, atau pukul tubuh pakai senjata Fire Aspect. Leher yang dibakar berubah hitam dan tidak tumbuh lagi.
- **Umbra kebal** selama masih ada kepala lain yang bisa tumbuh. Setelah keenam leher lain dibakar, Umbra kehilangan perlindungannya.
- Umbra mati = hydra mati. Drop: diamond, emerald, dragon breath, totem, 500 XP.
- Tubuh selalu kebal. Boss bar menunjukkan total HP semua kepala yang masih hidup.

Ini sengaja meniru mitos Hydra Lerna (Herakles membakar leher supaya kepala tidak tumbuh lagi, dan satu kepala abadi). Bedanya, di mitos satu kepala putus tumbuh jadi dua. Di sini tetap satu karena jumlah seat tubuh tetap 7.

## Pertarungan (tahap 4)

- **Gigitan menukik.** Kepala yang punya musuh di dekat titik jatuhnya bisa menukik ke tanah. Ada tanda rune di tanah selama 0,6 detik (waktu untuk minggir), lalu gigitan 9 damage + knockback. Setelah itu kepala **tertahan di tanah sekitar 2 detik** dan muncul **titik lemah** (entity tak terlihat bernama "tebas sekarang!"). Pukulan ke titik lemah diteruskan ke kepala itu x1,5. Ini cara utama memukul kepala dengan pedang, karena di ukuran 5x kepala biasanya setinggi 30+ blok.
- **Serangan tubuh:** hentakan kalau ada pemain di bawah perut/di antara kaki, sapuan ekor kalau ada pemain di belakang, serudukan lurus ke depan (fase 2+).
- **3 fase:** fase 1 normal; fase 2 "MENGAMUK" setelah 3 kepala luar hilang (cooldown x0,8, kepala berpasangan merapal beruntun: Glacies lalu Fulgur, Ignis lalu Venenum, Terra lalu Ignis, Aqua lalu Glacies); fase 3 "KEGELAPAN UMBRA" saat Umbra terbuka (cooldown x0,7, kabut End untuk pemain di sekitar).
- **Adegan masuk** (hanya saat spawn baru, sekitar 8,5 detik): pemain di sekitar dikunci gerak, kamera menyorot dari depan, ketujuh kepala bangkit satu per satu, judul "HYDRA", lalu musik pertarungan ender dragon (vanilla) diputar berulang.
- **Adegan mati:** tubuh ambruk, kepala tersisa jatuh satu per satu, judul "HYDRA TUMBANG", musik berhenti, kabut dibersihkan.
- **Arena otomatis:** ketik `/scriptevent mineadd:hydra_arena` (butuh cheat aktif). Membangun lantai bundar radius 70 blok, membersihkan udara di atasnya, dinding rendah, lampu, 8 pilar dengan scaffolding (tempat naik untuk memukul kepala), lalu memanggil Hydra di depanmu. Dikerjakan 6 perintah per tick supaya tidak macet. Bagian di chunk yang belum termuat gagal dibangun (akan diberi tahu); jalankan lagi dari tengah arena.

Risiko yang belum bisa dicek tanpa main: perintah `camera`/`inputpermission`/`fog`/`music` dijalankan dari script (perlu dicek apakah jalan di semua versi target), `applyImpulse` untuk serudukan pada entity sebesar ini, dan apakah titik lemah tepat di posisi kepala yang menukik.

## Skill kedua, kombo, Gerhana, sisik kristal

Tiap kepala punya skill kedua yang sesekali menggantikan sihir utamanya (jeda minimal 18 detik per kepala). Namanya muncul di action bar.

| Kepala | Skill kedua | Cara selamat |
|---|---|---|
| Ignis | Hujan Meteor: 6 meteor jatuh | Keluar dari lingkaran merah (muncul 1 detik sebelumnya) |
| Glacies | Penjara Es: lingkaran es mengecil, yang di dalam membeku 2 detik | Lari keluar lingkaran |
| Fulgur | Rantai Petir: melompat ke musuh terdekat sampai 5 kali | Jangan bergerombol |
| Venenum | Rawa Busuk: area racun 10 detik, memperlambat | Keluar dari rawa |
| Terra | Pilar Bumi: 12 pilar batu mengurung sasaran, runtuh setelah 7 detik | Hancurkan/panjat, atau keluar sebelum pilar naik |
| Aqua | Pusaran: menarik ke tengah lalu meledak | Lari melawan arus |
| Umbra | Tatapan Kehampaan: sinar menyapu | Berlindung di balik blok (pilar arena) |

- **Kombo (fase 2+, tiap 25 detik):** Uap Mendidih (Ignis + Aqua), Badai Es Petir (Glacies + Fulgur), Tanah Busuk (Terra + Venenum).
- **Gerhana (fase 3, tiap 90 detik):** darkness untuk pemain, lalu ketujuh kepala merapal sihir utamanya berurutan.
- **Sisik kristal (pasif):** damage panah dan sihir ke kepala hanya masuk separuh. Pukulan ke titik lemah tetap penuh.
- Supaya tidak lag: hanya 1 serangan besar (skill kedua / kombo / Gerhana) dalam satu waktu, dan tetap maksimal 2 kepala merapal per tick.
- Pilar Bumi hanya mengisi blok udara dan tidak menimbun entity. Pilar hilang sendiri tanpa menjatuhkan item.

## 5 skill tambahan per kepala + 5 skill tubuh

Selain skill kedua, tiap kepala punya 5 skill lagi (`behavior_pack/scripts/skills3.js`). Skill khusus kepala dipilih acak dari kumpulan yang makin besar tiap fase, dan tidak mengulang skill yang sama dua kali berturut-turut:

- Fase 1: skill kedua + 1 skill baru. Fase 2: + 3 skill baru. Fase 3: semua 6.
- Skill tubuh: 2 di fase 1, 4 di fase 2, 5 di fase 3. Jeda sekitar 20 detik (lebih cepat saat marah/fase tinggi).

| Kepala | Skill baru (urutan terbuka) |
|---|---|
| Ignis | Lautan Api, Pilar Api, Bola Api Raksasa, Napas Neraka, Hujan Bara |
| Glacies | Hujan Es, Tombak Es, Badai Salju, Dinding Es, Napas Beku |
| Fulgur | Bola Plasma, Jaring Petir, Petir Berjalan, Medan Statis (jangan bergerak), Halilintar |
| Venenum | Ludah Asam, Kabut Racun, Duri Racun, Kutukan Busuk, Telur Racun |
| Terra | Gempa, Batu Raksasa, Retakan Bumi, Kulit Batu (Hydra dapat resistance), Longsoran |
| Aqua | Tsunami, Peluru Air, Penyembuhan Massal, Gelembung Penjara, Geyser |
| Umbra | Panggilan Bayangan (maks 6 vex), Kutukan Kegelapan, Lubang Hitam, Hisap Jiwa, Hujan Kristal Hampa |
| Tubuh | Lompatan Bumi, Ekor Berputar, Raungan Pengusir, Hentakan Beruntun, Duri Punggung |

Tiap skill tubuh punya animasi sendiri (property `mineadd:act` 6..10): Lompatan Bumi (jongkok, melayang, mendarat), Ekor Berputar (badan diputar satu putaran penuh lewat `setRotation`, ekor terentang), Raungan Pengusir (kaki depan terangkat, duri mekar), Hentakan Beruntun (kiri, kanan, lalu keduanya), Duri Punggung (punggung melengkung, duri meletus). Selama animasi skill tubuh, raung/hentak dari kepala dan serangan tubuh biasa ditahan supaya animasinya tidak terpotong. Gerak torso sengaja kecil karena kepala menunggang seat entity, bukan bone: torso yang bergerak jauh akan membuat pangkal leher terlihat lepas.

**Gaya rapal kepala:** tiap skill khusus memakai gaya gerak kepala sendiri (property `mineadd:style`, peta di `STYLE` skills3.js), ditumpuk di atas gerak rapal elemen: 1 semburan (rahang menganga lama, leher menyapu), 2 panggil langit (mendongak), 3 hantam tanah, 4 sentakan lempar/ludah, 5 kanal (leher melingkar). Kombo memakai gaya 5, Gerhana gaya 2.

**Efek raksasa** (`behavior_pack/scripts/giant.js`, partikel `giant()` di gen_particles.py): meteor/bola api/batu yang benar-benar besar (Hujan Meteor ditutup 1 meteor selebar ~32 blok, Bola Api Raksasa ~18 blok, Batu Raksasa ~20 blok), ledakan bencana (bola api mengembang berantai, jamur asap, 2 cincin rata, tiang cahaya, ledakan susulan di tepi), dan hujan sungguhan dari langit + awan badai (Hujan Bara, Hujan Es, Badai Salju, Hujan Kristal Hampa, hujan racun, badai petir). Ukuran dikirim lewat `variable.size/radius/...`, jadi satu panggilan script = satu efek besar. Damage meteor raksasa penuh hanya di tengah dan mengecil ke tepi, supaya masih bisa dihindari.

**Rapalan skill besar:** skill khusus dirapal 1 detik lebih lama dengan lingkaran sihir raksasa di depan mulut, energi tersedot dari sekitar, lingkaran besar di tanah, dan badan meraung. Aqua & Venenum memakai `waterWall` (ombak setinggi badan Hydra), `geyserColumn` (semburan ~30 blok), dan `toxicCloud` (kabut racun raksasa) di giant.js.

**Petir tebal:** semua petir (`boltPath` di spells.js) kini memakai `giantBolt` (giant.js): ruas billboard tebal berinti putih + cahaya warna, bercabang, berkedip. Halilintar = sambaran tebal ~8 blok dari ketinggian ~140 blok. Partikel per tick justru turun (puncak Fulgur dari ~267 ke ~70).

**Preview:** tombol "Mata pemain" melihat dari ketinggian mata pemain (FOV 70) di belakang target, supaya skala sama dengan di game.

**Kualitas efek:** bawaan ULTRA (lapisan tambahan di tiap benturan, tanda bahaya, dan rapal). Untuk HP yang berat: `/scriptevent mineadd:hydra_fx normal`; kembali dengan `/scriptevent mineadd:hydra_fx ultra`. Tersimpan di dunia.

Hampir semua serangan area punya tanda peringatan di tanah sebelum kena. Semua skill ini tetap ikut kunci "1 serangan besar sekaligus". Kepadatan partikel tidak dikurangi; petir yang banyak digambar bergantian beberapa tick supaya beban per tick lebih rata. Preview browser belum memuat 40 skill ini (hanya sihir utama, skill kedua, kombo, Gerhana).

## Sihir player: tongkat sihir

`behavior_pack/scripts/player_magic.js`. Item, ikon, dan resep dibuat oleh `tools/gen_staffs.py`.

### 5 tongkat

Tiap tongkat dibuat dari tongkat sebelumnya, jadi tongkat bisa di-upgrade. Resepnya tanpa pola, di meja crafting. Bisa juga lewat `/give @s mineadd:staff_kayu` (begitu juga untuk `besi`, `kristal`, `arcane`, dan `legenda`).

| Tongkat | Resep | Kerusakan | Biaya mana | Cooldown | Isi mana | Kelas tertinggi |
|---|---|---|---|---|---|---|
| Kayu | 2 stick + amethyst shard + lapis | ×1 | ×1 | ×1 | ×1 | C |
| Besi | Tongkat Kayu + 3 iron ingot + redstone | ×1,3 | ×0,9 | ×0,9 | ×1,2 | B |
| Kristal | Tongkat Besi + 3 amethyst shard + 2 gold ingot | ×1,7 | ×0,8 | ×0,8 | ×1,4 | A |
| Arcane | Tongkat Kristal + 2 diamond + ender eye + blaze rod | ×2,2 | ×0,65 | ×0,7 | ×1,7 | S |
| Legenda | Tongkat Arcane + netherite ingot + nether star + echo shard | ×3 | ×0,45 | ×0,55 | ×2,2 | SS + Legendaris |

### Kontrol

| Cara | Hasil |
|---|---|
| Ketuk | Rapal sihir aktif (kelas C, B, A) |
| Tahan 1,5 dtk lalu lepas | Kelas S (Ultimate) |
| Tahan 2,5 dtk lalu lepas | Kelas SS (Super Ultimate) |
| Tahan 5 dtk lalu lepas | Legendaris |
| **Tahan + geser** | **Pilih sihir tanpa melepas** (lihat di bawah) |
| Jongkok + ketuk | Menu tombol: pilih elemen, lalu pilih sihir (cadangan) |

**Pilih sihir dengan geser (tahan terus dari awal sampai merapal):**

1. Tahan tongkat. Geser atas/bawah untuk menggulir daftar elemen, satu langkah tiap ±14°. Pilihan tampil besar di tengah layar, dengan pilihan sebelum dan sesudahnya di bawahnya. Legendaris ada di ujung daftar kalau memegang Tongkat Legenda.
2. Geser kanan untuk memilih elemen. Lalu muncul daftar kelas (C, B, A, S, SS). Gulir lagi atas/bawah, lalu geser kanan untuk memilih. Geser kiri untuk kembali.
3. Energi mulai terkumpul dan bar persen tampil di tengah layar. Kelas C, B, dan A langsung siap. S butuh 1,5 detik, SS 2,5 detik, Legendaris 5 detik.
4. Lepas untuk merapal. Kamera dikembalikan ke arah semula dan sihir dibidik ke arah itu. Kalau dilepas sebelum penuh, sihir itu hanya jadi sihir aktif. Kalau dilepas sebelum memilih, pilihan batal.

Arah dibaca dari perubahan rotasi kamera selama menahan.

Mana 0-100. Bar mana dan sihir aktif tampil saat memegang tongkat. Tidak ada friendly fire ke pemain lain.

Kalau sihir mengenai badan Hydra (badan kebal selama masih punya kepala), 60% kerusakannya merambat ke kepala terdekat. Jarak kena dihitung dari ukuran kepala/badan yang sebenarnya. Sisik kristal tetap memotong separuh kerusakan sihir bertipe `magic`.

### 35 sihir (7 elemen × 5 kelas)

Kerusakan dasar di titik tengah kira-kira 10 (C), 16 (B), 25 (A), 60 (S), dan 90-170 (SS). Angka ini dikali pengali tongkat.

| Elemen | C | B | A | S | SS | Bekas di tanah |
|---|---|---|---|---|---|---|
| Api | Bola Api | Semburan Api | Hujan Meteor | Matahari Jatuh | Kiamat Surya | gosong (arang, magma), kawah |
| Es | Tombak Es | Duri Es | Badai Salju | Zaman Es | Musim Dingin Abadi | beku, air jadi es, duri es mencuat |
| Petir | Sambaran | Tombak Petir | Rantai Petir | Penghakiman Langit | Murka Dewa Petir | kaca petir, kawah |
| Racun | Bola Asam | Semprotan Racun | Kabut Racun | Rawa Maut | Wabah Hitam | sculk, lumpur, lubang |
| Bumi | Lempar Batu | Duri Bumi | Gempa | Hantaman Gunung | Runtuhnya Gunung | tanah terangkat, cincin gunung, kawah |
| Air | Peluru Air | Pusaran Air | Mata Air Penyembuh | Tsunami | Banjir Bandang | tanah terkikis (lumpur, lubang) |
| Bayangan | Tombak Bayangan | Rantai Bayangan | Langkah Bayangan | Lubang Hitam | Gerhana Abadi | crying obsidian, kawah dalam |

### Sihir Legendaris: Runtuhnya Tujuh Langit

Ketujuh elemen menembak dari tujuh lingkaran di langit, lalu sebuah bintang putih jatuh. Kerusakannya 10.000 di tengah dan masih sekitar 4.000 di tepi radius 40. Angka ini tidak dikali tongkat. Syaratnya: Tongkat Legenda, mana penuh, ditahan 5 detik, dan cooldown 10 menit. Sesudahnya perapal terkena weakness, slowness, dan hunger selama 30 detik.

Catatan: 10.000 cukup untuk memusnahkan semua kepala Hydra yang terkena. Badannya tetap kebal, dan kepala yang lehernya belum dibakar akan tumbuh lagi.

## Bekas kehancuran

Setiap sihir besar dan serangan tubuh meninggalkan bekas sementara di tanah: hangus dan magma (Ignis), es (Glacies), obsidian gosong (Fulgur), sculk dan lumpur (Venenum), batu retak (Terra, gigitan, hentakan), lumpur dan prismarine (Aqua), crying obsidian (Umbra). Sihir player juga bisa membuat kawah (`crater`, tanah sementara jadi udara), tanah terangkat (`raise`, gundukan/duri/cincin), dan membekukan air diam. Bekas pulih sendiri sekitar 25 detik kemudian. Blok tidak pernah dihancurkan, jadi tidak ada item yang jatuh. Yang diubah hanya blok alam sederhana yang di atasnya kosong (tanaman, peti, dan bangunan tidak disentuh). Maksimal 1800 blok berubah sekaligus. Lubang tidak ditutup kembali selama masih ada makhluk di dalamnya. Kalau dunia ditutup sebelum pulih, sisanya dipulihkan saat dunia dibuka lagi. Ubah daftar blok di `behavior_pack/scripts/scar.js`.

## Preview tanpa Minecraft

`python3 tools/build_preview.py` membuat `dist/preview.html`. Buka di browser (butuh internet untuk memuat three.js). Model, tekstur, animasi, dan render controller dibaca dari `resource_pack/`, jadi yang terlihat sama dengan file yang dipakai game. Bisa diputar, dizoom, mode berjalan, dan tiap kepala bisa diputus, dibakar, atau disuruh merapal. Partikel dibaca dari `particles/*.json` asli dan sihir dimainkan ulang meniru `scripts/spells.js` (kalau spells.js diubah, salinan JS di `tools/preview_template.html` perlu ikut diubah). Suara tidak diputar di preview.

Model diubah lewat `tools/gen_assets.py` (posisi seat, leher, kepala, tubuh), lalu jalankan lagi `build_preview.py`.

## Ukuran

Ukuran diatur oleh satu angka `SCALE` di `tools/gen_assets.py` (1 = kira-kira sebesar ender dragon, sekarang 5 sesuai pilihan Zero). Setelah diganti, jalankan `python3 tools/gen_assets.py`: geometry, posisi animasi, seat dan hitbox di `hydra.json`/`hydra_head.json`, serta `behavior_pack/scripts/scale.js` (dipakai jangkauan sihir dan efek) ikut menyesuaikan. Catatan: makin besar, makin sulit hydra berjalan di medan tidak rata, dan kepala makin jauh dari jangkauan pedang.

### Supaya ukuran besar tetap lancar

- **Tabrakan:** kotak tabrakan tubuh sengaja dibatasi (maks 6×9 blok). Pathfinding Bedrock tidak bisa mencari jalan untuk entity selebar 20 blok. Area yang bisa dipukul/dipanah memakai `minecraft:custom_hit_test` (3 kotak mengikuti dada, pinggul, ekor), jadi tetap terasa sebesar modelnya. Akibatnya pemain bisa berjalan masuk ke bawah perut tanpa terdorong.
- **Langkah:** `minecraft:variable_max_auto_step` membuat hydra naik undakan sampai 3 blok tanpa melompat.
- **Partikel:** ukuran partikel dan area sihir di sekitar target ikut membesar sebesar akar SCALE (bukan SCALE penuh), supaya terlihat tanpa menutupi layar HP. Garis partikel dibatasi 40 titik.
- Pangkal tiap leher di badan memakai kulit elemen kepalanya (`collar_N`, tekstur badan 256×128), jadi kepala menyambung ke badan.

## Animasi

- Leher terdiri dari 11 ruas berantai, jadi bisa melengkung. Tiap kepala punya animasi idle sendiri (`idle_<elemen>`) sesuai sifatnya: Ignis gelisah dan sesekali menggeram, Glacies kaku dan menatap dengan kepala miring, Fulgur berkedut dan melirik tiba-tiba, Venenum meliuk seperti kobra dengan kepala tetap mengunci sasaran, Terra berat dan merunduk berjaga, Aqua mengalir seperti rumput laut, Umbra tenang dengan pandangan datar. Pengaturannya ada di `PERSONA` di `tools/gen_assets.py`.
- Saat merapal (`cast_<elemen>`), kepala ancang-ancang selama fase charge lalu menghentak saat sihir keluar. Waktunya dihitung di klien dari `pre_animation` (`variable.hold`, `variable.strike`), jadi `CHARGE_TICKS` di config.js dan di gen_assets.py harus sama. Pengaturannya ada di `CAST`.
- Jalan: kaki diagonal berpasangan, lutut menekuk saat diangkat, badan naik-turun dan bergoyang, ekor mengibas lebih cepat.

## Efek visual dan suara

- Partikel dibuat oleh `tools/gen_particles.py` (26 partikel + sprite sheet 128px `textures/particle/mineadd_hydra.png`), termasuk lingkaran sihir dan bekas yang rebah di tanah, duri kristal yang mencuat, dan semburan yang memanjang searah gerak. Sebagian besar diwarnai dari script lewat `variable.color`, jadi satu partikel dipakai semua elemen.
- Tiap sihir punya fase charge di mulut (`CHARGE_TICKS` di config.js, 0,4 sampai 0,7 detik) dengan partikel dan suara khas elemennya, baru serangannya keluar. Ini juga jadi tanda bagi pemain untuk menghindar.
- Suara memakai suara vanilla yang dilapis (`SFX` di config.js), pitch diacak sedikit. Semua ID sudah dicek ada di `sound_definitions.json` vanilla. Tidak ada file suara baru.
- Efek peristiwa (putus, hampir tumbuh, tumbuh, bakar, inti terbuka, ultimate, mati) ada di `FX` di spells.js.

## Angka penyeimbang

Semua ada di `behavior_pack/scripts/config.js` (waktu tumbuh, cooldown, jarak pandang, warna). HP ada di file entity.

## Yang masih placeholder / belum pasti

- **Model dan tekstur** dibuat otomatis oleh `tools/gen_assets.py` (gaya kristal hitam-ungu, sekitar 390 kubus). Bagian menyala memakai material `entity_emissive_alpha`: piksel dengan alpha < 255 di tekstur akan menyala. Ganti dengan model Blockbench kalau sudah ada. Nama bone yang dipakai animasi: `neck0`..`neck10` (rantai ruas leher, tiap ruas anak ruas sebelumnya), `head`, `jaw` (kepala) dan `leg_*`, `knee_*`, `torso`, `spikes`, `tail*`, `stump_N`, `burnt_N` (tubuh). Kalau diganti model Blockbench, nama bone ini harus sama.
- **Sound** memakai sound vanilla yang ditumpuk.
- **Belum dites di game.** Kode lolos cek tipe dan semua JSON valid, tapi posisi seat, arah putaran kepala, dan ukuran partikel kemungkinan perlu disetel setelah dilihat langsung. Yang paling mungkin meleset: (1) kepala melayang terlalu tinggi/rendah dari leher, (2) kepala menoleh ke arah kebalikan (tinggal balik tanda `mineadd:yaw` di animasi), (3) potongan leher tidak tepat di bawah kepala.
