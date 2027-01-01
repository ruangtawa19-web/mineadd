"""Cacing Pelahap, penjaga lantai 30: cacing penggali buta yang hanya muncul setengah badan dari liangnya. Acuan nyata: cacing Bobbit (rahang yang terbuka seperti bunga), mulut lamprey (gigi melingkar berlapis), dan ruas kulit tenggiling.

Siluet: batang tebal melengkung seperti kobra, empat kelopak rahang terbuka ke arah pemain, tenggorokan menyala, dan lengkung ekornya menyembul di belakang. Tanpa mata. Detik kena harus sama dengan tick di com.mineadd.entity.boss.MawWorm."""
import math

from ashfox import Model
from gerak import frames, hold, sway
from monster import act, bone, flesh, glow, rock

m = Model("maw_worm", {
	"ink": "(#0f0806, #1c100c, #2e1c14)", "black": "#0f0806",
	"shell": "(#2e1f16, #6b4a30, #a87c4c)", "meat": "(#3c1614, #75302a, #b0604a)", "pale": "(#7d5846, #c4957a, #f0ceb0)",
	"gum": "(#3a0a10, #7a1a20, #b83c34)", "amber": "(#c85a08, #ffab1e, #fff0a0)", "tooth": "(#9a8560, #e6d6ac, #fffbe8)", "horn": "(#5c452c, #a5875a, #dcc592)", "dirt": "(#2c2018, #58402c, #8a6844)",
}, {
	"shell": rock("shell"), "meat": flesh("meat", density=.24), "pale": flesh("pale", density=.16), "gum": flesh("gum", density=.2), "tooth": bone("tooth"), "horn": bone("horn"),
	"amber": glow("amber"), "dirt": rock("dirt"), "void": "fill = ink; grain = grains.clustered;",
})
SEGS, H = 8, 11
WIDE = (24, 23, 22, 21, 20, 19, 18, 18)
TOP = SEGS * H
m.joint("root", (0, 0, 0))
m.joint("trunk", (0, 0, 0), "root", "role = hips;")
for i in range(SEGS):
	m.joint(f"s{i}", (0, i * H, 0), f"s{i - 1}" if i else "trunk")
m.joint("head", (0, TOP, 0), f"s{SEGS - 1}", "role = head;")
PETALS = {"front": (0, -1), "back": (0, 1), "right": (1, 0), "left": (-1, 0)}
for name, (x, z) in PETALS.items():
	m.joint(name, (12 * x, TOP + 12, 12 * z), "head")
for i in range(3):
	m.joint(f"loop{i}", (0, 0, 44 + 24 * i), "root")

for i, w in enumerate(WIDE):
	y, b, r = i * H + (0 if i else 1), f"s{i}", w / 2
	m.cube(b, (-r + 1, max(0, y - 1), -r + 1), (w - 2, H + 1, w - 2), "meat")
	m.cube(b, (-r + 4, y, -r - .6), (w - 8, H - 1, 3), "pale")
	m.cube(b, (-r + 1.6, y + H - 2.4, -r + .4), (w - 3, 2, w - 1), "amber")
	# Sisik punggung dan samping bertumpuk seperti genting
	m.cube(b, (-r + 2, y - 1, r - 1.4), (w - 4, H, 4), "shell", (-13, 0, 0))
	m.cube(b, (r - 1.6, y - 1, -r + 4), (4, H, w - 7), "shell", (0, 0, -13), mirror=True)
	m.cube(b, (r - 3, y + 1, -r - 1), (4, H - 2, 5), "shell", (6, 0, -8), mirror=True)
	m.cube(b, (-1.5, y + 5, r + 1), (3, 4, 8 - i * .5), "horn", (34, 0, 0))
	m.cube(b, (r + 1, y + 3, -2), (7, 2, 2), "horn", (0, 14, 30), mirror=True)
	m.cube(b, (r - .5, y + 4, -r + 1.6), (5, 2, 2), "horn", (0, 30, 20), mirror=True)
# Kepala: tabung berongga, supaya tenggorokannya benar-benar dalam
m.cube("head", (-12, TOP - 1, -12), (24, 2, 24), "gum")
m.cube("head", (-8, TOP + 1, -8), (16, 1, 16), "amber")
m.cube("head", (-3, TOP + 1.4, -3), (6, 1, 6), "void")
for x, z in ((0, -1), (0, 1), (1, 0)): # sisi kiri lahir dari cermin sisi kanan
	side = abs(x)
	at = lambda d, y, wide, high, thick: ((x * d - (thick / 2 if side else wide / 2), y, z * d - (wide / 2 if side else thick / 2)), (thick if side else wide, high, wide if side else thick))
	m.cube("head", *at(11.6, TOP, 26, 13, 4), "meat", mirror=bool(side))
	m.cube("head", *at(14.4, TOP + 1, 19, 10, 3), "shell", (-10 * z, 0, -10 * x), mirror=bool(side))
	m.cube("head", *at(9.6, TOP + 2, 17, 10, 1), "gum", mirror=bool(side))
	for y, n, l in ((TOP + 4, 2, 4), (TOP + 9, 3, 5)):
		for k in range(n):
			o, d = (k - (n - 1) / 2) * 6, 9.6 - l / 2
			m.cube("head", (x * d - (l / 2 if side else 1) + (0 if side else o), y, z * d - (1 if side else l / 2) + (o if side else 0)), (l, 2, 2) if side else (2, 2, l), "tooth", (16 * z, 0, 16 * x), mirror=bool(side))
# Empat kelopak rahang, dibuat dalam keadaan tertutup
for name, (x, z) in PETALS.items():
	side = abs(x)
	def put(d, y, wide, high, thick, material, tilt=0, o=0):
		m.cube(name, (x * d - (thick / 2 if side else wide / 2) + (0 if side else o), TOP + 12 + y, z * d - (wide / 2 if side else thick / 2) + (o if side else 0)),
				(thick if side else wide, high, wide if side else thick), material, (tilt * z, 0, tilt * x))
	put(12.6, 0, 19, 14, 3, "shell", 4)
	put(10.6, 0, 16, 15, 2, "gum", 4)
	put(10.4, 13, 14, 13, 3, "shell", 20)
	put(8.6, 13, 11, 13, 2, "gum", 20)
	put(5.4, 24, 6, 12, 4, "horn", 30)
	put(15, 3, 6, 12, 2, "shell", -9)
	put(13.4, 14, 3, 9, 3, "horn", 4)
	put(9.4, 2, 2, 20, 1, "amber", 10)
	for o in (-1, 1):
		put(10.4, 11, 3, 11, 3, "horn", 14, o * 8)
		for d, y, l, k in ((9, 2, 5, 5.4), (8.2, 8, 5, 4.6), (6.8, 14, 5, 3.6), (5, 19, 4, 2.4)):
			put(d, y, 2, l, 2, "tooth", 52, o * k)
# Gundukan tanah di sekeliling liang
for k in range(14):
	a, far = math.pi * 2 * (k + .5) / 14, 15 + 3 * (k % 3)
	w, h = 9 + k * 5 % 4, 5 + k * 7 % 6
	if math.cos(a) > 0:
		m.cube("root", (max(4, math.cos(a) * far - w / 2), 2.8, math.sin(a) * far - w / 2), (w, h, w), "dirt", (12 * math.sin(a), 20 * (k % 4), -12 * math.cos(a)), mirror=True)
# Ekor: tiga lengkung badan yang timbul dari lantai, makin ke belakang makin kecil
for i, (w, h) in enumerate(((20, 22), (16, 16), (12, 11))):
	b, z = f"loop{i}", 44 + 24 * i
	m.cube(b, (-w / 2, 0, z - 7), (w, h - 3, 14), "meat")
	m.cube(b, (-w / 2 + 1, h - 4, z - 6), (w - 2, 4, 12), "shell")
	m.cube(b, (-w / 2 + 2, h * .45, z - 14), (w - 4, 4, 11), "shell", (-42, 0, 0))
	m.cube(b, (-w / 2 + 2, h * .45, z + 3), (w - 4, 4, 11), "shell", (42, 0, 0))
	m.cube(b, (w / 2 - 2, 1, z - 6), (4, h - 4, 12), "shell", (0, 0, 9), mirror=True)
	m.cube(b, (-w / 2 + .6, 0, z - 9), (w - 1, h - 9, 3), "amber")
	m.cube(b, (-1.5, h - 1, z - 3), (3, 9 - 2 * i, 4), "horn", (-30, 0, 0))
	m.cube(b, (w / 2 + 1, h * .5, z - 1), (6, 2, 2), "horn", (0, -14, 24), mirror=True)
m.cube("loop2", (-2, 5, 104), (4, 4, 16), "horn", (-38, 0, 0))

# ---- Gerakan ----
def pose(bend=(-16, -12, -4, 8, 20, 26, 26, 20), net=92, jaw=26, turn=0, roll=0, y=0, tail=0, **more):
	out = {f"s{i}": (v, turn / SEGS, roll / SEGS) for i, v in enumerate(bend)}
	out["head"] = (net - sum(bend), turn / 4, 0)
	for name, (x, z) in PETALS.items():
		out[name] = (-jaw * z, 0, jaw * x)
	return {**out, "trunk.position": (0, y, 0), **{f"loop{i}.position": (0, tail, 0) for i in range(3)}, **more}
BASE = pose()
still = {b: hold(v) for b, v in BASE.items()}
def alive(s, amp):
	return {**still, **{f"s{i}": sway(s, BASE[f"s{i}"], (amp * .5, amp * .4, amp), i * .1) for i in range(SEGS)}, "head": sway(s, BASE["head"], (6, 5, 0), .6),
		**{n: sway(s / 2, BASE[n], (-12 * z, 0, 12 * x), .1 + .12 * k)[:-1] + [(round(s / 2 + t, 3), v, c) for t, v, c in sway(s / 2, BASE[n], (-12 * z, 0, 12 * x), .1 + .12 * k)] for k, (n, (x, z)) in enumerate(PETALS.items())},
		**{f"loop{i}.position": sway(s, (0, -2, 0), (0, 4, 0), -i * .2) for i in range(3)}}
m.motion("idle", 4, alive(4, 3))
m.motion("walk", 1.8, alive(1.8, 6))

COIL = pose((-34, -26, -10, 14, 30, 38, 40, 34), 92, 14)
LUNGE = pose((34, 16, 8, 6, 6, 6, 4, 4), 90, 12)
# Terkaman: kena 0,6 detik (tick 12)
act(m, "attack", 1.3, BASE, [(.38, "ease_out", COIL), (.54, "ease_in", {**LUNGE, **{n: (-70 * z, 0, 70 * x) for n, (x, z) in PETALS.items()}}), (.6, "linear", LUNGE), (.85, "linear", LUNGE)])
# Menyelam 0,8 detik (tick 16), menyembur dari lantai 2,3 detik (tick 46)
UP = lambda y, jaw: pose((0, 0, 0, 2, 2, 2, 2, 2), 6, jaw, y=y, tail=-30)
HANG = pose((-6, 4, 14, 26, 32, 30, 26, 16), 150, 50)
act(m, "dive", 3.6, BASE, [(.3, "ease_out", pose((-20, -10, 10, 40, 40, 30, 20, 10), 150, 8, y=14)), (.8, "ease_in", {**pose((-10, 0, 20, 50, 50, 30, 10, 0), 170, 4, y=-125), **{f"loop{i}.position": (0, -30, 0) for i in range(3)}}), (1.6, "linear", UP(-150, 70)), (2.05, "linear", UP(-150, 80)), (2.3, "ease_out", UP(14, 78)), (2.42, "ease_in", UP(12, 4)), (2.75, "ease_in_out", HANG), (3.2, "linear", HANG)])
# Muntahan batu: lepas 1,0 1,5 2,0 detik (tick 20, 30, 40)
GULP = pose((-30, -24, -14, 4, 20, 30, 34, 26), 60, 6)
SPIT = pose((-6, -4, 2, 12, 20, 22, 20, 14), 76, 70)
act(m, "spit", 2.7, BASE, [(.8, "ease_out", GULP), (1, "ease_in", SPIT), (1.25, "ease_out", GULP), (1.5, "ease_in", SPIT), (1.75, "ease_out", GULP), (2, "ease_in", SPIT), (2.25, "linear", SPIT)])
# Menyedot 1,0 sampai 2,5 detik (tick 20 sampai 50), menggigit 2,8 detik (tick 56)
WIDE_OPEN = lambda a, r: pose((-20, -14, 0, 14, 24, 26, 22, 14), 94, a, roll=r)
act(m, "suck", 3.6, BASE, [(.6, "ease_out", GULP), (1, "ease_in", WIDE_OPEN(84, 0)), *[(round(1 + .25 * i, 2), "linear", WIDE_OPEN(84 if i % 2 else 72, 24 * (-1) ** i)) for i in range(1, 7)], (2.6, "ease_out", {**COIL, **{n: (-86 * z, 0, 86 * x) for n, (x, z) in PETALS.items()}}), (2.8, "ease_in", LUNGE), (3.1, "linear", LUNGE)])
# Menjatuhkan badan ke depan: kena 1,4 detik (tick 28)
FLAT = pose((62, 22, 6, 0, -2, -2, 0, 2), 86, 30)
act(m, "slam", 2.6, BASE, [(.8, "ease_out", pose((-24, -16, -10, -4, 0, 2, 4, 4), 10, 40)), (1.2, "linear", pose((-28, -18, -12, -6, 0, 2, 4, 4), 6, 50)), (1.4, "ease_in", FLAT), (1.46, "linear", pose((58, 20, 6, 0, -2, -2, 0, 2), 82, 44)), (1.95, "linear", FLAT)])
# Mulut-mulut dari lantai: menancapkan kepala 1,0 detik, tubuh berdenyut sampai 4,2 detik
ROOTED = lambda r: pose((-10, 4, 24, 34, 36, 34, 30, 20), 176, 34, roll=r)
act(m, "mouths", 5, BASE, [(.6, "ease_out", COIL), (1, "ease_in", ROOTED(0)), *[(round(1 + .4 * i, 1), "ease_in_out", ROOTED(22 * (-1) ** i)) for i in range(1, 9)]])
# Tiga kali menyembur: 1,5 2,6 3,7 detik (tick 30, 52, 74)
rise = [k for t in (1.5, 2.6, 3.7) for k in ((round(t - .4, 2), "linear", UP(-150, 80)), (t, "ease_out", UP(10, 78)), (round(t + .1, 2), "ease_in", UP(8, 4)), (round(t + .5, 2), "ease_in", UP(-150, 20)))][:-1]
act(m, "gorge", 5.2, BASE, [(.3, "ease_out", COIL), (.8, "ease_in", UP(-150, 4)), *rise, (4.2, "ease_in_out", HANG), (4.8, "linear", HANG)])
YELL = pose((-26, -18, -8, 4, 14, 18, 16, 10), 64, 88)
act(m, "roar", 2, BASE, [(.4, "ease_in", COIL), (.65, "ease_out", YELL), *[(round(.65 + .15 * i, 2), "linear", {**YELL, "head": (YELL["head"][0], 8 * (-1) ** i, 0)}) for i in range(1, 6)], (1.6, "linear", YELL)])
m.motion("emerge", 3, frames(BASE, [(0, "linear", {**UP(-170, 10), "root.position": (0, -12, 0)}), (.8, "ease_in", {**UP(-160, 10), "root.position": (0, -12, 0)}), (1.1, "ease_out", UP(16, 80)), (1.6, "ease_in_out", COIL), (2.2, "ease_out", YELL), (2.7, "linear", YELL), (3, "ease_in_out", BASE)]), "once")
LIMP = pose((30, 26, 18, 10, 6, 0, -6, -10), 88, 60, roll=20)
act(m, "stagger", 3, BASE, [(.25, "ease_out", YELL), (.85, "ease_in", LIMP), (1.6, "ease_in_out", {**LIMP, "s3": (4, 4, 6)}), (2.5, "linear", LIMP)])
DEAD = pose((58, 28, 8, 0, -4, -4, 0, 4), 90, 74, roll=36, y=-4, tail=-14)
m.motion("death", 3, frames(BASE, [(0, "linear", {}), (.4, "ease_out", YELL), (1.2, "linear", pose((-34, -24, -16, -8, 0, 6, 8, 8), 20, 86, roll=-30)), (1.7, "ease_in", DEAD), (1.82, "ease_out", {**DEAD, "s0": (52, 0, 4)}), (2, "ease_in", DEAD), (3, "linear", {**DEAD, "trunk.position": (0, -10, 0)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 190 and g > 80 and b < 170 and r - b > 90 and g < 245 and r - g > 14 and (r - b) > 1.3 * (r - g) - 40)
