"""Zombi Akar (versi lain zombie): inang tumbuhan. Lengan kanannya sudah jadi cambuk akar sepanjang badan, bunga menyala tumbuh dari kepala yang terbelah."""
from gerak import hold, sway
from monster import act, art, biped, cloth, flesh, front, glow, rock, stand, stride, topple

m = biped("root_zombie", {
	"skin": "(#4a5c3a, #7f9460, #bcc991)",
	"shirt": "(#33402f, #56664a, #869370)",
	"pants": "(#2c2824, #4b423a, #776859)",
	"root": "(#33241d, #64452f, #a0764a)",
	"moss": "(#2f4a26, #5d8436, #9cc255)",
	"petal": "(#c23a7c, #ff7ab8, #ffd2ea)",
	"pollen": "(#e0b030, #ffe36a, #fffbd0)",
	"eye": "#ffe36a", "teeth": "#dfe0bd",
}, {
	"skin": flesh("skin", density=.24), "shirt": cloth("shirt"), "pants": cloth("pants"), "root": rock("root", "moss", .1), "moss": flesh("moss", density=.28), "petal": glow("petal"), "pollen": glow("pollen"), "void": "fill = ink;",
}, [art("wajah", [".bb..bb.", ".bb..eb.", "........", "bbbbbbb.", ".t.t.tb.", "..bbbb.."], {"b": "black", "e": "eye", "t": "teeth"})])
m.joint("whip", (6.5, 10, 0), "r_elbow")
m.joint("lash", (6.5, 1, 0), "whip")
m.joint("bloom", (1, 31, 0), "head")

# Badan: perut berlubang berisi akar
m.cube("chest", (-4, 13, -1), (8, 11, 3), "shirt")
m.cube("chest", (-4.2, 19, -2.6), (8, 5, 3), "shirt")
m.cube("chest", (2, 13, -2.4), (2, 7, 2), "shirt")
m.cube("chest", (-3.6, 13, -1.6), (6, 6, 1), "void")
m.cube("chest", (-3, 13, -2.8), (1, 7, 1), "root", (0, 0, 16))
m.cube("chest", (0, 13, -2.6), (1, 7, 1), "root", (0, 0, -20))
m.cube("chest", (-1.4, 15, -2.4), (2, 2, 1), "pollen")
m.cube("chest", (-5, 22.6, -3), (6, 2, 6), "moss", (0, 0, -6))
m.cube("chest", (1, 18, 1.6), (4, 6, 2), "moss")
m.cube("hips", (-4, 11, -2), (8, 2, 4), "pants")
m.cube("hips", (-4.6, 6, -2.4), (2, 6, 1), "moss", (0, 0, -6))

# Kepala terbelah, bunga keluar dari retakannya
m.cube("head", (-4, 25, -4), (8, 6, 8), "skin", chart=front("wajah"))
m.cube("jaw", (-3.6, 23.6, -4.2), (7, 2, 7), "skin")
m.cube("head", (-4.3, 30, -4.3), (4, 2, 9), "skin", (0, 0, 8))
m.cube("head", (-4.6, 26, 0), (2, 5, 5), "moss")
m.cube("bloom", (0.4, 30.4, -0.6), (1, 5, 1), "moss")
for a in range(4):
	m.cube("bloom", (1, 35, -1), (4, 1, 2), "petal", (0, 45 + 90 * a, 18), (0.9, 35, 0))
m.cube("bloom", (-0.1, 35.2, -1), (2, 2, 2), "pollen")

# Lengan kiri masih manusia, lengan kanan jalinan akar yang menjuntai sampai tanah
m.cube("l_arm", (-8, 17, -2), (4, 7, 4), "shirt")
m.cube("l_elbow", (-7.7, 11, -1.7), (3, 6, 3), "skin")
m.cube("r_arm", (4, 17, -2.6), (5, 8, 5), "root", (0, 0, -6))
m.cube("r_arm", (5, 23.4, -2), (4, 2, 4), "moss", (0, 0, -10))
m.cube("r_elbow", (4.4, 10, -2), (4, 8, 4), "root")
m.cube("r_elbow", (4, 13, -2.4), (5, 2, 5), "moss")
m.cube("whip", (5, 1, -1.5), (3, 9, 3), "root")
m.cube("whip", (7.6, 5, -0.5), (3, 1, 1), "root", (0, 0, 24))
m.cube("lash", (5.5, 0, -10), (2, 2, 11), "root")
m.cube("lash", (6, 0.4, -15), (1, 1, 5), "root")
m.cube("lash", (6.4, 1.4, -8), (1, 2, 1), "petal")
m.cube("lash", (5.4, 0.2, -16), (2, 2, 2), "pollen")

# Kaki
m.limb("leg", (0.1, 6, -2), (4, 6, 4), "pants")
m.cube("r_knee", (0.3, 0, -1.8), (3, 6, 3), "skin")
m.cube("l_knee", (-3.9, 0, -2), (4, 6, 4), "root")
m.cube("l_knee", (-4.6, 0, -4), (5, 1, 6), "moss")
m.cube("r_knee", (0.2, 0, -2.6), (3, 2, 4), "pants")

STANCE = {"chest": (10, 0, -5), "head": (-4, 0, 12), "r_arm": (-14, 0, -8), "r_elbow": (-18, 0, 0), "whip": (14, 0, 0), "lash": (18, 0, 0), "l_arm": (-52, 0, 6), "l_elbow": (-18, 0, 0), "r_leg": (4, 0, 0), "l_leg": (-6, 0, 0)}
stand(m, STANCE, {"whip": sway(4, (14, 0, 0), (5, 0, 3), .3), "lash": sway(4, (18, 0, 0), (6, 10, 0), .5), "bloom": sway(4, (0, 0, 6), (4, 0, 5), .2)})
stride(m, STANCE, {"whip": sway(1.2, (20, 0, 0), (8, 0, 4), .3), "lash": sway(1.2, (10, 0, 0), (8, 14, 0), .5), "bloom": sway(1.2, (-6, 0, 6), (6, 0, 6), .2)}, 1.2, 24, .5, 5, 8)
BACK = {"chest": (-8, -46, 0), "head": (0, 42, 8), "jaw": (20, 0, 0), "r_arm": (-60, 0, -80), "r_elbow": (-20, 0, 0), "whip": (-30, 0, 0), "lash": (-20, 0, 0), "l_arm": (-30, 0, 20), "r_leg": (18, 0, 0), "l_leg": (-20, 0, 0)}
SWEEP = {"hips.position": (0, -1, -2), "chest": (18, 44, 0), "head": (-12, -40, 8), "jaw": (28, 0, 0), "r_arm": (-84, 0, 6), "r_elbow": (-4, 0, 0), "whip": (0, 0, 0), "lash": (60, 0, 0), "l_arm": (20, 0, 24), "r_leg": (-26, 0, 0), "l_leg": (24, 0, 0)}
# Cambukan pendek: kena di 0,5 detik (tick 10)
act(m, "attack", 1.05, STANCE, [(.32, "ease_in", BACK), (.5, "ease_out", SWEEP), (.68, "ease_in_out", {**SWEEP, "lash": (20, 0, 0)})])
# Tancap lengan ke tanah: akar menjalar, meletus di 1,1 detik (tick 22) lalu ditarik
PLANT = {"hips.position": (0, -4, -2), "chest": (44, 10, 0), "head": (-34, -6, 6), "jaw": (30, 0, 0), "r_arm": (-52, 0, 0), "r_elbow": (-4, 0, 0), "whip": (6, 0, 0), "lash": (50, 0, 0), "l_arm": (30, 0, 30), "r_leg": (-60, 0, 0), "r_knee": (62, 0, 0), "l_leg": (10, 0, 0), "l_knee": (30, 0, 0)}
act(m, "special", 1.9, STANCE, [(.35, "ease_in", {**BACK, "chest": (-20, 0, 0), "head": (6, 0, 8), "r_arm": (-160, 0, -8)}), (.55, "ease_out", PLANT), (1.1, "linear", {**PLANT, "chest": (48, 14, 0)}), (1.3, "ease_out", {**STANCE, "chest": (-22, -10, 0), "head": (10, 0, 8), "r_arm": (-110, 0, -10), "r_elbow": (-50, 0, 0), "l_arm": (-80, 0, 0)}), (1.6, "ease_in_out", {**STANCE, "chest": (-4, 0, 0)})])
topple(m, STANCE)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 235 and (g > 200 and b < 215 or b > 170))
