"""Creeper Magma (versi lain creeper): tumpukan batu basal yang disatukan lava, batunya merenggang makin lebar menjelang meledak."""
from gerak import hold, sway
from monster import act, art, biped, die, front, glow, rock, steps

m = biped("magma_creeper", {
	"basalt": "(#241f26, #443b42, #786a68)",
	"slab": "(#3a2a2a, #6b4a40, #a57558)",
	"lava": "(#ea4a18, #ff9428, #ffea90)",
	"hot": "#ffd45a",
}, {
	"basalt": rock("basalt", "lava", .08), "slab": rock("slab"), "lava": glow("lava"),
}, [art("wajah", [".hh..hh.", ".hh..hh.", "...hh...", "..hhhh..", "..hhhh..", "..h..h.."], {"h": "hot"})], shoulder=4, hip=2.6, leg=6, neck=18)
m.joint("belt", (0, 9, 0), "hips")
m.joint("ring", (0, 15, 0), "chest")
m.joint("crown", (0, 26, 0), "head")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_back", (2.6 * x, 6, 2), "hips")

# Inti lava sepanjang badan, dibungkus dua sabuk batu yang bisa merenggang
m.cube("hips", (-2.5, 6, -2.5), (5, 6, 5), "lava")
m.cube("chest", (-2.5, 11, -2.5), (5, 8, 5), "lava")
for x, z, w, d in ((-5, -4, 5, 4), (0.4, -4.4, 5, 5), (-4.6, 0.6, 5, 4), (0.8, 1, 4, 4)):
	m.cube("belt", (x, 6.6, z), (w, 4, d), "basalt")
for x, z, w, d, h in ((-4.6, -4.6, 6, 4, 5), (1.8, -4, 4, 5, 4), (-5, 0, 5, 4, 4), (0.4, 1.4, 5, 3, 5)):
	m.cube("ring", (x, 12.4, z), (w, h, d), "slab" if x == 1.8 else "basalt")
m.cube("ring", (4, 14, 0), (2, 6, 2), "slab", (0, 0, -24))
m.cube("ring", (-6, 14, 0), (2, 4, 2), "slab", (0, 0, 24))

# Kepala: balok batu dengan wajah menyala, mahkota kerucut gunung api
m.cube("head", (-4, 18, -4), (8, 8, 8), "basalt", chart=front("wajah", 0, 1))
m.cube("head", (-4.8, 23, -3), (2, 4, 7), "slab")
m.cube("head", (3, 18, -2), (2, 5, 6), "slab")
m.cube("crown", (-3.6, 25.6, -3.6), (7, 1, 7), "lava")
for x, z, w, d, h in ((-4.6, -4.6, 6, 3, 3), (1.6, -4.4, 3, 6, 4), (-4.4, 1.6, 7, 3, 4), (-4.6, -1.6, 2, 3, 2)):
	m.cube("crown", (x, 26, z), (w, h, d), "slab" if w == 7 else "basalt")
m.cube("crown", (-1.5, 26, -1.5), (3, 3, 3), "lava", (0, 45, 0))

# Empat kaki batu
for bone, z in (("leg", -5.4), ("back", 1.4)):
	m.limb(bone, (0.4, 0, z), (4, 5, 4), "basalt")
	m.limb(bone, (1, 4.6, z + .6), (3, 2, 3), "lava")
	m.limb(bone, (0, 0, z - .5), (5, 2, 5), "slab")

STANCE = {"head": (2, 0, 0), "belt": (0, 0, 0), "ring": (0, 0, 0)}
m.motion("idle", 4, {"belt.position": sway(4, (0, 0, 0), (0, .4, 0)), "ring.position": sway(4, (0, .3, 0), (0, .5, 0), .2), "belt": sway(4, (0, 0, 0), (0, 5, 0)), "ring": sway(4, (0, 0, 0), (0, -7, 0), .1), "head": sway(4, (2, 0, 0), (2, 8, 2), .1, 16), "crown.position": sway(4, (0, .2, 0), (0, .4, 0), .35), "chest": sway(4, (0, 0, 0), (1.5, 0, 1))})
W = .8
m.motion("walk", W, {"root.position": steps(W, .6), "hips": sway(W, (5, 0, 0), (0, 4, 4)), "ring": sway(W, (0, 0, 0), (0, -8, 0), .1), "belt": sway(W, (0, 0, 0), (0, 6, 0)), "head": sway(W, (-3, 0, 0), (0, -4, -4)), "crown.position": sway(W / 2, (0, .3, 0), (0, .5, 0))[:-1] + [(W, (0, .3, 0), "linear")],
	"r_leg": sway(W, (0, 0, 0), (-34, 0, 0)), "l_leg": sway(W, (0, 0, 0), (34, 0, 0)), "r_back": sway(W, (0, 0, 0), (34, 0, 0)), "l_back": sway(W, (0, 0, 0), (-34, 0, 0))})
# Tubrukan bahu: kena di 0,45 detik (tick 9)
act(m, "attack", .9, STANCE, [(.28, "ease_in", {"hips": (-14, -30, 0), "head": (6, 20, 0)}), (.45, "ease_out", {"hips": (28, 26, 0), "hips.position": (0, 0, -4), "head": (10, -14, 0), "ring": (0, 40, 0), "r_leg": (-30, 0, 0), "l_leg": (10, 0, 0)})])
# Inti memanas: sabuk batu berputar dan terangkat makin tinggi sampai 1,5 detik (tick 30)
heat = lambda t, k, r: (t, "linear", {"hips.position": (0, -1 * k, 0), "belt": (0, 200 * k, 0), "ring": (0, -260 * k, 0), "belt.position": (0, 1.5 * k, 0), "ring.position": (0, 3 * k, 0), "head": (-14 * k, 0, r), "head.position": (0, 4 * k, 0), "crown.position": (0, 4 * k, 0), "crown": (0, 160 * k, 0), "r_leg": (0, 0, -12 * k), "l_leg": (0, 0, 12 * k)})
act(m, "special", 1.6, STANCE, [heat(.3, .1, 3), heat(.6, .28, -4), heat(.85, .48, 5), heat(1.05, .65, -6), heat(1.2, .8, 6), heat(1.35, .92, -6), heat(1.5, 1, 6)])
FALL = {"hips.position": (0, -3, 0), "belt.position": (0, -5, 0), "belt": (0, 40, 0), "ring.position": (1, -8.5, 0), "ring": (0, -60, 0), "chest.position": (0, -4, 0), "head.position": (0, -7, -9), "head": (70, 30, 0), "crown.position": (0, -2, 2), "crown": (40, 0, 0), "r_leg": (0, 0, -50), "l_leg": (0, 0, 50), "r_back": (0, 0, -50), "l_back": (0, 0, 50)}
die(m, STANCE, [(.25, "ease_in", {"hips": (0, 0, 6), "head": (-10, 0, -8), "ring.position": (0, 1, 0)}), (.7, "ease_out", FALL), (1, "linear", FALL)])

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 220 and r - b > 90)
