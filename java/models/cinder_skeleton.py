"""Tulang Bara (versi lain skeleton): tulangnya gosong, rusuknya jadi tungku menyala, rambut api di tengkorak, tombak panjang dari besi panas."""
from gerak import hold, sway
from manusia import metal
from monster import act, art, biped, bone, cloth, front, glow, stand, stride, topple

m = biped("cinder_skeleton", {
	"bone": "(#2b2426, #4e4342, #857369)",
	"ash": "(#4b4644, #7c736c, #b3a89b)",
	"iron": "(#2e3038, #565b66, #949aa3)",
	"fire": "(#f0541c, #ffa02e, #fff0a0)",
	"sash": "(#4a1a1c, #862a24, #c44a32)",
	"eye": "#fff0a0", "hot": "#ff9a2e",
}, {
	"bone": bone("bone"), "ash": bone("ash"), "iron": metal("iron"), "fire": glow("fire"), "sash": cloth("sash", "fill.light"),
}, [art("wajah", [".hh..hh.", ".he..eh.", ".hh..hh.", "...hh...", "........", ".h.hh.h."], {"h": "hot", "e": "eye"})], shoulder=5)
m.joint("spear", (5, 12, 0), "r_elbow")
m.joint("flame", (0, 31, 1), "head")
m.joint("sash", (0, 12, 0), "hips")

# Rusuk melingkari tungku
m.cube("chest", (-1, 12, 0.6), (2, 12, 2), "bone")
m.cube("chest", (-2.5, 16, -1.6), (5, 6, 3), "fire")
for y, w in ((21.6, 8), (19, 8), (16.4, 7), (14, 5)):
	m.cube("chest", (-w / 2, y, -2.6), (w, 1, 5), "ash" if w == 8 else "bone")
m.cube("chest", (-0.5, 15, -3), (1, 8, 1), "bone")
m.cube("chest", (-5, 23, -1.6), (10, 1, 3), "ash")
m.cube("hips", (-3, 11, -1.4), (6, 2, 3), "bone")
m.cube("sash", (-3.6, 10, -2), (7, 2, 4), "sash")
m.cube("sash", (-3, 3, -2.4), (3, 8, 1), "sash", (5, 0, 3))
m.cube("sash", (0, 5, 1.6), (3, 6, 1), "sash", (-5, 0, -3))

# Tengkorak dengan api mengalir ke belakang
m.cube("head", (-4, 25, -4), (8, 7, 8), "bone", chart=front("wajah", 0, 1))
m.cube("jaw", (-3, 23.6, -4), (6, 2, 6), "ash")
for x, y, z, w, h, d, r in ((-3, 31, -3, 6, 2, 6, 0), (-2, 32.6, -1, 4, 3, 4, 16), (-3.4, 30, 3, 3, 4, 2, 30), (0.6, 30, 3, 3, 5, 2, 36), (-1, 35, 1, 2, 3, 2, 30)):
	m.cube("flame", (x, y, z), (w, h, d), "fire", (r, 0, 0), (0, y, z + d / 2))

# Anggota badan, zirah bahu besi
m.limb("arm", (4, 17, -1), (2, 7, 2), "bone")
m.cube("r_arm", (3.6, 20.6, -2.4), (5, 4, 5), "iron", (0, 0, 10))
m.cube("r_arm", (6, 24, -0.6), (1, 3, 1), "iron", (0, 0, -20))
m.limb("elbow", (4, 11, -1), (2, 7, 2), "ash")
m.limb("elbow", (3.5, 13, -1.5), (3, 3, 3), "iron")
m.limb("leg", (1, 6, -1), (2, 6, 2), "bone")
m.limb("knee", (1, 0, -1), (2, 6, 2), "ash")
m.limb("knee", (0.5, 3, -1.6), (3, 3, 3), "iron")
m.limb("knee", (0.6, 0, -2.6), (3, 1, 4), "bone")

# Tombak: gagang lurus ke depan, mata daun menyala
m.cube("spear", (4.5, 11.5, -20), (1, 1, 34), "iron")
m.cube("spear", (4, 11, -21), (2, 2, 2), "iron")
m.cube("spear", (3.5, 11.5, -26), (3, 1, 5), "fire")
m.cube("spear", (4, 11.5, -29), (2, 1, 3), "fire")
m.cube("spear", (4.5, 11.5, -31), (1, 1, 2), "fire")
m.cube("spear", (4.2, 8, -19), (1, 4, 1), "sash")
m.cube("spear", (4, 11, 13), (2, 2, 2), "ash")

STANCE = {"chest": (6, -14, 0), "head": (-4, 14, 0), "r_arm": (-14, 0, -8), "r_elbow": (-50, 0, 0), "spear": (-4, 0, 0), "l_arm": (-20, 0, 8), "l_elbow": (-50, 0, 0), "r_leg": (10, 0, 0), "l_leg": (-12, 0, 0), "l_knee": (10, 0, 0), "flame": (6, 0, 0)}
burn = lambda s, k: {"flame": sway(s / 4, (6 * k, 0, 0), (7, 0, 6), .1)[:-1] + [(round(s / 4 + t, 3), v, c) for t, v, c in sway(s / 4, (6 * k, 0, 0), (7, 0, -6), .1)[:-1]] + [(round(s / 2 + t, 3), v, c) for t, v, c in sway(s / 2, (6 * k, 0, 0), (7, 0, 6), .1)], "sash": sway(s, (4 * k, 0, 0), (4, 0, 2), .3)}
stand(m, STANCE, burn(4, 1))
stride(m, STANCE, burn(.85, 4), .85, 32, .5, 8, 8)
# Tusukan panjang: kena di 0,45 detik (tick 9)
act(m, "attack", .95, STANCE, [(.28, "ease_in", {"hips.position": (0, -1, 3), "chest": (0, -48, 0), "head": (0, 46, 0), "r_arm": (40, 0, -10), "r_elbow": (-110, 0, 0), "spear": (-20, 0, 0), "l_arm": (-60, 0, 20), "r_leg": (24, 0, 0), "l_leg": (-20, 0, 0)}),
	(.45, "ease_out", {"hips.position": (0, -2, -6), "chest": (22, 36, 0), "head": (-18, -32, 0), "jaw": (24, 0, 0), "r_arm": (-82, 0, 0), "r_elbow": (-6, 0, 0), "spear": (66, 0, 0), "l_arm": (40, 0, 20), "r_leg": (-46, 0, 0), "r_knee": (40, 0, 0), "l_leg": (40, 0, 0), "flame": (50, 0, 0)}),
	(.62, "ease_in_out", {"hips.position": (0, -2, -5), "chest": (20, 30, 0), "head": (-16, -26, 0), "r_arm": (-78, 0, 0), "r_elbow": (-10, 0, 0), "spear": (66, 0, 0), "l_arm": (30, 0, 20), "r_leg": (-42, 0, 0), "r_knee": (38, 0, 0), "l_leg": (36, 0, 0), "flame": (30, 0, 0)})])
# Batuk bara: tungku dadanya membusung, lalu memuntahkan tiga bola api di 0,9, 1,1, dan 1,3 detik (tick 18, 22, 26)
PUFF = {"hips.position": (0, 1, 2), "chest": (-26, 0, 0), "head": (-12, 0, 0), "jaw": (10, 0, 0), "r_arm": (10, 0, -44), "l_arm": (10, 0, 44), "r_elbow": (-30, 0, 0), "l_elbow": (-30, 0, 0), "flame": (-14, 0, 0)}
SPIT = {"hips.position": (0, -1, -2), "chest": (20, 0, 0), "head": (-16, 0, 0), "jaw": (46, 0, 0), "r_arm": (30, 0, -30), "l_arm": (30, 0, 30), "r_elbow": (-20, 0, 0), "l_elbow": (-20, 0, 0), "flame": (44, 0, 0)}
HALF = {**SPIT, "chest": (6, 0, 0), "jaw": (20, 0, 0)}
act(m, "special", 1.8, STANCE, [(.4, "ease_in_out", PUFF), (.78, "ease_in", {**PUFF, "chest": (-32, 0, 0)}), (.9, "ease_out", SPIT), (1, "linear", HALF), (1.1, "linear", SPIT), (1.2, "linear", HALF), (1.3, "linear", SPIT), (1.5, "ease_in_out", SPIT)])
topple(m, STANCE, extra={"spear": (60, 0, 0)})

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 220 and r - b > 80)
