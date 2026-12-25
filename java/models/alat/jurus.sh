#!/bin/bash
# Potret Buku Jurus, tongkat legenda, dan semua bentuk jurus baru di game asli (sekitar 5 menit), lalu susun: /tmp/jurus-layar.jpg, /tmp/jurus-legenda.jpg, /tmp/jurus-bentuk-*.jpg.
# Ukurannya meniru layar Zero: 1920x991 dengan GUI scale 4 = 480x248. KECIL=1 memakai 854x480 dengan skala 2 = 427x240. PENDEK=1 = layar dan tangkis saja (1 menit).
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-jurus; mkdir -p build/autopilot-jurus
W=1920 H=991 S=4; [ -n "$KECIL" ] && W=854 H=480 S=2
printf "lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:$S\n" > build/autopilot-jurus/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 ${W}x${H}x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotJurus --args="--width $W --height $H" > /tmp/jurus.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong" /tmp/jurus.log | cut -c1-220
cd build/autopilot-jurus/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name, files, cols, w in (("layar", sorted(glob.glob("layar*")), 2, 960), ("legenda", sorted(glob.glob("legenda*")), 4, 480), *((f"bentuk-{i}", sorted(glob.glob("bentuk*"))[i * 16:i * 16 + 16], 4, 480) for i in range(4))):
	if files:
		first = Image.open(files[0])
		h = round(w * first.height / first.width)
		im = Image.new("RGB", (cols * w, -(-len(files) // cols) * h))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize((w, h)), (i % cols * w, i // cols * h))
		im.save(f"/tmp/jurus-{name}.jpg", quality=88)
P
