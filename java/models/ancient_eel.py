"""Belut Purba, bos kecil lantai 40 dungeon Hydra. Acuan nyata: hiu berjumbai (badan ular cokelat, enam pasang insang berjumbai merah, gigi bercabang tiga, sirip jauh di belakang) dan Dunkleosteus (pelat tulang di kepala dan tengkuk, bilah rahang sebagai pengganti gigi depan).

Siluet: leher tegak seperti kobra dengan kerah insang, rahang panjang yang membuka lebar, badan panjang melingkar di lantai dengan garis titik cahaya. Detik kena harus sama dengan tick di com.mineadd.entity.boss.AncientEel."""
from gerak import frames, hold, sway
from monster import act, bone, flesh, glow, raised, rock
from ashfox import Model

m = Model("ancient_eel", {
	"ink": "(#17141d, #241f2b, #343040)",
	"hide": "(#1d1722, #41303d, #6d5058)",
	"belly": "(#6a4f52, #a5837a, #d9bda5)",
	"plate": "(#4c5560, #8b98a0, #c9d3d2)",
	"frill": "(#6e1424, #c43444, #ff8a7a)",
	"throat": "(#2c0812, #5a1020, #8a2434)",
	"tooth": "(#a9a695, #e6e2cd, #ffffff)",
	"light": "(#1fa3c4, #52e4ef, #dcffff)",
	"fin": "(#2a1a2c, #5b3148, #9c5564)",
}, {
	"hide": flesh("hide", density=.26), "belly": flesh("belly", density=.12), "plate": rock("plate"), "frill": flesh("frill"), "tooth": bone("tooth"), "light": glow("light"),
	"fin": "fill = fin; grain = grains.clustered; pattern stripe { paint = fill.shadow; axis = z; period = 3px; width = 1px; }",
	"maw": flesh("throat"), "socket": "fill = ink;",
})

N_TAIL, SEG = 7, 15
m.joint("root", (0, 0, 0))
m.joint("hips", (0, 9, 0), "root", "role = hips;")
m.joint("neck0", (0, 9, -7), "hips")
m.joint("neck1", (0, 9, -21), "neck0")
m.joint("neck2", (0, 9, -35), "neck1")
m.joint("head", (0, 9, -48), "neck2", "role = head;")
m.joint("jaw", (0, 7, -53), "head")
m.joint("tail0", (0, 9, 8), "hips")
for i in range(1, N_TAIL):
	m.joint(f"tail{i}", (0, 9, 8 + SEG * i), f"tail{i - 1}")


def body(put_bone, z, depth, w, h, fin=0, lights=2):
	"""Satu ruas: punggung gelap, perut pucat, sirip punggung, dan titik cahaya di garis samping. z = ujung depan."""
	m.cube(put_bone, (-w / 2, 9 - h / 2 + 2, z), (w, h - 3, depth), "hide")
	m.cube(put_bone, (-w / 2 + 1, 9 - h / 2, z + .4), (w - 2, 3, depth), "belly")
	m.cube(put_bone, (-w / 2 + 2, 9 + h / 2 - 1, z + .6), (w - 4, 2, depth - 1), "hide")
	if fin:
		m.cube(put_bone, (-.5, 9 + h / 2 + 1, z + 1), (1, fin, depth - 2), "fin", (0, 0, 0))
	for k in range(lights):
		m.cube(put_bone, (w / 2 - .4, 9 + 1, z + 2 + k * depth / 2), (1, 2, 3), "light", mirror=True)


body("hips", -8, 17, 18, 17, 3)
body("neck0", -22, 16, 17, 17, 0)
body("neck1", -36, 16, 16, 15, 0)
body("neck2", -49, 15, 14, 13, 0, 1)
for i, (w, h, fin) in enumerate(((17, 16, 4), (16, 15, 6), (14, 14, 8), (12, 12, 10), (10, 10, 11), (8, 8, 10), (6, 6, 8))):
	body(f"tail{i}", 7 + SEG * i, SEG + 2, w, h, fin, 2 if i < 5 else 1)
last = f"tail{N_TAIL - 1}"
m.cube(last, (-.5, 5, 104), (1, 15, 16), "fin", (-12, 0, 0))
m.cube(last, (-.5, 0, 102), (1, 9, 16), "fin", (14, 0, 0))
m.cube(last, (-1, 8, 112), (2, 2, 9), "light")
# Sirip dada kecil dan sirip perut di belakang, seperti hiu berjumbai
m.cube("neck0", (8, 4, -18), (11, 1, 8), "fin", (0, 18, -24), mirror=True)
m.cube("tail3", (5, 4, 54), (9, 1, 9), "fin", (0, 14, -30), mirror=True)

# Pelat tengkuk
for bone_name, z, w, d in (("neck2", -47, 14, 9), ("neck1", -34, 16, 9), ("neck0", -20, 16, 8)):
	m.cube(bone_name, (-w / 2, 15, z), (w, 4, d), "plate", (10, 0, 0))
	m.cube(bone_name, (-1.5, 18, z + 2), (3, 6, 5), "plate", (34, 0, 0))
	m.cube(bone_name, (w / 2 - 1, 9, z + 1), (3, 8, d - 1), "plate", (0, 0, -8), mirror=True)

# Kerah insang: enam lembar berjumbai tiap sisi
for i in range(6):
	z, h = -47 + i * 2.2, 15 - i
	m.cube("neck2", (6.2 + i * .3, 9 - h / 2 - .5, z), (6, h, 1), "frill", (0, -34 - i * 5, 0), (7, 9, z), mirror=True)
for i in range(3):
	m.cube("neck2", (-6 + i * .5, 0, -46 + i * 3), (12 - i, 4, 1), "frill", (-28, 0, 0))

# Kepala: pelat tulang, moncong panjang, bilah rahang
m.cube("head", (-8, 8, -60), (16, 9, 14), "hide")
m.cube("head", (-9, 14, -62), (18, 4, 15), "plate")
m.cube("head", (-6, 16.6, -58), (12, 3, 11), "plate")
m.cube("head", (-1.5, 18, -57), (3, 6, 9), "plate", (16, 0, 0))
m.cube("head", (-7, 9, -76), (14, 6, 17), "hide")
m.cube("head", (-6, 14, -75), (12, 3, 15), "plate", (4, 0, 0))
m.cube("head", (-5, 8.4, -78), (10, 6, 3), "plate")
m.cube("head", (-6, 8, -75), (12, 1, 22), "maw")
m.cube("head", (6.4, 10.6, -66), (2, 4, 5), "socket", mirror=True)
m.cube("head", (7.4, 11.6, -65), (2, 2, 3), "light", mirror=True)
m.cube("head", (7.6, 9, -60), (3, 8, 10), "plate", (0, 8, 0), mirror=True)
m.cube("jaw", (-7, 3, -74), (14, 4, 23), "hide")
m.cube("jaw", (-6, 1.6, -72), (12, 2, 20), "belly")
m.cube("jaw", (-6, 6.6, -73), (12, 1, 20), "maw")
m.cube("jaw", (-6, 2.4, -77), (12, 5, 4), "plate")
m.cube("jaw", (-2, 7, -66), (4, 1, 13), "frill", (-6, 0, 0))
m.cube("jaw", (6, 3, -60), (3, 7, 7), "plate", mirror=True)
# Bilah depan ala Dunkleosteus dan deretan gigi bercabang
m.cube("head", (2, 3, -78), (3, 7, 3), "tooth", (0, 0, 6), mirror=True)
m.cube("jaw", (-1.5, 6, -77.4), (3, 7, 2), "tooth")
for i in range(5):
	m.cube("head", (5.6, 5 + i * .4, -74 + i * 3.6), (1, 4, 2), "tooth", (0, 0, 10), mirror=True)
	m.cube("jaw", (5.4, 6, -72 + i * 3.6), (1, 4, 2), "tooth", (0, 0, -10), mirror=True)
	m.cube("head", (3, 6, -72 + i * 3.6), (1, 3, 1), "tooth", mirror=True)

# ---- Gerakan ----
NECK = ("neck0", "neck1", "neck2", "head")


def pose(neck=(-34, -42, 16, 48), turn=(0, 0, 0, 0), tail=(26, 34, 14, -30, -46, -40, -20), lift=(0,) * N_TAIL, jaw=6, **more):
	out = {b: (x, y, 0) for b, x, y in zip(NECK, neck, turn)}
	out |= {f"tail{i}": (lift[i], tail[i], 0) for i in range(N_TAIL)}
	return {**out, "jaw": (jaw, 0, 0), **more}


BASE = pose()
still = {b: hold(v) for b, v in BASE.items()}
wave = lambda s, amp, phase=0., lag=.12: {f"tail{i}": sway(s, BASE[f"tail{i}"], (0, amp * (.5 + i * .16), 0), phase - lag * i) for i in range(N_TAIL)}
m.motion("idle", 4, {**still, **wave(4, 7), "neck0": sway(4, BASE["neck0"], (3, 3, 0)), "neck1": sway(4, BASE["neck1"], (3, 4, 0), -.12), "neck2": sway(4, BASE["neck2"], (4, 5, 0), -.24), "head": sway(4, BASE["head"], (4, 6, 3), -.36), "jaw": sway(4, (8, 0, 0), (6, 0, 0), .1)})
W = 1.4
m.motion("walk", W, {**{f"tail{i}": sway(W, (0, 0, 0), (0, 26, 0), .3 - .16 * i) for i in range(N_TAIL)}, "hips": sway(W, (0, 0, 0), (0, 14, 0), .46), "neck0": sway(W, (-26, 0, 0), (0, -18, 0), .4), "neck1": sway(W, (-30, 0, 0), (0, -12, 0), .3),
	"neck2": sway(W, (20, 0, 0), (0, 10, 0), .2), "head": sway(W, (34, 0, 0), (0, 10, 4), .1), "jaw": sway(W, (10, 0, 0), (6, 0, 0))})

COIL = pose((-58, -50, 40, 66), jaw=10, **{"hips.position": (0, 0, 10)})
STRIKE = pose((-8, 4, 4, 2), jaw=8, **{"hips.position": (0, 1, -14)})
# Patukan: kena 0,6 detik (tick 12)
act(m, "attack", 1.3, BASE, [(.4, "ease_out", {**COIL, "jaw": (46, 0, 0)}), (.52, "ease_in", {**STRIKE, "jaw": (56, 0, 0)}), (.6, "ease_out", STRIKE), (.8, "linear", STRIKE)])

# Terjang: badan lurus melesat dari 1 sampai 1,4 detik (tick 20 sampai 28)
SPEAR = pose((-2, 2, 0, 0), tail=(0,) * N_TAIL, jaw=60, **{"hips.position": (0, 2, -6)})
act(m, "lunge", 2.4, BASE, [(.6, "ease_out", {**COIL, "jaw": (20, 0, 0)}), (.95, "linear", {**COIL, "neck0": (-64, 0, 0), "jaw": (50, 0, 0), "hips.position": (0, 0, 16)}), (1.05, "ease_in", SPEAR), (1.4, "linear", {**SPEAR, "jaw": (4, 0, 0)}), (1.8, "ease_out", pose((-10, -10, 10, 8), tail=(10, 20, 10, -14, -20, -20, -10)))])

# Sapuan ekor: berputar penuh, kena 1,1 detik (tick 22)
around = lambda a, jaw=10: pose((-50, -40, 30, 58), tail=(10, 12, 12, 12, 12, 12, 12), jaw=jaw, hips=(0, a, 0))
act(m, "sweep", 2.1, {**BASE, "hips": (0, 0, 0)}, [(.55, "ease_out", around(-50)), (.8, "linear", around(-64, 24)), (1.1, "linear", around(120, 30)), (1.35, "linear", around(296, 30)), (1.5, "ease_out", {**around(360), "hips": (0, 360, 0)}), (1.51, "linear", around(0))])

# Semburan air: leher menyapu dari kanan ke kiri, menyembur dari 1,2 sampai 2,7 detik (tick 24 sampai 54)
spew = lambda a, jaw=50: pose((-34, -20, 26, 34), turn=(a * .35, a * .3, a * .2, a * .15), jaw=jaw)
act(m, "jet", 3.3, BASE, [(.5, "ease_out", {**COIL, "jaw": (4, 0, 0)}), (1.05, "ease_in_out", {**spew(-55, 14), "neck0": (-54, -20, 0)}), (1.2, "ease_in", spew(-55)), (2.7, "linear", spew(55)), (2.9, "ease_out", spew(50, 8))])

# Menyelam: kepala menukik 0,7 detik (tick 14), menyembul lagi 2,9 detik (tick 58)
DIVE = pose((30, 40, 24, 10), tail=(-6, 8, -8, 8, -8, 8, 0), jaw=0)
RISE = pose((-6, -4, -4, -4), tail=(4, -6, 6, -6, 6, -6, 4), jaw=60, hips=(-84, 0, 0))
act(m, "dive", 4.2, {**BASE, "hips": (0, 0, 0)}, [(.3, "ease_out", COIL), (.5, "ease_in", {**DIVE, "root.position": (0, 6, 0)}), (.8, "ease_in", {**DIVE, "hips": (70, 0, 0), "root.position": (0, -130, 0)}), (2.7, "linear", {**RISE, "root.position": (0, -130, 0)}),
	(2.95, "ease_out", {**RISE, "root.position": (0, 24, 0)}), (3.2, "ease_out", {**RISE, "jaw": (6, 0, 0), "root.position": (0, 34, 0)}), (3.6, "ease_in", {**STRIKE, "hips": (0, 0, 0), "root.position": (0, 0, 0)})])

# Gelombang: ekor diangkat dan menghantam di 1, 1,6, dan 2,2 detik (tick 20, 32, 44)
UPTAIL = pose((-20, -26, 20, 40), tail=(0,) * N_TAIL, lift=(20, 22, 22, 16, 10, 6, 0), jaw=16)
FLAT = pose((-34, -40, 20, 50), tail=(0,) * N_TAIL, jaw=30)
act(m, "wave", 3, BASE, [(.6, "ease_out", UPTAIL), *[k for i in range(3) for k in ((round(.85 + .6 * i, 2), "ease_out", UPTAIL), (round(1 + .6 * i, 2), "ease_in", FLAT))], (2.5, "linear", FLAT)])

# Sengatan: melingkar dan mengisi daya, meledak 2,3 detik (tick 46), lalu lemas sampai 5,2 detik
RING = pose((-66, -36, 34, 62), tail=(48, 50, 50, 50, 50, 46, 40), jaw=8)
LIMP = pose((6, 4, 2, 0), turn=(14, 16, 12, 8), tail=(20, 30, 20, 10, -10, -20, -10), jaw=22)
act(m, "shock", 5.6, BASE, [(.6, "ease_out", RING), *[(round(.6 + .1 * i, 2), "linear", {**RING, "neck1": (-36, 3 * (-1) ** i, 0), "head": (62, 5 * (-1) ** i, 0)}) for i in range(1, 16)], (2.3, "ease_in", pose((-54, -30, -10, 20), tail=(48, 50, 50, 50, 50, 46, 40), jaw=62)), (2.6, "linear", pose((-50, -28, -8, 20), tail=(48, 50, 50, 50, 50, 46, 40), jaw=56)),
	(3, "ease_in", LIMP), (4, "ease_in_out", {**LIMP, "head": (4, 12, 0), "jaw": (12, 0, 0)}), (5.2, "ease_in_out", LIMP)])

# Terhuyung, raungan (terbuka 0,65 detik), kemunculan, dan mati
act(m, "stagger", 3, BASE, [(.25, "ease_out", pose((-60, -30, -20, -20), turn=(20, 10, 10, 0), jaw=50)), (.8, "ease_in", LIMP), (1.6, "ease_in_out", {**LIMP, "head": (4, 14, 10)}), (2.4, "linear", LIMP)])
SCREAM = pose((-40, -44, -6, 26), jaw=70)
act(m, "roar", 2, BASE, [(.4, "ease_in", COIL), (.65, "ease_out", SCREAM), *[(round(.65 + .15 * i, 2), "linear", {**SCREAM, "head": (26, 8 * (-1) ** i, 0)}) for i in range(1, 6)], (1.55, "linear", SCREAM)])
m.motion("emerge", 3, frames({**BASE, "hips": (0, 0, 0)}, [(0, "linear", {**RISE, "root.position": (0, -130, 0)}), (.8, "ease_in", {**RISE, "root.position": (0, -130, 0)}), (1.15, "ease_out", {**RISE, "root.position": (0, 20, 0)}), (1.35, "linear", {**RISE, "root.position": (0, 26, 0)}), (1.8, "ease_in", {**STRIKE, "hips": (0, 0, 0)}),
	(2.2, "ease_out", SCREAM), (2.65, "linear", SCREAM), (3, "ease_in_out", BASE)]), "once")
BELLY = pose((4, 4, 4, 6), turn=(-10, -16, -10, 0), tail=(-14, -24, -20, 10, 24, 20, 10), jaw=34, hips=(0, 0, 150))
m.motion("death", 2.4, frames({**BASE, "hips": (0, 0, 0)}, [(0, "ease_out", BASE), (.4, "ease_out", {**SCREAM, "neck0": (-60, 14, 0)}), (.7, "linear", {**SCREAM, "neck0": (-60, -18, 0)}), (1, "linear", {**SCREAM, "neck0": (-56, 16, 0)}), (1.5, "ease_in", pose((4, 4, 2, 0), jaw=20, hips=(0, 0, 20))), (2, "ease_in_out", BELLY), (2.4, "linear", BELLY)]), "hold_on_last_frame")

raised(m, 2)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 185 and g > 150 and b - r > 45)
