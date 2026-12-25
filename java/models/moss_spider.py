"""Laba Lumut (versi lain laba-laba): perutnya menyamar jadi batu berlumut lengkap dengan jamur menyala, kaki tebal seperti laba-laba lubang."""
from gerak import hold, sway
from monster import act, art, crawler, die, flesh, front, glow, raised, rock, scuttle, spread, steps

m = crawler("moss_spider", {
	"hide": "(#2a2622, #51463a, #85735a)",
	"stone": "(#3a4844, #687a6e, #9fae97)",
	"moss": "(#2f4a26, #5d8436, #9cc255)",
	"cap": "(#1f8f7a, #4fe0b0, #d2ffe2)",
	"stem": "(#a8a184, #dcd6b8, #f7f3dc)",
	"fang": "(#5a2a2c, #a4483c, #e88a5c)",
	"eye": "#8dffb8",
}, {
	"hide": flesh("hide", density=.24), "stone": rock("stone", "moss"), "moss": flesh("moss", density=.28), "cap": glow("cap"), "stem": flesh("stem", density=.1), "fang": flesh("fang"),
}, [art("mata", ["........", ".e....e.", "..eeee..", "..ebbe..", "........"], {"e": "eye", "b": "black"})],
	height=8, hips=4, pairs=[(-3.5, 38), (-1, 14), (1.5, -12), (4, -36)], upper=8, lower=9)

# Dada pendek, perut berbentuk bongkahan batu
m.cube("hips", (-4, 6, -4), (8, 5, 9), "hide")
m.cube("hips", (-3, 10.4, -3), (6, 1, 7), "moss")
m.cube("tail", (-7, 6, 4), (14, 9, 14), "stone")
m.cube("tail", (-5.4, 14.4, 5.4), (11, 3, 11), "stone", (0, 8, 0))
m.cube("tail", (-6, 15, 4.6), (7, 2, 8), "moss", (0, 0, 4))
m.cube("tail", (-1, 17, 9), (7, 1, 7), "moss", (0, 14, 0))
m.cube("tail", (6.4, 8, 7), (1, 7, 8), "moss", mirror=True)
m.cube("tail", (-3, 7, 17.4), (6, 5, 2), "hide")

# Jamur menyala di punggung
for x, z, h, w in ((-3.4, 7.6, 4, 4), (2.6, 11, 6, 5), (-2, 14, 3, 3), (4.4, 6.6, 2, 3)):
	m.cube("tail", (x - .5, 16, z - .5), (1, h, 1), "stem")
	m.cube("tail", (x - w / 2, 16 + h, z - w / 2), (w, 2, w), "cap")

# Kepala rendah: delapan mata, taring besar
m.cube("head", (-4, 6, -10), (8, 5, 6), "hide", chart=front("mata"))
m.cube("head", (-3, 10.6, -9), (6, 1, 5), "moss")
for x in (1, -3):
	m.cube("head", (x, 4, -12), (2, 4, 3), "hide", (-14, 0, 0))
	m.cube("head", (x + .5, 1.6, -12), (1, 3, 1), "fang", (-10, 0, 0))
m.cube("head", (4, 5, -11), (1, 2, 5), "hide", (0, -20, 0), mirror=True)

# Kaki: ruas atas mendatar, ruas bawah meruncing dengan gelang lumut
for i, (z, _) in enumerate(m.pairs):
	m.limb(f"leg{i}", (3.5, 7, z - 1), (9, 2, 2), "hide")
	m.limb(f"leg{i}", (8, 8.4, z - .5), (3, 1, 1), "moss")
	m.limb(f"shin{i}", (11, 1, z - 1), (2, 7, 2), "hide")
	m.limb(f"shin{i}", (11.5, -2, z - .5), (1, 3, 1), "fang")

BASE = {**spread(m, 28), "head": (0, 0, 0), "tail": (10, 0, 0)}
m.motion("idle", 4, {**{b: hold(v) for b, v in BASE.items()}, "root.position": sway(4, (0, 0, 0), (0, .5, 0)), "tail": sway(4, (10, 0, 0), (3, 0, 1), .15), "head": sway(4, (0, 0, 0), (3, 6, 0), .1, 16)})
W = .7
m.motion("walk", W, {**scuttle(m, BASE, W, 18, 16), "root.position": steps(W, .5), "hips": sway(W, (0, 0, 0), (0, 4, 2)), "tail": sway(W, (10, 0, 0), (3, 4, 3), .2), "head": sway(W, (0, 0, 0), (3, -4, 0))})
REAR = {**BASE, **spread(m, 28, lift={0: 46, 1: 22}), "hips.position": (0, 1, 3), "hips": (-26, 0, 0), "head": (-6, 0, 0), "tail": (30, 0, 0)}
BITE = {**BASE, **spread(m, 14, lift={0: 10}), "hips.position": (0, 1, -6), "hips": (12, 0, 0), "head": (16, 0, 0), "tail": (0, 0, 0)}
# Gigitan: kena di 0,45 detik (tick 9)
act(m, "attack", .9, BASE, [(.3, "ease_in", REAR), (.45, "ease_out", BITE), (.6, "ease_in_out", BITE)])
# Semprot jaring: perut ditekuk ke depan lewat bawah badan, lepas di 0,75 detik (tick 15)
CURL = {**BASE, **spread(m, 40), "hips.position": (0, 3, 0), "hips": (14, 0, 0), "head": (10, 0, 0), "tail": (-64, 0, 0)}
act(m, "special", 1.4, BASE, [(.35, "ease_in_out", {**BASE, **spread(m, 16), "hips.position": (0, -2, 0), "tail": (24, 0, 0)}), (.65, "ease_in", {**CURL, "tail": (-72, 0, 0)}), (.75, "ease_out", CURL), (1, "ease_in_out", {**CURL, "tail": (-52, 0, 0)})])
CURLED = {**spread(m, -46, -64), "hips": (0, 0, 180), "hips.position": (0, 4, 0), "tail": (20, 0, 0), "head": (20, 0, 0)}
die(m, BASE, [(.35, "ease_in", {**BASE, **spread(m, 50, 20), "hips.position": (0, 7, 0), "hips": (0, 0, 80)}), (.6, "ease_out", CURLED), (1, "linear", {**CURLED, **spread(m, -52, -78)})])

raised(m, 2)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 190 and b > 150 and g - r > 25)
