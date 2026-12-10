"""Preview roda sihir (tanpa Hydra): dist/spell_ui_preview.html.

Memakai openSpellUI() ASLI dari behavior_pack/scripts/player_magic.js (dibundel esbuild), lalu
menggambar form-nya meniru resource_pack/ui/server_form.json (ukuran dalam piksel GUI yang sama).
Jalankan dari folder addons/hydra: python3 tools/build_ui_preview.py [gambar_latar.jpg]
"""
import base64
import glob
import io
import json
import os
import subprocess
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
RP = os.path.join(ROOT, "resource_pack")


def uri(path):
    with open(path, "rb") as f:
        return "data:image/png;base64," + base64.b64encode(f.read()).decode()


def main():
    icons = {}
    for f in glob.glob(os.path.join(RP, "textures", "items", "mineadd_*.png")):
        icons["textures/items/" + os.path.basename(f)[:-4]] = uri(f)
    for f in glob.glob(os.path.join(RP, "textures", "ui", "mineadd_*.png")):
        icons["textures/ui/" + os.path.basename(f)[:-4]] = uri(f)
    bg = ""
    if len(sys.argv) > 1:
        im = Image.open(sys.argv[1]).convert("RGB")
        im.thumbnail((1600, 1600))
        buf = io.BytesIO()
        im.save(buf, "JPEG", quality=80)
        bg = "data:image/jpeg;base64," + base64.b64encode(buf.getvalue()).decode()
    form = json.load(open(os.path.join(RP, "ui", "server_form.json"), encoding="utf-8"))
    ring8 = [list(c.values())[0]["offset"] for c in form["mineadd_ring8"]["controls"]]
    ring6 = [list(c.values())[0]["offset"] for c in form["mineadd_ring6"]["controls"]]
    bundle = subprocess.run(["node", os.path.join(HERE, "bundle_ui_preview.mjs")], check=True, capture_output=True, text=True).stdout
    data = {"icons": icons, "bg": bg, "ring8": ring8, "ring6": ring6}
    html = open(os.path.join(HERE, "spell_ui_template.html"), encoding="utf-8").read()
    html = html.replace("/*DATA*/null", json.dumps(data)).replace("/*BUNDLE*/", bundle)
    out = os.path.join(ROOT, "dist", "spell_ui_preview.html")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    open(out, "w", encoding="utf-8").write(html)
    print(out, f"({len(html) // 1024} KB)")


if __name__ == "__main__":
    main()
