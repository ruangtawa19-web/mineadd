"""Kelinci Tanduk: mob baru, seukuran serigala kecil. Kaki belakang besar untuk melompat, satu tanduk panjang menyala untuk menyeruduk."""
from gerak import hold, sway
from monster import act, art, beast, die, flesh, front, glow, steps

m = beast("horn_rabbit", {
	"fur": "(#5d7390, #a9bfd0, #eef6f7)",
	"back": "(#2b3f66, #48659a, #7b9cc7)",
	"inner": "(#8c4b62, #cf7f8f, #f4b9b6)",
	"horn": "(#e08a2a, #ffd066, #fff6cc)",
	"claw": "(#33384a, #565f76, #8b97ab)",
	"eye": "#ff5a4a", "pink": "#cf7f8f",
}, {
	"fur": flesh("fur", density=.16), "back": flesh("back", density=.26, phase=5), "inner": flesh("inner"), "horn": glow("horn"), "claw": flesh("claw"),
}, [art("mata", [".bbb", ".beb", "..b."], {"b": "black", "e": "eye"}), art("hidung", ["pp", "bb"], {"p": "pink", "b": "black"})],
	shoulder=(6, -4), rump=(8, 3), fore=2.4, hind=3.4, neck=(0, 9.5, -5.5))
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_ear", (1.8 * x, 14, -6), "head")
	m.joint(s + "_tip", (1.8 * x, 19, -5), s + "_ear")

# Badan membulat ke belakang, punggung biru tua
m.cube("hips", (-4, 4.6, -1), (8, 8, 8), "fur")
m.cube("hips", (-3.4, 11, -0.4), (7, 2, 7), "back", (-8, 0, 0))
m.cube("chest", (-3, 5, -6), (6, 7, 6), "fur")
m.cube("chest", (-2.5, 11, -5.6), (5, 1, 6), "back", (8, 0, 0))
m.cube("chest", (-2.5, 5.4, -7), (5, 5, 2), "fur", (14, 0, 0))
m.cube("tail", (-1.5, 9, 6.4), (3, 3, 3), "fur", (0, 0, 45))

# Kepala: pipi lebar, mata samping, tanduk di dahi
m.cube("head", (-3, 8.6, -11), (6, 6, 6), "fur")
m.cube("head", (-3.4, 12.6, -10), (7, 2, 5), "back")
m.cube("head", (-1.5, 9, -12.2), (3, 3, 2), "fur", chart=front("hidung"))
m.cube("head", (2.2, 8.4, -10), (2, 3, 4), "fur", mirror=True)
m.cube("head", (2.6, 11, -10.6), (1, 3, 4), "back", mirror=True, chart="face east { stamp mata { at = (0px, 0px); protect = true; } } face west { stamp mata { at = (0px, 0px); protect = true; } }")
m.cube("jaw", (-1, 8, -11.6), (2, 1, 3), "inner")
m.cube("head", (-1.5, 13, -13.4), (3, 3, 4), "horn", (-20, 0, 0), (0, 14, -10))
m.cube("head", (-1, 13.4, -18), (2, 2, 5), "horn", (-20, 0, 0), (0, 14, -10))
m.cube("head", (-0.5, 13.8, -22.4), (1, 1, 5), "horn", (-20, 0, 0), (0, 14, -10))

# Telinga: tegak dengan ujung terlipat
m.limb("ear", (0.8, 14, -6.6), (2, 6, 1), "back")
m.limb("ear", (1.3, 14.4, -7), (1, 5, 1), "inner")
m.limb("tip", (0.8, 19.4, -5.6), (2, 4, 1), "back")

# Kaki: depan kecil, belakang berpaha besar
m.limb("fore", (1.4, 3, -5), (2, 4, 2), "fur")
m.limb("wrist", (1.2, 0, -5.6), (2, 4, 3), "back")
m.limb("hind", (2.6, 4, 0), (3, 7, 6), "back", (12, 0, 0))
m.limb("hock", (3, 1, 3.4), (2, 5, 2), "fur", (-14, 0, 0))
m.limb("hock", (2.6, 0, -3), (3, 2, 8), "fur")
m.limb("hock", (2.6, 0, -4), (3, 1, 2), "claw")

STANCE = {"head": (4, 0, 0), "r_ear": (10, 0, -8), "l_ear": (6, 0, 10), "r_tip": (18, 0, 0), "l_tip": (34, 0, 0)}
at = lambda b: STANCE.get(b, (0, 0, 0))
m.motion("idle", 4, {"chest": sway(4, (0, 0, 0), (2, 0, 0)), "head": sway(4, at("head"), (4, 10, 0), .1, 16), "r_ear": sway(4, at("r_ear"), (8, 0, 3), .3), "l_ear": sway(4, at("l_ear"), (10, 0, 4), .6),
	"r_tip": hold(at("r_tip")), "l_tip": sway(4, at("l_tip"), (6, 0, 0), .1), "tail": sway(1, (0, 0, 0), (0, 8, 0))[:-1] + [(4, (0, 0, 0), "linear")], "jaw": hold((0, 0, 0))})
# Lari melompat: badan meregang di udara, menekuk saat mendarat
R = .6
m.motion("walk", R, {"root.position": [(0, (0, 0, 0), "ease_out"), (.25, (0, 5, 0), "ease_in"), (.5, (0, 0, 0), "linear"), (R, (0, 0, 0), "linear")],
	"hips": [(0, (10, 0, 0), "ease_out"), (.2, (-14, 0, 0), "ease_in_out"), (.45, (12, 0, 0), "ease_out"), (R, (10, 0, 0), "linear")],
	"chest": [(0, (6, 0, 0), "ease_out"), (.2, (-6, 0, 0), "ease_in_out"), (.45, (4, 0, 0), "linear"), (R, (6, 0, 0), "linear")], "head": sway(R, (4, 0, 0), (6, 0, 0), .4),
	**{s + b: [(0, a, "ease_out"), (.2, c, "ease_in_out"), (.45, d, "ease_out"), (R, a, "linear")] for s in ("r_", "l_") for b, a, c, d in
		(("hind", (-34, 0, 0), (62, 0, 0), (-50, 0, 0)), ("hock", (24, 0, 0), (30, 0, 0), (20, 0, 0)), ("fore", (20, 0, 0), (-70, 0, 0), (-10, 0, 0)), ("ear", (30, 0, 0), (62, 0, 0), (20, 0, 0)))}})
# Tandukan pendek: kena di 0,35 detik (tick 7)
act(m, "attack", .8, STANCE, [(.2, "ease_in", {"hips.position": (0, -1, 3), "head": (26, 0, 0), "r_ear": (50, 0, 0), "l_ear": (50, 0, 0), "r_hind": (-14, 0, 0), "l_hind": (-14, 0, 0)}),
	(.35, "ease_out", {"hips.position": (0, 2, -6), "hips": (-8, 0, 0), "head": (-26, 0, 0), "r_hind": (40, 0, 0), "l_hind": (40, 0, 0), "r_fore": (-40, 0, 0), "l_fore": (-40, 0, 0), "r_ear": (60, 0, 0), "l_ear": (60, 0, 0)})])
# Seruduk: mengais tanah 0,9 detik (tick 18), lalu meluncur dengan tanduk rata ke depan sampai 1,5 detik
DIG = {"hips.position": (0, -2, 3), "hips": (-6, 0, 0), "chest": (14, 0, 0), "head": (24, 0, 0), "r_ear": (64, 0, 0), "l_ear": (64, 0, 0), "r_hind": (-20, 0, 0), "l_hind": (-20, 0, 0), "r_fore": (-24, 0, 0), "l_fore": (-24, 0, 0)}
FLY = {"hips.position": (0, 3, -3), "hips": (0, 0, 0), "chest": (4, 0, 0), "head": (14, 0, 0), "r_ear": (78, 0, 0), "l_ear": (78, 0, 0), "r_hind": (74, 0, 0), "l_hind": (74, 0, 0), "r_hock": (24, 0, 0), "l_hock": (24, 0, 0), "r_fore": (-84, 0, 0), "l_fore": (-84, 0, 0)}
act(m, "special", 1.9, STANCE, [(.3, "ease_in_out", DIG), (.45, "ease_in", {**DIG, "r_fore": (30, 0, 0)}), (.6, "ease_out", DIG), (.75, "ease_in", {**DIG, "r_fore": (30, 0, 0)}), (.88, "ease_in", DIG),
	(.98, "linear", FLY), (1.5, "ease_in_out", FLY), (1.7, "ease_out", {"hips.position": (0, -1, 0), "chest": (10, 0, 0), "r_fore": (-20, 0, 0), "l_fore": (-20, 0, 0)})])
SIDE = {"hips.position": (0, -4.5, 0), "hips": (0, 0, 88), "head": (-14, 10, 0), "r_hind": (30, 0, 0), "l_hind": (10, 0, 0), "r_fore": (-20, 0, 0), "l_fore": (-50, 0, 0), "r_ear": (50, 0, 0), "l_ear": (70, 0, 0)}
die(m, STANCE, [(.25, "ease_in", {"hips.position": (0, 4, 1), "hips": (-20, 0, 24), "head": (-30, 0, 0)}), (.6, "ease_out", SIDE), (1, "linear", SIDE)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 220 and r - b > 45 and (g < 100 or g > 130))
