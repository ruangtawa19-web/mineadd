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


GEM = ["...X...", "..XhX..", ".XhmmX.", "XhmmmdX", ".XmmdX.", "..XdX..", "...X..."]
STAR = ["....X....", "...XhX...", "...XhX...", ".XXXmXXX.", "XhhmmmddX", ".XXXmXXX.", "...XdX...", "...XdX...", "....X...."]


def wand():
	"""Penanda di bawah bidikan: permata pukulan beruntun, bintang skill, dan bar pengisian."""
	void = {"X": NIGHT[0], "h": NIGHT[4], "m": NIGHT[3], "d": NIGHT[2]}
	on = {"X": NIGHT[0], "h": ARCANE[5], "m": ARCANE[3], "d": ARCANE[2]}
	full = {"X": ARCANE[4], "h": ARCANE[5], "m": ARCANE[5], "d": ARCANE[4]}
	save("combo_off", art(GEM, void))
	save("combo_on", art(GEM, on))
	save("combo_full", art(GEM, full))
	save("lance_off", art(STAR, void))
	save("lance_on", art(STAR, {"X": NIGHT[0], "h": GOLD[5], "m": GOLD[4], "d": GOLD[3]}))
	frame = new(38, 5, NIGHT[0])
	box(frame, 1, 1, 36, 3, NIGHT[3])
	save("charge_bar", frame)
	save("charge_fill", bar(36, 3, ARCANE))
	save("charge_full", bar(36, 3, GOLD))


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
	save("ornament", ornament())
	save("bar_health", bar(64, 5, BLOOD))
	save("bar_monster", bar(64, 5, SOUL + [SOUL[4]]))
	icons()
	wand()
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
