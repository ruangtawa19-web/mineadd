#!/bin/bash
# Potret semua jurus Gravewarden di game asli, satu lembar tiap jurus: /tmp/bos-<jurus>.jpg (foto tiap 4 tick).
# JURUS=LEAP,SPIN hanya memotret jurus itu.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-bos; mkdir -p build/autopilot-bos
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\n' > build/autopilot-bos/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 960x540x24" \
	./gradlew runAutopilotBos --args="--width 960 --height 540" > /tmp/bos.log 2>&1
grep -E "GAGAL|LULUS|error:|Can't keep up" /tmp/bos.log | cut -c1-200
cd build/autopilot-bos/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name in sorted({n.rsplit("-", 1)[0] for n in glob.glob("*.png")}):
	files = sorted(glob.glob(name + "-*"))
	im = Image.new("RGB", (6 * 480, -(-len(files) // 6) * 270))
	for i, n in enumerate(files):
		im.paste(Image.open(n).convert("RGB").resize((480, 270)), (i % 6 * 480, i // 6 * 270))
	im.save(f"/tmp/bos-{name}.jpg", quality=86)
P
