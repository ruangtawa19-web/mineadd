"""Hydra, penghuni sarang di lantai 100. Acuannya tiga gambar kiriman Zero (2026-12-24): naga kristal hitam berkepala tujuh, bertepi terang, dengan retakan ungu menyala.

Kepala tengah yang bermahkota memimpin; enam lainnya membawa unsur zona yang sudah dilewati pemain. Badan semuanya hitam ungu, warna unsur hanya di mata dan mulut.
Dibuat kecil lalu dibesarkan Attributes.SCALE. Detik gerakannya dipakai com.mineadd.entity.boss.Hydra."""
import math, random

from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, act

GLOWS = {
	"king": "(#a834d8, #dc5aff, #f8c8ff)", "ember": "(#e8581a, #ff9a30, #ffe08a)", "frost": "(#78c8f0, #b4ecff, #f2feff)", "storm": "(#e8b820, #ffee64, #fffcc8)",
	"tide": "(#189cd0, #46dcf4, #c0fcff)", "venom": "(#6cc020, #aaff50, #e8ffb4)", "umbra": "(#1cb0a0, #6ef0dc, #d0fff4)",
}
VEIN, CRYSTAL, RIM = "(#5a1fd0, #7c3cff, #a878ff)", "(#4a1cae, #7a3aea, #c6a2ff)", "(#3a3250, #5c5278, #8076a4)"
m = Model("hydra", {
	"ink": "(#08070d, #110f19, #1c1828)", "black": "#08070d", "rim": RIM,
	"coal": "(#0f0d16, #1b1826, #2c273b)", "slate": "(#1c1927, #332d44, #575070)", "vein": VEIN, "crystal": CRYSTAL, **GLOWS, **{k + "_pale": f"({v[1:-1].split(', ')[1]}, {v[1:-1].split(', ')[2]}, #ffffff)" for k, v in GLOWS.items()},
}, {
	"coal": f"fill = coal; grain = grains.clustered; pattern blotch {{ paint = fill.light; scale = (3px, 3px, 3px); density = .2; phase = 4; }} pattern border {{ paint = rim; width = 1px; edges = top; }} {AO}",
	"slate": f"fill = slate; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (3px, 2px, 3px); density = .28; phase = 2; }} pattern border {{ paint = rim; width = 1px; edges = top; }} {AO}",
	"cracked": f"fill = coal; grain = grains.clustered; pattern blotch {{ paint = vein; scale = (2px, 5px, 2px); density = .24; phase = 7; }} pattern border {{ paint = rim; width = 1px; edges = top; }} {AO}",
	"vein": "fill = vein; grain = grains.clustered;",
	"crystal": "fill = crystal; grain = grains.clustered; pattern border { paint = fill.light; width = 1px; edges = top; }",
	**{k: f"fill = {k}; grain = grains.clustered;" for k in GLOWS},
	**{k + "_tooth": f"fill = {k}_pale; grain = grains.clustered;" for k in GLOWS},
})
dice = random.Random(100)
m.joint("root", (0, 0, 0))
m.joint("body", (0, 22, 8), "root", "role = hips;")
m.joint("chest", (0, 26, -6), "body")
for i in range(4):
	m.joint(f"tail{i + 1}", (0, 18 - 3 * i, 34 + 18 * i), f"tail{i}" if i else "body")
for s, x in (("r", 1), ("l", -1)):
	for part, z in (("fore", -14), ("hind", 22)):
		m.joint(f"{s}_{part}", (20 * x, 22, z), "chest" if part == "fore" else "body")
		m.joint(f"{s}_{part}_shin", (32 * x, 16, z), f"{s}_{part}")

def plates(bone, x, ys, zs, thick=3):
	"""Sisi badan dari balok-balok yang menonjol tidak rata, sesekali diselingi kristal yang menyala dari dalam."""
	for y0, y1 in zip(ys, ys[1:]):
		for z0, z1 in zip(zs, zs[1:]):
			lit = dice.random() < .2
			out = dice.uniform(0, 1.2) if lit else dice.uniform(1, thick + 1.5)
			m.cube(bone, (x - 2, y0 + .3, z0 + .3), (2 + round(out, 1), y1 - y0 - .6, z1 - z0 - .6), "vein" if lit else dice.choice(("coal", "slate", "slate", "cracked")), mirror=True)

# Badan: inti gelap, dilapisi balok kristal hitam yang patah-patah
m.cube("body", (-19, 8, -6), (38, 26, 40), "cracked")
m.cube("body", (-15, 32, -4), (30, 6, 34), "coal")
m.cube("body", (-14, 5, -8), (28, 5, 38), "slate")
plates("body", 19, (9, 17, 25, 33), (-3, 7, 17, 26, 34))
for z, w in ((-6, 22), (6, 18), (18, 22), (29, 15)):
	m.cube("body", (-w / 2, 3 + z % 3, z), (w, 5, 9), "coal")
m.cube("chest", (-21, 9, -28), (42, 27, 26), "cracked")
m.cube("chest", (-16, 34, -24), (32, 7, 24), "coal")
plates("chest", 21, (10, 19, 28, 36), (-27, -18, -9, -2))
# Dada: pelat bertumpuk dengan inti yang membara di sela-selanya
m.cube("chest", (-11, 12, -30.5), (22, 20, 3), "vein")
for y, h, w, d in ((8, 5, 24, 4), (14.5, 6, 11, 5), (22, 6, 13, 5.6), (30, 6, 20, 5)):
	m.cube("chest", (-w / 2, y, -28 - d), (w, h, d + 1), "slate", (-6, 0, 0))
for x, y, h, d in ((8, 14, 7, 4), (9, 23, 6, 4.6), (15, 10, 8, 3), (15, 20, 9, 3.6)):
	m.cube("chest", (x, y, -28 - d), (5.4, h, d + 1), "coal", (-4, -8, 0), mirror=True)
m.cube("chest", (17, 27, -30), (9, 10, 13), "slate", (0, 0, -20), mirror=True)
# Punggung: gerombol kristal di antara duri hitam
for z, h, lean in ((-5, 13, -20), (4, 18, -24), (14, 15, -28), (24, 11, -32)):
	m.cube("body", (-2.5, 35, z), (5, h, 5), "crystal", (lean, 0, 0))
	m.cube("body", (-1.4, 35 + h * .86, z - h * .36 * lean / -24 * -1), (2.8, 5, 2.8), "crystal", (lean, 45, 0))
	m.cube("body", (5, 34, z + 2), (4, h * .62, 4), "slate", (lean, 0, -20), mirror=True)
	m.cube("body", (12, 32, z), (3, h * .45, 5), "crystal" if z in (4, 24) else "coal", (lean, 0, -34), mirror=True)
# Ekor melengkung naik dan berujung gerombol kristal
for i, (w, h) in enumerate(((28, 20), (21, 16), (15, 12), (11, 9))):
	z, y, b = 32 + 18 * i, max(1, 6 - 2 * i), f"tail{i + 1}"
	m.cube(b, (-w / 2, y, z), (w, h, 10), "cracked")
	m.cube(b, (-w / 2 + 1.5, y + .7, z + 9), (w - 3, h - 1.6, 10), "coal")
	m.cube(b, (-w / 2 - 1, y + h * .4, z + 1), (w + 2, h * .45, 7), "slate")
	m.cube(b, (-w / 2 + 3, y - 1, z + 2), (w - 6, 3, 15), "slate")
	for j in (0, 1):
		m.cube(b, (-2, y + h - 2, z + 2 + 9 * j), (4, 9 - i, 4), "crystal" if (i + j) % 2 else "slate", (-34, 0, 0))
		m.cube(b, (w / 2 - 4, y + h - 2.5, z + 3 + 9 * j), (3, 6 - i * .6, 4), "slate", (-30, 0, -24), mirror=True)
for x, z, w, h, tilt, roll in ((0, 101, 8, 32, 8, 0), (0, 94, 6, 20, -22, 0), (0, 108, 6, 22, 42, 0)):
	m.cube("tail4", (-w / 2, 6, z - w / 2), (w, h, w), "crystal", (tilt, 0, 0), (0, 6, z))
	m.cube("tail4", (-w * .3, 6 + h, z - w * .3), (w * .6, 4, w * .6), "crystal", (tilt, 0, 0), (0, 6, z))
for z, w, h, tilt, roll in ((101, 6, 24, 10, 24), (96, 5, 17, -14, 44), (107, 5, 18, 34, 38)):
	m.cube("tail4", (1, 6, z - w / 2), (w, h, w), "crystal", (tilt, 0, -roll), (1, 6, z), mirror=True)
	m.cube("tail4", (1 + w * .2, 6 + h, z - w * .3), (w * .6, 3, w * .6), "crystal", (tilt, 0, -roll), (1, 6, z), mirror=True)
# Kaki tebal seperti tiang, tiga cakar kristal
for part, z in (("fore", -14), ("hind", 22)):
	shin = part + "_shin"
	m.limb(part, (17, 15, z - 7.5), (17, 14, 15), "coal")
	m.limb(part, (22, 19, z - 9), (11, 11, 9), "slate", (0, 0, -8))
	m.limb(part, (24, 17, z + 1), (11, 9, 8), "slate", (0, 0, -8))
	m.limb(part, (29, 23, z - 3), (5, 9, 5), "crystal" if part == "fore" else "slate", (-14, 0, -26))
	m.limb(shin, (26, 3, z - 6.5), (13, 17, 13), "cracked")
	m.limb(shin, (25, 12, z - 7.8), (7, 6, 6), "slate")
	m.limb(shin, (33, 8, z - 7.4), (7, 8, 6), "slate")
	m.limb(shin, (35, 11, z + 1), (5, 7, 6), "coal")
	m.limb(shin, (28, 7, z - 7.4), (3, 4, 2), "vein")
	m.limb(shin, (24.5, 0, z - 10), (16, 6, 18), "coal")
	for t, x in enumerate((24, 30, 36)):
		m.limb(shin, (x, 0, z - 16), (5, 4.6, 8), "slate")
		m.limb(shin, (x + .8, 0, z - 21), (3.4, 3.4, 6), "crystal")

# Tujuh leher: (nama, x, y, z, tebal, unsur, condong ke luar, tunduk)
NECKS = [("c", 0, 34, -17, 13, "king", 0, 0), ("r1", 11, 32, -22, 10, "ember", 17, 8), ("l1", -11, 32, -22, 10, "frost", -17, 14), ("r2", 18, 28, -17, 10, "storm", 38, 0),
	("l2", -18, 28, -17, 10, "tide", -38, 6), ("r3", 20, 24, -6, 9, "venom", 60, 6), ("l3", -20, 24, -6, 9, "umbra", -60, -2)]
SEG = 15
for n, x, y, z, w, tint, *_ in NECKS:
	big = n == "c"
	seg = SEG + 3 * big
	for i in range(4):
		b, y0, half = f"{n}_{i}", y + seg * i, seg / 2
		m.joint(b, (x, y0, z), f"{n}_{i - 1}" if i else "chest")
		t = w + 3 - 2 * i if i < 2 else w + 1 - i
		m.cube(b, (x - t / 2, y0 - 1, z - t / 2), (t, half + 1, t), "slate")
		m.cube(b, (x - t / 2 + .8, y0 + half - .4, z - t / 2 + .8), (t - 1.6, half + 1.4, t - 1.6), "cracked" if i % 2 else "coal")
		m.cube(b, (x - 1.5, y0 + 1, z - t / 2 - .7), (3, seg - 3, 2), "vein")
		for j in (0, 1): # duri punggung
			m.cube(b, (x - 1.5, y0 + 1 + half * j, z + t / 2 - 2), (3, half + 1.6, 4), "crystal" if (i + j) % 3 == 2 else "slate", (-30, 0, 0))
	h, k = y + seg * 4, 1.3 if big else 1.08
	m.joint(n + "_head", (x, h, z), n + "_3", "role = head;" if big else "")
	m.joint(n + "_jaw", (x, h - 1, z - 2), n + "_head")
	def put(bone, at, size, material, rotate=None):
		m.cube(f"{n}_{bone}", (x + at[0] * k, h + at[1] * k, z + at[2] * k), [round(v * k, 1) for v in size], material, rotate)
	def pair(bone, at, size, material, rotate=(0, 0, 0)):
		put(bone, at, size, material, rotate if any(rotate) else None)
		put(bone, (-at[0] - size[0], at[1], at[2]), size, material, (rotate[0], -rotate[1], -rotate[2]) if any(rotate) else None)
	put("head", (-5.5, -1, -8), (11, 8, 11), "slate")
	put("head", (-4.4, .4, -19), (8.8, 4.6, 12), "coal")
	put("head", (-2.6, 4.4, -18), (5.2, 2, 12), "slate", (6, 0, 0))
	put("head", (-3.4, 3.6, -20), (6.8, 2.4, 3.4), "slate")
	pair("head", (1.4, 5, -11), (4.8, 2.6, 9), "slate", (12, 0, -14)) # alis tebal menukik ke moncong
	pair("head", (4.2, 2.2, -11), (2.2, 2.8, 5), tint, (12, 0, 0))
	put("head", (-3.4, -.6, -18), (6.8, 1.2, 12), tint)
	pair("head", (3, -.8, -19.4), (1.8, 2.4, 12), "coal")
	for z0, l in ((-19, 3.6), (-15.4, 2.4), (-12, 2.8)):
		pair("head", (2.9, -.6 - l, z0), (1.6, l, 1.6), tint + "_tooth")
	pair("head", (2.4, 6, -2), (2.8, 7, 3.4), "slate", (-38, 0, -12)) # tanduk
	pair("head", (3.8, 10, 3.4), (2, 6.5, 2.2), "crystal" if big else "slate", (-56, 0, -14))
	pair("head", (5, .6, -1), (2, 3, 8), "slate", (12, 24, 0))
	put("jaw", (-4.2, -3.6, -17), (8.4, 2.6, 18), "slate")
	put("jaw", (-3, -1.4, -15.6), (6, 1, 13), tint)
	for z0, l in ((-16.4, 3), (-12.6, 2.2)):
		pair("jaw", (2.3, -1.2, z0), (1.5, l, 1.5), tint + "_tooth")
	put("jaw", (-1.4, -6, -16), (2.8, 3.4, 3), "slate", (18, 0, 0))
	if big: # mahkota
		for a, l in ((-34, 8), (-14, 12), (14, 12), (34, 8)):
			put("head", (-1.3 + a / 9, 6, -5), (2.6, l, 2.6), "king", (-14, 0, -a))

def pose(tilt=(-26, -12, 26, 40), net=8, jaw=26, spread=1.0, **own):
	"""Semua leher dalam huruf S menurut condongnya masing-masing. own: {nama leher: (tilt, net, jaw)}"""
	out = {}
	for n, *_, lean, bow in NECKS:
		t, e, j = own.get(n, (tilt, net, jaw))
		lean *= spread
		for i, a in enumerate(t):
			# condongnya habis di dua ruas pertama lalu tegak lagi, supaya ketujuh kepala menghadap ke depan
			out[f"{n}_{i}"] = (a + bow * (.5 if i < 2 else 0), 0, lean * (.62, .3, -.34, -.34)[i])
		out[n + "_head"] = (e - sum(t) - bow, 0, -lean * .24)
		out[n + "_jaw"] = (j, 0, 0)
	return out
BASE = {**pose(spread=1.24), "tail1": (0, 8, 0), "tail2": (4, 14, 0), "tail3": (18, 16, 0), "tail4": (24, 12, 0)}
order = [n for n, *_ in NECKS]
def alive(seconds, amp):
	tracks = {b: hold(v) for b, v in BASE.items()}
	for k, n in enumerate(order):
		for i in (0, 2): # dua ruas saja, supaya berkasnya muat
			tracks[f"{n}_{i}"] = sway(seconds, BASE[f"{n}_{i}"], (amp * .7, amp, amp * .8), (k * .29 + i * .12) % 1)
		tracks[n + "_head"] = sway(seconds, BASE[n + "_head"], (4, 9, 3), (k * .29 + .5) % 1)
		tracks[n + "_jaw"] = sway(seconds, BASE[n + "_jaw"], (8, 0, 0), (k * .37) % 1)
	for i in range(4):
		tracks[f"tail{i + 1}"] = sway(seconds, BASE[f"tail{i + 1}"], (0, 7 + 2 * i, 0), i * .15)
	return {**tracks, "body.position": sway(seconds, (0, 0, 0), (0, 1, 0)), "chest": sway(seconds, (0, 0, 0), (1.5, 0, 0), .2)}
m.motion("idle", 6, alive(6, 5))
m.motion("walk", 3, alive(3, 7))
def neck(n, *sets):
	"""Hanya tulang satu leher, supaya leher lainnya tetap bergoyang sendiri selama jurus ini."""
	return {b: v for pose in sets for b, v in pose.items() if b.startswith(n + "_")}

def turn(tilt, yaw):
	"""Rebah sejauh tilt lalu diputar ke yaw (positif = kirinya), ditulis dalam urutan sudut Ashfox: x di luar, lalu y, lalu z."""
	a, b = math.radians(-tilt), math.radians(yaw)
	x, y = math.atan2(math.sin(a), math.cos(b) * math.cos(a)), math.asin(math.sin(b) * math.cos(a))
	z = math.atan2(-math.sin(b) * math.sin(a), math.cos(b))
	return tuple(round(v, 2) for v in (-math.degrees(x), math.degrees(y), -math.degrees(z)))

def reach(n, yaw, a, b, c, d, net=4, jaw=2):
	"""Leher rebah ke lantai di arah yaw. HydraRig menghitung letak kepalanya dari berkas gerakan ini."""
	return {f"{n}_0": turn(a, yaw), f"{n}_1": (b, 0, 0), f"{n}_2": (c, 0, 0), f"{n}_3": (d, 0, 0), n + "_head": (net - a - b - c - d - 8, 0, 0), n + "_jaw": (jaw, 0, 0)}

DIP = {"chest": (8, 0, 0), "body.position": (0, -3, 0)}
STILL = {"chest": (0, 0, 0), "body.position": (0, 0, 0)}
YAW = {"c": 0, "r1": -14, "l1": 14, "r2": -38, "l2": 38, "r3": -68, "l3": 68}
DOWN = {n: reach(n, y, *((72, 43, 6, -28) if n == "c" else (70, 54, 2, -30) if n[1] == "1" else (74, 44, 2, -26) if n[1] == "2" else (80, 32, 6, -20))) for n, y in YAW.items()}
REAR = {**BASE, **pose((-34, -20, 14, 22), -4, 6, .8), "chest": (-10, 0, 0)}
ROAR = {**BASE, **pose((-14, -6, 14, 26), -26, 54, 1.25), "chest": (-16, 0, 0), "body.position": (0, 3, 0)}
act(m, "roar", 2, {**BASE, **STILL}, [(.4, "ease_in_out", REAR), (.65, "ease_out", ROAR), (1.1, "linear", {**ROAR, "chest": (-14, 0, 3)}), (1.6, "linear", {**ROAR, "chest": (-14, 0, -3)})])
# Terkaman tiap kepala: kena di 1.5 dan tertancap sampai 3.9
for n in order:
	stance = {**neck(n, BASE), **STILL}
	back = {**neck(n, pose((-46, -26, 24, 44), 0, 40)), "chest": (-6, 0, 0)}
	hit = {**DOWN[n], **DIP}
	act(m, "bite_" + n, 4.8, stance, [(.8, "ease_in_out", back), (1.3, "linear", back), (1.5, "ease_in", hit), (1.7, "linear", {**hit, n + "_3": (DOWN[n][n + "_3"][0] - 6, 6, 0)}), (2.7, "linear", {**hit, n + "_3": (DOWN[n][n + "_3"][0], -6, 0)}), (3.9, "linear", hit)])
# Sembur unsur tiap kepala: mulai 1.0, selesai 2.4
for n in order[1:]:
	back, spit = neck(n, pose((-40, -26, 10, 30), -14, 10)), neck(n, pose((-8, 12, 34, 26), 26, 48))
	act(m, "spit_" + n, 3, neck(n, BASE), [(.7, "ease_in_out", back), (1, "ease_out", spit), (2.4, "linear", spit)])
# Leher tengah menyapu lantai dari sisi kirinya ke sisi kanannya, 1.2 sampai 2.3
side = lambda y: {**DOWN["c"], "c_0": turn(72, y), **DIP}
act(m, "sweep", 3.5, {**neck("c", BASE), **STILL}, [(.7, "ease_in_out", {**neck("c", REAR), "chest": (-6, 0, 0)}), (1.1, "ease_in", side(70)), (1.2, "linear", side(70)), *((round(1.2 + .1 * i, 2), "linear", side(70 - 140 * i / 11)) for i in range(1, 11)), (2.3, "linear", side(-70)), (2.6, "linear", side(-70))])
# Kaki depan diangkat lalu dihentakkan di 0.8
act(m, "attack", 1.6, STILL, [(.5, "ease_out", {"chest": (-18, 0, 0), "body.position": (0, 2, 0)}), (.65, "linear", {"chest": (-18, 0, 0), "body.position": (0, 2, 0)}), (.8, "ease_in", {"chest": (6, 0, 0), "body.position": (0, -4, 0)}), (1, "linear", {"chest": (6, 0, 0), "body.position": (0, -4, 0)})])
# Ekor melecut dari sisi kirinya ke kanannya, 1.0 sampai 1.7
lash = lambda y: {"tail1": (0, y, 0), "tail2": (2, y * .8, 0), "tail3": (8, y * .6, 0), "tail4": (10, y * .5, 0)}
act(m, "tail", 2.6, {b: BASE[b] for b in lash(0)}, [(.8, "ease_in_out", lash(34)), (1, "linear", lash(34)), (1.7, "ease_in_out", lash(-34)), (2, "linear", lash(-34))])
# Semua kepala menyembur bersama, 1.4 sampai 3.2
BREATH = {**BASE, **pose((-6, 8, 30, 30), 34, 50, .9), "chest": (6, 0, 0)}
act(m, "chorus", 4, {**BASE, **STILL}, [(1, "ease_in_out", REAR), (1.4, "ease_out", BREATH), (3.2, "linear", {**BREATH, "chest": (6, 6, 0)})])
# Badannya mengejang, telur menetas di 1.5
act(m, "brood", 3, STILL, [(.6, "ease_in_out", {"chest": (10, 0, 0), "body.position": (0, -5, 0)}), (1.2, "linear", {"chest": (10, 0, 5), "body.position": (0, -5, 0)}), (1.5, "ease_out", {"chest": (-10, 0, 0), "body.position": (0, 3, 0)}), (2.2, "linear", {"chest": (-8, 0, 0), "body.position": (0, 2, 0)})])
# Raja: menengadah dan mahkotanya memanggil hujan bisa, 1.0 sampai 4.5
high = neck("c", pose((-10, -8, 4, 10), -40, 56))
act(m, "doom", 5, neck("c", BASE), [(1, "ease_in_out", high), (2.7, "linear", {**high, "c_1": (-8, 0, 7)}), (4.5, "linear", {**high, "c_1": (-8, 0, -7)})])
# Kakinya patah: semua kepala terkulai di lantai dari 0.8 sampai 7
FLAT = {b: v for n in order for b, v in DOWN[n].items()}
act(m, "topple", 8, {**{b: v for b, v in BASE.items() if "tail" not in b}, **STILL}, [(.3, "ease_out", {**{b: v for b, v in REAR.items() if "tail" not in b}, "body.position": (0, 2, 0)}), (.8, "ease_in", {**FLAT, **DIP}), (7, "linear", {**FLAT, **DIP})])
# Satu kepala putus: sisanya menggeliat
REEL = {**BASE, **pose((-30, -30, -10, 10), -30, 50, 1.3), "chest": (-10, 0, 5)}
act(m, "stagger", 3, {**BASE, **STILL}, [(.3, "ease_out", REEL), (.8, "ease_in_out", {**REEL, **pose((-10, 10, 20, 20), 10, 40, 1.1), "chest": (0, 0, -5)}), (1.5, "ease_in_out", {**REEL, "chest": (-4, 0, 3)})])
# Muncul dari bawah lantai sarangnya, meraung di 2.2
DEEP = {**REAR, "root.position": (0, -150, 0)}
m.motion("emerge", 3, frames({**BASE, **STILL, "root.position": (0, 0, 0)}, [(0, "linear", DEEP), (.6, "linear", {**DEEP, "root.position": (0, -120, 0)}), (1.9, "ease_out", REAR), (2.2, "ease_out", ROAR), (2.7, "linear", ROAR), (3, "ease_in_out", {})]), "once")
GONE = {**FLAT, "chest": (10, 0, 0), "body.position": (0, -7, 0), "tail1": (0, 4, 0), "tail2": (0, 8, 0), "tail3": (0, 10, 0), "tail4": (0, 6, 0), "r_fore": (0, 0, -16), "l_fore": (0, 0, 16), "r_hind": (0, 0, -16), "l_hind": (0, 0, 16)}
m.motion("death", 3, frames({**BASE, **STILL}, [(0, "linear", {}), (.6, "ease_out", REEL), (1.1, "linear", {**REEL, "chest": (-14, 0, -4)}), (1.9, "ease_in", GONE), (3, "linear", GONE)]), "hold_on_last_frame")

if __name__ == "__main__":
	lit = [c for ramp in (*GLOWS.values(), VEIN, CRYSTAL, RIM) for c in ramp[1:-1].split(", ")]
	# Tepi kristalnya ikut menyala redup, supaya siluetnya tetap terbaca di sarang yang gelap
	m.export(glow=lambda r, g, b: any(math.dist((r, g, b), tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))) < 6 for c in lit))
