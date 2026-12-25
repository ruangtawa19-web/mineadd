#!/bin/bash
# Memakai meja racik 5x5, 7x7, dan Tungku Paduan Arkana lewat klik, lalu memotretnya: /tmp/matriks-{ruang,mega,master,alloy,senjata}.jpg.
cd "$(dirname "$0")/../.."; dir=build/autopilot-matriks; rm -rf $dir; mkdir -p $dir
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:3\n' > $dir/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotMatriks --args="--width 1280 --height 720" > /tmp/matriks.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong|Couldn't parse|Parsing error" /tmp/matriks.log | cut -c1-330
cd $dir/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name, files, cols, w in (("ruang", "[rt]*", 1, 1280), ("mega", "mega*", 2, 1280), ("master", "master*", 1, 1280), ("alloy", "alloy*", 1, 1280), ("senjata", "senjata*", 4, 640)):
	files = sorted(glob.glob(files + ".png"))
	if files:
		h = w * 9 // 16
		im = Image.new("RGB", (cols * w, -(-len(files) // cols) * h))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize((w, h)), (i % cols * w, i // cols * h))
		im.save(f"/tmp/matriks-{name}.jpg", quality=88)
P
