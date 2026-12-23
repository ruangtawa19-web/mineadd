"""Gravewarden: penjaga makam bungkuk, zirah besi berkarat, api jiwa di balik rusuk, peti mati di punggung, palu batu nisan."""
from ashfox import Model
from gerak import frames, hold, sway

m = Model("gravewarden", {
	"ink": "(#17141d, #241f2b, #343040)",
	"iron": "(#33343f, #565a66, #8b909a)",
	"dark": "(#24232d, #393a46, #5b5e6b)",
	"rust": "(#38232a, #5e3730, #85523a)",
	"gold": "(#57402c, #94743a, #d9bd68)",
	"bone": "(#857a72, #cdc3a6, #f0ead2)",
	"cloth": "(#2b1a2c, #4a2838, #6d3a44)",
	"stone": "(#3f444b, #6c7274, #9a9f98)",
	"moss": "(#38482f, #4d5f3c, #67794c)",
	"wood": "(#2d2028, #4d3630, #735240)",
	"soul": "(#1f8f9c, #4fe0dc, #d4fff4)",
}, {
	"iron": "fill = iron; grain = grains.clustered; pattern blotch { paint = fill.shadow; scale = (4px, 3px, 4px); density = 0.22; phase = 3; } "
			"pattern border { paint = fill.shadow; width = 1px; edges = bottom; } pattern border { paint = fill.light; width = 1px; edges = top; } pattern ao { strength = 0.7; radius = 5u; }",
	"dark": "fill = dark; grain = grains.clustered; pattern blotch { paint = fill.shadow; scale = (3px, 3px, 3px); density = 0.25; phase = 6; } "
			"pattern border { paint = fill.light; width = 1px; edges = top; } pattern ao { strength = 0.7; radius = 5u; }",
	"rust": "fill = rust; grain = grains.clustered; pattern blotch { paint = fill.shadow; scale = (2px, 2px, 2px); density = 0.3; phase = 1; } pattern ao { strength = 0.6; radius = 4u; }",
	"bone": "fill = bone; grain = grains.clustered; pattern blotch { paint = fill.shadow; scale = (2px, 3px, 2px); density = 0.2; phase = 2; } pattern ao { strength = 0.8; radius = 5u; }",
	"cloth": "fill = cloth; grain = grains.cloth; pattern stripe { paint = fill.shadow; axis = x; period = 4px; width = 1px; } pattern border { paint = fill.shadow; width = 1px; edges = bottom; } pattern ao { strength = 0.7; radius = 5u; }",
	"stone": "fill = stone; grain = grains.clustered; pattern blotch { paint = moss; scale = (4px, 3px, 4px); density = 0.14; phase = 7; } pattern blotch { paint = fill.shadow; scale = (3px, 2px, 3px); density = 0.2; phase = 4; } "
			"pattern border { paint = fill.light; width = 1px; edges = top; } pattern ao { strength = 0.6; radius = 4u; }",
	"wood": "fill = wood; grain = grains.wood; pattern stripe { paint = fill.shadow; axis = x; period = 4px; width = 1px; } pattern ao { strength = 0.7; radius = 5u; }",
	"gold": "fill = gold; grain = grains.clustered; pattern border { paint = fill.shadow; width = 1px; edges = bottom; } pattern ao { strength = 0.6; radius = 4u; }",
	"void": "fill = ink;",
	"soul": "fill = soul; grain = grains.clustered;",
})

m.joint("root", (0, 0, 0))
m.joint("hips", (0, 22, 0), "root", "role = hips;")
m.joint("waist", (0, 25, 0.5), "hips")
m.joint("chest", (0, 31, 0.5), "waist")
m.joint("head", (0, 43, -3), "chest", "role = head;")
m.joint("jaw", (0, 45, -5), "head")
m.joint("coffin", (0, 41, 6), "chest")
m.joint("front_cloth", (0, 23, -4), "hips")
m.joint("back_cloth", (0, 23, 4), "hips")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (10 * x, 41, 0.5), "chest")
	m.joint(s + "_elbow", (12 * x, 31, 0.5), s + "_arm")
	m.joint(s + "_hand", (12 * x, 20, 0.5), s + "_elbow")
	m.joint(s + "_leg", (4.5 * x, 22, 0), "hips")
	m.joint(s + "_knee", (4.5 * x, 12, 0), s + "_leg")
	m.joint(s + "_foot", (4.5 * x, 3, 0.5), s + "_knee")
m.joint("maul", (12, 17.5, 0.5), "r_hand")

# Pinggul, sabuk, kain
m.cube("hips", (-6, 20, -3), (12, 5, 6), "dark")
m.cube("hips", (-6.5, 22.5, -3.5), (13, 2, 7), "rust")
m.cube("hips", (-2, 21.5, -4.5), (4, 4, 2), "iron")
m.cube("hips", (6.5, 17, -3), (1, 7, 6), "iron", (0, 0, 10), (6.5, 24, 0), True)
m.cube("hips", (7.6, 15.5, -2), (1, 5, 4), "dark", (0, 0, 14), (6.5, 24, 0), True)
m.cube("front_cloth", (-3, 9, -4.2), (6, 13, 1), "cloth")
m.cube("front_cloth", (-2, 6, -4.1), (2, 3, 1), "cloth")
m.cube("front_cloth", (1, 7, -4.1), (2, 2, 1), "cloth")
m.cube("back_cloth", (-5, 7, 3.2), (10, 15, 1), "cloth")
m.cube("back_cloth", (-4, 4, 3.3), (3, 3, 1), "cloth")
m.cube("back_cloth", (1, 5, 3.3), (4, 2, 1), "cloth")

# Gelang kunci di pinggul kiri: lambang penjaga
m.cube("hips", (-9.5, 19, -4.5), (1, 1, 3), "rust")
m.cube("hips", (-9.6, 13, -4.2), (1, 6, 1), "rust", (6, 0, 0), (-9, 19, -4))
m.cube("hips", (-9.7, 13.2, -5.2), (1, 1, 1), "rust", (6, 0, 0), (-9, 19, -4))
m.cube("hips", (-9.7, 14.6, -2.6), (1, 5, 1), "iron", (-8, 0, 0), (-9, 19, -3))

# Tulang punggung yang kelihatan di antara pinggul dan dada
m.cube("waist", (-1.5, 25, -0.5), (3, 6, 3), "bone")
m.cube("waist", (-2.5, 26, -1), (5, 1, 4), "bone")
m.cube("waist", (-2.5, 28.5, -1), (5, 1, 4), "bone")
m.cube("waist", (-0.5, 25.5, 2.5), (1, 5, 1), "bone")

# Dada: pelat samping dan belakang, rusuk di depan, api jiwa di dalam
m.cube("chest", (-8, 31, 1), (16, 13, 4), "dark")
m.cube("chest", (4.5, 32, -5), (4, 11, 6), "iron", mirror=True)
m.cube("chest", (4, 38, -5.5), (5, 5, 3), "iron", mirror=True)
m.cube("chest", (-4.5, 41, -5), (9, 3, 6), "iron")
m.cube("chest", (-1, 32.5, -5.2), (2, 8, 1), "bone")
for y in (33, 35.5, 38):
	m.cube("chest", (1, y, -4.8), (4, 1, 1), "bone", (0, -8, 0), (1, y, -4.8), True)
m.cube("chest", (-3, 33, -3), (6, 6, 4), "soul")
m.cube("chest", (-2, 31.5, -2), (4, 2, 2), "soul")
m.cube("chest", (-7, 30, -3.5), (14, 2, 5), "rust")
m.cube("chest", (-5, 43.5, -3), (10, 3, 7), "dark")
m.cube("chest", (-6, 45, 2.5), (12, 4, 2), "iron", (-12, 0, 0))

# Peti mati di punggung, diikat rantai
m.cube("coffin", (-5, 20, 6), (10, 28, 5), "wood")
m.cube("coffin", (-6.5, 34, 6.5), (13, 10, 4), "wood")
m.cube("coffin", (-4, 21, 10.5), (8, 26, 1), "wood")
m.cube("coffin", (-5.5, 35, 10.2), (11, 8, 1), "wood")
m.cube("coffin", (-2, 37, 11), (4, 4, 1), "rust")
m.cube("coffin", (-1, 32, 11), (2, 5, 1), "rust")
for y in (24, 31, 45):
	m.cube("coffin", (-7 if y == 31 else -5.5, y, 5.4), (14 if y == 31 else 11, 1, 7), "iron")
m.cube("coffin", (5, 46, 7), (1, 6, 1), "bone", (0, 0, -14), (5, 46, 7))
m.cube("coffin", (-4, 47.5, 8), (1, 4, 1), "bone", (8, 0, 10), (-4, 47, 8))

# Kepala: helm patah bermahkota, celah mata menyala, rahang tulang
m.cube("head", (-4, 45, -10), (8, 7, 8), "bone")
m.cube("head", (-4.5, 50, -10.7), (9, 3, 9), "iron")
m.cube("head", (-4.4, 45.5, -6), (1, 5, 4), "iron", mirror=True)
m.cube("head", (3.5, 46, -10.5), (1, 4, 4), "iron", mirror=True)
m.cube("head", (-0.5, 46, -11.2), (1, 5, 1), "rust")
m.cube("head", (0.8, 47, -10.3), (3, 2, 1), "void", mirror=True)
m.cube("head", (1.4, 47.6, -10.6), (2, 1, 1), "soul", mirror=True)
m.cube("head", (-3, 44.4, -9.7), (1, 1, 1), "bone", mirror=True)
m.cube("head", (-1, 44.3, -9.7), (2, 1, 1), "bone")
m.cube("head", (-2.5, 44.2, -9), (5, 1, 4), "void")
m.cube("head", (-2, 42, -5), (4, 4, 4), "bone")
m.cube("head", (-5, 52, -11.2), (10, 1, 10), "gold")
for x, h, tilt in ((-4.7, 4, 8), (-2.6, 2, 3), (-0.5, 6, 0), (1.6, 3, -3), (3.7, 5, -8)):
	m.cube("head", (x, 53, -11), (1, h, 1), "gold", (6, 0, tilt), (x, 53, -11))
m.cube("head", (4, 53, -5), (1, 3, 1), "gold", (0, 0, -10), (4, 53, -5), True)
m.cube("jaw", (-3, 42.6, -9.4), (6, 2, 6), "bone")
m.cube("jaw", (-2.5, 44, -9.2), (1, 1, 1), "bone")
m.cube("jaw", (0.5, 44, -9.2), (1, 1, 1), "bone")

# Lengan: bahu berupa nisan bertumpuk, tulang, sarung tangan besi
m.limb("arm", (8.6, 39, -4.5), (9, 6, 10), "iron", (0, 0, -10), (10, 41, 0.5))
m.limb("arm", (9.6, 36.5, -4), (9, 3, 9), "dark", (0, 0, -10), (10, 41, 0.5))
m.limb("arm", (8, 44.5, -3.5), (9, 1, 8), "rust", (0, 0, -10), (10, 41, 0.5))
m.limb("arm", (10.5, 45.4, -2), (5, 5, 2), "stone", (0, 0, -10), (10, 41, 0.5))
m.limb("arm", (11.5, 50.4, -2), (3, 1, 2), "stone", (0, 0, -10), (10, 41, 0.5))
m.limb("arm", (10.5, 45.4, 2), (4, 3, 2), "stone", (0, 0, -10), (10, 41, 0.5))
m.limb("arm", (10.5, 31, -1), (3, 9, 3), "bone")
m.limb("elbow", (10, 29.5, -1.5), (4, 3, 4), "iron")
m.limb("elbow", (11.5, 30, 2), (1, 2, 3), "rust")
m.limb("elbow", (10.5, 27, -1), (3, 3, 3), "bone")
m.limb("elbow", (9.5, 20, -2.5), (5, 7, 6), "iron")
m.limb("elbow", (9, 25, -3), (6, 2, 7), "rust")
m.limb("elbow", (14.4, 21, -1.5), (1, 5, 4), "dark")
m.limb("hand", (10, 15.5, -2), (4, 4, 5), "dark")
m.limb("hand", (9.5, 15, -2.4), (2, 3, 1), "bone")
m.limb("hand", (12, 14.6, -2.5), (2, 3, 1), "bone")

# Kaki
m.limb("leg", (3, 12, -1.5), (3, 10, 3), "bone")
m.limb("leg", (2, 14, -3), (5, 7, 6), "dark")
m.limb("knee", (2, 10.5, -3.6), (5, 4, 3), "iron")
m.limb("knee", (4, 14, -3.8), (1, 2, 2), "rust")
m.limb("knee", (3, 3, -1.5), (3, 8, 3), "bone")
m.limb("knee", (2, 3, -2.5), (5, 6, 5), "iron")
m.limb("knee", (1.5, 7.5, -3), (6, 1, 6), "rust")
m.limb("foot", (1.5, 0, -5), (6, 3, 8), "dark")
m.limb("foot", (2, 0.5, -7), (5, 2, 2), "iron")

# Palu: batang kayu, kepala batu nisan. Batang lurus ke depan, genggaman di dekat ujung belakang.
m.cube("maul", (11, 16.5, -27), (2, 2, 36), "wood")
m.cube("maul", (10.5, 16, 8), (3, 3, 2), "rust")
m.cube("maul", (10.4, 15.9, -5), (3, 3, 2), "rust")
m.cube("maul", (8, 10, -31), (8, 14, 6), "stone")
m.cube("maul", (9, 24, -30.5), (6, 2, 5), "stone")
m.cube("maul", (7, 8, -31.5), (10, 3, 7), "stone")
m.cube("maul", (7.6, 20, -31.4), (9, 1, 7), "iron")
m.cube("maul", (10.5, 15.5, -31.4), (3, 3, 1), "soul")
m.cube("maul", (11.5, 11.5, -31.4), (1, 4, 1), "soul")

# Badan condong ke depan, palu bertumpu di tanah
STANCE = {"waist": (9, 0, 0), "chest": (10, 0, 0), "head": (-12, 0, 0), "r_arm": (-16, -6, 10), "r_elbow": (-24, 0, 0), "r_hand": (0, 0, 0),
	"l_arm": (4, 0, -9), "l_elbow": (-26, 0, 0), "maul": (46, 0, 0), "r_leg": (-10, -8, 0), "r_knee": (12, 0, 0), "r_foot": (-2, 0, 0),
	"l_leg": (8, 8, 0), "l_knee": (10, 0, 0), "l_foot": (-18, 0, 0), "front_cloth": (-4, 0, 0), "back_cloth": (6, 0, 0)}
IDLE = {"waist": ((1, 0, 0), 0), "chest": ((2, 0, 0), .05), "head": ((2, 4, 0), .2), "jaw": ((3, 0, 0), .1), "coffin": ((1.5, 0, 0), .3), "r_arm": ((-3, 0, 0), .05),
	"l_arm": ((2, 0, 2), .1), "l_elbow": ((4, 0, 0), .2), "front_cloth": ((3, 0, 1), .2), "back_cloth": ((3, 0, 0), .4)}
m.motion("idle", 4, {b: sway(4, STANCE.get(b, (0, 0, 0)), *IDLE.get(b, ((0, 0, 0), 0)), steps=16) if b in IDLE else hold(v)
	for b, v in {**{"jaw": (4, 0, 0), "coffin": (0, 0, 0)}, **STANCE}.items()})

# Jalan berat 1,6 detik; palu dipikul di bahu kanan
W = 1.6
m.motion("walk", W, {
	"hips.position": [(round(W * i / 8, 3), (0, [-1.6, -.8, 0, -.8][i % 4], 0), "linear") for i in range(9)],
	"hips": sway(W, (0, 0, 0), (0, 5, 3)),
	"waist": hold((10, 0, 0)), "chest": sway(W, (10, 0, 0), (0, -8, -2)), "head": sway(W, (-14, 0, 0), (0, 4, 0)), "jaw": sway(W, (5, 0, 0), (3, 0, 0), .2),
	"coffin": sway(W, (1, 0, 0), (2, 0, 3), .15),
	"r_leg": sway(W, (-4, 0, 0), (-26, 0, 0)), "l_leg": sway(W, (-4, 0, 0), (26, 0, 0)),
	"r_knee": [(round(W * i / 8, 3), (k, 0, 0), "linear") for i, k in enumerate((34, 26, 10, 6, 8, 14, 30, 42, 34))],
	"l_knee": [(round(W * i / 8, 3), (k, 0, 0), "linear") for i, k in enumerate((8, 14, 30, 42, 34, 26, 10, 6, 8))],
	"r_foot": sway(W, (-6, 0, 0), (8, 0, 0), .1), "l_foot": sway(W, (-6, 0, 0), (-8, 0, 0), .1),
	"l_arm": sway(W, (0, 0, -8), (-24, 0, 0)), "l_elbow": sway(W, (-28, 0, 0), (-10, 0, 0)),
	"r_arm": sway(W, (-30, -10, 8), (4, 0, 0)), "r_elbow": hold((-88, 0, 0)), "maul": hold((-28, 0, 0)),
	"front_cloth": sway(W, (-14, 0, 0), (8, 0, 0), .1), "back_cloth": sway(W, (16, 0, 0), (8, 0, 0), .3),
})


def act(name, seconds, poses, loop="once"):
	m.motion(name, seconds, frames(STANCE, poses), loop)


# Ayunan mendatar: tarik ke kanan, sapu ke kiri (kena di 0,55 detik)
act("attack_swing", 1.2, [
	(0, "ease_out", {}),
	(.35, "ease_in", {"hips": (0, -16, 0), "waist": (6, -18, 0), "chest": (6, -34, 0), "head": (-10, 44, 0), "jaw": (22, 0, 0), "r_arm": (-50, -40, 58), "r_elbow": (-34, 0, 0), "maul": (-20, -20, 0), "l_arm": (-38, 20, -10), "l_elbow": (-60, 0, 0)}),
	(.6, "ease_out", {"hips": (0, 16, 0), "waist": (12, 22, 0), "chest": (12, 40, 0), "head": (-14, -44, 0), "jaw": (26, 0, 0), "r_arm": (-66, 30, 20), "r_elbow": (-12, 0, 0), "maul": (24, 20, 0), "l_arm": (10, 0, -36), "l_elbow": (-40, 0, 0), "coffin": (0, 0, -7)}),
	(.8, "ease_in_out", {"hips": (0, 18, 0), "waist": (14, 24, 0), "chest": (12, 44, 0), "head": (-14, -44, 0), "jaw": (12, 0, 0), "r_arm": (-60, 38, 10), "r_elbow": (-18, 0, 0), "maul": (24, 24, 0), "l_arm": (10, 0, -30), "l_elbow": (-36, 0, 0)}),
	(1.2, "linear", {}),
])

# Hantaman tanah: angkat dengan dua tangan selama aba-aba 1 detik (Balance.SLAM_WINDUP), jatuh tepat di detik 1
act("attack_slam", 2, [
	(0, "ease_out", {}),
	(.55, "ease_in_out", {"waist": (-10, 0, 0), "chest": (-16, 0, 0), "head": (-6, 0, 0), "jaw": (20, 0, 0), "r_arm": (-146, -14, 0), "r_elbow": (-18, 0, 0), "maul": (66, 0, 0), "l_arm": (-142, 34, 0), "l_elbow": (-30, 0, 0), "coffin": (4, 0, 0), "front_cloth": (-10, 0, 0)}),
	(.85, "ease_in", {"waist": (-13, 0, 0), "chest": (-20, 0, 0), "head": (-2, 0, 0), "jaw": (30, 0, 0), "r_arm": (-154, -14, 0), "r_elbow": (-22, 0, 0), "maul": (72, 0, 0), "l_arm": (-150, 34, 0), "l_elbow": (-34, 0, 0), "coffin": (6, 0, 0), "front_cloth": (-14, 0, 0)}),
	(1, "linear", {"hips.position": (0, -2, 0), "hips": (8, 0, 0), "waist": (26, 0, 0), "chest": (28, 0, 0), "head": (-44, 0, 0), "jaw": (34, 0, 0), "r_arm": (-74, -14, 0), "r_elbow": (-6, 0, 0), "maul": (52, 0, 0), "l_arm": (-78, 30, 0), "l_elbow": (-22, 0, 0), "coffin": (-6, 0, 0), "r_leg": (-34, -8, 0), "r_knee": (36, 0, 0), "r_foot": (-10, 0, 0), "l_leg": (4, 8, 0), "l_knee": (26, 0, 0), "l_foot": (-38, 0, 0)}),
	(1.4, "ease_in_out", {"hips.position": (0, -2, 0), "hips": (8, 0, 0), "waist": (24, 0, 0), "chest": (26, 0, 0), "head": (-40, 0, 0), "jaw": (12, 0, 0), "r_arm": (-72, -14, 0), "r_elbow": (-8, 0, 0), "maul": (50, 0, 0), "l_arm": (-74, 30, 0), "l_elbow": (-24, 0, 0), "r_leg": (-34, -8, 0), "r_knee": (36, 0, 0), "r_foot": (-10, 0, 0), "l_leg": (4, 8, 0), "l_knee": (26, 0, 0), "l_foot": (-38, 0, 0)}),
	(2, "linear", {}),
])

# Raungan ganti fase: menunduk mengumpulkan tenaga, lalu dada terbuka dan rahang menganga (2 detik, GravewardenEntity.ROAR)
act("attack_roar", 2, [
	(0, "ease_out", {}),
	(.45, "ease_in", {"hips.position": (0, -3, 0), "waist": (24, 0, 0), "chest": (28, 0, 0), "head": (20, 0, 0), "r_arm": (-30, -10, 4), "r_elbow": (-50, 0, 0), "l_arm": (-40, 24, 8), "l_elbow": (-80, 0, 0), "coffin": (-4, 0, 0)}),
	(.7, "ease_out", {"waist": (-14, 0, 0), "chest": (-26, 0, 0), "head": (-22, 0, 0), "jaw": (46, 0, 0), "r_arm": (4, -10, 64), "r_elbow": (-24, 0, 0), "maul": (30, 0, 0), "l_arm": (4, 10, -70), "l_elbow": (-34, 0, 0), "coffin": (9, 0, 0), "front_cloth": (-16, 0, 0), "back_cloth": (20, 0, 0)}),
	(1.0, "linear", {"waist": (-14, 0, 0), "chest": (-24, 7, 0), "head": (-22, -9, 0), "jaw": (40, 0, 0), "r_arm": (4, -10, 60), "r_elbow": (-24, 0, 0), "maul": (30, 0, 0), "l_arm": (4, 10, -66), "l_elbow": (-34, 0, 0), "coffin": (6, 0, 3)}),
	(1.3, "linear", {"waist": (-14, 0, 0), "chest": (-26, -7, 0), "head": (-22, 9, 0), "jaw": (46, 0, 0), "r_arm": (4, -10, 64), "r_elbow": (-24, 0, 0), "maul": (30, 0, 0), "l_arm": (4, 10, -70), "l_elbow": (-34, 0, 0), "coffin": (9, 0, -3)}),
	(1.55, "ease_in_out", {"waist": (-12, 0, 0), "chest": (-22, 0, 0), "head": (-20, 0, 0), "jaw": (36, 0, 0), "r_arm": (2, -10, 54), "r_elbow": (-24, 0, 0), "l_arm": (2, 10, -56), "l_elbow": (-34, 0, 0)}),
	(2, "linear", {}),
])

# Memanggil tangan kubur: tangan kiri terangkat dengan telapak ke atas, lalu mencengkeram (1,6 detik)
act("attack_call", 1.6, [
	(0, "ease_out", {}),
	(.5, "ease_in_out", {"waist": (4, 0, 0), "chest": (2, 16, 0), "head": (-14, -14, 0), "jaw": (18, 0, 0), "l_arm": (-96, 16, -24), "l_elbow": (-30, 0, 0), "coffin": (3, 0, 0)}),
	(1.0, "ease_in", {"waist": (0, 0, 0), "chest": (-6, 18, 0), "head": (-16, -16, 0), "jaw": (30, 0, 0), "l_arm": (-128, 16, -30), "l_elbow": (-22, 0, 0), "coffin": (5, 0, 0)}),
	(1.2, "ease_out", {"waist": (12, 0, 0), "chest": (16, 8, 0), "head": (-26, -8, 0), "jaw": (10, 0, 0), "l_arm": (-70, 16, -6), "l_elbow": (-84, 0, 0), "coffin": (-3, 0, 0)}),
	(1.6, "linear", {}),
])

# Bangkit dari tanah: palu menembus lantai lebih dulu, lalu badannya naik, menatap, dan menghantam lantai di detik 5 (GravewardenArrival)
LEAN = {"waist": (24, 0, 0), "chest": (24, 0, 0), "head": (26, 0, 0), "r_arm": (-80, -14, 0), "r_elbow": (-10, 0, 0), "maul": (44, 0, 0), "l_arm": (-40, 20, -16), "l_elbow": (-50, 0, 0)}
KNEEL = {"r_leg": (-60, -8, 0), "r_knee": (80, 0, 0), "r_foot": (-16, 0, 0), "l_leg": (-20, 8, 0), "l_knee": (84, 0, 0), "l_foot": (20, 0, 0)}
act("emerge", 6.4, [
	(0, "linear", {"hips.position": (0, -96, 0), "r_arm": (-154, -14, 0), "r_elbow": (-22, 0, 0), "maul": (72, 0, 0), "l_arm": (20, 0, -9)}),
	(.9, "ease_out", {"hips.position": (0, -96, 0), "r_arm": (-154, -14, 0), "r_elbow": (-22, 0, 0), "maul": (72, 0, 0), "l_arm": (20, 0, -9)}),
	(1.05, "linear", {"hips.position": (0, -58, 0), "r_arm": (-154, -14, 0), "r_elbow": (-22, 0, 0), "maul": (72, 0, 0), "l_arm": (20, 0, -9)}),
	(1.7, "ease_in", {"hips.position": (0, -56, 0), "r_arm": (-154, -14, 0), "r_elbow": (-22, 0, 0), "maul": (72, 0, 0), "l_arm": (20, 0, -9)}),
	(1.95, "ease_out", {"hips.position": (0, -40, 0), **LEAN}),
	(2.5, "ease_in_out", {"hips.position": (0, -28, 0), **LEAN, "chest": (14, 12, 6), "l_arm": (-90, 20, -30)}),
	(3.0, "ease_out", {"hips.position": (0, -9, 0), **LEAN, **KNEEL}),
	(3.5, "ease_in_out", {"hips.position": (0, -8, 0), **LEAN, **KNEEL}),
	(4.0, "ease_out", {"head": (-16, 0, 0), "jaw": (6, 0, 0)}),
	(4.35, "ease_in_out", {"head": (-16, 0, 0), "jaw": (10, 0, 0)}),
	(4.8, "ease_in", {"waist": (-13, 0, 0), "chest": (-20, 0, 0), "head": (-2, 0, 0), "jaw": (30, 0, 0), "r_arm": (-154, -14, 0), "r_elbow": (-22, 0, 0), "maul": (72, 0, 0), "l_arm": (-150, 34, 0), "l_elbow": (-34, 0, 0), "coffin": (6, 0, 0), "front_cloth": (-14, 0, 0)}),
	(5.0, "linear", {"hips.position": (0, -2, 0), "waist": (26, 0, 0), "chest": (28, 0, 0), "head": (-44, 0, 0), "jaw": (40, 0, 0), "r_arm": (-74, -14, 0), "r_elbow": (-6, 0, 0), "maul": (52, 0, 0), "l_arm": (-78, 30, 0), "l_elbow": (-22, 0, 0), "coffin": (-6, 0, 0), "r_leg": (-34, -8, 0), "r_knee": (36, 0, 0), "r_foot": (-10, 0, 0), "l_leg": (4, 8, 0), "l_knee": (26, 0, 0), "l_foot": (-38, 0, 0)}),
	(5.9, "ease_in_out", {"hips.position": (0, -2, 0), "waist": (22, 0, 0), "chest": (24, 0, 0), "head": (-42, 0, 0), "jaw": (36, 0, 0), "r_arm": (-72, -14, 0), "r_elbow": (-8, 0, 0), "maul": (50, 0, 0), "l_arm": (-20, 10, -50), "l_elbow": (-24, 0, 0), "r_leg": (-34, -8, 0), "r_knee": (36, 0, 0), "r_foot": (-10, 0, 0), "l_leg": (4, 8, 0), "l_knee": (26, 0, 0), "l_foot": (-38, 0, 0)}),
	(6.4, "linear", {}),
])

# Mati: berlutut lalu rebah ke depan (animasi mati Minecraft hanya 1 detik)
act("death", 1, [
	(0, "ease_in", {}),
	(.4, "ease_in", {"hips.position": (0, -9, 0), "hips": (4, 0, 0), "waist": (20, 0, 0), "chest": (18, 0, 0), "head": (24, 14, 0), "jaw": (30, 0, 0), "r_arm": (-20, 0, 16), "l_arm": (-14, 0, -20), "r_leg": (-60, -8, 0), "r_knee": (96, 0, 0), "r_foot": (30, 0, 0), "l_leg": (-40, 8, 0), "l_knee": (90, 0, 0), "l_foot": (30, 0, 0), "maul": (30, 20, 0)}),
	(1, "linear", {"hips.position": (0, -17, 0), "hips": (70, 0, 0), "waist": (14, 0, 0), "chest": (6, 0, 0), "head": (-16, 34, 0), "jaw": (34, 0, 0), "r_arm": (-40, 0, 50), "l_arm": (-30, 0, -50), "r_leg": (-6, -8, 0), "r_knee": (24, 0, 0), "r_foot": (40, 0, 0), "l_leg": (-2, 8, 0), "l_knee": (16, 0, 0), "l_foot": (40, 0, 0), "maul": (0, 40, 0)}),
], "hold_on_last_frame")

if __name__ == "__main__":
	# Api jiwa: hijau dan biru jauh di atas merah; tidak ada bahan lain yang begitu.
	m.export(glow=lambda r, g, b: g - r > 40 and b - r > 40)
