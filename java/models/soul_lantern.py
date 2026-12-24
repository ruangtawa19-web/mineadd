"""Lentera Arwah: mob baru yang melayang. Kurungan besi berisi tengkorak berapi ungu, rantai putus menjuntai di bawahnya. Menembak bola arwah yang mengejar."""
from ashfox import Model
from gerak import frames, hold, sway
from manusia import metal
from monster import INK, act, art, bone, die, front, glow

m = Model("soul_lantern", {**INK,
	"iron": "(#25242e, #4a4a5c, #83859c)",
	"trim": "(#5a4a2e, #a08748, #e2cd86)",
	"bone": "(#8d8798, #cbc6cf, #f3eff0)",
	"soul": "(#7a3df0, #b98aff, #f0e4ff)",
	"eye": "#f0e4ff", "rim": "#7a3df0",
}, {
	"iron": metal("iron"), "trim": metal("trim"), "bone": bone("bone"), "soul": glow("soul"),
}, [art("wajah", [".bb..bb.", "bbebbebb", ".bb..bb.", "...bb...", "........", "b.b..b.b"], {"b": "black", "e": "eye"})])
m.joint("root", (0, 0, 0))
m.joint("hips", (0, 18, 0), "root", "role = hips;")
m.joint("cage", (0, 28, 0), "hips")
m.joint("head", (0, 18, 0), "hips", "role = head;")
m.joint("jaw", (0, 16, -1), "head")
m.joint("flame", (0, 23, 1), "head")
m.joint("door", (6, 18, -6), "cage")
CHAINS = [("a", -4, -4, 3), ("b", 4, -4, 2), ("c", 4, 4, 3), ("d", -4, 4, 2)]
for c, x, z, n in CHAINS:
	for i in range(n):
		m.joint(f"chain_{c}{i}", (x, 11 - 4 * i, z), f"chain_{c}{i - 1}" if i else "cage")

# Kurungan: atap bertingkat, alas, empat tiang, jeruji
m.cube("cage", (-7, 26, -7), (14, 2, 14), "iron")
m.cube("cage", (-5, 28, -5), (10, 2, 10), "iron")
m.cube("cage", (-3, 30, -3), (6, 2, 6), "trim")
m.cube("cage", (-7.4, 25.4, -7.4), (15, 1, 15), "trim")
m.cube("cage", (-7, 11, -7), (14, 2, 14), "iron")
m.cube("cage", (-5, 10, -5), (10, 1, 10), "trim")
for x in (-6.6, 4.6):
	for z in (-6.6, 4.6):
		m.cube("cage", (x, 13, z), (2, 13, 2), "iron")
for x in (-2, 1):
	m.cube("cage", (x, 13, 5.6), (1, 13, 1), "iron")
	m.cube("cage", (5.6, 13, x), (1, 13, 1), "iron")
	m.cube("cage", (-6.6, 13, x), (1, 13, 1), "iron")
m.cube("cage", (-1, 32, -2), (2, 4, 1), "iron")
m.cube("cage", (-1, 35, -2), (2, 1, 4), "iron")
m.cube("cage", (-1, 32, 1), (2, 4, 1), "iron")
for x, z in ((-8, -8), (6, -8), (-8, 6), (6, 6)):
	m.cube("cage", (x, 26.6, z), (2, 4, 2), "trim", (8 if z < 0 else -8, 0, -8 if x < 0 else 8))

# Pintu depan menggantung terbuka
m.cube("door", (-5, 13.4, -6.8), (1, 11, 1), "iron")
m.cube("door", (-1, 13.4, -6.8), (1, 11, 1), "iron")
m.cube("door", (-5, 13.4, -6.9), (10, 1, 1), "iron")
m.cube("door", (-5, 24, -6.9), (10, 1, 1), "iron")

# Tengkorak berapi
m.cube("head", (-4, 16, -4), (8, 6, 7), "bone", chart=front("wajah"))
m.cube("jaw", (-3, 14, -3.6), (6, 2, 5), "bone")
m.cube("flame", (-3.5, 20, -1.6), (7, 3, 5), "soul")
m.cube("flame", (-2.5, 22, 0), (3, 3, 3), "soul", (16, 0, 10))
m.cube("flame", (0.4, 21, 0), (2, 4, 3), "soul", (22, 0, -10))
m.cube("head", (-3.4, 15, 1), (7, 6, 3), "soul")

# Rantai putus
for c, x, z, n in CHAINS:
	for i in range(n):
		wide = i % 2
		m.cube(f"chain_{c}{i}", (x - (.5 if wide else 1), 7 - 4 * i if i < 2 else 0, z - (1 if wide else .5)), (1 if wide else 2, 4 if i < 2 else 3, 2 if wide else 1), "iron")

STANCE = {"door": (0, 74, 0)}
def dangle(s, base, k):
	return {f"chain_{c}{i}": sway(s, (base * (.6 if i else 1), 0, 0), (5 * k, 0, 6 * k), .13 * j + .18 * i) for j, (c, _, _, n) in enumerate(CHAINS) for i in range(n)}
fire = lambda s: {"flame": sway(s / 2, (0, 0, 0), (8, 0, 9))[:-1] + [(round(s / 2 + t, 3), v, c) for t, v, c in sway(s / 2, (0, 0, 0), (8, 0, 9))]}
m.motion("idle", 4, {**dangle(4, 0, 1), **fire(4), "root.position": sway(4, (0, 2, 0), (0, 1.6, 0)), "cage": sway(4, (0, 0, 0), (3, 0, 4), .2), "head": sway(4, (0, 0, 0), (4, 14, 3), .1, 16), "jaw": sway(4, (8, 0, 0), (6, 0, 0)), "door": sway(4, (0, 70, 0), (0, 12, 0), .3)})
m.motion("walk", 1.4, {**dangle(1.4, 22, 1.2), **fire(1.4), "root.position": sway(1.4, (0, 2, 0), (0, 1.2, 0)), "hips": sway(1.4, (14, 0, 0), (2, 0, 3)), "cage": sway(1.4, (0, 0, 0), (3, 0, 4), .2), "head": sway(1.4, (-10, 0, 0), (3, 0, 0), .1), "jaw": sway(1.4, (12, 0, 0), (8, 0, 0)), "door": sway(1.4, (0, 90, 0), (0, 14, 0), .3)})
# Bola arwah: mundur mengisi, lepas di 0,8 detik (tick 16)
BACK = {"root.position": (0, 3, 4), "hips": (-20, 0, 0), "head": (-8, 0, 0), "jaw": (6, 0, 0), "door": (0, 30, 0), "flame": (-20, 0, 0)}
BOO = {"root.position": (0, 1, -5), "hips": (18, 0, 0), "head.position": (0, 0, -6), "head": (-10, 0, 0), "jaw": (50, 0, 0), "door": (0, 130, 0), "flame": (40, 0, 0)}
act(m, "attack", 1.3, STANCE, [(.4, "ease_in_out", BACK), (.68, "ease_in", {**BACK, "hips": (-26, 0, 0)}), (.8, "ease_out", BOO), (1, "ease_in_out", BOO)])
# Ratapan: berputar makin cepat, gelombangnya lepas di 1,2 detik (tick 24)
spin = lambda t, y, k: (t, "linear", {"root.position": (0, 2 + 5 * k, 0), "cage": (0, y, 0), "head": (-20 * k, 0, 0), "jaw": (54 * k, 0, 0), "door": (0, 74 + 60 * k, 0), "flame": (0, 0, 0), **{f"chain_{c}0": ((-46 if z < 0 else 46) * k, 0, (-46 if x > 0 else 46) * k) for c, x, z, _ in CHAINS}})
act(m, "special", 1.9, STANCE, [spin(.3, 60, .3), spin(.6, 200, .6), spin(.9, 420, .9), spin(1.2, 720, 1), spin(1.55, 720, 1)])
# Jatuh ke lantai, api padam, atap terguling
CRASH = {"root.position": (0, -9, 0), "hips": (0, 0, 24), "cage": (0, 0, 6), "head.position": (0, -3, -2), "head": (20, 0, 20), "jaw": (40, 0, 0), "door": (0, 150, 0), "flame.position": (0, -5, 0), **{f"chain_{c}0": (80 if z > 0 else -80, 0, 0) for c, x, z, _ in CHAINS}}
die(m, STANCE, [(.15, "ease_in", {"root.position": (0, 5, 0), "hips": (0, 0, -14), "jaw": (50, 0, 0)}), (.55, "ease_out", CRASH), (.7, "ease_in", {**CRASH, "root.position": (0, -7, 0), "hips": (0, 0, 14)}), (.85, "linear", CRASH), (1, "linear", CRASH)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 225 and b - g > 10 and r > 100 and (r < 235 or b > 250))
