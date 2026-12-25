#!/bin/bash
# Mainkan prolog tanpa layar (sekitar 2,5 menit), lalu susun fotonya: /tmp/boss.jpg, /tmp/skill.jpg, dan /tmp/ult.jpg (satu kolom per ultimate).
cd "$(dirname "$0")/../.."; rm -rf build/autopilot; mkdir -p build/autopilot
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:movement\nguiScale:3\n' > build/autopilot/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1440x744x24" \
	./gradlew runAutopilot --args="--width 1440 --height 744" > /tmp/ap.log 2>&1
grep -E "GAGAL|LULUS|error:" /tmp/ap.log | cut -c1-200
cd build/autopilot/screenshots && python3 - <<'P'
from PIL import Image
import glob, re
def sheet(files, cols, size, out, down=False):
	rows = -(-len(files) // cols)
	im = Image.new("RGB", (cols * size[0], rows * size[1]))
	for i, n in enumerate(files):
		c, r = (i // rows, i % rows) if down else (i % cols, i // cols)
		im.paste(Image.open(n).convert("RGB").resize(size), (c * size[0], r * size[1]))
	im.save(out, quality=86)
sheet(sorted(glob.glob("03-*"), key=lambda n: int(re.findall(r"-(\d+)\.", n)[0]))[:12], 3, (640, 360), "/tmp/boss.jpg")
sheet(sorted(glob.glob("021-*")), 3, (640, 330), "/tmp/skill.jpg")
ult = sorted(glob.glob("04-*"))
sheet(ult, max(1, len({n[:13] for n in ult})), (490, 276), "/tmp/ult.jpg", True)
P
# MINEADD_PANORAMA=1: sekalian perbarui latar menu utama
python3 - <<'P'
from PIL import Image, ImageEnhance
import os, pathlib
here = pathlib.Path("panorama_0.png")
if here.exists() and os.environ.get("MINEADD_PANORAMA"):
	out = pathlib.Path("../../../src/main/resources/assets/minecraft/textures/gui/title/background")
	out.mkdir(parents=True, exist_ok=True)
	for i in range(6):
		ImageEnhance.Brightness(Image.open(f"panorama_{i}.png").convert("RGB")).enhance(1.35).quantize(128, dither=0).save(out / f"panorama_{i}.png")
import glob
files = sorted(glob.glob("025-*"))
if files:
	im = Image.new("RGB", (3 * 640, -(-len(files) // 3) * 360))
	for i, n in enumerate(files):
		im.paste(Image.open(n).convert("RGB").resize((640, 360)), (i % 3 * 640, i // 3 * 360))
	im.save("/tmp/muncul.jpg", quality=88)
P
