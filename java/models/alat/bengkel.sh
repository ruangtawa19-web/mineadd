#!/bin/bash
# Foto Tungku Lanjutan dan blok bengkel lain di game asli (sekitar 1 menit): /tmp/bengkel-layar.jpg.
# Ukurannya meniru layar Zero: 1920x991 dengan GUI scale 4 = 480x248. KECIL=1 memakai 854x480 dengan skala 2 = 427x240.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-bengkel; mkdir -p build/autopilot-bengkel
W=1920 H=991 S=4; [ -n "$KECIL" ] && W=854 H=480 S=2
printf "lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:$S\n" > build/autopilot-bengkel/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 ${W}x${H}x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotBengkel --args="--width $W --height $H" > /tmp/bengkel.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong" /tmp/bengkel.log | cut -c1-220
cd build/autopilot-bengkel/screenshots && python3 - <<'P'
from PIL import Image
import glob
files = sorted(glob.glob("*.png"))
if files:
	first = Image.open(files[0])
	h = round(960 * first.height / first.width)
	im = Image.new("RGB", (1920, -(-len(files) // 2) * h))
	for i, n in enumerate(files):
		im.paste(Image.open(n).convert("RGB").resize((960, h)), (i % 2 * 960, i // 2 * h))
	im.save("/tmp/bengkel-layar.jpg", quality=88)
P
