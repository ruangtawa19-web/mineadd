"""Rangka manusia bersama untuk para pendamping: sendi, bahan, dan gerakan dasar. Tiap tokoh menambah bentuk dan gayanya sendiri.

Aria (aria.py) dibuat lebih dulu dan memakai susunan sendi yang sama."""
from ashfox import Model
from gerak import frames, hold, sway

GRAIN = "grain = grains.clustered;"
AO = "pattern ao { strength = 0.7; radius = 4u; }"


def cloth(c, hem=None):
	return f"fill = {c}; {GRAIN} " + (f"pattern border {{ paint = {hem}; width = 1px; edges = bottom; }} " if hem else "") + AO


def metal(c):
	return (f"fill = {c}; {GRAIN} pattern border {{ paint = fill.shadow; width = 1px; edges = bottom; }} "
			f"pattern border {{ paint = fill.light; width = 1px; edges = top; }} pattern ao {{ strength = 0.6; radius = 4u; }}")


def strands(c):
	return f"fill = {c}; pattern stripe {{ paint = fill.shadow; axis = x; period = 3px; width = 1px; }} pattern ao {{ strength = 0.25; radius = 3u; }}"


def face(brow, iris, mouth, extra=""):
	"""Wajah 8x4 piksel: alis, putih mata di luar, iris di dalam, mulut."""
	return ("stamp wajah { size = (8px, 4px); "
			f"rect alis {{ at = (1px, 0px); size = (2px, 1px); mirror = x; fill = {brow}; }} "
			"dot putih { at = (1px, 1px); fill = white; } dot putih2 { at = (6px, 1px); fill = white; } "
			f"dot mata {{ at = (2px, 1px); fill = {iris}; }} dot mata2 {{ at = (5px, 1px); fill = {iris}; }} "
			f"rect mulut {{ at = (3px, 3px); size = (2px, 1px); fill = {mouth}; }} {extra} }}")


def human(name, palette, materials, stamps, shoulder=5, hip=2, chest=22.5):
	m = Model(name, {"ink": "(#17141d, #241f2b, #343040)", "white": "#f4efe6", **palette}, materials, stamps)
	m.shoulder, m.hip = shoulder, hip
	m.joint("root", (0, 0, 0))
	m.joint("hips", (0, 12, 0), "root", "role = hips;")
	m.joint("chest", (0, 13, 0), "hips")
	m.joint("head", (0, 24, 0), "chest", "role = head;")
	m.joint("cape", (0, 23, 2.5), "chest")
	m.joint("skirt_front", (0, 12.5, -2), "hips")
	m.joint("skirt_back", (0, 12.5, 2), "hips")
	for s, x in (("r", 1), ("l", -1)):
		m.joint(s + "_skirt", ((hip + 1.5) * x, 12.5, 0), "hips")
		m.joint(s + "_arm", (shoulder * x, chest, 0), "chest")
		m.joint(s + "_elbow", ((shoulder + .5) * x, 17.5, 0), s + "_arm")
		m.joint(s + "_leg", (hip * x, 12, 0), "hips")
		m.joint(s + "_knee", (hip * x, 6, 0), s + "_leg")
	return m


def head(m, chart="face north { stamp wajah { at = (0px, 3px); } }"):
	m.cube("head", (-4, 24, -4), (8, 8, 8), "skin", chart=chart)


def idle(m, stance, extra=None, seconds=4):
	"""Bernapas: dada, kepala, lengan, dan kain bergerak dengan selisih waktu supaya tidak kaku."""
	at = lambda b: stance.get(b, (0, 0, 0))
	m.motion("idle", seconds, {**{b: hold(v) for b, v in stance.items()},
		"chest": sway(seconds, at("chest"), (1.2, 0, 0)), "head": sway(seconds, at("head"), (1.5, 3, 1), .1, 16),
		"r_arm": sway(seconds, at("r_arm"), (1.5, 0, .8), .1), "l_arm": sway(seconds, at("l_arm"), (1.5, 0, -.8), .15),
		"cape": sway(seconds, at("cape"), (2, 0, 0), .3), "skirt_back": sway(seconds, at("skirt_back"), (1.5, 0, 0), .4),
		"skirt_front": sway(seconds, at("skirt_front"), (-1, 0, 0), .3), **(extra or {})})


def walk(m, stance, extra=None, seconds=.8, stride=32, bob=.4, lean=5):
	"""Langkah penuh. Lengan di stance hanya berayun sedikit, karena memegang sesuatu; extra menimpa bagian mana pun."""
	W, at = seconds, lambda b: stance.get(b, (0, 0, 0))
	bounce = sway(W / 2, (0, -.3, 0), (0, bob, 0))
	m.motion("walk", W, {**{b: hold(v) for b, v in stance.items() if not b.endswith(("leg", "knee"))},
		"root.position": bounce[:-1] + [(round(W / 2 + t, 3), v, c) for t, v, c in bounce],
		"hips": sway(W, (0, 0, 0), (0, -4, 1.5)), "chest": sway(W, (lean, at("chest")[1], 0), (0, 5, 0)), "head": sway(W, (-lean + 1, at("head")[1], 0), (0, -4, 0)),
		"r_leg": sway(W, (0, 0, 0), (-stride, 0, 0)), "l_leg": sway(W, (0, 0, 0), (stride, 0, 0)),
		"r_knee": sway(W, (20, 0, 0), (18, 0, 0), .72), "l_knee": sway(W, (20, 0, 0), (18, 0, 0), .22),
		"r_arm": sway(W, at("r_arm"), (6, 0, 0)), "l_arm": sway(W, at("l_arm"), (-6, 0, 0)),
		"skirt_front": sway(W, (-10, 0, 0), (6, 0, 0), .1), "skirt_back": sway(W, (13, 0, 0), (6, 0, 0), .3),
		"r_skirt": sway(W, (0, 0, 4), (10, 0, 2)), "l_skirt": sway(W, (0, 0, -4), (-10, 0, 2)),
		"cape": sway(W, (18, 0, 0), (5, 0, 2), .2), **(extra or {})})


def action(m, name, seconds, stance, poses):
	"""Gerakan sekali jalan: mulai dan berakhir di sikap berdiri."""
	m.motion(name, seconds, frames(stance, [(0, "ease_out", {}), *poses, (seconds, "linear", {})]), "once")
