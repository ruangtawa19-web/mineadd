"""Semua blok dungeon Mineadd: tekstur piksel 16x16, model, blockstate, drop, dan tag. Jalankan: python3 java/models/blok.py

Tekniknya dari mempelajari bata dungeon di mod lain (tidak ada tekstur yang disalin): bata besar, tepi atas terang,
tepi bawah gelap, noda berkelompok dan bukan titik acak, satu warna aksen."""
import json, pathlib, random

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
VOID = (0, 0, 0, 0)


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
	save(name, tile)
	block(name, {"parent": "minecraft:block/cube_all", "textures": {"all": tex(name)}}, {"": [{"model": tex(name), "y": y} for y in (0, 90, 180, 270)]} if turn else None)


def part(a, b, t, faces="north south east west up down", rot=None, shade=True, uv=None):
	"""Satu kotak model; UV mengikuti letaknya, jadi kerapatan pikselnya sama dengan blok biasa."""
	auto = {"north": [16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]], "south": [a[0], 16 - b[1], b[0], 16 - a[1]], "west": [a[2], 16 - b[1], b[2], 16 - a[1]],
		"east": [16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]], "up": [a[0], a[2], b[0], b[2]], "down": [a[0], 16 - b[2], b[0], 16 - a[2]]}
	e = {"from": a, "to": b, "faces": {f: {"uv": uv or [max(0, min(16, v)) for v in auto[f]], "texture": "#" + t} for f in faces.split()}}
	if rot:
		e["rotation"] = dict(zip(("angle", "axis", "origin", "rescale"), rot))
	return e if shade else {**e, "shade": False}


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
	write(DATA / "minecraft/tags/block/mineable/pickaxe.json", {"values": [f"mineadd:{n}" for n in NAMES]})
	sheet = Image.new("RGB", (8 * 136, 4 * 136), (60, 60, 66))
	for i, p in enumerate(sorted((ASSETS / "textures/block").glob("*.png"))):
		im = Image.open(p).convert("RGBA").crop((0, 0, 16, 16))
		big = Image.new("RGBA", (32, 32))
		for k in range(4):
			big.paste(im, (k % 2 * 16, k // 2 * 16))
		big = big.resize((128, 128), 0)
		sheet.paste(big, (i % 8 * 136 + 4, i // 8 * 136 + 4), big)
	sheet.save("/tmp/blok.png")
	print(len(NAMES), "blok:", " ".join(NAMES))
