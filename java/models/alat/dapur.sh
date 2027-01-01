#!/bin/bash
# Memotret stasiun masak, layarnya, dan semua masakannya di game asli (sekitar 1,5 menit): /tmp/dapur-blok.jpg dan /tmp/dapur-layar.jpg.
# Ukurannya meniru layar Zero: 1920x991 dengan GUI scale 4 = 480x248. KECIL=1 memakai 854x480 dengan skala 2 = 427x240.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-dapur; mkdir -p build/autopilot-dapur
W=1920 H=991 S=4; [ -n "$KECIL" ] && W=854 H=480 S=2
printf "lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:$S\n" > build/autopilot-dapur/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 ${W}x${H}x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotDapur --args="--width $W --height $H" > /tmp/dapur.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong|Couldn't parse" /tmp/dapur.log | cut -c1-250
cd build/autopilot-dapur/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name in ("blok", "layar"):
	files = sorted(glob.glob(name + "*"))
	if files:
		first = Image.open(files[0])
		w = 960
		h = round(w * first.height / first.width)
		im = Image.new("RGB", (2 * w, -(-len(files) // 2) * h))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize((w, h)), (i % 2 * w, i // 2 * h))
		im.save(f"/tmp/dapur-{name}.jpg", quality=90)
P
