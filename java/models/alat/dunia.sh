#!/bin/bash
# Keliling dunia biasa di game asli memakai semua contoh dari halaman Buat, lalu susun fotonya:
# /tmp/bioma.jpg, /tmp/struktur.jpg, /tmp/ore.jpg, /tmp/skill.jpg. Butuh Node 22.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-dunia; mkdir -p build/autopilot-dunia/mineadd-studio
node ../web/tools/java.mjs contoh build/autopilot-dunia/mineadd-studio/contoh.zip 2> /dev/null || exit 1
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\nhideGUI:true\n' > build/autopilot-dunia/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew runAutopilotDunia --args="--width 1280 --height 720" > /tmp/dunia.log 2>&1
grep -E "GAGAL|LULUS|error:|\[dunia\]" /tmp/dunia.log | cut -c1-220
cd build/autopilot-dunia/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name in ("bioma", "struktur", "ore", "skill"):
	files = sorted(glob.glob(name + "-*"))
	if files:
		cols = 3
		im = Image.new("RGB", (cols * 640, -(-len(files) // cols) * 360))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize((640, 360)), (i % cols * 640, i // cols * 360))
		im.save(f"/tmp/{name}.jpg", quality=86)
P
