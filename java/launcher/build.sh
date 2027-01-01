#!/usr/bin/env bash
# Membuat Mineadd.exe untuk Windows 10/11 (memakai .NET Framework 4.8 bawaan Windows).
# Tampilannya halaman web di folder ui, dibuka dengan WebView2 (sudah ada di Windows 11 dan hampir semua Windows 10).
# UJI=1 membuat versi uji coba: folder game, profil, dan pintasannya terpisah, tanpa pembaruan otomatis.
# Butuh: mono-mcs, mono-runtime, unzip, python3 dengan Pillow, dan jar dari ./gradlew build
set -euo pipefail
cd "$(dirname "$0")/.."
prop() { sed -n "s/^$1=//p" gradle.properties; }
mc=$(prop minecraft_version) loader=$(prop loader_version) api=$(prop fabric_api_version)
out=build/launcher
rm -rf "$out" && mkdir -p "$out"

mod="mineadd-fabric-$mc-$(prop version).jar"
cp "build/libs/$mod" "$out/"
curl -fsS "https://meta.fabricmc.net/v2/versions/loader/$mc/$loader/profile/json" -o "$out/fabric.json"
curl -fsS "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$api/fabric-api-$api.jar" -o "$out/fabric-api-$api.jar"
webview=1.0.4402.50
curl -fsS "https://api.nuget.org/v3-flatcontainer/microsoft.web.webview2/$webview/microsoft.web.webview2.$webview.nupkg" -o "$out/webview.zip"
echo "ce932a5fc2e49a050839434eec3d31f8ff0b7cb8e2ffcc79cb541b256f4b1f2b  $out/webview.zip" | sha256sum -c --quiet
unzip -qoj "$out/webview.zip" 'lib/net462/Microsoft.Web.WebView2.Core.dll' 'lib/net462/Microsoft.Web.WebView2.WinForms.dll' LICENSE.txt -d "$out"
for cpu in x64 x86; do unzip -p "$out/webview.zip" "runtimes/win-$cpu/native/WebView2Loader.dll" > "$out/WebView2Loader.$cpu.dll"; done
# Pustaka acuan .NET Framework asli. Pustaka mono punya method tambahan yang tidak ada di Windows,
# jadi tanpa ini programnya bisa berhasil dibuat tapi gagal dijalankan.
net=1.0.3
curl -fsS "https://api.nuget.org/v3-flatcontainer/microsoft.netframework.referenceassemblies.net48/$net/microsoft.netframework.referenceassemblies.net48.$net.nupkg" -o "$out/net48.zip"
echo "8a7e348538e7eb91351696911689f49e3d4f63f8bab517432bbe159b8b1104a2  $out/net48.zip" | sha256sum -c --quiet
unzip -qoj "$out/net48.zip" 'build/.NETFramework/v4.8/*.dll' -x '*/Facades/*' -d "$out/net48"
cp launcher/ui/* "$out/"
# Halaman Buat adalah Mineadd Studio (folder web di repo ini).
(cd ../web && zip -qr "$OLDPWD/$out/studio.zip" index.html style.css js vendor)
python3 - "$out" <<'PY'
import sys
from PIL import Image
icon = Image.open("src/main/resources/assets/mineadd/icon.png").convert("RGBA")
icon.resize((128, 128), Image.NEAREST).save(sys.argv[1] + "/icon.png")
icon.resize((256, 256), Image.NEAREST).save(sys.argv[1] + "/icon.ico", sizes=[(16, 16), (32, 32), (48, 48), (256, 256)])
PY

cd "$out"
args=(-langversion:5 -optimize -nostdlib -lib:net48 -r:mscorlib,System,System.Core,System.Web.Extensions,System.IO.Compression,System.IO.Compression.FileSystem,Microsoft.CSharp,Microsoft.VisualBasic)
if [ -n "${UJI:-}" ]; then
	args+=(-define:UJI)
	sed -i 's#<span>Mineadd</span>#<span>Mineadd Uji</span>#' index.html
	python3 - <<'PY'
import json
notes = json.load(open("notes.json"))
notes.insert(0, {"title": "Versi uji coba", "points": ["HUD baru: panel kristal, hotbar, bar XP, dan ikon makanan. Meteran haus menyusul", "Menu utama dan layar pilih dunia baru, dengan tiga gaya inventori yang dipilih sebelum masuk dunia. Bisa diganti dari inventori dan menu jeda", "Prolog langsung mulai di world baru mode bertahan hidup, dari ajakan di desa sampai kerajaan. Untuk melewati: jongkok lalu klik kanan dua kali dengan Tongkat Pemula. Di world lama: jongkok + klik kanan", "Buku Jurus di tombol U: skill untuk tiap jenis senjata dan spell tiap elemen. Rank naik dari D sampai SSS kalau dipakai melawan musuh sepadan", "Tangkis: klik kanan dengan senjata jarak dekat tepat sebelum kena. Musuh yang rank-nya di atas senjatamu membuat senjata cepat rusak", "Meja Racik Mega 5x5, Meja Racik Agung 7x7, dan Tungku Paduan Arkana untuk ingot campuran", "Stasiun masak 3x3 dengan slot alat, bisa dinaikkan sampai level 10", "Peta (M) sekarang juga ada di gua prolog", "Nyawa bos dungeon mengikuti kekuatanmu, paling banyak tiga kali lipat", "Sarang khusus untuk tiap bos dungeon, empat bos baru yang lebih seram, dan critical hit saat kelemahan musuh terbuka", "H makan, N Ramuan Darah, Y Ramuan Mana langsung dari tas. Tombol di bawah Esc ganti senjata", "51 lagu latar, medieval dan tenang bergantian di alam, bisa dimatikan di layar J", "Lingkaran sihir untuk tiap elemen dan enam suara baru", "Mitril di dinding dungeon mulai lantai 31, tambang dengan beliung berlian", "Nether dan End ditutup. Bahannya sekarang dari monster, peti dungeon, dan resep", "Tungku Lebur (bata, tungku, batu halus): dua logam mentah dan satu arang jadi satu batang. Tungku biasa tidak lagi membuat batang besi, emas, dan tembaga dari logam mentah", "Enam logam langka, masing-masing hanya ada di satu tempat. Keterangannya ada di benda mentahnya", "Level pemain 1 sampai 100 dari mengalahkan monster. Monster dari spawner tidak dihitung", "Suara dan kilat baru untuk tiap elemen sihir", "Tidak ada cooldown lagi: senjata memakai energi, sihir memakai mana", "Kombo enam pukulan. Pukulan ketiga dan keenam ikut arah jalan: diam meledak, maju menembus, samping menyapu. Skill bisa disambung di tengahnya", "Skill langsung: ketuk huruf W A S D bersamaan tanpa menahan Alt. Z dan G menghindar, J memilih skill", "Buat world baru dengan perintah (cheat) menyala", "Peta ada di kiri atas, M membuka peta penuh, panah emas menunjuk ruang bos", "Ketik /jurang 1 untuk masuk, /jurang 10 untuk loncat ke lantai 10, /jurang keluar untuk pulang", "Terpisah dari Mineadd biasa: world lamamu tidak muncul dan tidak disentuh"]})
json.dump(notes, open("notes.json", "w"), ensure_ascii=False)
PY
fi
for f in "$mod" "fabric-api-$api.jar" fabric.json icon.png; do args+=("-resource:$f,$f"); done
mcs "${args[@]}" -out:Tests.exe ../../launcher/{Core,Library,Net,Tests}.cs
mono Tests.exe ../../src/gametest/studio/tes-studio.zip
cp LICENSE.txt lisensi-webview2.txt
for f in lisensi-webview2.txt index.html style.css app.js browse.js library.js model.js notes.json hero.jpg studio.zip Microsoft.Web.WebView2.{Core,WinForms}.dll WebView2Loader.{x64,x86}.dll; do args+=("-resource:$f,$f"); done
mcs "${args[@]}" -target:winexe -win32icon:icon.ico -r:System.Drawing,System.Windows.Forms,Microsoft.Web.WebView2.Core.dll,Microsoft.Web.WebView2.WinForms.dll -out:Mineadd.exe ../../launcher/{Core,Library,Net,Window}.cs
ls -l Mineadd.exe
