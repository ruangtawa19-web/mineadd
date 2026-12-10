# Mineadd: Tes Roda Sihir (Bedrock)

Add-on kecil untuk mengetes di HP, sebelum sistem sihir lengkap dibangun ulang:
1. roda sihir transparan (JSON UI di atas ActionForm),
2. auto target + kunci target,
3. kamera berputar halus ke target saat mengunci / merapal.

Matikan add-on Hydra saat tes: RP Hydra juga mengubah `ui/server_form.json` dan bisa bentrok.

## Kontrol
- Jongkok + ketuk tongkat: buka roda 10 slot (loadout). Ketuk slot = sihir aktif. Tengah = Atur: pilih slot, lalu elemen, lalu kelas (disimpan per pemain).
- Ketuk tongkat: rapal sihir aktif ke target.
- Pukul musuh pakai tongkat: kunci target (lingkaran kuning di kakinya). Tanpa kunci, target = musuh paling lurus di depan layar (kerucut 40°, 32 blok), lingkaran putih.
- `/scriptevent mineadd:roda` buka roda tanpa tongkat; `/scriptevent mineadd:roda polos` buka form yang sama tanpa JSON UI (pembanding).
- `/scriptevent mineadd:kamera off` / `on`: kamera ikut target.

## Build
```
npm install && npm run check        # cek tipe script
python3 tools/gen_ui.py             # tulis ui/server_form.json + tekstur UI
python3 tools/build_mcaddon.py      # -> dist/mineadd-tes-roda.mcaddon
```

## Kenapa server_form.json dibuat begini
Versi roda sebelumnya (addons/hydra) menyalin seluruh server_form.json vanilla lalu mengubahnya, dan tidak muncul di HP.
Di sini file vanilla TIDAK disalin: roda disisipkan ke `main_screen_content` lewat `modifications`, dan `long_form`
vanilla dibungkus lalu disembunyikan kalau judul form berisi penanda (`§1§0§r` roda 10 slot, `§1§8§r` roda elemen, `§1§6§r` roda kelas).
Tombol roda = anak `collection_panel` `form_buttons` dengan `collection_index`. Pola ini sama dengan yang dipakai
add-on komersial yang terbukti jalan di Bedrock stable (hanya polanya, tanpa kode/aset mereka).
