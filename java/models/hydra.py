"""Hydra, penghuni sarang di lantai 100. Badan buaya raksasa bersirip punggung, ekor bercabang dua seperti di guci Yunani kuno, dan tujuh leher.

Kepala tengah yang bermahkota memimpin; enam lainnya membawa warna dan unsur zona yang sudah dilewati pemain: bara, es, badai, air, racun, dan bayang.
Dibuat kecil lalu dibesarkan Attributes.SCALE. Pertarungannya belum ada."""
import math

from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, act, bone, flesh, glow

GLOWS = {
	"king": "(#a834d8, #dc5aff, #f8c8ff)", "ember": "(#e8581a, #ff9a30, #ffe08a)", "frost": "(#78c8f0, #b4ecff, #f2feff)", "storm": "(#e8b820, #ffee64, #fffcc8)",
	"tide": "(#189cd0, #46dcf4, #c0fcff)", "venom": "(#6cc020, #aaff50, #e8ffb4)", "umbra": "(#1cb0a0, #6ef0dc, #d0fff4)",
}
m = Model("hydra", {
	"ink": "(#0b1512, #17261f, #26392e)", "black": "#0a0d0c",
	"scale": "(#143830, #28604e, #4e9672)", "dark": "(#0e2426, #1a3c3c, #305c5a)", "belly": "(#86744a, #c2ae72, #ecdfaa)",
	"horn": "(#443630, #84705e, #d0bca0)", **GLOWS,
}, {
	"scale": f"fill = scale; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (2px, 3px, 2px); density = .26; phase = 2; }} pattern border {{ paint = fill.light; width = 1px; edges = top; }} {AO}",
	"dark": flesh("dark"), "belly": bone("belly"), "horn": bone("horn"), **{k: glow(k) for k in GLOWS},
})
m.joint("root", (0, 0, 0))
m.joint("body", (0, 22, 8), "root", "role = hips;")
m.joint("chest", (0, 26, -6), "body")
for i in range(4):
	m.joint(f"tail{i + 1}", (0, 18 - 3 * i, 34 + 18 * i), f"tail{i}" if i else "body")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_fork", (3 * x, 8, 104), "tail4")
	for part, z in (("fore", -14), ("hind", 22)):
		m.joint(f"{s}_{part}", (20 * x, 22, z), "chest" if part == "fore" else "body")
		m.joint(f"{s}_{part}_shin", (32 * x, 16, z), f"{s}_{part}")

# Badan: perut rendah dan lebar, punggung berpunuk dengan baris lempeng tulang
m.cube("body", (-21, 8, -6), (42, 26, 40), "scale")
m.cube("body", (-16, 32, -4), (32, 6, 32), "scale")
m.cube("body", (-17, 5, -8), (34, 5, 40), "belly")
m.cube("chest", (-23, 9, -28), (46, 27, 26), "scale")
m.cube("chest", (-17, 34, -24), (34, 7, 24), "scale")
for y, w, z in ((6, 30, -31), (14, 34, -33), (22, 28, -31)):
	m.cube("chest", (-w / 2, y, z), (w, 7, 8), "belly", (-8, 0, 0))
m.cube("chest", (-12, 12, -31.5), (24, 11, 3), "king")
m.cube("chest", (17, 26, -30), (9, 10, 12), "scale", (0, 0, -20), mirror=True)
for z, h in ((-4, 12), (6, 15), (16, 13), (26, 9)):
	m.cube("body", (-2, 34, z), (4, h, 7), "horn", (-26, 0, 0))
	m.cube("body", (10, 34 - h // 5, z + 1), (4, h - 4, 6), "horn", (-24, 0, -18), mirror=True)
	m.cube("body", (-1, 34, z + 5), (2, h - 3, 3), "king", (-26, 0, 0))
for i, (w, h) in enumerate(((30, 20), (23, 16), (16, 12), (11, 9))):
	z, y = 32 + 18 * i, max(1, 6 - 2 * i)
	m.cube(f"tail{i + 1}", (-w / 2, y, z), (w, h, 20), "scale")
	m.cube(f"tail{i + 1}", (-w / 2 + 3, y - 1, z + 1), (w - 6, 3, 18), "belly")
	m.cube(f"tail{i + 1}", (-1.5, y + h - 2, z + 4), (3, 9 - i, 5), "horn", (-34, 0, 0))
	m.cube(f"tail{i + 1}", (-1.5, y + h - 2, z + 13), (3, 8 - i, 5), "horn", (-34, 0, 0))
m.limb("fork", (.4, 2, 102), (5, 5, 20), "scale", (0, 14, 0))
m.limb("fork", (4.6, 2.6, 119), (3, 4, 13), "king", (0, 14, 0))
# Kaki mengangkang seperti buaya
for part, z in (("fore", -14), ("hind", 22)):
	m.limb(part, (17, 14, z - 7), (18, 13, 14), "scale")
	m.limb(part + "_shin", (27, 2, z - 6), (11, 17, 12), "dark")
	m.limb(part + "_shin", (26, 0, z - 14), (13, 5, 20), "scale")
	m.limb(part + "_shin", (27, 0, z - 20), (11, 3, 7), "horn")

# Tujuh leher: (nama, x, y, z, tebal, unsur, condong ke luar, tunduk)
NECKS = [("c", 0, 34, -17, 13, "king", 0, 0), ("r1", 11, 32, -22, 10, "ember", 17, 8), ("l1", -11, 32, -22, 10, "frost", -17, 14), ("r2", 18, 28, -17, 10, "storm", 38, 0),
	("l2", -18, 28, -17, 10, "tide", -38, 6), ("r3", 20, 24, -6, 9, "venom", 60, 6), ("l3", -20, 24, -6, 9, "umbra", -60, -2)]
SEG = 15
for n, x, y, z, w, tint, *_ in NECKS:
	big = n == "c"
	seg = SEG + 3 * big
	for i in range(4):
		m.joint(f"{n}_{i}", (x, y + seg * i, z), f"{n}_{i - 1}" if i else "chest")
		t = w + 3 - 2 * i if i < 2 else w + 1 - i
		m.cube(f"{n}_{i}", (x - t / 2, y + seg * i - 1, z - t / 2), (t, seg + 2, t), "scale")
		m.cube(f"{n}_{i}", (x - t / 2 + 2, y + seg * i, z - t / 2 - 1), (t - 4, seg - 1, 2), "belly")
		if i == 2:
			m.cube(f"{n}_{i}", (x - 1, y + seg * i + 1, z + t / 2 - 1), (2, 12, 5), tint, (-32, 0, 0))
	h, k = y + seg * 4, 1.3 if big else 1
	r = lambda *v: tuple(round(a * k) for a in v)
	m.joint(n + "_head", (x, h, z), n + "_3", "role = head;" if big else "")
	m.joint(n + "_jaw", (x, h - 1, z - 2), n + "_head")
	skull, snout, jaw = r(14, 8, 12), r(9, 5, 11), r(10, 3, 19)
	m.cube(n + "_head", (x - skull[0] / 2, h - 1, z - skull[2] * .66), skull, "scale")
	m.cube(n + "_head", (x - snout[0] / 2, h, z - skull[2] * .66 - snout[2] + 1), snout, "scale")
	m.cube(n + "_head", (x - snout[0] / 2 + .5, h - 3 * k, z - skull[2] * .66 - snout[2] + 1.5), (snout[0] - 1, round(3 * k), 2), "belly")
	m.cube(n + "_jaw", (x - jaw[0] / 2, h - 4 * k, z - skull[2] * .66 - 9 * k), jaw, "belly")
	for s in (1, -1):
		m.cube(n + "_head", (x + s * (skull[0] / 2 - 1.2) - 1.5, h + 3.5 * k, z - skull[2] * .66 - .5), (3, round(2.4 * k), round(5 * k)), tint)
		m.cube(n + "_head", (x + s * skull[0] * .34 - 1.5, h + 6 * k, z + 1), (3, 3, round(13 * k)), tint, (26, 12 * s, 0))
	if big: # mahkota
		for a, l in ((-28, 11), (0, 15), (28, 11)):
			m.cube(n + "_head", (x - 1.5 + a / 6, h + 9, z - 4), (3, l, 3), "king", (-14, 0, -a))

def pose(tilt=(-26, -12, 26, 40), net=8, jaw=10, spread=1.0, **own):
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
BASE = {**pose(), "tail1": (0, 8, 0), "tail2": (0, 14, 0), "tail3": (0, 16, 0), "tail4": (0, 12, 0)}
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
REAR = {**BASE, **pose((-34, -20, 14, 22), -4, 6, .8), "chest": (-10, 0, 0)}
ROAR = {**BASE, **pose((-14, -6, 14, 26), -26, 54, 1.25), "chest": (-16, 0, 0), "body.position": (0, 3, 0)}
act(m, "roar", 3, BASE, [(.7, "ease_in_out", REAR), (1, "ease_out", ROAR), (1.6, "linear", {**ROAR, "chest": (-14, 0, 3)}), (2.2, "linear", {**ROAR, "chest": (-14, 0, -3)})])
# Ketujuh kepala menyembur bersama ke arah depan
BREATH = {**BASE, **pose((-6, 8, 30, 30), 34, 50, .9), "chest": (6, 0, 0)}
act(m, "breath", 4, BASE, [(1, "ease_in_out", REAR), (1.4, "ease_out", BREATH), (3.2, "linear", {**BREATH, "chest": (6, 6, 0)})])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: any(math.dist((r, g, b), tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))) < 6 for ramp in GLOWS.values() for c in ramp[1:-1].split(", ")))
