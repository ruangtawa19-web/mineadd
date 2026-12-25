"""Trenggiling Batu: mob zona Terra. Berjalan di dua kaki belakang seperti trenggiling tanah, cakar depan ditekuk di dada, ekor selebar badannya.
Sisiknya lempeng batu berurat amber yang bertumpuk seperti buah pinus. Jurusnya menggulung jadi bola lalu menggelinding."""
from gerak import hold, sway
from monster import act, art, beast, bone, die, flesh, front, glow, steps

SCALE = ("fill = scale; grain = grains.clustered; pattern border { paint = fill.light; width = 1px; edges = bottom; } "
	"pattern border { paint = fill.shadow; width = 1px; edges = top; } pattern ao { strength = 0.6; radius = 3u; }")
m = beast("stone_pangolin", {
	"scale": "(#4a3524, #8a6640, #c79c62)", "dark": "(#33261c, #5f4730, #8f6e48)",
	"skin": "(#8a6a58, #c49c80, #ecccac)", "claw": "(#9c8c70, #d8caa6, #fff6da)",
	"glow": "(#e08a1e, #ffc23d, #fff0a8)", "eye": "#1a1410",
}, {"scale": SCALE, "dark": SCALE.replace("fill = scale", "fill = dark"), "skin": flesh("skin", density=.12), "claw": bone("claw"), "glow": glow("glow")},
	[art("mata", ["......", "e....e", "......"], {"e": "eye"})],
	shoulder=(11, -6), rump=(10, 3), fore=4, hind=3.6, neck=(0, 13, -9))
m.joint("ball", (0, 9, 0), "root")
m.joints["hips"] = ((0, 10, 3), "ball", "role = hips;")
m.joint("tail2", (0, 9, 13), "tail")
m.joint("tail3", (0, 8, 20), "tail2")
first = ["root", "ball"]
m.joints = {**{k: m.joints[k] for k in first}, **{k: v for k, v in m.joints.items() if k not in first}}

# Badan: perut polos, punggung empat baris sisik yang ujungnya menindih baris berikutnya
m.cube("chest", (-4, 7, -9), (8, 8, 9), "skin")
m.cube("hips", (-4, 6, -1), (8, 8, 8), "skin")
for part, z, y, w in (("chest", -10, 13, 10), ("chest", -6, 14, 12), ("hips", -2, 14, 13), ("hips", 2, 13, 12)):
	m.cube(part, (-w / 2, y, z), (w, 2, 6), "scale", (10, 0, 0))
	m.cube(part, (w / 2 - 1, y - 6, z), (2, 7, 5), "dark", (0, 10, -8), mirror=True)
	m.cube(part, (-1, y + 1.4, z + 1), (2, 2, 5), "dark", (22, 0, 0))
for z in (-5.4, -1.2, 2.8):
	m.cube("chest" if z < -2 else "hips", (-4, 16.2, z), (8, 1, 1), "glow")
	m.cube("chest" if z < -2 else "hips", (6, 9, z), (1, 5, 1), "glow", (0, 0, -8), mirror=True)

# Kepala kerucut kecil, topi sisik
m.cube("chest", (-3, 10, -12), (6, 5, 5), "dark", (-8, 0, 0))
m.cube("head", (-3, 11, -15), (6, 5, 6), "skin", chart=front("mata", 0, 1))
m.cube("head", (-2, 11, -19), (4, 3, 5), "skin")
m.cube("head", (-1, 11.4, -21), (2, 2, 3), "dark")
m.cube("head", (-3.5, 15, -15), (7, 2, 7), "scale", (8, 0, 0))
m.cube("head", (-2.5, 14, -17.4), (5, 1, 4), "dark", (12, 0, 0))

# Lengan pendek berotot dengan tiga cakar panjang; kaki belakang gemuk
m.limb("fore", (2.4, 5, -8), (4, 7, 4), "skin")
m.limb("fore", (3.4, 7, -8.6), (4, 5, 5), "dark", (0, 0, -8))
m.limb("wrist", (2.6, 2, -8), (3, 4, 3), "skin")
for x in (2.4, 3.6, 4.8):
	m.limb("wrist", (x, 1, -11), (1, 1, 4), "claw", (-14, 0, 0))
m.limb("hind", (1.6, 4, 0), (5, 7, 6), "skin")
m.limb("hind", (3.2, 5, -.4), (4, 6, 7), "scale", (0, 0, -6))
m.limb("hock", (1.8, 0, .4), (4, 5, 4), "skin")
m.limb("hock", (1.6, 0, -2), (4, 2, 4), "dark")

# Ekor lebar bertepi tajam
for part, z, w, n in (("tail", 6, 10, 7), ("tail2", 13, 9, 7), ("tail3", 20, 7, 7)):
	y = 8 - (z - 6) / 8
	m.cube(part, (-w / 2 + 1, y - 1, z), (w - 2, 3, n), "skin")
	m.cube(part, (-w / 2, y + 2, z - 1), (w, 2, 5), "scale", (10, 0, 0))
	m.cube(part, (-w / 2 + .5, y + 1.8, z + 3), (w - 1, 2, 5), "dark", (10, 0, 0))
	m.cube(part, (w / 2 - 1, y, z + 1), (2, 2, 5), "claw", (0, 14, 0), mirror=True)
m.cube("tail3", (-2, 6, 26), (4, 2, 4), "scale")

STANCE = {"chest": (-14, 0, 0), "head": (16, 0, 0), "r_fore": (-30, 0, 0), "l_fore": (-30, 0, 0), "r_wrist": (-70, 0, 0), "l_wrist": (-70, 0, 0), "tail": (4, 0, 0), "tail2": (2, 0, 0), "tail3": (4, 0, 0)}
at = lambda b: STANCE.get(b, (0, 0, 0))
base = lambda: {b: hold(v) for b, v in STANCE.items()}
m.motion("idle", 4, {**base(), "chest": sway(4, at("chest"), (2, 0, 0)), "head": sway(4, at("head"), (4, 12, 0), .1, 16), "r_wrist": sway(4, at("r_wrist"), (10, 0, 0), .2), "l_wrist": sway(4, at("l_wrist"), (10, 0, 0), .5), "tail": sway(4, at("tail"), (1, 6, 0)), "tail2": sway(4, at("tail2"), (1, 8, 0), .8)})
W = .8
m.motion("walk", W, {**base(), "root.position": steps(W, .6), "hips": sway(W, (0, 0, 0), (0, 5, 4)), "chest": sway(W, (-6, 0, 0), (0, -5, -2)), "head": sway(W, (10, 0, 0), (3, 3, 0), .1), "r_hind": sway(W, (0, 0, 0), (-32, 0, 0)), "l_hind": sway(W, (0, 0, 0), (32, 0, 0)), "r_hock": sway(W, (16, 0, 0), (16, 0, 0), .72), "l_hock": sway(W, (16, 0, 0), (16, 0, 0), .22), "tail": sway(W, (6, 0, 0), (0, 9, 0), .2), "tail2": sway(W, (0, 0, 0), (0, 10, 0), .3)})
# Cakaran dua tangan: kena di 0,45 detik (tick 9)
UP = {**STANCE, "hips.position": (0, 1, 2), "hips": (-16, 0, 0), "chest": (-26, 0, 0), "head": (24, 0, 0), "r_fore": (-120, 0, 26), "l_fore": (-120, 0, -26), "r_wrist": (-20, 0, 0), "l_wrist": (-20, 0, 0), "tail": (-6, 0, 0)}
DOWN = {**STANCE, "hips.position": (0, -1, -4), "hips": (12, 0, 0), "chest": (10, 0, 0), "head": (-10, 0, 0), "r_fore": (-46, 0, -14), "l_fore": (-46, 0, 14), "r_wrist": (-10, 0, 0), "l_wrist": (-10, 0, 0), "r_hind": (-12, 0, 0), "l_hind": (-12, 0, 0), "tail": (16, 0, 0)}
act(m, "attack", .9, STANCE, [(.3, "ease_in", UP), (.45, "ease_out", DOWN), (.6, "ease_in_out", DOWN)])
# Menggulung 0,8 detik (tick 16), menggelinding sampai 2 detik (tick 40), lalu terbuka dan pusing
CURL = {**STANCE, "ball.position": (0, -1, 0), "hips": (-20, 0, 0), "chest": (62, 0, 0), "head": (74, 0, 0), "r_fore": (-60, 0, 0), "l_fore": (-60, 0, 0), "r_wrist": (-90, 0, 0), "l_wrist": (-90, 0, 0),
	"r_hind": (-86, 0, 0), "l_hind": (-86, 0, 0), "r_hock": (60, 0, 0), "l_hock": (60, 0, 0), "tail": (-78, 0, 0), "tail2": (-82, 0, 0), "tail3": (-78, 0, 0)}
spin = lambda a, p: {**p, "ball": (a, 0, 0)}
act(m, "special", 2.8, STANCE, [(.3, "ease_in_out", {**UP, "ball": (0, 0, 0)}), (.6, "ease_in", spin(0, CURL)), (.8, "ease_in", spin(-30, CURL)), (1.2, "linear", spin(330, CURL)), (1.6, "linear", spin(690, CURL)), (2, "ease_out", spin(1050, CURL)),
	(2.3, "ease_out", spin(1080, {**STANCE, "head": (4, 0, 18), "chest": (4, 0, 8), "hips.position": (0, -1, 0)})), (2.55, "ease_in_out", spin(1080, {**STANCE, "head": (4, 0, -18), "chest": (0, 0, -8)})), (2.799, "linear", spin(1080, STANCE))])
SIDE = {**STANCE, "ball.position": (0, -4, 0), "ball": (0, 0, 84), "chest": (30, 0, 0), "head": (34, 0, 0), "tail": (-30, 0, 0), "tail2": (-34, 0, 0), "tail3": (-30, 0, 0), "r_hind": (-30, 0, 0), "l_hind": (-50, 0, 0)}
die(m, STANCE, [(.3, "ease_in", {**STANCE, "ball": (0, 0, 16), "head": (-16, 0, 0), "chest": (-24, 0, 0)}), (.65, "ease_out", SIDE), (1, "linear", SIDE)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 215 and g > 125 and r - b > 80 and not (r < 240 and b > 90))
