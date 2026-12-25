#!/bin/bash
# Mencari bijih langka di dunia biasa, menghitungnya per chunk, lalu memotret bijih, Tungku Lebur, dan alatnya: /tmp/logam-bijih.jpg, -tungku, -layar, -mata.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-logam; mkdir -p build/autopilot-logam
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:3\n' > build/autopilot-logam/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotLogam --args="--width 1280 --height 720" > /tmp/logam.log 2>&1
grep -E "GAGAL|LULUS|error:|\[logam\] [a-z]+:|Missing|Unable to (load|bake)|went wrong|Couldn't parse" /tmp/logam.log | cut -c1-330
cd build/autopilot-logam/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name, files, cols in (("bijih", "bijih-*", 3), ("tungku", "[rt]u*", 2), ("layar", "[lt]a*", 2), ("mata", "mata-*", 4)):
	files = sorted(glob.glob(files))
	if files:
		w = 1280 if name == "layar" else 640
		h = w * 9 // 16
		im = Image.new("RGB", (cols * w, -(-len(files) // cols) * h))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize((w, h)), (i % cols * w, i // cols * h))
		im.save(f"/tmp/logam-{name}.jpg", quality=88)
P
