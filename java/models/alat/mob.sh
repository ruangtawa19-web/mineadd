#!/bin/bash
# Foto semua monster gua di game asli: /tmp/mob-<lantai>.jpg. Kolom: diam, serangan biasa, aba-aba jurus, jurusnya kena. GUA=13 hanya lantai 1 dan 3. MOB=hydra hanya monster khusus dungeon Hydra: /tmp/mob-9.jpg.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-gua; mkdir -p build/autopilot-gua
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\n' > build/autopilot-gua/options.txt
MOB=${MOB:-1} JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew runAutopilotGua --args="--width 1280 --height 720" > /tmp/mob.log 2>&1
grep -E "GAGAL|LULUS|error:|\[gua\] panggung" /tmp/mob.log | cut -c1-220
cd build/autopilot-gua/screenshots && python3 - <<'P'
from PIL import Image
import glob
for floor in "13689":
	files = sorted(glob.glob(f"mob-{floor}-*-*"))
	if files:
		im = Image.new("RGB", (4 * 480, -(-len(files) // 4) * 270))
		for i, n in enumerate(files):
			im.paste(Image.open(n).convert("RGB").resize((480, 270)), (i % 4 * 480, i // 4 * 270))
		im.save(f"/tmp/mob-{floor}.jpg", quality=86)
P
