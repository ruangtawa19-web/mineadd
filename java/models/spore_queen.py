"""Ratu Spora, bos kecil lantai 50 dungeon Hydra. Acuan nyata: Phallus indusiatus, jamur bertudung sarang lebah yang memakai rok jala putih sampai ke tanah, dan Clathrus archeri, jamur berlengan merah melengkung yang merekah dari telur.

Siluet: ratu tinggi bergaun jala tembus pandang di bawah mahkota jamur yang lebar, dengan empat lengan merah melengkung di punggungnya. Detik kena harus sama dengan tick di com.mineadd.entity.boss.SporeQueen."""
import math

from gerak import frames, hold, sway
from monster import act, art, bone, flesh, front, glow, rock, steps
from ashfox import Model

HONEY = [".bb..bb..bb..bb.", "bebbbebbbebbbebb", ".bb..bb..bb..bb.", "b..bb..bb..bb..b"]
m = Model("spore_queen", {
	"ink": "(#1a1a12, #2b2a1c, #40402a)", "black": "#17150f",
	"stem": "(#a89c80, #ddd2b4, #f8f1d8)",
	"lace": "(#b7b68e, #e8e6c4, #fffdec)",
	"cap": "(#34321a, #5c5828, #8c8640)",
	"gill": "(#6f5a44, #a68c68, #d2bb90)",
	"claw": "(#6c1020, #b8203a, #f05060)",
	"sucker": "(#26060f, #3a0a18, #56142a)",
	"egg": "(#8a8468, #c0b894, #e4deC0)".lower(),
	"spore": "(#86c81e, #c8f23c, #f4ffa8)",
	"eye": "#d8ff4a",
}, {
	"stem": flesh("stem", density=.24), "lace": bone("lace"), "cap": rock("cap"), "gill": bone("gill"), "claw": flesh("claw", "sucker", .16), "egg": flesh("egg", density=.18), "spore": glow("spore"), "root": flesh("gill"),
}, [art("wajah", [
	"..bbbbbb..",
	".bbbbbbbb.",
	".bebbbbeb.",
	".beebbeeb.",
	"..bebbeb..",
	"..........",
	"....bb....",
	"...b..b..."], {"b": "black", "e": "eye"}),
	art("sarang", HONEY, {"b": "black", "e": "eye"})])

WAIST, NECK = 44, 58
m.joint("root", (0, 0, 0))
m.joint("hips", (0, 30, 0), "root", "role = hips;")
m.joint("chest", (0, WAIST, 0), "hips")
m.joint("head", (0, NECK, 0), "chest", "role = head;")
m.joint("cap", (0, NECK + 7, 0), "head")
PANELS = 8
turn = lambda i: math.radians(i * 360 / PANELS)
for i in range(PANELS):
	m.joint(f"veil{i}", (-math.sin(turn(i)) * 6, WAIST, -math.cos(turn(i)) * 6), "hips")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (6 * x, 55, 0), "chest")
	m.joint(s + "_elbow", (6.5 * x, 42, 0), s + "_arm")
	m.joint(s + "_hand", (6.5 * x, 28, 0), s + "_elbow")
	for k, (px, py, pz) in enumerate(((3, 54, 5), (4, 48, 6))):
		m.joint(f"{s}_lash{k}", (px * x, py, pz), "chest")
		m.joint(f"{s}_whip{k}", (px * x, py + 20, pz), f"{s}_lash{k}")
		m.joint(f"{s}_tip{k}", (px * x, py + 38, pz), f"{s}_whip{k}")

# Batang di dalam gaun, dengan kantong spora menyala
m.cube("hips", (-4, 4, -4), (8, 28, 8), "stem")
m.cube("hips", (-5, 14, -5), (10, 7, 10), "spore")
m.cube("hips", (-3, 24, -4.6), (6, 5, 9), "spore")
m.cube("hips", (-3.5, 31, -3.5), (7, 14, 7), "stem")
m.cube("hips", (-6, 0, -6), (12, 5, 12), "root")
for i in range(6):
	m.cube("hips", (-1.5, .1 + .1 * i, -16), (3, 2, 11), "root", (0, 60 * i + 30, 0), (0, 1, 0))

# Badan dan kerah: sisa telur yang robek
m.cube("chest", (-5, 43, -3.5), (10, 3, 7), "egg")
m.cube("chest", (-4, 45, -3), (8, 7, 6), "stem")
m.cube("chest", (-6, 51, -4), (12, 6, 8), "stem")
m.cube("chest", (-3, 47, -4.4), (6, 5, 2), "spore")
for i, (h, w) in enumerate(((5, 7), (8, 6), (6, 7), (10, 6), (8, 7), (10, 6), (6, 7), (8, 6))):
	m.cube("chest", (-w / 2, 55, -7.4), (w, h, 1), "egg", (24, 45 * i, 0), (0, 55, 0))

# Kepala tertutup topeng, mahkota sarang lebah
m.cube("head", (-5, 57, -5), (10, 9, 9), "stem", chart=front("wajah", 0, 1))
m.cube("head", (-2, 55, -2), (4, 3, 4), "stem")
m.cube("cap", (-13, 65, -13), (26, 1, 26), "gill")
m.cube("cap", (-16, 66, -16), (32, 2, 32), "cap")
sides = lambda at: " ".join(f"face {f} {{ stamp sarang {{ at = ({at}px, 0px); protect = true; }} }}" for f in ("north", "south", "east", "west"))
for y, w, h in ((68, 30, 4), (72, 27, 4), (76, 22, 4), (80, 16, 3), (83, 10, 2)):
	m.cube("cap", (-w / 2, y, -w / 2), (w, h, w), "cap", **({"chart": sides((w - 16) // 2)} if h == 4 else {}))
m.cube("cap", (-3, 85, -3), (6, 3, 6), "stem")
for x, z, h in ((-14, -15, 5), (-6, -15.4, 3), (4, -15.6, 6), (12, -14, 4), (-15.4, 4, 4), (14.4, -3, 5), (14, 10, 3), (-13, 13, 5), (2, 14.6, 4)):
	m.cube("cap", (x, 66 - h, z), (1, h, 1), "lace")
	m.cube("cap", (x - .5, 64 - h, z - .5), (2, 2, 2), "spore")

# Rok jala berlubang sungguhan. Di pose dasar ia tegak; kemiringannya dari veil() di bawah
for i in range(PANELS):
	# Tinggi tiap panel bergeser sedikit, supaya sudut yang bertemu tidak sebidang
	place = lambda at, size: m.cube(f"veil{i}", (at[0], at[1] + .12 * i, at[2]), size, "lace", (0, 45 * i, 0), (0, WAIST, 0))
	for y, w in ((30, 9), (19, 12), (5, 16)):
		place((-w / 2, y, -7.3), (w, 2, 1))
	for x, y, h in ((-1, 31, 10), (-4, 20, 11), (2.6, 20, 11), (-1, 6, 14), (-6.4, 6, 14), (4.6, 6, 14)):
		place((x, y, -7), (2, h, 1))

# Lengan ramping dengan jari merah
m.limb("arm", (5, 42, -1.5), (3, 14, 3), "stem")
m.limb("arm", (4, 52, -2.5), (5, 5, 5), "egg", (0, 0, 12))
m.limb("elbow", (5, 28, -1.4), (3, 15, 3), "stem")
m.limb("elbow", (4, 30, -2.4), (5, 2, 5), "lace")
m.limb("elbow", (3.4, 27.4, -3), (6, 2, 6), "lace")
for x, z, a, b in ((4.4, -2.6, 12, -12), (6.6, -3, 14, 8), (4.6, .8, -10, -12), (7.4, .6, -8, 14)):
	m.limb("hand", (x, 18, z), (2, 11, 2), "claw", (a, 0, b))
	m.limb("hand", (x + .5, 12, z + .5), (1, 7, 1), "claw", (a, 0, b), (x + 1, 24, z + 1))

# Empat lengan jamur di punggung
for k, (px, py, pz) in enumerate(((3, 54, 5), (4, 48, 6))):
	for part, y, w, h in (("lash", 0, 5, 21), ("whip", 20, 4, 19), ("tip", 38, 3, 12)):
		m.limb(f"{part}{k}", (px - w / 2, py + y - 1, pz - w / 2), (w, h, w), "claw")
		for j in range(2 if part != "tip" else 1):
			m.limb(f"{part}{k}", (px - w / 2 - 1, py + y + 4 + 8 * j, pz - 1), (1, 3, 2), "gill")
	m.limb(f"tip{k}", (px - 1, py + 47, pz - 1), (2, 8, 2), "claw", (0, 0, -6), (px, py + 48, pz))

# ---- Gerakan ----
FLARE = 15


def veil(flare=0, twist=0, wave=0, phase=0.0):
	"""Rok mengembang sebesar flare dari jatuhnya yang biasa; wave membuat tepinya bergelombang."""
	pose = {}
	for i in range(PANELS):
		f = FLARE + flare + wave * math.sin(turn(i) * 2 + phase)
		pose[f"veil{i}"] = (-f * math.cos(turn(i)), twist, f * math.sin(turn(i)))
	return pose


def whips(back=-16, out=38, curl=-18, tip=-34, spread=26, turn=0):
	"""Empat lengan punggung; back = condong ke belakang, out = ke samping, curl dan tip = lengkung balik ke dalam."""
	return {f"{s}_{part}{k}": v for s, d in (("r", 1), ("l", -1)) for k in (0, 1) for part, v in
		(("lash", (back - 8 * k, turn, -(out + spread * k) * d)), ("whip", (curl * .4, 0, -curl * d)), ("tip", (tip * .3, 0, -tip * d)))}


ARMS = lambda arm=(0, 0, -14), elbow=(-30, 0, 10), hand=(-10, 0, 0): {f"{s}_{n}": (v[0], v[1] * d, v[2] * d) for s, d in (("r", 1), ("l", -1)) for n, v in (("arm", arm), ("elbow", elbow), ("hand", hand))}
BASE = {**veil(), **whips(), **ARMS(), "head": (-4, 0, 0)}
P = lambda *parts, **more: {**BASE, **{k: v for part in parts for k, v in part.items()}, **more}
still = {b: hold(v) for b, v in BASE.items()}


def flow(seconds, flare, amp, turns=1):
	"""Rok berombak keliling badannya."""
	n = 8 * turns
	return {b: [(round(seconds * j / n, 3), veil(flare, 0, amp, 2 * math.pi * j / 8)[b], "linear") for j in range(n + 1)] for b in veil()}


def writhe(seconds, pose, amp=5):
	return {b: sway(seconds, v, (amp * .5, 0, amp), (.11 * i) % 1) for i, (b, v) in enumerate(pose.items())}


m.motion("idle", 4, {**still, **flow(4, 0, 2.5), **writhe(4, whips()), "root.position": sway(4, (0, 0, 0), (0, .8, 0)), "chest": sway(4, (0, 0, 0), (1.5, 2, 1.5)), "head": sway(4, BASE["head"], (3, 6, 3), .1, 16), "cap": sway(4, (0, 0, 0), (1.5, 0, 1.5), .3),
	"r_arm": sway(4, BASE["r_arm"], (5, 0, 3)), "l_arm": sway(4, BASE["l_arm"], (5, 0, -3), .4), "r_hand": sway(4, BASE["r_hand"], (10, 0, 0), .2), "l_hand": sway(4, BASE["l_hand"], (10, 0, 0), .6)})
W = 1.6
glide = whips(-30, 30)
m.motion("walk", W, {**still, **flow(W, 5, 5), **writhe(W, glide), "root.position": steps(W, .8), "hips": sway(W, (8, 0, 0), (0, 6, 2)), "chest": sway(W, (-2, 0, 0), (0, -4, 2)), "head": sway(W, (2, 0, 0), (2, -3, 2)),
	"r_arm": sway(W, (14, 0, -20), (8, 0, 3)), "l_arm": sway(W, (14, 0, 20), (8, 0, -3), .5)})

# Cakaran: kena 0,6 detik (tick 12)
act(m, "attack", 1.25, BASE, [
	(.35, "ease_out", P({"r_arm": (-150, 0, -30), "r_elbow": (-20, 0, 0), "r_hand": (-30, 0, 0)}, veil(6), **{"chest": (-8, 22, 0), "hips": (-6, 0, 0)})),
	(.6, "ease_in", P({"r_arm": (-50, -20, 16), "r_elbow": (-10, 0, 0), "r_hand": (20, 0, 0), "l_arm": (30, 0, 20)}, veil(3), **{"chest": (16, -26, 0), "hips": (10, 0, 0), "root.position": (0, 0, -5), "head": (-10, 10, 0)})),
	(.85, "linear", P({"r_arm": (-44, -24, 18), "r_elbow": (-10, 0, 0), "r_hand": (26, 0, 0), "l_arm": (30, 0, 20)}, **{"chest": (16, -28, 0), "hips": (10, 0, 0), "root.position": (0, 0, -5), "head": (-10, 10, 0)}))])

# Cambuk: kiri 0,9 (tick 18), kanan 1,3 (26), keempatnya 1,8 detik (36)
SLAM = lambda *sides: {k: (100, 0, k[0] == "r" and -v[2] * .3 or -v[2] * .3) if "lash" in k else (18, 0, 0) for k, v in whips().items() if k[0] in sides}
LIFT = lambda *sides: {k: (-40, 0, v[2] * .4) if "lash" in k else (-20, 0, v[2] * .4) for k, v in whips().items() if k[0] in sides}
act(m, "lash", 2.6, BASE, [
	(.55, "ease_out", P(LIFT("l"), **{"chest": (-10, -10, 0), "head": (10, 10, 0)})), (.75, "linear", P(LIFT("l"), **{"chest": (-12, -14, 0), "head": (10, 14, 0)})),
	(.9, "ease_in", P(SLAM("l"), LIFT("r"), **{"chest": (14, 14, 0), "head": (-8, -10, 0)})), (1.15, "linear", P(SLAM("l"), LIFT("r"), **{"chest": (4, 14, 0)})),
	(1.3, "ease_in", P(SLAM("r"), **{"chest": (14, -14, 0), "head": (-8, 10, 0)})), (1.6, "ease_out", P(LIFT("r", "l"), veil(8), **{"chest": (-20, 0, 0), "head": (16, 0, 0)})),
	(1.68, "linear", P(LIFT("r", "l"), veil(8), **{"chest": (-22, 0, 0), "head": (16, 0, 0)})), (1.8, "ease_in", P(SLAM("r", "l"), **{"chest": (26, 0, 0), "head": (-16, 0, 0)})), (2.15, "linear", P(SLAM("r", "l"), **{"chest": (24, 0, 0), "head": (-14, 0, 0)}))])

# Mekar: rok berdenyut, tiap denyut satu cincin meletus di 1,1, 1,7, dan 2,3 detik (tick 22, 34, 46)
RAISE = ARMS((-20, 0, -110), (-20, 0, -20), (-20, 0, 0))
LOW = P(veil(-4), ARMS((10, 0, -40), (-60, 0, 0)), **{"hips.position": (0, -4, 0), "head": (24, 0, 0), "chest": (10, 0, 0)})
OPEN = P(veil(22), RAISE, whips(-26, 56, -8, -10), **{"hips.position": (0, 2, 0), "head": (-16, 0, 0), "chest": (-8, 0, 0)})
act(m, "bloom", 3.2, BASE, [(.6, "ease_out", LOW), *[k for i in range(3) for k in ((round(.95 + .6 * i, 2), "ease_in", LOW), (round(1.1 + .6 * i, 2), "ease_out", OPEN), (round(1.3 + .6 * i, 2), "linear", {**OPEN, **veil(18)}))]])

# Dansa: berputar maju dari 0,8 detik (tick 16), berbalik di 1,8 (tick 36), pulang di 2,8 (tick 56). Putarannya juga berbalik, jadi berakhir di sudut semula
SPIN = P(veil(34), ARMS((0, 0, -84), (0, 0, -6), (0, 0, 0)), whips(-10, 78, 4, 10, 16))
act(m, "waltz", 3.4, BASE, [(.5, "ease_out", P(veil(-3), ARMS((-40, 30, 10), (-60, 0, 0)), **{"hips": (0, -40, 0), "hips.position": (0, -3, 0), "head": (14, 0, 0)})),
	*[(round(.8 + .1 * i, 2), "linear", {**SPIN, "hips": (0, 76 * min(i, 20 - i), 0)}) for i in range(21)], (3, "ease_out", P(veil(12)))])

# Akar menusuk dari bawah: kedua tangan ditancapkan, tusukan di 1,2, 1,8, 2,4 detik (tick 24, 36, 48)
KNEEL = P(veil(16), ARMS((-46, 0, -10), (-10, 0, 0), (20, 0, 0)), whips(-34, 24), **{"hips.position": (0, -10, 0), "chest": (40, 0, 0), "head": (-30, 0, 0)})
act(m, "roots", 3.2, BASE, [(.4, "ease_out", P(ARMS((-160, 0, -10), (-20, 0, 0)), veil(6), **{"chest": (-14, 0, 0)})), (.6, "ease_in", KNEEL), *[k for i in range(3) for k in ((round(1 + .6 * i, 2), "ease_in_out", {**KNEEL, "chest": (34, 0, 0)}), (round(1.2 + .6 * i, 2), "ease_in", {**KNEEL, "chest": (46, 0, 4 * (-1) ** i)}))], (2.8, "linear", KNEEL)])

# Taman: menyusu dari jamurnya, dari 1 sampai 9 detik
SIP = P(veil(20), ARMS((-10, 0, -70), (-20, 0, -50), (-30, 0, 0)), whips(-20, 60, -26, -30, 14), **{"hips.position": (0, 5, 0), "head": (-24, 0, 0), "chest": (-6, 0, 0)})
act(m, "garden", 9.6, BASE, [(.6, "ease_in", LOW), (1, "ease_out", SIP), *[(1 + i, "ease_in_out", {**SIP, **veil(20 - 7 * (i % 2)), "hips.position": (0, 5 - 2 * (i % 2), 0), "chest": (-6, 4 * (-1) ** i, 0)}) for i in range(1, 9)]])

# Hujan spora: tudung mengembang dari 0,8 detik, meletus di 4 detik (tick 80)
HUG = P(veil(-5), ARMS((-50, 30, 14), (-80, 0, 0), (-20, 0, 0)), whips(-6, 14, -10, -30, 10), **{"hips.position": (0, -7, 0), "chest": (20, 0, 0), "head": (28, 0, 0)})
act(m, "canopy", 5.4, BASE, [(.7, "ease_out", HUG), *[(round(.9 + .2 * i, 2), "ease_in_out", {**HUG, "chest": (20, 0, (.5 + .25 * i) * (-1) ** i), "cap": (0, 0, (1 + .3 * i) * (-1) ** i), "hips.position": (0, -7 - .2 * i, 0)}) for i in range(15)],
	(4, "ease_in", {**OPEN, "hips.position": (0, 6, 0), "cap": (-20, 0, 0)}), (4.8, "linear", {**OPEN, "hips.position": (0, 4, 0), "cap": (-16, 0, 0)})])

# Kemunculan: merekah dari dalam tanah, tegak di 0,9 detik (tick 18), mekar di 2,2 detik (tick 44)
BUD = P(veil(-8), ARMS((-30, 20, 10), (-100, 0, 0)), whips(-2, 4, 0, 0, 4), **{"chest": (16, 0, 0), "head": (30, 0, 0)})
m.motion("emerge", 3, frames(BASE, [(0, "linear", {**BUD, "root.position": (0, -100, 0)}), (.3, "linear", {**BUD, "root.position": (0, -100, 0)}), (.9, "ease_out", {**BUD, "root.position": (0, 0, 0)}), (1.8, "ease_in_out", {**BUD, "root.position": (0, -2, 0)}),
	(2.2, "ease_out", OPEN), (2.65, "linear", {**OPEN, **veil(16)}), (3, "ease_in_out", BASE)]), "once")
act(m, "roar", 2, BASE, [(.4, "ease_in", LOW), (.65, "ease_out", {**OPEN, **veil(34), "head": (-30, 0, 0)}), (1.5, "linear", {**OPEN, **veil(28), "head": (-32, 8, 0)})])
LIMP = P(veil(24), ARMS((-20, 0, -6), (-10, 0, 0), (0, 0, 0)), whips(50, 30, 30, 20), **{"hips.position": (0, -14, 0), "hips": (6, 0, 0), "chest": (50, 0, 8), "head": (30, 0, 12), "cap": (8, 0, 6)})
act(m, "stagger", 3, BASE, [(.25, "ease_out", P(veil(10), **{"chest": (-26, 0, 12), "head": (-20, 0, 0)})), (.75, "ease_in", LIMP), (1.6, "ease_in_out", {**LIMP, "chest": (54, 0, 4)}), (2.4, "linear", LIMP)])
# Mati: layu, roknya terbuka rata, tudungnya jatuh ke depan
WILT = P(veil(58), ARMS((-60, 0, -30), (0, 0, 0), (0, 0, 0)), whips(78, 60, 20, 10), **{"hips.position": (0, -26, 0), "chest": (84, 0, 10), "head": (30, 0, 10), "cap": (24, 0, 12)})
m.motion("death", 2.4, frames(BASE, [(0, "ease_out", BASE), (.4, "ease_out", {**OPEN, "head": (-36, 0, 0)}), (1, "ease_in_out", LIMP), (1.7, "ease_in", WILT), (2.4, "linear", {**WILT, "hips.position": (0, -28, 0)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 150 and g - b > 70 and g > r)
