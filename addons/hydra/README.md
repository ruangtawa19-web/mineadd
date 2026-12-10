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

## Preview tanpa Minecraft

`python3 tools/build_preview.py` membuat `dist/preview.html`. Buka di browser (butuh internet untuk memuat three.js). Model, tekstur, animasi, dan render controller dibaca dari `resource_pack/`, jadi yang terlihat sama dengan file yang dipakai game. Bisa diputar, dizoom, mode berjalan, dan tiap kepala bisa diputus, dibakar, atau disuruh merapal. Partikel dibaca dari `particles/*.json` asli dan sihir dimainkan ulang meniru `scripts/spells.js` (kalau spells.js diubah, salinan JS di `tools/preview_template.html` perlu ikut diubah). Suara tidak diputar di preview.

Model diubah lewat `tools/gen_assets.py` (posisi seat, leher, kepala, tubuh), lalu jalankan lagi `build_preview.py`.

## Efek visual dan suara

- Partikel dibuat oleh `tools/gen_particles.py` (18 partikel + sprite sheet `textures/particle/mineadd_hydra.png`). Sebagian besar diwarnai dari script lewat `variable.color`, jadi satu partikel dipakai semua elemen.
- Tiap sihir punya fase charge di mulut (`CHARGE_TICKS` di config.js, 0,4 sampai 0,7 detik) dengan partikel dan suara khas elemennya, baru serangannya keluar. Ini juga jadi tanda bagi pemain untuk menghindar.
- Suara memakai suara vanilla yang dilapis (`SFX` di config.js), pitch diacak sedikit. Semua ID sudah dicek ada di `sound_definitions.json` vanilla. Tidak ada file suara baru.
- Efek peristiwa (putus, hampir tumbuh, tumbuh, bakar, inti terbuka, ultimate, mati) ada di `FX` di spells.js.

## Angka penyeimbang

Semua ada di `behavior_pack/scripts/config.js` (waktu tumbuh, cooldown, jarak pandang, warna). HP ada di file entity.

## Yang masih placeholder / belum pasti

- **Model dan tekstur** dibuat otomatis oleh `tools/gen_assets.py` (gaya kristal hitam-ungu, sekitar 390 kubus). Bagian menyala memakai material `entity_emissive_alpha`: piksel dengan alpha < 255 di tekstur akan menyala. Ganti dengan model Blockbench kalau sudah ada. Nama bone yang dipakai animasi: `neck`, `head`, `jaw` (kepala; animasi `pose` memutar dan memanjangkan leher per elemen supaya menyambung ke tubuh) dan `leg_*`, `tail*`, `stump_N`, `burnt_N` (tubuh).
- **Sound** memakai sound vanilla yang ditumpuk.
- **Belum dites di game.** Kode lolos cek tipe dan semua JSON valid, tapi posisi seat, arah putaran kepala, dan ukuran partikel kemungkinan perlu disetel setelah dilihat langsung. Yang paling mungkin meleset: (1) kepala melayang terlalu tinggi/rendah dari leher, (2) kepala menoleh ke arah kebalikan (tinggal balik tanda `mineadd:yaw` di animasi), (3) potongan leher tidak tepat di bawah kepala.
