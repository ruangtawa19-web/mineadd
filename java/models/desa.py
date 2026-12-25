"""Blok desa dan kerajaan: atap jerami, genteng, plester rangka kayu, dan batu istana. Jalankan: python3 java/models/desa.py

Warna dan proporsinya dari melihat bangunan abad pertengahan di Minecraft (batu di bawah, plester di atas, atap curam);
tidak ada tekstur yang disalin."""
from PIL import Image

from blok import ASSETS, DATA, GOLD, Tile, VILLAGE, block, cube, framed, hexes, part, rocks, save, tex, write

STRAW = hexes("5f4520 836330 a88342 c49f56 d9b96e edd693")
CLAY = hexes("5c271b 7c3524 9b4931 b35d3f c67452 dd9670")
SLATE = hexes("16343f 1f4a57 2b6270 3a7a87 5096a0 7fbcbf")
PLASTER = hexes("a08f73 c4b494 d9cbac e3d7ba ebe1c8 f5eedb")
OAK = hexes("2a1a10 3d2716 53371f 694828 7f5a34 987043")
PALE = hexes("8b8576 aaa494 c0baa9 cdc7b7 d9d4c5 ebe7da")
FIELD = hexes("4d4a45 68645d 827d74 98938a ada89e c4c0b6")
ROYAL_BLUE = hexes("14284f 1c3a70 264d91 3463ad 4c7ec6 7ba6de")


def tiles(seed, pal):
	"""Genteng: baris setinggi 4 piksel, tiap keping membulat di bawah dan bergeser setengah dari baris di atasnya."""
	t = Tile(seed, pal[0])
	for row in range(4):
		for col in range(4):
			tone = t.rng.choice((2, 2, 3, 3, 4))
			for i in range(4):
				for j in range(4):
					edge = j == 3 and i in (0, 3)
					c = 0 if edge else tone - 1 if j == 3 else min(5, tone + 1) if j == 0 and i in (1, 2) else tone
					t.put((col * 4 + i + row % 2 * 2) % 16, row * 4 + j, pal[c])
	return t


def straw(seed):
	"""Jerami: serat tegak dengan ujung ikatan bergerigi tiap delapan piksel."""
	t = Tile(seed, STRAW[2])
	for x in range(16):
		tone, cut = t.rng.choice((2, 3, 3, 4)), t.rng.randrange(2)
		for y in range(16):
			j = (y + cut) % 8
			t.put(x, y, STRAW[max(0, min(5, tone - (j == 7) * 2 - (j == 6) + (j == 1) + (t.rng.random() < .12)))])
	return t


def plaster(seed):
	t = Tile(seed, PLASTER[3])
	for _ in range(7):
		x, y, c = t.rng.randrange(16), t.rng.randrange(16), t.rng.choice((2, 4, 4))
		for i in range(t.rng.randrange(2, 6)):
			t.put((x + i) % 16, y, PLASTER[c])
			t.put((x + i + 1) % 16, (y + 1) % 16, PLASTER[c])
	return t


def beam(t, points):
	for x, y, c in points:
		t.put(x, y, OAK[c])


def crossed(seed):
	"""Plester dengan balok silang."""
	t = plaster(seed)
	for i in range(16):
		for x in (i, 15 - i):
			beam(t, [(x + d, i, c) for d, c in ((-2, 1), (-1, 3), (0, 4), (1, 3), (2, 1))])
	return t


def braced(seed, flip):
	t = plaster(seed)
	for i in range(16):
		x = 15 - i if flip else i
		beam(t, [(x + d, i, c) for d, c in ((-2, 1), (-1, 3), (0, 4), (1, 3), (2, 1))])
	return t


def wall(seed):
	"""Batu istana: celahnya lembut, supaya tembok besar terlihat tenang dari jauh."""
	t = Tile(seed, PALE[1])
	for y, shift, w in ((0, 0, 8), (4, 3, 6), (8, 5, 8), (12, 1, 7)):
		x = shift
		while x < 16 + shift:
			wide = min(w + t.rng.choice((-1, 0, 1)), 16 + shift - x)
			wide = 16 + shift - x if 16 + shift - x - wide < 3 else wide
			tone = t.rng.choice((3, 3, 3, 4, 2))
			for i in range(wide - 1):
				for j in range(3):
					t.put((x + i) % 16, y + j, PALE[min(5, tone + (j == 0 and t.rng.random() < .5)) - (j == 2 and t.rng.random() < .4)])
			x += wide
	return t


def mossy(seed):
	return wall(seed).moss([(3, 14, 4), (11, 15, 3), (14, 4, 2)])


def window():
	"""Kaca timah belah ketupat berbingkai kayu, hangat dari dalam."""
	glass = hexes("8a4a16 c47a22 e8a53a f8c95c ffe08a fff2bd")
	t = Tile(911, OAK[2])
	for x in range(16):
		for y in range(16):
			if 1 < x < 14 and 1 < y < 14:
				lead = (x + y) % 6 == 3 or (x - y) % 6 == 0
				t.put(x, y, OAK[0] if lead else glass[2 + (y < 8) + (abs(x - 7.5) + abs(y - 7) < 5)])
			elif x in (0, 15) or y in (0, 15):
				t.put(x, y, OAK[1 if y == 15 or x == 15 else 3])
	return t


def paving(seed):
	"""Batu jalan bulat berbagai ukuran."""
	t = Tile(seed, FIELD[0])
	for x, y, w, h in ((0, 0, 5, 4), (5, 0, 4, 3), (9, 0, 6, 4), (14, 4, 5, 4), (3, 4, 5, 5), (8, 4, 6, 4), (0, 9, 4, 4), (4, 9, 6, 3), (10, 8, 5, 5), (15, 8, 1, 5), (1, 13, 5, 3), (6, 12, 4, 4), (10, 13, 6, 3)):
		tone = t.rng.choice((2, 3, 3, 4))
		for i in range(w - 1):
			for j in range(h - 1):
				if (i, j) not in ((w - 2, h - 2),) or w < 4:
					t.put((x + i) % 16, (y + j) % 16, FIELD[min(5, tone + (j == 0)) - (j == h - 2 and i % 2)])
	return t


def cloth(tail):
	"""Panji biru bersulam emas. Bagian ekornya berujung runcing."""
	t = Tile(931)
	for x in range(1, 15):
		end = 7 + min(x, 15 - x) if tail else 16
		for y in range(min(16, end)):
			edge = x in (1, 14) or tail and y >= end - 1
			t.put(x, y, GOLD[3 if y % 3 else 2] if edge else ROYAL_BLUE[2 + ((x // 3) % 2)])
	if not tail:
		for y in range(2):
			for x in range(16):
				t.put(x, y, GOLD[4 - y])
		t.art(4, 5, ["#..##..#", "##.##.##", "########", "########", ".######.", "........", "########"], {"#": GOLD[4]})
	return t


def family(name, tile):
	"""Balok penuh, tangga, dan lempeng dari tekstur yang sama."""
	cube(name, tile)
	skin = {"bottom": tex(name), "top": tex(name), "side": tex(name)}
	for shape, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
		write(ASSETS / f"models/block/{name}_stairs{shape}.json", {"parent": f"minecraft:block/{parent}", "textures": skin})
	variants = {}
	for turn, facing in enumerate(("east", "south", "west", "north")):
		for half in ("bottom", "top"):
			for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
				kind = "" if shape == "straight" else "_" + shape.split("_")[0]
				y = turn * 90 + (-90 if shape.endswith("left") and half == "bottom" else 90 if shape.endswith("right") and half == "top" else 0)
				v = {"model": tex(f"{name}_stairs{kind}")}
				if half == "top":
					v["x"] = 180
				if y % 360:
					v["y"] = y % 360
				if len(v) > 1:
					v["uvlock"] = True
				variants[f"facing={facing},half={half},shape={shape}"] = v
	block(f"{name}_stairs", {"parent": "minecraft:block/stairs", "textures": skin}, variants)
	write(ASSETS / f"models/block/{name}_slab_top.json", {"parent": "minecraft:block/slab_top", "textures": skin})
	block(f"{name}_slab", {"parent": "minecraft:block/slab", "textures": skin}, {"type=bottom": {"model": tex(f"{name}_slab")}, "type=top": {"model": tex(f"{name}_slab_top")}, "type=double": {"model": tex(name)}})
	loot = DATA / f"mineadd/loot_table/blocks/{name}_slab.json"
	write(loot, {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"mineadd:{name}_slab", "functions": [
		{"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [{"condition": "minecraft:block_state_property", "block": f"mineadd:{name}_slab", "properties": {"type": "double"}}]},
		{"function": "minecraft:explosion_decay"}]}]}]})


if __name__ == "__main__":
	family("thatch", straw(901))
	family("clay_tiles", tiles(902, CLAY))
	family("slate_tiles", tiles(903, SLATE))
	family("pale_bricks", wall(904))
	cube("mossy_pale_bricks", mossy(905))
	cube("pale_trim", framed(906, PALE, GOLD))
	cube("plaster", plaster(907))
	cube("plaster_cross", crossed(908))
	for name, flip in (("plaster_brace", False), ("plaster_brace_mirrored", True)):
		cube(name, braced(909, flip))
	cube("field_stone", rocks(910, FIELD), True)
	cube("paving", paving(912), True)
	cube("lattice_window", window())
	for name in ("royal_banner", "royal_banner_tail"):
		save(name, cloth(name.endswith("tail")))
		block(name, {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"cloth": tex(name), "particle": tex(name)}, "elements": [part([0, 0, 15], [16, 16, 15], "cloth", "north south")]},
			{f"facing={f}": {"model": tex(name), "y": y} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))})
	sheet = Image.new("RGB", (8 * 100, 2 * 100), (60, 60, 66))
	for i, n in enumerate(n for n in VILLAGE if (ASSETS / f"textures/block/{n}.png").exists()):
		im, big = Image.open(ASSETS / f"textures/block/{n}.png").convert("RGBA"), Image.new("RGBA", (32, 32))
		for k in range(4):
			big.paste(im, (k % 2 * 16, k // 2 * 16))
		big = big.resize((96, 96), 0)
		sheet.paste(big, (i % 8 * 100 + 2, i // 8 * 100 + 2), big)
	sheet.save("/tmp/desa.png")
