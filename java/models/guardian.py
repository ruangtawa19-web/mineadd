"""Penjaga, golem roh raksasa dari Gerbang Penjaga milik Eldwyn: bongkahan batu kuno berlumut yang disatukan cahaya roh, dada berongga, kepalan sebesar badan."""
from ashfox import Model
from gerak import hold, sway
from manusia import action, metal

m = Model("guardian", {
	"ink": "(#17141d, #241f2b, #343040)",
	"stone": "(#59605c, #868d83, #bac0b0)",
	"dark": "(#30353a, #4a5152, #6c7371)",
	"moss": "(#2f3a22, #4c5a2f, #7b8a48)",
	"gold": "(#6f5426, #a98338, #dcb962)",
	"spirit": "(#9be23c, #c9ff6b, #f1ffc4)",
	"spark": "#c9ff6b",
}, {
	"stone": metal("stone"), "dark": metal("dark"), "gold": metal("gold"), "spirit": "fill = spirit; grain = grains.clustered;",
	"moss": "fill = moss; grain = grains.clustered; pattern ao { strength = 0.6; radius = 3u; }",
}, ["stamp rune { size = (4px, 6px); rect a { at = (1px, 0px); size = (2px, 1px); fill = spark; } dot b { at = (0px, 1px); fill = spark; } dot c { at = (3px, 1px); fill = spark; } rect d { at = (1px, 2px); size = (1px, 4px); fill = spark; } dot e { at = (2px, 3px); fill = spark; } dot f { at = (3px, 4px); fill = spark; } }"])
RUNE = "face north { stamp rune { at = (2px, 2px); } }"
m.joint("root", (0, 0, 0))
m.joint("hips", (0, 18, 0), "root", "role = hips;")
m.joint("chest", (0, 22, 0), "hips")
m.joint("head", (0, 40, -4), "chest", "role = head;")
m.joint("jaw", (0, 39, -6), "head")
m.joint("core", (0, 31, 0), "chest")
m.joint("shards", (0, 36, 0), "chest")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (14 * x, 37, 0), "chest")
	m.joint(s + "_elbow", (17 * x, 25, 0), s + "_arm")
	m.joint(s + "_leg", (6 * x, 18, 0), "hips")
	m.joint(s + "_knee", (6 * x, 9, 0), s + "_leg")

# Badan: tulang rusuk batu mengapit inti roh yang terlihat dari depan
m.cube("hips", (-7, 16, -4.5), (14, 5, 9), "dark")
m.cube("hips", (-3, 13, -5.2), (6, 7, 2), "stone", chart="face north { stamp rune { at = (1px, 0px); } }")
m.cube("hips", (-5, 21, -3), (10, 4, 6), "spirit")
m.cube("chest", (-9, 24, -5.5), (18, 5, 11), "stone")
m.cube("chest", (4, 28, -6.5), (8, 7, 13), "stone", (0, 0, -4), mirror=True)
m.cube("chest", (-5, 28, 1), (10, 8, 6), "dark")
m.cube("chest", (-12, 34, -7), (24, 6, 14), "stone")
m.cube("chest", (-9, 39.4, -4), (18, 3, 11), "moss")
m.cube("chest", (-3, 34, -8), (6, 5, 2), "gold")
m.cube("chest", (-1.5, 35.2, -8.6), (3, 3, 1), "spirit", (0, 0, 45))
m.cube("chest", (6, 24.4, -6.2), (3, 3, 1), "moss", mirror=True)
m.cube("chest", (2, 26, 5), (5, 12, 3), "stone", (0, 0, -8), mirror=True)
m.cube("core", (-3, 28.4, -4), (6, 6, 5), "spirit")
m.cube("core", (-2.5, 28.6, -4.5), (5, 5, 5), "spirit", (0, 0, 45))

# Punggung: tiga nisan yang melayang
for x, h, r in ((-8, 9, 16), (-2.5, 13, 0), (3, 9, -16)):
	m.cube("shards", (x, 40, 6), (5, h, 2), "stone", (-16, 0, r), (x + 2.5, 40, 7), chart="face south { stamp rune { at = (0px, 2px); } }")

# Kepala rendah di antara bahu: helm batu, dua mata, tanduk
m.cube("head", (-5, 38, -12), (10, 8, 9), "stone")
m.cube("head", (-5.5, 44, -12.6), (11, 3, 10), "dark")
m.cube("head", (-1, 40, -13.4), (2, 7, 2), "gold")
m.cube("head", (1.4, 41.4, -12.5), (3, 2, 1), "spirit", (0, 0, 10), mirror=True)
m.cube("head", (-4, 46.6, -11), (8, 1, 7), "moss")
m.cube("jaw", (-4, 35.6, -12.4), (8, 3, 7), "dark")
m.cube("jaw", (1.6, 37.6, -12.8), (1, 2, 1), "gold", mirror=True)
for x, y, h, r in ((4.4, 42.4, 7, 62), (9, 44.6, 7, 14)):
	m.cube("head", (x, y, -9), (3, h, 3), "stone", (0, 0, r), (x + 1.5, y, -7.5))
	m.cube("head", (-x - 3, y, -8.93), (3, h, 3), "stone", (0, 0, -r), (-x - 1.5, y, -7.5)) # digeser sedikit, lihat eldwyn.py
m.cube("head", (11.2, 50.6, -8.5), (2, 4, 2), "gold", (0, 0, -8), mirror=True)

# Lengan: bongkahan bahu, celah roh di siku, kepalan raksasa
m.limb("arm", (11, 33, -6), (10, 9, 12), "stone", (0, 0, -8), (14, 37, 0))
m.limb("arm", (11.6, 41, -4.6), (9, 2, 9), "moss", (0, 0, -8), (14, 37, 0))
m.limb("arm", (14, 25, -3), (6, 9, 6), "dark")
m.limb("elbow", (14.6, 23, -2.4), (5, 3, 5), "spirit")
m.limb("elbow", (12.6, 13, -5), (9, 11, 10), "stone", chart=RUNE)
m.limb("elbow", (12, 19, -5.6), (10, 2, 11), "gold")
m.limb("elbow", (13, 7, -5.4), (8, 7, 11), "dark")
for z in (-5.8, -2.2, 1.4):
	m.limb("elbow", (14, 5.4, z), (6, 3, 3), "stone")
m.limb("elbow", (11.8, 8, -5), (2, 4, 4), "stone")

# Kaki pendek seperti tiang
m.limb("leg", (2, 9, -4), (8, 9, 8), "stone")
m.limb("leg", (3, 8, -3), (6, 2, 6), "spirit")
m.limb("knee", (1.6, 1, -4.4), (9, 8, 9), "stone")
m.limb("knee", (3, 4, -5), (6, 5, 1), "dark")
m.limb("knee", (1, 0, -6), (10, 3, 11), "dark")
m.limb("knee", (1.4, 7.4, -4.8), (9, 1, 10), "moss")

STANCE = {"chest": (10, 0, 0), "head": (-8, 0, 0), "r_arm": (-6, 0, -10), "l_arm": (-6, 0, 10), "r_elbow": (-20, 0, 0), "l_elbow": (-20, 0, 0), "r_leg": (0, -8, 0), "l_leg": (0, 8, 0)}
float_ = lambda s: {"core": [(round(s * i / 4, 3), (0, 90 * i, 0), "linear") for i in range(5)], "shards.position": sway(s, (0, 1, 0), (0, 1.2, 0))}
m.motion("idle", 4, {**{b: hold(v) for b, v in STANCE.items()}, **float_(4), "chest": sway(4, (10, 0, 0), (2, 0, 0)), "head": sway(4, (-8, 0, 0), (2, 4, 0), .1), "jaw": sway(4, (3, 0, 0), (3, 0, 0)),
	"r_arm": sway(4, (-6, 0, -10), (3, 0, 1.5), .15), "l_arm": sway(4, (-6, 0, 10), (3, 0, -1.5), .2)})
W = 1.4
bounce = sway(W / 2, (0, -.4, 0), (0, .8, 0))
m.motion("walk", W, {**float_(W), "root.position": bounce[:-1] + [(round(W / 2 + t, 3), v, c) for t, v, c in bounce], "hips": sway(W, (0, 0, 0), (0, -6, 4)), "chest": sway(W, (16, 0, 0), (0, 10, -3)), "head": sway(W, (-14, 0, 0), (0, -6, 0)),
	"r_leg": sway(W, (0, 0, 0), (-26, 0, 0)), "l_leg": sway(W, (0, 0, 0), (26, 0, 0)), "r_knee": sway(W, (14, 0, 0), (14, 0, 0), .72), "l_knee": sway(W, (14, 0, 0), (14, 0, 0), .22),
	"r_arm": sway(W, (-6, 0, -10), (26, 0, 0)), "l_arm": sway(W, (-6, 0, 10), (-26, 0, 0)), "r_elbow": hold((-22, 0, 0)), "l_elbow": hold((-22, 0, 0))})

# Hantaman dua kepalan: mengenai di 0,6 detik (tick 12)
UP = {"hips.position": (0, 1, 2), "chest": (-22, 0, 0), "head": (-4, 0, 0), "jaw": (26, 0, 0), "r_arm": (-168, 0, 6), "l_arm": (-168, 0, -6), "r_elbow": (-30, 0, 0), "l_elbow": (-30, 0, 0), "r_leg": (-10, -8, 0), "l_leg": (14, 8, 0)}
DOWN = {"hips.position": (0, -4, -3), "chest": (44, 0, 0), "head": (-30, 0, 0), "jaw": (10, 0, 0), "r_arm": (-74, 0, 8), "l_arm": (-74, 0, -8), "r_elbow": (-4, 0, 0), "l_elbow": (-4, 0, 0), "r_leg": (-34, -8, 0), "r_knee": (44, 0, 0), "l_leg": (16, 8, 0), "l_knee": (18, 0, 0)}
action(m, "cast", 1.3, STANCE, [(.4, "ease_in_out", UP), (.6, "ease_in", DOWN), (.85, "ease_in_out", DOWN)])

# Keluar dari gerbang: membungkuk melewati ambang selama 1,2 detik, tegak dan meraung, lalu menghantam di 2,6 detik (tick 52)
BENT = {"hips.position": (0, -5, 0), "chest": (46, 0, 0), "head": (-30, 0, 0), "r_arm": (-50, 0, -6), "l_arm": (-50, 0, 6), "r_elbow": (-30, 0, 0), "l_elbow": (-30, 0, 0)}
step = lambda s: {**BENT, "chest": (46, 12 * s, 0), "r_leg": (-30 * s, -6, 0), "l_leg": (30 * s, 6, 0), "r_knee": (26 + 14 * s, 0, 0), "l_knee": (26 - 14 * s, 0, 0), "r_arm": (-50 + 24 * s, 0, -6), "l_arm": (-50 - 24 * s, 0, 6)}
ROAR = {"chest": (-18, 0, 0), "head": (-16, 0, 0), "jaw": (34, 0, 0), "r_arm": (-20, 0, -58), "l_arm": (-20, 0, 58), "r_elbow": (-50, 0, 0), "l_elbow": (-50, 0, 0), "r_leg": (0, -14, -4), "l_leg": (0, 14, 4)}
action(m, "ultimate", 3.6, BENT, [(.4, "ease_in_out", step(1)), (.8, "ease_in_out", step(-1)), (1.2, "ease_in_out", step(1)), (1.55, "ease_out", ROAR), (2, "ease_in_out", {**ROAR, "head": (-20, 8, 0)}), (2.35, "ease_in_out", UP), (2.6, "ease_in", DOWN), (3, "ease_in_out", DOWN)])
seconds, tracks, once = m.motions["ultimate"]
for bone, keys in tracks.items():
	keys[-1] = (seconds, STANCE.get(bone, (0, 0, 0)), "linear") # berakhir di sikap berdiri, bukan membungkuk

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 205 and g - b > 45 and g > r)
