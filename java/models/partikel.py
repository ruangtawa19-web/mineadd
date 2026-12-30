"""Partikel piksel buatan sendiri: tiap tokoh dan elemen punya bentuk sendiri, digambar per bingkai dengan tepi keras.
Menulis textures/particle/*.png dan particles/*.json. Geraknya diatur di client/render/PixelParticle.
Jalankan: python3 java/models/partikel.py [lembar.png]. Untuk melihatnya di game: MINEADD_KATALOG=1 java/models/alat/autopilot.sh"""
import json, math, pathlib, random, sys

from PIL import Image

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/mineadd"
# Dari inti paling terang (0) sampai garis tepi (4)
RAMPS = {
	"arcane": "fff0ff d9a8ff a35cff 6a2fd0 331a70",
	"fire": "fff6c8 ffd24a ff8a1f d9401c 6b1a1a",
	"soul": "eafff6 8ff5d8 2fc9b4 147a86 0c3a4a",
	"wind": "ffffff d3fff6 7fe6d8 3a9fa6 1f5560",
	"steel": "ffffff ffe9b0 ffb84a a8b4c0 56606e",
	"holy": "fffbe6 ffe48a ffb3c6 e8739a a8446e",
	"storm": "ffffff fff59a ffd02a e08a12 5a3f8c",
	"frost": "ffffff d6f6ff 8fd9fb 4a9fe8 2456a8",
	"shadow": "f0d8ff b878ff 6a34b8 34195e 120a20",
	"spirit": "f6ffd0 ccf56a 86cc3a 478a2c 24502a",
	"rage": "fff0b0 ff9a3c f0401e a01420 3c0a14",
	"water": "f0fbff 9fe0ff 3a9cf2 1b5fd0 122f78",
	"grain": "ffffff e4e4ec c6c6d2 a4a4b4 82828f",
	"stone": "e2e6ea b4bcc4 848e98 5a636e 383f48",
	"crypt": "b4aec2 8f88a2 6b647f 4a4460 2a263a",
	"bone": "fffbe8 e8dfc0 c4b68e 8c7c5c 544836",
}
RAMPS = {k: [tuple(bytes.fromhex(c)) + (255,) for c in v.split()] for k, v in RAMPS.items()}


class Art:
	def __init__(self, ramp, size):
		self.ramp, self.size, self.im = RAMPS[ramp], size, Image.new("RGBA", (size, size))

	def dot(self, x, y, shade):
		x, y = math.floor(x), math.floor(y)
		if 0 <= x < self.size and 0 <= y < self.size:
			self.im.putpixel((x, y), self.ramp[min(4, max(0, shade))])

	def line(self, x0, y0, x1, y1, shade, wide=1):
		steps = max(1, math.ceil(max(abs(x1 - x0), abs(y1 - y0))))
		for i in range(steps + 1):
			x, y = x0 + (x1 - x0) * i / steps, y0 + (y1 - y0) * i / steps
			for a in range(wide):
				for b in range(wide):
					self.dot(x + a - (wide - 1) / 2, y + b - (wide - 1) / 2, shade)

	def fill(self, shade):
		"""shade(x, y) memberi nomor warna, atau None untuk kosong. x dan y dihitung dari tengah gambar."""
		c = (self.size - 1) / 2
		for x in range(self.size):
			for y in range(self.size):
				s = shade(x - c, y - c)
				if s is not None:
					self.dot(x, y, s)

	def rows(self, *rows):
		"""Gambar dari huruf: angka = nomor warna, titik = kosong."""
		left, top = (self.size - len(rows[0])) // 2, (self.size - len(rows)) // 2
		for y, row in enumerate(rows):
			for x, c in enumerate(row):
				if c != ".":
					self.dot(left + x, top + y, int(c))
		return self

	def outline(self, shade=4):
		old = self.im.copy()
		for x in range(self.size):
			for y in range(self.size):
				if old.getpixel((x, y))[3] == 0 and any(0 <= x + a < self.size and 0 <= y + b < self.size and old.getpixel((x + a, y + b))[3]
						for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
					self.dot(x, y, shade)
		return self


SHEET = {}


def save(name, frames):
	SHEET[name] = frames


def turn(art, quarter):
	out = Art.__new__(Art)
	out.ramp, out.size, out.im = art.ramp, art.size, art.im.rotate(90 * quarter)
	return out


# --- Benturan: satu gambar besar tepat di titik kena, 7 bingkai, bentuknya khas tiap elemen ---
def bolt_path(rng, x, y, angle, length, bend=.9):
	points = [(x, y)]
	while length > 0:
		step = min(length, rng.uniform(2, 4))
		a = angle + rng.uniform(-bend, bend)
		x, y, length = x + math.cos(a) * step, y + math.sin(a) * step, length - step
		points.append((x, y))
	return points


def star(art, reach, thin, shade, turned=False):
	"""Kilau empat ujung: garis lurus yang menipis ke ujungnya."""
	def pixel(x, y):
		if turned:
			x, y = (x + y) * .7071, (x - y) * .7071
		x, y = abs(x), abs(y)
		far, near = max(x, y), min(x, y)
		return shade + int(far > reach * .45) + int(far > reach * .75) if far <= reach and near <= thin * (1 - far / reach) + .3 else None
	art.fill(pixel)


def hit_fire(t):
	"""Bola api bergumpal yang pecah jadi cincin lidah api."""
	a, rng = Art("fire", 24), random.Random(3)
	lumps = [rng.uniform(.8, 1.08) for _ in range(11)]
	out, hole = [3, 6.5, 9.5, 11, 11.6, 12, 12.2][t], [0, 0, 2, 5.2, 7.4, 8.8, 9.8][t]
	def pixel(x, y):
		d, wave = math.hypot(x, y), (math.atan2(y, x) + math.pi) / math.tau * 10.99
		edge = out * lumps[int(wave)] * (1.05 - .14 * abs(wave % 1 - .5) * 2)
		if d > edge or d < hole or t > 4 and wave % 1 < (t - 4) * .3:
			return None
		return min(4, int((d - hole) / max(.5, edge - hole) * 3 + t * .4))
	a.fill(pixel)
	return a


def hit_arcane(t):
	"""Segel persegi yang membuka dan berputar 45 derajat, dengan rune di sudutnya."""
	a = Art("arcane", 24)
	r = [2, 5, 7.5, 9, 10, 10.6, 11][t]
	def pixel(x, y):
		square, diamond = max(abs(x), abs(y)), (abs(x) + abs(y)) * .75
		if t < 5 and abs(square - r * .8) < .55:
			return 1 + t // 2
		if abs(diamond - r) < (.7 if t < 4 else .45) and (t < 5 or (int(x + 20) % 3)):
			return 0 + t // 2
		if square < 3 - t * .8:
			return 0
	a.fill(pixel)
	if t < 5:
		star(a, max(1, 8 - t * 1.6), 1.2, t // 2)
	return a


def hit_steel(t):
	a = Art("steel", 24)
	star(a, [5, 11, 9, 7, 5, 3, 1.5][t], [2.6, 2.2, 1.5, 1, .7, .5, .3][t], t // 3)
	star(a, [3, 7, 9, 6, 4, 2, 1][t], [1.6, 1.2, .8, .5, .4, .3, .2][t], 1, True)
	rng = random.Random(8)
	for i in range(9):
		angle, reach = math.tau * i / 9 + rng.uniform(-.3, .3), (3 + t * 1.6) * rng.uniform(.8, 1.1)
		if 0 < t < 6:
			a.line(12 + math.cos(angle) * reach, 12 + math.sin(angle) * reach, 12 + math.cos(angle) * (reach + 2.2 - t * .3), 12 + math.sin(angle) * (reach + 2.2 - t * .3), 1 + t // 3)
	return a


def hit_wind(t):
	"""Tiga sabetan melengkung berputar ke luar."""
	a = Art("wind", 24)
	def pixel(x, y):
		d, angle = math.hypot(x, y), math.atan2(y, x)
		curl = (angle * 3 / math.tau + d * .13 - t * .16) % 1
		out, wide = [4, 8, 10.5, 11.5, 12, 12, 12][t], [.9, .55, .42, .32, .24, .16, .1][t]
		return int(curl / wide * 3) + t // 4 if d < out and d > t * 1.45 and curl < wide else None
	a.fill(pixel)
	return a


def hit_frost(t):
	"""Kristal salju enam lengan yang mekar lalu pecah."""
	a = Art("frost", 24)
	reach, gap = [3, 7, 10, 11, 11, 11, 11][t], [0, 0, 0, 0, 3.5, 6, 8.5][t]
	for i in range(6):
		angle = math.tau * i / 6 + math.pi / 6
		ux, uy = math.cos(angle), math.sin(angle)
		a.line(12 + ux * gap, 12 + uy * gap, 12 + ux * reach, 12 + uy * reach, 1 + t // 3, 2 if t in (1, 2) else 1)
		for at, arm in ((.45, 3), (.75, 2.4)):
			if t and reach * at > gap:
				for side in (-1, 1):
					b = angle + side * 1.05
					a.line(12 + ux * reach * at, 12 + uy * reach * at, 12 + ux * reach * at + math.cos(b) * arm, 12 + uy * reach * at + math.sin(b) * arm, 2 + t // 4)
	if t < 4:
		a.fill(lambda x, y: 0 if abs(x) + abs(y) < 4 - t else None)
	return a


def hit_storm(t):
	a, rng = Art("storm", 24), random.Random(21 + t // 2)
	for i in range(6 if t < 5 else 4):
		path = bolt_path(rng, 12, 12, math.tau * i / 6 + .4, [4, 11, 12, 11, 10, 9, 8][t])
		skip = [0, 0, 0, 1, 1, 2, 2][t]
		for (x0, y0), (x1, y1) in list(zip(path, path[1:]))[skip:]:
			if t < 4:
				a.line(x0, y0, x1, y1, 2, 2)
			a.line(x0, y0, x1, y1, t // 3)
	if t < 4:
		a.fill(lambda x, y: 0 if max(abs(x), abs(y)) < 3 - t * .7 else None)
	return a


def hit_holy(t):
	"""Bunga cahaya delapan kelopak dengan kilau di tengah."""
	a = Art("holy", 24)
	def pixel(x, y):
		d, angle = math.hypot(x, y), math.atan2(y, x)
		edge = [3, 6, 9, 11, 11.8, 12, 12][t] * (.55 + .45 * abs(math.cos(angle * 4)))
		hole = [0, 0, 0, 3.5, 6, 8, 9.6][t]
		return min(3, 1 + int(d / edge * 2.5) + t // 5) if hole <= d < edge else None
	a.fill(pixel)
	if t < 5:
		star(a, [3, 7, 9, 6, 3][t], 1.4, 0)
	return a


def hit_shadow(t):
	"""Mata bayangan terbuka, menatap, lalu terkoyak tiga cakaran."""
	a = Art("shadow", 24)
	lid = [.6, 2.6, 4.6, 5, 4, 2, .6][t]
	def pixel(x, y):
		edge = lid * (1 - (x / 11.5) ** 2)
		if abs(y) > edge + 1.1:
			return None
		if abs(y) > edge:
			return 1
		if t in (2, 3) and abs(x) < 1.1 and abs(y) < edge - .8:
			return 4
		return 0 if abs(x) < 3 and t in (1, 2, 3) and abs(x) + abs(y) * .5 < 3.4 else 2 if abs(x) < 5.4 else 3
	a.fill(pixel)
	if t >= 3:
		for i in range(3):
			x = 6 + i * 5
			a.line(x + 3, 3 + (t - 3) * 2, x - 3, 21, 0 if t < 5 else 1, 2 if t < 5 else 1)
	return a


def hit_spirit(t):
	"""Pusaran daun: delapan daun keluar melingkar."""
	a = Art("spirit", 24)
	if t < 4:
		a.fill(lambda x, y: (0 if math.hypot(x, y) < 3 - t * .6 else 1) if math.hypot(x, y) < 5 - t else None)
	for i in range(8):
		angle, d = math.tau * i / 8 + t * .28, 2.5 + t * 1.45
		x, y, b = 12 + math.cos(angle) * d, 12 + math.sin(angle) * d, angle + 1.1
		size = [1, 2.2, 3, 3, 2.4, 1.6, .8][t]
		a.line(x - math.cos(b) * size, y - math.sin(b) * size, x + math.cos(b) * size, y + math.sin(b) * size, 1 + i % 2 + t // 4, 2 if t in (1, 2, 3, 4) else 1)
	return a


SKULL = ("..11111..", ".1000001.", "100000001", "144000441", "144010441", "100141001", ".1000001.", "..30303..", "..30303..")
def hit_soul(t):
	"""Tengkorak roh membesar, rahangnya terbuka, lalu tinggal asap."""
	a = Art("soul", 24)
	def pixel(x, y):
		scale = [.7, 1.2, 1.7, 1.9, 2, 2.1, 2.2][t]
		sx, sy = math.floor(x / scale + 4.5), math.floor((y + t * .5) / scale + 4.5)
		if not (0 <= sx < 9 and 0 <= sy < 9) or SKULL[sy][sx] == ".":
			return None
		if t > 3 and random.Random(int(x + 40) * 97 + int(y + 40) * 7).random() < (t - 3) * .27:
			return None
		return int(SKULL[sy][sx]) + t // 3
	a.fill(pixel)
	return a


def hit_rage(t):
	"""Kawah retak: cabang tebal membara dari tengah."""
	a, rng = Art("rage", 24), random.Random(5)
	for i in range(7):
		path = bolt_path(rng, 12, 12, math.tau * i / 7, [4, 9, 12, 12, 12, 12, 12][t], .5)
		for n, ((x0, y0), (x1, y1)) in enumerate(zip(path, path[1:])):
			if n >= t - 3:
				a.line(x0, y0, x1, y1, min(3, (n + t) // 2), 2 if n < 2 and t < 5 else 1)
	if t < 5:
		a.fill(lambda x, y: t // 2 if math.hypot(x, y) < 3.4 - t * .6 else None)
	return a.outline()


def hit_stone(t):
	"""Bongkah terlempar dari tengah kepulan."""
	a, rng = Art("stone", 24), random.Random(12)
	for i in range(8):
		angle, d = math.tau * i / 8 + rng.uniform(-.2, .2), (2 + t * 1.6) * rng.uniform(.8, 1.1)
		x, y, size = 12 + math.cos(angle) * d, 12 + math.sin(angle) * d, [6, 6, 5, 5, 4, 3, 2][t]
		for px in range(size):
			for py in range(size):
				a.dot(x + px - size / 2, y + py - size / 2, 0 if py == 0 else 3 if py == size - 1 or px == size - 1 else 1 + (px + i) % 2)
	return a


def hit_water(t):
	"""Mahkota cipratan: riak yang melebar, dan sepuluh tetes yang terlempar lalu jatuh."""
	a = Art("water", 24)
	out, wide = [3, 6, 8.5, 10, 11, 11.6, 12][t], [3, 3.4, 2.4, 1.8, 1.3, 1, .7][t]
	a.fill(lambda x, y: (1 + int((out - math.hypot(x, y * 1.15)) / wide * 2.4) + t // 4) if out - wide <= math.hypot(x, y * 1.15) < out else None)
	for i in range(10):
		angle, far = math.tau * i / 10 + .3, [2, 6, 9.5, 11, 11.5, 11.5, 11][t] * (.75 + .25 * (i % 2))
		x, y, size = 12 + math.cos(angle) * far, 12 + math.sin(angle) * far - [0, 1.5, 2.5, 2, .5, -1.5, -3][t], [2, 3, 3, 3, 2, 2, 1][t]
		for px in range(size):
			for py in range(size + (t in (1, 2))):
				a.dot(x + px - size / 2, y + py - size / 2, 0 if px == 0 and py < 2 else 2 + (px + py) // 3)
	if t < 3:
		a.fill(lambda x, y: t if math.hypot(x, y) < 3.4 - t else None)
	return a


for element in ("arcane", "fire", "soul", "wind", "steel", "holy", "storm", "frost", "shadow", "spirit", "rage", "stone", "water"):
	save("hit_" + element, [globals()["hit_" + element](t) for t in range(7)])


# --- Kilat: dua bingkai putih di depan benturan, sekejap, supaya kenanya terasa menghentak ---
def flash(element, t):
	a = Art(element, 24)
	reach = [11.5, 12, 9][t]
	star(a, reach, [3.4, 1.8, .7][t], [0, 0, 1][t], element in ("storm", "rage", "shadow"))
	if t < 2:
		star(a, reach * .62, [2.2, 1][t], 0, element not in ("storm", "rage", "shadow"))
		a.fill(lambda x, y: 0 if max(abs(x), abs(y)) < 3.6 - t * 1.6 else None)
	return a


for element in ("arcane", "fire", "soul", "wind", "steel", "holy", "storm", "frost", "shadow", "spirit", "rage", "stone", "water"):
	save("flash_" + element, [flash(element, t) for t in range(3)])
	# Pecahan: kotak polos bertepi gelap, seperti serpihan blok
	save("bit_" + element, [Art(element, 6).rows(*f.split("/")) for f in ("0011/0112/1123/2233", "011/112/223", "0111/1223", "01/12")])


# --- Gelombang di tanah: cincin rebah yang melebar, tepinya bergerigi khas elemen ---
TEETH = {"arcane": 12, "fire": 18, "soul": 9, "wind": 11, "holy": 8, "storm": 24, "frost": 6, "shadow": 7, "spirit": 10, "rage": 14, "stone": 16, "water": 10}
def shock(element, t):
	a, teeth = Art(element, 48), TEETH[element]
	def pixel(x, y):
		d, angle = math.hypot(x, y), math.atan2(y, x)
		wave = angle * teeth / math.tau % 1
		tooth = {"fire": abs(wave - .5) * 5, "storm": (wave > .5) * 3, "frost": (1 - abs(wave - .5) * 2) ** 3 * 6, "soul": math.sin(wave * math.pi) * 3,
			"rage": abs(wave - .5) * 6, "arcane": (.35 < wave < .65) * 3, "stone": (wave > .35) * 2, "water": (1 - wave) ** 2 * 4.5}.get(element, math.sin(wave * math.tau) * 1.5)
		out, wide = [6, 12, 16, 19, 20.5, 21.5, 22][t] - 3 + tooth, [6, 6.5, 5.5, 4.2, 3, 2, 1][t]
		if not out - wide <= d < out + 1 or element in ("stone", "rage") and t > 2 and wave < (t - 2) * .16:
			return None
		return int((out + 1 - d) / (wide + 1) * 3.2) + t // 4 if element != "stone" else 1 + int((out + 1 - d) / (wide + 1) * 3)
	a.fill(pixel)
	return a


for element in TEETH:
	save("shock_" + element, [shock(element, t) for t in range(7)])


# --- Bekas di lantai: pusat retakan yang masih menyala, lalu padam piksel demi piksel ---
def scar(element, t):
	a, rng = Art(element, 32), random.Random(element)
	arms = {"holy": 8, "frost": 6, "arcane": 8, "wind": 5}.get(element, 7)
	for i in range(arms):
		angle = math.tau * i / arms + rng.uniform(-.25, .25) * (element not in ("holy", "frost"))
		x = y = 15.5
		bend = {"wind": .35, "holy": 0, "frost": 0, "storm": .9}.get(element, .5)
		reach, step = rng.uniform(10, 15), 0
		while step < reach:
			angle += rng.uniform(-bend, bend) if element != "wind" else .28
			size = 2.4
			nx, ny = x + math.cos(angle) * size, y + math.sin(angle) * size
			a.line(x, y, nx, ny, min(4, 1 + int(step / reach * 2.6) + t), 2 if step < reach * .45 and t < 3 else 1)
			x, y, step = nx, ny, step + size
	a.fill(lambda x, y: min(4, t + int(math.hypot(x, y) / 1.6)) if math.hypot(x, y) < 3.6 - t * .5 else None)
	for x in range(32):
		for y in range(32):
			if rng.random() < [0, .05, .22, .45, .7][t]:
				a.im.putpixel((x, y), (0, 0, 0, 0))
	return a


for element in TEETH:
	save("scar_" + element, [scar(element, t) for t in range(5)])


# --- Percikan panjang: melesat dari titik kena, selalu searah terbangnya (kanan = depan) ---
def streak(element, t):
	a = Art(element, 16)
	tail = [12, 14, 11, 7, 4][t]
	for i in range(tail):
		k = i / tail # 0 di ujung depan, 1 di ekor
		shade = min(4, int(k * 3) + t // 2)
		a.dot(15 - i, 7, shade)
		if k < .55 and t < 4:
			a.dot(15 - i, 8, min(4, shade + 1))
		if .1 < k < .3 and t < 2:
			a.dot(15 - i, 6, shade + 1)
			a.dot(15 - i, 9, shade + 2)
	return a


for element in (*TEETH, "steel"):
	save("streak_" + element, [streak(element, t) for t in range(5)])


# --- Tebasan: sabit tebal yang menyapu, ujungnya tajam ---
def cut(element, t):
	a = Art(element, 32)
	head, tail = [-.3, .5, 1.15, 1.5, 1.6, 1.6][t], [-1.6, -1.6, -1.4, -.9, -.1, .7][t]
	def pixel(x, y):
		x, y = x + 5, y
		d, angle = math.hypot(x, y * 1.05), math.atan2(y, x)
		if not tail <= angle <= head:
			return None
		k = (angle - tail) / (head - tail)
		wide = 10 * math.sin(min(1, k * 1.15) ** .8 * math.pi * .93) * (1 - t * .09)
		depth = 17 - d
		if element == "shadow" and depth < wide and int(angle * 14) % 5 == 0:
			return None
		if element == "rage" and int(angle * 11 + 40) % 3 == 0:
			wide *= 1.35
		return min(4, int(depth / max(.6, wide) * 4) + t // 4) if 0 <= depth < wide else None
	a.fill(pixel)
	return a


for element in ("steel", "wind", "shadow", "rage"):
	save("cut_" + element, [cut(element, t) for t in range(6)])


# --- Butiran kecil ---
def rows(ramp, size, *frames):
	return [Art(ramp, size).rows(*f.split("/")) for f in frames]


save("arcane", rows("arcane", 8,
	"...1..../...1..../..101.../11000111/..101.../...1..../...2....", "...2..../..212.../.21012../2100012./.21012../..212.../...2....",
	"..22.../.2112../211122./.2112../..22...", "..3../.323./32123/.323./..3..", ".3./323/.3.", "3"))
# Skill dari Studio: putih, karena warnanya diberikan di game
save("skill", rows("grain", 8, "..1../.101./10001/.101./..1..", ".12./1001/2002/.22.", ".1./102/.2.", "12/23", "2"))
save("rune", rows("arcane", 8,
	"01110/.1.1./.1.1./01.10/2...2", "..1../.101./10101/..1../.222.", "111../1.1../11111/..1.1/..222", "1...1/.1.1./..0../.1.1./2...2", ".111./1...1/1.0.1/1...1/.2.2.", "1.1.1/1.1.1/.101./..1../..2.."))
save("ember", rows("fire", 8,
	"...2..../..22..../..212.2./.2112.../.21012../.210012./.310013./..3223..", "....2.../...2..../..2122../.2112.../.21012../.310013./..3223..", "..2..../..22.../.2122../.21012./.32123./..333..",
	"..3.../.32.../.3223./..323./..33..", "..3./.323/..3.", "3/4"))
save("cinder", rows("fire", 8, ".22./2101/2112/.33.", ".22./2112/3123/.33.", ".33./3223/3233/.44.", ".33/334/44."))
save("wisp", rows("soul", 10,
	"....2...../...22...../...212..../..2112.2../..211112../.21011012./.21411412./.21111112./..214412../...2222...", "...2....../....22..../...2112.../.2.2112.../..211112../.21011012./.21411412./.21111112./..214412../...2222...",
	"....3...../...23...../...2122.../..2112..../..211112../..241142../..211112../...2442.../....33....", "...3....../....3...../...322.../..32223.../..324423../..322223../...3333...", "....3../..33.../..3233./...33..", "..3/3../.4."))
save("grave_hand", rows("soul", 16,
	"......../......../......../..2..2../.2.22.2.", "......../..2..2../..22.2.2/.2222222/.3222223", "..1.1.../..1.1.1./2.2121.1/2.22121./22222222/.3222223/..32223.",
	".1.1.1../.1.1.1.1/.2121212/12.21212/12222222/.2222223/.3222223/..32223./..32223.", "1..1..1./1.1.1..1/12.1212./.2121212/12222222/12222222/.3222223/..32223./..32223./..32223.",
	"......../.11111../.121211./.2121212/12222222/.2222223/.3222223/..32223./..32223./..32223.", "......../......../..2222../.323232./.3222223/..32223./..32223.", "......../......../......../..3333../.33.33.."))
save("bone", rows("bone", 8, "11..../111.../.112../..211./...111/...11.", ".11.11./.11111./...2.../.11111./.22.22.", "..111/..101/.121./112../11...", ".0110./011110/141141/.1111./.2121."))
save("rubble", [Art("crypt", 8).rows(*f.split("/")) for f in ("..001../.00112./1111223/1112233/.223334/..334..", ".0011./011223/112233/.23344", ".001/1123/2334/.34.", "00112/11223/12233/.334.")])
save("dust", rows("crypt", 12,
	"....00..../..0011100./.001111110/.011111111/0111111110/.111111122/..2111122./....222...", "...000..../.00111.00./.011111110/01111.1111/0111111112/.11.11122./..222..2..", "..00...00./.011..0110/.0111..11./0.11111.12/.1.111..2./..2..222..",
	"..0....1../.01...11../...11...1./.1..1..2../...2...2..", "..1....../......1.../.2......2./....2....", "......1/2....../....2.."))
save("smoke", rows("shadow", 12,
	"....33..../..3322333./.332212233/.322122223/3322222233/.332222333/..3333334./....444...", "...333..../.33223.33./.322222333/33221.2233/3322222334/.33.33334./..444..4..", "..33...33./.323..3233/.3223..33./3.32233.34/.3.333..4./..4..444..",
	"..3....3../.33...33../...33...3./.3..3..4../...4...4..", "..3....../......3.../.4......4./....4....", "......3/4....../....4.."))
save("petal", rows("holy", 8, "..11../.1122./.1223./12233./.33...", "......./..1122./.12233./..33...", "......./.11111./..333..", "11..../.221../.2321./..332./...3.."))
save("mote", rows("holy", 9, "0", "..1../..0../10001/..0../..1..", "...1.../...1.../..101../1100011/..101../...1.../...1...", "..2../..1../21012/..1../..2..", "2.2/.1./2.2", ".2./2.2/.2.", "2"))
save("heart", rows("holy", 11, "33.33/31013/31113/.313./..3..", ".33.33./3103113/3011113/3111123/.31123./..323../...3...", "33.....33/.3333333./331031133/3301111233/.3111123./..31123../...323.../....3....",
	".33.33./3103113/3011113/3111123/.31123./..323../...3...", "3.3./.323/..3."))
save("spark", rows("storm", 10, "1...../.1..../.01.../...1../...01./.....1", "..1../.1.../.01../...1./..1../..0..", "...1/.01./1.../.1../.2..", "...../1.0.1/.1.1./....2", "2.2/.1."))
save("feather", rows("storm", 10, "......12/....1012/...10122/..10122./.10122../.2222.../3......./", "......../..111.../.100011./12222222/..3333../3.......", "...11.../..1012../..1012../..1012../..222.../...3..../...3....", "11....../0112..../.01122../..22122./...222../......3."))
save("flake", rows("frost", 9, "...1.../.1.1.1./..101../1100011/..101../.1.1.1./...1...", "1.2.1/.101./20002/.101./1.2.1", "..1../..0../10001/..0../..1..", ".1.1./10.01/..2../10.01/.1.1."))
save("shard", rows("frost", 8, "...0.../..011../..011../.0112../.0122../..123../...3...", "0...../.01.../.0112./..1223/....3.", ".01../01123/.1233/..3.."))
save("leaf", rows("spirit", 8, ".....11/..11112/.112113/1121123/1211233/.22233./2......", "......./.11111./1222222/.11133./......3", "..1../.121./.121./.123./.123./..3../..3..", "11...../2111.../31211../.312211/..33122/....33."))
save("drop", rows("water", 8, "...1.../...1.../..111../.10122./.11223./.12233./..333..", "..1.../.112../10123./11233./.333..", ".11./1123/1233/.33.", ".1./123/.3."))
save("bubble", rows("water", 9, ".111./10..2/1...2/2...3/.223.", "..111../.10..2./10....2/1.....2/2.....3/.2...3./..223..", ".11222./10...2./1....3/2....3/.2233.", "1.2.1/...../2...2/...../1.2.3"))
save("spirit", rows("spirit", 9, "..2../.212./21012/.212./..2..", "...2.../..212../.21012./2100012/.21012./..212../...2...", "..2../.212./21012/.212./..2..", ".3./323/.3.", "3"))
save("fury", rows("rage", 8, "..2..../.212.2./.21212./2101122/2100112/.31113./..333..", "...2.../.2.212./.21212./.310113/.3113../..33...", "..3../.323./.3123/..323/..3..", ".3./334/.4.", "4"))
save("eye", rows("shadow", 12, "..........\n.1111111..".replace("\n", "/"), "...11111.../.112222211./1122000221./.112222211./...11111...", "....111..../..1122211../.112000211./1120040021./.112000211./..1122211../....111....", "....111..../..1122211../.112040211./1120040021./.112040211./..1122211../....111....", "...11111.../.112222211./1122040221./.112222211./...11111...", "11.......11/.111111111."))

if __name__ == "__main__":
	textures, defs = ASSETS / "textures/particle", ASSETS / "particles"
	for folder in (textures, defs):
		for old in folder.iterdir():
			old.unlink()
	for name, frames in SHEET.items():
		for i, art in enumerate(frames):
			art.im.save(textures / f"{name}_{i}.png")
		(defs / f"{name}.json").write_text(json.dumps({"textures": [f"mineadd:{name}_{i}" for i in range(len(frames))]}) + "\n")
	if len(sys.argv) > 1:
		from PIL import ImageDraw
		cell, per = 100, 2
		names = list(SHEET)
		im = Image.new("RGB", (per * (150 + 8 * cell), -(-len(names) // per) * cell), (40, 42, 54))
		pen = ImageDraw.Draw(im)
		for n, name in enumerate(names):
			ox, oy = n % per * (150 + 8 * cell), n // per * cell
			pen.text((ox + 8, oy + 40), name, fill="white")
			for i, art in enumerate(SHEET[name]):
				k = 96 // art.size
				big = art.im.resize((art.size * k,) * 2, Image.NEAREST)
				im.paste(big, (ox + 150 + i * cell, oy + (cell - big.height) // 2), big)
		im.save(sys.argv[1])
