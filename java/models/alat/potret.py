"""Wajah tokoh 64x64 untuk dialog dan panel tim, difoto dari model aslinya. python3 alat/potret.py garran 9 [putar] [perbesar] [maju] [animasi@detik]
Angka kedua = seberapa tinggi kamera dinaikkan sampai kepalanya di tengah; maju = seberapa jauh kepalanya di depan badan."""
import pathlib, subprocess, sys

from PIL import Image, ImageChops

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE.parent.parent / "src/main/resources/assets/mineadd/textures/gui/sprites/portrait"
name, up, yaw, zoom = sys.argv[1], sys.argv[2], (sys.argv[3:] or ["25"])[0], (sys.argv[4:] or ["9"])[0]
ahead, pose = (sys.argv[5:] or ["0"])[0], (sys.argv[6:] or ["idle@0"])[0]
bundle = next(pathlib.Path(f"/tmp/ashfox/{name}/dist/{name}/exports/bundles").iterdir())
shot = f"/tmp/potret-{name}.png"
subprocess.run(["node", HERE / "lihat.cjs", bundle / f"models/entity/entity/{name}.geo.json", bundle / f"textures/entity/entity/{name}.png",
	bundle / f"animations/entity/{name}.animation.json", shot, f"{pose}@{yaw}@4@{up}@{ahead}", "1", zoom], check=True)
im = Image.open(shot).convert("RGBA")
clear = (0x8A, 0x93, 0xA3)
back = Image.new("RGBA", im.size, clear + (255,))
mask = ImageChops.difference(im.convert("RGB"), back.convert("RGB")).convert("L").point(lambda d: 255 if d > 3 else 0)
im = Image.composite(im, Image.new("RGBA", im.size), mask)
im = im.resize((64, 64), Image.BOX)
flat = im.convert("RGB").quantize(48, dither=0).convert("RGB")
alpha = im.getchannel("A").point(lambda a: 255 if a > 120 else 0)
flat.putalpha(alpha)
OUT.mkdir(parents=True, exist_ok=True)
flat.save(OUT / f"{name}.png")
