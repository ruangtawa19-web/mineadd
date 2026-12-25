"""Meja Racik Sihir, gulungan, ikon racikan, resep, dan tag bahannya. Jalankan: python3 java/models/racik.py

Referensi (hanya ide, tidak ada gambar yang disalin): mod racik sihir yang menyusun bentuk + efek + penguat di sebuah meja.
Ikon digambar dari garis dan lingkaran lalu diberi garis tepi dan cahaya kiri atas otomatis, supaya 42 ikon satu gaya.
Ikon bentuk abu-abu karena diwarnai elemennya di dalam game (client/ui/CraftHud)."""
import math, sys

from PIL import Image

from blok import ASSETS, CRYPT, DATA, GOLD, SOUL, Tile, block, hexes, part, save, tex, write
from ui import ARCANE, BLOOD, EMBER, NIGHT, OUT

GREY = hexes("16171d 5c606c 8d92a0 bcc1cc e4e7ee ffffff")
WOOD = hexes("241712 3a261c 57392a 744e38 93694b b58a62")
PAPER = hexes("4a3420 8a6a44 c0a070 dcc494 f0e2b8 fffbe4")
FROST = hexes("10244a 1f4a8c 3a86d8 7cc4f6 c4ecff ffffff")
STORM = hexes("3a2408 8a6410 d09a18 ffd02a ffec88 fffbe0")
WIND = hexes("123c44 1f6a62 3aa68c 8ae8c4 c8fbe4 ffffff")
SHADOW = hexes("0c0616 2a1450 4a2488 6a34b8 b878ff f0d8ff")
LIME = hexes("16261a 2f5a24 478a2c 86cc3a ccf56a f6ffd0")
STONE = hexes("1e1a18 4e443c 7a6c5c a08c70 c8b698 ece0c8")
HOLY = hexes("4a2c1c 9a6a34 d8a850 ffe08a fff1c0 ffffff")
MANA_PAL = hexes("0a1c48 1748a0 2a78e0 4aa8ff 9cdcff f0fcff")
VENOM = hexes("141c10 2c5a1c 4a8c22 7ac832 b8f060 ecffb8")


class Icon:
	"""Kanvas 16x16 berisi nada 1 sampai 5; tepi luar otomatis nada 0."""
	def __init__(self):
		self.px = {}

	def dot(self, x, y, tone=3, w=1):
		for i in range(w):
			for j in range(w):
				if 0 <= x + i < 16 and 0 <= y + j < 16:
					self.px[int(x + i), int(y + j)] = tone
		return self

	def line(self, a, b, tone=3, w=1):
		n = int(max(abs(b[0] - a[0]), abs(b[1] - a[1]), 1))
		for i in range(n + 1):
			self.dot(round(a[0] + (b[0] - a[0]) * i / n), round(a[1] + (b[1] - a[1]) * i / n), tone, w)
		return self

	def path(self, *points, tone=3, w=1):
		for a, b in zip(points, points[1:]):
			self.line(a, b, tone, w)
		return self

	def ring(self, x, y, r, tone=3, thick=1, start=0, end=360):
		"""Sudut 0 = kanan, 90 = bawah. thick >= r berarti cakram penuh."""
		for i in range(16):
			for j in range(16):
				d, a = math.hypot(i - x, j - y), math.degrees(math.atan2(j - y, i - x)) % 360
				if r - thick < d <= r + .3 and (end - start >= 360 or (a - start) % 360 <= end - start):
					self.px[i, j] = tone
		return self

	def disc(self, x, y, r, tone=3):
		return self.ring(x, y, r, tone, r + 1)

	def poly(self, points, tone=3):
		for i in range(16):
			for j in range(16):
				inside = False
				for (ax, ay), (bx, by) in zip(points, points[1:] + points[:1]):
					if (ay > j) != (by > j) and i < (bx - ax) * (j - ay) / (by - ay) + ax:
						inside = not inside
				if inside:
					self.px[i, j] = tone
		return self

	def image(self, pal):
		im = Image.new("RGBA", (16, 16))
		for (x, y), t in self.px.items():
			# Piksel yang menghadap kiri atas kosong lebih terang, yang menghadap kanan bawah lebih gelap
			t += ((x, y - 1) not in self.px or (x - 1, y) not in self.px) - ((x, y + 1) not in self.px and (x + 1, y) not in self.px)
			im.putpixel((x, y), pal[max(1, min(5, t))])
		for x in range(16):
			for y in range(16):
				if (x, y) not in self.px and any((x + dx, y + dy) in self.px for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
					im.putpixel((x, y), pal[0])
		return im


def shapes():
	I = Icon
	yield "spear", I().line((2, 13), (10, 5), 2, 1).line((3, 13), (10, 6), 3).poly([(8, 4), (14, 1), (12, 8)], 4)
	yield "nova", I().disc(7.5, 7.5, 2.2, 4).ring(7.5, 7.5, 6.4, 3, 1.4)
	rain = I()
	for x, y in ((2, 1), (7, 3), (12, 1), (4, 8), (10, 9)):
		rain.line((x + 1, y), (x, y + 3), 3, 1).dot(x, y + 4, 5, 2)
	yield "rain", rain
	trail = I()
	for i, h in enumerate((4, 6, 9, 12)):
		trail.poly([(1 + i * 3.6, 14), (2.7 + i * 3.6, 14 - h), (4.4 + i * 3.6, 14)], 2 + i // 2)
	yield "trail", trail.line((1, 14), (14, 14), 2)
	yield "dome", I().ring(7.5, 11, 6.6, 3, 1.3, 180, 360).line((1, 12), (14, 12), 2).line((7, 5), (7, 11), 2).ring(7.5, 11, 2.6, 4, 1.2, 180, 360)
	vortex = I()
	for i in range(64):
		a, r = i * .2, 6.8 - i * .1
		vortex.dot(round(7.5 + math.cos(a) * r - .5), round(7.5 + math.sin(a) * r - .5), 2 + i // 22)
	yield "vortex", vortex.dot(7, 7, 5, 2)
	crescent = I().disc(6, 8, 6.4, 3)
	for i in range(16):
		for j in range(16):
			if math.hypot(i - 2.6, j - 8) <= 5.9:
				crescent.px.pop((i, j), None)
	yield "crescent", crescent.line((13, 4), (14, 6), 4).line((14, 10), (13, 12), 4)
	yield "chain", I().path((2, 12), (6, 7), (8, 10), (13, 3), tone=3).dot(1, 11, 5, 3).dot(5, 6, 4, 2).dot(8, 9, 4, 2).dot(12, 2, 5, 3)
	yield "meteor", I().line((13, 1), (8, 6), 2).line((14, 4), (10, 8), 2).line((9, 1), (6, 4), 2).disc(5.2, 9.8, 4, 3).dot(4, 8, 5, 2)
	trap = I().ring(7.5, 10.5, 5.6, 3, 1.3, 0, 180).line((2, 10), (13, 10), 2)
	for x in (2, 5, 8, 11):
		trap.poly([(x, 10), (x + 1.4, 4), (x + 2.8, 10)], 4)
	yield "trap", trap
	slash = I()
	for i in range(16):
		for j in range(16):
			if math.hypot(i - 1, j - 14) <= 13.2 and math.hypot(i + 2.4, j - 17.4) > 14.4:
				slash.dot(i, j, 4)
	yield "slash", slash.line((1, 12), (4, 9), 2).line((3, 14), (6, 11), 2)
	yield "dash", I().poly([(8, 2), (15, 7.5), (8, 13)], 4).line((1, 5), (6, 5), 2).line((3, 8), (7, 8), 3).line((1, 11), (6, 11), 2)
	yield "spin", I().ring(7.5, 7.5, 6, 3, 1.6, 20, 160).ring(7.5, 7.5, 6, 3, 1.6, 200, 340).poly([(0, 9), (5, 9), (1, 13)], 5).poly([(15, 7), (10, 7), (14, 2)], 5).dot(7, 7, 4, 2)
	yield "slam", I().line((7, 1), (7, 6), 3, 2).poly([(3, 6), (13, 6), (8, 11)], 4).path((1, 13), (4, 11), tone=2).path((14, 13), (11, 11), tone=2).line((4, 14), (11, 14), 3)
	yield "thrust", I().line((1, 3), (11, 3), 2).dot(12, 3, 5).line((3, 8), (13, 8), 4).dot(14, 8, 5).line((3, 7), (11, 7), 3).line((1, 12), (11, 12), 2).dot(12, 12, 5)
	yield "rise", I().ring(2, 5, 11, 3, 1.8, 10, 65).poly([(8, 6), (12.5, 0), (15.8, 6.5)], 5).line((3, 14), (6, 14), 2)


def elements():
	I = Icon
	flame = lambda: I().poly([(8, 1), (13, 9), (10, 15), (5, 15), (2, 9), (5, 6)], 3).poly([(8, 7), (10.6, 12), (8, 15), (5, 12)], 5)
	yield "arcane", ARCANE, I().poly([(8, 0), (10, 6), (16, 8), (10, 10), (8, 16), (6, 10), (0, 8), (6, 6)], 3).dot(7, 7, 5, 2)
	yield "fire", EMBER, flame()
	yield "soul", [NIGHT[0], *SOUL], flame().dot(5, 9, 1, 2).dot(9, 9, 1, 2)
	yield "wind", WIND, I().line((1, 5), (9, 5), 4).ring(9.5, 3, 2.3, 4, 1, 270, 450).line((3, 8), (12, 8), 3).ring(12, 10, 2.3, 3, 1, 270, 450).line((1, 11), (7, 11), 3).ring(7, 13, 2.3, 3, 1, 270, 420)
	holy = I().disc(7.5, 7.5, 3, 5)
	for a in range(0, 360, 45):
		dx, dy = math.cos(math.radians(a)), math.sin(math.radians(a))
		holy.line((round(7.5 + dx * 5), round(7.5 + dy * 5)), (round(7.5 + dx * 7), round(7.5 + dy * 7)), 3)
	yield "holy", HOLY, holy
	yield "storm", STORM, I().poly([(9, 0), (3, 9), (7.5, 9), (5, 16), (13, 6), (8.5, 6), (12, 0)], 4)
	frost = I()
	for a in range(0, 180, 60):
		dx, dy = math.cos(math.radians(a + 30)) * 6.5, math.sin(math.radians(a + 30)) * 6.5
		frost.line((7.5 - dx, 7.5 - dy), (7.5 + dx, 7.5 + dy), 4)
		for s in (-1, 1):
			frost.dot(round(7.5 + s * dx * .7 - dy * .28), round(7.5 + s * dy * .7 + dx * .28), 3).dot(round(7.5 + s * dx * .7 + dy * .28), round(7.5 + s * dy * .7 - dx * .28), 3)
	yield "frost", FROST, frost
	moon = I().disc(7.5, 7.5, 6.5, 3)
	for i in range(16):
		for j in range(16):
			if math.hypot(i - 10.4, j - 5.6) <= 4.9:
				moon.px.pop((i, j), None)
	yield "shadow", SHADOW, moon.dot(10, 5, 5)
	yield "spirit", LIME, I().poly([(14, 1), (14, 8), (8, 14), (3, 13), (2, 8), (8, 2)], 3).line((2, 14), (11, 5), 5)
	yield "rage", BLOOD, I().poly([(1, 3), (6, 6), (3, 9)], 5).poly([(14.5, 3), (9.5, 6), (12.5, 9)], 5).poly([(3, 10), (12.5, 10), (11, 14), (5, 14)], 3).dot(5, 10, 5).dot(7, 10, 5, 1).dot(10, 10, 5)
	yield "stone", STONE, I().poly([(5, 2), (11, 1), (15, 7), (13, 14), (4, 15), (1, 9)], 3).path((6, 3), (8, 8), (13, 9), tone=1).path((8, 8), (5, 13), tone=1)


	yield "water", MANA_PAL, I().poly([(8, 0), (13, 9), (11, 14), (5, 14), (2.5, 9)], 3).dot(5, 9, 5, 2).ring(8, 9.5, 3.2, 5, 1, 20, 100)


def extras():
	I = Icon
	yield "burn", EMBER, I().poly([(6, 1), (10, 8), (8, 14), (3, 14), (1, 9)], 3).poly([(11, 5), (15, 11), (13, 15), (9, 15), (8, 11)], 4)
	yield "chill", FROST, I().poly([(1, 2), (5, 2), (3, 12)], 3).poly([(6, 2), (10, 2), (8, 15)], 4).poly([(11, 2), (15, 2), (13, 10)], 3).line((1, 1), (14, 1), 4)
	yield "venom", VENOM, I().poly([(7.5, 0), (12.5, 9), (11, 14), (4, 14), (2.5, 9)], 3).dot(5, 9, 5, 2).dot(9, 11, 1).dot(8, 7, 1)
	yield "decay", GREY, I().disc(7.5, 6.5, 5.3, 3).line((5, 12), (10, 12), 3, 2).dot(4, 6, 0, 3).dot(9, 6, 0, 3).dot(7, 10, 1).dot(6, 13, 1).dot(9, 13, 1)
	yield "weaken", SHADOW, I().line((3, 1), (9, 7), 5, 2).line((11, 9), (12, 10), 4, 2).line((2, 8), (5, 5), 2).poly([(9, 11), (15, 11), (12, 16)], 4)
	yield "launch", WIND, I().poly([(7.5, 0), (14, 7), (1, 7)], 4).line((6, 7), (6, 10), 3, 3).line((2, 13), (12, 13), 2, 1).line((4, 15), (10, 15), 2)
	yield "push", STONE, I().poly([(0, 7.5), (5, 2), (5, 13)], 4).poly([(15.5, 7.5), (10.5, 2), (10.5, 13)], 4).line((6, 7), (9, 7), 3, 2)
	yield "leech", BLOOD, I().disc(4.8, 5.5, 3.4, 3).disc(10.2, 5.5, 3.4, 3).poly([(1.4, 7), (13.6, 7), (7.5, 14.5)], 3).dot(4, 4, 5, 2)
	yield "shield", GOLD, I().poly([(1.5, 2), (13.5, 2), (13, 9), (7.5, 15), (2, 9)], 3).line((7, 4), (7, 11), 5).line((4, 6), (10, 6), 5)
	yield "haste", WIND, I().poly([(6, 2), (10, 2), (10, 9), (15, 11), (15, 14), (5, 14)], 3).line((0, 5), (4, 5), 4).line((1, 8), (4, 8), 4).line((0, 11), (3, 11), 4)


def boosts():
	I = Icon
	yield "power", BLOOD, I().line((12, 1), (5, 8), 5, 2).line((2, 7), (7, 12), 3, 2).line((1, 13), (3, 11), 2, 2)
	yield "wide", SOUL_PAL, I().disc(7.5, 7.5, 1.6, 5).poly([(0, 0), (6, 0), (0, 6)], 4).poly([(15.5, 0), (9.5, 0), (15.5, 6)], 4).poly([(0, 15.5), (6, 15.5), (0, 9.5)], 4).poly([(15.5, 15.5), (9.5, 15.5), (15.5, 9.5)], 4)
	yield "echo", ARCANE, I().ring(2, 7.5, 4, 5, 1.4, 310, 410).ring(2, 7.5, 8, 4, 1.4, 310, 410).ring(2, 7.5, 12, 3, 1.4, 315, 405).dot(1, 7, 5, 2)
	yield "swift", STORM, I().poly([(1, 1), (8, 7.5), (1, 14)], 4).poly([(8, 1), (15, 7.5), (8, 14)], 4)
	yield "lasting", GOLD, I().line((2, 1), (13, 1), 4).line((2, 14), (13, 14), 4).poly([(3, 2), (13, 2), (8, 8)], 3).poly([(3, 14), (13, 14), (8, 7)], 3).poly([(5, 14), (11, 14), (8, 11)], 5)


SOUL_PAL = [NIGHT[0], *SOUL]


def icons():
	made = {**{n: i.image(GREY) for n, i in shapes()}, **{f"element/{n}": i.image(p) for n, p, i in elements()}, **{n: i.image(p) for n, p, i in (*extras(), *boosts())}}
	for name, im in made.items():
		path = OUT / f"craft/{name}.png"
		path.parent.mkdir(parents=True, exist_ok=True)
		im.save(path)
	return made


def bench():
	top, side, trim, page, crystal = Tile(81), Tile(82), Tile(83), Tile(84), Tile(85)
	for x in range(16):
		for y in range(16):
			side.put(x, y, WOOD[max(1, 3 - (x % 5 == 4) * 2 + ((x * 5 + y * 3) % 11 == 0) - ((x + y * 7) % 13 == 0))])
			edge = min(x, y, 15 - x, 15 - y)
			# Permukaan beludru ungu dalam bingkai emas, dengan lingkaran sihir
			d = math.hypot(x - 7.5, y - 7.5)
			top.put(x, y, WOOD[4 if y == 0 or x == 0 else 2] if edge == 0 else GOLD[3 if x < 8 else 2] if edge == 1 else SHADOW[1])
			if edge > 1 and (5 <= d < 6 or 2 <= d < 2.9):
				top.put(x, y, ARCANE[3 if d > 4 else 4])
			trim.put(x, y, GOLD[4 if y % 4 == 0 else 3 if y % 4 < 3 else 1])
			page.put(x, y, PAPER[4 if (y % 3) else 3])
			crystal.put(x, y, ARCANE[5 if (x + y) % 7 == 0 else 4 if x % 4 < 2 else 3])
	for x, y in ((7, 3), (8, 3), (3, 8), (12, 8), (7, 12), (8, 12)):
		top.put(x, y, ARCANE[5])
	for y in (0, 15):
		for x in range(16):
			side.put(x, y, WOOD[1 if y else 5])
	# Tulisan di halaman buku
	for y in (3, 5, 7, 9, 11):
		for x in range(2, 14):
			if (x * 7 + y) % 5 and x not in (7, 8):
				page.put(x, y, PAPER[1])
	for name, t in (("bench_top", top), ("bench_side", side), ("bench_trim", trim), ("bench_page", page), ("bench_crystal", crystal)):
		save(name, t)
	legs = [part([x, 0, z], [x + 3, 10, z + 3], "s") for x in (1, 12) for z in (1, 12)]
	feet = [part([x - .5, 0, z - .5], [x + 3.5, 1.5, z + 3.5], "g") for x in (1, 12) for z in (1, 12)]
	board = [part([0, 10, 0], [16, 12, 16], "s", "north south east west down"), part([0, 12, 0], [16, 12.01, 16], "t", "up")]
	shelf = [part([2, 3, 2], [14, 4, 14], "s"), part([4, 4, 5], [7, 6, 11], "b"), part([8, 4, 4], [12, 5, 10], "p"), part([8, 5, 4.5], [11.5, 6, 9.5], "b")]
	# Buku terbuka di tengah, dua kristal berdiri, satu gulungan
	book = [part([3.5, 12.2, 5], [8, 12.8, 11], "p", rot=(-22.5, "z", [8, 12.2, 8]), uv=[1, 1, 7, 13]), part([8, 12.2, 5], [12.5, 12.8, 11], "p", rot=(22.5, "z", [8, 12.2, 8]), uv=[9, 1, 15, 13]),
		part([7.5, 12, 4.8], [8.5, 12.6, 11.2], "g")]
	glow = [part([1.5, 12, 1.5], [3.5, 17, 3.5], "c", shade=False), part([2.5, 12, 3], [4, 14.5, 4.5], "c", rot=(22.5, "x", [3, 12, 4]), shade=False), part([12.8, 12, 12.6], [14.2, 15, 14], "c", shade=False)]
	roll = [part([11, 12, 1.5], [14.5, 13.5, 3], "p"), part([12.4, 11.9, 1.4], [13, 13.6, 3.1], "r")]
	textures = {"particle": tex("bench_side"), "s": tex("bench_side"), "t": tex("bench_top"), "g": tex("bench_trim"), "p": tex("bench_page"), "c": tex("bench_crystal"), "b": tex("warden_tiles"), "r": tex("bench_trim")}
	block("spell_bench", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": textures, "elements": legs + feet + board + shelf + book + glow + roll})


def scroll():
	i = Icon().poly([(3, 3), (13, 3), (13, 13), (3, 13)], 4)
	im = i.line((2, 1), (13, 1), 3, 2).line((2, 13), (13, 13), 3, 2).image(PAPER)
	star = Icon().poly([(8, 4), (9, 7), (12, 8), (9, 9), (8, 12), (7, 9), (4, 8), (7, 7)], 3)
	for (x, y), t in star.px.items():
		im.putpixel((x, y), ARCANE[4 if abs(x - 7.5) + abs(y - 7.5) < 2 else 2])
	for x, y in ((1, 1), (14, 1), (1, 13), (14, 13)):
		im.putpixel((x, y), GOLD[3])
		im.putpixel((x, y + 1), GOLD[2])
	path = ASSETS / "textures/item/spell_scroll.png"
	im.save(path)
	write(ASSETS / "models/item/spell_scroll.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "mineadd:item/spell_scroll"}})


# Dari yang paling murah: urutan ini juga urutan pemakaiannya. Satu item tidak boleh ada di dua daftar.
MATERIALS = {
	"gulungan": "minecraft:paper", "efek": "minecraft:lapis_lazuli", "penguat": "mineadd:arcane_ingot",
	"arcane": "minecraft:amethyst_shard", "fire": "minecraft:blaze_powder minecraft:magma_cream mineadd:hound_fang mineadd:ember_core",
	"soul": "minecraft:soul_sand minecraft:soul_soil mineadd:soul_flame", "wind": "minecraft:feather minecraft:phantom_membrane minecraft:breeze_rod",
	"holy": "minecraft:glowstone_dust mineadd:glow_horn", "storm": "minecraft:copper_ingot minecraft:lightning_rod mineadd:crystal_heart",
	"frost": "minecraft:snowball minecraft:ice minecraft:packed_ice mineadd:azure_shard", "shadow": "minecraft:ink_sac mineadd:umbra_essence mineadd:shade_claw",
	"spirit": "minecraft:glow_berries minecraft:ender_pearl minecraft:ghast_tear mineadd:venom_fang", "rage": "minecraft:redstone mineadd:slag_plate",
	"water": "minecraft:kelp minecraft:prismarine_shard minecraft:prismarine_crystals minecraft:nautilus_shell",
	"stone": "minecraft:flint mineadd:ant_carapace mineadd:grave_iron mineadd:gargoyle_core",
}


def data():
	for name, items in MATERIALS.items():
		write(DATA / f"mineadd/tags/item/racik/{name}.json", {"values": items.split()})
	# Kelemahan monster (tags/entity_type/lemah) diisi langsung di berkasnya, jangan ditulis dari sini
	write(DATA / "minecraft/tags/block/mineable/axe.json", {"values": ["mineadd:spell_bench"]})
	write(DATA / "mineadd/recipe/spell_bench.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["aBa", "LAL", "P P"], "result": {"id": "mineadd:spell_bench"},
		"key": {k: {"item": v} for k, v in {"a": "minecraft:amethyst_shard", "B": "minecraft:book", "L": "minecraft:lapis_lazuli", "A": "mineadd:arcane_ingot"}.items()} | {"P": {"tag": "minecraft:planks"}}})
	write(DATA / "mineadd/advancement/recipes/spell_bench.json", {"parent": "minecraft:recipes/root", "criteria": {"bahan": {"trigger": "minecraft:inventory_changed",
		"conditions": {"items": [{"items": ["minecraft:amethyst_shard", "mineadd:arcane_ingot"]}]}}}, "rewards": {"recipes": ["mineadd:spell_bench"]}})


if __name__ == "__main__":
	made = icons()
	bench()
	scroll()
	data()
	if len(sys.argv) > 1: # lembar periksa
		sheet = Image.new("RGBA", (8 * 72, -(-len(made) // 8) * 72), NIGHT[2])
		for i, im in enumerate(made.values()):
			sheet.alpha_composite(im.resize((64, 64), 0), (i % 8 * 72 + 4, i // 8 * 72 + 4))
		sheet.save(sys.argv[1])
