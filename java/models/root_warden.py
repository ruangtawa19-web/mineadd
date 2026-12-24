"""Penjaga Akar, bos kecil lantai 10 dungeon Hydra: gunungan akar tua yang mencengkeram batu, topeng kayu bertanduk, dan jantung kristal di balik rusuk akarnya.

Siluet: bungkuk, lengan kanan gada akar yang memeluk bongkahan batu, lengan kiri tiga cambuk. Detik kena harus sama dengan tick di com.mineadd.entity.boss.RootWarden."""
from gerak import frames, hold, sway
from monster import act, art, bone, flesh, front, glow, rock
from ashfox import Model

m = Model("root_warden", {
	"ink": "(#17141d, #241f2b, #343040)", "black": "#120f16",
	"root": "(#2c211d, #59442f, #947450)",
	"old": "(#1d1719, #3a2c28, #5f4a3a)",
	"mask": "(#5b4c42, #978470, #cbbb9c)", "groove": "#5b4c42",
	"stone": "(#26384a, #456480, #7f9fb8)",
	"moss": "(#23463f, #3f7a63, #82b888)",
	"azure": "(#2f8fe0, #7ccfff, #e6faff)",
	"eye": "#c8f2ff",
}, {
	"root": rock("root", "old", .2), "old": rock("old"), "mask": bone("mask"), "stone": rock("stone", "azure", .05), "moss": flesh("moss", density=.3),
	"azure": glow("azure"), "void": "fill = ink;",
}, [art("topeng", [
	"b....mm....b",
	"bb...mm...bb",
	".bbb.mm.bbb.",
	".beebmmbeeb.",
	"..beb..beb..",
	"...b....b...",
	"m..........m",
	"m...b..b...m",
	".m..b..b..m.",
	".m........m.",
	"..b.b..b.b..",
	"..b.b..b.b..",
	".bb.bbbb.bb."], {"b": "black", "e": "eye", "m": "groove"})])

m.joint("root", (0, 0, 0))
m.joint("hips", (0, 24, 2), "root", "role = hips;")
m.joint("chest", (0, 30, 2), "hips")
m.joint("heart", (0, 39, -5), "chest")
m.joint("r_rib", (9, 40, -9), "chest")
m.joint("l_rib", (-9, 40, -9), "chest")
m.joint("head", (0, 52, -10), "chest", "role = head;")
m.joint("jaw", (0, 50, -14), "head")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (17 * x, 50, 0), "chest")
	m.joint(s + "_elbow", (22 * x, 34, 0), s + "_arm")
	m.joint(s + "_leg", (9 * x, 24, 3), "hips")
	m.joint(s + "_knee", (10 * x, 12, 3), s + "_leg")
m.joint("fist", (22, 18, -1), "r_elbow")
for i, x in enumerate((-26, -22, -18)):
	m.joint(f"whip{i}", (x, 21, -1), "l_elbow")
	m.joint(f"tip{i}", (x, 9, -1), f"whip{i}")

# Panggul dan kaki: tunggul pendek berjari akar
m.cube("hips", (-10, 20, -5), (20, 9, 14), "old")
m.cube("hips", (-7, 15, -6.5), (5, 10, 3), "root", (0, 0, 10))
m.cube("hips", (1, 14, -6.8), (6, 11, 3), "moss", (0, 0, -8))
m.cube("hips", (-5, 14, 8), (10, 12, 3), "moss", (12, 0, 0))
m.limb("leg", (4, 11, -3), (11, 15, 12), "root")
m.limb("leg", (12.4, 14, -1), (4, 11, 7), "old", (0, 0, 8))
m.limb("knee", (4.5, 2, -3.4), (12, 11, 13), "old")
m.limb("knee", (6, 6, -5), (8, 5, 3), "stone")
for x, z, w, turn in ((3.6, -9, 4, 16), (8.6, -11, 4, 0), (13.6, -8, 4, -18)):
	m.limb("knee", (x, 0, z), (w, 4, 10), "root", (0, turn, 0))
m.limb("knee", (8, 0, 8), (5, 3, 7), "root")

# Badan: dua batang akar besar menyilang di atas rongga jantung
m.cube("chest", (-9, 28, -4), (18, 12, 13), "old")
m.cube("chest", (-8, 34, 0), (16, 14, 9), "void")
m.cube("chest", (6, 28, -6), (7, 20, 14), "root", (0, 0, -10))
m.cube("chest", (-13, 28, -6), (7, 20, 14), "root", (0, 0, 10))
m.cube("chest", (-17, 45, -8), (34, 12, 20), "root")
m.cube("chest", (-7, 43, -10), (14, 5, 4), "old")
m.cube("chest", (-8, 29, -8.4), (16, 5, 6), "root", (0, 0, 5))
m.cube("chest", (-6, 25.4, -6.4), (12, 4, 4), "stone")
# Punggung: bukit batu dan lumut dengan kristal yang tumbuh ke belakang
m.cube("chest", (-13, 50, 0), (26, 11, 16), "stone")
m.cube("chest", (-15, 58, -2), (19, 5, 15), "moss", (0, 0, 6))
m.cube("chest", (4, 57, 3), (13, 4, 12), "moss", (0, 0, -9))
m.cube("chest", (-10, 34, 9), (20, 17, 7), "stone")
m.cube("chest", (-3, 60, 6), (5, 15, 5), "azure", (-18, 0, 6))
m.cube("chest", (3.4, 59, 9), (4, 10, 4), "azure", (-26, 0, -20))
m.cube("chest", (-9, 60, 8), (4, 9, 4), "azure", (-24, 0, 24))
m.cube("chest", (-12, 26, 11), (3, 22, 2), "moss", (6, 0, 4))
m.cube("chest", (6, 24, 12), (3, 22, 2), "moss", (8, 0, -5))
# Akar yang melilit bahu
m.cube("chest", (-19, 52, -10), (38, 4, 5), "old", (0, 0, 3))
m.cube("chest", (11, 54, -7), (12, 7, 15), "root", (0, 0, -14))
m.cube("chest", (-22, 54, -7), (11, 6, 14), "root", (0, 0, 16))
m.cube("chest", (15, 60, -3), (3, 9, 3), "root", (0, 0, -24))
m.cube("chest", (-20, 59, 1), (3, 8, 3), "root", (0, 0, 28))

# Jantung kristal dan rusuk akar yang bisa membuka
m.cube("heart", (-4, 35, -8), (8, 9, 6), "azure")
m.cube("heart", (-3, 36, -8.6), (6, 6, 6), "azure", (0, 0, 45))
for i, y in enumerate((34, 38, 42)):
	m.cube("r_rib", (0.6, y, -11), (10, 2, 3), "root", (0, 0, (8, 0, -8)[i]))
	m.cube("l_rib", (-10.6, y + .6, -10.8), (10, 2, 3), "root", (0, 0, (-8, 0, 8)[i]))
m.cube("r_rib", (8, 33, -11.4), (3, 13, 4), "old")
m.cube("l_rib", (-11, 33, -11.4), (3, 13, 4), "old")

# Kepala: topeng kayu panjang, mata menyala, tanduk akar bercabang
m.cube("head", (-6, 50, -20), (12, 13, 10), "mask", chart=front("topeng"))
m.cube("head", (-7, 60, -21), (14, 4, 12), "old")
m.cube("head", (-7.4, 51, -18), (2, 11, 8), "old")
m.cube("head", (5.4, 51, -18), (2, 11, 8), "old")
m.cube("head", (-1.5, 57, -22), (3, 8, 3), "root", (-8, 0, 0))
m.cube("head", (-1, 62, -21.6), (2, 3, 2), "azure", (0, 0, 45))
m.cube("jaw", (-4, 46, -19.4), (8, 5, 8), "old")
for k in (1, -1):
	m.cube("jaw", (3 if k == 1 else -5, 45, -20.6), (2, 7, 2), "mask", (0, 0, 8 * k))
for x, h in ((-4.4, 6), (-1.4, 9), (1.8, 7)):
	m.cube("jaw", (x, 46 - h, -19), (3, h, 2), "moss")
for k in (1, -1):
	flip = lambda x, w: x if k == 1 else -x - w
	m.cube("head", (flip(4, 4), 61, -17), (4, 13, 4), "root", (0, 0, 42 * k), (6 * k, 62, -15))
	m.cube("head", (flip(13, 3), 69, -16.6), (3, 15, 3), "root", (0, 0, 8 * k), (14.5 * k, 70, -15))
	m.cube("head", (flip(15, 9), 74, -16.4), (9, 2, 2), "root", (0, 0, -34 * k), (15 * k, 75, -15))
	m.cube("head", (flip(8, 2), 67, -16.4), (2, 10, 2), "root", (0, 0, -12 * k), (9 * k, 67, -15))
	m.cube("head", (flip(14, 2), 77, -21), (2, 2, 7), "root", (-24, 0, 0), (15 * k, 78, -15))

# Lengan kanan: gada akar yang menggenggam bongkahan batu berurat kristal
m.cube("r_arm", (14, 33, -6), (11, 19, 12), "root", (0, 0, 10))
m.cube("r_arm", (23, 38, -4), (4, 12, 7), "moss", (0, 0, 12))
m.cube("r_elbow", (16, 17, -7), (12, 19, 13), "old")
m.cube("r_elbow", (14.6, 27, -8), (5, 9, 5), "root", (0, 0, -12))
m.cube("fist", (12, 1, -11), (20, 18, 20), "stone")
for x in (10.6, 17, 28.4):
	m.cube("fist", (x, 3, -12.6), (4, 17, 3), "root", (0, 0, (8, -4, -8)[int(x > 12) + int(x > 20)]))
m.cube("fist", (31, 2, -8), (3, 16, 5), "root", (6, 0, 0))
m.cube("fist", (31, 2, 2), (3, 16, 5), "root", (-8, 0, 0))
m.cube("fist", (12, 0, -10), (19, 3, 4), "root")
m.cube("fist", (25, 12, -13), (4, 6, 4), "azure", (30, 0, -20))
m.cube("fist", (31.6, 8, -4), (6, 4, 4), "azure", (0, 0, 24))
m.cube("fist", (14, 16, 7), (4, 6, 4), "azure", (-34, 0, 10))

# Lengan kiri: tiga cambuk yang menjuntai
m.cube("l_arm", (-24, 34, -5), (9, 18, 10), "root", (0, 0, -8))
m.cube("l_arm", (-26, 40, -3), (4, 9, 6), "moss", (0, 0, -14))
m.cube("l_elbow", (-27, 20, -5), (10, 15, 9), "old")
m.cube("l_elbow", (-28, 26, -6), (12, 3, 11), "root", (0, 0, 6))
for i, x in enumerate((-26, -22, -18)):
	z = (-3, -5, -2)[i]
	m.cube(f"whip{i}", (x - 2, 8, z), (4, 14, 4), "root")
	m.cube(f"tip{i}", (x - 1.5, 0, z + .5), (3, 10, 3), "old")
	m.cube(f"tip{i}", (x - 1, 1, z - 1.4), (2, 2, 3), "azure")

# ---- Gerakan ----
STANCE = {"chest": (14, 0, -4), "head": (-8, 0, 3), "r_arm": (-8, 0, -4), "r_elbow": (-10, 0, 2), "l_arm": (-16, 0, 6), "l_elbow": (-24, 0, 0),
	"whip0": (10, 0, 6), "whip1": (4, 0, 0), "whip2": (14, 0, -6), "tip0": (16, 0, 0), "tip1": (22, 0, 0), "tip2": (12, 0, 0)}
WHIPS = lambda s, d=0: {b: sway(s, STANCE[b], (6 + i, 0, 4), .13 * i + d) for i, b in enumerate(("whip0", "whip1", "whip2", "tip0", "tip1", "tip2"))}
BEAT = lambda s, a=.5: sway(s, (0, 0, 0), (0, 0, a))
still = {b: hold(v) for b, v in STANCE.items()}
m.motion("idle", 4, {**still, "chest": sway(4, STANCE["chest"], (2, 0, 1)), "head": sway(4, STANCE["head"], (2, 6, 2), .12), "jaw": sway(4, (4, 0, 0), (4, 0, 0), .2),
	"r_arm": sway(4, STANCE["r_arm"], (2, 0, 1), .1), "l_arm": sway(4, STANCE["l_arm"], (4, 0, -2), .2), "heart.position": BEAT(4), "r_rib": sway(4, (0, -3, 0), (0, 3, 0)), "l_rib": sway(4, (0, 3, 0), (0, -3, 0)), **WHIPS(4)})
W = 1.6
half = sway(W / 2, (0, -.4, 0), (0, .8, 0))
m.motion("walk", W, {**still, "root.position": half[:-1] + [(round(W / 2 + t, 3), v, c) for t, v, c in half], "hips": sway(W, (0, 0, 0), (0, -6, 4)), "chest": sway(W, (20, 0, -4), (0, 9, -3)), "head": sway(W, (-14, 0, 3), (0, -7, 2)),
	"r_leg": sway(W, (0, 0, 0), (-24, 0, 0)), "l_leg": sway(W, (0, 0, 0), (24, 0, 0)), "r_knee": sway(W, (12, 0, 0), (12, 0, 0), .72), "l_knee": sway(W, (12, 0, 0), (12, 0, 0), .22),
	"r_arm": sway(W, (-8, 0, -4), (12, 0, 0)), "l_arm": sway(W, (-20, 0, 8), (-14, 0, 0)), "heart.position": BEAT(W), **WHIPS(W, .2)})

low = {"r_leg": (-34, 0, 0), "r_knee": (40, 0, 0), "l_leg": (16, 0, 0), "l_knee": (14, 0, 0)}
S = lambda **more: {**STANCE, **more}
lashes = lambda a, b: {**{f"whip{i}": (a, 0, (i - 1) * -8) for i in range(3)}, **{f"tip{i}": (b, 0, 0) for i in range(3)}}

# Sapuan gada mendatar: kena 0,7 detik (tick 14)
act(m, "attack", 1.5, STANCE, [
	(.45, "ease_in", S(**{"chest": (6, -44, 0), "head": (-4, 40, 0), "r_arm": (-20, 0, -66), "r_elbow": (-14, 0, 0), "l_arm": (-40, 0, 10), "r_leg": (16, 0, 0), "l_leg": (-18, 0, 0)})),
	(.7, "ease_out", S(**{"hips.position": (0, -3, -4), "chest": (24, 40, 0), "head": (-16, -34, 0), "jaw": (22, 0, 0), "r_arm": (-74, 0, -14), "r_elbow": (-6, 0, 0), "l_arm": (24, 0, 16), **low})),
	(.95, "linear", S(**{"hips.position": (0, -3, -4), "chest": (26, 54, 0), "head": (-16, -44, 0), "jaw": (14, 0, 0), "r_arm": (-66, 0, 10), "r_elbow": (-10, 0, 0), "l_arm": (24, 0, 16), **low}))])

# Hantam: gada diangkat di atas kepala, jatuh di 1,1 detik (tick 22)
DOWN = S(**{"hips.position": (0, -6, -5), "chest": (50, 12, 0), "head": (-40, -8, 0), "jaw": (30, 0, 0), "r_arm": (-62, 0, 4), "r_elbow": (-4, 0, 0), "l_arm": (36, 0, 24), "r_leg": (-52, 0, 0), "r_knee": (58, 0, 0), "l_leg": (14, 0, 0), "l_knee": (30, 0, 0)})
act(m, "pound", 2.2, STANCE, [
	(.4, "ease_out", S(**{"hips.position": (0, -2, 1), "chest": (22, 0, 0), "r_arm": (20, 0, -10)})),
	(.9, "ease_out", S(**{"chest": (-20, -10, 0), "head": (4, 8, 0), "jaw": (20, 0, 0), "r_arm": (-184, 0, -6), "r_elbow": (-22, 0, 0), "l_arm": (-60, 0, 20), "r_leg": (12, 0, 0), "l_leg": (-12, 0, 0)})),
	(1.1, "ease_in", DOWN), (1.6, "linear", {**DOWN, "chest": (46, 10, 0)})])

# Cambuk lurus: tiga akar ditarik ke belakang lalu disentak, kena 1,05 detik (tick 21)
act(m, "lash", 1.8, STANCE, [
	(.6, "ease_out", S(**{"chest": (-4, 40, 0), "head": (-4, -36, 0), "l_arm": (60, 0, 26), "l_elbow": (-40, 0, 0), "r_arm": (-30, 0, -14), **lashes(50, 40), "r_leg": (-14, 0, 0), "l_leg": (16, 0, 0)})),
	(.92, "ease_in", S(**{"chest": (14, -10, 0), "head": (-10, 8, 0), "jaw": (20, 0, 0), "l_arm": (-120, 0, 6), "l_elbow": (-30, 0, 0), **lashes(30, 50)})),
	(1.05, "ease_out", S(**{"hips.position": (0, -4, -6), "chest": (34, -30, 0), "head": (-24, 28, 0), "jaw": (28, 0, 0), "l_arm": (-92, 0, 2), "l_elbow": (0, 0, 0), "r_arm": (24, 0, -18), **lashes(4, 2), "l_leg": (-36, 0, 0), "l_knee": (40, 0, 0), "r_leg": (18, 0, 0)})),
	(1.4, "ease_in_out", S(**{"hips.position": (0, -4, -6), "chest": (30, -26, 0), "head": (-22, 24, 0), "l_arm": (-70, 0, 4), "l_elbow": (0, 0, 0), **lashes(20, 24), "l_leg": (-36, 0, 0), "l_knee": (40, 0, 0), "r_leg": (18, 0, 0)}))])

# Akar menjalar: kedua lengan ditancapkan (0,6 detik), akar meletus tiga kali sampai 2,6 detik
PLANT = S(**{"hips.position": (0, -9, -2), "chest": (52, 0, 0), "head": (-46, 0, 0), "jaw": (16, 0, 0), "r_arm": (-56, 0, 6), "r_elbow": (-2, 0, 0), "l_arm": (-50, 0, -4), "l_elbow": (0, 0, 0), **lashes(2, 0), "r_leg": (-58, 0, 0), "r_knee": (72, 0, 0), "l_leg": (-46, 0, 0), "l_knee": (72, 0, 0)})
act(m, "sprout", 3.1, STANCE, [
	(.4, "ease_out", S(**{"chest": (-12, 0, 0), "head": (2, 0, 0), "r_arm": (-130, 0, -12), "l_arm": (-130, 0, 12)})),
	(.6, "ease_in", PLANT), *[(round(.6 + .33 * i, 2), "ease_in_out", {**PLANT, "chest": (52 - 7 * (i % 2), 0, 3 * (-1) ** i), "jaw": (16 + 14 * (i % 2), 0, 0)}) for i in range(1, 7)]])

# Lempar batu: gada diseret mengeruk lantai, dilepas di 1,2 detik (tick 24)
act(m, "hurl", 2.1, STANCE, [
	(.5, "ease_out", S(**{"hips.position": (0, -5, 3), "chest": (34, -34, 0), "head": (-26, 30, 0), "r_arm": (34, 0, -12), "r_elbow": (0, 0, 0), "l_arm": (-60, 0, 12), "r_leg": (18, 0, 0), "l_leg": (-24, 0, 0)})),
	(.95, "ease_in_out", S(**{"chest": (-18, -30, 0), "head": (6, 26, 0), "jaw": (22, 0, 0), "r_arm": (-200, 0, -16), "r_elbow": (-40, 0, 0), "l_arm": (-80, 0, 10), "r_leg": (18, 0, 0), "l_leg": (-20, 0, 0)})),
	(1.2, "ease_in", S(**{"hips.position": (0, -3, -5), "chest": (30, 26, 0), "head": (-20, -22, 0), "jaw": (30, 0, 0), "r_arm": (-104, 0, 0), "r_elbow": (-4, 0, 0), "l_arm": (30, 0, 18), "r_leg": (-30, 0, 0), "r_knee": (30, 0, 0), "l_leg": (22, 0, 0)})),
	(1.5, "ease_out", S(**{"hips.position": (0, -4, -5), "chest": (42, 34, 0), "head": (-30, -30, 0), "r_arm": (-50, 0, 6), "l_arm": (30, 0, 18), "r_leg": (-30, 0, 0), "r_knee": (30, 0, 0), "l_leg": (22, 0, 0)}))])

# Kurungan: kedua lengan membuka lalu mengatup di 2 detik (tick 40)
act(m, "cage", 2.7, STANCE, [
	(.6, "ease_out", S(**{"chest": (-14, 0, 0), "head": (0, 0, 0), "jaw": (24, 0, 0), "r_arm": (-70, 0, -70), "r_elbow": (-10, 0, 0), "l_arm": (-70, 0, 70), "l_elbow": (-10, 0, 0), **lashes(-10, -14)})),
	(1.75, "linear", S(**{"chest": (-20, 0, 0), "head": (4, 0, 0), "jaw": (30, 0, 0), "r_arm": (-84, 0, -58), "r_elbow": (-16, 0, 0), "l_arm": (-84, 0, 58), "l_elbow": (-16, 0, 0), **lashes(-20, -24)})),
	(2, "ease_in", S(**{"hips.position": (0, -4, -3), "chest": (32, 0, 0), "head": (-24, 0, 0), "jaw": (6, 0, 0), "r_arm": (-88, 0, 24), "r_elbow": (-26, 0, 0), "l_arm": (-88, 0, -24), "l_elbow": (-26, 0, 0), **lashes(10, 20)})),
	(2.3, "linear", S(**{"hips.position": (0, -4, -3), "chest": (30, 0, 0), "head": (-22, 0, 0), "r_arm": (-84, 0, 22), "r_elbow": (-26, 0, 0), "l_arm": (-84, 0, -22), "l_elbow": (-26, 0, 0)}))])

# Jantung terbuka: berlutut, rusuk membuka dari 0,8 sampai 5 detik; di situlah ia bisa dilukai paling dalam
OPEN = S(**{"hips.position": (0, -9, 2), "chest": (-10, 0, 0), "head": (10, 0, 0), "jaw": (10, 0, 0), "r_rib": (0, -96, 0), "l_rib": (0, 96, 0), "r_arm": (-8, 0, -34), "r_elbow": (0, 0, 20), "l_arm": (-4, 0, 34), "l_elbow": (-10, 0, 0), "r_leg": (-60, 0, 0), "r_knee": (82, 0, 0), "l_leg": (-52, 0, 0), "l_knee": (78, 0, 0), "heart.position": (0, 0, -3)})
act(m, "heart", 5.6, STANCE, [
	(.4, "ease_out", {**OPEN, "chest": (24, 0, 0), "r_rib": (0, 0, 0), "l_rib": (0, 0, 0), "heart.position": (0, 0, 0)}),
	*[(round(.8 + .5 * i, 2), "ease_in_out", {**OPEN, "heart.position": (0, 0, -3 - 1.5 * (i % 2)), "chest": (-10 - 3 * (i % 2), 0, 0)}) for i in range(9)],
	(5.2, "ease_in", {**OPEN, "chest": (16, 0, 0), "r_rib": (0, 0, 0), "l_rib": (0, 0, 0), "heart.position": (0, 0, 0)})])

# Terhuyung: jantungnya dipukul terlalu keras
act(m, "stagger", 3, STANCE, [
	(.25, "ease_out", S(**{"chest": (-30, 14, 8), "head": (26, 20, 10), "jaw": (36, 0, 0), "r_arm": (30, 0, -40), "l_arm": (20, 0, 50), "r_rib": (0, -70, 0), "l_rib": (0, 80, 0)})),
	(.8, "ease_in", {**OPEN, "hips.position": (0, -12, 0), "chest": (40, 10, 6), "head": (24, 0, 14), "jaw": (30, 0, 0)}),
	(2.4, "linear", {**OPEN, "hips.position": (0, -12, 0), "chest": (44, 10, 6), "head": (28, 0, 14), "jaw": (24, 0, 0)})])

# Raungan pergantian fase, terbuka di 0,65 detik (tick 13)
act(m, "roar", 2, STANCE, [
	(.4, "ease_in", S(**{"hips.position": (0, -6, 0), "chest": (40, 0, 0), "head": (10, 0, 0), "r_arm": (-30, 0, 16), "l_arm": (-30, 0, -10), "r_leg": (-40, 0, 0), "r_knee": (54, 0, 0), "l_leg": (-34, 0, 0), "l_knee": (54, 0, 0)})),
	(.65, "ease_out", S(**{"chest": (-26, 0, 0), "head": (-10, 0, 0), "jaw": (44, 0, 0), "r_arm": (-30, 0, -74), "l_arm": (-30, 0, 74), "r_rib": (0, -50, 0), "l_rib": (0, 50, 0), **lashes(-30, -20)})),
	(1.5, "linear", S(**{"chest": (-28, 0, 3), "head": (-12, 6, 0), "jaw": (40, 0, 0), "r_arm": (-36, 0, -78), "l_arm": (-36, 0, 78), "r_rib": (0, -54, 0), "l_rib": (0, 54, 0), **lashes(-36, -30)}))])

# Bangkit dari tumpukan akar di atas lubang turun
under = {**PLANT, "hips.position": (0, -62, 0), "chest": (70, 0, 0), "head": (20, 0, 0)}
m.motion("emerge", 3, frames(STANCE, [(0, "linear", under), (.4, "ease_out", {**under, "hips.position": (0, -58, 0), "r_arm": (-150, 0, 0)}), (.9, "ease_in", {**under, "hips.position": (0, -50, 0), "r_arm": (-92, 0, 0)}),
	(1.7, "ease_out", {**PLANT, "hips.position": (0, -14, 0)}), (2.2, "ease_out", S(**{"chest": (-24, 0, 0), "head": (-8, 0, 0), "jaw": (44, 0, 0), "r_arm": (-20, 0, -60), "l_arm": (-20, 0, 60)})), (3, "ease_in_out", STANCE)]), "once")

# Mati: jantung padam, lutut roboh, badannya ambruk ke depan
m.motion("death", 2.4, frames(STANCE, [(0, "ease_out", STANCE), (.4, "ease_in", S(**{"chest": (-34, 0, 6), "head": (20, 0, 10), "jaw": (44, 0, 0), "r_arm": (0, 0, -60), "l_arm": (0, 0, 60), "r_rib": (0, -110, 0), "l_rib": (0, 110, 0)})),
	(1.1, "ease_in", {**OPEN, "hips.position": (0, -14, 0), "chest": (20, 0, 8), "head": (24, 0, 12)}),
	(1.7, "ease_out", {**OPEN, "hips.position": (0, -18, -6), "chest": (76, 8, 6), "head": (-20, 20, 10), "r_arm": (-70, 0, -30), "l_arm": (-70, 0, 30)}),
	(2.4, "linear", {**OPEN, "hips.position": (0, -20, -6), "chest": (80, 8, 6), "head": (-16, 24, 14), "r_arm": (-74, 0, -30), "l_arm": (-74, 0, 30)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 215 and b > r + 20)
