#!/usr/bin/env bash
# Membuat Mineadd.exe untuk Windows 10/11 (memakai .NET Framework 4.8 bawaan Windows).
# Tampilannya halaman web di folder ui, dibuka dengan WebView2 (sudah ada di Windows 11 dan hampir semua Windows 10).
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
cp launcher/ui/* "$out/"
python3 - "$out" <<'PY'
import sys
from PIL import Image
icon = Image.open("src/main/resources/assets/mineadd/icon.png").convert("RGBA")
icon.resize((128, 128), Image.NEAREST).save(sys.argv[1] + "/icon.png")
icon.resize((256, 256), Image.NEAREST).save(sys.argv[1] + "/icon.ico", sizes=[(16, 16), (32, 32), (48, 48), (256, 256)])
PY

cd "$out"
args=(-langversion:5 -optimize -r:System.Web.Extensions,System.IO.Compression,System.IO.Compression.FileSystem,Microsoft.CSharp)
for f in "$mod" "fabric-api-$api.jar" fabric.json icon.png; do args+=("-resource:$f,$f"); done
mcs "${args[@]}" -out:Tests.exe ../../launcher/Core.cs ../../launcher/Tests.cs
mono Tests.exe ../../src/gametest/studio/tes-studio.zip
cp LICENSE.txt lisensi-webview2.txt
for f in lisensi-webview2.txt index.html style.css app.js model.js hero.jpg Microsoft.Web.WebView2.{Core,WinForms}.dll WebView2Loader.{x64,x86}.dll; do args+=("-resource:$f,$f"); done
mcs "${args[@]}" -target:winexe -win32icon:icon.ico -r:System.Drawing,System.Windows.Forms,Microsoft.Web.WebView2.Core.dll,Microsoft.Web.WebView2.WinForms.dll -out:Mineadd.exe ../../launcher/Core.cs ../../launcher/Window.cs
ls -l Mineadd.exe
