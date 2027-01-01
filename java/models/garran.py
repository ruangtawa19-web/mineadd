"""Garran, perisai hidup: badan lebar berzirah pelat, janggut lebat, dan perisai menara berlambang gunung yang setinggi dadanya."""
from gerak import sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("garran", {
	"skin": "(#a86f58, #cf9474, #e9b795)",
	"steel": "(#4d5566, #858fa0, #c9d2da)",
	"mail": "(#2f3340, #4a5060, #6d7485)",
	"green": "(#1f3d38, #2f5f4f, #478468)",
	"gold": "(#87592c, #c99440, #f3cf73)",
	"beard": "(#4b2a22, #7d4630, #ab6b42)",
	"fur": "(#5b4a45, #8a7566, #bca78d)",
	"wood": "(#33232a, #574038, #7f5f49)",
	"stone": "(#5a6270, #8c95a0, #b9c1c6)",
	"snow": "(#b9c8d8, #e4edf2, #ffffff)",
	"rune": "(#5fe08a, #a6ffb8, #ecffe6)",
	"iris": "#3d6e58", "lip": "#a5604e",
}, {
	"skin": "fill = skin;", "rune": "fill = rune; grain = grains.clustered;", "steel": metal("steel"), "gold": metal("gold"), "stone": metal("stone"), "snow": metal("snow"),
	"mail": f"fill = mail; pattern stripe {{ paint = fill.shadow; axis = x; period = 2px; width = 1px; }} pattern stripe {{ paint = fill.light; axis = y; period = 3px; width = 1px; }} pattern ao {{ strength = 0.7; radius = 4u; }}",
	"green": cloth("green"), "greenhem": cloth("green", "gold"), "enamel": metal("green"),
	"beard": strands("beard"), "fur": strands("fur"), "wood": cloth("wood"), "leather": cloth("wood"),
}, [face("beard", "iris", "lip")], shoulder=6.5, hip=2.7)
m.joint("shield", (-7, 12.5, 0), "l_elbow")
m.joint("mace", (7, 12.5, 0), "r_elbow")
m.joint("beard", (0, 25, -4), "head")

# Badan: rompi hijau di atas zirah, sabuk tebal
m.cube("chest", (-5, 13, -3), (10, 10, 6), "mail")
m.cube("chest", (-5.5, 17, -3.5), (11, 6, 7), "steel")
m.cube("chest", (-2.5, 13.5, -4), (5, 9, 1), "green")
m.cube("chest", (-3.5, 16.5, -3.8), (1, 6, 1), "gold", mirror=True)
m.cube("chest", (-4.5, 22.4, -4), (9, 2, 8), "steel")
m.cube("chest", (-6.5, 21.6, -1.5), (13, 3, 6), "fur")
m.cube("chest", (-5.5, 20.4, 2.4), (11, 2, 2), "fur")
m.cube("hips", (-5.4, 11.3, -3.5), (11, 2, 7), "leather")
m.cube("hips", (-1.5, 10.8, -4.2), (3, 3, 1), "gold")
m.cube("hips", (-4, 11, -2.5), (8, 1, 5), "mail")
m.cube("skirt_front", (1.4, 7, -3.9), (4, 5, 1), "steel", (-7, 0, 5), (3, 12.5, -3), mirror=True)
m.cube("skirt_front", (-2, 4, -3.6), (4, 8, 1), "greenhem", (-4, 0, 0), (0, 12.5, -3))
m.cube("skirt_back", (-4.5, 4, 2.7), (9, 8, 1), "greenhem", (7, 0, 0), (0, 12.5, 2.5))
m.limb("skirt", (4.6, 7, -2.5), (1, 5, 5), "steel", (0, 0, 9), (5, 12.5, 0))
m.cube("cape", (-5.5, 5, 3), (11, 17, 1), "greenhem", (6, 0, 0), (0, 22, 3))

# Kepala: helm terbuka dengan pelindung hidung, kumis dan janggut berlapis
head(m)
m.cube("head", (-4.5, 29.4, -4.5), (9, 3, 9), "steel")
m.cube("head", (-3.5, 32, -3.5), (7, 1, 7), "steel")
m.cube("head", (-0.5, 32.4, -4), (1, 2, 8), "gold")
m.cube("head", (-5, 29, -5), (10, 1, 10), "gold")
m.cube("head", (3.7, 25, -2.4), (1, 5, 7), "steel", mirror=True)
m.cube("head", (-4, 25, 3.7), (8, 5, 1), "steel")
m.cube("head", (-4.4, 23, 2.6), (9, 3, 2), "mail")
m.cube("head", (-0.5, 27.4, -5), (1, 2, 1), "steel")
m.cube("beard", (-4.2, 22.4, -4.8), (8, 3, 3), "beard")
m.cube("beard", (-3, 20, -4.9), (6, 3, 2), "beard")
m.cube("beard", (-1.5, 18, -4.8), (3, 2, 2), "beard")
m.cube("beard", (-2, 19.4, -5.1), (4, 1, 2), "gold")
m.cube("beard", (0.4, 24.7, -5.3), (3, 1, 1), "beard", (0, 0, -14), (0.4, 25.5, -5), mirror=True)
m.cube("beard", (3.6, 24, -3.4), (1, 4, 2), "beard", mirror=True)

# Lengan: bahu pelat bersusun, sarung tangan besi
m.limb("arm", (5, 16.6, -2), (4, 6, 4), "mail")
m.limb("arm", (4.7, 20, -3), (6, 4, 6), "steel", (0, 0, 8), (6.5, 22, 0))
m.limb("arm", (5.4, 18, -2.5), (5, 3, 5), "steel", (0, 0, 13), (6.5, 22, 0))
m.limb("arm", (5.6, 23.4, -2), (4, 1, 4), "gold", (0, 0, 8), (6.5, 22, 0))
m.limb("elbow", (5, 12.5, -2), (4, 5, 4), "steel")
m.limb("elbow", (4.6, 16, -2.6), (5, 2, 5), "steel")
m.limb("elbow", (4.7, 14, -2.4), (5, 1, 5), "gold")
m.limb("elbow", (5.1, 10.6, -1.8), (4, 3, 4), "leather")

# Kaki berzirah
m.limb("leg", (0.7, 6, -2), (4, 6, 4), "mail")
m.limb("knee", (0.6, 1, -2.1), (4, 5, 4), "steel")
m.limb("knee", (0.2, 4.6, -2.7), (5, 3, 5), "steel")
m.limb("knee", (1.7, 5.2, -3.3), (2, 2, 1), "gold")
m.limb("knee", (0.4, 0, -3.8), (4, 2, 6), "steel")

# Perisai menara: tegak kalau lengan ditekuk, gunung bersalju timbul di mukanya
m.cube("shield", (-13, 2.5, -5), (12, 21, 1), "enamel")
m.cube("shield", (-14, 3, -5.5), (2, 20, 2), "steel")
m.cube("shield", (-2, 3, -5.5), (2, 20, 2), "steel")
m.cube("shield", (-13.5, 22.4, -5.6), (13, 2, 2), "steel")
m.cube("shield", (-10.5, 24, -5.4), (7, 2, 2), "steel")
m.cube("shield", (-13.5, 1.6, -5.6), (13, 2, 2), "steel")
m.cube("shield", (-10.5, 0, -5.4), (7, 2, 2), "steel")
m.cube("shield", (-8, 25, -5.8), (2, 2, 3), "gold")
for x, y, w, h, c in ((-12.4, 6, 11, 3, "stone"), (-11, 9, 8, 2, "stone"), (-9.6, 11, 6, 2, "stone"), (-8.6, 13, 4, 2, "snow"), (-7.6, 15, 2, 2, "snow"), (-12, 9, 2, 1, "snow")):
	m.cube("shield", (x, y, -6), (w, h, 1), c)
m.cube("shield", (-8.5, 18.1, -5.9), (3, 3, 1), "gold", (0, 0, 45))
m.cube("shield", (-8, 18.6, -6.3), (2, 2, 1), "rune", (0, 0, 45))
for x in (-13.6, -1.4):
	for y in (4, 12.5, 21):
		m.cube("shield", (x, y, -6), (1, 1, 1), "gold")
m.cube("shield", (-10, 11.5, -4), (6, 2, 3), "leather")

# Gada bersirip
m.cube("mace", (6.5, 12, -9), (1, 1, 14), "wood")
m.cube("mace", (6, 11.5, 4.4), (2, 2, 2), "gold")
m.cube("mace", (5.5, 11, -14), (3, 3, 5), "steel")
m.cube("mace", (4.5, 12, -13.4), (5, 1, 4), "steel")
m.cube("mace", (6.5, 10, -13.4), (1, 5, 4), "steel")
m.cube("mace", (6, 11.5, -15), (2, 2, 1), "rune")

# Perisai selalu diputar balik sebesar lengan, supaya tetap tegak
STANCE = {"r_arm": (6, 0, 10), "r_elbow": (-38, 0, 0), "mace": (46, 0, 0), "l_arm": (-10, 0, -24), "l_elbow": (-34, 0, 0), "shield": (44, 14, 24),
	"r_leg": (4, -6, 0), "l_leg": (-4, 6, 0), "cape": (3, 0, 0), "chest": (0, 6, 0), "head": (0, -6, 0)}
idle(m, STANCE, {"beard": sway(4, (0, 0, 0), (1.5, 0, 0), .2)})
walk(m, STANCE, {"beard": sway(.9, (2, 0, 0), (3, 0, 0), .2)}, .9, 26, .6, 7)

# Hantaman Perisai: tarik badan, lalu seluruh berat didorong lewat perisai di 0,3 detik
HIT = {"hips.position": (0, -1.5, -2), "chest": (14, 34, 0), "head": (-10, -30, 0), "l_arm": (-78, 6, 4), "l_elbow": (-12, 0, 0), "shield": (78, -30, 0), "r_arm": (40, 0, 18), "r_elbow": (-50, 0, 0),
	"l_leg": (-34, 6, 0), "l_knee": (30, 0, 0), "r_leg": (30, -6, 0), "r_knee": (8, 0, 0), "cape": (32, 0, 0), "skirt_back": (20, 0, 0), "beard": (16, 0, 0)}
action(m, "cast", .9, STANCE, [
	(.18, "ease_in", {"hips.position": (0, -1, 1), "chest": (-4, -22, 0), "head": (4, 20, 0), "l_arm": (-10, 20, -4), "l_elbow": (-76, 0, 0), "shield": (86, 6, 4), "r_arm": (-20, 0, 14), "r_leg": (14, -6, 0), "l_leg": (-10, 6, 0), "l_knee": (14, 0, 0)}),
	(.3, "ease_out", HIT), (.5, "ease_in_out", {**HIT, "cape": (12, 0, 0), "beard": (2, 0, 0)})])

# Benteng Gunung (GarranFortress): angkat perisai tinggi, tancapkan di 1,7 detik (tick 34), tahan, lalu dorong kubahnya pecah di 5,2 detik (tick 104)
RAISE = {"hips.position": (0, 1, 0), "chest": (-14, 0, 0), "head": (-14, 0, 0), "l_arm": (-150, 0, 14), "l_elbow": (-16, 0, 0), "shield": (178, 0, -14), "r_arm": (-20, 0, 30), "r_elbow": (-40, 0, 0), "cape": (22, 0, 0), "beard": (12, 0, 0)}
PLANT = {"hips.position": (0, -4, 0), "chest": (18, 0, 0), "head": (-12, 0, 0), "l_arm": (-52, 14, 10), "l_elbow": (-14, 0, 0), "shield": (48, -14, -10), "r_arm": (-62, -30, 0), "r_elbow": (-30, 0, 0), "mace": (70, 0, 0),
	"l_leg": (-62, 6, 0), "l_knee": (66, 0, 0), "r_leg": (30, -6, 0), "r_knee": (44, 0, 0), "cape": (10, 0, 0)}
PUSH = {**HIT, "hips.position": (0, -3, -3), "chest": (22, 26, 0), "cape": (46, 0, 0), "beard": (24, 0, 0)}
action(m, "ultimate", 6.5, STANCE, [(.9, "ease_in_out", RAISE), (1.45, "ease_in", {**RAISE, "hips.position": (0, 2, 0), "cape": (30, 0, 0)}), (1.7, "ease_out", PLANT)]
	+ [(round(1.7 + .55 * i, 2), "ease_in_out", {**PLANT, "chest": (18 + (2 if i % 2 else -1), 0, 0), "cape": (10 + (10 if i % 2 else 0), 0, 3 * (-1) ** i)}) for i in range(1, 6)]
	+ [(4.95, "ease_in", {**PLANT, "hips.position": (0, -4.5, 2), "chest": (4, -20, 0)}), (5.2, "ease_out", PUSH), (5.8, "ease_in_out", {**PUSH, "cape": (14, 0, 0), "beard": (4, 0, 0)})])

if __name__ == "__main__":
	# Hanya batu rune di perisai dan ujung gada
	m.export(glow=lambda r, g, b: g > 220 and g - r > 15 and g - b > 15)
