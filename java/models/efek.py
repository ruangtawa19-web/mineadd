"""Tekstur piksel untuk efek ultimate (ArcaneFxRenderer): batu, kubah, tebasan, matahari, dan lingkaran api. Jalankan: python3 java/models/efek.py"""
import colorsys, pathlib, random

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
