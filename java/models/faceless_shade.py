"""Bayangan Tanpa Wajah, bos kecil lantai 90 dungeon Hydra. Acuan nyata: gerhana matahari total, piringan hitam dengan korona yang memancar tidak sama panjang.

Siluet: kepala berupa piringan hitam bermahkota cahaya, jubah berlapis yang robek dan melayang tanpa kaki, dua tangan raksasa yang lepas dari badan, satu bilah sabit. Detik kena harus sama dengan tick di com.mineadd.entity.boss.FacelessShade."""
from ashfox import Model
from gerak import frames, hold, sway
from monster import act, bone, cloth, flesh, glow

m = Model("faceless_shade", {
	"ink": "(#0d0a16, #1a1428, #281f3c)",
	"void": "(#05040a, #0b0914, #14101f)",
	"robe": "(#2c2350, #493c7c, #7363ac)",
	"inner": "(#1a1432, #2c234e, #42366c)",
	"pale": "(#7e7a9c, #b6b2d0, #ebe8fa)",
	"halo": "(#28c8b4, #6ef0dc, #dcfff8)",
}, {
	"void": "fill = void;", "robe": cloth("robe", "halo"), "inner": cloth("inner"), "plain": flesh("robe"), "pale": bone("pale"), "halo": glow("halo"),
})

m.joint("root", (0, 0, 0))
m.joint("hips", (0, 18, 0), "root", "role = hips;")
m.joint("chest", (0, 22, 0), "hips")
m.joint("head", (0, 37, -1), "chest", "role = head;")
m.joint("ring", (0, 44, 1), "head")
m.joint("tail_f", (0, 18, -4), "hips")
m.joint("tail_b", (0, 18, 4), "hips")
m.joint("tail_b2", (0, 7, 5), "tail_b")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_sleeve", (7 * x, 34, 0), "chest")
	m.joint(s + "_cuff", (10 * x, 25, 0), s + "_sleeve")
	m.joint(s + "_hand", (17 * x, 22, -8), "chest")
	m.joint(s + "_grip", (17 * x, 16, -11), s + "_hand")
	m.joint(s + "_thumb", (12 * x, 20, -9), s + "_hand")
m.joint("sickle", (17, 17, -11), "r_hand")

# Jubah: badan sempit, kerah tinggi, ujung bawahnya robek bertingkat
m.cube("chest", (-5, 21, -3.6), (10, 13, 7), "plain")
m.cube("chest", (-7, 32, -4.6), (14, 4, 9), "robe")
m.cube("chest", (-2, 22, -4.4), (4, 11, 2), "inner")
m.cube("chest", (-1, 26, -5), (2, 4, 1), "halo", (0, 0, 45))
m.cube("chest", (-7, 35, 2), (14, 7, 2), "robe", (-12, 0, 0))
m.cube("chest", (4.6, 34, -4), (2, 6, 7), "robe", (0, 0, 14), mirror=True)
m.cube("hips", (-6, 14, -4.4), (12, 8, 9), "robe")
m.cube("hips", (-6.6, 19, -5), (13, 2, 10), "pale")
for x, w, h in ((-7, 4, 11), (-2.5, 5, 15), (3, 4, 9)):
	m.cube("tail_f", (x, 17 - h, -5.4), (w, h, 1), "robe")
for x, w, h in ((-8, 5, 9), (-2.6, 5, 11), (3, 5, 10)):
	m.cube("tail_b", (x, 17 - h, 4.6), (w, h, 1), "robe")
for x, w, h in ((-7, 3, 5), (-2, 4, 6), (4, 3, 4)):
	m.cube("tail_b2", (x, 8 - h, 5), (w, h, 1), "inner")
for z, h in ((-3.4, 10), (.8, 13)):
	m.cube("hips", (6, 16 - h, z), (1, h, 4), "robe", (0, 0, 8), mirror=True)
m.cube("hips", (-3, 5, -2), (6, 10, 4), "inner")
m.cube("hips", (-1.5, 0, -1), (3, 6, 2), "void")

# Kepala: piringan hitam segi delapan, korona di belakangnya
m.cube("chest", (-1.5, 35, -1), (3, 3, 3), "void")
m.cube("head", (-6, 38, -3), (12, 12, 3), "void")
m.cube("head", (-6.4, 41, -3.4), (13, 6, 4), "void")
m.cube("head", (-3, 37.4, -3.6), (6, 13, 4), "void")
m.cube("ring", (-7, 37, .4), (14, 14, 1), "halo")
m.cube("ring", (-7, 37, 1), (14, 14, 1), "halo", (0, 0, 45))
for i, length in enumerate((11, 5, 8, 4, 9, 5, 12, 4, 7, 5, 9, 4)):
	m.cube("ring", (-1, 52, .7 + .1 * (i % 3)), (2, length, 1), "halo", (0, 0, 30 * i), (0, 44, 1))
m.cube("head", (2, 47.4, -4.2), (2, 2, 1), "halo", (0, 0, 45))

# Lengan baju kosong
m.limb("sleeve", (5.4, 24, -3), (5, 11, 6), "robe", (0, 0, 14))
m.limb("cuff", (7, 14, -4), (6, 12, 8), "robe")
m.limb("cuff", (8, 13.4, -3), (4, 2, 6), "void")

# Tangan raksasa yang melayang: telapak, empat jari, jempol
m.limb("hand", (12, 15, -11), (10, 9, 4), "pale")
m.limb("hand", (13, 23, -10.6), (8, 3, 3), "inner")
m.limb("hand", (15, 25, -10.2), (4, 3, 2), "halo")
for i, h in enumerate((8, 10, 9, 7)):
	x = 12 + 2.6 * i
	m.limb("grip", (x, 15.4 - h * .55, -11.4), (2, round(h * .55) + 1, 3), "pale", (0, 0, (i - 1.5) * 5))
	m.limb("grip", (x + (i - 1.5) * .5, 15 - h, -11), (2, round(h * .5), 2), "plain", (0, 0, (i - 1.5) * 7))
m.limb("thumb", (9.6, 14, -10.6), (3, 7, 3), "pale", (0, 0, -18))

# Bilah sabit digenggam tangan kanan
m.cube("sickle", (16, 0, -14), (2, 30, 2), "inner")
m.cube("sickle", (15.4, 27, -14.6), (3, 3, 3), "pale")
for x, y, l, w, r in ((14.6, 29, 9, 5, 30), (9.4, 35.6, 10, 5, 64), (1, 38.6, 10, 4, 92), (-7.6, 37, 9, 3, 118), (-14.6, 32, 7, 1, 140)):
	m.cube("sickle", (x, y, -13.5), (w, l, 1), "halo", (0, 0, r), (x + w / 2, y, -13))

# ---- Gerakan ----
STANCE = {"chest": (4, 0, 0), "head": (-4, 0, 0), "tail_f": (-6, 0, 0), "tail_b": (12, 0, 0), "tail_b2": (14, 0, 0), "r_sleeve": (6, 0, -6), "l_sleeve": (6, 0, 6), "r_hand": (-10, 0, -4), "l_hand": (-10, 0, 4), "r_grip": (-60, 0, 0), "l_grip": (-14, 0, 0), "root.position": (0, 4, 0)}
S = lambda **more: {**STANCE, **more}
still = {b: hold(v) for b, v in STANCE.items()}
swing = lambda s, b, amp, phase=0.0: sway(s, STANCE.get(b, (0, 0, 0)), amp, phase)
drift = lambda s: {**still, "root.position": swing(s, "root.position", (0, 1.4, 0)), "ring": sway(s, (0, 0, 0), (0, 0, 7)), "r_hand.position": sway(s, (0, 0, 0), (.6, 1.6, .5), .2), "l_hand.position": sway(s, (0, 0, 0), (.6, 1.8, .5), .55), "tail_f": swing(s, "tail_f", (6, 0, 2), .2), "tail_b": swing(s, "tail_b", (7, 0, 2), .4), "tail_b2": swing(s, "tail_b2", (12, 0, 3), .6), "r_cuff": sway(s, (0, 0, 0), (5, 0, 4), .3), "l_cuff": sway(s, (0, 0, 0), (5, 0, -4), .5)}
m.motion("idle", 4, {**drift(4), "head": swing(4, "head", (2, 5, 5), .1), "l_grip": swing(4, "l_grip", (14, 0, 0), .3)})
m.motion("walk", 2, {**drift(2), "chest": hold((18, 0, 0)), "head": sway(2, (-18, 0, 0), (0, 0, 4)), "tail_f": sway(2, (24, 0, 0), (6, 0, 0)), "tail_b": sway(2, (34, 0, 0), (8, 0, 0), .2), "r_sleeve": hold((30, 0, -8)), "l_sleeve": hold((30, 0, 8))})

H = lambda r, rp, l, lp: {"r_hand": r, "r_hand.position": rp, "l_hand": l, "l_hand.position": lp}
OPEN = {"l_grip": (0, 0, 0), "l_thumb": (0, 0, -20)}
FIST = {"l_grip": (-100, 0, 0), "r_grip": (-100, 0, 0), "l_thumb": (0, 0, 30)}
LIFT = S(**H((-60, -30, -50), (6, 18, 8), (-10, 0, 20), (-4, 4, 4)), chest=(-6, -26, 0), head=(-2, 22, 0))
CUT = S(**H((-70, 30, 60), (-18, -4, -16), (10, 0, 30), (-6, 4, 6)), chest=(16, 30, 0), head=(-10, -24, 0))
# Sabetan biasa: kena 0,6 detik (tick 12)
act(m, "attack", 1.2, STANCE, [(.4, "ease_out", LIFT), (.6, "ease_in", CUT), (.8, "linear", CUT)])
# Sabit dilempar 1 detik (tick 20), berbalik 1,6 detik, kembali ke tangan 2,5 detik (tick 50)
THROWN = S(**H((-80, 0, 20), (-8, 2, -18), (10, 0, 30), (-6, 4, 6)), chest=(14, 24, 0), head=(-10, -20, 0), **{"sickle.position": (0, -300, 0), "r_grip": (-6, 0, 0)})
WAIT = {**THROWN, **H((-70, 0, -20), (4, 6, -8), (10, 0, 20), (-4, 4, 4)), "chest": (0, 0, 0), "head": (0, 0, 0)}
act(m, "crescent", 3, STANCE, [(.75, "ease_out", LIFT), (1, "ease_in", {**CUT, "sickle.position": (0, 0, 0)}), (1.02, "linear", THROWN), (1.6, "ease_out", WAIT), (2.48, "linear", WAIT), (2.5, "linear", {**WAIT, "sickle.position": (0, 0, 0)}), (2.65, "ease_out", LIFT)])
# Cengkeraman: tangan kiri hilang ke bayangan 0,5 detik, menyergap 1,2 dan 1,9 detik (tick 24, 38), dua-duanya 2,8 detik (tick 56)
UNDER = (0, -260, 0)
act(m, "grasp", 3.6, STANCE, [(.35, "ease_out", S(**H((-10, 0, -4), (0, 0, 0), (-90, 0, 0), (0, 8, -10)), **OPEN)), (.5, "ease_in", S(**H((-10, 0, -4), (0, 0, 0), (-90, 0, 0), (0, -30, -10)))), (.52, "linear", S(**H((-10, 0, -4), (0, 0, 0), (0, 0, 0), UNDER), head=(-10, 0, 10))),
	(1.7, "linear", S(**H((-90, 0, 0), (0, 8, -8), (0, 0, 0), UNDER), head=(-10, 0, -10))), (1.85, "ease_in", S(**H((-90, 0, 0), (0, -30, -8), (0, 0, 0), UNDER))), (1.87, "linear", S(**H((0, 0, 0), UNDER, (0, 0, 0), UNDER), chest=(20, 0, 0), head=(-24, 0, 0))), (2.8, "linear", S(**H((0, 0, 0), UNDER, (0, 0, 0), UNDER), chest=(24, 0, 0), head=(-28, 0, 0))),
	(2.95, "linear", S(**H((0, 0, 0), UNDER, (0, 0, 0), UNDER))), (3, "linear", S(**H((-90, 0, 0), (0, -30, -8), (-90, 0, 0), (0, -30, -8)))), (3.3, "ease_out", S(**H((-60, 0, 0), (0, 8, 0), (-60, 0, 0), (0, 8, 0))))])
# Juring: kedua telapak menekan lantai 1,4 dan 2,3 detik (tick 28, 46)
UP = S(**H((-160, 0, -20), (4, 22, 0), (-160, 0, 20), (-4, 22, 0)), **OPEN, chest=(-12, 0, 0), head=(-6, 0, 0))
PRESS = S(**H((-90, 0, 0), (4, -16, -6), (-90, 0, 0), (-4, -16, -6)), **OPEN, chest=(26, 0, 0), head=(-20, 0, 0))
act(m, "sectors", 3, STANCE, [(.6, "ease_out", UP), (1.25, "linear", UP), (1.4, "ease_in", PRESS), (1.7, "ease_out", {**PRESS, "ring": (0, 0, 45)}), (2.15, "ease_out", {**UP, "ring": (0, 0, 45)}), (2.3, "ease_in", {**PRESS, "ring": (0, 0, 45)}), (2.6, "linear", {**PRESS, "ring": (0, 0, 45)})])
# Cermin: semua bayangan mengangkat sabit dan menebas ke tengah 2,2 detik (tick 44)
HIGH = S(**H((-150, 0, -10), (0, 20, 4), (-20, 0, 30), (-6, 6, 0)), chest=(-10, -14, 0), head=(0, 12, 0))
REAP = S(**H((-40, 0, 40), (-14, -8, -24), (20, 0, 40), (-6, 6, 8)), chest=(34, 20, 0), head=(-26, -16, 0), tail_b=(40, 0, 0))
act(m, "mirror", 3, STANCE, [(.4, "ease_out", S(**H((0, 0, 0), (-12, 4, 0), (0, 0, 0), (12, 4, 0)), head=(10, 0, 0))), (1.2, "ease_in_out", HIGH), (2, "linear", {**HIGH, "ring": (0, 0, 20)}), (2.2, "ease_in", REAP), (2.6, "linear", REAP)])
# Gema baru ada sejak tick 8, jadi tebasannya 0,4 detik lebih awal di hitungannya sendiri: 1,8 detik (tick 36)
act(m, "reap", 2.6, STANCE, [(.8, "ease_in_out", HIGH), (1.6, "linear", {**HIGH, "ring": (0, 0, 20)}), (1.8, "ease_in", REAP), (2.2, "linear", REAP)])
# Arak-arakan: bosnya memberi aba-aba 1,5 detik (tick 30)
POINT = S(**H((-10, 0, -10), (4, 0, 4), (-80, 0, 0), (6, 10, -14)), **OPEN, chest=(8, 14, 0), head=(-6, -10, 0))
act(m, "procession", 3.4, STANCE, [(1, "ease_out", S(**H((-10, 0, -10), (4, 0, 4), (-160, 0, 0), (0, 20, 0)), chest=(-8, 0, 0))), (1.4, "linear", S(**H((-10, 0, -10), (4, 0, 4), (-165, 0, 0), (0, 21, 0)), chest=(-10, 0, 0))), (1.5, "ease_in", POINT), (2.7, "linear", POINT)])
RUN = S(**H((-40, 0, -30), (6, 10, 8), (30, 0, 20), (-4, 2, 8)), chest=(40, 0, 0), head=(-36, 0, 0), tail_f=(50, 0, 0), tail_b=(60, 0, 0), tail_b2=(30, 0, 0), r_sleeve=(60, 0, 0), l_sleeve=(60, 0, 0))
m.motion("run", 3, frames(STANCE, [(0, "ease_out", STANCE), (.9, "ease_in_out", HIGH), (1.1, "ease_in", RUN), (1.7, "ease_in_out", {**RUN, "tail_b": (70, 0, 6)}), (3, "linear", RUN)]), "once")
# Tatapan: korona membuka dari 0,5 detik, menyala 2,6 detik (tick 52), lalu padam sampai 5 detik (tick 100)
STARE = S(**H((-20, 40, -40), (8, 10, 0), (-20, -40, 40), (-8, 10, 0)), **OPEN, chest=(-10, 0, 0), head=(6, 0, 0))
BLIND = S(**H((-30, 0, 30), (-6, -10, -4), (-30, 0, -30), (6, -10, -4)), chest=(30, 0, 0), head=(34, 0, 0), **{"root.position": (0, -1, 0)})
act(m, "gaze", 5.4, STANCE, [(.5, "ease_out", STARE), (1.5, "linear", {**STARE, "ring": (0, 0, 60), "head.position": (0, 3, 0)}), (2.45, "ease_in", {**STARE, "ring": (0, 0, 175), "head.position": (0, 6, 0)}), (2.6, "ease_out", {**STARE, "ring": (0, 0, 180), "head.position": (0, 6, -8), "chest": (6, 0, 0)}), (3, "ease_in_out", {**BLIND, "ring": (0, 0, 90)}), (4, "ease_in_out", {**BLIND, "chest": (34, 0, 3)}), (5, "linear", BLIND)])

SCREAM = S(**H((-60, 60, -60), (10, 14, 4), (-60, -60, 60), (-10, 14, 4)), **OPEN, chest=(-22, 0, 0), head=(-8, 0, 0), **{"head.position": (0, 5, 0)})
CURL = S(**H((-20, 0, 40), (-12, 6, 0), (-20, 0, -40), (12, 6, 0)), chest=(34, 0, 0), head=(30, 0, 0))
act(m, "roar", 2, STANCE, [(.4, "ease_in", CURL), (.65, "ease_out", SCREAM), (1.5, "linear", {**SCREAM, "ring": (0, 0, 60)})])
m.motion("emerge", 3, frames(STANCE, [(0, "linear", {**UP, "root.position": (0, -80, 0)}), (.4, "ease_out", {**UP, "root.position": (0, -70, 0)}), (1, "ease_in_out", {**PRESS, "root.position": (0, -40, 0)}), (1.8, "ease_out", {**CURL, "root.position": (0, 6, 0)}), (2.2, "ease_out", SCREAM), (2.6, "linear", SCREAM), (3, "ease_in_out", STANCE)]), "once")
act(m, "stagger", 3, STANCE, [(.25, "ease_out", S(**H((20, 0, -60), (10, 6, 8), (20, 0, 60), (-10, 6, 8)), chest=(-30, 0, -10), head=(-16, 0, -14))), (.8, "ease_in", BLIND), (1.6, "ease_in_out", {**BLIND, "chest": (34, 0, 5)}), (2.5, "linear", BLIND)])
# Mati: koronanya padam, badannya tersedot ke lantai, tangannya menggapai paling akhir
SUNK = {**BLIND, "root.position": (0, -44, 0), **H((-170, 0, 0), (0, 30, 0), (-170, 0, 0), (0, 30, 0)), "chest": (6, 0, 0), "head": (0, 0, 0)}
m.motion("death", 2.4, frames(STANCE, [(0, "ease_out", STANCE), (.35, "ease_out", SCREAM), (.9, "ease_in_out", BLIND), (1.7, "ease_in", {**SUNK, "root.position": (0, -36, 0)}), (2.4, "ease_in", {**SUNK, "root.position": (0, -78, 0), **FIST})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 180 and b > 160 and g - r > 25)
