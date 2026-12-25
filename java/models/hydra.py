"""Hydra, penghuni sarang di lantai 100. Acuannya tiga gambar kiriman Zero (2026-12-24): naga kristal hitam berkepala tujuh, bertepi terang, dengan retakan ungu menyala.

Kepala tengah yang bermahkota memimpin; enam lainnya membawa unsur zona yang sudah dilewati pemain. Semuanya hitam dengan mata, gigi, dan tenggorokan ungu; warna unsur hanya di ujung tanduk.
Dibuat kecil lalu dibesarkan Attributes.SCALE. Detik gerakannya dipakai com.mineadd.entity.boss.Hydra."""
import math, random

from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, act

GLOWS = {
	"king": "(#a834d8, #dc5aff, #f8c8ff)", "ember": "(#e8581a, #ff9a30, #ffe08a)", "frost": "(#78c8f0, #b4ecff, #f2feff)", "storm": "(#e8b820, #ffee64, #fffcc8)",
	"tide": "(#189cd0, #46dcf4, #c0fcff)", "venom": "(#6cc020, #aaff50, #e8ffb4)", "umbra": "(#1cb0a0, #6ef0dc, #d0fff4)",
}
VEIN, CRYSTAL, RIM = "(#5a1fd0, #7c3cff, #a878ff)", "(#4a1cae, #7a3aea, #c6a2ff)", "(#4a4168, #766a9c, #a89cd0)"
MAW, TOOTH = "(#8a3cff, #b878ff, #ecd4ff)", "(#5c4a98, #9c86dc, #e2d4ff)"
m = Model("hydra", {
	"ink": "(#08070d, #110f19, #1c1828)", "black": "#08070d", "rim": RIM,
	"coal": "(#0c0a13, #1d192a, #393250)", "slate": "(#1c1927, #3a344e, #7a7098)", "vein": VEIN, "crystal": CRYSTAL, "maw": MAW, "tooth": TOOTH, **GLOWS,
}, {
	"coal": f"fill = coal; grain = grains.clustered; pattern blotch {{ paint = fill.light; scale = (3px, 3px, 3px); density = .14; phase = 4; }} pattern border {{ paint = rim; width = 1px; edges = top; }} {AO}",
	"slate": f"fill = slate; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (3px, 3px, 3px); density = .18; phase = 2; }} pattern border {{ paint = rim; width = 1px; edges = top; }} {AO}",
	"cracked": f"fill = coal; grain = grains.clustered; pattern blotch {{ paint = vein; scale = (2px, 5px, 2px); density = .24; phase = 7; }} pattern border {{ paint = rim; width = 1px; edges = top; }} {AO}",
	"vein": "fill = vein; grain = grains.clustered;",
	"crystal": "fill = crystal; grain = grains.clustered; pattern border { paint = fill.light; width = 1px; edges = top; }",
	**{k: f"fill = {k}; grain = grains.clustered;" for k in GLOWS},
	"maw": "fill = maw; grain = grains.clustered;",
	"tooth": "fill = tooth; grain = grains.clustered;",
})
m.most = 125
dice = random.Random(100)
loose = lambda a, b: round(dice.uniform(a, b), 1)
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
m.cube("chest", (-9, 11, -30), (18, 21, 3), "vein")
for y, h, w, d, tilt in ((6, 7, 13, 4, 16), (13, 7, 12, 6, 20), (20.5, 7, 12.5, 7, 18), (28, 7, 13, 6, 14)):
	m.cube("chest", (.6, y, -28 - d), (w, h, d + 1), "slate" if y % 2 else "coal", (-10, -16, tilt), mirror=True)
m.cube("chest", (-2.5, 14, -38), (5, 14, 6), "slate", (-12, 0, 0)) # lunas dada
for x, y, h, d in ((8, 14, 7, 4), (9, 23, 6, 4.6), (15, 10, 8, 3), (15, 20, 9, 3.6)):
	m.cube("chest", (x, y, -28 - d), (5.4, h, d + 1), "coal", (-4, -8, 0), mirror=True)
m.cube("chest", (17, 27, -30), (9, 10, 13), "slate", (0, 0, -20), mirror=True)
for x, y, z, h, w, lean, roll in ((17, 34, -20, 18, 6, -22, -30), (21, 31, -13, 13, 5, -30, -48), (13, 36, -12, 12, 4, -34, -16)):
	m.cube("chest", (x, y, z), (w, h, w), "crystal" if x == 17 else "slate", (lean, 0, roll), mirror=True)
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
for x, z, w, h, tilt, roll in ((0, 101, 10, 42, 8, 0), (0, 94, 7, 28, -22, 0), (0, 108, 7, 30, 42, 0)):
	m.cube("tail4", (-w / 2, 6, z - w / 2), (w, h, w), "crystal", (tilt, 0, 0), (0, 6, z))
	m.cube("tail4", (-w * .3, 6 + h, z - w * .3), (w * .6, 4, w * .6), "crystal", (tilt, 0, 0), (0, 6, z))
for z, w, h, tilt, roll in ((101, 8, 32, 10, 24), (96, 6, 24, -14, 46), (107, 6, 25, 34, 40)):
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
NECKS = [("c", 0, 34, -17, 16, "king", 0, -4), ("r1", 12, 32, -22, 13, "ember", 30, 20), ("l1", -12, 32, -22, 13, "frost", -27, 14), ("r2", 18, 28, -17, 13, "storm", 54, -6),
	("l2", -18, 28, -17, 13, "tide", -58, 24), ("r3", 20, 24, -6, 12, "venom", 82, 24), ("l3", -20, 24, -6, 12, "umbra", -78, 4)]
SEG = 19
for n, x, y, z, w, tint, *_ in NECKS:
	big = n == "c"
	seg = SEG + 4 * big
	for i in range(4):
		b, y0 = f"{n}_{i}", y + seg * i
		m.joint(b, (x, y0, z), f"{n}_{i - 1}" if i else "chest")
		t = w + 2 - 1.6 * i
		m.cube(b, (x - t / 2 + 1.6, y0 - 2, z - t / 2 + 1.6), (t - 3.2, seg + 3, t - 3.2), "cracked")
		step = seg / 3
		for j in range(3):
			# Kerah sisik bertindih, tidak ada dua yang sama; celahnya memperlihatkan retakan di inti
			at, fat = y0 + step * j, t + loose(-.8, 1.2)
			m.cube(b, (x - fat / 2, at, z - fat / 2 + .4), (fat, step - .9, fat - 1), dice.choice(("slate", "coal", "slate")), (loose(-9, -4), loose(-4, 4), 0))
			for s in (-1, 1):
				lit = dice.random() < .34
				a = 2 if lit else loose(2.4, 3.4)
				m.cube(b, (x + s * (t / 2 - .4) - a / 2, at + loose(0, 1.6), z + loose(-t / 2, t / 6)), (a, 3 if lit else step * .8, 3 if lit else t * .45), "maw" if lit else dice.choice(("slate", "coal")), (0, 0, s * 8))
			tall = (5.5 - .5 * i) * (1.25 if big else 1) # bilah tengkuk
			m.cube(b, (x - 1.5, at + 1, z + t / 2 - 2), (3, step + 1, tall), "crystal" if (3 * i + j) % 4 == 3 else "slate", (-32, 0, 0))
		for j in (0, 1): # leher depan: sisik perut dengan celah menyala
			m.cube(b, (x - t * .3, y0 + seg * .5 * j + .6, z - t / 2 - 1.4), (t * .6, seg * .5 - 2.2, 2.6), "coal", (-10, 0, 0))
			m.cube(b, (x - t * .2 + loose(-1, 1), y0 + seg * .5 * j - 2, z - t / 2 - .9), (t * .5, 4, 2.4), "maw" if (i + j) % 2 else "vein")
	h, k = y + seg * 4, 1.8 if big else 1.24
	m.joint(n + "_head", (x, h, z), n + "_3", "role = head;" if big else "")
	m.joint(n + "_jaw", (x, h - 1, z - 2), n + "_head")
	def put(bone, at, size, material, rotate=None):
		m.cube(f"{n}_{bone}", (x + at[0] * k, h + at[1] * k, z + at[2] * k), [round(v * k, 1) for v in size], material, rotate)
	def pair(bone, at, size, material, rotate=(0, 0, 0)):
		put(bone, at, size, material, rotate if any(rotate) else None)
		put(bone, (-at[0] - size[0], at[1], at[2]), size, material, (rotate[0], -rotate[1], -rotate[2]) if any(rotate) else None)
	put("head", (-5, -1.5, -7), (10, 7.6, 10), "coal")
	put("head", (-3.6, 5.4, -8), (7.2, 2.2, 11), "slate", (8, 0, 0))
	pair("head", (3.8, -2.6, -5.6), (2.8, 6, 7.6), "slate", (0, 12, 0)) # rahang belakang
	put("head", (-3.6, .8, -20), (7.2, 3.6, 14), "coal") # moncong
	put("head", (-2.2, 3.8, -19), (4.4, 2, 12.4), "slate", (7, 0, 0))
	put("head", (-3, 3, -21.4), (6, 2.6, 3.8), "slate")
	put("head", (-1, 5, -20.4), (2, 4, 2.4), "crystal", (-26, 0, 0)) # cula
	pair("head", (2.7, -.8, -20.4), (1.8, 2.8, 6.2), "slate")
	pair("head", (3, -.6, -14), (1.8, 2.8, 7), "coal")
	pair("head", (3.1, 2.1, -10.2), (3.2, 3, 5.4), "maw", (0, 0, 20)) # mata sipit yang miring marah
	pair("head", (1.9, 4.6, -12.6), (4.8, 2.2, 9), "slate", (14, 0, 20)) # alis menukik ke moncong
	pair("head", (4.8, 5.4, -7.6), (1.8, 2, 7.4), "slate", (26, 16, 0))
	put("head", (-2.6, -.2, -18.6), (5.2, 1, 12), "vein") # langit-langit mulut menyala
	put("head", (-2.8, -1.9, -7.8), (5.6, 3, 1.6), "maw") # tenggorokan menyala
	for z0, l, x0 in ((-20.2, 4.4, 2.5), (-17, 2, 2.8), (-14, 3.2, 2.9), (-10.8, 2.2, 3)):
		pair("head", (x0, -.6 - l, z0), (.9, l, 1.1), "tooth")
	pair("head", (2.8, 5.4, -2), (3.2, 8, 3.6), "slate", (-48, 0, -12)) # tanduk tiga ruas, ujungnya berwarna unsurnya
	pair("head", (4.6, 9.9, 4.5), (2.6, 7.6, 2.8), "slate", (-62, 0, -12))
	pair("head", (6.2, 13, 10.4), (1.8, 6, 1.8), tint, (-76, 0, -12))
	pair("head", (5.4, 1.4, 0), (2, 2, 8.4), "slate", (12, 28, 0))
	pair("head", (4.8, -2.4, -1), (1.6, 1.8, 6.4), "crystal", (-10, 32, 0))
	for z0, l in ((-4, 4.6), (.6, 3.8)):
		put("head", (-1, 6.4, z0), (2, l, 2.6), "slate", (-40, 0, 0))
	put("jaw", (-3.3, -4.4, -19), (6.6, 2.4, 13), "coal")
	put("jaw", (-4.2, -5, -7), (8.4, 3.6, 8.6), "slate")
	pair("jaw", (2.4, -3.4, -18.6), (1.5, 1.8, 12), "slate")
	put("jaw", (-2, -2.4, -16.6), (4, 1, 11), "maw") # mulut dan lidah membara
	for z0, l in ((-18.4, 3.6), (-15, 2), (-11.8, 2.8)):
		pair("jaw", (2, -2, z0), (.9, l, 1.1), "tooth")
	put("jaw", (-1.2, -7.6, -18), (2.4, 4, 2.8), "slate", (24, 0, 0))
	pair("jaw", (2, -6.8, -10), (1.6, 3.2, 3), "slate", (28, 0, -10))
	if big: # mahkota
		for a, l in ((-52, 8), (-28, 12), (0, 16), (28, 12), (52, 8)):
			put("head", (-1 + a / 8, 6, -4 + abs(a) / 12), (2, l, 2), "king" if a % 52 == 0 else "slate", (-34, 0, -a * .8))
			put("head", (-.6 + a / 8 + l * a / 105, 6 + l * .84, -2 + abs(a) / 12 + l * .32), (1.4, 3, 1.4), "king", (-34, 0, -a * .8))

def pose(tilt=(-26, -12, 26, 40), net=8, jaw=26, spread=1.0, **own):
	"""Semua leher dalam huruf S menurut condongnya masing-masing. own: {nama leher: (tilt, net, jaw)}"""
	out = {}
	for n, *_, lean, bow in NECKS:
		t, e, j = own.get(n, (tilt, net, jaw))
		lean *= spread
		if n == "c": # raja selalu paling tegak dan paling tinggi
			t = tuple(a * .55 for a in t)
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
def lay(n, b, c, d, low=9):
	"""Ruas pertama direbahkan secukupnya supaya kepalanya tepat menempel di lantai, berapa pun panjang lehernya."""
	y, seg = next(k[2] for k in NECKS if k[0] == n), SEG + 4 * (n == "c")
	high = lambda a: y + seg * sum(math.cos(math.radians(a + t)) for t in (0, b, b + c, b + c + d))
	return next(a for a in range(20, 100) if high(a) <= low)
LOW = {"c": 19, "1": 17, "2": 15, "3": 9} # dada ikut menunduk, jadi kepala depan perlu lebih tinggi
BEND = {"c": (43, 6, -24), "1": (46, 4, -26), "2": (44, 2, -24), "3": (38, 6, -22)}
DOWN = {n: reach(n, y, lay(n, *BEND.get(n, BEND.get(n[-1])), LOW.get(n, LOW.get(n[-1]))), *BEND.get(n, BEND.get(n[-1]))) for n, y in YAW.items()}
REAR = {**BASE, **pose((-34, -20, 14, 22), -4, 6, .8), "chest": (-10, 0, 0)}
ROAR = {**BASE, **pose((-14, -6, 14, 26), -26, 54, 1.25), "chest": (-16, 0, 0), "body.position": (0, 3, 0)}
act(m, "roar", 2, {**BASE, **STILL}, [(.4, "ease_in_out", REAR), (.65, "ease_out", ROAR), (1.1, "linear", {**ROAR, "chest": (-14, 0, 3)}), (1.6, "linear", {**ROAR, "chest": (-14, 0, -3)})])
# Terkaman tiap kepala: kena di 1.7 dan tertancap sampai 3.9
for n in order:
	stance = {**neck(n, BASE), **STILL}
	back = {**neck(n, pose((-46, -26, 24, 44), 0, 40)), "chest": (-6, 0, 0)}
	hit = {**DOWN[n], **DIP}
	act(m, "bite_" + n, 4.8, stance, [(.8, "ease_in_out", back), (1.5, "linear", back), (1.7, "ease_in", hit), (1.9, "linear", {**hit, n + "_3": (DOWN[n][n + "_3"][0] - 6, 6, 0)}), (2.7, "linear", {**hit, n + "_3": (DOWN[n][n + "_3"][0], -6, 0)}), (3.9, "linear", hit)])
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
# Semua kepala menyembur bersama, 1.4 sampai 4.4
BREATH = {**BASE, **pose((-6, 8, 30, 30), 34, 50, .9), "chest": (6, 0, 0)}
act(m, "chorus", 5.2, {**BASE, **STILL}, [(1, "ease_in_out", REAR), (1.4, "ease_out", BREATH), (2.9, "linear", {**BREATH, "chest": (6, 6, 0)}), (4.4, "linear", {**BREATH, "chest": (6, -6, 0)})])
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
# Muncul: kepalanya menembus lantai satu per satu seperti ular: dua yang depan, lalu raja; empat sisanya dan badannya menyusul di 4.6 sampai 5.9, lalu meraung bersama di 7.0
RISE = {"r1": 1.2, "l1": 1.8, "c": 2.8, "r2": 3.9, "l2": 4, "r3": 4.2, "l3": 4.3}
CURL = {**BASE, **pose((95, 45, 20, 10), 20, 4, .6, c=((190, 60, 20, 0), 20, 4))} # merunduk jauh di bawah lantai
HIGH = {**BASE, **pose((-10, -12, 16, 22), 10, 30, .9)}
rise = {"root.position": [(0, (0, -215, 0), "linear"), (.8, (0, -190, 0), "linear"), (1.4, (0, -92, 0), "ease_out"), (4.5, (0, -88, 0), "linear"), (5.7, (0, 5, 0), "ease_in_out"), (5.9, (0, 0, 0), "ease_in"), (9, (0, 0, 0), "linear")],
	"chest": [(0, (0, 0, 0), "linear"), (4.6, (0, 0, 0), "linear"), (5.5, (-16, 0, 0), "ease_in_out"), (5.9, (8, 0, 0), "ease_in"), (6.6, REAR["chest"], "ease_in_out"), (7, ROAR["chest"], "ease_out"), (7.6, (-14, 0, 4), "linear"), (8.3, (-14, 0, -4), "linear"), (9, (0, 0, 0), "ease_in_out")],
	"body.position": [(0, (0, 0, 0), "linear"), (5.7, (0, 0, 0), "linear"), (5.95, (0, -5, 0), "ease_in"), (6.6, (0, 0, 0), "ease_out"), (7, (0, 3, 0), "ease_out"), (8.3, (0, 3, 0), "linear"), (9, (0, 0, 0), "ease_in_out")]}
for n, t in RISE.items():
	for b in (f"{n}_0", f"{n}_1", f"{n}_2", f"{n}_3", n + "_head", n + "_jaw"):
		look = HIGH[b] if b[-1] != "2" else (HIGH[b][0] - 14, 0, HIGH[b][2] + 10) # menggeliat sebentar sesudah menembus
		rise[b] = [(0, CURL[b], "linear"), (t, CURL[b], "linear"), (t + .7, look, "ease_out"), (5.2, HIGH[b], "ease_in_out"), (6.6, REAR[b], "ease_in_out"), (7, ROAR[b], "ease_out"), (8.3, ROAR[b], "linear"), (9, BASE[b], "ease_in_out")]
m.motion("emerge", 9, {**rise, **{b: hold(BASE[b]) for b in BASE if "tail" in b}}, "once")
GONE = {**FLAT, "chest": (10, 0, 0), "body.position": (0, -7, 0), "tail1": (0, 4, 0), "tail2": (0, 8, 0), "tail3": (0, 10, 0), "tail4": (0, 6, 0), "r_fore": (0, 0, -16), "l_fore": (0, 0, 16), "r_hind": (0, 0, -16), "l_hind": (0, 0, 16)}
# Mati selama delapan detik: menggeliat, terhuyung ke dua sisi, menjerit terakhir kali ke langit di 3.4, kakinya menyerah di 4.8, kepalanya menghantam lantai di 5.8
SWAY = lambda s: {**BASE, **pose((-20, -20, 0, 20), -10, 44, 1.2), "chest": (-6, 0, 9 * s), "body.position": (6 * s, -2, 0)}
LAST = {**ROAR, **pose((-6, -4, 4, 8), -52, 60, 1), "chest": (-22, 0, 0)}
KNEEL = {**LAST, **pose((-4, 6, 20, 20), 4, 30, 1), **{b: v for b, v in GONE.items() if "_" not in b or "fore" in b or "hind" in b}}
m.motion("death", 8, frames({**BASE, **STILL}, [(0, "linear", {}), (.5, "ease_out", REEL), (1.4, "ease_in_out", SWAY(1)), (2.3, "ease_in_out", SWAY(-1)), (3.4, "ease_in_out", LAST), (4.8, "ease_in", KNEEL), (5.8, "ease_in", GONE), (8, "linear", GONE)]), "hold_on_last_frame")

if __name__ == "__main__":
	lit = [c for ramp in (*GLOWS.values(), VEIN, CRYSTAL, RIM, MAW, TOOTH) for c in ramp[1:-1].split(", ")]
	# Tepi kristalnya ikut menyala redup, supaya siluetnya tetap terbaca di sarang yang gelap
	m.export(glow=lambda r, g, b: any(math.dist((r, g, b), tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))) < 6 for c in lit))
