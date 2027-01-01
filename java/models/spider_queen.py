"""Ratu Laba-laba, bos kecil lantai 20 dungeon Hydra. Acuan nyata: Macracantha arcuata, laba-laba betina bertempurung keras dengan bintik hitam dan sepasang duri melengkung yang jauh lebih panjang dari badannya.

Siluet: tanduk perut melengkung seperti mahkota, dua sabit di depan, delapan kaki yang lututnya lebih tinggi dari badan. Telur menyala terlihat di sela tempurungnya. Detik kena harus sama dengan tick di com.mineadd.entity.boss.SpiderQueen."""
import math

from gerak import frames, hold, sway
from monster import act, art, bone, crawler, flesh, front, glow, raised, rock, scuttle, spread, steps

m = crawler("spider_queen", {
	"chitin": "(#17131c, #33283a, #5c4a5e)",
	"joint": "(#2a1520, #57263a, #8f4356)",
	"shell": "(#6d6650, #b3a98a, #ece4c6)",
	"horn": "(#2d1d2b, #6a3a4e, #b8707a)",
	"pit": "#241a26",
	"egg": "(#4f9a1e, #9be83c, #eaffb0)",
	"silk": "(#a9ada2, #d9dccf, #ffffff)",
	"blade": "(#8b8a7c, #cfcdb8, #fffbe6)",
	"eye": "#c4ff5a",
}, {
	"chitin": flesh("chitin", density=.22), "joint": flesh("joint"), "shell": rock("shell"), "horn": bone("horn"), "egg": glow("egg"), "silk": bone("silk"), "blade": bone("blade"),
}, [art("wajah", [
	"..............",
	".ee........ee.",
	".ee.e....e.ee.",
	"....e.ee.e....",
	"..b..eeee..b..",
	"..bb.eeee.bb..",
	"...b..ee..b...",
	".............."], {"e": "eye", "b": "black"}),
	art("bintik", [
	"..........................",
	"....bb..............bb....",
	"....bb....bb..bb....bb....",
	"..........bb..bb..........",
	"..........................",
	"..bb..................bb..",
	"..bb....bb......bb....bb..",
	"........bb......bb........",
	"..........................",
	"............bb............",
	"....bb......bb......bb....",
	"....bb..............bb....",
	"..........bb..bb..........",
	"..........bb..bb.........."], {"b": "pit"})],
	height=24, hips=8, pairs=[(-9, 46), (-3.5, 17), (2, -14), (7, -42)], upper=21, lower=36)

m.joint("head", (0, 27, -12), "hips", "role = head;")
m.joint("tail", (0, 27, 9), "hips")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_fang", (3 * x, 23, -22), "head")
	m.joint(s + "_arm", (7 * x, 25, -16), "hips")
	m.joint(s + "_blade", (13 * x, 33, -25), s + "_arm")
	m.joint(s + "_horn", (12 * x, 44, 24), "tail")

# Dada: perisai tulang di atas badan gelap
m.cube("hips", (-9, 20, -12), (18, 9, 22), "chitin")
m.cube("hips", (-8, 28.4, -11), (16, 3, 18), "shell")
m.cube("hips", (-5, 31, -8), (10, 2, 12), "shell")
m.cube("hips", (-1, 32, -10), (2, 4, 13), "horn", (-8, 0, 0))
m.cube("hips", (-6, 18, -10), (12, 3, 18), "joint")
m.cube("hips", (-4, 23, 8), (8, 7, 5), "joint")
for i, (z, _) in enumerate(m.pairs):
	m.cube("hips", (6, 21, z - 2.5), (5, 6, 5), "joint", mirror=True)

# Kepala: delapan mata, rahang tebal, dan mahkota duri
m.cube("head", (-7, 22, -23), (14, 10, 12), "chitin", chart=front("wajah", 0, 1))
m.cube("head", (-8, 31, -22), (16, 2, 11), "shell")
m.cube("head", (-1.5, 32, -20), (3, 10, 2), "blade", (-14, 0, 0))
for x, h, lean in ((2.6, 8, 16), (5.8, 6, 34)):
	m.cube("head", (x, 32, -20), (2, h, 2), "blade", (-14, 0, lean), (x + 1, 32, -19), mirror=True)
for s, k in (("r", 1), ("l", -1)):
	m.cube(s + "_fang", (.4 if k == 1 else -5.4, 17, -26), (5, 8, 6), "joint")
	m.cube(s + "_fang", (1.6 if k == 1 else -3.6, 10, -25.4), (2, 8, 3), "blade", (10, 0, 0))

# Sabit depan: ruas pendek naik, lalu bilah melengkung ke bawah
m.limb("arm", (6, 23, -20), (6, 7, 7), "joint")
m.limb("arm", (9, 25, -26), (5, 11, 5), "chitin", (28, 0, 14))
m.limb("blade", (10.4, 31, -30), (5, 5, 8), "joint")
m.limb("blade", (11, 20, -34), (4, 14, 5), "chitin", (-12, 0, 0))
m.limb("blade", (12, 8, -37), (2, 14, 5), "blade", (4, 0, 0))
m.limb("blade", (12, -2, -35), (2, 12, 3), "blade", (20, 0, 0))
m.limb("blade", (12, 24, -36), (2, 7, 3), "horn", (-34, 0, 0))

# Perut: tempurung keras berbintik, telur menyala di sela sisi dan belakangnya
m.cube("tail", (-13, 24, 12), (26, 15, 26), "chitin")
m.cube("tail", (-15, 37, 11), (30, 6, 28), "shell")
m.cube("tail", (-13, 42.4, 14), (26, 3, 22), "shell", chart="face up { stamp bintik { at = (0px, 4px); protect = true; } }")
m.cube("tail", (-9, 45, 17), (18, 1, 14), "shell")
m.cube("tail", (-10, 20, 14), (20, 5, 20), "joint")
for y, z, w in ((26, 15, 7), (28, 23, 8), (25, 31, 6)):
	m.cube("tail", (12, y, z), (3, 8, w), "egg", mirror=True)
for z in (13, 22, 30.6):
	m.cube("tail", (12.6, 23, z), (3, 15, 2), "horn", (0, 0, -6), mirror=True)
for x, y, w in ((-9, 28, 7), (-1, 25, 6), (4, 30, 6)):
	m.cube("tail", (x, y, 36.4), (w, 7, 3), "egg")
m.cube("tail", (-12, 35, 36), (24, 4, 4), "shell")
m.cube("tail", (-3, 19, 34), (6, 5, 7), "joint", (-24, 0, 0))
for x in (-3, 1):
	m.cube("tail", (x, 16, 39), (2, 5, 3), "silk", (-30, 0, 0))
# Duri pendek depan dan belakang
m.cube("tail", (12, 40, 9), (3, 9, 3), "horn", (24, 0, 30), mirror=True)
m.cube("tail", (11, 40, 36), (3, 10, 3), "horn", (-36, 0, 28), mirror=True)

# Tanduk utama: naik keluar lalu melengkung ke dalam
points = [(12, 40), (21, 51), (27, 63), (27, 76), (22, 87), (14, 94)]
for (ax, ay), (bx, by), w in zip(points, points[1:], (7, 6, 5, 4, 2)):
	length = math.ceil(math.hypot(bx - ax, by - ay)) + 2
	m.limb("horn", ((ax + bx - w) / 2, (ay + by - length) / 2, 24 - w / 2), (w, length, w), "horn" if w > 2 else "blade", (0, 0, math.degrees(math.atan2(bx - ax, by - ay))))
	if w > 4:
		m.limb("horn", (bx - w / 2 - 1, by - 1.5, 23 - w / 2), (w + 2, 2, w + 2), "shell", (0, 0, math.degrees(math.atan2(bx - ax, by - ay))))

# Kaki: paha tebal, gelang tempurung di lutut, tulang kering meruncing
for i, (z, _) in enumerate(m.pairs):
	m.limb(f"leg{i}", (9, 21, z - 2.5), (12, 6, 5), "chitin")
	m.limb(f"leg{i}", (20, 22, z - 2), (10, 5, 4), "chitin")
	m.limb(f"leg{i}", (12, 26.6, z - 1.5), (13, 1, 3), "shell")
	m.limb(f"shin{i}", (26, 19, z - 3), (6, 9, 6), "shell")
	m.limb(f"shin{i}", (27, 27, z - 1), (3, 5, 2), "horn", (0, 0, 20))
	m.limb(f"shin{i}", (27, 4, z - 2), (4, 16, 4), "chitin")
	m.limb(f"shin{i}", (26.6, 8, z - 2.4), (5, 2, 5), "joint")
	m.limb(f"shin{i}", (27.6, -7, z - 1.5), (3, 12, 3), "horn")
	m.limb(f"shin{i}", (28, -12, z - 1), (2, 6, 2), "blade")

# ---- Gerakan ----
RISE, LEAN = 34, 10
legs = lambda rise=RISE, fold=LEAN, **lift: spread(m, rise, fold, {int(k[1:]): v for k, v in lift.items()})
ARMS = lambda arm, blade, out=0, turn=0: {"r_arm": (arm, -turn, out), "l_arm": (arm, turn, -out), "r_blade": (blade, 0, 0), "l_blade": (blade, 0, 0)}
FANG = lambda a: {"r_fang": (-a, 0, a * .6), "l_fang": (-a, 0, -a * .6)}
HORN = lambda back=-14, out=0: {"r_horn": (back, 0, -out), "l_horn": (back, 0, out)}
BASE = {**legs(), **ARMS(-6, 10), **FANG(0), **HORN(), "hips": (-6, 0, 0), "head": (8, 0, 0), "tail": (12, 0, 0)}
S = lambda **more: {**BASE, **more}
P = lambda *parts, **more: {**BASE, **{k: v for part in parts for k, v in part.items()}, **more}
still = {b: hold(v) for b, v in BASE.items()}

m.motion("idle", 4, {**still, "root.position": sway(4, (0, 0, 0), (0, 1, 0)), "tail": sway(4, BASE["tail"], (4, 0, 1), .15), "head": sway(4, BASE["head"], (3, 7, 2), .1, 16),
	"r_arm": sway(4, BASE["r_arm"], (6, 0, 2)), "l_arm": sway(4, BASE["l_arm"], (6, 0, -2), .3), "r_blade": sway(4, BASE["r_blade"], (8, 0, 0), .2), "l_blade": sway(4, BASE["l_blade"], (8, 0, 0), .5),
	"r_fang": sway(2, (0, 0, 0), (6, 0, 4))+[(4, (0, 0, 0), "linear")], "l_fang": sway(2, (0, 0, 0), (6, 0, -4), .5)+[(4, (0, 0, 0), "linear")]})
W = 1.1
m.motion("walk", W, {**still, **scuttle(m, BASE, W, 15, 14), "root.position": steps(W, .9), "hips": sway(W, BASE["hips"], (1, 3, 2)), "tail": sway(W, BASE["tail"], (3, 4, 3), .2), "head": sway(W, BASE["head"], (2, -4, 0)),
	"r_arm": sway(W, BASE["r_arm"], (8, 0, 0)), "l_arm": sway(W, BASE["l_arm"], (-8, 0, 0))})

REAR = P(legs(26, 4, _0=40, _1=16), ARMS(-70, -30, 20), FANG(26), **{"hips.position": (0, 5, 8), "hips": (-34, 0, 0), "head": (14, 0, 0), "tail": (40, 0, 0)})
CROUCH = P(legs(50, 34), ARMS(-20, 40), **{"hips.position": (0, -9, 3), "hips": (4, 0, 0), "head": (-6, 0, 0), "tail": (2, 0, 0)})

# Tusukan satu sabit: kena 0,6 detik (tick 12)
act(m, "attack", 1.2, BASE, [
	(.35, "ease_out", P({"r_arm": (-74, 0, 10), "r_blade": (-34, 0, 0)}, FANG(14), **{"hips": (-14, 14, 0), "hips.position": (0, 2, 5)})),
	(.6, "ease_in", P({"r_arm": (10, 0, -8), "r_blade": (-40, 0, 0), "l_arm": (-20, 0, 0)}, **{"hips": (8, -16, 0), "hips.position": (0, -2, -9), "head": (2, 10, 0)})),
	(.8, "linear", P({"r_arm": (14, 0, -8), "r_blade": (-34, 0, 0), "l_arm": (-20, 0, 0)}, **{"hips": (8, -16, 0), "hips.position": (0, -2, -9), "head": (2, 10, 0)}))])

# Sabit silang: kanan di 1,1 detik (tick 22), kedua sabit bersilang di 1,7 detik (tick 34)
WIDE = P(ARMS(-60, -40, 30, -50), FANG(20), **{"hips": (-22, 0, 0), "hips.position": (0, 4, 6), "head": (12, 0, 0)})
act(m, "reap", 2.4, BASE, [
	(.7, "ease_out", P({"r_arm": (-46, -64, 40), "r_blade": (-60, 0, 0), "l_arm": (-30, 0, 0)}, FANG(20), **{"hips": (-14, -26, 0), "hips.position": (0, 3, 5), "head": (8, 22, 0)})),
	(.95, "linear", P({"r_arm": (-50, -72, 44), "r_blade": (-66, 0, 0), "l_arm": (-34, 0, 0)}, FANG(24), **{"hips": (-16, -30, 0), "hips.position": (0, 3, 6), "head": (8, 24, 0)})),
	(1.1, "ease_in", P({"r_arm": (-14, 54, 0), "r_blade": (-70, 0, 0), "l_arm": (-30, 40, 0)}, **{"hips": (6, 26, 0), "hips.position": (0, -1, -8), "head": (0, -20, 0)})),
	(1.45, "ease_out", WIDE), (1.58, "linear", WIDE),
	(1.7, "ease_in", P(ARMS(-8, -64, 0, 34), **{"hips": (14, 0, 0), "hips.position": (0, -3, -14), "head": (-6, 0, 0), "tail": (30, 0, 0)})),
	(2, "linear", P(ARMS(-4, -58, 0, 38), **{"hips": (14, 0, 0), "hips.position": (0, -3, -14), "head": (-6, 0, 0), "tail": (26, 0, 0)}))])

# Terkam: jongkok, lepas landas 0,7 detik (tick 14), mendarat 1,5 detik (tick 30). Lengkungnya dihitung server
AIR = P(legs(4, 30), ARMS(-80, -20, 14), FANG(30), **{"hips": (-16, 0, 0), "head": (10, 0, 0), "tail": (26, 0, 0)})
act(m, "pounce", 2.2, BASE, [(.45, "ease_out", CROUCH), (.68, "linear", {**CROUCH, "hips.position": (0, -11, 5)}), (.85, "ease_out", AIR), (1.3, "linear", {**AIR, "hips": (10, 0, 0)}),
	(1.5, "ease_in", P(legs(54, 40), ARMS(6, -30), **{"hips.position": (0, -11, -4), "hips": (10, 0, 0), "tail": (-6, 0, 0)})), (1.75, "ease_out", P(legs(50, 34), ARMS(0, -20), **{"hips.position": (0, -9, -3), "hips": (6, 0, 0)}))])

# Jaring: perut ditekuk ke depan lewat bawah badan, lepas di 1,1 detik (tick 22)
CURL = P(legs(44, 18), ARMS(-24, 20, 10), **{"hips.position": (0, 7, 2), "hips": (22, 0, 0), "head": (-10, 0, 0), "tail": (-70, 0, 0)}, **HORN(24))
act(m, "web", 1.9, BASE, [(.5, "ease_out", P(legs(46, 30), **{"hips.position": (0, -7, 0), "tail": (34, 0, 0)})), (.95, "ease_in_out", {**CURL, "tail": (-58, 0, 0)}), (1.1, "ease_in", {**CURL, "tail": (-84, 0, 0), "hips.position": (0, 8, -2)}), (1.45, "linear", CURL)])

# Hujan bisa: berdiri di kaki belakang, taring terbuka; semburan di 1, 1,6, dan 2,2 detik (tick 20, 32, 44)
SPIT = {**REAR, "head": (-14, 0, 0), "hips": (-26, 0, 0), **FANG(44)}
act(m, "venom", 3, BASE, [(.6, "ease_out", {**REAR, "head": (30, 0, 0)}), *[k for i in range(3) for k in ((round(.85 + .6 * i, 2), "ease_in_out", {**REAR, "head": (30, 12 * (i - 1), 0)}), (round(1 + .6 * i, 2), "ease_in", {**SPIT, "head": (-14, 12 * (i - 1), 0)}))], (2.5, "linear", SPIT)])

# Bertelur: dada ditempel ke lantai, perut diangkat; terbuka dari 0,9 sampai 4,4 detik
LAY = P(legs(56, 44, _3=-22, _2=-10), ARMS(-30, 60, 14), **{"hips.position": (0, -8, 0), "hips": (26, 0, 0), "head": (-20, 0, 0), "tail": (16, 0, 0)}, **HORN(-30, 12))
act(m, "brood", 5, BASE, [(.6, "ease_out", CROUCH), *[(round(.9 + .5 * i, 2), "ease_in_out", {**LAY, "tail": (16 + 12 * (i % 2), 0, 4 * (-1) ** i)}) for i in range(8)]])

# Turun dari langit-langit: naik di benang 0,5 sampai 1 detik, mendarat 3,4 detik (tick 68)
UP = 330
HANG = P(legs(-10, -30), ARMS(-90, 30), **{"hips": (50, 0, 0), "tail": (-30, 0, 0), "head": (-30, 0, 0)})
LAND = P(legs(58, 46), ARMS(10, -30, 24), FANG(30), **{"hips.position": (0, -12, 0), "hips": (6, 0, 0), "tail": (-8, 0, 0)})
act(m, "drop", 4.4, BASE, [(.4, "ease_out", CROUCH), (.55, "ease_in", {**HANG, "root.position": (0, 20, 0)}), (1, "ease_in", {**HANG, "root.position": (0, UP, 0)}), (3.05, "linear", {**HANG, "root.position": (0, UP, 0)}),
	(3.4, "ease_in", {**LAND, "root.position": (0, 0, 0)}), (3.9, "linear", {**LAND, "hips.position": (0, -10, 0)})])

# Kemunculan: turun dari langit-langit, mendarat di 0,9 detik (tick 18), berdiri dan mendesis di 2,2 detik (tick 44)
m.motion("emerge", 3, frames(BASE, [(0, "linear", {**HANG, "root.position": (0, UP, 0)}), (.45, "ease_in", {**HANG, "root.position": (0, UP, 0)}), (.9, "ease_in", {**LAND, "root.position": (0, 0, 0)}), (1.5, "linear", LAND),
	(1.9, "ease_in_out", CROUCH), (2.2, "ease_out", REAR), (2.7, "linear", {**REAR, "head": (4, 0, 0)}), (3, "ease_in_out", BASE)]), "once")
# Desisan pergantian fase, terbuka di 0,65 detik (tick 13)
act(m, "roar", 2, BASE, [(.4, "ease_in", CROUCH), (.65, "ease_out", {**REAR, **ARMS(-80, -60, 50), **FANG(50), **HORN(-34, 16)}), (1.5, "linear", {**REAR, **ARMS(-86, -66, 56), **FANG(46), **HORN(-38, 18), "head": (4, 8, 0)})])
# Terhuyung: perutnya pecah saat bertelur, ia tersungkur
FLOP = P(legs(64, 70), ARMS(30, 20, 40), FANG(30), **{"hips.position": (0, -14, 0), "hips": (6, 0, 10), "head": (24, 0, 14), "tail": (-6, 0, 6)})
act(m, "stagger", 3, BASE, [(.25, "ease_out", {**REAR, "hips": (-20, 0, 16)}), (.7, "ease_in", FLOP), (1.6, "ease_in_out", {**FLOP, "head": (28, 10, 14)}), (2.4, "linear", FLOP)])
# Mati: terlentang, kaki mengatup di atas perut
CURLED = P(legs(-56, -70), ARMS(-60, 70), FANG(30), **{"hips": (0, 0, 180), "hips.position": (0, 6, 0), "tail": (10, 0, 0), "head": (20, 0, 0)}, **HORN(-70, 60))
m.motion("death", 2.4, frames(BASE, [(0, "ease_out", BASE), (.35, "ease_out", {**REAR, **FANG(50)}), (.9, "ease_in", {**FLOP, "hips": (0, 0, 40), "hips.position": (0, 12, 0)}), (1.3, "ease_in", {**CURLED, **legs(-10, -10)}), (1.9, "ease_in_out", CURLED), (2.4, "linear", {**CURLED, **legs(-62, -84)})]), "hold_on_last_frame")

raised(m, 12)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 140 and g - b > 80)
