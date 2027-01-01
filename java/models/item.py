"""Semua item Mineadd: gambar piksel, model 3D di tangan, dan ikon. Jalankan: python3 java/models/item.py

Referensi yang dipelajari (hanya ide, tidak ada gambar yang disalin): pembagian jenis senjata di Simply Swords (tombak jauh, belati cepat,
palu berat), pembagian tongkat per elemen di Iron's Spells, dan aturan gambar item Minecraft: cahaya dari kiri atas, garis tepi
berwarna gelap dari bahannya sendiri, bukan hitam.

Senjata digambar 32x32, lalu tiap piksel diberi tebal: bilah tipis, gagang sedang, permata menonjol. Dari situ dibuat model kubus,
jadi di tangan benar-benar 3D tetapi di tas tetap gambar piksel yang rapi. Piksel yang menyala ditandai tintindex 1 (lihat client/render/GearRender)."""
import json, math

from PIL import Image

from blok import ASSETS, DATA, FORGED, GOLD, METALS, hexes, write
from lingkaran import EDGES, EMBLEMS, RAMPS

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

# Masakan
RAW = hexes("4a1420 8c2c3c c4505a e07c7c f2a8a0 ffd8cc")
COOKED = hexes("2a120c 54281a 7e4024 a65c30 c98246 eeb878")
CRUST = hexes("3e220c 744414 a86c22 d29a3c ecc268 fbe8a8")
LEAF = hexes("142810 27501c 40782a 66a43a 98cc58 d0f090")
CARROT = hexes("5a2208 9a400c d46a16 f4922c ffbe5c ffe6a8")

# Perlengkapan mob: warnanya sama dengan di models/<nama mob>.py
BRASS = hexes("3a2012 7a4a24 a86e2c c98a34 f6cf6b fff0b4")
GRAVE = hexes("15131f 2a2740 3b385c 54517c 8582ae bcb9dc")
SOUL = hexes("2a1260 5a2cc0 7a3df0 a070ff cbaaff f4ecff")
CARAPACE = hexes("2c080c 5e1218 8f1c22 b83430 e06a4c ffb890")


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

flat = lambda d: {**d, "ground": {"translation": [0, 3, 0], "scale": [.8] * 3}, "fixed": {"rotation": [0, 180, 0], "scale": [1.1] * 3}, "gui": {"scale": [1] * 3}}
SHIELD = flat({"thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [1, 3, 1], "scale": [1.3] * 3}, "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [1, 3, 1], "scale": [1.3] * 3},
	"firstperson_righthand": {"rotation": [0, 0, 5], "translation": [3, -1, 0], "scale": [.8] * 3}, "firstperson_lefthand": {"rotation": [0, 0, 5], "translation": [3, -1, 0], "scale": [.8] * 3}})
SHIELD_UP = flat({"thirdperson_righthand": {"rotation": [45, 155, 0], "translation": [-1, 4, 1], "scale": [1.3] * 3}, "thirdperson_lefthand": {"rotation": [45, 155, 0], "translation": [-1, 4, 1], "scale": [1.3] * 3},
	"firstperson_righthand": {"rotation": [0, 0, 0], "translation": [-1, 2, 0], "scale": [.85] * 3}, "firstperson_lefthand": {"rotation": [0, 0, 0], "translation": [-1, 2, 0], "scale": [.85] * 3}})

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


def goblin_knife():
	a = Art()
	a.along(5, 17, 1, 1, LEATHER, wrap(3), 2)
	a.along(2, 5, 2, 2, BRASS, depth=2.6)
	a.along(17, 21, 5, 5, BRASS, lambda d, s: 5 if d < -2 else 4 if d < 1 else 2, 2.6)
	# Bilah bengkok, sisi bawahnya bergerigi
	a.along(21, 50, lambda t: 3 - 3 * t ** 3, lambda t: 5 - 5 * t ** 2 - (int(t * 29) % 6 < 2) * 2, STEEL, lambda d, s: 5 if d <= -2 else 4 if d < 0 else 2 if d < 2 else 3, 1.2)
	for s, d in ((28, 0), (35, 1), (41, 0)):
		a.put((s + d) // 2, a.n - 1 - (s - (s + d) // 2), BRASS, 2, 1.4)
	return a.outline(), held(12, 1.05, .62)


def miner_pick():
	a = Art()
	a.along(1, 48, 1, 1, WOOD, lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (s % 8 == 0), 1.8)
	a.along(1, 5, 2, 2, BRASS, depth=2.4)
	# Mata beliung: busur dari kiri atas ke kanan bawah, ujungnya berlapis es biru seperti punya Penambang Tersesat
	far = lambda x, y, cx, cy: math.hypot(x - cx, y - cy)
	inside = lambda x, y: far(x, y, 9, 22) <= 20.5 and far(x, y, 6, 25) > 21.4 and x > 3 and y < 28
	a.region(inside, STEEL, lambda x, y: 5 if far(x, y, 9, 22) > 19.3 else 4 if far(x, y, 9, 22) > 18 else 2, 2.4)
	a.region(lambda x, y: inside(x, y) and y > 20, AZURE, lambda x, y: 5 if (x + y) % 3 == 0 else 4, 2.6, True)
	a.along(38, 47, 3, 3, BRASS, lambda d, s: 5 if d < -1 else 4 if d < 1 else 2, 3.6)
	return a.outline(), held(16, 1.75, .85)


def cinder_spear():
	a = Art()
	a.along(1, 44, 1, 1, BASALT, lambda d, s: (5 if d < 0 else 4 if d == 0 else 3) - (s % 10 == 0) * 2, 1.6)
	a.along(12, 24, 1, 1, LEATHER, wrap(3), 2)
	a.along(1, 4, 2, 2, BONE, depth=2.2)
	a.along(40, 44, 3, 3, STEEL, lambda d, s: 5 if d < -1 else 3, 2.8)
	leaf = lambda t: 4.4 * math.sin(math.pi * min(1, .3 + t * .72))
	a.along(44, 61, leaf, leaf, LAVA, lambda d, s: 5 if d <= -2 else 4 if d < 1 else 3 if d < 3 else 2, 1.4, True)
	# Pita sobek di pangkal mata tombak
	for s, d in ((38, 4), (36, 5), (34, 6), (32, 6), (37, 5), (35, 6), (33, 7), (30, 7)):
		a.put((s + d) // 2, a.n - 1 - (s - (s + d) // 2), BLOOD, 3 if d < 6 else 2, 1)
	return a.outline(), held(20, 1.9, .88)


def orc_cleaver():
	a = Art()
	a.along(1, 24, 1, 1, WOOD, wrap(5), 2.4)
	a.along(1, 5, 2, 2, STEEL, depth=3)
	# Bilah jagal lebar: punggung lurus, perut melengkung, lubang gantungan di ujung
	a.along(24, 56, 4, lambda t: 7 + 3 * math.sin(math.pi * min(1, t * .9 + .1)), STEEL, lambda d, s: 2 if d <= -3 else 3 if d < 5 else 4 if d < 8 else 5, 2)
	a.along(21, 25, 4, 5, LEATHER, lambda d, s: 4 if d < 0 else 2, 3)
	for x, y in ((24, 9), (25, 9), (24, 10), (25, 10)):
		a.px.pop((x, y), None)
	return a.outline(1), held(11, 1.7, .62)


def grave_blade():
	a = Art()
	a.along(5, 17, 1, 1, WOOD, wrap(4), 2.2)
	a.along(1, 5, 2, 2, BRASS, depth=3)
	# Patah miring di ujung; urat jiwa di tengah
	a.along(19, 58, 4, 4, GRAVE, lambda d, s: 5 if d <= -3 else 4 if d < -1 else 2 if d < 2 else 3, 1.8)
	for x in range(a.n):
		for y in range(a.n):
			s, d = x + a.n - 1 - y, x - (a.n - 1 - y)
			if s > 50 + (d * 3 % 7) - d:
				a.px.pop((x, y), None)
	a.along(23, 47, 1, 0, SOUL, lambda d, s: 5 if s % 7 < 3 else 4, 2.2, True)
	a.along(16, 20, 8, 8, BRASS, lambda d, s: 5 if d < -4 else 4 if d < 0 else 3 if d < 5 else 2, 3)
	gem(a, 9, 22, SOUL, 1, 4)
	return a.outline(1), held(11, 1.6, .7)


def grave_shield():
	"""Peti mati: lebar di bahu, menyempit ke kaki. Diikat dua pita besi, lambang jiwa di tengah."""
	a = Art()
	half = lambda y: 5 + (y - 2) * .75 if y < 9 else 10.2 - (y - 9) * .24
	inside = lambda x, y: 2 <= y <= 30 and abs(x - 15.5) <= half(y)
	a.region(inside, WOOD, lambda x, y: (4 if x < 12 else 3 if x < 20 else 2) - (x % 5 == 0), 2.4)
	a.region(lambda x, y: inside(x, y) and (abs(x - 15.5) > half(y) - 2 or y < 4 or y > 28), GRAVE, lambda x, y: 5 if y < 4 or x < 10 and y < 16 else 4 if x < 15 else 2, 3.4)
	for top in (9, 22):
		a.region(lambda x, y: inside(x, y) and top <= y < top + 3, GRAVE, lambda x, y: 5 if y == top else 3 if y == top + 1 else 2, 3.8)
	for x, y in ((9, 10), (22, 10), (10, 23), (21, 23)):
		a.put(x, y, BRASS, 5, 4.6)
	a.text(12, 12, ["...45...", "..4554..", ".4.55.4.", ".44554 4", "...55...", "...55...", "..4..4..", "...44..."], {str(i): (SOUL, i, True) for i in range(6)}, 4.2)
	return a.outline(2), SHIELD


def grave_shield_blocking():
	return grave_shield()[0], SHIELD_UP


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


# ---- Tongkat bertingkat: satu elemen, tiga tingkat. Kepalanya memakai lambang dan tepi yang sama dengan lingkaran sihir elemen itu ----
ELEMENTS = "arcane fire soul wind holy storm frost shadow spirit rage stone water".split()
TIERS = ("common", "rare", "legend")
# Tongkat lama sudah menjadi tingkat langka elemennya
OLD_STAFF = {"frost": "staff_frost", "fire": "staff_ember", "storm": "staff_storm", "shadow": "staff_umbra"}
GILT = hexes("2e1a08 7a4a14 b87a1e e8b43c ffe08a fffbe0")


def tones(element):
	"""Enam nada gelap ke terang dari warna partikel elemennya."""
	five = [tuple(c) for c in reversed(RAMPS[element])]
	return [tuple(int(v * .45) for v in five[0][:3]) + (255,)] + five


def emblem(a, x, y, pal, rows, depth):
	for j, row in enumerate(rows):
		for i, c in enumerate(row):
			if c != ".":
				a.put(x + i - len(row) // 2, y + j - len(rows) // 2, pal, 5 - int(c), depth, True)


def wand(element, tier):
	a, pal, n = Art(), tones(element), ELEMENTS.index(element)
	if tier == "common":
		# Ranting dengan satu permata; cara cabangnya memegang permata berbeda tiap elemen
		shaft(a, WOOD, 40, LEATHER)
		cx, cy = 22, 9
		far = lambda x, y: math.hypot(x - cx, y - cy)
		turn = lambda x, y: (math.degrees(math.atan2(y - cy, x - cx)) - 135) % 360
		gap = [(120, 240), (150, 330), (60, 210), (100, 180)][n % 4]
		a.region(lambda x, y: 4.3 < far(x, y) <= 6 and not gap[0] < turn(x, y) < gap[1], WOOD, lambda x, y: 5 if x + y < 29 else 4 if x + y < 33 else 2, 2)
		shape = [lambda x, y: abs(x - cx) + abs(y - cy) <= 3, lambda x, y: far(x, y) <= 2.7, lambda x, y: max(abs(x - cx), abs(y - cy)) <= 2][n % 3]
		a.region(shape, pal, lambda x, y: 5 if x + y < cx + cy - 1 else 4 if x + y < cx + cy + 2 else 3, 4, True)
		return a.outline(), held(22, 1.6, .75)
	metal = STEEL if tier == "rare" else GILT
	shaft(a, pal, 36 if tier == "legend" else 38, metal)
	cx, cy, size = (21, 10, 7.2) if tier == "legend" else (22, 9, 6.6)
	far = lambda x, y: math.hypot(x - cx, y - cy)
	edge = lambda x, y: EDGES[element](math.atan2(y - cy, x - cx) % math.tau)
	light = lambda x, y: 5 if x + y < cx + cy - 6 else 4 if x + y < cx + cy + 2 else 3
	if tier == "legend":
		# Dua sayap di pangkal kepala, lalu mahkota bergerigi khas elemen
		for side in (-1, 1):
			for i in range(9):
				for w in range(max(1, 4 - i // 2)):
					x, y = 14 + side * i // 2 + (i // 2 if side > 0 else 0) + w * (side > 0), 17 + side * i // 2 - (i // 2 if side < 0 else 0) + w * (side < 0)
					a.put(x + (2 if side > 0 else -2), y + (2 if side > 0 else -2), GILT, 5 - min(3, i // 3 + w), 2.2)
		a.region(lambda x, y: size < far(x, y) <= size + .9 + 2.6 * edge(x, y), pal, light, 1.6, True)
	a.region(lambda x, y: size - 1.7 < far(x, y) <= size + .3, metal, light, 3 if tier == "legend" else 2.4)
	rows = EMBLEMS[element].split()
	emblem(a, cx, cy, pal, rows, 3.4 if tier == "legend" else 2.6)
	if tier == "legend":
		for x, y in ((cx, cy - 7), (cx + 7, cy), (cx - 7, cy), (cx, cy + 7)):
			gem(a, x, y, pal, 1, 4.4)
		gem(a, 3, 28, pal, 1, 4)
	return a.outline(), held(20 if tier == "legend" else 22, 1.95 if tier == "legend" else 1.75, .85 if tier == "legend" else .8)


WANDS = {f"wand_{e}_{t}": (e, t) for t in TIERS for e in ELEMENTS if t != "rare" or e not in OLD_STAFF}


def wand_recipes():
	"""Biasa dari ranting dan bahan racik elemennya; langka dari yang biasa; legenda butuh tulang Gravewarden dan Mitril dari lantai dalam."""
	for name, (e, tier) in WANDS.items():
		material, before = {"tag": f"mineadd:racik/{e}"}, {"rare": f"wand_{e}_common", "legend": OLD_STAFF.get(e, f"wand_{e}_rare")}.get(tier)
		pattern = {"common": [" ma", " Sm", "S  "], "rare": ["mAm", "AwA", " A "], "legend": ["MhM", "bwb", "mAm"]}[tier]
		keys = {"m": material, "w": {"item": f"mineadd:{before}"}, "a": {"item": "minecraft:amethyst_shard"}, "S": {"item": "minecraft:stick"}, "A": {"item": "mineadd:arcane_ingot"},
			"M": {"item": "mineadd:mythril_ingot"}, "b": {"item": "mineadd:warden_bone"}, "h": {"item": "mineadd:crystal_heart"}}
		if e == "arcane" and tier == "common": # bahan racik Bintang juga ametis
			pattern = [" mm", " Sm", "S  "]
		write(DATA / f"mineadd/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {k: keys[k] for k in sorted(set("".join(pattern)) - {" "})},
			"pattern": pattern, "result": {"id": f"mineadd:{name}"}})
	for tier, item in (("common", "minecraft:amethyst_shard"), ("rare", "mineadd:arcane_ingot"), ("legend", "mineadd:warden_bone")):
		write(DATA / f"mineadd/advancement/recipes/wands_{tier}.json", {"parent": "minecraft:recipes/root", "criteria": {"bahan": {"trigger": "minecraft:inventory_changed",
			"conditions": {"items": [{"items": [item]}]}}}, "rewards": {"recipes": [f"mineadd:{n}" for n, (_, t) in WANDS.items() if t == tier]}})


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
	"glow_horn": (BONE, AZURE, AZURE, [".............z", "...........zy.", "..........zy5.", ".........zyx..", "........zyx4..", ".......5yx43..", "......54443...", ".....554433...", "...5554443....", "..55444433....", ".54444333.....", ".ded3332......", "..dcedb.......", "...cbb........"]),
	"ant_carapace": (CARAPACE, CARAPACE, BRASS, ["....5555......", "..55444455....", ".5445544443...", ".54554444433..", "554544z44433..", "54444yx443332.", "5444443344332.", "44443333343322", "3333ab44333322", ".22ab54433322.", "..ab544433322.", "...b54443322..", "....543332....", "......22......"]),
	"slag_plate": (BASALT, STEEL, LAVA, ["....5555555...", "..55444444443.", ".5444z44443332", ".544zyx4433332", "5444yx44z43322", "544444xzyx3322", "5434443yx43322", "443343344z3322", "44zy33343yx322", ".4yxz33433w22.", ".33xw33333222.", "..3333w33222..", "....2222222..."]),
	"hound_fang": (BONE, BASALT, LAVA, ["...eddd.......", "..edcdcb......", ".edwzwcba.....", ".dcxyxcba.....", ".cdcxccba.....", "..554443......", "..554443......", "...554433.....", "...554433.....", "....554433....", ".....554433...", "......554433..", "........55432.", "..........553."]),
	"grave_iron": (GRAVE, BRASS, SOUL, [".55..555555...", "5445544444433.", "54444zz444433.", ".5444yy44333..", ".444zyyx43332.", "5444.yx.443332", "544444x4433332", "54444yx4433322", ".5444y44333322", ".444444433322.", "44edd4443332..", ".4dcc33332222.", "...33322..22..", "....2........."]),
	"shade_claw": (UMBRA, LEATHER, SOUL, ["..........zz..", "........zzyy..", "......5zyyx...", ".....54yyx....", "....544yx.....", "...5544x3.....", "..5544433.....", "..544433......", ".5544433......", ".544433.......", ".eddcc3.......", "edccbb........", ".dcbb.........", "..bb.........."]),
	"soul_flame": (BONE, BRASS, SOUL, ["......z.......", ".....zz...z...", "..z..zyz.zy...", "..yzzyyzzyy...", ".zyyyyyyyyyx..", ".zy5555544yx..", ".y555555443x..", ".y5ww55ww43x..", ".xwx555wx43x..", ".x555aa5443w..", "..x5555443w...", "...5a5a4a3....", "...5a5a4a3....", "..............."][:13]),
	"gargoyle_core": (GRAVE, STEEL, SOUL, ["...ee....dd...", "..eddcccccbb..", ".edc444433cba.", ".dc44zzyx43ca.", "..44zzyyxx33..", ".c4zzyyyxxw3b.", ".c4zyyyyxxw3b.", ".c4yyyyxxww3b.", "..43yxxxww33..", ".dc33xxww33ba.", ".dcb333333bba.", "..cbbbbbbbba..", "...bb....aa..."]),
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

# Huruf masakan: 0-5 daging, a-e mangkuk atau tusuk kayu, A-E roti dan tepung, P-T tulang atau lemak, w-z daun, K-N wortel
DISHES = {
	"orc_meat": (RAW, ["......55555...", "....55444445..", "...5444Q44445.", "..54QRR444433.", ".544RSSR44333.", ".54QSTTSQ4333.", ".544RSSRQ4332.", ".5444QRQ44332.", ".TS4444443322.", "TSRS44433322..", "SRQRS333222...", ".QQQQ2222.....", "..PP.........."]),
	"orc_steak": (COOKED, ["......55555...", "....55441445..", "...5441Q44145.", "..54QRR441433.", ".541RSSR14333.", ".54QSTTSQ4313.", ".514RSSRQ4132.", ".5441QRQ41332.", ".TS4414413322.", "TSRS44133122..", "SRQRS313222...", ".QQQQ2222.....", "..PP.........."]),
	"orc_skewer": (COOKED, ["...........ed.", "..........dc..", "........555...", ".......54433..", "......zy4432..", ".....zyx332...", "...555xw22....", "..54433w......", "..544332......", ".zy4322.......", "zyx322........", ".xw22.........", ".dc...........", "dc............"]),
	"orc_stew": (COOKED, ["..............", ".....T...T....", "....T...T.....", ".....S...S....", "..55555555555.", ".5244N55z22MN5", ".523NMLyx445L5", ".d22ML44x4432d", ".cd2233443wdc.", ".bcdddddddddb.", ".bccccccccccb.", "..bccccccccb..", "...bbbbbbbb...", "....aaaaaa...."]),
	"orc_katsu": (COOKED, ["..............", "....EEEEE.....", "..EEDDEDDEE...", ".EDDCDDDCDDE..", ".DDED5DED5DDC.", "EDCDD5DDD5DCC.", "DDDCD5CDD5DCB.", "CDDDC4DDC4CCB.", ".CCDD3CDD3CB..", "yz.CCBCCCBB.z.", "xyyzxyzyxzyyz.", "RSSSSSSSSSSSR.", ".QRRRRRRRRRQ..", "..PPPPPPPPP..."]),
	"orc_burger": (COOKED, ["..............", "....EEEEEE....", "..EEDTDDTDEE..", ".EDTDDDTDDDDC.", ".DDDDDDDDDDDC.", ".DDDDDDDDDCCC.", "zyzzyzzyzzyzyx", "wyxwyxxywxyxw.", ".5544454454332", ".4433343343322", "yzzxyzyyzxyyx.", ".DDDDDDDDDDCC.", ".CCCCCCCCCCBB.", "..BBBBBBBBBB.."]),
	"rabbit_soup": (AZURE, ["..............", "....5.........", ".........5....", "......4.......", "..55555555555.", ".534443N43TS35", ".543zy4ML4SR45", ".d44yx43344y3d", ".cd334433xwdc.", ".bcdddddddddb.", ".bccccccccccb.", "..bccccccccb..", "...bbbbbbbb...", "....aaaaaa...."]),
	"orc_curry": (CRUST, ["..............", "....T....T....", ".....T..T.....", "....S....S....", "..55555555555.", ".5SST5AB5NM4C5", ".5STSSCBA4MLC5", ".dRSTSdc44yxCd", ".cdRSSS33CCCd.", ".bcdddddddddb.", ".bccccccccccb.", "..bccccccccb..", "...bbbbbbbb...", "....aaaaaa...."]),
	"cave_soup": (BONE, ["..............", "....5....5....", ".....5..5.....", "....4....4....", "..55555555555.", ".554KLM5yx5545", ".54KLSLM4444R5", ".d4.PRP4KLM44d", ".cd44RQ44R33d.", ".bcdddddddddb.", ".bccccccccccb.", "..bccccccccb..", "...bbbbbbbb...", "....aaaaaa...."]),
	"hero_feast": (COOKED, ["........5555..", ".......5544433", "TS...55444133.", "SRS.5441444332", ".QRS544441332.", "..Q5414443322.", "z..5444133222.", "yzN5443322zyNM", "xyMN43322yxMLL", "wxLM.zyxzywxLK", "eeeeeeeeeeeeee", ".dccccccccccd.", "..cbbbbbbbbc..", "....aaaaaa...."]),
}
DISH_KEY = lambda main: {**DIGITS(main), **LETTERS(WOOD), **{c: (pal, i + low, False) for pal, low, cs in ((CRUST, 1, "ABCDE"), (BONE, 1, "PQRST"), (LEAF, 2, "wxyz"), (CARROT, 1, "KLMN"))
	for i, c in enumerate(cs)}}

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
	"grave": (GRAVE, BRASS, SOUL, {
		"helmet": ["5......", "54.....", ".543...", ".543555", "..54444", "..5444d", "..deeee", "..5444d", "..5..zd", "..544.d", "..5444d", "..4433c", "...333c"],
		"chestplate": ["...5...", ".5554..", "5ddeedd", "54444d5", "4443e44", "443.544", "32..54z", "....54y", "....54z", "...554y", "...5443", "...eddd", "...5433", "..5443."],
		"leggings": ["..eeddd", "..dccyc", "..55444", ".555443", ".54443.", ".54443.", ".54433.", ".5443..", ".edcb..", ".5443..", ".4433..", "..33..."],
		"boots": [".......", ".......", ".......", "..edc..", "..554..", "..543..", "..543..", "..543..", ".5543..", ".55443.", "554443.", "544333.", "222222."]}),
	"miner": (BRASS, STEEL, LAVA, {
		"helmet": [".......", ".......", "....555", "..55444", ".554444", ".54444e", ".5444ed", "55444dz", "54444ez", "4443.dy", "5555555", "4444433", ".......", "......."][:12]}),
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


SOLID = {f.__name__: f for f in (azure_dagger, thorn_spear, ember_greatsword, umbra_scythe, warden_hammer, staff_frost, staff_ember, staff_storm, staff_umbra,
	goblin_knife, miner_pick, cinder_spear, orc_cleaver, grave_blade, grave_shield, grave_shield_blocking)}


def build():
	for name, make in SOLID.items():
		solid(name, make())
	for name, kind in WANDS.items():
		solid(name, wand(*kind))
	for pull in (1, 2, 3):
		solid(f"crystal_bow_{pull}", crystal_bow(pull))
	bow = solid("crystal_bow", crystal_bow(0))
	bow["overrides"] = [{"predicate": {"pulling": 1, **({"pull": p} if p else {})}, "model": f"mineadd:item/crystal_bow_{i}"} for i, p in ((1, 0), (2, .65), (3, .9))]
	mesh("crystal_bow", bow)
	shield = json.loads((ASSETS / "models/item/grave_shield.json").read_text())
	mesh("grave_shield", {**shield, "overrides": [{"predicate": {"blocking": 1}, "model": "mineadd:item/grave_shield_blocking"}]})
	for name, (main, second, light, rows) in MATERIALS.items():
		icon(name, Art(16).text(1, 1, rows, {**DIGITS(main), **LETTERS(second), **LIGHT(light)}))
	for name, (glass, juice, rows) in POTIONS.items():
		icon(name, Art(16).text(2, 1, rows, {**DIGITS(FROST), **LETTERS(WOOD), **LIGHT(glass), "e": (juice, 4, False)}))
	for name, (main, rows) in DISHES.items():
		icon(name, Art(16).text(1, 1, rows, DISH_KEY(main)))
	for set_name, (main, second, light, parts) in ARMOR.items():
		for part, rows in parts.items():
			icon(f"{set_name}_{part}", Art(16).text(1, 1, rows, {**DIGITS(main), **LETTERS(second), **LIGHT(light)}, mirror=True))


# ---- Resep, drop, peti, dan tag ----
MC = lambda *names: [f"minecraft:{n}" for n in names]
KEYS = {"I": "minecraft:iron_ingot", "G": "minecraft:gold_ingot", "S": "minecraft:stick", "L": "minecraft:leather", "T": "minecraft:string", "B": "minecraft:blaze_rod",
	"D": "minecraft:diamond", "W": "minecraft:white_wool", "N": "minecraft:bone_block", "A": "mineadd:arcane_ingot",
	"z": "mineadd:azure_shard", "v": "mineadd:venom_fang", "c": "mineadd:crystal_heart", "e": "mineadd:ember_core", "u": "mineadd:umbra_essence", "w": "mineadd:warden_bone",
	"C": "minecraft:copper_ingot", "P": "minecraft:dark_oak_planks", "h": "mineadd:glow_horn", "a": "mineadd:ant_carapace", "p": "mineadd:slag_plate", "f": "mineadd:hound_fang",
	"k": "mineadd:grave_iron", "q": "mineadd:shade_claw", "s": "mineadd:soul_flame", "g": "mineadd:gargoyle_core"}
SHAPED = {
	"azure_dagger": [" z", "A "], "thorn_spear": [" va", " Av", "S  "], "ember_greatsword": [" eA", "eAe", "Se "], "umbra_scythe": ["AAq", " Su", "S  "],
	"warden_hammer": ["wNw", "wAw", " S "], "crystal_bow": [" cT", "A T", " cT"],
	"staff_frost": [" zD", " Az", "S  "], "staff_ember": [" ee", " Ae", "B  "], "staff_storm": ["GcG", " A ", " S "], "staff_umbra": [" us", " Au", "S  "],
	"goblin_knife": [" I", "G "], "miner_pick": ["zII", " SI", "S z"], "cinder_spear": [" ff", " ef", "I  "], "orc_cleaver": ["II", "IA", "S "], "grave_blade": ["  k", " k ", "S  "],
	"grave_shield": ["kPk", "PgP", " P "], "miner_helmet": ["CCC", "ChC"],
}
PIECES = {"helmet": ["###", "# #"], "chestplate": ["# #", "#o#", "###"], "leggings": ["###", "#o#", "# #"], "boots": ["# #", "#o#"]}
SETS = {"azure": ("W", "z"), "ember": ("I", "p"), "umbra": ("L", "u"), "grave": ("I", "k")}
BREWS = {"potion_blood": MC("glistering_melon_slice", "sweet_berries"), "potion_mana": ["mineadd:azure_shard", *MC("lapis_lazuli")], "potion_stone": MC("obsidian", "iron_ingot"),
	"potion_rage": ["mineadd:venom_fang", *MC("blaze_powder")], "potion_shadow": ["mineadd:umbra_essence", *MC("fermented_spider_eye")]}
MOVES = {"dagger": ["azure_dagger", "goblin_knife"], "spear": ["thorn_spear", "cinder_spear"], "greatsword": ["ember_greatsword", "orc_cleaver", "grave_blade"], "scythe": ["umbra_scythe"], "hammer": ["warden_hammer"], "bow": ["crystal_bow"],
	"staff": ["staff_frost", "staff_ember", "staff_storm", "staff_umbra"]}


# Masakan dirakit di meja kerja dari daging yang sudah dimasak: bahan, jumlah hasil
MEALS = {"orc_skewer": (["mineadd:orc_steak", *MC("stick", "stick")], 2), "orc_stew": (["mineadd:orc_steak", *MC("carrot", "potato", "bowl")], 1),
	"orc_katsu": (["mineadd:orc_steak", *MC("wheat", "egg")], 1), "orc_burger": (["mineadd:orc_steak", *MC("bread", "kelp")], 1),
	"rabbit_soup": (["mineadd:azure_shard", *MC("cooked_rabbit", "brown_mushroom", "bowl")], 1),
	"hero_feast": (["mineadd:orc_steak", *MC("cooked_rabbit", "golden_carrot", "baked_potato", "bowl")], 1)}


# Masakan panci: dua porsi sekali masak, daging boleh mentah. Dua yang terakhir hanya bisa dibuat di panci.
MEAT = ["mineadd:orc_meat", "mineadd:orc_steak"]
RABBIT = MC("rabbit", "cooked_rabbit")
POT = {"orc_stew": [MEAT, *MC("carrot", "potato")], "rabbit_soup": [RABBIT, "mineadd:azure_shard", *MC("brown_mushroom")],
	"hero_feast": [MEAT, RABBIT, *MC("golden_carrot"), MC("potato", "baked_potato")],
	"orc_curry": [MEAT, *MC("carrot", "potato", "blaze_powder")], "cave_soup": [*MC("brown_mushroom", "red_mushroom"), "mineadd:venom_fang"]}


def cooking():
	one = lambda n: [{"item": k} for k in n] if isinstance(n, list) else {"item": n}
	for name, parts in POT.items():
		write(DATA / f"mineadd/recipe/pot_{name}.json", {"type": "mineadd:cooking_pot", "ingredients": [one(p) for p in parts], "result": {"id": f"mineadd:{name}", "count": 2}})
	write(DATA / "mineadd/recipe/cooking_pot.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"I": {"item": "minecraft:iron_ingot"}, "c": {"item": "minecraft:chain"}},
		"pattern": [" c ", "I I", "III"], "result": {"id": "mineadd:cooking_pot"}})
	for kind, suffix, ticks in (("smelting", "", 200), ("smoking", "_smoking", 100), ("campfire_cooking", "_campfire", 600)):
		write(DATA / f"mineadd/recipe/orc_steak{suffix}.json", {"type": f"minecraft:{kind}", "category": "food", "ingredient": {"item": "mineadd:orc_meat"},
			"result": {"id": "mineadd:orc_steak"}, "experience": .35, "cookingtime": ticks})
	for name, (parts, count) in MEALS.items():
		write(DATA / f"mineadd/recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": p} for p in parts],
			"result": {"id": f"mineadd:{name}", "count": count}})
	write(DATA / "mineadd/advancement/recipes/cooking.json", {"parent": "minecraft:recipes/root", "criteria": {"daging": {"trigger": "minecraft:inventory_changed",
		"conditions": {"items": [{"items": ["mineadd:orc_meat", "minecraft:rabbit"]}]}}}, "rewards": {"recipes": [f"mineadd:{n}" for n in ("orc_steak", "orc_steak_smoking", "orc_steak_campfire", *MEALS, "cooking_pot")]}})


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


def part(name, chance=1, low=1, high=1, cook=False):
	"""Bagian tubuh atau bawaan mob. Looting menambah jumlahnya. cook: matang kalau mobnya mati terbakar."""
	made = [{"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]
	if high > 1:
		made.insert(0, {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}})
	if cook:
		made.insert(0, {"function": "minecraft:furnace_smelt", "conditions": [{"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_fire": True}}}]})
	return pool([{**entry(name), "functions": made}], chance)


def worn(chance, *names):
	"""Perlengkapan yang terlihat dipakai mob: paling banyak satu tiap mob, dan selalu sudah aus."""
	return pool([{**entry(n), "functions": [{"function": "minecraft:set_damage", "damage": {"type": "minecraft:uniform", "min": .15, "max": .7}}]} for n in names], chance)


def butcher(name):
	"""Golok Jagal memberi satu potong daging lebih."""
	extra = part(name, cook=True)
	extra["conditions"] = [{"condition": "minecraft:entity_properties", "entity": "attacker", "predicate": {"equipment": {"mainhand": {"items": "mineadd:orc_cleaver"}}}}]
	return extra


# Hanya yang masuk akal dari tubuh dan bawaan tiap mob; lihat models/<nama>.py
MOBS = {
	"lost_miner": [part("azure_shard", .4, 1, 2), part("minecraft:raw_iron", .3), part("minecraft:rotten_flesh", .4), worn(.07, "miner_helmet", "miner_pick")],
	"shard_archer": [part("minecraft:bone", .7, 1, 2), part("minecraft:arrow", .6, 1, 3), part("azure_shard", .3), worn(.015, "crystal_bow")],
	"horn_rabbit": [part("minecraft:rabbit", .8, cook=True), butcher("minecraft:rabbit"), part("glow_horn", .3), part("minecraft:rabbit_hide", .3)],
	"cave_goblin": [part("minecraft:gold_nugget", .7, 1, 4), worn(.07, "goblin_knife")],
	"moss_spider": [part("minecraft:string", .7, 1, 2), part("venom_fang", .35), part("minecraft:brown_mushroom", .3), part("minecraft:moss_block", .2)],
	"spore_creeper": [part("minecraft:brown_mushroom", .5, 1, 2), part("minecraft:red_mushroom", .3), part("minecraft:gunpowder", .3)],
	"root_zombie": [part("minecraft:stick", .6, 1, 3), part("minecraft:hanging_roots", .4), part("minecraft:rotten_flesh", .3)],
	"killer_ant": [part("ant_carapace", .4, 1, 2)],
	"orc": [part("orc_meat", 1, 1, 3, cook=True), butcher("orc_meat"), part("minecraft:leather", .3), part("minecraft:iron_nugget", .3, 1, 3), worn(.07, "orc_cleaver")],
	"slag_zombie": [part("slag_plate", .4), part("minecraft:rotten_flesh", .3), part("ember_core", .1)],
	"cinder_skeleton": [part("minecraft:bone", .6, 1, 2), part("minecraft:coal", .4), part("ember_core", .25), worn(.06, "cinder_spear")],
	"magma_creeper": [part("ember_core", .35), part("minecraft:basalt", .5, 1, 2), part("minecraft:gunpowder", .4)],
	"ember_hound": [part("hound_fang", .4), part("minecraft:bone", .4)],
	"grave_knight": [part("grave_iron", .4), part("minecraft:bone", .6, 1, 2), worn(.12, *(f"grave_{p}" for p in PIECES), "grave_blade", "grave_shield")],
	"shade_stalker": [part("shade_claw", .35), part("umbra_essence", .3)],
	"soul_lantern": [part("soul_flame", .35), part("minecraft:iron_nugget", .5, 1, 4), part("minecraft:gold_nugget", .4, 1, 2), part("umbra_essence", .15)],
	"stone_pangolin": [part("minecraft:flint", .6, 1, 3), part("minecraft:leather", .3)],
	"coral_crab": [part("crab_meat", .8, 1, 2), butcher("crab_meat"), part("minecraft:prismarine_shard", .5, 1, 2), part("minecraft:prismarine_crystals", .3), part("minecraft:bone_meal", .3, 1, 2)],
	"plague_toad": [part("toad_leg", .8, 1, 2), butcher("toad_leg"), part("minecraft:slime_ball", .6, 1, 2), part("minecraft:leather", .25)],
	"snow_ape": [part("minecraft:snowball", .6, 2, 5), part("minecraft:leather", .5, 1, 2)],
	"storm_ibex": [part("minecraft:mutton", .8, 1, 2, cook=True), butcher("minecraft:mutton"), part("minecraft:leather", .4), part("minecraft:glowstone_dust", .3, 1, 2)],
	"hydra_spawn": [part("venom_fang", .5, 1, 2), part("minecraft:bone", .5, 1, 2), part("umbra_essence", .2)],
	"gargoyle": [part("gargoyle_core", .3), part("minecraft:cobbled_deepslate", .7, 1, 3)],
}


def loot():
	"""Bahan bersama per kelompok lantai (dibaca DungeonDrops, hanya untuk monster tanpa tabel sendiri), drop tiap mob, dan isi tambahan peti."""
	drops = {
		"azure": [pool([entry("azure_shard", 1, 1, 2)], .35)],
		"verdant": [pool([entry("venom_fang", 1, 1, 2)], .35)],
		"crystal": [pool([entry("crystal_heart")], .1)],
		"ember": [pool([entry("ember_core", 1, 1, 2)], .3)],
		"umbra": [pool([entry("umbra_essence", 1, 1, 2)], .3)],
		"warden": [pool([entry("warden_bone", 1, 3, 5)]), pool([entry("crystal_heart", 1, 1, 2)]), pool([entry("warden_hammer")], .5)],
	}
	for name, pools in drops.items():
		write(DATA / f"mineadd/loot_table/dungeon/{name}.json", {"type": "minecraft:entity", "pools": pools})
	for name, pools in MOBS.items():
		write(DATA / f"mineadd/loot_table/entities/{name}.json", {"type": "minecraft:entity", "random_sequence": f"mineadd:entities/{name}", "pools": pools})
	chests = {
		"gear_upper": [pool([entry("azure_shard", 5, 1, 3), entry("venom_fang", 5, 1, 3), entry("glow_horn", 2), entry("ant_carapace", 2), entry("arcane_ingot", 3, 1, 2)], 1, 2), pool([entry("potion_blood", 3), entry("potion_mana", 3), entry("potion_stone"), entry("potion_rage")], .6),
			pool([entry("azure_dagger", 3), entry("thorn_spear", 3), entry("staff_frost", 2), *(entry(f"azure_{p}", 2) for p in PIECES)], .2),
			pool([entry(n) for n, (_, t) in WANDS.items() if t == "common"], .12)],
		"gear_deep": [pool([entry("ember_core", 5, 1, 3), entry("umbra_essence", 5, 1, 3), entry("slag_plate", 2), entry("grave_iron", 2), entry("arcane_ingot", 3, 1, 3), entry("crystal_heart", 3)], 1, 2), pool([entry("potion_blood", 3, 1, 2), entry("potion_mana", 3, 1, 2), entry("potion_shadow"), entry("potion_rage"), entry("potion_stone")], .7),
			pool([entry("ember_greatsword", 2), entry("crystal_bow", 3), entry("staff_ember", 2), entry("staff_storm", 2), entry("staff_umbra"), entry("umbra_scythe"), *(entry(f"ember_{p}") for p in PIECES), *(entry(f"umbra_{p}") for p in PIECES)], .25),
			pool([entry(n) for n, (_, t) in WANDS.items() if t == "rare"], .06)],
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
	swords, picks = [f"{m}_sword" for m in METALS] + FORGED["sword"], [f"{m}_pickaxe" for m in METALS]
	melee = [n for names in MOVES.values() for n in names if n != "crystal_bow" and not n.startswith("staff")] + swords + FORGED["spear"] + FORGED["greatsword"]
	def tag(path, names, space="mineadd"):
		write(DATA / f"{space}/tags/item/{path}.json", {"values": [n if ":" in n else f"mineadd:{n}" for n in names]})
	tag("materials", MATERIALS)
	tag("pickaxes", ["miner_pick", *picks], "minecraft")
	tag("wands", ["wand_beginner", *MOVES["staff"], *WANDS])
	for move, names in MOVES.items():
		tag(f"gerak/{move}", ["wand_beginner"] * (move == "staff") + names + FORGED.get(move, []) + [*WANDS] * (move == "staff"))
	tag("gerak/sword", swords)
	# Rank senjata untuk adu tangkis (magic/Grade). Yang tidak ada di sini ditebak dari bahannya: kayu dan batu D, besi C, berlian B, netherite A
	for rank, names in {
		"c": ["goblin_knife", "miner_pick", *(n for n, (_, t) in WANDS.items() if t == "common")],
		"b": ["azure_dagger", "thorn_spear", "cinder_spear", "orc_cleaver", "glacium_sword", "solarite_sword", "viridium_sword", "runeblade", "sun_spear", "minecraft:trident"],
		"a": ["ember_greatsword", "umbra_scythe", "crystal_bow", "grave_blade", "storm_saber", "magma_cleaver", *OLD_STAFF.values(), *(n for n, (_, t) in WANDS.items() if t == "rare"), "minecraft:mace"],
		"s": ["warden_hammer", "abyssite_sword", "infernite_sword", "astralite_sword", "void_glaive"],
		"ss": ["mythril_sword", "prism_blade"],
		"sss": ["starfall", *(n for n, (_, t) in WANDS.items() if t == "legend")],
	}.items():
		tag(f"rank/{rank}", names)
	for group in ("sword", "sharp_weapon", "fire_aspect", "weapon"):
		tag(f"enchantable/{group}", melee, "minecraft")
	tag("enchantable/bow", ["crystal_bow"], "minecraft")
	tag("enchantable/durability", [*melee, "crystal_bow", "grave_shield"], "minecraft")
	tag("enchantable/vanishing", [*melee, "crystal_bow"], "minecraft")
	for part, name in (("helmet", "head_armor"), ("chestplate", "chest_armor"), ("leggings", "leg_armor"), ("boots", "foot_armor")):
		tag(name, [f"{s}_{part}" for s in SETS] + ["miner_helmet"] * (part == "helmet"), "minecraft")


def sheet(out, zoom=8):
	"""Semua gambar dalam satu lembar untuk diperiksa."""
	files = [*WANDS, *SOLID, *(f"crystal_bow{s}" for s in ("", "_1", "_3")), *MATERIALS, *POTIONS, *DISHES, *(f"{s}_{p}" for s in ARMOR for p in ARMOR[s][3])]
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
	wand_recipes()
	cooking()
	loot()
	tags()
	if len(sys.argv) > 1:
		sheet(sys.argv[1])
