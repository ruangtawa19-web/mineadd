"""HUD pemain: panel kristal di kiri atas, bar tombol, bar XP, dan makanan. Jalankan: python3 java/models/hud.py

Digambar ulang per piksel mengikuti gambar contoh dari Zero. Panel dan ikonnya dua kali lebih rapat daripada
piksel tampilan biasa; letaknya di layar diatur StatusPanel, jadi angka di sini dan di sana harus sama."""
from PIL import Image, ImageDraw

from ui import OUT, art, box, half, new, save, slots
from blok import hexes

INK = (11, 9, 16, 255)
STEEL = hexes("2b2730 4a4552 6f6976 98929d c4bfc7 eeebf0")
GEM = hexes("2a0a78 4a12c8 6a20f4 8f4cff b57cff e2c4ff")
WIDTH, HEIGHT, ROW, TOP = 214, 100, 19, 5


def outline(im, c=INK):
	"""Garis tepi satu piksel di sekeliling gambar."""
	mask, out = im.getchannel("A"), new(im.width, im.height)
	for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
		out.paste(c, (dx, dy), mask)
	out.alpha_composite(im)
	return out


def strips(im):
	"""Empat papan gelap tembus pandang berujung miring, bergaris tepi logam tipis."""
	px = im.load()
	for i in range(4):
		y0 = TOP + i * ROW
		for y in range(ROW - 1):
			start = 47 + (max(0, 8 - y) if i == 0 else max(0, y - 9) if i == 3 else 0)
			# Ujung kanan: takik kecil di atas, lalu miring ke dalam
			end = 203 - (4 if i else 0) + y if y < 3 else 212 - (4 if i else 0) - (y - 3) * 12 // 15
			for x in range(start, end + 1):
				px[x, y0 + y] = (24, 17, 27, 188)
			px[end, y0 + y] = STEEL[2 if y < 4 else 1]
			px[start, y0 + y] = STEEL[2]
			if y == 0:
				for x in range(start, end + 1):
					px[x, y0] = STEEL[3 if i == 0 else 1]
			if y == ROW - 2 and i == 3:
				for x in range(start, end + 1):
					px[x, y0 + y] = STEEL[2]
		if i < 3:
			for x in range(48, 198):
				px[x, y0 + ROW - 1] = (*STEEL[0][:3], 210)
		for x in range(203 - (4 if i else 0), 213 - (4 if i else 0)):
			px[x, y0 + 3] = STEEL[4 if x % 3 else 3]
	# Tutup logam yang sedikit menonjol di atas ikon hati dan di bawah ikon petir
	for y, step in ((TOP - 1, 1), (TOP + 4 * ROW - 1, -1)):
		for x in range(56, 71):
			px[x, y] = STEEL[4 if step > 0 else 2]
		px[55, y + step] = px[71, y + step] = STEEL[3]


def crystal(im):
	"""Permata ungu berbingkai perak, sulur di kedua sisi, dan gagang runcing di bawah."""
	px, cx, cy, w, h = im.load(), 25, 34, 24.5, 34
	# Sulur, digambar untuk sisi kiri lalu dicerminkan
	vine = [(17, 9), (16, 8), (14, 8), (12, 8), (10, 9), (9, 11), (9, 13), (10, 15), (11, 17), (11, 19), (13, 8), (11, 8), (15, 8), (9, 12), (9, 10), (10, 16), (11, 18), (10, 14), (8, 9), (7, 8),
		(7, 48), (7, 49), (7, 50), (7, 51), (7, 52), (7, 53), (7, 54), (8, 55), (9, 56), (10, 57), (11, 57), (12, 56), (12, 55), (11, 54), (10, 54), (6, 47), (5, 46),
		(16, 60), (16, 61), (17, 62), (17, 63), (18, 64), (19, 65), (20, 66), (20, 67), (21, 68), (22, 69), (22, 70), (23, 71)]
	layer = new(im.width, im.height)
	for i, (x, y) in enumerate(vine):
		layer.putpixel((x, y), STEEL[4 if i % 3 == 0 else 3])
		layer.putpixel((2 * cx - x, y), STEEL[3 if i % 3 == 0 else 2])
	# Gagang
	for y in range(66, 98):
		r = 3 if y < 70 else 2 if y < 74 else 1 if y < 86 else 2 if y < 91 else 1 if y < 95 else 0
		for x in range(cx - r, cx + r + 1):
			layer.putpixel((x, y), STEEL[4 if x < cx else 3 if x == cx else 2])
	im.alpha_composite(outline(layer))
	for y in range(HEIGHT):
		for x in range(cx * 2 + 1):
			dx, dy = x - cx, y - cy
			d = abs(dx) / w + abs(dy) / h
			if d > 1:
				continue
			left, up = dx < 0, dy < 0
			if d > 0.95:
				c = INK
			elif d > 0.79:
				tone = (4 if left else 3) if up else (3 if left else 2)
				c = STEEL[tone + (1 if d > 0.90 else -1 if d < 0.83 else 0)]
			elif d > 0.71:
				c = INK if d > 0.75 else GEM[0]
			elif d > 0.34:
				c = GEM[(4 if left else 2) if up else (1 if left else 2)]
				# Kilau di sisi terang, bayangan di ujung bawah
				if up and left and 0.38 < d < 0.50:
					c = GEM[5]
				elif up and d > 0.62:
					c = GEM[3]
				elif not up and not left and d < 0.44:
					c = GEM[4]
				elif not up and d > 0.60:
					c = GEM[1 if left else 1]
			else:
				c = GEM[(3 if left else 3) if up else (2 if left else 5)]
			if d < 0.71 and dx == 0:
				c = GEM[5 if up else 3]
			px[x, y] = c
	for x, y in ((cx - 8, cy - 12), (cx - 9, cy - 11), (cx - 7, cy - 13)):
		px[x, y] = (255, 250, 255, 255)


def polygons(w, h, *shapes):
	im = new(w, h)
	pen = ImageDraw.Draw(im)
	for c, points in shapes:
		pen.polygon(points, fill=c)
	return outline(im)


HEART = ["..rrr...rrr..", ".rhhrr.rrrrr.", "rhwhrrrrrrrrr", "rhhrrrrrrrrrd", "rhrrrrrrrrrrd", "rrrrrrrrrrrrd", ".rrrrrrrrrrd.", "..rrrrrrrrd..", "...rrrrrrd...", "....rrrrd....", ".....rrd.....", "......d......"]


def icons(im):
	"""Kotak ikon 15x16, satu di tiap baris."""
	red = {"r": (240, 22, 30, 255), "h": (255, 96, 92, 255), "w": (255, 214, 206, 255), "d": (160, 8, 22, 255)}
	heart = new(15, 14)
	heart.paste(art(HEART, red), (1, 1))
	shield = polygons(15, 17, (STEEL[4], [(1, 2), (7, 1), (13, 2), (13, 8), (11, 12), (7, 15), (3, 12), (1, 8)]), (STEEL[2], [(7, 3), (11, 4), (11, 8), (9, 11), (7, 13)]),
		(STEEL[3], [(3, 4), (6, 3), (6, 12), (4, 11), (3, 8)]))
	gem = polygons(15, 17, (GEM[3], [(7, 1), (12, 7), (12, 9), (7, 15), (2, 9), (2, 7)]), (GEM[5], [(7, 1), (4, 6), (7, 8)]), (GEM[4], [(2, 8), (4, 7), (6, 9), (6, 13)]),
		(GEM[1], [(8, 9), (12, 8), (8, 14)]))
	bolt = polygons(15, 17, ((250, 178, 24, 255), [(5, 1), (12, 1), (9, 6), (13, 6), (4, 15), (6, 9), (2, 9)]), ((255, 224, 98, 255), [(5, 1), (9, 1), (6, 7), (3, 8)]),
		((206, 124, 12, 255), [(12, 7), (13, 6), (5, 14), (7, 10)]))
	for i, icon in enumerate((heart, shield, gem, bolt)):
		im.alpha_composite(outline(icon), (54, TOP + i * ROW + (ROW - icon.height) // 2))


FOOD = [".XXX.....", "XrhbX....", "XrhbbX...", "XrbbbbX..", ".XbbbdX..", "..XbddXX.", "...XXXwX.", ".....XwvX", "......XX."]


def bottom():
	save("hud/hotbar", slots(9))
	pick = new(24, 23)
	box(pick, 0, 0, 24, 23, INK)
	pale = hexes("7f9480 a9bca8 cfdfcc f1fbee")
	box(pick, 1, 1, 22, 22, pale[1])
	box(pick, 1, 1, 22, 1, pale[3])
	box(pick, 1, 1, 1, 22, pale[3])
	box(pick, 22, 2, 1, 21, pale[2])
	box(pick, 2, 21, 21, 1, pale[2])
	box(pick, 3, 3, 18, 17, pale[0])
	box(pick, 4, 4, 16, 16, (0, 0, 0, 0))
	save("hud/hotbar_selection", pick)
	for side, x in (("left", 0), ("right", 7)):
		im = new(29, 24)
		im.paste(slots(1), (x, 1))
		save(f"hud/hotbar_offhand_{side}", im)
	leaf = hexes("28561c 4f9430 74c044 a6e468")
	for name, tones, cut in (("background", hexes("12201d 1a2e29 22382f 22382f"), hexes("0d1715")[0]), ("progress", leaf, leaf[0])):
		xp = new(182, 5, INK)
		for y, tone in ((1, 3), (2, 2), (3, 1)):
			box(xp, 1, y, 180, 1, tones[tone])
		for x in range(10, 180, 10):
			box(xp, x, 1, 1, 3, cut)
		save(f"hud/experience_bar_{name}", xp)
	void = {"X": INK, **{c: (38, 30, 28, 255) for c in "rhbdwv"}}
	meat = {"X": INK, "r": (196, 34, 34, 255), "h": (238, 92, 74, 255), "b": (176, 104, 52, 255), "d": (122, 66, 34, 255), "w": (246, 240, 226, 255), "v": (196, 184, 164, 255)}
	sick = {**meat, "r": (92, 112, 30, 255), "h": (150, 172, 62, 255), "b": (126, 132, 48, 255), "d": (80, 88, 30, 255)}
	for name, key in (("", meat), ("_hunger", sick)):
		full = art(FOOD, key)
		save(f"hud/food_empty{name}", art(FOOD, void))
		save(f"hud/food_full{name}", full)
		save(f"hud/food_half{name}", half(full, False))


if __name__ == "__main__":
	panel = new(WIDTH, HEIGHT)
	strips(panel)
	crystal(panel)
	icons(panel)
	save("vital/panel", panel)
	bottom()
