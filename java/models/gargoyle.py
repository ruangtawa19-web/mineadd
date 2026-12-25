"""Gargoyle: mob baru. Patung batu bersayap yang membungkuk di atas tinjunya. Melompat tinggi lalu menghantam, dan membatu sambil memulihkan diri."""
from gerak import hold, sway
from monster import act, art, biped, die, front, glow, rock, stand, stride

m = biped("gargoyle", {
	"stone": "(#2f2a3d, #575069, #8f88a3)",
	"dark": "(#1d1927, #38314a, #5f5678)",
	"horn": "(#5f586e, #9c94aa, #d8d2dc)",
	"umbra": "(#8a3df0, #c890ff, #f6e8ff)",
	"moss": "(#2a3a3c, #48635c, #7a9a86)",
	"eye": "#f6e8ff", "rim": "#c890ff",
}, {
	"stone": rock("stone", "moss", .1), "dark": rock("dark"), "horn": rock("horn"), "umbra": glow("umbra"), "web": "fill = dark; pattern stripe { paint = fill.shadow; axis = x; period = 4px; width = 1px; } pattern border { paint = fill.light; width = 1px; edges = top; } pattern ao { strength = 0.5; radius = 4u; }",
}, [art("wajah", ["bbb..bbb", "breb.erb".replace(".", "b"), "........", ".h....h.", "bhbbbbhb"], {"b": "black", "e": "eye", "r": "rim", "h": "eye"})], shoulder=8, hip=3.4, leg=11, neck=24)
m.joint("tail", (0, 11, 3), "hips")
m.joint("tail2", (0, 8, 10), "tail")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_wing", (4 * x, 23, 4), "chest")
	m.joint(s + "_tip", (14 * x, 28, 6), s + "_wing")

# Badan segitiga: dada dan bahu raksasa, pinggang sempit
m.cube("hips", (-4, 9, -2.6), (8, 5, 6), "dark")
m.cube("chest", (-4, 13, -2.6), (8, 5, 6), "stone")
m.cube("chest", (-7, 17, -4), (14, 7, 9), "stone")
m.cube("chest", (-5, 18, -4.8), (4, 4, 1), "stone")
m.cube("chest", (1, 18, -4.8), (4, 4, 1), "stone")
m.cube("chest", (-1, 14, -3.2), (2, 5, 1), "umbra")
m.cube("chest", (-6, 23.4, -3), (12, 2, 7), "dark")

# Kepala: dahi berat, rahang maju, tanduk domba
m.cube("head", (-4, 23, -9), (8, 7, 8), "stone", chart=front("wajah", 0, 1))
m.cube("head", (-4.6, 28, -9.8), (9, 2, 6), "dark")
m.cube("jaw", (-3.4, 21.6, -9.6), (7, 2, 7), "dark")
m.cube("jaw", (1.8, 23, -9.8), (1, 3, 1), "horn", mirror=True)
m.cube("head", (3.6, 28, -6), (4, 3, 3), "horn", (0, 0, -16), mirror=True)
m.cube("head", (6.6, 24.6, -7), (3, 5, 3), "horn", (0, 0, 10), mirror=True)
m.cube("head", (6.4, 23.4, -10), (2, 2, 4), "horn", mirror=True)
m.cube("head", (3.8, 25, -3), (1, 3, 5), "stone", (0, 30, 0), mirror=True)

# Lengan gorila, kepalan menyentuh lantai saat membungkuk
m.limb("arm", (6.4, 16, -3), (5, 9, 6), "stone")
m.limb("arm", (7, 24, -2.4), (5, 2, 5), "dark", (0, 0, 10))
m.limb("elbow", (6, 9, -3), (5, 9, 6), "stone")
m.limb("elbow", (5.6, 5, -3.6), (6, 5, 7), "dark")
for z in (-3.6, -1.2, 1.2):
	m.limb("elbow", (6.4, 4, z - .4), (4, 2, 2), "horn")

# Kaki pendek bercakar
m.limb("leg", (1, 5, -2.6), (5, 7, 6), "stone")
m.limb("knee", (1.6, 1, -2), (4, 5, 4), "stone")
m.limb("knee", (1.2, 0, -5), (5, 2, 7), "dark")
for x in (1.4, 4.2):
	m.limb("knee", (x, 0, -6.4), (1, 1, 2), "horn")

# Sayap terlipat: tulang dan selaput batu, ujungnya berkait
m.limb("wing", (3.6, 22.6, 3.6), (11, 2, 2), "stone", (0, 0, -24), (4, 23, 4))
m.limb("wing", (5, 15, 5), (9, 11, 1), "web", (0, 0, -10), (5, 24, 5))
m.limb("tip", (13, 27, 5), (2, 4, 2), "horn", (0, 0, -10))
m.limb("tip", (13, 14, 5.2), (2, 14, 2), "stone")
m.limb("tip", (14.6, 12, 5.8), (6, 15, 1), "web")
m.limb("tip", (20, 9, 5.4), (1, 15, 2), "stone")
m.limb("tip", (15, 15, 5.5), (1, 6, 1), "umbra")

# Ekor berujung sekop
m.cube("tail", (-1.5, 9.4, 3), (3, 3, 8), "stone")
m.cube("tail2", (-1, 7.4, 9.6), (2, 2, 8), "stone")
m.cube("tail2", (-2.5, 7.4, 17), (5, 2, 4), "horn")

STANCE = {"hips.position": (0, -1, 1), "chest": (32, 0, 0), "head": (-28, 0, 0), "r_arm": (-44, 0, -10), "l_arm": (-44, 0, 10), "r_elbow": (-14, 0, 0), "l_elbow": (-14, 0, 0), "r_leg": (-26, 0, -4), "l_leg": (-26, 0, 4), "r_knee": (32, 0, 0), "l_knee": (32, 0, 0),
	"r_wing": (0, -30, 0), "l_wing": (0, 30, 0), "r_tip": (0, -40, 0), "l_tip": (0, 40, 0), "tail": (0, 0, 0), "tail2": (16, 0, 0)}
stand(m, STANCE, {"tail": sway(4, (0, 0, 0), (2, 12, 0), .1), "tail2": sway(4, (16, 0, 0), (3, 16, 0), .8), "r_wing": sway(4, (0, -30, 0), (0, 5, 0), .1), "l_wing": sway(4, (0, 30, 0), (0, -5, 0), .1)})
stride(m, STANCE, {"tail": sway(1.1, (0, 0, 0), (0, 10, 0)), "tail2": sway(1.1, (16, 0, 0), (0, 14, 0), .8), "r_arm": sway(1.1, (-44, 0, -10), (26, 0, 0)), "l_arm": sway(1.1, (-44, 0, 10), (-26, 0, 0))}, 1.1, 22, .8, 4)
BACK = {**STANCE, "chest": (10, -36, 0), "head": (-10, 32, 0), "jaw": (24, 0, 0), "r_arm": (-120, 0, -50), "r_elbow": (-50, 0, 0), "r_wing": (0, 0, -10), "l_wing": (0, 0, 10)}
SWAT = {**STANCE, "hips.position": (0, -2, -4), "chest": (40, 40, 0), "head": (-36, -34, 0), "jaw": (10, 0, 0), "r_arm": (-76, 0, 24), "r_elbow": (-4, 0, 0), "l_arm": (-20, 0, 30), "r_wing": (0, -40, 0), "l_wing": (0, 40, 0)}
# Tamparan: kena di 0,5 detik (tick 10)
act(m, "attack", 1.05, STANCE, [(.32, "ease_in", BACK), (.5, "ease_out", SWAT), (.66, "ease_in_out", SWAT)])
# Lompatan: jongkok, lepas di 0,6 detik (tick 12), mendarat di sekitar 1,4 detik (tick 28)
CROUCH = {**STANCE, "hips.position": (0, -4, 2), "chest": (44, 0, 0), "head": (-44, 0, 0), "r_leg": (-60, 0, -8), "l_leg": (-60, 0, 8), "r_knee": (80, 0, 0), "l_knee": (80, 0, 0), "r_wing": (0, 10, -30), "l_wing": (0, -10, 30), "r_tip": (0, 0, 0), "l_tip": (0, 0, 0)}
SOAR = {**STANCE, "chest": (-6, 0, 0), "head": (-10, 0, 0), "jaw": (30, 0, 0), "r_arm": (-160, 0, -10), "l_arm": (-160, 0, 10), "r_elbow": (-20, 0, 0), "l_elbow": (-20, 0, 0), "r_leg": (30, 0, 0), "l_leg": (30, 0, 0), "r_wing": (0, 14, -30), "l_wing": (0, -14, 30), "r_tip": (0, 0, -20), "l_tip": (0, 0, 20), "tail": (-20, 0, 0)}
FLAP = {**SOAR, "r_wing": (0, 0, 24), "l_wing": (0, 0, -24), "r_tip": (0, 0, 20), "l_tip": (0, 0, -20)}
LAND = {**STANCE, "hips.position": (0, -4, -2), "chest": (56, 0, 0), "head": (-50, 0, 0), "r_arm": (-70, 0, -14), "l_arm": (-70, 0, 14), "r_elbow": (0, 0, 0), "l_elbow": (0, 0, 0), "r_leg": (-60, 0, -8), "l_leg": (-60, 0, 8), "r_knee": (78, 0, 0), "l_knee": (78, 0, 0), "r_wing": (0, 0, -34), "l_wing": (0, 0, 34)}
act(m, "special", 2.1, STANCE, [(.55, "ease_in", CROUCH), (.7, "ease_out", SOAR), (.9, "ease_in_out", FLAP), (1.1, "ease_in_out", SOAR), (1.35, "ease_in", {**FLAP, "chest": (20, 0, 0)}), (1.45, "ease_out", LAND), (1.75, "ease_in_out", LAND)])
SLAB = {**STANCE, "hips.position": (0, -8, -3), "hips": (60, 0, 10), "chest": (20, 0, 0), "head": (30, 20, 0), "r_arm": (-110, 0, -40), "l_arm": (-60, 0, 50), "r_wing": (0, 30, 20), "l_wing": (0, -10, -20), "r_leg": (0, 0, 0), "l_leg": (-10, 0, 0)}
die(m, STANCE, [(.3, "ease_in", {**STANCE, "chest": (0, 0, 8), "head": (-20, 0, 0), "jaw": (34, 0, 0)}), (.7, "ease_out", SLAB), (1, "linear", SLAB)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 225 and r > 130)
