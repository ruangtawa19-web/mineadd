"""Creeper Spora (versi lain creeper): kepalanya tertutup payung jamur raksasa, kantong spora membengkak di badan. Meledak jadi awan racun."""
from gerak import hold, sway
from monster import act, art, biped, die, flesh, front, glow, steps

m = biped("spore_creeper", {
	"skin": "(#365c3c, #6a9c58, #a8cf80)",
	"cap": "(#5c1f4d, #a03a72, #dd7a9c)",
	"gill": "(#8f7a86, #d3c0b8, #f6ecdc)",
	"spore": "(#b8d63a, #e4ff70, #fbffd2)",
	"foot": "(#2a2f2c, #485247, #6f7b62)",
	"eye": "#e4ff70",
}, {
	"skin": flesh("skin", density=.26), "cap": flesh("cap", "fill.light", .1, 4), "gill": flesh("gill", density=.1), "spore": glow("spore"), "foot": flesh("foot"),
}, [art("wajah", [".bb..bb.", ".be..eb.", "...bb...", "..bbbb..", "..bbbb..", "..b..b.."], {"b": "black", "e": "eye"})], shoulder=4, hip=2.4, leg=6, neck=18)
m.joint("cap", (0, 25, 0), "head")
m.joint("sac", (0, 13, 0), "chest")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_back", (2.4 * x, 6, 2), "hips")

# Badan ramping, kantong spora di dada dan punggung
m.cube("chest", (-4, 6, -2), (8, 12, 4), "skin")
m.cube("sac", (-3, 9, -3.6), (6, 6, 2), "spore")
m.cube("sac", (-3.5, 14.4, -3.9), (7, 1, 3), "skin")
m.cube("sac", (-3.5, 8.4, -3.9), (7, 1, 3), "skin")
m.cube("sac", (-0.5, 9, -4), (1, 6, 1), "skin")
m.cube("sac", (-3, 11, 1.6), (4, 5, 2), "spore", (0, 0, 8))
m.cube("chest", (3, 8, -1.4), (4, 1, 4), "cap", (0, 0, 8))
m.cube("chest", (3.4, 12, -1.8), (3, 1, 3), "cap", (0, 0, 10))
m.cube("chest", (-7, 10, -1), (4, 1, 4), "cap", (0, 0, -8))

# Kepala dan payung jamur bertingkat
m.cube("head", (-4, 18, -4), (8, 8, 8), "skin", chart=front("wajah", 0, 1))
m.cube("cap", (-7, 25, -7), (14, 1, 14), "gill")
m.cube("cap", (-8, 26, -8), (16, 3, 16), "cap")
m.cube("cap", (-6, 29, -6), (12, 3, 12), "cap")
m.cube("cap", (-3.5, 32, -3.5), (7, 2, 7), "cap")
m.cube("cap", (-8.4, 23.6, -8.4), (4, 3, 4), "cap", (0, 0, 6))
for x, y, z, w, h, d in ((-5, 28.4, -8.6, 3, 1, 1), (2, 27, -8.5, 4, 2, 1), (-8.5, 27, 0, 1, 2, 4), (7.6, 27, -3, 1, 2, 3), (-4, 31.6, -5, 3, 1, 3), (1, 33.6, -1, 2, 1, 2), (3, 31.5, 1, 2, 1, 3)):
	m.cube("cap", (x, y, z), (w, h, d), "spore")
m.cube("cap", (3, 34, 0), (1, 3, 1), "gill")
m.cube("cap", (2, 36, -1), (3, 2, 3), "cap")

# Empat kaki akar
for bone, z in (("leg", -5), ("back", 1)):
	m.limb(bone, (0.4, 0, z), (4, 6, 4), "skin")
	m.limb(bone, (0.2, 0, z - (.6 if z < 0 else -.6)), (4, 2, 4), "foot")

STANCE = {"head": (2, 0, 0), "cap": (0, 0, 3), "r_arm": (0, 0, 0)}
m.motion("idle", 4, {"chest": sway(4, (0, 0, 0), (1.5, 0, 1.5)), "head": sway(4, (2, 0, 0), (2, 6, 2), .1, 16), "cap": sway(4, (0, 0, 3), (3, 0, 3), .25), "sac.position": sway(1, (0, 0, 0), (0, 0, -.4))[:-1] + [(4, (0, 0, 0), "linear")]})
W = .8
m.motion("walk", W, {"root.position": steps(W, .5), "hips": sway(W, (4, 0, 0), (0, 4, 3)), "head": sway(W, (-2, 0, 0), (0, -4, 3)), "cap": sway(W, (-4, 0, 0), (4, 0, 5), .2),
	"r_leg": sway(W, (0, 0, 0), (-34, 0, 0)), "l_leg": sway(W, (0, 0, 0), (34, 0, 0)), "r_back": sway(W, (0, 0, 0), (34, 0, 0)), "l_back": sway(W, (0, 0, 0), (-34, 0, 0))})
# Sundulan payung: kena di 0,45 detik (tick 9)
act(m, "attack", .9, STANCE, [(.28, "ease_in", {"hips": (-10, 0, 0), "head": (-26, 0, 0), "cap": (-10, 0, 0)}), (.45, "ease_out", {"hips": (22, 0, 0), "hips.position": (0, 0, -2), "head": (44, 0, 0), "cap": (14, 0, 0), "r_leg": (-20, 0, 0), "l_leg": (-20, 0, 0)})])
# Mengembung sebelum meledak: makin cepat bergetar sampai 1,5 detik (tick 30)
beat = lambda t, k, r: (t, "linear", {"hips.position": (0, -1.5 * k, 0), "chest": (6 * k, 0, r), "head": (-12 * k, 0, -r), "cap": (-10 * k, r, r), "sac.position": (0, 0, -1.6 * k), "r_leg": (0, 0, -10 * k), "l_leg": (0, 0, 10 * k), "r_back": (0, 0, -10 * k), "l_back": (0, 0, 10 * k)})
act(m, "special", 1.6, STANCE, [beat(.25, .4, 3), beat(.5, .6, -4), beat(.7, .7, 5), beat(.88, .8, -6), beat(1.03, .9, 7), beat(1.15, 1, -8), beat(1.26, 1, 8), beat(1.36, 1, -8), beat(1.45, 1.2, 8)])
FLAT = {"hips.position": (0, -4, -2), "hips": (84, 0, 0), "head": (10, 20, 0), "cap": (18, 0, 16), "r_leg": (10, 0, 0), "l_leg": (-10, 0, 0)}
die(m, STANCE, [(.3, "ease_in", {"hips": (-10, 0, 8), "head": (-14, 0, 10), "cap": (-10, 0, 0)}), (.75, "ease_out", FLAT), (1, "linear", FLAT)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 205 and r > 175 and g - b > 40)
