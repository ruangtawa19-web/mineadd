"""Kambing Guntur: mob zona Storm. Ibex jantan: badan gempal, leher tebal, kaki pendek, tanduk melengkung ke belakang sepanjang badannya. Ruas tanduknya menyimpan petir."""
import math

from gerak import hold, sway
from monster import act, art, beast, bone, die, flesh, front, glow, steps

m = beast("storm_ibex", {
	"coat": "(#2f3550, #56608a, #8f9cc8)", "dark": "(#1a1c2e, #30344e, #525a80)", "belly": "(#8f94ac, #c8cde0, #f2f4ff)",
	"horn": "(#4a4048, #7f7078, #bcaaa8)", "glow": "(#ffc62a, #fff06e, #fffbd0)", "hoof": "(#15161f, #2a2c3a, #4a4e62)", "eye": "#fff06e",
}, {"coat": flesh("coat", density=.24), "dark": flesh("dark"), "belly": flesh("belly", density=.14), "horn": bone("horn"), "glow": glow("glow"), "hoof": bone("hoof")},
	[art("mata", ["......", "e....e", "b....b"], {"e": "eye", "b": "black"})],
	shoulder=(13, -6), rump=(13, 7), fore=3.4, hind=3.2, neck=(0, 19, -10))
m.joint("beard", (0, 15, -14), "jaw")

m.cube("chest", (-5, 9, -9), (10, 10, 10), "coat")
m.cube("chest", (-4.6, 9.6, 0), (9, 9, 6), "coat")
m.cube("hips", (-5, 10, 4), (10, 9, 7), "coat")
m.cube("chest", (-4, 8, -8), (8, 2, 13), "belly")
m.cube("chest", (-4, 10, -10), (8, 8, 2), "dark")
m.cube("chest", (-1, 18.6, -8), (2, 1, 13), "dark")
m.cube("hips", (-1, 18.6, 4), (2, 1, 7), "dark")
for z in (-5, 0, 6):
	m.cube("chest" if z < 4 else "hips", (4.4, 12, z), (1, 1, 4), "glow", (30, 0, 0), mirror=True)
	m.cube("chest" if z < 4 else "hips", (4.4, 14, z + 2), (1, 1, 4), "glow", (-30, 0, 0), mirror=True)
m.cube("chest", (-3.5, 13, -14), (7, 9, 7), "coat", (-24, 0, 0))
m.cube("chest", (-4, 12, -12), (8, 5, 4), "dark", (-10, 0, 0))
# Kepala
m.cube("head", (-3, 18, -17), (6, 6, 8), "coat", chart=front("mata", 0, 1))
m.cube("head", (-2, 17.6, -21), (4, 4, 5), "belly")
m.cube("head", (-1.5, 20.6, -21.4), (3, 1, 2), "dark")
m.cube("head", (3, 21, -12), (4, 2, 2), "coat", (0, -20, -16), mirror=True)
m.cube("jaw", (-1.5, 16, -20), (3, 2, 7), "dark")
m.cube("beard", (-1, 10.6, -18), (2, 6, 3), "dark")
# Tanduk lima ruas mengikuti busur, gelang menyala di tiap sambungan
y, z, turn = 23.0, -14.0, -20.0
for i, (n, w) in enumerate(((5, 3), (5, 3), (5, 2), (5, 2), (4, 1))):
	x = 1 + i * .7
	a = math.radians(turn)
	m.cube("head", (x, y, z), (w, n, w), "horn", (-turn, 0, -8), (x + w / 2, y, z + w / 2), mirror=True)
	m.cube("head", (x - .5, y + n * .45, z - .5), (w + 1, 1, w + 1), "glow", (-turn, 0, -8), (x + w / 2, y, z + w / 2), mirror=True)
	y, z, turn = y + math.cos(a) * (n - .6), z + math.sin(a) * (n - .6), turn + 32
# Kaki
m.limb("fore", (1.6, 6, -8), (4, 9, 5), "coat")
m.limb("wrist", (2.2, 1, -7.4), (3, 6, 3), "dark")
m.limb("wrist", (1.8, 0, -8), (4, 2, 4), "hoof")
m.limb("hind", (1.4, 6, 4), (4, 9, 7), "coat")
m.limb("hock", (1.8, 1, 6.4), (3, 6, 3), "dark")
m.limb("hock", (1.4, 0, 5.4), (4, 2, 4), "hoof")
m.cube("tail", (-1, 14, 10), (2, 5, 2), "dark", (30, 0, 0))

STANCE = {"head": (4, 0, 0), "tail": (0, 0, 0)}
at = lambda b: STANCE.get(b, (0, 0, 0))
m.motion("idle", 4, {"chest": sway(4, (0, 0, 0), (1, 0, 0)), "head": sway(4, at("head"), (5, 12, 0), .1, 16), "jaw": sway(4, (3, 0, 0), (3, 0, 0)), "beard": sway(4, (0, 0, 0), (8, 0, 5), .2), "tail": sway(4, (0, 0, 0), (0, 0, 16), .3)})
W = .7
leg = lambda v, p: sway(W, (0, 0, 0), (v, 0, 0), p)
m.motion("walk", W, {"root.position": steps(W, .7), "chest": sway(W, (0, 0, 0), (3, 0, 2)), "head": sway(W, (8, 0, 0), (5, 0, 0), .2), "beard": sway(W, (10, 0, 0), (12, 0, 0), .3),
	"r_fore": leg(34, 0), "l_fore": leg(34, .5), "r_hind": leg(32, .5), "l_hind": leg(32, 0), "r_wrist": sway(W, (16, 0, 0), (16, 0, 0), .3), "l_wrist": sway(W, (16, 0, 0), (16, 0, 0), .8), "r_hock": sway(W, (12, 0, 0), (12, 0, 0), .8), "l_hock": sway(W, (12, 0, 0), (12, 0, 0), .3), "tail": sway(W, (-10, 0, 0), (6, 0, 6))})
REAR = {**STANCE, "hips.position": (0, 2, 2), "hips": (-38, 0, 0), "head": (34, 0, 0), "r_fore": (-50, 0, 0), "l_fore": (-36, 0, 0), "r_wrist": (80, 0, 0), "l_wrist": (70, 0, 0), "r_hind": (38, 0, 0), "l_hind": (38, 0, 0)}
BUTT = {**STANCE, "hips.position": (0, -1, -7), "hips": (6, 0, 0), "head": (52, 0, 0), "r_fore": (-24, 0, 0), "l_fore": (10, 0, 0), "r_hind": (26, 0, 0), "l_hind": (34, 0, 0)}
# Berdiri lalu membenturkan tanduk seperti ibex berkelahi: kena di 0,55 detik (tick 11)
act(m, "attack", 1.1, STANCE, [(.36, "ease_in_out", REAR), (.55, "ease_in", BUTT), (.7, "ease_in_out", BUTT)])
# Memanggil petir: berdiri di kaki belakang, tanduk bergetar, kaki depan menghentak di 1 detik (tick 20)
CALL = {**REAR, "hips": (-50, 0, 0), "head": (10, 0, 0), "jaw": (26, 0, 0), "r_hind": (50, 0, 0), "l_hind": (50, 0, 0)}
STOMP = {**STANCE, "hips.position": (0, -1, -2), "hips": (4, 0, 0), "head": (20, 0, 0), "r_fore": (-10, 0, 0), "l_fore": (-10, 0, 0)}
act(m, "special", 2, STANCE, [(.4, "ease_in_out", CALL), *[(round(.5 + .1 * i, 2), "linear", {**CALL, "head": (10, 0, 7 if i % 2 else -7)}) for i in range(4)], (1, "ease_in", STOMP), (1.6, "ease_in_out", {**STOMP, "head": (-10, 0, 0), "jaw": (20, 0, 0)})])
SIDE = {"hips.position": (0, -8, 0), "hips": (0, 0, 86), "head": (10, 14, 0), "jaw": (16, 0, 0), "r_fore": (-20, 0, 0), "l_fore": (-44, 0, 0), "r_hind": (26, 0, 0), "l_hind": (8, 0, 0)}
die(m, STANCE, [(.3, "ease_in", {**STANCE, "hips.position": (0, -2, 0), "hips": (8, 0, 14), "head": (-20, 0, 0), "r_fore": (-40, 0, 0)}), (.65, "ease_out", SIDE), (1, "linear", SIDE)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 240 and g > 185 and g - b > 35)
