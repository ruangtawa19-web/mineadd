#!/bin/bash
# Coba layar Grimoire di game asli dengan klik dan seret (sekitar 1 menit), lalu susun fotonya: /tmp/grimoire-layar.jpg.
# Ukurannya meniru layar Zero: 1920x991 dengan GUI scale 4 = 480x248. KECIL=1 memakai 854x480 dengan skala 2 = 427x240.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-grimoire; mkdir -p build/autopilot-grimoire
W=1920 H=991 S=4; [ -n "$KECIL" ] && W=854 H=480 S=2
printf "lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:$S\n" > build/autopilot-grimoire/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 ${W}x${H}x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotGrimoire --args="--width $W --height $H" > /tmp/grimoire.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong" /tmp/grimoire.log | cut -c1-220
cd build/autopilot-grimoire/screenshots && python3 - <<'P'
from PIL import Image
import glob
files = sorted(glob.glob("*.png"))
if files:
	first = Image.open(files[0])
	h = round(960 * first.height / first.width)
	im = Image.new("RGB", (1920, -(-len(files) // 2) * h))
	for i, n in enumerate(files):
		im.paste(Image.open(n).convert("RGB").resize((960, h)), (i % 2 * 960, i // 2 * h))
	im.save("/tmp/grimoire-layar.jpg", quality=88)
P
