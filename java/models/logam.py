"""Bijih langka, ingot, beliung, pedang, dan Tungku Lebur, beserta resep, drop, dan letaknya di dunia. Jalankan: python3 java/models/logam.py [lembar.png]

Referensi (hanya ide, tidak ada gambar yang disalin): mod logam seperti Mythic Metals yang mengikat ore ke satu macam tempat, dan mod tungku
seperti TerraFirmaCraft yang menghasilkan besi kasar dulu sebelum ingot. Aturan gambarnya sama dengan ore bawaan: batu asli tetap terlihat,
gumpalan bijih menyebar tidak menyentuh tepi, sisi kiri atas terang dan kanan bawah gelap. Tiap logam punya bentuk gumpalan sendiri,
jadi tetap bisa dibedakan tanpa melihat warna."""
import math, random, sys

from PIL import Image

from blok import ASSETS, DATA, GOLD, IRON, LAVA, METALS, ORES, Tile, block, hexes, part, save, tex, turned, write
from item import DIGITS, LETTERS, LIGHT, SOUL, STEEL, WOOD, Art, gem, held, icon, solid

PAL = {
	"glacium": hexes("14324e 2c6a96 55a6d2 93d8f2 d0f5ff ffffff"),
	"solarite": hexes("4e3a06 9c7c0c dcc018 fff04a fffab0 ffffff"),
	"viridium": hexes("0c3320 1b6a3a 35a552 74d86a bdf59a f1ffdc"),
	"abyssite": hexes("04141e 0b3546 126a78 1fa8a6 63e6d2 dcfff4"),
	"infernite": hexes("3a0a10 7c1620 c22a24 f05a2c ffa04a ffe2a0"),
	"astralite": hexes("2c1450 5a2c98 9254d8 c88cf8 ecc8ff fff4ff"),
	"mythril": hexes("1a1c40 3a4286 6674bc 9caee2 d2dcfa ffffff"),
	"iron": hexes("2e2220 5c453e 8e7466 b89c8a dcc6b4 f6e8dc"),
	"gold": hexes("4a2a0c 8a5414 c48a24 ecb93c ffe078 fff6c4"),
	"copper": hexes("401c14 7c3a26 b45c3c dc8258 f4ac84 ffdcc4"),
}
SLAG = hexes("17141a 2c262c 463c42 625458 80706e a49490")

# ---- Bijih ----
# Gumpalan: angka = nada, titik = batu aslinya terlihat
CLUMPS = {
	"glacium": [["...5", "..54", ".543", "5432", "21.."], ["..5.", ".543", "5432", ".21."], [".54", "543", "32."]], # serpih es miring
	"solarite": [[".454.", "45543", "54432", ".321."], [".54.", "5432", ".21."], ["54", "32"]], # bongkah bulat
	"viridium": [["45..", "5443", ".332", "..21"], [".45", "543", "32."], ["5.4", ".3.", "2.1"]], # daun
	"abyssite": [["5...", "44..", ".34.", ".233", "...2"], ["..5", ".43", "32.", "2.."], ["45", ".3"]], # urat berliku
	"infernite": [["5.4.", ".543", "3.42", ".31."], ["54..", ".43.", "..32"], ["5.", "43", ".2"]], # retakan bara
	"astralite": [["..5..", ".444.", "54543", ".333.", "..2.."], [".5.", "543", ".2."], ["5"]], # bintang
	"mythril": [["5544", "5433", "4332", "3221"], ["554", "543", "432"], ["54", "32"]], # kubus kristal
}
SPOTS = {"glacium": ((2, 2, 0), (9, 1, 1), (10, 9, 0), (3, 10, 1), (7, 6, 2)), "solarite": ((2, 2, 0), (10, 3, 1), (8, 9, 0), (2, 10, 1), (7, 6, 2), (13, 12, 2)),
	"viridium": ((2, 1, 0), (10, 2, 1), (9, 9, 0), (2, 9, 1), (6, 6, 2), (12, 6, 2)), "abyssite": ((2, 2, 0), (10, 1, 1), (9, 8, 0), (3, 10, 1), (7, 6, 2), (13, 13, 2)),
	"infernite": ((2, 2, 0), (9, 1, 1), (10, 8, 0), (2, 10, 1), (7, 6, 2), (13, 4, 2)), "astralite": ((1, 2, 0), (10, 1, 1), (9, 8, 0), (3, 10, 1), (7, 6, 2), (14, 6, 2), (7, 14, 2)),
	"mythril": ((2, 2, 0), (10, 2, 1), (9, 9, 0), (2, 10, 1), (7, 7, 2))}
# Batu tiap bijih: tekstur samping dan atas dari Minecraft (atau blok kita untuk mitril)
HOST = {"deepslate_": ("minecraft:block/deepslate", "minecraft:block/deepslate_top"),
	"abyssite_ore": ("minecraft:block/deepslate", "minecraft:block/deepslate_top"), "infernite_ore": ("minecraft:block/deepslate", "minecraft:block/deepslate_top"),
	"mythril_ore": ("mineadd:block/umbra_rock",) * 2}
# Batu zona dungeon tempat mitril tumbuh, sama dengan MythrilOreBlock.Rock
ROCKS = ("umbra", "tide", "venom", "frost", "storm", "ember", "abyss")
metal_of = lambda ore: next(m for m in METALS if m in ore)
host_of = lambda ore: next((h for k, h in HOST.items() if ore.startswith(k)), ("minecraft:block/stone",) * 2)


def ore_tile(metal):
	t, pal = Tile(1), PAL[metal]
	for x, y, k in SPOTS[metal]:
		rows = CLUMPS[metal][k]
		for j, row in enumerate(rows):
			for i, ch in enumerate(row):
				if ch != ".":
					t.put(x + i, y + j, pal[int(ch)])
					# Bayangan di batu tepat di kanan bawah gumpalan
					for dx, dy in ((1, 0), (0, 1)):
						if t.px.get((x + i + dx, y + j + dy), (0, 0, 0, 1))[3] == 0:
							t.put(x + i + dx, y + j + dy, pal[0])
	return t


LOW = ("glacium", "solarite", "viridium")


def ores():
	for metal in METALS:
		save(f"{metal}_overlay", ore_tile(metal))
	for ore in ORES:
		side, top = host_of(ore)
		cube = lambda key: {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#top" if key == "side" and f in ("up", "down") else f"#{key}", "cullface": f}
			for f in ("north", "south", "east", "west", "up", "down")}}
		block(ore, {"parent": "minecraft:block/block", "textures": {"side": side, "top": top, "ore": tex(f"{metal_of(ore)}_overlay"), "particle": side}, "elements": [cube("side"), cube("ore")]},
			{f"rock={r}": {"model": tex(ore if r == "umbra" else f"{ore}_{r}")} for r in ROCKS} if ore == "mythril_ore" else None)
		if ore == "mythril_ore":
			for r in ROCKS[1:]:
				write(ASSETS / f"models/block/{ore}_{r}.json", {"parent": tex(ore), "textures": {k: tex(f"{r}_rock") for k in ("side", "top", "particle")}})
		metal = metal_of(ore)
		silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
		# Fortune hanya berlaku untuk tiga logam rendah, supaya empat yang terkuat tetap langka.
		fortune = [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}] if metal in LOW else []
		write(DATA / f"mineadd/loot_table/blocks/{ore}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
			{"type": "minecraft:item", "name": f"mineadd:{ore}", "conditions": [silk]},
			{"type": "minecraft:item", "name": f"mineadd:raw_{metal}", "functions": [*fortune, {"function": "minecraft:explosion_decay"}]}]}]}]})


# ---- Tungku Lebur ----


def smelter():
	brick = hexes("241418 45262a 6e3a36 8f5044 ac6a56 cc8e74")
	save("smelter_brick", Tile(71).bricks(brick, ((0, 0), (4, 4), (8, 0), (12, 4)), 4, 8))
	save("smelter_stone", Tile(72, SLAG[0]).slab(0, 0, 16, 16, SLAG, 2))
	save("smelter_rim", Tile(73, IRON[0]).slab(0, 0, 16, 16, IRON, 3))
	for name, pal in (("smelter_mouth", SLAG), ("smelter_mouth_lit", LAVA)):
		t = Tile(74, SLAG[0])
		for x in range(16):
			for y in range(16):
				if name == "smelter_mouth":
					t.put(x, y, SLAG[1 if y > 11 and (x * 5 + y) % 4 else 0])
				else:
					heat = (15 - y) + ((x * 7) % 5) - 3
					t.put(x, y, pal[4 if heat < 2 else 3 if heat < 5 else 2 if heat < 8 else 1])
		save(name, t)
	# Logam cair beriak di cawan
	strip = Image.new("RGBA", (16, 128))
	for f in range(8):
		t = Tile(75)
		for x in range(16):
			for y in range(16):
				w = (x * 3 + y * 5 + f * 2) % 16
				t.put(x, y, LAVA[4 if w < 2 else 3 if w < 8 else 2])
		strip.paste(t.image(), (0, f * 16))
	save("smelter_melt", strip, {"animation": {"frametime": 5}})
	for lit in (False, True):
		body = [part([0, 0, 0], [16, 3, 16], "s"), part([1, 3, 2], [15, 11, 15], "b"),
			# Bingkai mulut tungku
			part([2, 3, 1], [5, 9, 2], "b"), part([11, 3, 1], [14, 9, 2], "b"), part([2, 9, 0.5], [14, 11, 2], "i"), part([5, 3, 1.95], [11, 9, 2], "m", "north", shade=not lit),
			*[part([x, 3, 1.2], [x + 1, 9, 1.9], "i") for x in (6.5, 8.5)],
			# Cawan lebur di atas, berdinding besi, dengan corong tuang di kanan
			part([2, 11, 3], [14, 12, 14], "i"), part([2, 12, 3], [14, 16, 4.5], "i"), part([2, 12, 12.5], [14, 16, 14], "i"), part([2, 12, 4.5], [3.5, 16, 12.5], "i"), part([12.5, 12, 4.5], [14, 16, 12.5], "i"),
			part([14, 13, 7], [16, 14, 10], "i"), part([3.5, 12, 4.5], [12.5, 14.5 if lit else 12.5, 12.5], "l" if lit else "s", "up", shade=not lit),
			# Sabuk emas
			part([0.8, 6, 1.9], [15.2, 7, 2.1], "g", "north"), *[part([x, 3, z], [x + 1.5, 12, z + 1.5], "g") for x, z in ((0.5, 1.5), (14, 1.5), (0.5, 14), (14, 14))]]
		body.remove(next(e for e in body if e["from"] == [0.8, 6, 1.9]))
		write(ASSETS / f"models/block/smelter{'_lit' if lit else ''}.json", {"parent": "minecraft:block/block", "textures": {"s": tex("smelter_stone"), "b": tex("smelter_brick"), "i": tex("smelter_rim"),
			"m": tex("smelter_mouth_lit" if lit else "smelter_mouth"), "l": tex("smelter_melt"), "g": tex("lantern_gold"), "particle": tex("smelter_brick")}, "elements": body})
	write(ASSETS / "models/item/smelter.json", {"parent": tex("smelter")})
	sides = turned("smelter")
	write(ASSETS / "blockstates/smelter.json", {"variants": {f"{k},lit={str(l).lower()}": {**v, "model": v["model"] + ("_lit" if l else "")} for k, v in sides.items() for l in (False, True)}})
	write(DATA / "mineadd/loot_table/blocks/smelter.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "mineadd:smelter",
		"functions": [{"function": "minecraft:copy_components", "source": "block_entity", "include": ["minecraft:custom_name"]}]}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


# ---- Item ----
RAW = { # bongkah dengan bentuk bijihnya masing-masing; a-e batu, 0-5 logam, w-z menyala
	"glacium": ["........z.....", "...5...zy.....", "...54..zy..5..", "..554.5zx.54..", "..544.5zx543..", ".5544354x543..", ".5443354x432..", ".5443344x432..", "c54433443322c.", "cc443334332bb.", ".dcc3333bccb..", "..dcbbccbbb...", "...bbbabba...."],
	"solarite": ["..............", "....5555......", "..555z54443...", ".555zz44443...", ".54zz4443335..", "5544444333544.", "54444433d55443", "44443cc5zz4432", ".333cd55z44432", "..cdc54444332.", "..bcc4443332..", "...bb333322...", ".....bbaa....."],
	"viridium": ["...........55.", "..555....5543.", ".55z43..55z43.", ".5zz443.5z432.", ".54z4433z4432.", ".5444z3zz332..", "..4443z43322..", "...333zcd55...", "..dcc3zc5z43..", ".dccb2x5z432..", ".cbbccx44332..", "..bba.c332b...", "......bba....."],
	"abyssite": ["......55......", "....55443.....", "...54zz443....", "..554zy4433...", ".554zy444332..", ".54zzy443cb2..", "554zy443cc322.", "54zyy433c4zy2.", "44zy4333zzy32.", ".44yzzzzyy332.", ".cc33yyy3322..", "..bc3333322...", "....bb222....."],
	"infernite": ["....ddcc......", "..ddczccbb....", ".dcczzcccbb...", ".dczyccz4bb...", "dczzy4zzcbba..", "dccyzzzycccba.", "ccccyzyccz4ba.", "ccz4cyzzzybba.", "cczzzzyccycba.", ".cbyyccbbbba..", ".bbbccbbbba...", "..bbbbbaa.....", ".............."],
	"astralite": ["......5.......", "......z.......", ".....5z4......", "...5.5z4......", "...z55z445....", ".55zz5z4z43...", "5zzzzzzzzzz43.", ".44zz4z3z33...", "...z44z333....", "..d4.4z3.c....", ".dcc.4z3ccb...", ".ccbbcxcbbb...", "..bb..2.ba...."],
	"mythril": ["......5555....", ".....5zz543...", "...5555z5433..", "..5zz544543...", "..5z5443543...", "..55444355555.", "..5444335zz543", ".55443325z5443", "5zz5332.554433", "5z5443cc544432", "554433cb443322", "d44332bbb3322.", ".dccbbbbbbba..", "..bbb..baa...."],
}
INGOT = ["..............", "..............", "......555555..", ".....55444443.", "....554444432.", "...5544444332.", "..55444444332.", ".555555544332.", ".5zzzzzz43322.", ".444444443322.", ".34444443322..", ".3333333322...", ".222222222...."]
BLOOM = ["..............", ".....ddcc.....", "...ddc54ccb...", "..dcc5543bcb..", ".dcc4543ccbbb.", ".cc543cc54bbba", "dcccccb5443bba", "cc54ccc443bbba", "c5443ccc33bbb.", "cc433bbcbb54a.", ".bcbbb54b433a.", "..bbbb43bbaa..", "....bbaaaa...."]


def icons():
	for metal, rows in RAW.items():
		icon(f"raw_{metal}", Art(16).text(1, 1, rows, {**DIGITS(PAL[metal]), **LETTERS(SLAG), **LIGHT(PAL[metal])}))
	for metal in METALS:
		icon(f"{metal}_ingot", Art(16).text(1, 1, INGOT, {**DIGITS(PAL[metal]), **LIGHT(PAL[metal])}))
	for metal in ("iron", "gold", "copper"):
		icon(f"{metal}_bloom", Art(16).text(1, 1, BLOOM, {**DIGITS(PAL[metal]), **LETTERS(SLAG)}))


# Gaya tiap logam: gagang, hiasan, pangkal bilah (kiri, kanan), dan bentuk tepinya
STYLE = {
	"glacium": (STEEL, STEEL, lambda t: 4 - 3.4 * t ** 3 + (int(t * 24) % 8 < 3) * 1.4),
	"solarite": (WOOD, GOLD, lambda t: 3.2 + 1.8 * math.sin(math.pi * min(1, t * 1.15)) - 4 * max(0, t - .8) * 5),
	"viridium": (WOOD, hexes("1a2a14 33502a 557d3c 7fa853 aed07c dcf0b4"), lambda t: 5.4 * math.sin(math.pi * min(1, .3 + t * .7))),
	"abyssite": (SLAG, STEEL, lambda t: 4.4 - 4 * t ** 4 - 1.2 * math.sin(t * 16)),
	"infernite": (SLAG, SLAG, lambda t: 5 - 4.6 * t ** 3 - (int(t * 28) % 7 < 2) * 1.8),
	"astralite": (hexes("1a1230 342454 54407c 7c66a4 a896cc dcd0f0"), GOLD, lambda t: 2.6 + 2.6 * abs(math.cos(t * 5.2)) * (1 - t) if t < .9 else 1.4),
	"mythril": (SOUL, STEEL, lambda t: 4 - 4 * max(0, t - .7) / .3),
}


def sword(metal):
	pal, (grip, trim, edge) = PAL[metal], STYLE[metal]
	a = Art()
	a.along(5, 17, 1, 1, grip, lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (s % 4 == 0) * 2, 2)
	a.along(1, 5, 2, 2, trim, depth=2.8)
	a.along(21, 58, edge, edge, pal, lambda d, s: 5 if d <= -3 else 4 if d < -1 else 1 if d == 0 else 3 if d <= 2 else 2, 1.4)
	a.along(23, 50, 0, 1, pal, lambda d, s: 5 if s % 6 < 4 else 4, 1.8, True)
	wide = 9 if metal in ("solarite", "astralite", "infernite") else 7
	a.along(17, 21, wide, wide, trim, lambda d, s: 5 if d < -4 else 4 if d < 0 else 3 if d < 5 else 2, 2.8)
	if metal in ("viridium", "abyssite"): # pelindung melengkung ke arah bilah
		a.along(21, 25, wide + 1, -5, trim, lambda d, s: 5, 2)
		a.along(21, 25, -5, wide + 1, trim, lambda d, s: 2, 2)
	gem(a, 9, 22, pal, 1, 4)
	return a.outline(), held(12, 1.35, .72)


def pickaxe(metal):
	pal, (grip, trim, _) = PAL[metal], STYLE[metal]
	a = Art()
	a.along(1, 46, 1, 1, grip, lambda d, s: (4 if d < 0 else 3 if d == 0 else 2) - (s % 8 == 0), 1.8)
	a.along(1, 5, 2, 2, trim, depth=2.4)
	a.along(12, 20, 1, 1, trim, lambda d, s: (4 if d < 0 else 2) - (s % 3 == 0), 2.2)
	far = lambda x, y, cx, cy: math.hypot(x - cx, y - cy)
	outer = {"glacium": 20.5, "solarite": 20.8, "viridium": 20.4, "abyssite": 21.4, "infernite": 21.2, "astralite": 20.6, "mythril": 21}[metal]
	inside = lambda x, y: far(x, y, 9, 22) <= outer and far(x, y, 6, 25) > 21.2 and x > 2 and y < 29
	a.region(inside, pal, lambda x, y: 5 if far(x, y, 9, 22) > outer - 1.2 else 4 if far(x, y, 9, 22) > outer - 2.4 else 2, 2.4)
	# Alur menyala di tengah kepala, dan duri di punggungnya sesuai sifat logam
	a.region(lambda x, y: inside(x, y) and outer - 3 < far(x, y, 9, 22) <= outer - 2 and (x + y) % 5 < 4, pal, 5, 2.8, True)
	spikes = {"glacium": ((14, 1), (30, 17), (22, 3), (28, 9)), "infernite": ((11, 0), (17, 1), (30, 14), (31, 20)), "astralite": ((23, 3), (28, 8)), "abyssite": ((8, 2), (29, 23)), "viridium": ((18, 1), (30, 13))}.get(metal, ())
	for x, y in spikes:
		for dx, dy, tone in ((0, 0, 5), (-1, 1, 4), (0, 1, 3), (-1, 0, 4)):
			if (x + dx, y + dy) not in a.px:
				a.put(x + dx, y + dy, pal, tone, 1.6, metal in ("infernite", "astralite"))
	a.along(37, 47, 3, 3, trim, lambda d, s: 5 if d < -1 else 4 if d < 1 else 2, 3.6)
	gem(a, 21, 10, pal, 1, 4.6)
	return a.outline(), held(16, 1.75, .85)


# ---- Resep ----
# Tungku biasa hanya sampai logam kasar. Nama resepnya sama dengan bawaan Minecraft, jadi yang bawaan tergantikan.
FURNACE = {"iron": (("raw_iron", "iron_ore", "deepslate_iron_ore"), .7), "gold": (("raw_gold", "gold_ore", "deepslate_gold_ore", "nether_gold_ore"), 1), "copper": (("raw_copper", "copper_ore", "deepslate_copper_ore"), .7)}
# Tungku Lebur: logam, jumlah, campuran, jumlah, detik
COAL = {"tag": "minecraft:coals"}
SMELT = {"iron_ingot": ("iron_bloom", 2, COAL, 1, 10), "gold_ingot": ("gold_bloom", 2, COAL, 1, 10), "copper_ingot": ("copper_bloom", 2, COAL, 1, 10),
	"glacium_ingot": ("raw_glacium", 2, "minecraft:iron_ingot", 1, 20), "solarite_ingot": ("raw_solarite", 2, "minecraft:gold_ingot", 1, 20), "viridium_ingot": ("raw_viridium", 2, "minecraft:copper_ingot", 2, 20),
	"abyssite_ingot": ("raw_abyssite", 3, "minecraft:diamond", 1, 30), "infernite_ingot": ("raw_infernite", 3, "minecraft:magma_block", 2, 30), "astralite_ingot": ("raw_astralite", 3, "minecraft:amethyst_shard", 8, 40),
	"mythril_ingot": ("raw_mythril", 3, "mineadd:arcane_ingot", 1, 30)}


def recipes():
	for metal, (sources, xp) in FURNACE.items():
		for source in sources:
			for kind, ticks in (("smelting", 200), ("blasting", 100)):
				write(DATA / f"minecraft/recipe/{metal}_ingot_from_{kind}_{source}.json", {"type": f"minecraft:{kind}", "category": "misc", "group": f"{metal}_ingot", "ingredient": {"item": f"minecraft:{source}"},
					"result": {"id": f"mineadd:{metal}_bloom"}, "experience": xp, "cookingtime": ticks})
	for result, (metal, count, mix, mixed, seconds) in SMELT.items():
		space = "minecraft" if result.split("_")[0] in FURNACE else "mineadd"
		write(DATA / f"mineadd/recipe/smelter_{result}.json", {"type": "mineadd:smelter", "metal": {"item": f"mineadd:{metal}"}, "metal_count": count, "mix": mix if isinstance(mix, dict) else {"item": mix},
			"mix_count": mixed, "result": {"id": f"{space}:{result}"}, "time": seconds * 20})
	shaped = lambda name, rows, key, kind="equipment": write(DATA / f"mineadd/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": kind, "key": {k: {"item": v} for k, v in key.items()},
		"pattern": rows, "result": {"id": f"mineadd:{name}"}})
	shaped("smelter", ["BBB", "BFB", "SSS"], {"B": "minecraft:brick", "F": "minecraft:furnace", "S": "minecraft:smooth_stone"}, "misc")
	for metal in METALS:
		key = {"I": f"mineadd:{metal}_ingot", "S": "minecraft:stick"}
		shaped(f"{metal}_pickaxe", ["III", " S ", " S "], key)
		shaped(f"{metal}_sword", ["I", "I", "S"], key)
	unlock = lambda name, items, ids: write(DATA / f"mineadd/advancement/recipes/{name}.json", {"parent": "minecraft:recipes/root", "criteria": {"bahan": {"trigger": "minecraft:inventory_changed",
		"conditions": {"items": [{"items": items}]}}}, "rewards": {"recipes": [f"mineadd:{i}" for i in ids]}})
	unlock("smelter", ["minecraft:raw_iron", "minecraft:raw_copper", "minecraft:raw_gold", "mineadd:iron_bloom", "mineadd:gold_bloom", "mineadd:copper_bloom", *(f"mineadd:raw_{m}" for m in METALS)], ["smelter"])
	for metal in METALS:
		unlock(f"{metal}", [f"mineadd:raw_{metal}", f"mineadd:{metal}_ingot"], [f"{metal}_pickaxe", f"{metal}_sword"])


# ---- Letak di dunia ----
# Bioma, (batu yang diganti, bijih), isi satu urat, urat per chunk (1 / 3 = satu tiap tiga chunk), ketinggian terendah dan tertinggi. Ditaruh hanya kalau titiknya sendiri di bioma itu.
STONE, DEEP = {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}, {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"}
WORLD = {
	"glacium": (["frozen_peaks", "jagged_peaks", "snowy_slopes"], [(STONE, "glacium_ore")], 5, 3, 80, 220),
	"solarite": (["desert", "badlands", "wooded_badlands"], [(STONE, "solarite_ore"), (DEEP, "deepslate_solarite_ore")], 5, 1, -40, 50),
	"viridium": (["lush_caves"], [(STONE, "viridium_ore"), (DEEP, "deepslate_viridium_ore")], 5, 3, -50, 90),
	"abyssite": (["deep_dark"], [(DEEP, "abyssite_ore")], 5, 3, -62, -8),
	"infernite": (["eroded_badlands"], [(DEEP, "infernite_ore")], 4, 1 / 2, -60, -5),
	"astralite": (["mushroom_fields"], [(STONE, "astralite_ore")], 4, 1 / 3, 5, 60),
}


def world():
	for metal, (biomes, targets, size, count, low, high) in WORLD.items():
		write(DATA / f"mineadd/tags/worldgen/biome/ore/{metal}.json", {"values": [f"minecraft:{b}" for b in biomes]})
		write(DATA / f"mineadd/worldgen/configured_feature/ore/{metal}.json", {"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0,
			"targets": [{"target": t, "state": {"Name": f"mineadd:{b}"}} for t, b in targets]}})
		often = {"type": "minecraft:count", "count": count} if count >= 1 else {"type": "minecraft:rarity_filter", "chance": round(1 / count)}
		write(DATA / f"mineadd/worldgen/placed_feature/ore/{metal}.json", {"feature": f"mineadd:ore/{metal}", "placement": [often, {"type": "minecraft:in_square"},
			{"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": low}, "max_inclusive": {"absolute": high}}}, {"type": "minecraft:biome"}]})


def tags():
	tag = lambda path, names, space="c": write(DATA / f"{space}/tags/{path}.json", {"values": [f"mineadd:{n}" for n in names]})
	tag("block/ores", ORES)
	tag("item/ores", ORES)
	tag("item/raw_materials", [f"raw_{m}" for m in METALS])
	tag("item/ingots", [f"{m}_ingot" for m in METALS])
	tag("block/needs_iron_tool", [o for o in ORES if metal_of(o) in LOW], "minecraft")
	tag("block/needs_diamond_tool", [o for o in ORES if metal_of(o) not in LOW], "minecraft")
	tag("block/dungeon_mineable", ["mythril_ore"], "mineadd")


if __name__ == "__main__":
	ores()
	smelter()
	icons()
	for m in METALS:
		solid(f"{m}_sword", sword(m))
		solid(f"{m}_pickaxe", pickaxe(m))
	recipes()
	world()
	tags()
	if len(sys.argv) > 1: # lembar periksa
		sheet = Image.new("RGB", (7 * 200, 5 * 200), (139, 139, 139))
		stone = Image.new("RGBA", (16, 16), (110, 110, 112, 255))
		for i, m in enumerate(METALS):
			for j, name in enumerate((f"block/{m}_overlay", f"item/raw_{m}", f"item/{m}_ingot", f"item/{m}_pickaxe", f"item/{m}_sword")):
				im = Image.open(ASSETS / f"textures/{name}.png").convert("RGBA")
				im = Image.alpha_composite(stone, im) if j == 0 else im
				im = im.resize((192, 192), 0)
				sheet.paste(im, (i * 200 + 4, j * 200 + 4), im)
		for i, m in enumerate(("iron", "gold", "copper")):
			im = Image.open(ASSETS / f"textures/item/{m}_bloom.png").resize((64, 64), 0)
			sheet.paste(im, (i * 70 + 4, 330), im)
		sheet.save(sys.argv[1])
