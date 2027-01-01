"""Toren, penyihir api: rambut seperti kobaran, sarung tangan tungku yang retak membara, dan matahari kecil di telapak tangannya."""
from gerak import sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("toren", {
	"skin": "(#8a4f3a, #b9744f, #d99a6c)",
	"flame": "(#c2371b, #f0702a, #ffb347)",
	"ember": "(#ff7a1c, #ffbf3f, #fff2a8)",
	"coat": "(#231c24, #3a2d35, #56434a)",
	"red": "(#5c1a20, #96302a, #c8502f)",
	"iron": "(#2f2d38, #504e5c, #807f8c)",
	"brass": "(#7d4a24, #bd7f35, #f0c060)",
	"leather": "(#3a2424, #643d30, #915f42)",
	"wrap": "(#9a8674, #cfbd9f, #efe3c6)",
	"iris": "#ff8a1f", "lip": "#7d3b30", "teeth": "#f8efe0",
}, {
	"skin": "fill = skin; pattern ao { strength = 0.5; radius = 3u; }", "flame": "fill = flame; grain = grains.clustered;", "tip": "fill = ember; grain = grains.clustered;", "ember": "fill = ember; grain = grains.clustered;",
	"coat": cloth("coat"), "coathem": cloth("coat", "ember"), "red": cloth("red"), "redhem": cloth("red", "brass"), "iron": metal("iron"), "brass": metal("brass"), "leather": cloth("leather"),
	"wrap": "fill = wrap; pattern stripe { paint = fill.shadow; axis = y; period = 2px; width = 1px; } pattern ao { strength = 0.6; radius = 3u; }",
}, [face("flame", "iris", "teeth", "dot senyum { at = (5px, 2px); fill = lip; } dot senyum2 { at = (2px, 3px); fill = lip; } dot gigi { at = (3px, 3px); fill = lip; } dot janggut { at = (0px, 3px); fill = flame; } dot janggut2 { at = (7px, 3px); fill = flame; }")], shoulder=5.5, hip=2.2)
m.joint("hair", (0, 30, 0), "head")
m.joint("hair_top", (0, 34, 1), "hair")
m.joint("cape_low", (0, 14, 4), "cape")
m.joint("sun", (-6, 7, 0), "l_elbow")
m.joint("core", (-6, 7, 0), "sun")

# Badan: rompi terbuka, perut dibalut, kalung kuningan
m.cube("chest", (-4, 13, -2.5), (8, 11, 5), "skin")
m.cube("chest", (-4.2, 13, -2.7), (8, 4, 5), "wrap")
m.cube("chest", (-5, 13, -3), (3, 11, 6), "coat", mirror=True)
m.cube("chest", (-4, 13, 2), (8, 11, 1), "coat")
m.cube("chest", (1.8, 13.5, -3.4), (1, 10, 1), "ember", mirror=True)
m.cube("chest", (-5.5, 22, -3.4), (4, 3, 7), "coat", (0, 0, -8), (-3, 22, 0), mirror=True)
m.cube("chest", (-4.6, 22.6, 2.4), (9, 4, 1), "coathem", (-10, 0, 0), (0, 23, 3))
m.cube("cape", (-4.5, 14, 3.2), (9, 9, 1), "coat", (6, 0, 0), (0, 23, 3))
for x, h in ((-4.5, 4), (-1.5, 6), (1.5, 3)):
	m.cube("cape_low", (x, 14.6 - h, 4), (3, h, 1), "coathem", (8, 0, 0), (0, 14, 4))
m.cube("chest", (-1, 19.6, -3.2), (2, 2, 1), "brass", (0, 0, 45), (0, 20.6, -3))
m.cube("hips", (-4.6, 11.2, -3), (9, 2, 6), "leather")
m.cube("hips", (-1.5, 10.8, -3.6), (3, 3, 1), "brass")
m.cube("hips", (-0.5, 11.8, -4), (1, 1, 1), "ember")
m.cube("hips", (-4, 11, -2), (8, 1, 4), "red")
m.cube("hips", (3.8, 8, -2), (2, 4, 2), "leather")
m.cube("hips", (4, 11, -1.9), (2, 2, 2), "ember")
m.cube("skirt_front", (-3, 5, -3), (6, 7, 1), "redhem", (-5, 0, 0), (0, 12.5, -2))
m.cube("skirt_back", (-4.4, 2, 2), (4, 10, 1), "coathem", (9, 0, -4), (0, 12.5, 2), mirror=True)
m.limb("skirt", (3.8, 4, -2.5), (1, 8, 5), "coathem", (0, 0, 10), (4, 12.5, 0))

# Kepala: kobaran rambut makin terang ke ujung, kacamata tungku di dahi
head(m)
m.cube("head", (-4.4, 30, -4.4), (9, 3, 9), "flame")
m.cube("head", (-4.4, 25.6, 1), (9, 5, 4), "flame")
m.cube("head", (3.7, 24.6, -2.6), (1, 6, 4), "flame", mirror=True)
m.cube("head", (-2, 23.2, -4.6), (4, 1, 2), "flame")
m.cube("head", (-4.6, 29.2, -4.7), (9, 1, 9), "leather")
m.cube("head", (0.4, 28.7, -5.4), (3, 2, 1), "brass", mirror=True)
m.cube("head", (1.2, 29.2, -5.8), (1, 1, 1), "ember", mirror=True)
for x, y, z, h, rx, rz in ((-5, 32, -4.6, 5, -18, 34), (-1.8, 32.6, -4.8, 5, -26, 6), (2, 32, -4.4, 4, -16, -34), (-5.4, 31, 0, 6, 14, 48), (2.4, 31, 0, 6, 14, -46), (-3.6, 32, 1.6, 5, 44, 16), (0.8, 32, 1.6, 5, 44, -16)):
	m.cube("hair", (x, y, z), (3, h, 3), "flame", (rx, 0, rz), (x + 1.5, y, z + 1.5))
	m.cube("hair", (x + .5, y + h - .4, z + .5), (2, 2, 2), "tip", (rx, 0, rz), (x + 1.5, y, z + 1.5))
m.cube("hair_top", (-2, 32, -1), (4, 6, 4), "flame", (12, 0, 0), (0, 33, 1))
m.cube("hair_top", (-1.5, 37.4, -0.5), (3, 4, 3), "flame", (16, 0, 0), (0, 36, 1))
m.cube("hair_top", (-1, 41, 0.2), (2, 3, 2), "tip", (16, 0, 0), (0, 36, 1))
m.cube("hair", (-3, 28, 4), (6, 4, 3), "flame", (34, 0, 0), (0, 32, 4))

# Lengan: otot telanjang, sarung tangan besi besar dengan celah membara
m.limb("arm", (3.9, 17, -1.7), (4, 6, 4), "skin")
m.limb("arm", (3.6, 21, -2.4), (5, 3, 5), "coathem", (0, 0, 10), (5.5, 22, 0))
m.limb("arm", (3.8, 18, -1.9), (4, 1, 4), "brass")
m.limb("elbow", (3.6, 12.6, -2.6), (5, 5, 5), "iron")
m.limb("elbow", (3.3, 16.6, -2.9), (6, 2, 6), "brass")
m.limb("elbow", (3.4, 14.4, -2.8), (6, 1, 6), "ember")
m.limb("elbow", (3.8, 9.6, -2.4), (5, 3, 5), "iron")
m.limb("elbow", (8.4, 12.6, -1.6), (1, 4, 3), "iron", (0, 0, -10), (8.6, 12.6, 0))
m.limb("elbow", (4.6, 9, -1.6), (3, 1, 3), "ember")

# Kaki
m.limb("leg", (0.5, 6, -1.7), (4, 6, 4), "red")
m.limb("knee", (0.6, 1, -1.6), (3, 6, 3), "wrap")
m.limb("knee", (0.2, 0, -3.4), (4, 3, 6), "leather")
m.limb("knee", (0.1, 2.6, -2.2), (4, 1, 4), "brass")
m.limb("knee", (0.2, 5.4, -2.3), (4, 2, 1), "iron")

# Matahari kecil: inti dan dua lapis yang diputar, dengan lidah api
m.cube("core", (-7.5, 5.5, -1.5), (3, 3, 3), "ember")
m.cube("core", (-7.5, 5.5, -1.5), (3, 3, 3), "tip", (45, 0, 45))
m.cube("core", (-7.5, 5.5, -1.5), (3, 3, 3), "flame", (0, 45, 45))
for dx, dy, dz in ((3, 0, 0), (-3, 0, 0), (0, 3, 0), (0, -3, 0), (0, 0, 3), (0, 0, -3)):
	m.cube("core", (-6.5 + dx, 6.5 + dy, -.5 + dz), (1, 1, 1), "flame")

STANCE = {"r_arm": (-6, 0, 12), "r_elbow": (-30, 0, 0), "l_arm": (-20, 6, -14), "l_elbow": (-76, 0, 0), "sun": (90, 0, 0), "r_leg": (4, -8, 0), "l_leg": (-4, 8, 0), "head": (0, 0, 0), "chest": (-2, 0, 0)}
spin = lambda s: [(round(s * i / 8, 3), (0, 45 * i, 0), "linear") for i in range(9)]
fire = lambda s, base=0: {"core": spin(s), "hair": sway(s, (base, 0, 0), (2.5, 0, 2), .2), "hair_top": sway(s, (base, 0, 0), (6, 0, 5), .4), "cape": sway(s, (3 + base, 0, 0), (3, 0, 0), .2), "cape_low": sway(s, (2 + base, 0, 0), (7, 0, 2), .35)}
idle(m, STANCE, {**fire(4), "r_elbow": sway(4, (-30, 0, 0), (3, 0, 0), .2), "l_elbow": sway(4, (-76, 0, 0), (3, 0, 0), .3)})
walk(m, STANCE, {**fire(.8, 10), "r_arm": sway(.8, (0, 0, 14), (34, 0, 0)), "r_elbow": sway(.8, (-34, 0, 0), (10, 0, 0))}, .8, 34, .6, 6)

# Bola Api: melempar matahari kecil dari tangan kiri di 0,3 detik
action(m, "cast", .9, STANCE, [
	(.18, "ease_in", {"chest": (-14, 40, 0), "head": (8, -34, 0), "l_arm": (-150, 0, -30), "l_elbow": (-60, 0, 0), "r_arm": (-74, 0, 10), "r_elbow": (-10, 0, 0), "l_leg": (-40, 8, 0), "l_knee": (50, 0, 0), "hips.position": (0, 0, 1), "hair_top": (-14, 0, 0)}),
	(.3, "ease_out", {"chest": (24, -36, 0), "head": (-20, 30, 0), "l_arm": (-84, 0, 20), "l_elbow": (-6, 0, 0), "r_arm": (46, 0, 22), "r_elbow": (-40, 0, 0), "l_leg": (-34, 8, 0), "l_knee": (34, 0, 0), "r_leg": (32, -8, 0), "r_knee": (12, 0, 0), "hips.position": (0, -2, -2), "hair": (18, 0, 0), "hair_top": (30, 0, 0), "skirt_back": (24, 0, 0)}),
	(.5, "ease_in_out", {"chest": (20, -32, 0), "head": (-16, 28, 0), "l_arm": (-70, 0, 18), "l_elbow": (-14, 0, 0), "r_arm": (36, 0, 20), "r_elbow": (-40, 0, 0), "l_leg": (-32, 8, 0), "l_knee": (32, 0, 0), "r_leg": (30, -8, 0), "r_knee": (12, 0, 0), "hips.position": (0, -2, -2), "hair_top": (6, 0, 0), "skirt_back": (8, 0, 0)})])

# Matahari Kedua (TorenSecondSun): angkat matahari kecil ke langit, membesar, lalu banting ke bawah di 5 detik (tick 100)
LIFT = {"hips.position": (0, 1, 0), "chest": (-16, 0, 0), "head": (-24, 0, 0), "l_arm": (-164, 0, -10), "l_elbow": (-10, 0, 0), "r_arm": (-164, 0, 10), "r_elbow": (-10, 0, 0), "sun": (174, 0, 0), "r_leg": (6, -10, 0), "l_leg": (-6, 10, 0), "cape": (20, 0, 0), "hair_top": (-8, 0, 0)}
SLAM = {"hips.position": (0, -4, 0), "chest": (40, 0, 0), "head": (-26, 0, 0), "l_arm": (-50, 0, 10), "l_elbow": (-6, 0, 0), "r_arm": (-50, 0, -10), "r_elbow": (-6, 0, 0), "r_leg": (-60, -8, 0), "r_knee": (64, 0, 0), "l_leg": (30, 8, 0), "l_knee": (40, 0, 0), "cape": (60, 0, 0), "cape_low": (30, 0, 0), "hair": (16, 0, 0), "hair_top": (40, 0, 0), "skirt_back": (24, 0, 0)}
action(m, "ultimate", 6.6, STANCE, [(.5, "ease_in", {"hips.position": (0, -2, 0), "chest": (22, 0, 0), "head": (10, 0, 0), "l_arm": (-50, 20, 0), "l_elbow": (-80, 0, 0), "r_arm": (-50, -20, 0), "r_elbow": (-80, 0, 0)}), (1, "ease_out", LIFT)]
	+ [(round(1 + .6 * i, 2), "ease_in_out", {**LIFT, "hips.position": (0, 1 + .8 * (i % 2), 0), "chest": (-16 - 4 * (i % 2), 0, 3 * (-1) ** i), "cape": (20 + 12 * (i % 2), 0, 0)}) for i in range(1, 6)]
	+ [(4.7, "ease_in", {**LIFT, "hips.position": (0, 3, 0), "chest": (-26, 0, 0), "cape": (44, 0, 0)}), (5, "ease_out", SLAM), (5.7, "ease_in_out", {**SLAM, "cape": (14, 0, 0), "cape_low": (4, 0, 0), "hair_top": (4, 0, 0)})])

if __name__ == "__main__":
	# Bara: jingga sampai kuning terang. Kulit dan kuningan tidak sekuat itu merahnya.
	m.export(glow=lambda r, g, b: r > 235 and g > 105 and r - b > 80 or (r > 215 and g < 125 and r - b > 160))
