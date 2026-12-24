"""Raja Bara, bos kecil lantai 80 dungeon Hydra. Acuan nyata: basal kolom, lava yang retak menjadi tiang-tiang bersegi enam saat mendingin, disusun seperti pipa organ di punggungnya.

Siluet: raja gemuk berjubah, kipas tiang basal di punggung, janggut lava sampai ke perut, gada berkurung bara. Detik kena harus sama dengan tick di com.mineadd.entity.boss.EmberKing."""
from ashfox import Model
from gerak import frames, hold, sway
from manusia import metal
from monster import act, art, cloth, flesh, front, glow, rock, steps

m = Model("ember_king", {
	"ink": "(#17110f, #2a201c, #40322b)", "black": "#120b09",
	"basalt": "(#2e2a2e, #4d474b, #7a7274)",
	"slab": "(#443c3c, #6b605d, #9c8f88)",
	"robe": "(#5c1420, #96232c, #cc4038)",
	"fur": "(#8a7a6c, #c4b29e, #efe2cf)",
	"gold": "(#8a5414, #d8962a, #ffd86a)",
	"lava": "(#ee5a16, #ffa02c, #ffea8a)",
	"eye": "#fff3b0",
}, {
	"basalt": rock("basalt"), "vein": rock("basalt", "lava", .12), "slab": rock("slab"), "robe": cloth("robe", "gold"), "fur": flesh("fur"), "gold": metal("gold"), "lava": glow("lava"),
}, [art("wajah", ["bbb....bbb", ".bbbbbbbb.", "beeb..beeb", ".bbb..bbb.", "....bb....", "...bbbb..."], {"b": "black", "e": "eye"})])

m.joint("root", (0, 0, 0))
m.joint("hips", (0, 20, 0), "root", "role = hips;")
m.joint("chest", (0, 26, 0), "hips")
m.joint("pipes", (0, 40, 8), "chest")
m.joint("head", (0, 47, -4), "chest", "role = head;")
m.joint("jaw", (0, 48, -9), "head")
m.joint("beard", (0, 46, -11), "head")
m.joint("beard2", (0, 37, -13), "beard")
m.joint("cape", (0, 44, 8), "chest")
m.joint("cape2", (0, 26, 9), "cape")
m.joint("robe_f", (0, 21, -9), "hips")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_arm", (14 * x, 43, 0), "chest")
	m.joint(s + "_elbow", (17 * x, 31, 0), s + "_arm")
	m.joint(s + "_leg", (6 * x, 20, 0), "hips")
	m.joint(s + "_knee", (6.5 * x, 10, 0), s + "_leg")
m.joint("mace", (18, 19, 0), "r_elbow")

# Kaki pendek tertutup jubah
m.limb("leg", (1.6, 9, -5), (9, 12, 10), "robe")
m.limb("knee", (2, 0, -5), (9, 10, 10), "vein")
m.limb("knee", (1.6, 0, -9), (10, 5, 15), "slab")
m.limb("knee", (3, 5, -7), (7, 4, 3), "gold", (14, 0, 0))
m.cube("hips", (-12, 14, -8.6), (24, 11, 17), "robe")
m.cube("hips", (-13, 23, -10), (26, 4, 20), "gold")
m.cube("hips", (-4, 21.6, -11.6), (8, 7, 3), "gold")
m.cube("hips", (-2, 23, -12.4), (4, 4, 2), "lava")
m.cube("robe_f", (-5, 4, -11), (10, 18, 2), "robe")
for x, y, h, lean in ((-13, 7, 15, -7), (7, 8, 14, 7)):
	m.cube("hips", (x, y, -8), (6, h, 16), "robe", (0, 0, lean))

# Perut buncit, retakannya menyala
m.cube("chest", (-12, 26, -11), (24, 13, 20), "vein")
m.cube("chest", (-9, 27, -13), (18, 10, 3), "vein")
m.cube("chest", (-11, 38, -8), (22, 9, 15), "basalt")
m.cube("chest", (-1.4, 28, -13.8), (3, 8, 2), "lava", (0, 0, 16))
m.cube("chest", (-7, 30, -13.6), (6, 2, 2), "lava", (0, 0, -22))
m.cube("chest", (3, 33, -13.6), (6, 2, 2), "lava", (0, 0, 28))
# Kerah bulu dan bahu tiang basal
m.cube("chest", (-14, 43, -9), (28, 5, 18), "fur")
m.cube("chest", (-10, 41, -10.4), (20, 4, 4), "fur")
# Kipas tiang basal: tengah paling tinggi, ujungnya masih membara
for x, y, h, w, lean, d in ((-2.5, 36, 36, 5, 0, 0), (3, 37, 30, 5, -10, .4), (-8, 37, 30, 5, 10, .4), (8, 37, 24, 4, -21, .8), (-12, 37, 24, 4, 21, .8), (12, 36, 17, 4, -34, 1.2), (-16, 36, 17, 4, 34, 1.2)):
	m.cube("pipes", (x, y, 9 + d), (w, h, 5), "basalt" if w == 5 else "slab", (0, 0, -lean))
	m.cube("pipes", (x + 1, y + h - .5, 10 + d), (w - 2, 2, 3), "lava", (0, 0, -lean), (x + w / 2, y + h / 2, 11.5 + d))
m.cube("pipes", (-10, 38, 8), (20, 6, 4), "gold")

# Kepala: wajah hitam, mahkota emas berlidah api, janggut lava
m.cube("head", (-5, 47, -10), (10, 11, 10), "basalt", chart=front("wajah", 0, 2))
m.cube("head", (-6, 56, -11), (12, 3, 12), "gold")
for x, z, h in ((-6, -11, 6), (-1.5, -11.4, 8), (3, -11, 6), (-6, -2, 5), (3, -2, 5)):
	m.cube("head", (x, 58.6, z), (3, h, 3), "gold")
m.cube("head", (-4, 58, -9), (8, 4, 8), "lava")
m.cube("head", (-2, 61, -7), (4, 6, 4), "lava", (0, 45, 0))
m.cube("head", (-1, 60, -12), (2, 3, 1), "lava")
m.cube("head", (-1.5, 51, -12), (3, 3, 3), "slab")
m.cube("jaw", (-4.5, 46, -11), (9, 3, 6), "basalt")
m.cube("beard", (-6, 39, -12.6), (12, 10, 4), "lava")
m.cube("beard", (-6.6, 48, -12), (5, 2, 3), "fur", (0, 0, -14))
m.cube("beard", (1.6, 48, -12), (5, 2, 3), "fur", (0, 0, 14))
m.cube("beard2", (-4, 31, -15), (8, 8, 3), "lava")
m.cube("beard2", (-2, 26, -14.6), (4, 6, 2), "lava")
for x, y in ((-4.6, 40), (2.4, 42)):
	m.cube("beard", (x, y, -13.4), (2, 5, 1), "basalt")

# Jubah belakang dua ruas
m.cube("cape", (-13, 26, 14.6), (26, 18, 1), "robe")
m.cube("cape2", (-15, 3, 14.8), (30, 23, 1), "robe")

# Lengan: bahu batu, lengan bawah retak menyala, sarung emas
m.limb("arm", (11, 36, -6), (10, 12, 12), "slab")
m.limb("arm", (13, 46, -4), (4, 9, 4), "basalt", (0, 0, 16))
m.limb("arm", (17.6, 45, -2), (4, 7, 4), "slab", (0, 0, 30))
m.limb("arm", (13, 29, -4), (8, 9, 8), "robe")
m.limb("elbow", (12.6, 20, -4.6), (9, 12, 9), "vein")
m.limb("elbow", (12, 26, -5.4), (10, 3, 11), "gold")
m.limb("elbow", (13, 15, -4), (8, 6, 8), "basalt")

# Gada: batang basal, kepala sangkar emas berisi bara
m.cube("mace", (16.8, 17.8, -28), (3, 3, 42), "basalt")
m.cube("mace", (16, 17, 12), (5, 5, 4), "gold")
m.cube("mace", (15.6, 16.6, -30), (6, 6, 4), "gold")
m.cube("mace", (13.4, 14.4, -40), (10, 10, 10), "lava")
for dx, dy in ((0, 0), (9, 0), (0, 9), (9, 9)):
	m.cube("mace", (12.4 + dx, 13.4 + dy, -41), (3, 3, 12), "slab")
m.cube("mace", (12, 13, -43), (13, 13, 3), "gold")
m.cube("mace", (16.4, 17.4, -49), (4, 4, 7), "gold")
m.cube("mace", (9, 17, -37), (18, 5, 4), "slab")
m.cube("mace", (16, 10, -37), (5, 18, 4), "slab")

# ---- Gerakan ----
STANCE = {"r_arm": (4, 0, -14), "r_elbow": (-56, 0, 0), "mace": (-26, 0, 6), "l_arm": (-6, 0, 16), "l_elbow": (-26, 0, 0), "chest": (2, 0, 0), "beard": (-2, 0, 0), "cape2": (6, 0, 0)}
S = lambda **more: {**STANCE, **more}
R = lambda arm, elbow, mace: {"r_arm": arm, "r_elbow": elbow, "mace": mace}
L = lambda arm, elbow=(-20, 0, 0): {"l_arm": arm, "l_elbow": elbow}
WIDE = {"r_leg": (-22, 0, 0), "r_knee": (24, 0, 0), "l_leg": (16, 0, 0), "l_knee": (12, 0, 0)}
CROUCH = {"r_leg": (-34, 0, -8), "l_leg": (-34, 0, 8), "r_knee": (44, 0, 0), "l_knee": (44, 0, 0), "hips.position": (0, -4, 0), "robe_f": (-24, 0, 0)}
still = {b: hold(v) for b, v in STANCE.items()}
swing = lambda s, b, amp, phase=0.0: sway(s, STANCE.get(b, (0, 0, 0)), amp, phase)
m.motion("idle", 4, {**still, "chest": swing(4, "chest", (1.5, 0, 0)), "head": sway(4, (0, 0, 0), (2, 6, 0), .1), "beard": swing(4, "beard", (3, 0, 2), .2), "beard2": sway(4, (0, 0, 0), (4, 0, 4), .4), "cape": sway(4, (4, 0, 0), (3, 0, 0), .2), "cape2": swing(4, "cape2", (4, 0, 0), .4),
	"r_arm": swing(4, "r_arm", (2, 0, 1), .1), "l_arm": swing(4, "l_arm", (3, 0, -1), .2), "pipes.position": sway(4, (0, 0, 0), (0, .4, 0), .3), "robe_f": sway(4, (-2, 0, 0), (2, 0, 0))})
W = 1.6
m.motion("walk", W, {**still, "root.position": steps(W, .9, -.4), "hips": sway(W, (0, 0, 0), (0, -5, 4)), "chest": sway(W, (6, 0, 0), (0, 7, -3)), "head": sway(W, (-4, 0, 0), (0, -5, 0)), "r_leg": sway(W, (0, 0, 0), (-24, 0, 0)), "l_leg": sway(W, (0, 0, 0), (24, 0, 0)),
	"r_knee": sway(W, (12, 0, 0), (12, 0, 0), .72), "l_knee": sway(W, (12, 0, 0), (12, 0, 0), .22), "robe_f": sway(W / 2, (-16, 0, 0), (8, 0, 0)), "l_arm": swing(W, "l_arm", (-18, 0, 0)), "r_arm": swing(W, "r_arm", (8, 0, 0)), "cape": sway(W, (12, 0, 0), (3, 0, 3)), "cape2": sway(W, (14, 0, 0), (5, 0, 0), .2), "beard2": sway(W, (0, 0, 0), (4, 0, 6))})

BACK = S(**R((-20, -40, -60), (-50, 0, 0), (-10, 0, 0)), **L((-30, 0, 24)), **{"chest": (-4, -40, 0), "head": (0, 32, 0), "cape": (16, 0, 0)})
ACROSS = S(**R((-66, 40, -10), (-14, 0, 0), (78, 0, 0)), **L((24, 0, 30)), **{"chest": (14, 38, 0), "head": (-8, -30, 0), "jaw": (20, 0, 0), "cape": (30, 0, 0), "root.position": (0, -1, -3), **WIDE})
FAR = S(**R((-70, 70, 0), (-40, 0, 0), (30, 0, 0)), **L((10, 0, 34)), **{"chest": (0, 46, 0), "head": (0, -38, 0), "cape": (20, 0, 0)})
RETURN = S(**R((-62, -50, -20), (-10, 0, 0), (70, 0, 0)), **L((-20, 0, 40)), **{"chest": (14, -34, 0), "head": (-8, 28, 0), "jaw": (24, 0, 0), "cape": (30, 0, 0), "root.position": (0, -1, -4), **WIDE})
RAISE = S(**R((-168, 0, 4), (-14, 0, 0), (60, 0, 0)), **L((-150, 0, 14)), **{"chest": (-18, 0, 0), "head": (8, 0, 0), "jaw": (16, 0, 0), "cape": (4, 0, 0), "beard": (14, 0, 0)})
SMASH = S(**R((-60, 0, 0), (-6, 0, 0), (74, 0, 0)), **L((-54, 0, 10)), **{"chest": (34, 0, 0), "head": (-28, 0, 0), "jaw": (26, 0, 0), "beard": (-20, 0, 0), "cape": (-8, 0, 0), **CROUCH})
# Pukulan biasa: kena 0,75 detik (tick 15)
act(m, "attack", 1.5, STANCE, [(.5, "ease_out", BACK), (.75, "ease_in", ACROSS), (1, "linear", ACROSS)])
# Dua ayunan lalu hantaman: 0,9, 1,6, 2,5 detik (tick 18, 32, 50)
act(m, "mace", 3.4, STANCE, [(.6, "ease_out", BACK), (.9, "ease_in", ACROSS), (1.3, "ease_out", FAR), (1.6, "ease_in", RETURN), (2.2, "ease_out", RAISE), (2.35, "linear", RAISE), (2.5, "ease_in", SMASH), (2.9, "linear", SMASH)])
# Pipa organ: gada ditancapkan 1 detik (tick 20), tiang naik sampai 2,6 detik
PLANT = S(**R((-50, 0, 0), (-50, 0, 0), (190, 0, 0)), **L((-160, 0, 20), (0, 0, 0)), **{"chest": (-10, 0, 0), "head": (-8, 0, 0), "jaw": (28, 0, 0), "cape": (16, 0, 0), "root.position": (0, 0, 0)})
act(m, "pipes", 3.2, STANCE, [(.7, "ease_out", S(**R((-110, 0, 0), (-50, 0, 0), (250, 0, 0)), **L((-60, 0, 20)), **{"chest": (-14, 0, 0)})), (1, "ease_in", {**PLANT, "pipes.position": (0, 5, 0)}), *[(round(1 + .4 * i, 1), "ease_in_out", {**PLANT, "l_arm": (-160 + 12 * (i % 2), 0, 20 + 14 * (i % 2)), "pipes.position": (0, 5 * ((i + 1) % 2), 0)}) for i in range(1, 5)]])
# Hujan bara: tangan kiri mengeruk perut lalu melempar, 1, 1,5, 2 detik (tick 20, 30, 40)
SCOOP = S(**L((-46, 40, -10), (-70, 0, 0)), **{"chest": (12, 24, 0), "head": (6, -14, 0)})
HURL = S(**L((-130, 0, 20), (-4, 0, 0)), **{"chest": (4, -30, 0), "head": (-8, 24, 0), "jaw": (20, 0, 0), "cape": (20, 0, 0)})
act(m, "coals", 2.8, STANCE, [(.7, "ease_in_out", SCOOP), (1, "ease_in", HURL), (1.25, "ease_in_out", SCOOP), (1.5, "ease_in", HURL), (1.75, "ease_in_out", SCOOP), (2, "ease_in", HURL), (2.3, "linear", HURL)])
# Napas tungku: menghirup sampai 1,2 detik, menyembur 1,2 sampai 2,8 detik (tick 24 sampai 56), kepala menyapu kanan ke kiri
def breathe(y):
	return S(**R((20, 0, -40), (-30, 0, 0), (-10, 0, 0)), **L((20, 0, 40)), **{"chest": (24, y * .6, 0), "head": (-14, y * .4, 0), "jaw": (46, 0, 0), "beard": (-26, 0, 0), "beard2": (-30, 0, 0), "cape": (30, 0, 0), **WIDE})
act(m, "furnace", 3.6, STANCE, [(1, "ease_out", S(**R((10, 0, -50), (-50, 0, 0), (-10, 0, 0)), **L((10, 0, 50)), **{"chest": (-24, 36, 0), "head": (-10, 0, 0), "jaw": (30, 0, 0), "beard": (30, 0, 0)})), (1.2, "ease_in", breathe(40)), (2, "linear", breathe(0)), (2.8, "linear", breathe(-40)), (3.1, "ease_out", breathe(-40))])
# Titah: menghentak gada 1 detik (tick 20) dan anjing-anjingnya bangkit
ORDER = {**PLANT, **L((-86, -10, 10), (0, 0, 0)), "chest": (0, 14, 0), "head": (0, -10, 0)}
act(m, "court", 2.4, STANCE, [(.7, "ease_out", S(**R((-110, 0, 0), (-50, 0, 0), (250, 0, 0)), **{"chest": (-14, 0, 0)})), (1, "ease_in", ORDER), (1.8, "linear", ORDER)])
# Tanur: menghimpun 2 detik, dalam meledak 2 detik (tick 40), luar 3 detik (tick 60), lalu mendingin sampai 5,4 detik (tick 108)
GATHER = S(**R((-40, 30, -30), (-60, 0, 0), (-10, 0, 0)), **L((-40, -30, 30), (-60, 0, 0)), **{"chest": (30, 0, 0), "head": (20, 0, 0), **CROUCH})
BLOW = S(**R((-60, 0, -90), (0, 0, 0), (20, 0, 0)), **L((-60, 0, 90), (0, 0, 0)), **{"chest": (-22, 0, 0), "head": (-14, 0, 0), "jaw": (44, 0, 0), "beard": (24, 0, 0), "cape": (40, 0, 0), "pipes.position": (0, 8, 0)})
COLD = S(**R((-20, 0, -8), (-30, 0, 0), (130, 0, 0)), **L((-20, 0, 6), (-10, 0, 0)), **{"chest": (30, 0, 0), "head": (26, 0, 0), "beard": (-30, 0, 0), **CROUCH})
act(m, "kiln", 6, STANCE, [(.7, "ease_out", GATHER), (1.4, "linear", {**GATHER, "chest": (34, 0, 3)}), (1.8, "linear", {**GATHER, "chest": (36, 0, -3)}), (2, "ease_in", BLOW), (2.5, "ease_in_out", RAISE), (2.85, "linear", RAISE), (3, "ease_in", SMASH), (3.4, "ease_out", COLD), (4.4, "ease_in_out", {**COLD, "chest": (34, 0, 0)}), (5.4, "linear", COLD)])

# Raungan terbuka 0,65 detik (tick 13)
act(m, "roar", 2, STANCE, [(.4, "ease_in", GATHER), (.65, "ease_out", BLOW), (1.5, "linear", {**BLOW, "head": (-18, 8, 0)})])
m.motion("emerge", 3, frames(STANCE, [(0, "linear", {**GATHER, "root.position": (0, -84, 0)}), (.5, "ease_in", {**GATHER, "root.position": (0, -70, 0)}), (.9, "ease_out", {**GATHER, "root.position": (0, 6, 0)}), (1.1, "ease_in", GATHER), (1.7, "ease_in_out", GATHER), (2.2, "ease_out", BLOW), (2.6, "linear", BLOW), (3, "ease_in_out", STANCE)]), "once")
act(m, "stagger", 3, STANCE, [(.25, "ease_out", S(**R((10, 0, -50), (-20, 0, 0), (0, 0, 0)), **L((10, 0, 50)), **{"chest": (-26, 0, -8), "head": (-16, 0, 0)})), (.8, "ease_in", COLD), (1.6, "ease_in_out", {**COLD, "chest": (34, 0, 5)}), (2.5, "linear", COLD)])
KNEES = {**COLD, "hips.position": (0, -10, 2), "r_leg": (-20, 0, -8), "l_leg": (-20, 0, 8), "r_knee": (96, 0, 0), "l_knee": (96, 0, 0), "robe_f": (-50, 0, 0)}
m.motion("death", 2.4, frames(STANCE, [(0, "ease_out", STANCE), (.35, "ease_out", BLOW), (.9, "ease_in", KNEES), (1.5, "ease_in_out", {**KNEES, "chest": (38, 0, 4), "beard2": (-10, 0, 0)}), (2.4, "linear", {**KNEES, "chest": (44, 0, 6), "head": (34, 0, 10)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 220 and g > 80 and r - b > 90 and not (g > 200 and b > 95 and b < 120))
