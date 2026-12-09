"""Generate tekstur placeholder (sederhana) untuk prototipe.

Jalankan: python3 tools/gen_placeholder_textures.py
Butuh Pillow (pip install pillow). Ganti hasilnya dengan tekstur buatanmu sendiri
(Blockbench) kapan saja; nama file dan ukuran harus tetap sama.
"""
import math
import os
import random
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "bedrock")
RP = os.path.join(ROOT, "resource_pack")
BP = os.path.join(ROOT, "behavior_pack")


def rect(px, x0, y0, x1, y1, color):
    for x in range(x0, x1):
        for y in range(y0, y1):
            px[x, y] = color


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def humanoid(path, skin, hair, robe, legs, eye, trim):
    """Tekstur 64x64 dengan layout skin pemain (geometry.humanoid.custom)."""
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()
    # Kepala (0,0)-(32,16)
    rect(px, 0, 0, 32, 16, skin)
    rect(px, 8, 0, 16, 8, hair)  # atas
    rect(px, 0, 8, 8, 13, hair)  # samping kanan
    rect(px, 16, 8, 24, 13, hair)  # samping kiri
    rect(px, 24, 8, 32, 16, hair)  # belakang
    rect(px, 8, 8, 16, 10, hair)  # poni
    px[9, 12] = eye
    px[10, 12] = eye
    px[13, 12] = eye
    px[14, 12] = eye
    rect(px, 11, 14, 13, 15, shade(skin, 0.75))
    # Badan (16,16)-(40,32)
    rect(px, 16, 16, 40, 32, robe)
    rect(px, 20, 20, 28, 21, trim)
    rect(px, 23, 20, 25, 32, trim)
    # Lengan kanan (40,16)-(56,32), lengan kiri (32,48)-(48,64)
    rect(px, 40, 16, 56, 32, robe)
    rect(px, 40, 29, 56, 32, skin)
    rect(px, 32, 48, 48, 64, robe)
    rect(px, 32, 61, 48, 64, skin)
    # Kaki kanan (0,16)-(16,32), kaki kiri (16,48)-(32,64)
    rect(px, 0, 16, 16, 32, legs)
    rect(px, 16, 48, 32, 64, legs)
    # Noise kecil supaya tidak datar
    rnd = random.Random(path)
    for x in range(64):
        for y in range(64):
            c = px[x, y]
            if c[3] and rnd.random() < 0.25:
                px[x, y] = shade(c, 0.9 + rnd.random() * 0.15)
    img.save(path)


def magic_circle(path, size=128):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size / 2
    col = (200, 120, 255, 255)
    glow = (255, 220, 255, 255)
    for r, w in [(c - 2, 3), (c - 10, 2), (c * 0.55, 2), (c * 0.3, 2)]:
        d.ellipse([c - r, c - r, c + r, c + r], outline=col, width=w)
    # Bintang segi-6
    pts = [(c + (c * 0.55) * math.cos(math.radians(a)), c + (c * 0.55) * math.sin(math.radians(a))) for a in range(-90, 270, 60)]
    d.polygon([pts[0], pts[2], pts[4]], outline=glow, width=2)
    d.polygon([pts[1], pts[3], pts[5]], outline=glow, width=2)
    # "Rune" di cincin luar
    rnd = random.Random(7)
    for i in range(24):
        a = math.radians(i * 15)
        x = c + (c - 6) * math.cos(a)
        y = c + (c - 6) * math.sin(a)
        if rnd.random() < 0.7:
            d.rectangle([x - 1, y - 2, x + 1, y + 2], fill=glow)
    img.save(path)


def wand_icon(path):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for i in range(10):
        px[2 + i, 13 - i] = (120, 78, 40, 255)
        px[3 + i, 13 - i] = (90, 58, 30, 255)
    for x, y in [(12, 2), (13, 3), (12, 3), (13, 2), (11, 3), (12, 4), (14, 2), (12, 1)]:
        px[x, y] = (210, 150, 255, 255)
    px[12, 2] = (255, 240, 255, 255)
    img.save(path)


def pack_icon(path, bg, fg):
    img = Image.new("RGBA", (128, 128), bg)
    d = ImageDraw.Draw(img)
    d.rectangle([24, 40, 104, 120], fill=shade(bg, 0.6))
    d.rectangle([52, 72, 76, 120], fill=(10, 10, 14, 255))
    d.polygon([(64, 8), (72, 30), (94, 30), (76, 44), (84, 66), (64, 52), (44, 66), (52, 44), (34, 30), (56, 30)], fill=fg)
    img.save(path)


def main():
    ent = os.path.join(RP, "textures", "entity", "mineadd")
    os.makedirs(ent, exist_ok=True)
    os.makedirs(os.path.join(RP, "textures", "items"), exist_ok=True)
    humanoid(os.path.join(ent, "aria.png"), skin=(240, 205, 180, 255), hair=(225, 225, 240, 255),
             robe=(110, 50, 170, 255), legs=(50, 30, 70, 255), eye=(160, 80, 255, 255), trim=(240, 200, 90, 255))
    humanoid(os.path.join(ent, "gravewarden.png"), skin=(120, 120, 110, 255), hair=(40, 40, 45, 255),
             robe=(55, 55, 60, 255), legs=(35, 35, 38, 255), eye=(255, 40, 40, 255), trim=(140, 20, 20, 255))
    magic_circle(os.path.join(ent, "magic_circle.png"))
    wand_icon(os.path.join(RP, "textures", "items", "wand_beginner.png"))
    pack_icon(os.path.join(RP, "pack_icon.png"), (60, 30, 90, 255), (220, 170, 255, 255))
    pack_icon(os.path.join(BP, "pack_icon.png"), (30, 40, 60, 255), (170, 210, 255, 255))
    print("Tekstur placeholder dibuat.")


if __name__ == "__main__":
    main()
