#!/bin/bash
# Datangi beberapa lantai dungeon Hydra di game asli, lalu susun fotonya: /tmp/hydra-<n>.jpg, tiga foto per baris.
# LANTAI="1 100" hanya memotret lantai itu. BAHAYA=1 menambah foto bahaya zona. GERBANG=1 hanya mencari dan mencoba gerbangnya di dunia biasa.
# BOS="10 20" hanya memotret bos lantai itu: /tmp/hydra-bos-<lantai>.jpg, enam foto tiap jurus. LEVEL=100 mencobanya sebagai pemain level itu.
# PETA="1 10" memotret peta kecil dan peta penuh di lantai itu.
# POTRET="10 20" memotret bos lantai itu dari dekat.
# SARANG="10 20" memotret arena bos lantai itu tanpa bosnya.
# KRITIS=1 memotret angka pukulan biasa dan critical.
# PINTU="10 100" hanya memotret gerbang ruang bos lantai itu, tertutup dan terbuka.
cd "$(dirname "$0")/../.."; rm -rf build/autopilot-hydra; mkdir -p build/autopilot-hydra
printf 'lang:id_id\nonboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nguiScale:2\n' > build/autopilot-hydra/options.txt
JAVA_HOME=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64} LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a -s "-screen 0 1280x720x24" \
	./gradlew runAutopilotHydra --args="--width 1280 --height 720" > /tmp/hydra.log 2>&1
grep -E "GAGAL|LULUS|error:|ReportedException|\[hydra\] terjun|Can't keep up" /tmp/hydra.log | cut -c1-220
cd build/autopilot-hydra/screenshots && python3 - <<'P'
from PIL import Image
import glob
files = sorted(glob.glob("hydra-*-[123].png"))
for page in range(0, len(files), 12):
	part = files[page:page + 12]
	im = Image.new("RGB", (3 * 640, -(-len(part) // 3) * 360))
	for i, n in enumerate(part):
		im.paste(Image.open(n).convert("RGB").resize((640, 360)), (i % 3 * 640, i // 3 * 360))
	im.save(f"/tmp/hydra-{page // 12 + 1}.jpg", quality=86)
for floor in sorted({n[4:7] for n in glob.glob("bos-*.png")}):
	files = sorted(glob.glob(f"bos-{floor}-*"))
	rows = sorted({n.rsplit("-", 1)[0] for n in files})
	im = Image.new("RGB", (6 * 426, len(rows) * 240))
	for n in files:
		im.paste(Image.open(n).convert("RGB").resize((426, 240)), (int(n[-5]) * 426, rows.index(n.rsplit("-", 1)[0]) * 240))
	im.save(f"/tmp/hydra-bos-{floor}.jpg", quality=86)
P
