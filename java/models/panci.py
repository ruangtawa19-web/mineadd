"""Panci masak: panci besi bergantung di atas api unggun, kuahnya berubah dari air ke masakan jadi. Jalankan: python3 java/models/panci.py

Referensi (hanya ide): panci gantung di atas api unggun seperti di cerita masak isekai, dan mod masak yang bekerja langsung di dunia tanpa layar menu.
Modelnya multipart: panci selalu ada, tiang hanya kalau di bawahnya ada api, kuah menurut isinya."""
from PIL import Image

from blok import ASSETS, DATA, IRON, Tile, hexes, part, save, tex, write

WATER = hexes("1c3f6e 2b63a0 3f86c4 64aee0 9ad4f2 d6f2ff")
BROTH = hexes("5a2a12 8a4a1c b8702a d8963c f0be64 ffe2a0")
WOOD = hexes("2a1a14 45301f 65482c 86633c a8824f c8a670")


def surface(pal, frame, bubbles):
	"""Permukaan kuah 16x16 yang bergerak; bubbles: jumlah gelembung yang pecah bergiliran."""
	t = Tile(7)
	for x in range(16):
		for y in range(16):
			wave = (x * 3 + y * 5 + frame * 2) % 16
			t.put(x, y, pal[4 if wave == 0 else 2 if wave < 9 else 3])
	for i in range(bubbles):
		x, y, age = 3 + i * 7 % 10, 3 + i * 5 % 10, (frame + i * 3) % 8
		if age < 3:
			for dx, dy in ((0, 0),) if age == 0 else ((1, 0), (-1, 0), (0, 1), (0, -1)):
				t.put(x + dx, y + dy, pal[5])
			if age == 2:
				t.put(x, y, pal[1])
	return t.image()


def strip(name, pal, bubbles, time):
	im = Image.new("RGBA", (16, 128))
	for f in range(8):
		im.paste(surface(pal, f, bubbles), (0, f * 16))
	save(name, im, {"animation": {"frametime": time}})


def model(name, textures, elements):
	write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"particle": tex("pot_iron"), **{k: tex(v) for k, v in textures.items()}}, "elements": elements})


def build():
	# Badan memakai baris 7 sampai 15: bayangan bibir, pelat, sabuk berpaku, lalu makin gelap kena jelaga
	iron, rim_top = Tile(61), Tile(63)
	tones = {7: 1, 8: 2, 9: 3, 10: 4, 11: 1, 12: 2, 13: 2, 14: 1, 15: 0}
	for x in range(16):
		for y in range(16):
			iron.put(x, y, IRON[tones.get(y, 2)])
			rim_top.put(x, y, IRON[5 if (x + y) % 11 == 0 else 4])
	for x, y in ((5, 8), (6, 9), (11, 12), (7, 13), (10, 8), (3, 13)):
		iron.put(x, y, IRON[tones[y] + 1])
	for x in (4, 7, 10, 13):
		iron.put(x, 10, IRON[5])
	save("pot_iron", iron)
	save("pot_rim", rim_top)
	wood = Tile(62)
	for x in range(16):
		for y in range(16):
			wood.put(x, y, WOOD[max(1, 4 - x % 4 + (y * 7 + x) % 9 // 8)])
	save("pot_wood", wood)
	strip("pot_raw", WATER, 0, 6)
	strip("pot_boiling", BROTH, 9, 2)
	strip("pot_done", BROTH, 1, 8)

	# Panci: dinding tebal satu piksel, bibir menonjol, perut melebar, gagang di dua sisi
	walls = [part([3, 1, 3], [13, 9, 4], "i"), part([3, 1, 12], [13, 9, 13], "i"), part([3, 1, 4], [4, 9, 12], "i"), part([12, 1, 4], [13, 9, 12], "i"), part([4, 1, 4], [12, 2, 12], "i")]
	belly = [part([2, 2, 4], [3, 7, 12], "i"), part([13, 2, 4], [14, 7, 12], "i"), part([4, 2, 2], [12, 7, 3], "i"), part([4, 2, 13], [12, 7, 14], "i"), part([5, 0, 5], [11, 1, 11], "i")]
	rim = [part([2, 9, 2], [14, 10, 4], "r"), part([2, 9, 12], [14, 10, 14], "r"), part([2, 9, 4], [4, 10, 12], "r"), part([12, 9, 4], [14, 10, 12], "r"),
		part([1, 7, 6], [2, 9, 10], "i"), part([14, 7, 6], [15, 9, 10], "i")]
	body = walls + belly + rim
	model("cooking_pot", {"i": "pot_iron", "r": "pot_rim"}, body)
	# Tiang menancap di dua sisi api unggun (satu blok di bawah), palang di atas, dua rantai ke gagang
	posts = [part([x, -16, 7], [x + 1.5, 15, 9], "w", "north south east west up", uv=[0, 0, 2, 16]) for x in (-1.5, 16)]
	forks = [part([x, 14, z], [x + 1, 17, z + 1], "w", uv=[0, 0, 1, 3]) for x in (-1.25, 16.25) for z in (6, 9)]
	bar = [part([-3, 15, 7.25], [19, 16.5, 8.75], "w", uv=[0, 0, 16, 2])]
	chains = [part([x, 9, 7.5], [x + 1, 15, 8.5], "i", "north south east west", uv=[0, 5, 1, 11]) for x in (1, 14)]
	model("cooking_pot_stand", {"i": "pot_iron", "w": "pot_wood"}, posts + forks + bar + chains)
	for soup in ("raw", "boiling", "done"):
		model(f"cooking_pot_{soup}", {"s": f"pot_{soup}"}, [part([4, 8, 4], [12, 8.01, 12], "s", "up")])
	# Sendok kayu; diputar CookingPotRenderer mengelilingi titik tengah
	model("cooking_pot_ladle", {"w": "pot_wood"}, [part([7.5, 5, 9], [8.5, 15, 10], "w", rot=(-22.5, "x", [8, 8, 9.5])), part([7, 4, 8.5], [9, 6, 10.5], "w", rot=(-22.5, "x", [8, 8, 9.5]))])
	write(ASSETS / "blockstates/cooking_pot.json", {"multipart": [{"apply": {"model": tex("cooking_pot")}}, {"when": {"hanging": "true"}, "apply": {"model": tex("cooking_pot_stand")}},
		*({"when": {"soup": s}, "apply": {"model": tex(f"cooking_pot_{s}")}} for s in ("raw", "boiling", "done"))]})
	write(ASSETS / "models/item/cooking_pot.json", {"parent": tex("cooking_pot"), "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 2.4, 0], "scale": [0.92] * 3}}})
	write(DATA / "mineadd/loot_table/blocks/cooking_pot.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "mineadd:cooking_pot"}],
		"conditions": [{"condition": "minecraft:survives_explosion"}]}]})


if __name__ == "__main__":
	build()
