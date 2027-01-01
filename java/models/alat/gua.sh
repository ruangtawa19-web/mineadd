#!/bin/bash
# Turuni semua lantai gua di game asli, lalu susun fotonya: /tmp/gua-<lantai>.jpg dan /tmp/lahir.jpg.
# GUA=13 hanya memotret lantai 1 dan 3. LERENG=1 hanya berjalan kaki dari lantai 1 ke lantai 2.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-gua; mkdir -p build/autopilot-gua
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\n' > build/autopilot-gua/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew runAutopilotGua --args="--width 1280 --height 720" > /tmp/gua.log 2>&1
grep -E "GAGAL|LULUS|error:|\[gua\] (semua|Gua)|Can't keep up|Gua .* siap" /tmp/gua.log | cut -c1-220
cd build/autopilot-gua/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name in [f"gua-{n}" for n in range(1, 9)] + ["lahir"]:
	files = sorted(glob.glob(name + "-*"))
	if files:
		im = Image.new("RGB", (3 * 640, -(-len(files) // 3) * 360))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize((640, 360)), (i % 3 * 640, i // 3 * 360))
		im.save(f"/tmp/{name}.jpg", quality=86)
P
