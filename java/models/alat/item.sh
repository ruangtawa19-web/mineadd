#!/bin/bash
# Potret semua perlengkapan di game asli (sekitar 1,5 menit), lalu susun: /tmp/item-zirah.jpg, -samping, -gelap, -mata, -sihir, -perisai, -tas, -panci. PANCI=1 hanya memotret panci masak.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-item; mkdir -p build/autopilot-item
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:3\n' > build/autopilot-item/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew $GRADLE_TAMBAHAN runAutopilotItem --args="--width 1280 --height 720" > /tmp/item.log 2>&1
grep -E "GAGAL|LULUS|error:|Missing|Unable to (load|bake)|went wrong" /tmp/item.log | grep -iE "mineadd|item|went" | cut -c1-220
cd build/autopilot-item/screenshots && python3 - <<'P'
from PIL import Image
import glob
for name, cols in (("zirah", 3), ("samping", 5), ("gelap", 5), ("mata", 5), ("sihir", 2), ("perisai", 2), ("tas", 2), ("panci", 2)):
	files = sorted(glob.glob(name + "*"))
	if files:
		# Potong ke tengah untuk potret tokoh, utuh untuk yang lain
		box = (400, 0, 1000, 720) if name == "zirah" else (240, 0, 1040, 720) if name in ("samping", "gelap") else (0, 0, 1280, 720)
		w = 800 if name in ("tas", "panci") else 480
		h = round(w * 720 / (box[2] - box[0]))
		im = Image.new("RGB", (cols * w, -(-len(files) // cols) * h))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").crop(box).resize((w, h)), (i % cols * w, i // cols * h))
		im.save(f"/tmp/item-{name}.jpg", quality=88)
P
