"""Lingkaran sihir piksel, satu bentuk khas tiap elemen: textures/entity/sigil_<elemen>.png.
Tiap gambar berisi tiga cincin terpisah supaya bisa berputar berlawanan arah (ArcaneFxRenderer): luar 128 (pita rune), tengah 88 (bangun khas elemen), inti 40 (lambang), dan sebatang cahaya 8x32.
Acuannya lingkaran sihir anime: garis rapi dan simetris, cincin luar dan dalam berputar berlawanan, inti muncul lebih dulu.
Jalankan: python3 java/models/lingkaran.py [lembar.png]"""
import math, pathlib, random, sys, zlib

from PIL import Image

from partikel import RAMPS

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/mineadd/textures/entity"
OUTER, MIDDLE, CORE = 128, 88, 40
# Rune 5x5 karangan sendiri, tiap baris satu angka biner
RUNES = ["4 e 15 4 4", "11 a 4 a 11", "1f 4 e 15 4", "10 1c 12 1c 10", "4 a 11 a 4", "15 e 4 4 1f", "1 7 9 11 1f", "11 1b 15 11 11", "1f 1 f 8 1e", "4 4 1f 11 1f", "e 11 4 11 e", "12 14 18 14 12", "1f a a a 1b", "4 1e 5 e 4", "11 a 1f 4 4", "e 15 1f 4 e"]


class Disc:
	"""Kanvas bundar dengan pusat tepat di tengah. shade = nomor warna di RAMPS, 0 paling terang."""
	def __init__(self, ramp, size):
		self.ramp, self.size, self.c, self.im = RAMPS[ramp], size, (size - 1) / 2, Image.new("RGBA", (size, size))

	def dot(self, x, y, shade, alpha=255):
		x, y = math.floor(x + self.c + .5), math.floor(y + self.c + .5)
		if 0 <= x < self.size and 0 <= y < self.size:
			self.im.putpixel((x, y), self.ramp[shade][:3] + (alpha,))

	def fill(self, test, shade, alpha=255):
		for x in range(self.size):
			for y in range(self.size):
				if test(x - self.c, y - self.c):
					self.im.putpixel((x, y), self.ramp[shade][:3] + (alpha,))

	def ring(self, r, shade, wide=1.0, alpha=255):
		self.fill(lambda x, y: abs(math.hypot(x, y) - r) < wide / 2 + .1, shade, alpha)

	def band(self, r0, r1, shade, alpha):
		self.fill(lambda x, y: r0 < math.hypot(x, y) < r1, shade, alpha)

	def line(self, a, b, shade, wide=1):
		steps = max(1, math.ceil(max(abs(b[0] - a[0]), abs(b[1] - a[1])) * 1.5))
		for i in range(steps + 1):
			x, y = a[0] + (b[0] - a[0]) * i / steps, a[1] + (b[1] - a[1]) * i / steps
			for u in range(wide):
				for v in range(wide):
					self.dot(x + u - (wide - 1) / 2, y + v - (wide - 1) / 2, shade)

	def path(self, points, shade, wide=1, close=True):
		for a, b in zip(points, points[1:] + points[:1] if close else points[1:]):
			self.line(a, b, shade, wide)

	def star(self, points, skip, r, shade, wide=1, turn=-90):
		"""Bintang garis: tiap sudut dihubungkan ke sudut ke-skip berikutnya. skip 1 = segi banyak biasa."""
		p = around(points, r, turn)
		for i in range(points):
			self.line(p[i], p[(i + skip) % points], shade, wide)

	def nodes(self, points, r, size, turn=-90):
		"""Bulatan kecil di tiap sudut, berlubang supaya terbaca sebagai simpul."""
		for x, y in around(points, r, turn):
			self.fill(lambda a, b: math.hypot(a - x, b - y) < size, 1)
			self.fill(lambda a, b: math.hypot(a - x, b - y) < size - 1.6, 4, 200)
			self.dot(x, y, 0)

	def rows(self, text, dx=0, dy=0, scale=1):
		rows = text.split()
		for y, row in enumerate(rows):
			for x, c in enumerate(row):
				if c != ".":
					for u in range(scale):
						for v in range(scale):
							self.dot(dx + (x - len(row) / 2) * scale + u + .5, dy + (y - len(rows) / 2) * scale + v + .5, int(c))


def around(points, r, turn=-90):
	return [(math.cos(math.radians(turn + 360 * i / points)) * r, math.sin(math.radians(turn + 360 * i / points)) * r) for i in range(points)]


# --- Cincin luar: dua garis dengan pita rune di antaranya, dan tepi khas elemen ---
def wave(a, count, sharp):
	"""0..1, bergigi count kali sekeliling. sharp 1 = segitiga, lebih besar = lebih runcing."""
	return (1 - abs((a / math.tau * count) % 1 - .5) * 2) ** sharp


EDGES = { # tinggi tepi (0..1) menurut sudut
	"fire": lambda a: max(wave(a, 18, 1.6), .55 * wave(a + .12, 36, 1)),
	"frost": lambda a: max(wave(a, 12, 3), .5 * wave(a, 24, 3)),
	"storm": lambda a: (a / math.tau * 20) % 1,
	"holy": lambda a: 1 if wave(a, 24, 1) > .72 else 0,
	"shadow": lambda a: .5 + .3 * math.sin(a * 9) + .2 * math.sin(a * 17 + 1),
	"arcane": lambda a: 1 if wave(a, 16, 1) > .8 else 0,
	"wind": lambda a: ((a / math.tau * 9) % 1) ** 2,
	"stone": lambda a: 1 if (a / math.tau * 16) % 1 < .55 else .2,
	"soul": lambda a: wave(a, 10, .6) if wave(a, 10, 1) > .4 else 0,
	"spirit": lambda a: math.sin(wave(a, 14, 1) * math.pi / 2) * .9,
	"rage": lambda a: wave(a, 11, 1.2) * (1 if int(a / math.tau * 11) % 2 else .6),
	"water": lambda a: (.5 + .5 * math.sin(a * 12)) ** 2 + .25 * wave(a + .1, 24, 2),
	"steel": lambda a: 1 if (a / math.tau * 24) % 1 < .5 else 0,
}


def outer(name):
	d, edge = Disc(name, OUTER), EDGES[name]
	d.band(45, 57, 3, 70)
	d.fill(lambda x, y: 57 < math.hypot(x, y) < 58.2 + 5 * edge(math.atan2(y, x) % math.tau), 2)
	d.fill(lambda x, y: 57 < math.hypot(x, y) < 57.6 + 2.4 * edge(math.atan2(y, x) % math.tau), 1)
	d.ring(57, 1, 1.9)
	d.ring(45, 2, 1)
	d.ring(43, 3, 1, 190)
	rng, count = random.Random(zlib.crc32(name.encode())), 24
	picks = [rng.randrange(len(RUNES)) for _ in range(count // 4)] * 4 # simetris tiap seperempat putaran
	for i, pick in enumerate(picks):
		angle = math.tau * (i + .5) / count
		if i % 6 == 0: # permata pembagi
			x, y = math.cos(angle) * 51, math.sin(angle) * 51
			d.fill(lambda a, b: abs(a - x) + abs(b - y) < 5, 1)
			d.fill(lambda a, b: abs(a - x) + abs(b - y) < 3, 0)
			continue
		for row, bits in enumerate(RUNES[pick].split()):
			for col in range(5):
				if int(bits, 16) >> (4 - col) & 1:
					d.dot(round(math.cos(angle) * 51) + col - 2.5, round(math.sin(angle) * 51) + row - 2.5, 0) # selalu tegak supaya pikselnya utuh
	return d.im


# --- Cincin tengah: bangun khas elemen, jari-jari paling jauh 43 ---
def middle(name):
	d = Disc(name, MIDDLE)
	if name == "fire":
		d.star(3, 1, 41, 0, 2)
		d.path([p for i in range(3) for p in (around(3, 41)[i], around(3, 29, -30)[i])], 2, 1)
		for x, y in around(3, 29, 90):
			d.fill(lambda a, b: math.hypot(a - x, b - y) < 5.5, 2)
			d.fill(lambda a, b: math.hypot(a - x, b - y) < 3.2, 0)
		d.ring(21, 1, 1.4)
	elif name == "frost":
		d.star(6, 1, 41, 1, 2)
		for (x, y), (p, q) in zip(around(6, 40), around(6, 20)):
			d.line((p, q), (x, y), 0)
			a = math.atan2(y, x)
			for r in (27, 33):
				for side in (-.7, .7):
					d.line((math.cos(a) * r, math.sin(a) * r), (math.cos(a) * r + math.cos(a + side) * 7, math.sin(a) * r + math.sin(a + side) * 7), 0)
		d.star(6, 1, 21, 2, 1, 0)
	elif name == "storm":
		d.star(8, 3, 41, 1, 1)
		zig = [p for i in range(12) for p in (around(12, 31)[i], around(12, 24, -75)[i])]
		d.path(zig, 0, 2)
		d.ring(41, 2, 1)
	elif name == "holy":
		for i in range(12):
			a = math.radians(30 * i - 90)
			r = 41 if i % 2 == 0 else 33
			tip, l, m = (math.cos(a) * r, math.sin(a) * r), a - .16, a + .16
			d.path([(math.cos(l) * 22, math.sin(l) * 22), tip, (math.cos(m) * 22, math.sin(m) * 22)], 0 if i % 2 == 0 else 2, 1, False)
		d.ring(22, 1, 1.9)
		d.ring(41.5, 2, 1)
	elif name == "shadow":
		d.fill(lambda x, y: math.hypot(x, y) < 41 and math.hypot(x - 9, y) > 35.5, 2)
		d.fill(lambda x, y: math.hypot(x, y) < 41 and math.hypot(x - 12, y) > 41, 1)
		d.ring(41, 1, 1.2)
		d.star(5, 2, 31, 0, 1, 0)
		d.nodes(5, 31, 3.4, 0)
	elif name == "arcane":
		d.star(7, 3, 40, 0, 1)
		d.star(7, 2, 40, 2, 1)
		d.nodes(7, 38, 4.2)
		d.ring(21, 1, 1.4)
	elif name == "wind":
		for arm in range(3):
			for wide, shade in ((3.2, 2), (1.4, 0)):
				for i in range(300):
					t = i / 299
					r, a = 21 + 20 * t, math.tau * arm / 3 + t * 3.6
					for k in range(-1, 2):
						d.dot(math.cos(a) * (r + k * wide / 2 * (1 - t)), math.sin(a) * (r + k * wide / 2 * (1 - t)), shade)
		d.ring(41.5, 1, 1)
		d.ring(20, 1, 1)
	elif name == "stone":
		d.star(4, 1, 42, 1, 2)
		d.star(4, 1, 42, 0, 2, -45)
		d.fill(lambda x, y: 20 < max(abs(x), abs(y)) < 22.4, 2)
		for x, y in around(4, 33):
			d.fill(lambda a, b: max(abs(a - x), abs(b - y)) < 3.1, 0)
	elif name == "soul":
		d.star(5, 1, 38, 1, 2)
		d.star(5, 2, 38, 2, 1)
		d.nodes(5, 36, 6)
		d.ring(20.5, 1, 1.2)
	elif name == "spirit":
		for i in range(8):
			a = math.tau * i / 8 - math.pi / 2
			c, s = math.cos(a), math.sin(a)
			leaf = lambda x, y, w: 19 < x * c + y * s < 41 and abs(y * c - x * s) < w * math.sin((x * c + y * s - 19) / 22 * math.pi) ** .8
			d.fill(lambda x, y: leaf(x, y, 6), 1 if i % 2 == 0 else 2)
			d.fill(lambda x, y: leaf(x, y, 4.4), 3, 120)
			d.line((c * 20, s * 20), (c * 37, s * 37), 0)
		d.ring(41.5, 2, 1)
		d.ring(19, 1, 1.2)
	elif name == "rage":
		d.star(11, 4, 41, 2, 1)
		d.path([p for i in range(9) for p in (around(9, 41)[i], around(9, 24, -70)[i])], 0, 2)
	elif name == "water":
		# Tiga ombak berkejaran, dengan riak di dalamnya
		for r, shade, wide in ((38, 0, 2), (31, 2, 1), (26, 1, 1)):
			p = []
			for i in range(180):
				a = math.tau * i / 180
				p.append((math.cos(a) * (r + 3 * math.sin(a * 6 + r)), math.sin(a) * (r + 3 * math.sin(a * 6 + r))))
			d.path(p, shade, wide)
		for x, y in around(6, 34.5):
			d.fill(lambda a, b: math.hypot(a - x, b - y) < 3.2, 0)
			d.fill(lambda a, b: math.hypot(a - x + .8, b - y + .8) < 1.4, 3)
		d.ring(20.5, 1, 1.2)
	elif name == "steel":
		d.fill(lambda x, y: 34 < math.hypot(x, y) < 37 + 4 * EDGES["stone"]((math.atan2(y, x) + .1) % math.tau), 1)
		d.star(4, 1, 34, 0, 2)
		for x, y in around(4, 39):
			d.line((x * .55, y * .55), (x, y), 0, 2)
		d.ring(21, 2, 1.6)
	return d.im


# --- Inti: lambang elemen di dalam lingkaran kecil ---
EMBLEMS = {
	"fire": "....1.... ...11.... ...111... .1.1111.. .1110111. 111000111 110000011 .1100011. ..11111..",
	"frost": "....0.... .0..0..0. ..0.0.0.. ...000... 000000000 ...000... ..0.0.0.. .0..0..0. ....0....",
	"storm": ".....000. ....000.. ...000... ..000.... .0000000. ....000.. ...000... ..000.... .00......",
	"holy": "....0.... .1..0..1. ..1.0.1.. ...000... 000000000 ...000... ..1.0.1.. .1..0..1. ....0....",
	"shadow": "......... ..11111.. .1100011. 110000011 100.0.001 110000011 .1100011. ..11111.. .........",
	"arcane": "....0.... ....0.... ...000... ..00000.. 000000000 ..00000.. ...000... ....0.... ....0....",
	"wind": "..11111.. .1.....1. ....11..1 ...1..1.1 .1.1.0..1 .1..1..1. .1...11.. ..1...... ...1111..",
	"stone": "....0.... ..00000.. 001111100 0.01110.0 0..010..0 0...0...0 00..0..00 ..00000.. ....0....",
	"soul": "..00000.. .0000000. 000000000 0...0...0 0...0...0 000000000 .0000000. ..0.0.0.. ..0.0.0..",
	"spirit": "......000 ....00110 ...011110 ..0111010 .01110110 .0110110. 0.011110. .0.0000.. 0........",
	"rage": "0...0...0 00..00..0 .00..00.0 .00..00.. ..00..00. ..00..00. ...0...00 ...0....0 .........",
	"water": "....0.... ....0.... ...000... ..00000.. ..00.00.. .00...00. .0.1...0. .00...00. ..00000..",
	"steel": "....0.... ...000... ...010... ...010... ...010... ...010... .1111111. ....2.... ...222...",
}


def core(name):
	d = Disc(name, CORE)
	d.band(0, 17, 4, 120)
	d.ring(18.5, 1, 1.9)
	d.ring(15.5, 2, 1)
	d.rows(EMBLEMS[name], scale=2)
	return d.im


def sheet(name):
	im = Image.new("RGBA", (256, 128))
	im.paste(outer(name), (0, 0))
	im.paste(middle(name), (OUTER, 0))
	im.paste(core(name), (OUTER, MIDDLE))
	for y in range(32): # cahaya yang naik dari tepi: rapat di bawah, putus-putus di atas
		for x in range(8):
			if y > 20 or y % (3 if y > 9 else 5) > 1:
				im.putpixel((OUTER + CORE + x, MIDDLE + y), RAMPS[name][1 if 2 <= x <= 5 else 2][:3] + (int(230 * ((y // 4 + 1) / 8) ** 1.5),))
	return im


if __name__ == "__main__":
	sheets = {name: sheet(name) for name in EDGES}
	for name, im in sheets.items():
		im.save(OUT / f"sigil_{name}.png")
	if len(sys.argv) > 1:
		view = Image.new("RGB", (4 * 384, 4 * 384), (30, 28, 36))
		for i, im in enumerate(sheets.values()):
			whole = im.crop((0, 0, OUTER, OUTER))
			whole.alpha_composite(im.crop((OUTER, 0, OUTER + MIDDLE, MIDDLE)), ((OUTER - MIDDLE) // 2,) * 2)
			whole.alpha_composite(im.crop((OUTER, MIDDLE, OUTER + CORE, MIDDLE + CORE)), ((OUTER - CORE) // 2,) * 2)
			whole = whole.resize((384, 384), 0)
			view.paste(whole, (i % 4 * 384, i // 4 * 384), whole)
		view.save(sys.argv[1])
