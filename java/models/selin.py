"""Selin, penyembuh: kerudung panjang, gaun putih selebar lonceng, dan tongkat bunga teratai yang kelopaknya mekar saat menyembuhkan."""
from gerak import hold, sway
from manusia import action, cloth, face, head, human, idle, metal, strands, walk

m = human("selin", {
	"skin": "(#9c6248, #c98d68, #e6b68c)",
	"hair": "(#4a2420, #7a3f30, #a9654a)",
	"gown": "(#c4b8c0, #e6dedd, #f7f2ec)",
	"veil": "(#cdc0c8, #ebe4e2, #f8f4ee)",
	"rose": "(#8f3350, #c9587a, #ee93a8)",
	"petal": "(#d9698d, #f3a5b8, #f8d5da)",
	"gold": "(#8a5a2c, #c8953f, #ecc868)",
	"leaf": "(#2c5a45, #4b8a5c, #86bd78)",
	"wood": "(#4a3340, #77545a, #a57f78)",
	"light": "(#ffd45e, #ffe98f, #fff8c4)",
	"iris": "#3f9a63", "lip": "#b05a55", "blush": "#d98f72",
}, {
	"skin": "fill = skin;", "hair": strands("hair"), "gown": cloth("gown"), "gownhem": cloth("gown", "gold"), "veil": "fill = veil; pattern ao { strength = 0.4; radius = 4u; }", "veilhem": cloth("veil", "gold"),
	"rose": cloth("rose"), "rosehem": cloth("rose", "gold"), "petal": "fill = petal; grain = grains.clustered; pattern border { paint = rose; width = 1px; edges = bottom; }", "gold": metal("gold"),
	"leaf": cloth("leaf"), "wood": "fill = wood; pattern stripe { paint = fill.shadow; axis = x; period = 3px; width = 1px; }", "light": "fill = light; grain = grains.clustered;",
}, [face("hair", "iris", "lip", "dot pipi { at = (1px, 2px); fill = blush; } dot pipi2 { at = (6px, 2px); fill = blush; }")], shoulder=4.8, hip=1.8)
m.joint("veil", (0, 31, 3.5), "head")
m.joint("veil_low", (0, 20, 5.5), "veil")
m.joint("staff", (5.3, 12.5, 0), "r_elbow")
m.joint("bloom", (5.5, 12.5, -19), "staff")
m.joint("bloom_in", (5.5, 12.5, -19), "bloom")
SIDES = {"front": (0, -1), "back": (0, 1), "east": (1, 0), "west": (-1, 0)}
for layer, out in (("bloom", 2.2), ("bloom_in", 1.6)):
	for side, (dx, dy) in SIDES.items():
		m.joint(f"{layer}_{side}", (5.5 + dx * out, 12.5 + dy * out, -19), layer)

# Badan: gaun lonceng, selempang mawar, mantel bahu
m.cube("chest", (-3.5, 13, -2), (7, 11, 4), "gown")
m.cube("chest", (-2.8, 12.6, -2.9), (2, 9, 1), "rosehem", mirror=True)
m.cube("chest", (-5.4, 20.4, -3.2), (5, 3, 6), "gownhem", (0, 0, 10), (-2, 22.5, 0), mirror=True)
m.cube("chest", (-3.6, 22.8, -3), (7, 2, 6), "veil")
m.cube("chest", (-1.5, 20, -3.8), (3, 3, 1), "gold", (0, 0, 45), (0, 21.5, -3.4))
m.cube("chest", (-0.5, 21, -4.3), (1, 1, 1), "light")
m.cube("hips", (-4, 11.6, -2.6), (8, 2, 5), "rose")
m.cube("hips", (-1, 11.4, -3.2), (2, 2, 1), "gold")
m.cube("hips", (-3.4, 5, -2), (7, 7, 4), "gown")
m.cube("skirt_front", (-4, 1, -3.4), (8, 11, 1), "gownhem", (-9, 0, 0), (0, 12.5, -2))
m.cube("skirt_front", (-2.8, 3, -4), (2, 9, 1), "rosehem", (-9, 0, 0), (0, 12.5, -2), mirror=True)
m.cube("skirt_back", (-4.5, 1, 2.2), (9, 11, 1), "gownhem", (12, 0, 0), (0, 12.5, 2))
m.limb("skirt", (3.4, 1, -3.4), (1, 11, 7), "gownhem", (0, 0, 13), (3.6, 12.5, 0))
m.limb("skirt", (4.1, 4, -1.5), (1, 8, 3), "rosehem", (0, 0, 13), (3.6, 12.5, 0))

# Kepala: poni belah tengah, kerudung lebar dengan mahkota tipis dan bunga di samping
head(m)
m.cube("head", (-4.3, 29.4, -4.4), (4, 3, 2), "hair", (0, 0, 10), (-4, 30, -4))
m.cube("head", (0.3, 29.4, -4.4), (4, 3, 2), "hair", (0, 0, -10), (4, 30, -4))
m.cube("head", (3.5, 22, -4.2), (1, 9, 2), "hair", mirror=True)
m.cube("head", (-4.8, 30.6, -4), (10, 3, 9), "veil")
m.cube("head", (-3.8, 33, -3), (8, 1, 7), "veil")
m.cube("head", (4, 23.6, -2.2), (1, 8, 7), "veil", (0, 0, 5), (4.4, 31, 0), mirror=True)
m.cube("head", (-5, 30.4, -4.8), (10, 1, 9), "gold")
m.cube("head", (-1, 30.4, -5.4), (2, 2, 1), "gold", (0, 0, 45), (0, 31.4, -5))
m.cube("head", (-0.5, 30.9, -5.8), (1, 1, 1), "light")
m.cube("veil", (-5, 20, 4.2), (10, 13, 1), "veil", (4, 0, 0), (0, 32, 4))
m.cube("veil_low", (-5.5, 8, 5), (11, 12, 1), "veilhem", (7, 0, 0), (0, 20, 5.5))
m.cube("veil_low", (-2, 10.5, 5.6), (4, 4, 1), "rose", (7, 0, 45), (0, 12.5, 5.6))
# Teratai kecil di kerudung
for a in (0, 45):
	m.cube("head", (-7, 30, -3.4), (2, 4, 4), "petal", (a, 0, 14), (-5.6, 32, -1.4))
m.cube("head", (-7.6, 31.3, -2), (1, 1, 1), "light")
m.cube("head", (-6.2, 28.4, -1), (1, 3, 2), "leaf", (24, 0, 0), (-5.6, 31, 0))

# Lengan: lengan baju lonceng
m.limb("arm", (3.4, 17, -1.5), (3, 6, 3), "gown")
m.limb("elbow", (3.9, 11.6, -1), (3, 2, 2), "skin")
m.limb("elbow", (3.4, 14.8, -1.7), (4, 3, 4), "gown")
m.limb("elbow", (2.9, 12.4, -2.2), (5, 3, 6), "gownhem")
m.limb("elbow", (3.3, 15.4, -1.9), (4, 1, 4), "rose")

# Kaki
m.limb("leg", (0.3, 6, -1.4), (3, 6, 3), "gown")
m.limb("knee", (0.3, 1, -1.5), (3, 5, 3), "rose")
m.limb("knee", (0.2, 0, -3), (3, 2, 5), "wood")

# Tongkat: batang, sulur, dan teratai di puncaknya
m.cube("staff", (5, 12, -18), (1, 1, 29), "wood")
m.cube("staff", (4.5, 11.5, 10.6), (2, 2, 2), "gold")
m.cube("staff", (4.5, 11.5, -3), (2, 2, 1), "gold")
m.cube("staff", (4.5, 11.5, -12), (2, 2, 1), "gold")
m.cube("staff", (4, 11, -19), (3, 3, 2), "gold")
m.cube("staff", (6, 12, -16.6), (3, 1, 2), "leaf", (0, -34, 0), (6, 12.5, -16))
m.cube("staff", (2, 12, -14.6), (3, 1, 2), "leaf", (0, 34, 0), (5, 12.5, -14))
m.cube("bloom", (4, 11, -23), (3, 3, 4), "light")
m.cube("bloom", (4.5, 11.5, -24.6), (2, 2, 2), "light", (0, 0, 45))
for layer, out, w, h in (("bloom", 2.2, 4, 7), ("bloom_in", 1.6, 3, 6)):
	for side, (dx, dy) in SIDES.items():
		cx, cy = 5.5 + dx * out, 12.5 + dy * out
		sx, sy = (w, 1) if dy else (1, w)
		m.cube(f"{layer}_{side}", (cx - sx / 2, cy - sy / 2, -19 - h), (sx, sy, h), "petal")
		sx, sy = (w - 2, 1) if dy else (1, w - 2)
		m.cube(f"{layer}_{side}", (cx - sx / 2, cy - sy / 2, -20 - h), (sx, sy, 1), "petal")


def bloom(open_, spin=0):
	"""Sudut kelopak: 0 = kuncup, 70 = mekar penuh."""
	pose = {"bloom": (0, 0, spin), "bloom_in": (0, 0, 45)}
	for layer, k in (("bloom", 1), ("bloom_in", .6)):
		for side, (dx, dy) in SIDES.items():
			pose[f"{layer}_{side}"] = (-dy * open_ * k, -dx * open_ * k, 0)
	return pose


STANCE = {"r_arm": (-24, 4, -8), "r_elbow": (-56, 0, 0), "staff": (-8, 0, 0), "l_arm": (-26, -16, 6), "l_elbow": (-58, 0, 0), "veil": (2, 0, 0), "veil_low": (2, 0, 0),
	"r_leg": (0, -3, 0), "l_leg": (0, 3, 0), "head": (3, 0, 0), **bloom(16)}
breathe = lambda s, lo, hi: {f"{l}_{k}": sway(s, bloom((lo + hi) / 2)[f"{l}_{k}"], tuple(v * (hi - lo) / 2 for v in bloom(1)[f"{l}_{k}"]), .2) for l in ("bloom", "bloom_in") for k in SIDES}
idle(m, STANCE, {"veil": sway(4, (2, 0, 0), (1.5, 0, 0), .25), "veil_low": sway(4, (3, 0, 0), (3, 0, 1), .4), "r_elbow": sway(4, (-56, 0, 0), (2, 0, 0), .2), "l_elbow": sway(4, (-58, 0, 0), (3, 0, 0), .3), **breathe(4, 10, 26)})
walk(m, STANCE, {"veil": sway(.9, (10, 0, 0), (3, 0, 2), .2), "veil_low": sway(.9, (14, 0, 0), (6, 0, 2), .4), "skirt_front": sway(.9, (-14, 0, 0), (8, 0, 0), .1), "skirt_back": sway(.9, (10, 0, 0), (8, 0, 0), .3)}, .9, 24, .3, 4)

# Sentuhan Pulih: tongkat terangkat, bunga mekar di 0,4 detik (tick 8)
action(m, "cast", 1.2, STANCE, [
	(.2, "ease_in", {"hips.position": (0, -1, 0), "chest": (10, 8, 0), "head": (6, -6, 0), "r_arm": (-14, 0, -8), "r_elbow": (-70, 0, 0), "l_arm": (-40, -30, 0), "l_elbow": (-80, 0, 0), "veil_low": (-6, 0, 0), **bloom(0)}),
	(.4, "ease_out", {"hips.position": (0, 1, 0), "chest": (-8, -10, 0), "head": (-8, 8, 0), "r_arm": (-104, 0, -6), "r_elbow": (-20, 0, 0), "staff": (24, 0, 0), "l_arm": (-60, 0, 44), "l_elbow": (-20, 0, 0), "veil": (10, 0, 0), "veil_low": (20, 0, 0), "skirt_back": (10, 0, 0), **bloom(74, 45)}),
	(.8, "ease_in_out", {"hips.position": (0, .6, 0), "chest": (-6, -8, 0), "head": (-6, 6, 0), "r_arm": (-98, 0, -6), "r_elbow": (-24, 0, 0), "staff": (20, 0, 0), "l_arm": (-54, 0, 40), "l_elbow": (-24, 0, 0), "veil_low": (6, 0, 0), **bloom(60, 45)})])

# Mekar Cahaya Suci (SelinSacredBloom): berdoa berlutut, bangkit mengangkat tongkat di 1,35 detik, dan menurunkan cahaya di 4,8 detik (tick 96)
PRAY = {"hips.position": (0, -5, 0), "chest": (16, 0, 0), "head": (4, 0, 0), "r_arm": (-44, 0, -16), "r_elbow": (-70, 0, 0), "staff": (24, 0, 0), "l_arm": (-44, -32, 0), "l_elbow": (-78, 0, 0),
	"r_leg": (-80, 0, 0), "r_knee": (84, 0, 0), "l_leg": (6, 0, 0), "l_knee": (76, 0, 0), "skirt_front": (-34, 0, 0), "skirt_back": (22, 0, 0), "veil": (-6, 0, 0), "veil_low": (4, 0, 0), **bloom(0)}
RAISE = {"hips.position": (0, 1, 0), "chest": (-12, 0, 0), "head": (-20, 0, 0), "r_arm": (-158, 0, -8), "r_elbow": (-8, 0, 0), "staff": (72, 0, 0), "l_arm": (-120, 0, 50), "l_elbow": (-16, 0, 0), "veil": (16, 0, 0), "veil_low": (20, 0, 0), "skirt_back": (8, 0, 0)}
CALL = {"hips.position": (0, -1, 0), "chest": (14, 0, 0), "head": (-4, 0, 0), "r_arm": (-70, 0, -6), "r_elbow": (-10, 0, 0), "staff": (-8, 0, 0), "l_arm": (-70, 0, 70), "l_elbow": (-10, 0, 0), "veil": (30, 0, 0), "veil_low": (34, 0, 0), "skirt_front": (-20, 0, 0), "skirt_back": (24, 0, 0)}
action(m, "ultimate", 6.6, STANCE, [(.4, "ease_out", PRAY), (.9, "ease_in", {**PRAY, "chest": (19, 0, 0)}), (1.35, "ease_out", {**RAISE, **bloom(30, 45)}), (2, "ease_out", {**RAISE, **bloom(80, 90)})]
	+ [(round(2 + .5 * i, 2), "ease_in_out", {**RAISE, "hips.position": (0, 1 + .8 * (i % 2), 0), "veil_low": (20 + 8 * (i % 2), 0, 0), **bloom(80 - 8 * (i % 2), 90 + 45 * i)}) for i in range(1, 6)]
	+ [(4.8, "ease_out", {**CALL, **bloom(84, 360)}), (5.7, "ease_in_out", {**CALL, "veil": (8, 0, 0), "veil_low": (8, 0, 0), **bloom(60, 360)}), (6.55, "linear", {**STANCE, **bloom(16, 360)})])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 248 and g > 200 and r - b > 45)
