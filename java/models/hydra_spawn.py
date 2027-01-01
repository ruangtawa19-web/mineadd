"""Anak Hydra: mob zona Sisik. Ular berkepala dua yang menetas dari sisik induknya: badan melingkar, dua leher bercabang dari satu dada, warna sama dengan bos Kepala Hydra."""
from ashfox import Model
from gerak import hold, sway
from monster import INK, act, bone, die, flesh, front, glow

SCALE = ("fill = scale; grain = grains.clustered; pattern blotch { paint = fill.light; scale = (2px, 1px, 2px); density = 0.12; phase = 4; } "
	"pattern blotch { paint = fill.shadow; scale = (2px, 1px, 2px); density = 0.12; phase = 9; } pattern border { paint = fill.shadow; width = 1px; edges = bottom; } pattern ao { strength = 0.6; radius = 3u; }")
m = Model("hydra_spawn", {**INK,
	"scale": "(#17132a, #433a66, #9084c4)", "belly": "(#5a5278, #a89cc8, #e0d6f4)", "glow": "(#5a1fd0, #7c3cff, #a878ff)",
	"gum": "(#4a1040, #862a72, #bc58a4)", "fang": "(#b8b09c, #ece6d0, #fffdf0)", "eye": "(#ffc83a, #ffe070, #fff6c0)",
}, {"scale": SCALE, "belly": flesh("belly", density=.12), "glow": glow("glow"), "gum": bone("gum"), "fang": bone("fang"), "eye": glow("eye")})
m.joint("root", (0, 0, 0))
m.joint("hips", (0, 4, 2), "root", "role = hips;")
m.joint("chest", (0, 6, 0), "hips")
m.joint("tail", (0, 3, 7), "hips")
m.joint("tail2", (0, 3, 15), "tail")
m.joint("tail3", (0, 2.5, 23), "tail2")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_neck", (2.5 * x, 14, 0), "chest")
	m.joint(s + "_throat", (4 * x, 21, -1), s + "_neck")
	m.joint(s + "_head", (4.5 * x, 27, -2), s + "_throat", "role = head;" if s == "r" else "")
	m.joint(s + "_jaw", (4.5 * x, 26.5, -3), s + "_head")

# Badan tegak di depan, perut berpelat
m.cube("hips", (-5, 0, -3), (10, 7, 10), "scale")
m.cube("chest", (-4.5, 5, -4), (9, 10, 8), "scale", (-6, 0, 0))
m.cube("chest", (-3, 4, -5.4), (6, 10, 2), "belly", (-6, 0, 0))
m.cube("chest", (-4, 13, -3), (8, 4, 6), "scale")
for y in (6, 9, 12):
	m.cube("chest", (-1, y, 3.4), (2, 2, 3), "glow", (30, 0, 0))
# Ekor
for part, z, w, h in (("tail", 6, 8, 6), ("tail2", 14, 6, 5), ("tail3", 22, 4, 4)):
	m.cube(part, (-w / 2, 0, z), (w, h, 9), "scale")
	m.cube(part, (-1, h - .4, z + 1), (2, 2, 2), "glow", (30, 0, 0))
	m.cube(part, (-1, h - .4, z + 5), (2, 2, 2), "glow", (30, 0, 0))
m.cube("tail3", (-1, 1, 30), (2, 2, 5), "glow")

# Dua leher dan kepala
m.limb("neck", (.8, 13, -2.4), (5, 9, 5), "scale", (0, 0, -12), (2.5, 14, 0))
m.limb("neck", (1.6, 13, -3.4), (3, 8, 2), "belly", (0, 0, -12), (2.5, 14, 0))
m.limb("throat", (2, 20, -3), (4, 8, 4), "scale")
m.limb("throat", (2.6, 20, -4), (3, 7, 2), "belly")
m.limb("throat", (3.5, 22, .6), (1, 3, 2), "glow", (30, 0, 0))
m.limb("head", (1.5, 26, -8), (6, 4, 8), "scale")
m.limb("head", (2, 26.2, -13), (5, 3, 6), "scale")
m.limb("head", (1.2, 29, -7), (2, 1, 5), "belly", (6, 0, 0))
m.limb("head", (5.8, 29, -7), (2, 1, 5), "belly", (6, 0, 0))
m.limb("head", (7, 27.4, -6.6), (1, 2, 2), "eye")
m.limb("head", (1, 27.4, -6.6), (1, 2, 2), "eye")
for x in (1.6, 6):
	m.limb("head", (x, 29, -2), (1, 2, 6), "glow", (24, 0, 0))
	m.limb("head", (x + .1, 24.4, -12.6), (1, 2, 1), "fang")
m.limb("jaw", (2, 24.4, -12), (5, 2, 11), "scale")
m.limb("jaw", (2.4, 25.6, -11.6), (4, 1, 9), "gum")

STANCE = {"chest": (-8, 0, 0), "r_neck": (14, 0, 16), "l_neck": (14, 0, -16), "r_throat": (-14, 0, -8), "l_throat": (-14, 0, 8), "r_head": (10, 0, 0), "l_head": (10, 0, 0), "r_jaw": (4, 0, 0), "l_jaw": (4, 0, 0), "tail": (0, 20, 0), "tail2": (0, 34, 0), "tail3": (0, 40, 0)}
at = lambda b: STANCE.get(b, (0, 0, 0))
def weave(s, k):
	"""Kedua leher meliuk bergantian, tidak pernah serempak."""
	out = {}
	for side, phase, q in (("r", 0, 1), ("l", .4, -1)):
		out |= {f"{side}_neck": sway(s, at(side + "_neck"), (7 * k, 5, 5 * q), phase), f"{side}_throat": sway(s, at(side + "_throat"), (8 * k, 8 * q, 4), (phase + .2) % 1), f"{side}_head": sway(s, at(side + "_head"), (6 * k, 10 * q, 0), (phase + .35) % 1), f"{side}_jaw": sway(s, (8, 0, 0), (6, 0, 0), phase)}
	return out
m.motion("idle", 4, {**weave(4, 1), "hips": hold((0, 0, 0)), "chest": sway(4, at("chest"), (2, 0, 2)), "tail": sway(4, at("tail"), (0, 5, 0)), "tail2": sway(4, at("tail2"), (0, 7, 0), .2), "tail3": sway(4, at("tail3"), (0, 12, 0), .4)})
W = .9
m.motion("walk", W, {**weave(W, .8), "hips": sway(W, (0, 0, 0), (0, 10, 0)), "chest": sway(W, (6, 0, 0), (2, -10, 0)), "tail": sway(W, (0, 0, 0), (0, 24, 0), .15), "tail2": sway(W, (0, 0, 0), (0, 32, 0), .35), "tail3": sway(W, (0, 0, 0), (0, 36, 0), .55)})
def rear(s): return {f"{s}_neck": (-30, 0, 14 if s == "r" else -14), f"{s}_throat": (-34, 0, 0), f"{s}_head": (50, 0, 0), f"{s}_jaw": (30, 0, 0)}
def lunge(s, jaw): return {f"{s}_neck": (62, 0, -2 if s == "r" else 2), f"{s}_throat": (24, 0, 0), f"{s}_head": (-74, 0, 0), f"{s}_jaw": (jaw, 0, 0)}
# Dua patukan beruntun: kepala kanan kena di 0,45 detik (tick 9), kepala kiri di 0,8 detik (tick 16)
act(m, "attack", 1.3, STANCE, [(.28, "ease_in", {**STANCE, **rear("r")}), (.42, "ease_in", {**STANCE, **lunge("r", 40), **rear("l"), "chest": (14, 0, 0)}), (.48, "ease_out", {**STANCE, **lunge("r", 0), **rear("l"), "chest": (16, 0, 0)}),
	(.62, "ease_in", {**STANCE, **rear("l"), "chest": (4, 0, 0)}), (.77, "ease_in", {**STANCE, **lunge("l", 40), "chest": (16, 0, 0)}), (.84, "ease_out", {**STANCE, **lunge("l", 0), "chest": (18, 0, 0)}), (1, "ease_in_out", {**STANCE, **lunge("l", 0), "chest": (14, 0, 0)})])
# Hujan racun bersilang: kedua kepala menarik napas, lalu bergantian menyembur dari tick 18 sampai 38
IN = {**STANCE, **rear("r"), **rear("l"), "chest": (-20, 0, 0)}
def spit(s):
	o = "l" if s == "r" else "r"
	return {**STANCE, "chest": (4, 0, 0), f"{s}_neck": (34, 0, 10 if s == "r" else -10), f"{s}_throat": (4, 0, 0), f"{s}_head": (-34, 0, 0), f"{s}_jaw": (50, 0, 0), f"{o}_neck": (-6, 0, 16 if o == "r" else -16), f"{o}_throat": (-20, 0, 0), f"{o}_head": (26, 0, 0), f"{o}_jaw": (14, 0, 0)}
act(m, "special", 2.5, STANCE, [(.5, "ease_in_out", IN), (.75, "linear", IN)] + [(round(.9 + .2 * i, 2), "ease_in_out", spit("rl"[i % 2])) for i in range(6)])
FLAT = {**STANCE, "chest": (74, 0, 0), "hips.position": (0, -1, 0), "r_neck": (16, 0, 40), "l_neck": (16, 0, -40), "r_throat": (0, 0, 20), "l_throat": (0, 0, -20), "r_head": (-84, 0, 30), "l_head": (-84, 0, -30), "r_jaw": (30, 0, 0), "l_jaw": (24, 0, 0)}
die(m, STANCE, [(.35, "ease_in_out", {**IN, "r_neck": (-20, 0, 40), "l_neck": (-20, 0, -40)}), (.75, "ease_in", FLAT), (1, "linear", FLAT)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: (b > 195 and r < 190 and b - g > 70) or (r > 240 and g > 190 and b < 205))
