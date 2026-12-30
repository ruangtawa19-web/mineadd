"""Tampilan dalam game Mineadd: panel, bar bos, bar tombol, nyawa, tombol menu. Jalankan: python3 java/models/ui.py

Semua digambar per piksel dengan palet yang sama dengan blok dungeon: batu gelap, tepi emas, cahaya jiwa."""
import json, pathlib

from PIL import Image

from blok import CRYPT, GOLD, SKULL, SOUL, hexes

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/mineadd/textures/gui/sprites"
NIGHT = hexes("0b0c12 14161f 1c1f2b 262a39 343a4d 4a526a")
BLOOD = hexes("2a0a10 5a121c 96202a d23a3a f4715c ffc2a0")
ARCANE = hexes("241040 47208a 7a3fd1 a86bf0 cf9dff f3e2ff")
EMBER = hexes("3a1c10 7a3d1a b8692a e59a45 f8c97a fff0c4")


def new(w, h, c=(0, 0, 0, 0)):
	return Image.new("RGBA", (w, h), c)


def box(im, x, y, w, h, c):
	im.paste(c, (x, y, x + w, y + h))


def save(name, im, border=None):
	path = OUT / f"{name}.png"
	path.parent.mkdir(parents=True, exist_ok=True)
	im.save(path)
	if border:
		path.with_suffix(".png.mcmeta").write_text(json.dumps({"gui": {"scaling": {"type": "nine_slice", "width": im.width, "height": im.height, "border": border}}}) + "\n")


def panel(size, fill, rim, stud=True):
	"""Papan batu gelap: garis luar hitam, bingkai emas, sudut terpotong dengan paku emas."""
	im = new(size, size, NIGHT[0])
	box(im, 1, 1, size - 2, size - 2, rim[2])
	box(im, 1, 1, size - 2, 1, rim[4])
	box(im, 1, 1, 1, size - 2, rim[3])
	box(im, 1, size - 2, size - 2, 1, rim[1])
	box(im, 2, 2, size - 4, size - 4, NIGHT[0])
	box(im, 3, 3, size - 6, size - 6, fill)
	box(im, 3, 3, size - 6, 1, NIGHT[4])
	box(im, 3, size - 4, size - 6, 1, NIGHT[1])
	for x, y in ((0, 0), (size - 1, 0), (0, size - 1), (size - 1, size - 1)):
		im.putpixel((x, y), (0, 0, 0, 0))
	if stud:
		for x, y in ((1, 1), (size - 5, 1), (1, size - 5), (size - 5, size - 5)):
			box(im, x, y, 4, 4, NIGHT[0])
			box(im, x, y, 3, 3, rim[3])
			im.putpixel((x, y), rim[5])
			im.putpixel((x + 2, y + 2), rim[1])
	return im


def bar(w, h, pal):
	"""Isi bar berkilau: terang di atas, gelap di bawah, bergaris miring tipis tiap 10 piksel."""
	im = new(w, h)
	for x in range(w):
		for y in range(h):
			t = 4 if y == 0 else 1 if y == h - 1 else 3 if y < h / 2 else 2
			if (x + y) % 10 == 0 and 0 < y < h - 1:
				t += 1
			im.putpixel((x, y), pal[t])
	return im


def art(rows, key, w=None):
	im = new(w or len(rows[0]), len(rows))
	for y, row in enumerate(rows):
		for x, ch in enumerate(row):
			if ch in key:
				im.putpixel((x, y), key[ch])
	return im


def boss_frame():
	"""222x26: rongga isi 200x8 mulai di (11, 5), ujung runcing emas, tengkorak bermahkota di bawah tengah."""
	im = new(222, 26)
	box(im, 8, 2, 206, 14, NIGHT[0])
	box(im, 9, 3, 204, 12, GOLD[2])
	box(im, 9, 3, 204, 1, GOLD[4])
	box(im, 9, 14, 204, 1, GOLD[1])
	box(im, 10, 4, 202, 10, NIGHT[0])
	box(im, 11, 5, 200, 8, NIGHT[2])
	box(im, 11, 5, 200, 1, NIGHT[1])
	for i in range(9):
		h = 18 - 2 * i
		for x in (8 - i, 213 + i):
			box(im, x, i, 1, h, NIGHT[0])
			if h > 2:
				box(im, x, i + 1, 1, h - 2, GOLD[3 if i % 3 else 1])
				im.putpixel((x, i + 1), GOLD[5])
	skull = art(SKULL, {"#": NIGHT[0], "h": CRYPT[5], "m": CRYPT[4], "M": CRYPT[4], "d": CRYPT[3], "o": NIGHT[0], "G": SOUL[3]})
	box(im, 99, 12, 24, 5, NIGHT[0])
	box(im, 100, 13, 22, 3, GOLD[2])
	box(im, 100, 13, 22, 1, GOLD[4])
	im.paste(skull, (106, 15), skull)
	for x in (107, 110, 113):
		box(im, x, 12, 2, 4, GOLD[4])
		im.putpixel((x, 12), GOLD[5])
	return im


BONE = hexes("3a3028 8c7c5c b3a47e d3c8a2 efe6c6")
WOOD = hexes("1c1014 38201f 54302a 74443a 96604c")
RUNE_ART = ["GGGGGGG", "Ggggggg", "GgoooGg", "GgoooGg", "GgggggG", "..Gg...", "..Gg...", "..Ggg..", "..Gg...", "..Gggg.", "..Gg...", "..Gg..."]


def bust():
	"""Gravewarden dari depan, 48x50, digambar mengikuti kubus modelnya: mahkota, tengkorak berpelindung hidung, bahu bernisan, rusuk menyala."""
	im = new(48, 50)

	def plate(x, y, w, h, pal, mid=3):
		box(im, x, y, w, h, NIGHT[0])
		box(im, x + 1, y + 1, w - 2, h - 2, pal[mid])
		box(im, x + 1, y + 1, w - 2, 1, pal[min(mid + 1, len(pal) - 1)])
		box(im, x + 1, y + h - 2, w - 2, 1, pal[mid - 1])

	plate(9, 32, 30, 18, CRYPT, 2)
	# Rusuk dengan cahaya jiwa di sela-selanya
	box(im, 16, 34, 16, 16, NIGHT[0])
	box(im, 17, 35, 14, 15, SOUL[2])
	for y in (35, 39, 43, 47):
		box(im, 17, y, 14, 2, BONE[3])
		box(im, 17, y + 1, 14, 1, BONE[2])
		box(im, 17, y + 2, 14, 1, SOUL[3])
	box(im, 22, 34, 4, 16, BONE[3])
	box(im, 25, 34, 1, 16, BONE[1])
	for x, flip in ((0, 0), (33, 1)):
		# Nisan di atas bahu, kulit merah bata, lalu pelat bahu
		plate(x + 3, 22, 9, 9, CRYPT, 4)
		plate(x + 1, 29, 13, 4, WOOD, 3)
		plate(x, 31, 15, 11, CRYPT, 2)
		box(im, x + 2, 35, 4, 2, CRYPT[1])
		box(im, x + 8, 37, 4, 1, CRYPT[3])
		plate(x + (0 if flip else 3), 41, 12, 9, CRYPT, 1)
	# Tengkorak
	box(im, 12, 15, 24, 20, NIGHT[0])
	box(im, 13, 16, 22, 5, CRYPT[2])
	box(im, 13, 16, 22, 1, CRYPT[4])
	box(im, 13, 20, 3, 9, CRYPT[2])
	box(im, 32, 20, 3, 9, CRYPT[1])
	box(im, 16, 21, 16, 9, BONE[3])
	box(im, 16, 21, 2, 9, BONE[4])
	box(im, 30, 21, 2, 9, BONE[2])
	for x in (16, 25):
		box(im, x, 22, 7, 5, NIGHT[0])
		box(im, x + 1, 23, 5, 3, SOUL[3])
		box(im, x + 1, 23, 5, 1, SOUL[4])
	box(im, 23, 17, 2, 11, WOOD[3])
	box(im, 24, 17, 1, 11, WOOD[1])
	box(im, 23, 28, 2, 1, NIGHT[0])
	box(im, 16, 30, 16, 1, NIGHT[0])
	box(im, 16, 31, 16, 3, BONE[2])
	box(im, 16, 33, 16, 1, BONE[1])
	for x in range(17, 32, 3):
		box(im, x, 29, 1, 3, NIGHT[0])
	# Mahkota: lingkar emas dan lima ujung yang tidak rata
	for x, top in ((11, 6), (16, 9), (22, 1), (28, 8), (33, 5)):
		box(im, x, top, 5, 14 - top, NIGHT[0])
		box(im, x + 1, top + 1, 3, 13 - top, GOLD[2])
		box(im, x + 1, top + 1, 1, 13 - top, GOLD[4])
		box(im, x + 1, top + 1, 3, 1, GOLD[5])
	box(im, 10, 11, 28, 6, NIGHT[0])
	box(im, 11, 12, 26, 4, GOLD[3])
	box(im, 11, 12, 26, 1, GOLD[5])
	box(im, 11, 15, 26, 1, GOLD[1])
	for x in (14, 23, 32):
		box(im, x, 13, 2, 2, SOUL[3])
	return im


def warden_frame():
	"""256x52: Gravewarden di relung makam, gagang palunya jadi bar (rongga 172x10 di (50, 26)), nisan palunya di ujung kanan."""
	im = new(256, 52)
	# Relung makam di belakang badannya
	for y in range(8, 52):
		cut = max(0, 6 - (y - 8))
		box(im, 1 + cut, y, 46 - 2 * cut, 1, NIGHT[0])
		if 9 <= y < 51:
			box(im, 2 + cut, y, 44 - 2 * cut, 1, GOLD[4] if y == 9 else GOLD[2])
		if 11 <= y < 49:
			box(im, 4 + cut, y, 40 - 2 * cut, 1, SOUL[0] if y > 40 else NIGHT[2] if (y // 5) % 2 else NIGHT[1])
	# Gagang palu: kayu, dengan gelang emas di pangkal dan ujung
	box(im, 44, 21, 184, 20, NIGHT[0])
	box(im, 45, 22, 182, 18, WOOD[2])
	box(im, 45, 22, 182, 1, WOOD[4])
	box(im, 45, 23, 182, 1, WOOD[3])
	box(im, 45, 38, 182, 2, WOOD[1])
	for x in range(52, 220, 9):
		box(im, x, 23, 4, 1, WOOD[2])
		box(im, x + 5, 38, 3, 1, WOOD[2])
	box(im, 49, 25, 174, 12, NIGHT[0])
	box(im, 50, 26, 172, 10, NIGHT[2])
	box(im, 50, 26, 172, 2, NIGHT[1])
	for x in (44, 221):
		box(im, x, 19, 7, 24, NIGHT[0])
		box(im, x + 1, 20, 5, 22, GOLD[2])
		box(im, x + 1, 20, 5, 1, GOLD[5])
		box(im, x + 1, 21, 1, 20, GOLD[4])
		box(im, x + 5, 21, 1, 20, GOLD[1])
		box(im, x + 2, 29, 3, 4, GOLD[4])
		box(im, x + 3, 30, 1, 2, NIGHT[0])
	# Kepala palu: batu nisan dengan rune jiwa
	for x, y, w, h in ((229, 5, 26, 45), (226, 4, 30, 8), (226, 42, 30, 9)):
		box(im, x, y, w, h, NIGHT[0])
	box(im, 230, 11, 24, 32, CRYPT[2])
	for x, y, w, h in ((227, 5, 28, 6), (227, 43, 28, 7)):
		box(im, x, y, w, h, CRYPT[4])
		box(im, x, y, w, 1, CRYPT[5])
		box(im, x, y + h - 2, w, 2, CRYPT[2])
		for i in range(3, w, 8):
			box(im, x + i, y + 2, 3, 1, CRYPT[3])
	box(im, 230, 12, 1, 30, CRYPT[4])
	box(im, 252, 12, 2, 30, CRYPT[1])
	for x, y, w, c in ((233, 13, 6, 3), (244, 15, 5, 1), (232, 24, 3, 1), (247, 28, 4, 3), (233, 38, 5, 3), (243, 39, 7, 1), (248, 21, 3, 1), (232, 31, 3, 3)):
		box(im, x, y, w, 2, CRYPT[c])
	for x, y in ((246, 12), (247, 13), (247, 14), (248, 15), (249, 16), (249, 17), (250, 18)):
		im.putpixel((x, y), NIGHT[0])
	box(im, 237, 19, 11, 16, CRYPT[0])
	im.alpha_composite(art(RUNE_ART, {"G": SOUL[4], "g": SOUL[3], "o": SOUL[1]}), (239, 21))
	# Badannya terpotong tepi bawah relung, mahkota dan bahu keluar dari bingkai
	im.alpha_composite(bust(), (0, 0))
	for y in (49, 50):
		box(im, 1, y, 46, 1, GOLD[2 if y == 50 else 4])
	box(im, 1, 51, 46, 1, NIGHT[0])
	return im


def hydra_frame(name, pal):
	"""256x52 untuk bos kecil Hydra: potretnya (alat/potret.py) di relung batu warna zonanya, bar di celah batu bergerigi. Rongganya sama dengan bar Gravewarden."""
	im = new(256, 52)
	for y in range(4, 52):
		cut = max(0, 5 - (y - 4), y - 47)
		box(im, cut, y, 48 - 2 * cut, 1, NIGHT[0])
		if 5 <= y < 51:
			box(im, 1 + cut, y, 46 - 2 * cut, 1, pal[4] if y < 7 else pal[2])
		if 7 <= y < 49:
			box(im, 3 + cut, y, 42 - 2 * cut, 1, NIGHT[1] if y < 40 else NIGHT[2])
	# Batang batu: punggungnya bergerigi, ujungnya meruncing seperti ekor
	for x in range(45, 254):
		thin = max(0, (x - 226) // 3)
		top, low = 21 + thin, 41 - thin
		if low > top:
			box(im, x, top, 1, low - top, NIGHT[0])
			box(im, x, top + 1, 1, max(0, low - top - 2), pal[2 if (x // 7) % 3 else 1])
			box(im, x, top + 1, 1, 1, pal[4])
			box(im, x, low - 2, 1, 1, pal[1])
	for i, x in enumerate(range(54, 224, 14)):
		tall = (4, 7, 5, 8)[i % 4]
		for k in range(tall):
			w = max(1, 6 - k * 6 // tall)
			box(im, x - 1 + (6 - w) // 2, 20 - k, w + 2, 1, NIGHT[0])
			box(im, x + (6 - w) // 2, 21 - k, w, 1, pal[4 if k > tall - 3 else 3])
	box(im, 49, 25, 174, 12, NIGHT[0])
	box(im, 50, 26, 172, 10, NIGHT[2])
	box(im, 50, 26, 172, 2, NIGHT[1])
	face = Image.open(OUT / f"portrait/{name}.png").convert("RGBA").crop((9, 6, 55, 52))
	hold = new(256, 52)
	hold.alpha_composite(face, (1, 3))
	box(hold, 0, 49, 48, 3, (0, 0, 0, 0))
	im.alpha_composite(hold)
	return im


# Palet tiap bos: gelap ke terang, warna zonanya
HYDRA_BOSSES = {"root_warden": (hexes("0f1c28 26384a 38536c 456480 7f9fb8 bcd6e6"), hexes("0c2440 174a80 2f8fe0 5cb4f4 9cdcff e6faff")),
	"spider_queen": (hexes("17131c 33283a 57263a 8f4356 b3a98a ece4c6"), hexes("16300c 2f6414 4f9a1e 74c42c 9be83c eaffb0")),
	"cracked_golem": (hexes("241f1d 57534f 54351f 8d877d c2bba9 fff3b0"), hexes("3a1e08 8a4e10 d98a1a f2ab2c ffc83d fff3b0")),
	"ancient_eel": (hexes("1d1722 41303d 4c5560 8b98a0 c43444 c9d3d2"), hexes("08303c 0f6478 1fa3c4 38c4da 52e4ef dcffff")),
	"spore_queen": (hexes("201f12 34321a 5c5828 8c8640 b8203a e8e6c4"), hexes("1f3408 4a7a14 86c81e a8dc2c c8f23c f4ffa8")),
	"frost_knight": (hexes("18202c 4c5f76 6d8297 8ea4b8 a4946a dbe8f0"), hexes("1c4a68 3a86b0 5fb4dc 84d0ee a6e4fa f2fdff")),
	"storm_rider": (hexes("1c2440 46568a 7388bd b0c0e6 dcc994 f4f6fa"), hexes("5c4408 a87c14 dcae20 f4d24a ffe964 fffbd0")),
	"ember_king": (hexes("1c1614 4d474b 6b605d 9c8f88 d8962a ffd86a"), hexes("5c1420 b03018 ee5a16 ff8424 ffa02c ffea8a")),
	"faceless_shade": (hexes("0d0a16 2c2350 493c7c 7363ac b6b2d0 ebe8fa"), hexes("0c4440 188c80 28c8b4 4adcc8 6ef0dc dcfff8")),
	"hydra_head": (hexes("0b1512 173d34 2c6a55 56a07c c9b678 f0e4b0"), hexes("3c1050 7024a0 a834d8 c848f0 dc5aff f8c8ff")),
	"abyss_kraken": (hexes("0d070c 2c0f1a 571f2e 8a3a42 c9a08e fffbea"), hexes("08303c 0f6478 1390b4 2cc0e0 46dcf4 d6fdff")),
	"grave_dragon": (hexes("0c0709 3a1418 5c5042 a3947a ded2b4 fbf6e6"), hexes("3a0608 78100f a80f14 e02818 ff3420 ffb48c")),
	"maw_worm": (hexes("0f0806 2e1f16 6b4a30 a87c4c c4957a fffbe8"), hexes("3a1e08 8a4e10 c85a08 e8881a ffab1e fff0a0")),
	"rime_ravener": (hexes("080b12 1d2430 3c4858 7c8b9e b5afa0 ece6d6"), hexes("082848 0c5088 0a78d8 1ca0f0 28c4ff b8f6ff")),
	"storm_eye": (hexes("07070f 1e2440 453257 7382b4 c08f2c fffaf0"), hexes("4a2c00 8a5400 c88000 f0a800 ffe440 fffcc8")),
	"pyre_centipede": (hexes("0a0605 1c1514 40322e 7a2012 b59c82 fff4dc"), hexes("4a1004 90200c e03c08 f86010 ff8418 ffe070")),
	"hydra": (hexes("08070d 1b1826 332d44 575070 8076a4 c6a2ff"), hexes("240a60 3c1498 5a1fd0 6c30ec 7c3cff c6a2ff"))}


def ornament():
	"""Garis emas yang menipis ke tepi dengan permata jiwa di tengah."""
	im = new(200, 9)
	for x in range(200):
		d = abs(x - 99.5)
		if d < 98:
			im.putpixel((x, 4), GOLD[4 if d < 40 else 3 if d < 70 else 2])
		if d < 55 and int(d) % 4 != 3:
			im.putpixel((x, 5), GOLD[1])
	for y in range(9):
		r = 4 - abs(y - 4)
		for x in range(100 - r - 1, 100 + r + 1):
			edge = x in (99 - r, 100 + r)
			im.putpixel((x, y), GOLD[4] if edge else SOUL[4 if y < 3 else 3 if y < 5 else 2])
	return im


HEART = ["..X...X..", ".XhX.XmX.", "XhhmXmmdX", "XhmmmmmdX", "XmmmmmddX", ".XmmmddX.", "..XmddX..", "...XdX...", "....X...."]
FOOD = ["......XX.", ".....XhmX", "...XXmmdX", "..XhmmdX.", ".XhmmdX..", ".XmmdX...", ".XddXX...", "XbXX.....", "bX......."]
ARMOR = ["XX.....XX", "XhXXXXXmX", "XhhmmmmdX", ".XhmgmdX.", ".XhgGgdX.", ".XmmgmdX.", ".XmmmddX.", "..XmddX..", "...XXX..."]


def half(im, left):
	w = im.width // 2 + (1 if left else 0)
	out = new(im.width, im.height)
	crop = (0, 0, w, im.height) if left else (w, 0, im.width, im.height)
	out.paste(im.crop(crop), crop[:2])
	return out


def icons():
	red = {"X": NIGHT[0], "h": BLOOD[5], "m": BLOOD[3], "d": BLOOD[2]}
	flash = {"X": (255, 255, 255, 255), "h": BLOOD[5], "m": BLOOD[4], "d": BLOOD[3]}
	void = {"X": NIGHT[0], "h": NIGHT[3], "m": NIGHT[2], "d": NIGHT[1], "g": NIGHT[1], "G": NIGHT[1], "b": NIGHT[1]}
	save("hud/heart/container", art(HEART, void))
	save("hud/heart/container_blinking", art(HEART, {**void, "X": (255, 255, 255, 255)}))
	for name, key in (("", red), ("_blinking", {**red, **flash})):
		save(f"hud/heart/full{name}", art(HEART, key))
		save(f"hud/heart/half{name}", half(art(HEART, key), True))
	for name, pal in (("", EMBER), ("_hunger", hexes("1c2410 3d4a1c 66752a 8f9c3e b9c263 e6ecab"))):
		full = art(FOOD, {"X": NIGHT[0], "h": pal[5], "m": pal[3], "d": pal[2], "b": CRYPT[5]})
		save(f"hud/food_empty{name}", art(FOOD, void))
		save(f"hud/food_full{name}", full)
		save(f"hud/food_half{name}", half(full, False))
	full = art(ARMOR, {"X": NIGHT[0], "h": CRYPT[5], "m": CRYPT[4], "d": CRYPT[3], "g": GOLD[3], "G": SOUL[3]})
	save("hud/armor_empty", art(ARMOR, void))
	save("hud/armor_full", full)
	merged = art(ARMOR, void)
	left = half(full, True)
	merged.paste(left, (0, 0), left)
	save("hud/armor_half", merged)


def markers():
	"""Tanda di peta dungeon. Yang berputar menghadap ke atas."""
	up = ["....X....", "...XhX...", "...XhX...", "..XhmmX..", "..XhmmX..", ".XhhmmdX.", ".XhmXmdX.", "XhmX.XmdX", "XXX...XXX"]
	key = lambda pal: {"X": NIGHT[0], "h": pal[5], "m": pal[3], "d": pal[2]}
	soul = SOUL + [SOUL[4]]
	save("map/pointer", art(up, key(GOLD)).resize((18, 18), Image.NEAREST))
	save("map/player", art(up, {**key(CRYPT), "m": (255, 255, 255, 255)}))
	save("map/mate", art(up, key(soul)))
	save("map/boss", art([".XXXXXXX.", "XhhhhhhmX", "XhmmmmmdX", "XmXXmXXdX", "XmXrmXrdX", "XmmmXmmdX", ".XdmmmdX.", ".XhXhXhX.", "..X.X.X.."],
		{"X": NIGHT[0], "h": GOLD[5], "m": GOLD[4], "d": GOLD[3], "r": BLOOD[4]}))
	save("map/exit", art(["..XXXXX..", ".XdmmmdX.", "XdXXXXXdX", "XmXhhhXmX", "XmXhhhXmX", "XhhhhhhhX", ".XhhhhhX.", "..XhhhX..", "...XXX..."], key(soul)))
	save("map/start", art(["....X....", "...XhX...", "..XhhmX..", "..XhmmX..", ".XhhmmdX.", ".XhmmmdX.", "..XmmdX..", ".XddddXX.", ".XXXXXXX."], key(soul)))


GEM = ["...X...", "..XhX..", ".XhmmX.", "XhmmmdX", ".XmmdX.", "..XdX..", "...X..."]


def wand():
	"""Penanda di bawah bidikan: permata pukulan beruntun dan bar pengisian."""
	void = {"X": NIGHT[0], "h": NIGHT[4], "m": NIGHT[3], "d": NIGHT[2]}
	on = {"X": NIGHT[0], "h": ARCANE[5], "m": ARCANE[3], "d": ARCANE[2]}
	full = {"X": ARCANE[4], "h": ARCANE[5], "m": ARCANE[5], "d": ARCANE[4]}
	save("combo_off", art(GEM, void))
	save("combo_on", art(GEM, on))
	save("combo_full", art(GEM, full))
	frame = new(38, 5, NIGHT[0])
	box(frame, 1, 1, 36, 3, NIGHT[3])
	save("charge_bar", frame)
	save("charge_fill", bar(36, 3, ARCANE))
	save("charge_full", bar(36, 3, GOLD))


DROP = ["...X...", "..XhX..", "..XhX..", ".XhmmX.", "XhmmmdX", "XmmmddX", ".XXXXX."]
BOLT = ["...XXX.", "..XhmX.", ".XhmX..", "XhmmmX.", ".XXmdX.", ".XmdX..", ".XXX..."]
# Ikon skill 16x16. Tiap huruf satu nada dari palet: 5 paling terang, 1 paling gelap
ICONS = {
	"lance": ("ARCANE", [
		"............55..", "...........5445.", "..........54345.", ".........54345..", "...4....54345...", "...44..54345....",
		"....4354345.....", ".....34345......", "....4543433.....", "...54345.344....", "..14345...44....", ".114.4..........",
		"1.1.............", "11..............", "................", "................"]),
	"chain": ("ARCANE", [
		"..4.............", ".454............", "45554...........", ".454............", "..4.33..........", "......3...4.....",
		".......3.454....", "........45554...", ".........454....", ".......3..4.....", "......3.........", "..4..3..........",
		".4543......4....", "45554.33334543..", ".454......45554.", "..4........454.."]),
	"nova": ("ARCANE", [
		".......4........", "...3...5...3....", "....3..4..3.....", ".....3...3......", ".3...........3..", "..3...444...3...",
		".....45554......", ".45..45554..54..", ".....45554......", "..3...444...3...", ".3...........3..", ".....3...3......",
		"....3..4..3.....", "...3...5...3....", ".......4........", "................"]),
	"dodge": ("SOUL", [
		"................", ".........4444...", "........444444..", "..33....444444..", "........444444..", "3333.....4444...",
		".......333333...", ".333..3333333...", ".....33333333...", "3333..3333.33...", ".......3333.....", "..33...22222....",
		"......222.222...", "333..222...222..", "....222.....22..", "................"]),
	"blink": ("ARCANE", [
		"................", "..........444...", "..2......45554..", ".2.2.....45554..", "..2.......444...", "........444444..",
		"3333...44.44.44.", "......3..4444..4", ".33333...4444...", "........44..44..", "333333..44..44..", ".......44....44.",
		"..2....4......4.", ".2.2............", "..2.............", "................"]),
	"parry": ("STONE", [
		"5.............55", "33....5......543", ".332..5.....543.", "..332.5....543..", "...332.5..543...", "5....33..543..5.", ".55...3.543..5..", "...5..5553..5...",
		".....55555......", "...5..5553..5...", ".55..543.33..55.", "5...543...332..5", "..2543.....3322.", "...43...5...22..", "..121...5....1..", ".11.....5......."]),
	"meteor": ("EMBER", [
		".............2.3", "..........2.2.3.", ".........2.33.3.", ".......2.33.34..", "......2.334.4...", ".....2.3344.3...",
		"....22334443....", "...233444433....", "..23345554432...", "..2345555443....", ".23455555443....", ".2345555443.....",
		".2334555432.....", "..23344432......", "...222222.......", "................"]),
	"ice": ("FROST", [
		"................", ".......5........", ".......5........", "......545.......", "......545...4...", "..4...5435..4...",
		"..4...5435.443..", ".443..5435.443..", ".443.5443543432.", ".4433.4433443432", "2443344333443332", "2443334433343332",
		"1233323332333321", ".12222222222221.", "..111111111111..", "................"]),
	"ward": ("ARCANE", [
		".......55.......", ".....554455.....", "..555443344555..", "..544333333445..", "..543332233345..", "..543322223345..",
		"..543225522345..", "..543255552345..", "..543225522345..", "..543322223345..", "...5433223345...", "...5433333345...",
		"....54333345....", ".....543345.....", "......5445......", ".......55......."]),
	"mend": ("HOLY", [
		".......5........", ".......5........", ".....5.4.5......", "......444.......", "....5544455.....", "......444.......",
		".33..5.4.5..33..", "3443...5...3443.", "34443.....34443.", ".344443.344443..", "..344443444443..", "...3444444443...",
		"....3444443.....", ".....34443......", "......343.......", ".......3........"]),
	"storm": ("STORM", [
		"....22222.......", "..223333322.....", ".22333333333222.", "2233333333333332", "2222233333322222", "..1112222221111.",
		".......55.......", "......554.......", ".....554........", "....5555554.....", "......5554......", ".....554........",
		"....554....5....", "....54....54....", "...5.....5......", "................"]),
	"void": ("SHADOW", [
		"......3333......", "....33....333...", "...3..4444...3..", "..3.44....44..3.", ".3.4..3333..4..3", ".3.4.311113.4..3",
		"3.4.31111113.4.3", "3.4.31155113.4.3", "3.4.31155113.43.", "3.4.31111113.4..", "3..4.311113.4.3.", ".3.4..3333..4.3.",
		".3..44....44..3.", "..3...4444...3..", "...333....333...", "......3333......"]),
	"gale": ("WIND", [
		"................", "..........444...", "........4455....", "......44555.....", ".....44555...3..", "....4455....33..",
		"...44555...334..", "...4555...3344..", "..44555..3344...", "..44555..3344...", "...4555...3344..", "...44555...334..",
		"....4455....33..", ".....44555...3..", "......44555.....", "........444....."]),
	"quake": ("STONE", [
		"................", ".......4........", "......454.......", "......4543......", "..4..44543...4..", ".454.45443..454.",
		".4543454433.4543", "44543454433.4433", "4443344433344333", "4433344333344332", "3332333332333322", "2222222222222221",
		"..5..2...5..2...", ".5..2...5..2....", "...5.....5......", "................"]),
	"comet": ("ARCANE", [
		"5......5.......3", "......545.....3.", ".5....545...33..", ".....54445.33...", ".555544444555...", "..544455544455..",
		"...5445554445...", "....544555445...", "....5445454455..", "...3544454445...", "..33544555445...", ".33.5455.5545...",
		".3..55.....55...", "3............5..", "....5......5....", "................"]),
}


def vitals():
	"""Mana dan energi pemain, dan kotak skill di kanan bar tombol. Isi bar 71x5, ikonnya di luar."""
	palettes = {"ARCANE": ARCANE, "SOUL": [*SOUL, SOUL[4]], "EMBER": EMBER, "FROST": hexes("10244a 1f4a8c 3a86d8 7cc4f6 c4ecff ffffff"),
		"HOLY": hexes("4a1c34 8c3a5a d8688c ff9ab4 ffe08a fffbe6"), "STORM": hexes("241c3a 4a4068 6e6690 9a94b8 ffd02a fff7b0"),
		"SHADOW": hexes("0c0616 1c0f34 3c1f6e 6a34b8 b878ff f0d8ff"), "WIND": hexes("123c44 1f5a62 3a9fa6 7fe6d8 b8fbf0 ffffff"),
		"STONE": hexes("1c2026 383f48 5a636e 848e98 b4bcc4 e2e6ea")}
	blue = hexes("0c1440 1c2f86 2f56c8 4f86f0 8fbcff dcecff")
	amber = hexes("3a2408 7a5210 c08a1c ecbc34 ffe07a fff6c8")
	for name, pal, rows in (("mana", blue, DROP), ("energy", amber, BOLT)):
		save(f"vital/{name}", bar(71, 5, pal))
		save(f"vital/{name}_icon", art(rows, {"X": NIGHT[0], "h": pal[5], "m": pal[3], "d": pal[2]}))
		save(f"vital/{name}_small", bar(31, 2, pal))
	frame = new(73, 7, NIGHT[0])
	box(frame, 1, 1, 71, 5, NIGHT[2])
	box(frame, 1, 1, 71, 1, NIGHT[1])
	for x in (18, 36, 54):
		box(frame, x, 1, 1, 5, NIGHT[1])
	save("vital/frame", frame)
	for name, (pal, rows) in ICONS.items():
		save(f"skill/{name}", art(rows, {str(i): c for i, c in enumerate(palettes[pal])}, 16))
	save("skill/slot", slots(1).crop((0, 0, 22, 22)))
	ready = slots(1)
	for x, y, w, h in ((0, 0, 22, 1), (0, 21, 22, 1), (0, 0, 1, 22), (21, 0, 1, 22)):
		box(ready, x, y, w, h, SOUL[2])
	save("skill/slot_ready", ready)
	mouse = art([".XXXXX.", "XhhXrrX", "XhhXrrX", "XhhXrrX", "XXXXXXX", "XhhhhhX", "XhhhhhX", "XhhhhhX", ".XXXXX."], {"X": NIGHT[0], "h": CRYPT[4], "r": GOLD[4]})
	save("skill/mouse", mouse)


def slots(n):
	"""Bar tombol: n kotak 20x20 di papan setinggi 22."""
	w = n * 20 + 2
	im = new(w, 22, NIGHT[0])
	box(im, 1, 1, w - 2, 20, GOLD[2])
	box(im, 1, 1, w - 2, 1, GOLD[4])
	box(im, 1, 20, w - 2, 1, GOLD[1])
	for i in range(n):
		x = 1 + i * 20
		box(im, x + 1, 2, 18, 18, NIGHT[0])
		box(im, x + 2, 3, 16, 16, (28, 31, 43, 225))
		box(im, x + 2, 3, 16, 1, (11, 12, 18, 235))
		box(im, x + 2, 18, 16, 1, (52, 58, 77, 225))
	return im


def button(fill, rim, light):
	im = new(200, 20, NIGHT[0])
	box(im, 1, 1, 198, 18, rim[2])
	box(im, 1, 1, 198, 1, rim[4])
	box(im, 1, 18, 198, 1, rim[1])
	box(im, 2, 2, 196, 16, NIGHT[0])
	box(im, 3, 3, 194, 14, fill)
	box(im, 3, 3, 194, 1, light)
	box(im, 3, 15, 194, 2, NIGHT[1])
	for x in (3, 194):
		box(im, x, 8, 3, 3, rim[3])
		im.putpixel((x, 8), rim[5])
		im.putpixel((x + 2, 10), rim[1])
	return im


def well(w, h, rim, fill=None):
	"""Lubang cekung: tepi luar hitam, garis logam tipis, isi gelap. Dipakai kolom tulisan, jalur geser, dan kotak centang."""
	im = new(w, h, NIGHT[0])
	box(im, 1, 1, w - 2, h - 2, rim[1])
	box(im, 1, h - 2, w - 2, 1, rim[3])
	box(im, 2, 2, w - 4, h - 4, fill or NIGHT[1])
	box(im, 2, 2, w - 4, 1, NIGHT[0])
	return im


def knob(w, h, rim):
	"""Pegangan logam yang menonjol, dengan alur di tengah."""
	im = new(w, h, NIGHT[0])
	box(im, 1, 1, w - 2, h - 2, rim[3])
	box(im, 1, 1, w - 2, 1, rim[5])
	box(im, 1, 1, 1, h - 2, rim[4])
	box(im, w - 2, 1, 1, h - 2, rim[2])
	box(im, 1, h - 3, w - 2, 2, rim[1])
	return im


def tab(rim, fill, open_below):
	im = new(130, 24)
	box(im, 0, 0, 130, 24, NIGHT[0])
	box(im, 1, 1, 128, 23, rim[2])
	box(im, 1, 1, 128, 1, rim[4])
	box(im, 2, 2, 126, 22, NIGHT[0])
	box(im, 3, 3, 124, 21, fill)
	if not open_below:
		box(im, 0, 22, 130, 1, rim[2])
		box(im, 0, 23, 130, 1, NIGHT[0])
	return im


CHECK = ["........X", ".......XX", "X.....XX.", "XX...XX..", ".XX.XX...", "..XXX....", "...X....."]
LOCK = ["..xxxx..", ".xx..xx.", ".x....x.", ".x....x.", "XhhhhhhX", "XmmoommX", "XmmoommX", "XmmmmmmX", "XddddddX"]


def widgets(grey, glow):
	"""Isian menu selain tombol: penggeser, kolom tulisan, tab, kotak centang, gembok, bar gulir."""
	edge = {"left": 3, "right": 3, "top": 3, "bottom": 3}
	for name, rim in (("", GOLD), ("_highlighted", glow)):
		save(f"widget/slider{name}", well(200, 20, rim), edge)
		save(f"widget/slider_handle{name}", knob(8, 20, rim), {"left": 2, "right": 2, "top": 2, "bottom": 3})
		save(f"widget/text_field{name}", well(200, 20, rim), edge)
		save(f"widget/tab{name}", tab(rim, NIGHT[1], False), {"left": 3, "right": 3, "top": 3, "bottom": 2})
		save(f"widget/tab_selected{name}", tab(rim, NIGHT[3], True), {"left": 3, "right": 3, "top": 3, "bottom": 0})
		save(f"widget/checkbox{name}", well(20, 20, rim))
		on = well(20, 20, rim)
		tick = art(CHECK, {"X": SOUL[4]})
		on.alpha_composite(tick, ((20 - tick.width) // 2, (20 - tick.height) // 2))
		save(f"widget/checkbox_selected{name}", on)
	for name, rim, fill, metal in (("", GOLD, NIGHT[2], GOLD), ("_highlighted", glow, hexes("1d3f4a")[0], GOLD), ("_disabled", grey, NIGHT[1], grey)):
		for state, rows in (("locked", LOCK), ("unlocked", [LOCK[0], LOCK[1], ".x......", ".x......", *LOCK[4:]])):
			im = panel(20, fill, rim, False)
			shape = art(rows, {"x": NIGHT[5], "X": metal[1], "h": metal[5], "m": metal[3], "d": metal[2], "o": NIGHT[0]})
			im.alpha_composite(shape, ((20 - shape.width) // 2, (20 - shape.height) // 2))
			save(f"widget/{state}_button{name}", im)
	save("widget/scroller", knob(6, 32, GOLD), {"left": 2, "right": 2, "top": 2, "bottom": 3})
	save("widget/scroller_background", new(6, 32, NIGHT[0]), 1)


if __name__ == "__main__":
	# Papan nama di atas tokoh: 64x32, ujung runcing 12 piksel, alur bar di baris 17, isi bar di baris 24
	plate = new(64, 32)
	for x in range(64):
		cut = max(0, 9 - min(x, 63 - x))
		top, bottom = cut, 21 - cut
		box(plate, x, top, 1, bottom - top + 1, NIGHT[0])
		if bottom - top > 2:
			box(plate, x, top + 1, 1, bottom - top - 1, (20, 22, 31, 235))
			plate.putpixel((x, top + 1), GOLD[4])
			plate.putpixel((x, bottom - 1), GOLD[2])
	box(plate, 12, 17, 40, 2, NIGHT[3])
	box(plate, 0, 24, 64, 1, BLOOD[4])
	box(plate, 0, 25, 64, 1, BLOOD[3])
	plate.save(OUT.parent / "nameplate.png")
	grey = [*NIGHT[1:], NIGHT[5]]
	save("panel", panel(32, (20, 22, 31, 235), GOLD), 8)
	save("panel_small", panel(16, (20, 22, 31, 225), GOLD, False), 4)
	save("panel_down", panel(16, (20, 22, 31, 225), grey, False), 4)
	save("boss_frame", boss_frame())
	save("boss_fill", bar(200, 8, BLOOD))
	save("boss/gravewarden", warden_frame())
	save("boss/gravewarden_fill", bar(172, 10, BLOOD))
	for name, (stone, light) in HYDRA_BOSSES.items():
		save(f"boss/{name}", hydra_frame(name, stone))
		save(f"boss/{name}_fill", bar(172, 10, light))
	save("boss/phase_on", art(GEM, {"X": NIGHT[0], "h": SOUL[4], "m": SOUL[3], "d": SOUL[1]}))
	save("boss/phase_off", art(GEM, {"X": NIGHT[0], "h": CRYPT[2], "m": NIGHT[3], "d": NIGHT[1]}))
	save("ornament", ornament())
	save("bar_health", bar(64, 5, BLOOD))
	save("bar_monster", bar(64, 5, SOUL + [SOUL[4]]))
	icons()
	markers()
	wand()
	vitals()
	save("hud/hotbar", slots(9))
	pick = new(24, 23)
	box(pick, 0, 0, 24, 23, NIGHT[0])
	box(pick, 1, 1, 22, 21, SOUL[3])
	box(pick, 1, 1, 22, 1, SOUL[4])
	box(pick, 1, 21, 22, 1, SOUL[1])
	box(pick, 2, 2, 20, 19, SOUL[1])
	box(pick, 3, 3, 18, 17, (0, 0, 0, 0))
	save("hud/hotbar_selection", pick)
	one = slots(1)
	for side, x in (("left", 0), ("right", 7)):
		im = new(29, 24)
		im.paste(one, (x, 1))
		save(f"hud/hotbar_offhand_{side}", im)
	xp = new(182, 5, NIGHT[0])
	box(xp, 1, 1, 180, 3, NIGHT[3])
	save("hud/experience_bar_background", xp)
	fill = new(182, 5)
	fill.paste(bar(180, 3, SOUL + [SOUL[4]]), (1, 1))
	save("hud/experience_bar_progress", fill)
	save("widget/button", button(NIGHT[2], GOLD, NIGHT[4]), {"left": 7, "right": 7, "top": 4, "bottom": 4})
	save("widget/button_highlighted", button(hexes("1d3f4a")[0], [SOUL[0], SOUL[1], SOUL[2], SOUL[3], SOUL[4], SOUL[4]], SOUL[1]), {"left": 7, "right": 7, "top": 4, "bottom": 4})
	save("widget/button_disabled", button(NIGHT[1], grey, NIGHT[2]), {"left": 7, "right": 7, "top": 4, "bottom": 4})
	widgets(grey, [SOUL[0], SOUL[1], SOUL[2], SOUL[3], SOUL[4], SOUL[4]])
