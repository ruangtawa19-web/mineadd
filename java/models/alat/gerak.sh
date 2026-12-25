#!/bin/bash
# Foto semua gerakan pemain ke /tmp/gerak-N.jpg, satu baris per gerakan. GERAK='sword.*' untuk sebagian.
cd "$(dirname "$0")/../.."
MINEADD_KATALOG=gerak bash models/alat/autopilot.sh 2>/dev/null | grep -E "GAGAL|LULUS|error:"
python3 - <<'P'
from PIL import Image, ImageDraw
import glob, itertools
files = sorted(glob.glob("build/autopilot/screenshots/gerak-*.png"))
rows = [(k, list(g)) for k, g in itertools.groupby(files, lambda n: n.split("/")[-1][6:-7])]
for page in range(0, len(rows), 12):
	part = rows[page:page + 12]
	im = Image.new("RGB", (6 * 300, len(part) * 230))
	for r, (name, shots) in enumerate(part):
		for c, n in enumerate(shots[:6]):
			a = Image.open(n).convert("RGB")
			w, h = a.size
			im.paste(a.crop((w // 2 - h * 65 // 100, 0, w // 2 + h * 65 // 100, h)).resize((300, 230)), (c * 300, r * 230))
		ImageDraw.Draw(im).text((4, r * 230 + 4), name, fill=(255, 220, 90))
	im.save(f"/tmp/gerak-{page // 12}.jpg", quality=85)
P
