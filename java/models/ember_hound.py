"""Anjing Bara: mob baru, anjing pemburu sebesar anak sapi. Kulit retak berlava, surai api di tengkuk, menyembur api dari rahang yang menganga."""
from gerak import hold, sway
from monster import act, art, beast, bone, die, flesh, front, glow, rock, steps

m = beast("ember_hound", {
	"hide": "(#1e191d, #3a3033, #6b5653)",
	"lava": "(#ea4a18, #ff9428, #ffea90)",
	"bone": "(#8f8074, #cfc0a4, #f4ead0)",
	"gum": "(#5a1a1a, #9c2f28, #e05a3a)",
	"eye": "#ffea90",
}, {
	"hide": rock("hide", "lava", .07), "fur": flesh("hide", density=.24), "lava": glow("lava"), "bone": bone("bone"), "gum": flesh("gum"),
}, [art("mata", ["......", "ee..ee", "be..eb"], {"e": "eye", "b": "black"})],
	shoulder=(12, -6), rump=(12, 7), fore=3.4, hind=3, neck=(0, 15, -9))
m.joint("mane", (0, 17, -6), "chest")
m.joint("tail2", (0, 13, 17), "tail")

# Dada dalam, pinggang ramping
m.cube("chest", (-5, 9, -10), (10, 10, 10), "hide")
m.cube("chest", (-4, 10, 0), (8, 8, 5), "fur")
m.cube("hips", (-4.4, 9.4, 4), (9, 8, 6), "hide")
m.cube("chest", (-3, 7.6, -8), (6, 2, 7), "lava")
for z in (-6, -3, 0):
	m.cube("chest", (4.3, 10.4, z), (1, 6, 1), "lava", mirror=True)
for z, h in ((-1, 4), (3, 3), (6.5, 3)):
	m.cube("chest" if z < 4 else "hips", (-1, 17, z), (2, h, 2), "bone", (24, 0, 0))

# Surai api
for x, y, z, h, rx, rz in ((-4, 17, -8, 7, 16, 22), (-1, 17, -9, 10, 14, 0), (2, 17, -8, 7, 16, -22), (-3, 17, -4, 6, 26, 14), (1, 17, -4, 7, 26, -14)):
	m.cube("mane", (x, y, z), (2, h, 2), "lava", (rx, 0, rz), (x + 1, y, z + 1))

# Kepala bertaring, tanduk tulang ke belakang
m.cube("chest", (-3, 12, -12), (6, 6, 5), "fur", (-16, 0, 0))
m.cube("head", (-3.5, 13, -16), (7, 6, 7), "hide", chart=front("mata", 0, 0))
m.cube("head", (-2.5, 13.6, -21), (5, 3, 6), "hide")
m.cube("head", (-1, 16, -21.4), (2, 1, 2), "gum")
m.cube("head", (1.5, 11.6, -20.6), (1, 2, 1), "bone", mirror=True)
m.cube("head", (1.6, 12.4, -17.6), (1, 1, 1), "bone", mirror=True)
m.cube("head", (-2, 12.8, -19.8), (4, 1, 5), "lava")
m.cube("head", (2.4, 18, -13), (2, 4, 3), "fur", (10, 0, -14), mirror=True)
m.cube("head", (1.6, 18.4, -15), (1, 2, 5), "bone", (30, 0, 0), mirror=True)
m.cube("jaw", (-2.4, 11.4, -20), (5, 2, 8), "gum")
m.cube("jaw", (1.2, 13, -19.6), (1, 2, 1), "bone", mirror=True)

# Kaki: cakar menyala
m.limb("fore", (1.8, 6, -8), (4, 8, 4), "hide")
m.limb("wrist", (2.2, 1, -7.4), (3, 6, 3), "fur")
m.limb("wrist", (1.8, 0, -9), (4, 2, 5), "hide")
m.limb("wrist", (2, 0, -10), (1, 1, 1), "lava")
m.limb("wrist", (4, 0, -10), (1, 1, 1), "lava")
m.limb("hind", (1.6, 6, 4.4), (4, 8, 6), "hide")
m.limb("hock", (2, 1, 7), (3, 7, 3), "fur", (-10, 0, 0))
m.limb("hock", (1.6, 0, 4.6), (4, 2, 5), "hide")

# Ekor bersegmen dengan ujung api
m.cube("tail", (-1.5, 12, 9), (3, 3, 8), "fur")
m.cube("tail2", (-1, 12.4, 16), (2, 2, 6), "fur")
m.cube("tail2", (-1.5, 12, 21), (3, 3, 4), "lava", (0, 0, 45))

STANCE = {"head": (6, 0, 0), "jaw": (6, 0, 0), "tail": (26, 0, 0), "tail2": (-34, 0, 0), "mane": (0, 0, 0)}
at = lambda b: STANCE.get(b, (0, 0, 0))
m.motion("idle", 4, {"chest": sway(4, (0, 0, 0), (1.5, 0, 0)), "head": sway(4, at("head"), (3, 9, 0), .1, 16), "jaw": sway(4, (10, 0, 0), (5, 0, 0)), "tail": sway(4, at("tail"), (3, 14, 0)), "tail2": sway(4, at("tail2"), (3, 18, 0), .8), "mane": sway(4, (0, 0, 0), (5, 0, 4), .3)})
# Berlari: punggung menekuk dan meregang seperti anjing pemburu
R = .55
run = lambda a, p: sway(R, (0, 0, 0), (a, 0, 0), p)
m.motion("walk", R, {"root.position": sway(R, (0, .6, 0), (0, 1.2, 0)), "hips": sway(R, (0, 0, 0), (7, 0, 0)), "chest": sway(R, (0, 0, 0), (-10, 0, 0)), "head": sway(R, (6, 0, 0), (8, 0, 0), .1), "jaw": sway(R, (16, 0, 0), (8, 0, 0)),
	"r_fore": run(46, 0), "l_fore": run(46, .1), "r_hind": run(46, .5), "l_hind": run(46, .6), "r_wrist": sway(R, (-26, 0, 0), (26, 0, 0), .3), "l_wrist": sway(R, (-26, 0, 0), (26, 0, 0), .4), "r_hock": sway(R, (22, 0, 0), (22, 0, 0), .8), "l_hock": sway(R, (22, 0, 0), (22, 0, 0), .9),
	"tail": sway(R, (6, 0, 0), (12, 6, 0), .2), "tail2": sway(R, (-6, 0, 0), (14, 8, 0), .4), "mane": sway(R, (24, 0, 0), (8, 0, 4), .2)})
# Terkaman: kena di 0,45 detik (tick 9)
act(m, "attack", .9, STANCE, [(.25, "ease_in", {**STANCE, "hips.position": (0, -3, 4), "hips": (-6, 0, 0), "chest": (10, 0, 0), "head": (-10, 0, 0), "jaw": (20, 0, 0), "r_hind": (-30, 0, 0), "l_hind": (-30, 0, 0), "r_hock": (40, 0, 0), "l_hock": (40, 0, 0), "r_fore": (-30, 0, 0), "l_fore": (-30, 0, 0)}),
	(.4, "ease_in", {**STANCE, "hips.position": (0, 3, -6), "hips": (-14, 0, 0), "chest": (-6, 0, 0), "head": (-8, 0, 0), "jaw": (56, 0, 0), "r_hind": (40, 0, 0), "l_hind": (40, 0, 0), "r_fore": (-70, 0, 0), "l_fore": (-70, 0, 0), "mane": (30, 0, 0)}),
	(.47, "ease_out", {**STANCE, "hips.position": (0, 1, -8), "hips": (4, 0, 0), "head": (22, 0, 12), "jaw": (0, 0, 0), "r_hind": (30, 0, 0), "l_hind": (30, 0, 0), "r_fore": (-40, 0, 0), "l_fore": (-40, 0, 0), "mane": (10, 0, 0)}), (.62, "ease_in_out", {**STANCE, "hips.position": (0, 0, -5), "head": (16, 0, -12), "jaw": (2, 0, 0)})])
# Semburan api: menarik napas 0,6 detik, menyembur dari 0,7 sampai 1,6 detik (tick 14 sampai 32)
FIRE = {**STANCE, "hips.position": (0, -1, -2), "chest": (8, 0, 0), "head": (-2, 0, 0), "jaw": (50, 0, 0), "mane": (34, 0, 0), "r_fore": (-16, 0, -8), "l_fore": (-16, 0, 8), "tail": (50, 0, 0)}
act(m, "special", 2, STANCE, [(.55, "ease_in_out", {**STANCE, "hips.position": (0, 0, 2), "chest": (-14, 0, 0), "head": (-24, 0, 0), "jaw": (14, 0, 0), "mane": (-16, 0, 0)}), (.7, "ease_out", FIRE), (1, "linear", {**FIRE, "head": (0, 16, 0)}), (1.3, "linear", {**FIRE, "head": (0, -16, 0)}), (1.6, "linear", {**FIRE, "head": (0, 6, 0)})])
SIDE = {"hips.position": (0, -7.5, 0), "hips": (0, 0, 86), "head": (10, 16, 0), "jaw": (30, 0, 0), "r_fore": (-20, 0, 0), "l_fore": (-40, 0, 0), "r_hind": (24, 0, 0), "l_hind": (10, 0, 0), "tail": (0, 30, 0), "tail2": (0, 20, 0), "mane": (30, 0, 0)}
die(m, STANCE, [(.3, "ease_in", {**STANCE, "hips.position": (0, -2, 0), "hips": (10, 0, 14), "head": (-20, 0, 0), "r_fore": (-40, 0, 0), "l_fore": (-20, 0, 0)}), (.65, "ease_out", SIDE), (1, "linear", SIDE)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 226 and r - b > 90)
