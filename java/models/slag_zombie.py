"""Husk Terak (versi lain husk): terbungkus lempeng terak yang sudah dingin, kedua tinjunya bongkahan lava. Lempengnya rontok saat HP-nya tinggal separuh."""
from gerak import hold, sway
from monster import act, art, biped, cloth, flesh, front, glow, rock, stand, stride, topple

m = biped("slag_zombie", {
	"skin": "(#5b3a2c, #94684a, #c99b6e)",
	"wrap": "(#4a3a30, #7f6850, #b59a76)",
	"slag": "(#1f1a1e, #3c3436, #6a5d58)",
	"lava": "(#e8501a, #ff9a2e, #ffe58a)",
	"eye": "#ffb84a",
}, {
	"skin": flesh("skin", density=.22), "wrap": cloth("wrap", "fill.shadow"), "slag": rock("slag", "lava", .1), "crust": rock("slag"), "lava": glow("lava"),
}, [art("wajah", ["bb....bb", ".be..eb.", "........", "...bb...", ".bebebe.", ".ebebeb."], {"b": "black", "e": "eye"})], shoulder=7)
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_fist", (7 * x, 11, 0), s + "_elbow")

# Badan lebar: perban, lempeng terak retak di dada dan punggung
m.cube("chest", (-4.5, 13, -2.5), (9, 11, 5), "skin")
m.cube("chest", (-5, 13, -3), (10, 4, 6), "wrap")
m.cube("chest", (-6, 17, -4), (12, 7, 3), "slag")
m.cube("chest", (-0.5, 17.4, -4.4), (1, 6, 1), "lava", (0, 0, 14))
m.cube("chest", (-4.4, 20, -4.4), (3, 1, 1), "lava", (0, 0, -20))
m.cube("chest", (-6, 15, 1.4), (12, 9, 4), "slag")
m.cube("chest", (-3, 23, 2), (2, 5, 3), "crust", (18, 0, 8))
m.cube("chest", (1.4, 23, 2), (3, 7, 3), "crust", (22, 0, -10))
m.cube("chest", (-2, 16, 4.6), (4, 6, 1), "lava")
m.cube("hips", (-4.5, 10, -2.5), (9, 3, 5), "wrap")
m.cube("hips", (-2, 4, -3), (4, 7, 1), "wrap", (4, 0, 0))

# Kepala: topeng terak menutup separuh wajah
m.cube("head", (-4, 24, -4), (8, 8, 8), "skin", chart=front("wajah", 0, 1))
m.cube("head", (0.6, 27, -4.8), (4, 6, 9), "slag")
m.cube("head", (1.4, 28.4, -5.2), (2, 1, 1), "lava")
m.cube("head", (-4.6, 31, -4.6), (6, 2, 9), "crust", (0, 0, 6))
m.cube("head", (2, 32, -2), (2, 4, 2), "crust", (0, 0, -14))
m.cube("jaw", (-3, 23.4, -4.4), (6, 2, 4), "crust")

# Lengan: bahu terak, tinju lava lebih besar dari kepala
m.limb("arm", (4.8, 17, -2), (4, 7, 4), "skin")
m.limb("arm", (4.4, 21, -3), (6, 4, 6), "slag", (0, 0, 10))
m.limb("elbow", (5, 11, -2), (4, 7, 4), "wrap")
m.limb("fist", (3.6, 5, -3.6), (7, 7, 7), "slag")
m.limb("fist", (4, 6.4, -4), (6, 1, 1), "lava")
m.limb("fist", (5, 4.4, -2.4), (4, 1, 4), "lava")
m.limb("fist", (4.4, 11.6, -2.8), (5, 1, 5), "lava")

# Kaki pendek kokoh
m.limb("leg", (0.1, 6, -2), (4, 6, 4), "wrap")
m.limb("knee", (0.2, 0, -2), (4, 6, 4), "skin")
m.limb("knee", (0, 0, -3.4), (5, 3, 6), "slag")

STANCE = {"chest": (14, 0, 0), "head": (-10, 0, -4), "r_arm": (-8, 0, -12), "l_arm": (-8, 0, 12), "r_elbow": (-20, 0, 0), "l_elbow": (-20, 0, 0), "r_leg": (4, 0, -3), "l_leg": (-4, 0, 3), "r_fist": (0, 0, 0), "l_fist": (0, 0, 0)}
stand(m, STANCE)
stride(m, STANCE, {}, 1.2, 24, .6, 8, 22)
RIGHT = {"chest": (6, -36, 0), "head": (-6, 32, 0), "r_arm": (30, 0, -26), "r_elbow": (-90, 0, 0), "l_arm": (-50, 0, 10), "l_elbow": (-50, 0, 0), "r_leg": (16, 0, 0), "l_leg": (-18, 0, 0)}
HOOK = {"hips.position": (0, -1, -3), "chest": (22, 40, 0), "head": (-18, -36, 0), "jaw": (20, 0, 0), "r_arm": (-88, 0, 10), "r_elbow": (-10, 0, 0), "l_arm": (20, 0, 26), "l_elbow": (-60, 0, 0), "r_leg": (-30, 0, 0), "l_leg": (28, 0, 0)}
# Pukulan lurus: kena di 0,5 detik (tick 10)
act(m, "attack", 1.05, STANCE, [(.32, "ease_in", RIGHT), (.5, "ease_out", HOOK), (.65, "ease_in_out", HOOK)])
# Dua tinju menghantam lantai: kena di 1,15 detik (tick 23), lava memancar melingkar
UP = {"hips.position": (0, 1, 1), "chest": (-20, 0, 0), "head": (4, 0, 0), "jaw": (26, 0, 0), "r_arm": (-166, 0, 8), "l_arm": (-166, 0, -8), "r_elbow": (-24, 0, 0), "l_elbow": (-24, 0, 0), "r_leg": (10, 0, 0), "l_leg": (-12, 0, 0)}
DOWN = {"hips.position": (0, -4, -2), "chest": (52, 0, 0), "head": (-40, 0, 0), "jaw": (12, 0, 0), "r_arm": (-62, 0, -8), "l_arm": (-62, 0, 8), "r_elbow": (-4, 0, 0), "l_elbow": (-4, 0, 0), "r_leg": (-50, 0, -6), "r_knee": (60, 0, 0), "l_leg": (-14, 0, 6), "l_knee": (50, 0, 0)}
act(m, "special", 2, STANCE, [(.5, "ease_in_out", UP), (1, "ease_in", {**UP, "chest": (-28, 0, 0)}), (1.15, "ease_out", DOWN), (1.55, "ease_in_out", {**DOWN, "chest": (48, 0, 0)})])
topple(m, STANCE)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 220 and r - b > 100)
