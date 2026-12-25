"""Meja Racik Besar (5x5), Meja Racik Agung (7x7), Tungku Paduan Arkana: blok, layar, logam paduan, rune, senjata, dan resepnya.
Jalankan: python3 java/models/matriks.py [lembar.png]

Referensi: gambar rancangan dari Zero (2026-12-25). Yang diambil darinya: batu gelap bertatah kristal ungu untuk 5x5, bingkai perunggu dan
kristal toska untuk 7x7, tungku berpipa dengan inti ungu, serta layar batu abu-abu dengan kotak isi gelap dan judul baris ungu.
Pola resep ditulis seperti terlihat di layar. Cara kerja stasiunnya di com.mineadd.lab."""
import math, sys

from PIL import Image

from blok import ASSETS, DATA, FORGED, GOLD, IRON, LAVA, SOUL, STATIONS, Tile, hexes, part as box_part, save, tex, turned, write
from item import BASALT, DIGITS, LEATHER, LETTERS, LIGHT, STEEL, WOOD, Art, gem, held, icon, solid, wrap
from logam import INGOT, PAL, SLAG, STYLE, sword
from racik import FROST, HOLY, SHADOW, STORM, Icon
from ui import ARCANE, EMBER, box, new, save as gui

STONE = hexes("17161c 26252e 383742 4c4b57 666573 878695")
BRONZE = hexes("2e1c12 56371f 80552c a9763d cf9d57 efcf8c")

ALLOYS = {
	"rune_steel": hexes("1a1e34 36406a 5a6a9c 8794c4 bcc8ea f4f6ff"),
	"sun_bronze": hexes("4a200a 8a4712 c4761e eca63a ffd878 fff7d0"),
	"storm_silver": hexes("16303e 2f6478 5a9aa8 94ccce ccf2ea ffffff"),
	"cinder_steel": hexes("1c0e0e 43201c 74342a b04a2c ee7a34 ffd884"),
	"void_steel": hexes("0a0614 1e1236 382062 5a3496 9460e0 e4c8ff"),
	"prism_alloy": hexes("3a2a5e 6a58b0 5aa8d8 8ce0c8 ffd0ec ffffff"),
	"star_metal": hexes("14183c 34408c 6c7cd8 b4c0ff fff0b0 ffffff"),
}

# ---- Blok ----


def part(a, b, t, faces="north south east west up down", shade=True):
	"""part dari blok.py, tapi bagian yang menonjol keluar balok 16x16x16 menggeser gambarnya, bukan memotongnya sampai habis."""
	e = box_part(a, b, t, faces, shade=shade)
	spans = {"north": ((16 - b[0], 16 - a[0]), (16 - b[1], 16 - a[1])), "south": ((a[0], b[0]), (16 - b[1], 16 - a[1])), "west": ((a[2], b[2]), (16 - b[1], 16 - a[1])),
		"east": ((16 - b[2], 16 - a[2]), (16 - b[1], 16 - a[1])), "up": ((a[0], b[0]), (a[2], b[2])), "down": ((a[0], b[0]), (16 - b[2], 16 - a[2]))}
	for f, face in e["faces"].items():
		(u0, u1), (v0, v1) = ((lo + d, hi + d) for lo, hi in spans[f] for d in [max(0, -lo) or min(0, 16 - hi)])
		face["uv"] = [round(max(0, min(16, v)), 3) for v in (u0, v0, u1, v1)]
	return e



def crystal(seed, pal):
	t = Tile(seed)
	for x in range(16):
		for y in range(16):
			t.put(x, y, pal[5 if (x * 3 + y) % 11 == 0 else 4 if (x + y // 2) % 5 < 2 else 3 if x % 4 else 2])
	return t


def engraved(seed, cells, pal, rim):
	"""Permukaan meja: bingkai, lalu kotak-kotak grid sebanyak yang bisa dipakai, garisnya menyala."""
	t = Tile(seed, STONE[1]).slab(0, 0, 16, 16, rim, 3)
	wide = cells * 2 + 1
	a = (16 - wide) // 2
	for i in range(wide):
		for j in range(wide):
			line = i % 2 == 0 or j % 2 == 0
			mid = abs(i - wide // 2) + abs(j - wide // 2)
			t.put(a + i, a + j, pal[2 if mid > wide * .7 else 3] if line and (i % 2 == 0 and j % 2 == 0 or mid < 5) else STONE[2] if line else STONE[4 if mid < 3 else 1])
	return t


def tiles():
	save("lab_stone", Tile(301, STONE[0]).slab(0, 0, 16, 16, STONE, 3))
	save("lab_brick", Tile(302).bricks(STONE, ((0, 0), (4, 4), (8, 0), (12, 4)), 4, 8))
	save("lab_bronze", Tile(303, BRONZE[0]).slab(0, 0, 16, 16, BRONZE, 3))
	save("lab_violet", crystal(304, ARCANE))
	save("lab_teal", crystal(305, [SOUL[0], *SOUL]))
	save("mega_matrix_top", engraved(306, 5, ARCANE, STONE))
	save("master_matrix_top", engraved(307, 7, [SOUL[0], *SOUL], BRONZE))
	dark = Tile(308, STONE[1])
	for x in range(16):
		for y in range(16):
			dark.put(x, y, STONE[1 if (x + y) % 5 else 0])
	save("lab_dark", dark)
	for name, pal in (("alloy_core", [STONE[0], STONE[1], STONE[1], STONE[2], STONE[2], STONE[3]]), ("alloy_core_lit", ARCANE), ("alloy_fire", LAVA + LAVA[4:])):
		strip = Image.new("RGBA", (16, 128))
		for f in range(8):
			t = Tile(309)
			for x in range(16):
				for y in range(16):
					d = max(abs(x - 7.5), abs(y - 7.5))
					w = (int(d * 2) - f * 2) % 16 if name != "alloy_fire" else (y * 2 + (x * 5) % 7 + f * 2) % 16
					t.put(x, y, pal[5 if w < 2 else 4 if w < 6 else 3 if w < 11 else 2])
			strip.paste(t.image(), (0, f * 16))
		if name == "alloy_core":
			strip = strip.crop((0, 0, 16, 16))
		save(name, strip, {"animation": {"frametime": 3}} if strip.height > 16 else None)


FOUR = lambda a, b: [(x, z) for x in (a, b) for z in (a, b)]


def spire(x, z, y, high, wide, t):
	"""Kristal tegak bertingkat: batang, lalu ujung yang lebih ramping."""
	w = wide / 2
	return [part([x - w, y, z - w], [x + w, y + high * .65, z + w], t, shade=False), part([x - w / 2, y + high * .65, z - w / 2], [x + w / 2, y + high, z + w / 2], t, "north south east west up", shade=False)]


def sides(make):
	"""make(sisi) mengembalikan kotak yang menghadap utara (z kecil); disalin ke empat sisi."""
	out = []
	for e in make:
		(x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
		t = next(iter(e["faces"].values()))["texture"][1:]
		shade = e.get("shade", True)
		for a, b in (([x0, y0, z0], [x1, y1, z1]), ([16 - x1, y0, 16 - z1], [16 - x0, y1, 16 - z0]), ([z0, y0, 16 - x1], [z1, y1, 16 - x0]), ([16 - z1, y0, x0], [16 - z0, y1, x1])):
			out.append(part(a, b, t, shade=shade))
	return out


def mega():
	body = [part([0, 0, 0], [16, 3, 16], "s"), part([1.5, 3, 1.5], [14.5, 11, 14.5], "b"), part([0, 11, 0], [16, 14, 16], "s", "north south east west down"), part([0, 11, 0], [16, 14, 16], "t", "up")]
	body += [part([x, 3, z], [x + 3, 11, z + 3], "s") for x, z in FOUR(0, 13)]
	body += sides([part([6, 4, 1], [10, 10, 1.5], "d"), part([7, 4.5, .4], [9, 9.5, 1.2], "c", shade=False), part([4, 5, 1], [5, 9, 1.5], "c", shade=False), part([11, 5, 1], [12, 9, 1.5], "c", shade=False),
		part([1, 5, -.3], [2, 9, 0], "c", shade=False), part([7, 11.7, -.4], [9, 13.3, 0], "c", shade=False)])
	for x, z in FOUR(1.75, 14.25):
		body += [part([x - 1.25, 14, z - 1.25], [x + 1.25, 14.6, z + 1.25], "s"), *spire(x, z, 14.6, 3, 1.4, "c")]
	return body, {"s": "lab_stone", "b": "lab_brick", "t": "mega_matrix_top", "c": "lab_violet", "d": "lab_dark"}, (13.9, 5, 2.6)


def master():
	body = [part([0, 0, 0], [16, 3, 16], "s"), part([.5, 3, .5], [15.5, 4, 15.5], "g"), part([1.5, 4, 1.5], [14.5, 10, 14.5], "b"), part([.5, 10, .5], [15.5, 11, 15.5], "g"),
		part([0, 11, 0], [16, 14, 16], "s", "north south east west down"), part([0, 11, 0], [16, 14, 16], "t", "up")]
	body += [part([x, 3, z], [x + 3, 14.5, z + 3], "g") for x, z in FOUR(-.25, 13.25)]
	body += sides([part([5, 4, 1], [11, 10, 1.5], "d"), part([5.5, 4.5, .6], [6.5, 9.5, 1.2], "c", shade=False), part([9.5, 4.5, .6], [10.5, 9.5, 1.2], "c", shade=False), part([7, 4.5, .3], [9, 9.5, 1.2], "g"),
		part([.75, 5, -.6], [1.75, 11, -.25], "c", shade=False), part([4, 12, -.4], [12, 13, 0], "g"), part([7.25, 11.5, -.7], [8.75, 13.5, -.3], "c", shade=False)])
	for x, z in FOUR(1.25, 14.75):
		body += [part([x - 1.75, 14.5, z - 1.75], [x + 1.75, 15.3, z + 1.75], "s"), *spire(x, z, 15.3, 4, 1.8, "c")]
	# Undakan perunggu mengelilingi grid
	body += sides([part([3, 14, .4], [13, 14.8, 1.2], "g")])
	return body, {"s": "lab_stone", "b": "lab_brick", "t": "master_matrix_top", "c": "lab_teal", "g": "lab_bronze", "d": "lab_dark"}, (14, 7, 3.2)


def smelter(lit):
	body = [part([0, 0, 0], [16, 3, 16], "s"), part([2, 3, 3], [14, 12, 15], "b"), part([1, 12, 2], [15, 14, 16], "s"), part([4, 14, 5], [12, 18, 13], "b"), part([3, 18, 4], [13, 19.5, 14], "s"),
		# Perapian di kaki, inti arkana di atasnya, dibingkai perunggu
		part([4, 1, -.4], [12, 3, .1], "f", "north", shade=not lit), part([3, .5, -.6], [4, 3.5, 0], "g"), part([12, .5, -.6], [13, 3.5, 0], "g"), part([3, 3, -.6], [13, 3.8, 3], "g"),
		part([4.5, 4.5, 2.9], [11.5, 11.5, 3], "o", "north", shade=not lit), part([3.5, 3.8, 1.6], [4.5, 12, 3], "g"), part([11.5, 3.8, 1.6], [12.5, 12, 3], "g"), part([3.5, 11.2, 1.6], [12.5, 12.4, 3], "g"),
		*[part([x, 4.5, 2.3], [x + .7, 11.2, 2.8], "i") for x in (6.4, 8.9)], part([4.5, 7.4, 2.2], [11.5, 8.1, 2.8], "i"),
		# Cerobong dengan kristal di mulutnya
		part([5, 19.5, 6], [11, 20.5, 12], "g"), *spire(8, 9, 20.5, 3.5, 2.4, "c")]
	# Tiang sudut dan paku perunggu
	body += [part([x, 3, z], [x + 2.5, 13, z + 2.5], "s") for x in (0, 13.5) for z in (1.5, 13.5)]
	body += [part([x, 5, 1.1], [x + 1.5, 9, 1.5], "c", shade=False) for x in (.5, 14)]
	# Pipa: dari kedua sisi badan naik ke cerobong
	for flip in (False, True):
		pipe = [part([14, 5, 8], [17.5, 8, 11], "g"), part([15, 8, 8.25], [17.25, 16.5, 10.75], "g"), part([12, 15, 8.25], [17.25, 17.25, 10.75], "g"), part([14.6, 10.5, 7.8], [17.65, 12, 11.2], "i")]
		for e in pipe:
			if flip:
				(x0, *a), (x1, *b) = e["from"], e["to"]
				e = part([16 - x1, *a], [16 - x0, *b], next(iter(e["faces"].values()))["texture"][1:])
			body.append(e)
	return body, {"s": "lab_stone", "b": "lab_brick", "g": "lab_bronze", "i": "smelter_rim", "c": "lab_violet", "o": "alloy_core_lit" if lit else "alloy_core", "f": "alloy_fire" if lit else "lab_dark"}


DISPLAY = {"gui": {"rotation": [30, 225, 0], "translation": [0, -1.2, 0], "scale": [.54] * 3}, "ground": {"translation": [0, 3, 0], "scale": [.25] * 3}, "fixed": {"scale": [.5] * 3},
	"thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.375] * 3}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [.4] * 3}, "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [.4] * 3}}


def model(name, elements, textures, item=False):
	data = {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"particle": tex("lab_brick"), **{k: tex(v) for k, v in textures.items()}}, "elements": elements}
	write(ASSETS / f"models/{'item' if item else 'block'}/{name}.json", {**data, "display": DISPLAY} if item else data)


def blocks():
	tiles()
	for name, (body, textures, (low, high, wide)) in (("mega_matrix", mega()), ("master_matrix", master())):
		model(name, body, textures)
		# Kristal tengah digambar terpisah (client/render/MatrixRenderer) karena berputar; di tas ia ikut modelnya
		gems = [*spire(8, 8, low + 3, high, wide, "c"), part([8 - wide / 4, low + 1.5, 8 - wide / 4], [8 + wide / 4, low + 3, 8 + wide / 4], "c", "north south east west down", shade=False)]
		model(f"{name}_crystal", gems, {"c": textures["c"]})
		model(name, body + gems, textures, True)
		write(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": tex(name)}}})
	for lit in (False, True):
		model("alloy_smelter" + "_lit" * lit, *smelter(lit))
	model("alloy_smelter", *smelter(True), True)
	faces = turned("alloy_smelter")
	write(ASSETS / "blockstates/alloy_smelter.json", {"variants": {f"{k},lit={str(l).lower()}": {**v, "model": v["model"] + "_lit" * l} for k, v in faces.items() for l in (False, True)}})
	for name in STATIONS:
		write(DATA / f"mineadd/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"mineadd:{name}",
			"functions": [{"function": "minecraft:copy_components", "source": "block_entity", "include": ["minecraft:custom_name"]}]}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


# ---- Item ----
SLAG_LUMP = ["..............", "..............", ".....dddc.....", "...ddcdccbb...", "..dcc2ccbbbb..", ".dcc232ccbbba.", ".cccc2ccbb1ba.", "dcccbbbcb121ba", "ccbb1bbbbb1bba", "cbb121bbbbbbaa", ".bbb1bbbbbbaa.", "..abbbabbaaa..", "....aaaaaa...."]
TABLET = ["....555555....", "...54444443...", "..5444444433..", ".544444444332.", ".544444444332.", ".544444444332.", ".544444444332.", ".544444444332.", ".544444444332.", ".444444444322.", ".444444443322.", "..3333333322..", "...33322222...", "....222222...."]
GLYPH = {
	"storm": (STORM, "fire", ["...##.", "..##..", ".####.", "...##.", "..##..", ".##..."]), "flame": (EMBER, "fire", ["..#...", "..##..", ".###..", ".####.", "#####.", ".###.."]),
	"frost": (FROST, "frost", ["#.#.#.", ".###..", "#####.", ".###..", "#.#.#.", "......"]), "void": (SHADOW, "shadow", [".####.", "##..#.", "#.....", "##..#.", ".####.", "......"]),
	"sun": (HOLY, "holy", ["..#...", "#.#.#.", ".###..", "#.#.#.", "..#...", "......"])}
NOTE = ["..555555555...", ".54444444443..", ".5444444444355", "..54444444435.", "..5411141143..", "..5444444443..", "..5411411143..", "..5444444443..", "..5411114443..", "..5444444443..", "..54411w1443..", "..5444www443..", ".554444w4443..", "5444444444432.", ".33333333332.."]
VALVE = ["......55......", "......54......", "...55555555...", "..5443443443..", "......54......", "......43......", "....554432....", "...54444322...", "5554z4444z3322", "544444www43332", "44334wwww33222", "...34444322...", "....333322....", ".............."]
PAPER = hexes("4a3420 8a6a44 c0a070 dcc494 f0e2b8 fffbe4")


def icons():
	for name, pal in ALLOYS.items():
		icon(f"{name}_ingot", Art(16).text(1, 1, INGOT, {**DIGITS(pal), **LIGHT(pal)}))
	icon("alloy_slag", Art(16).text(1, 1, SLAG_LUMP, {**DIGITS(LAVA + LAVA[4:]), **LETTERS(SLAG)}))
	icon("lab_note", Art(16).text(1, 0, NOTE, {**DIGITS(PAPER), **LIGHT(ARCANE)}))
	icon("pressure_valve", Art(16).text(1, 1, VALVE, {**DIGITS(BRONZE), **LIGHT([SOUL[0], *SOUL])}))
	for name, (pal, _, rows) in GLYPH.items():
		art = Art(16).text(1, 1, TABLET, DIGITS(STONE))
		for j, row in enumerate(rows):
			for i, ch in enumerate(row):
				if ch == "#":
					art.put(5 + i, 5 + j, pal, (5 if i + j < 4 else 4) - (name == "flame"), 1, True)
		icon(f"rune_{name}", art)


def lance(pal, trim, wood, broad):
	"""Tombak: batang panjang, mata lebar berlapis dua, inti menyala."""
	a = Art()
	a.along(1, 42, 1, 1, wood, lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (s % 9 == 0), 1.6)
	a.along(1, 4, 2, 2, trim, depth=2.4)
	edge = lambda t: broad * math.sin(math.pi * min(1, .3 + t * .7)) + (broad > 5 and .3 < t < .5) * 2
	a.along(38, 61, edge, edge, pal, lambda d, s: 5 if d <= -3 else 4 if d < 0 else 3 if d <= 2 else 2, 1.3)
	a.along(42, 56, 0, 1, pal, lambda d, s: 5, 1.8, True)
	a.along(34, 38, 5, 5, trim, lambda d, s: 5 if d < -2 else 4 if d < 1 else 2, 2.8)
	a.along(38, 42, 7, -4, trim, lambda d, s: 5, 1.8)
	a.along(38, 42, -4, 7, trim, lambda d, s: 2, 1.8)
	gem(a, 18, 13, pal, 1, 4)
	return a.outline(), held(20, 1.9, .9)


def greatsword(pal, trim, cracks):
	"""Pedang besar: bilah lebar, tepi bergerigi, urat menyala di tengah."""
	a = Art()
	a.along(5, 16, 1, 1, LEATHER, wrap(4), 2.2)
	a.along(1, 5, 3, 3, trim, depth=3)
	edge = lambda t: (6.2 - (int(t * 30) % 8 < 2) * 1.3 if cracks else 4.6 + 2 * math.sin(t * math.pi)) if t < .78 else 6 * (1 - (t - .78) / .22)
	a.along(20, 60, edge, edge, pal, lambda d, s: 5 if d <= -5 else 4 if d <= -3 else 1 if d >= 5 else 2 if abs(d) <= 1 else 3, 1.8)
	for s in range(23, 54):
		k = round(2.2 * math.sin(s * .6)) if cracks else 0
		for d in (k, k + 1):
			if (s + d) % 2 == 0:
				x = (s + d) // 2
				a.put(x, a.n - 1 - (s - x), pal, 5 if cracks or s % 7 < 5 else 4, 2.1, True)
	a.along(16, 21, 10, 10, trim, lambda d, s: 5 if d < -7 else 4 if d < -2 else 3 if d < 4 else 2, 3)
	a.along(21, 25, 11, -8, trim, lambda d, s: 5, 2.2)
	a.along(21, 25, -8, 11, trim, lambda d, s: 2, 2.2)
	gem(a, 9, 21, pal, 2, 4)
	return a.outline(1), held(11, 1.75, .92)


def hammer():
	a = Art()
	a.along(1, 44, 1, 1, WOOD, lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (s % 7 == 0), 1.8)
	a.along(1, 5, 2, 2, BRONZE, depth=2.6)
	pal = ALLOYS["rune_steel"]
	a.along(38, 52, 11, 11, pal, lambda d, s: 5 if d <= -9 else 1 if d >= 9 else 4 if s > 49 else 3 if d < 3 else 2, 4.4)
	for lo, hi in ((9, -6), (-6, 9)):
		a.along(37, 53, lo, hi, BRONZE, lambda d, s: 5 if d < 0 else 3, 5)
	gem(a, 22, 9, ARCANE, 2, 5.4)
	return a.outline(), held(16, 1.6, .8)


def weapons():
	PAL.update(ALLOYS)
	STYLE.update({"rune_steel": (LEATHER, BRONZE, lambda t: 3.6 - 3.4 * t ** 5), "storm_silver": (STEEL, GOLD, lambda t: 2.6 + 2.4 * abs(math.sin(t * 7)) * (1 - t)),
		"prism_alloy": (hexes("1a1230 342454 54407c 7c66a4 a896cc dcd0f0"), GOLD, lambda t: 5.6 - 5 * t ** 2 - (int(t * 20) % 5 < 1) * 1.6)})
	return {"runeblade": sword("rune_steel"), "storm_saber": sword("storm_silver"), "prism_blade": sword("prism_alloy"),
		"sun_spear": lance(ALLOYS["sun_bronze"], GOLD, WOOD, 4.4), "void_glaive": lance(ALLOYS["void_steel"], STEEL, BASALT, 6),
		"magma_cleaver": greatsword(ALLOYS["cinder_steel"], BASALT, True), "starfall": greatsword(ALLOYS["star_metal"], GOLD, False), "arcane_hammer": hammer()}


# ---- Layar ----
LIGHTST = hexes("3a393d 6e6d70 8f8e90 a9a8a8 bdbcba d6d5d2")


def screens():
	"""Batu abu-abu terang, kotak isi gelap, dan tombol batu seperti di gambar Zero."""
	im = new(24, 24, LIGHTST[0])
	box(im, 1, 1, 22, 22, LIGHTST[4])
	box(im, 1, 1, 22, 1, LIGHTST[5])
	box(im, 1, 1, 1, 22, LIGHTST[5])
	box(im, 1, 22, 22, 1, LIGHTST[1])
	box(im, 22, 1, 1, 22, LIGHTST[1])
	box(im, 3, 3, 18, 18, LIGHTST[3])
	for x, y in ((0, 0), (23, 0), (0, 23), (23, 23)):
		im.putpixel((x, y), (0, 0, 0, 0))
	for x, y in ((3, 3), (20, 3), (3, 20), (20, 20)):
		im.putpixel((x, y), LIGHTST[1])
	gui("lab/panel", im, 6)
	im = new(12, 12, LIGHTST[0])
	box(im, 0, 11, 12, 1, LIGHTST[5])
	box(im, 11, 0, 1, 12, LIGHTST[5])
	box(im, 1, 1, 10, 10, STONE[1])
	box(im, 1, 1, 10, 1, STONE[0])
	gui("lab/inset", im, 3)
	for name, edge, fill in (("slot", STONE[0], STONE[2]), ("slot_out", GOLD[3], STONE[2]), ("slot_core", ARCANE[3], STONE[2])):
		im = new(18, 18, edge)
		box(im, 1, 1, 16, 16, fill)
		box(im, 1, 1, 16, 1, STONE[1])
		box(im, 1, 1, 1, 16, STONE[1])
		box(im, 17, 1, 1, 17, LIGHTST[4] if name == "slot" else edge)
		box(im, 1, 17, 17, 1, LIGHTST[4] if name == "slot" else edge)
		gui(f"lab/{name}", im)
	for name, tones in (("button", (5, 4, 2)), ("button_on", (5, 5, 3)), ("button_off", (3, 3, 2))):
		im = new(20, 20, LIGHTST[0])
		pal = STONE if name != "button_on" else ARCANE
		box(im, 1, 1, 18, 18, pal[tones[2]] if name != "button_on" else ARCANE[2])
		box(im, 1, 1, 18, 1, pal[tones[0]])
		box(im, 1, 1, 1, 18, pal[tones[1]])
		box(im, 1, 18, 18, 1, STONE[0])
		gui(f"lab/{name}", im, 4)
	I = Icon
	ghost = {
		"spell": I().poly([(9, 0), (3, 9), (7.5, 9), (5, 16), (13, 6), (8.5, 6), (12, 0)], 4),
		"rune": I().poly([(5, 1), (11, 1), (14, 5), (14, 12), (10, 15), (5, 15), (2, 12), (2, 5)], 3).line((8, 4), (8, 12), 1).line((8, 4), (11, 7), 1).line((11, 7), (8, 8), 1),
		"catalyst": I().poly([(8, 0), (12.5, 7), (8, 16), (3.5, 7)], 4).line((8, 2), (8, 13), 2),
		"tool": I().line((3, 13), (9, 7), 2, 2).poly([(6, 3), (10, 0), (15, 5), (12, 9)], 4),
		"modifier": I().poly([(8, 1), (15, 8), (8, 15), (1, 8)], 3).poly([(8, 5), (11, 8), (8, 11), (5, 8)], 5),
		"energy": I().disc(7.5, 7.5, 6, 3).disc(7.5, 7.5, 2.6, 5),
		"fuel": I().poly([(8, 1), (13, 9), (10, 15), (5, 15), (2, 9), (5, 6)], 3).poly([(8, 7), (10.6, 12), (8, 15), (5, 12)], 5),
		"cooling": I().poly([(3, 4), (13, 4), (12, 15), (4, 15)], 3).line((3, 5), (12, 5), 5).ring(7.5, 5, 5, 4, 1, 180, 360),
		"exhaust": I().poly([(3, 8), (13, 8), (14, 15), (2, 15)], 3).line((6, 4), (6, 7), 4, 3).line((5, 1), (10, 1), 2, 2),
		"valve": I().ring(7.5, 5, 4, 4, 1.4).line((7, 9), (7, 14), 3, 2).line((2, 13), (13, 13), 3, 2),
		"slag": I().poly([(4, 4), (11, 3), (15, 9), (12, 14), (3, 14), (1, 9)], 3).path((5, 6), (8, 9), (7, 13), tone=1),
	}
	grey = [STONE[1], STONE[3], STONE[3], STONE[4], STONE[4], STONE[5]]
	for name, i in ghost.items():
		gui(f"lab/{name}", i.image(grey))
	for name, i in {"recipes": I().poly([(2, 2), (14, 2), (14, 14), (2, 14)], 3).line((2, 6), (13, 6), 1).line((2, 10), (13, 10), 1).line((6, 2), (6, 13), 1).line((10, 2), (10, 13), 1),
			"log": I().poly([(3, 1), (13, 1), (13, 15), (3, 15)], 4).line((5, 4), (10, 4), 1).line((5, 7), (10, 7), 1).line((5, 10), (8, 10), 1),
			"guide": I().ring(7.5, 5, 4, 4, 1.6, 180, 450).line((7, 8), (7, 10), 4, 2).dot(7, 13, 5, 2)}.items():
		gui(f"lab/{name}", i.image(LIGHTST))


# ---- Resep ----
MC = lambda name: name if ":" in name else f"minecraft:{name}"
one = lambda name: {"tag": MC(name[1:])} if name.startswith("#") else {"item": MC(name)}
M = lambda name: f"mineadd:{name}"
RUNE_KEY = {"storm": "copper_ingot", "flame": "blaze_powder", "frost": M("azure_shard"), "void": M("umbra_essence"), "sun": "glowstone_dust"}
RUNE_ELEMENT = {"storm": "storm", "flame": "fire", "frost": "frost", "void": "shadow", "sun": "holy"}
TABLET_GRID = [" SSS ", "SLXLS", "SXEXS", "SLXLS", " SSS "]
R, U, T, K, V, P, X = (M(f"{a}_ingot") for a in ALLOYS)

# Nama: (sisi meja, unsur, kestabilan dasar, energi, sudah dikenal, pola, bahan)
GRID = {
	"arcane_hammer": (5, "stone", 100, 5, True, [" RAR ", " RRR ", "  S  ", "  S  "], {"R": R, "A": "amethyst_shard", "S": "stick"}),
	"runeblade": (5, "arcane", 100, 10, True, ["   RR", "  RLR", "BRLR ", " BR  ", "S B  "], {"R": R, "L": "lapis_lazuli", "B": U, "S": "stick"}),
	"sun_spear": (5, "holy", 100, 10, True, ["   UU", "  GUU", "  SG ", " S   ", "S    "], {"U": U, "G": "glowstone_dust", "S": "stick"}),
	"pressure_valve": (5, "stone", 100, 5, True, [" CIC ", "CRRRC", " CIC "], {"C": "copper_ingot", "I": "iron_ingot", "R": "redstone"}),
	**{f"rune_{n}": (5, RUNE_ELEMENT[n], 90, 15, n == "storm", TABLET_GRID, {"S": "smooth_stone", "L": "lapis_lazuli", "X": x, "E": R}) for n, x in RUNE_KEY.items()},
	"master_matrix": (5, "arcane", 100, 40, True, ["PUAUP", "UDRDU", "ARMRA", "UDRDU", "PUAUP"], {"P": M("azure_shard"), "U": U, "A": "amethyst_shard", "D": "polished_deepslate", "R": R, "M": M("mega_matrix")}),
	"storm_saber": (5, "storm", 60, 25, False, ["   TC", "  TCT", " TCT ", "GCT  ", "SG   "], {"T": T, "C": "copper_ingot", "G": "gold_ingot", "S": "stick"}),
	"magma_cleaver": (5, "fire", 55, 30, False, ["  KKK", " KMMR", " KMR ", " BR  ", "B    "], {"K": K, "M": "magma_block", "R": R, "B": "blaze_rod"}),
	"void_glaive": (7, "shadow", 45, 45, False, ["     VV", "    VOV", "   UVV ", "   EU  ", "  E    ", " E     ", "U      "], {"V": V, "O": "obsidian", "U": M("umbra_essence"), "E": "bone"}),
	"prism_blade": (7, "arcane", 45, 50, False, ["     PP", "    PQR", "   PQR ", "G PQR  ", " GQR   ", " HG    ", "S  G   "], {"P": P, "Q": "quartz", "R": R, "G": U, "H": M("crystal_heart"), "S": "stick"}),
	"starfall": (7, "arcane", 35, 80, False, ["    XXX", "   XDRR", "  XRDR ", " XRDR  ", "ARDR   ", " HAR   ", "B  A   "], {"X": X, "D": "diamond", "R": R, "A": M("arcane_ingot"), "H": M("crystal_heart"), "B": "blaze_rod"}),
}
# Nama: (bahan, hasil, suhu, detik, tekanan, polusi, unsur, sudah dikenal)
MELT = {
	"rune_steel": ({"iron_ingot": 3, "#coals": 2, "lapis_lazuli": 2}, 3, 1400, 10, 35, 20, "arcane", True),
	"sun_bronze": ({"copper_ingot": 3, "gold_ingot": 1, "glowstone_dust": 2}, 3, 1200, 10, 25, 15, "holy", True),
	"storm_silver": ({"iron_ingot": 2, "copper_ingot": 2, "redstone": 4, M("azure_shard"): 2}, 3, 1600, 14, 45, 20, "storm", False),
	"cinder_steel": ({R: 2, "magma_block": 2, "#coals": 3, M("ember_core"): 1}, 2, 1800, 18, 60, 45, "fire", False),
	"void_steel": ({R: 2, "obsidian": 2, "amethyst_shard": 2, M("umbra_essence"): 2}, 2, 2000, 20, 65, 25, "shadow", False),
	"prism_alloy": ({M("glacium_ingot"): 1, M("solarite_ingot"): 1, M("viridium_ingot"): 1, M("crystal_heart"): 1, "quartz": 4}, 3, 2000, 24, 70, 15, "arcane", False),
	"star_metal": ({M("abyssite_ingot"): 1, M("infernite_ingot"): 1, M("astralite_ingot"): 1, M("mythril_ingot"): 1, M("arcane_ingot"): 2, "diamond": 2}, 4, 2200, 40, 95, 30, "arcane", False),
}
ITEMS = [*(f"{a}_ingot" for a in ALLOYS), "alloy_slag", "lab_note", "arcane_hammer", "pressure_valve", *(f"rune_{n}" for n in GLYPH), *(w for names in FORGED.values() for w in names)]


def recipes():
	for name, (size, element, stable, energy, known, rows, key) in GRID.items():
		wide = max(map(len, rows))
		assert all(len(r) == wide <= size for r in rows) and len(rows) <= size and set("".join(rows)) - {" "} == set(key), name
		write(DATA / f"mineadd/recipe/matrix/{name}.json", {"type": "mineadd:matrix", "size": size, "element": element, "stability": stable, "energy": energy, "known": known,
			"pattern": rows, "key": {k: one(v) for k, v in key.items()}, "result": {"id": M(name)}})
	for name, (parts, count, heat, seconds, pressure, pollution, element, known) in MELT.items():
		write(DATA / f"mineadd/recipe/alloy/{name}.json", {"type": "mineadd:alloy", "element": element, "heat": heat, "time": seconds * 20, "pressure": pressure, "pollution": pollution, "known": known,
			"ingredients": [{"ingredient": one(k), "count": n} for k, n in parts.items()], "result": {"id": M(f"{name}_ingot"), "count": count}})
	shaped = lambda name, rows, key: write(DATA / f"mineadd/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": {k: one(v) for k, v in key.items()}, "pattern": rows, "result": {"id": M(name)}})
	shaped("mega_matrix", ["aLa", "ATA", "DDD"], {"a": "amethyst_shard", "L": "lapis_lazuli", "A": M("arcane_ingot"), "T": "crafting_table", "D": "polished_deepslate"})
	shaped("alloy_smelter", ["ICI", "ASA", "DDD"], {"I": "iron_ingot", "C": "copper_ingot", "A": M("arcane_ingot"), "S": M("smelter"), "D": "polished_deepslate"})
	write(DATA / "mineadd/recipe/slag_nugget.json", {"type": "minecraft:smelting", "category": "misc", "ingredient": one(M("alloy_slag")), "result": {"id": "minecraft:iron_nugget"}, "experience": 0, "cookingtime": 200})
	write(DATA / "mineadd/advancement/recipes/lab.json", {"parent": "minecraft:recipes/root", "criteria": {"bahan": {"trigger": "minecraft:inventory_changed",
		"conditions": {"items": [{"items": [M("arcane_ingot"), M("smelter"), "minecraft:amethyst_shard"]}]}}}, "rewards": {"recipes": [M("mega_matrix"), M("alloy_smelter")]}})


if __name__ == "__main__":
	blocks()
	icons()
	for n, made in weapons().items():
		solid(n, made)
	screens()
	recipes()
	if len(sys.argv) > 1: # lembar periksa
		sheet = Image.new("RGB", (8 * 200, -(-len(ITEMS) // 8) * 200), (139, 139, 139))
		for i, n in enumerate(ITEMS):
			im = Image.open(ASSETS / f"textures/item/{n}.png").convert("RGBA").resize((192, 192), 0)
			sheet.paste(im, (i % 8 * 200 + 4, i // 8 * 200 + 4), im)
		sheet.save(sys.argv[1])
