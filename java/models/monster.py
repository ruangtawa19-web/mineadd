"""Rangka, bahan, dan gerakan bersama untuk mob gua. Tiap mob menambah siluet, warna, dan jurusnya sendiri.

Animasi wajib: idle, walk, attack, special, death. Saat kena (tick) harus sama dengan angka Move di com.mineadd.entity.monster."""
from ashfox import Model
from gerak import frames, hold, sway

INK = {"ink": "(#17141d, #241f2b, #343040)", "black": "#17141d"}
AO = "pattern ao { strength = 0.7; radius = 4u; }"


def art(name, rows, colors):
	"""Gambar piksel untuk ditempel di satu sisi kubus. rows: baris huruf, titik = kosong; colors: {huruf: warna palet}."""
	dots = [f"dot p{x}_{y} {{ at = ({x}px, {y}px); fill = {colors[c]}; }}" for y, row in enumerate(rows) for x, c in enumerate(row) if c != "."]
	return f"stamp {name} {{ size = ({len(rows[0])}px, {len(rows)}px); {' '.join(dots)} }}"


def front(name, x=0, y=0):
	return f"face north {{ stamp {name} {{ at = ({x}px, {y}px); protect = true; }} }}"


def flesh(c, spot="fill.shadow", density=.2, phase=2):
	"""Kulit, lumut, atau bulu: bercak acak dan tepi bawah gelap."""
	return (f"fill = {c}; grain = grains.clustered; pattern blotch {{ paint = {spot}; scale = (2px, 2px, 2px); density = {density}; phase = {phase}; }} "
			f"pattern border {{ paint = fill.shadow; width = 1px; edges = bottom; }} {AO}")


def bone(c):
	"""Tulang tipis: tanpa bercak dan garis tepi, karena di kubus selebar 2 piksel semuanya jadi derau."""
	return f"fill = {c}; grain = grains.clustered; {AO}"


def rock(c, vein=None, density=.16):
	"""Batu bertepi terang; vein: warna retakannya."""
	crack = f"pattern blotch {{ paint = {vein}; scale = (4px, 1px, 4px); density = {density}; phase = 5; }} " if vein else ""
	return (f"fill = {c}; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (3px, 2px, 3px); density = 0.24; phase = 3; }} {crack}"
			f"pattern border {{ paint = fill.light; width = 1px; edges = top; }} {AO}")


def cloth(c, hem=None):
	edge = f"pattern border {{ paint = {hem}; width = 1px; edges = bottom; }} " if hem else ""
	return f"fill = {c}; grain = grains.cloth; pattern stripe {{ paint = fill.shadow; axis = x; period = 4px; width = 1px; }} {edge}{AO}"


def glow(c):
	return f"fill = {c}; grain = grains.clustered;"


def steps(seconds, height, base=0.0):
	"""root.position untuk jalan: dua pantulan tiap putaran."""
	once = sway(seconds / 2, (0, base, 0), (0, height, 0))
	return once[:-1] + [(round(seconds / 2 + t, 3), v, c) for t, v, c in once]


def act(m, name, seconds, stance, poses, loop="once"):
	"""Mulai dan berakhir di sikap berdiri."""
	m.motion(name, seconds, frames(stance, [(0, "ease_out", {}), *poses, (seconds, "linear", {})]), loop)


def die(m, stance, poses):
	"""Animasi mati Minecraft hanya 1 detik, pose terakhirnya ditahan."""
	m.motion("death", 1, frames(stance, [(0, "ease_in", {}), *poses]), "hold_on_last_frame")


# ---- Berdiri dua kaki ----

def biped(name, palette, materials, stamps=(), shoulder=6, hip=2, leg=12, neck=24):
	m = Model(name, {**INK, **palette}, materials, stamps)
	m.joint("root", (0, 0, 0))
	m.joint("hips", (0, leg, 0), "root", "role = hips;")
	m.joint("chest", (0, leg + 2, 0), "hips")
	m.joint("head", (0, neck, 0), "chest", "role = head;")
	m.joint("jaw", (0, neck + 1.5, -1), "head")
	for s, x in (("r", 1), ("l", -1)):
		m.joint(s + "_arm", (shoulder * x, neck - 2, 0), "chest")
		m.joint(s + "_elbow", (shoulder * x, neck - 7, 0), s + "_arm")
		m.joint(s + "_leg", (hip * x, leg, 0), "hips")
		m.joint(s + "_knee", (hip * x, leg / 2, 0), s + "_leg")
	return m


def stand(m, stance, extra=None, seconds=4):
	at = lambda b: stance.get(b, (0, 0, 0))
	m.motion("idle", seconds, {**{b: hold(v) for b, v in stance.items()},
		"chest": sway(seconds, at("chest"), (2, 0, 1)), "head": sway(seconds, at("head"), (2, 5, 2), .12, 16), "jaw": sway(seconds, at("jaw"), (4, 0, 0), .2),
		"r_arm": sway(seconds, at("r_arm"), (3, 0, 1.5), .1), "l_arm": sway(seconds, at("l_arm"), (3, 0, -1.5), .2), **(extra or {})})


def stride(m, stance, extra=None, seconds=1.0, reach=28, bob=.5, lean=6, arms=8):
	W, at = seconds, lambda b: stance.get(b, (0, 0, 0))
	lift = lambda b, v: tuple(p + q for p, q in zip(at(b), v))
	m.motion("walk", W, {**{b: hold(v) for b, v in stance.items() if not b.endswith(("leg", "knee"))},
		"root.position": steps(W, bob, -.3), "hips": sway(W, at("hips"), (0, -5, 3)), "chest": sway(W, lift("chest", (lean, 0, 0)), (0, 7, -2)),
		"head": sway(W, lift("head", (-lean, 0, 0)), (0, -4, 3)), "jaw": sway(W, lift("jaw", (5, 0, 0)), (4, 0, 0)),
		"r_leg": sway(W, at("r_leg"), (-reach, 0, 0)), "l_leg": sway(W, at("l_leg"), (reach, 0, 0)),
		"r_knee": sway(W, lift("r_knee", (reach * .6, 0, 0)), (reach * .6, 0, 0), .72), "l_knee": sway(W, lift("l_knee", (reach * .6, 0, 0)), (reach * .6, 0, 0), .22),
		"r_arm": sway(W, at("r_arm"), (arms, 0, 0)), "l_arm": sway(W, at("l_arm"), (-arms, 0, 0)), **(extra or {})})


def topple(m, stance, drop=10, extra=None):
	"""Berlutut lalu rebah ke depan."""
	die(m, stance, [
		(.4, "ease_in", {**stance, "hips.position": (0, -drop * .5, 0), "chest": (24, 0, 6), "head": (22, 12, 0), "r_leg": (-50, 0, 0), "r_knee": (96, 0, 0), "l_leg": (-36, 0, 0), "l_knee": (88, 0, 0), **(extra or {})}),
		(.85, "ease_out", {**stance, "hips.position": (0, -drop, -4), "hips": (84, 0, 0), "chest": (4, 0, 0), "head": (-14, 40, 0), "r_arm": (-150, 0, -24), "l_arm": (-20, 0, 30), "r_leg": (4, 0, 0), "l_leg": (-6, 0, 0), "r_knee": (10, 0, 0), "l_knee": (18, 0, 0), **(extra or {})}),
		(1, "linear", {**stance, "hips.position": (0, -drop, -4), "hips": (84, 0, 0), "chest": (4, 0, 0), "head": (-14, 40, 0), "r_arm": (-150, 0, -24), "l_arm": (-20, 0, 30), "r_leg": (4, 0, 0), "l_leg": (-6, 0, 0), "r_knee": (10, 0, 0), "l_knee": (18, 0, 0), **(extra or {})})])


# ---- Berkaki banyak ----

def crawler(name, palette, materials, stamps, height, hips, pairs, upper, lower):
	"""Laba-laba dan serangga. pairs: [(z pangkal, sudut kipas)]; upper dan lower: panjang ruas kaki. Ruas atas menjulur ke samping, ruas bawah tegak."""
	m = Model(name, {**INK, **palette}, materials, stamps)
	m.joint("root", (0, 0, 0))
	m.joint("hips", (0, height, 0), "root", "role = hips;")
	m.joint("head", (0, height, -4), "hips", "role = head;")
	m.joint("tail", (0, height, 4), "hips")
	m.pairs = pairs
	for i, (z, _) in enumerate(pairs):
		for s, x in (("r", 1), ("l", -1)):
			m.joint(f"{s}_leg{i}", (hips * x, height, z), "hips")
			m.joint(f"{s}_shin{i}", ((hips + upper) * x, height, z), f"{s}_leg{i}")
	return m


def spread(m, rise=24, fold=0, lift=None):
	"""Sikap kaki: kipas menurut pairs, ruas atas naik setinggi rise (negatif = turun ke arah perut), ruas bawah tegak dan condong ke luar sebesar fold. lift: {nomor kaki: tambahan naik}"""
	pose = {}
	for i, (_, fan) in enumerate(m.pairs):
		up = rise + (lift or {}).get(i, 0)
		for s, k in (("r", 1), ("l", -1)):
			pose[f"{s}_leg{i}"] = (0, fan * k, -up * k)
			pose[f"{s}_shin{i}"] = (0, 0, (up - fold) * k)
	return pose


def scuttle(m, stance, seconds, swing=16, hop=14):
	"""Langkah selang-seling: kaki genap kanan dan ganjil kiri bergerak bersama."""
	tracks = {}
	for i, _ in enumerate(m.pairs):
		for s, k in (("r", 1), ("l", -1)):
			phase = .5 if (i + (s == "l")) % 2 else 0
			leg, shin = stance[f"{s}_leg{i}"], stance[f"{s}_shin{i}"]
			tracks[f"{s}_leg{i}"] = [(round(seconds * j / 8, 3), (0, leg[1] + k * swing * a, leg[2] - k * hop * b), "linear") for j in range(9)
				for a, b in [WALK[(j + int(phase * 8)) % 8]]]
			tracks[f"{s}_shin{i}"] = hold(shin)
	return tracks


def raised(m, by):
	"""Sikap berdiri menekuk kaki, jadi pada pose dasarnya ujung kaki menembus lantai dan Ashfox menolaknya. Naikkan pose dasar, turunkan lagi di tiap animasi."""
	up = lambda v: v and (v[0], v[1] + by, v[2])
	m.joints = {j: (at if j == "root" else up(at), parent, extra) for j, (at, parent, extra) in m.joints.items()}
	m.cubes = [(bone, up(at), size, material, rotate, up(pivot), mirror, more) for bone, at, size, material, rotate, pivot, mirror, more in m.cubes]
	for name, (seconds, tracks, loop) in m.motions.items():
		keys = tracks.get("root.position", [(0, (0, 0, 0), "linear"), (seconds, (0, 0, 0), "linear")])
		m.motions[name] = (seconds, {**tracks, "root.position": [(t, (x, y - by, z), c) for t, (x, y, z), c in keys]}, loop)


# (maju mundur, angkat) untuk delapan bagian satu langkah: setengah menapak, setengah melayang
WALK = [(1, 0), (.5, 0), (0, 0), (-.5, 0), (-1, 0), (-.6, .8), (0, 1), (.6, .8)]


# ---- Berkaki empat ----

def beast(name, palette, materials, stamps, shoulder, rump, fore, hind, neck):
	"""shoulder dan rump: (tinggi, z); fore dan hind: setengah jarak kedua kaki; neck: letak pangkal kepala."""
	m = Model(name, {**INK, **palette}, materials, stamps)
	m.joint("root", (0, 0, 0))
	m.joint("hips", (0, rump[0], rump[1]), "root", "role = hips;")
	m.joint("chest", (0, (shoulder[0] + rump[0]) / 2, (shoulder[1] + rump[1]) / 2), "hips")
	m.joint("head", neck, "chest", "role = head;")
	m.joint("jaw", (neck[0], neck[1] - 1, neck[2] - 2), "head")
	m.joint("tail", (0, rump[0], rump[1] + 3), "hips")
	for s, x in (("r", 1), ("l", -1)):
		m.joint(s + "_fore", (fore * x, shoulder[0], shoulder[1]), "chest")
		m.joint(s + "_wrist", (fore * x, shoulder[0] / 2, shoulder[1]), s + "_fore")
		m.joint(s + "_hind", (hind * x, rump[0], rump[1]), "hips")
		m.joint(s + "_hock", (hind * x, rump[0] / 2, rump[1]), s + "_hind")
	return m
