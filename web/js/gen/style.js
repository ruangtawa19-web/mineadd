// Aturan gaya modeling & texturing ala Minecraft (dirangkum dari Minecraft Style Guide di wiki Blockbench,
// https://www.blockbench.net/wiki/guides/minecraft-style-guide). Dipakai generator dan prompt Claude di web.
export const STYLE_RULES = [
  "SELALU mulai dari REFERENSI: sebut 1-2 acuan nyata (hewan/benda dunia nyata untuk anatomi, mob vanilla Minecraft untuk proporsi & gaya) dan apa yang diambil dari tiap acuan, sebelum menentukan bentuk/warna.",
  "Model: kubus sesedikit mungkin tapi tetap mudah dikenali; bentuk besar dari model, detail dari tekstur. 1 piksel tekstur = 1 unit model (tidak ada mixel). Bagian tipis (selaput, sirip, daun) = bidang tebal 0 + piksel transparan, bukan tumpukan kubus. Jangan bikin lengkung dari tangga kubus.",
  "Proporsi menentukan kesan: kepala besar = imut, badan & lengan besar = kuat, kaki panjang = lincah.",
  "Warna: palet terbatas per material (1 warna tengah + 2-3 bayangan + 1-2 sorotan). Bayangan geser hue ke ungu/biru, sorotan ke kuning (hue shifting), bukan cuma digelapkan.",
  "Cahaya dari kiri atas: sisi atas & depan lebih terang dari bawah & belakang. Hindari noise acak, banding, pillow shading (semua tepi digelapkan), pancake shading. Dither hanya untuk peralihan.",
  "Material harus jelas terbaca: sisik = lengkung bertepi gelap, logam = kilap tajam di tepi atas, batu = gumpalan, kulit/daging = gradasi halus. Bagian menyala hanya di tempat yang masuk akal (mata, urat sihir, retakan lava).",
].join("\n- ");
