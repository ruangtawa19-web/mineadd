"""Mira, pemanah badai: tudung elang berwarna awan mendung, kepang merah, mantel bulu, dan busur raksasa bertali petir."""
import math

from gerak import sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("mira", {
	"skin": "(#b5785a, #dca27c, #f3c8a0)",
	"hair": "(#5e1d1c, #96352a, #c95d3d)",
	"storm": "(#2b3242, #45506a, #6b7a96)",
	"dusk": "(#1d202c, #2f3546, #4b546b)",
	"feather": "(#8d8790, #cfc8c4, #f0ebe0)",
	"quill": "(#3a2c2e, #5f473f, #8c6a55)",
	"leather": "(#3b2620, #6b4531, #9c6b48)",
	"horn": "(#2c2430, #4d3d49, #7c6569)",
	"gold": "(#7f5a22, #bd8c35, #e2bd5c)",
	"olive": "(#4b4a2c, #75713f, #a29c5c)",
	"bolt": "(#ffd21f, #ffee5a, #ffffb8)",
	"iris": "#e0a51c", "lip": "#a8574a", "paint": "#45506a",
}, {
	"skin": "fill = skin;", "hair": strands("hair"), "storm": cloth("storm"), "stormhem": cloth("storm", "feather"), "dusk": cloth("dusk"), "olive": cloth("olive"), "leather": cloth("leather"), "gold": metal("gold"), "horn": metal("horn"),
	"feather": "fill = feather; pattern stripe { paint = quill; axis = y; period = 3px; width = 1px; } pattern ao { strength = 0.4; radius = 3u; }",
	"plume": "fill = feather; pattern border { paint = quill; width = 1px; edges = bottom; } pattern ao { strength = 0.4; radius = 3u; }",
	"bolt": "fill = bolt; grain = grains.clustered;",
}, [face("hair", "iris", "lip", "dot cat { at = (0px, 2px); fill = paint; } dot cat2 { at = (1px, 2px); fill = paint; } dot cat3 { at = (6px, 2px); fill = paint; } dot cat4 { at = (7px, 2px); fill = paint; }")])
m.joint("braid", (3, 24.5, -3), "head")
m.joint("braid_low", (3, 18, -4), "braid")
m.joint("hood", (0, 32, 4), "head")
m.joint("cape_low", (0, 14, 4), "cape")
m.joint("bow", (-5.5, 11.8, 0), "l_elbow")
TIP = 18
m.joint("string_up", (-5.5, 15.8, -TIP), "bow")
m.joint("string_down", (-5.5, 15.8, TIP), "bow")
m.joint("arrow", (-5.5, 15.8, 0), "bow")

# Badan: korset kulit di atas tunik zaitun, tali anak panah menyilang
m.cube("chest", (-3.5, 13, -2), (7, 11, 4), "olive")
m.cube("chest", (-3.8, 13, -2.5), (8, 5, 5), "leather")
m.cube("chest", (-0.5, 13.4, -2.9), (1, 4, 1), "gold")
m.cube("chest", (-0.5, 12.8, -3), (1, 12, 1), "leather", (0, 0, -38), (0, 18.6, -2.8))
m.cube("chest", (-1, 18, -3.5), (2, 2, 1), "gold", (0, 0, -38), (0, 18.8, -2.8))
m.cube("hips", (-4.1, 11.3, -2.6), (8, 2, 5), "leather")
m.cube("hips", (-1, 11.1, -3.1), (2, 2, 1), "gold")
m.cube("hips", (-3.4, 10, -2), (7, 2, 4), "dusk")
m.cube("hips", (-5.2, 8, -1.6), (2, 4, 3), "leather")
m.cube("skirt_front", (0.4, 6, -2.8), (3, 6, 1), "stormhem", (-6, 0, 6), (2, 12.5, -2), mirror=True)
m.cube("skirt_back", (-3.8, 4, 1.8), (8, 9, 1), "stormhem", (9, 0, 0), (0, 12.5, 2))
m.limb("skirt", (3.3, 5, -2.3), (1, 8, 5), "stormhem", (0, 0, 9), (3.5, 12.5, 0))

# Mantel bulu elang: tiga lapis bulu di bahu kiri, sayap pendek di punggung
m.cube("chest", (-5.2, 21.6, -3.4), (10, 3, 7), "storm")
m.cube("chest", (-4, 23.4, -3.8), (8, 2, 2), "dusk")
m.cube("chest", (-1, 22, -4.2), (2, 2, 1), "bolt", (0, 0, 45), (0, 23, -3.8))
for i, (y, w) in enumerate(((21.4, 5), (19.6, 6), (17.6, 5))):
	m.cube("l_arm", (-8 - .5 * i, y - 1, -3 + .3 * i), (w - 1, 3, w), "plume", (0, 0, -12 - 8 * i), (-5, 22, 0))
m.cube("cape", (-4.5, 14, 2.8), (9, 9, 1), "storm", (6, 0, 0), (0, 23, 2.8))
m.cube("cape", (-5, 17, 3.6), (10, 5, 1), "plume", (10, 0, 0), (0, 23, 3))
for i, (x, h) in enumerate(((-5, 7), (-2.6, 9), (0.2, 8), (2.6, 6))):
	m.cube("cape_low", (x, 14.6 - h, 3.9 + .2 * (i % 2)), (3, h, 1), "plume", (8, 0, (i - 1.5) * -4), (x + 1.5, 14.5, 4))

# Tabung anak panah di punggung kanan
m.cube("chest", (1.5, 12, 4.8), (4, 12, 4), "leather", (0, 0, -24), (3, 18, 6))
m.cube("chest", (1.3, 21.6, 4.6), (4, 1, 4), "gold", (0, 0, -24), (3, 18, 6))
m.cube("chest", (1.3, 13, 4.6), (4, 1, 4), "gold", (0, 0, -24), (3, 18, 6))
for x, z, h in ((1.8, 5, 5), (3.8, 5.6, 4), (2.4, 7.2, 6)):
	m.cube("chest", (x, 23.6, z), (1, h, 1), "horn", (0, 0, -24), (3, 18, 6))
	m.cube("chest", (x - .5, 23.4 + h - 2, z), (2, 3, 1), "feather", (0, 0, -24), (3, 18, 6))

# Kepala: tudung berparuh elang dan dua bulu panjang
head(m)
m.cube("head", (-4.3, 29.6, -4.4), (5, 2, 1), "hair", (0, 0, 9), (-4, 31, -4))
m.cube("head", (0.8, 29.2, -4.5), (3, 2, 1), "hair", (0, 0, -14), (4, 31, -4))
m.cube("head", (3.5, 24, -4.3), (1, 6, 2), "hair", mirror=True)
m.cube("head", (-4.8, 31, -4.8), (10, 3, 9), "storm")
m.cube("head", (4, 23.4, -3), (1, 9, 8), "storm", mirror=True)
m.cube("head", (-4.2, 23.4, 3.8), (8, 9, 1), "storm")
m.cube("head", (-1.5, 31.4, -6.4), (3, 2, 2), "storm", (18, 0, 0), (0, 32, -5))
m.cube("head", (-0.5, 30.3, -6.6), (1, 2, 1), "gold", (18, 0, 0), (0, 32, -5))
m.cube("head", (4.6, 30.4, -3.4), (1, 2, 2), "gold", mirror=True)
m.cube("head", (-3.4, 33.6, -3.6), (7, 1, 8), "storm")
m.cube("hood", (-3.4, 29, 4), (7, 4, 3), "storm", (14, 0, 0), (0, 32, 4))
m.cube("hood", (-2, 28, 6.4), (4, 3, 3), "storm", (26, 0, 0), (0, 31, 6))
m.cube("head", (5, 31, -2.6), (1, 3, 9), "feather", (34, 10, 0), (5.4, 31.6, -2.6), mirror=True)
m.cube("head", (5.4, 29.6, -2.4), (1, 2, 7), "feather", (16, 16, 0), (5.4, 31, -2.4), mirror=True)
m.cube("braid", (2, 18, -5), (3, 7, 2), "hair", (4, 0, 0), (3, 24, -4))
m.cube("braid", (1.8, 20.6, -5.3), (3, 1, 3), "gold", (4, 0, 0), (3, 24, -4))
m.cube("braid_low", (2.5, 12.4, -5), (2, 6, 2), "hair")
m.cube("braid_low", (2.3, 13, -5.2), (2, 1, 2), "gold")
m.cube("braid_low", (2.5, 11, -4.8), (1, 2, 1), "hair")

# Lengan: kanan bersarung tangan, kiri berpelindung panjang
m.limb("arm", (3.6, 17, -1.5), (3, 6, 3), "olive")
m.limb("elbow", (4, 11.4, -1), (3, 2, 2), "skin")
m.limb("elbow", (3.7, 13, -1.5), (3, 5, 3), "dusk")
m.cube("l_elbow", (-7.3, 13, -2), (4, 4, 4), "leather")
m.cube("l_elbow", (-7.6, 13.6, -1), (1, 4, 2), "gold")
m.cube("r_elbow", (3.4, 12, -1.8), (4, 3, 4), "leather")

# Kaki: sepatu bot selutut
m.limb("leg", (0.6, 6, -1.4), (3, 6, 3), "dusk")
m.limb("leg", (0.4, 8, -1.7), (4, 1, 4), "leather")
m.limb("knee", (0.5, 1, -1.5), (3, 6, 3), "leather")
m.limb("knee", (0.2, 5.4, -1.9), (4, 2, 4), "plume")
m.limb("knee", (0.4, 0, -3.2), (3, 2, 5), "leather")

# Busur: sumbu panjangnya z, tali di sisi pemanah (+y). Ruas-ruasnya melengkung lalu berbalik di ujung.
X = -5.5
m.cube("bow", (X - 1, 10.8, -2.5), (2, 2, 5), "leather")
m.cube("bow", (X - 1, 10.4, -3.6), (2, 3, 1), "gold")
m.cube("bow", (X - 1, 10.4, 2.6), (2, 3, 1), "gold")
for s in (1, -1):
	def limb(a, b, h, w, mat):
		"""Ruas dari (z, y) a ke b."""
		(z0, y0), (z1, y1) = a, b
		n = math.hypot(z1 - z0, y1 - y0)
		cz, cy = (z0 + z1) / 2 * s, (y0 + y1) / 2
		m.cube("bow", (X - w / 2, cy - h / 2, cz - (n + 1) / 2), (w, h, round(n + 1)), mat, (s * math.degrees(math.atan2(y1 - y0, z1 - z0)), 0, 0), (X, cy, cz))
	limb((3, 11.6), (9, 9.8), 2, 2, "horn")
	limb((9, 9.8), (15, 12.2), 2, 1, "horn")
	limb((15, 12.2), (18, 15.8), 1, 1, "horn")
	limb((18, 15.8), (21, 14.4), 1, 1, "gold")
	limb((4, 10.2), (9, 8.6), 1, 1, "bolt")
	m.cube("bow", (X - 1, 14.8, s * 18 - 1), (2, 2, 2), "gold")
	m.cube("bow", (X - .5, 7, s * 9 - 1.5), (1, 2, 3), "horn", (-s * 30, 0, 0), (X, 9, s * 9))
# Tali petir: tiap belahan sengaja lebih panjang dari separuh busur, jadi tetap bertemu saat ditarik
m.cube("string_up", (X - .5, 15.3, -TIP), (1, 1, 20), "bolt")
m.cube("string_down", (X - .5, 15.3, TIP - 20), (1, 1, 20), "bolt")
m.cube("arrow", (X - .5, 3, -.5), (1, 13, 1), "bolt")
m.cube("arrow", (X - 1, 1, -1), (2, 3, 2), "bolt", (0, 45, 0), (X, 2, 0))
m.cube("arrow", (X - .5, 0, -.5), (1, 2, 1), "bolt")
m.cube("arrow", (X - 1.5, 13, -.5), (3, 2, 1), "feather")


def pull(d, fly=0.0):
	"""Tali ditarik sejauh d piksel; anak panah ikut mundur, atau melesat sejauh fly."""
	a = math.degrees(math.atan2(d, TIP))
	return {"string_up": (a, 0, 0), "string_down": (-a, 0, 0), "arrow.position": (0, d - fly, 0)}


# Ashfox memutar z, lalu y, lalu x (x negatif = ke depan, y negatif = ke kanan, z negatif = lengan kanan menjauh). Pembantu di bawah menghitung sudut itu dari arah lengan yang dimau.
def turn(x=0, y=0, z=0):
	(sa, ca), (sb, cb), (sc, cc) = ((math.sin(a), math.cos(a)) for a in map(math.radians, (-x, y, -z)))
	return ((cb * cc, -cb * sc, sb), (ca * sc + sa * sb * cc, ca * cc - sa * sb * sc, -sa * cb), (sa * sc - ca * sb * cc, sa * cc + ca * sb * sc, ca * cb))


def mul(a, b):
	return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))


def apply(a, v):
	return tuple(sum(a[i][k] * v[k] for k in range(3)) for i in range(3))


def angles(r):
	return tuple(round(math.degrees(a), 2) for a in (math.atan2(r[1][2], r[2][2]), math.asin(max(-1, min(1, r[0][2]))), math.atan2(r[0][1], r[0][0])))


def unit(v):
	n = math.hypot(*v)
	return tuple(x / n for x in v)


def cross(a, b):
	return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def point(yaw, pitch):
	"""Lengan lurus ke arah yaw (positif = kiri) dan pitch (positif = ke atas), busur tetap tegak."""
	return mul(turn(y=yaw), turn(x=-90 - pitch))


def archer(chest=(0, -43, 0), hips=-22, pitch=0, draw=0.0, slip=0.0, fly=0.0, **more):
	"""Busur lurus ke sasaran, tangan kanan tepat di tali (atau sejauh slip di belakangnya sesudah lepas), siku kanan ke belakang."""
	left, right = (-4.5, 22.3, -6), (4.4, 22.5, -1.5)
	body = mul(turn(y=hips), turn(*chest))
	aim = mul(tuple(zip(*body)), point(0, pitch))
	nock = tuple(s + v for s, v in zip(left, apply(aim, (-.5, 15.8 + draw + slip - 22.5, 0))))
	reach = tuple(a - b for a, b in zip(nock, right))
	far = min(9.8, math.hypot(*reach))
	u = unit(reach)
	pole = (.3, .6, .7)  # siku tinggi di belakang bahu
	side = unit(tuple(p - u[i] * sum(a * b for a, b in zip(pole, u)) for i, p in enumerate(pole)))
	lift = math.sqrt(25 - (far / 2) ** 2)
	elbow = tuple(u[i] * far / 2 + side[i] * lift for i in range(3))
	d, fore = unit(elbow), unit(tuple(u[i] * far - elbow[i] for i in range(3)))
	dot = sum(a * b for a, b in zip(d, fore))
	f = unit(tuple(fore[i] - d[i] * dot for i in range(3)))
	n, d0, f0 = cross(d, f), unit((.5, -5, 0)), (0, 0, -1)
	n0 = cross(d0, f0)
	upper = tuple(tuple(d[i] * d0[j] + f[i] * f0[j] + n[i] * n0[j] for j in range(3)) for i in range(3))
	return {"hips": (0, hips, 0), "chest": chest, "head": (-chest[0] - pitch * .5, -hips - chest[1], 0), "bow": (0, 0, 0), "l_elbow": (0, 0, 0),
		"l_arm": angles(aim), "l_arm.position": (.5, -.2, -6), "r_arm": angles(upper), "r_arm.position": (-.6, 0, -1.5), "r_elbow": (-math.degrees(math.acos(max(-1, min(1, dot)))), 0, 0), **pull(draw, fly), **more}


STANCE = {"l_arm": angles(point(38, -72)), "l_elbow": (-26, 0, 0), "bow": (-30, 0, 0), "r_arm": (4, 0, -9), "r_elbow": (-18, 0, 0), "r_leg": (6, -8, 0), "l_leg": (-8, 6, 0), "chest": (0, -6, 0), "head": (0, 6, 0), "cape": (2, 0, 0), "cape_low": (3, 0, 0), **pull(0)}
wind = lambda s, base, k=1: {"cape": sway(s, (base, 0, 0), (3 * k, 0, 1), .2), "cape_low": sway(s, (base, 0, 0), (6 * k, 0, 2), .4), "braid": sway(s, (-base * .4, 0, 0), (2 * k, 0, 2 * k), .2), "braid_low": sway(s, (-base * .3, 0, 0), (4 * k, 0, 3 * k), .4), "hood": sway(s, (base * .3, 0, 0), (2 * k, 0, 0), .3)}
idle(m, STANCE, {**wind(4, 3), "l_elbow": sway(4, (-26, 0, 0), (2, 0, 0), .2)})
walk(m, STANCE, {**wind(.75, 18, 1.2), "r_arm": sway(.75, (4, 0, -10), (34, 0, 0)), "r_elbow": sway(.75, (-36, 0, 0), (12, 0, 0))}, .75, 36, .5, 10)

# Kuda-kuda memanah: bahu kiri ke arah sasaran, siku kanan segaris dengan anak panah
LEGS = {"hips.position": (0, -1, 0), "r_leg": (20, -10, -4), "r_knee": (6, 0, 0), "l_leg": (-24, 14, 4), "l_knee": (16, 0, 0)}
GUST = {"cape": (22, 0, 0), "cape_low": (26, 0, 0), "braid": (-12, 0, 0), "hood": (14, 0, 0)}
CALM = {"cape": (6, 0, 0), "cape_low": (6, 0, 0)}


def shoot(t, aim, draw):
	"""Tahan, lepas, lalu anak panahnya melesat keluar layar dalam 0,1 detik."""
	loose = {**aim, "chest": (aim.get("chest", (0, -43, 0))[0] - 4, -47, 0)}
	return [(t, "linear", archer(draw=draw, **aim)), (round(t + .05, 2), "ease_out", archer(slip=5, fly=90, **{**loose, **GUST})), (round(t + .1, 2), "linear", archer(slip=7, fly=320, **{**loose, **GUST}))]


gone, READY = pull(0, 320), {**LEGS, "pitch": 0}
action(m, "cast", 1.2, STANCE, [(.2, "ease_out", archer(**READY)), (.45, "ease_in_out", archer(draw=9, **READY)), *shoot(.6, READY, 9.5),
	(.9, "ease_in_out", archer(slip=6, fly=320, **{**READY, **CALM})), (1.1, "linear", gone), (1.15, "linear", {})])

# Hujan Panah Badai (MiraStormRain): membidik langit, lepas di 1,8 detik (tick 36), lalu panah penutup di 5,3 detik (tick 106)
SKY = {**LEGS, "hips.position": (0, -2, 0), "l_leg": (-36, 14, 4), "l_knee": (34, 0, 0), "r_leg": (30, -10, -4), "r_knee": (14, 0, 0), "chest": (-14, -43, 0), "pitch": 52, "cape": (16, 0, 0), "cape_low": (10, 0, 0)}
action(m, "ultimate", 6.6, STANCE, [(.35, "ease_out", archer(**READY)), (.9, "ease_in_out", archer(draw=5, **SKY)), (1.3, "ease_in_out", archer(draw=9, **SKY)), *shoot(1.8, SKY, 9.5),
	(2.8, "ease_in_out", archer(slip=6, fly=320, **SKY)), (4, "linear", {**LEGS, **gone}), (4.05, "linear", LEGS),
	(4.4, "ease_out", archer(**READY)), (4.9, "ease_in_out", archer(draw=9, **READY)), *shoot(5.3, READY, 9.5), (6, "linear", archer(slip=6, fly=320, **{**READY, **CALM})), (6.5, "linear", gone), (6.55, "linear", {})])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 245 and g > 195 and b < 200)
