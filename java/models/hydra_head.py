"""Kepala Hydra, penjaga lantai 99: satu leher Hydra yang menembus lantai. Acuan nyata: ular eyelash viper, kepala segitiga dengan sisik seperti bulu mata di atas matanya, taring depan yang terlipat, dan sisik berlunas.

Siluet: leher S raksasa bersirip duri, kepala segitiga bertanduk, empat mata. Detik kena harus sama dengan tick di com.mineadd.entity.boss.HydraHead."""
from ashfox import Model
from gerak import frames, hold, sway
from monster import AO, act, art, bone, flesh, glow, rock

m = Model("hydra_head", {
	"ink": "(#0b1512, #17261f, #26392e)", "black": "#0a0d0c",
	"scale": "(#173d34, #2c6a55, #56a07c)",
	"dark": "(#10282a, #1d4240, #346460)",
	"belly": "(#8c7a4c, #c9b678, #f0e4b0)",
	"horn": "(#4a3a34, #8c7564, #d6c3a8)",
	"flesh": "(#5a1830, #98304c, #d85a70)",
	"venom": "(#a834d8, #dc5aff, #f8c8ff)",
	"rock": "(#2a2030, #453650, #6a5678)",
	"eye": "#f8c8ff",
}, {
	"scale": f"fill = scale; grain = grains.clustered; pattern blotch {{ paint = fill.shadow; scale = (2px, 3px, 2px); density = .3; phase = 2; }} pattern border {{ paint = fill.light; width = 1px; edges = top; }} {AO}",
	"dark": flesh("dark"), "belly": bone("belly"), "horn": bone("horn"), "flesh": flesh("flesh"), "venom": glow("venom"), "rock": rock("rock"),
}, [art("mata", ["............", "...bbbbb....", "..beeeeeb...", ".beebbeeeb..", "..beeeeb....", "...bbbb.....", "........bbb.", ".......beeb.", "........bb.."], {"b": "black", "e": "eye"})])

m.joint("root", (0, 0, 0))
m.joint("base", (0, 0, 0), "root", "role = hips;")
SEG, WIDTHS = 15, (22, 20, 18, 17, 16)
for i in range(5):
	m.joint(f"n{i + 1}", (0, SEG * i, 0), f"n{i}" if i else "base")
m.joint("head", (0, 75, 0), "n5", "role = head;")
m.joint("jaw", (0, 72, -4), "head")
m.joint("tongue", (0, 73, -20), "jaw")
for s, x in (("r", 1), ("l", -1)):
	m.joint(s + "_frill", (8 * x, 78, 4), "head")
	m.joint(s + "_fang", (6 * x, 74, -28), "head")

# Leher: tiap ruas punya sisik punggung, pelat perut, sela yang menyala, dan duri
for i, w in enumerate(WIDTHS):
	b, y = f"n{i + 1}", SEG * i
	m.cube(b, (-w / 2, max(0, y - 2), -w / 2), (w, SEG + 1 if i == 0 else SEG + 3, w), "scale")
	m.cube(b, (-w / 2 + 3, y, -w / 2 - 2), (w - 6, 6, 3), "belly")
	m.cube(b, (-w / 2 + 4, y + 7, -w / 2 - 1.6), (w - 8, 6, 3), "belly")
	m.cube(b, (-w / 2 + 5, y + 5.6, -w / 2 - 1), (w - 10, 2, 2), "venom")
	m.cube(b, (w / 2 - .8, y + 2, -4), (2, 9, 8), "dark", (0, 0, 10), mirror=True)
	m.cube(b, (-2, y + 3, w / 2 - 2), (4, 14 - i, 5), "horn", (-34, 0, 0))
	m.cube(b, (4, y + 1, w / 2 - 2), (3, 9 - i, 4), "horn", (-30, 0, 16), mirror=True)

# Kepala segitiga: lebar di belakang, meruncing ke moncong
m.cube("head", (-13, 72, -12), (26, 13, 20), "scale", chart="face east { stamp mata { at = (6px, 2px); protect = true; } } face west { stamp mata { at = (2px, 2px); protect = true; } }")
m.cube("head", (-10, 73, -24), (20, 10, 13), "scale")
m.cube("head", (-7.5, 73.4, -34), (15, 7, 11), "scale")
m.cube("head", (-5, 82, -30), (10, 3, 26), "dark", (8, 0, 0))
m.cube("head", (-6, 71.4, -32), (12, 2, 26), "flesh")
m.cube("head", (4, 79, -35), (2, 2, 2), "venom", mirror=True)
# Alis bersisik panjang seperti bulu mata
for z, h, lean in ((-20, 7, -30), (-16, 9, -26), (-12, 8, -22)):
	m.cube("head", (9, 82, z), (3, h, 3), "horn", (-18, 0, lean), mirror=True)
m.cube("head", (10, 81, -20), (4, 3, 14), "dark", (0, 0, -14), mirror=True)
# Tanduk ke belakang dan sirip samping
for x, y, l, tilt, yaw in ((5, 82, 20, 26, 8), (10, 76, 15, 10, 22)):
	m.cube("head", (x, y, 5), (5, 5, 10), "horn", (tilt * .5, yaw, 0), mirror=True)
	m.cube("head", (x + 1 + yaw * .16, y + 1 + tilt * .13, 13), (3, 3, l - 6), "horn", (tilt, yaw, 0), mirror=True)
for i, (h, r) in enumerate(((12, -46), (15, -72), (13, -98), (9, -122))):
	m.limb("frill", (9, 78, 1 + i * .2), (2, h, 2), "horn", (0, 0, r), (10, 78, 2))
	m.limb("frill", (9.4, 79, 2 + i * .2), (5, h - 4, 1), "venom" if i % 2 else "flesh", (0, 0, r + 12), (10, 78, 2))
# Gigi dan taring
m.limb("fang", (4.6, 64, -32), (3, 10, 3), "belly", (12, 0, 0))
for z in (-24, -18, -12):
	m.cube("head", (7, 69, z), (2, 4, 2), "belly", mirror=True)
# Rahang bawah
m.cube("jaw", (-11, 67, -12), (22, 5, 18), "scale")
m.cube("jaw", (-8, 67.4, -31), (16, 4, 20), "belly")
m.cube("jaw", (-6.4, 70.4, -29), (13, 2, 22), "flesh")
for z in (-29, -22, -15):
	m.cube("jaw", (6, 70.6, z), (2, 4, 2), "belly", mirror=True)
m.cube("jaw", (-2, 63, -30), (4, 5, 4), "horn", (20, 0, 0))
m.cube("tongue", (-1.5, 72.6, -32), (3, 1, 16), "venom")
m.cube("tongue", (.7, 72.8, -40), (1, 1, 9), "venom", (0, 0, 0), mirror=True)

# Lantai yang pecah di sekeliling lehernya
import math
for i in range(10):
	a = 36 * i
	m.cube("root", (15 * math.sin(math.radians(a)) - 5, 0, 15 * math.cos(math.radians(a)) - 3), (10, 5 + i * 3 % 5, 6), "rock", (0, a + i * 7 % 12, 0))

# ---- Gerakan ----
def neck(*tilt, yaw=0, roll=0, net=0, look=0):
	"""Lima sudut ruas; kepala mengimbangi supaya menghadap lurus ditambah net (positif = menunduk)."""
	return {**{f"n{i + 1}": (t, yaw / 5, roll / 5) for i, t in enumerate(tilt)}, "head": (net - sum(tilt), look, 0)}


STANCE = {**neck(-24, -14, 14, 40, 30, net=8), "jaw": (6, 0, 0), "r_frill": (0, 0, 14), "l_frill": (0, 0, -14)}
S = lambda pose, jaw=6, frill=14, **more: {**STANCE, **pose, "jaw": (jaw, 0, 0), "r_frill": (0, 0, frill), "l_frill": (0, 0, -frill), "r_fang": (min(0, jaw * 1.4 - 50), 0, 0), "l_fang": (min(0, jaw * 1.4 - 50), 0, 0), **more}
REST = S({})
still = {b: hold(v) for b, v in REST.items()}
def coil(seconds, amp, jaw):
	return {**still, **{f"n{i + 1}": sway(seconds, REST[f"n{i + 1}"], (amp * .6, amp * .5, amp), i * .12) for i in range(5)}, "head": sway(seconds, REST["head"], (3, 7, 3), .5), "jaw": sway(seconds, REST["jaw"], (jaw, 0, 0), .2), "tongue": sway(seconds / 2, (0, 0, 0), (12, 10, 0))[:-1] + [(round(seconds / 2 + t, 3), v, c) for t, v, c in sway(seconds / 2, (0, 0, 0), (12, 10, 0))],
		"r_frill": sway(seconds, REST["r_frill"], (0, 0, 8), .3), "l_frill": sway(seconds, REST["l_frill"], (0, 0, -8), .3)}
m.motion("idle", 5, coil(5, 4, 4))
m.motion("walk", 3, coil(3, 6, 6))

BACK = S(neck(-40, -30, 6, 50, 34, net=4), 20, 40)
LOW = lambda net=0, jaw=50: S(neck(36, 40, 26, 0, -8, net=net), jaw, 30)
SNAP = LOW(4, 2)
# Gigitan biasa: kena 0,6 detik (tick 12)
act(m, "attack", 1.3, REST, [(.4, "ease_out", BACK), (.58, "ease_in", LOW()), (.62, "linear", SNAP), (.85, "linear", SNAP)])
# Terkaman panjang 1,1 detik (tick 22), kepalanya tertancap sampai 2,4 detik (tick 48)
FARBITE = S(neck(48, 38, 8, -4, -4, net=10), 56, 30)
STUCK = S(neck(50, 40, 10, -2, -2, net=24), 8, 6)
act(m, "bite", 3, REST, [(.5, "ease_out", BACK), (.95, "linear", S(neck(-44, -34, 2, 54, 38, net=4), 44, 50)), (1.1, "ease_in", FARBITE), (1.16, "linear", STUCK), (1.7, "ease_in_out", {**STUCK, "head": (-72, 8, 0)}), (2.4, "linear", {**STUCK, "head": (-76, -6, 0)})])
# Sapuan leher rendah dari kiri ke kanan badannya: 1 sampai 1,8 detik (tick 20 sampai 36)
turned = lambda y, pose: {**pose, "base": (0, y, 0)}
SWEEP = S(neck(56, 32, 4, -2, 0, net=0), 24, 20)
act(m, "sweep", 2.6, REST, [(.6, "ease_out", turned(70, BACK)), (.95, "ease_in", turned(100, SWEEP)), (1, "linear", turned(100, SWEEP)), (1.8, "linear", turned(-100, SWEEP)), (2, "ease_out", turned(-106, SWEEP))])
# Napas racun: menyapu dari dekat ke jauh, 1,2 sampai 2,4 detik (tick 24 sampai 48)
BREATH = lambda net: S(neck(-20, -10, 24, 40, 24, net=net), 60, 60)
act(m, "breath", 3.2, REST, [(.6, "ease_out", S(neck(-34, -24, 10, 44, 26, net=-10), 10, 50)), (1.1, "linear", S(neck(-38, -28, 8, 44, 26, net=-14), 16, 66)), (1.2, "ease_in", BREATH(56)), (2.4, "linear", BREATH(14)), (2.7, "ease_out", BREATH(10))])
# Menyelam 0,8 detik (tick 16), menyembul lagi 2 detik (tick 40)
DOWN = {**S(neck(0, 0, 0, 0, 0, net=0), 4, 0), "head": (-60, 0, 0), "root.position": (0, -130, 0)}
UP = S(neck(-16, -8, -4, 4, 10, net=-50), 60, 60)
act(m, "burrow", 3.2, REST, [(.3, "ease_out", {**UP, "jaw": (10, 0, 0)}), (.8, "ease_in", DOWN), (1.85, "linear", DOWN), (2, "ease_out", {**UP, "root.position": (0, 4, 0)}), (2.4, "ease_in_out", UP)])
# Sarang leher: kepalanya menghunjam lantai 1 detik (tick 20) dan tetap di bawah sampai 4 detik
PLUNGE = S(neck(30, 50, 50, 34, 10, net=84), 10, 20)
act(m, "brood", 5, REST, [(.7, "ease_out", BACK), (1, "ease_in", PLUNGE), *[(round(1 + .5 * i, 1), "ease_in_out", {**PLUNGE, "n3": (50 + 4 * (i % 2), 0, 5 * (-1) ** i)}) for i in range(1, 7)], (4.4, "ease_out", UP)])
# Tumbuh kembali: menggulung dan bersinar sampai 4 detik (tick 80)
CURL = S(neck(-50, -30, 50, 70, 40, net=40), 4, -10)
act(m, "regrow", 5, REST, [(.6, "ease_in_out", CURL), *[(round(.6 + .56 * i, 2), "ease_in_out", {**CURL, "n4": (70 + 5 * (i % 2), 0, 0)}) for i in range(1, 7)], (4.2, "ease_out", UP), (4.6, "linear", UP)])

act(m, "roar", 2, REST, [(.4, "ease_in", CURL), (.65, "ease_out", UP), (1.5, "linear", {**UP, "n5": (12, 6, 4)})])
m.motion("emerge", 3, frames(REST, [(0, "linear", DOWN), (.75, "linear", DOWN), (.95, "ease_out", {**UP, "root.position": (0, 6, 0)}), (1.3, "ease_in_out", UP), (1.8, "ease_in_out", BACK), (2.2, "ease_out", FARBITE), (2.6, "linear", {**FARBITE, "head": (-84, 6, 0)}), (3, "ease_in_out", REST)]), "once")
LIMP = S(neck(40, 44, 24, -6, -6, net=16), 20, -20)
act(m, "stagger", 3, REST, [(.3, "ease_out", S(neck(-30, -20, -10, 0, 10, roll=30, net=-20), 50, 50)), (.85, "ease_in", LIMP), (1.6, "ease_in_out", {**LIMP, "jaw": (28, 0, 0)}), (2.5, "linear", LIMP)])
m.motion("death", 2.4, frames(REST, [(0, "ease_out", REST), (.35, "ease_out", UP), (.8, "ease_in_out", S(neck(-20, -10, 0, 10, 16, roll=40, net=-30), 60, 60)), (1.5, "ease_in", {**LIMP, "n1": (46, 0, 10)}), (1.65, "ease_out", {**LIMP, "n1": (42, 0, 10)}), (1.8, "ease_in", {**LIMP, "n1": (46, 0, 10), "jaw": (34, 0, 0)}), (2.4, "linear", {**LIMP, "n1": (46, 0, 10), "jaw": (36, 0, 0)})]), "hold_on_last_frame")

if __name__ == "__main__":
	m.export(glow=lambda r, g, b: r > 150 and b > 200 and g < 210 and b - g > 50)
