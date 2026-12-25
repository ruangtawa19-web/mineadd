"""Semut Pembantai: mob baru. Zirah merah tua, rahang sabit, badan depan terangkat seperti centaur. Saat sekarat memanggil kawanannya."""
from gerak import hold, sway
from monster import act, art, crawler, die, flesh, front, glow, raised, scuttle, spread, steps

SHELL = ("fill = shell; grain = grains.clustered; pattern border { paint = fill.light; width = 1px; edges = top; } "
	"pattern border { paint = fill.shadow; width = 1px; edges = bottom; } pattern ao { strength = 0.6; radius = 3u; }")
m = crawler("killer_ant", {
	"shell": "(#4c1420, #97262b, #dd5a3e)",
	"joint": "(#1d1a20, #38323b, #5f5560)",
	"horn": "(#8a5a3a, #cf9f63, #f5dba0)",
	"glow": "(#e07a1a, #ffb63d, #fff0b0)",
	"eye": "#ffb63d",
}, {
	"shell": SHELL, "joint": flesh("joint"), "horn": flesh("horn", density=.1), "glow": glow("glow"),
}, [art("wajah", ["........", "ee....ee", "bee..eeb", ".bb..bb."], {"e": "eye", "b": "black"})],
	height=8, hips=2.5, pairs=[(-1.5, 24), (1, -2), (3.5, -28)], upper=8, lower=9)
m.joint("chest", (0, 9, -3), "hips")
m.joints["head"] = ((0, 18, -5), "chest", "role = head;") # kepala menempel di dada yang terangkat
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_fang", (2 * x, 16, -10), "head")
	m.joint(s + "_feeler", (2 * x, 21, -9), "head")
	m.joint(s + "_claw", (3.5 * x, 15, -5), "chest")
	m.joint(s + "_hook", (6 * x, 9, -7), s + "_claw")
order = ["root", "hips", "chest", "head", "tail"]
m.joints = {**{k: m.joints[k] for k in order}, **{k: v for k, v in m.joints.items() if k not in order}}

# Perut besar berlapis pelat, garis menyala di sela-selanya
m.cube("hips", (-3, 6, -2), (6, 5, 7), "joint")
m.cube("hips", (-3.5, 9, -2.4), (7, 3, 7), "shell")
m.cube("tail", (-1.5, 7, 4), (3, 3, 3), "joint")
for z, w, h in ((6, 9, 8), (11, 11, 9), (16, 8, 7)):
	m.cube("tail", (-w / 2, 9 - h / 2, z), (w, h, 5), "shell")
m.cube("tail", (-4, 5.4, 10.4), (8, 7, 1), "glow")
m.cube("tail", (-3.5, 6, 15.6), (7, 6, 1), "glow")
m.cube("tail", (-1, 7.6, 21), (2, 2, 3), "horn", (20, 0, 0))
m.cube("tail", (-0.5, 12.6, 11.4), (1, 3, 4), "horn", (20, 0, 0))
m.cube("tail", (-0.5, 12, 7), (1, 2, 3), "horn", (20, 0, 0))

# Dada terangkat
m.cube("chest", (-2.5, 8, -6), (5, 9, 5), "joint", (10, 0, 0), (0, 9, -3))
m.cube("chest", (-4, 12, -7), (8, 6, 7), "shell")
m.cube("chest", (-3, 9, -7.4), (6, 2, 2), "shell")
m.cube("chest", (3.4, 15.4, -6), (3, 3, 5), "shell", (0, 0, -18), mirror=True)
m.cube("chest", (-1, 17, -2), (2, 3, 2), "horn", (24, 0, 0))

# Kepala segitiga lebar, rahang sabit
m.cube("head", (-4, 16, -11), (8, 5, 7), "shell", chart=front("wajah"))
m.cube("head", (-5, 18, -8), (10, 4, 4), "shell")
m.cube("head", (-2, 21, -10), (4, 1, 5), "horn")
m.cube("head", (-2, 15, -11), (4, 2, 5), "joint")
m.limb("fang", (1.4, 15, -14), (2, 2, 4), "horn", (0, -24, 0), (2, 16, -11))
m.limb("fang", (2.4, 15, -17), (2, 2, 4), "horn", (0, 26, 0), (3, 16, -14))
m.limb("feeler", (1.6, 21, -9.5), (1, 5, 1), "joint")
m.limb("feeler", (1.6, 25, -14), (1, 1, 5), "joint")
m.limb("feeler", (1.5, 25, -15), (1, 1, 1), "glow")

# Dua lengan sabit di dada, enam kaki penopang
m.limb("claw", (3, 9, -6), (2, 7, 2), "shell", (0, 0, -20), (3.5, 15, -5))
m.limb("hook", (5, 8, -13), (2, 2, 8), "shell")
m.limb("hook", (5.5, 6, -14.4), (1, 3, 2), "horn", (-24, 0, 0))
for i, (z, _) in enumerate(m.pairs):
	m.limb(f"leg{i}", (2, 7, z - 1), (9, 2, 2), "joint")
	m.limb(f"leg{i}", (5, 8, z - 1.5), (4, 2, 3), "shell")
	m.limb(f"shin{i}", (9.5, 1, z - 1), (2, 7, 2), "shell")
	m.limb(f"shin{i}", (10, -2, z - .5), (1, 3, 1), "horn")

BASE = {**spread(m, 28), "tail": (-8, 0, 0), "r_claw": (-10, 0, 0), "l_claw": (-10, 0, 0), "r_hook": (10, 0, 0), "l_hook": (10, 0, 0), "r_fang": (0, 0, 0), "l_fang": (0, 0, 0)}
chew = lambda s, k: {"r_fang": sway(s, (0, 6, 0), (0, k, 0)), "l_fang": sway(s, (0, -6, 0), (0, -k, 0)), "r_feeler": sway(s, (0, 0, 0), (12, 0, 8), .1), "l_feeler": sway(s, (0, 0, 0), (12, 0, -8), .35)}
m.motion("idle", 4, {**{b: hold(v) for b, v in BASE.items()}, **chew(4, 10), "root.position": sway(4, (0, 0, 0), (0, .4, 0)), "chest": sway(4, (0, 0, 0), (3, 0, 0)), "head": sway(4, (0, 0, 0), (4, 12, 4), .1, 16), "tail": sway(4, (-8, 0, 0), (4, 0, 0), .2), "r_claw": sway(4, (-10, 0, 0), (6, 0, 0), .2), "l_claw": sway(4, (-10, 0, 0), (6, 0, 0), .5)})
W = .55
m.motion("walk", W, {**scuttle(m, BASE, W, 22, 16), **chew(W, 10), "root.position": steps(W, .5), "chest": sway(W, (10, 0, 0), (3, 4, 0)), "head": sway(W, (-8, 0, 0), (2, -4, 0), .2), "tail": sway(W, (-10, 0, 0), (3, 5, 0), .2), "r_claw": sway(W, (-20, 0, 0), (10, 0, 0)), "l_claw": sway(W, (-20, 0, 0), (-10, 0, 0))})
OPEN = {**BASE, "hips.position": (0, 1, 3), "chest": (-20, 0, 0), "head": (-6, 0, 0), "r_fang": (0, -40, 0), "l_fang": (0, 40, 0), "r_claw": (-90, 0, -20), "l_claw": (-90, 0, 20), "tail": (6, 0, 0)}
SNAP = {**BASE, "hips.position": (0, -1, -6), "chest": (34, 0, 0), "head": (-14, 0, 0), "r_fang": (0, 26, 0), "l_fang": (0, -26, 0), "r_claw": (-40, 0, 10), "l_claw": (-40, 0, -10), "tail": (-20, 0, 0)}
# Capitan: kena di 0,45 detik (tick 9)
act(m, "attack", .9, BASE, [(.28, "ease_in", OPEN), (.45, "ease_out", SNAP), (.6, "ease_in_out", SNAP)])
# Memanggil kawanan: berdiri tinggi, perut diangkat, antena bergetar. Aromanya lepas di 1 detik (tick 20)
CALL = {**BASE, **spread(m, 40, lift={0: 10}), "hips.position": (0, 3, 0), "chest": (-26, 0, 0), "head": (-22, 0, 0), "tail": (-44, 0, 0), "r_claw": (-110, 0, -40), "l_claw": (-110, 0, 40), "r_fang": (0, -36, 0), "l_fang": (0, 36, 0)}
shake = lambda k: {**CALL, "head": (-22, 0, 8 * k), "r_feeler": (0, 0, 30 * k), "l_feeler": (0, 0, 30 * k), "tail": (-44, 6 * k, 0)}
act(m, "special", 1.8, BASE, [(.4, "ease_in_out", CALL)] + [(round(.55 + .15 * i, 2), "linear", shake(1 if i % 2 else -1)) for i in range(6)])
DEAD = {**spread(m, -50, -72), "hips": (0, 0, 176), "hips.position": (0, 5, 0), "chest": (10, 0, 0), "head": (-10, 0, 0), "tail": (10, 0, 0), "r_claw": (-60, 0, 0), "l_claw": (-60, 0, 0)}
die(m, BASE, [(.35, "ease_in", {**BASE, "hips.position": (0, 6, 0), "hips": (0, 0, 80), "chest": (-20, 0, 0)}), (.6, "ease_out", DEAD), (1, "linear", DEAD)])

raised(m, 2)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 215 and 110 < g and r - b > 75 and g - b > 70 and not (r < 250 and g > 195 and b > 150))
