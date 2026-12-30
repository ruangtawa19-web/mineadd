#!/bin/bash
# Dari menu utama, pilih gaya inventori, masuk dunia, sampai mencoba semua kotak di tiga gaya inventori dengan klik sungguhan (sekitar 2 menit).
# Foto: build/autopilot-menu/screenshots, susunannya /tmp/menu.jpg. Ukurannya layar Zero, 1920x991 skala 4. KECIL=1: 854x480 skala 2 = 427x240. SEMPIT=1: 1024x768 skala 3.
cd "$(dirname "$0")/../.."; D=build/autopilot-menu; rm -rf $D; mkdir -p $D
W=1920 H=991 S=4; [ -n "$KECIL" ] && W=854 H=480 S=2; [ -n "$SEMPIT" ] && W=1024 H=768 S=3
printf "lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:$S\n" > $D/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 ${W}x${H}x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotMenu --args="--width $W --height $H --username Mineadd" > /tmp/menu.log 2>&1
grep -E "GAGAL|LULUS|error:|Exception|Missing|Unable to (load|bake)|went wrong" /tmp/menu.log | cut -c1-220
cd $D/screenshots && python3 - <<'P'
from PIL import Image
import glob
files = sorted(glob.glob("*.png"))
first = Image.open(files[0])
w, h = 960, round(960 * first.height / first.width)
im = Image.new("RGB", (2 * w, -(-len(files) // 2) * h))
for i, n in enumerate(files):
	im.paste(Image.open(n).convert("RGB").resize((w, h)), (i % 2 * w, i // 2 * h))
im.save("/tmp/menu.jpg", quality=88)
P
