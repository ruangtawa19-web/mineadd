#!/usr/bin/env bash
# Membuat Mineadd.exe untuk Windows 10/11 (memakai .NET Framework 4.8 bawaan Windows).
# Butuh: mono-mcs, mono-runtime, python3 dengan Pillow, dan jar dari ./gradlew build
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
mcs "${args[@]}" -target:winexe -win32icon:icon.ico -r:System.Drawing,System.Windows.Forms -out:Mineadd.exe ../../launcher/Core.cs ../../launcher/Window.cs
ls -l Mineadd.exe
