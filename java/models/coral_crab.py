"""Kepiting Karang: mob zona Tide. Capit kirinya jauh lebih besar, untuk meremukkan, seperti ketam kenari; punggungnya ditumbuhi karang menyala."""
from gerak import hold, sway
from monster import act, art, bone, crawler, die, flesh, front, glow, raised, rock, scuttle, spread, steps

SHELL = ("fill = shell; grain = grains.clustered; pattern blotch { paint = fill.light; scale = (2px, 1px, 2px); density = 0.18; phase = 4; } "
	"pattern border { paint = fill.shadow; width = 1px; edges = bottom; } pattern ao { strength = 0.6; radius = 3u; }")
m = crawler("coral_crab", {
	"shell": "(#14384a, #27687c, #5cb0b4)", "pale": "(#8a8f84, #cfd0b8, #f6f2da)", "stone": "(#2c4650, #4e747a, #86aaa6)",
	"coral": "(#b8324e, #ff6a6e, #ffc0a4)", "glow": "(#1fb8d8, #5ff0ff, #d8ffff)", "eye": "#0c1a22",
}, {"shell": SHELL, "pale": flesh("pale", density=.12), "stone": rock("stone", "shell"), "coral": bone("coral"), "glow": glow("glow")},
	[art("mulut", ["..........", "..e.ee.e..", "..e.ee.e.."], {"e": "eye"})],
	height=8, hips=5, pairs=[(-2, 26), (1, 0), (4, -26)], upper=8, lower=9)
del m.joints["tail"]
m.joint("reef", (0, 13, 1), "hips")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_eye", (2 * x, 11, -6), "head")
	m.joint(s + "_arm", (6 * x, 8, -5), "hips")
	m.joint(s + "_hand", (9 * x, 8, -10), s + "_arm")
	m.joint(s + "_pinch", (9 * x, 9, -14), s + "_hand")

# Tempurung lebar dan rendah
m.cube("hips", (-7, 6, -6), (14, 4, 13), "pale")
m.cube("hips", (-9, 8, -7), (18, 5, 14), "shell")
m.cube("hips", (-7, 12, -5), (14, 2, 11), "shell")
m.cube("hips", (8, 9, -5), (2, 3, 8), "stone", (0, 0, 14), mirror=True)
m.cube("hips", (-5, 5, 6), (10, 5, 3), "pale")
m.cube("head", (-5, 7, -8), (10, 4, 3), "pale", chart=front("mulut"))
m.limb("eye", (1.5, 11, -7), (1, 4, 1), "pale")
m.limb("eye", (1, 14, -7.5), (2, 3, 2), "glow")

# Karang di punggung: batu, cabang, dan anemon menyala
m.cube("reef", (-5, 13, -3), (10, 3, 8), "stone", (0, 12, 0))
for x, z, h, rz in ((-4, -1, 8, 16), (-1, 3, 11, 4), (3, 0, 9, -14)):
	m.cube("reef", (x, 15, z), (2, h, 2), "coral", (0, 0, rz), (x + 1, 15, z + 1))
	m.cube("reef", (x + (1.6 if rz < 5 else -3), 15 + h * .55, z), (3, 2, 2), "coral", (0, 0, rz), (x + 1, 15, z + 1))
	m.cube("reef", (x - .5, 15 + h, z - .5), (3, 2, 3), "glow", (0, 0, rz), (x + 1, 15, z + 1))
for x, z in ((4, 4), (-5, 4), (1, -3)):
	m.cube("reef", (x, 15, z), (2, 3, 2), "glow", (0, 20, 0))

# Capit kanan ramping
m.cube("r_arm", (5, 7, -11), (4, 3, 7), "pale", (0, -20, 0), (6, 8, -5))
m.cube("r_hand", (7, 6, -15), (4, 5, 6), "shell")
m.cube("r_hand", (7.5, 6, -19), (3, 2, 5), "pale")
m.cube("r_pinch", (7.5, 9, -19), (3, 2, 6), "shell")
# Capit kiri raksasa
m.cube("l_arm", (-10, 6, -11), (5, 5, 7), "pale", (0, 20, 0), (-6, 8, -5))
m.cube("l_hand", (-15, 4, -18), (10, 10, 9), "shell")
m.cube("l_hand", (-16, 7, -17), (2, 5, 7), "stone")
m.cube("l_hand", (-14, 14, -16), (8, 1, 6), "coral")
m.cube("l_hand", (-14, 4, -26), (8, 4, 9), "shell")
m.cube("l_hand", (-13, 8, -25), (6, 1, 7), "pale")
m.cube("l_pinch", (-13.5, 10, -26), (7, 4, 10), "shell", (-14, 0, 0), (-10, 11, -17))
m.cube("l_pinch", (-12.5, 9, -25), (5, 1, 7), "pale", (-14, 0, 0), (-10, 11, -17))

for i, (z, _) in enumerate(m.pairs):
	m.limb(f"leg{i}", (4, 7, z - 1.5), (9, 3, 3), "shell")
	m.limb(f"shin{i}", (12, 2, z - 1), (2, 7, 2), "pale")
	m.limb(f"shin{i}", (12.5, -2, z - .5), (1, 4, 1), "coral")

BASE = {**spread(m, 22), "r_arm": (0, 14, 0), "l_arm": (0, -10, 0), "r_pinch": (-10, 0, 0), "l_pinch": (0, 0, 0), "r_eye": (0, 0, -8), "l_eye": (0, 0, 8)}
live = lambda s: {"r_eye": sway(s, (0, 0, -8), (10, 0, 8), .1), "l_eye": sway(s, (0, 0, 8), (10, 0, -8), .4), "r_pinch": sway(s / 2 if s > 2 else s, (-14, 0, 0), (12, 0, 0)), "l_pinch": sway(s, (-6, 0, 0), (6, 0, 0), .3)}
m.motion("idle", 4, {**{b: hold(v) for b, v in BASE.items()}, **live(4), "root.position": sway(4, (0, 0, 0), (0, .5, 0)), "r_arm": sway(4, (0, 14, 0), (5, 0, 0), .2), "l_arm": sway(4, (0, -10, 0), (3, 0, 0), .4)})
W = .6
m.motion("walk", W, {**scuttle(m, BASE, W, 20, 16), **live(W), "root.position": steps(W, .6), "hips": sway(W, (0, 0, 0), (0, 6, 3)), "r_arm": sway(W, (-10, 14, 0), (6, 0, 0)), "l_arm": sway(W, (-6, -10, 0), (-4, 0, 0))})
# Jepitan kanan: kena di 0,45 detik (tick 9)
OPEN = {**BASE, "hips.position": (0, 0, 3), "hips": (0, -26, 0), "r_arm": (-10, -20, 0), "r_pinch": (-60, 0, 0)}
SNAP = {**BASE, "hips.position": (0, -1, -5), "hips": (0, 24, 0), "r_arm": (4, 20, 0), "r_hand": (0, 6, 0), "r_pinch": (4, 0, 0)}
act(m, "attack", .9, BASE, [(.3, "ease_in", OPEN), (.45, "ease_out", SNAP), (.6, "ease_in_out", SNAP)])
# Hantaman capit raksasa: kena lantai di 0,9 detik (tick 18), ombaknya merambat ke depan
LIFT = {**BASE, **spread(m, 22, lift={0: -10}), "hips.position": (0, 2, 3), "hips": (-20, 0, 0), "l_arm": (-86, 0, 0), "l_hand": (-20, 0, 0), "l_pinch": (-44, 0, 0), "r_arm": (10, 30, 0)}
SLAM = {**BASE, "hips.position": (0, -2, -4), "hips": (12, 0, 0), "l_arm": (6, 6, 0), "l_hand": (-10, 0, 0), "l_pinch": (0, 0, 0), "r_arm": (-14, 30, 0)}
act(m, "special", 1.8, BASE, [(.45, "ease_in_out", LIFT), (.75, "linear", {**LIFT, "l_arm": (-94, 0, 0), "l_pinch": (-56, 0, 0)}), (.9, "ease_in", SLAM), (1.35, "ease_in_out", SLAM)])
DEAD = {**spread(m, -46, -60), "hips": (0, 0, 176), "hips.position": (0, 8, 0), "r_arm": (-20, 30, 0), "l_arm": (-10, -20, 0), "l_pinch": (-40, 0, 0), "r_pinch": (-40, 0, 0)}
die(m, BASE, [(.35, "ease_in", {**BASE, "hips.position": (0, 9, 0), "hips": (0, 0, 80)}), (.65, "ease_out", DEAD), (1, "linear", DEAD)])

raised(m, 2)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 200 and g > 170 and b - r > 30)
