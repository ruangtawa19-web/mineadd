"""Ksatria Makam (versi lain wither skeleton): perisai peti mati setinggi dada yang menahan serangan dari depan, pedang patah bermata ungu."""
from gerak import hold, sway
from manusia import metal
from monster import act, art, biped, bone, cloth, front, glow, stand, stride, topple

m = biped("grave_knight", {
	"bone": "(#24222b, #45424f, #7a7685)",
	"plate": "(#2a2740, #4b4870, #8582ae)",
	"trim": "(#5a4a2e, #a08748, #e2cd86)",
	"cloth": "(#231436, #45265f, #6f4390)",
	"umbra": "(#7a3df0, #b98aff, #efe2ff)",
	"wood": "(#231a24, #44323f, #6e5462)",
	"eye": "#efe2ff",
}, {
	"bone": bone("bone"), "plate": metal("plate"), "trim": metal("trim"), "cloth": cloth("cloth", "fill.light"), "umbra": glow("umbra"), "wood": cloth("wood"), "void": "fill = ink;",
}, [art("lambang", ["...u...", "..uuu..", ".u.u.u.", "...u...", "...u...", "...u..."], {"u": "eye"})], shoulder=6.5, leg=13, neck=26)
m.joint("sword", (6.5, 14, 0), "r_elbow")
m.joint("shield", (-6.5, 15, -2), "l_elbow")
m.joint("cape", (0, 25, 3), "chest")
m.joint("skirt", (0, 14, 0), "hips")

# Badan: tulang di dalam zirah dada retak
m.cube("chest", (-1.5, 13, -1), (3, 6, 3), "bone")
m.cube("chest", (-5, 18, -3), (10, 8, 6), "plate")
m.cube("chest", (-4, 16, -2.4), (8, 2, 5), "plate")
m.cube("chest", (-1, 19, -3.5), (2, 5, 1), "umbra")
m.cube("chest", (-5.4, 24.6, -3.4), (11, 2, 7), "trim")
m.cube("hips", (-4, 12, -2.4), (8, 2, 5), "trim")
m.cube("skirt", (-4.6, 7, -2.8), (4, 6, 1), "plate", (6, 0, 4))
m.cube("skirt", (0.6, 7, -2.8), (4, 6, 1), "plate", (6, 0, -4))
m.cube("skirt", (-4, 5, 1.8), (8, 8, 1), "cloth", (-6, 0, 0))
m.cube("cape", (-5, 8, 3.4), (10, 17, 1), "cloth", (-5, 0, 0), (0, 25, 3))
m.cube("cape", (-4, 4, 4.8), (3, 5, 1), "cloth", (-5, 0, 0))
m.cube("cape", (1, 5, 4.7), (3, 4, 1), "cloth", (-5, 0, 0))

# Helm tertutup: celah mata menyala, jambul tulang
m.cube("head", (-4, 26, -4), (8, 8, 8), "plate")
m.cube("head", (-3, 29.6, -4.4), (6, 2, 1), "void")
m.cube("head", (1, 30, -4.7), (2, 1, 1), "umbra", mirror=True)
m.cube("head", (-0.5, 26.6, -4.8), (1, 7, 1), "trim")
m.cube("head", (-4.4, 32, -4.4), (9, 1, 9), "trim")
m.cube("jaw", (-3, 25, -4.2), (6, 2, 5), "bone")
for x, h, r in ((3.6, 6, -24), (-4.6, 6, 24)):
	m.cube("head", (x, 32, -1), (1, h, 2), "bone", (0, 0, r), (x + .5, 32, 0))
m.cube("head", (-0.5, 34, -3), (1, 3, 8), "cloth")

# Lengan dan kaki berlapis
m.limb("arm", (5.4, 19, -1), (2, 7, 2), "bone")
m.limb("arm", (4.8, 22.4, -3), (5, 4, 6), "plate", (0, 0, 8))
m.limb("arm", (5.4, 26, -2), (4, 1, 4), "trim", (0, 0, 8))
m.limb("elbow", (5.5, 13, -1), (2, 7, 2), "bone")
m.limb("elbow", (5, 14.4, -1.6), (3, 4, 3), "plate")
m.limb("leg", (1, 7, -1), (2, 6, 2), "bone")
m.limb("leg", (0.4, 8.4, -1.6), (3, 4, 3), "plate")
m.limb("knee", (0.4, 1, -1.6), (3, 6, 3), "plate")
m.limb("knee", (0.2, 0, -3), (4, 2, 5), "plate")
m.limb("knee", (0.9, 6, -2.2), (2, 2, 1), "trim")

# Perisai peti mati, menghadap depan saat lengan bawah menekuk 90 derajat
m.cube("shield", (-11.5, 11, -14), (10, 2, 20), "wood")
m.cube("shield", (-10, 11, -17), (7, 2, 3), "wood")
m.cube("shield", (-10, 11, 6), (7, 2, 3), "wood")
m.cube("shield", (-12, 10.4, -9), (11, 3, 2), "plate")
m.cube("shield", (-12, 10.4, 1), (11, 3, 2), "plate")
m.cube("shield", (-10, 10, -6), (7, 1, 6), "plate", chart="face down { stamp lambang { at = (0px, 0px); protect = true; } }")

# Pedang besar yang patah di ujung
m.cube("sword", (6, 13.5, -3), (1, 1, 7), "wood")
m.cube("sword", (3.5, 13, -4), (6, 2, 2), "trim")
m.cube("sword", (5, 13.5, -18), (3, 1, 14), "plate")
m.cube("sword", (5, 13.6, -21), (1, 1, 3), "plate")
m.cube("sword", (6, 13.6, -20), (1, 1, 2), "plate")
m.cube("sword", (6, 13.4, -17), (1, 1, 12), "umbra")

STANCE = {"chest": (6, 12, 0), "head": (-2, -12, 0), "r_arm": (12, 0, -10), "r_elbow": (-40, 0, 0), "sword": (16, 0, 0), "l_arm": (-36, 0, -6), "l_elbow": (-54, 0, -10), "shield": (0, 0, 0), "r_leg": (12, 0, -3), "l_leg": (-12, 0, 3), "l_knee": (8, 0, 0), "cape": (6, 0, 0)}
stand(m, STANCE, {"cape": sway(4, (6, 0, 0), (3, 0, 1), .3)})
stride(m, STANCE, {"cape": sway(1.1, (20, 0, 0), (5, 0, 3), .2), "skirt": sway(1.1, (0, 0, 0), (0, 5, 0))}, 1.1, 24, .5, 6, 4)
UP = {**STANCE, "chest": (-4, -30, 0), "head": (2, 28, 0), "r_arm": (-150, 0, -20), "r_elbow": (-40, 0, 0), "sword": (0, 0, 0), "l_arm": (-20, 0, 20)}
CUT = {**STANCE, "hips.position": (0, -2, -4), "chest": (24, 36, 0), "head": (-18, -32, 0), "r_arm": (-62, 0, 24), "r_elbow": (-6, 0, 0), "sword": (52, 0, 0), "l_arm": (20, 0, 26), "l_elbow": (-60, 0, 0), "r_leg": (-36, 0, 0), "r_knee": (28, 0, 0), "l_leg": (32, 0, 0), "cape": (34, 0, 0)}
# Tebasan: kena di 0,5 detik (tick 10)
act(m, "attack", 1.05, STANCE, [(.32, "ease_in", UP), (.5, "ease_out", CUT), (.68, "ease_in_out", CUT)])
# Hantaman perisai: berlindung 0,7 detik, menerjang dan kena di 0,85 detik (tick 17)
BRACE = {**STANCE, "hips.position": (0, -4, 2), "chest": (20, 30, 0), "head": (-14, -28, 0), "l_arm": (-60, 0, -6), "l_elbow": (-30, 0, 0), "r_arm": (40, 0, -20), "r_leg": (24, 0, 0), "r_knee": (30, 0, 0), "l_leg": (-50, 0, 0), "l_knee": (56, 0, 0)}
BASH = {**STANCE, "hips.position": (0, -1, -7), "chest": (14, 34, 0), "head": (-10, -32, 0), "jaw": (24, 0, 0), "l_arm": (-88, 0, -20), "l_elbow": (0, 0, 0), "r_arm": (50, 0, -26), "r_leg": (44, 0, 0), "l_leg": (-44, 0, 0), "l_knee": (26, 0, 0), "cape": (48, 0, 0)}
act(m, "special", 1.5, STANCE, [(.35, "ease_in_out", BRACE), (.7, "ease_in", {**BRACE, "hips.position": (0, -5, 3)}), (.85, "ease_out", BASH), (1.1, "ease_in_out", BASH)])
topple(m, STANCE, 11, {"shield": (0, 0, 0)})

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 225 and b - g > 18 and r > 100)
