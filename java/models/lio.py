"""Lio, pembunuh bayangan: kerudung berujung runcing, topeng, jubah bulu gagak yang robek, dan dua belati lengkung digenggam terbalik."""
from gerak import sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("lio", {
	"skin": "(#b98a7d, #e0b5a1, #f6d6c3)",
	"hair": "(#8389a0, #bcc2d2, #eceff6)",
	"night": "(#16131f, #272235, #413a56)",
	"plum": "(#2d1b3d, #4a2d62, #6f4790)",
	"wrap": "(#3a3644, #5d5769, #8a8496)",
	"leather": "(#231a22, #42313a, #6b5158)",
	"steel": "(#4a4d63, #8286a0, #d0d3e4)",
	"silver": "(#5e6078, #a3a6bd, #e6e8f2)",
	"shade": "(#a24cff, #c784ff, #ecd2ff)",
	"iris": "#b45cff", "lip": "#a8746a",
}, {
	"skin": "fill = skin;", "hair": strands("hair"), "night": cloth("night"), "nighthem": cloth("night", "plum"), "plum": cloth("plum"), "plumhem": cloth("plum", "shade"), "leather": cloth("leather"),
	"feather": "fill = night; pattern stripe { paint = fill.light; axis = y; period = 4px; width = 1px; } pattern stripe { paint = fill.shadow; axis = x; period = 3px; width = 1px; }",
	"wrap": "fill = wrap; pattern stripe { paint = fill.shadow; axis = y; period = 2px; width = 1px; } pattern ao { strength = 0.6; radius = 3u; }",
	"steel": metal("steel"), "silver": metal("silver"), "shade": "fill = shade; grain = grains.clustered;",
}, [face("hair", "iris", "lip")], shoulder=4.8, hip=1.8)
m.joint("r_dagger", (5.3, 12.5, 0), "r_elbow")
m.joint("l_dagger", (-5.3, 12.5, 0), "l_elbow")
m.joint("hood", (0, 31, 4), "head")
m.joint("cape_low", (0, 14, 4), "cape")

# Badan ramping: rompi berlapis, tali menyilang berisi pisau lempar
m.cube("chest", (-3.5, 13, -2), (7, 11, 4), "night")
m.cube("chest", (-3.8, 17, -2.5), (4, 6, 5), "plum", (0, 0, 5), (0, 20, 0))
m.cube("chest", (-0.2, 16.6, -2.4), (4, 6, 5), "leather")
m.cube("chest", (-0.5, 12.4, -3.1), (1, 12, 1), "leather", (0, 0, 38), (0, 18.4, -3))
for d in (-3.4, -1, 1.4):
	m.cube("chest", (-1, 18 + d, -3.7), (2, 1, 1), "silver", (0, 0, 38), (0, 18.4, -3))
m.cube("chest", (-4.5, 21.8, -3.4), (9, 3, 7), "night")
m.cube("chest", (-3.4, 20.6, -3.9), (7, 2, 2), "plum", (0, 0, 10), (0, 21.5, -3))
m.cube("chest", (-1.6, 20.2, -4.5), (2, 2, 1), "silver", (0, 0, 45))
m.cube("chest", (-1.1, 20.7, -4.8), (1, 1, 1), "shade", (0, 0, 45))
m.cube("hips", (-4, 11.4, -2.6), (8, 2, 5), "leather")
m.cube("hips", (-4.4, 10.4, -2.9), (9, 1, 6), "leather", (0, 0, -9), (0, 11, 0))
m.cube("hips", (-1, 11.2, -3.1), (2, 2, 1), "silver")
m.cube("hips", (3.2, 8.4, -2), (2, 3, 3), "leather", (0, 0, 8))
m.cube("hips", (-3.4, 10.6, -1.8), (7, 1, 4), "night")
m.cube("skirt_front", (-1.5, 4.4, -2.7), (3, 8, 1), "plumhem", (-5, 0, -4), (0, 12.5, -2))
m.limb("skirt", (2.8, 5, -2.4), (1, 8, 5), "nighthem", (0, 0, 7), (3.2, 12.5, 0))

# Jubah bulu gagak: bahu kiri bertumpuk bulu, ekornya empat bilah runcing yang tidak sama panjang
m.cube("cape", (-4.5, 14, 2.6), (9, 10, 1), "feather", (6, 0, 0), (0, 23, 3))
for x, h, r in ((-5.4, 9, 9), (-2.6, 13, 3), (0.2, 11, -3), (2.8, 7, -9)):
	m.cube("cape_low", (x, 14.6 - h, 3.8), (3, h, 1), "feather", (8, 0, r), (x + 1.5, 14.6, 4))
	m.cube("cape_low", (x + 1, 13.2 - h, 3.8), (1, 2, 1), "plum", (8, 0, r), (x + 1.5, 14.6, 4))
for i, (y, w) in enumerate(((22, 5), (20, 5), (18.2, 4))):
	m.cube("l_arm", (-7.8 - i * .5, y, -3 + i * .3), (w, 3, 6 - i), "feather", (0, 0, -14 - 5 * i), (-5, 22.5, 0))

# Kepala: kerudung dalam dengan ujung jatuh ke belakang, poni perak menyamping, topeng
head(m)
m.cube("head", (-4.3, 23.4, -4.7), (8, 3, 2), "plum")
m.cube("head", (-1, 24.2, -5.2), (2, 2, 1), "night")
m.cube("head", (-4.5, 31.4, -5), (9, 1, 9), "night")
m.cube("head", (-3.5, 32.3, -3.8), (7, 1, 8), "night")
m.cube("head", (4, 24.6, -4.6), (1, 7, 9), "nighthem", mirror=True)
m.cube("head", (-4.5, 24, 3.8), (9, 8, 1), "night")
m.cube("head", (-4.4, 30.6, -5.6), (9, 1, 1), "plum")
m.cube("head", (-1, 31.2, -6), (2, 2, 1), "night", (0, 0, 45))
for x, y, w, h, r in ((-3.9, 28.6, 3, 3, 12), (-1.6, 28.8, 3, 2, 18), (1.2, 28.2, 2, 3, -6), (2.9, 26.6, 1, 4, -4)):
	m.cube("head", (x, y, -4.8), (w, h, 1), "hair", (0, 0, r), (x + 1, 31, -4.5))
m.cube("hood", (-3.6, 28.6, 4), (7, 5, 3), "night", (-14, 0, 0), (0, 31, 4))
m.cube("hood", (-2.6, 27.6, 6.4), (5, 4, 3), "night", (-30, 0, 0), (0, 30, 6))
m.cube("hood", (-1.5, 26.6, 9), (3, 3, 3), "night", (-44, 0, 0), (0, 29, 8))
m.cube("hood", (-1, 26, 11.6), (2, 2, 2), "plum", (-44, 0, 0), (0, 29, 8))

# Lengan dibalut, pelindung perak di kanan saja
m.limb("arm", (3.4, 17, -1.5), (3, 6, 3), "night")
m.limb("elbow", (3.8, 13, -1.5), (3, 5, 3), "wrap")
m.limb("elbow", (3.9, 11.2, -1.2), (3, 2, 3), "leather")
m.cube("r_arm", (3.2, 20.8, -2), (4, 3, 4), "leather", (0, 0, 8), (4.8, 22.5, 0))
m.cube("r_arm", (4, 22.4, -2.4), (4, 1, 5), "silver", (0, 0, 14), (4.8, 22.5, 0))
m.cube("r_elbow", (6, 12.8, -1.9), (1, 5, 4), "silver")
m.cube("r_elbow", (6.4, 14.2, -0.6), (1, 2, 1), "shade")

# Kaki: celana gelap, balutan sampai betis, sepatu lunak
m.limb("leg", (0.4, 6, -1.5), (3, 6, 3), "night")
m.limb("leg", (0.2, 8, -1.8), (3, 1, 4), "leather")
m.limb("knee", (0.4, 1, -1.4), (3, 6, 3), "wrap")
m.limb("knee", (0.3, 5, -2), (3, 2, 1), "silver")
m.limb("knee", (0.3, 0, -3), (3, 2, 5), "leather")

# Belati lengkung: tiga ruas yang makin membengkok, mata ungunya menyala
for s, x in (("r", 5.3), ("l", -5.3)):
	b = s + "_dagger"
	m.cube(b, (x - .5, 12, -2), (1, 1, 5), "leather")
	m.cube(b, (x - 1, 11.5, 2.6), (2, 2, 1), "silver")
	m.cube(b, (x - 1, 11, -3), (2, 3, 1), "silver")
	for y, z, length, bend in ((11.5, -7.8, 5, 0), (12.3, -11.6, 4, 14), (13.7, -14.8, 4, 30)):
		m.cube(b, (x - .5, y, z), (1, 2, length), "steel", (-bend, 0, 0))
		m.cube(b, (x - .5, y - .7, z), (1, 1, length), "shade", (-bend, 0, 0))

STANCE = {"hips.position": (0, -1, 0), "chest": (14, -14, 0), "head": (-10, 14, 0), "r_arm": (-14, 0, -20), "r_elbow": (-66, 0, 0), "r_dagger": (206, 0, 0), "l_arm": (-34, 0, 16), "l_elbow": (-72, 0, 0), "l_dagger": (206, 0, 0),
	"r_leg": (18, -14, 0), "r_knee": (18, 0, 0), "l_leg": (-26, 8, 0), "l_knee": (26, 0, 0), "cape": (-6, 0, 0), "cape_low": (4, 0, 0)}
dark = lambda s, base, k=1: {"cape_low": sway(s, (base, 0, 0), (6 * k, 0, 3 * k), .35), "hood": sway(s, (base * .3, 0, 0), (3 * k, 4 * k, 0), .3)}
idle(m, STANCE, dark(4, 6))
# Lari ninja: badan rendah, kedua tangan terseret di belakang
walk(m, {**STANCE, "chest": (0, 0, 0), "head": (0, 0, 0), "r_arm": (52, 0, -16), "r_elbow": (-14, 0, 0), "r_dagger": (150, 0, 0), "l_arm": (52, 0, 16), "l_elbow": (-14, 0, 0), "l_dagger": (150, 0, 0)}, dark(.6, 34, .8), .6, 42, .4, 28)

# Tusukan Belakang: menghilang di tick 4 (0,2 detik), lalu menikam dari belakang di tick 9 (0,45 detik)
LOW = {"hips.position": (0, -4, 0), "r_leg": (-50, -14, 0), "r_knee": (80, 0, 0), "l_leg": (-60, 10, 0), "l_knee": (70, 0, 0)}
LUNGE = {"hips.position": (0, -3, -3), "l_leg": (-52, 6, 0), "l_knee": (46, 0, 0), "r_leg": (44, -8, 0), "r_knee": (10, 0, 0)}
STAB = {**LUNGE, "chest": (24, -30, 0), "head": (-18, 26, 0), "r_arm": (-86, 0, 14), "r_elbow": (-4, 0, 0), "r_dagger": (88, 0, 0), "l_arm": (44, 0, 30), "l_elbow": (-30, 0, 0), "cape": (30, 0, 0), "cape_low": (44, 0, 0), "hood": (26, 0, 0)}
action(m, "cast", .95, STANCE, [
	(.14, "ease_in", {**LOW, "chest": (40, 0, 0), "head": (-24, 0, 0), "r_arm": (-50, 0, 30), "r_elbow": (-90, 0, 0), "l_arm": (-50, 0, -30), "l_elbow": (-90, 0, 0)}),
	(.3, "ease_in", {**LOW, "hips.position": (0, 0, 2), "chest": (-10, 50, 0), "head": (4, -44, 0), "r_arm": (-120, 0, -40), "r_elbow": (-80, 0, 0), "r_dagger": (120, 0, 0), "l_arm": (-50, 0, -10), "cape_low": (-10, 0, 0)}),
	(.45, "ease_out", STAB), (.66, "ease_in_out", {**STAB, "cape": (8, 0, 0), "cape_low": (14, 0, 0), "hood": (6, 0, 0)})])

# Tarian Bayangan (LioShadowDance): mengangkat kedua belati, tenggelam di 1,9 detik (tick 38), lalu jatuh dari atas menikam di 5,2 detik (tick 104)
RAISE = {"hips.position": (0, -1, 0), "chest": (6, 0, 0), "head": (6, 0, 0), "r_arm": (-64, 0, 14), "r_elbow": (-50, 0, 0), "r_dagger": (30, -40, 0), "l_arm": (-64, 0, -14), "l_elbow": (-50, 0, 0), "l_dagger": (30, 40, 0), "r_leg": (4, -10, 0), "l_leg": (-4, 10, 0), "cape": (16, 0, 0), "cape_low": (24, 0, 0)}
SINK = {**LOW, "root.position": (0, -34, 0), "chest": (44, 0, 0), "head": (-10, 0, 0), "r_arm": (-60, 0, 30), "r_elbow": (-80, 0, 0), "l_arm": (-60, 0, -30), "l_elbow": (-80, 0, 0), "cape": (40, 0, 0), "cape_low": (60, 0, 0)}
DIVE = {"root.position": (0, 52, 0), "chest": (-20, 0, 0), "head": (24, 0, 0), "r_arm": (-160, 0, -16), "r_elbow": (-40, 0, 0), "r_dagger": (110, 0, 0), "l_arm": (-160, 0, 16), "l_elbow": (-40, 0, 0), "l_dagger": (110, 0, 0), "r_leg": (-20, 0, 0), "r_knee": (80, 0, 0), "l_leg": (-50, 0, 0), "l_knee": (90, 0, 0), "cape": (60, 0, 0), "cape_low": (40, 0, 0), "hood": (30, 0, 0)}
LAND = {**LUNGE, "hips.position": (0, -6, 0), "chest": (44, 0, 0), "head": (-24, 0, 0), "r_arm": (-50, 0, -8), "r_elbow": (-10, 0, 0), "r_dagger": (52, 0, 0), "l_arm": (-50, 0, 8), "l_elbow": (-10, 0, 0), "l_dagger": (52, 0, 0), "l_leg": (-70, 6, 0), "l_knee": (80, 0, 0), "r_leg": (20, -8, 0), "r_knee": (60, 0, 0), "cape": (-6, 0, 0), "cape_low": (50, 0, 0)}
action(m, "ultimate", 6.6, STANCE, [(.5, "ease_out", RAISE), (1.1, "ease_in_out", {**RAISE, "head": (-4, 0, 0), "cape_low": (44, 0, 6)}), (1.5, "ease_in_out", {**RAISE, "head": (-4, 0, 0), "cape_low": (26, 0, -6)}), (1.95, "ease_in", SINK),
	(4.9, "linear", SINK), (4.95, "ease_in", DIVE), (5.2, "ease_out", LAND), (5.9, "ease_in_out", {**LAND, "cape_low": (12, 0, 0)})])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 225 and b - g > 40)
