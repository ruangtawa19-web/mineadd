"""Naga Kubur, penjaga lantai 99: naga bersayap berkepala satu yang mati lama sekali dan belum berhenti bergerak. Acuan nyata: rangka Spinosaurus dan Quetzalcoatlus, bangkai paus di dasar laut (kulit tersisa menggantung di rusuk), tengkorak buaya, dan tanduk kudu.

Siluet: sayap robek setengah terangkat, rusuk terbuka dengan bara merah di dalamnya, moncong tengkorak panjang bertanduk. Sengaja jauh dari Hydra: tulang pucat dan merah darah, satu leher, dua sayap. Detik kena harus sama dengan tick di com.mineadd.entity.boss.GraveDragon."""
from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, act, bone, flesh, glow

m = Model("grave_dragon", {
	"ink": "(#0c0709, #170d10, #26161a)", "black": "#0c0709",
	"bone": "(#5c5042, #a3947a, #ded2b4)", "old": "(#3a3029, #6e6050, #a08f76)",
	"rot": "(#1c0a0d, #3a1418, #642628)", "web": "(#1a0b10, #34151c, #5a2830)", "horn": "(#17110f, #2f2520, #57473c)",
	"blood": "(#a80f14, #ff3420, #ffb48c)", "tooth": "(#8f8672, #d6ccb2, #fbf6e6)",
}, {
	"bone": f"fill = bone; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (3px, 2px, 3px); density = .22; phase = 3; }} pattern border {{ paint = fill.shadow; width = 1px; edges = bottom; }} {AO}",
	"old": bone("old"), "rot": flesh("rot", density=.28), "horn": bone("horn"), "blood": glow("blood"), "tooth": bone("tooth"),
	"web": "fill = web; grain = grains.clustered; pattern stripe { paint = fill.shadow; axis = x; period = 5px; width = 1px; } pattern blotch { paint = fill.light; scale = (2px, 2px, 4px); density = .14; phase = 6; }",
	"void": "fill = ink; grain = grains.clustered;",
})
N_NECK, N_TAIL = 4, 5
m.joint("root", (0, 0, 0))
m.joint("hips", (0, 34, 14), "root", "role = hips;")
m.joint("chest", (0, 36, 2), "hips")
for i in range(N_NECK):
	m.joint(f"neck{i}", (0, 40, -16 - 11 * i), f"neck{i - 1}" if i else "chest")
m.joint("head", (0, 40, -60), f"neck{N_NECK - 1}", "role = head;")
m.joint("jaw", (0, 38, -63), "head")
for i in range(N_TAIL):
	m.joint(f"tail{i}", (0, 34, 26 + 15 * i), f"tail{i - 1}" if i else "hips")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_wing", (9 * x, 46, -8), "chest")
	m.joint(s + "_elbow", (35 * x, 46, -8), s + "_wing")
	m.joint(s + "_finger", (63 * x, 46, -8), s + "_elbow")
	m.joint(s + "_fore", (10 * x, 34, -8), "chest")
	m.joint(s + "_wrist", (13 * x, 17, -8), s + "_fore")
	m.joint(s + "_hind", (10 * x, 32, 18), "hips")
	m.joint(s + "_hock", (14 * x, 16, 20), s + "_hind")

# Dada: jantung bara di dalam rusuk yang terbuka
m.cube("chest", (-5, 28, -11), (10, 11, 13), "blood")
m.cube("chest", (-6.5, 39, -15), (13, 7, 19), "rot")
m.cube("chest", (-3, 21, -16), (6, 4, 18), "old")
for i, z in enumerate((-15, -10.5, -6, -1.5)):
	d = 1 if i in (1, 2) else 0
	m.cube("chest", (7 + d, 30, z), (2, 14, 2.4), "bone", (0, 0, 6), mirror=True)
	m.cube("chest", (4 + d, 23, z - .6), (2, 9, 2.4), "bone", (0, 0, 40), mirror=True)
m.cube("chest", (6.6, 34, -8), (3, 11, 10), "rot", (0, 0, 6), mirror=True)
m.cube("chest", (4, 41, -17), (8, 8, 12), "bone", (12, 0, -18), mirror=True)
for z, h in ((-15, 12), (-8, 16), (-1, 17)):
	m.cube("chest", (-1.5, 45, z), (3, h, 4), "bone", (-24, 0, 0))
	m.cube("chest", (-1, 44, z + 4), (2, 4, 3), "blood")
# Pinggul: rongga perut dengan sisa kulit menggantung
m.cube("hips", (-5, 33, 2), (10, 8, 22), "rot")
m.cube("hips", (-7, 32, 13), (14, 9, 13), "bone")
for z in (4, 8.5):
	m.cube("hips", (6, 27, z), (2, 11, 2), "old", (0, 0, 12), mirror=True)
m.cube("hips", (3.4, 22, 5), (1, 12, 9), "web", (6, 0, 8), mirror=True)
m.cube("hips", (-2.5, 28, 4), (5, 6, 9), "blood")
for z, h in ((5, 15), (12, 12), (19, 9)):
	m.cube("hips", (-1.5, 39, z), (3, h, 4), "bone", (-28, 0, 0))
# Leher bertulang
for i in range(N_NECK):
	z, w, b = -27 - 11 * i, 9 - i, f"neck{i}"
	m.cube(b, (-w / 2, 37, z), (w, 7, 12), "rot")
	m.cube(b, (-w / 2 - 1, 38, z + 1), (w + 2, 5, 4), "bone")
	m.cube(b, (-w / 2 - .4, 37.6, z + 7), (w + 1, 5, 3), "old")
	m.cube(b, (-1, 43, z + 2), (2, 7 - i * .5, 3), "bone", (-32, 0, 0))
	m.cube(b, (-1, 43, z + 7.4), (2, 5, 3), "bone", (-32, 0, 0))
	m.cube(b, (-1.5, 35.6, z + 2), (3, 2, 8), "blood")
# Tengkorak: panjang, rongga mata dalam, tanduk besar melengkung
m.cube("head", (-7, 37, -71), (14, 10, 13), "bone")
m.cube("head", (-5, 38, -84), (10, 6, 14), "bone")
m.cube("head", (-4, 37.6, -92), (8, 5, 9), "bone")
m.cube("head", (-2, 43, -86), (4, 2, 16), "old", (6, 0, 0))
m.cube("head", (-4.6, 36.4, -90), (9, 2, 22), "rot")
m.cube("head", (4.6, 41, -71.6), (3, 4, 5), "void", mirror=True)
m.cube("head", (6.2, 41.6, -71), (2, 2, 3), "blood", mirror=True)
m.cube("head", (3, 45, -74), (5, 3, 11), "horn", (14, 0, -16), mirror=True)
m.cube("head", (1, 40.6, -92.6), (2, 2, 2), "void", mirror=True)
m.cube("head", (6, 36, -66), (3, 7, 7), "bone", (0, 10, 0), mirror=True)
for x, y, z, l, w, tilt, yaw in ((4, 45, -62, 13, 5, 26, 14), (6.4, 50.5, -51, 13, 4, 6, 26), (11, 50, -40, 10, 3, -26, 12)):
	m.cube("head", (x, y, z), (w, w, l), "horn", (tilt, yaw, 0), mirror=True)
m.cube("head", (6.6, 39, -61), (3, 3, 11), "horn", (4, 34, 0), mirror=True)
m.cube("head", (-1, 47, -66), (2, 6, 5), "horn", (-34, 0, 0))
for i, (z, l) in enumerate(((-91, 5), (-87, 7), (-83, 4), (-79, 5), (-75, 4))):
	m.cube("head", (2.6 + min(i, 1), 37.6 - l, z), (2 if l == 7 else 1, l, 2), "tooth", mirror=True)
m.cube("jaw", (-4, 33, -89), (8, 3, 28), "bone")
m.cube("jaw", (4, 33.4, -70), (2, 7, 8), "old", (0, 0, 0), mirror=True)
m.cube("jaw", (-3, 35.6, -86), (6, 1, 22), "rot")
m.cube("jaw", (-1, 29, -87), (2, 5, 3), "horn", (20, 0, 0))
for i, (z, l) in enumerate(((-88.4, 6), (-84, 4), (-80, 5), (-76, 3))):
	m.cube("jaw", (2.3, 35.4, z), (1, l, 2), "tooth", mirror=True)
m.cube("jaw", (-2, 35.8, -72), (4, 2, 8), "blood")
# Ekor: ruas tulang telanjang, ujungnya bilah
for i in range(N_TAIL):
	z, w, b = 25 + 15 * i, 9 - 1.5 * i, f"tail{i}"
	m.cube(b, (-w / 2 + 1, 32, z), (w - 2, 5, 16), "rot" if i < 2 else "old")
	for j in (0, 1):
		m.cube(b, (-w / 2, 31, z + 1 + 7.5 * j), (w, 7 - i * .6, 5), "bone")
		m.cube(b, (-1, 37 - i * .5, z + 2 + 7.5 * j), (2, 8 - i, 3), "bone", (-34, 0, 0))
m.cube("tail4", (2, 33, 96), (10, 1, 6), "horn", (0, 34, 0), mirror=True)
m.cube("tail4", (-1.5, 32, 98), (3, 3, 14), "horn")
# Kaki depan dan belakang
for part, joint2, z, zz, y in (("fore", "wrist", -8, -8, 34), ("hind", "hock", 18, 20, 32)):
	m.limb(part, (8, y - 19, z - 3.5), (6, 20, 7), "rot" if part == "hind" else "old", (0, 0, 8))
	m.limb(part, (9, y - 6, z - 5), (7, 8, 10), "bone")
	m.limb(joint2, (11, 2, zz - 2.5), (5, 16, 5), "bone")
	m.limb(joint2, (10.4, 13, zz - 3.6), (6, 5, 7), "bone")
	m.limb(joint2, (13, 12, zz + 2), (2, 3, 8), "horn", (30, 0, 0))
	m.limb(joint2, (9.4, 0, zz - 8), (8, 3, 12), "old")
	for x in (8.4, 12, 15.6):
		m.limb(joint2, (x, 0, zz - 14), (2, 3, 7), "horn")
# Sayap: lengan tulang, tiga jari, selaput robek yang panjang helainya tidak sama
m.limb("wing", (8, 44, -10), (28, 5, 5), "bone")
m.limb("wing", (8, 45.4, -6), (14, 3, 6), "rot")
for x, d in ((11, 21), (17, 27), (23, 24), (29, 31)):
	m.limb("wing", (x, 46, -7), (6, 1, d), "web")
m.limb("elbow", (33, 43.6, -11), (6, 6, 6), "bone")
m.limb("elbow", (35, 44.6, -10), (29, 4, 4), "bone")
m.limb("elbow", (34, 48, -13), (3, 4, 9), "horn", (-50, 0, 0))
m.limb("elbow", (36, 45, -7), (3, 2, 36), "old", (0, 8, 0), (37, 46, -7))
for x, d in ((37.6, 35), (44, 29), (50, 36), (56, 27)):
	m.limb("elbow", (x, 46, -7), (6, 1, d), "web")
m.limb("elbow", (52, 45, -7), (2, 2, 38), "old", (0, 12, 0), (53, 46, -7))
m.limb("finger", (62, 44.8, -9.4), (30, 3, 3), "bone")
m.limb("finger", (91, 45, -9), (9, 2, 2), "horn", (0, 24, 0), (91, 46, -8))
for x, d in ((62.4, 34), (68, 26), (74, 29), (80, 19), (86, 12)):
	m.limb("finger", (x, 46, -7), (6, 1, d), "web")

# ---- Gerakan ----
def wings(up, fold, tip=None, sweep=0, back=0):
	"""up = lengan terangkat, fold = lengan bawah menekuk turun, tip = jari; sweep = tertarik ke belakang."""
	tip = fold * .5 if tip is None else tip
	out = {}
	for s, k in (("r", 1), ("l", -1)):
		out |= {f"{s}_wing": (back, -sweep * k, -up * k), f"{s}_elbow": (0, -sweep * .8 * k, fold * k), f"{s}_finger": (0, -sweep * .8 * k, tip * k)}
	return out
def pose(neck=(-46, -26, 10, 26), net=6, jaw=12, turn=0, tail=(-10, 6, 8, 8, 6), swing=0, chest=0, hips=0, y=0, z=0, fore=0, hind=0, **more):
	out = {f"neck{i}": (v, turn / 5, 0) for i, v in enumerate(neck)}
	out["head"] = (net - sum(neck) - chest - hips, turn / 5, 0)
	out |= {f"tail{i}": (v, swing / 5, 0) for i, v in enumerate(tail)}
	for s in "rl":
		out |= {s + "_fore": (fore - chest - hips, 0, 0), s + "_wrist": (-fore * .6, 0, 0), s + "_hind": (hind - hips, 0, 0), s + "_hock": (-hind * .6, 0, 0)}
	return {**out, "jaw": (jaw, 0, 0), "chest": (chest, 0, 0), "hips": (hips, 0, 0), "root.position": (0, y, z), **wings(56, 64, 34, 14), **more}
BASE = pose()
still = {b: hold(v) for b, v in BASE.items()}
def alive(s, amp):
	return {**still, **{f"neck{i}": sway(s, BASE[f"neck{i}"], (amp * .6, amp, 0), i * .12) for i in range(N_NECK)}, "head": sway(s, BASE["head"], (3, 6, 4), .5), "jaw": sway(s, BASE["jaw"], (8, 0, 0), .2),
		**{f"tail{i}": sway(s, BASE[f"tail{i}"], (2, 5 + 2 * i, 0), i * .14) for i in range(N_TAIL)}, "r_wing": sway(s, BASE["r_wing"], (0, 0, -7), .1), "l_wing": sway(s, BASE["l_wing"], (0, 0, 7), .1),
		"chest": sway(s, BASE["chest"], (2, 0, 0), .1)}
m.motion("idle", 5, alive(5, 4))
W = 1.6
m.motion("walk", W, {**alive(W, 5), "root.position": sway(W / 2, (0, 0, 0), (0, 1.5, 0))[:-1] + [(round(W / 2 + t, 3), v, c) for t, v, c in sway(W / 2, (0, 0, 0), (0, 1.5, 0))],
	"r_fore": sway(W, (0, 0, 0), (-26, 0, 0)), "l_fore": sway(W, (0, 0, 0), (26, 0, 0)), "r_hind": sway(W, (0, 0, 0), (26, 0, 0)), "l_hind": sway(W, (0, 0, 0), (-26, 0, 0)),
	"r_wrist": sway(W, (14, 0, 0), (14, 0, 0), .72), "l_wrist": sway(W, (14, 0, 0), (14, 0, 0), .22), "r_hock": sway(W, (14, 0, 0), (14, 0, 0), .22), "l_hock": sway(W, (14, 0, 0), (14, 0, 0), .72)})

COIL = pose((-72, -40, 40, 46), 0, 30, chest=-8, **wings(64, 60, 30, 10))
SNAP = pose((8, 10, 4, 0), 6, 4, chest=8, z=-6, **wings(30, 60, 30, 34))
# Terkaman moncong: kena 0,6 detik (tick 12)
act(m, "attack", 1.3, BASE, [(.4, "ease_out", COIL), (.54, "ease_in", {**SNAP, "jaw": (56, 0, 0)}), (.6, "linear", SNAP), (.85, "linear", SNAP)])
# Napas api kubur: merambat dekat ke jauh, 1,2 sampai 2,4 detik (tick 24 sampai 48)
SPEW = lambda net: pose((-40, -10, 30, 20), net, 62, chest=-2, **wings(70, 40, 20, 0))
act(m, "breath", 3.2, BASE, [(.6, "ease_out", pose((-64, -40, 20, 30), -24, 8, chest=-14, **wings(80, 30, 10, 0))), (1.1, "linear", pose((-68, -42, 18, 30), -28, 16, chest=-16, **wings(84, 26, 10, 0))), (1.2, "ease_in", SPEW(58)), (2.4, "linear", SPEW(16)), (2.7, "ease_out", SPEW(10))])
# Terbang 0,8 detik (tick 16), jatuh menghantam 2,2 detik (tick 44)
FLAP = lambda up, y: pose((-20, -10, 6, 14), 20, 16, y=y, fore=40, hind=40, tail=(-20, -8, 0, 4, 4), **wings(70 if up else -30, 10 if up else -10, 10, 0))
FALL = pose((10, 4, 0, 0), 20, 58, y=0, fore=-50, hind=-10, hips=30, **wings(74, -10, -10, 20))
SMASH = pose((-10, 0, 10, 20), 10, 40, y=-7, fore=-20, hind=30, **wings(4, 6, 4, 0))
act(m, "crash", 3.6, BASE, [(.35, "ease_out", pose((-30, -20, 10, 20), y=-8, fore=20, hind=30, **wings(80, 10, 10, 0))), (.6, "ease_in", FLAP(False, 40)), (.8, "linear", FLAP(True, 140)), (1.1, "linear", FLAP(False, 230)), (1.9, "linear", {**FALL, "root.position": (0, 230, 0)}), (2.2, "ease_in", FALL), (2.25, "ease_out", SMASH), (2.9, "linear", SMASH)])
# Sapuan ekor berputar: kena 1,1 detik (tick 22)
spin = lambda a, sw: pose((-30, -20, 20, 26), jaw=20, tail=(-14, 4, 4, 4, 2), swing=sw, root=(0, a, 0), **wings(60, 50, 20, 30))
act(m, "tail", 2.1, {**BASE, "root": (0, 0, 0)}, [(.55, "ease_out", spin(-46, -50)), (.8, "linear", spin(-56, -60)), (1.1, "linear", spin(130, 60)), (1.35, "linear", spin(300, 60)), (1.5, "ease_out", spin(360, 30)), (1.51, "linear", spin(0, 30))])
# Kepakan: tiga bilah angin lepas di 1,2 detik (tick 24)
act(m, "gust", 2.2, BASE, [(.5, "ease_out", pose((-60, -34, 26, 40), chest=-20, y=2, **wings(96, -10, -14, -10))), (1.05, "linear", pose((-62, -36, 26, 40), chest=-24, y=4, **wings(104, -14, -18, -16))), (1.2, "ease_in", pose((-20, -6, 10, 16), 4, 50, chest=10, y=-4, **wings(-24, 10, 10, -50))), (1.6, "linear", pose((-20, -6, 10, 16), 4, 40, chest=8, y=-4, **wings(-22, 14, 10, -46)))])
# Hujan tulang: menengadah dan membuka sayap 1,0 sampai 4,0 detik (tick 20 sampai 80)
SKY = pose((-60, -30, 0, -6), -60, 58, chest=-16, **wings(76, 6, -10, 0))
act(m, "rain", 5, BASE, [(.7, "ease_in_out", COIL), (1, "ease_out", SKY), *[(round(1 + .5 * i, 1), "ease_in_out", {**SKY, "head": (SKY["head"][0], 9 * (-1) ** i, 0), **wings(76 + 8 * (-1) ** i, 6, -10, 0)}) for i in range(1, 7)], (4.3, "ease_in", COIL)])
# Kuburan bangkit: kedua kaki depan menghantam 1,2 detik (tick 24)
UP = pose((-50, -30, 20, 30), 0, 40, chest=-10, hips=-34, y=6, fore=-60, **wings(90, 10, 0, 0))
POUND = pose((-10, 10, 14, 16), 10, 50, chest=14, y=-6, fore=10, **wings(10, 20, 10, 0))
act(m, "graves", 3.4, BASE, [(.7, "ease_out", UP), (1.05, "linear", UP), (1.2, "ease_in", POUND), (2.6, "linear", {**POUND, "head": (POUND["head"][0] - 10, 0, 6)})])
# Raungan (terbuka 0,65 detik), kemunculan, terhuyung, mati
YELL = pose((-50, -30, 6, 16), -26, 64, chest=-18, **wings(88, 10, -6, -6))
act(m, "roar", 2, BASE, [(.4, "ease_in", pose((-20, 0, 30, 40), 20, 4, chest=6, **wings(20, 90, 50, 30))), (.65, "ease_out", YELL), *[(round(.65 + .15 * i, 2), "linear", {**YELL, "head": (YELL["head"][0], 7 * (-1) ** i, 0)}) for i in range(1, 6)], (1.6, "linear", YELL)])
LOW = pose((14, 14, 6, 4), 4, 2, y=-70, **wings(-10, 90, 60, 40))
m.motion("emerge", 3, frames(BASE, [(0, "linear", {**LOW, "root.position": (0, -120, 0)}), (.6, "linear", {**LOW, "root.position": (0, -110, 0)}), (1.3, "ease_out", {**pose((-20, 0, 10, 20), y=-30, **wings(80, 20, 10, 0))}), (1.8, "ease_out", COIL), (2.2, "ease_out", YELL), (2.7, "linear", YELL), (3, "ease_in_out", BASE)]), "once")
LIMP = pose((26, 22, 6, -6), 14, 24, y=-10, fore=30, hind=30, tail=(-20, -4, 0, 0, 0), **wings(-14, 24, 14, 20))
act(m, "stagger", 3, BASE, [(.25, "ease_out", pose((-60, -30, -10, 0), -30, 50, chest=-14, **wings(80, 20, 10, 30))), (.85, "ease_in", LIMP), (1.6, "ease_in_out", {**LIMP, "jaw": (34, 0, 0)}), (2.5, "linear", LIMP)])
DEAD = pose((28, 22, 4, -10), 12, 34, y=-22, fore=66, hind=60, tail=(-24, -4, 0, 0, 0), **wings(-26, 14, 10, 24))
m.motion("death", 3, frames(BASE, [(0, "linear", {}), (.4, "ease_out", YELL), (1.1, "linear", {**YELL, "chest": (-20, 0, 6)}), (1.7, "ease_in", DEAD), (1.85, "ease_out", {**DEAD, "root.position": (0, -19, 0)}), (2, "ease_in", DEAD), (3, "linear", {**DEAD, "jaw": (44, 0, 0)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 150 and g < 200 and r - b > 90 and r - g > 60)
