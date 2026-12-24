"""Bayangan Pemburu: mob baru. Tubuh hitam pipih setinggi dua blok lebih, tanpa wajah selain satu celah mata, tiga cakar sepanjang lengannya. Berpindah ke belakang mangsanya."""
from gerak import hold, sway
from monster import act, art, biped, die, front, glow, stand, stride

BODY = "fill = shade; pattern stripe { paint = fill.shadow; axis = x; period = 3px; width = 1px; } pattern border { paint = fill.light; width = 1px; edges = top; } pattern ao { strength = 0.5; radius = 4u; }"
m = biped("shade_stalker", {
	"shade": "(#0f0c18, #211b33, #40365e)",
	"claw": "(#4a4268, #8f85b8, #d9d2f2)",
	"umbra": "(#8a3df0, #c890ff, #f6e8ff)",
	"eye": "#f6e8ff", "rim": "#c890ff",
}, {
	"shade": BODY, "claw": "fill = claw; grain = grains.clustered;", "umbra": glow("umbra"),
}, [art("mata", ["........", "........", "r......r", "rrreerrr", ".rreerr.", "...rr..."], {"r": "rim", "e": "eye"})], shoulder=5.5, hip=2, leg=16, neck=31)
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_hand", (5.5 * x, 14, 0), s + "_elbow")
m.joint("wisp", (0, 37, 2), "head")
m.joint("tatter", (0, 17, 0), "hips")

# Badan pipih memanjang, dada berlubang cahaya
m.cube("chest", (-3, 17, -1.5), (6, 6, 3), "shade")
m.cube("chest", (-4.5, 22, -2), (9, 8, 4), "shade")
m.cube("chest", (-1, 23, -2.6), (2, 5, 1), "umbra", (0, 0, 10))
m.cube("chest", (-1.5, 29, -1.5), (3, 3, 3), "shade")
m.cube("hips", (-3, 15, -1.5), (6, 3, 3), "shade")
for x, h, r in ((-3.6, 9, 4), (-1, 11, 0), (1.6, 8, -4)):
	m.cube("tatter", (x, 17 - h, 1.4), (2, h, 1), "shade", (-6, 0, r), (x + 1, 17, 2))

# Kepala lonjong, asap ke belakang
m.cube("head", (-4, 31, -4), (8, 7, 7), "shade", chart=front("mata"))
m.cube("head", (-3, 38, -3), (6, 1, 6), "shade")
for x, y, l, r in ((-3.4, 34, 7, -10), (-1, 36.4, 9, -20), (1.4, 34.6, 6, -12)):
	m.cube("wisp", (x, y, 2.6), (2, 2, l), "shade", (r, 0, 0), (x + 1, y, 3))

# Lengan sampai lutut, tiga cakar panjang
m.limb("arm", (4.5, 23, -1), (2, 8, 2), "shade")
m.limb("arm", (4.2, 28, -1.6), (3, 3, 3), "shade", (0, 0, 10))
m.limb("elbow", (4.5, 14, -1), (2, 10, 2), "shade")
m.limb("elbow", (5, 23, 0.6), (1, 1, 3), "shade", (-20, 0, 0))
m.limb("hand", (4, 12, -1.6), (3, 3, 3), "shade")
for z in (-2, -0.5, 1):
	m.limb("hand", (5, 5, z), (1, 7, 1), "claw")
	m.limb("hand", (4.6, 2, z), (1, 4, 1), "umbra", (0, 0, -8), (5, 6, z))

# Kaki runcing seperti pasak
m.limb("leg", (1, 8, -1), (2, 8, 2), "shade")
m.limb("knee", (1, 1, -1), (2, 7, 2), "shade")
m.limb("knee", (1, 0, -3), (2, 1, 4), "claw")

STANCE = {"chest": (22, 0, 0), "head": (-20, 0, 6), "r_arm": (-26, 0, -8), "l_arm": (-26, 0, 8), "r_elbow": (-34, 0, 0), "l_elbow": (-34, 0, 0), "r_hand": (20, 0, 0), "l_hand": (20, 0, 0), "r_leg": (-20, 0, 0), "l_leg": (-6, 0, 0), "r_knee": (26, 0, 0), "l_knee": (14, 0, 0), "wisp": (0, 0, 0), "hips.position": (0, -1, 0)}
smoke = lambda s, b: {"wisp": sway(s, (b, 0, 0), (8, 10, 0), .2), "tatter": sway(s, (b * .6, 0, 0), (6, 0, 3), .4)}
stand(m, STANCE, {**smoke(4, 0), "r_hand": sway(4, (20, 0, 0), (12, 0, 0), .2), "l_hand": sway(4, (20, 0, 0), (12, 0, 0), .5)})
stride(m, {**STANCE, "r_arm": (34, 0, -14), "l_arm": (34, 0, 14), "r_elbow": (-16, 0, 0), "l_elbow": (-16, 0, 0)}, smoke(.6, -10), .6, 44, .7, 14, 10)
WIDE = {**STANCE, "chest": (0, -30, 0), "head": (0, 28, 6), "r_arm": (-70, 0, -70), "r_elbow": (-40, 0, 0), "r_hand": (-20, 0, 0), "l_arm": (-60, 0, 20)}
RAKE = {**STANCE, "hips.position": (0, -3, -5), "chest": (34, 40, 0), "head": (-28, -36, 0), "r_arm": (-80, 0, 30), "r_elbow": (-6, 0, 0), "r_hand": (34, 0, 0), "l_arm": (30, 0, 40), "r_leg": (-50, 0, 0), "r_knee": (40, 0, 0), "l_leg": (30, 0, 0)}
# Cakaran: kena di 0,4 detik (tick 8)
act(m, "attack", .85, STANCE, [(.25, "ease_in", WIDE), (.4, "ease_out", RAKE), (.55, "ease_in_out", RAKE)])
# Tenggelam ke lantai (0,5 detik), muncul di belakang mangsa di 0,75 detik (tick 15), menyabet dua tangan di 1,1 detik (tick 22)
SINK = {**STANCE, "root.position": (0, -44, 0), "chest": (50, 0, 0), "r_arm": (-160, 0, 0), "l_arm": (-160, 0, 0)}
RISE = {**STANCE, "chest": (-16, 0, 0), "head": (6, 0, 0), "r_arm": (-150, 0, -40), "l_arm": (-150, 0, 40), "r_elbow": (-30, 0, 0), "l_elbow": (-30, 0, 0), "r_hand": (-20, 0, 0), "l_hand": (-20, 0, 0)}
X = {**STANCE, "hips.position": (0, -3, -5), "chest": (44, 0, 0), "head": (-36, 0, 0), "r_arm": (-66, 0, 34), "l_arm": (-66, 0, -34), "r_elbow": (-4, 0, 0), "l_elbow": (-4, 0, 0), "r_hand": (30, 0, 0), "l_hand": (30, 0, 0), "r_leg": (-46, 0, 0), "r_knee": (40, 0, 0), "l_leg": (26, 0, 0)}
act(m, "special", 1.6, STANCE, [(.12, "ease_in", {**STANCE, "chest": (34, 0, 0), "hips.position": (0, -3, 0)}), (.5, "linear", SINK), (.72, "ease_out", SINK), (.95, "ease_in", RISE), (1.1, "ease_out", X), (1.3, "ease_in_out", X)])
MELT = {**STANCE, "root.position": (0, -34, 0), "chest": (70, 0, 20), "head": (30, 0, 30), "r_arm": (-150, 0, -30), "l_arm": (-120, 0, 50)}
die(m, STANCE, [(.25, "ease_in", {**STANCE, "chest": (-24, 0, 10), "head": (-30, 0, 0), "r_arm": (-20, 0, -70), "l_arm": (-20, 0, 70)}), (.9, "ease_in", MELT), (1, "linear", {**MELT, "root.position": (0, -46, 0)})])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 225 and r > 130)
