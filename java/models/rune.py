"""Meja Rune, rune, dan delapan serbuk mineral, beserta resep dan tagnya. Jalankan: python3 java/models/rune.py

Rune digambar abu-abu dalam tiga lapis (batu, urat, ukiran), lalu diwarnai game dari bahannya (client/render/RuneTint). Format JSON-nya sudah 26.4.1."""
import json

from PIL import Image

from blok import ASSETS, DATA, Tile, hexes, part, save, tex, turned, write
from item import Art, DIGITS, LIGHT
from tungku import COPPER, GRAY, STONE, drop, item, KEEP_NAME

NIGHT = hexes("14121f 232036 35304e 4b4569 655d8a 8d85b4")
GLOW = hexes("3a1f78 6a3cc4 9a68f0 c8a0ff f0deff")
# Urutan dan namanya sama dengan furnace/Base.java
POWDER = {"iron": hexes("5a504c 8c7c74 b4a69c d0c4ba e6ded6 fbf7f2"), "gold": hexes("6a3e10 a86a18 d89a2c f4c040 ffe07c fff6c8"), "copper": hexes("5a2616 8c4028 b8603c dc8258 f2a880 ffd8c0"),
	"redstone": hexes("3c0604 6c0c08 a01610 cc2418 f04c38 ff9484"), "lapis": hexes("0c1c50 183080 2446b0 3460d8 6088f4 b0c8ff"), "amethyst": hexes("341c5c 543090 7c4cc4 a474e4 c8a4f8 f0e0ff"),
	"diamond": hexes("0c5058 188088 30b0b4 58dcd4 98f4ec e4fffc"), "emerald": hexes("043c18 0c6830 189848 34c868 74ec98 d0ffe0")}
PILE = ["......5.....", ".....5454...", "....545443..", "...54444343.", "..5444343332", ".45443433322", "444343333222", ".3333222222."]
SLAB = ["...333333...", "..34444443..", ".3444444432.", "344444444322", "344444444322", "344444444322", "344444444322", "344444444322", "344444444322", "344444444322", "334444443322", ".3333333322.", "..22222222.."]
VEIN = [(3, 5), (4, 6), (4, 7), (12, 9), (11, 10), (11, 11), (10, 12), (12, 5), (11, 4), (4, 11), (5, 12)]
GLYPH = ["..##..", ".#..#.", "#.##.#", "..##..", "######", "..##..", ".#..#.", "#....#"]


def table():
	save("rune_stone", Tile(401).bricks(NIGHT, ((0, 0), (8, 8)), 8, 16))
	save("rune_top", Tile(402, NIGHT[0]).slab(0, 0, 16, 16, NIGHT, 3).slab(3, 3, 10, 10, NIGHT, 2, False))
	strip = Image.new("RGBA", (16, 128))
	for f in range(8):
		t = Tile(403)
		for x in range(16):
			for y in range(16):
				edge = max(abs(x - 7.5), abs(y - 7.5))
				if edge > 7 or edge < 5.4 and (abs(x - 7.5) < 1 or abs(y - 7.5) < 1 or abs(abs(x - 7.5) - abs(y - 7.5)) < .6 and edge > 2):
					w = (x + y + f * 4) % 32
					t.put(x, y, GLOW[4 if w < 4 else 3 if w < 12 else 2])
		strip.paste(t.image(), (0, f * 16))
	save("rune_lines", strip, {"animation": {"frametime": 4}})
	body = [part([1, 0, 1], [15, 2, 15], "s"), part([3, 2, 3], [13, 4, 13], "c"), part([4.5, 4, 4.5], [11.5, 9, 11.5], "s"), part([3, 9, 3], [13, 10, 13], "c"), part([0, 10, 0], [16, 13, 16], "t"),
		# Garis rune menyala tepat di atas papannya
		part([0, 13.02, 0], [16, 13.02, 16], "g", "up", shade=False),
		# Dudukan lempeng di tengah, dan empat kristal esensi di sudutnya
		part([5.5, 13, 5.5], [10.5, 13.6, 10.5], "c"),
		*[part([x, 13, z], [x + 2, 14, z + 2], "c") for x in (.7, 13.3) for z in (.7, 13.3)], *[part([x + .5, 14, z + .5], [x + 1.5, 16, z + 1.5], "k", shade=False) for x in (.7, 13.3) for z in (.7, 13.3)],
		# Pahat tergeletak di tepi depan
		part([10.6, 13, 1.4], [12.8, 13.5, 2], "k", shade=False), part([4, 13, 1.3], [10.6, 13.6, 2.1], "w")]
	save("rune_crystal", Tile(404, GLOW[1]).slab(0, 0, 16, 16, [GLOW[i] for i in (0, 1, 2, 3, 3, 4)], 3, False))
	write(ASSETS / "models/block/meja_rune.json", {"parent": "minecraft:block/block", "textures": {"s": tex("rune_stone"), "t": tex("rune_top"), "g": tex("rune_lines"), "c": tex("tungku_copper"), "k": tex("rune_crystal"),
		"w": tex("pompa_wood"), "particle": tex("rune_stone")}, "elements": body})
	write(ASSETS / "models/item/meja_rune.json", {"parent": tex("meja_rune")})
	item("meja_rune")
	write(ASSETS / "blockstates/meja_rune.json", {"variants": turned("meja_rune")})
	write(DATA / "mineadd/loot_table/blocks/meja_rune.json", drop("meja_rune", KEEP_NAME))


def icons():
	Art(16).text(2, 1, SLAB, {**DIGITS(GRAY), **LIGHT(GRAY)}).outline().image().save(ASSETS / "textures/item/rune.png")
	for name, spots in (("rune_urat", VEIN), ("rune_ukiran", [(5 + i, 4 + j) for j, row in enumerate(GLYPH) for i, c in enumerate(row) if c == "#"])):
		im = Image.new("RGBA", (16, 16))
		for x, y in spots:
			im.putpixel((x, y), (255, 255, 255, 255))
		im.save(ASSETS / f"textures/item/{name}.png")
	write(ASSETS / "models/item/rune.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "mineadd:item/rune", "layer1": "mineadd:item/rune_urat", "layer2": "mineadd:item/rune_ukiran"}})
	item("rune", [{"type": "mineadd:rune", "part": p} for p in ("stone", "vein", "glyph")])
	for base, pal in POWDER.items():
		Art(16).text(2, 5, PILE, {**DIGITS(pal), **LIGHT(pal)}).outline().image().save(ASSETS / f"textures/item/serbuk_{base}.png")
		write(ASSETS / f"models/item/serbuk_{base}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"mineadd:item/serbuk_{base}"}})
		item(f"serbuk_{base}")


def data():
	def unlock(name, needs):
		write(DATA / f"mineadd/advancement/recipes/{name}.json", {"parent": "minecraft:recipes/root", "criteria": {"bahan": {"trigger": "minecraft:inventory_changed",
			"conditions": {"items": [{"items": needs}]}}}, "rewards": {"recipes": [f"mineadd:{name}"]}})
	write(DATA / "mineadd/recipe/meja_rune.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"A": "minecraft:amethyst_shard", "L": "minecraft:lapis_lazuli", "C": "minecraft:copper_ingot", "D": "minecraft:polished_deepslate"},
		"pattern": ["ALA", "DDD", "CDC"], "result": {"id": "mineadd:meja_rune"}})
	unlock("meja_rune", ["minecraft:amethyst_shard"])
	for base in POWDER:
		write(DATA / f"mineadd/recipe/serbuk_{base}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [f"#mineadd:paduan/{base}", "minecraft:flint"], "result": {"id": f"mineadd:serbuk_{base}", "count": 4}})
		unlock(f"serbuk_{base}", ["mineadd:meja_rune"])
	path = DATA / "minecraft/tags/block/mineable/pickaxe.json"
	tag = json.loads(path.read_text())
	if "mineadd:meja_rune" not in tag["values"]:
		tag["values"].append("mineadd:meja_rune")
		write(path, tag)


if __name__ == "__main__":
	table()
	icons()
	data()
