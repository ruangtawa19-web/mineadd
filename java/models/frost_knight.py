"""Ksatria Beku, bos kecil lantai 60 dungeon Hydra. Acuan nyata: zirah Gotik Jerman abad ke-15, ramping dan beralur tegak dengan tepi kuningan, dan penitentes, bilah salju tipis berderet rapat yang semuanya condong ke satu arah.

Siluet: ksatria ramping dengan helm berekor, deretan bilah es menjulang dari punggungnya, dan pedang es sepanjang badannya. Detik kena harus sama dengan tick di com.mineadd.entity.boss.FrostKnight."""
from ashfox import Model
from gerak import frames, hold, sway
from manusia import metal
from monster import AO, act, art, bone, cloth, front, glow, steps

m = Model("frost_knight", {
	"ink": "(#0c1119, #18202c, #28323f)", "black": "#0b0f17",
	"plate": "(#56769c, #96b4d2, #e4ecf4)",
	"dark": "(#1f2a3a, #34455a, #56697f)",
	"brass": "(#5b5138, #a4946a, #e0d3a6)",
	"cape": "(#16283f, #28466a, #4a7198)",
	"ice": "(#5fb4dc, #a6e4fa, #f2fdff)",
	"rime": "(#a9c4d6, #dcecf5, #ffffff)",
	"eye": "#b8f4ff",
}, {
	"plate": metal("plate"), "dark": metal("dark"), "brass": metal("brass"), "cape": cloth("cape", "fill.light"), "ice": glow("ice"), "rime": bone("rime"),
	"flute": f"fill = plate; grain = grains.clustered; pattern stripe {{ paint = fill.shadow; axis = x; period = 3px; width = 1px; }} pattern border {{ paint = fill.light; width = 1px; edges = top; }} {AO}",
}, [art("wajah", [
	"..........",
	"b.bbbbbb.b",
	"bbeebbeebb",
	".bbbbbbbb.",
	"....bb....",
	"..b.bb.b..",
	"..b.bb.b.."], {"b": "black", "e": "eye"})])

HIP, NECK, HAND = 24, 45, 21
m.joint("root", (0, 0, 0))
m.joint("hips", (0, HIP, 0), "root", "role = hips;")
m.joint("chest", (0, HIP + 3, 0), "hips")
m.joint("head", (0, NECK, 0), "chest", "role = head;")
m.joint("mantle", (0, 40, 4), "chest")
m.joint("cape", (0, 39, 4.5), "chest")
m.joint("hem", (0, 22, 5), "cape")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (8 * x, 42, 0), "chest")
	m.joint(s + "_elbow", (8.5 * x, 32, 0), s + "_arm")
	m.joint(s + "_leg", (3.4 * x, HIP, 0), "hips")
	m.joint(s + "_knee", (3.6 * x, 13, 0), s + "_leg")
	m.joint(s + "_tasset", (3.6 * x, 25, -3), "hips")
m.joint("sword", (8.5, HAND, 0), "r_elbow")

# Badan ramping: pinggang sempit, dada beralur meruncing ke tengah
m.cube("hips", (-4.5, 22, -3), (9, 4, 6), "dark")
m.cube("hips", (-5, 25, -3.5), (10, 2, 7), "brass")
m.cube("chest", (-4, 27, -2.5), (8, 4, 5), "dark")
m.cube("chest", (-5, 30, -3.4), (10, 5, 7), "flute")
m.cube("chest", (-6.5, 34, -4), (13, 9, 8), "flute")
m.cube("chest", (-1, 31, -5), (2, 11, 2), "plate")
m.cube("chest", (-3, 29, -4.4), (6, 2, 2), "brass")
m.cube("chest", (-5, 42.6, -3.6), (10, 2, 7), "brass")
m.cube("chest", (-3.5, 44, -4.6), (7, 4, 4), "plate", (-10, 0, 0))
m.limb("tasset", (.6, 16, -4.4), (5, 9, 2), "flute", (0, 0, 6))
m.limb("tasset", (1.6, 13, -4.8), (3, 4, 2), "plate", (0, 0, 6))
m.limb("tasset", (4.6, 15, -3), (2, 10, 6), "flute", (0, 0, 10))

# Helm berekor dengan celah mata, mahkota bilah es
m.cube("head", (-5, 46, -5), (10, 8, 9), "plate", chart=front("wajah", 0, 1))
m.cube("head", (-4, 53.6, -4), (8, 2, 8), "plate")
m.cube("head", (-.5, 55, -5.4), (1, 2, 11), "brass")
m.cube("head", (-1, 45, -6.4), (2, 6, 2), "plate", (-12, 0, 0))
m.cube("head", (-5.6, 45.4, 0), (11, 3, 6), "flute", (18, 0, 0))
m.cube("head", (-4, 43.6, 5), (8, 2, 5), "flute", (26, 0, 0))
m.cube("head", (-5.4, 51, -5.6), (11, 2, 3), "brass")
m.cube("head", (-1, 55, -4.4), (2, 11, 2), "ice", (-16, 0, 0))
for x, h, lean in ((2.4, 8, 14), (4.2, 5, 28)):
	m.cube("head", (x, 54, -3.4), (2, h, 1), "ice", (-16, 0, lean), (x + 1, 54, -3), mirror=True)

# Punggung: deretan penitentes, semuanya condong ke belakang ke arah yang sama
for x, y, z, w, h in ((-1.5, 38, 4.4, 3, 30), (2.6, 37, 5, 3, 25), (6.4, 37, 4.6, 3, 19), (9.6, 38, 3, 2, 12), (1, 33, 7, 2, 18), (4.6, 32, 7.2, 3, 14), (8, 34, 6.4, 2, 10)):
	centre = x < 0
	m.cube("mantle", (x, y, z), (w, h, 2), "ice" if h > 13 else "rime", (-26, 0, 0 if centre else x * 2.2), (x + w / 2, y, z + 1), mirror=not centre)
	if h > 13:
		m.cube("mantle", (x + .5, y + h - .5, z + .5), (w - 1, 5, 1), "rime", (-26, 0, 0 if centre else x * 2.2), (x + w / 2, y, z + 1), mirror=not centre)
m.cube("mantle", (-8, 37, 3.4), (16, 5, 3), "rime")

# Jubah robek dua ruas dengan embun beku di tepinya
m.cube("cape", (-7, 21, 4.4), (14, 18, 1), "cape")
for x, w, h in ((-7, 4, 12), (-2.6, 5, 15), (2.8, 4, 10)):
	m.cube("hem", (x, 22 - h, 4.8), (w, h, 1), "cape")
	m.cube("hem", (x, 20.6 - h, 4.7), (w, 2, 1), "rime")

# Lengan: pelindung bahu berlapis, siku bersayap, sarung tangan runcing
m.limb("arm", (6.4, 32, -2), (4, 10, 4), "dark")
m.limb("arm", (5.6, 39, -3.6), (7, 5, 7), "flute", (0, 0, 14))
m.limb("arm", (7, 36.6, -3), (6, 3, 6), "plate", (0, 0, 10))
m.limb("arm", (6, 43.4, -3), (6, 1, 6), "brass", (0, 0, 14))
m.limb("arm", (9.6, 43, -1.4), (2, 8, 2), "ice", (0, 0, 32))
m.limb("elbow", (6.8, 21, -1.8), (4, 11, 4), "flute")
m.limb("elbow", (6.2, 30, -2.6), (5, 4, 5), "plate")
m.limb("elbow", (10.4, 30, -1.6), (3, 3, 4), "brass", (0, 0, 20))
m.limb("elbow", (6.4, 24, -2.4), (5, 2, 5), "brass")
m.limb("elbow", (6.6, 18, -2.2), (4, 4, 4), "plate")

# Kaki: alur tegak, lutut bersayap, sepatu runcing panjang
m.limb("leg", (1.4, 12, -2.2), (4, 12, 5), "flute")
m.limb("leg", (1, 11.4, -3.4), (5, 4, 5), "plate")
m.limb("leg", (5.4, 12, -2), (2, 3, 4), "brass")
m.limb("knee", (1.6, 2, -2), (4, 10, 4), "flute")
m.limb("knee", (1.2, 4, -2.5), (5, 2, 5), "brass")
m.limb("knee", (1.4, 0, -4), (4, 3, 6), "plate")
m.limb("knee", (2.4, 0, -7.6), (2, 2, 4), "plate")

# Pedang es sepanjang badan, mengarah ke depan
m.cube("sword", (8, 20.5, -2), (1, 1, 11), "dark")
m.cube("sword", (7.5, 20, 8.4), (2, 2, 3), "brass")
m.cube("sword", (2.5, 20, -4), (12, 2, 2), "brass")
m.cube("sword", (7, 19.4, -5), (3, 3, 2), "plate")
m.cube("sword", (6, 20.4, -29), (5, 1, 25), "ice")
m.cube("sword", (6.6, 20.4, -40), (4, 1, 11), "ice")
m.cube("sword", (7.4, 20.4, -46), (2, 1, 6), "ice")
m.cube("sword", (8, 20.1, -38), (1, 2, 34), "rime")
for x, z, w in ((10.6, -12, 2), (5, -19, 2), (10.4, -26, 2)):
	m.cube("sword", (x, 20.4, z), (w, 1, 4), "rime", (0, 24 if x > 8 else -24, 0))

# ---- Gerakan ----
def A(arm, elbow, sword, l_arm=(14, 0, 12), l_elbow=(-40, 0, 0)):
	return {"r_arm": arm, "r_elbow": elbow, "sword": sword, "l_arm": l_arm, "l_elbow": l_elbow}


def legs(r=(16, 0, -4), rk=(10, 0, 0), l=(-18, 0, 4), lk=(16, 0, 0), drop=-1.5):
	return {"r_leg": r, "r_knee": rk, "l_leg": l, "l_knee": lk, "hips.position": (0, drop, 0)}


BASE = {**A((14, 0, -12), (-26, 0, 0), (44, -8, 0)), **legs(), "chest": (4, 16, 0), "head": (0, -16, 0), "cape": (4, 0, 0), "hem": (4, 0, 0)}
P = lambda *parts, **more: {**BASE, **{k: v for part in parts for k, v in part.items()}, **more}
still = {b: hold(v) for b, v in BASE.items()}
LUNGE = legs((38, 0, -4), (8, 0, 0), (-48, 0, 4), (44, 0, 0), -6)
LOW = legs((30, 0, -8), (46, 0, 0), (-58, 0, 8), (66, 0, 0), -9)

m.motion("idle", 4, {**still, "chest": sway(4, BASE["chest"], (1.5, 1, 0)), "head": sway(4, BASE["head"], (1.5, 5, 0), .1, 16), "r_arm": sway(4, BASE["r_arm"], (3, 0, 1.5), .1), "l_arm": sway(4, BASE["l_arm"], (3, 0, -1.5), .2),
	"cape": sway(4, BASE["cape"], (3, 0, 1), .2), "hem": sway(4, BASE["hem"], (5, 0, 2), .35)})
W = 1.1
m.motion("walk", W, {**still, "root.position": steps(W, .6, -.4), "hips": sway(W, (0, 0, 0), (0, -5, 2)), "chest": sway(W, (9, 14, 0), (0, 6, -1)), "head": sway(W, (-8, -14, 0), (0, -4, 1)),
	"r_leg": sway(W, (0, 0, -2), (-30, 0, 0)), "l_leg": sway(W, (0, 0, 2), (30, 0, 0)), "r_knee": sway(W, (20, 0, 0), (20, 0, 0), .72), "l_knee": sway(W, (20, 0, 0), (20, 0, 0), .22),
	"r_tasset": sway(W, (-6, 0, 0), (-10, 0, 0)), "l_tasset": sway(W, (-6, 0, 0), (10, 0, 0)), "cape": sway(W, (20, 0, 0), (4, 0, 3), .2), "hem": sway(W, (14, 0, 0), (8, 0, 3), .35)})

HIGH = P(A((-150, 0, -26), (-50, 0, 0), (-20, 0, 0), (-20, 0, 24)), **{"chest": (-8, -34, 0), "head": (6, 30, 0)})
DOWN = P(A((-46, 0, 26), (-4, 0, 0), (40, 0, 0), (34, 0, 30)), LUNGE, **{"chest": (22, 34, 0), "head": (-18, -30, 0), "cape": (36, 0, 0), "hem": (20, 0, 0)})
COIL = P(A((-60, 50, 0), (-70, 0, 0), (10, 40, 0), (-30, 0, 20)), **{"chest": (8, 50, 0), "head": (-4, -46, 0)})
SWEEP = P(A((-76, -46, 0), (-4, 0, 0), (72, -20, 0), (40, 0, 40)), LUNGE, **{"chest": (10, -44, 0), "head": (-8, 40, 0), "cape": (40, 0, -8), "hem": (24, 0, 0)})
OVER = P(A((-170, 0, 6), (-60, 0, 0), (-30, 0, 0), (-150, 0, -10), (-40, 0, 0)), **{"chest": (-22, 0, 0), "head": (14, 0, 0), "hips.position": (0, 1, 2)})
CHOP = P(A((-60, 0, 14), (0, 0, 0), (66, 0, 0), (-50, 0, -16), (-20, 0, 0)), LOW, **{"chest": (38, 0, 0), "head": (-28, 0, 0), "cape": (54, 0, 0), "hem": (20, 0, 0)})
SHEATH = P(A((-34, 60, 0), (-80, 0, 0), (266, 0, 0), (-20, 0, -20), (-60, 0, 0)), LOW, **{"chest": (26, 56, 0), "head": (-16, -50, 0), "cape": (30, 0, 0)})

# Tebasan: kena 0,6 detik (tick 12)
act(m, "attack", 1.2, BASE, [(.36, "ease_out", HIGH), (.44, "linear", HIGH), (.6, "ease_in", DOWN), (.82, "linear", DOWN)])
# Tiga tebasan sambil maju: 0,8, 1,4, dan 2,2 detik (tick 16, 28, 44)
act(m, "combo", 3, BASE, [(.5, "ease_out", HIGH), (.64, "linear", HIGH), (.8, "ease_in", DOWN), (1.15, "ease_out", COIL), (1.26, "linear", COIL), (1.4, "ease_in", SWEEP), (1.8, "ease_out", OVER), (2.05, "linear", OVER), (2.2, "ease_in", CHOP), (2.6, "linear", CHOP)])
# Cabut pedang: menyarungkan sampai 1,5 detik, melesat di 1,5 (tick 30), es pecah di 2 detik (tick 40)
act(m, "draw", 2.7, BASE, [(.5, "ease_out", SHEATH), (1.35, "linear", {**SHEATH, "chest": (28, 60, 0)}), (1.5, "ease_in", SWEEP), (1.95, "linear", {**SWEEP, "chest": (12, -50, 0)}), (2.2, "ease_out", P(A((20, 0, -40), (-10, 0, 0), (30, 0, 0))))])
# Kurungan: pedang ditancapkan 0,9 detik (tick 18), ditahan sampai 2,8 detik
PLANT = P(A((-52, 0, 26), (-40, 0, 0), (172, 0, 0), (-52, 0, -26), (-40, 0, 0)), LOW, **{"chest": (24, 0, 0), "head": (-8, 0, 0), "cape": (20, 0, 0)})
LIFT = P(A((-110, 0, 22), (-60, 0, 0), (250, 0, 0), (-110, 0, -22), (-60, 0, 0)), **{"chest": (-10, 0, 0), "head": (6, 0, 0)})
act(m, "cage", 3.4, BASE, [(.6, "ease_out", LIFT), (.76, "linear", LIFT), (.9, "ease_in", PLANT), (2.8, "linear", {**PLANT, "head": (-14, 0, 0)}), (3.1, "ease_out", LIFT)])
# Jurus balas: menunggu dari 0,4 sampai 2,2 detik (tick 8 sampai 44), lalu lengah sampai 3,6 detik
GUARD = P(A((-66, 30, 0), (-60, 0, 0), (40, 0, 90), (-60, -20, 0), (-60, 0, 0)), legs((14, 0, -10), (20, 0, 0), (-26, 0, 10), (30, 0, 0), -3), **{"chest": (4, 10, 0), "head": (6, -10, 0)})
SPENT = P(A((10, 0, -20), (-10, 0, 0), (70, 0, 0), (0, 0, 20), (-20, 0, 0)), LOW, **{"chest": (34, 0, 0), "head": (16, 0, 0), "cape": (20, 0, 0)})
act(m, "counter", 3.8, BASE, [(.4, "ease_out", GUARD), (2.1, "linear", {**GUARD, "chest": (6, 12, 0)}), (2.5, "ease_in_out", SPENT), (3.4, "linear", {**SPENT, "chest": (38, 0, 0)})])
# Balasan: kena 0,4 detik (tick 8)
act(m, "riposte", 1.3, BASE, [(.15, "ease_out", COIL), (.4, "ease_in", SWEEP), (.9, "linear", SWEEP)])
# Kilat beruntun: empat garis di 1,5, 2,1, 2,7, 3,3 detik (tick 30, 42, 54, 66)
act(m, "flash", 4.4, BASE, [(.5, "ease_out", SHEATH), (1.38, "linear", SHEATH), *[k for i in range(4) for k in ((round(1.5 + .6 * i, 2), "ease_in", DOWN if i % 2 else SWEEP), (round(1.95 + .6 * i, 2), "ease_out", COIL if i % 2 else HIGH))][:-1], (3.9, "linear", DOWN)])
# Hujan pedang: diangkat 0,6 detik, pedang jatuh 1,2 (tick 24), meledak bersilang 2,7 detik (tick 54)
SKY = P(A((-176, 0, 0), (-4, 0, 0), (90, 0, 0), (30, 0, 30)), **{"chest": (-10, 0, 0), "head": (-20, 0, 0), "hips.position": (0, 0, 0)})
act(m, "winter", 4, BASE, [(.6, "ease_out", SKY), (1.05, "linear", SKY), (1.2, "ease_in", {**SKY, "r_arm": (-150, 0, 0), "chest": (0, 0, 0)}), (2.3, "ease_out", LIFT), (2.55, "linear", LIFT), (2.7, "ease_in", PLANT), (3.4, "linear", PLANT)])

# Kemunculan: berlutut di dalam es, es pecah 0,9 detik (tick 18), berdiri dan mengacungkan pedang 2,2 detik (tick 44)
KNEEL = P(A((-50, 0, 24), (-50, 0, 0), (180, 0, 0), (-50, 0, -24), (-50, 0, 0)), legs((36, 0, -4), (86, 0, 0), (-84, 0, 4), (88, 0, 0), -12), **{"chest": (34, 0, 0), "head": (30, 0, 0)})
m.motion("emerge", 3, frames(BASE, [(0, "linear", KNEEL), (.9, "linear", KNEEL), (1.3, "ease_in_out", {**KNEEL, "head": (-10, 0, 0)}), (1.9, "ease_in_out", LIFT), (2.2, "ease_out", SKY), (2.6, "linear", SKY), (3, "ease_in_out", BASE)]), "once")
WRATH = P(A((-20, 0, -70), (-10, 0, 0), (20, 0, 0), (-20, 0, 70), (-10, 0, 0)), legs((20, 0, -12), (20, 0, 0), (-24, 0, 12), (24, 0, 0), -3), **{"chest": (-20, 0, 0), "head": (-16, 0, 0), "mantle": (-16, 0, 0), "cape": (44, 0, 0), "hem": (24, 0, 0)})
act(m, "roar", 2, BASE, [(.4, "ease_in", SHEATH), (.65, "ease_out", WRATH), (1.5, "linear", {**WRATH, "chest": (-24, 0, 0)})])
act(m, "stagger", 3, BASE, [(.25, "ease_out", P(A((-30, 0, -60), (-20, 0, 0), (30, 0, 0), (-60, 0, 50)), **{"chest": (-24, 0, 10), "head": (-20, 0, 0), "hips.position": (0, 0, 4)})), (.75, "ease_in", KNEEL), (1.6, "ease_in_out", {**KNEEL, "chest": (38, 0, 4)}), (2.5, "linear", KNEEL)])
# Mati: menancapkan pedang, berlutut, lalu membeku dalam posisi itu
m.motion("death", 2.4, frames(BASE, [(0, "ease_out", BASE), (.5, "ease_out", LIFT), (.9, "ease_in", PLANT), (1.6, "ease_in_out", KNEEL), (2.4, "linear", {**KNEEL, "head": (44, 0, 0)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b >= 220 and g - r > 10)
