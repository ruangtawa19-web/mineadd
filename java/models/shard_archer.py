"""Pemanah Serpih (versi lain skeleton): kristal biru tumbuh menembus tengkorak dan punggungnya, busurnya dari kristal utuh."""
from gerak import hold, sway
from manusia import metal
from monster import act, art, biped, bone, cloth, front, glow, stand, stride, topple

m = biped("shard_archer", {
	"bone": "(#7f8794, #bcc4c4, #eef0e2)",
	"rag": "(#1d2747, #33457a, #4f6cab)",
	"leather": "(#33262c, #59413c, #84644c)",
	"crystal": "(#2b78c4, #5fc3f2, #d3f8ff)",
	"steel": "(#3f4a5c, #78869a, #c3d0da)",
	"eye": "#9defff",
}, {
	"bone": bone("bone"), "rag": cloth("rag", "fill.light"), "leather": cloth("leather"), "crystal": glow("crystal"), "steel": metal("steel"), "void": "fill = ink;",
}, [art("wajah", [".bb..bb.", ".be..eb.", ".bb..bb.", "...bb...", "........", ".b.b.b.b"], {"b": "black", "e": "eye"})], shoulder=5)
m.joint("bow", (-5, 12, 0), "l_elbow")
m.joint("arrow", (5, 12, 0), "r_elbow")
m.joint("rag", (0, 12, 0), "hips")

# Batang tubuh: tulang belakang dan rusuk, tudung sobek
m.cube("chest", (-1, 12, 0), (2, 12, 2), "bone")
for y, w in ((21, 4), (18.6, 3.5), (16.2, 3)):
	m.cube("chest", (-w, y, -2), (int(2 * w), 1, 4), "bone")
m.cube("chest", (-1, 16, -2.4), (2, 6, 1), "bone")
m.cube("hips", (-3, 11, -1.4), (6, 2, 3), "bone")
m.cube("chest", (-4.6, 22, -2.6), (9, 2, 5), "rag")
m.cube("chest", (-4, 13, 2), (6, 10, 1), "rag", (4, 0, 5))
m.cube("chest", (-0.5, 12.6, -2.9), (1, 12, 1), "leather", (0, 0, -38), (0, 18.4, -3))
m.cube("rag", (-3.4, 6, -2), (3, 6, 1), "rag", (-4, 0, 3))
m.cube("rag", (-2.6, 5, 1.4), (5, 7, 1), "rag", (6, 0, 0))

# Kristal yang tumbuh dari punggung
for x, y, h, rx, rz in ((-3.4, 17, 7, 36, 22), (-1, 19, 10, 30, -4), (1.8, 17, 6, 40, -30)):
	m.cube("chest", (x, y, 1.6), (2, h, 2), "crystal", (rx, 20, rz), (x + 1, y, 2))

# Tengkorak: sisi kirinya pecah, diganti kristal
m.cube("head", (-4, 25.6, -4), (8, 6, 8), "bone", chart=front("wajah"))
m.cube("jaw", (-3, 24, -3.8), (6, 2, 6), "bone")
m.cube("head", (-4.6, 29, -4.6), (3, 4, 5), "crystal", (0, 0, 8))
for x, y, z, h, rx, rz in ((-4, 31, -2.6, 6, -8, 24), (-2, 31, -1, 8, 6, 6), (0, 31, 1, 4, 24, -14)):
	m.cube("head", (x, y, z), (2, h, 2), "crystal", (rx, 24, rz), (x + 1, y, z + 1))

# Anggota badan kurus
m.limb("arm", (4, 17, -1), (2, 7, 2), "bone")
m.limb("elbow", (4, 11, -1), (2, 7, 2), "bone")
m.limb("elbow", (3.6, 12.4, -1.4), (3, 3, 3), "leather")
m.cube("r_arm", (3.4, 21, -2), (4, 3, 4), "steel", (0, 0, -8))
m.limb("leg", (1, 6, -1), (2, 6, 2), "bone")
m.limb("knee", (1, 0, -1), (2, 6, 2), "bone")
m.limb("knee", (0.6, 0, -2.6), (3, 1, 4), "bone")
m.cube("l_knee", (-3.5, 2.4, -1.5), (3, 3, 3), "crystal")

# Tabung panah di pinggul
m.cube("hips", (3.4, 7, 0), (3, 8, 3), "leather", (-16, 0, -8))
m.cube("hips", (3.8, 14.6, -1.8), (2, 3, 2), "crystal", (-16, 0, -8))

# Busur tegak terhadap lengan bawah: genggaman kulit, dua bilah kristal
m.cube("bow", (-6, 11, -3), (2, 2, 6), "leather")
for z, tilt in ((-9, -16), (3, 16)):
	m.cube("bow", (-5.6, 11.2, z), (1, 2, 6), "crystal", (tilt, 0, 0), (-5, 12, -3 if z < 0 else 3))
m.cube("bow", (-5.6, 14, -13), (1, 2, 5), "crystal", (-34, 0, 0), (-5, 14.5, -8.4))
m.cube("bow", (-5.6, 14, 8), (1, 2, 5), "crystal", (34, 0, 0), (-5, 14.5, 8.4))
m.cube("bow", (-5.4, 16, -12), (1, 1, 24), "bone")
m.cube("arrow", (4.6, 4, -0.5), (1, 9, 1), "bone")
m.cube("arrow", (4.1, 1, -1), (2, 4, 2), "crystal", (0, 45, 0))

STANCE = {"chest": (4, 14, 0), "head": (0, -14, -4), "r_arm": (-6, 0, 5), "r_elbow": (-12, 0, 0), "l_arm": (-22, 0, -8), "l_elbow": (-30, 0, 0), "bow": (20, 0, 0), "arrow": (30, 0, 0), "r_leg": (6, 0, 0), "l_leg": (-8, 0, 0), "l_knee": (6, 0, 0)}
stand(m, STANCE, {"rag": sway(4, (0, 0, 0), (3, 0, 1), .3)})
stride(m, STANCE, {"rag": sway(.9, (6, 0, 0), (6, 0, 2), .2)}, .9, 30, .5, 4, 12)
# Menarik busur menyamping: z menyapu lengan mendatar, x -90 mengangkatnya. Lengan kiri lurus ke sasaran, tangan kanan mundur ke pipi
AIM = {"chest": (0, -62, 0), "head": (0, 62, 0), "jaw": (10, 0, 0), "l_arm": (-90, 0, 62), "l_elbow": (0, 0, 0), "bow": (0, 0, 0), "r_arm": (-88, 0, 46), "r_elbow": (0, 0, 14), "arrow": (0, 0, 0), "r_leg": (16, 0, 0), "l_leg": (-18, 0, 0), "l_knee": (10, 0, 0)}
FULL = {**AIM, "r_arm": (-88, 0, -52), "r_elbow": (0, 0, 122)}
LOOSE = {**AIM, "chest": (-4, -66, 0), "head": (4, 66, 0), "r_arm": (-80, 0, -70), "r_elbow": (0, 0, 60), "arrow": (0, 0, 90), "bow": (-14, 0, 0)}
# Satu serpih: lepas di 0,8 detik (tick 16)
act(m, "attack", 1.25, STANCE, [(.25, "ease_in_out", AIM), (.6, "ease_in_out", FULL), (.75, "linear", FULL), (.8, "ease_out", LOOSE), (.95, "ease_in_out", LOOSE)])
# Kipas serpih: berlutut, membidik ke atas, lepas di 1,2 detik (tick 24)
LOW = {"hips.position": (0, -4, 0), "r_leg": (30, 0, 0), "r_knee": (54, 0, 0), "l_leg": (-62, 0, 0), "l_knee": (62, 0, 0)}
act(m, "special", 1.9, STANCE, [(.35, "ease_in_out", {**AIM, **LOW}), (.8, "ease_in_out", {**FULL, **LOW}), (1.15, "linear", {**FULL, **LOW, "chest": (-6, -62, 0)}), (1.2, "ease_out", {**LOOSE, **LOW}), (1.45, "ease_in_out", {**LOOSE, **LOW})])
topple(m, STANCE, extra={"bow": (-60, 0, 0)})

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: b > 185 and b - r > 28 and g > 110)
