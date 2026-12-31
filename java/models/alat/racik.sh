#!/bin/bash
# Potret meja racik, layarnya, dan semua bentuk racikan di game asli (sekitar 2 menit), lalu susun: /tmp/racik-layar.jpg dan /tmp/racik-bentuk.jpg.
# SIHIR=1: hanya serangan biasa Tongkat Pemula dengan enam elemen (sekitar 1 menit), ke /tmp/racik-sihir.jpg.
# Ukurannya meniru layar Zero: 1920x991 dengan GUI scale 4 = 480x248. KECIL=1 memakai 854x480 dengan skala 2 = 427x240.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-racik; mkdir -p build/autopilot-racik
W=1920 H=991 S=4; [ -n "$KECIL" ] && W=854 H=480 S=2
printf "lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:$S\n" > build/autopilot-racik/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 ${W}x${H}x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotRacik --args="--width $W --height $H" > /tmp/racik.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong" /tmp/racik.log | cut -c1-220
cd build/autopilot-racik/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name, files, cols, w in (("layar", sorted(glob.glob("meja*") + glob.glob("layar*") + glob.glob("baris*")), 2, 960), ("bentuk", sorted(glob.glob("bentuk*")), 4, 480), ("sihir", sorted(glob.glob("sihir*")), 4, 480)):
	if files:
		first = Image.open(files[0])
		h = round(w * first.height / first.width)
		im = Image.new("RGB", (cols * w, -(-len(files) // cols) * h))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize((w, h)), (i % cols * w, i // cols * h))
		im.save(f"/tmp/racik-{name}.jpg", quality=88)
P
