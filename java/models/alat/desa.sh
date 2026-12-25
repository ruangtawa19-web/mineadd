#!/bin/bash
# Potret desa awal, desa pertama, dan kerajaan di game asli, lalu putar penutup prolog: /tmp/desa-<bagian>.jpg.
# DESA=adkcpq memilih bagiannya (a desa awal, d desa pertama, k kerajaan, c cek dunia, p penutup, q keluar di tengah penutup). JARAK=8 jarak pandang dalam chunk.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-desa; mkdir -p build/autopilot-desa
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\n' > build/autopilot-desa/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew runAutopilotDesa --args="--width 1280 --height 720" > /tmp/desa.log 2>&1
grep -E "GAGAL|LULUS|error:|Exception|ms per frame|Can't keep up|FAILURE" /tmp/desa.log | cut -c1-220
cd build/autopilot-desa/screenshots && python3 - <<'P'
from PIL import Image
import glob
for part in ("awal", "desa", "raja", "penutup"):
	files = sorted(glob.glob(part + "-*.png"))
	if files:
		cols, size = (4, (480, 270)) if part == "penutup" else (2, (960, 540))
		im = Image.new("RGB", (cols * size[0], -(-len(files) // cols) * size[1]))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize(size), (i % cols * size[0], i // cols * size[1]))
		im.save(f"/tmp/desa-{part}.jpg", quality=86)
P
