"""Orc: mob baru, orc berkepala babi hutan. Perut besar, bahu lebar, satu bantalan bahu besi, golok jagal selebar kepalanya. Berputar tiga kali lalu pusing."""
from gerak import hold, sway
from manusia import metal
from monster import act, art, biped, bone, cloth, flesh, front, stand, stride, topple

m = biped("orc", {
	"skin": "(#6b3f38, #a86a58, #d99a80)",
	"belly": "(#9a6650, #cf977a, #f0c6a4)",
	"fur": "(#2a1a18, #4c302a, #754e40)",
	"leather": "(#33211a, #5f3f2b, #916546)",
	"iron": "(#35373f, #646973, #a2a8b0)",
	"tusk": "(#a8987a, #dccfae, #fff6dc)",
	"snout": "(#8d4a48, #c97c72, #efac9c)",
	"cloth": "(#4a1c1c, #7f3030, #b05040)",
	"eye": "#ffd24a", "hole": "#4a201f",
}, {
	"skin": flesh("skin"), "belly": flesh("belly", density=.1), "fur": flesh("fur"), "leather": cloth("leather"), "iron": metal("iron"),
	"tusk": bone("tusk"), "snout": flesh("snout", density=.1), "cloth": cloth("cloth", "fill.light"),
}, [art("wajah", ["bbb....bbb", ".beb..beb.", "..........", ".........."], {"b": "black", "e": "eye"}), art("hidung", ["......", ".hh.hh.".replace(".hh.hh.", ".h..h."), ".h..h.", "......"], {"h": "hole"})], shoulder=8, hip=3, leg=10, neck=26)
m.joint("cleaver", (8, 13, 0), "r_elbow")
m.joint("gut", (0, 14, -3), "chest")
m.joint("flap", (0, 11, -4), "hips")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_ear", (4.5 * x, 32, -2), "head")

# Badan: perut buncit di depan, punuk berbulu di belakang
m.cube("chest", (-6, 12, -4), (12, 8, 8), "skin")
m.cube("gut", (-5, 12, -6), (10, 8, 3), "belly")
m.cube("gut", (-4, 13, -7), (8, 5, 1), "belly")
m.cube("chest", (-7, 19, -4), (14, 7, 9), "skin")
m.cube("chest", (-5, 20, -4.8), (10, 4, 1), "belly")
m.cube("chest", (-6, 22, 3), (12, 5, 3), "fur")
m.cube("chest", (-4, 17, 4), (8, 5, 2), "fur")
m.cube("chest", (-1, 12, -4.6), (2, 16, 1), "leather", (0, 0, 40), (0, 20, -4))

# Sabuk tulang dan cawat
m.cube("hips", (-6.6, 10, -4.6), (13, 3, 9), "leather")
m.cube("hips", (-2, 10, -7.4), (4, 3, 3), "iron")
m.cube("flap", (-3, 4, -5), (6, 7, 1), "cloth", (-4, 0, 0))
m.cube("hips", (-4, 4, 4), (8, 7, 1), "cloth", (6, 0, 0))
m.cube("hips", (5.8, 7, -2), (2, 4, 4), "leather")

# Kepala babi hutan: moncong, taring melengkung, telinga jatuh, surai tegak
m.cube("head", (-5, 25, -6), (10, 8, 8), "skin", chart=front("wajah", 0, 1))
m.cube("head", (-5.4, 31, -6.6), (11, 2, 4), "fur")
m.cube("head", (-3, 26, -9), (6, 4, 4), "snout", chart=front("hidung"))
m.cube("jaw", (-4, 23.4, -8), (8, 3, 7), "skin")
m.cube("jaw", (3, 25, -9), (2, 4, 2), "tusk", mirror=True)
m.cube("jaw", (3.6, 28, -8.4), (1, 2, 1), "tusk", mirror=True)
m.cube("head", (-1, 32.4, -5), (2, 3, 8), "fur")
m.cube("head", (-1, 29, 2), (2, 4, 3), "fur")
m.limb("ear", (4, 31, -3), (5, 3, 1), "skin", (0, 0, -24), (4.5, 32, -2))
m.cube("l_ear", (-8.6, 27, -2.6), (1, 2, 1), "iron")

# Lengan tebal; bahu kanan berlapis besi, kiri dibebat
m.limb("arm", (6.4, 17, -3), (5, 9, 6), "skin")
m.limb("elbow", (6, 11, -3), (5, 8, 6), "skin")
m.limb("elbow", (5.6, 12, -3.4), (6, 4, 7), "leather")
m.cube("r_arm", (5.8, 22, -4), (7, 5, 8), "iron", (0, 0, -8))
m.cube("r_arm", (7, 26.4, -3), (5, 2, 6), "iron", (0, 0, -8))
m.cube("r_arm", (11.6, 24, -1), (3, 2, 2), "tusk", (0, 0, 20))
m.cube("l_arm", (-12, 19, -3.4), (6, 3, 7), "cloth")

# Kaki pendek berkuku belah
m.limb("leg", (0.4, 4, -3), (5, 7, 6), "leather")
m.limb("knee", (0.8, 1, -2), (4, 5, 4), "skin")
m.limb("knee", (0.4, 0, -4), (2, 2, 6), "fur")
m.limb("knee", (3, 0, -4), (2, 2, 6), "fur")

# Golok jagal: gagang lurus ke depan, bilah lebar berlubang
m.cube("cleaver", (7, 12, -4), (2, 2, 9), "leather")
m.cube("cleaver", (6.6, 11.6, -5), (3, 3, 2), "iron")
m.cube("cleaver", (7.5, 9, -18), (1, 7, 13), "iron")
m.cube("cleaver", (7.5, 7, -17), (1, 2, 11), "tusk")
m.cube("cleaver", (7.5, 14, -20), (1, 2, 3), "iron")

STANCE = {"chest": (10, 0, 0), "head": (-8, 0, 0), "r_arm": (-6, 0, 12), "r_elbow": (-30, 0, 0), "cleaver": (24, 0, 0), "l_arm": (-10, 0, -14), "l_elbow": (-30, 0, 0), "r_leg": (0, 0, 4), "l_leg": (0, 0, -4), "gut": (0, 0, 0)}
ears = lambda s: {"r_ear": sway(s, (0, 0, 0), (0, 0, 8), .1), "l_ear": sway(s, (0, 0, 0), (0, 0, -8), .2), "gut": sway(s / 2 if s < 2 else s, (0, 0, 0), (4, 0, 0), .15)}
stand(m, STANCE, ears(4))
stride(m, STANCE, {"r_ear": sway(1.2, (0, 0, 0), (0, 0, 14), .1), "l_ear": sway(1.2, (0, 0, 0), (0, 0, -14), .1), "flap": sway(1.2, (-10, 0, 0), (12, 0, 0), .2)}, 1.2, 24, .8, 4, 12)
UP = {**STANCE, "chest": (-14, 24, 0), "head": (8, -20, 0), "jaw": (22, 0, 0), "r_arm": (-160, 0, 14), "r_elbow": (-36, 0, 0), "cleaver": (30, 0, 0), "l_arm": (-50, 0, -20)}
CHOP = {**STANCE, "hips.position": (0, -2, -3), "chest": (36, -26, 0), "head": (-26, 22, 0), "jaw": (12, 0, 0), "r_arm": (-62, 0, 4), "r_elbow": (-6, 0, 0), "cleaver": (30, 0, 0), "l_arm": (30, 0, -30), "r_leg": (28, 0, 4), "l_leg": (-34, 0, -4), "l_knee": (32, 0, 0)}
# Bacokan: kena di 0,55 detik (tick 11)
act(m, "attack", 1.1, STANCE, [(.35, "ease_in", UP), (.55, "ease_out", CHOP), (.75, "ease_in_out", CHOP)])
# Putaran golok: ancang-ancang 0,7 detik, tiga putaran kena di 0,9, 1,3, dan 1,7 detik (tick 18, 26, 34), lalu sempoyongan sampai 3 detik
OUT = {**STANCE, "chest": (8, 0, 0), "r_arm": (-90, 0, -76), "r_elbow": (0, 0, 0), "cleaver": (84, 0, -90), "l_arm": (0, 0, -70), "l_elbow": (-10, 0, 0), "jaw": (26, 0, 0), "r_leg": (0, 0, 12), "l_leg": (0, 0, -12), "hips.position": (0, -1, 0)}
turn = lambda y, p: {**p, "root": (0, y, 0)}
DIZZY = {**STANCE, "hips.position": (0, -3, 0), "chest": (30, 0, 12), "head": (6, 0, 20), "jaw": (20, 0, 0), "r_arm": (-40, 0, 6), "cleaver": (30, 0, 0), "r_leg": (-20, 0, 8), "r_knee": (30, 0, 0), "l_leg": (-14, 0, -8), "l_knee": (24, 0, 0)}
act(m, "special", 3, STANCE, [(.5, "ease_out", turn(70, OUT)), (.7, "ease_in", turn(80, OUT)), (.9, "linear", turn(-40, OUT)), (1.3, "linear", turn(-400, OUT)), (1.7, "linear", turn(-760, OUT)), (1.95, "ease_out", turn(-1080, DIZZY)),
	(2.3, "ease_in_out", turn(-1080, {**DIZZY, "chest": (26, 0, -12), "head": (4, 0, -20)})), (2.65, "ease_in_out", turn(-1080, DIZZY)), (2.999, "ease_in_out", turn(-1080, STANCE))])
topple(m, STANCE, 7, {"cleaver": (0, 0, 80)})

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 240 and 190 < g < 225 and b < 100)
