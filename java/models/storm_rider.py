"""Penunggang Badai, bos kecil lantai 70 dungeon Hydra. Acuan nyata: Quetzalcoatlus, pterosaurus setinggi jerapah yang berjalan dengan empat kaki sambil melipat jari sayapnya ke atas, dan fulgurit, kaca bercabang yang terbentuk saat petir menyambar pasir.

Siluet: leher dan paruh panjang, jari sayap terlipat menjulang di atas punggung, penunggang bertombak fulgurit. Detik kena harus sama dengan tick di com.mineadd.entity.boss.StormRider."""
from ashfox import Model
from gerak import frames, hold, sway
from manusia import metal
from monster import AO, act, art, bone, cloth, flesh, glow, steps

m = Model("storm_rider", {
	"ink": "(#0f111c, #1b1f31, #2b3048)", "black": "#0d0f18",
	"pelt": "(#46568a, #7388bd, #b0c0e6)",
	"belly": "(#8f93b4, #c4c8de, #eef0f8)",
	"skin": "(#4c3678, #7d5fa8, #b094d6)",
	"beak": "(#8a7f6a, #c9bd9f, #f3ebd2)",
	"crest": "(#8c3a1c, #d9682a, #ffab55)",
	"plate": "(#5e5032, #a08a58, #dcc994)",
	"cloth": "(#7d828f, #c0c5cf, #f4f6fa)",
	"glass": "(#3a4438, #687461, #a5b096)",
	"bolt": "(#e8b81c, #ffe964, #fffbd0)",
	"eye": "#ffe964", "vein": "(#ffd84a, #ffe05a, #ffe964)",
}, {
	"pelt": flesh("pelt", density=.24), "belly": flesh("belly"), "skin": flesh("skin"), "beak": bone("beak"), "crest": flesh("crest", density=.14), "plate": metal("plate"), "cloth": cloth("cloth"), "glass": bone("glass"), "bolt": glow("bolt"),
	"web": f"fill = skin; grain = grains.clustered; pattern blotch {{ paint = vein; scale = (1px, 5px, 4px); density = .16; phase = 5; }} pattern border {{ paint = fill.light; width = 1px; edges = bottom; }} {AO}",
}, [art("mata", ["......", ".bbb..", "beeb..", ".bb..."], {"b": "black", "e": "eye"}),
	art("helm", ["bbbbbb", "beb.be", ".bbbb.", "..bb.."], {"b": "black", "e": "eye"})])

m.joint("root", (0, 0, 0))
m.joint("hips", (0, 30, 8), "root", "role = hips;")
m.joint("chest", (0, 35, 0), "hips")
m.joint("neck", (0, 40, -9), "chest")
m.joint("neck2", (0, 55, -9), "neck")
m.joint("head", (0, 70, -9), "neck2", "role = head;")
m.joint("jaw", (0, 70, -12), "head")
m.joint("tail", (0, 32, 15), "hips")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (7 * x, 37, -6), "chest")
	m.joint(s + "_fore", (8 * x, 25, -6), s + "_arm")
	m.joint(s + "_wing", (9 * x, 3, -6), s + "_fore")
	m.joint(s + "_tip", (10.5 * x, 29, -6), s + "_wing")
	m.joint(s + "_leg", (4.5 * x, 29, 11), "hips")
	m.joint(s + "_shin", (4.5 * x, 15, 11), s + "_leg")
m.joint("rider", (0, 42, 1), "chest")
m.joint("torso", (0, 46, 1), "rider")
m.joint("helm", (0, 58, 1), "torso")
m.joint("lance_arm", (5.5, 56, 1), "torso")
m.joint("lance", (6, 47, 1), "lance_arm")
m.joint("rein_arm", (-5.5, 56, 1), "torso")
m.joint("scarf", (0, 56, 4), "torso")

# Badan berbulu, dada lebar menyempit ke pinggul
m.cube("chest", (-6, 28, -11), (12, 13, 14), "pelt")
m.cube("chest", (-5, 26, -10), (10, 3, 12), "belly")
m.cube("chest", (-7, 35, -10), (14, 5, 9), "pelt")
m.cube("hips", (-4.5, 28, 2), (9, 10, 13), "pelt")
m.cube("hips", (-3.5, 26.6, 3), (7, 2, 10), "belly")
m.cube("tail", (-2, 30, 14), (4, 4, 6), "pelt")
m.cube("tail", (-3, 31, 19), (6, 1, 8), "web")

# Leher dua ruas, bulu tengkuk, kepala berparuh tombak dengan jambul
m.cube("neck", (-3.5, 38, -12.5), (7, 18, 7), "pelt")
m.cube("neck", (-4.5, 37, -13), (9, 7, 8), "belly")
m.cube("neck2", (-2.5, 54, -11.6), (5, 17, 5), "pelt")
for bone_, y, w in (("neck", 45, 3), ("neck", 50, 3), ("neck2", 56, 2), ("neck2", 61, 2), ("neck2", 66, 2)):
	m.cube(bone_, (-w / 2, y, -7.6), (w, 6, 3), "crest", (-24, 0, 0))
m.cube("head", (-3, 68, -17), (6, 7, 10), "pelt", chart="face east { stamp mata { at = (3px, 2px); protect = true; } } face west { stamp mata { at = (1px, 2px); protect = true; } }")
m.cube("head", (-2, 70, -30), (4, 4, 14), "beak")
m.cube("head", (-1.5, 69.6, -42), (3, 3, 13), "beak")
m.cube("head", (-.5, 69.8, -49), (1, 2, 8), "beak")
m.cube("head", (-1, 74, -28), (2, 5, 12), "crest", (10, 0, 0))
m.cube("head", (-.5, 75, -19), (1, 9, 15), "crest", (24, 0, 0))
m.cube("head", (-.5, 81, -10), (1, 5, 13), "bolt", (30, 0, 0))
m.cube("jaw", (-1.5, 67.6, -28), (3, 2, 16), "beak")
m.cube("jaw", (-1, 67.8, -44), (2, 2, 17), "beak")

# Kaki depan sekaligus sayap: lengan, lengan bawah panjang, jari kecil menapak
m.limb("arm", (4.8, 25, -8.4), (5, 13, 5), "pelt")
m.limb("arm", (6.6, 24, -4), (1, 12, 8), "web")
m.limb("fore", (6.4, 3, -7.8), (4, 23, 4), "skin")
m.limb("fore", (6, 22, -8.4), (5, 4, 5), "plate")
m.limb("fore", (7.8, 6, -4.4), (1, 19, 6), "web")
for z in (-11, -9.6):
	m.limb("fore", (6.6 if z < -10 else 8.6, 0, z), (2, 3, 6), "skin")
	m.limb("fore", (7 if z < -10 else 9, 0, z - 2), (1, 2, 3), "beak")
# Jari sayap terlipat ke atas; selaputnya menghadap ke belakang, juga saat terbentang
m.limb("wing", (9.2, 2, -7.4), (3, 28, 3), "skin")
m.limb("wing", (10.2, 4, -4.6), (1, 25, 12), "web")
m.limb("tip", (9.6, 28.6, -7), (2, 27, 2), "bolt")
m.limb("tip", (10.1, 29, -5), (1, 16, 9), "web")
m.limb("tip", (10.1, 45, -5.2), (1, 10, 5), "web")
m.limb("wing", (9, 28, -7.8), (4, 3, 4), "bolt")

# Kaki belakang
m.limb("leg", (2.6, 14, 9), (4, 16, 5), "pelt")
m.limb("shin", (3.2, 2, 9.6), (3, 14, 3), "skin")
m.limb("shin", (2.8, 0, 6), (4, 2, 8), "skin")
m.limb("shin", (3, 0, 4), (1, 1, 3), "beak")
m.limb("shin", (5, 0, 4), (1, 1, 3), "beak")

# Pelana dan penunggang
m.cube("rider", (-6.4, 38.6, -4), (13, 4, 12), "plate")
m.cube("rider", (-5, 42, 6), (10, 5, 2), "plate", (-14, 0, 0))
m.cube("rider", (-7.4, 30, -3), (1, 12, 8), "cloth", mirror=True)
m.cube("rider", (5, 40, -4), (4, 4, 8), "cloth", (0, 14, 0), mirror=True)
m.cube("rider", (7, 31, -5), (3, 11, 4), "plate", mirror=True)
m.cube("rider", (6.6, 30, -8), (4, 2, 7), "plate", mirror=True)
m.cube("rider", (-3.5, 41, -1.5), (7, 6, 5), "cloth")
m.cube("torso", (-4.5, 46, -2), (9, 11, 6), "plate")
m.cube("torso", (-1, 48, -2.7), (2, 8, 1), "bolt")
m.cube("torso", (-5, 55, -2.6), (10, 3, 7), "cloth")
m.cube("torso", (4, 54, -2.4), (5, 4, 7), "plate", (0, 0, -14), mirror=True)
m.cube("helm", (-3, 58, -2.4), (6, 7, 7), "plate", chart="face north { stamp helm { at = (0px, 2px); protect = true; } }")
m.cube("helm", (-3.5, 63, -3), (7, 2, 8), "cloth")
for x, y, h, lean in ((2, 64, 8, -24), (5.2, 70, 7, 8), (3.6, 67, 4, -60)):
	m.cube("helm", (x, y, 0), (1, h, 1), "bolt", (0, 0, lean), (x + .5, y, .5), mirror=True)
m.cube("scarf", (-3.5, 54, 4), (3, 2, 14), "cloth", (-8, 6, 0), (0, 56, 4))
m.cube("scarf", (.6, 54.4, 4), (3, 2, 18), "cloth", (-4, -5, 0), (0, 56, 4))
m.cube("lance_arm", (4.6, 46, -.6), (3, 11, 3), "cloth")
m.cube("lance_arm", (4.2, 45, -1), (4, 5, 4), "plate")
m.cube("rein_arm", (-7.6, 47, -.6), (3, 10, 3), "cloth")
m.cube("rein_arm", (-7.4, 46, -9), (3, 3, 10), "plate")
m.cube("rein_arm", (-6.4, 47, -19), (1, 1, 11), "cloth")

# Tombak fulgurit: ruas bengkok bercabang dengan inti menyala
x0, y0 = 5.2, 46
for i, (dx, dy, w, length) in enumerate(((0, 0, 2, 16), (.6, .5, 3, 10), (-.4, -.3, 3, 10), (.5, .4, 2, 10), (0, 0, 2, 9))):
	z = [14, -2, -12, -21, -30][i]
	m.cube("lance", (x0 + dx, y0 + dy, z - length), (w, w, length), "glass" if i % 2 == 0 else "bolt")
m.cube("lance", (5.6, 46.4, -48), (1, 1, 10), "bolt")
for x, y, z, l, rx, ry in ((7, 47, -20, 8, 0, 40), (4.6, 46, -14, 7, 0, -38), (5.6, 48, -28, 7, 34, 0), (5.6, 44.6, -24, 6, -34, 0)):
	m.cube("lance", (x, y, z - l), (1, 1, l), "bolt", (rx, ry, 0), (x + .5, y + .5, z))

# ---- Gerakan ----
def wings(arm=0, fore=0, wing=0, tip=0, sweep=0, lean=0):
	"""arm = lengan terangkat ke samping, wing = jari sayap membuka (0 = terlipat ke atas, 170 = lurus dengan lengan)."""
	return {f"{s}_{n}": v for s, d in (("r", 1), ("l", -1)) for n, v in (("arm", (sweep, 0, -arm * d)), ("fore", (0, 0, -fore * d)), ("wing", (lean, 0, -wing * d)), ("tip", (0, 0, -tip * d)))}


NECK = lambda a, b, h, y=0: {"neck": (a, y * .4, 0), "neck2": (b, y * .3, 0), "head": (h, y * .3, 0)}
LANCE = lambda arm=(-30, 0, -10), lance=(20, 0, 0): {"lance_arm": arm, "lance": lance}
BASE = {**wings(4, -4, 4, -6, -8, -16), **NECK(34, 6, -34), **LANCE(), "rein_arm": (-20, 0, 0), "chest": (-6, 0, 0), "r_leg": (-24, 0, -4), "l_leg": (-24, 0, 4), "r_shin": (34, 0, 0), "l_shin": (34, 0, 0), "scarf": (-20, 0, 0), "torso": (4, 0, 0)}
P = lambda *parts, **more: {**BASE, **{k: v for part in parts for k, v in part.items()}, **more}
still = {b: hold(v) for b, v in BASE.items()}
around = lambda seconds, b, amp, phase=0.0, n=8: sway(seconds, BASE.get(b, (0, 0, 0)), amp, phase, n)

m.motion("idle", 4, {**still, "root.position": sway(4, (0, 0, 0), (0, .6, 0)), "neck": around(4, "neck", (3, 5, 0)), "neck2": around(4, "neck2", (3, 5, 0), .15), "head": around(4, "head", (3, 6, 2), .3, 16), "jaw": sway(4, (0, 0, 0), (3, 0, 0), .2),
	"torso": around(4, "torso", (2, 2, 0), .1), "helm": sway(4, (0, 0, 0), (2, 8, 0), .4), "scarf": around(4, "scarf", (8, 6, 0), .2), "lance_arm": around(4, "lance_arm", (3, 0, 0)), "r_wing": around(4, "r_wing", (3, 0, 2)), "l_wing": around(4, "l_wing", (3, 0, -2), .1), "tail": sway(4, (0, 0, 0), (4, 8, 0))})
W = 1.3
m.motion("walk", W, {**still, "root.position": steps(W, 1, -.4), "chest": sway(W, BASE["chest"], (0, 4, 3)), "neck": sway(W, (40, 0, 0), (4, -4, 0)), "head": sway(W, (-40, 0, 0), (4, 4, 0), .1), "torso": around(W, "torso", (3, -4, -2)), "scarf": sway(W, (0, 0, 0), (8, 8, 0)),
	"r_arm": sway(W, (-8, 0, -4), (-26, 0, 0)), "l_arm": sway(W, (-8, 0, 4), (26, 0, 0)), "r_fore": sway(W, (-10, 0, 4), (-10, 0, 0), .72), "l_fore": sway(W, (-10, 0, -4), (-10, 0, 0), .22),
	"r_leg": sway(W, (-20, 0, -4), (26, 0, 0), .1), "l_leg": sway(W, (-20, 0, 4), (-26, 0, 0), .1)})

STRIKE = P(NECK(78, 20, -84), LANCE((-10, 0, -10)), **{"chest": (10, 0, 0), "root.position": (0, 0, -5), "jaw": (4, 0, 0)})
REAR = P(NECK(-8, -10, -6), **{"chest": (-24, 0, 0), "jaw": (20, 0, 0), "root.position": (0, 0, 4)})
# Patukan: kena 0,6 detik (tick 12)
act(m, "attack", 1.2, BASE, [(.38, "ease_out", REAR), (.6, "ease_in", STRIKE), (.8, "linear", STRIKE)])
# Tiga tusukan tombak: 0,8, 1,2, 1,6 detik (tick 16, 24, 32)
AIM = lambda y: P(NECK(20, 0, -14, -y), LANCE((40, 0, -16), (-46, 0, 0)), **{"torso": (-6, 30 + y, 0), "chest": (-8, y * .3, 0)})
STAB = lambda y: P(NECK(50, 4, -46, -y), LANCE((-84, 0, 0), (84, 0, 0)), **{"torso": (30, -24 + y, 0), "chest": (6, y * .3, 0), "root.position": (0, -1, -5)})
act(m, "skewer", 2.3, BASE, [(.6, "ease_out", AIM(20)), (.8, "ease_in", STAB(20)), (1, "ease_out", AIM(0)), (1.2, "ease_in", STAB(0)), (1.4, "ease_out", AIM(-20)), (1.6, "ease_in", STAB(-20)), (1.9, "linear", STAB(-20))])

# Terbang: badan mendatar, sayap 12 blok
SPREAD = lambda arm: wings(arm, -6 if arm > 90 else 8, 160, 14)
FLY = lambda arm=92, y=0: P(SPREAD(arm), NECK(62, 14, -72), LANCE((-50, 0, 0), (50, 0, 0)), **{"root.position": (0, y, 0), "chest": (4, 0, 0), "r_leg": (50, 0, -8), "l_leg": (50, 0, 8), "r_shin": (20, 0, 0), "l_shin": (20, 0, 0), "torso": (30, 0, 0), "scarf": (10, 0, 0)})
SQUAT = P(wings(14, -34, 10, 0, -20, -20), NECK(50, 10, -40), **{"root.position": (0, -9, 0), "chest": (4, 0, 0), "r_leg": (-60, 0, -8), "l_leg": (-60, 0, 8), "r_shin": (80, 0, 0), "l_shin": (80, 0, 0)})
# Kepakan: sayap dibuka, menampar udara ke depan di 1,1 detik (tick 22)
BRACE = P(SPREAD(150), NECK(10, 0, -4), **{"chest": (-40, 0, 0), "root.position": (0, 6, 6), "jaw": (24, 0, 0), "torso": (30, 0, 0)})
CLAP = P(SPREAD(40), NECK(50, 10, -40), **{"chest": (-6, 0, 0), "root.position": (0, 2, -4), "jaw": (30, 0, 0)})
act(m, "gale", 2.2, BASE, [(.6, "ease_out", BRACE), (.95, "linear", {**BRACE, "root.position": (0, 7, 7)}), (1.1, "ease_in", CLAP), (1.4, "linear", CLAP), (1.8, "ease_in_out", P(SPREAD(70)))])
# Lompat mundur: petir menyambar di 1 detik (tick 20), mendarat 1,7 detik (tick 34)
act(m, "vault", 2.3, BASE, [(.6, "ease_out", SQUAT), (.9, "linear", SQUAT), (1, "ease_out", P(SPREAD(60), NECK(20, 0, -10), **{"chest": (-20, 0, 0)})), (1.25, "ease_in_out", FLY(130)), (1.55, "ease_in", FLY(70)), (1.7, "ease_in", SQUAT), (1.95, "ease_out", SQUAT)])
# Lintasan bom: lepas landas 0,7 detik (tick 14), melintas 2,2 sampai 3,2 detik (tick 44 sampai 64), mendarat 3,9 detik (tick 78)
SKY = 190
act(m, "strafe", 4.6, BASE, [(.5, "ease_out", SQUAT), (.7, "ease_in", FLY(60, 14)), (.95, "ease_out", FLY(130, 70)), (1.2, "ease_in", FLY(60, 120)), (1.5, "ease_out", FLY(120, SKY)), (2, "linear", FLY(92, SKY)), (2.3, "ease_in_out", FLY(90, 74)),
	(2.7, "linear", FLY(98, 70)), (3.2, "linear", FLY(90, 74)), (3.5, "ease_out", FLY(130, 60)), (3.7, "ease_in", FLY(70, 24)), (3.9, "ease_in", SQUAT), (4.2, "ease_out", SQUAT)])
# Penjara petir: empat pasak dilempar 0,8 detik (tick 16), pulsa 1,8, 2,4, 3 detik, meledak 3,6 detik (tick 72)
HOLD = P(NECK(10, 0, -10), LANCE((-170, 0, 0), (80, 0, 0)), **{"chest": (-16, 0, 0), "torso": (-6, 0, 0), "root.position": (0, 1, 0)})
act(m, "rods", 4.4, BASE, [(.5, "ease_out", HOLD), (.8, "ease_in", STAB(0)), (1.3, "ease_out", HOLD), *[k for i in range(3) for k in ((round(1.7 + .6 * i, 2), "linear", HOLD), (round(1.8 + .6 * i, 2), "ease_in", {**HOLD, "torso": (-16, 0, 0), "root.position": (0, 3, 0)}), (round(2 + .6 * i, 2), "ease_out", HOLD))][:-1],
	(3.45, "ease_out", HOLD), (3.6, "ease_in", STAB(0)), (4, "linear", STAB(0))])
# Badai: melayang dan memanggil petir dari 1 sampai 5,2 detik, lalu kehabisan napas sampai 7,4 detik (tick 148)
CALL = lambda arm: P(SPREAD(arm), NECK(4, -6, -20), LANCE((-172, 0, 0), (82, 0, 0)), **{"chest": (-34, 0, 0), "root.position": (0, 26, 0), "torso": (24, 0, 0), "jaw": (30, 0, 0), "r_leg": (20, 0, -6), "l_leg": (20, 0, 6)})
TIRED = P(wings(20, -46, 20, 0, -10, -30), NECK(96, 16, -60), LANCE((10, 0, -10), (40, 0, 0)), **{"root.position": (0, -10, 0), "chest": (10, 0, 0), "torso": (40, 0, 0), "jaw": (16, 0, 0), "r_leg": (-60, 0, -8), "l_leg": (-60, 0, 8), "r_shin": (84, 0, 0), "l_shin": (84, 0, 0)})
act(m, "tempest", 8, BASE, [(.5, "ease_out", SQUAT), *[(round(1 + .35 * i, 2), "ease_in_out", CALL(140 if i % 2 == 0 else 80)) for i in range(13)], (5.6, "ease_in", TIRED), *[(round(5.6 + .45 * i, 2), "ease_in_out", {**TIRED, "chest": (10 + 4 * (i % 2), 0, 0)}) for i in range(1, 5)]])

# Kemunculan: turun dari langit-langit, mendarat 0,9 detik (tick 18), memekik 2,2 detik (tick 44)
SCREAM = P(SPREAD(130), NECK(-14, -20, -10), LANCE((-160, 0, -20), (60, 0, 0)), **{"chest": (-34, 0, 0), "root.position": (0, 4, 4), "jaw": (34, 0, 0), "torso": (20, 0, 0)})
m.motion("emerge", 3, frames(BASE, [(0, "linear", FLY(92, 260)), (.3, "ease_in", FLY(110, 200)), (.6, "ease_in", FLY(140, 70)), (.9, "ease_in", SQUAT), (1.6, "ease_in_out", SQUAT), (2.2, "ease_out", SCREAM), (2.6, "linear", SCREAM), (3, "ease_in_out", BASE)]), "once")
act(m, "roar", 2, BASE, [(.4, "ease_in", SQUAT), (.65, "ease_out", SCREAM), (1.5, "linear", {**SCREAM, "head": (-16, 10, 0)})])
act(m, "stagger", 3, BASE, [(.25, "ease_out", {**REAR, "chest": (-20, 0, 14)}), (.75, "ease_in", TIRED), (1.6, "ease_in_out", {**TIRED, "chest": (14, 0, 4)}), (2.5, "linear", TIRED)])
# Mati: sayap terbentang rebah di lantai, penunggangnya tertunduk
FALLEN = P(wings(82, 4, 164, 10), NECK(92, 10, -92, 30), LANCE((-20, 0, -60), (40, 0, 0)), **{"root.position": (0, -24, 0), "chest": (6, 0, 6), "torso": (62, 0, 14), "helm": (30, 0, 0), "jaw": (14, 0, 0), "r_leg": (70, 0, -30), "l_leg": (70, 0, 30), "r_shin": (20, 0, 0), "l_shin": (20, 0, 0)})
m.motion("death", 2.4, frames(BASE, [(0, "ease_out", BASE), (.4, "ease_out", SCREAM), (1, "ease_in", TIRED), (1.6, "ease_in", FALLEN), (2.4, "linear", {**FALLEN, "torso": (68, 0, 16)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 225 and g > 180 and r - b > 40 and g - b > 34 and r - g < 60)
