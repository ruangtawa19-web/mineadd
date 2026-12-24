"""Goblin Gua: mob baru, setinggi satu blok lebih. Telinga lebar, hidung panjang, karung curian di punggung, belati bergerigi. Kabur sesudah menusuk."""
from gerak import hold, sway
from manusia import metal
from monster import act, art, biped, cloth, flesh, front, glow, stand, stride, topple

m = biped("cave_goblin", {
	"skin": "(#3f6b3d, #74a04c, #b2cf6f)",
	"belly": "(#6f8a4a, #a4bb6c, #d5dfa0)",
	"hood": "(#5a1f2b, #8f3338, #c25a48)",
	"leather": "(#33262c, #5e4238, #8c684a)",
	"sack": "(#5c4a3a, #94785a, #c7aa7d)",
	"steel": "(#45505f, #8391a2, #d3dee2)",
	"gold": "(#a8691f, #f0b43c, #fff0a0)",
	"eye": "#ffe05a", "teeth": "#f2ead0", "nose": "#5b8a45",
}, {
	"skin": flesh("skin"), "belly": flesh("belly"), "hood": cloth("hood", "fill.light"), "leather": cloth("leather"), "sack": flesh("sack", density=.14), "steel": metal("steel"), "gold": glow("gold"),
}, [art("wajah", ["bb....bb", "beb..beb", ".ee..ee.", "........", "bbbbbbbb", ".tb.tbt."], {"b": "black", "e": "eye", "t": "teeth"})], shoulder=4.4, hip=2, leg=5, neck=13)
m.joint("knife", (4.6, 5.5, 0), "r_elbow")
m.joint("sack", (0, 12, 3), "chest")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_ear", (4 * x, 17, -1), "head")

# Badan buncit, rompi tudung merah
m.cube("chest", (-3.5, 6, -2.5), (7, 7, 5), "skin")
m.cube("chest", (-2.5, 6, -3.2), (5, 5, 1), "belly")
m.cube("chest", (-4, 10, -3), (8, 3, 6), "hood")
m.cube("hips", (-3.8, 4.4, -2.8), (8, 2, 6), "leather")
m.cube("hips", (-1, 4.2, -3.4), (2, 2, 1), "gold")
m.cube("hips", (-2, 1.6, -3), (4, 3, 1), "hood", (-6, 0, 0))

# Karung hampir sebesar badannya, koin menyembul
m.cube("sack", (-4.4, 5, 2.8), (9, 8, 7), "sack")
m.cube("sack", (-3, 12.4, 3.6), (6, 2, 5), "sack", (0, 14, 0))
m.cube("sack", (-3.4, 13.6, 3.2), (7, 1, 6), "leather", (0, 14, 0))
m.cube("sack", (-1.4, 14, 4.2), (3, 2, 1), "gold", (0, 30, 20))
m.cube("sack", (1, 13.8, 6), (2, 2, 2), "gold", (0, 40, 0))
m.cube("sack", (-3.4, 7, 9.2), (3, 3, 1), "hood", (0, 0, 10))

# Kepala lebar dengan tudung kecil
m.cube("head", (-4, 13, -4.4), (8, 7, 7), "skin", chart=front("wajah", 0, 1))
m.cube("head", (-1, 13.6, -8), (2, 3, 4), "skin", (-16, 0, 0), (0, 16, -4))
m.cube("head", (-0.5, 12.8, -8.6), (1, 2, 2), "belly", (-16, 0, 0), (0, 16, -4))
m.cube("head", (-4.4, 18.4, -4.8), (9, 2, 8), "hood")
m.cube("head", (-3, 20, -3), (6, 2, 6), "hood", (-10, 0, 0))
m.cube("head", (-1.5, 21, 1), (3, 2, 5), "hood", (22, 0, 0))
m.cube("jaw", (-3, 12, -4.2), (6, 1, 5), "skin")
m.cube("jaw", (1.6, 12.8, -4.8), (1, 2, 1), "belly", mirror=True)
m.limb("ear", (4, 15.4, -2), (5, 3, 1), "skin", (0, 0, -16), (4, 17, -1))
m.limb("ear", (8.4, 16.4, -1.9), (3, 1, 1), "skin", (0, 0, -16), (4, 17, -1))
m.limb("ear", (4.6, 15.9, -2.4), (3, 1, 1), "hood", (0, 0, -16), (4, 17, -1))
m.cube("r_ear", (7, 13.2, -2), (1, 2, 1), "gold")

# Tangan panjang, kaki pendek
m.limb("arm", (3.4, 6, -1.2), (2, 6, 2), "skin")
m.limb("elbow", (3, 1.6, -1.6), (3, 5, 3), "skin")
m.limb("elbow", (2.8, 4, -1.8), (3, 2, 3), "leather")
m.limb("leg", (0.8, 2, -1.2), (2, 3, 3), "leather")
m.limb("knee", (0.6, 0, -3.4), (3, 2, 5), "skin")

# Belati bergerigi, digenggam mata ke depan
m.cube("knife", (4, 2, -2), (1, 1, 5), "leather")
m.cube("knife", (3.4, 1.4, -3), (2, 3, 1), "gold")
m.cube("knife", (4, 1.6, -10), (1, 2, 7), "steel")
m.cube("knife", (4.1, 3, -8), (1, 1, 2), "steel", (30, 0, 0))
m.cube("knife", (4.1, 3, -5), (1, 1, 2), "steel", (30, 0, 0))

STANCE = {"chest": (18, 0, 0), "head": (-14, 0, 0), "r_arm": (-20, 0, 12), "r_elbow": (-36, 0, 0), "knife": (14, 0, 0), "l_arm": (-34, 0, -14), "l_elbow": (-50, 0, 0), "r_ear": (0, 10, 0), "l_ear": (0, -10, 0), "r_leg": (0, 0, 0)}
ears = lambda s, k: {"r_ear": sway(s, (0, 10, 0), (0, 12 * k, 8 * k), .1), "l_ear": sway(s, (0, -10, 0), (0, -12 * k, -8 * k), .25), "sack": sway(s, (0, 0, 0), (3 * k, 0, 4 * k), .3)}
stand(m, STANCE, {**ears(4, .7), "head": sway(4, (-14, 0, 0), (3, 16, 4), .1, 16)})
stride(m, STANCE, {**ears(.5, 1), "r_leg": sway(.5, (0, 0, 0), (-46, 0, 0)), "l_leg": sway(.5, (0, 0, 0), (46, 0, 0))}, .5, 46, .9, 8, 18)
# Tusukan cepat: kena di 0,35 detik (tick 7)
act(m, "attack", .75, STANCE, [(.18, "ease_in", {"hips.position": (0, -1, 2), "chest": (8, -30, 0), "head": (-6, 26, 0), "r_arm": (30, 0, 14), "r_elbow": (-80, 0, 0), "knife": (40, 0, 0), "l_arm": (-60, 0, 0), "l_elbow": (-20, 0, 0)}),
	(.35, "ease_out", {"hips.position": (0, 0, -4), "chest": (30, 34, 0), "head": (-26, -30, 0), "jaw": (30, 0, 0), "r_arm": (-78, 0, 0), "r_elbow": (-6, 0, 0), "knife": (58, 0, 0), "l_arm": (30, 0, -20), "l_elbow": (-30, 0, 0), "r_leg": (-40, 0, 0), "l_leg": (40, 0, 0)})])
# Lempar kantong debu: tangan kiri merogoh karung, lepas di 0,7 detik (tick 14)
act(m, "special", 1.3, STANCE, [(.3, "ease_in_out", {"chest": (4, 40, 0), "head": (-4, -34, 0), "l_arm": (60, 0, -20), "l_elbow": (-90, 0, 0), "sack": (-6, 0, -8)}),
	(.55, "ease_in", {"hips.position": (0, 1, 2), "chest": (-16, 30, 0), "head": (6, -26, 0), "jaw": (30, 0, 0), "l_arm": (-170, 0, 0), "l_elbow": (-50, 0, 0)}),
	(.7, "ease_out", {"hips.position": (0, 0, -2), "chest": (34, -24, 0), "head": (-28, 20, 0), "jaw": (34, 0, 0), "l_arm": (-70, 0, 0), "l_elbow": (-6, 0, 0), "r_arm": (30, 0, 20)}), (.95, "ease_in_out", {"chest": (28, -20, 0), "head": (-22, 16, 0), "jaw": (30, 0, 0), "l_arm": (-50, 0, 0)})])
topple(m, STANCE, 3.5)

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 235 and g > 170 and b < 170 and r - b > 90)
