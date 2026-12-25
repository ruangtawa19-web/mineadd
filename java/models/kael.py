"""Kael, pendekar angin: rambut hitam dikuncir, syal toska panjang, satu bahu berzirah, pedang lebar bermata cahaya angin."""
from gerak import sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("kael", {
	"skin": "(#c98f74, #ecbd9b, #fcdcbf)",
	"hair": "(#14161f, #262b3b, #454f69)",
	"coat": "(#1b2338, #2c3a59, #465980)",
	"linen": "(#a9a19b, #dcd4c7, #f8f2e4)",
	"scarf": "(#13666b, #21a09b, #63d9c3)",
	"steel": "(#525c70, #8f9cae, #dbe4ea)",
	"gold": "(#80552e, #c18f45, #edc977)",
	"leather": "(#35242a, #5a3e37, #86604a)",
	"wind": "(#52e0d0, #a4fff0, #eafffb)",
	"iris": "#17a39b", "lip": "#b8765f", "scar": "#b97a66",
}, {
	"skin": "fill = skin;", "hair": strands("hair"), "coat": cloth("coat"), "coathem": cloth("coat", "gold"), "linen": cloth("linen"),
	"scarf": cloth("scarf"), "scarfhem": cloth("scarf", "gold"), "steel": metal("steel"), "gold": metal("gold"), "leather": cloth("leather"), "wind": "fill = wind; grain = grains.clustered;",
}, [face("hair", "iris", "lip", "rect luka { at = (6px, 2px); size = (1px, 2px); fill = scar; }")])
m.joint("sword", (5.5, 12.5, 0), "r_elbow")
m.joint("hair", (0, 30, 4), "head")
m.joint("hair_low", (0, 24, 6), "hair")
m.joint("scarf", (-2, 23, 3), "chest")
m.joint("scarf_low", (-2, 16, 4), "scarf")

# Badan: mantel terbuka dengan tali kulit menyilang
m.cube("chest", (-3.5, 13, -2), (7, 11, 4), "coat")
m.cube("chest", (-1.5, 14, -2.4), (3, 9, 1), "linen")
m.cube("chest", (-4, 13, -2.7), (2, 10, 5), "coat", mirror=True)
m.cube("chest", (-0.5, 12.6, -3.2), (1, 12, 1), "leather", (0, 0, 36), (0, 18.4, -3))
m.cube("chest", (-1, 17.4, -3.6), (2, 2, 1), "gold", (0, 0, 36), (0, 18.4, -3))
m.cube("hips", (-4.2, 11.4, -2.7), (8, 2, 5), "leather")
m.cube("hips", (-1, 11.2, -3.2), (2, 2, 1), "gold")
m.cube("hips", (-3.5, 11, -2), (7, 1, 4), "coat")
m.cube("skirt_front", (1, 4, -2.8), (3, 9, 1), "coathem", (-5, 0, 4), (2, 12.5, -2), mirror=True)
m.cube("skirt_back", (0.2, 1, 1.8), (4, 12, 1), "coathem", (9, 0, 4), (0, 12.5, 2), mirror=True)
m.limb("skirt", (3.2, 3, -2.5), (1, 10, 5), "coathem", (0, 0, 7), (3.5, 12.5, 0))
m.cube("hips", (-5.4, 9.6, -5), (1, 2, 18), "leather", (-24, 0, 0), (-5, 11, 0))
m.cube("hips", (-5.7, 9.3, -5.6), (2, 3, 2), "gold", (-24, 0, 0), (-5, 11, 0))
m.cube("hips", (-5.7, 9.3, 11.4), (2, 3, 2), "gold", (-24, 0, 0), (-5, 11, 0))

# Syal: lilitan leher tebal dan dua ekor yang berkibar
m.cube("chest", (-4.4, 22.4, -3.6), (9, 2, 7), "scarf")
m.cube("chest", (-3.6, 21.2, -4), (7, 2, 2), "scarf", (0, 0, -8), (0, 22, -3))
m.cube("scarf", (-4, 15.6, 3), (3, 8, 1), "scarf", (8, 0, -5), (-2, 23, 3))
m.cube("scarf", (-0.6, 17, 3.3), (3, 6, 1), "scarfhem", (12, 0, 8), (0, 23, 3))
m.cube("scarf_low", (-3.4, 7, 4), (3, 9, 1), "scarfhem", (10, 0, -3), (-2, 16, 4))

# Kepala: poni runcing ke satu sisi, kuncir tinggi
head(m)
m.cube("head", (-4.4, 30, -4.4), (9, 3, 9), "hair")
m.cube("head", (-4.4, 26, 0.6), (9, 5, 4), "hair")
m.cube("head", (3.7, 26, -2.4), (1, 5, 4), "hair", mirror=True)
for x, y, w, h, r in ((-4.4, 28.4, 3, 3, 10), (-2, 28, 2, 3, 16), (0.2, 28.6, 2, 2, 20), (2.2, 28.2, 2, 3, -8)):
	m.cube("head", (x, y, -4.9), (w, h, 1), "hair", (0, 0, r), (x + 1, 31, -4.5))
m.cube("head", (-3, 32.4, -3), (3, 2, 4), "hair", (18, 0, 12), (-1, 32, 0))
m.cube("head", (0.4, 32.4, -2), (3, 2, 4), "hair", (26, 0, -10), (1, 32, 0))
m.cube("hair", (-1.5, 29.6, 4), (3, 3, 2), "scarf")
m.cube("hair", (-2, 24, 5), (4, 8, 3), "hair", (10, 0, 0), (0, 31, 5))
m.cube("hair_low", (-1.5, 17, 6.4), (3, 7, 2), "hair")
m.cube("hair_low", (-0.5, 15, 6.8), (1, 2, 1), "hair")

# Lengan: kanan lengan baju dan pelindung kulit, kiri berzirah
m.limb("arm", (3.6, 17, -1.5), (3, 6, 3), "coat")
m.limb("elbow", (4, 11.4, -1), (3, 2, 2), "skin")
m.limb("elbow", (3.7, 13, -1.6), (3, 5, 3), "linen")
m.cube("r_elbow", (3.4, 13.4, -1.9), (4, 3, 4), "leather")
m.cube("r_arm", (3.3, 20.6, -2), (4, 3, 4), "coathem", (0, 0, 7), (5, 22, 0))
m.cube("l_arm", (-8.4, 20.6, -3), (5, 3, 6), "steel", (0, 0, -10), (-5, 22, 0))
m.cube("l_arm", (-8.6, 18.6, -2.5), (4, 3, 5), "steel", (0, 0, -16), (-5, 22, 0))
m.cube("l_arm", (-7.8, 23.4, -2.5), (4, 1, 5), "gold", (0, 0, -10), (-5, 22, 0))
m.cube("l_elbow", (-7.2, 12.6, -2), (4, 4, 4), "steel")
m.cube("l_elbow", (-7.4, 16, -2.2), (4, 1, 4), "gold")

# Kaki
m.limb("leg", (0.6, 6, -1.4), (3, 6, 3), "coat")
m.limb("knee", (0.5, 1, -1.5), (3, 6, 3), "leather")
m.limb("knee", (0.3, 2, -2), (3, 4, 1), "steel")
m.limb("knee", (0.1, 6, -1.9), (4, 1, 4), "gold")
m.limb("knee", (0.4, 0, -3.2), (3, 2, 5), "leather")

# Pedang: punggung baja, mata cahaya di sisi bawah
m.cube("sword", (5, 12, -2), (1, 1, 7), "leather")
m.cube("sword", (4.5, 11.5, 4.6), (2, 2, 2), "gold")
m.cube("sword", (4.5, 10, -3.4), (2, 5, 2), "gold")
m.cube("sword", (4.4, 14.4, -5), (2, 1, 3), "gold", (-24, 0, 0), (5.5, 15, -3))
m.cube("sword", (5, 11, -23), (1, 3, 20), "steel")
m.cube("sword", (4.8, 13.4, -20), (1, 1, 17), "leather")
m.cube("sword", (5.1, 10.2, -22), (1, 1, 19), "wind")
m.cube("sword", (5, 11.6, -26), (1, 2, 3), "steel")
m.cube("sword", (5.1, 10.8, -25), (1, 1, 3), "wind")
m.cube("sword", (4.5, 11.7, -5), (2, 2, 2), "wind")

STANCE = {"r_arm": (8, 0, 12), "r_elbow": (-24, 0, 0), "sword": (48, 0, 0), "l_arm": (-6, 0, -8), "l_elbow": (-22, 0, 0), "r_leg": (8, -8, 0), "l_leg": (-10, 4, 0), "l_knee": (8, 0, 0),
	"chest": (2, -10, 0), "head": (0, 10, 0), "scarf": (6, 0, 0), "scarf_low": (4, 0, 0), "hair": (4, 0, 0), "cape": (0, 0, 0)}
wind = lambda s, base, k=1: {"scarf": sway(s, (base, 0, 0), (5 * k, 6 * k, 3 * k), .2), "scarf_low": sway(s, (base * .5, 0, 0), (8 * k, 8 * k, 4 * k), .4), "hair": sway(s, (base * .5, 0, 0), (3 * k, 0, 2 * k), .25), "hair_low": sway(s, (base * .4, 0, 0), (5 * k, 0, 4 * k), .45)}
idle(m, STANCE, wind(4, 12))
# Berlari rendah dengan pedang terseret di belakang
walk(m, {**STANCE, "r_arm": (34, 0, 14), "r_elbow": (-14, 0, 0), "sword": (96, 0, 0)}, {**wind(.7, 48, .8), "l_arm": sway(.7, (0, 0, -10), (-34, 0, 0)), "l_elbow": sway(.7, (-46, 0, 0), (-10, 0, 0))}, .7, 38, .5, 14)

# Tebasan Ganda: mengenai di 0,3 dan 0,55 detik
low = {"r_leg": (26, -8, 0), "r_knee": (14, 0, 0), "l_leg": (-36, 4, 0), "l_knee": (34, 0, 0), "hips.position": (0, -2, -1), "scarf": (44, 0, 0), "scarf_low": (24, 0, 0), "hair": (24, 0, 0), "hair_low": (18, 0, 0), "skirt_back": (24, 0, 0)}
action(m, "cast", 1, STANCE, [
	(.18, "ease_in", {"chest": (-6, 44, 0), "head": (4, -38, 0), "r_arm": (-150, 0, 26), "r_elbow": (-46, 0, 0), "sword": (0, 0, 0), "l_arm": (-60, 0, 10), "l_elbow": (-30, 0, 0), "hips.position": (0, -1, 1)}),
	(.3, "ease_out", {**low, "chest": (18, -44, 0), "head": (-14, 38, 0), "r_arm": (-52, 0, -34), "r_elbow": (-8, 0, 0), "sword": (84, 0, 0), "l_arm": (36, 0, -30), "l_elbow": (-20, 0, 0)}),
	(.42, "ease_in", {**low, "chest": (14, -54, 0), "head": (-10, 46, 0), "r_arm": (-50, 0, -50), "r_elbow": (-40, 0, 0), "sword": (70, 0, -70), "l_arm": (30, 0, -34), "l_elbow": (-20, 0, 0)}),
	(.55, "ease_out", {**low, "chest": (4, 48, 0), "head": (-4, -40, 0), "r_arm": (-84, 0, 62), "r_elbow": (-6, 0, 0), "sword": (84, 0, -80), "l_arm": (-40, 0, -10), "l_elbow": (-50, 0, 0)}),
	(.72, "ease_in_out", {**low, "chest": (4, 44, 0), "head": (-4, -36, 0), "r_arm": (-78, 0, 58), "r_elbow": (-10, 0, 0), "sword": (84, 0, -60), "l_arm": (-30, 0, -10), "l_elbow": (-46, 0, 0), "scarf": (20, 0, 0)})])

# Seribu Tebasan (KaelThousandCuts): kuda-kuda, tebas beruntun tiap 0,25 detik dari 2 detik (tick 40), lalu menyarungkan pedang di 5,4 detik (tick 108) saat semua luka terbuka
READY = {"hips.position": (0, -3, 0), "chest": (22, 36, 0), "head": (-16, -34, 0), "r_arm": (-20, 0, -40), "r_elbow": (-60, 0, 0), "sword": (40, 0, 90), "l_arm": (10, 0, -20), "l_elbow": (-50, 0, 0),
	"r_leg": (-40, -8, 0), "r_knee": (40, 0, 0), "l_leg": (36, 4, 0), "l_knee": (14, 0, 0), "scarf": (50, 0, 0), "scarf_low": (20, 0, 0), "hair": (20, 0, 0)}
CUTS = [{**low, "chest": (16, -46, 0), "head": (-12, 40, 0), "r_arm": (-60, 0, -36), "r_elbow": (-6, 0, 0), "sword": (86, 0, 0), "l_arm": (40, 0, -30)},
	{**low, "chest": (2, 50, 0), "head": (-2, -42, 0), "r_arm": (-88, 0, 64), "r_elbow": (-6, 0, 0), "sword": (84, 0, -80), "l_arm": (-40, 0, -14)},
	{**low, "chest": (-10, 0, 0), "head": (6, 0, 0), "r_arm": (-168, 0, 6), "r_elbow": (-10, 0, 0), "sword": (70, 0, 0), "l_arm": (30, 0, -40)}]
SHEATH = {"hips.position": (0, -1, 0), "chest": (6, 24, 0), "head": (10, -18, 0), "r_arm": (-34, -40, -30), "r_elbow": (-62, 0, 0), "sword": (170, 0, 0), "l_arm": (4, 0, -14), "l_elbow": (-44, 0, 0), "scarf": (10, 0, 0)}
action(m, "ultimate", 6.6, STANCE, [(.6, "ease_in_out", READY), (1.85, "ease_in", {**READY, "hips.position": (0, -4, 0), "scarf": (64, 0, 0)})]
	+ [(round(2 + .25 * i, 2), "ease_out", CUTS[i % 3]) for i in range(12)]
	+ [(5, "ease_in_out", {**SHEATH, "sword": (120, 0, 0), "scarf": (30, 0, 0)}), (5.4, "ease_out", SHEATH), (6.1, "ease_in_out", {**SHEATH, "scarf": (24, 0, 0), "scarf_low": (14, 0, 0)})])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 215 and b > 195 and g - r > 15)
