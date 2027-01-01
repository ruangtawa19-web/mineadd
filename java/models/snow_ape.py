"""Kera Salju: mob zona Frost. Makaka salju sebesar gorila: muka merah telanjang dengan alis menonjol, mantel putih tebal, bahu berkerak es. Melempar bongkahan salju dua tangan."""
from gerak import hold, sway
from monster import act, art, biped, bone, flesh, front, glow, stand, stride, topple

FUR = ("fill = fur; grain = grains.clustered; pattern blotch { paint = fill.shadow; scale = (2px, 3px, 2px); density = 0.2; phase = 3; } "
	"pattern border { paint = fill.shadow; width = 1px; edges = bottom; } pattern ao { strength = 0.6; radius = 4u; }")
m = biped("snow_ape", {
	"fur": "(#8fa3b8, #d5e0ea, #ffffff)", "under": "(#5e7086, #93a7bc, #c4d4e2)", "skin": "(#8a3038, #cc5a58, #f0968a)",
	"ice": "(#5cb8e6, #a8ecff, #f0feff)", "fang": "(#b8ac90, #ece2c6, #fffaea)", "eye": "#ffd86a", "nose": "#5a1c26",
}, {"fur": FUR, "under": FUR.replace("fill = fur", "fill = under"), "skin": flesh("skin", density=.1), "ice": glow("ice"), "fang": bone("fang")},
	[art("muka", ["......", "eb..be", "......", "..nn.."], {"e": "eye", "b": "black", "n": "nose"})], shoulder=8, hip=3, leg=8, neck=22)

# Badan gorila: dada lebar, pinggang sempit
m.cube("hips", (-5, 7, -3), (10, 6, 7), "under")
m.cube("chest", (-6, 12, -4), (12, 6, 9), "fur")
m.cube("chest", (-8, 16, -5), (16, 8, 10), "fur")
m.cube("chest", (-5, 13, -5.6), (10, 8, 2), "under")
m.cube("chest", (-6, 22, 0), (12, 4, 6), "fur")
m.cube("hips", (-1, 9, 4), (2, 3, 2), "under")
# Kerak es di punggung dan bahu
for x, y, z, h, rx, rz in ((-3, 24, 3, 6, 24, 10), (0, 25, 4, 8, 30, 0), (3, 24, 3, 5, 24, -12), (-1, 19, 5, 5, 60, 0)):
	m.cube("chest", (x, y, z), (2, h, 2), "ice", (rx, 0, rz), (x + 1, y, z + 1))

# Kepala menempel di dada, surai pipi
m.cube("head", (-4, 21, -9), (8, 8, 7), "fur")
m.cube("head", (-3, 21.4, -10), (6, 6, 2), "skin", chart=front("muka", 0, 1))
m.cube("head", (-4, 26, -10.6), (8, 2, 3), "fur")
m.cube("head", (3.4, 20, -8.6), (2, 7, 5), "fur", (0, 0, -8), mirror=True)
m.cube("head", (-2, 21, -11.4), (4, 3, 2), "skin")
m.cube("jaw", (-2.5, 19, -11), (5, 3, 5), "skin")
m.cube("jaw", (1.2, 21, -11.4), (1, 2, 1), "fang", mirror=True)
m.cube("head", (-2.4, 28, -8), (5, 2, 6), "fur", (-10, 0, 0))

# Lengan panjang sampai lantai, sarung es di buku jari
m.limb("arm", (6.4, 14, -3), (6, 10, 6), "fur")
m.limb("arm", (7, 22, -3.4), (6, 3, 7), "ice", (0, 0, -14))
m.limb("elbow", (6, 6, -3.4), (6, 10, 7), "fur")
m.limb("elbow", (6.6, 3, -3), (5, 4, 5), "skin")
m.limb("elbow", (6.2, 2, -4), (6, 3, 3), "ice")
# Kaki pendek
m.limb("leg", (1, 3, -3), (5, 6, 6), "fur")
m.limb("knee", (1.4, 1, -2.6), (4, 4, 5), "under")
m.limb("knee", (1, 0, -5), (5, 2, 7), "skin")

STANCE = {"chest": (24, 0, 0), "head": (-22, 0, 0), "r_arm": (-34, 0, 8), "l_arm": (-34, 0, -8), "r_elbow": (8, 0, 0), "l_elbow": (8, 0, 0), "r_leg": (-8, 0, 8), "l_leg": (-8, 0, -8), "r_knee": (10, 0, 0), "l_knee": (10, 0, 0)}
stand(m, STANCE)
# Berjalan bertumpu buku jari
stride(m, STANCE, {"r_arm": sway(1, (-34, 0, 8), (24, 0, 0)), "l_arm": sway(1, (-34, 0, -8), (-24, 0, 0))}, 1, 28, .9, 6)
UP = {**STANCE, "chest": (-14, 0, 0), "head": (6, 0, 0), "jaw": (30, 0, 0), "r_arm": (-165, 0, -10), "l_arm": (-165, 0, 10), "r_elbow": (-30, 0, 0), "l_elbow": (-30, 0, 0), "hips.position": (0, 1, 1)}
SLAM = {**STANCE, "chest": (44, 0, 0), "head": (-30, 0, 0), "jaw": (12, 0, 0), "r_arm": (-74, 0, -6), "l_arm": (-74, 0, 6), "r_elbow": (-4, 0, 0), "l_elbow": (-4, 0, 0), "hips.position": (0, -1.5, -4)}
# Hantaman dua tinju: kena di 0,5 detik (tick 10)
act(m, "attack", 1, STANCE, [(.32, "ease_in", UP), (.5, "ease_out", SLAM), (.66, "ease_in_out", SLAM)])
# Bongkahan salju: meraup lantai 0,45 detik, diangkat, lepas di 1 detik (tick 20)
SCOOP = {**STANCE, "chest": (52, 0, 0), "head": (-30, 0, 0), "r_arm": (-52, 0, -14), "l_arm": (-52, 0, 14), "r_elbow": (-10, 0, 0), "l_elbow": (-10, 0, 0), "hips.position": (0, -2, 0)}
act(m, "special", 1.7, STANCE, [(.4, "ease_in_out", SCOOP), (.55, "linear", SCOOP), (.85, "ease_in_out", {**UP, "chest": (-24, 0, 0), "r_arm": (-190, 0, -12), "l_arm": (-190, 0, 12)}), (1, "ease_in", {**SLAM, "r_arm": (-110, 0, -12), "l_arm": (-110, 0, 12), "chest": (28, 0, 0)}), (1.25, "ease_in_out", SLAM)])
topple(m, STANCE, 6)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 215 and b - r > 45)
