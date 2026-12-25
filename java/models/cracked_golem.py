"""Golem Retak, bos kecil lantai 30 dungeon Hydra. Acuan nyata: nodul septaria, bola batu lumpur kelabu yang retak dari dalam lalu terisi kalsit kuning.

Siluet: bongkahan-bongkahan yang nyaris tidak menyatu, lengan bawah raksasa, kepala kecil terbenam di antara bahu. Tiap bongkahan punya inti menyala dan kulit yang terbelah, jadi cahayanya keluar dari sela retakan sungguhan. Detik kena harus sama dengan tick di com.mineadd.entity.boss.CrackedGolem."""
from gerak import frames, hold, sway
from monster import act, art, flesh, front, glow, rock
from ashfox import Model

m = Model("cracked_golem", {
	"ink": "(#17141d, #241f2b, #343040)", "black": "#17110e",
	"stone": "(#57534f, #8d877d, #c2bba9)",
	"dark": "(#36302d, #5d544c, #8a7d6d)",
	"brown": "(#2b1a10, #54351f, #855a35)",
	"calcite": "(#d98a1a, #ffc83d, #fff3b0)",
	"eye": "#ffe27a",
}, {
	"stone": rock("stone", "dark", .2), "dark": rock("dark", "brown", .2), "brown": flesh("brown"), "calcite": glow("calcite"),
}, [art("wajah", [
	"............",
	"bbbb....bbbb",
	"beeeb..beeeb",
	".bbeb..bebb.",
	"...bb..bb...",
	".....bb.....",
	"..b..bb..b..",
	"...bb..bb..."], {"b": "black", "e": "eye"})])

m.joint("root", (0, 0, 0))
m.joint("ball", (0, 36, 0), "root")
m.joint("hips", (0, 26, 0), "ball", "role = hips;")
m.joint("chest", (0, 32, 0), "hips")
m.joint("core", (0, 43, 0), "chest")
m.joint("plate_f", (0, 43, -8), "chest")
m.joint("plate_b", (0, 45, 8), "chest")
m.joint("head", (0, 54, -8), "chest", "role = head;")
m.joint("jaw", (0, 52, -11), "head")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (20 * x, 52, 0), "chest")
	m.joint(s + "_elbow", (27 * x, 35, 0), s + "_arm")
	m.joint(s + "_leg", (9 * x, 26, 0), "hips")
	m.joint(s + "_knee", (10 * x, 13, 0), s + "_leg")


def cracked(put, bone, at, size, low=.45, side=.55, skin=("stone", "stone", "dark"), rim=1):
	"""Bongkahan: inti kalsit menyala di dalam, kulitnya tiga lempeng dengan celah satu piksel."""
	(x, y, z), (w, h, d) = at, size
	put(bone, (x + rim, y + rim, z + rim), (w - 2 * rim, h - 2 * rim, d - 2 * rim), "calcite")
	below, left = round(h * low), round(w * side)
	put(bone, (x, y, z), (w, below, d), skin[2])
	put(bone, (x - .5, y + below + 1, z - .5), (left, h - below - 1, d + 1), skin[0])
	put(bone, (x + left + .7, y + below + 1.3, z + .5), (w - left - 1, h - below - 1, d - 1), skin[1])


# Kaki: tungkai pendek dengan telapak lebar
cracked(m.cube, "hips", (-10, 21, -7), (20, 9, 14), .4, .4)
cracked(m.limb, "leg", (4, 12, -6), (12, 12, 12), .4, .6)
cracked(m.limb, "knee", (3, 0, -9), (15, 11, 17), .4, .45)
m.limb("knee", (6, 8, -11), (8, 6, 3), "stone", (12, 0, 0))
m.limb("knee", (4, 0, -11), (5, 5, 3), "brown")
m.limb("knee", (11, 0, -11), (6, 4, 3), "dark")

# Pinggang tinggal inti, badan atas jauh lebih lebar
m.cube("chest", (-6, 28, -5), (12, 6, 10), "calcite")
m.cube("chest", (-8, 30, 3), (5, 5, 5), "brown", (0, 0, 14))
m.cube("chest", (4, 29, -7), (5, 5, 5), "brown", (0, 0, -18))
m.cube("core", (-9, 35, -6), (18, 18, 12), "calcite")
m.cube("core", (-6, 38, -7), (12, 12, 14), "calcite", (0, 0, 45))
for x, y, h, lean in ((-12, 36, 16, 6), (9.4, 35, 17, -5)):
	m.cube("chest", (x, y, -4), (3, h, 8), "brown", (0, 0, lean))
# Dada depan: lempeng besar bersudut
m.cube("plate_f", (-17, 45, -13), (16, 11, 8), "stone", (0, 0, 4))
m.cube("plate_f", (1, 46, -13.4), (17, 10, 8), "stone", (0, 0, -5))
m.cube("plate_f", (-13, 35, -12), (10, 9, 7), "dark", (0, 0, 8))
m.cube("plate_f", (-2, 34, -12.6), (8, 10, 7), "stone", (0, 0, -4))
m.cube("plate_f", (7, 35, -11.6), (7, 9, 6), "dark", (0, 0, -12))
m.cube("plate_f", (-15, 37, -7), (28, 16, 2), "calcite")
# Punggung: bukit batu dengan kalsit yang menembus keluar
m.cube("plate_b", (-17, 44, 5), (15, 14, 10), "dark", (0, 0, 3))
m.cube("plate_b", (0, 45, 5), (17, 13, 11), "stone", (0, 0, -4))
m.cube("plate_b", (-12, 33, 5), (24, 10, 8), "dark")
m.cube("plate_b", (-13, 57, -3), (12, 7, 14), "stone", (0, 0, 9))
m.cube("plate_b", (1, 57, -2), (13, 8, 14), "stone", (0, 0, -7))
m.cube("plate_b", (-13, 36, 4), (26, 20, 2), "calcite")
for x, y, z, w, h, back, lean in ((-3, 60, 6, 5, 16, -28, 4), (4, 60, 9, 4, 12, -36, -22), (-9, 60, 9, 4, 11, -34, 24), (-2, 46, 14, 4, 11, -70, 0), (8, 49, 13, 3, 8, -64, -20)):
	m.cube("plate_b", (x, y, z), (w, h, w), "calcite", (back, 0, lean))

# Kepala: batu kecil terbenam, alis berat, mata menyala
m.cube("head", (-5, 51, -16), (10, 11, 10), "calcite")
m.cube("head", (-6, 52, -18), (12, 8, 11), "dark", chart=front("wajah"))
m.cube("head", (-7, 60, -19), (6, 4, 12), "stone", (0, 0, 7))
m.cube("head", (.4, 60, -19.4), (7, 4, 12), "stone", (0, 0, -5))
m.cube("head", (-1, 63, -14), (3, 6, 3), "calcite", (-20, 0, 8))
m.cube("jaw", (-5, 47, -17), (10, 4, 9), "stone")
m.cube("jaw", (-6, 48, -18), (3, 4, 3), "brown")
m.cube("jaw", (3, 48, -18), (3, 4, 3), "brown")

# Lengan: bahu bundar, lengan atas tinggal inti, lengan bawah raksasa
cracked(m.limb, "arm", (17, 44, -9), (17, 17, 18), .4, .5)
m.limb("arm", (20, 58, -5), (10, 5, 11), "stone", (0, 0, -10))
m.limb("arm", (28, 58, 0), (3, 9, 3), "calcite", (-14, 0, -30))
m.limb("arm", (23, 35, -4), (8, 11, 8), "calcite")
m.limb("arm", (22, 37, -5), (5, 6, 10), "brown", (0, 0, 10))
cracked(m.limb, "elbow", (18, 18, -9), (18, 16, 18), .5, .4)
cracked(m.limb, "elbow", (17, 4, -11), (20, 13, 21), .5, .6, ("dark", "stone", "stone"))
m.limb("elbow", (36, 14, -4), (3, 15, 9), "stone", (0, 0, 8))
m.limb("elbow", (37, 25, -2), (3, 9, 3), "calcite", (0, 0, 36))
for z in (-9, -2, 5):
	m.limb("elbow", (18, 2, z), (17, 4, 5), "brown")

# ---- Gerakan ----
STANCE = {"chest": (12, 0, 0), "head": (-10, 0, 0), "r_arm": (-10, 0, -5), "l_arm": (-10, 0, 5), "r_elbow": (-8, 0, 3), "l_elbow": (-8, 0, -3)}
S = lambda **more: {**STANCE, **more}
B = lambda r, l=None, elbow=None: {"r_arm": r, "l_arm": l or (r[0], -r[1], -r[2]), **({"r_elbow": elbow, "l_elbow": (elbow[0], -elbow[1], -elbow[2])} if elbow else {})}
still = {b: hold(v) for b, v in STANCE.items()}
pulse = lambda s, phase=0: sway(s, (0, 0, 0), (0, .6, 0), phase)
m.motion("idle", 4, {**still, "chest": sway(4, STANCE["chest"], (2, 0, 1)), "head": sway(4, STANCE["head"], (2, 8, 1), .1), "jaw": sway(4, (3, 0, 0), (3, 0, 0), .3),
	"r_arm": sway(4, STANCE["r_arm"], (3, 0, 1), .1), "l_arm": sway(4, STANCE["l_arm"], (3, 0, -1), .2), "core.position": pulse(4), "plate_f.position": sway(4, (0, 0, -.4), (0, .3, .4), .2), "plate_b.position": sway(4, (0, 0, .4), (0, .4, .4), .5),
	"r_arm.position": sway(4, (.4, 0, 0), (.5, .5, 0), .3), "l_arm.position": sway(4, (-.4, 0, 0), (-.5, .5, 0), .6)})
W = 1.7
half = sway(W / 2, (0, -.6, 0), (0, 1.1, 0))
m.motion("walk", W, {**still, "root.position": half[:-1] + [(round(W / 2 + t, 3), v, c) for t, v, c in half], "hips": sway(W, (0, 0, 0), (0, -7, 5)), "chest": sway(W, (18, 0, 0), (0, 10, -4)), "head": sway(W, (-15, 0, 0), (0, -8, 3)),
	"r_leg": sway(W, (0, 0, 0), (-24, 0, 0)), "l_leg": sway(W, (0, 0, 0), (24, 0, 0)), "r_knee": sway(W, (12, 0, 0), (12, 0, 0), .72), "l_knee": sway(W, (12, 0, 0), (12, 0, 0), .22),
	"r_arm": sway(W, STANCE["r_arm"], (18, 0, 0)), "l_arm": sway(W, STANCE["l_arm"], (-18, 0, 0)), "core.position": pulse(W)})
KNEEL = {"r_leg": (-34, 0, 0), "r_knee": (40, 0, 0), "l_leg": (14, 0, 0), "l_knee": (16, 0, 0)}
SQUAT = {"r_leg": (-44, 0, -6), "r_knee": (56, 0, 0), "l_leg": (-44, 0, 6), "l_knee": (56, 0, 0), "hips.position": (0, -7, 0)}

# Hook satu tangan: kena 0,75 detik (tick 15)
act(m, "attack", 1.5, STANCE, [
	(.45, "ease_out", S(**{"chest": (4, -36, 0), "head": (-6, 32, 0), "r_arm": (-20, -30, -56), "r_elbow": (-40, 0, 0), "l_arm": (-30, 0, 12), "l_leg": (-14, 0, 0), "r_leg": (12, 0, 0)})),
	(.75, "ease_in", S(**{"hips.position": (0, -3, -5), "chest": (20, 34, 0), "head": (-14, -28, 0), "jaw": (20, 0, 0), "r_arm": (-78, 30, -10), "r_elbow": (-20, 0, 0), "l_arm": (20, 0, 14), **KNEEL})),
	(1, "linear", S(**{"hips.position": (0, -3, -5), "chest": (22, 42, 0), "head": (-14, -34, 0), "r_arm": (-70, 40, -6), "r_elbow": (-24, 0, 0), "l_arm": (20, 0, 14), **KNEEL}))])

# Remuk: kedua tinju di atas kepala, jatuh 1,2 detik (tick 24)
SLAM = S(**{**B((-66, 0, 8), elbow=(-6, 0, 0)), **SQUAT, "chest": (50, 0, 0), "head": (-40, 0, 0), "jaw": (24, 0, 0), "hips.position": (0, -8, -4)})
act(m, "crush", 2.3, STANCE, [(.5, "ease_out", S(**{**B((-80, 0, -16), elbow=(-50, 0, 0)), "chest": (0, 0, 0)})), (1, "ease_out", S(**{**B((-172, 0, 10), elbow=(-24, 0, 0)), "chest": (-20, 0, 0), "head": (6, 0, 0), "jaw": (16, 0, 0), "root.position": (0, 2, 0)})),
	(1.2, "ease_in", SLAM), (1.7, "linear", {**SLAM, "chest": (46, 0, 0)})])

# Retakan: satu kaki dihentakkan 1 detik (tick 20)
STOMP = S(**{"chest": (26, 0, 4), "head": (-20, 0, 0), "jaw": (26, 0, 0), **B((-20, 0, -44), elbow=(-30, 0, 0)), "hips.position": (0, -4, -3), "r_leg": (-30, 0, 0), "r_knee": (32, 0, 0), "l_leg": (8, 0, 0), "l_knee": (10, 0, 0)})
act(m, "fissure", 2, STANCE, [(.7, "ease_out", S(**{"chest": (-10, 10, -10), "head": (2, -8, 6), **B((-30, 0, -30), elbow=(-40, 0, 0)), "hips": (0, 0, -8), "r_leg": (-96, 0, 0), "r_knee": (70, 0, 0)})), (.85, "linear", S(**{"chest": (-14, 10, -10), "head": (4, -8, 6), **B((-30, 0, -34), elbow=(-40, 0, 0)), "hips": (0, 0, -8), "r_leg": (-104, 0, 0), "r_knee": (74, 0, 0)})),
	(1, "ease_in", STOMP), (1.5, "linear", STOMP)])

# Gelinding: menggulung 0,8 detik, melaju dari 1 sampai 2,2 detik (tick 20 sampai 44)
TUCK = {**S(**{**B((-30, 0, 0), elbow=(-140, 0, 0)), "chest": (56, 0, 0), "head": (40, 0, 0), "r_leg": (-108, 0, 0), "l_leg": (-108, 0, 0), "r_knee": (120, 0, 0), "l_knee": (120, 0, 0)}), "hips": (20, 0, 0), "hips.position": (0, 2, 16), "ball.position": (0, -8, 0)}
spin = [(1 + .1 * i, 90 * i) for i in range(1, 13)]
roll = frames(STANCE, [(0, "ease_out", {}), (.6, "ease_in_out", TUCK), (1, "linear", {**TUCK, "ball": (0, 0, 0)}), *[(round(t, 2), "linear", {**TUCK, "ball": (a, 0, 0)}) for t, a in spin], (2.21, "ease_out", {**TUCK, "ball": (0, 0, 0)}), (2.5, "ease_out", S(**{**SQUAT, "chest": (30, 0, 0), **B((-30, 0, -40))})), (3, "linear", {})])
m.motion("roll", 3, roll, "once")

# Tinju lepas: kanan ditembakkan 1,1 detik (tick 22), kiri 1,6 detik (tick 32), keduanya kembali di 2,7 detik
AIM = S(**{"chest": (0, 0, 0), "head": (0, 0, 0), "jaw": (16, 0, 0), **B((-86, 0, 6), elbow=(-6, 0, 0)), **{"l_leg": (-16, 0, 0), "r_leg": (14, 0, 0)}})
GONE = (0, -260, 0)
act(m, "fist", 3.2, STANCE, [(.6, "ease_out", S(**{"chest": (-6, 0, 0), "head": (4, 0, 0), **B((-50, 0, -20), elbow=(-70, 0, 0))})), (.95, "ease_in_out", {**AIM, "r_elbow.position": (0, 4, 0)}), (1.1, "ease_in", {**AIM, "chest": (6, 14, 0)}),
	(1.25, "linear", {**AIM, "chest": (2, 20, 0), "r_elbow.position": GONE}), (1.6, "ease_in", {**AIM, "chest": (6, -14, 0), "r_elbow.position": GONE}), (1.75, "linear", {**AIM, "chest": (2, -20, 0), "r_elbow.position": GONE, "l_elbow.position": GONE}),
	(2.3, "linear", {**AIM, "r_elbow.position": GONE, "l_elbow.position": GONE}), (2.7, "ease_out", {**AIM, "chest": (-14, 0, 0)}), (2.85, "linear", {**AIM, "chest": (-6, 0, 0)})])

# Langit runtuh: meninju langit-langit, bergetar dari 0,9 sampai 3,6 detik
PUNCH = S(**{**B((-176, 0, 14), elbow=(0, 0, 0)), "chest": (-16, 0, 0), "head": (-16, 0, 0), "jaw": (30, 0, 0)})
act(m, "rain", 4.2, STANCE, [(.5, "ease_out", S(**{**SQUAT, **B((-30, 0, -10), elbow=(-90, 0, 0)), "chest": (30, 0, 0)})), (.9, "ease_in", {**PUNCH, "root.position": (0, 3, 0)}), *[(round(.9 + .3 * i, 2), "ease_in_out", {**PUNCH, "chest": (-16 + 6 * (i % 2), 0, 4 * (-1) ** i), "root.position": (0, 3 * ((i + 1) % 2), 0)}) for i in range(1, 10)]])

# Pecah: badannya terbuka dari 0,8 sampai 3,4 detik dan intinya telanjang, lalu semua bongkahan menghantam kembali di 3,6 detik (tick 72)
def burst(k, turn=0):
	return S(**{"chest": (0, turn, 0), "head": (-10, 0, 0), "head.position": (0, 14 * k, -8 * k), "plate_f.position": (0, 2 * k, -24 * k), "plate_b.position": (0, 10 * k, 24 * k), "plate_f": (-16 * k, 0, 8 * k), "plate_b": (14 * k, 0, -8 * k),
		**B((-14, 0, -50 * k)), "r_arm.position": (20 * k, 8 * k, 0), "l_arm.position": (-20 * k, 8 * k, 0), "r_elbow.position": (8 * k, -10 * k, 0), "l_elbow.position": (-8 * k, -10 * k, 0), "root.position": (0, 8 * k, 0), "r_leg.position": (6 * k, -4 * k, 0), "l_leg.position": (-6 * k, -4 * k, 0), "core.position": (0, 2 * k, 0)})
act(m, "shatter", 4.4, STANCE, [(.5, "ease_in", S(**{**SQUAT, **B((-70, 40, 0), elbow=(-60, 0, 0)), "chest": (40, 0, 0), "head": (20, 0, 0)})), (.8, "ease_out", burst(1)), *[(round(.8 + .43 * i, 2), "linear", burst(1 + .12 * (i % 2), 14 * (-1) ** i)) for i in range(1, 6)], (3.4, "ease_in_out", burst(1.35)),
	(3.6, "ease_in", {**SLAM, "chest": (30, 0, 0)}), (4, "linear", {**SLAM, "chest": (26, 0, 0)})])

# Terhuyung: menabrak dinding atau intinya dipukul terlalu keras
DOWN = S(**{**SQUAT, "hips.position": (0, -12, 4), "r_leg": (-70, 0, -14), "l_leg": (-70, 0, 14), "r_knee": (70, 0, 0), "l_knee": (70, 0, 0), "chest": (26, 0, 10), "head": (20, 0, 14), "jaw": (24, 0, 0), **B((-20, 0, -26), elbow=(-14, 0, 0)), "plate_f.position": (0, -2, -8), "plate_f": (-20, 0, 6)})
act(m, "stagger", 3, STANCE, [(.25, "ease_out", S(**{"chest": (-30, 0, -8), "head": (24, 0, -10), "jaw": (30, 0, 0), **B((20, 0, -50)), "plate_f.position": (0, 2, -12), "hips.position": (0, 0, 6)})), (.8, "ease_in", DOWN), (1.6, "ease_in_out", {**DOWN, "chest": (30, 0, 6), "head": (26, 0, 6)}), (2.4, "linear", DOWN)])
# Raungan pergantian fase, terbuka 0,65 detik (tick 13)
OPEN = S(**{"chest": (-24, 0, 0), "head": (-8, 0, 0), "jaw": (40, 0, 0), **B((-30, 0, -70), elbow=(-30, 0, 0)), "plate_f.position": (0, 0, -5), "plate_b.position": (0, 3, 5), "r_arm.position": (5, 2, 0), "l_arm.position": (-5, 2, 0)})
act(m, "roar", 2, STANCE, [(.4, "ease_in", S(**{**SQUAT, "chest": (44, 0, 0), "head": (10, 0, 0), **B((-50, 20, 0), elbow=(-50, 0, 0))})), (.65, "ease_out", OPEN), (1.5, "linear", {**OPEN, "chest": (-28, 0, 3), "head": (-10, 6, 0)})])
# Kemunculan: bongkahannya berserakan di bawah lantai, lalu naik dan menyatu
HEAP = {**burst(1.6), "root.position": (0, -86, 0), "chest": (60, 0, 20)}
m.motion("emerge", 3, frames(STANCE, [(0, "linear", HEAP), (.7, "ease_in", {**HEAP, "root.position": (0, -70, 0)}), (1, "ease_out", {**burst(1.7), "root.position": (0, 10, 0)}), (1.5, "ease_in_out", burst(1.2, 20)), (1.8, "ease_in", {**SLAM, "chest": (20, 0, 0)}), (2.2, "ease_out", OPEN), (2.6, "linear", OPEN), (3, "ease_in_out", STANCE)]), "once")
# Mati: intinya padam dan badannya jatuh menjadi tumpukan batu
PILE = {"root.position": (0, 0, 0), "hips.position": (0, -18, 0), "chest.position": (0, -10, 0), "chest": (10, 0, 6), "head": (30, 20, 30), "head.position": (4, -26, -18), "plate_f": (70, 0, 14), "plate_f.position": (-4, -18, -18), "plate_b": (-60, 0, -10), "plate_b.position": (2, -14, 14),
	"r_arm": (0, 0, -70), "l_arm": (30, 0, 60), "r_arm.position": (10, -24, 6), "l_arm.position": (-10, -24, -4), "r_elbow": (10, 0, 60), "l_elbow": (0, 0, -50), "r_elbow.position": (0, -4, 0), "r_leg": (-70, 0, -30), "l_leg": (-60, 0, 40), "r_knee": (70, 0, 0), "l_knee": (60, 0, 0), "core.position": (0, -10, 0)}
m.motion("death", 2.4, frames(STANCE, [(0, "ease_out", STANCE), (.3, "ease_out", OPEN), (.7, "linear", {**OPEN, "chest": (-28, 0, 6), "root.position": (1, 0, 0)}), (.9, "ease_in", burst(.6)), (1.4, "ease_in", PILE), (1.55, "ease_out", {**PILE, "root.position": (0, 1.5, 0)}), (1.7, "ease_in", PILE), (2.4, "linear", PILE)]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 200 and g > 125 and r - b > 60)
