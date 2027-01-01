"""Gurita Palung, bos lantai 40 dungeon bawah tanah. Acuan nyata: gurita pasifik raksasa (mantel seperti karung, kulit berpapila, dua baris pengisap), cumi kolosal (paruh hitam, pengisap berkait), dan bibir Pesquet dengan deret gigi melingkar.

Siluet: mantel besar terkulai ke belakang, dua mata menonjol berpupil datar di bawah alis tebal, mulut bundar penuh gigi dengan paruh di tengahnya, delapan lengan tebal melingkar di lantai. Detik kena harus sama dengan tick di com.mineadd.entity.boss.AbyssKraken."""
import math

from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, act, bone, flesh, glow

m = Model("abyss_kraken", {
	"ink": "(#0d070c, #1a0e17, #2b1826)", "black": "#0d070c",
	"hide": "(#2c0f1a, #571f2e, #8a3a42)", "dark": "(#1a0a14, #361525, #5a2636)", "pale": "(#8a5f5c, #c9a08e, #f0d6bc)",
	"gum": "(#4a0c18, #8c1c2c, #cc4a4c)", "tooth": "(#9a927a, #ddd5b8, #fffbea)", "beak": "(#120d10, #292026, #54444c)",
	"light": "(#1390b4, #46dcf4, #d6fdff)", "shell": "(#5c6266, #949c9c, #ccd2ca)",
}, {
	"hide": f"fill = hide; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (3px, 3px, 3px); density = .26; phase = 2; }} pattern blotch {{ paint = fill.light; scale = (2px, 2px, 2px); density = .12; phase = 8; }} {AO}",
	"dark": flesh("dark", density=.24), "pale": flesh("pale", density=.14), "gum": flesh("gum"), "tooth": bone("tooth"), "beak": bone("beak"),
	"light": glow("light"), "shell": bone("shell"), "void": "fill = ink; grain = grains.clustered;",
})
m.joint("root", (0, 0, 0))
m.joint("hips", (0, 12, 0), "root", "role = hips;")
m.joint("mantle", (0, 34, 2), "hips")
m.joint("mantle2", (0, 54, 8), "mantle")
m.joint("beak_top", (0, 18, -13), "hips", "role = head;")
m.joint("jaw", (0, 12, -13), "hips")
SEG, WIDTH, N = 14, (11, 9, 7, 5, 3), 5
# Lengan ganjil di depan dan genap di belakang dibaringkan sejajar; arah kipasnya diatur sikap
ARMS = [(x, d) for d in (-1, 1) for x in (-14, -5, 5, 14)]
FAN = [72, 34, -34, -72, -62, -20, 20, 62]
for a, (x, d) in enumerate(ARMS):
	m.joint(f"a{a}", (x, 8, d * 9), "hips") # hanya arah kipasnya, supaya mengangkat lengan tidak memelintirnya
	for i in range(N):
		m.joint(f"a{a}_{i}", (x, 8, d * (9 + SEG * i)), f"a{a}_{i - 1}" if i else f"a{a}")
		b, w, z = f"a{a}_{i}", WIDTH[i], 9 + SEG * i
		lay = lambda at, size, skin, rot=None: m.cube(b, (x + at[0], at[1], d * at[2] if d > 0 else -at[2] - size[2]), size, skin, rot and (rot[0] * -d, rot[1], rot[2]))
		lay((-w / 2, 8 - w / 2, z - 1), (w, w, SEG + 2), "hide" if (a + i) % 2 else "dark")
		lay((-w / 2 + 1, 8 - w / 2 - .7, z), (max(1, w - 2), 2, SEG), "pale")
		for j in (0, 1):
			if w > 3:
				lay((-w / 2 + .6, 8 - w / 2 - 1.5, z + 2 + 7 * j), (max(1, w // 3), 1, 3), "tooth" if w < 6 else "pale")
				lay((w / 2 - .6 - max(1, w // 3), 8 - w / 2 - 1.5, z + 2 + 7 * j), (max(1, w // 3), 1, 3), "tooth" if w < 6 else "pale")
		if i < 4:
			lay((-1, 8 + w / 2 - 1, z + 3), (2, 4 - i // 2, 3), "dark" if i % 2 else "light", (28, 0, 0))
# Badan dan mantel
m.cube("hips", (-15, 8, -11), (30, 18, 24), "hide")
m.cube("hips", (-18, -4, -11), (36, 17, 26), "dark")
m.cube("hips", (-13, 24, -9), (26, 12, 22), "hide")
m.cube("mantle", (-17, 32, -9), (34, 16, 28), "hide")
m.cube("mantle", (-20, 38, -5), (40, 14, 26), "dark")
m.cube("mantle", (-14, 46, -8), (28, 9, 28), "hide")
m.cube("mantle2", (-16, 52, -2), (32, 12, 26), "hide")
m.cube("mantle2", (-12, 62, 3), (24, 8, 22), "dark")
m.cube("mantle2", (-7, 68, 9), (14, 6, 15), "hide")
for x, y, z, h in ((6, 68, 6, 9), (12, 60, 4, 8), (15, 50, 0, 7)):
	m.cube("mantle2", (x, y, z), (3, h, 3), "dark", (-20, 0, -22), mirror=True)
for x, y, z in ((8, 47, -9), (3, 55, -3), (12, 56, -3)):
	m.cube("mantle" if y < 50 else "mantle2", (x, y, z), (3, 3, 2), "light", mirror=True)
for y, z in ((42, 2), (45, 11)):
	m.cube("mantle", (19.4, y, z), (2, 3, 5), "light", mirror=True)
m.cube("mantle", (14, 44, 17), (6, 5, 6), "shell", (20, 30, 0))
m.cube("mantle", (-19, 49, 8), (5, 4, 5), "shell", (0, 20, 30))
m.cube("mantle2", (-9, 63, 22), (6, 4, 5), "shell", (40, 0, 0))
# Mata: bola pucat, iris menyala, pupil datar, alis yang menekan
m.cube("hips", (11, 25, -15), (9, 11, 11), "pale", (0, -16, 0), mirror=True)
m.cube("hips", (11.6, 26.6, -17.4), (8, 8, 4), "light", (0, -16, 0), mirror=True)
m.cube("hips", (11.6, 29.6, -18.8), (8, 2, 2), "void", (0, -16, 8), mirror=True)
m.cube("hips", (8.6, 36, -17), (13, 4, 12), "dark", (10, -12, -20), mirror=True)
m.cube("hips", (10, 22.6, -16), (10, 4, 9), "dark", (-8, -14, 8), mirror=True)
m.cube("hips", (-5, 28, -12), (10, 10, 5), "dark", (-10, 0, 0))
for x, h in ((10, 9), (15, 11), (19, 8)):
	m.cube("hips", (x, 37, -14), (2, h, 3), "dark", (-26, 0, -22), mirror=True)
# Mulut bundar: dua cincin gigi mengelilingi paruh
m.cube("hips", (-11, 4, -14), (22, 21, 4), "gum")
m.cube("hips", (-8, 6, -14.6), (16, 17, 2), "void")
for ring, r, count, l in ((0, 9.4, 14, 6), (1, 6.4, 10, 4)):
	for i in range(count):
		t = 360 * (i + ring * .5) / count
		x, y = r * math.sin(math.radians(t)), 14.5 + r * math.cos(math.radians(t))
		m.cube("hips", (x - 1, y - l / 2, -17 + ring), (2, l, 2), "tooth", (26 * math.cos(math.radians(t)), 0, -t))
m.cube("beak_top", (-3, 14, -19), (6, 6, 8), "beak")
m.cube("beak_top", (-1.5, 11, -22), (3, 7, 4), "beak", (14, 0, 0))
m.cube("jaw", (-2.5, 9, -18), (5, 4, 7), "beak")
m.cube("jaw", (-1, 10.6, -20), (2, 4, 3), "beak", (-14, 0, 0))

# Badannya bertumpu di atas pangkal lengan, supaya mulut dan matanya tidak tertutup
up = lambda b, at, by: at if b.startswith("a") else (at[0], at[1] + by, at[2])
m.joints = {j: (up(j, at, 9) if j in ("mantle", "mantle2", "beak_top", "jaw") else at, *rest) for j, (at, *rest) in m.joints.items()}
m.cubes = [(b, up(b, at, 9), *rest) for b, at, *rest in m.cubes]

# ---- Gerakan ----
def arm(a, lift=(0, 0, 0, 0, 0), fan=None, curl=0):
	"""lift: tiap ruas positif = ujungnya naik; curl: menggulung menyamping, positif = menjauhi tengah."""
	x, d = ARMS[a]
	out = 1 if x * d > 0 else -1
	return {f"a{a}": (0, FAN[a] if fan is None else fan, 0), **{f"a{a}_{i}": (v * d, curl * out * (.4 + .3 * i), 0) for i, v in enumerate(lift)}}
REST = (26, -34, -8, 18, 34)
def pose(lift=REST, curl=14, jaw=14, lean=0, y=0, squash=0, turn=0, **own):
	"""own: a0..a7 = argumen arm() untuk lengan itu saja"""
	out = {}
	for a in range(8):
		given = own.pop(f"a{a}", None)
		out |= arm(a, *given) if given else arm(a, tuple(v + 5 * ((a * 3 + i) % 3 - 1) for i, v in enumerate(lift)), None, curl * (1 if a % 3 else -.6))
	return {**out, "hips": (lean, turn, 0), "mantle": (-6 - lean * .5 - squash, 0, 0), "mantle2": (-14 - lean * .4 - squash, 0, 0), "beak_top": (-jaw * .6, 0, 0), "jaw": (jaw, 0, 0), "root.position": (0, y, 0)}
BASE = pose()
def alive(s, amp):
	out = {b: hold(v) for b, v in BASE.items()}
	for a in range(8):
		for i in (0, 2, 4):
			out[f"a{a}_{i}"] = sway(s, BASE[f"a{a}_{i}"], (amp * (.4 + .4 * i), amp * (.5 + .7 * i), 0), (a * .37 + i * .11) % 1)
	return {**out, "mantle": sway(s, BASE["mantle"], (3, 0, 2)), "mantle2": sway(s, BASE["mantle2"], (5, 0, 3), .15), "jaw": sway(s / 2, BASE["jaw"], (10, 0, 0))[:-1] + [(round(s / 2 + t, 3), v, c) for t, v, c in sway(s / 2, BASE["jaw"], (10, 0, 0))]}
m.motion("idle", 5, alive(5, 4))
m.motion("walk", 2, alive(2, 8))

# Di air: melayang dengan lengan terjuntai, dan berenang dengan menyentak kedelapan lengannya ke belakang
FLOAT = pose((-34, -14, -6, 14, 30), curl=16, lean=-4)
def drift(s, amp):
	out = {b: hold(v) for b, v in FLOAT.items()}
	for a in range(8):
		for i in (0, 2, 4):
			out[f"a{a}_{i}"] = sway(s, FLOAT[f"a{a}_{i}"], (amp * (.5 + .5 * i), amp * (.3 + .6 * i), 0), (a * .29 + i * .13) % 1, 5)
	return {**out, "mantle": sway(s, FLOAT["mantle"], (4, 0, 2)), "mantle2": sway(s, FLOAT["mantle2"], (7, 0, 3), .15), "root.position": sway(s, (0, 0, 0), (0, 3, 0), .3)}
m.motion("hover", 5, drift(5, 7))
OPEN, SHUT = pose((14, -6, -8, -10, -6), curl=4, lean=14, squash=10, y=-2), pose((-66, -8, 2, 4, 6), curl=0, lean=26, squash=-12, y=5)
m.motion("swim", 1.6, frames(OPEN, [(0, "linear", {}), (.45, "ease_in", SHUT), (.8, "linear", {**SHUT, "root.position": (0, 6, 0)}), (1.6, "ease_in_out", OPEN)]))

HIGH, DOWN = (76, 14, 10, 6, -14), (4, -6, 0, 2, 0)
BACK = (62, 14, 10, 14, 26)
# Tamparan: kena 0,6 detik (tick 12)
act(m, "attack", 1.3, BASE, [(.4, "ease_out", pose(lean=-8, a2=(BACK, -4, 0))), (.6, "ease_in", pose(lean=8, a2=(DOWN, -2, 0))), (.85, "linear", pose(lean=8, a2=(DOWN, -2, 0)))])
# Tiga lengan menghantam tiga jalur: 1,3 detik (tick 26)
three = lambda l: {"a0": (l, 26, 0), "a1": (l, 4, 0), "a3": (l, -26, 0)}
act(m, "slam", 2.6, BASE, [(.7, "ease_out", pose(lean=-12, **three(BACK))), (1.15, "linear", pose(lean=-14, **three(BACK))), (1.3, "ease_in", pose(lean=12, jaw=40, y=-2, **three(DOWN))), (1.9, "linear", pose(lean=12, jaw=40, y=-2, **three(DOWN)))])
# Lengan depan menyapu dari kirinya ke kanannya: 1 sampai 1,6 detik (tick 20 sampai 32)
swipe = lambda y: pose(turn=y * .16, jaw=30, a1=((8, -8, 0, 2, 0), y, 0), a2=((14, -10, 0, 2, 4), y * .9, 0))
act(m, "sweep", 2.4, BASE, [(.6, "ease_out", swipe(96)), (.95, "linear", swipe(106)), (1, "linear", swipe(100)), (1.6, "linear", swipe(-100)), (1.8, "ease_out", swipe(-106))])
# Lengan menembus lantai di bawah sasaran: mencengkeram di 1,4 detik (tick 28)
dig = pose(lean=14, jaw=8, a1=((-30, -46, -20, 0, 0), 10, 0), a2=((-30, -46, -20, 0, 0), -10, 0))
act(m, "grab", 2.8, BASE, [(.5, "ease_in", dig), (1.35, "linear", {**dig, "hips": (16, 4, 0)}), (1.5, "ease_out", pose(lean=-10, jaw=64, a1=((40, 20, -30, -60, -70), 10, 0), a2=((40, 20, -30, -60, -70), -10, 0))), (2.2, "linear", pose(lean=-6, jaw=58, a1=((36, 20, -30, -60, -70), 10, 0), a2=((36, 20, -30, -60, -70), -10, 0)))])
# Tinta: tiga gumpalan di 1,0, 1,3, dan 1,6 detik (tick 20, 26, 32)
act(m, "ink", 2.6, BASE, [(.6, "ease_in_out", pose(lean=-16, squash=-14, jaw=4)), (.9, "linear", pose(lean=-18, squash=-18, jaw=4)), *[k for i in range(3) for k in ((round(1 + .3 * i, 2), "ease_in", pose(lean=8, squash=16, jaw=66)), (round(1.15 + .3 * i, 2), "ease_out", pose(lean=-4, squash=0, jaw=34)))]])
# Pusaran: berputar 1 sampai 3,4 detik (tick 20 sampai 68), lalu menutup dan menghantam di 3,8 detik (tick 76)
whirl = lambda t: {**pose((10, -8, 2, 6, 8), curl=46, jaw=62, lean=-4), "root": (0, t, 0)}
act(m, "whirl", 5, {**BASE, "root": (0, 0, 0)}, [(.8, "ease_in", whirl(-40)), *[(round(1 + .4 * i, 1), "linear", whirl(-40 - 114 * i)) for i in range(7)], (3.6, "ease_out", {**pose(BACK, curl=0, jaw=20, y=6), "root": (0, -720, 0)}), (3.8, "ease_in", {**pose(DOWN, curl=0, jaw=60, y=-4), "root": (0, -720, 0)}), (4.4, "linear", {**pose(DOWN, curl=0, jaw=50, y=-4), "root": (0, -720, 0)}), (4.41, "linear", {**pose(DOWN, curl=0, jaw=50, y=-4), "root": (0, 0, 0)})])
# Hutan lengan: keempat lengan depan terbenam 1 sampai 4 detik (tick 20 sampai 80)
sunk = lambda k: pose(lean=10, jaw=30 + 20 * (k % 2), y=-3 + k % 2, **{f"a{a}": ((-24, -48, -24, 0, 0), FAN[a] * .7, 0) for a in range(4)})
act(m, "forest", 4.8, BASE, [(.6, "ease_out", pose(HIGH, lean=-12, jaw=50)), (1, "ease_in", sunk(0)), *[(round(1 + .5 * i, 1), "ease_in_out", sunk(i)) for i in range(1, 7)]])
# Himpitan: mengangkat badan lalu jatuh di 1,5 detik (tick 30)
act(m, "crush", 3, BASE, [(.9, "ease_out", pose((-58, 14, 10, 20, 30), curl=0, jaw=56, lean=-22, y=34)), (1.35, "linear", pose((-60, 14, 10, 20, 30), curl=0, jaw=66, lean=-24, y=37)), (1.5, "ease_in", pose((2, -2, 0, 4, 10), curl=0, jaw=30, lean=8, y=-7, squash=18)), (2.2, "linear", pose((2, -2, 0, 4, 10), curl=0, jaw=24, lean=8, y=-6, squash=14))])
# Raungan (terbuka 0,65 detik), kemunculan, terhuyung, mati
YELL = pose((58, 6, 10, 16, 24), curl=20, jaw=74, lean=-20, y=3)
act(m, "roar", 2, BASE, [(.4, "ease_in", pose((10, -20, 10, 50, 60), curl=30, jaw=0, lean=10, y=-3)), (.65, "ease_out", YELL), *[(round(.65 + .15 * i, 2), "linear", {**YELL, "hips": (-20, 5 * (-1) ** i, 0)}) for i in range(1, 6)], (1.6, "linear", YELL)])
UNDER = pose((80, 6, 4, 4, 4), curl=0, y=-120)
m.motion("emerge", 3, frames(BASE, [(0, "linear", UNDER), (.7, "ease_out", {**UNDER, "root.position": (0, -72, 0)}), (1.2, "linear", {**pose((80, 0, -10, -14, -20), curl=10, y=-70)}), (1.8, "ease_out", pose((50, -30, -20, 10, 30), jaw=20, y=2)), (2.2, "ease_out", YELL), (2.7, "linear", YELL), (3, "ease_in_out", BASE)]), "once")
LIMP = pose((4, -8, -2, 0, 2), curl=6, jaw=30, lean=16, y=-5, squash=-24)
act(m, "stagger", 3, BASE, [(.25, "ease_out", pose((50, 20, 20, 30, 40), curl=-20, jaw=60, lean=-24)), (.85, "ease_in", LIMP), (1.6, "ease_in_out", {**LIMP, "hips": (13, 5, 0)}), (2.5, "linear", LIMP)])
DEAD = {**pose((0, -6, 0, 0, 0), curl=10, jaw=44, lean=20, y=-8, squash=-34), "hips": (18, 0, 12)}
m.motion("death", 3, frames(BASE, [(0, "linear", {}), (.35, "ease_out", YELL), *[(round(.35 + .2 * i, 2), "linear", {**YELL, **{f"a{a}_2": (30 * (-1) ** (a + i), 20 * (-1) ** i, 0) for a in range(8)}}) for i in range(1, 5)], (1.8, "ease_in", DEAD), (3, "linear", {**DEAD, "jaw": (30, 0, 0)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 170 and g > 130 and b - r > 40)
