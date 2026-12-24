"""Kodok Wabah: mob zona Venom. Kodok tebu sebesar babi: kelenjar racun menggembung di belakang mata, mulut selebar kepala, lidah melesat lalu menarik mangsa."""
from gerak import hold, sway
from monster import act, art, beast, bone, die, flesh, front, glow

m = beast("plague_toad", {
	"skin": "(#3c3a22, #6e6b38, #a5a058)", "belly": "(#8c8458, #cfc68c, #f4edc0)", "wart": "(#4c2a3a, #7d4458, #b0707c)",
	"glow": "(#6cb81e, #b4ff48, #efffb0)", "tongue": "(#a03050, #e8607c, #ffa8b0)", "gum": "(#4a1628, #7e2a40, #b04a5c)", "eye": "#ffb52e",
}, {"skin": flesh("skin", "wart", .22), "belly": flesh("belly", density=.14), "wart": flesh("wart"), "glow": glow("glow"), "tongue": bone("tongue"), "gum": bone("gum")},
	[art("mata", ["....", ".ee.", ".bb.", ".ee."], {"e": "eye", "b": "black"})],
	shoulder=(7, -5), rump=(6, 6), fore=6, hind=6, neck=(0, 9, -5))
m.joint("throat", (0, 6, -6), "chest")
for i in range(1, 5):
	m.joint(f"tongue{i}", (0, 8, -8), "head" if i == 1 else f"tongue{i - 1}")

# Badan lebar, depan terangkat
m.cube("chest", (-7, 3, -6), (14, 9, 9), "skin")
m.cube("hips", (-6.5, 2.4, 2), (13, 8, 8), "skin")
m.cube("chest", (-6, 2, -5), (12, 2, 13), "belly")
m.cube("throat", (-5, 3, -10), (10, 5, 6), "belly")
for x, y, z, n in ((-5, 12, -2, 2), (2, 12, 0, 3), (-2, 12, -4, 2), (4, 11.4, -4, 2), (-4, 10, 4, 3), (1, 10, 6, 2), (-1, 10, 3, 2)):
	m.cube("chest" if z < 2 else "hips", (x, y - .6, z), (n, 2, n), "wart")
	m.cube("chest" if z < 2 else "hips", (x + .5, y + 1, z + .5), (n - 1, 1, n - 1), "glow")

# Kepala: rahang atas pipih, mata menonjol, kelenjar parotoid besar
m.cube("head", (-7, 8, -14), (14, 4, 10), "skin")
m.cube("head", (-6, 7.4, -13.4), (12, 1, 9), "gum")
m.cube("head", (3, 11, -11), (4, 4, 4), "skin", mirror=True, chart=front("mata"))
m.cube("head", (2.6, 14.4, -11.4), (5, 1, 5), "wart", mirror=True)
m.cube("head", (5, 10, -6), (4, 4, 8), "wart", (0, -8, -10), mirror=True)
m.cube("head", (6, 13, -5), (2, 1, 5), "glow", (0, -8, -10), mirror=True)
m.cube("head", (1.4, 11, -14), (1, 1, 1), "wart", mirror=True)
m.cube("jaw", (-6.6, 5, -13.6), (13, 3, 9), "belly")
# Lidah empat ruas, tersimpan di dalam badan dan memanjang saat menjulur
for i in range(1, 5):
	m.cube(f"tongue{i}", (-1.5 + i * .1, 6.9 + i * .1, -13 + i * .3), (3, 1, 13), "tongue")
m.cube("tongue4", (-2.5, 6.6, -12), (5, 2, 3), "tongue")

# Kaki depan mengangkang ke dalam, kaki belakang terlipat besar
m.limb("fore", (5, 3, -7), (4, 6, 4), "skin", (0, 0, -14))
m.limb("wrist", (5.6, 0, -8), (4, 4, 3), "skin")
m.limb("wrist", (4.4, 0, -11), (6, 1, 4), "belly")
m.limb("hind", (5, 3, 1), (4, 6, 10), "skin", (-14, -14, 0))
m.limb("hock", (7, 1, 2), (3, 3, 9), "skin")
m.limb("hock", (6, 0, -2), (6, 1, 7), "belly", (0, -20, 0))

STANCE = {"hips": (-12, 0, 0), "chest": (-4, 0, 0), "head": (12, 0, 0), "r_fore": (14, 0, 0), "l_fore": (14, 0, 0), "r_hind": (12, 0, 0), "l_hind": (12, 0, 0), "r_fore.position": (0, -2.4, 0), "l_fore.position": (0, -2.4, 0)}
at = lambda b: STANCE.get(b, (0, 0, 0))
base = lambda: {b: hold(v) for b, v in STANCE.items()}
m.motion("idle", 4, {**base(), "chest": sway(4, at("chest"), (1.5, 0, 0)), "head": sway(4, at("head"), (2, 8, 0), .1, 16), "throat.position": sway(4, (0, 0, 0), (0, -1, -1)), "throat": sway(4, (0, 0, 0), (6, 0, 0))})
# Jalannya melompat: meringkuk, melayang, mendarat
H = .8
leap = lambda *k: [(round(t * H, 3), v, "ease_in_out") for t, v in k]
m.motion("walk", H, {**base(), "root.position": leap((0, (0, 0, 0)), (.15, (0, -1, 0)), (.5, (0, 6, 0)), (.85, (0, 0, 0)), (1, (0, 0, 0))),
	"hips": leap((0, (-12, 0, 0)), (.3, (-26, 0, 0)), (.65, (-2, 0, 0)), (.85, (-8, 0, 0)), (1, (-12, 0, 0))),
	**{f"{s}_hind": leap((0, (12, 0, 0)), (.15, (8, 0, 0)), (.4, (70, 0, 0)), (.75, (10, 0, 0)), (1, (12, 0, 0))) for s in "rl"},
	**{f"{s}_hock": leap((0, (0, 0, 0)), (.4, (40, 0, 0)), (.75, (0, 0, 0)), (1, (0, 0, 0))) for s in "rl"},
	**{f"{s}_fore": leap((0, (14, 0, 0)), (.3, (40, 0, 0)), (.65, (-40, 0, 0)), (.85, (0, 0, 0)), (1, (14, 0, 0))) for s in "rl"}})
# Terkaman rahang: kena di 0,45 detik (tick 9)
act(m, "attack", .9, STANCE, [(.28, "ease_in", {**STANCE, "hips.position": (0, -1.5, 3), "head": (-8, 0, 0), "jaw": (20, 0, 0)}),
	(.4, "ease_in", {**STANCE, "hips.position": (0, 3, -6), "hips": (-16, 0, 0), "head": (-22, 0, 0), "jaw": (52, 0, 0), "r_hind": (60, 0, 0), "l_hind": (60, 0, 0), "r_fore": (-30, 0, 0), "l_fore": (-30, 0, 0)}),
	(.47, "ease_out", {**STANCE, "hips.position": (0, 0, -8), "head": (18, 0, 0), "jaw": (0, 0, 0)}), (.6, "ease_in_out", {**STANCE, "hips.position": (0, 0, -7), "head": (14, 0, 0)})])
# Lidah: ancang-ancang 0,6 detik, sampai di ujung di 0,7 detik (tick 14), ditarik tiga kali lebih lambat, lalu menelan
AIM = {**STANCE, "hips.position": (0, -1, 2), "head": (-4, 0, 0), "jaw": (12, 0, 0), "throat.position": (0, -2, -1)}
OUT = {**STANCE, "hips.position": (0, 0, -2), "hips": (-8, 0, 0), "head": (-12, 0, 0), "jaw": (58, 0, 0), **{f"tongue{i}.position": (0, 0, -13) for i in range(1, 5)}, "tongue1": (20, 0, 0)}
act(m, "special", 1.6, STANCE, [(.4, "ease_in_out", AIM), (.62, "linear", {**AIM, "jaw": (40, 0, 0), "head": (-10, 0, 0)}), (.7, "ease_out", OUT), (.95, "ease_in", {**STANCE, "head": (-4, 0, 0), "jaw": (40, 0, 0)}), (1.05, "ease_out", {**STANCE, "head": (20, 0, 0), "hips.position": (0, -1, 0)}), (1.25, "ease_in_out", {**STANCE, "head": (4, 0, 0), "throat.position": (0, -2, -1)})])
BACK = {"hips.position": (0, 6, 0), "hips": (0, 0, 178), "head": (-14, 0, 0), "jaw": (30, 0, 0), "r_fore": (-50, 0, 20), "l_fore": (-30, 0, -20), "r_hind": (50, 0, 0), "l_hind": (70, 0, 0), "tongue1": (10, 0, 0), "tongue1.position": (0, 0, -6)}
die(m, STANCE, [(.35, "ease_in", {**STANCE, "hips.position": (0, 7, 0), "hips": (-10, 0, 84), "jaw": (40, 0, 0)}), (.65, "ease_out", BACK), (1, "linear", BACK)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: g > 180 and g - b > 70 and g - r > 10 or (r > 240 and 160 < g < 200 and b < 70))
