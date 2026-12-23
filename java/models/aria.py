"""Aria, penyihir bintang: topi runcing terkulai, rambut perak panjang, jubah berlapis bertepi emas, tongkat berkepala bintang."""
from ashfox import Model
from gerak import frames, hold, sway

GRAIN = "grain = grains.clustered;"
HEM = "pattern border { paint = gold; width = 1px; edges = bottom; }"
AO = "pattern ao { strength = 0.7; radius = 4u; }"
m = Model("aria", {
	"ink": "(#17141d, #241f2b, #343040)",
	"skin": "(#e2ab92, #f8d6bc, #ffecd9)",
	"hair": "(#b4b7d3, #dcdef0, #fafaff)",
	"robe": "(#35205f, #52318c, #7448b3)",
	"night": "(#1b1730, #2a2347, #3e3464)",
	"gold": "(#94632d, #d9a13f, #ffdf7e)",
	"cream": "(#a79a9f, #ded3cc, #fbf5e8)",
	"wood": "(#3a2530, #5f3e38, #8a5f49)",
	"star": "(#a55bff, #cf9bff, #f0dcff)",
	"iris": "#7a35d8", "blush": "#eda992",
}, {
	"skin": "fill = skin;",
	"hair": f"fill = hair; pattern stripe {{ paint = fill.shadow; axis = x; period = 3px; width = 1px; }} pattern ao {{ strength = 0.25; radius = 3u; }}",
	"robe": f"fill = robe; {GRAIN} {AO}",
	"hem": f"fill = robe; {GRAIN} {HEM} {AO}",
	"night": f"fill = night; {GRAIN} {AO}",
	"nighthem": f"fill = night; {GRAIN} {HEM} {AO}",
	"gold": f"fill = gold; {GRAIN}",
	"cream": f"fill = cream; {AO}",
	"boot": f"fill = wood; {GRAIN} {AO}",
	"wood": "fill = wood; pattern stripe { paint = fill.shadow; axis = x; period = 3px; width = 1px; }",
	"star": f"fill = star; {GRAIN}",
}, [
	"stamp wajah { size = (8px, 4px); rect alis { at = (1px, 0px); size = (2px, 1px); mirror = x; fill = hair; } dot putih { at = (1px, 1px); fill = cream; } dot putih2 { at = (6px, 1px); fill = cream; }"
	" dot mata { at = (2px, 1px); fill = iris; } dot mata2 { at = (5px, 1px); fill = iris; } dot pipi { at = (1px, 2px); fill = blush; } dot pipi2 { at = (6px, 2px); fill = blush; }"
	" rect mulut { at = (3px, 3px); size = (2px, 1px); fill = blush; } }",
])

m.joint("root", (0, 0, 0))
m.joint("hips", (0, 12, 0), "root", "role = hips;")
m.joint("chest", (0, 13, 0), "hips")
m.joint("head", (0, 24, 0), "chest", "role = head;")
m.joint("hat", (0, 31, 0), "head")
m.joint("hat_mid", (0, 36, 0.5), "hat")
m.joint("hat_tip", (0, 40, 1.5), "hat_mid")
m.joint("hair", (0, 29, 3.5), "head")
m.joint("hair_low", (0, 20, 5), "hair")
m.joint("cape", (0, 23, 2.5), "chest")
m.joint("skirt_front", (0, 12.5, -2), "hips")
m.joint("skirt_back", (0, 12.5, 2), "hips")
m.joint("orbit", (0, 20, 0), "root")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_lock", (4 * x, 29, -3), "head")
	m.joint(s + "_skirt", (3.5 * x, 12.5, 0), "hips")
	m.joint(s + "_arm", (5 * x, 22.5, 0), "chest")
	m.joint(s + "_elbow", (5.5 * x, 17.5, 0), s + "_arm")
	m.joint(s + "_leg", (2 * x, 12, 0), "hips")
	m.joint(s + "_knee", (2 * x, 6, 0), s + "_leg")
m.joint("staff", (5.5, 12.5, 0), "r_elbow")

# Badan
m.cube("chest", (-3.5, 13, -2), (7, 11, 4), "robe")
m.cube("chest", (-1, 14, -2.4), (2, 8, 1), "cream")
m.cube("chest", (-4, 19, -2.7), (3, 4, 2), "night", mirror=False)
m.cube("chest", (1, 19, -2.7), (3, 4, 2), "night")
m.cube("chest", (-5, 21.6, -3), (10, 2, 6), "nighthem")
m.cube("chest", (-1, 20.4, -3.4), (2, 2, 1), "gold")
m.cube("chest", (-0.5, 21, -3.8), (1, 1, 1), "star")
m.cube("hips", (-4, 11.4, -2.5), (8, 2, 5), "gold")
m.cube("hips", (-1.5, 11, -3), (3, 3, 1), "night")
m.cube("hips", (4.2, 8, -1.5), (1, 4, 3), "boot")
m.cube("hips", (4.5, 8.4, -1.2), (1, 3, 2), "cream")

# Rok jubah: empat panel yang bergerak sendiri-sendiri, terbuka di depan
m.cube("skirt_front", (0.6, 3, -2.8), (4, 10, 1), "hem", (-5, 0, 2), (2, 12.5, -2), mirror=True)
m.cube("skirt_front", (-1.5, 5, -2.5), (3, 8, 1), "cream", (-4, 0, 0), (0, 12.5, -2))
m.cube("skirt_back", (-4, 2, 1.8), (8, 11, 1), "hem", (7, 0, 0), (0, 12.5, 2))
m.cube("skirt_back", (-3, 1, 2.2), (6, 9, 1), "nighthem", (11, 0, 0), (0, 12.5, 2))
m.cube("r_skirt", (3.2, 3, -2.5), (1, 10, 5), "hem", (0, 0, 9), (3.5, 12.5, 0))
m.cube("l_skirt", (-4.2, 3, -2.5), (1, 10, 5), "hem", (0, 0, -9), (-3.5, 12.5, 0))
m.cube("cape", (-4.5, 8, 2.4), (9, 15, 1), "night", (6, 0, 0), (0, 23, 2.5))
m.cube("cape", (-3.5, 6, 2.5), (2, 2, 1), "gold", (6, 0, 0), (0, 23, 2.5), mirror=True)

# Kepala dan rambut
m.cube("head", (-4, 24, -4), (8, 8, 8), "skin", chart="face north { stamp wajah { at = (0px, 3px); } }")
m.cube("head", (-4.4, 29, -4.4), (9, 3, 9), "hair")
m.cube("head", (-4.5, 28, -4.6), (3, 2, 1), "hair")
m.cube("head", (1, 28.2, -4.6), (3, 1, 1), "hair")
m.cube("head", (3.6, 24, -2.6), (1, 6, 7), "hair", mirror=True)
m.cube("head", (4, 26, -2), (2, 1, 1), "skin", (0, 25, 8), (4, 26, -2), True)
m.limb("lock", (3.5, 20, -4.2), (1, 9, 2), "hair")
m.limb("lock", (3.4, 19.4, -4.3), (1, 1, 2), "gold")
m.cube("hair", (-4.2, 20, 3.4), (8, 10, 2), "hair")
m.cube("hair", (-3, 19, 4.6), (6, 9, 1), "hair")
m.cube("hair_low", (-3.4, 12, 3.6), (7, 8, 2), "hair")
m.cube("hair_low", (-2, 9, 3.9), (4, 3, 1), "hair")
m.cube("hair_low", (-2.5, 13, 3.3), (5, 1, 3), "gold")

# Topi: pinggiran lebar, tiga ruas yang makin terkulai, bintang di pita
m.cube("hat", (-7.5, 31.4, -7.5), (15, 1, 15), "nighthem")
m.cube("hat", (-4.7, 32.2, -4.7), (9, 4, 9), "night")
m.cube("hat", (-5, 32.3, -5), (10, 1, 10), "gold")
m.cube("hat", (-1.5, 32.2, -6), (3, 3, 1), "gold")
m.cube("hat", (-0.5, 33.2, -6.4), (1, 1, 1), "star")
m.cube("hat_mid", (-3, 35.8, -2.7), (6, 4, 6), "night")
m.cube("hat_mid", (-2, 38.6, -1.6), (4, 3, 5), "night", (-14, 0, 0), (0, 39, 1))
m.cube("hat_tip", (-1.5, 40, 1), (3, 3, 4), "night", (24, 0, 0), (0, 40, 1.5))
m.cube("hat_tip", (-1, 39.4, 4.4), (2, 2, 4), "night", (-18, 0, 0), (0, 40, 4))
m.cube("hat_tip", (-0.5, 35.4, 7.2), (1, 3, 1), "gold")
m.cube("hat_tip", (-1, 34, 6.8), (2, 2, 2), "star")

# Lengan: lengan baju melebar ke pergelangan
m.limb("arm", (3.6, 17, -1.5), (3, 6, 3), "robe")
m.limb("arm", (3.4, 21, -2), (4, 2, 4), "nighthem", (0, 0, 8), (5, 22, 0))
m.limb("elbow", (4, 11.6, -1), (3, 2, 2), "skin")
m.limb("elbow", (3.4, 14.5, -1.7), (4, 3, 4), "robe")
m.limb("elbow", (3, 12.6, -2.2), (5, 3, 5), "hem")

# Kaki
m.limb("leg", (0.6, 6, -1.4), (3, 6, 3), "night")
m.limb("knee", (0.5, 1, -1.5), (3, 6, 3), "boot")
m.limb("knee", (0.1, 5, -1.9), (4, 1, 4), "gold")
m.limb("knee", (0.4, 0, -3.2), (3, 2, 5), "boot")

# Tongkat: tegak kalau lengan bawah mendatar ke depan. Bintang berujung delapan melayang di dalam lengkung emas.
m.cube("staff", (5, 12, -17), (1, 1, 27), "wood")
m.cube("staff", (4.5, 11.6, -4), (2, 2, 1), "gold")
m.cube("staff", (4.5, 11.5, 9.6), (2, 2, 2), "gold")
m.cube("staff", (4, 11, -18.4), (3, 3, 2), "gold")
m.cube("staff", (6.4, 11.9, -21), (1, 1, 4), "gold", (0, -28, 0), (6.4, 12, -17))
m.cube("staff", (3.6, 11.8, -21), (1, 1, 4), "gold", (0, 28, 0), (4.6, 12, -17))
m.cube("staff", (7.7, 11.9, -25), (1, 1, 4), "gold", (0, 14, 0), (8, 12, -21))
m.cube("staff", (2.3, 11.8, -25), (1, 1, 4), "gold", (0, -14, 0), (3, 12, -21))
m.cube("staff", (4, 11, -24), (3, 3, 3), "star")
m.cube("staff", (4.2, 11.2, -24.2), (3, 3, 3), "star", (0, 45, 0), (5.5, 12.5, -22.5))
m.cube("staff", (5, 12, -27), (1, 1, 3), "star")
m.cube("staff", (5, 14, -23), (1, 2, 1), "star")
m.cube("staff", (5, 9, -23), (1, 2, 1), "star")

# Tiga bintang kecil mengitari badan
for x, y, z in ((10, 25, 0), (-5, 21, 8.7), (-5, 17, -8.7)):
	m.cube("orbit", (x - 1, y - 1, z - 1), (2, 2, 2), "star", (45, 0, 45))

STANCE = {"r_arm": (-22, -4, 6), "r_elbow": (-52, 0, 0), "staff": (-14, 0, 0), "l_arm": (-4, 0, -7), "l_elbow": (-16, 0, 0),
	"hat_mid": (-6, 0, 0), "hat_tip": (12, 0, 0), "hair": (3, 0, 0), "cape": (3, 0, 0), "r_leg": (0, -4, 0), "l_leg": (0, 4, 0)}


def spin(seconds, turns=1, lift=0.0, start=0):
	return {"orbit": [(round(seconds * i / 12, 3), (0, start + 360 * turns * i / 12, 0), "linear") for i in range(13)]}


I = 4
m.motion("idle", I, {
	**{b: hold(v) for b, v in STANCE.items()}, **spin(I),
	"orbit.position": sway(I, (0, 0, 0), (0, 1, 0)), "chest": sway(I, (0, 0, 0), (1.2, 0, 0)), "head": sway(I, (1, 0, 0), (1.5, 3, 1), .1, 16),
	"hat_mid": sway(I, (-6, 0, 0), (1.5, 0, 1), .2), "hat_tip": sway(I, (12, 0, 0), (4, 0, 3), .3), "hair": sway(I, (3, 0, 0), (2, 0, 0), .2),
	"hair_low": sway(I, (0, 0, 0), (3, 0, 1.5), .35), "cape": sway(I, (3, 0, 0), (2, 0, 0), .3), "r_arm": sway(I, (-22, -4, 6), (1.5, 0, .8), .1),
	"l_arm": sway(I, (-4, 0, -7), (2, 0, -1.5), .1), "skirt_back": sway(I, (0, 0, 0), (1.5, 0, 0), .4), "skirt_front": sway(I, (0, 0, 0), (-1, 0, 0), .3),
	"r_lock": sway(I, (0, 0, 0), (2, 0, 0), .2), "l_lock": sway(I, (0, 0, 0), (2, 0, 0), .3)})

W = .8
m.motion("walk", W, {
	**spin(W, 0), "hips.position": sway(W / 2, (0, -.3, 0), (0, .4, 0))[:-1] + [(round(W / 2 + t, 3), v, c) for t, v, c in sway(W / 2, (0, -.3, 0), (0, .4, 0))],
	"chest": sway(W, (5, 0, 0), (0, 5, 0)), "head": sway(W, (-4, 0, 0), (0, -4, 0)), "hips": sway(W, (0, 0, 0), (0, -4, 1.5)),
	"r_leg": sway(W, (0, 0, 0), (-32, 0, 0)), "l_leg": sway(W, (0, 0, 0), (32, 0, 0)),
	"r_knee": sway(W, (20, 0, 0), (18, 0, 0), .5 + .22), "l_knee": sway(W, (20, 0, 0), (18, 0, 0), .22),
	"r_arm": sway(W, (-24, -4, 6), (6, 0, 0)), "r_elbow": sway(W, (-54, 0, 0), (3, 0, 0)), "staff": hold((-8, 0, 0)),
	"l_arm": sway(W, (0, 0, -8), (-26, 0, 0)), "l_elbow": sway(W, (-24, 0, 0), (-8, 0, 0)),
	"skirt_front": sway(W, (-10, 0, 0), (6, 0, 0), .1), "skirt_back": sway(W, (13, 0, 0), (6, 0, 0), .3), "r_skirt": sway(W, (0, 0, 4), (10, 0, 2)), "l_skirt": sway(W, (0, 0, -4), (-10, 0, 2)),
	"cape": sway(W, (20, 0, 0), (5, 0, 2), .2), "hair": sway(W, (12, 0, 0), (3, 0, 0), .3), "hair_low": sway(W, (8, 0, 0), (4, 0, 2), .4),
	"hat_mid": sway(W, (-2, 0, 0), (3, 0, 0), .2), "hat_tip": sway(W, (16, 0, 0), (6, 0, 0), .4), "r_lock": sway(W, (6, 0, 0), (4, 0, 0), .2), "l_lock": sway(W, (6, 0, 0), (4, 0, 0), .5)})

# Tombak Percikan: tarik tongkat, tusuk ke depan. Sinar keluar di 0,3 detik (AriaEntity.CAST_HIT).
m.motion("cast", .9, frames(STANCE, [
	(0, "ease_out", {}),
	(.18, "ease_in", {"chest": (-4, -26, 0), "head": (2, 22, 0), "r_arm": (30, 0, 14), "r_elbow": (-96, 0, 0), "staff": (52, 0, 0), "l_arm": (-60, 14, 0), "l_elbow": (-10, 0, 0), "hair": (0, 0, 0)}),
	(.3, "ease_out", {"chest": (12, 22, 0), "head": (-10, -20, 0), "r_arm": (-88, -10, 0), "r_elbow": (-6, 0, 0), "staff": (80, 0, 0), "l_arm": (34, 0, -16), "l_elbow": (-34, 0, 0), "cape": (30, 0, 0), "hair": (22, 0, 0), "hair_low": (14, 0, 0), "hat_tip": (30, 0, 0), "r_leg": (-20, 0, 0), "r_knee": (16, 0, 0), "l_leg": (16, 0, 0), "skirt_back": (16, 0, 0)}),
	(.5, "ease_in_out", {"chest": (10, 20, 0), "head": (-8, -18, 0), "r_arm": (-84, -10, 0), "r_elbow": (-10, 0, 0), "staff": (78, 0, 0), "l_arm": (28, 0, -14), "l_elbow": (-30, 0, 0), "cape": (14, 0, 0), "hair": (8, 0, 0), "r_leg": (-18, 0, 0), "r_knee": (14, 0, 0), "l_leg": (14, 0, 0), "skirt_back": (8, 0, 0)}),
	(.9, "linear", {}),
]), "once")

# Hujan Bintang Arkana, mengikuti AriaStarfall: melayang dan mengangkat tongkat, memanggil bintang, menghunjam di detik 6 (FINALE)
UP = {"hips.position": (0, 5, 0), "chest": (-10, 0, 0), "head": (-16, 0, 0), "r_arm": (-158, 0, 10), "r_elbow": (-10, 0, 0), "staff": (78, 0, 0), "l_arm": (-30, 0, -58), "l_elbow": (-28, 0, 0),
	"r_leg": (12, 0, 0), "r_knee": (34, 0, 0), "l_leg": (-14, 0, 0), "l_knee": (46, 0, 0), "cape": (34, 0, 0), "hair": (30, 0, 0), "hair_low": (18, 0, 0), "skirt_back": (22, 0, 0), "skirt_front": (-16, 0, 0),
	"r_skirt": (0, 0, 16), "l_skirt": (0, 0, -16), "hat_tip": (34, 0, 0), "r_lock": (14, 0, 12), "l_lock": (14, 0, -12)}
wave = lambda k: {**UP, "hips.position": (0, 5 + k, 0), "cape": (34 + 8 * k, 0, 4 * k), "hair": (30 + 7 * k, 0, -3 * k), "hair_low": (18 - 10 * k, 0, 0), "skirt_back": (22 + 6 * k, 0, 0), "l_arm": (-30, 0, -58 - 5 * k), "l_knee": (46 + 6 * k, 0, 0)}
star = frames(STANCE, [(0, "ease_in_out", {}), (.3, "ease_in_out", {"chest": (12, 0, 0), "head": (16, 0, 0), "r_arm": (-46, 0, 0), "r_elbow": (-60, 0, 0), "staff": (14, 0, 0), "l_arm": (-46, 24, 0), "l_elbow": (-60, 0, 0)}),
	(1.1, "ease_in_out", UP)] + [(round(1.1 + .55 * i, 2), "ease_in_out", wave(1 if i % 2 else -1)) for i in range(1, 9)] + [
	(6, "ease_out", {"hips.position": (0, -1.5, 0), "chest": (26, 0, 0), "head": (-14, 0, 0), "r_arm": (-70, 0, 0), "r_elbow": (-8, 0, 0), "staff": (100, 0, 0), "l_arm": (40, 0, -30), "l_elbow": (-30, 0, 0), "r_leg": (-40, 0, 0), "r_knee": (50, 0, 0), "l_leg": (22, 0, 0), "l_knee": (30, 0, 0), "cape": (50, 0, 0), "hair": (40, 0, 0), "skirt_back": (30, 0, 0)}),
	(6.6, "ease_in_out", {"hips.position": (0, -1.5, 0), "chest": (22, 0, 0), "head": (-10, 0, 0), "r_arm": (-66, 0, 0), "r_elbow": (-10, 0, 0), "staff": (98, 0, 0), "l_arm": (20, 0, -24), "l_elbow": (-30, 0, 0), "r_leg": (-38, 0, 0), "r_knee": (48, 0, 0), "l_leg": (20, 0, 0), "l_knee": (30, 0, 0)}),
	(7.6, "linear", {})])
star["orbit"] = [(round(.38 * i, 2), (0, 360 * 5 * (i / 20) ** 1.6, 0), "linear") for i in range(21)]
star["orbit"][-1] = (7.6, (0, 1800, 0), "linear")
m.motion("ultimate", 7.6, star, "once")

if __name__ == "__main__":
	# Bintang: ungu sangat terang; rambut perak dan jubah tidak sampai ke sana.
	m.export(glow=lambda r, g, b: b > 225 and b - g > 25 and r > 140)
