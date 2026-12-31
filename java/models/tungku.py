"""Tungku Lanjutan, Pompa Angin, batangan paduan, dan enam esensi, beserta resep dan tagnya. Jalankan: python3 java/models/tungku.py

Batangannya digambar abu-abu dalam dua lapis, lalu diwarnai game dari bahannya (client/render/AlloyTint). Format JSON-nya sudah 26.4.1, jadi port/data.py tidak perlu."""
import json

from PIL import Image

from blok import ASSETS, DATA, GOLD, IRON, LAVA, Tile, hexes, part, save, tex, turned, write
from item import Art, DIGITS, LETTERS, LIGHT
from logam import INGOT, SLAG

COPPER = hexes("401c14 7c3a26 b45c3c dc8258 f4ac84 ffdcc4")
STONE = hexes("1a1b22 2c2e38 444754 5e6272 7c8092 a4a8b8")
WOOD = hexes("2c1a10 4a2e1a 6e4626 8f6038 ae7e4e cc9e6c")
HIDE = hexes("34180e 5a2c18 824426 a65e36 c67e50 e2a478")
GRAY = hexes("2a2a2e 5c5c62 8e8e94 b8b8bc dcdce0 ffffff")
# Urutan dan namanya sama dengan furnace/Base.java
BASES = {"iron": ["iron_ingot", "raw_iron"], "gold": ["gold_ingot", "raw_gold"], "copper": ["copper_ingot", "raw_copper"], "redstone": ["redstone"], "lapis": ["lapis_lazuli"],
	"amethyst": ["amethyst_shard"], "diamond": ["diamond"], "emerald": ["emerald"]}
ESSENCE = {"api": hexes("4a1210 9c2413 ff590d ff9630 ffd05c fff6c4"), "air": hexes("0a1c5c 1040b0 1a73ff 58a8ff a4d8ff f0fbff"), "tanah": hexes("2a1a0c 54381c 8c6133 b08850 d4b480 f4e4c0"),
	"angin": hexes("245c48 4c9c7c 88d4b0 bfffd9 e0ffee ffffff"), "cahaya": hexes("7a5a14 c49a2c f4d45c fff299 fffac8 ffffff"), "gelap": hexes("1c0a30 3c1860 7a33a8 a45cd4 cc94f4 f0d8ff")}
DROP = ["......5.......", ".....55.......", ".....544......", "....5544......", "...554443.....", "...5z4443.....", "..55z44333....", ".55zz443332...", ".5zzz443332...", ".5zz4433332...", ".544443332....", "..4433332.....", "...22222......"]

drop = lambda name, extra=None: {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"mineadd:{name}", **(extra or {})}], "condition": {"type": "minecraft:survives_explosion"}}]}
KEEP_NAME = {"modifier": {"type": "minecraft:copy_components", "source": "block_entity", "include": ["minecraft:custom_name"]}}


def item(name, tints=None):
	write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"mineadd:item/{name}", **({"tints": tints} if tints else {})}})


def states(name, key):
	write(ASSETS / f"blockstates/{name}.json", {"variants": {f"{k},{key}={str(on).lower()}" if k < key else f"{key}={str(on).lower()},{k}": {**v, "model": v["model"] + ("_on" if on else "")}
		for k, v in turned(name).items() for on in (False, True)}})


def furnace():
	save("tungku_stone", Tile(301).bricks(STONE, ((0, 0), (8, 8)), 8, 16))
	save("tungku_brick", Tile(302).bricks(STONE, ((0, 0), (4, 4), (0, 8), (4, 12)), 4, 8))
	save("tungku_copper", Tile(303, COPPER[0]).slab(0, 0, 16, 16, COPPER, 3))
	for name, lit in (("tungku_mouth", False), ("tungku_mouth_on", True)):
		t = Tile(304, SLAG[0])
		for x in range(16):
			for y in range(16):
				heat = abs(x - 7.5) * .9 + (y - 3) * -.5 + (x * 7 + y * 3) % 4
				t.put(x, y, LAVA[4 if heat < 1 else 3 if heat < 4 else 2 if heat < 7 else 1] if lit else SLAG[1 if y > 10 and (x * 5 + y) % 4 else 0])
		save(name, t)
	strip = Image.new("RGBA", (16, 128))
	for f in range(8):
		t = Tile(305)
		for x in range(16):
			for y in range(16):
				w = (x * 5 + y * 3 + f * 2) % 16
				t.put(x, y, LAVA[4 if w < 2 else 3 if w < 9 else 2])
		strip.paste(t.image(), (0, f * 16))
	save("tungku_melt", strip, {"animation": {"frametime": 5}})
	for lit in (False, True):
		body = [part([0, 0, 0], [16, 2, 16], "s"), part([1, 2, 2], [15, 12, 15], "b"),
			# Mulut api lebar berbingkai tembaga, dengan jeruji
			part([3, 2, 1], [4.5, 8, 2], "c"), part([11.5, 2, 1], [13, 8, 2], "c"), part([3, 8, .6], [13, 9.5, 2], "c"), part([4.5, 2, 1.95], [11.5, 8, 2], "m", "north", shade=not lit),
			*[part([x, 2, 1.2], [x + .8, 8, 1.9], "i") for x in (5.8, 7.6, 9.4)],
			# Dua sabuk tembaga mengelilingi badannya
			*[part([.7, y, 1.7], [15.3, y + 1, 15.3], "c", "south east west up down") for y in (3.5, 10)], part([.7, 10, 1.7], [15.3, 11, 2], "c", "north up down"),
			# Kuali di atas, terbuka, dan tiga corong bahannya
			part([2, 12, 3], [14, 13, 14], "i"), part([2, 13, 3], [14, 16, 4], "c"), part([2, 13, 13], [14, 16, 14], "c"), part([2, 13, 4], [3, 16, 13], "c"), part([13, 13, 4], [14, 16, 13], "c"),
			part([3, 13, 4], [13, 15 if lit else 13.3, 13], "l" if lit else "s", "up", shade=not lit),
			# Cetakan tuang di depan kuali
			part([6.5, 13, 1.5], [9.5, 14, 3], "i"), part([5, 11.6, .4], [11, 12.4, 2.4], "i")]
		write(ASSETS / f"models/block/tungku_lanjutan{'_on' if lit else ''}.json", {"parent": "minecraft:block/block", "textures": {"s": tex("tungku_stone"), "b": tex("tungku_brick"), "c": tex("tungku_copper"),
			"i": tex("smelter_rim"), "m": tex("tungku_mouth_on" if lit else "tungku_mouth"), "l": tex("tungku_melt"), "particle": tex("tungku_brick")}, "elements": body})
	write(ASSETS / "models/item/tungku_lanjutan.json", {"parent": tex("tungku_lanjutan")})
	item("tungku_lanjutan")
	states("tungku_lanjutan", "lit")
	write(DATA / "mineadd/loot_table/blocks/tungku_lanjutan.json", drop("tungku_lanjutan", KEEP_NAME))


def pump():
	save("pompa_wood", Tile(311).bricks(WOOD, ((0, 0), (0, 4), (0, 8), (0, 12)), 4, 16))
	save("pompa_hide", Tile(312, HIDE[0]).slab(0, 0, 16, 16, HIDE, 3, False))
	for on in (False, True):
		high = 5 if on else 10 # ditekan: lipatannya rapat
		folds = [part([3 + (i % 2) * .8, 2 + i * (high - 2) / 5, 4 + (i % 2) * .8], [13 - (i % 2) * .8, 2 + (i + 1) * (high - 2) / 5, 14 - (i % 2) * .8], "h") for i in range(5)]
		body = [part([2, 0, 3], [14, 2, 15], "w"), *folds, part([2, high, 3], [14, high + 1.5, 15], "w"), part([7, high + 1.5, 9], [9, high + 3, 14.9], "i"),
			part([6, 1.8, 0], [10, 5, 4], "c", "north east west up down"), part([6.8, 2.6, -.05], [9.2, 4.2, 0], "d", "north"), *[part([x, 0, z], [x + 1, high + 2, z + 1], "c") for x in (1.6, 13.4) for z in (8,)]]
		write(ASSETS / f"models/block/pompa_angin{'_on' if on else ''}.json", {"parent": "minecraft:block/block", "textures": {"w": tex("pompa_wood"), "h": tex("pompa_hide"), "c": tex("tungku_copper"),
			"i": tex("smelter_rim"), "d": tex("smelter_stone"), "particle": tex("pompa_wood")}, "elements": body})
	write(ASSETS / "models/item/pompa_angin.json", {"parent": tex("pompa_angin")})
	item("pompa_angin")
	states("pompa_angin", "blowing")
	write(DATA / "mineadd/loot_table/blocks/pompa_angin.json", drop("pompa_angin"))


def icons():
	art = Art(16).text(1, 1, INGOT, {**DIGITS(GRAY), **LIGHT(GRAY)}).outline().image()
	shine = Image.new("RGBA", (16, 16))
	# Kilau: garis miring di muka batangan dan serpih di ujungnya
	for x, y in ((4, 9), (5, 9), (5, 8), (6, 8), (6, 7), (7, 7), (9, 5), (10, 5), (10, 4), (11, 4), (3, 11), (13, 6), (12, 3)):
		if art.getpixel((x, y))[3]:
			shine.putpixel((x, y), (255, 255, 255, 255))
	for name, im in (("batangan_paduan", art), ("batangan_paduan_kilau", shine)):
		im.save(ASSETS / f"textures/item/{name}.png")
	write(ASSETS / "models/item/batangan_paduan.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "mineadd:item/batangan_paduan", "layer1": "mineadd:item/batangan_paduan_kilau"}})
	item("batangan_paduan", [{"type": "mineadd:paduan", "shine": False}, {"type": "mineadd:paduan", "shine": True}])
	for word, pal in ESSENCE.items():
		Art(16).text(2, 1, DROP, {**DIGITS(pal), **LIGHT(pal)}).outline().image().save(ASSETS / f"textures/item/esensi_{word}.png")
		write(ASSETS / f"models/item/esensi_{word}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"mineadd:item/esensi_{word}"}})
		item(f"esensi_{word}")


def data():
	for base, items in BASES.items():
		write(DATA / f"mineadd/tags/item/paduan/{base}.json", {"values": [f"minecraft:{i}" for i in items]})
	def shaped(name, rows, key):
		write(DATA / f"mineadd/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": key, "pattern": rows, "result": {"id": f"mineadd:{name}"}})
		write(DATA / f"mineadd/advancement/recipes/{name}.json", {"parent": "minecraft:recipes/root", "criteria": {"bahan": {"trigger": "minecraft:inventory_changed",
			"conditions": {"items": [{"items": ["mineadd:smelter", "minecraft:copper_ingot"]}]}}}, "rewards": {"recipes": [f"mineadd:{name}"]}})
	shaped("tungku_lanjutan", ["CBC", "BSB", "PPP"], {"C": "minecraft:copper_ingot", "B": "minecraft:bricks", "S": "mineadd:smelter", "P": "minecraft:smooth_stone"})
	shaped("pompa_angin", ["PPP", "LCL", "PPP"], {"P": "#minecraft:planks", "L": "minecraft:leather", "C": "minecraft:copper_ingot"}) # tanpa besi, supaya besi pertama tetap bisa dilebur
	for tool, name in (("pickaxe", "tungku_lanjutan"), ("axe", "pompa_angin")):
		path = DATA / f"minecraft/tags/block/mineable/{tool}.json"
		tag = json.loads(path.read_text())
		if f"mineadd:{name}" not in tag["values"]:
			tag["values"].append(f"mineadd:{name}")
			write(path, tag)


if __name__ == "__main__":
	furnace()
	pump()
	icons()
	data()
