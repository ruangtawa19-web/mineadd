# Aturan gaya model & tekstur (Mineadd Studio)

Ringkasan dari [Minecraft Style Guide (wiki Blockbench)](https://www.blockbench.net/wiki/guides/minecraft-style-guide) dan tutorial pixel art komunitas. Aturan ini dipakai generator `web/js/gen/model.js` dan prompt Claude di web (`web/js/gen/style.js`).

## Proses kerja (wajib)
1. **Cari referensi dulu.** Untuk anatomi pakai hewan atau benda dunia nyata, misalnya sayap kelelawar atau kaki komodo. Untuk proporsi dan gaya pakai mob vanilla atau mod yang bagus, misalnya Ender Dragon, Warden, atau screenshot dari Zero di `ref-frames/`. Tulis apa yang diambil dari tiap referensi.
2. Siluet dan proporsi dulu, baru detail.
3. Warna dasar per material, lalu bayangan dan sorotan, lalu detail material.
4. Cek dari beberapa sisi: depan, samping, atas, bawah. Cek juga saat beranimasi.

## Model
- Pakai kubus sesedikit mungkin, tapi tetap mudah dikenali. Bentuk besar datang dari model, detail datang dari tekstur.
- 1 piksel tekstur = 1 unit model. Jangan ada mixel, yaitu kubus yang lebih kecil dari 1 piksel atau tekstur yang diregangkan.
- Bagian tipis (selaput, sirip, daun) dibuat sebagai bidang tebal 0 dengan piksel transparan, bukan tumpukan kubus.
- Jangan membuat lengkungan dari tangga kubus. Kubus yang dirotasi harus punya alasan jelas, misalnya sendi.
- Proporsi menentukan kesan: kepala besar terasa imut, badan dan lengan besar terasa kuat.

## Tekstur
- Palet terbatas per material: 1 warna tengah, 2 sampai 3 bayangan, dan 1 sampai 2 sorotan.
- Hue shifting: bayangan condong ke ungu atau biru, sorotan condong ke kuning. Jangan hanya menggelapkan warna.
- Cahaya datang dari kiri atas. Sisi atas dan depan lebih terang daripada sisi bawah dan belakang.
- Hindari:
  - noise acak per piksel,
  - banding (tangga gradasi tebal),
  - pillow shading (semua tepi digelapkan),
  - pancake shading,
  - dither yang berlebihan.
- Material harus terbaca jelas:
  - sisik berbentuk lengkung (pola "U" 4x4, baris berselang setengah sisik) dengan tepi gelap. Garis gelap lurus menerus + sambungan tegak = tembok bata, jangan,
  - perut reptil/naga: pelat melintang lebih terang dan hangat (counter-shading),
  - logam punya kilap tajam di tepi atas,
  - batu berupa gumpalan,
  - kulit memakai gradasi halus.
- Warna gelap tetap punya bayangan yang terbaca: bayangan paling gelap = 64% terang warna dasarnya, bukan hitam rata.
- Bagian yang menyala (material emissive) hanya dipakai di tempat yang masuk akal: mata, urat sihir, retakan lava.

## Variasi bentuk (supaya tidak "template")

Mob/NPC dengan model otomatis punya 7 ciri (badan, kepala, tanduk, telinga, punggung, ekor, ujung ekor), dengan daftar pilihan berbeda per template (TEMPLATE_SHAPES: hewan dapat moncong/telinga/ekor lebat, humanoid dapat ogre/kurcaci/tanduk iblis/cula, golem dapat gorila/menara, laba-laba kaki panjang/gemuk, terbang sayap lebar, slime pipih, kraken/tentakel gemuk). Untuk naga: bentuk badan (sedang/ramping/kekar/ular), kepala
(sedang/runcing/lebar/tumpul), tanduk (belakang/domba/banteng/rusa/mahkota/lurus), punggung
(duri/sirip/surai/lempeng), ujung ekor (sekop/gada/bilah/duri/sirip/runcing). Kosong = dipilih
tetap-acak dari ID (hash FNV + fmix32), jadi dua naga berbeda ID tidak kembar. Daftar ciri diambil
dari checklist desain naga (Dragon's Pen, "Designing a dragon", 2017): bentuk kepala & moncong,
jenis tanduk (domba, rusa, banteng, antelop), punggung (surai/duri/sirip), ujung ekor (duri, gada,
bilah, sekop, sirip). Semua kombinasi dicek 0 sisi sebidang (`/tmp` skrip, lihat tes).

Tips desain makhluk yang dipakai (CreativeBloq, "15 tips for better creature design"): siluet harus terbaca dari bentuk dasar, pecah garis luar dengan tonjolan/celah, pinjam ciri hewan nyata, ubah proporsi kepala/badan, tukar bahan/ciri untuk membedakan varian.
