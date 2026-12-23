"""Nesha, penyihir es: kepingan salju raksasa berputar di punggung, kerah bulu tebal, mahkota kristal, dan sarung tangan es bercakar."""
import math

from gerak import sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("nesha", {
	"skin": "(#c7b3c4, #ead9e0, #faeef0)",
	"hair": "(#141d3d, #233566, #3d5a96)",
	"frosted": "(#5f8fc4, #96c3e6, #cfe8f5)",
	"coat": "(#1c2a52, #2f4680, #4a6bb0)",
	"night": "(#141a33, #222c50, #37477a)",
	"fur": "(#a3adc4, #dbe2ec, #f4f6f8)",
	"silver": "(#5b6680, #98a5bb, #dce4ea)",
	"ice": "(#6fd0ff, #aeeaff, #ecfdff)",
	"deep": "(#2f7fd0, #58aaf0, #9ad6ff)",
	"iris": "#3aa4f0", "lip": "#9a7f9c", "blush": "#d9b4c8",
}, {
	"skin": "fill = skin;", "hair": strands("hair"), "tip": strands("frosted"), "coat": cloth("coat"), "coathem": cloth("coat", "silver"), "night": cloth("night"), "fur": "fill = fur; grain = grains.clustered; pattern ao { strength = 0.4; radius = 3u; }",
	"silver": metal("silver"), "ice": "fill = ice; grain = grains.clustered;", "deep": "fill = deep; grain = grains.clustered;",
}, [face("hair", "iris", "lip", "dot pipi { at = (1px, 2px); fill = blush; } dot pipi2 { at = (6px, 2px); fill = blush; } dot dahi { at = (3px, 0px); fill = iris; } dot dahi2 { at = (4px, 0px); fill = iris; }")], shoulder=4.8, hip=1.8)
m.joint("flake", (0, 23, 6), "chest")
m.joint("shard", (-5.3, 9, 0), "l_elbow")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_tail", (3.4 * x, 25, 3.4), "head")
	m.joint(s + "_tail_low", (4 * x, 17, 4.6), s + "_tail")

# Badan: mantel panjang berkerah bulu
m.cube("chest", (-3.5, 13, -2), (7, 11, 4), "coat")
m.cube("chest", (-1, 13, -2.4), (2, 9, 1), "night")
for y in (14, 17):
	m.cube("chest", (-1.5, y, -2.8), (3, 1, 1), "silver")
m.cube("chest", (-5, 21.4, -3.6), (10, 3, 7), "fur")
m.cube("chest", (-3.6, 24, 1.6), (7, 2, 2), "fur", (-14, 0, 0), (0, 24, 2))
m.cube("chest", (-1, 20.6, -4.2), (2, 3, 1), "ice", (0, 0, 45), (0, 22, -3.8))
m.cube("hips", (-4, 11.4, -2.5), (8, 2, 5), "night")
m.cube("hips", (-1.5, 11, -3), (3, 3, 1), "silver")
m.cube("hips", (-0.5, 12, -3.4), (1, 1, 1), "ice")
m.cube("hips", (-3.4, 9, -2), (7, 3, 4), "night")
m.cube("skirt_front", (0.8, 2.6, -2.9), (4, 10, 1), "coat", (-6, 0, 5), (2, 12.5, -2), mirror=True)
m.cube("skirt_front", (0.6, 1, -3.4), (4, 2, 2), "fur", (-6, 0, 5), (2, 12.5, -2), mirror=True)
m.cube("skirt_back", (-4.4, 2.6, 2), (9, 10, 1), "coat", (12, 0, 0), (0, 12.5, 2))
m.cube("skirt_back", (-4.8, 1, 1.5), (10, 2, 2), "fur", (12, 0, 0), (0, 12.5, 2))
m.limb("skirt", (3.3, 2.6, -3), (1, 10, 6), "coat", (0, 0, 12), (3.5, 12.5, 0))
m.limb("skirt", (2.8, 1, -3.4), (2, 2, 7), "fur", (0, 0, 12), (3.5, 12.5, 0))

# Kepala: poni rata, dua kuncir rendah berujung beku, mahkota kristal
head(m)
m.cube("head", (-4.4, 30, -4.4), (9, 3, 9), "hair")
m.cube("head", (-4.4, 28.6, -4.7), (9, 2, 1), "hair")
m.cube("head", (-4.4, 24, 0.8), (9, 7, 4), "hair")
m.cube("head", (3.6, 23.4, -4.4), (1, 7, 3), "hair", mirror=True)
m.cube("head", (3.6, 22.4, -4.3), (1, 1, 3), "tip", mirror=True)
m.cube("head", (3.7, 26, -1.6), (1, 5, 3), "hair", mirror=True)
m.cube("head", (-4.7, 31.6, -4.8), (9, 1, 9), "silver")
for x, h, r in ((-0.5, 6, 0), (-2.6, 4, 12), (1.6, 4, -12), (-4.6, 3, 24), (3.6, 3, -24)):
	m.cube("head", (x, 32.2, -5), (1, h, 1), "ice", (-8, 0, r), (x + .5, 32, -4.6))
m.cube("head", (-1, 32, -5.4), (2, 3, 2), "deep", (0, 45, 0), (0, 32, -4.4))
m.limb("tail", (2.4, 17, 2.8), (3, 9, 3), "hair")
m.limb("tail", (2.2, 23, 2.6), (3, 1, 3), "silver")
m.limb("tail_low", (2.6, 10, 3.4), (3, 7, 2), "hair")
m.limb("tail_low", (2.6, 6.4, 3.4), (3, 4, 2), "tip")
m.limb("tail_low", (3, 4.6, 3.6), (2, 2, 1), "tip")

# Lengan: kiri lengan baju bulu, kanan dibungkus es
m.limb("arm", (3.4, 17, -1.5), (3, 6, 3), "coat")
m.cube("l_elbow", (-6.9, 11.6, -1), (3, 2, 2), "skin")
m.cube("l_elbow", (-7.4, 14, -1.7), (4, 4, 4), "coat")
m.cube("l_elbow", (-7.8, 12.4, -2.2), (5, 2, 5), "fur")
m.cube("r_elbow", (3.4, 14, -1.8), (4, 4, 4), "deep")
m.cube("r_elbow", (3.1, 11.4, -2.1), (5, 4, 5), "ice")
m.cube("r_elbow", (6.4, 14, -1), (2, 6, 2), "ice", (0, 0, -22), (7, 14, 0))
m.cube("r_elbow", (6.6, 12.6, -2.6), (1, 5, 2), "deep", (14, 0, -34), (7, 13, -1))
m.cube("r_elbow", (6.4, 13, 0.8), (1, 4, 2), "deep", (-18, 0, -28), (7, 13, 1))
for x, z, h in ((3.4, -2.2, 3), (5, -2.4, 4), (6.6, -1.8, 3), (3.2, 1, 2)):
	m.cube("r_elbow", (x, 11.8 - h, z), (1, h, 1), "ice", (10, 0, 0), (x, 12, z))
m.cube("r_arm", (3.8, 19, -2.2), (4, 4, 4), "fur", (0, 0, 10), (5, 22, 0))
m.cube("l_arm", (-7.8, 19, -2.2), (4, 4, 4), "fur", (0, 0, -10), (-5, 22, 0))

# Kaki
m.limb("leg", (0.3, 6, -1.4), (3, 6, 3), "night")
m.limb("knee", (0.3, 1, -1.5), (3, 6, 3), "coat")
m.limb("knee", (0, 5, -1.9), (4, 2, 4), "fur")
m.limb("knee", (0.2, 0, -3.2), (3, 2, 5), "night")
m.limb("knee", (1.2, 1.4, -3.6), (1, 1, 1), "ice")


# Kepingan salju: enam lengan bercabang di bidang xy, berputar pada tengahnya
def bar(angle, near, far, side=0.0, lean=0.0, w=1, mat="ice", depth=0.0):
	"""Balok sepanjang jari-jari ke arah angle; side dan lean untuk cabangnya."""
	a, n = math.radians(angle), far - near
	x0, y0 = -math.sin(a) * near, 23 + math.cos(a) * near
	b = math.radians(angle + lean)
	cx, cy = x0 - math.sin(b) * n / 2, y0 + math.cos(b) * n / 2
	m.cube("flake", (cx - w / 2, cy - n / 2, 5.5 + depth), (w, n, 1), mat, (0, 0, -(angle + lean)), (cx, cy, 6))


for i in range(6):
	bar(60 * i, 2, 17)
	bar(60 * i, 8, 12, lean=48, mat="deep")
	bar(60 * i, 8, 12, lean=-48, mat="deep")
	bar(60 * i, 12.5, 16.5, lean=48)
	bar(60 * i, 12.5, 16.5, lean=-48)
	bar(60 * i + 30, 2, 6, w=2, mat="deep")
m.cube("flake", (-2, 21, 5), (4, 4, 2), "ice", (0, 0, 45), (0, 23, 6))

# Kristal yang melayang di atas telapak kiri: panjangnya searah z supaya tegak saat lengan mendatar
m.cube("shard", (-6.8, 7.5, -7), (3, 3, 5), "ice")
m.cube("shard", (-6.3, 8, -10), (2, 2, 3), "deep")
m.cube("shard", (-6.3, 8, -2), (2, 2, 2), "deep")
for dx, dy, z in ((2.6, 0, -6), (-2.6, 0, -4.6), (0, 2.6, -4), (0, -2.6, -5.4)):
	m.cube("shard", (-5.8 + dx, 8.5 + dy, z), (1, 1, 2), "ice")

STANCE = {"r_arm": (6, 0, -14), "r_elbow": (-26, 0, 0), "l_arm": (-14, 0, 26), "l_elbow": (-64, 0, 0), "head": (2, 0, 0), "r_leg": (2, -4, 0), "l_leg": (-2, 4, 0), "r_tail": (4, 0, -3), "l_tail": (4, 0, 3)}
turn = lambda s, turns, start=0: [(round(s * i / 12, 3), (0, 0, start + 60 * turns * i / 12), "linear") for i in range(13)]
rise = lambda s: {"shard": [(round(s * i / 8, 3), (0, 0, 45 * i), "linear") for i in range(9)], "shard.position": sway(s, (0, 0, 0), (0, 0, .8))}
tails = lambda s, base, k=1: {f"{d}_tail{p}": sway(s, (base, 0, (-3 if d == "r" else 3) if not p else 0), (2 * k if not p else 4 * k, 0, k), .2 if not p else .4) for d in "rl" for p in ("", "_low")}
idle(m, STANCE, {"flake": turn(8, 6), **rise(8), **tails(8, 4), "l_elbow": sway(8, (-64, 0, 0), (3, 0, 0), .3)}, 8)
walk(m, STANCE, {"flake": sway(.9, (0, 0, 0), (4, 0, 14)), **rise(.9), **tails(.9, 16, 1.6), "r_arm": sway(.9, (2, 0, -14), (22, 0, 0))}, .9, 26, .3, 5)

# Pecahan Es: tiga cakaran dingin, mengenai di 0,3, 0,45 dan 0,6 detik (tick 6, 9, 12)
low = {"hips.position": (0, -1, 0), "l_leg": (-26, 4, 0), "l_knee": (24, 0, 0), "r_leg": (22, -8, 0), "r_knee": (10, 0, 0), "skirt_back": (14, 0, 0), "r_tail": (20, 0, -3), "l_tail": (20, 0, 3), "r_tail_low": (14, 0, 0), "l_tail_low": (14, 0, 0)}
action(m, "cast", 1.1, STANCE, [
	(.18, "ease_in", {"chest": (-8, -36, 0), "head": (4, 30, 0), "r_arm": (-120, 0, -40), "r_elbow": (-70, 0, 0), "l_arm": (-60, 0, 0), "l_elbow": (-30, 0, 0), "flake": (0, 0, 60)}),
	(.3, "ease_out", {**low, "chest": (14, 34, 0), "head": (-10, -28, 0), "r_arm": (-84, 0, 20), "r_elbow": (-6, 0, 0), "l_arm": (30, 0, 20), "l_elbow": (-40, 0, 0), "flake": (0, 0, 120)}),
	(.45, "ease_out", {**low, "chest": (12, 14, 0), "head": (-8, -10, 0), "r_arm": (-88, 0, -26), "r_elbow": (-4, 0, 0), "l_arm": (24, 0, 24), "l_elbow": (-40, 0, 0), "flake": (0, 0, 180)}),
	(.6, "ease_out", {**low, "chest": (14, 28, 0), "head": (-10, -22, 0), "r_arm": (-94, 0, -2), "r_elbow": (0, 0, 0), "l_arm": (30, 0, 30), "l_elbow": (-30, 0, 0), "flake": (0, 0, 240)}),
	(.8, "ease_in_out", {**low, "chest": (10, 24, 0), "head": (-8, -18, 0), "r_arm": (-80, 0, -4), "r_elbow": (-10, 0, 0), "l_arm": (14, 0, 20), "l_elbow": (-46, 0, 0), "flake": (0, 0, 270)}),
	(1.05, "linear", {"flake": (0, 0, 300)})])

# Musim Dingin Abadi (NeshaEternalWinter): menarik hawa dingin, membuka tangan di 1,2 detik (tick 24), lalu mengepalkan cakar di 5 detik (tick 100) saat semuanya pecah
GATHER = {"hips.position": (0, -2, 0), "chest": (18, 0, 0), "head": (4, 0, 0), "r_arm": (-50, 34, 0), "r_elbow": (-60, 0, 0), "l_arm": (-50, -34, 0), "l_elbow": (-60, 0, 0), "r_tail": (-8, 0, -3), "l_tail": (-8, 0, 3), "r_leg": (-6, 0, -4), "l_leg": (-6, 0, 4), "r_knee": (16, 0, 0), "l_knee": (16, 0, 0)}
REIGN = {"hips.position": (0, 3, 0), "chest": (-14, 0, 0), "head": (-6, 0, 0), "r_arm": (-70, 0, -74), "r_elbow": (-24, 0, 0), "l_arm": (-70, 0, 74), "l_elbow": (-24, 0, 0), "r_leg": (10, 0, -3), "l_leg": (-12, 0, 3), "l_knee": (24, 0, 0), "r_knee": (14, 0, 0), "skirt_front": (-14, 0, 0), "skirt_back": (20, 0, 0), "r_tail": (26, 0, -16), "l_tail": (26, 0, 16), "r_tail_low": (20, 0, -10), "l_tail_low": (20, 0, 10)}
CLAW = {**REIGN, "chest": (-6, -20, 0), "head": (-4, 18, 0), "r_arm": (-100, 0, -10), "r_elbow": (-20, 0, 0), "l_arm": (10, 0, 30), "l_elbow": (-30, 0, 0)}
CRUSH = {**low, "hips.position": (0, -2, 0), "chest": (22, 20, 0), "head": (-16, -16, 0), "r_arm": (-70, 0, 8), "r_elbow": (-64, 0, 0), "l_arm": (34, 0, 34), "l_elbow": (-30, 0, 0), "skirt_back": (30, 0, 0)}
spin = lambda pose, a: {**pose, "flake": (0, 0, a)}
action(m, "ultimate", 6.6, STANCE, [(.4, "ease_out", spin(GATHER, 60)), (.8, "ease_in", spin({**GATHER, "hips.position": (0, -3, 0)}, 180)), (1.2, "ease_out", spin(REIGN, 360)), (2.1, "ease_in_out", spin({**REIGN, "hips.position": (0, 4, 0)}, 540))]
	+ [(round(2.1 + .55 * i, 2), "ease_in_out", spin({**REIGN, "hips.position": (0, 3 + 1.2 * (i % 2), 0), "r_tail": (26 + 8 * (i % 2), 0, 16), "l_tail": (26 + 8 * (i % 2), 0, -16)}, 540 + 120 * i)) for i in range(1, 5)]
	+ [(4.75, "ease_in", spin(CLAW, 1140)), (5, "ease_out", spin(CRUSH, 1260)), (5.8, "ease_in_out", spin({**CRUSH, "skirt_back": (12, 0, 0)}, 1320)), (6.55, "linear", spin(STANCE, 1380))])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 235 and b - r > 14)
