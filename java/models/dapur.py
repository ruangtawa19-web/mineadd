"""Stasiun masak 3x3: blok, alat, bahan, tanaman, masakan, resep, tag, dan isi peti latihan. Jalankan: python3 java/models/dapur.py [lembar.png]

Referensi: gambar konsep dari Zero (meja batu dan kayu, tungku di satu sisi, alat bergantung di palang), dan masakan aslinya. Ide slot alat terpisah umum di
mod masak seperti Farmer's Delight; tidak ada gambar yang disalin. Aturan ikon: tiap masakan punya siluet sendiri (mangkuk, piring, daun, tusuk, kerucut),
satu bahan utama yang langsung terbaca, cahaya dari kiri atas, dan garis tepi dari warna bahannya sendiri."""
import sys

from PIL import Image

from blok import ASSETS, DATA, IRON, LAVA, Tile, hexes, save, tex, write
from item import BONE, CARROT, COOKED, CRUST, FROST, AZURE, LEAF, RAW, STEEL, WOOD, Art, icon

CHILI = hexes("3e0a0a 7e1414 b8221c e0402c f47a50 ffc09a")
RICE = hexes("6e665a a39a88 cfc8b6 e8e3d4 f7f4ea ffffff")
YOLK = hexes("8a4a0c c27814 eca01e ffc436 ffdd6c fff2b0")
NORI = hexes("08120e 10241a 1a3a28 285438 3c7450 5c9a70")
SALMON = hexes("6a2414 a84426 e07040 f69460 ffbc92 ffe2cc")
CRAB = hexes("4a0e0a 8c2214 cc3c1c ee6430 ffa060 ffd8a8")
BROTH = hexes("4a2008 7e3e10 b4661a d88e2c f0b850 fbe08e")
RED = hexes("3e0c06 74180c a83016 d05024 ee8440 ffbe78")
CREAM = hexes("6a5a34 a08c50 d0bc78 ecdca0 f8f0c8 fffce8")
GREEN = hexes("1c3010 365418 568028 7ea83c a8cc5c d4ec90")
PURPLE = hexes("2c1a3a 543468 82589a ac84c0 d2b2de f0e0f6")
BAMBOO = hexes("4a3414 7a5a24 a88238 ccaa54 e6cc80 f8ecb8")
CHINA = hexes("22304c 3e5a88 8aa4c4 c4d4e6 e6eef6 ffffff") # keramik putih bergaris biru
CLAY = hexes("2a120c 562618 844028 aa5c3c cc805a ecb490")
STONE = hexes("22262e 3c424e 5a626f 7c8592 a2abb6 ccd4dc")
MUSHROOM = hexes("38241a 60402c 8c6446 b48a66 d8b894 f2e0c8")
GARLIC = hexes("5a4a50 948088 c8b8b8 e6dcd6 f6f0ea ffffff")
ANT = hexes("2c080c 5e1218 8f1c22 b83430 e06a4c ffb890")
TOAD = hexes("28301a 4a5a2a 6e8440 94aa5a bcce84 e2eebc")
JELLY = hexes("0e3058 1a5a96 2f8fd0 5cbcf0 a0e2ff e8fbff")
ASH = hexes("0c0a0c 1c181a 302a2c 463e3e 605654 847872")

# ---- Potongan yang dipakai banyak masakan. Angka = palet utama, a-f = palet kedua ----
EGG = ([".55.", "5cd5", "5bc4", ".44."], RICE, YOLK)
FRIED_EGG = ["..555..", ".55dd5.", "55dee44", "545cd44", ".54444."], RICE, YOLK
CHUNK = [".55.", "5443", "4332", ".22."], COOKED, None
BALL = [".55.", "5443", "4332", ".32."], COOKED, None
CHILI_BIT = ["5.", "43", ".2"], CHILI, None
SLICE = ["45", "23"], CHILI, None
HERB = [".5", "43"], LEAF, None
SPRIG = ["5.5", ".4.", "3.2"], LEAF, None
MUSH = [".555.", "54443", "..5..", "..4.."], MUSHROOM, None
SHEET = ["544", "433", "433", "322"], NORI, None
FISH_BIT = [".554", "5a43", "4332"], SALMON, RICE
CARROT_BIT = ["54", "43"], CARROT, None
CLAW = ["5.5..", "44.5.", "34445", ".2333"], CRAB, None
DRUM = ["..55.", ".5443", ".4433", "e332.", "fe..."], CRUST, BONE


def bowl(fill, bits=(), body=WOOD, steam=True):
	"""Mangkuk dari samping; isinya menggunung melewati bibir."""
	a = Art(16)
	if steam:
		for x, y, t in ((5, 0, 5), (6, 1, 4), (5, 2, 3), (10, 1, 5), (9, 2, 4)):
			a.put(x, y, RICE, t)
	a.text(1, 5, ["..555555555.", ".54444444433", "544433444333", ".43333333322"], {str(i): (fill, i, False) for i in range(6)})
	for bit, x, y in bits:
		stamp(a, bit, x, y)
	a.text(1, 8, ["5..........4", "554444444433", "444433333332", ".4433333322.", ".3333333222.", "..22222222..", "...111111..."], {str(i): (body, i, False) for i in range(6)})
	return a


def plate(bits, body=CHINA):
	a = Art(16)
	a.text(1, 10, [".555555555555.", "55444444444443", ".433333333332.", "...2222222..."], {str(i): (body, i, False) for i in range(6)})
	for bit, x, y in bits:
		stamp(a, bit, x, y)
	return a


def leaf(bits):
	"""Alas daun pisang."""
	a = Art(16)
	a.text(0, 10, ["..5555555555544.", ".544444544445443", "54434443444344332", ".3332333233323322", "...22222222222.."], {str(i): (LEAF, i, False) for i in range(6)})
	for bit, x, y in bits:
		stamp(a, bit, x, y)
	return a


def basket(bits):
	"""Kukusan bambu terbuka."""
	a = Art(16)
	for x, y, t in ((4, 0, 5), (5, 1, 4), (10, 0, 5), (9, 1, 4)):
		a.put(x, y, RICE, t)
	a.text(1, 7, [".555555555554.", "54444444444443", "53a43a43a43a42", "44a33a33a33a32", "55555555555443", "43333333333322", ".222222222221."], {**{str(i): (BAMBOO, i, False) for i in range(6)}, "a": (BAMBOO, 1, False)})
	for bit, x, y in bits:
		stamp(a, bit, x, y)
	return a


def stamp(a, bit, x, y):
	rows, main, second = bit
	a.text(x, y, rows, {**{str(i): (main, i, False) for i in range(6)}, **({c: (second, i, False) for i, c in enumerate("abcdef")} if second else {})})


def one(rows, main, second=None, x=1, y=1, third=None):
	"""Satu gambar utuh; u-z = palet ketiga."""
	a = Art(16)
	stamp(a, (rows, main, second), x, y)
	if third:
		a.text(x, y, rows, {c: (third, i, False) for i, c in enumerate("uvwxyz")})
	return a


MOUND = ["....5554....", "..55445443..", ".5445444543.", "544454434443", "444344543433"]
HILL = lambda pal: (MOUND, pal, None)
NOODLES = ["..5.55.55...", ".5454544543.", "544353443433"], CREAM, None

DISHES = {
	"fried_rice": lambda: plate([(HILL(BROTH), 2, 5), (FRIED_EGG, 4, 2), (SLICE, 3, 7), (HERB, 11, 6), (HERB, 7, 8), (CARROT_BIT, 9, 8)]),
	"chicken_satay": lambda: one([".........55.fe", "........5443e.", ".......5443d..", "..55..fe432...", ".5443fe.55....", ".443eb.5443.fe", "..32c55443.ed.", "...e5443325e..", "..d544335543..", "...3332.5443..", "..55.d5.443...", ".5443.4332....", ".4433d........", "dc22.........."], CRUST, WOOD),
	"rendang": lambda: leaf([((["..5554..", ".544433.", "54434332", "44332321", ".332211."], COOKED, None), 2, 3), ((["..555.", ".54443", "544332", "433221", ".2221."], COOKED, None), 8, 5), ((["...", "54.", "321"], COOKED, None), 5, 8), (CHILI_BIT, 6, 2), (SPRIG, 11, 3), (SLICE, 4, 7)]),
	"chicken_soto": lambda: bowl(YOLK, [(EGG, 2, 3), ((["555.", "4443", ".332"], CRUST, None), 7, 4), (HERB, 6, 6), (HERB, 11, 5), (SPRIG, 10, 3)], CHINA),
	"meat_bun": lambda: basket([((["..5555..", ".554544.", "55454443", "54444433", ".443332."], RICE, None), 0, 3), ((["..5555..", ".554aa4.", "554abba3", "544aab33", ".443332."], RICE, COOKED), 8, 3)]),
	"siomay": lambda: basket([((["5.4.3", "4aba3", "54433", ".332."], YOLK, SALMON), x, y) for x, y in ((1, 4), (6, 3), (11, 4))]),
	"steamed_fish": lambda: leaf([((["....5555......", "..5544444...55", ".554443443.543", "5a544434334432", "554344343323.2", ".443333332..22", "...22222......"], STEEL, ASH), 1, 4), (SLICE, 5, 3), (SPRIG, 8, 2), (SLICE, 4, 10), (SLICE, 10, 10)]),
	"onigiri": lambda: one(["......55......", ".....5544.....", "....554443....", "....544443....", "...55444443...", "...54444443...", "..5544444433..", "..54444544433.", ".5544efffd4433", ".544edddccc433", "55444dcccb4433", "54444ccccb4333", ".44333cbbb332.", "..2222bbb222.."], RICE, NORI),
	"sushi": lambda: plate([((["ffeeed", "edcdcc", "555554", "444433"], RICE, SALMON), 1, 6), ((["ffeeed", "edcdcc", "555554", "444433"], RICE, SALMON), 8, 7), ((["dcccb", "d555b", "c5z5b", "c545a", "bbbaa"], RICE, NORI), 5, 1), ((["45", "34"], SALMON, None), 7, 3)]),
	"ramen": lambda: bowl(BROTH, [(NOODLES, 2, 5), (EGG, 1, 3), (SHEET, 10, 1), ((["5a5.", "a5a4", ".a43"], RAW, RICE), 6, 3), (HERB, 5, 7), (HERB, 10, 6)], CLAY, False),
	"spicy_soup": lambda: bowl(RED, [(CHUNK, 2, 4), (CHUNK, 9, 5), (CHILI_BIT, 6, 3), (CHILI_BIT, 8, 5), (HERB, 5, 6)], CLAY),
	"mushroom_porridge": lambda: bowl(RICE, [(MUSH, 2, 3), (MUSH, 8, 4), (HERB, 6, 6)]),
	"seafood_stew": lambda: bowl(SALMON, [(CLAW, 8, 2), (FISH_BIT, 2, 4), (HERB, 6, 5), (SHEET, 6, 3)], CHINA, False),
	"fish_fry": lambda: plate([((["..55555...", ".5454544.5", "545454443.", "4543443323", ".3322222.."], CRUST, None), 2, 2), ((["5..5.5", "4545.4", "343434", "232323"], YOLK, None), 2, 7), ((["5.5.5", "44543", "34333"], YOLK, None), 7, 8), ((["554", "443", "32."], GREEN, None), 12, 7)]),
	"omelette": lambda: plate([((["....55554...", "..555544443.", ".55e4544a433", "554444b44433", "5444a4443332", ".33333333322"], YOLK, LEAF), 2, 5), (SLICE, 6, 7), ((["cba"], CHILI, CHILI), 6, 6)]),
	"pumpkin_curry": lambda: bowl(YOLK, [((["..5.5.4..", ".5454543.", "544343332"], CARROT, None), 1, 4), (CHILI_BIT, 10, 3), (HERB, 6, 7)], hexes("5a2208 9a400c d46a16 f08a28 ffb450 ffe0a0"), True),
	"honey_roast": lambda: plate([((["...555554....", ".5544d44443..", "544e44d444332", "54443444d4332", "4d43443443322", "443334333322.", ".22222222...."], COOKED, YOLK), 1, 3), ((["fe", "ef"], BONE, BONE), 13, 3), (SPRIG, 1, 8), (CARROT_BIT, 11, 9)]),
	"layer_cake": lambda: one(["..............", "..............", "....55555555..", "...5555555544.", "..55555555443.", ".555555554433.", ".eeeeeeeed433.", ".44444444cc33.", ".zzzzzzzzc4x2.", ".ccccccccbxx..", ".444444443xc..", ".yyyyyyyy2c...", ".cccccccca....", ".............."], PURPLE, GREEN, 1, 1, RICE),
	"herbal_tonic": lambda: one([".....dcb......", ".....dcb......", "....54443.....", ".....543......", ".....543......", "....54443.....", "...5yyyyw3....", "..5zyyyxxw3...", "..5zyyxxxw3...", "..5zyyxxxw3...", "..5yyxxxww3...", "..5yxxxwww3...", "...4xwwww3....", "....33333....."], FROST, WOOD, 1, 1, YOLK),
	"ant_crackers": lambda: plate([((["...55554...", ".554e54443.", "554dd45e443", "54e444dd433", "544454de433", "43dd4443332", ".3334433322"], CRUST, ANT), 1, 2), ((["..555..", ".5e4443", "54dd433", ".333322"], CRUST, ANT), 8, 6)]),
	"chili_crab": lambda: plate([((["55.........54", "5.4.......5.3", "44.55555554.3", ".4544544443.2", "..5a5444a43..", ".54444444432.", "4.443443332.3", "3.2.3.2.3.2.2"], CRAB, ASH), 1, 2), (SLICE, 5, 6), (HERB, 9, 7), ((["4554", "3443"], RED, None), 3, 9), ((["455", "334"], RED, None), 9, 9)]),
	"toad_fry": lambda: plate([((["5.4........", ".543.......", "..5444.....", "...54443...", "....544433.", ".....44332.", "......222.."], CRUST, None), 1, 2), ((["........5.4", ".......543.", ".....5544..", "...554443..", "..544433...", "..44332....", "...22......"], CRUST, None), 3, 4), (SLICE, 4, 8), (SPRIG, 11, 7)]),
	"ember_soup": lambda: bowl(LAVA + [LAVA[-1]], [((["..5..", ".554.", "55443", "54432"], LAVA + [LAVA[-1]], None), 3, 3), (CHUNK, 8, 4), (CHILI_BIT, 11, 4), ((["5", "4"], LAVA + [LAVA[-1]], None), 7, 1)], ASH, False),
	"azure_pudding": lambda: plate([((["...ffe...", "..feeed..", "..55554..", ".5454443.", ".5444433.", "554443433", "544444332", ".3333332."], JELLY, YOLK), 3, 2), ((["54", "43"], CHILI, None), 7, 1), (HERB, 9, 1)]),
	"lamb_gulai": lambda: bowl(BROTH, [((["....fe", "..55ef", ".5443.", "54432.", "4332.."], COOKED, BONE), 6, 1), (CHUNK, 2, 4), (CHILI_BIT, 5, 4), (SPRIG, 11, 5)], CLAY, False),
	"horn_roast": lambda: plate([((["..55554....", ".5444443...", "544354443..", "5443444332.", "43344333322", ".3322222322"], COOKED, None), 1, 4), ((["..5", ".54", "543", "43."], AZURE, None), 10, 1), ((["fe.", "ede"], BONE, BONE), 12, 8), (SPRIG, 2, 8), (CARROT_BIT, 9, 9)]),
	"gado_gado": lambda: plate([((["5.45.4.5.4", "4543545343", "3434343432"], GREEN, None), 2, 5), (EGG, 1, 5), (EGG, 10, 5), ((["554.", "5443", "4332"], YOLK, None), 6, 3), (CARROT_BIT, 5, 8), (CARROT_BIT, 9, 8), ((["455554", ".34.3."], BROTH, None), 5, 6)], WOOD),
	"perkedel": lambda: plate([((["..5554..", ".544d43.", "54d44433", "4444d332", ".33332.."], CRUST, LEAF), x, y) for x, y in ((0, 6), (7, 6), (4, 2))]),
	"martabak": lambda: one(["..............", "..............", "..............", "...555555555..", "..5444544454..", ".54454444543..", "555555555553..", "5ecedcebcde32.", "4cdbecdceca322", "ebcdcedbdcb32.", "4dcebcdecda32.", "3cbdcecbdcb2..", ".33333333332..", ".............."], CRUST, YOLK) ,
	"bakso": lambda: bowl(BROTH, [(BALL, 1, 4), (BALL, 8, 5), ((["..555..", ".54443.", "5444332", "4433322", ".33222."], COOKED, None), 4, 2), (HERB, 11, 4), (HERB, 5, 7)], CHINA, False),
	"tumpeng": lambda: leaf([((["......e.....", ".....dd.....", ".....54.....", "....5543....", "....5443....", "...554443...", "...544443...", "..55444433..", "..54444433..", ".5544444433.", ".4444443333."], YOLK, CHILI), 2, 0), (EGG, 0, 8), (DRUM, 10, 7), (CHILI_BIT, 4, 9), (CARROT_BIT, 7, 10), (HERB, 5, 11), (HERB, 9, 11)]),
}
# Masakan Rumahan: satu gambar per sifat bahan, urutannya sama dengan FoodTag
HOME = [lambda: plate([(HILL(COOKED), 2, 5), (CHUNK, 3, 3), (CHUNK, 8, 4), (HERB, 7, 5)], WOOD), lambda: plate([(HILL(RED), 2, 5), (CHILI_BIT, 5, 3), (CHILI_BIT, 9, 4), (SLICE, 4, 7), (HERB, 7, 7)], WOOD),
	lambda: bowl(JELLY, [(HERB, 4, 5), ((["55", "43"], RICE, None), 8, 5)], WOOD, False), lambda: plate([(HILL(CREAM), 2, 5), (CARROT_BIT, 5, 7), (HERB, 9, 6), ((["54", "33"], YOLK, None), 7, 4)], WOOD),
	lambda: plate([(HILL(GREEN), 2, 5), (MUSH, 3, 2), (SPRIG, 9, 3)], WOOD)]

ITEMS = {
	"chili": lambda: one(["..........zy..", ".........zy...", "........yx....", ".......5544...", "......55444...", "......54443...", ".....554433...", ".....54443....", "....554433....", "...554433.....", "..554433......", ".55433........", "5432..........", "32............"], CHILI, None, 1, 1, LEAF),
	"garlic": lambda: one([".......5......", "......54......", "......53......", ".....554......", ".....543......", "....55433.....", "...5545433....", "..55445443a...", ".55444544433..", ".54445454433..", ".54445454432..", ".44444443332..", "..443433322...", "....a2a2......"], GARLIC, PURPLE),
	"rice": lambda: one(["..........55..", "....55...5543.", "...5543..543..", "...543.5..3...", "....3.5543....", ".55...543..5..", "5543...3..5543", ".43..55...543.", "....5543...3..", ".5..543..55...", "5543.3..5543..", "543.....543...", ".3..5....3....", "...554........"], RICE),
	"salt": lambda: one(["..............", "..............", "......5.......", ".....554......", "....55543.....", "...5554443....", "..555544443...", "..554454443...", ".55454444433..", ".54445444433..", "5544444443333.", "dccccccccccccb", ".cbbbbbbbbbba.", "..aaaaaaaaaa.."], RICE, WOOD),
	"crab_meat": lambda: one(["...55....55...", "..544...5443..", ".5443...44.33.", ".444.....4.33.", ".4443...4433..", "..44433443....", "...ffeffed....", "...fefeedc....", "..ffeefedcb...", "..feefeddcb...", "..efeeddccb...", "...eddcccb....", "....dccbb.....", ".............."], CRAB, RAW),
	"toad_leg": lambda: one(["..........5.5.", ".........5454.", "..........443.", ".........543..", "....555.543...", "..5544443.....", ".55444433.....", ".54443433.....", "554434332.....", "54444332......", "eed4332.......", "fedc22........", ".edc..........", ".............."], TOAD, RAW),
	"cooking_knife": lambda: one(["............55", "...........554", "..........5543", ".........5543.", "........55433.", ".......55433..", "......554433..", ".....554433...", "....554433....", "....54433.....", "...ed33.......", "..edc.........", ".edc..........", "dcb..........."], STEEL, WOOD),
	"cutting_board": lambda: one(["....5554......", "....5a43......", "....5443......", "55555555555554", "54434443444342", "54434423444342", "54434443444342", "54334443442342", "54434443444342", "54434433444342", "54424443444342", "54434443443342", "54434443444342", "42222222222222"], hexes("3a2010 6a3e1e 9a6430 c08a4a dcae6e f2d29a"), ASH),
	"wok": lambda: one([".............d", "............dc", "...........dc.", "..........dc..", "...555555dc...", ".5533333344...", "55322222233...", "533211111333..", "532111112233..", "532111122233..", ".4322222233...", ".44332222332..", "..443333322...", "....22222....."], IRON, WOOD),
	"steamer": lambda: one(["......dd......", "...55555554...", ".555a5a5a5443.", "555a5a5a544433", ".444444433332.", "eeeeeeeeeeeeed", "ecbdcbdcbdcbdc", "dcbccbccbccbcb", "eeeeeeeeeeeedd", "ecbdcbdcbdcbdc", "dcbccbccbccbcb", "ddddddddddddcc", ".bbbbbbbbbbbb.", ".............."], BAMBOO, BAMBOO),
	"mortar": lambda: one([".........ff...", ".........fed..", "........fed...", "........ed....", ".......fed....", "555555feed5554", "54333ffed33343", ".5444eed44433.", ".54444444433..", "..5444444332..", "..544443332...", "...5443332....", "..554444332...", "..22222222...."], STONE, WOOD),
	"burnt_dish": lambda: plate([(HILL(ASH), 2, 5), ((["..5..", ".4.4.", "..5..", ".4..."], STONE, None), 5, 0), ((["54", "3."], LAVA + [LAVA[-1]], None), 5, 7), ((["4"], LAVA, None), 10, 6)], WOOD),
}


def icons():
	for name, make in {**DISHES, **ITEMS}.items():
		icon(name, make())
	for i, make in enumerate(HOME):
		icon("home_dish" + (f"_{i}" if i else ""), make())
	model = ASSETS / "models/item/home_dish.json"
	write(model, {"parent": "minecraft:item/generated", "textures": {"layer0": "mineadd:item/home_dish"},
		"overrides": [{"predicate": {"custom_model_data": i}, "model": f"mineadd:item/home_dish_{i}"} for i in range(1, len(HOME))]})
	# Api kecil untuk pengatur panas di layar
	rows = ["....5....", "....54...", "...554...", "..5544.4.", "..54434..", ".5544443.", ".5443443.", "554335443", "543355343", "543555343", ".4355533.", "..33333.."]
	for name, pal in (("flame", LAVA + [LAVA[-1]]), ("flame_off", hexes("0b0c12 14161f 1c1f2b 262a39 343a4d 3e4560"))):
		im = Image.new("RGBA", (9, 12))
		for y, row in enumerate(rows):
			for x, ch in enumerate(row):
				if ch != ".":
					im.putpixel((x, y), pal[int(ch) if name == "flame_off" else {"5": 4, "4": 3, "3": 2}[ch] if y < 7 or x in (0, 1, 7, 8) else {"5": 5, "4": 3, "3": 3}[ch]])
		path = ASSETS / f"textures/gui/sprites/kitchen/{name}.png"
		path.parent.mkdir(parents=True, exist_ok=True)
		im.save(path)


# ---- Tanaman ----


def crops():
	def stem(t, x, top, pal=LEAF, sway=0):
		for y in range(top, 16):
			t.put(x + (sway if y < top + 3 else 0), y, pal[3 if (x + y) % 3 else 2])
	for stage in range(4):
		tall = (4, 7, 11, 14)[stage]
		chili, garlic, rice = Tile(501), Tile(502), Tile(503)
		for i, x in enumerate((3, 8, 12)):
			top = 16 - tall + (i * 2) % 3
			stem(chili, x, top)
			for k, y in enumerate(range(top, 15, 3)):
				side = 1 if (k + i) % 2 else -1
				for dx, dy, c in ((1, 0, 4), (2, 0, 4), (2, 1, 3), (3, 1, 2)):
					chili.put(x + side * dx, y + dy, LEAF[c])
				if stage == 3 and k % 2 == 0 or stage == 2 and k == 1:
					for dy, c in enumerate((4, 3, 2) if stage == 3 else (3, 2)):
						chili.put(x - side, y + 1 + dy, (CHILI if stage == 3 else GREEN)[c])
		for i, x in enumerate((2, 6, 10, 14)):
			top = 16 - tall + i * 3 % 4 + (1 if stage else 0)
			for y in range(top, 16):
				lean = (1 if i % 2 else -1) if y < top + tall // 3 else 0
				garlic.put(x + lean, y, GREEN[4 if y < top + 2 else 3 if (y + i) % 3 else 2])
			garlic.put(x + (1 if i % 2 else -1), 16 - tall // 2, GREEN[4])
			if stage >= 2:
				for dx, dy, c in ((0, 0, 4), (-1, 1, 5), (0, 1, 4), (1, 1, 3), (-1, 2, 4), (0, 2, 3), (1, 2, 2)):
					if stage == 3 or dy:
						garlic.put(x + dx, 13 + dy, GARLIC[c])
		for i, x in enumerate((1, 4, 7, 10, 13)):
			top = 16 - tall + i * 2 % 3
			pal = BAMBOO if stage == 3 else GREEN
			stem(rice, x, top, pal)
			rice.put(x + 1, top + 3, pal[4])
			if stage >= 2:
				for k in range(5):
					rice.put(x + 1 + (k > 1), top - 1 + k, (YOLK if stage == 3 else GREEN)[5 if k % 2 else 4])
					if stage == 3:
						rice.put(x + 2 + (k > 1), top + k, YOLK[3])
		for name, t in (("chili", chili), ("garlic", garlic), ("rice", rice)):
			save(f"{name}_crop_{stage}", t)
			write(ASSETS / f"models/block/{name}_crop_{stage}.json", {"parent": "minecraft:block/crop", "textures": {"crop": tex(f"{name}_crop_{stage}")}})
	for name in ("chili", "garlic", "rice"):
		write(ASSETS / f"blockstates/{name}_crop.json", {"variants": {f"age={age}": {"model": tex(f"{name}_crop_{stage}")} for age, stage in enumerate((0, 0, 1, 1, 2, 2, 2, 3))}})
		write(DATA / f"mineadd/loot_table/blocks/{name}_crop.json", {"type": "minecraft:block", "functions": [{"function": "minecraft:explosion_decay"}], "pools": [
			{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"mineadd:{name}"}]},
			{"rolls": 1, "conditions": [{"condition": "minecraft:block_state_property", "block": f"mineadd:{name}_crop", "properties": {"age": "7"}}], "entries": [{"type": "minecraft:item", "name": f"mineadd:{name}",
				"functions": [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:binomial_with_bonus_count", "parameters": {"extra": 3, "probability": .5714286}}]}]}]})


# ---- Blok ----


def box(a, b, t, faces="north south east west up down", rot=None, shade=True, at=(0, 0)):
	"""Kotak dengan UV menurut ukurannya, mulai dari titik at; bisa lebih tinggi dari satu blok."""
	x, y, z = (q - p for p, q in zip(a, b))
	size = {"north": (x, y), "south": (x, y), "east": (z, y), "west": (z, y), "up": (x, z), "down": (x, z)}
	e = {"from": a, "to": b, "faces": {f: {"uv": [at[0], at[1], min(16, at[0] + size[f][0]), min(16, at[1] + size[f][1])], "texture": "#" + t} for f in faces.split()}}
	if rot:
		e["rotation"] = dict(zip(("angle", "axis", "origin"), rot))
	return e if shade else {**e, "shade": False}


def station():
	wood = hexes("24150e 4a2e1c 6e4628 8e6038 ae7e4c cfa26c")
	t = Tile(401, wood[1])
	for y in range(16):
		for x in range(16):
			t.put(x, y, wood[1 if y % 4 == 3 else 4 if y % 4 == 0 else 3 if (x * 5 + y * 3) % 11 else 2])
	for x, y in ((5, 1), (12, 5), (3, 10), (10, 14)):
		t.put(x, y, wood[1])
	save("kitchen_wood", t)
	t = Tile(402)
	for x in range(16):
		for y in range(16):
			t.put(x, y, wood[max(1, 4 - x % 4 + (y * 7 + x) % 9 // 8)])
	save("kitchen_post", t)
	save("kitchen_stone", Tile(403).bricks(STONE, ((0, 0), (4, 4), (8, 0), (12, 4)), 4, 8))
	save("kitchen_steel", Tile(404, STEEL[0]).slab(0, 0, 16, 16, STEEL, 4))
	weave = Tile(405, BAMBOO[1])
	for x in range(16):
		for y in range(16):
			weave.put(x, y, BAMBOO[5 if y % 4 == 0 else 1 if y % 4 == 3 else 4 if (x // 2 + y // 4) % 2 else 2])
	save("kitchen_bamboo", weave)
	board = Tile(406)
	for x in range(16):
		for y in range(16):
			board.put(x, y, hexes("9a6430 c08a4a dcae6e")[0 if x % 5 == 4 else 1 if (x + y * 3) % 7 else 2])
	save("kitchen_board", board)
	strip = Image.new("RGBA", (16, 128))
	for f in range(8):
		t = Tile(407, STONE[0])
		for x in range(16):
			high = 9 + (x * 7 + f * 5) % 6 - abs(x - 8) // 2
			for y in range(16):
				k = 15 - y
				if k < high:
					t.put(x, y, LAVA[4 if k < high * .3 else 3 if k < high * .6 else 2 if k < high * .85 else 1])
		strip.paste(t.image(), (0, f * 16))
	save("kitchen_fire", strip, {"animation": {"frametime": 3}})
	save("kitchen_gold", Tile(408, YOLK[0]).slab(0, 0, 16, 16, YOLK, 4))
	glow = Tile(409)
	for x in range(16):
		for y in range(16):
			glow.put(x, y, JELLY[5 if (x - y) % 8 == 0 else 4 if (x - y) % 8 < 3 else 3 if (x + y) % 6 else 2])
	save("kitchen_crystal", glow)
	textures = {"g": tex("kitchen_gold"), "z": tex("kitchen_crystal"), "w": tex("kitchen_wood"), "p": tex("kitchen_post"), "s": tex("kitchen_stone"), "k": tex("kitchen_steel"), "b": tex("kitchen_bamboo"), "c": tex("kitchen_board"), "i": tex("pot_iron"), "r": tex("pot_rim"),
		"f": tex("kitchen_fire"), "m": tex("smelter_mouth"), "o": tex("pot_boiling"), "particle": tex("kitchen_wood")}

	def body(lit):
		return [box([0, 0, 1], [16, 2, 16], "s"),
			# Tungku batu di kiri (sisi timur), mulutnya menghadap depan
			box([8, 2, 3], [16, 11, 16], "s"), box([8, 2, 1.5], [9.5, 11, 3], "s"), box([14.5, 2, 1.5], [16, 11, 3], "s"), box([9.5, 8, 1.5], [14.5, 11, 3], "s"),
			box([9.5, 2, 2.9], [14.5, 8, 3], "f" if lit else "m", "north", shade=not lit, at=(4, 9 if lit else 4)), *[box([x, 2, 1.7], [x + .7, 8, 2.4], "i") for x in (10.6, 12.7)],
			# Lemari kayu terbuka di kanan
			box([0, 2, 2], [1, 11, 16], "p"), box([1, 2, 14], [8, 11, 16], "w"), box([1, 2, 2], [8, 3, 14], "w"), box([0, 9.5, 1.5], [8, 11, 2.5], "p"),
			# Meja, dengan pelat besi di atas tungku
			box([-.5, 11, .5], [16.5, 13, 16], "w"), box([9, 13, 3], [15, 13.4, 11], "i"),
			# Tiang dan palang gantungan, sendok sayur
			box([0, 13, 13], [1.5, 30, 14.5], "p"), box([14.5, 13, 13], [16, 30, 14.5], "p"), box([-1, 28, 12.8], [17, 30, 14.7], "w"),
			box([7.5, 20, 12.6], [8.1, 28, 13], "k"), box([6.8, 18.5, 11.8], [8.8, 20.5, 13.2], "k")]

	gear = {
		"knife": [box([4.2, 24, 12.4], [5.4, 28, 13], "p"), box([3.6, 18, 12.6], [5.8, 24, 12.9], "k"), box([4.2, 17, 12.6], [5.8, 18, 12.9], "k")],
		"board": [box([1, 13, 2], [7, 13.7, 8], "c"), box([3.4, 13, .9], [4.6, 13.7, 2], "c")],
		"pot": [box([9.5, 13.4, 4], [14.5, 17.5, 9.5], "i", at=(2, 7)), box([9.2, 17, 3.7], [14.8, 17.8, 9.8], "r"), box([10, 17.81, 4.5], [14, 17.82, 9], "o", "up", at=(4, 4)), box([8.4, 15.5, 5.8], [9.5, 16.5, 7.8], "i"), box([14.5, 15.5, 5.8], [15.6, 16.5, 7.8], "i")],
		"wok": [box([9.6, 19, 12.4], [13.6, 25, 13], "i", at=(2, 7)), box([8.6, 20, 12.4], [9.6, 24, 13], "r"), box([13.6, 20, 12.4], [14.6, 24, 13], "r"), box([10.4, 20.5, 11.7], [12.8, 23.5, 12.4], "r"), box([11.2, 25, 12.5], [12, 28, 13], "p")],
		"steamer": [box([1.6, 3, 3.5], [7.4, 5.4, 9.3], "b"), box([1.6, 5.6, 3.5], [7.4, 8, 9.3], "b"), box([1.3, 5.3, 3.2], [7.7, 5.7, 9.6], "p"), box([1.3, 8, 3.2], [7.7, 8.6, 9.6], "b"), box([4, 8.6, 5.9], [5, 9.2, 6.9], "p")],
		"mortar": [box([2, 13, 9], [5, 14, 12], "s"), box([1.6, 14, 8.6], [5.4, 16, 12.4], "s"), box([3, 14.5, 10], [3.9, 18.5, 10.9], "p", rot=(22.5, "z", [3.5, 15, 10.5]))],
	}
	# Hiasan level (Upgrade.java): emas dari level 5, kristal di level 10
	crystal = lambda x, y, z, w, h: [box([x, y, z], [x + w, y + h, z + w], "z", shade=False), box([x + w / 4, y + h, z + w / 4], [x + w * 3 / 4, y + h + w / 2, z + w * 3 / 4], "z", shade=False)]
	trim = {
		"gold": [box([-.7, 11.6, .3], [16.7, 12.4, 1], "g"), box([-.8, 11.6, .3], [-.4, 12.4, 16], "g"), box([16.4, 11.6, .3], [16.8, 12.4, 16], "g"),
			*[box([x, y, 12.8], [x + 1.9, y + 1, 14.7], "g") for x in (-.2, 14.3) for y in (13, 26.6)], box([-1.4, 27.8, 12.6], [-.6, 30.2, 14.9], "g"), box([16.6, 27.8, 12.6], [17.4, 30.2, 14.9], "g"),
			# Lentera kecil di ujung palang
			box([15.6, 26, 10.6], [16.2, 28.4, 11.2], "g"), box([15.6, 28.2, 10.6], [16.2, 28.8, 13], "g"), box([14.9, 25.4, 9.9], [16.9, 26, 11.9], "g"), box([15.1, 23, 10.1], [16.7, 25.4, 11.7], "f", shade=False, at=(5, 11)), box([14.9, 22.5, 9.9], [16.9, 23, 11.9], "g")],
		"crystal": [*crystal(-.1, 30, 13, 1.6, 1.2), *crystal(14.5, 30, 13, 1.6, 1.2), *crystal(6.5, 27.2, 12, 3, 3.3), box([6, 26.8, 11.8], [10, 27.6, 15.2], "g"), # tinggi model paling jauh 32
			box([15.9, 4, 6], [16.3, 9, 11], "z", "north south east up down", shade=False), box([15.9, 3.4, 5.4], [16.2, 9.6, 11.6], "g"), box([-.2, 4, 6], [.1, 9, 11], "z", "north south west up down", shade=False), box([-.1, 3.4, 5.4], [.2, 9.6, 11.6], "g"),
			box([9.6, 8.7, 1.2], [14.4, 9.9, 1.6], "z", shade=False)],
	}
	used = lambda elements: {k: v for k, v in textures.items() if k == "particle" or any(f["texture"] == "#" + k for e in elements for f in e["faces"].values())}
	model = lambda name, elements, **more: write(ASSETS / f"models/{name}.json", {"parent": "minecraft:block/block", "textures": used(elements), "elements": elements, **more})
	model("block/cooking_station", body(False))
	model("block/cooking_station_lit", body(True))
	for name, elements in gear.items():
		model(f"block/cooking_station_{name}", elements)
	for name, elements in trim.items():
		model(f"block/cooking_station_{name}", elements)
	# Di tas: lengkap dengan semua alatnya, dikecilkan karena tingginya hampir dua blok
	small = lambda rotation, scale, move: {"rotation": rotation, "translation": move, "scale": [scale] * 3}
	model("item/cooking_station", body(True) + [e for elements in gear.values() for e in elements], display={"gui": small([30, 225, 0], .44, [0, -2.6, 0]), "ground": small([0, 0, 0], .22, [0, 2, 0]),
		"fixed": small([0, 180, 0], .42, [0, -3, 0]), "thirdperson_righthand": small([75, 45, 0], .3, [0, 1.5, 0]), "firstperson_righthand": small([0, 45, 0], .32, [0, 0, 0]), "firstperson_lefthand": small([0, 225, 0], .32, [0, 0, 0])})
	parts = []
	for i, side in enumerate(("north", "east", "south", "west")):
		turn = {"y": i * 90} if i else {}
		for lit in ("false", "true"):
			parts.append({"when": {"facing": side, "lit": lit}, "apply": {"model": tex("cooking_station" + ("_lit" if lit == "true" else "")), **turn}})
		for name in gear:
			parts.append({"when": {"facing": side, name: "true"}, "apply": {"model": tex(f"cooking_station_{name}"), **turn}})
		for name, look in (("gold", "1|2"), ("crystal", "2")):
			parts.append({"when": {"facing": side, "look": look}, "apply": {"model": tex(f"cooking_station_{name}"), **turn}})
	write(ASSETS / "blockstates/cooking_station.json", {"multipart": parts})
	write(DATA / "mineadd/loot_table/blocks/cooking_station.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "mineadd:cooking_station",
		"functions": [{"function": "minecraft:copy_components", "source": "block_entity", "include": ["minecraft:custom_name", "mineadd:station_level"]}]}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


# ---- Resep ----
MC = lambda *names: [f"minecraft:{n}" for n in names]
M = lambda *names: [f"mineadd:{n}" for n in names]
ORC, RABBIT, CHICKEN = M("orc_meat", "orc_steak"), MC("rabbit", "cooked_rabbit"), MC("chicken", "cooked_chicken")
BEEF, PORK, LAMB = MC("beef", "cooked_beef"), MC("porkchop", "cooked_porkchop"), MC("mutton", "cooked_mutton")
COD, FISH = MC("cod", "cooked_cod"), MC("salmon", "cooked_salmon")
BOWL, EGGS, WHEAT, KELP, SUGAR = "minecraft:bowl", "minecraft:egg", "minecraft:wheat", "minecraft:dried_kelp", "minecraft:sugar"
CH, GA, RI, SA = M("chili", "garlic", "rice", "salt")
# nama: (bahan, alat, panas 1-8, detik, jumlah)
RECIPES = {
	"onigiri": ([RI, KELP, SA], "pot", 3, 8, 2),
	"perkedel": (["minecraft:potato", EGGS, GA], "wok mortar", 5, 9, 2),
	"omelette": ([EGGS, "minecraft:brown_mushroom", CH], "wok", 4, 8, 1),
	"chicken_satay": ([CHICKEN, "minecraft:stick", GA], "knife", 6, 9, 2),
	"layer_cake": ([RI, SUGAR, "minecraft:cocoa_beans"], "steamer mortar", 4, 12, 2),
	"ant_crackers": ([M("ant_carapace")[0], RI, SA], "wok mortar", 7, 9, 2),
	"toad_fry": ([M("toad_leg")[0], GA, SA], "knife wok", 6, 10, 1),
	"herbal_tonic": (["minecraft:honey_bottle", "minecraft:sweet_berries", GA], "pot mortar", 2, 12, 1),
	"azure_pudding": ([M("azure_shard")[0], EGGS, SUGAR], "steamer mortar", 3, 10, 2),
	"mushroom_porridge": ([RI, "minecraft:brown_mushroom", SA, BOWL], "pot", 3, 11, 1),
	"steamed_fish": ([FISH, GA, CH, SA], "knife steamer", 5, 11, 1),
	"sushi": ([RI, FISH, KELP, SUGAR], "knife board pot", 2, 10, 2),
	"meat_bun": ([WHEAT, WHEAT, PORK, SUGAR], "board steamer", 5, 12, 2),
	"siomay": ([WHEAT, COD, GA, EGGS], "knife steamer", 4, 11, 2),
	"fish_fry": ([COD, "minecraft:potato", WHEAT, SA], "knife wok", 7, 10, 1),
	"honey_roast": ([PORK, "minecraft:honey_bottle", GA, SA], "knife wok", 4, 14, 1),
	"horn_roast": ([RABBIT, M("glow_horn")[0], SA, "minecraft:carrot"], "knife wok", 6, 14, 1),
	"rendang": ([BEEF, CH, GA, SUGAR], "pot mortar", 2, 20, 1),
	"fried_rice": ([RI, EGGS, CH, GA], "wok", 7, 9, 1),
	"martabak": ([WHEAT, EGGS, EGGS, BEEF, GA], "knife board wok", 6, 11, 1),
	"spicy_soup": ([BEEF, CH, CH, GA, BOWL], "pot", 6, 11, 1),
	"chicken_soto": ([CHICKEN, GA, RI, EGGS, BOWL], "pot mortar", 5, 13, 1),
	"bakso": ([BEEF, WHEAT, GA, SA, BOWL], "pot mortar", 5, 13, 1),
	"pumpkin_curry": (["minecraft:pumpkin", CH, GA, RI, BOWL], "knife pot", 4, 13, 1),
	"lamb_gulai": ([LAMB, CH, GA, "minecraft:carrot", BOWL], "knife pot mortar", 4, 15, 1),
	"ember_soup": ([BEEF, M("ember_core")[0], CH, SA, BOWL], "pot", 7, 13, 1),
	"seafood_stew": ([COD, FISH, "minecraft:kelp", CH, BOWL], "knife pot", 5, 14, 1),
	"chili_crab": ([M("crab_meat")[0], CH, CH, GA, SUGAR], "wok mortar", 6, 13, 1),
	"gado_gado": (["minecraft:potato", "minecraft:carrot", EGGS, CH, "minecraft:beetroot"], "board pot mortar", 3, 11, 1),
	"ramen": ([WHEAT, WHEAT, PORK, EGGS, KELP, BOWL], "knife board pot", 6, 14, 1),
	"tumpeng": ([RI, RI, CHICKEN, EGGS, CH, GA, "minecraft:carrot", "minecraft:golden_carrot"], "knife board wok steamer", 5, 24, 1),
	# Masakan lama, sekarang bisa bermutu lebih tinggi. Resep meja kerja dan pancinya tetap ada.
	"orc_skewer": ([ORC, "minecraft:stick", "minecraft:stick"], "knife", 6, 9, 2),
	"orc_stew": ([ORC, "minecraft:carrot", "minecraft:potato", BOWL], "knife pot", 4, 13, 1),
	"orc_katsu": ([ORC, WHEAT, EGGS], "board wok", 6, 11, 1),
	"orc_burger": ([ORC, "minecraft:bread", KELP], "knife wok", 5, 11, 1),
	"rabbit_soup": ([RABBIT, M("azure_shard")[0], "minecraft:brown_mushroom", BOWL], "knife pot", 4, 13, 1),
	"orc_curry": ([ORC, "minecraft:carrot", "minecraft:potato", "minecraft:blaze_powder", BOWL], "knife pot mortar", 5, 14, 1),
	"cave_soup": (["minecraft:brown_mushroom", "minecraft:red_mushroom", M("venom_fang")[0], BOWL], "pot mortar", 3, 13, 1),
	"hero_feast": ([ORC, RABBIT, "minecraft:golden_carrot", MC("potato", "baked_potato"), BOWL], "knife board pot", 5, 18, 1),
}
FOOD = {
	"protein": [*ORC, *RABBIT, *CHICKEN, *BEEF, *PORK, *LAMB, *COD, *FISH, *MC("tropical_fish", "egg"), *M("crab_meat", "toad_leg")],
	"spice": [CH, GA, SA, SUGAR, *MC("blaze_powder", "cocoa_beans")],
	"liquid": [*MC("honey_bottle", "milk_bucket", "melon_slice", "snowball", "kelp", "sea_pickle")],
	"carb": [RI, WHEAT, *MC("potato", "baked_potato", "bread", "carrot", "beetroot", "pumpkin")],
	"herb": [GA, KELP, *MC("brown_mushroom", "sweet_berries", "glow_berries", "apple", "golden_carrot", "glistering_melon_slice")],
}
TOOLS = {"knife": ["cooking_knife", "goblin_knife"], "board": ["cutting_board"], "pot": ["cooking_pot"], "wok": ["wok"], "steamer": ["steamer"], "mortar": ["mortar"]}


def recipes():
	some = lambda n: [{"item": k} for k in n] if isinstance(n, list) else {"item": n}
	for name, (parts, tools, heat, seconds, count) in RECIPES.items():
		write(DATA / f"mineadd/recipe/station_{name}.json", {"type": "mineadd:cooking_station", "ingredients": [some(p) for p in parts], "tools": tools.split(), "result": {"id": f"mineadd:{name}", "count": count},
			"heat": heat, "time": seconds * 20})
	made = {
		"cooking_station": (["SIS", "PFP", "BBB"], {"S": {"item": "minecraft:stick"}, "I": {"item": "minecraft:iron_ingot"}, "P": {"tag": "minecraft:planks"}, "F": {"item": "minecraft:furnace"}, "B": {"item": "minecraft:stone_bricks"}}),
		"cooking_knife": (["I", "S"], {"I": {"item": "minecraft:iron_ingot"}, "S": {"item": "minecraft:stick"}}),
		"cutting_board": (["SPP"], {"S": {"item": "minecraft:stick"}, "P": {"tag": "minecraft:planks"}}),
		"wok": (["I I", " IS"], {"I": {"item": "minecraft:iron_ingot"}, "S": {"item": "minecraft:stick"}}),
		"steamer": (["BBB", "B B", "BBB"], {"B": {"item": "minecraft:bamboo"}}),
		"mortar": ([" K ", "S S", " S "], {"K": {"item": "minecraft:stick"}, "S": {"item": "minecraft:stone"}}),
	}
	for name, (rows, key) in made.items():
		write(DATA / f"mineadd/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": key, "pattern": rows, "result": {"id": f"mineadd:{name}"}})
	# Embernya kembali kosong
	write(DATA / "mineadd/recipe/salt.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:water_bucket"}, {"item": "minecraft:sand"}], "result": {"id": "mineadd:salt", "count": 4}})
	write(DATA / "mineadd/advancement/recipes/cooking_station.json", {"parent": "minecraft:recipes/root", "criteria": {"tungku": {"trigger": "minecraft:inventory_changed",
		"conditions": {"items": [{"items": ["minecraft:furnace", *M("orc_meat", "chili", "garlic", "rice")]}]}}}, "rewards": {"recipes": M(*made, "salt")}})
	tag = lambda path, names, space="mineadd": write(DATA / f"{space}/tags/{path}.json", {"values": names})
	for name, items in FOOD.items():
		tag(f"item/food/{name}", items)
	for name, items in TOOLS.items():
		tag(f"item/tool/{name}", M(*items))
	tag("item/magic_fuel", M("ember_core", "soul_flame"))
	crops = M("chili_crop", "garlic_crop", "rice_crop")
	tag("block/crops", crops, "minecraft")
	tag("item/villager_plantable_seeds", M("chili", "garlic", "rice"), "minecraft")
	# Peti latihan: bahan untuk beberapa masakan pertama
	drop = lambda name, low, high: {"rolls": 1, "entries": [{"type": "minecraft:item", "name": name, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]}]}
	write(DATA / "mineadd/loot_table/chests/pantry.json", {"type": "minecraft:chest", "pools": [drop(n, a, b) for n, a, b in ((RI, 6, 10), (EGGS, 4, 6), (CH, 6, 10), (GA, 6, 10), (SA, 4, 6), (BOWL, 4, 6), ("minecraft:beef", 4, 6),
		(M("orc_meat")[0], 3, 5), ("minecraft:carrot", 3, 5), ("minecraft:potato", 3, 5), (KELP, 3, 5), ("minecraft:coal", 8, 12), (M("ember_core")[0], 1, 1))]})


if __name__ == "__main__":
	icons()
	crops()
	station()
	recipes()
	if len(sys.argv) > 1: # lembar semua ikon, untuk dilihat
		names = [*DISHES, *(f"home_dish{s}" for s in ("", "_1", "_2", "_3", "_4")), *ITEMS]
		sheet = Image.new("RGBA", (10 * 100, -(-len(names) // 10) * 100), (139, 139, 139, 255))
		for i, n in enumerate(names):
			im = Image.open(ASSETS / f"textures/item/{n}.png").resize((96, 96), Image.NEAREST)
			sheet.alpha_composite(im, (i % 10 * 100 + 2, i // 10 * 100 + 2))
		sheet.save(sys.argv[1])
