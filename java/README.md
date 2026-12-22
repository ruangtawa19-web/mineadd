# Mineadd (mod Java)

Mod Fabric untuk **Minecraft Java 1.21.1**. Tahap 1: prolog dungeon.

- **Tongkat Pemula**: klik kanan menembak Bola Arkana. Jongkok + klik kanan masuk ke dungeon, ulangi dua kali untuk keluar.
- **Dungeon** di dimensi sendiri, jadi world kamu tidak tertimpa. Monster datang tiap 2 menit, maksimal 18 hidup.
- **Aria** ikut bertarung. Kalau tumbang, dia kembali setelah 30 detik.
- **Gravewarden** (minibos): saat HP-nya setengah, Aria memakai ultimate "Hujan Bintang Arkana" dengan kamera sinematik.
- Ruang harta terbuka setelah Gravewarden kalah.

Model Aria dan Gravewarden masih sementara (model pemain).

## Pasang

Butuh Fabric Loader dan [Fabric API](https://modrinth.com/mod/fabric-api) untuk 1.21.1, Java 21. Taruh `mineadd-fabric-1.21.1-*.jar` dan Fabric API di folder `mods`.

Ambil tongkat dari tab Combat di Creative, `/give @s mineadd:wand_beginner`, atau rakit dari 1 Amethyst Shard di atas 2 Stick.

## Pengembangan

| Perintah | Fungsi |
|---|---|
| `./gradlew build` | Jar ada di `build/libs/` |
| `./gradlew runClient` | Buka game dengan mod |
| `./gradlew runGametest` | Tes logika di server |
| `./gradlew runAutopilot` | Memainkan prolog sendiri dan mengambil screenshot |

Angka yang sering diubah (damage, jarak, jeda) ada di `Balance.java`. GitHub Actions menjalankan build dan kedua tes itu di setiap pull request.
