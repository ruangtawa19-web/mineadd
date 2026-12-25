"""Mata Badai, penjaga lantai 70: bola mata raksasa yang melayang di dalam cincin-cincin batu bermata, dan semuanya menatap. Acuan nyata: anatomi mata (sklera berurat, iris berserat, saraf optik yang terjulur), bola armilari, dan dinding awan di sekeliling mata badai.

Siluet: mata di tengah, kelopak berbulu mata tajam, dua cincin miring yang berputar berlawanan, mahkota pecahan emas di belakang, dan saraf menjuntai sampai lantai. Detik kena harus sama dengan tick di com.mineadd.entity.boss.StormEye."""
import math

from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, bone, flesh, glow

m = Model("storm_eye", {
	"ink": "(#07070f, #0f1020, #1b1e36)", "black": "#07070f",
	"white": "(#a79a94, #e0d8cc, #fffaf0)", "vein": "(#4a0c18, #a01c2c, #e0484c)", "lid": "(#241a38, #453257, #755a86)", "nerve": "(#3a1222, #7a2a3e, #c06070)",
	"stone": "(#1e2440, #3c4772, #7382b4)", "gold": "(#3f2d14, #8c6c30, #d0aa58)", "bolt": "(#f0a800, #ffe440, #fffcc8)", "iris": "(#a05000, #ffb400, #fff27a)", "tooth": "(#8a8270, #d9d0b8, #fdf8ea)",
}, {
	"white": f"fill = white; grain = grains.clustered; pattern blotch {{ paint = vein; scale = (1px, 4px, 1px); density = .1; phase = 4; }} {AO}", "vein": flesh("vein", density=.14), "lid": flesh("lid", density=.24), "nerve": flesh("nerve", density=.2),
	"stone": f"fill = stone; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (3px, 2px, 3px); density = .2; phase = 3; }} pattern border {{ paint = gold; width = 1px; edges = top; }} {AO}",
	"gold": f"fill = gold; grain = grains.clustered; pattern border {{ paint = fill.light; width = 1px; edges = top; }} {AO}", "bolt": glow("bolt"), "iris": glow("iris"), "tooth": bone("tooth"), "void": "fill = ink; grain = grains.clustered;",
})
C = 58 # tinggi pusat mata
m.joint("root", (0, 0, 0))
m.joint("core", (0, C, 0), "root", "role = hips;")
m.joint("eye", (0, C, 0), "core", "role = head;")
m.joint("lid_top", (0, C, 2), "core")
m.joint("lid_low", (0, C, 2), "core")
m.joint("halo", (0, C, 18), "core")
for ring in "ab":
	m.joint("tilt_" + ring, (0, C, 0), "core")
	m.joint("spin_" + ring, (0, C, 0), "tilt_" + ring)
NERVES = (("a", 5, -3), ("b", 10, 5), ("c", 4, 9))
for s, k in (("r", 1), ("l", -1)):
	for n, x, z in NERVES:
		for j in range(3):
			m.joint(f"{s}_{n}{j}", (x * k, 43 - 14.5 * j, z), f"{s}_{n}{j - 1}" if j else "core")

# Bola mata, dibulatkan dari enam balok
for w, h, d in ((28, 20, 20), (20, 28, 20), (20, 20, 28), (26, 26, 14), (14, 26, 26), (26, 14, 26)):
	m.cube("eye", (-w / 2, C - h / 2, -d / 2), (w, h, d), "white")
m.cube("eye", (-8, C - 8, -15.4), (16, 16, 3), "gold")
m.cube("eye", (-7, C - 7, -16.2), (14, 14, 3), "iris")
m.cube("eye", (-9.4, C - 4, -15), (19, 8, 3), "iris")
m.cube("eye", (-4, C - 9.4, -15), (8, 19, 3), "iris")
m.cube("eye", (-1.5, C - 8, -17), (3, 16, 3), "void")
m.cube("eye", (-2.5, C - 4.5, -17), (5, 9, 3), "void")
m.cube("eye", (2.6, C + 3, -17.2), (2, 3, 1), "tooth")
for x, y, z, w, h, d, r in ((9, 6, -13.6, 5, 1, 2, 24), (9, -7, -13.6, 5, 1, 2, -24), (4, 11, -13.2, 1, 5, 2, -20), (4, -14, -13.2, 1, 5, 2, 16), (12, 2, -11, 2, 1, 14, 0), (12, -5, -10, 2, 1, 12, 0), (6, 12.4, -10, 1, 2, 14, 0)):
	m.cube("eye", (x, C + y, z), (w, h, d), "vein", (0, 0, r), mirror=True)
# Mangkuk daging dan saraf optik di belakang
m.cube("core", (-12, C - 12, 5), (24, 24, 10), "nerve")
m.cube("core", (-8, C - 8, 12), (16, 16, 8), "nerve")
m.cube("core", (-4, C - 5, 18), (8, 9, 10), "vein", (24, 0, 0))
m.cube("core", (-9, C - 17, -4), (18, 6, 18), "nerve")
# Kelopak dan bulu mata yang lebih mirip taring
for name, s in (("lid_top", 1), ("lid_low", -1)):
	flip = lambda y, h: C + (y if s > 0 else -y - h)
	m.cube(name, (-15, flip(9, 5), -13), (30, 5, 26), "lid")
	m.cube(name, (-12, flip(13, 4), -9), (24, 4, 20), "lid")
	m.cube(name, (-14, flip(7, 6), -17), (28, 6, 5), "lid", (-12 * s, 0, 0))
	m.cube(name, (-13, flip(6, 2), -17.6), (26, 2, 3), "vein")
	m.cube(name, (12, flip(2, 9), -11), (4, 9, 22), "lid", (0, 0, 8 * s), mirror=True)
	for x, l in ((1, 7), (4.4, 9), (7.8, 7), (11, 5)):
		m.cube(name, (x, flip(7, 2), -17 - l), (2, 2, l), "tooth", (-20 * s, 12 - x * 3, 0), mirror=True)
	m.cube(name, (6, flip(15, 9), -4), (3, 9, 3), "gold", (-14 * s, 0, -24 * s), mirror=True)
# Mahkota pecahan di belakang
for i in range(6):
	a = (i + .5) * 30 - 90
	l = (22, 13, 18, 26, 13, 20)[i]
	x, y = math.cos(math.radians(a)), math.sin(math.radians(a))
	m.cube("halo", (x * (20 + l / 2) - 2, C + y * (20 + l / 2) - l / 2, 17), (4, l, 3), "gold", (0, 0, a - 90), mirror=True)
	m.cube("halo", (x * 20 - 1, C + y * 20 - 5, 16.4), (2, 10, 2), "bolt", (0, 0, a - 90), mirror=True)
# Cincin bermata: tiap potong diputar mengelilingi sumbu y
def ring(name, radius, count, high, thick, eyes):
	step = 360 / count
	wide = 2 * radius * math.tan(math.radians(step / 2)) - 1
	for i in range(count):
		a = i * step + step / 2
		def put(x, y, z, w, h, d, material):
			m.cube(name, (x - w / 2, C + y - h / 2, -radius + z - d / 2), (w, h, d), material, (0, a, 0), (0, C, 0))
		if (i * 5) % 7 != 3: # beberapa potong sudah hilang
			put(0, 0, 0, wide, high, thick, "stone")
			put(0, 0, 0, wide - 5, high + 3, thick - 1, "gold")
		else:
			put(0, 0, 0, wide * .5, high - 2, thick - 1, "bolt")
			continue
		if i % 2 == eyes:
			put(0, 0, -thick / 2 - .5, 7, 6, 3, "white")
			put(0, 0, -thick / 2 - 1.4, 3, 4, 3, "iris")
			put(0, 0, -thick / 2 - 2, 1, 4, 3, "void")
			put(0, 3.4, -thick / 2 - 1, 8, 2, 3, "lid")
			put(0, 0, thick / 2 + .8, 5, 5, 2, "nerve")
		else:
			put(0, high / 2 + 4, 0, 3, 7, 3, "gold")
			put(0, -high / 2 - 4, 0, 3, 7, 3, "gold")
ring("spin_a", 40, 14, 6, 5, 0)
ring("spin_b", 29, 10, 5, 4, 1)
# Saraf yang menjuntai
for n, x, z in NERVES:
	for j, w in enumerate((5, 4, 3)):
		y = 43 - 14.5 * j
		m.limb(f"{n}{j}", (x - w / 2, max(0, y - 15), z - w / 2), (w, 16 if j < 2 else 14, w), "nerve")
		m.limb(f"{n}{j}", (x - w / 2 - .6, y - 7, z - w / 2 - .6), (w + 1, 2, w + 1), "vein")
	m.limb(f"{n}2", (x - 2.5, 0, z - 2.5), (5, 5, 5), "white")
	m.limb(f"{n}2", (x - 1, 1, z - 3.4), (2, 3, 2), "iris")

# ---- Gerakan ----
def pose(lid=2, low=None, look=(0, 0), y=0, z=0, x=0, lean=0, roll=0, a=(24, 0, 16), b=(70, 0, -20), ring=None, hang=(4, 7, 9), spread=16, **more):
	"""lid = kelopak menutup (0 terbuka lebar, 62 tertutup); look = lirikan; a dan b = miringnya kedua cincin."""
	out = {"core": (lean, 0, roll), "eye": (look[0], look[1], 0), "lid_top": (lid, 0, 0), "lid_low": (-(lid if low is None else low), 0, 0), "tilt_a": a, "tilt_b": b, "tilt_a.position": ring or (0, 0, 0), "root.position": (x, y, z)}
	for s, k in (("r", 1), ("l", -1)):
		for i, (n, _, _) in enumerate(NERVES):
			for j in range(3):
				out[f"{s}_{n}{j}"] = (hang[j] - (lean if j == 0 else 0), 0, (spread * (1, 1.8, .7)[i] if j == 0 else spread * .2 * (2 - j)) * -k)
	return {**out, **more}
BASE = pose()
def spin(seconds, a, b, halo=0):
	return {"spin_a": [(0, (0, 0, 0), "linear"), (seconds, (0, 360 * a, 0), "linear")], "spin_b": [(0, (0, 0, 0), "linear"), (seconds, (0, -360 * b, 0), "linear")], "halo": [(0, (0, 0, 0), "linear"), (seconds, (0, 0, 360 * halo), "linear")]}
def act(name, seconds, poses, a=1, b=1, loop="once"):
	m.motion(name, seconds, {**frames(BASE, [*([] if poses[0][0] == 0 else [(0, "ease_out", {})]), *poses, (seconds, "linear", {})]), **spin(seconds, a, b)}, loop)
def drift(s, amp):
	"""Mata melirik ke sana kemari lalu kembali menatap; sarafnya mengambang."""
	dart = [(0, 0, 0), (.3, 0, 0), (.32, 6, 22), (.45, 6, 24), (.47, -10, -18), (.6, -10, -20), (.62, 0, 0), (1, 0, 0)]
	blink = [(0, 2), (.76, 2), (.79, 62), (.82, 2), (1, 2)]
	return {**{k: hold(v) for k, v in BASE.items()}, "eye": [(round(t * s, 2), (x, y, 0), "linear") for t, x, y in dart], "lid_top": [(round(t * s, 2), (v, 0, 0), "linear") for t, v in blink], "lid_low": [(round(t * s, 2), (-v, 0, 0), "linear") for t, v in blink],
		"root.position": sway(s, (0, 2, 0), (0, 2, 0), .75), "tilt_a": sway(s, BASE["tilt_a"], (10, 0, 8)), "tilt_b": sway(s, BASE["tilt_b"], (8, 0, 12), .3),
		**{f"{p}_{n}{j}": sway(s, BASE[f"{p}_{n}{j}"], (amp + 3 * j, 0, 4), i * .17 - j * .14 + .4 * (p == "l")) for p in "rl" for i, (n, _, _) in enumerate(NERVES) for j in range(3)}, **spin(s, 1, 1)}
m.motion("idle", 6, drift(6, 6))
m.motion("walk", 3, {**drift(3, 8), "core": hold((12, 0, 0))})

FLAT = dict(a=(0, 0, 0), b=(0, 0, 0))
UPRIGHT = dict(a=(90, 0, 0), b=(90, 0, 0)) # cincin mengelilingi pandangan, seperti bidikan
SHUT = pose(62, y=-4, lean=14, hang=(20, 24, 24), spread=2, a=(60, 0, 0), b=(60, 0, 0))
WIDE = pose(-6, y=4, lean=-8, hang=(-14, -14, -10), spread=26, **UPRIGHT)
# Hantaman cincin: kena 0,6 detik (tick 12)
act("attack", 1.3, [(.35, "ease_out", pose(40, z=8, lean=-20, a=(-40, 0, 0), b=(-40, 0, 0))), (.6, "ease_in", pose(10, z=-26, y=-10, lean=24, a=(14, 0, 0), b=(14, 0, 0), hang=(-30, -20, -10))), (.85, "linear", pose(10, z=-24, y=-10, lean=22, a=(14, 0, 0), b=(14, 0, 0), hang=(-24, -20, -10)))], 2, 2)
# Sinar: membidik 0,7 detik, menembak 1,3 sampai 2,3 detik (tick 26 sampai 46)
AIM, FIRE = pose(48, lean=6, z=6, **UPRIGHT), pose(-4, z=14, lean=2, hang=(-30, -30, -20), spread=20, **UPRIGHT)
act("beam", 3, [(.6, "ease_out", AIM), (1.2, "linear", pose(54, lean=8, z=8, **UPRIGHT)), (1.3, "ease_in", FIRE), *[(round(1.4 + .1 * i, 1), "linear", {**FIRE, "root.position": (.8 * (-1) ** i, .8 * (i % 3 - 1), 14)}) for i in range(9)], (2.3, "linear", FIRE), (2.6, "ease_out", pose(56, y=-4, lean=10))], 3, 4)
# Petir beruntun: menengadah 1,0 sampai 3,4 detik (tick 20 sampai 68)
SKY = lambda i: pose(4, look=(-34, 8 * (-1) ** i), lean=-14, y=8, a=(8 * (-1) ** i, 0, 0), b=(0, 0, 10 * (-1) ** i), spread=24, hang=(-6, -10, -10))
act("bolts", 4.2, [(.7, "ease_in", SHUT), (1, "ease_out", SKY(0)), *[(round(1 + .4 * i, 1), "ease_in_out", SKY(i)) for i in range(1, 7)], (3.8, "ease_in", pose(40))], 3, 3)
# Cincin luar dilempar seperti gergaji: 1,1 detik (tick 22), terjauh 2,0 detik (tick 40), kembali 2,9 detik (tick 58)
SAW = lambda far: pose(6, look=(8, 0), z=4, a=(0, 0, 90), ring=(0, -14 if far else 0, -far), spread=16)
act("saw", 3.6, [(.6, "ease_out", pose(44, a=(0, 0, 90), z=10, lean=-6)), (1.1, "linear", SAW(0)), (2, "ease_out", SAW(122)), (2.9, "ease_in", SAW(0)), (3.05, "ease_out", pose(50, z=16, lean=-10, a=(0, 0, 80)))], 9, 2)
# Lenyap 0,7 detik (tick 14), muncul 0,8 detik di balik sasaran, meledak 1,9 detik (tick 38)
DOT = pose(62, y=6, a=(90, 0, 0), b=(0, 0, 90), hang=(60, 60, 60), spread=0)
act("blink", 2.8, [(.4, "ease_out", SHUT), (.7, "ease_in", {**DOT, "root.position": (0, 260, 0)}), (.8, "linear", {**DOT, "root.position": (0, 260, 0)}), (.95, "ease_out", DOT), (1.7, "linear", {**SHUT, "root.position": (0, -8, 0)}), (1.9, "ease_in", WIDE), (2.3, "linear", WIDE)], 4, 5)
# Tatapan: terpejam 0,5 sampai 2,3 detik, terbuka penuh 2,4 detik (tick 48), lalu lelah sampai 4,0 detik
DRY = pose(50, 40, look=(30, 0), y=-18, lean=26, hang=(30, 20, 10), spread=4, a=(30, 0, 30), b=(20, 0, -36))
act("gaze", 4.6, [(.5, "ease_out", SHUT), *[(round(.5 + .3 * i, 1), "ease_in_out", {**SHUT, "root.position": (0, -4 + 2 * i, 0), "core": (14, 0, 5 * (-1) ** i), "tilt_a": (60 + 5 * i, 0, 0), "tilt_b": (60 + 5 * i, 0, 0)}) for i in range(1, 7)], (2.4, "ease_out", WIDE), (2.65, "linear", WIDE), (3, "ease_in", DRY), (4, "linear", DRY)], 4, 5)
# Sinar rendah yang berputar: 1,2 sampai 4,2 detik (tick 24 sampai 84)
LOW = pose(0, look=(14, 0), y=-16, **FLAT, spread=34, hang=(-10, -10, -10))
act("sweep", 5, [(.6, "ease_out", SHUT), (1.2, "ease_in", LOW), (4.2, "linear", LOW), (4.6, "ease_out", pose(56, y=-8, lean=10))], 6, 7)
SCREAM = [(round(.65 + .15 * i, 2), "linear", {**WIDE, "eye": (4 * (-1) ** i, 7 * (-1) ** (i // 2), 0), "root.position": (1.2 * (-1) ** i, 4, 0)}) for i in range(1, 6)]
act("roar", 2, [(.4, "ease_in", SHUT), (.65, "ease_out", WIDE), *SCREAM, (1.6, "linear", WIDE)], 3, 4)
act("emerge", 3, [(0, "linear", {**DOT, "root.position": (0, -100, 0)}), (.5, "linear", {**DOT, "root.position": (0, -96, 0)}), (1.5, "ease_out", {**SHUT, "root.position": (0, 10, 0)}), (2.05, "linear", {**SHUT, "root.position": (0, 6, 0)}), (2.2, "ease_out", WIDE), (2.7, "linear", WIDE)], 3, 4)
act("stagger", 3, [(.25, "ease_out", WIDE), (.85, "ease_in", {**DRY, "root.position": (0, -22, 0)}), (1.6, "ease_in_out", {**DRY, "root.position": (0, -19, 0), "eye": (20, 20, 0)}), (2.5, "linear", {**DRY, "root.position": (0, -22, 0)})], 1, 1)
FALLEN = pose(34, 0, look=(-10, 26), y=-32, lean=20, roll=34, a=(4, 0, -34), b=(8, 0, -34), hang=(70, 10, 4), spread=30)
m.motion("death", 3, {**frames(BASE, [(0, "linear", {}), (.3, "ease_out", WIDE), *[(round(.4 + .1 * i, 1), "linear", {**WIDE, "eye": (12 * (-1) ** i, 16 * (-1) ** (i // 2), 0)}) for i in range(8)], (1.6, "ease_in", FALLEN), (1.75, "ease_out", {**FALLEN, "root.position": (0, -26, 0)}), (1.9, "ease_in", FALLEN), (3, "linear", {**FALLEN, "lid_top": (56, 0, 0)})]),
	"spin_a": [(0, (0, 0, 0), "linear"), (1.6, (0, 700, 0), "ease_out"), (3, (0, 720, 0), "linear")], "spin_b": [(0, (0, 0, 0), "linear"), (1.6, (0, -700, 0), "ease_out"), (3, (0, -720, 0), "linear")]}, "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 235 and g > 150 and b < 205 and r - b > 48 and (r - b > 135 or g > 245))
