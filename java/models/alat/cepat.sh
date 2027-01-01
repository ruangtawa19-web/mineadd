#!/bin/bash
# Tekan tombol makan, minum ramuan, dan ganti senjata di game asli (sekitar 1 menit), lalu susun fotonya: /tmp/cepat.jpg.
# Ukurannya meniru layar Zero: 1920x991 dengan GUI scale 4 = 480x248. KECIL=1 memakai 854x480 dengan skala 2 = 427x240.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-cepat; mkdir -p build/autopilot-cepat
W=1920 H=991 S=4; [ -n "$KECIL" ] && W=854 H=480 S=2
printf "lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:$S\n" > build/autopilot-cepat/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 ${W}x${H}x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotCepat --args="--width $W --height $H" > /tmp/cepat.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong" /tmp/cepat.log | cut -c1-220
cd build/autopilot-cepat/screenshots && python3 - <<'P'
from PIL import Image
import glob
files = sorted(glob.glob("*.png"))
first = Image.open(files[0])
w, h = 960, round(960 * first.height / first.width)
im = Image.new("RGB", (2 * w, -(-len(files) // 2) * h))
for i, n in enumerate(files):
	im.paste(Image.open(n).convert("RGB").resize((w, h)), (i % 2 * w, i // 2 * h))
im.save("/tmp/cepat.jpg", quality=88)
P
