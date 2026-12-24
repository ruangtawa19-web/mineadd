"""Zirah 3D yang dipakai pemain: jubah penyihir Azura, pelat berat Bara, tudung pembunuh Umbra, zirah Ksatria Makam, dan helm penambang.

Jalankan: ASHFOX=... python3 java/models/zirah.py. Nama tulangnya dibaca GeckoLib (armorHead, armorBody, dan seterusnya), dan tiap tulang
hanya tampil di slot-nya: rok jubah ada di tulang kaki, jadi ikut melangkah dan tidak ditembus paha.
Ukuran badan pemain: kepala 8x8x8 di y 24, badan 8x12x4 di y 12, lengan dan kaki 4x12x4. Kubus yang membungkusnya digembungkan
sedikit di atas lapisan luar skin (0,5 di kepala, 0,25 di badan)."""
from ashfox import Model
from gerak import sway
from manusia import cloth, metal

INK = {"ink": "(#17141d, #241f2b, #343040)"}
GLOW = "fill = glow; grain = grains.clustered;"


def armor(name, palette, materials, only=None):
	"""only: hanya sendi ini yang dibuat. Ashfox menolak tulang kosong."""
	m = Model(name, {**INK, **palette}, {**materials, "glow": GLOW}, [])
	m.profile = "prop"
	m.joint("root", (0, 0, 0))
	m.joint("armorHead", (0, 24, 0), "root")
	if only == "helm":
		m.joint("armorRightBoot", (2, 12, 0), "root")
		m.joint("armorLeftBoot", (-2, 12, 0), "root")
		return m
	m.joint("armorBody", (0, 24, 0), "root")
	m.joint("cape", (0, 23, 3), "armorBody")
	for side, x in (("Right", 1), ("Left", -1)):
		m.joint(f"armor{side}Arm", (5 * x, 22, 0), "root")
		m.joint(f"armor{side}Leg", (2 * x, 12, 0), "root")
		m.joint(f"armor{side}Boot", (2 * x, 12, 0), "root")
	return m


def pair(m, part, at, size, material, rotate=None, pivot=None, **more):
	"""Kubus di anggota badan kanan dan cerminnya di kiri."""
	m.cube(f"armorRight{part}", at, size, material, rotate, pivot, **more)
	m.cube(f"armorLeft{part}", (-at[0] - size[0], at[1], at[2]), size, material,
			rotate and (rotate[0], -rotate[1], -rotate[2]), pivot and (-pivot[0], pivot[1], pivot[2]), **dict(more))


def both(m, bone, at, size, material, rotate=None, pivot=None):
	"""Dua kubus cermin di satu tulang tengah."""
	m.cube(bone, at, size, material, rotate, pivot, mirror=True)


def hood(m, main, inner, trim):
	"""Tudung terbuka di muka: sisi, belakang, dan atas terpisah supaya wajah tetap kelihatan."""
	both(m, "armorHead", (4, 24.2, -4.6), (1, 8, 9), main)
	m.cube("armorHead", (-5, 23.6, 4.1), (10, 9, 1), main)
	m.cube("armorHead", (-5, 32.1, -4.8), (10, 1, 10), main)
	m.cube("armorHead", (-4, 30.6, -5.3), (8, 2, 1), inner)
	both(m, "armorHead", (3.9, 24.6, -5.4), (1, 8, 1), trim)
	m.cube("armorHead", (-5, 32, -5.6), (10, 1, 1), trim)


def azura():
	m = armor("armor_azure", {
		"robe": "(#22305c, #3a529a, #6a8bd0)", "deep": "(#141b36, #22305c, #34498a)", "gold": "(#87592c, #d09c42, #f7dc84)",
		"frost": "(#4fa3cc, #8fd6ee, #effcff)", "glow": "(#8fe4ff, #c6f5ff, #ffffff)",
	}, {"robe": cloth("robe"), "hem": cloth("robe", "gold"), "deep": cloth("deep"), "gold": metal("gold"), "frost": metal("frost")})
	hood(m, "robe", "deep", "gold")
	# Ujung tudung terlipat ke belakang
	m.cube("armorHead", (-4, 32.8, -2.5), (8, 2, 8), "robe", (-10, 0, 0), (0, 33, 2))
	m.cube("armorHead", (-3, 34, 0.5), (6, 2, 6), "robe", (-20, 0, 0), (0, 34, 3))
	m.cube("armorHead", (-2, 34.6, 4), (4, 2, 5), "robe", (-42, 0, 0), (0, 35, 5))
	m.cube("armorHead", (-1, 33, 8), (2, 2, 3), "gold", (-60, 0, 0), (0, 34, 9))
	# Mahkota tipis dengan permata
	m.cube("armorHead", (-4, 29.4, -5.7), (8, 1, 1), "gold")
	m.cube("armorHead", (-1.5, 29, -6.2), (3, 2, 1), "gold")
	m.cube("armorHead", (-1, 29.2, -6.7), (2, 2, 1), "glow", (0, 0, 45))
	# Jubah: panel depan, mantel bahu, sabuk
	m.cube("armorBody", (-4, 12, -2), (8, 12, 4), "robe", inflate="0.55u")
	m.cube("armorBody", (-2, 12.2, -3.4), (4, 9, 1), "hem")
	both(m, "armorBody", (2, 12.2, -3.2), (1, 9, 1), "gold")
	m.cube("armorBody", (-5, 21.6, -3.6), (10, 3, 7), "deep")
	both(m, "armorBody", (1, 20, -4.2), (4, 4, 1), "deep", (0, 0, 14), (3, 22, -4))
	m.cube("armorBody", (-1.5, 19.7, -4.6), (3, 3, 1), "gold", (0, 0, 45), (0, 21.2, -4))
	m.cube("armorBody", (-1, 20.2, -5.1), (2, 2, 1), "glow", (0, 0, 45), (0, 21.2, -4.6))
	m.cube("armorBody", (-5, 13, -3.1), (10, 2, 6), "gold")
	m.cube("armorBody", (-1, 12.6, -4), (2, 3, 1), "frost")
	# Jubah belakang dan dua kristal yang melayang di atas bahu
	m.cube("cape", (-5, 10, 3.2), (10, 13, 1), "hem", (7, 0, 0), (0, 23, 3))
	for side, x in (("a", 1), ("b", -1)):
		m.joint(f"shard_{side}", (8.5 * x, 29, 3), "armorBody")
		m.cube(f"shard_{side}", (8.5 * x - 1, 27.5, 2), (2, 4, 2), "glow", (0, 45, 0))
		m.cube(f"shard_{side}", (8.5 * x - .5, 26.5, 2.5), (1, 6, 1), "frost", (0, 45, 0))
	# Lengan melebar di pergelangan
	pair(m, "Arm", (4, 12, -2), (4, 12, 4), "robe", inflate="0.5u")
	pair(m, "Arm", (4, 22, -3), (6, 3, 6), "deep", (0, 0, 10), (5, 23, 0))
	pair(m, "Arm", (9, 21.6, -3.3), (1, 2, 7), "gold", (0, 0, 10), (5, 23, 0))
	pair(m, "Arm", (3.4, 13, -2.9), (5, 4, 6), "robe")
	pair(m, "Arm", (3.2, 12, -3.4), (6, 2, 7), "gold")
	# Rok jubah di tulang kaki
	pair(m, "Leg", (0, 3, -2), (4, 9, 4), "deep", inflate="0.45u")
	pair(m, "Leg", (.1, 3, -3.4), (4, 9, 1), "hem", (-5, 0, 3), (2, 12, -3))
	pair(m, "Leg", (4, 3, -2.6), (1, 9, 5), "hem", (0, 0, 6), (4.5, 12, 0))
	pair(m, "Leg", (.1, 3, 2.4), (4, 9, 1), "hem", (5, 0, 3), (2, 12, 3))
	# Sepatu lancip
	pair(m, "Boot", (0, .3, -2), (4, 5, 4), "robe", inflate="0.6u")
	pair(m, "Boot", (-.4, 4.2, -2.8), (5, 1, 6), "gold")
	pair(m, "Boot", (.5, -.2, -4.4), (3, 2, 2), "robe")
	pair(m, "Boot", (1.5, .4, -5.6), (1, 2, 2), "gold", (-25, 0, 0), (2, 1, -4))
	m.motion("idle", 4, {"cape": sway(4, (2, 0, 0), (2.5, 0, 0)), "shard_a.position": sway(4, (0, 0, 0), (0, 1.2, 0)), "shard_b.position": sway(4, (0, 0, 0), (0, -1.2, 0)),
		"shard_a": [(0, (0, 0, 0), "linear"), (4, (0, 360, 0), "linear")], "shard_b": [(0, (0, 0, 0), "linear"), (4, (0, -360, 0), "linear")]})
	m.motion("walk", 1, {"cape": sway(1, (22, 0, 0), (5, 0, 2)), "shard_a.position": sway(1, (0, 0, 1.5), (0, .6, 0)), "shard_b.position": sway(1, (0, 0, 1.5), (0, -.6, 0))})
	m.export(glow=lambda r, g, b: b > 245 and g > 220 and r > 125)


def bara():
	m = armor("armor_ember", {
		"rock": "(#2a1e20, #4d3936, #83685c)", "dark": "(#150f12, #2a1e20, #42302f)", "steel": "(#37435a, #6d7e98, #bccbd9)",
		"horn": "(#42302f, #7d625a, #d8c4a8)", "glow": "(#e0521a, #ff9630, #ffe08a)",
	}, {"rock": metal("rock"), "dark": cloth("dark"), "steel": metal("steel"), "horn": metal("horn")})
	# Helm tertutup: celah mata lava, tanduk melengkung
	m.cube("armorHead", (-4, 24, -4), (8, 8, 8), "rock", inflate="0.8u")
	m.cube("armorHead", (-3.5, 27.2, -5.3), (7, 2, 1), "glow")
	m.cube("armorHead", (-1, 24, -5.8), (2, 6, 1), "rock")
	both(m, "armorHead", (1, 23.6, -5.6), (4, 3, 2), "rock", (0, -14, 0), (1, 25, -5))
	both(m, "armorHead", (1.5, 24.2, -5.9), (1, 2, 1), "glow", (0, -14, 0), (1, 25, -5))
	m.cube("armorHead", (-5, 29.4, -5.7), (10, 2, 2), "steel")
	m.cube("armorHead", (-1, 31, -6), (2, 3, 9), "steel")
	both(m, "armorHead", (4.6, 29, -1.5), (3, 3, 3), "horn")
	both(m, "armorHead", (6.6, 30.6, -1.2), (2, 4, 2), "horn")
	both(m, "armorHead", (6.8, 34.2, -.7), (1, 4, 1), "horn")
	# Dada: inti lava di tengah pelat bertumpuk
	m.cube("armorBody", (-4, 12, -2), (8, 12, 4), "dark", inflate="0.5u")
	m.cube("armorBody", (-5, 17, -3.6), (10, 7, 7), "rock")
	m.cube("armorBody", (-2, 18.5, -4.3), (4, 4, 1), "steel", (0, 0, 45))
	m.cube("armorBody", (-1.5, 19, -4.8), (3, 3, 1), "glow", (0, 0, 45))
	both(m, "armorBody", (2.6, 21.4, -4.1), (2, 1, 1), "glow", (0, 0, -20))
	both(m, "armorBody", (2.4, 17.8, -4.1), (2, 1, 1), "glow", (0, 0, 24))
	m.cube("armorBody", (-4.5, 14.8, -3.3), (9, 2, 6), "rock")
	m.cube("armorBody", (-4.8, 12, -3.4), (10, 2, 7), "steel")
	m.cube("armorBody", (-1.5, 11.6, -4), (3, 3, 1), "glow")
	m.cube("armorBody", (-3.5, 23.4, 1), (7, 3, 3), "rock")
	for y, w in ((21, 3), (18, 2)):
		m.cube("armorBody", (-w / 2, y, 3), (w, 2, 3), "horn", (-24, 0, 0))
	m.cube("cape", (-1, 14, 3.2), (2, 3, 1), "glow")
	# Bahu raksasa berduri
	pair(m, "Arm", (4, 12, -2), (4, 12, 4), "dark", inflate="0.4u")
	pair(m, "Arm", (4, 21, -3.8), (7, 4, 8), "rock", (0, 0, 12), (5, 23, 0))
	pair(m, "Arm", (4.6, 18.6, -3.3), (5, 3, 7), "rock", (0, 0, 16), (5, 22, 0))
	pair(m, "Arm", (5, 22.4, -4.4), (5, 1, 9), "glow", (0, 0, 12), (5, 23, 0))
	pair(m, "Arm", (7, 24.6, -1), (2, 3, 2), "horn", (0, 0, -14), (8, 25, 0))
	pair(m, "Arm", (9.4, 23.6, -1), (2, 2, 2), "horn", (0, 0, -40), (10, 24, 0))
	pair(m, "Arm", (3.4, 11.6, -2.7), (5, 5, 5), "rock")
	pair(m, "Arm", (3.2, 16, -2.9), (6, 1, 6), "steel")
	pair(m, "Arm", (8, 12.6, -1), (1, 3, 2), "glow")
	pair(m, "Leg", (0, 3, -2), (4, 9, 4), "dark", inflate="0.4u")
	pair(m, "Leg", (0, 6.6, -3.4), (5, 6, 1), "rock", (-8, 0, 3), (2.5, 12, -3))
	pair(m, "Leg", (1.6, 8, -4), (1, 3, 1), "glow", (-8, 0, 3), (2.5, 12, -3))
	pair(m, "Leg", (4, 6, -2.5), (1, 6, 5), "rock", (0, 0, 9), (4.5, 12, 0))
	pair(m, "Leg", (0, 7, 2.2), (5, 5, 1), "rock", (7, 0, 3), (2.5, 12, 3))
	pair(m, "Boot", (0, .3, -2), (4, 5, 4), "rock", inflate="0.6u")
	pair(m, "Boot", (-.3, 4, -3.3), (5, 3, 6), "rock")
	pair(m, "Boot", (1.2, 4.8, -3.9), (2, 2, 1), "glow", (0, 0, 45))
	pair(m, "Boot", (-.3, -.3, -4.4), (5, 3, 3), "steel")
	pair(m, "Boot", (1, 1, -5.2), (3, 1, 1), "horn")
	m.motion("idle", 4, {"cape": sway(4, (0, 0, 0), (1, 0, 0))})
	m.motion("walk", 1, {"cape": sway(1, (0, 0, 0), (2, 0, 0))})
	m.export(glow=lambda r, g, b: r > 215 and r - b > 110)


def umbra():
	m = armor("armor_umbra", {
		"shade": "(#2a2046, #5a4790, #a48ad6)", "deep": "(#0f0b19, #1c152e, #2e2450)", "strap": "(#4a3f4c, #93858f, #dccfc8)",
		"steel": "(#37435a, #8c9fb6, #f0f7fb)", "glow": "(#35b3b0, #74e6d2, #f4fffa)",
	}, {"shade": cloth("shade"), "deep": cloth("deep"), "strap": cloth("strap"), "steel": metal("steel")})
	hood(m, "shade", "deep", "steel")
	m.cube("armorHead", (-3, 32.8, -4), (6, 1, 9), "shade")
	m.cube("armorHead", (-1, 32, -7), (2, 1, 3), "shade", (18, 0, 0), (0, 32.5, -5))
	m.cube("armorHead", (-2, 31, 4), (4, 3, 4), "shade", (-34, 0, 0), (0, 32, 5))
	# Topeng menutup hidung ke bawah, mata menyala
	m.cube("armorHead", (-4, 24, -4.7), (8, 3, 1), "strap")
	m.cube("armorHead", (-1, 24.4, -5.2), (2, 3, 1), "strap")
	both(m, "armorHead", (1, 27.8, -4.9), (2, 1, 1), "glow", (0, 0, 14))
	# Syal, tali silang, kristal jiwa
	m.cube("armorBody", (-4, 12, -2), (8, 12, 4), "shade", inflate="0.4u")
	m.cube("armorBody", (-5, 22.4, -3.4), (10, 2, 7), "deep")
	m.cube("armorBody", (-3.6, 21.6, -3.8), (7, 2, 1), "deep")
	m.cube("armorBody", (-1, 12.6, -3.1), (2, 13, 1), "strap", (0, 0, 40), (0, 18.5, -3))
	m.cube("armorBody", (-1, 12.6, 2.2), (2, 13, 1), "strap", (0, 0, -40), (0, 18.5, 3))
	m.cube("armorBody", (-1, 17.6, -3.8), (2, 2, 1), "glow", (0, 0, 45))
	m.cube("armorBody", (-4.6, 12.6, -2.9), (9, 2, 6), "strap")
	both(m, "armorBody", (2.4, 11, -3.3), (2, 3, 1), "strap")
	m.cube("armorBody", (-1, 12.4, -3.6), (2, 2, 1), "steel")
	# Jubah pendek compang-camping, panjang tiap helai berbeda
	for i, (x, w, h) in enumerate(((-5, 3, 12), (-2, 2, 15), (0, 3, 13), (3, 2, 10))):
		m.cube("cape", (x, 23 - h, 3.2 + i % 2 * .3), (w, h, 1), "shade" if i % 2 else "deep", (8 + i % 2 * 3, 0, 0), (0, 23, 3))
	# Dua ekor syal yang berkibar di atas jubah
	for side, x, h in (("a", 1.5, 12), ("b", -3.5, 8)):
		m.joint(f"scarf_{side}", (x + 1, 23, 4), "armorBody")
		m.joint(f"scarf_{side}_end", (x + 1, 23 - h / 2, 4.5), f"scarf_{side}")
		m.cube(f"scarf_{side}", (x, 23 - h // 2, 4.6), (2, h // 2, 1), "shade", (12, 0, 0), (x + 1, 23, 4))
		m.cube(f"scarf_{side}_end", (x, 23 - h, 5.6), (2, h // 2, 1), "strap", (16, 0, 0), (x + 1, 23 - h / 2, 5))
	pair(m, "Arm", (4, 12, -2), (4, 12, 4), "deep", inflate="0.35u")
	pair(m, "Arm", (4, 20.6, -2.9), (5, 4, 6), "shade", (0, 0, 9), (5, 23, 0))
	pair(m, "Arm", (3.5, 12.4, -2.6), (5, 5, 5), "strap")
	pair(m, "Arm", (8.2, 13, -.5), (1, 6, 1), "steel", (0, 0, -10), (8.5, 13, 0))
	pair(m, "Arm", (8, 14.4, -1), (1, 1, 2), "glow")
	# Pisau bahu hanya di kanan, supaya siluetnya tidak simetris
	m.cube("armorRightArm", (6, 23.6, -1.5), (4, 2, 3), "steel", (0, 0, 9), (5, 23, 0))
	m.cube("armorRightArm", (9, 24, -1), (2, 5, 2), "steel", (0, 0, -22), (9.5, 24, 0))
	pair(m, "Leg", (0, 3, -2), (4, 9, 4), "deep", inflate="0.35u")
	pair(m, "Leg", (-.2, 8, -2.6), (5, 1, 5), "strap")
	pair(m, "Leg", (4, 6.4, -1.5), (1, 4, 3), "strap")
	pair(m, "Leg", (0, 5, -3), (3, 7, 1), "shade", (-5, 0, 4), (2, 12, -3))
	pair(m, "Boot", (0, .3, -2), (4, 5, 4), "shade", inflate="0.5u")
	pair(m, "Boot", (-.3, 3, -2.8), (5, 1, 6), "strap")
	pair(m, "Boot", (0, -.3, -3.6), (4, 2, 2), "strap")
	pair(m, "Boot", (1.4, 4.4, -3), (1, 1, 1), "glow")
	m.motion("idle", 4, {"cape": sway(4, (3, 0, 0), (3, 0, 1.5)), "scarf_a": sway(4, (8, 0, 0), (5, 0, 4), .15),
		"scarf_a_end": sway(4, (4, 0, 0), (8, 0, 5), .3), "scarf_b": sway(4, (8, 0, 0), (5, 0, -4), .4), "scarf_b_end": sway(4, (4, 0, 0), (8, 0, -5), .55)})
	m.motion("walk", 1, {"cape": sway(1, (24, 0, 0), (6, 0, 2)), "scarf_a": sway(1, (34, 0, 0), (8, 0, 6), .15), "scarf_a_end": sway(1, (12, 0, 0), (14, 0, 8), .35),
		"scarf_b": sway(1, (30, 0, 0), (8, 0, -6), .5), "scarf_b_end": sway(1, (12, 0, 0), (14, 0, -8), .7)})
	m.export(glow=lambda r, g, b: g > 170 and g - r > 25 or g > 250)


def makam():
	"""Sama dengan yang dipakai Ksatria Makam (grave_knight.py), dipasang ke badan pemain."""
	m = armor("armor_grave", {
		"plate": "(#2a2740, #4b4870, #8582ae)", "dark": "(#15131f, #24222b, #45424f)", "trim": "(#5a4a2e, #a08748, #e2cd86)", "bone": "(#45424f, #7a7685, #c4bfcc)",
		"cloth": "(#231436, #45265f, #6f4390)", "glow": "(#7a3df0, #b98aff, #efe2ff)",
	}, {"plate": metal("plate"), "dark": cloth("dark"), "trim": metal("trim"), "bone": metal("bone"), "cloth": cloth("cloth")})
	m.cube("armorHead", (-4, 24, -4), (8, 8, 8), "plate", inflate="0.7u")
	m.cube("armorHead", (-3.5, 27.4, -5.1), (7, 2, 1), "dark")
	both(m, "armorHead", (1, 27.9, -5.4), (2, 1, 1), "glow")
	m.cube("armorHead", (-.5, 23.8, -5.7), (1, 9, 1), "trim")
	m.cube("armorHead", (-5, 30.4, -5), (10, 1, 10), "trim")
	both(m, "armorHead", (4.6, 31, -1), (2, 3, 2), "bone", (0, 0, -30), (5, 31, 0))
	both(m, "armorHead", (6.4, 33, -.5), (1, 5, 1), "bone", (0, 0, -14), (6.5, 33, 0))
	m.cube("armorHead", (-.5, 32.4, -4), (1, 4, 10), "cloth")
	m.cube("armorHead", (-.5, 27, 5), (1, 8, 2), "cloth", (-8, 0, 0), (0, 34, 5))
	m.cube("armorBody", (-4, 12, -2), (8, 12, 4), "dark", inflate="0.45u")
	m.cube("armorBody", (-5, 17, -3.4), (10, 7, 7), "plate")
	m.cube("armorBody", (-4.4, 15, -3), (9, 2, 6), "plate")
	m.cube("armorBody", (-1, 17.6, -4), (2, 5, 1), "glow")
	m.cube("armorBody", (-5.4, 22.8, -3.8), (11, 2, 8), "trim")
	m.cube("armorBody", (-4.8, 12.4, -3.1), (10, 2, 6), "trim")
	m.cube("cape", (-5, 7, 3.6), (10, 16, 1), "cloth", (6, 0, 0), (0, 23, 3))
	m.cube("cape", (-4, 3, 3.7), (3, 5, 1), "cloth", (6, 0, 0), (0, 23, 3))
	m.cube("cape", (1, 4, 3.8), (3, 4, 1), "cloth", (6, 0, 0), (0, 23, 3))
	pair(m, "Arm", (4, 12, -2), (4, 12, 4), "dark", inflate="0.35u")
	pair(m, "Arm", (4, 20.8, -3.4), (6, 4, 7), "plate", (0, 0, 10), (5, 23, 0))
	pair(m, "Arm", (4.6, 24.2, -2.4), (5, 1, 5), "trim", (0, 0, 10), (5, 23, 0))
	pair(m, "Arm", (5, 18.6, -3), (4, 3, 6), "plate", (0, 0, 14), (5, 22, 0))
	pair(m, "Arm", (3.5, 12, -2.6), (5, 5, 5), "plate")
	pair(m, "Arm", (3.3, 16.4, -2.8), (5, 1, 6), "trim")
	pair(m, "Leg", (0, 3, -2), (4, 9, 4), "dark", inflate="0.35u")
	pair(m, "Leg", (0, 5.6, -3.4), (4, 7, 1), "plate", (-7, 0, 3), (2, 12, -3))
	pair(m, "Leg", (4, 6, -2.5), (1, 6, 5), "plate", (0, 0, 8), (4.5, 12, 0))
	pair(m, "Leg", (0, 5, 2.4), (4, 7, 1), "cloth", (6, 0, 0), (2, 12, 3))
	pair(m, "Boot", (0, .3, -2), (4, 5, 4), "plate", inflate="0.55u")
	pair(m, "Boot", (-.3, 4.4, -2.9), (5, 1, 6), "trim")
	pair(m, "Boot", (1, 5, -3.2), (2, 2, 1), "trim")
	pair(m, "Boot", (0, -.3, -4.2), (4, 3, 3), "plate")
	m.motion("idle", 4, {"cape": sway(4, (2, 0, 0), (2.5, 0, 1))})
	m.motion("walk", 1, {"cape": sway(1, (22, 0, 0), (5, 0, 2))})
	m.export(glow=lambda r, g, b: b > 225 and b - g > 18 and r > 100)


def worn(c):
	"""Logam tua: menggelap ke bawah, tepi atasnya masih terang."""
	return (f"fill = {c}; pattern gradient {{ to = fill.shadow; axis = y; soft = 0.3; }} pattern border {{ paint = fill.shadow; width = 1px; edges = bottom; }} "
			"pattern border { paint = fill.light; width = 1px; edges = top; } pattern ao { strength = 0.6; radius = 4u; }")


def tambang():
	"""Helm Penambang Tersesat (lost_miner.py): kuningan penyok dengan lampu yang masih menyala."""
	m = armor("armor_miner", {"brass": "(#6a3c1c, #c98a34, #ffe79a)", "steel": "(#3f4a5c, #78869a, #c3d0da)", "strap": "(#1f1519, #5e4238, #a8825c)", "glow": "(#ffc85a, #ffe89a, #fffbe0)"},
		{"brass": metal("brass"), "steel": worn("steel"), "strap": worn("strap")}, "helm")
	m.cube("armorHead", (-4, 30, -4), (8, 3, 8), "brass", inflate="0.8u")
	m.cube("armorHead", (-3, 33, -3), (6, 2, 6), "brass")
	m.cube("armorHead", (-5, 29.4, -6), (10, 1, 11), "brass")
	m.cube("armorHead", (-1, 33.4, -4.6), (2, 2, 9), "steel")
	m.joint("lamp", (0, 32, -5), "armorHead")
	m.cube("lamp", (-2, 30.6, -6.4), (4, 4, 2), "steel")
	m.cube("lamp", (-1, 31.6, -7), (2, 2, 1), "glow")
	both(m, "armorHead", (4.2, 24, -1), (1, 6, 1), "strap")
	m.cube("armorHead", (-4, 24.4, 4.7), (8, 5, 1), "strap", (8, 0, 0), (0, 29, 5))
	# Ashfox menolak model yang melayang. Sepatu ini tidak pernah tampil, karena yang ada hanya helm penambang
	pair(m, "Boot", (0, 0, -2), (4, 10, 4), "strap")
	pair(m, "Boot", (-.3, 4.4, -2.9), (5, 2, 6), "brass")
	pair(m, "Boot", (0, 0, -4), (4, 3, 3), "steel")
	m.motion("idle", 4, {"lamp": sway(4, (0, 0, 0), (0, 0, 1))})
	m.motion("walk", 1, {"lamp": sway(1, (0, 0, 0), (2, 0, 2))})
	m.export(glow=lambda r, g, b: r > 250 and g > 195 and b > 85)


if __name__ == "__main__":
	import sys
	for make in (azura, bara, umbra, makam, tambang):
		if len(sys.argv) < 2 or make.__name__ in sys.argv[1:]:
			make()
