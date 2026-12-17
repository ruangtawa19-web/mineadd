# Mineadd Visuals (resource pack, grafis biasa)

Resource pack untuk mode grafis **biasa (Simple/Fancy)**, bukan Vibrant Visuals.
Tidak memakai `pbr`, `raytraced`, GLSL, `.material.bin`, atau `texture_set`.

Status: **tahap 1 (dasar)**, BELUM diuji di HP.

## Cara build

```
python3 tools/generate.py <bedrock-samples>/resource_pack pack
cd pack && zip -qr ../mineadd-visuals.mcpack .
```

Semua tekstur dibuat oleh `tools/generate.py`. File bioma (`biomes/*.client_biome.json`) dan kabut
(`fogs/*.json`) disalin dari [Mojang/bedrock-samples](https://github.com/Mojang/bedrock-samples)
(versi 1.26.70.3), lalu hanya field yang perlu yang diubah. Pembagian kelompok bioma ada di
`tools/biome_groups.json`.

## Isi tahap 1

| Bagian | File | Yang diubah |
|---|---|---|
| Warna langit per bioma | `biomes/*.client_biome.json` | `minecraft:sky_color` |
| Warna & kejernihan air per bioma | `biomes/*.client_biome.json` | `minecraft:water_appearance` (`surface_color`, `surface_opacity`) |
| Kabut tipis per bioma | `fogs/*.json` | `distance.air` (baru) dan `distance.water` (warna + jarak pandang bawah air) |
| Animasi air | `textures/blocks/water_still_grey.png`, `water_flow_grey.png` | 32 frame, gelombang periodik |
| Palet rumput/daun | `textures/colormap/*.png` | hue dirapatkan ke satu hijau natural |
| Matahari, bulan, awan | `textures/environment/` | pixel art baru, ukuran tetap kecil seperti vanilla |

Yang **tidak** disentuh: Nether, End, gua (lush/dripstone/deep dark/ice/sulfur), pale garden,
dan dappled forest (format file-nya lebih baru dari 1.21.120).

Subpack (`ringan`, `sedang`, `maksimal`) sudah ada di manifest, tapi di tahap 1 isinya masih sama.

## Apa yang bisa, butuh behavior pack, atau mustahil

| Fitur | Resource pack saja | Butuh behavior pack | Mustahil (tanpa shader) |
|---|---|---|---|
| Warna langit per bioma | Ya (`sky_color`) | | Gradasi langit kustom, god rays |
| Kabut per bioma | Ya (`fogs`) | | Kabut volumetrik (itu fitur Vibrant Visuals) |
| Air jernih/toska + animasi | Ya | | Pantulan, ombak 3D |
| Rumput & daun satu palet | Ya (colormap) | | Daun/rumput bergoyang |
| Matahari & bulan | Ya (tekstur) | | Ukuran/posisi matahari |
| Awan | Pola awan saja | | Awan lembut/transparan (awan Bedrock tetap kotak 3D) |
| Partikel bawaan dipercantik | Ya (`particles/`, tekstur partikel) | | |
| Partikel suasana sekitar pemain | Mungkin, lewat entity pemain di sisi klien (rapuh, bisa bentrok add-on lain) | Lebih stabil lewat script | Batas global "maks 30 partikel" tidak bisa dipaksa; hanya batas per emitter |
| Item 3D di tangan | Ya (attachable) | | |
| Mob lebih detail | Ya (geometry + client entity, nama bone asli) | | |
| Model 3D untuk blok vanilla | | Hanya untuk blok kustom | Bentuk blok vanilla tidak bisa diganti; alternatifnya tekstur saja |

## Biaya performa (perkiraan, belum diukur)

| Fitur | Partikel | Kubus | Perkiraan dampak FPS |
|---|---|---|---|
| Langit, kabut, air, colormap | 0 | 0 | ~0% (hanya ganti warna/tekstur kecil) |
| Matahari/bulan/awan | 0 | 0 | ~0% (pola awan sama padatnya dengan vanilla) |

## Kalau FPS turun, matikan dulu (urutan)

1. (tahap 2+) partikel suasana
2. (tahap 4) mob detail
3. (tahap 3) item 3D
4. Setelan game: Awan Fancy -> mati
5. Pack ini sendiri hampir tidak menambah beban di tahap 1; kalau FPS turun di tahap 1, kemungkinan besar bukan dari pack ini.

## Belum diuji

- Semua hal di atas belum dites di game. Ditulis dari file vanilla dan dokumentasi resmi.
- `sky_color` di mode biasa: vanilla memakainya (pale garden, the end), tapi efeknya ke bioma lain belum dicek.
- Apakah file `client_biome` di resource pack menggantikan penuh atau menggabung file vanilla tidak
  dijelaskan dokumentasi, jadi file disalin utuh.
- Urutan fase bulan dan ukuran matahari di layar.
- Pilihan subpack (ikon gerigi) di Android.
