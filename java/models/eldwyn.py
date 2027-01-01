"""Eldwyn, pemanggil tua: bungkuk, janggut putih sampai pinggang, tanduk dahan berlumut, tongkat akar, dan tiga lempeng rune yang mengitarinya."""
import math

from gerak import sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("eldwyn", {
	"skin": "(#9d7562, #c99c82, #e8c4a8)",
	"beard": "(#a9a8a4, #d9d8d0, #fbfaf3)",
	"robe": "(#4d4038, #75624f, #9f8869)",
	"under": "(#8f8468, #c2b48f, #e6dab6)",
	"moss": "(#2f3a22, #4c5a2f, #728043)",
	"wood": "(#38281f, #5d4431, #8a6848)",
	"stone": "(#4b4f4d, #757a74, #a5aaa0)",
	"gold": "(#6f5426, #a98338, #dcb962)",
	"spirit": "(#9be23c, #c9ff6b, #f1ffc4)",
	"iris": "#a4e84a", "lip": "#a0705e", "line": "#a87e69", "spark": "#f1ffc4",
}, {
	"skin": "fill = skin;", "beard": strands("beard"), "robe": cloth("robe"), "robehem": cloth("robe", "gold"), "under": cloth("under"), "underhem": cloth("under", "moss"),
	"moss": "fill = moss; grain = grains.clustered; pattern ao { strength = 0.6; radius = 3u; }", "wood": strands("wood"), "stone": metal("stone"), "gold": metal("gold"), "spirit": "fill = spirit; grain = grains.clustered;",
}, [face("beard", "iris", "lip", "dot kerut { at = (0px, 2px); fill = line; } dot kerut2 { at = (7px, 2px); fill = line; } dot kerut3 { at = (2px, 2px); fill = line; } dot kerut4 { at = (5px, 2px); fill = line; }"),
	"stamp rune { size = (3px, 5px); dot a { at = (1px, 0px); fill = spark; } dot b { at = (0px, 1px); fill = spirit; } dot c { at = (2px, 1px); fill = spirit; } rect d { at = (1px, 2px); size = (1px, 3px); fill = spark; } dot e { at = (0px, 3px); fill = spirit; } }"],
	shoulder=5, hip=2)
m.joint("staff", (5.5, 12.5, 0), "r_elbow")
m.joint("gem", (5.5, 13, -21), "staff")
m.joint("beard", (0, 25, -4), "head")
m.joint("beard_low", (0, 18, -5), "beard")
m.joint("orbit", (0, 15, 0), "root")
m.joint("cape_low", (0, 12, 4), "cape")

# Jubah berlapis: dalaman gading, luaran cokelat terbuka, selendang lumut
m.cube("chest", (-4, 13, -2.4), (8, 11, 5), "under")
m.cube("chest", (1.8, 12.8, -3), (3, 11, 6), "robe", mirror=True)
m.cube("chest", (-4, 13, 2), (8, 11, 1), "robe")
m.cube("chest", (-6, 21.4, -3.4), (12, 3, 7), "moss")
m.cube("chest", (-5, 24, -2.4), (10, 1, 6), "moss")
m.cube("chest", (3.6, 18, -3.8), (3, 5, 1), "moss", (0, 0, 8), (5, 23, -3), mirror=True)
m.cube("chest", (4.4, 16, -3.6), (1, 3, 1), "moss", (0, 0, 8), (5, 23, -3), mirror=True)
m.cube("hips", (-4.5, 11.4, -3), (9, 2, 6), "wood")
m.cube("hips", (-1, 8, -3.8), (2, 5, 1), "gold")
m.cube("hips", (-4, 10.8, -2.4), (8, 1, 5), "under")
m.cube("hips", (-5.6, 8, -1.6), (2, 4, 3), "wood")
m.cube("hips", (-5.3, 11.6, -1.1), (1, 2, 2), "spirit")
m.cube("skirt_front", (-2.5, 1, -2.9), (5, 11, 1), "underhem", (-4, 0, 0), (0, 12.5, -2))
m.cube("skirt_front", (1.8, 0.8, -3.2), (3, 12, 1), "robehem", (-6, 0, 3), (3, 12.5, -2), mirror=True)
m.cube("skirt_back", (-4.8, 0.6, 2), (10, 12, 1), "robehem", (8, 0, 0), (0, 12.5, 2))
m.limb("skirt", (4, 0.8, -2.6), (1, 12, 5), "robehem", (0, 0, 7), (4, 12.5, 0))
m.cube("cape", (-5, 12, 3), (10, 11, 1), "robe", (7, 0, 0), (0, 23, 3))
for x, h in ((-4.6, 6), (-1.6, 8), (1.4, 5)):
	m.cube("cape_low", (x, 12.6 - h, 4.2), (3, h, 1), "robehem", (9, 0, 0), (0, 12, 4))

# Kepala: dahi botak, rambut panjang di samping, mahkota batu dengan dahan bertanduk
head(m)
m.cube("head", (-4.4, 23, 0.6), (9, 8, 4), "beard")
m.cube("head", (3.7, 23.4, -2.6), (1, 7, 4), "beard", mirror=True)
m.cube("head", (-3.6, 17.6, 3), (7, 6, 2), "beard", (8, 0, 0), (0, 24, 3))
m.cube("head", (-4.5, 30, -4.5), (9, 2, 9), "stone")
m.cube("head", (-1.5, 30.2, -5.1), (3, 3, 1), "stone")
m.cube("head", (-0.5, 30.8, -5.5), (1, 2, 1), "spirit")
m.cube("head", (-3.5, 31.4, -3.5), (7, 2, 7), "moss")
m.cube("head", (0.6, 28.6, -5), (3, 1, 1), "beard", (0, 0, 12), mirror=True)
for x, y, z, w, h, d, r in ((3, 31.4, -1.5, 2, 5, 2, 46), (6.2, 34.2, -1.4, 2, 6, 2, 12), (8.4, 37, -1, 1, 4, 1, 52), (7.8, 39.6, -1, 1, 5, 1, -14), (6.6, 36, -1, 1, 4, 1, -34), (5.6, 33.4, -1, 1, 4, 1, 84)):
	# Dua sisi ditulis terpisah: pemeriksa Ashfox mengira tanduknya condong ke dalam dan saling menembus, jadi sisi kiri digeser sedikit
	m.cube("head", (x, y, z), (w, h, d), "wood", (0, 0, r), (x + w / 2, y, z + d / 2))
	m.cube("head", (-x - w, y, z + .07), (w, h, d), "wood", (0, 0, -r), (-x - w / 2, y, z + d / 2))
m.cube("head", (5.4, 35, -1.7), (3, 2, 3), "moss", (0, 0, 20), mirror=True)
m.cube("head", (-1, 25.8, -5.2), (2, 2, 1), "skin")

# Janggut: tebal di dagu, menyempit sampai ke sabuk, diikat dua cincin
m.cube("beard", (-4.2, 23, -4.9), (8, 3, 3), "beard")
m.cube("beard", (-3.6, 19.4, -5.2), (7, 4, 2), "beard")
m.cube("beard", (0.4, 24.8, -5.5), (4, 1, 1), "beard", (0, 0, -24), (0.4, 25.5, -5), mirror=True)
m.cube("beard", (3, 21.6, -5.8), (1, 4, 1), "beard", (0, 0, 6), mirror=True)
m.cube("beard_low", (-2.6, 14.6, -5.5), (5, 5, 2), "beard")
m.cube("beard_low", (-2, 16, -5.8), (4, 1, 2), "gold")
m.cube("beard_low", (-1.6, 10.8, -5.4), (3, 4, 2), "beard")
m.cube("beard_low", (-0.6, 9, -5), (1, 2, 1), "beard")

# Lengan jubah lebar yang melebar ke pergelangan
m.limb("arm", (3.6, 17, -2), (4, 6, 4), "robe")
m.limb("elbow", (3.5, 13, -2.2), (4, 5, 4), "robe")
m.limb("elbow", (3, 11.6, -2.6), (5, 3, 6), "robehem")
m.limb("elbow", (4.2, 10.4, -1.2), (2, 2, 2), "skin")
m.limb("leg", (0.4, 6, -1.6), (3, 6, 3), "under")
m.limb("knee", (0.4, 1, -1.6), (3, 6, 3), "under")
m.limb("knee", (0.2, 0, -3.2), (4, 2, 5), "wood")

# Tongkat akar: batang bengkok, dua cabang memeluk batu rune yang melayang
m.cube("staff", (5, 12, -14), (1, 1, 29), "wood")
m.cube("staff", (4.7, 11.7, -3), (2, 2, 6), "moss")
m.cube("staff", (4.5, 11.5, -16), (2, 2, 3), "wood")
m.cube("staff", (5, 12, 14), (1, 1, 3), "stone")
for s in (1, -1):
	m.cube("staff", (5, 12.5 + 1.2 * s - .5, -20), (1, 1, 5), "wood", (-34 * s, 0, 0), (5.5, 12.5 + s, -15.5))
	m.cube("staff", (5, 12.5 + 4.2 * s - .5, -23.4), (1, 1, 5), "wood", (4 * s, 0, 0))
	m.cube("staff", (5, 12.5 + 3.4 * s - .5, -26), (1, 1, 3), "wood", (36 * s, 0, 0))
	m.cube("staff", (4.6, 12.5 + 4 * s - 1, -19.6), (2, 2, 2), "moss")
m.cube("gem", (4.5, 12, -22), (2, 2, 2), "spirit", (45, 0, 45))
m.cube("gem", (4.5, 12, -22), (2, 2, 2), "spirit")
m.cube("gem", (5, 12.5, -23.4), (1, 1, 5), "stone")

# Lempeng rune mengitari pinggang
for i in range(3):
	a = 2 * math.pi * i / 3
	x, z = 11 * math.sin(a), -11 * math.cos(a)
	turn = (0, -120 * i, 0)
	m.cube("orbit", (x - 2.5, 11.5 + 2 * i, z - .5), (5, 7, 1), "stone", turn, chart="face north { stamp rune { at = (1px, 1px); } } face south { stamp rune { at = (1px, 1px); } }")
	m.cube("orbit", (x - 1.5, 18.2 + 2 * i, z - .5), (3, 1, 1), "stone", turn, (x, 15 + 2 * i, z))
	m.cube("orbit", (x - 1.5, 10.8 + 2 * i, z - .5), (2, 1, 1), "moss", turn, (x, 15 + 2 * i, z))

# Tongkat tegak: jumlah putaran lengan + tongkat = -90
STANCE = {"chest": (14, 0, 0), "head": (-10, 0, 0), "r_arm": (-30, 0, -14), "r_elbow": (-44, 0, 0), "staff": (-32, 0, -10), "l_arm": (-14, 0, 6), "l_elbow": (-76, 24, 0), "r_leg": (4, -6, 0), "l_leg": (-4, 6, 0), "beard": (6, 0, 0), "cape": (-4, 0, 0)}
spin = lambda s, turns=1: {"orbit": [(round(s * i / 12, 3), (0, 30 * i * turns, 0), "linear") for i in range(13)], "gem": [(round(s * i / 12, 3), (0, 0, 30 * i * turns), "linear") for i in range(13)]}
old = lambda s, base=0: {"beard": sway(s, (6 - base * .4, 0, 0), (1.5, 0, 1), .2), "beard_low": sway(s, (base * .3, 0, 0), (3, 0, 2), .35), "cape_low": sway(s, (base, 0, 0), (4, 0, 1), .4)}
bob = lambda s: {"orbit.position": sway(s, (0, 0, 0), (0, 1, 0), .2)}
idle(m, STANCE, {**old(4), **spin(4), **bob(4)})
walk(m, STANCE, {**old(1, 10), "orbit": sway(1, (0, 0, 0), (0, 14, 0)), "l_arm": sway(1, (-8, 0, 8), (-14, 0, 0))}, 1, 22, .3, 14)

# Peluru Roh: tongkat diacungkan, tiga peluru lepas di tick 6, 9, dan 12
POINT = {"hips.position": (0, -1, -2), "chest": (16, -34, 0), "head": (-12, 30, 0), "r_arm": (-88, 0, 0), "r_elbow": (-6, 0, 0), "staff": (66, 0, 0), "l_arm": (30, 0, 26), "l_elbow": (-40, 0, 0), "l_leg": (-20, 6, 0), "l_knee": (18, 0, 0), "r_leg": (22, -6, 0), "cape": (16, 0, 0), "cape_low": (22, 0, 0), "beard_low": (18, 0, 0), "beard": (6, 0, 0)}
action(m, "cast", 1.1, STANCE, [(.17, "ease_in", {"chest": (4, 26, 0), "head": (-2, -24, 0), "r_arm": (-70, 0, -24), "r_elbow": (-80, 0, 0), "staff": (44, 0, 0), "l_arm": (-70, 0, -6), "l_elbow": (-30, 0, 0)}),
	(.3, "ease_out", POINT), (.38, "ease_in", {**POINT, "r_elbow": (-24, 0, 0), "staff": (80, 0, 0)}), (.45, "ease_out", POINT), (.53, "ease_in", {**POINT, "r_elbow": (-24, 0, 0), "staff": (80, 0, 0)}), (.6, "ease_out", POINT),
	(.8, "ease_in_out", {**POINT, "cape_low": (6, 0, 0), "beard_low": (4, 0, 0)})])

# Gerbang Penjaga (EldwynGuardianGate): tongkat dihentakkan di 0,9 detik (tick 18), lempeng rune berputar cepat, lalu kedua tangan membuka gerbang
LIFT = {"hips.position": (0, 1, 0), "chest": (-4, 0, 0), "head": (-14, 0, 0), "r_arm": (-96, 0, -10), "r_elbow": (-40, 0, 0), "staff": (48, 0, -8), "l_arm": (-90, 0, 16), "l_elbow": (-30, 0, 0)}
THUD = {"hips.position": (0, -2, 0), "chest": (24, 0, 0), "head": (-14, 0, 0), "r_arm": (-52, 0, -12), "r_elbow": (-28, 0, 0), "staff": (-34, 0, -10), "l_arm": (-60, 0, 0), "l_elbow": (-40, 0, 0), "r_leg": (-20, -6, 0), "r_knee": (30, 0, 0), "l_leg": (-20, 6, 0), "l_knee": (30, 0, 0), "cape_low": (30, 0, 0), "beard_low": (-16, 0, 0)}
CALL = {"hips.position": (0, 1, 0), "chest": (-14, 0, 0), "head": (-16, 0, 0), "r_arm": (-120, 0, -40), "r_elbow": (-20, 0, 0), "staff": (64, 0, -20), "l_arm": (-120, 0, 46), "l_elbow": (-16, 0, 0), "cape": (20, 0, 0), "cape_low": (30, 0, 0), "beard": (-8, 0, 0), "beard_low": (-20, 0, 4)}
poses = [(.55, "ease_in_out", LIFT), (.75, "ease_in", {**LIFT, "hips.position": (0, 2, 0)}), (.9, "ease_out", THUD), (1.3, "ease_in_out", THUD), (1.8, "ease_out", CALL)]
poses += [(round(1.8 + .5 * i, 2), "ease_in_out", {**CALL, "chest": (-14 + 3 * (i % 2), 0, 0), "beard_low": (-20 + 14 * (i % 2), 0, 4 * (-1) ** i), "cape_low": (30 + 14 * (i % 2), 0, 0)}) for i in range(1, 6)]
poses += [(5, "ease_out", {**THUD, "l_arm": (-86, 0, -6), "l_elbow": (-6, 0, 0)}), (5.9, "ease_in_out", {**THUD, "l_arm": (-84, 0, -6), "l_elbow": (-8, 0, 0), "cape_low": (6, 0, 0), "beard_low": (0, 0, 0)})]
action(m, "ultimate", 6.6, STANCE, poses)
length, tracks, once = m.motions["ultimate"]
tracks["orbit"] = [(round(6.6 * i / 24, 3), (0, 60 * i, 0), "linear") for i in range(25)]
tracks["orbit.position"] = [(0, (0, 0, 0), "ease_in_out"), (1.6, (0, 5, 0), "ease_in_out"), (5, (0, 6, 0), "ease_in_out"), (6.6, (0, 0, 0), "linear")]

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 205 and g - b > 45 and g > r)
