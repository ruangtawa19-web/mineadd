"""Penambang Tersesat (versi lain zombie): membeku di lorong biru, helm berlampu, keranjang bijih di punggung, beliung sebesar badannya."""
from gerak import hold, sway
from manusia import metal
from monster import act, art, biped, cloth, flesh, front, glow, rock, stand, stride, topple

m = biped("lost_miner", {
	"skin": "(#3f6a70, #6f9c97, #a5c8b8)",
	"shirt": "(#5a3b34, #8d5f48, #bd8d66)",
	"denim": "(#1e2b49, #34487a, #5870a6)",
	"brass": "(#7a4a24, #c98a34, #f6cf6b)",
	"steel": "(#3f4a5c, #78869a, #c3d0da)",
	"wood": "(#33221f, #5f4132, #8f6848)",
	"ore": "(#2d6fae, #58b6ea, #c6f4ff)",
	"lamp": "(#ffc85a, #ffe89a, #fffbe0)",
	"eye": "#ffe89a", "teeth": "#d9e2c9",
}, {
	"skin": flesh("skin"), "shirt": cloth("shirt"), "denim": cloth("denim", "fill.shadow"), "brass": metal("brass"), "steel": metal("steel"),
	"wood": cloth("wood"), "ore": glow("ore"), "lamp": glow("lamp"), "void": "fill = ink;", "stone": rock("denim"),
}, [art("wajah", [".bb..bb.", ".be..eb.", "........", "..b.bb..", "..btbt.."], {"b": "black", "e": "eye", "t": "teeth"})])
m.joint("pick", (6, 13, 0), "r_elbow")
m.joint("pack", (0, 20, 3), "chest")

# Badan: baju terusan sobek, tali kulit
m.cube("chest", (-4, 13, -2), (8, 11, 4), "shirt")
m.cube("chest", (-4.4, 12.6, -2.5), (9, 6, 5), "denim")
m.cube("chest", (2, 18, -2.6), (2, 6, 1), "denim", mirror=True)
m.cube("chest", (1.6, 18, -3), (2, 2, 1), "brass", mirror=True)
m.cube("chest", (-4, 20, -2.4), (3, 3, 1), "skin", (0, 0, 8))
m.cube("hips", (-4, 11, -2), (8, 2, 4), "denim")
m.cube("hips", (-5.6, 9, -1.6), (2, 4, 3), "wood")

# Keranjang bijih yang masih menyala
m.cube("pack", (-5, 13, 2.4), (10, 9, 6), "wood")
m.cube("pack", (-5.6, 20.4, 2), (11, 2, 7), "brass")
m.cube("pack", (-4, 21.6, 3.4), (4, 4, 4), "ore", (14, 20, 10))
m.cube("pack", (0.6, 21.4, 3), (3, 5, 3), "ore", (-10, 30, -16))
m.cube("pack", (-1, 21.6, 5), (4, 3, 3), "stone", (0, 34, 0))

# Kepala: rahang lepas, helm miring dengan lampu
m.cube("head", (-4, 26, -4), (8, 6, 8), "skin", chart=front("wajah", 0, 1))
m.cube("jaw", (-3.4, 24, -4.4), (7, 2, 7), "skin")
m.cube("head", (-4.6, 30.6, -4.6), (9, 3, 9), "brass", (0, 0, 5))
m.cube("head", (-5.4, 30.2, -6.2), (11, 1, 12), "brass", (0, 0, 5))
m.cube("head", (-1, 33, -4), (2, 1, 8), "steel", (0, 0, 5))
m.cube("head", (-1.8, 31, -6.6), (4, 4, 2), "steel", (0, 0, 5))
m.cube("head", (-0.8, 31.8, -7.2), (2, 2, 1), "lamp", (0, 0, 5))

# Lengan: kanan menggulung lengan baju, kiri tinggal tulang berlapis es
m.limb("arm", (4, 17, -2), (4, 7, 4), "shirt")
m.limb("elbow", (4.3, 11, -1.7), (3, 6, 3), "skin")
m.limb("elbow", (4, 15.6, -2), (4, 2, 4), "shirt")
m.cube("l_arm", (-8.6, 22, -2.4), (5, 3, 5), "ore", (0, 0, -14))
m.cube("l_arm", (-9, 24, -1), (2, 4, 2), "ore", (0, 0, 24))

# Kaki
m.limb("leg", (0.1, 6, -2), (4, 6, 4), "denim")
m.limb("knee", (0.3, 1, -1.8), (3, 5, 3), "denim")
m.limb("knee", (0, 0, -3), (4, 3, 5), "wood")

# Beliung: batang lurus ke depan, dua mata melengkung
m.cube("pick", (5.2, 12, -17), (2, 2, 24), "wood")
m.cube("pick", (4.7, 11.4, -18), (3, 3, 4), "brass")
m.cube("pick", (5, 14, -17.6), (2, 6, 3), "steel", (14, 0, 0), (6, 14, -16))
m.cube("pick", (5, 19, -16.2), (2, 5, 2), "steel", (30, 0, 0), (6, 19, -15))
m.cube("pick", (5, 6, -17.6), (2, 6, 3), "steel", (-14, 0, 0), (6, 12, -16))
m.cube("pick", (5, 2, -16.2), (2, 5, 2), "ore", (-30, 0, 0), (6, 7, -15))

STANCE = {"chest": (12, 0, 0), "head": (-6, 0, 8), "r_arm": (-10, 0, 10), "r_elbow": (-24, 0, 0), "pick": (22, 0, 0), "l_arm": (-30, 0, -8), "l_elbow": (-26, 0, 0), "r_leg": (6, 0, 0), "l_leg": (-6, 0, 0), "pack": (0, 0, 0)}
stand(m, STANCE, {"pack": sway(4, (0, 0, 0), (1.5, 0, 1), .3)})
stride(m, {**STANCE, "r_arm": (10, 0, 12), "pick": (30, 0, 0)}, {"pack": sway(1.1, (0, 0, 0), (2, 0, 4), .2)}, 1.1, 24, .5, 6, 10)
UP = {"chest": (-14, 10, 0), "head": (6, -8, 0), "jaw": (24, 0, 0), "r_arm": (-160, 0, 8), "r_elbow": (-30, 0, 0), "pick": (40, 0, 0), "l_arm": (-120, 20, 0), "l_elbow": (-40, 0, 0), "r_leg": (14, 0, 0), "l_leg": (-18, 0, 0), "l_knee": (14, 0, 0)}
DOWN = {"hips.position": (0, -2, -2), "chest": (38, -8, 0), "head": (-28, 6, 0), "jaw": (10, 0, 0), "r_arm": (-66, 0, 4), "r_elbow": (-8, 0, 0), "pick": (42, 0, 0), "l_arm": (-60, 20, 0), "l_elbow": (-20, 0, 0), "r_leg": (30, 0, 0), "l_leg": (-36, 0, 0), "l_knee": (36, 0, 0), "r_knee": (10, 0, 0), "pack": (-8, 0, 0)}
# Ayunan biasa: kena di 0,5 detik (tick 10)
act(m, "attack", 1, STANCE, [(.3, "ease_in", UP), (.5, "ease_out", DOWN), (.7, "ease_in_out", DOWN)])
# Hantam tanah: mengangkat lama, kena di 1,1 detik (tick 22), beliungnya tersangkut sebentar
act(m, "special", 2.2, STANCE, [(.5, "ease_in_out", UP), (.95, "ease_in", {**UP, "chest": (-24, 0, 0), "hips.position": (0, 1, 1)}), (1.1, "ease_out", {**DOWN, "hips.position": (0, -4, -3), "chest": (50, 0, 0), "pick": (24, 0, 0)}),
	(1.5, "ease_in_out", {**DOWN, "hips.position": (0, -4, -3), "chest": (48, 6, 0), "pick": (24, 0, 0)}), (1.8, "ease_in_out", {**DOWN, "hips.position": (0, -3, -1), "chest": (42, -6, 0), "r_arm": (-50, 0, 4)})])
topple(m, STANCE, extra={"pick": (0, 0, 0)})

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 240 and g > 190 and b > 80 or b > 220 and g > 170 and b - r > 30)
