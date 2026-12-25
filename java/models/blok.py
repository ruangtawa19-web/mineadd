"""Semua blok dungeon Mineadd: tekstur piksel 16x16, model, blockstate, drop, dan tag. Jalankan: python3 java/models/blok.py

Tekniknya dari mempelajari bata dungeon di mod lain (tidak ada tekstur yang disalin): bata besar, tepi atas terang,
tepi bawah gelap, noda berkelompok dan bukan titik acak, satu warna aksen."""
import json, math, pathlib, random

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS, DATA = ROOT / "assets/mineadd", ROOT / "data"
hexes = lambda s: [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for h in s.split()]
CRYPT = hexes("1d2029 2d323f 414857 555e6e 6c7685 8a94a0")
WARDEN = hexes("17131f 251f32 372f49 4a4060 5f5478 7d7197")
ROYAL = hexes("241d20 3a2f2f 54443f 6f5b50 8c7562 ae967a")
GOLD = hexes("5a3420 8a5a2b b98336 e0b04e f7dc84 fff3bf")
MOSS = hexes("28382c 385039 4d6b45 688854")
SOUL = hexes("0f4a5c 1f8f9c 3fc9cc 86f2e6 d9fff8")
IRON = hexes("191a22 2a2c37 3f424f 595d6b 7a7f8c a3a8b1")
# Dinding alami tiap kelompok lantai: biru pucat, hijau berlumut, gua merah tanah, dan kristal
AZURE = hexes("1b2b40 27405c 38597a 4f7899 6f9bb8 9cc3d6")
VERDANT = hexes("1c2b25 2b4035 3f5b47 58785a 799871 a3bd92")
EMBER = hexes("21130f 38201a 543126 704635 926050 b98468")
CRYSTAL = hexes("23264a 34396b 4c5491 6f7dba 9db0e0 d3e2ff")
UMBRA = hexes("120f1c 1f1a30 302947 433a60 5b5080 8176ab")
MEADOW = hexes("1e3a34 2b5445 3b7156 539069 78b184 a9d6a4")
SKY = hexes("2f5fa8 4b8fd8 7cc0f2 b4e6ff f0fdff")
LIME = hexes("2f6b3a 58a848 95dc62 d2f78f f8ffd8")
LAVA = hexes("7a2414 c2431b f0812b ffc25a fff0b8")
# Zona baru di dungeon Hydra: nama = (batu, urat menyala, seed)
ZONES = {
	"terra": (hexes("2a1c12 46301d 64472b 82613d a27f55 c4a478"), hexes("7a4a14 c2821f f0b53a ffdc7a fff5c8"), 201),
	"tide": (hexes("0e2233 17384e 22536c 34738c 5396a9 86bfca"), hexes("0f5a6c 1f95a8 43cfe0 96f2f5 e6ffff"), 211),
	"venom": (hexes("1c1a28 302a40 463c59 5f5175 7d6c93 a293b3"), hexes("3a6b14 6cb01f a6e83a d8ff86 f7ffdc"), 221),
	"frost": (hexes("2b4260 47668a 6a8db0 93b5d0 bcd8e8 e6f6fc"), hexes("5fa8d8 8fd0f0 b8ebff def9ff ffffff"), 231),
	"storm": (hexes("161a2e 262c48 3a4265 525b84 717ba6 9da6c9"), hexes("8a6a14 d0a520 ffd83f fff08c fffbd8"), 241),
	"abyss": (hexes("150c1c 26162f 3b2347 543361 734a82 9b6fab"), hexes("5a1478 9a28c2 d64cf0 f29cff ffe6ff"), 251)}
VOID = (0, 0, 0, 0)
# Logam langka (models/logam.py) dan bloknya, disebut di sini karena berkas tag dipakai bersama
METALS = ("glacium", "solarite", "viridium", "abyssite", "infernite", "astralite", "mythril")
ORES = ("glacium_ore", "solarite_ore", "deepslate_solarite_ore", "viridium_ore", "deepslate_viridium_ore", "abyssite_ore", "infernite_ore", "astralite_ore", "mythril_ore")
# Stasiun racik dan senjata paduan (models/matriks.py), disebut di sini karena alasan yang sama
STATIONS = ("mega_matrix", "master_matrix", "alloy_smelter")
FORGED = {"sword": ["runeblade", "storm_saber", "prism_blade"], "spear": ["sun_spear", "void_glaive"], "greatsword": ["magma_cleaver", "starfall"]}

# Blok desa dan kerajaan (models/desa.py)
VILLAGE = tuple(n + s for n in ("thatch", "clay_tiles", "slate_tiles", "pale_bricks") for s in ("", "_stairs", "_slab")) + (
	"mossy_pale_bricks", "pale_trim", "plaster", "plaster_cross", "plaster_brace", "plaster_brace_mirrored", "field_stone", "paving", "lattice_window", "royal_banner", "royal_banner_tail")


class Tile:
	def __init__(self, seed, base=VOID):
		self.rng, self.px = random.Random(seed), {(x, y): base for x in range(16) for y in range(16)}

	def put(self, x, y, c):
		if 0 <= x < 16 and 0 <= y < 16:
			self.px[x, y] = c

	def slab(self, x, y, w, h, pal, tone=3, frame=True):
		"""Satu batu: isi bernoda, tepi atas dan kiri terang, tepi bawah dan kanan gelap."""
		blot = [(self.rng.randrange(w), self.rng.randrange(h), self.rng.choice((-1, -1, 1))) for _ in range(max(1, w * h // 14))]
		for i in range(w):
			for j in range(h):
				t = tone + next((d for a, b, d in blot if abs(a - i) + abs(b - j) * 1.5 <= 1.5), 0)
				if frame:
					t = tone + 1 if j == 0 else tone - 1 if j == h - 1 else t
					t += (i == 0 and 0 < j < h - 1) - (i == w - 1)
				self.put((x + i) % 16, (y + j) % 16, pal[max(1, min(5, t))])
		return self

	def bricks(self, pal, rows=((0, 0), (8, 8)), h=8, w=16):
		"""Bata bersusun selang-seling, celahnya satu piksel paling gelap. Bersambung mulus antar blok."""
		for k in self.px:
			self.px[k] = pal[0]
		for y, shift in rows:
			for x in range(0, 16, w):
				self.slab(x + shift, y, w - 1, h - 1, pal, self.rng.choice((2, 3, 3)))
		return self

	def crack(self, pal, start, steps):
		x, y = start
		for _ in range(steps):
			self.put(x % 16, y % 16, pal[0])
			if self.rng.random() < .5:
				self.put((x + 1) % 16, y % 16, pal[min(5, 4)])
			x, y = x + self.rng.choice((-1, 0, 1, 1)), y + self.rng.choice((0, 1, 1))
		return self

	def moss(self, spots):
		for cx, cy, r in spots:
			for x in range(cx - r, cx + r + 1):
				for y in range(cy - r, cy + r + 1):
					d = abs(x - cx) + abs(y - cy) * 1.4 + self.rng.random() * 1.6
					if d <= r + .6:
						self.put(x % 16, y % 16, MOSS[3 if y == cy - r else min(3, int((1 - d / (r + 1)) * 3) + self.rng.randrange(2))])
		return self

	def art(self, x, y, rows, key):
		for j, row in enumerate(rows):
			for i, ch in enumerate(row):
				if ch in key:
					self.put(x + i, y + j, key[ch])
		return self

	def image(self):
		im = Image.new("RGBA", (16, 16))
		for k, c in self.px.items():
			im.putpixel(k, c)
		return im


SKULL = ["..######..", ".#hhhhhh#.", "#hmmmmmmd#", "#mooMMood#", "#moGMMoGd#", "#mmmoommd#", ".#mmmmmd#.", ".#o#mm#o#.", "..#mmmd#..", "...####..."]
RUNE = [["..##..", ".#..#.", "#.##.#", "#.##.#", ".#..#.", "..##..", "..##..", ".####."], ["#....#", ".#..#.", "..##..", "######", "..##..", "..##..", ".#..#.", "#....#"]]


def framed(seed, pal, trim=None):
	"""Batu utuh berbingkai pahat."""
	t = Tile(seed, pal[0]).slab(0, 0, 16, 16, pal, 3)
	for i in range(2, 14):
		for x, y, c in ((i, 2, 1), (2, i, 1), (i, 13, 5), (13, i, 4)):
			t.put(x, y, (trim or pal)[c])
	t.slab(3, 3, 10, 10, pal, 2, False)
	return t


def rock(seed, pal, count=5, tones=(2, 2, 3, 3)):
	"""Batu gua: pecahan bersudut berbeda ukuran, sisi atas terang dan celah gelap. Bersambung mulus antar blok."""
	t = Tile(seed, pal[0])
	seeds = [(t.rng.randrange(16), t.rng.randrange(16), t.rng.choice(tones)) for _ in range(count)]
	gap = lambda a, b: min(abs(a - b), 16 - abs(a - b))
	owner = {(x, y): min(range(count), key=lambda i: gap(x, seeds[i][0]) + gap(y, seeds[i][1]) * 1.5) for x, y in t.px}
	for (x, y), o in owner.items():
		up, down, left = (owner[(x + dx) % 16, (y + dy) % 16] != o for dx, dy in ((0, -1), (0, 1), (-1, 0)))
		tone = seeds[o][2] + (up and t.rng.random() < .7) - down - (t.rng.random() < .1)
		t.put(x, y, pal[max(1, min(4, tone))])
		if down and left:
			t.put(x, y, pal[0])
	return t


def rocks(seed, pal, amount=3):
	"""Beberapa variasi batu yang sama. Dipilih yang barisnya paling rata, karena garis gelap mendatar terlihat seperti papan kayu saat diulang."""
	def bands(t):
		rows = [sum(sum(t.px[x, y]) for x in range(16)) / 16 for y in range(16)]
		return max(rows) - min(rows)
	return sorted((rock(seed * 100 + i, pal) for i in range(80)), key=bands)[:amount]


def vein(t, glow, seed, count=3):
	"""Urat menyala di sela batu: gerombol kotak kecil dengan inti paling terang."""
	rng = random.Random(seed)
	for _ in range(count):
		x, y = rng.randrange(16), rng.randrange(16)
		for step in range(7):
			for dx, dy, c in ((0, 0, 4), (1, 0, 3), (0, 1, 2), (-1, 0, 2), (1, 1, 1)):
				k = (x + dx) % 16, (y + dy) % 16
				if c == 4 or t.px[k] not in glow[c:]:
					t.px[k] = glow[c]
			x, y = x + rng.choice((-1, 0, 1)), y + 1
	return t


def ground(seed, pal, specks, count):
	"""Tanah lantai: tenang di tengah supaya monster mudah dilihat, dengan butiran warna lain."""
	t = Tile(seed, pal[2])
	for _ in range(16):
		cx, cy, c = t.rng.randrange(16), t.rng.randrange(16), t.rng.choice((1, 3, 3))
		for dx, dy in ((0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (-1, 1)):
			if t.rng.random() < .8:
				t.put((cx + dx) % 16, (cy + dy) % 16, pal[c])
	for _ in range(count):
		x, y = t.rng.randrange(16), t.rng.randrange(16)
		t.put(x, y, t.rng.choice(specks))
		t.put((x + 1) % 16, y, t.rng.choice(specks))
	return t


def scales(seed, pal):
	"""Sisik bersusun: tiap sisik 8x8, ujung bawahnya membulat dan gelap, punggungnya terang. Baris berikutnya bergeser setengah sisik."""
	t = Tile(seed, pal[0])
	edge = (0, 0, 0, 0, 0, 1, 2, 3)
	for row in range(-1, 2):
		for col in range(-1, 3):
			tone = t.rng.choice((2, 3, 3))
			for j in range(8):
				for i in range(edge[j], 8 - edge[j]):
					rim = i == edge[j] or i == 7 - edge[j] or j == 7
					c = 1 if rim else tone + (j < 2) - (j > 5) + (i in (3, 4) and j < 5)
					t.put(col * 8 + i + (row % 2) * 4, row * 8 + j + 2, pal[max(1, min(5, c))])
	return t


def crystal_side(seed, pal):
	"""Bidang kristal: lajur miring terang dan gelap, tanpa celah hitam."""
	t = Tile(seed, pal[3])
	for (x, y) in t.px:
		k = (x + y // 2 + (y // 5) * 3) % 8
		t.px[x, y] = pal[5 if k == 0 else 4 if k < 3 else 3 if k < 6 else 2]
	return t


def cross(tile_name):
	"""Dua bidang menyilang seperti tanaman."""
	return {"parent": "minecraft:block/cross", "textures": {"cross": tex(tile_name), "particle": tex(tile_name)}}


def spike(name, texture):
	"""Batu runcing bertingkat; hanging=true menggantung dari langit-langit."""
	steps = ((3, 0, 5), (4.5, 5, 9), (6, 9, 13), (7, 13, 16))
	make = lambda flip: {"parent": "minecraft:block/block", "textures": {"rock": tex(texture), "particle": tex(texture)}, "elements": [
		part([a, 16 - hi if flip else lo, a], [16 - a, 16 - lo if flip else hi, 16 - a], "rock") for a, lo, hi in steps]}
	write(ASSETS / f"models/block/{name}_hanging.json", make(True))
	block(name, make(False), {"hanging=false": {"model": tex(name)}, "hanging=true": {"model": tex(name + "_hanging")}})


def pillar_side(seed, pal, trim):
	t = Tile(seed, pal[0])
	for x, w in ((0, 3), (3, 5), (8, 5), (13, 3)):
		for i in range(w):
			tone = 4 if i == 0 else 1 if i == w - 1 else 3
			for y in range(16):
				t.put(x + i, y, pal[max(1, tone - (t.rng.random() < .16))])
	return t


def rune(seed, pal, glyph):
	t = framed(seed, pal)
	return t.art(5, 4, RUNE[glyph], {"#": SOUL[3]}).art(5, 4, [r.replace("#", ".", 1) if i % 3 else r for i, r in enumerate(RUNE[glyph])], {"#": SOUL[4 if glyph else 3]})


def flame(frame):
	rng = random.Random(40 + frame % 8)
	t = Tile(frame)
	for x in range(2, 14):
		mid = 1 - abs(x - 7.5) / 6.5
		h = int(3 + 11 * mid * (.7 + .3 * rng.random()) + (x + frame) % 3)
		for j in range(h):
			k = j / h + abs(x - 7.5) / 9
			t.put(x, 15 - j, SOUL[4 if k < .3 else 3 if k < .55 else 2 if k < .85 else 1])
	return t


def save(name, tile, mcmeta=None):
	out = ASSETS / f"textures/block/{name}.png"
	out.parent.mkdir(parents=True, exist_ok=True)
	(tile.image() if isinstance(tile, Tile) else tile).save(out)
	if mcmeta:
		write(ASSETS / f"textures/block/{name}.png.mcmeta", mcmeta)


def write(path, data):
	path.parent.mkdir(parents=True, exist_ok=True)
	path.write_text(json.dumps(data, indent="\t") + "\n")


def tex(n):
	return n if ":" in n else f"mineadd:block/{n}"


def block(name, model, variants=None):
	"""model: dict model utuh. variants: isi blockstate, kalau tidak hanya satu."""
	write(ASSETS / f"models/block/{name}.json", model)
	write(ASSETS / f"models/item/{name}.json", {"parent": tex(name)})
	write(ASSETS / f"blockstates/{name}.json", {"variants": variants or {"": {"model": tex(name)}}})
	write(DATA / f"mineadd/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"mineadd:{name}"}],
		"conditions": [{"condition": "minecraft:survives_explosion"}]}]})
	NAMES.append(name)


def cube(name, tile, turn=False):
	"""tile boleh daftar: tiap blok memakai salah satunya secara acak."""
	tiles = tile if isinstance(tile, list) else [tile]
	names = [name if i == 0 else f"{name}_{i + 1}" for i in range(len(tiles))]
	models = [{"parent": "minecraft:block/cube_all", "textures": {"all": tex(n)}} for n in names]
	for n, t, m in zip(names, tiles, models):
		save(n, t)
		write(ASSETS / f"models/block/{n}.json", m)
	block(name, models[0], {"": [{"model": tex(n), "y": y} for n in names for y in (0, 90, 180, 270)]} if turn else None)


def part(a, b, t, faces="north south east west up down", rot=None, shade=True, uv=None):
	"""Satu kotak model; UV mengikuti letaknya, jadi kerapatan pikselnya sama dengan blok biasa."""
	auto = {"north": [16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]], "south": [a[0], 16 - b[1], b[0], 16 - a[1]], "west": [a[2], 16 - b[1], b[2], 16 - a[1]],
		"east": [16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]], "up": [a[0], a[2], b[0], b[2]], "down": [a[0], 16 - b[2], b[0], 16 - a[2]]}
	e = {"from": a, "to": b, "faces": {f: {"uv": uv or [max(0, min(16, v)) for v in auto[f]], "texture": "#" + t} for f in faces.split()}}
	if rot:
		e["rotation"] = dict(zip(("angle", "axis", "origin", "rescale"), rot))
	return e if shade else {**e, "shade": False}


def streaks(seed, pal, tones, step=3, sway=1):
	"""Serat memanjang ke bawah: kulit akar, tulang, atau tangkai. Bersambung mulus ke segala arah."""
	t = Tile(seed, pal[tones[0]])
	for x in range(16):
		tone, shift = t.rng.choice(tones), 0
		for y in range(16):
			if y % step == 0 and t.rng.random() < .4:
				tone = t.rng.choice(tones)
			t.put((x + shift) % 16, y, pal[max(0, min(5, tone + (t.rng.random() < .08)))])
	for _ in range(3 * sway):
		x, y = t.rng.randrange(16), t.rng.randrange(16)
		for j in range(t.rng.randrange(4, 9)):
			t.put(x % 16, (y + j) % 16, pal[max(0, tones[0] - 1)])
			t.put((x + 1) % 16, (y + j) % 16, pal[min(5, tones[-1] + 1)])
			x += t.rng.choice((-1, 0, 0, 0, 1)) * sway
	return t


def bumps(seed, pal, size, tones=(2, 3), hollow=False):
	"""Butiran bulat rapat: telur, karang, atau mutiara. hollow = tengahnya berlubang seperti karang."""
	t = Tile(seed, pal[1])
	for row in range(-1, 16 // size + 1):
		for col in range(-1, 16 // size + 1):
			tone = t.rng.choice(tones)
			for i in range(size):
				for j in range(size):
					d = math.hypot(i - (size - 1) / 2, j - (size - 1) / 2)
					if d <= size / 2 - .3:
						c = tone + (i + j < size - 1) + (i < size // 2 > j and d < size / 3) - (i + j > size + 1)
						t.put((col * size + i + row % 2 * size // 2) % 16, (row * size + j) % 16, pal[max(1, min(5, 0 if hollow and d < size / 5 else c))])
	return t


def dens():
	"""Isi sarang tiap bos (HydraDen)."""
	root = hexes("171a22 262a35 3a3d49 545565 747487 9a9bab")
	silk = hexes("6f7a78 98a5a0 bcc8c1 d6dfd7 ebf1ea ffffff")
	bone = hexes("4b3d33 7a6652 a8937a cdbb9d e6d9bf f8f0dc")
	cube("ancient_root", [streaks(301 + i, root, (2, 3, 3), 4) for i in range(2)])
	cube("silk_block", [weave(311 + i, silk) for i in range(2)], True)
	strand = Tile(313)
	for x, h in ((3, 13), (7, 16), (12, 10)):
		for j in range(h):
			strand.put(x + (j // 5) % 2, j, silk[4 if j % 4 else 5])
		strand.put(x + ((h - 1) // 5) % 2 - 1, h - 2, silk[2])
		strand.put(x + ((h - 1) // 5) % 2 + 1, h - 1, silk[3])
	save("silk_strand", strand)
	block("silk_strand", cross("silk_strand"))
	cube("spider_egg", bumps(314, hexes("2c3a1c 4d6a2c 7fa23e b2d25c dcf08e f8ffd0"), 8), True)
	slime = hexes("1f130d 3a2416 5a3820 7d5230 a3743f d1a35c")
	burrow = Tile(321, slime[2])
	for y in range(16):
		for x in range(16):
			wave = (y + round(math.sin(x / 16 * math.tau))) % 8
			burrow.put(x, y, slime[(1, 2, 3, 4, 3, 3, 2, 0)[wave] + (burrow.rng.random() < .12)])
	cube("burrow_wall", burrow)
	cube("old_bone", [streaks(331 + i, bone, (3, 4, 4), 5) for i in range(2)])
	cube("bone_dust", ground(333, bone, bone[4:], 10), True)
	cube("kraken_coral", bumps(341, hexes("3a1230 6b1f4a a8345f d9567a f58c9c ffc9c4"), 8, (2, 3, 3), True), True)
	hide = hexes("1a0a14 2c0f1a 45182a 5a2130 74303a 96505a")
	flesh = ground(345, hide, hide[1:4], 14)
	for x, y in ((3, 3), (11, 5), (5, 11), (13, 13)): # pengisap pucat
		for i, j, c in ((0, -1, "f0d6bc"), (-1, 0, "c9a08e"), (1, 0, "c9a08e"), (0, 1, "8a5f5c"), (0, 0, "2c0f1a")):
			flesh.put((x + i) % 16, (y + j) % 16, hexes(c)[0])
	cube("kraken_flesh", flesh, True)
	cube("shell_grit", ground(342, hexes("3a4a55 60747c 8a9a9a b3b9ae d8d3c0 f6efe0"), hexes("f58c9c fff6e8 86bfca"), 12), True)
	kelp = Tile(344)
	stem = hexes("0d3b3a 176058 2b8f74 57c78f b8ffd0 f4fff0")
	for y in range(16):
		x = 7 + round(1.4 * math.sin(y / 16 * math.tau))
		kelp.put(x, y, stem[2])
		kelp.put(x + 1, y, stem[1])
		if y % 5 == 1: # daun bergantian kiri kanan, dengan gelembung menyala di pangkalnya
			side = 1 if y % 2 else -1
			for i in range(2, 7):
				kelp.put(x + side * i, y - i // 2, stem[3 if i < 5 else 2])
				kelp.put(x + side * i, y - i // 2 + 1, stem[2 if i < 5 else 1])
			for i, j in ((2, 1), (3, 1), (2, 2), (3, 2)):
				kelp.put(x - side * i + (side < 0), y + j, stem[5 if j == 1 and i == 2 else 4])
	save("abyss_kelp", kelp)
	block("abyss_kelp", cross("abyss_kelp"))
	# Dinding laut: pita cahaya yang naik pelan, tembus pandang
	veil = Image.new("RGBA", (16, 256))
	for f in range(16):
		for y in range(16):
			for x in range(16):
				wave = math.sin((x + 2 * math.sin((y + f) / 16 * math.tau)) / 8 * math.tau) + math.sin((y + f) / 8 * math.tau + math.sin(x / 16 * math.tau))
				tone = 0 if wave < -.6 else 1 if wave < .9 else 2 if wave < 1.75 else 3
				veil.putpixel((x, f * 16 + y), ((6, 40, 66, 96), (9, 56, 86, 100), (26, 104, 134, 112), (120, 220, 232, 150))[tone])
	save("tide_veil", veil, {"animation": {"frametime": 3, "interpolate": True}})
	block("tide_veil", {"parent": "minecraft:block/cube_all", "textures": {"all": tex("tide_veil")}})
	cube("pearl", bumps(343, hexes("5a7a98 86a8c0 b4d0dc dbe9ec f4f8f6 ffffff"), 16, (3,)))
	cap = ground(351, hexes("2c0f3a 4a1a58 6e2878 973c94 c45cae f09cd0"), hexes("f09cd0 f09cd0"), 0)
	for x, y, r in ((3, 4, 2), (11, 2, 1), (9, 10, 2), (2, 12, 1), (14, 13, 1)):
		for i in range(-r, r + 1):
			for j in range(-r, r + 1):
				if math.hypot(i, j) <= r + .2:
					cap.put((x + i) % 16, (y + j) % 16, (216, 255, 134, 255) if i + j <= 0 else (166, 232, 58, 255))
	cube("shroom_cap", cap, True)
	cube("shroom_stem", streaks(352, hexes("4a4458 6d6680 978fa6 bcb4c4 dad4dc f2eef0"), (3, 3, 4), 4))
	gill = Tile(353)
	for x in range(16):
		for y in range(16):
			gill.put(x, y, hexes("4b6b1c 7da82e b4e24a ddf98c")[(1, 2, 3, 0)[x % 4]])
	cube("shroom_gill", gill)
	ice = hexes("3f7fae 62a5cf 8cc8e6 b3e2f5 d6f4fd ffffff")
	cube("rime_ice", [crystal_side(361 + i, [ice[1], ice[1], ice[2], ice[2], ice[3], ice[4]]).crack([ice[5]] * 6, (3 + i * 5, 0), 9) for i in range(2)])
	cube("rime_snow", ground(363, hexes("9fc0d6 bcd6e6 dcebf4 ecf5fa ffffff ffffff"), hexes("ffffff bcd6e6"), 6), True)
	glass = hexes("4a3a12 7a5f1e b08c2e e0bc4a fff08c ffffe6")
	cube("storm_glass", vein(crystal_side(371, [glass[0], glass[0], glass[1], glass[2], glass[2], glass[3]]), glass[1:], 372, 2))
	shell = hexes("1c0808 38100e 5e1a14 8c2a1a c0482a f08a4a")
	molt = Tile(381, shell[2])
	for y in range(16):
		for x in range(16):
			band = y % 8
			molt.put(x, y, shell[(4, 3, 3, 2, 2, 2, 1, 0)[band] + (molt.rng.random() < .1)])
	cube("molt_shell", molt)
	cube("ash_floor", ground(382, hexes("141012 221c1e 342c2e 4a4042 64585a 8a7c7c"), hexes("c2431b f0812b"), 3), True)
	hollow = hexes("07060c 100e18 1a1726 262236 383250 54497a")
	cube("hollow_stone", [streaks(391 + i, hollow, (2, 2, 3), 6) for i in range(2)])
	pale = hexes("77707a a59fa4 c6c0c0 d8d3cf e4e0da f3f0ea")
	mask = streaks(393, pale, (3, 3, 4), 8).crack(pale, (5, 2), 7)
	cube("pale_mask", mask)


def weave(seed, pal):
	"""Tenunan sutra: benang menyilang tidak rata."""
	t = Tile(seed, pal[3])
	for i in range(11):
		x, y, dx = t.rng.randrange(16), t.rng.randrange(16), t.rng.choice((-1, 1))
		tone = t.rng.choice((2, 4, 4, 5))
		for j in range(t.rng.randrange(9, 17)):
			t.put((x + dx * j) % 16, (y + j * (1 + i % 2) // 2) % 16, pal[tone])
	return t


FACING = {f"facing={d}": {"y": y} for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}
turned = lambda name: {k: {"model": tex(name), **({"y": v["y"]} if v["y"] else {})} for k, v in FACING.items()}
NAMES = []

if __name__ == "__main__":
	# Aula: makam tua berlumut
	cube("crypt_bricks", Tile(3).bricks(CRYPT))
	cube("cracked_crypt_bricks", Tile(3).bricks(CRYPT).crack(CRYPT, (3, 0), 9).crack(CRYPT, (12, 7), 8))
	cube("mossy_crypt_bricks", Tile(3).bricks(CRYPT).moss([(3, 7, 3), (12, 15, 3), (9, 3, 2), (15, 6, 2)]))
	cube("crypt_tiles", Tile(9).bricks(CRYPT, ((0, 0), (8, 0)), 8, 8), True)
	save("crypt_pillar", pillar_side(5, CRYPT, GOLD))
	save("crypt_pillar_top", framed(6, CRYPT))
	block("crypt_pillar", {"parent": "minecraft:block/cube_column", "textures": {"side": tex("crypt_pillar"), "end": tex("crypt_pillar_top")}})
	key = lambda pal: {"#": pal[0], "h": pal[5], "m": pal[4], "M": pal[4], "d": pal[3], "o": pal[0], "G": SOUL[3]}
	save("chiseled_crypt", framed(11, CRYPT).art(3, 3, SKULL, key(CRYPT)))
	block("chiseled_crypt", {"parent": "minecraft:block/cube_column", "textures": {"side": tex("chiseled_crypt"), "end": tex("crypt_pillar_top")}})
	cube("crypt_rune", rune(13, CRYPT, 0))

	# Arena penjaga: batu ungu gelap dengan rune
	cube("warden_bricks", Tile(21).bricks(WARDEN))
	cube("cracked_warden_bricks", Tile(21).bricks(WARDEN).crack(WARDEN, (5, 1), 10).crack(WARDEN, (11, 8), 7))
	cube("warden_tiles", framed(23, WARDEN), True)
	save("warden_pillar", pillar_side(25, WARDEN, GOLD))
	save("warden_pillar_top", framed(26, WARDEN))
	block("warden_pillar", {"parent": "minecraft:block/cube_column", "textures": {"side": tex("warden_pillar"), "end": tex("warden_pillar_top")}})
	save("chiseled_warden", framed(27, WARDEN, GOLD).art(3, 3, SKULL, key(WARDEN)))
	block("chiseled_warden", {"parent": "minecraft:block/cube_column", "textures": {"side": tex("chiseled_warden"), "end": tex("warden_pillar_top")}})
	cube("warden_rune", rune(29, WARDEN, 1))

	# Ruang harta: batu hangat berlis emas
	royal = Tile(31).bricks(ROYAL)
	for x in range(16):
		royal.put(x, 7, GOLD[2 + (x % 5 == 0) * 2])
	cube("royal_bricks", royal)
	cube("royal_tiles", framed(33, ROYAL, GOLD), True)

	# Tungku api jiwa: mangkuk besi berkaki dengan api bergerak
	save("brazier", Tile(41, IRON[0]).slab(0, 0, 16, 16, IRON, 3))
	strip = Image.new("RGBA", (16, 128))
	for f in range(8):
		strip.paste(flame(f).image(), (0, f * 16))
	save("soul_fire", strip, {"animation": {"frametime": 3, "interpolate": False}})
	coal = Tile(43, IRON[0]).slab(0, 0, 16, 16, IRON, 2, False)
	for _ in range(34):
		coal.put(coal.rng.randrange(16), coal.rng.randrange(16), coal.rng.choice(SOUL[1:4]))
	save("soul_coal", coal)
	legs = [part([x, 0, z], [x + 2, 7, z + 2], "iron") for x, z in ((3, 3), (11, 3), (3, 11), (11, 11))]
	fire = [part([1, 11, 8], [15, 25, 8], "fire", "north south", (45, "y", [8, 8, 8], True), False, [0, 0, 16, 16]), part([8, 11, 1], [8, 25, 15], "fire", "east west", (45, "y", [8, 8, 8], True), False, [0, 0, 16, 16])]
	block("soul_brazier", {"parent": "minecraft:block/block", "textures": {"iron": tex("brazier"), "fire": tex("soul_fire"), "coal": tex("soul_coal"), "particle": tex("brazier")}, "elements": [
		*legs, part([5, 4, 5], [11, 5, 11], "iron"), part([3, 7, 3], [13, 9, 13], "iron"), part([2, 9, 2], [14, 11, 14], "coal", "up", None, False),
		part([1, 9, 1], [15, 12, 3], "iron"), part([1, 9, 13], [15, 12, 15], "iron"), part([1, 9, 3], [3, 12, 13], "iron"), part([13, 9, 3], [15, 12, 13], "iron"),
		*[part([x, 12, z], [x + 2, 14, z + 2], "iron") for x, z in ((0.5, 0.5), (13.5, 0.5), (0.5, 13.5), (13.5, 13.5))], *fire]})

	# Lentera gantung bersangkar emas
	save("lantern_gold", Tile(45, GOLD[0]).slab(0, 0, 16, 16, GOLD, 2))
	save("lantern_glow", Tile(47, SOUL[2]).slab(0, 0, 16, 16, [SOUL[1], SOUL[2], SOUL[3], SOUL[4], SOUL[4], SOUL[4]], 2, False))
	bars = [part([x, 2, z], [x + 1, 11, z + 1], "gold") for x, z in ((3.5, 3.5), (11.5, 3.5), (3.5, 11.5), (11.5, 11.5))]
	block("crypt_lantern", {"parent": "minecraft:block/block", "textures": {"gold": tex("lantern_gold"), "glow": tex("lantern_glow"), "chain": tex("brazier"), "particle": tex("lantern_gold")}, "elements": [
		part([5, 3, 5], [11, 10, 11], "glow", shade=False), *bars, part([3, 1, 3], [13, 2.5, 13], "gold"), part([6, 0, 6], [10, 1, 10], "gold"), part([3, 10.5, 3], [13, 12, 13], "gold"),
		part([5, 12, 5], [11, 13.5, 11], "gold"), part([7.25, 13.5, 7.25], [8.75, 16, 8.75], "chain")]})
	block("crypt_chain", {"parent": "minecraft:block/block", "textures": {"chain": tex("brazier"), "particle": tex("brazier")}, "elements": [
		p for y in range(0, 16, 4) for p in (part([6.5 if y % 8 else 7.4, y, 7.4 if y % 8 else 6.5], [9.5 if y % 8 else 8.6, y + 3.4, 8.6 if y % 8 else 9.5], "chain"),)]})

	# Gerbang jeruji: tiang runcing dan palang emas
	posts = [part([x, 0, 7], [x + 2, 16, 9], "iron") for x in (1, 5, 9, 13)]
	block("crypt_gate", {"parent": "minecraft:block/block", "textures": {"iron": tex("brazier"), "gold": tex("lantern_gold"), "particle": tex("brazier")}, "elements": [
		*posts, part([0, 3, 6.5], [16, 5, 9.5], "iron"), part([0, 11, 6.5], [16, 13, 9.5], "iron"), *[part([x - .25, 7, 6.6], [x + 2.25, 9, 9.4], "gold") for x in (1, 5, 9, 13)]]}, turned("crypt_gate"))

	# Batu nisan
	stone = Tile(51, CRYPT[0]).slab(0, 0, 16, 16, CRYPT, 3, False).moss([(2, 15, 3), (13, 14, 2)])
	face = Tile(51, CRYPT[0]).slab(0, 0, 16, 16, CRYPT, 3, False).moss([(2, 15, 3), (13, 14, 2)]).art(3, 2, SKULL, key(CRYPT))
	for y in (12, 14):
		for x in range(4, 12):
			face.put(x, y, CRYPT[1])
	save("gravestone", stone)
	save("gravestone_front", face)
	block("gravestone", {"parent": "minecraft:block/block", "textures": {"stone": tex("gravestone"), "front": tex("gravestone_front"), "particle": tex("gravestone")}, "elements": [
		part([1, 0, 4], [15, 2, 13], "stone"), {**part([2, 2, 7], [14, 13, 11], "stone", "south east west"), }, part([2, 2, 7], [14, 13, 7.01], "front", "north"), part([3.5, 13, 7], [12.5, 15, 11], "stone"), part([5.5, 15, 7], [10.5, 16, 11], "stone")]}, turned("gravestone"))
	# Peti harta: kayu gelap, sabuk emas, dan permata jiwa. Tutupnya terangkat saat dibuka
	wood = hexes("1c1113 32201c 4b3026 664434 835a43 a57a59")
	plank = Tile(61, wood[0])
	for y in (0, 5, 10, 15):
		plank.slab(0, y, 16, 5, wood, 3)
	save("chest_wood", plank)
	save("chest_inside", Tile(63, (12, 9, 12, 255)))
	save("chest_gold", Tile(65, GOLD[0]).slab(0, 0, 16, 16, GOLD, 3))
	textures = {"wood": tex("chest_wood"), "gold": tex("chest_gold"), "gem": tex("lantern_glow"), "inside": tex("chest_inside"), "particle": tex("chest_wood")}
	base = [part([1, 0, 2], [15, 9, 14], "wood"), part([.6, 0, 1.6], [3, 2, 14.4], "gold"), part([13, 0, 1.6], [15.4, 2, 14.4], "gold"),
		*[part([x, 0, 1.7], [x + 2, 9.1, 14.3], "gold") for x in (3, 11)], part([1.5, 9, 2.5], [14.5, 9.05, 13.5], "inside", "up")]

	def lid(open_):
		out = [part([1, 9, 2], [15, 13, 14], "wood"), part([2, 13, 3], [14, 14.5, 13], "wood"), part([.7, 9, 1.7], [15.3, 10, 14.3], "gold"),
			*[part([x, 9.5, 1.6], [x + 2, 13.2, 14.4], "gold") for x in (3, 11)], *[part([x, 13, 2.8], [x + 2, 14.8, 13.2], "gold") for x in (3, 11)],
			part([6.5, 7.5, 1], [9.5, 11.5, 2], "gold"), part([7.25, 8.5, .6], [8.75, 10.5, 1.2], "gem", shade=False)]
		return [{**e, "rotation": {"angle": -45, "axis": "x", "origin": [8, 9, 14]}} for e in out] if open_ else out

	write(ASSETS / "models/block/treasure_chest_open.json", {"parent": "minecraft:block/block", "textures": textures, "elements": base + lid(True)})
	turns = {"north": 0, "east": 90, "south": 180, "west": 270, "up": 0, "down": 0}
	block("treasure_chest", {"parent": "minecraft:block/block", "textures": textures, "elements": base + lid(False)},
		{f"facing={d},open={o}": {"model": tex("treasure_chest" + ("_open" if o == "true" else "")), "y": y} for d, y in turns.items() for o in ("false", "true")})
	# Pintu ruang bos: lempeng besi hitam berpaku, dan sepasang mata merah di tengahnya
	DOOR = hexes("0b0a10 15131c 211e2b 302b3c 453e54 675c79")
	plate = lambda: Tile(71, DOOR[0]).slab(0, 0, 16, 16, DOOR, 3).slab(2, 2, 12, 12, DOOR, 2)
	studs = plate()
	for x in (1, 14):
		for y in (1, 14):
			studs.put(x, y, GOLD[3])
	cube("boss_door", studs.crack(DOOR, (6, 3), 7))
	eye = hexes("5a0c14 a81c24 f0443a ff9a5a fff0c0")
	cube("boss_door_eye", plate().art(2, 4, ["....####....", "..##oooo##..", ".#oohhhhoo#.", "#oohhWWhhoo#", "#oohhWWhhoo#", ".#oohhhhoo#.", "..##oooo##..", "....####...."], {"#": eye[0], "o": eye[1], "h": eye[2], "W": eye[4]}))
	# Lantai 1-2: lorong biru
	cube("azure_rock", rocks(101, AZURE), True)
	cube("azure_cracked", rock(102, AZURE, 10).crack(AZURE, (4, 0), 10).crack(AZURE, (12, 6), 8), True)
	cube("azure_floor", ground(103, AZURE, AZURE[3:5], 5), True)
	cube("azure_glow", vein(rock(104, AZURE), SKY, 1))
	# Lantai 3-4: gua berlumut
	cube("verdant_rock", rocks(111, VERDANT), True)
	cube("verdant_mossy", rock(112, VERDANT).moss([(4, 4, 4), (12, 11, 4), (2, 13, 3)]), True)
	cube("verdant_floor", ground(113, VERDANT, MOSS[1:], 26), True)
	cube("verdant_glow", vein(rock(114, VERDANT), LIME, 5))
	# Lantai 6-7: labirin gua
	cube("ember_rock", rocks(121, EMBER), True)
	cube("ember_cracked", rock(122, EMBER, 10).crack(EMBER, (2, 1), 11).crack(EMBER, (10, 5), 9), True)
	cube("ember_floor", ground(123, EMBER, EMBER[1:3], 8), True)
	cube("ember_glow", vein(rock(124, EMBER), LAVA, 9))
	# Lantai 5: padang kristal
	cube("crystal_rock", rocks(131, CRYSTAL), True)
	cube("crystal_block", crystal_side(132, [SKY[0], SKY[0], SKY[1], SKY[2], SKY[3], SKY[4]]))
	cube("meadow", ground(133, MEADOW, MEADOW[3:], 34), True)
	cluster = Tile(134)
	for x, h, w in ((2, 7, 2), (5, 12, 3), (9, 15, 3), (12, 9, 2)):
		for i in range(w):
			for j in range(h - (1 if i != w // 2 else 0)):
				cluster.put(x + i, 15 - j, SKY[4 if i == 0 else 3 if i < w - 1 else 1] if (j + i) % 5 else SKY[2])
	save("crystal_cluster", cluster)
	block("crystal_cluster", cross("crystal_cluster"))
	fern = Tile(135)
	for x, h, lean in ((3, 7, -1), (6, 11, 0), (9, 12, 1), (12, 8, 1)):
		for j in range(h):
			bx = x + (lean if j > h // 2 else 0)
			fern.put(bx, 15 - j, MEADOW[4 if j > h - 4 else 3 if j % 2 else 2])
			if j % 3 == 2:
				fern.put(bx - 1, 15 - j, MEADOW[3])
				fern.put(bx + 1, 14 - j, MEADOW[3])
		for dx, dy, c in ((0, 0, 4), (1, 0, 3), (0, 1, 3), (1, 1, 2)):
			fern.put(bx + dx, 15 - h + dy, LIME[c])
	save("glow_fern", fern)
	block("glow_fern", cross("glow_fern"))
	vine = Tile(136)
	for x, h in ((2, 11), (5, 16), (8, 9), (11, 14), (14, 7)):
		for j in range(h):
			vine.put(x + (j // 4) % 2, j, MOSS[2 if j % 3 else 3])
			if j % 4 == 1:
				vine.put(x - 1, j, MOSS[1])
				vine.put(x + 2, j, MOSS[3])
		vine.put(x + ((h - 1) // 4) % 2, h - 1, LIME[3])
	save("hanging_moss", vine)
	block("hanging_moss", cross("hanging_moss"))
	# Lantai 8: gua terdalam, batu ungu gelap berurat api jiwa
	cube("umbra_rock", rocks(141, UMBRA), True)
	cube("umbra_cracked", rock(142, UMBRA, 10).crack(UMBRA, (3, 0), 11).crack(UMBRA, (11, 5), 9), True)
	cube("umbra_floor", ground(143, UMBRA, UMBRA[1:3], 8), True)
	cube("umbra_glow", vein(rock(144, UMBRA), SOUL, 7))
	# Pohon bercahaya di padang kristal
	bark = hexes("1b1f33 2a3150 3d4770 566394 7a89ba a9b8e2")
	save("luma_log", pillar_side(151, bark, bark))
	rings = Tile(152, bark[1])
	for x in range(16):
		for y in range(16):
			rings.put(x, y, bark[1 if max(abs(x - 7.5), abs(y - 7.5)) > 6.5 else 4 if int(max(abs(x - 7.5), abs(y - 7.5))) % 3 else 3])
	save("luma_log_top", rings)
	block("luma_log", {"parent": "minecraft:block/cube_column", "textures": {"side": tex("luma_log"), "end": tex("luma_log_top")}})
	leaves = rock(153, MEADOW, 12, (2, 3, 4))
	for k in list(leaves.px):
		if leaves.rng.random() < .2 and leaves.px[k] == MEADOW[0] or leaves.px[k] == MEADOW[0] and sum(k) % 2:
			leaves.px[k] = VOID
		elif leaves.rng.random() < .05:
			leaves.px[k] = SKY[3]
	cube("luma_leaves", leaves)
	for name, (pal, glow, seed) in ZONES.items():
		scaly = name == "abyss"
		cube(f"{name}_rock", scales(seed, pal) if scaly else rocks(seed, pal), not scaly)
		cube(f"{name}_cracked", rock(seed + 1, pal, 10).crack(pal, (3, 0), 11).crack(pal, (11, 5), 9), True)
		cube(f"{name}_floor", ground(seed + 2, pal, pal[3:5] if name == "frost" else pal[1:3], 8), True)
		cube(f"{name}_glow", vein(rock(seed + 3, pal), glow, seed))
	for name in ("azure", "verdant", "ember", "umbra", *ZONES):
		spike(f"{name}_spike", f"{name}_rock")
	dens()
	# Batu pulang: tugu pendek dengan kristal melayang di antara empat cakar emas
	block("waystone", {"parent": "minecraft:block/block", "textures": {"stone": tex("crypt_pillar_top"), "gold": tex("lantern_gold"), "glow": tex("crystal_block"), "particle": tex("crypt_pillar_top")}, "elements": [
		part([1, 0, 1], [15, 3, 15], "stone"), part([3, 3, 3], [13, 5, 13], "gold"), *[part([x, 5, z], [x + 2, 10, z + 2], "gold") for x, z in ((2, 2), (12, 2), (2, 12), (12, 12))],
		part([5, 7, 5], [11, 16, 11], "glow", rot=(45, "y", [8, 8, 8], False), shade=False)]})
	write(DATA / "minecraft/tags/block/mineable/pickaxe.json", {"values": [f"mineadd:{n}" for n in (*NAMES, *ORES, "smelter", *STATIONS, *VILLAGE)]})
	sheet = Image.new("RGB", (12 * 136, 13 * 136), (60, 60, 66))
	for i, p in enumerate(sorted((ASSETS / "textures/block").glob("*.png"))):
		im = Image.open(p).convert("RGBA").crop((0, 0, 16, 16))
		big = Image.new("RGBA", (32, 32))
		for k in range(4):
			big.paste(im, (k % 2 * 16, k // 2 * 16))
		big = big.resize((128, 128), 0)
		sheet.paste(big, (i % 12 * 136 + 4, i // 12 * 136 + 4), big)
	sheet.save("/tmp/blok.png")
	print(len(NAMES), "blok:", " ".join(NAMES))
