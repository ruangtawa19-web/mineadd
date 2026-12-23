"""Rhodan, berserker utara: raksasa bertelanjang dada berkerudung kulit beruang, cat perang merah, dan kapak dua mata yang lebih tinggi dari badannya."""
from gerak import sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("rhodan", {
	"skin": "(#8d5745, #bb7f64, #dca688)",
	"paint": "#a3202a",
	"beard": "(#8b7a68, #c4b295, #ece0c4)",
	"pelt": "(#2a2226, #46383a, #6b5751)",
	"muzzle": "(#54433f, #7d675b, #a89079)",
	"bone": "(#9c8d78, #d8ccb2, #f7f0dc)",
	"leather": "(#331f20, #5b3a31, #8a5d46)",
	"kilt": "(#4a161d, #7c2529, #a93e38)",
	"iron": "(#25262f, #434652, #737887)",
	"edge": "(#7f8797, #b9c1cb, #eef3f5)",
	"rage": "(#ff3a24, #ff7440, #ffc08a)",
	"iris": "#e8442e", "lip": "#7a3b33", "scar": "#e0a893", "scarlow": "#8d5745",
}, {
	"skin": "fill = skin; pattern ao { strength = 0.5; radius = 3u; }", "beard": strands("beard"), "pelt": strands("pelt"), "muzzle": strands("muzzle"),
	"bone": metal("bone"), "leather": cloth("leather"), "kilt": cloth("kilt"), "kilthem": cloth("kilt", "bone"), "iron": metal("iron"), "edge": metal("edge"),
	"rage": "fill = rage; grain = grains.clustered;",
	"wrap": "fill = bone; pattern stripe { paint = fill.shadow; axis = y; period = 2px; width = 1px; } pattern ao { strength = 0.6; radius = 3u; }",
}, [face("beard", "iris", "lip", "rect cat { at = (1px, 2px); size = (1px, 2px); mirror = x; fill = paint; } dot cat3 { at = (2px, 2px); fill = paint; } dot cat4 { at = (5px, 2px); fill = paint; }"),
	# Cat perang: bekas cakar miring di dada, bekas luka dan garis perut di bawahnya
	"stamp cakar { size = (5px, 4px); " + " ".join(f"rect g{i} {{ at = ({x}px, {y}px); size = (1px, 2px); fill = paint; }}" for i, (x, y) in enumerate(((0, 0), (1, 1), (2, 2), (3, 0), (4, 1)))) + " }",
	"stamp perut { size = (8px, 4px); rect a { at = (3px, 0px); size = (2px, 4px); fill = scarlow; } rect b { at = (0px, 1px); size = (3px, 1px); mirror = x; fill = scarlow; } rect luka { at = (1px, 3px); size = (4px, 1px); fill = scar; } }",
	"stamp gelang { size = (5px, 6px); rect a { at = (0px, 1px); size = (5px, 1px); fill = paint; } rect b { at = (0px, 3px); size = (5px, 1px); fill = paint; } }"],
	shoulder=7.5, hip=3)
m.joint("axe", (8, 12.5, 0), "r_elbow")
m.joint("beard", (0, 25, -4), "head")
m.joint("pelt_low", (0, 13, 4.5), "cape")

# Badan: dada lebar menyempit ke pinggang, sabuk tebal dengan tengkorak
m.cube("chest", (-6, 16, -3.5), (12, 8, 7), "skin")
m.cube("chest", (-5, 12.6, -2.8), (10, 4, 6), "skin", chart="face north { stamp perut { at = (1px, 0px); } }")
m.cube("chest", (-5.2, 19.4, -4.1), (5, 4, 1), "skin", chart="face north { stamp cakar { at = (0px, 0px); } }")
m.cube("chest", (0.2, 19.4, -4.1), (5, 4, 1), "skin", chart="face north { stamp cakar { at = (0px, 0px); } }")
m.cube("chest", (-0.5, 13, -4.3), (1, 13, 1), "leather", (0, 0, -42), (0, 19, -4))
m.cube("chest", (-1.5, 18.6, -4.8), (3, 3, 1), "iron")
m.cube("chest", (-0.5, 19.6, -5.1), (1, 1, 1), "rage")
m.cube("hips", (-5.6, 11, -3.6), (11, 3, 7), "leather")
m.cube("hips", (-2, 10.6, -4.6), (4, 3, 1), "bone")
m.cube("hips", (-1.5, 9.6, -4.4), (3, 1, 1), "bone")
m.cube("hips", (0.5, 11.6, -4.9), (1, 1, 1), "rage", mirror=True)
m.cube("hips", (-4.4, 10.6, -2.6), (9, 1, 5), "kilt")
m.cube("skirt_front", (1.6, 5, -4), (4, 7, 1), "pelt", (-6, 0, 7), (3, 12.5, -3), mirror=True)
m.cube("skirt_front", (-2, 3, -3.7), (4, 9, 1), "kilthem", (-5, 0, 0), (0, 12.5, -3))
m.cube("skirt_back", (-5, 3, 2.8), (10, 9, 1), "kilthem", (8, 0, 0), (0, 12.5, 2.5))
m.limb("skirt", (4.8, 5, -3), (1, 7, 6), "pelt", (0, 0, 10), (5, 12.5, 0))

# Kulit beruang: jubah panjang, cakar menjuntai di dada, kepala beruang sebagai kerudung
m.cube("chest", (-7.5, 21.8, -2.6), (15, 4, 7), "pelt")
m.cube("chest", (-6.4, 25, -1.4), (13, 1, 5), "muzzle")
m.cube("chest", (4.4, 15.6, -4.9), (3, 8, 1), "pelt", (0, 0, -7), (6, 23, -4), mirror=True)
m.cube("chest", (4.1, 13.8, -5.2), (3, 2, 2), "muzzle", (0, 0, -7), (6, 23, -4), mirror=True)
for x in (4.1, 5.6):
	m.cube("chest", (x, 12.8, -5.5), (1, 1, 1), "bone", (0, 0, -7), (6, 23, -4), mirror=True)
m.cube("cape", (-7, 13, 3.4), (14, 11, 2), "pelt", (6, 0, 0), (0, 23, 3))
for x, h in ((-6.5, 7), (-2.8, 10), (1, 9), (4, 6)):
	m.cube("pelt_low", (x, 13.6 - h, 4.5), (3, h, 1), "pelt", (8, 0, 0), (0, 13, 4.5))
head(m)
m.cube("head", (-5, 30, -4.4), (10, 4, 10), "pelt")
m.cube("head", (-4.4, 25, 3), (9, 6, 3), "pelt")
m.cube("head", (3.8, 24.6, -2.4), (1, 6, 6), "pelt", mirror=True)
m.cube("head", (-3, 30.8, -7.6), (6, 3, 4), "muzzle")
m.cube("head", (-1, 32.8, -8), (2, 1, 1), "iron")
m.cube("head", (-3.6, 33.4, -4.8), (7, 1, 6), "pelt")
m.cube("head", (1.8, 32.8, -5), (1, 1, 1), "rage", mirror=True)
m.cube("head", (2.6, 33.6, -2), (3, 3, 2), "pelt", (0, 0, 14), mirror=True)
m.cube("head", (3.2, 34, -2.4), (2, 2, 1), "muzzle", (0, 0, 14), mirror=True)
for x, z in ((1.9, -7.3), (0.6, -7.5), (3.4, -4.7)):
	m.cube("head", (x, 28.9, z), (1, 2, 1), "bone", mirror=True)

# Janggut pucat dikepang dua, diikat cincin besi
m.cube("beard", (-4.2, 22.8, -4.8), (8, 3, 3), "beard")
m.cube("beard", (-3, 20.6, -5), (6, 3, 2), "beard")
m.cube("beard", (0.5, 24.7, -5.4), (4, 1, 1), "beard", (0, 0, -18), (0.5, 25.4, -5), mirror=True)
m.cube("beard", (0.8, 16.6, -5.2), (2, 5, 2), "beard", (0, 0, 6), (1.6, 21, -4.5), mirror=True)
m.cube("beard", (0.6, 18, -5.5), (2, 1, 2), "iron", (0, 0, 6), (1.6, 21, -4.5), mirror=True)
m.cube("beard", (1.2, 15, -4.8), (1, 2, 1), "beard", (0, 0, 6), (1.6, 21, -4.5), mirror=True)

# Lengan berotot, bahu kanan bertulang rahang
m.limb("arm", (5.6, 16.4, -2.5), (5, 7, 5), "skin", chart="face north { stamp gelang { at = (0px, 0px); } } face east { stamp gelang { at = (0px, 0px); } } face west { stamp gelang { at = (0px, 0px); } }")
m.limb("arm", (5.4, 20.8, -3), (6, 4, 6), "pelt", (0, 0, 10), (7.5, 22.5, 0))
m.cube("r_arm", (7, 24.4, -2), (3, 2, 4), "bone", (0, 0, 10), (7.5, 22.5, 0))
for z, h in ((-2, 3), (0, 4), (2, 2)):
	m.cube("r_arm", (9.4, 24.4, z - .5), (1, h, 1), "bone", (0, 0, 24), (9.5, 24.4, 0))
m.limb("elbow", (5.7, 13, -2.3), (5, 5, 5), "wrap")
m.limb("elbow", (5.4, 15.4, -2.6), (6, 2, 6), "iron")
m.limb("elbow", (6.2, 10.6, -1.8), (4, 3, 4), "skin")

# Kaki: betis berbulu diikat tali
m.limb("leg", (0.8, 6, -2.2), (5, 6, 5), "leather")
m.limb("knee", (1, 1, -2), (4, 6, 4), "pelt")
m.limb("knee", (0.8, 3, -2.4), (5, 1, 5), "leather")
m.limb("knee", (0.5, 5, -2.8), (5, 2, 5), "muzzle")
m.limb("knee", (0.6, 0, -4), (5, 2, 6), "leather")
m.limb("knee", (1.6, 5.6, -3.4), (3, 2, 1), "bone")

# Kapak dua mata: gagang kayu, kepala besi hitam, retakan membara, bibir mata yang baru diasah
m.cube("axe", (7.5, 12, -24), (1, 1, 36), "leather")
m.cube("axe", (7, 11.5, 11), (2, 2, 3), "iron")
for z in (-5, 4):
	m.cube("axe", (7.2, 11.7, z), (2, 2, 3), "wrap")
m.cube("axe", (6.5, 11, -23), (3, 3, 7), "iron")
m.cube("axe", (7, 11.5, -26), (2, 2, 4), "bone")
m.cube("axe", (6.2, 11.6, -20.6), (4, 2, 2), "rage")
for s in (1, -1):
	y = lambda a, h: 12.5 + a if s > 0 else 12.5 - a - h
	m.cube("axe", (7, y(1.4, 3), -22), (2, 3, 5), "iron")
	m.cube("axe", (7.2, y(4, 3), -24), (2, 3, 9), "iron")
	m.cube("axe", (7, y(4.6, 1), -22), (2, 1, 5), "rage")
	m.cube("axe", (7.5, y(6.8, 2), -26), (1, 2, 13), "edge")
	m.cube("axe", (7.5, y(5.4, 2), -27), (1, 2, 2), "edge")
	m.cube("axe", (7.5, y(5.4, 2), -14), (1, 2, 2), "edge")

# Kapak disandarkan di bahu, tangan kiri mengepal
STANCE = {"r_arm": (-34, 0, -14), "r_elbow": (-96, 0, 0), "axe": (2, 0, 0), "l_arm": (4, 0, 16), "l_elbow": (-30, 0, 0), "r_leg": (4, -10, 0), "l_leg": (-6, 10, 0), "chest": (4, -8, 0), "head": (-2, 8, 0), "cape": (3, 0, 0)}
fur = lambda s, base=0: {"pelt_low": sway(s, (base, 0, 0), (4, 0, 1), .35), "beard": sway(s, (base * .2, 0, 0), (2, 0, 1), .2)}
idle(m, STANCE, {**fur(4), "chest": sway(4, (4, -8, 0), (2.4, 0, 0)), "l_elbow": sway(4, (-30, 0, 0), (4, 0, 0), .2)})
# Berlari seperti banteng: badan condong, bahu berguncang
walk(m, STANCE, {**fur(.8, 14), "l_arm": sway(.8, (0, 0, 18), (-34, 0, 0)), "l_elbow": sway(.8, (-52, 0, 0), (-8, 0, 0))}, .8, 34, .8, 14)

# Ayunan Kapak: dua tangan, dari atas bahu kanan menyapu ke bawah kiri; mengenai di 0,4 detik (tick 8)
DEEP = {"l_leg": (-42, 10, 0), "l_knee": (42, 0, 0), "r_leg": (32, -10, 0), "r_knee": (16, 0, 0)}
WIND = {**DEEP, "l_leg": (-20, 10, 0), "l_knee": (24, 0, 0), "r_leg": (14, -10, 0), "hips.position": (0, -1, 2), "chest": (-14, 48, 0), "head": (6, -42, 0), "r_arm": (-122, 0, -34), "r_elbow": (-40, 0, 0), "axe": (30, 0, 0), "l_arm": (-104, 0, -44), "l_elbow": (-40, 0, 0), "cape": (4, 0, 0)}
CHOP = {**DEEP, "hips.position": (0, -3, -2), "chest": (30, -42, 0), "head": (-18, 34, 0), "r_arm": (-66, 0, 26), "r_elbow": (-6, 0, 0), "axe": (72, 0, 0), "l_arm": (-46, 0, -14), "l_elbow": (-24, 0, 0), "cape": (24, 0, 0), "pelt_low": (24, 0, 0), "beard": (18, 0, 0), "skirt_back": (22, 0, 0)}
action(m, "cast", 1.1, STANCE, [(.26, "ease_in", WIND), (.4, "ease_out", CHOP), (.66, "ease_in_out", {**CHOP, "chest": (32, -48, 0), "cape": (12, 0, 0), "pelt_low": (8, 0, 0), "beard": (4, 0, 0)})])

# Amukan Raksasa (RhodanRampage): menahan amarah, meraung sambil membesar (tick 12-40), lalu tiga hantaman di tick 62, 82, dan 106
HOLD = {"hips.position": (0, -3, 0), "chest": (38, 0, 0), "head": (14, 0, 0), "r_arm": (-20, 0, -26), "r_elbow": (-70, 0, 0), "axe": (100, 0, 0), "l_arm": (-20, 0, 26), "l_elbow": (-90, 0, 0), "r_leg": (-34, -16, 0), "r_knee": (44, 0, 0), "l_leg": (-34, 16, 0), "l_knee": (44, 0, 0)}
ROAR = {"hips.position": (0, -.5, 0), "chest": (-24, 0, 0), "head": (-22, 0, 0), "r_arm": (-20, 0, -78), "r_elbow": (-34, 0, 0), "axe": (10, 0, 0), "l_arm": (-20, 0, 78), "l_elbow": (-50, 0, 0), "r_leg": (4, -20, -8), "l_leg": (-4, 20, 8), "cape": (26, 0, 0), "pelt_low": (30, 0, 0), "beard": (-24, 0, 0)}
UP = {"hips.position": (0, 1, 1), "chest": (-26, 0, 0), "head": (6, 0, 0), "r_arm": (-164, 0, 8), "r_elbow": (-34, 0, 0), "axe": (30, 0, 0), "l_arm": (-164, 0, -22), "l_elbow": (-34, 0, 0), "r_leg": (18, -10, 0), "l_leg": (-30, 10, 0), "l_knee": (40, 0, 0), "cape": (4, 0, 0)}
DOWN = {**DEEP, "hips.position": (0, -4, -3), "chest": (46, 0, 0), "head": (-26, 0, 0), "r_arm": (-64, 0, 14), "r_elbow": (-6, 0, 0), "axe": (62, 0, 0), "l_arm": (-64, 0, -28), "l_elbow": (-10, 0, 0), "cape": (30, 0, 0), "pelt_low": (24, 0, 0), "beard": (30, 0, 0), "skirt_back": (26, 0, 0)}
rest = {**DOWN, "cape": (14, 0, 0), "pelt_low": (6, 0, 0), "beard": (4, 0, 0), "skirt_back": (6, 0, 0)}
action(m, "ultimate", 6.6, STANCE, [(.45, "ease_in", HOLD), (.65, "ease_out", ROAR)]
	+ [(round(.65 + .14 * i, 2), "linear", {**ROAR, "chest": (-24, 5 * (-1) ** i, 0), "head": (-22, -7 * (-1) ** i, 0), "beard": (-24 + 8 * (i % 2), 0, 0), "pelt_low": (30 + 12 * (i % 2), 0, 0)}) for i in range(1, 9)]
	+ [(2.6, "ease_in_out", UP), (2.9, "ease_in", {**UP, "hips.position": (0, 3, 1)}), (3.1, "ease_out", DOWN), (3.35, "ease_in_out", rest),
		(3.75, "ease_in_out", UP), (3.92, "ease_in", {**UP, "hips.position": (0, 3, 1)}), (4.1, "ease_out", DOWN), (4.35, "ease_in_out", rest),
		(4.8, "ease_in_out", {**UP, "chest": (-34, 0, 0), "hips.position": (0, 4, 2)}), (5.1, "ease_in", {**UP, "chest": (-38, 0, 0), "hips.position": (0, 7, 2)}), (5.3, "ease_out", DOWN), (6, "ease_in_out", rest)])

if __name__ == "__main__":
	# Hanya bara di kapak, sabuk, dan mata beruang
	m.export(glow=lambda r, g, b: r > 235 and r - b > 90 and r - g > 40)
