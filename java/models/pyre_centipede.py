"""Lipan Bara, penjaga lantai 80: kelabang raksasa yang tiap ruasnya dulu seseorang. Acuan nyata: Scolopendra gigantea (rahang racun di bawah kepala, kaki ekor yang seperti tanduk), kerang tanur besi, dan tengkorak manusia.

Siluet: panjang dan rendah, sepertiga depannya berdiri seperti kobra, tengkorak besar dengan sepasang sabit, wajah menjerit di tiap ruas, bara di sela-selanya. Detik kena harus sama dengan tick di com.mineadd.entity.boss.PyreCentipede."""
from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, act, bone, flesh, glow, rock

# Tulang hangus: bercak jelaga dan tepi bawah gelap
SCORCHED = lambda c, d: f"fill = {c}; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (3px, 2px, 3px); density = {d}; phase = 3; }} pattern border {{ paint = fill.shadow; width = 1px; edges = bottom; }} {AO}"
m = Model("pyre_centipede", {
	"ink": "(#0a0605, #160e0c, #281a16)", "black": "#0a0605",
	"char": "(#1c1514, #40322e, #77615a)", "meat": "(#3a0c08, #7a2012, #b8482a)", "bone": "(#6a5648, #b59c82, #ecdcc0)", "burnt": "(#2e211c, #6a4c3c, #a5836a)",
	"lava": "(#e03c08, #ff8418, #ffe070)", "horn": "(#120c0c, #34221e, #6c4638)", "tooth": "(#8a7258, #dcc8a4, #fff4dc)",
}, {
	"char": rock("char", "lava", .1), "plate": rock("char"), "meat": flesh("meat", density=.24), "bone": SCORCHED("bone", .2), "burnt": SCORCHED("burnt", .16), "lava": glow("lava"), "horn": bone("horn"), "tooth": bone("tooth"),
	"void": "fill = ink; grain = grains.clustered;",
})
L, FRONT, BACK = 14, 4, 7
m.joint("root", (0, 0, 0))
m.joint("mid", (0, 14, 0), "root", "role = hips;")
for i in range(FRONT):
	m.joint(f"f{i}", (0, 14, -L * i), f"f{i - 1}" if i else "mid")
for i in range(BACK):
	m.joint(f"b{i}", (0, 14, L * i), f"b{i - 1}" if i else "mid")
HZ = -L * FRONT
m.joint("head", (0, 14, HZ), f"f{FRONT - 1}", "role = head;")
m.joint("jaw", (0, 12, HZ - 4), "head")
PARTS = [(f"f{i}", -L * (i + 1), 20 - i * .6) for i in range(FRONT)] + [(f"b{i}", L * i, 20 - 1.1 * i) for i in range(BACK)]
for s, k in (("r", 1), ("l", -1)):
	m.joint(s + "_fang", (8 * k, 10, HZ - 2), "head")
	m.joint(s + "_feel", (5 * k, 22, HZ - 16), "head")
	m.joint(s + "_feel2", (5 * k, 22, HZ - 38), s + "_feel")
	m.joint(s + "_tail", (4 * k, 14, L * BACK), f"b{BACK - 1}")
	for part, z, w in PARTS:
		m.joint(f"{s}_{part}", ((w / 2 - 1) * k, 13, z + L / 2), part)

for n, (part, z, w) in enumerate(PARTS):
	r = w / 2
	m.cube(part, (-r + 2, 9, z), (w - 4, 9, L), "meat")
	m.cube(part, (-r + 1, 10.4, z - 1), (w - 2, 7, 3), "lava")
	m.cube(part, (-r, 15, z + 1), (w, 5, L - 1), "char", (-7 if part[0] == "b" else 7, 0, 0))
	m.cube(part, (r - 3, 12, z + 1), (5, 5, L - 2), "plate", (0, 0, -24), mirror=True)
	m.cube(part, (-r + 4, 7.4, z + 2), (w - 8, 3, L - 3), "burnt")
	m.cube(part, (r - 1, 16, z + L - 3), (6, 3, 3), "horn", (0, -30, 24), mirror=True)
	# Wajah menjerit di punggung, menghadap ke belakang atas
	m.cube(part, (-4, 18, z + 3), (8, 4, 9), "bone", (6, 0, 0))
	m.cube(part, (1, 20.2, z + 5), (2, 2, 2), "lava" if n % 2 else "void", (6, 0, 0), mirror=True)
	m.cube(part, (-1.5, 20.2, z + 8.4), (3, 2, 4), "void", (6, 0, 0))
	# Kaki: paha terangkat, betis menusuk ke lantai
	m.limb(part, (r - 2, 13, z + 5), (13, 4, 4), "bone", (0, 0, 24))
	m.limb(part, (r + 8.4, 13.4, z + 4.4), (5, 6, 5), "burnt")
	m.limb(part, (r + 10, 2, z + 5.4), (3, 15, 3), "bone", (0, 0, 14))
	m.limb(part, (r + 12.6, .4, z + 5.8), (2, 6, 2), "horn", (0, 0, 6))
# Kaki ekor seperti dua sabit
TZ = L * BACK
m.cube(f"b{BACK - 1}", (-5, 10, TZ - 1), (10, 8, 8), "char")
m.limb("tail", (2, 12, TZ + 4), (4, 5, 16), "bone", (0, 18, 0))
m.limb("tail", (6.4, 12, TZ + 18), (4, 4, 14), "burnt", (12, 6, 0))
m.limb("tail", (7.4, 10, TZ + 30), (3, 3, 14), "horn", (20, -14, 0))
# Kepala: tengkorak manusia raksasa
m.cube("head", (-10, 13, HZ - 15), (20, 14, 17), "bone")
m.cube("head", (-8, 26, HZ - 13), (16, 3, 14), "bone")
m.cube("head", (-9, 19, HZ - 17), (18, 7, 3), "bone")
m.cube("head", (-6, 12, HZ - 18.6), (12, 5, 6), "bone")
m.cube("head", (2.4, 16.4, HZ - 17.6), (6, 6, 4), "void", mirror=True)
m.cube("head", (4, 18, HZ - 18), (3, 3, 2), "lava", mirror=True)
m.cube("head", (-1.5, 15, HZ - 19), (3, 4, 3), "void")
m.cube("head", (2, 22.4, HZ - 18.4), (8, 2, 4), "burnt", (0, 0, 14), mirror=True)
m.cube("head", (8, 11, HZ - 16), (3, 5, 9), "bone", (0, 8, 0), mirror=True)
m.cube("head", (9, 17, HZ - 12), (2, 6, 6), "void", mirror=True)
m.cube("head", (10, 18.4, HZ - 11), (1, 3, 3), "lava", mirror=True)
m.cube("head", (-1, 27, HZ - 16), (2, 3, 17), "lava")
m.cube("head", (2.6, 28, HZ - 9), (1, 1, 8), "void", (0, 26, 0), mirror=True)
for x, z, l in ((4, HZ - 9, 13), (7.6, HZ - 5, 17), (9, HZ, 12)):
	m.cube("head", (x, 25, z), (3, 3, l), "horn", (30, 20, 0), mirror=True)
for x, l in ((.4, 5), (2.8, 7), (5, 4)):
	m.cube("head", (x, 12.4 - l, HZ - 18.4), (2, l, 2), "tooth", mirror=True)
for z in (HZ - 14, HZ - 10):
	m.cube("head", (6.4, 9, z), (1, 4, 2), "tooth", mirror=True)
m.cube("jaw", (-7, 5, HZ - 17), (14, 4, 16), "bone")
m.cube("jaw", (7, 6, HZ - 9), (2, 8, 7), "bone", mirror=True)
m.cube("jaw", (-5, 8.4, HZ - 14), (10, 2, 12), "lava")
for x, l in ((.6, 5), (3, 4), (5, 6)):
	m.cube("jaw", (x, 8.4, HZ - 17), (2, l, 2), "tooth", mirror=True)
m.cube("jaw", (1, 1, HZ - 15), (2, 5, 2), "lava", mirror=True)
# Sabit racun dan sungut
m.limb("fang", (7, 5, HZ - 8), (8, 8, 9), "char", (0, -20, 0))
m.limb("fang", (13, 5, HZ - 19), (5, 6, 14), "plate", (0, -14, 0))
m.limb("fang", (12.4, 5, HZ - 30), (4, 4, 14), "horn", (0, 22, 0))
m.limb("fang", (8, 5.4, HZ - 38), (3, 3, 11), "horn", (0, 40, 0))
m.limb("fang", (15.4, 7, HZ - 18), (3, 2, 12), "lava", (0, -14, 0))
m.limb("feel", (4, 21, HZ - 38), (2, 2, 23), "burnt")
m.limb("feel2", (4, 21, HZ - 60), (2, 2, 23), "horn")
for z in (HZ - 24, HZ - 32):
	m.limb("feel", (3.4, 20.4, z), (3, 3, 2), "lava")

# ---- Gerakan ----
def legs(lift=0, splay=0, swing=0, front=None):
	"""lift = ujung kaki terangkat, swing = sapuan ke depan. front: khusus ruas yang berdiri."""
	out = {}
	for n, (part, _, _) in enumerate(PARTS):
		up, sw = front if front and part[0] == "f" else (lift, swing)
		for s, k in (("r", 1), ("l", -1)):
			out[f"{s}_{part}"] = (0, (sw + splay * (n % 3 - 1)) * k, -up * k)
	return out
def pose(rear=(-34, -26, -6, 12), net=10, jaw=16, turn=0, bend=0, back=(0,) * BACK, fang=0, feel=(-24, 20), y=0, z=0, root=0, roll=0, mid=0, leg=None, **more):
	out = {f"f{i}": (v, turn / FRONT, 0) for i, v in enumerate(rear)}
	out |= {f"b{i}": (v, bend, 0) for i, v in enumerate(back)}
	out |= {"head": (net - sum(rear) - mid, turn / 4, roll), "jaw": (jaw, 0, 0), "root.position": (0, y, z), "root": (0, root, 0), "mid": (mid, 0, 0)}
	for s, k in (("r", 1), ("l", -1)):
		out |= {s + "_fang": (0, -fang * k, 0), s + "_feel": (feel[0], -24 * k, 0), s + "_feel2": (feel[1], 16 * k, 0), s + "_tail": (-20, 10 * k, 0)}
	return {**out, **(leg or legs(front=(26, 14))), **more}
BASE = pose()
def alive(s, legsway, wave, up=(26, 14)):
	out = {**{b: hold(v) for b, v in BASE.items()}, **{f"b{i}": sway(s, (0, 0, 0), (0, wave, 0), -i * .16) for i in range(BACK)}, "head": sway(s, BASE["head"], (4, 7, 6), .3), "jaw": sway(s, BASE["jaw"], (10, 0, 0), .1)}
	for i in range(FRONT):
		out[f"f{i}"] = sway(s, BASE[f"f{i}"], (2, wave * .4, 0), i * .1)
	for q, k in (("r", 1), ("l", -1)):
		out[q + "_fang"] = sway(s, (0, 0, 0), (0, 14 * k, 0), .4)
		out[q + "_feel"] = sway(s, BASE[q + "_feel"], (12, 10, 0), .2 + .3 * (k < 0))
		for n, (part, _, _) in enumerate(PARTS):
			f = n * .19 + .5 * (k < 0)
			out[f"{q}_{part}"] = sway(s, (0, up[1] * k, -up[0] * k), (0, 12 * k, -8 * k), f, 6) if part[0] == "f" else sway(s, (0, 0, -legsway * .4 * k), (0, legsway * k, -legsway * .5 * k), f, 6)
	return out
m.motion("idle", 4, alive(4, 5, 5))
m.motion("walk", .9, alive(.9, 24, 9))

COIL = pose((-62, -30, 14, 40), 16, 40, fang=34, z=8)
BITE = pose((4, 6, 2, 0), 8, 8, fang=-26, z=-10)
# Capitan: kena 0,55 detik (tick 11)
act(m, "attack", 1.2, BASE, [(.35, "ease_out", COIL), (.5, "ease_in", {**BITE, "r_fang": (0, -34, 0), "l_fang": (0, 34, 0), "jaw": (50, 0, 0)}), (.55, "linear", BITE), (.8, "linear", BITE)])
# Menerjang lurus: berlari 1,2 sampai 2,0 detik (tick 24 sampai 40)
def run(i):
	k = (-1) ** i
	leg = {f"{s}_{p}": (0, 30 * q * k * (-1) ** n, -14 * q * (1 + k * q * (-1) ** n) / 2) for n, (p, _, _) in enumerate(PARTS) for s, q in (("r", 1), ("l", -1))}
	return pose((4, 2, -2, -4), 4, 54, fang=36, leg=leg, back=(0,) * BACK, bend=5 * k)
act(m, "charge", 2.8, BASE, [(.5, "ease_out", pose((-50, -30, 10, 30), -10, 60, fang=40, z=16)), (1.1, "linear", pose((-20, -10, 0, 20), 8, 20, fang=38, z=24)), *[(round(1.2 + .1 * i, 1), "linear", run(i)) for i in range(9)], (2.3, "ease_out", pose((14, 4, -4, -10), 20, 10, fang=-10))])
# Melingkar lalu mengatup: kena 1,3 detik (tick 26)
RINGED = lambda root, bend, turn: pose((-6, 0, 0, 0), 6, 40, turn=turn, bend=bend, root=root, fang=30)
act(m, "coil", 2.4, BASE, [(.6, "ease_out", RINGED(-50, -26, -60)), (1, "linear", RINGED(-80, -30, -80)), (1.3, "ease_in", RINGED(150, 34, 90)), (1.6, "linear", RINGED(320, 34, 90)), (1.8, "ease_out", RINGED(360, 10, 20)), (1.81, "linear", RINGED(0, 10, 20))])
# Punggungnya menyembur: 1,0 sampai 2,25 detik (tick 20 sampai 45)
ARCH = lambda i: pose((-10, -4, 0, 4), 24, 30, mid=0, y=-2, back=tuple((-9 if (i + n) % 2 else 7) for n in range(BACK)), leg=legs(-6, 6, front=(0, 0)))
act(m, "vents", 3.2, BASE, [(.8, "ease_out", pose((10, 4, 0, 0), 20, 4, y=-5, leg=legs(16, 4, front=(16, 0)))), *[(round(1 + .25 * i, 2), "ease_in", ARCH(i)) for i in range(6)], (2.6, "linear", ARCH(1))])
# Menusuk tiga kali: 1,0 1,6 2,3 detik (tick 20, 32, 46)
HIGH = pose((-66, -34, 0, 20), 40, 44, fang=30)
STAB = lambda t: pose((-24, 10, 36, 30), 74, 4, turn=t, fang=-20, z=-8)
act(m, "stab", 3.2, BASE, [(.7, "ease_out", HIGH), (.88, "linear", HIGH), (1, "ease_in", STAB(-14)), (1.4, "ease_out", HIGH), (1.6, "ease_in", STAB(14)), (2.1, "ease_out", {**HIGH, "jaw": (66, 0, 0)}), (2.3, "ease_in", STAB(0)), (2.75, "linear", STAB(0))])
# Membakar diri: menggulung 0,6 sampai 2,4 detik, meledak 2,5 detik (tick 50), mendingin sampai 4,0 detik
BALL = lambda i: pose((-10, 10, 24, 30), 66, 4, turn=70, bend=36, root=8 * (-1) ** i, y=-1 + i % 2, leg=legs(-10, 0, front=(-20, 20)), fang=-20)
BURST = pose((-60, -34, -14, 0), -40, 74, fang=44, leg=legs(26, 10, front=(50, 20)))
COLD = pose((16, 8, 0, 0), 26, 30, y=-6, bend=3, leg=legs(28, 8, front=(30, 0)), fang=6)
act(m, "pyre", 4.8, BASE, [(.6, "ease_out", BALL(0)), *[(round(.6 + .3 * i, 1), "ease_in_out", BALL(i)) for i in range(1, 7)], (2.5, "ease_out", BURST), (2.8, "linear", BURST), (3.2, "ease_in", COLD), (4.1, "linear", COLD)])
# Lima alur api: kepala menghantam 1,2 detik (tick 24)
DOWN = pose((30, 16, 0, -10), 40, 60, fang=20, y=-1)
act(m, "furrows", 3, BASE, [(.75, "ease_out", pose((-74, -36, -8, 10), -10, 60, fang=40)), (1.05, "linear", pose((-78, -38, -10, 10), -16, 70, fang=44)), (1.2, "ease_in", DOWN), (2.2, "linear", {**DOWN, "jaw": (40, 0, 0)})])
YELL = pose((-58, -34, -6, 6), -16, 70, fang=42, leg=legs(6, 6, front=(48, 16)))
act(m, "roar", 2, BASE, [(.4, "ease_in", pose((10, 6, 10, 10), 40, 4, fang=-20)), (.65, "ease_out", YELL), *[(round(.65 + .15 * i, 2), "linear", {**YELL, "head": (YELL["head"][0], 9 * (-1) ** i, 5 * (-1) ** i)}) for i in range(1, 6)], (1.6, "linear", YELL)])
CLIMB = lambda y, z, mid: pose((-10, -6, 0, 10), 10, 30, y=y, z=z, mid=mid, fang=30, leg=legs(10, 8, 10))
m.motion("emerge", 3, frames(BASE, [(0, "linear", CLIMB(-130, 40, -70)), (.7, "linear", CLIMB(-110, 40, -70)), (1.4, "ease_out", CLIMB(-10, 30, -66)), (1.9, "ease_in", {**CLIMB(0, 6, 0), "jaw": (10, 0, 0)}), (2.2, "ease_out", YELL), (2.7, "linear", YELL), (3, "ease_in_out", BASE)]), "once")
act(m, "stagger", 3, BASE, [(.25, "ease_out", YELL), (.85, "ease_in", COLD), (1.6, "ease_in_out", {**COLD, "head": (COLD["head"][0] - 8, 10, 12)}), (2.5, "linear", COLD)])
# Mati telentang, kakinya mengatup ke atas
CURL = {**pose((-30, -20, -16, -10), -60, 50, bend=16, leg=legs(-60, 0, front=(-60, 0)), fang=-10), "root": (0, 0, 176), "root.position": (0, 20, 0)}
m.motion("death", 3, frames(BASE, [(0, "linear", {}), (.4, "ease_out", YELL), (1, "linear", {**YELL, "root": (0, 0, 14)}), (1.5, "ease_in", CURL), (1.65, "ease_out", {**CURL, "root.position": (0, 25, 0)}), (1.8, "ease_in", CURL), (3, "linear", {**CURL, **{f"{s}_{p}": (0, 0, 84 * k) for p, _, _ in PARTS for s, k in (("r", 1), ("l", -1))}})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 205 and r - b > 100 and (r > 240 or g < 110))
