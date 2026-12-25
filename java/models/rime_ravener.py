"""Pemangsa Beku, penjaga lantai 60: mayat kelaparan yang tidak pernah kenyang. Acuan nyata: tengkorak rusa kutub, serigala yang kurus kering (rusuk dan panggul menonjol), mumi beku, dan lengan siamang yang lebih panjang dari kakinya.

Siluet: bungkuk, lengan menjuntai sampai lantai, tanduk lebar bercabang dengan sisa kulit menggantung, rusuk terbuka berisi jantung biru. Jauh dari Bayangan Tanpa Wajah: pucat, bertulang, dan condong ke depan. Detik kena harus sama dengan tick di com.mineadd.entity.boss.RimeRavener."""
from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, act, bone, flesh, glow

m = Model("rime_ravener", {
	"ink": "(#080b12, #10151f, #1c2433)", "black": "#080b12",
	"hide": "(#1d2430, #3c4858, #67788c)", "fur": "(#3b4554, #7c8b9e, #c3d0dc)", "bone": "(#6d6a62, #b5afa0, #ece6d6)",
	"meat": "(#2a0a12, #5c1a24, #933640)", "ice": "(#5f93b4, #a6d3ea, #eefaff)", "cold": "(#0a78d8, #28c4ff, #b8f6ff)", "horn": "(#1f1a19, #453a34, #7a685a)", "tooth": "(#8b8674, #d8d2be, #fdfaf0)",
}, {
	"hide": flesh("hide", density=.26), "fur": f"fill = fur; grain = grains.cloth; pattern stripe {{ paint = fill.shadow; axis = x; period = 3px; width = 1px; }} pattern border {{ paint = fill.light; width = 1px; edges = bottom; }} {AO}",
	"bone": f"fill = bone; grain = grains.clustered; pattern border {{ paint = fill.shadow; width = 1px; edges = bottom; }} {AO}", "meat": flesh("meat", density=.2),
	"ice": f"fill = ice; grain = grains.clustered; pattern border {{ paint = fill.light; width = 1px; edges = top; }}", "cold": glow("cold"), "horn": bone("horn"), "tooth": bone("tooth"), "void": "fill = ink; grain = grains.clustered;",
})
m.joint("root", (0, 0, 0))
m.joint("hips", (0, 34, 2), "root", "role = hips;")
m.joint("belly", (0, 39, 2), "hips")
m.joint("chest", (0, 49, 2), "belly")
m.joint("neck", (0, 65, 0), "chest")
m.joint("head", (0, 74, -1), "neck", "role = head;")
m.joint("jaw", (0, 74, -5), "head")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (13 * x, 62, 2), "chest")
	m.joint(s + "_elbow", (15 * x, 38, 2), s + "_arm")
	m.joint(s + "_hand", (15 * x, 14, 2), s + "_elbow")
	m.joint(s + "_claw", (15 * x, 6, 0), s + "_hand")
	m.joint(s + "_thigh", (6 * x, 34, 2), "hips")
	m.joint(s + "_shin", (8 * x, 18, 2), s + "_thigh")
	m.joint(s + "_foot", (8 * x, 6, 2), s + "_shin")

# Panggul dan perut yang tinggal tulang punggung
m.cube("hips", (-7, 31, -2), (14, 7, 8), "hide")
m.cube("hips", (4, 33, -4), (5, 8, 6), "bone", (0, 0, -18), mirror=True)
m.cube("hips", (-4, 20, -3), (8, 13, 2), "fur", (6, 0, 0))
m.cube("hips", (2, 22, 5), (6, 12, 2), "fur", (-8, 0, 8), mirror=True)
m.cube("belly", (-3, 38, 0), (6, 12, 5), "meat")
for y in (39, 43, 47):
	m.cube("belly", (-2, y, 4), (4, 3, 4), "bone", (20, 0, 0))
m.cube("belly", (3, 40, -1), (2, 9, 4), "hide", (0, 0, 14), mirror=True)
# Dada: rusuk terbuka, jantung biru
m.cube("chest", (-5, 50, -4), (10, 9, 7), "cold")
m.cube("chest", (-9, 60, -5), (18, 7, 13), "hide")
m.cube("chest", (-7, 49, 5), (14, 13, 3), "hide")
for i, y in enumerate((49, 53, 57)):
	w = 8 + i
	m.cube("chest", (w - 1, y, -6), (2, 2, 13), "bone", (8, 0, 0), mirror=True)
	m.cube("chest", (1.6, y - 1.4, -7), (w - 1, 1, 2), "bone", (0, 0, 14), mirror=True)
m.cube("chest", (-1, 48, -7.6), (2, 14, 2), "bone")
for i, y in enumerate((50, 55, 60, 65)):
	m.cube("chest", (-1.5, y, 7), (3, 3, 6 + i), "bone", (34, 0, 0))
# Surai beku di pundak
for x, y, z, w, h, d, a, r in ((1, 62, 4, 9, 6, 9, -20, -12), (7, 60, 0, 10, 6, 10, -10, -24), (2, 58, 7, 8, 12, 3, 16, -8), (9, 54, 7, 7, 13, 3, 12, -20), (6, 65, -5, 9, 4, 6, 14, -18)):
	m.cube("chest", (x, y, z), (w, h, d), "fur", (a, 0, r), mirror=True)
for x, y, z, h in ((5, 66, 2, 8), (10, 65, 0, 10), (14, 62, 3, 7)):
	m.cube("chest", (x, y, z), (2, h, 2), "ice", (-24, 0, -22), mirror=True)
# Leher
m.cube("neck", (-4, 63, -4), (8, 12, 8), "hide")
m.cube("neck", (-2, 64, -5), (4, 10, 2), "meat")
m.cube("neck", (2, 62, -3), (5, 13, 9), "fur", (0, 0, -10), mirror=True)
m.cube("neck", (-3, 64, 3), (6, 11, 5), "fur", (12, 0, 0))
# Tengkorak rusa bertaring
m.cube("head", (-5.5, 73, -8), (11, 9, 11), "bone")
m.cube("head", (-3.5, 73.6, -17), (7, 6, 10), "bone")
m.cube("head", (-2.5, 73.6, -26), (5, 4, 10), "bone", (6, 0, 0))
m.cube("head", (-1, 78.6, -24), (2, 2, 14), "bone", (-8, 0, 0))
m.cube("head", (.4, 77.6, -25.4), (1, 1, 7), "void", mirror=True)
m.cube("head", (3.2, 74.6, -12), (3, 6, 7), "void", mirror=True)
m.cube("head", (3.9, 77, -12.6), (3, 2, 5), "cold", mirror=True)
m.cube("head", (3, 80, -12), (4, 2, 8), "bone", (10, 0, -14), mirror=True)
m.cube("head", (4, 72, -9), (2, 5, 7), "meat", mirror=True)
m.cube("head", (4, 78, 2), (3, 9, 2), "fur", (30, 0, -50), mirror=True)
m.cube("head", (-4, 74, 1), (8, 8, 4), "fur")
for i, (z, l) in enumerate(((-25, 9), (-21, 5), (-17.6, 8), (-14, 5), (-11, 4))):
	m.cube("head", (1.6 + min(i, 3) * .5, 74 - l, z), (1, l, 2), "tooth", mirror=True)
m.cube("jaw", (-3, 69.6, -22), (6, 3, 18), "bone")
m.cube("jaw", (3, 70, -10), (2, 6, 6), "bone", mirror=True)
m.cube("jaw", (-2, 71.8, -18), (4, 1, 12), "meat")
for z, l in ((-21.6, 7), (-18, 4), (-14.6, 6)):
	m.cube("jaw", (1.6, 72, z), (1, l, 2), "tooth", mirror=True)
for x, z, l in ((-2, -20, 8), (0.6, -15, 11), (-1.4, -10, 7)):
	m.cube("jaw", (x, 70 - l, z), (1, l, 1), "ice")
m.cube("jaw", (1.4, 61, -8), (2, 9, 3), "fur", (-10, 0, 0), mirror=True)
# Tanduk: batang utama ke samping atas, empat cabang, sisa kulit dan es menggantung
m.cube("head", (3, 81, -5), (4, 10, 4), "horn", (0, 0, 42), mirror=True)
m.cube("head", (8, 86, -5), (15, 3, 4), "horn", (0, 12, 22), mirror=True)
m.cube("head", (20, 91, -8), (3, 15, 3), "horn", (10, 0, -8), mirror=True)
m.cube("head", (13, 89, -6), (3, 14, 3), "horn", (-8, 0, 6), mirror=True)
m.cube("head", (7, 86, -7), (2, 11, 2), "horn", (14, 0, 12), mirror=True)
m.cube("head", (20, 90, -16), (2, 2, 11), "horn", (22, -16, 0), mirror=True)
m.cube("head", (12, 87, -15), (2, 2, 11), "horn", (30, -8, 0), mirror=True)
m.cube("head", (23, 97, -8), (9, 2, 2), "horn", (0, 10, 38), mirror=True)
m.cube("head", (14, 78, -4), (3, 11, 1), "meat", (4, 0, 6), mirror=True)
m.cube("head", (19, 82, -5), (2, 9, 1), "fur", (-6, 0, -4), mirror=True)
for x, y, l in ((10, 80, 6), (17, 82, 7), (22, 85, 5)):
	m.cube("head", (x, y, -3), (1, l, 1), "ice", mirror=True)
# Lengan panjang
m.limb("arm", (10, 57, -2), (8, 8, 8), "hide", (0, 0, -10))
m.limb("arm", (13, 38, 0), (4, 21, 4), "hide")
m.limb("arm", (16, 44, 0), (2, 15, 5), "fur", (0, 0, 6))
m.limb("arm", (12.6, 40, 4), (4, 14, 3), "fur", (10, 0, 0))
m.limb("elbow", (12, 34, -1.5), (6, 7, 7), "bone")
m.limb("elbow", (13.5, 15, .5), (3, 20, 3), "bone")
m.limb("elbow", (13.6, 34, 4), (3, 3, 9), "bone", (-40, 0, 0))
for y, l in ((32, 9), (27, 7), (22, 6)):
	m.limb("elbow", (14, y - l, 5), (2, l, 2), "ice", (14, 0, 0))
m.limb("elbow", (13, 17, 2), (4, 13, 3), "meat")
m.limb("hand", (11.6, 6, -2), (7, 9, 7), "hide")
m.limb("hand", (12, 11, -2.6), (6, 3, 2), "bone")
for x, a in ((10.6, 10), (13, 3), (15.4, -3), (17.8, -10)):
	m.limb("claw", (x, 1, -3), (2, 7, 2), "bone", (0, 0, a))
	m.limb("claw", (x + .1 - a * .08, 1.8, -11), (2, 2, 9), "horn", (-12, a, 0), (x + 1, 2, -3))
m.limb("hand", (10, 5, 1), (2, 7, 2), "horn", (20, 0, 34))
# Kaki rusa kurus
m.limb("thigh", (4, 18, -2), (7, 18, 8), "hide")
m.limb("thigh", (9, 22, -1), (3, 13, 7), "fur", (0, 0, 6))
m.limb("shin", (5.6, 7, 0), (5, 13, 5), "hide")
m.limb("shin", (6, 16, -2), (4, 4, 4), "bone")
m.limb("shin", (6.6, 9, 4), (3, 8, 3), "fur", (12, 0, 0))
m.limb("foot", (5.6, 0, -1), (5, 7, 5), "hide")
m.limb("foot", (5, 0, -6), (3, 3, 6), "horn", (0, 6, 0))
m.limb("foot", (8.4, 0, -6), (3, 3, 6), "horn", (0, -6, 0))

# ---- Gerakan ----
def arm(s, x, out=6, twist=0, elbow=-18, hand=10, claw=0):
	k = 1 if s == "r" else -1
	return {s + "_arm": (x, twist * k, -out * k), s + "_elbow": (elbow, 0, 0), s + "_hand": (hand, 0, 0), s + "_claw": (claw, 0, 0)}
def pose(lean=(18, 16, 22), net=8, jaw=24, turn=0, tilt=0, crouch=34, step=0, y=None, z=0, r=None, l=None, **more):
	total = sum(lean)
	out = {"hips": (lean[0], 0, 0), "belly": (lean[1], turn / 2, 0), "chest": (lean[2], turn / 2, 0), "neck": (-total * .45, -turn / 2, 0), "head": (net - total * .55, -turn / 2, tilt), "jaw": (jaw, 0, 0)}
	for s, k in (("r", 1), ("l", -1)):
		out |= {s + "_thigh": (-crouch - lean[0] + step * k, 0, 4 * k), s + "_shin": (crouch * 1.75, 0, 0), s + "_foot": (-crouch * .75 - step * k, 0, 0)}
		a = (r if s == "r" else l) or {}
		out |= arm(s, **{"x": -total + 14, **a})
	return {**out, "root.position": (0, -crouch * .14 if y is None else y, z), **more}
BASE = pose()
still = {b: hold(v) for b, v in BASE.items()}
# Kepala tersentak-sentak, napasnya berat
twitch = [(0, BASE["head"], "linear"), (1.5, BASE["head"], "linear"), (1.58, (BASE["head"][0] + 4, 10, 26), "linear"), (2.1, (BASE["head"][0] + 4, 12, 28), "linear"), (2.16, BASE["head"], "linear"), (3.2, BASE["head"], "linear"), (3.26, (BASE["head"][0] - 6, -14, -14), "linear"), (3.6, (BASE["head"][0] - 6, -14, -16), "linear"), (3.7, BASE["head"], "linear"), (5, BASE["head"], "linear")]
m.motion("idle", 5, {**still, "head": twitch, "chest": sway(5, BASE["chest"], (3, 0, 0)), "jaw": sway(5, BASE["jaw"], (8, 0, 0), .2), **{s + "_arm": sway(5, BASE[s + "_arm"], (4, 0, 2), .3 * (s == "l")) for s in "rl"},
	**{s + "_claw": sway(5, (0, 0, 0), (-16, 0, 0), .4 * (s == "l")) for s in "rl"}})
# Merangkak cepat dengan keempat anggota badan
W = 1
RUN = pose((40, 20, 14), 10, 16, crouch=40, y=-9)
two = lambda b, a: (lambda k: k[:-1] + [(round(W / 2 + t, 3), v, c) for t, v, c in k])(sway(W / 2, b, a))
m.motion("walk", W, {**{b: hold(v) for b, v in RUN.items()}, "root.position": two((0, -9, 0), (0, 2, 0)), "head": two(RUN["head"], (5, 0, 0)), "chest": sway(W, RUN["chest"], (0, 9, 5)), "hips": sway(W, RUN["hips"], (0, -7, 0)),
	**{s + "_arm": sway(W, (-70, 0, -6 * k), (34, 0, 0), .5 * (k < 0)) for s, k in (("r", 1), ("l", -1))}, **{s + "_elbow": sway(W, (-26, 0, 0), (18, 0, 0), .25 + .5 * (k < 0)) for s, k in (("r", 1), ("l", -1))},
	**{s + "_thigh": sway(W, RUN[s + "_thigh"], (30, 0, 0), .5 * (k > 0)) for s, k in (("r", 1), ("l", -1))}, **{s + "_shin": sway(W, RUN[s + "_shin"], (18, 0, 0), .25 + .5 * (k > 0)) for s, k in (("r", 1), ("l", -1))}})

def swipe(s, done, jaw=30):
	"""Ayunan satu cakar: ancang-ancang di atas, lalu menyilang badan."""
	k, o = (1, "l") if s == "r" else (-1, "r")
	a = dict(x=-20, out=-34, twist=30, elbow=-20, hand=14) if done else dict(x=-170, out=50, twist=-20, elbow=-50, hand=-20, claw=-20)
	return pose((30, 16, 24) if done else (4, 6, 6), 10, jaw, turn=(46 if done else -40) * k, crouch=44 if done else 26, z=-8 if done else 0, **{s: a, o: dict(x=-10, out=30)})
# Cakar: kena 0,5 detik (tick 10)
act(m, "attack", 1.1, BASE, [(.34, "ease_out", swipe("r", False)), (.5, "ease_in", swipe("r", True)), (.75, "linear", swipe("r", True))])
BOTH = lambda x, out, e=-30, **k: dict(r=dict(x=x, out=out, elbow=e, **k), l=dict(x=x, out=out, elbow=e, **k))
HIGH = pose((-14, -8, -10), -10, 46, crouch=16, **BOTH(-172, 26, -30, claw=-20))
SMASH = pose((44, 24, 24), 20, 20, crouch=54, z=-10, **BOTH(-100, 8, -6))
# Amukan: kena 0,7 1,2 1,9 detik (tick 14, 24, 38)
act(m, "flurry", 2.8, BASE, [(.45, "ease_out", swipe("l", False)), (.7, "ease_in", swipe("l", True)), (1, "ease_out", swipe("r", False)), (1.2, "ease_in", swipe("r", True)), (1.65, "ease_out", HIGH), (1.9, "ease_in", SMASH), (2.4, "linear", SMASH)])
# Menerkam: lepas 0,9 detik (tick 18), mendarat 1,6 detik (tick 32)
LEAP = pose((50, 10, -10), 0, 60, crouch=-6, y=70, **BOTH(-160, 24, -20, claw=-30))
act(m, "pounce", 3, BASE, [(.7, "ease_out", pose((44, 26, 10), -10, 6, crouch=64, y=-14, **BOTH(-60, 20))), (.88, "linear", pose((46, 26, 10), -14, 8, crouch=66, y=-15, **BOTH(-56, 20))), (1.25, "ease_out", LEAP), (1.6, "ease_in", {**SMASH, "root.position": (0, -12, 0)}), (2.5, "linear", {**SMASH, "root.position": (0, -12, 0), "head": (SMASH["head"][0] - 10, 0, 14)})])
# Jeritan beku: 1,3 sampai 2,2 detik (tick 26 sampai 44)
SCREAM = pose((26, 14, 14), 4, 68, crouch=40, z=-4, **BOTH(10, 40, -30))
act(m, "howl", 2.8, BASE, [(.8, "ease_out", pose((-10, -10, -12), -50, 4, crouch=22, **BOTH(-10, 34, -60))), (1.2, "linear", pose((-14, -12, -14), -56, 8, crouch=20, **BOTH(-6, 38, -64))), (1.3, "ease_in", SCREAM), *[(round(1.3 + .15 * i, 2), "linear", {**SCREAM, "head": (SCREAM["head"][0], 5 * (-1) ** i, 7 * (-1) ** i)}) for i in range(1, 7)], (2.4, "linear", SCREAM)])
# Menancapkan kedua tangan: 1,2 detik (tick 24), tersangkut sampai 2,2 detik
act(m, "impale", 2.8, BASE, [(.75, "ease_out", HIGH), (1.05, "linear", {**HIGH, "jaw": (60, 0, 0)}), (1.2, "ease_in", SMASH), (1.7, "linear", {**SMASH, "chest": (18, 6, 0)}), (2.2, "linear", {**SMASH, "chest": (20, -6, 0)})])
# Lenyap 0,6 detik (tick 12), muncul 1,8 detik di belakang sasaran, mencengkeram 2,3 detik (tick 46)
GONE = pose((60, 30, 20), 30, 0, crouch=70, y=-120)
act(m, "vanish", 3.3, BASE, [(.3, "ease_out", pose((-6, 0, 0), -10, 50, crouch=20)), (.6, "ease_in", GONE), (1.55, "linear", GONE), (1.85, "ease_out", HIGH), (2.15, "linear", {**HIGH, "jaw": (70, 0, 0)}), (2.3, "ease_in", SMASH), (2.8, "linear", SMASH)])
# Kelaparan: menarik dingin ke jantungnya 1,2 sampai 3,5 detik, lepas di tick 70
PULLING = lambda i: pose((10, 6, 4), -20 + 3 * i % 7, 40, crouch=30, tilt=10 * (-1) ** i, r=dict(x=-60, out=70 - 6 * i, elbow=-70, claw=-24), l=dict(x=-60, out=70 - 6 * i, elbow=-70, claw=-24))
act(m, "famine", 4.6, BASE, [(.7, "ease_out", pose((40, 26, 26), 40, 0, crouch=60, y=-12, **BOTH(-60, -10, -90))), *[(round(1.2 + .35 * i, 2), "ease_in_out", PULLING(i)) for i in range(7)], (3.5, "ease_in", pose((-24, -12, -16), -40, 76, crouch=12, **BOTH(-40, 84, -6, claw=-30))), (4.1, "linear", pose((-20, -10, -14), -36, 60, crouch=14, **BOTH(-40, 78, -10)))])
YELL = pose((-16, -10, -10), -34, 72, crouch=18, **BOTH(10, 56, -40, claw=-24))
act(m, "roar", 2, BASE, [(.4, "ease_in", pose((44, 28, 24), 40, 0, crouch=56, y=-10, **BOTH(-50, -14, -80))), (.65, "ease_out", YELL), *[(round(.65 + .15 * i, 2), "linear", {**YELL, "head": (YELL["head"][0], 8 * (-1) ** i, 10 * (-1) ** i)}) for i in range(1, 6)], (1.6, "linear", YELL)])
m.motion("emerge", 3, frames(BASE, [(0, "linear", {**GONE, "root.position": (0, -110, 0)}), (.5, "ease_out", pose((70, 30, 10), 0, 0, crouch=60, y=-60, **BOTH(-160, 14, -30))), (1.1, "linear", pose((66, 30, 10), -10, 20, crouch=60, y=-46, r=dict(x=-150, elbow=-10), l=dict(x=-110, elbow=-60))), (1.7, "ease_out", pose((50, 26, 20), 0, 10, crouch=66, y=-14, **BOTH(-70, 14))), (2.2, "ease_out", YELL), (2.7, "linear", YELL), (3, "ease_in_out", BASE)]), "once")
KNEEL = pose((36, 26, 26), 60, 30, crouch=72, y=-15, r=dict(x=-80, out=10, elbow=-4), l=dict(x=-30, out=-14, elbow=-90))
act(m, "stagger", 3, BASE, [(.25, "ease_out", pose((-24, -12, -10), -40, 50, crouch=14, **BOTH(-20, 60))), (.85, "ease_in", KNEEL), (1.6, "ease_in_out", {**KNEEL, "chest": (32, 0, 0)}), (2.5, "linear", KNEEL)])
DEAD = pose((64, 22, 6), 88, 40, crouch=80, y=-26, z=-10, tilt=24, r=dict(x=-170, out=30, elbow=-10), l=dict(x=-120, out=50, elbow=-20))
m.motion("death", 3, frames(BASE, [(0, "linear", {}), (.4, "ease_out", YELL), (.9, "linear", {**YELL, "jaw": (80, 0, 0)}), (1.4, "ease_in", KNEEL), (1.8, "linear", KNEEL), (2.3, "ease_in", DEAD), (2.4, "ease_out", {**DEAD, "root.position": (0, -24, -10)}), (2.55, "ease_in", DEAD), (3, "linear", DEAD)]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 200 and b - r > 60 and (r < 60 or b - r > 66 and r > 180 or r < 60))
