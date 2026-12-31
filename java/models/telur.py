"""Tekstur telur pemanggil mob, dua lapis abu-abu yang diwarnai lewat assets/mineadd/items. Sejak Minecraft 26 tidak ada lagi
gambar telur bawaan yang bisa diwarnai. Jalankan: python3 java/models/telur.py"""
from PIL import Image

from blok import ASSETS

# Setengah lebar telur tiap baris, dari puncak ke dasar
HALF = {2: 2, 3: 3, 4: 4, 5: 4, 6: 5, 7: 5, 8: 6, 9: 6, 10: 6, 11: 6, 12: 5, 13: 4}
SPOTS = {(6, 4), (7, 4), (9, 6), (10, 6), (10, 7), (4, 8), (5, 8), (5, 9), (4, 9), (8, 9), (8, 10), (9, 10), (11, 11), (12, 10), (6, 12), (7, 12), (7, 3)}


def shade(x, y):
	half = HALF[y]
	edge = x in (8 - half, 7 + half) or y in (2, 13)
	light = 1 - ((x - 5.5) ** 2 + (y - 5.5) ** 2) ** 0.5 / 14
	return int(255 * max(0.3, (light if not edge else light * 0.62)))


base, spots = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16))
for y, half in HALF.items():
	for x in range(8 - half, 8 + half):
		c = shade(x, y)
		base.putpixel((x, y), (c, c, c, 255))
		if (x, y) in SPOTS:
			spots.putpixel((x, y), (c, c, c, 255))
base.save(ASSETS / "textures/item/spawn_egg.png")
spots.save(ASSETS / "textures/item/spawn_egg_overlay.png")
