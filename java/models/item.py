"""Semua item Mineadd: gambar piksel, model 3D di tangan, dan ikon. Jalankan: python3 java/models/item.py

Referensi yang dipelajari (hanya ide, tidak ada gambar yang disalin): pembagian jenis senjata di Simply Swords (tombak jauh, belati cepat,
palu berat), pembagian tongkat per elemen di Iron's Spells, dan aturan gambar item Minecraft: cahaya dari kiri atas, garis tepi
berwarna gelap dari bahannya sendiri, bukan hitam.

Senjata digambar 32x32, lalu tiap piksel diberi tebal: bilah tipis, gagang sedang, permata menonjol. Dari situ dibuat model kubus,
jadi di tangan benar-benar 3D tetapi di tas tetap gambar piksel yang rapi. Piksel yang menyala ditandai tintindex 1 (lihat client/render/GearRender)."""
import json, math

from PIL import Image

from blok import ASSETS, DATA, GOLD, hexes, write

STEEL = hexes("1b2130 37435a 5d6e88 8c9fb6 bccbd9 f0f7fb")
AZURE = hexes("10243d 1c4a78 2f78b4 58a9dc 9bdcf5 effcff")
WOOD = hexes("1f1418 3a2622 57392d 7a533c 9c7250 bf9670")
THORN = hexes("12251f 1f4433 33683f 57933f 93c24c dcf08a")
VENOM = hexes("2a1240 56218a 8a3bc4 b96bea e0a8ff fbe9ff")
BASALT = hexes("150f12 2a1e20 42302f 5e4642 7d625a a38a7c")
LAVA = hexes("4a1210 9c2413 e0521a ff9630 ffd05c fff6c4")
PRISM = hexes("2a2b5e 4a55a6 7b8fe0 a9c8f7 d6effe ffffff")
ROSE = hexes("4a1f56 8a3c8c c768b4 f09ccc ffd0e2 fff4f8")
UMBRA = hexes("0f0b19 211936 382c58 57457f 8068ab b09ad6")
GHOST = hexes("123a44 1b7280 35b3b0 74e6d2 bffbe8 f4fffa")
BONE = hexes("2e2628 62534c 978470 c4b294 e6dabd fffbea")
BLOOD = hexes("3a0a18 7a1428 b8203a e8475a ff8e90 ffe0dc")
STORM = hexes("2a2350 4c3fa0 7a68e0 b0a0ff ffe66a fffbd6")
MANA = hexes("0c1440 1c2f86 2f56c8 4f86f0 8fbcff dcecff")
FROST = hexes("163048 2b6690 4fa3cc 8fd6ee ccf4fc ffffff")
CLOTH = hexes("141b36 22305c 34498a 4d69b4 7494d6 a9c4f0")
LEATHER = hexes("17141c 2a2530 413a48 5d5463 7c7280 a0969f")


class Art:
	"""Kanvas piksel. Tiap piksel menyimpan warna, warna garis tepinya, tebalnya, dan apakah menyala."""

	def __init__(self, n=32):
		self.n, self.px = n, {}

	def put(self, x, y, pal, tone, depth=1.0, glow=False):
		if 0 <= x < self.n and 0 <= y < self.n:
			self.px[x, y] = (pal[max(0, min(5, tone))], pal[0], depth, glow)

	def region(self, inside, pal, tone, depth=1.0, glow=False):
		"""inside(x, y) dan tone(x, y) dalam piksel, y ke bawah."""
		for x in range(self.n):
			for y in range(self.n):
				if inside(x, y):
					self.put(x, y, pal, tone(x, y) if callable(tone) else tone, depth, glow)
		return self

	def along(self, start, end, left, right, pal, tone=None, depth=1.0, glow=False):
		"""Bagian yang memanjang dari kiri bawah (0) ke kanan atas (2n-2). left/right: lebar ke sisi terang dan gelap,
		angka atau fungsi dari 0..1. tone(d, s): nada warna; d negatif = sisi terang."""
		tone = tone or (lambda d, s: 4 if d < 0 else 3 if d == 0 else 2)
		for x in range(self.n):
			for y in range(self.n):
				s, d = x + self.n - 1 - y, x - (self.n - 1 - y)
				if start <= s <= end:
					t = (s - start) / max(1, end - start)
					lo, hi = (w(t) if callable(w) else w for w in (left, right))
					if -lo <= d <= hi:
						self.put(x, y, pal, tone(d, s), depth, glow)
		return self

	def text(self, x, y, rows, key, depth=1.0, mirror=False):
		"""key: huruf -> (palet, nada, menyala). mirror: baris hanya separuh kiri; sisi kanannya satu nada lebih gelap."""
		for j, row in enumerate(rows):
			for i, ch in enumerate(row):
				if ch in key:
					pal, tone, glow = key[ch]
					self.put(x + i, y + j, pal, tone, depth, glow)
					if mirror:
						self.put(x + 2 * len(row) - 1 - i, y + j, pal, tone if glow else max(1, tone - 1), depth, glow)
		return self

	def outline(self, depth=0.7):
		edge = {}
		for (x, y), (_, dark, _, _) in self.px.items():
			for k in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
				if k not in self.px and 0 <= k[0] < self.n and 0 <= k[1] < self.n:
					edge[k] = (dark, dark, depth, False)
		self.px.update(edge)
		return self

	def image(self):
		im = Image.new("RGBA", (self.n, self.n))
		for k, (c, *_) in self.px.items():
			im.putpixel(k, c)
		return im

	def boxes(self):
		"""Gabungkan piksel setebal sama menjadi kotak sebesar mungkin."""
		left, out = dict(self.px), []
		while left:
			x, y = min(left, key=lambda k: (k[1], k[0]))
			kind = left[x, y][2:]
			same = lambda a, b: (a, b) in left and left[a, b][2:] == kind
			best = (0, 1, 1)
			wide = self.n
			for h in range(1, self.n - y + 1):
				w = 0
				while w < wide and same(x + w, y + h - 1):
					w += 1
				if not w:
					break
				wide = w
				best = max(best, (w * h, w, h))
			_, w, h = best
			for a in range(x, x + w):
				for b in range(y, y + h):
					del left[a, b]
			out.append((x, y, w, h, *kind))
		return out

	def model(self, name, display):
		u = 16 / self.n
		r = lambda v: round(v, 4)
		elements = []
		for x, y, w, h, depth, glow in self.boxes():
			thin = lambda cells: any(self.px.get(c, (0, 0, 0))[2] < depth for c in cells)
			x0, x1, y0, y1 = x * u, (x + w) * u, y * u, (y + h) * u
			faces = {"south": [x0, y0, x1, y1], "north": [x1, y0, x0, y1]}
			if thin([(a, y - 1) for a in range(x, x + w)]):
				faces["up"] = [x0, y0, x1, y0 + u]
			if thin([(a, y + h) for a in range(x, x + w)]):
				faces["down"] = [x0, y1 - u, x1, y1]
			if thin([(x - 1, b) for b in range(y, y + h)]):
				faces["west"] = [x0, y0, x0 + u, y1]
			if thin([(x + w, b) for b in range(y, y + h)]):
				faces["east"] = [x1 - u, y0, x1, y1]
			elements.append({"from": [r(x0), r(16 - y1), r(8 - depth * u / 2)], "to": [r(x1), r(16 - y0), r(8 + depth * u / 2)],
				"faces": {k: {"uv": [r(v) for v in uv], "texture": "#t", **({"tintindex": 1} if glow else {})} for k, uv in faces.items()}})
		tex = f"mineadd:item/{name}"
		return {"gui_light": "front", "textures": {"t": tex, "particle": tex}, "elements": elements, "display": display}


def spin(rot, v):
	"""Urutan putaran sama dengan Minecraft: x dikali y dikali z."""
	x, y, z = v
	a, b, c = (math.radians(q) for q in rot)
	x, y = x * math.cos(c) - y * math.sin(c), x * math.sin(c) + y * math.cos(c)
	x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b)
	y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
	return x, y, z


def held(grip, third=1.7, first=.85):
	"""Letak di tangan. grip: titik genggam sepanjang batang (0..62). Titik itu dibawa ke tempat gagang pedang bawaan digenggam."""
	g = grip / 62 * 16 - 8
	def hand(rot, move, normal, scale):
		a, b = spin(rot, [-4.5 * normal] * 2 + [0]), spin(rot, [g * scale] * 2 + [0])
		return {"rotation": rot, "translation": [round(m + p - q, 3) for m, p, q in zip(move, a, b)], "scale": [scale] * 3}
	near, far = hand([0, -90, 55], [0, 4, .5], .85, third), hand([0, -90, 25], [-.6, 3.2, .6], .68, first)
	left = lambda d: {**d, "rotation": [d["rotation"][0], -d["rotation"][1], -d["rotation"][2]]}
	return {"thirdperson_righthand": near, "thirdperson_lefthand": left(near), "firstperson_righthand": far, "firstperson_lefthand": left(far),
		"ground": {"translation": [0, 3, 0], "scale": [.8] * 3}, "fixed": {"rotation": [0, 180, 0], "scale": [1.2] * 3}, "gui": {"scale": [1] * 3}}


BOW = {"thirdperson_righthand": {"rotation": [-80, 260, -40], "translation": [-1, -2, 2.5], "scale": [1.3] * 3},
	"thirdperson_lefthand": {"rotation": [-80, -280, 40], "translation": [-1, -2, 2.5], "scale": [1.3] * 3},
	"firstperson_righthand": {"rotation": [0, -90, 25], "translation": [-.6, 3.2, .6], "scale": [.7] * 3},
	"firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [-.6, 3.2, .6], "scale": [.7] * 3},
	"ground": {"translation": [0, 3, 0], "scale": [.7] * 3}, "fixed": {"rotation": [0, 180, 0], "scale": [1.1] * 3}, "gui": {"scale": [1] * 3}}

# ---- Senjata ----


def blade(d, s):
	"""Bilah: tepi terang di kiri atas, alur gelap di tengah."""
	return 5 if d <= -3 else 4 if d < -1 else 2 if d <= 0 else 3 if d <= 2 else 2


def wrap(pal_every=4):
	return lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (2 if s % pal_every < 1 else 0)


def gem(a, x, y, pal, r=1, depth=3.0):
	"""Permata belah ketupat menonjol, berpusat di x, y."""
	for i in range(-r, r + 1):
		for j in range(-r, r + 1):
			if abs(i) + abs(j) <= r:
				a.put(x + i, y + j, pal, 5 if i + j < 0 else 4 if i + j == 0 else 3, depth, True)


def azure_dagger():
	a = Art()
	a.along(6, 20, 1, 1, CLOTH, wrap(4), 2)
	a.along(2, 6, 2, 2, GOLD, depth=2.6)
	a.along(24, 58, lambda t: 5 - 5 * t ** 2.2, lambda t: 4 - 4 * t ** 1.6, AZURE, blade, 1.2)
	a.along(26, 46, 0, 1, FROST, lambda d, s: 5 if s % 6 < 4 else 4, 1.4, True)
	# Pelindung tangan berbentuk sayap
	a.along(20, 24, 7, 7, GOLD, lambda d, s: 5 if d < -4 else 4 if d < 0 else 3, 2.4)
	a.along(24, 27, lambda t: 9 - 2 * t, -6, GOLD, lambda d, s: 4, 2)
	a.along(24, 27, -6, lambda t: 9 - 2 * t, GOLD, lambda d, s: 2, 2)
	gem(a, 11, 20, FROST, 1)
	return a.outline(), held(13, 1.15, .65)


def thorn_spear():
	a = Art()
	a.along(1, 42, 1, 1, WOOD, lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (s % 9 == 0), 1.6)
	# Sulur melilit batang
	for s in range(6, 40):
		k = round(2.2 * math.sin(s * .55))
		x = (s + k) // 2
		a.put(x, a.n - 1 - (s - x), THORN, 4 if k < 0 else 3, 2.4)
	for s, side in ((12, -4), (19, 4), (26, -4), (33, 4)):
		x = (s + side) // 2
		a.put(x, a.n - 1 - (s - x), THORN, 5, 1)
	a.along(40, 61, lambda t: 5 * math.sin(math.pi * min(1, .28 + t * .75)), lambda t: 5 * math.sin(math.pi * min(1, .28 + t * .75)), THORN, blade, 1.2)
	a.along(43, 56, 0, 1, VENOM, lambda d, s: 4 if s % 4 else 5, 1.5, True)
	a.along(38, 42, 4, 4, WOOD, lambda d, s: 4 if d < 0 else 2, 2.6)
	a.along(34, 41, -4, lambda t: 5 + 3 * t, THORN, lambda d, s: 3, 1.2)
	a.along(34, 41, lambda t: 5 + 3 * t, -4, THORN, lambda d, s: 5, 1.2)
	return a.outline(), held(20, 1.9, .9)


def ember_greatsword():
	a = Art()
	a.along(5, 16, 1, 1, LEATHER, wrap(4), 2.2)
	a.along(1, 5, 3, 3, BASALT, depth=3)
	edge = lambda t: 6 - 1.4 * math.sin(math.pi * t / .74) if t < .74 else 7 * (1 - (t - .74) / .26)
	a.along(20, 60, edge, edge, BASALT, lambda d, s: 5 if d <= -5 or s - d > 60 else 4 if d <= -3 else 1 if d >= 5 else 3 if (s * 7 + d * 5) % 11 else 2, 1.8)
	# Retakan lava di sepanjang bilah
	for s in range(22, 54):
		k = round(2.4 * math.sin(s * .5) + 1.2 * math.sin(s * 1.3))
		for d, tone in ((k, 5), (k + 1, 4), (k - 1, 3), (k + 2, 3)):
			if (s + d) % 2 == 0:
				x = (s + d) // 2
				a.put(x, a.n - 1 - (s - x), LAVA, tone, 2, True)
	for s, side in ((30, 1), (38, -1)):
		for i in range(2, 5):
			x = (s + i + side * i) // 2
			a.put(x, a.n - 1 - (s + i - x), LAVA, 5 - i // 2, 2, True)
	a.along(16, 21, 10, 10, BASALT, lambda d, s: 5 if d < -7 else 4 if d < -2 else 3 if d < 4 else 2, 3)
	a.along(21, 24, 11, -8, BASALT, lambda d, s: 4, 2.4)
	a.along(21, 24, -8, 11, BASALT, lambda d, s: 2, 2.4)
	gem(a, 9, 21, LAVA, 2, 4)
	return a.outline(1), held(11, 1.75, .9)


def umbra_scythe():
	a = Art()
	a.along(1, 50, 1, 1, UMBRA, lambda d, s: (5 if d < 0 else 4 if d == 0 else 3) - (s % 11 == 0) * 2, 1.8)
	a.along(14, 26, 1, 1, LEATHER, wrap(3), 2.2)
	a.along(1, 4, 2, 2, BONE, depth=2.4)
	# Bilah sabit: di dalam lingkaran besar, di luar lingkaran kecil
	far = lambda x, y, cx, cy: math.hypot(x - cx, y - cy)
	inside = lambda x, y: far(x, y, 14.5, 17.5) <= 16 and far(x, y, 15.6, 22.5) > 17.4 and x <= 27
	a.region(inside, STEEL, lambda x, y: 5 if far(x, y, 15.6, 22.5) < 18.6 else 4 if far(x, y, 15.6, 22.5) < 19.6 else 2, 1)
	a.region(lambda x, y: inside(x, y) and 14.3 < far(x, y, 14.5, 17.5) <= 15.3 and x > 5, GHOST, lambda x, y: 4 if (x + y) % 5 else 5, 1.3, True)
	a.region(lambda x, y: inside(x, y) and far(x, y, 14.5, 17.5) > 15.3, UMBRA, 3, 1.2)
	# Tengkorak burung di sambungannya
	a.text(21, 3, ["..5555..", ".554443.", "55x44x33", "544443322", ".5443322", "..5432..", "...53..."], {**{str(i): (BONE, i, False) for i in range(6)}, "x": (GHOST, 5, True)}, 3)
	return a.outline(), held(20, 1.8, .9)


def warden_hammer():
	a = Art()
	a.along(1, 44, 1, 1, WOOD, lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (s % 7 == 0), 2)
	a.along(8, 20, 1, 1, LEATHER, wrap(3), 2.4)
	a.along(1, 4, 3, 3, GOLD, depth=3)
	# Kepala palu: balok batu nisan melintang, diikat emas
	a.along(36, 48, 13, 13, BONE, lambda d, s: 5 if s >= 47 else (4 if d < -4 else 3 if d < 6 else 2) - (s < 38), 5)
	a.along(35, 49, 13, -10, GOLD, lambda d, s: 5 if s > 45 else 4 if s > 38 else 3, 6)
	a.along(35, 49, -10, 13, GOLD, lambda d, s: 4 if s > 45 else 3 if s > 38 else 2, 6)
	a.along(34, 51, 3, 3, GOLD, lambda d, s: 5 if d < -2 else 3 if d < 3 else 2, 6)
	a.along(50, 55, lambda t: 3 - 3 * t, lambda t: 3 - 3 * t, GOLD, depth=3)
	gem(a, 21, 10, GHOST, 1, 7)
	for s, d in ((40, -6), (42, -6), (44, -6), (42, -8), (42, -4), (40, 6), (42, 6), (44, 6), (42, 8), (42, 4)):
		x = (s + d) // 2
		a.put(x, a.n - 1 - (s - x), GHOST, 4, 5.6, True)
	return a.outline(4), held(14, 1.7, .8)


def crystal_bow(pull):
	"""Busur menghadap kiri atas seperti busur bawaan; pull 0 = belum ditarik, 1 sampai 3 = makin tertarik."""
	a = Art()
	curve = [0, 1, 2, 3][pull]
	# d negatif = sisi luar busur. Batangnya melengkung dari ujung ke ujung.
	for s in range(5, 58):
		t = (s - 31) / 27
		mid = -13 + 9 * t * t + curve * (t * t)
		fat = 3.4 - 2 * abs(t)
		for d in range(-30, 20):
			if (s + d) % 2 == 0 and abs(d - mid) <= fat:
				x = (s + d) // 2
				a.put(x, a.n - 1 - (s - x), PRISM, 5 if d < mid - 1 else 4 if d < mid + .5 else 2, 2)
	for t, r in ((-.55, 2), (.55, 2), (-.8, 1), (.8, 1)):
		s = round(31 + 27 * t)
		d = round(-13 + 9 * t * t + curve * t * t) - 3
		gem(a, (s + d) // 2, a.n - 1 - (s - (s + d) // 2), ROSE, r, 2.6)
	a.along(26, 36, 16, -9, GOLD, lambda d, s: 5 if d < -14 else 4 if d < -11 else 3, 2.8)
	# Tali: dari dua ujung ke titik tarik
	ends, back = -4 + curve, [-4, 3, 8, 13][pull]
	for s in range(4, 59):
		d = round(ends + (back - ends) * (1 - abs(s - 31) / 27))
		x = (s + d) // 2
		a.put(x, a.n - 1 - (s - x), FROST, 5, .6, True)
	if pull:
		for d in range(-25, back + 1):
			for s in (31, 32):
				if (s + d) % 2 == 0:
					x = (s + d) // 2
					a.put(x, a.n - 1 - (s - x), ROSE if d < -19 else PRISM, 5 if d < -19 or d > back - 4 else 4, 1.4, d < -19)
	return a.outline(.5), BOW


# ---- Tongkat ----


def shaft(a, pal, end=42, ring=GOLD):
	a.along(1, end, 1, 1, pal, lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (s % 8 == 0), 1.8)
	a.along(1, 4, 2, 2, ring, depth=2.6)
	for s in (18, 27):
		a.along(s, s + 2, 2, 2, ring, depth=2.6)


def staff_frost():
	a = Art()
	shaft(a, FROST, 44, STEEL)
	# Kepingan salju enam lengan
	for ang in range(0, 180, 45):
		dx, dy = round(math.cos(math.radians(ang)), 3), round(math.sin(math.radians(ang)), 3)
		for r in range(-8, 9):
			x, y = round(23 + dx * r), round(8 + dy * r)
			a.put(x, y, FROST, 5 if abs(r) < 4 else 4 if abs(r) < 7 else 3, 1.6, abs(r) < 7)
	for x, y in ((23, 3), (23, 13), (18, 8), (28, 8)):
		for i, j in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
			a.put(x + i, y + j, FROST, 4 if i + j < 1 else 3, 1.6)
	gem(a, 23, 8, FROST, 2, 4)
	return a.outline(), held(22, 1.75, .8)


def staff_ember():
	a = Art()
	shaft(a, BASALT, 42, LAVA)
	# Cakar basal yang menggenggam bola bara
	far = lambda x, y: math.hypot(x - 23, y - 8)
	a.region(lambda x, y: 5.4 < far(x, y) <= 8.4 and not (x > 22 and y < 9 and abs((x - 23) + (y - 8)) < 7), BASALT, lambda x, y: 5 if x + y < 25 else 4 if x + y < 32 else 2, 2.4)
	a.region(lambda x, y: far(x, y) <= 4.4, LAVA, lambda x, y: 5 if math.hypot(x - 22, y - 7) < 2 else 4 if far(x, y) < 3.2 else 3, 5, True)
	for x, y, t in ((27, 3, 4), (28, 1, 5), (25, 1, 3), (30, 4, 3)):
		a.put(x, y, LAVA, t, 1.4, True)
	return a.outline(), held(22, 1.75, .8)


def staff_storm():
	a = Art()
	shaft(a, UMBRA, 40)
	# Garpu emas bercabang dua dengan petir di antaranya
	a.along(35, 39, lambda t: 3 + 7 * t, lambda t: 3 + 7 * t, GOLD, lambda d, s: 5 if d < -4 else 4 if d < 0 else 2, 2.8)
	a.along(39, 50, 11, -8, GOLD, lambda d, s: 5 if d < -10 else 4, 2)
	a.along(39, 50, -8, 11, GOLD, lambda d, s: 3 if d < 10 else 2, 2)
	a.along(50, 54, lambda t: 11 - 5 * t, lambda t: -8 + 4 * t, GOLD, lambda d, s: 5, 2)
	a.along(50, 54, lambda t: -8 + 4 * t, lambda t: 11 - 5 * t, GOLD, lambda d, s: 3, 2)
	for s in range(41, 61):
		k = [0, 2, 3, 1, 0, -2, -3, -1][s // 2 % 8]
		for d in (k, k + 1):
			if (s + d) % 2 == 0:
				x = (s + d) // 2
				a.put(x, a.n - 1 - (s - x), STORM, 5 if d == k else 4, 2.4, True)
	gem(a, 18, 13, STORM, 1, 4)
	return a.outline(), held(22, 1.75, .8)


def staff_umbra():
	a = Art()
	shaft(a, UMBRA, 42, BONE)
	# Bulan sabit mengurung bola jiwa
	far = lambda x, y, cx, cy: math.hypot(x - cx, y - cy)
	a.region(lambda x, y: far(x, y, 22, 9) <= 9 and far(x, y, 24.5, 6.5) > 7, UMBRA, lambda x, y: 5 if x < 16 or y > 15 and x < 20 else 4 if x + y < 29 else 3, 2.4)
	a.region(lambda x, y: far(x, y, 25, 6) <= 3.3, GHOST, lambda x, y: 5 if far(x, y, 24, 5) < 1.6 else 4 if far(x, y, 25, 6) < 2.6 else 3, 4, True)
	for x, y in ((15, 5), (16, 12), (26, 15)):
		gem(a, x, y, GHOST, 0, 3)
	return a.outline(), held(22, 1.75, .8)


# ---- Ikon 16x16 ----
DIGITS = lambda pal: {str(i): (pal, i, False) for i in range(6)}
LETTERS = lambda pal: {c: (pal, i + 1, False) for i, c in enumerate("abcde")}
LIGHT = lambda pal: {c: (pal, i + 2, True) for i, c in enumerate("wxyz")}

MATERIALS = {
	"azure_shard": (AZURE, FROST, FROST, ["........55....", ".......5543...", "..55..55433...", ".5543.5z433...", ".5z43554432...", ".5443z54332.5.", ".54435z433255.", "..54354432543.",
		"..5435433.543.", "...435432543..", "...435432.52..", "....3543543...", "....354332....", ".....2222....."]),
	"venom_fang": (BONE, THORN, VENOM, ["..dd..........", ".deedc........", ".cedcba.......", "..cbba55......", "...ba5544.....", "....55444.....", ".....54443....", ".....54433....", "......4433....",
		"......5433....", ".......433....", ".......4x.....", "........y.....", "........w....."]),
	"crystal_heart": (PRISM, ROSE, ROSE, ["..555....444..", ".54443..43332.", "54zz443433322.", "5zyyx4433wx321", "5zyyxx43wwx321", "54yxx543wwx321", ".54xxz54xx321.", "..54xyzyx321..", "...54xyx321...",
		"....54x321....", ".....5421.....", "......31......"]),
	"ember_core": (BASALT, BASALT, LAVA, ["....55554.....", "..5544z4443...", ".554zy44x432..", ".54zyy4xx432..", "544yz5zxw4321.", "54445zzzx4321.", "4zy4zzzzyxx21.", "4yx4yzzyxww21.", "43444yyx43321.",
		".43x4xx4x321..", ".433xw43w21...", "..3322w2221...", "....22111....."]),
	"umbra_essence": (UMBRA, UMBRA, GHOST, ["......5.......", ".....55.......", "....554..4....", "...5543.44....", "..5543..43....", "..554345433...", ".5543zz54332..", ".554zyyz4332..", ".55zy33yz432..",
		".54zy3wyz432..", ".544zyyz4322..", "..4434444321..", "...33332221...", ".....2211....."]),
	"warden_bone": (BONE, GOLD, GHOST, [".........55...", "........5443..", "....55..54433.", "...5443.55433.", "...54435544...", "....334443....", ".....cz33.....", "....deyb......", "...554dcb.....",
		".5.5443.......", "555443........", "544433........", ".54332........", "..322........."]),
	"arcane_ingot": (UMBRA, GOLD, AZURE, ["..............", "..............", "......555555..", ".....5444443..", "....54yyz4432.", "...54wzyx4332.", "..54444443332.", ".555555543322.", ".44444443332..", ".34444443322...",
		".333333322....", ".3333333222...", ".222222222...."]),
}

# Botol tiap ramuan berbeda bentuknya, supaya terbaca dari siluet: bulat, tinggi, kotak, tengkorak, sabit
POTIONS = {
	"potion_blood": (BLOOD, BLOOD, ["....bcb.....", "....cdb.....", "....545.....", "....535.....", "...55335....", ".55zyx3355..", ".5zyyxx335..", "5zyyyxxw335.", "5yyyyxxw335.", "5yyyxxww335.", ".5xxxwww35..", ".55wwww355..", "...55555...."]),
	"potion_mana": (MANA, MANA, ["....bcb.....", "....cdb.....", "...55555....", "....535.....", "....535.....", "...53335....", "...5zy35....", "..5zyyx35...", "..5zyyx35...", ".5zyyyxw35..", ".5yyyxxw35..", ".5yyxxww35..", ".555555555.."]),
	"potion_stone": (STEEL, GOLD, ["....bcb.....", "....cdb.....", "...55555....", ".555333555..", ".5333333335.", ".5zzyyxx335.", ".5zyyyxxw35.", ".5e5yyx5e35.", ".5yyyxxww35.", ".5yxxxwww35.", ".5e5xww5e35.", ".5555555555."]),
	"potion_rage": (LAVA, LAVA, ["....bcb.....", "....cdb.....", "....545.....", "5...535...5.", "55.55355.55.", ".555zyx5555.", ".5zzyyxx335.", ".5z5yyx5w35.", "..5yyyxxw5..", "..5yxxxww5..", "...5xwww5...", "....5ww5....", ".....55....."]),
	"potion_shadow": (GHOST, UMBRA, [".....bcb....", ".....cdb....", ".....545....", "....5335....", "..553335....", ".53zy35.....", "5zyyx5......", "5zyx5.......", "5yyx5.....5.", "5yyxw5...55.", ".5yxxw55535.", "..5xxwww35..", "...555555..."]),
}

# Separuh kiri ikon zirah, 7 kolom; kolom terakhir di tengah
ARMOR = {
	"azure": (CLOTH, GOLD, FROST, {
		"helmet": ["......5", ".....54", "....543", "...5543", "..55433", "..54433", ".55eeee", ".54cc.y", ".543111", ".54211.", ".5421..", ".5432..", "..43..."],
		"chestplate": ["...5...", ".5544..", "55443ed", "5443e55", "443.e4y", "443.e4z", "43..e4y", "dd..e43", "....e43", "....ddd", "...5543", "...5443", "..55433", "..ddddd"],
		"leggings": ["..ddddd", "..edcyc", "..54433", "..54433", ".554433", ".55443.", ".55443.", ".5443..", "55443..", "5443...", "5443...", "ddd...."],
		"boots": [".......", ".......", ".......", ".......", "..ddd..", "..543..", "..543..", "..543..", ".5543..", "55443..", "54433..", "e3333..", ".cccc.."]}),
	"ember": (BASALT, STEEL, LAVA, {
		"helmet": ["5......", "54.....", "543...5", "543.555", ".545554", "..55444", "..54444", "..5zz44", "..5.xx4", "..54.44", "..544y4", "..433y4", "...33w3"],
		"chestplate": [".555...", "55444..", "5444354", "5yx3544", "4443544", "333.5yx", "...54zy", "..543yx", "..54.44", "...5434", "...43y3", "..ddddd", "..bcbcb", "..33.33"],
		"leggings": ["..ddddd", "..bccyc", "..55444", ".555443", ".54443.", ".5yx43.", ".54433.", ".5443..", ".5xw3..", ".5443..", ".4433..", "..33..."],
		"boots": [".......", ".......", ".......", "..554..", ".5543..", ".5yx3..", ".5443..", ".5443..", "55443..", "554433.", "544433.", "4yxyx3.", "222222."]}),
	"umbra": (UMBRA, LEATHER, GHOST, {
		"helmet": ["......5", "....555", "...5544", "..55443", "..5443.", ".5543..", ".543...", ".543zy.", ".543.x.", ".543...", ".554ddc", "..54dcb", "...5cb."],
		"chestplate": [".......", "..55...", ".5543.5", "55443d5", "5443ed4", "443.3ed", "32..43e", "....54d", "...554y", "...543x", "...bccc", "...5443", "..5543.", "..54..."],
		"leggings": [".......", "..ddddd", "..ccbyb", "..54433", "..54433", "..5dd3.", "..5443.", "..544..", "..5dd..", "..544..", "..543..", "...3..."],
		"boots": [".......", ".......", ".......", ".......", "..dcc..", "..543..", "..dcc..", "..543..", "..543..", ".5543..", "55443..", "4xx33..", ".2222.."]}),
}


def icon(name, art, parent="generated"):
	art.outline().image().save(ASSETS / f"textures/item/{name}.png")
	write(ASSETS / f"models/item/{name}.json", {"parent": f"minecraft:item/{parent}", "textures": {"layer0": f"mineadd:item/{name}"}})


def mesh(name, model):
	"""Ribuan kubus kecil: ditulis satu baris saja."""
	(ASSETS / f"models/item/{name}.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")


def solid(name, made):
	art, display = made
	art.image().save(ASSETS / f"textures/item/{name}.png")
	model = art.model(name, display)
	mesh(name, model)
	return model


SOLID = {f.__name__: f for f in (azure_dagger, thorn_spear, ember_greatsword, umbra_scythe, warden_hammer, staff_frost, staff_ember, staff_storm, staff_umbra)}


def build():
	for name, make in SOLID.items():
		solid(name, make())
	for pull in (1, 2, 3):
		solid(f"crystal_bow_{pull}", crystal_bow(pull))
	bow = solid("crystal_bow", crystal_bow(0))
	bow["overrides"] = [{"predicate": {"pulling": 1, **({"pull": p} if p else {})}, "model": f"mineadd:item/crystal_bow_{i}"} for i, p in ((1, 0), (2, .65), (3, .9))]
	mesh("crystal_bow", bow)
	for name, (main, second, light, rows) in MATERIALS.items():
		icon(name, Art(16).text(1, 1, rows, {**DIGITS(main), **LETTERS(second), **LIGHT(light)}))
	for name, (glass, juice, rows) in POTIONS.items():
		icon(name, Art(16).text(2, 1, rows, {**DIGITS(FROST), **LETTERS(WOOD), **LIGHT(glass), "e": (juice, 4, False)}))
	for set_name, (main, second, light, parts) in ARMOR.items():
		for part, rows in parts.items():
			icon(f"{set_name}_{part}", Art(16).text(1, 1, rows, {**DIGITS(main), **LETTERS(second), **LIGHT(light)}, mirror=True))


# ---- Resep, drop, peti, dan tag ----
MC = lambda *names: [f"minecraft:{n}" for n in names]
KEYS = {"I": "minecraft:iron_ingot", "G": "minecraft:gold_ingot", "S": "minecraft:stick", "L": "minecraft:leather", "T": "minecraft:string", "B": "minecraft:blaze_rod",
	"D": "minecraft:diamond", "W": "minecraft:white_wool", "N": "minecraft:bone_block", "A": "mineadd:arcane_ingot",
	"z": "mineadd:azure_shard", "v": "mineadd:venom_fang", "c": "mineadd:crystal_heart", "e": "mineadd:ember_core", "u": "mineadd:umbra_essence", "w": "mineadd:warden_bone"}
SHAPED = {
	"azure_dagger": [" z", "A "], "thorn_spear": [" vv", " Av", "S  "], "ember_greatsword": [" eA", "eAe", "Se "], "umbra_scythe": ["AAu", " Su", "S  "],
	"warden_hammer": ["wNw", "wAw", " S "], "crystal_bow": [" cT", "A T", " cT"],
	"staff_frost": [" zD", " Az", "S  "], "staff_ember": [" ee", " Ae", "B  "], "staff_storm": ["GcG", " A ", " S "], "staff_umbra": [" uu", " Au", "S  "],
}
PIECES = {"helmet": ["###", "# #"], "chestplate": ["# #", "#o#", "###"], "leggings": ["###", "#o#", "# #"], "boots": ["# #", "#o#"]}
SETS = {"azure": ("W", "z"), "ember": ("I", "e"), "umbra": ("L", "u")}
BREWS = {"potion_blood": MC("glistering_melon_slice", "sweet_berries"), "potion_mana": ["mineadd:azure_shard", *MC("lapis_lazuli")], "potion_stone": MC("obsidian", "iron_ingot"),
	"potion_rage": ["mineadd:venom_fang", *MC("blaze_powder")], "potion_shadow": ["mineadd:umbra_essence", *MC("fermented_spider_eye")]}
MOVES = {"dagger": ["azure_dagger"], "spear": ["thorn_spear"], "greatsword": ["ember_greatsword"], "scythe": ["umbra_scythe"], "hammer": ["warden_hammer"], "bow": ["crystal_bow"],
	"staff": ["staff_frost", "staff_ember", "staff_storm", "staff_umbra"]}


def recipes():
	made = {}
	for name, pattern in SHAPED.items():
		made[name] = (pattern, 1)
	for set_name, (cloth, gem_key) in SETS.items():
		for part, rows in PIECES.items():
			# Helm tidak punya lubang tengah di pola bawaan, jadi bahannya di tengah atas
			made[f"{set_name}_{part}"] = ([cloth + gem_key + cloth, f"{cloth} {cloth}"] if part == "helmet" else [r.replace("#", cloth).replace("o", gem_key) for r in rows], 1)
	for name, (pattern, count) in made.items():
		used = sorted(set("".join(pattern)) - {" "})
		write(DATA / f"mineadd/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {k: {"item": KEYS[k]} for k in used},
			"pattern": pattern, "result": {"id": f"mineadd:{name}", "count": count}})
	loose = {"arcane_ingot": (MC("iron_ingot", "gold_ingot", "amethyst_shard", "amethyst_shard"), 1), **{k: (["minecraft:glass_bottle"] * 2 + v, 2) for k, v in BREWS.items()}}
	for name, (parts, count) in loose.items():
		write(DATA / f"mineadd/recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": p} for p in parts],
			"result": {"id": f"mineadd:{name}", "count": count}})
	# Resepnya muncul di buku resep begitu pemain memegang salah satu bahannya
	ids = [f"mineadd:{n}" for n in (*made, *loose)]
	write(DATA / "mineadd/advancement/recipes/gear.json", {"parent": "minecraft:recipes/root", "criteria": {"bahan": {"trigger": "minecraft:inventory_changed",
		"conditions": {"items": [{"items": "#mineadd:materials"}]}}}, "rewards": {"recipes": ids}})


def entry(name, weight=1, low=1, high=1):
	e = {"type": "minecraft:item", "name": name if ":" in name else f"mineadd:{name}", "weight": weight}
	if high > 1:
		e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]
	return e


def pool(entries, chance=1, rolls=1):
	return {"rolls": rolls, "entries": entries, **({"conditions": [{"condition": "minecraft:random_chance", "chance": chance}]} if chance < 1 else {})}


def loot():
	"""Drop monster per kelompok lantai (dibaca DungeonDrops) dan isi tambahan peti."""
	drops = {
		"azure": [pool([entry("azure_shard", 1, 1, 2)], .35), pool([entry("potion_blood"), entry("potion_mana")], .05), pool([entry("azure_dagger", 2), *(entry(f"azure_{p}") for p in PIECES)], .015)],
		"verdant": [pool([entry("venom_fang", 1, 1, 2)], .35), pool([entry("potion_blood"), entry("potion_mana"), entry("potion_rage")], .06), pool([entry("thorn_spear", 2), entry("staff_frost")], .015)],
		"crystal": [pool([entry("crystal_heart")], .1)],
		"ember": [pool([entry("ember_core", 1, 1, 2)], .3), pool([entry("potion_rage"), entry("potion_stone")], .06), pool([entry("ember_greatsword", 2), entry("staff_ember", 2), *(entry(f"ember_{p}") for p in PIECES)], .015)],
		"umbra": [pool([entry("umbra_essence", 1, 1, 2)], .3), pool([entry("potion_shadow"), entry("potion_blood")], .06), pool([entry("umbra_scythe", 2), entry("staff_umbra", 2), *(entry(f"umbra_{p}") for p in PIECES)], .015)],
		"warden": [pool([entry("warden_bone", 1, 3, 5)]), pool([entry("crystal_heart", 1, 1, 2)]), pool([entry("warden_hammer", 3), entry("umbra_scythe"), entry("staff_storm")], .5)],
	}
	for name, pools in drops.items():
		write(DATA / f"mineadd/loot_table/dungeon/{name}.json", {"type": "minecraft:entity", "pools": pools})
	chests = {
		"gear_upper": [pool([entry("azure_shard", 5, 1, 3), entry("venom_fang", 5, 1, 3), entry("arcane_ingot", 3, 1, 2)], 1, 2), pool([entry("potion_blood", 3), entry("potion_mana", 3), entry("potion_stone"), entry("potion_rage")], .6),
			pool([entry("azure_dagger", 3), entry("thorn_spear", 3), entry("staff_frost", 2), *(entry(f"azure_{p}", 2) for p in PIECES)], .2)],
		"gear_deep": [pool([entry("ember_core", 5, 1, 3), entry("umbra_essence", 5, 1, 3), entry("arcane_ingot", 3, 1, 3), entry("crystal_heart", 3)], 1, 2), pool([entry("potion_blood", 3, 1, 2), entry("potion_mana", 3, 1, 2), entry("potion_shadow"), entry("potion_rage"), entry("potion_stone")], .7),
			pool([entry("ember_greatsword", 2), entry("crystal_bow", 3), entry("staff_ember", 2), entry("staff_storm", 2), entry("staff_umbra"), entry("umbra_scythe"), *(entry(f"ember_{p}") for p in PIECES), *(entry(f"umbra_{p}") for p in PIECES)], .25)],
	}
	for name, pools in chests.items():
		write(DATA / f"mineadd/loot_table/chests/{name}.json", {"type": "minecraft:chest", "pools": pools})
	# Peti yang sudah ada cukup merujuk ke tabel di atas; isi lamanya tidak disentuh
	for chest, gear in (("cave_upper", "gear_upper"), ("cave_deep", "gear_deep"), ("prologue_treasure", "gear_deep")):
		path = DATA / f"mineadd/loot_table/chests/{chest}.json"
		if gear not in path.read_text():
			table = json.loads(path.read_text())
			table["pools"].append({"rolls": 1, "entries": [{"type": "minecraft:loot_table", "value": f"mineadd:chests/{gear}"}]})
			write(path, table)


def tags():
	melee = [n for names in MOVES.values() for n in names if n != "crystal_bow" and not n.startswith("staff")]
	def tag(path, names, space="mineadd"):
		write(DATA / f"{space}/tags/item/{path}.json", {"values": [n if ":" in n else f"mineadd:{n}" for n in names]})
	tag("materials", MATERIALS)
	tag("wands", ["wand_beginner", *MOVES["staff"]])
	for move, names in MOVES.items():
		tag(f"gerak/{move}", names)
	for group in ("sword", "sharp_weapon", "fire_aspect", "weapon"):
		tag(f"enchantable/{group}", melee, "minecraft")
	tag("enchantable/bow", ["crystal_bow"], "minecraft")
	tag("enchantable/durability", [*melee, "crystal_bow"], "minecraft")
	tag("enchantable/vanishing", [*melee, "crystal_bow"], "minecraft")
	for part, name in (("helmet", "head_armor"), ("chestplate", "chest_armor"), ("leggings", "leg_armor"), ("boots", "foot_armor")):
		tag(name, [f"{s}_{part}" for s in SETS], "minecraft")


def sheet(out, zoom=8):
	"""Semua gambar dalam satu lembar untuk diperiksa."""
	files = [*SOLID, *(f"crystal_bow{s}" for s in ("", "_1", "_3")), *MATERIALS, *POTIONS, *(f"{s}_{p}" for s in ARMOR for p in ARMOR[s][3])]
	im = Image.new("RGB", (9 * 270, -(-len(files) // 9) * 270), (139, 139, 139))
	for i, name in enumerate(files):
		pic = Image.open(ASSETS / f"textures/item/{name}.png")
		pic = pic.resize((256, 256), 0)
		im.paste(pic, (i % 9 * 270 + 7, i // 9 * 270 + 7), pic)
	im.save(out)


if __name__ == "__main__":
	import sys
	build()
	recipes()
	loot()
	tags()
	if len(sys.argv) > 1:
		sheet(sys.argv[1])
