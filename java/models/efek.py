"""Tekstur piksel untuk efek ultimate (ArcaneFxRenderer): batu, kubah, tebasan, matahari, retakan, bayangan, dan gerbang roh. Jalankan: python3 java/models/efek.py"""
import colorsys, math, pathlib, random

from PIL import Image

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/mineadd/textures/entity"


def ramp(colors, v):
	return colors[min(len(colors) - 1, max(0, int(v * len(colors))))]


def draw(name, w, h, pixel):
	im = Image.new("RGBA", (w, h))
	for x in range(w):
		for y in range(h):
			im.putpixel((x, y), pixel(x, y))
	im.save(OUT / name)


rng = random.Random(7)
noise = [[rng.random() for _ in range(16)] for _ in range(16)]
rock = [(63, 70, 82, 255), (84, 93, 106, 255), (108, 118, 130, 255), (140, 150, 160, 255)]
draw("fx_rock.png", 16, 16, lambda x, y: ramp(rock, noise[x // 2][y // 3] * .5 + noise[x][y] * .2 + (1 - y / 15) * .35))
gold = lambda a: (255, 214, 120, a)
draw("fx_dome.png", 32, 32, lambda x, y: gold(255) if x % 31 == 0 or y % 31 == 0 else gold(190) if (x + (y // 8 % 2) * 4) % 8 == 0 or y % 8 == 0 else (96, 190, 150, 90))
draw("fx_slash.png", 32, 8, lambda x, y: (lambda d: (240, 255, 252, 255) if d < .25 else (120, 246, 226, 255) if d < .6 else (40, 180, 180, 200) if d < 1 else (0, 0, 0, 0))(abs(y - 3.5) / max(.4, 4 * (1 - abs(x - 15.5) / 16))))
sun = [(200, 60, 24, 255), (240, 112, 42, 255), (255, 160, 60, 255), (255, 204, 90, 255), (255, 244, 180, 255)]
draw("fx_sun.png", 16, 16, lambda x, y: ramp(sun, noise[x // 3][y // 3] * .55 + noise[y][x] * .3 + .3))
circle = Image.open(OUT / "magic_circle.png").convert("RGBA")
def fire(x, y):
	r, g, b, a = circle.getpixel((x, y))
	_, l, _ = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
	return (255, int(70 + 180 * l), int(20 + 150 * max(0, l - .4)), a)
draw("magic_circle_fire.png", *circle.size, fire)

# Rhodan: tanah retak membara. Bercabang dari tengah, inti jingga dan tepi hitam.
def cracks(size, branches):
	depth, walk = {}, random.Random(11)
	for i in range(branches):
		x = y = size / 2
		angle, reach = math.tau * i / branches + walk.uniform(-.2, .2), size * walk.uniform(.36, .49)
		step = 0
		while step < reach:
			wide = 2 if step < reach * .3 else 1 if step < reach * .75 else 0
			for dx in range(-wide, wide + 1):
				for dy in range(-wide, wide + 1):
					key = (int(x) + dx, int(y) + dy)
					depth[key] = max(depth.get(key, 0), wide + 1 - max(abs(dx), abs(dy)))
			angle += walk.uniform(-.45, .45)
			x, y, step = x + math.cos(angle), y + math.sin(angle), step + 1
	return depth
lines = cracks(64, 11)
draw("fx_crack.png", 64, 64, lambda x, y: {3: (255, 236, 170, 255), 2: (255, 128, 52, 255), 1: (196, 44, 26, 255)}.get(lines.get((x, y), 0))
	or ((24, 16, 18, 235) if any((x + dx, y + dy) in lines for dx in (-1, 0, 1) for dy in (-1, 0, 1)) else (0, 0, 0, 0)))

# Lio: genangan bayangan bertepi robek, dan tebasan ungu
def pool(x, y):
	r, a = math.hypot(x - 23.5, y - 23.5), math.atan2(y - 23.5, x - 23.5)
	edge = 18 + 3 * math.sin(a * 5) + 2.2 * math.sin(a * 11 + 1)
	return (0, 0, 0, 0) if r > edge else (176, 96, 255, 255) if r > edge - 1.3 else (70, 34, 112, 245) if r > edge - 4 or noise[x % 16][y % 16] > .93 else (18, 12, 28, 240)
draw("fx_shadow.png", 48, 48, pool)
draw("fx_slash_shadow.png", 32, 8, lambda x, y: (lambda d: (250, 238, 255, 255) if d < .25 else (190, 110, 255, 255) if d < .6 else (74, 28, 128, 220) if d < 1 else (0, 0, 0, 0))(abs(y - 3.5) / max(.4, 4 * (1 - abs(x - 15.5) / 16))))
dusk = [(28, 16, 44, 255), (62, 30, 100, 255), (118, 60, 190, 255), (186, 112, 255, 255), (240, 214, 255, 255)]
draw("fx_dusk.png", 16, 16, lambda x, y: ramp(dusk, noise[x // 3][y // 3] * .6 + noise[y][x] * .35))

# Eldwyn: cahaya roh, lingkaran sihir hijau, bata gerbang berlumut, dan pusaran di dalam gerbang
spirit = [(78, 132, 34, 255), (124, 190, 48, 255), (168, 232, 72, 255), (206, 255, 120, 255), (244, 255, 208, 255)]
draw("fx_spirit.png", 16, 16, lambda x, y: ramp(spirit, noise[x // 3][y // 3] * .6 + noise[y][x] * .35))
def ghost(x, y):
	r, g, b, a = circle.getpixel((x, y))
	_, l, _ = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
	return (int(60 + 190 * max(0, l - .15)), int(110 + 145 * l), int(20 + 180 * max(0, l - .4)), a)
draw("magic_circle_spirit.png", *circle.size, ghost)
moss = [(44, 56, 30, 255), (70, 86, 42, 255), (104, 122, 60, 255)]
def brick(x, y):
	row = y // 8
	if y % 8 == 7 or (x + 8 * (row % 2)) % 16 == 15:
		return (36, 40, 40, 255)
	if noise[(x // 3) % 16][(y // 2) % 16] > .78 or (y % 8 == 0 and noise[x % 16][row] > .5):
		return ramp(moss, noise[x % 16][y % 16])
	light = .25 if y % 8 == 0 or (x + 8 * (row % 2)) % 16 == 0 else 0
	return ramp([(62, 68, 65, 255), (84, 91, 86, 255), (108, 115, 108, 255), (140, 147, 137, 255)], noise[x % 16][y % 16] * .6 + light + .1)
draw("fx_gate.png", 32, 32, brick)
def swirl(x, y):
	r, a = math.hypot(x - 15.5, y - 15.5), math.atan2(y - 15.5, x - 15.5)
	return ramp([(16, 34, 20, 255), (34, 70, 28, 255), (84, 148, 44, 255), (160, 228, 78, 255), (232, 255, 176, 255)], .5 + .42 * math.sin(a * 3 + r * .55) - r / 48 + noise[x // 2][y // 2] * .12)
draw("fx_portal.png", 32, 32, swirl)

def soul(x, y):
	r, g, b, a = circle.getpixel((x, y))
	_, l, _ = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
	return (int(20 + 200 * max(0, l - .35)), int(110 + 145 * l), int(130 + 120 * l), a)
draw("magic_circle_soul.png", *circle.size, soul)

# Selin: cahaya suci dan kelopak. Mira: awan, petir. Nesha: es dan lantai beku.
def tint(name, light, dark):
	"""Lingkaran sihir dengan warna lain: light di tengah, bergeser ke dark di tepi luar."""
	def pixel(x, y):
		half = circle.width / 2
		k = min(1, max(abs(x + .5 - half), abs(y + .5 - half)) / half) // .125 * .125
		return (*(int(c + (d - c) * k) for c, d in zip(light, dark)), circle.getpixel((x, y))[3])
	draw(name, *circle.size, pixel)


tint("magic_circle_holy.png", (255, 244, 190), (244, 120, 156))
tint("magic_circle_storm.png", (255, 250, 170), (240, 170, 30))
tint("magic_circle_ice.png", (230, 250, 255), (50, 140, 235))
speck = lambda x, y: noise[x % 16][y % 16]
glow = [(255, 214, 110, 210), (255, 230, 150, 225), (255, 242, 190, 240), (255, 252, 228, 255)]
draw("fx_light.png", 16, 16, lambda x, y: ramp(glow, speck(x // 2, 3) * .6 + speck(x, y // 4) * .4))
petal = [(196, 74, 112, 255), (226, 112, 144, 255), (243, 158, 178, 255), (250, 200, 208, 255), (255, 232, 226, 255)]
draw("fx_petal.png", 16, 16, lambda x, y: ramp(petal, (1 - y / 15) * .7 + speck(x // 2, y // 3) * .25 + (0 if x % 5 else -.12)))
cloud = [(26, 29, 42, 255), (35, 39, 56, 255), (46, 52, 73, 255), (60, 68, 92, 255)]
draw("fx_cloud.png", 16, 16, lambda x, y: ramp(cloud, speck(x // 5, y // 4) * .6 + speck(y // 2, x // 2) * .15 + (1 - y / 15) * .25))
bolt = [(255, 206, 40, 255), (255, 232, 90, 255), (255, 248, 170, 255), (255, 255, 236, 255)]
draw("fx_bolt.png", 16, 16, lambda x, y: ramp(bolt, speck(x // 2, y // 2) * .6 + speck(y, x) * .3 + .1))
ice = [(70, 150, 226, 225), (112, 190, 244, 215), (160, 222, 252, 210), (208, 243, 255, 225), (246, 254, 255, 245)]
draw("fx_ice_block.png", 16, 16, lambda x, y: ramp(ice, .95 if x in (0, 15) or y in (0, 15) or (x + y) % 11 == 0 and speck(x // 4, y // 4) > .4 else speck(x // 3, y // 3) * .7 + speck(x, y) * .1))
draw("fx_ice.png", 16, 16, lambda x, y: ramp(ice, (1 - y / 15) * .55 + speck(x // 4, y // 5) * .35 + (.3 if (x + y // 2) % 9 == 0 else 0)))
draw("fx_frost.png", 16, 16, lambda x, y: ramp(ice, .92 if x == 0 or y == 0 or abs(x - y) == 0 and x < 7 or x + y == 19 and x > 7 else .25 + speck(x // 2, y // 2) * .45))
